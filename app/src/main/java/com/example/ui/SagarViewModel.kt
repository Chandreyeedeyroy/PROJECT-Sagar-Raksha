package com.example.ui

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.RepeatingAlertController
import com.example.alarm.SafeZoneEvaluator
import com.example.data.CoastalSeedData
import com.example.data.CycloneNewsRepository
import com.example.data.GnssLocationTracker
import com.example.data.IndiaLocationHub
import com.example.data.IndiaOfflineGazetteer
import com.example.data.OpenMeteoRepository
import com.example.data.ShelterAndRouteRepository
import com.example.data.UserPreferencesRepository
import com.example.data.UserProfileRepository
import com.example.data.UserSettings
import com.example.model.AlertSeverity
import com.example.model.AppLanguage
import com.example.model.CycloneTrackState
import com.example.model.EmergencyContact
import com.example.model.EvacuationVehicle
import com.example.model.FacilityCategory
import com.example.model.GeoMath
import com.example.model.GeoPoint
import com.example.model.GnssTelemetryState
import com.example.model.HomeAddressConfig
import com.example.model.MarineWeatherState
import com.example.model.NewsArticle
import com.example.model.SafeZoneMatch
import com.example.model.SafetyAlertState
import com.example.model.SearchedLocationState
import com.example.model.ShelterFilter
import com.example.model.ShelterPoint
import com.example.model.SimulationScenario
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface ProfileGateState {
    data object Loading : ProfileGateState
    data object NeedsRegistration : ProfileGateState
    data class Registered(val profile: UserProfile) : ProfileGateState
    data class Error(val message: String) : ProfileGateState
}

data class MaritimeSafetyUiState(
    val currentUserId: String = "",
    val profileGate: ProfileGateState = ProfileGateState.Loading,
    val isSavingProfile: Boolean = false,
    val profileSaveError: String? = null,
    val settings: UserSettings = UserSettings(),
    val gnss: GnssTelemetryState = GnssTelemetryState(activeNavicAlerts = CoastalSeedData.defaultNavicAlerts),
    val searchedLocation: SearchedLocationState? = null,
    val mapFocusSeq: Int = 0,
    val weather: MarineWeatherState = MarineWeatherState(isLoading = true),
    val cycloneTrack: CycloneTrackState = CoastalSeedData.demoCycloneTrack,
    val shelters: List<ShelterPoint> = CoastalSeedData.curatedCoastalShelters,
    val shelterFilter: ShelterFilter = ShelterFilter.OPEN_ONLY,
    val selectedShelter: ShelterPoint? = null,
    val activeRoutePolyline: List<GeoPoint> = emptyList(),
    val isRoutingLoading: Boolean = false,
    val evacuationVehicles: List<EvacuationVehicle> = emptyList(),
    val news: List<NewsArticle> = emptyList(),
    val newsAreaName: String = "India",
    val isInternetConnected: Boolean = false,
    val isNewsLoading: Boolean = false,
    val safetyAlert: SafetyAlertState = SafetyAlertState(),
    val locationPermissionGranted: Boolean = false,
    val useOnlineOsmTiles: Boolean = false,
    val isRefreshing: Boolean = false,
    val tripRemainingSeconds: Long = 0L,
    val isTripOverdue: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class SagarViewModel(
    application: Application,
    private val profileRepo: UserProfileRepository,
    private val currentUserId: String,
) : ViewModel() {

    private val appContext: Context = application.applicationContext
    private val prefsRepo = UserPreferencesRepository(application)
    private val gnssTracker = GnssLocationTracker(application)
    private val weatherRepo = OpenMeteoRepository()
    private val shelterRepo = ShelterAndRouteRepository()
    private val newsRepo = CycloneNewsRepository(application)
    private val alertController = RepeatingAlertController(application)

    private val permissionGrantedFlow = MutableStateFlow(gnssTracker.hasLocationPermission())
    private val hardwareGnssFlow = MutableStateFlow(
        GnssTelemetryState(
            permissionGranted = gnssTracker.hasLocationPermission(),
            activeNavicAlerts = CoastalSeedData.defaultNavicAlerts,
        )
    )
    private val vehicleTickFlow = MutableStateFlow(0)
    private val pulseCountFlow = MutableStateFlow(0)
    private val nextWarningSecondsFlow = MutableStateFlow(RepeatingAlertController.WARNING_REPEAT_INTERVAL_SECONDS)
    private val alarmStoppedAtSafeFlow = MutableStateFlow(true)
    private var lastSafeMatch: SafeZoneMatch = SafeZoneMatch.NONE

    private val _uiState = MutableStateFlow(
        MaritimeSafetyUiState(
            currentUserId = currentUserId,
            locationPermissionGranted = gnssTracker.hasLocationPermission(),
            isInternetConnected = newsRepo.isInternetAvailable(),
            useOnlineOsmTiles = newsRepo.isInternetAvailable(),
        )
    )
    val uiState: StateFlow<MaritimeSafetyUiState> = _uiState.asStateFlow()

    init {
        observeUserProfile()
        observePreferences()
        observeHardwareGnss()
        observeConnectivityChanges()
        startVehicleTicker()
        refreshAllRemoteData()
    }

    private fun observeConnectivityChanges() {
        viewModelScope.launch {
            newsRepo.observeConnectivity().collect { online ->
                val wasOnline = _uiState.value.isInternetConnected
                _uiState.update { state ->
                    state.copy(
                        isInternetConnected = online,
                        news = if (online) state.news else emptyList(),
                        useOnlineOsmTiles = if (!online) false else state.useOnlineOsmTiles,
                    )
                }
                if (online && !wasOnline) {
                    val current = _uiState.value
                    val anchorLat = current.searchedLocation?.lat ?: current.gnss.lat
                    val anchorLon = current.searchedLocation?.lon ?: current.gnss.lon
                    refreshNewsAndWeather(
                        lat = anchorLat,
                        lon = anchorLon,
                        placeNameOverride = current.searchedLocation?.label,
                        stateNameOverride = current.searchedLocation?.state,
                    )
                }
            }
        }
    }

    private fun observeUserProfile() {
        viewModelScope.launch {
            profileRepo.observeUserProfile(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w("SagarVM", "Error observing user profile", rootError)
                    _uiState.update {
                        it.copy(profileGate = ProfileGateState.Error(rootError.localizedMessage ?: "Failed to load profile"))
                    }
                }
                .collect { profile ->
                    if (profile == null) {
                        _uiState.update { it.copy(profileGate = ProfileGateState.NeedsRegistration) }
                    } else {
                        _uiState.update {
                            it.copy(
                                profileGate = ProfileGateState.Registered(profile),
                            )
                        }
                        prefsRepo.setHomeAddress(
                            HomeAddressConfig(
                                label = profile.homeLabel,
                                lat = profile.homeLat,
                                lon = profile.homeLon,
                                isConfigured = true,
                            )
                        )
                        prefsRepo.setLanguage(AppLanguage.fromCode(profile.languageCode))
                    }
                }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            prefsRepo.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
                recomputeTelemetryAndSafety()
            }
        }
    }

    private fun observeHardwareGnss() {
        viewModelScope.launch {
            permissionGrantedFlow
                .flatMapLatest { granted -> gnssTracker.observeGnssTelemetry(granted) }
                .collect { hw ->
                    hardwareGnssFlow.value = hw
                    recomputeTelemetryAndSafety()
                }
        }
    }

    private fun startVehicleTicker() {
        viewModelScope.launch {
            while (isActive) {
                delay(3_000L)
                vehicleTickFlow.value = vehicleTickFlow.value + 1
                recomputeTelemetryAndSafety()
            }
        }
    }

    fun saveUserRegistration(
        fullName: String,
        mobileNumber: String,
        emergencyContacts: List<EmergencyContact>,
        homeLabel: String,
        homeLat: Double,
        homeLon: Double,
        onSuccess: () -> Unit = {},
    ) {
        _uiState.update { it.copy(isSavingProfile = true, profileSaveError = null) }
        viewModelScope.launch {
            val result = profileRepo.saveOrUpdateUserProfile(
                fullName = fullName,
                mobileNumber = mobileNumber,
                emergencyContacts = emergencyContacts,
                homeLabel = homeLabel,
                homeLat = homeLat,
                homeLon = homeLon,
                languageCode = _uiState.value.settings.language.code,
            )
            result.onSuccess {
                prefsRepo.setHomeAddress(
                    HomeAddressConfig(label = homeLabel, lat = homeLat, lon = homeLon, isConfigured = true)
                )
                _uiState.update { it.copy(isSavingProfile = false, profileSaveError = null) }
                refreshSheltersOnly()
                onSuccess()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSavingProfile = false,
                        profileSaveError = err.localizedMessage ?: "Failed to save profile",
                    )
                }
            }
        }
    }

    fun onPermissionResult(granted: Boolean) {
        permissionGrantedFlow.value = granted
        _uiState.update { it.copy(locationPermissionGranted = granted) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefsRepo.setLanguage(language)
            val registered = (_uiState.value.profileGate as? ProfileGateState.Registered)?.profile
            if (registered != null) {
                profileRepo.saveOrUpdateUserProfile(
                    fullName = registered.fullName,
                    mobileNumber = registered.mobileNumber,
                    emergencyContacts = registered.emergencyContacts,
                    homeLabel = _uiState.value.settings.homeAddress.label,
                    homeLat = _uiState.value.settings.homeAddress.lat,
                    homeLon = _uiState.value.settings.homeAddress.lon,
                    languageCode = language.code,
                )
            }
        }
    }

    fun setDaylightSeaMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDaylightSeaMode(enabled) }
    }

    fun setAlarmAudioEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAlarmAudioEnabled(enabled)
            if (!enabled) alertController.stopAlarmLoop()
        }
    }

    fun setUseOnlineOsmTiles(useOnline: Boolean) {
        _uiState.update { it.copy(useOnlineOsmTiles = useOnline) }
    }

    fun setAlarmStoppedAtSafeZone(stopped: Boolean) {
        alarmStoppedAtSafeFlow.value = stopped
        if (stopped) {
            alertController.stopAlarmLoop()
        }
        recomputeTelemetryAndSafety()
    }

    fun setDangerDrillEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDangerDrillEnabled(enabled)
            if (!enabled) {
                alertController.stopAlarmLoop()
            }
            recomputeTelemetryAndSafety()
            refreshSheltersOnly()
        }
    }

    fun setSimulationScenario(scenario: SimulationScenario) {
        viewModelScope.launch {
            prefsRepo.setSimulationScenario(scenario)
            if (scenario == SimulationScenario.LIVE_DEVICE) {
                alertController.stopAlarmLoop()
            }
            recomputeTelemetryAndSafety()
            refreshSheltersOnly()
        }
    }

    fun startTripWatchdog(vesselName: String, crewCount: Int, durationMinutes: Int) {
        viewModelScope.launch {
            val deadline = System.currentTimeMillis() + durationMinutes.coerceAtLeast(5) * 60_000L
            prefsRepo.setTripWatchdog(vesselName, crewCount, durationMinutes, deadline)
        }
    }

    fun markTripSafeCheckIn() {
        val current = _uiState.value.settings
        startTripWatchdog(
            vesselName = current.vesselName,
            crewCount = current.crewCount,
            durationMinutes = current.tripDurationMinutes,
        )
    }

    fun cancelTripWatchdog() {
        viewModelScope.launch {
            prefsRepo.clearTripWatchdog()
        }
    }

    suspend fun searchLocationsAcrossIndia(
        query: String,
        landmarkOrStreet: String = "",
    ): List<IndiaLocationHub> {
        val offlineMatches = IndiaOfflineGazetteer.searchLocationsWithLandmark(query, landmarkOrStreet)
        val combinedLen = query.trim().length + landmarkOrStreet.trim().length
        if (combinedLen < 2 || !newsRepo.isInternetAvailable()) {
            return offlineMatches
        }
        val remoteMatches = shelterRepo.geocodeIndiaLocationsOnline(
            context = appContext,
            rawQuery = query.trim(),
            landmarkOrStreet = landmarkOrStreet.trim(),
        )
        return (remoteMatches + offlineMatches).distinctBy { hub ->
            "${hub.name.lowercase()}_${(hub.lat * 20).toInt()}_${(hub.lon * 20).toInt()}"
        }
    }

    fun selectSearchedLocation(hub: IndiaLocationHub) {
        val label = if (hub.state.isNotBlank() && !hub.name.contains(hub.state, ignoreCase = true)) {
            "${hub.name}, ${hub.state}"
        } else {
            hub.name
        }
        _uiState.update {
            it.copy(
                searchedLocation = SearchedLocationState(
                    label = label,
                    state = hub.state,
                    lat = hub.lat,
                    lon = hub.lon,
                    isUsingCustomSearch = true,
                ),
                mapFocusSeq = it.mapFocusSeq + 1,
                selectedShelter = null,
                activeRoutePolyline = emptyList(),
                isRoutingLoading = true,
            )
        }
        recomputeTelemetryAndSafety()
        viewModelScope.launch {
            refreshSheltersOnly(autoRouteToNearest = true)
            refreshNewsAndWeather(
                lat = hub.lat,
                lon = hub.lon,
                placeNameOverride = label,
                stateNameOverride = hub.state,
            )
        }
    }

    fun selectCustomCoordinatesLocation(label: String, lat: Double, lon: Double) {
        val nearest = IndiaOfflineGazetteer.nearestHub(lat, lon)
        val resolvedLabel = label.ifBlank { "${nearest.name}, ${nearest.state}" }
        _uiState.update {
            it.copy(
                searchedLocation = SearchedLocationState(
                    label = resolvedLabel,
                    state = nearest.state,
                    lat = lat,
                    lon = lon,
                    isUsingCustomSearch = true,
                ),
                mapFocusSeq = it.mapFocusSeq + 1,
                selectedShelter = null,
                activeRoutePolyline = emptyList(),
                isRoutingLoading = true,
            )
        }
        recomputeTelemetryAndSafety()
        viewModelScope.launch {
            refreshSheltersOnly(autoRouteToNearest = true)
            refreshNewsAndWeather(
                lat = lat,
                lon = lon,
                placeNameOverride = resolvedLabel,
                stateNameOverride = nearest.state,
            )
        }
    }

    fun clearSearchedLocationUseDeviceGnss() {
        _uiState.update {
            it.copy(
                searchedLocation = null,
                mapFocusSeq = it.mapFocusSeq + 1,
                selectedShelter = null,
                activeRoutePolyline = emptyList(),
            )
        }
        recomputeTelemetryAndSafety()
        refreshAllRemoteData()
    }

    fun saveCurrentPositionAsHome() {
        val current = _uiState.value.gnss
        val searched = _uiState.value.searchedLocation
        val targetLat = searched?.lat ?: current.lat
        val targetLon = searched?.lon ?: current.lon
        val nearest = IndiaOfflineGazetteer.nearestHub(targetLat, targetLon)
        val label = searched?.label
            ?: "${nearest.name}, ${nearest.state} (${"%.4f".format(targetLat)}, ${"%.4f".format(targetLon)})"
        viewModelScope.launch {
            val home = HomeAddressConfig(label = label, lat = targetLat, lon = targetLon, isConfigured = true)
            prefsRepo.setHomeAddress(home)
            val registered = (_uiState.value.profileGate as? ProfileGateState.Registered)?.profile
            if (registered != null) {
                profileRepo.saveOrUpdateUserProfile(
                    fullName = registered.fullName,
                    mobileNumber = registered.mobileNumber,
                    emergencyContacts = registered.emergencyContacts,
                    homeLabel = home.label,
                    homeLat = home.lat,
                    homeLon = home.lon,
                    languageCode = _uiState.value.settings.language.code,
                )
            }
        }
    }

    fun selectHomePreset(preset: HomeAddressConfig) {
        viewModelScope.launch {
            prefsRepo.setHomeAddress(preset)
            val registered = (_uiState.value.profileGate as? ProfileGateState.Registered)?.profile
            if (registered != null) {
                profileRepo.saveOrUpdateUserProfile(
                    fullName = registered.fullName,
                    mobileNumber = registered.mobileNumber,
                    emergencyContacts = registered.emergencyContacts,
                    homeLabel = preset.label,
                    homeLat = preset.lat,
                    homeLon = preset.lon,
                    languageCode = _uiState.value.settings.language.code,
                )
            }
            refreshSheltersOnly()
            refreshNewsAndWeather(
                lat = preset.lat,
                lon = preset.lon,
                placeNameOverride = preset.label,
            )
        }
    }

    fun setShelterFilter(filter: ShelterFilter) {
        _uiState.update { it.copy(shelterFilter = filter) }
    }

    fun testAlarmBurst() {
        alertController.triggerImmediateTestPulse(_uiState.value.settings.language)
    }

    fun routeToNearestOpenShelter() {
        val nearest = _uiState.value.safetyAlert.nearestOpenShelter
            ?: _uiState.value.shelters.firstOrNull { it.isOpenNow }
            ?: return
        selectShelterAndRoute(nearest)
    }

    fun selectShelterAndRoute(shelter: ShelterPoint) {
        val state = _uiState.value
        val user = state.gnss
        val searched = state.searchedLocation
        val originLat = searched?.lat ?: user.lat
        val originLon = searched?.lon ?: user.lon
        val online = newsRepo.isInternetAvailable()
        _uiState.update { it.copy(selectedShelter = shelter, isRoutingLoading = true) }
        viewModelScope.launch {
            val points = shelterRepo.fetchRoutePolyline(
                fromLat = originLat,
                fromLon = originLon,
                toLat = shelter.lat,
                toLon = shelter.lon,
                isOnline = online,
            )
            _uiState.update {
                it.copy(
                    selectedShelter = shelter,
                    activeRoutePolyline = points,
                    isRoutingLoading = false,
                )
            }
        }
    }

    fun clearSelectedRoute() {
        _uiState.update { it.copy(selectedShelter = null, activeRoutePolyline = emptyList()) }
    }

    fun refreshAllRemoteData() {
        val current = _uiState.value
        val anchorLat = current.searchedLocation?.lat ?: current.gnss.lat
        val anchorLon = current.searchedLocation?.lon ?: current.gnss.lon
        _uiState.update { it.copy(isRefreshing = true) }
        viewModelScope.launch {
            val wJob = launch {
                refreshNewsAndWeather(
                    lat = anchorLat,
                    lon = anchorLon,
                    placeNameOverride = current.searchedLocation?.label,
                    stateNameOverride = current.searchedLocation?.state,
                )
            }
            val sJob = launch { refreshSheltersOnly() }
            wJob.join()
            sJob.join()
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }

    private suspend fun refreshNewsAndWeather(
        lat: Double,
        lon: Double,
        placeNameOverride: String? = null,
        stateNameOverride: String? = null,
    ) {
        val online = newsRepo.isInternetAvailable()
        _uiState.update {
            it.copy(
                isInternetConnected = online,
                weather = it.weather.copy(isLoading = online),
                isNewsLoading = online,
            )
        }
        val newsRes = newsRepo.fetchNearbyCycloneNews(
            lat = lat,
            lon = lon,
            placeNameOverride = placeNameOverride,
            stateNameOverride = stateNameOverride,
        )
        val weather = if (online) {
            weatherRepo.fetchMarineWeather(lat, lon)
        } else {
            _uiState.value.weather.copy(
                isLoading = false,
                isLiveFromApi = false,
                lastFetchedLabel = "Offline Cache",
            )
        }
        _uiState.update {
            it.copy(
                isInternetConnected = newsRes.isInternetConnected,
                news = newsRes.articles,
                newsAreaName = newsRes.areaName,
                isNewsLoading = false,
                weather = weather,
            )
        }
    }

    private suspend fun refreshSheltersOnly(autoRouteToNearest: Boolean = false) {
        val state = _uiState.value
        val online = newsRepo.isInternetAvailable()
        val anchorLat = state.searchedLocation?.lat ?: state.gnss.lat
        val anchorLon = state.searchedLocation?.lon ?: state.gnss.lon
        val updated = shelterRepo.fetchNearbyShelters(
            anchorLat = anchorLat,
            anchorLon = anchorLon,
            userLat = state.gnss.lat,
            userLon = state.gnss.lon,
            isOnline = online,
            placeNameOverride = state.searchedLocation?.label,
            stateNameOverride = state.searchedLocation?.state,
        )
        _uiState.update {
            it.copy(
                shelters = updated,
                isInternetConnected = online,
            )
        }
        recomputeTelemetryAndSafety()

        if (autoRouteToNearest) {
            val bestShelter = updated.firstOrNull { it.isOpenNow } ?: updated.firstOrNull()
            if (bestShelter != null) {
                val points = shelterRepo.fetchRoutePolyline(
                    fromLat = anchorLat,
                    fromLon = anchorLon,
                    toLat = bestShelter.lat,
                    toLon = bestShelter.lon,
                    isOnline = online,
                )
                _uiState.update {
                    it.copy(
                        selectedShelter = bestShelter,
                        activeRoutePolyline = points,
                        isRoutingLoading = false,
                    )
                }
            } else {
                _uiState.update { it.copy(isRoutingLoading = false) }
            }
        }
    }

    private fun recomputeTelemetryAndSafety() {
        val currentState = _uiState.value
        val settings = currentState.settings
        val hw = hardwareGnssFlow.value
        val home = settings.homeAddress
        val searched = currentState.searchedLocation

        // Always keep effectiveGnss anchored to true device GNSS (unless Drill Mode overrides)
        val effectiveGnss = when {
            settings.simulationScenario == SimulationScenario.LIVE_DEVICE -> {
                if (hw.hasHardwareFix) hw
                else hw.copy(
                    lat = home.lat,
                    lon = home.lon,
                    sourceLabel = if (hw.permissionGranted) "Waiting GNSS Fix" else "Location Permission Needed",
                )
            }
            settings.simulationScenario == SimulationScenario.OFFSHORE_DANGER -> {
                val drift = (vehicleTickFlow.value % 20) * 0.0003
                hw.copy(
                    lat = home.lat - 0.052 + drift,
                    lon = home.lon + 0.088 - drift,
                    accuracyMeters = 3.1f,
                    speedKnots = 9.4,
                    bearingDeg = 305f,
                    navicSatellites = maxOf(hw.navicSatellites, 4),
                    totalSatellites = maxOf(hw.totalSatellites, 18),
                    avgCn0DbHz = if (hw.avgCn0DbHz > 0) hw.avgCn0DbHz else 37.5,
                    hasHardwareFix = true,
                    sourceLabel = "NavIC Drill • Danger Zone",
                    lastUpdatedMs = System.currentTimeMillis(),
                )
            }
            settings.simulationScenario == SimulationScenario.APPROACHING_SHELTER -> {
                val targetShelter = currentState.shelters.firstOrNull {
                    it.isOpenNow && it.category == FacilityCategory.CYCLONE_SHELTER
                } ?: CoastalSeedData.curatedCoastalShelters.first()
                hw.copy(
                    lat = targetShelter.lat,
                    lon = targetShelter.lon,
                    accuracyMeters = 2.4f,
                    speedKnots = 0.0,
                    bearingDeg = 0f,
                    navicSatellites = maxOf(hw.navicSatellites, 5),
                    totalSatellites = maxOf(hw.totalSatellites, 21),
                    avgCn0DbHz = if (hw.avgCn0DbHz > 0) hw.avgCn0DbHz else 41.2,
                    hasHardwareFix = true,
                    sourceLabel = "NavIC Match • Shelter Arrival",
                    lastUpdatedMs = System.currentTimeMillis(),
                )
            }
            else -> {
                hw.copy(
                    lat = home.lat,
                    lon = home.lon,
                    accuracyMeters = 2.1f,
                    speedKnots = 0.0,
                    bearingDeg = 0f,
                    navicSatellites = maxOf(hw.navicSatellites, 5),
                    totalSatellites = maxOf(hw.totalSatellites, 22),
                    avgCn0DbHz = if (hw.avgCn0DbHz > 0) hw.avgCn0DbHz else 42.0,
                    hasHardwareFix = true,
                    sourceLabel = "NavIC Match • Home Arrival",
                    lastUpdatedMs = System.currentTimeMillis(),
                )
            }
        }

        val anchorLat = searched?.lat ?: effectiveGnss.lat
        val anchorLon = searched?.lon ?: effectiveGnss.lon

        val updatedShelters = currentState.shelters.map { s ->
            val distKm = GeoMath.distanceKm(anchorLat, anchorLon, s.lat, s.lon)
            s.copy(
                distanceKm = distKm,
                etaMinutes = maxOf(1, ((distKm / 26.0) * 60.0).toInt()),
            )
        }.sortedWith(compareByDescending<ShelterPoint> { it.isOpenNow }.thenBy { it.distanceKm })

        val vehicles = CoastalSeedData.buildEvacuationVehicles(
            anchorLat = searched?.lat ?: effectiveGnss.lat,
            anchorLon = searched?.lon ?: effectiveGnss.lon,
            tick = vehicleTickFlow.value,
        )

        val alertsEnabled = settings.dangerDrillEnabled
        val hasSevereAdvisory = alertsEnabled && effectiveGnss.activeNavicAlerts.any {
            it.severity == AlertSeverity.SEVERE_WARNING
        }

        // First evaluate safe zone transition
        val preliminarySafety = SafeZoneEvaluator.evaluate(
            userLat = effectiveGnss.lat,
            userLon = effectiveGnss.lon,
            home = home,
            shelters = updatedShelters,
            cycloneTrack = currentState.cycloneTrack,
            hasSevereNavicAdvisory = hasSevereAdvisory,
            isAlarmStoppedAtSafeZone = alarmStoppedAtSafeFlow.value,
            nextWarningInSeconds = nextWarningSecondsFlow.value,
            alarmPulseCount = pulseCountFlow.value,
            alertsEnabled = alertsEnabled,
        )

        // When user newly enters a safe zone, automatically turn ON the Stop Warning toggle
        if (lastSafeMatch == SafeZoneMatch.NONE && preliminarySafety.safeZoneMatch != SafeZoneMatch.NONE) {
            alarmStoppedAtSafeFlow.value = true
        }
        lastSafeMatch = preliminarySafety.safeZoneMatch

        val safety = preliminarySafety.copy(
            isAlarmStoppedAtSafeZone = if (preliminarySafety.safeZoneMatch != SafeZoneMatch.NONE) {
                alarmStoppedAtSafeFlow.value
            } else {
                false
            }
        )

        val shouldSoundAlarm = alertsEnabled &&
            settings.alarmAudioEnabled &&
            (safety.isWarningActive || (safety.safeZoneMatch != SafeZoneMatch.NONE && !safety.isAlarmStoppedAtSafeZone))

        if (!shouldSoundAlarm) {
            nextWarningSecondsFlow.value = RepeatingAlertController.WARNING_REPEAT_INTERVAL_SECONDS
        }

        alertController.startOrUpdateRepeatingAlarm(
            scope = viewModelScope,
            shouldSound = shouldSoundAlarm,
            language = settings.language,
            onSecondsTick = { remaining ->
                nextWarningSecondsFlow.value = remaining
                _uiState.update { st ->
                    st.copy(safetyAlert = st.safetyAlert.copy(nextWarningInSeconds = remaining))
                }
            },
            onPulseFired = {
                pulseCountFlow.value = pulseCountFlow.value + 1
            },
        )

        val nowMs = System.currentTimeMillis()
        val deadlineMs = settings.tripCheckInDeadlineMs
        val tripRemSec = if (deadlineMs > 0L) ((deadlineMs - nowMs) / 1000L).coerceAtLeast(0L) else 0L
        val tripOverdue = deadlineMs > 0L && nowMs >= deadlineMs

        _uiState.update {
            it.copy(
                gnss = effectiveGnss,
                shelters = updatedShelters,
                evacuationVehicles = vehicles,
                safetyAlert = safety,
                tripRemainingSeconds = tripRemSec,
                isTripOverdue = tripOverdue,
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        alertController.release()
    }
}
