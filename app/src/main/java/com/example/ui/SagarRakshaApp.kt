package com.example.ui

import android.Manifest
import android.app.Application
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.SatelliteAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.UserProfileRepository
import com.example.localization.LocalizedStrings
import com.example.model.AppLanguage
import com.example.sensors.SosTorchController
import com.example.sensors.rememberLiveSensorTelemetry
import com.example.ui.components.AdvancedTacticalToolsDialog
import com.example.ui.components.IndiaSearchDialog
import com.example.ui.components.LocationPermissionCard
import com.example.ui.components.RepeatingDangerAlertBanner
import com.example.ui.components.SosBeaconOverlayDialog
import com.example.ui.components.SosHelplineDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommandBridgeScreen
import com.example.ui.screens.HomeSetupScreen
import com.example.ui.screens.ProfileRegistrationScreen
import com.example.ui.screens.SheltersAndMapScreen
import com.example.ui.screens.StormAndNewsScreen
import com.example.ui.screens.signOutUser
import com.example.ui.theme.BeaconAmber
import com.example.ui.theme.EmergencyFlareRed
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.RescueEmerald
import com.example.ui.theme.SagarRakshaTheme
import com.example.ui.theme.SignalCyan
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

object Routes {
    const val BRIDGE = "bridge"
    const val SHELTERS = "shelters"
    const val STORM_NEWS = "storm_news"
    const val SETTINGS = "settings"
}

private data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun SagarRakshaRoot() {
    val authFlow = remember { Firebase.auth.authStateFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            val viewModel: SagarViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) as Application
                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        SagarViewModel(
                            application = app,
                            profileRepo = UserProfileRepository(db),
                            currentUserId = user.uid,
                        )
                    }
                },
            )

            SagarAuthenticatedHost(
                viewModel = viewModel,
                onSignOut = {
                    signOutUser(credentialManager = credentialManager, scope = scope)
                },
            )
        }
    }
}

@Composable
private fun SagarAuthenticatedHost(
    viewModel: SagarViewModel,
    onSignOut: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isEditingProfile by remember { mutableStateOf(false) }

    SagarRakshaTheme(daylightSeaMode = uiState.settings.daylightSeaMode) {
        when (val gate = uiState.profileGate) {
            ProfileGateState.Loading -> {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = SignalCyan)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Loading safety profile...",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }

            is ProfileGateState.Error -> {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            border = BorderStroke(1.dp, EmergencyFlareRed),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "Unable to Load Profile",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = gate.message,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = viewModel::refreshAllRemoteData,
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                    ) {
                                        Text("Retry")
                                    }
                                    OutlinedButton(
                                        onClick = onSignOut,
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                    ) {
                                        Text("Sign Out")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ProfileGateState.NeedsRegistration -> {
                ProfileRegistrationScreen(
                    existingProfile = null,
                    currentGnssLat = uiState.gnss.lat,
                    currentGnssLon = uiState.gnss.lon,
                    isSaving = uiState.isSavingProfile,
                    saveError = uiState.profileSaveError,
                    onSaveRegistration = { fullName, mobile, contacts, homeLabel, homeLat, homeLon ->
                        viewModel.saveUserRegistration(
                            fullName = fullName,
                            mobileNumber = mobile,
                            emergencyContacts = contacts,
                            homeLabel = homeLabel,
                            homeLat = homeLat,
                            homeLon = homeLon,
                        )
                    },
                    onSignOut = onSignOut,
                )
            }

            is ProfileGateState.Registered -> {
                if (isEditingProfile) {
                    BackHandler { isEditingProfile = false }
                    ProfileRegistrationScreen(
                        existingProfile = gate.profile,
                        currentGnssLat = uiState.gnss.lat,
                        currentGnssLon = uiState.gnss.lon,
                        isSaving = uiState.isSavingProfile,
                        saveError = uiState.profileSaveError,
                        onSaveRegistration = { fullName, mobile, contacts, homeLabel, homeLat, homeLon ->
                            viewModel.saveUserRegistration(
                                fullName = fullName,
                                mobileNumber = mobile,
                                emergencyContacts = contacts,
                                homeLabel = homeLabel,
                                homeLat = homeLat,
                                homeLon = homeLon,
                                onSuccess = { isEditingProfile = false },
                            )
                        },
                        onSignOut = onSignOut,
                        onCancelEdit = { isEditingProfile = false },
                    )
                } else {
                    SagarMainScaffold(
                        viewModel = viewModel,
                        uiState = uiState,
                        onEditProfile = { isEditingProfile = true },
                        onSignOut = onSignOut,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SagarMainScaffold(
    viewModel: SagarViewModel,
    uiState: MaritimeSafetyUiState,
    onEditProfile: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalizedStrings.get(uiState.settings.language)
    val navController = rememberNavController()
    val sensors = rememberLiveSensorTelemetry(fallbackBearingDeg = uiState.gnss.bearingDeg)
    val torchController = remember(context) { SosTorchController(context) }
    var isTorchSosActive by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showLanguageMenu by remember { mutableStateOf(false) }
    var showSosDialog by remember { mutableStateOf(false) }
    var showToolsDialog by remember { mutableStateOf(false) }
    var showScreenBeacon by remember { mutableStateOf(false) }

    DisposableEffect(torchController) {
        onDispose { torchController.setStrobeActive(scope, false) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val fine = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onPermissionResult(fine || coarse)
    }

    val requestPermissions = {
        val perms = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
        permissionLauncher.launch(perms)
    }

    LaunchedEffect(Unit) {
        if (!uiState.locationPermissionGranted) {
            requestPermissions()
        }
    }

    val tabs = listOf(
        NavTabItem(Routes.BRIDGE, strings.tabBridge, Icons.Filled.SatelliteAlt, Icons.Outlined.SatelliteAlt),
        NavTabItem(Routes.SHELTERS, strings.tabShelters, Icons.Filled.Map, Icons.Outlined.Map),
        NavTabItem(Routes.STORM_NEWS, strings.tabStormNews, Icons.Filled.Newspaper, Icons.Outlined.Newspaper),
        NavTabItem(Routes.SETTINGS, strings.tabSettings, Icons.Filled.Home, Icons.Outlined.Home),
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    if (showSearchDialog) {
        IndiaSearchDialog(
            strings = strings,
            isInternetConnected = uiState.isInternetConnected,
            onSearchLocationsAcrossIndia = viewModel::searchLocationsAcrossIndia,
            onDismiss = { showSearchDialog = false },
            onSelectHub = { hub ->
                viewModel.selectSearchedLocation(hub)
                navigateToTab(Routes.SHELTERS)
            },
            onSelectCustomCoords = { label, lat, lon ->
                viewModel.selectCustomCoordinatesLocation(label, lat, lon)
                navigateToTab(Routes.SHELTERS)
            },
            onUseDeviceGnss = viewModel::clearSearchedLocationUseDeviceGnss,
        )
    }

    if (showSosDialog) {
        val profile = (uiState.profileGate as? ProfileGateState.Registered)?.profile
        SosHelplineDialog(
            profile = profile,
            gnss = uiState.gnss,
            nearestShelter = uiState.safetyAlert.nearestOpenShelter,
            context = context,
            onOpenTools = { showToolsDialog = true },
            onDismiss = { showSosDialog = false },
        )
    }

    if (showToolsDialog) {
        AdvancedTacticalToolsDialog(
            uiState = uiState,
            sensors = sensors,
            isTorchSosActive = isTorchSosActive,
            hasHardwareTorch = torchController.hasHardwareTorch,
            onToggleTorchSos = { active ->
                isTorchSosActive = active
                torchController.setStrobeActive(scope, active)
            },
            onLaunchScreenBeacon = { showScreenBeacon = true },
            onStartTripWatchdog = viewModel::startTripWatchdog,
            onMarkTripSafe = viewModel::markTripSafeCheckIn,
            onCancelTripWatchdog = viewModel::cancelTripWatchdog,
            onDismiss = { showToolsDialog = false },
        )
    }

    if (showScreenBeacon) {
        SosBeaconOverlayDialog(
            onDismiss = { showScreenBeacon = false },
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            Text(
                                text = if (uiState.isInternetConnected) {
                                    "ONLINE • NavIC ${uiState.gnss.navicSatellites}/${uiState.gnss.totalSatellites}"
                                } else {
                                    "OFFLINE INDIA • GNSS READY"
                                },
                                style = MonoCaptionStyle,
                                color = if (uiState.isInternetConnected) RescueEmerald else BeaconAmber,
                                maxLines = 1,
                            )
                        }
                    },
                    actions = {
                        Surface(
                            color = SignalCyan.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, SignalCyan.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .defaultMinSize(minHeight = 40.dp)
                                .clickable { showSearchDialog = true }
                                .testTag("topbar_search_india_btn"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = strings.searchIndiaTitle,
                                    tint = SignalCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = uiState.searchedLocation?.label?.substringBefore(",") ?: "India",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SignalCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Box {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clickable { showLanguageMenu = true }
                                    .testTag("topbar_language_btn"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Filled.Language, contentDescription = strings.languageTitle, tint = SignalCyan, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = uiState.settings.language.shortLabel,
                                        style = MonoCaptionStyle,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showLanguageMenu,
                                onDismissRequest = { showLanguageMenu = false },
                            ) {
                                AppLanguage.entries.forEach { lang ->
                                    DropdownMenuItem(
                                        text = { Text("${lang.nativeName} (${lang.shortLabel})") },
                                        trailingIcon = {
                                            if (lang == uiState.settings.language) {
                                                Icon(Icons.Filled.Check, contentDescription = null, tint = SignalCyan)
                                            }
                                        },
                                        onClick = {
                                            viewModel.setLanguage(lang)
                                            showLanguageMenu = false
                                        },
                                        modifier = Modifier.testTag("lang_chip_${lang.code}"),
                                    )
                                }
                            }
                        }

                        Surface(
                            color = EmergencyFlareRed,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .defaultMinSize(minHeight = 40.dp)
                                .clickable { showSosDialog = true }
                                .testTag("topbar_sos_btn"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Sos,
                                    contentDescription = "SOS Emergency Helplines",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_rail_${tab.route}"),
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    uiState.searchedLocation?.let { searched ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 2.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.Place, contentDescription = null, tint = SignalCyan, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = searched.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = viewModel::clearSearchedLocationUseDeviceGnss,
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = strings.useDeviceGpsBtn, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    if (!uiState.locationPermissionGranted) {
                        LocationPermissionCard(
                            strings = strings,
                            onRequestPermission = requestPermissions,
                        )
                    }

                    RepeatingDangerAlertBanner(
                        strings = strings,
                        safetyAlert = uiState.safetyAlert,
                        dangerDrillEnabled = uiState.settings.dangerDrillEnabled,
                        onToggleStopAlarmWhenSafe = viewModel::setAlarmStoppedAtSafeZone,
                        onRouteToNearestShelter = {
                            viewModel.routeToNearestOpenShelter()
                            navigateToTab(Routes.SHELTERS)
                        },
                    )

                    NavHost(
                        navController = navController,
                        startDestination = Routes.BRIDGE,
                        modifier = Modifier.weight(1f),
                    ) {
                        composable(Routes.BRIDGE) {
                            CommandBridgeScreen(
                                uiState = uiState,
                                strings = strings,
                                sensors = sensors,
                                isTorchSosActive = isTorchSosActive,
                                onToggleTorchSos = { active ->
                                    isTorchSosActive = active
                                    torchController.setStrobeActive(scope, active)
                                },
                                onToggleDangerDrill = viewModel::setDangerDrillEnabled,
                                onRefresh = viewModel::refreshAllRemoteData,
                                onRouteToNearestShelter = {
                                    viewModel.routeToNearestOpenShelter()
                                    navigateToTab(Routes.SHELTERS)
                                },
                                onOpenLargeMap = { navigateToTab(Routes.SHELTERS) },
                                onOpenSos = { showSosDialog = true },
                                onOpenTacticalTools = { showToolsDialog = true },
                                onMarkTripSafe = viewModel::markTripSafeCheckIn,
                                onSelectScenario = viewModel::setSimulationScenario,
                            )
                        }
                        composable(Routes.SHELTERS) {
                            SheltersAndMapScreen(
                                uiState = uiState,
                                strings = strings,
                                onSelectFilter = viewModel::setShelterFilter,
                                onSelectShelterAndRoute = viewModel::selectShelterAndRoute,
                                onClearRoute = viewModel::clearSelectedRoute,
                                onOpenSearch = { showSearchDialog = true },
                                onToggleOnlineMap = viewModel::setUseOnlineOsmTiles,
                            )
                        }
                        composable(Routes.STORM_NEWS) {
                            StormAndNewsScreen(
                                uiState = uiState,
                                strings = strings,
                                onRefresh = viewModel::refreshAllRemoteData,
                            )
                        }
                        composable(Routes.SETTINGS) {
                            HomeSetupScreen(
                                uiState = uiState,
                                strings = strings,
                                onSelectLanguage = viewModel::setLanguage,
                                onSaveCurrentAsHome = viewModel::saveCurrentPositionAsHome,
                                onSelectHomePreset = viewModel::selectHomePreset,
                                onToggleDangerDrill = viewModel::setDangerDrillEnabled,
                                onToggleAlarmAudio = viewModel::setAlarmAudioEnabled,
                                onTestAlarmBurst = viewModel::testAlarmBurst,
                                onToggleDaylightMode = viewModel::setDaylightSeaMode,
                                onEditProfile = onEditProfile,
                                onSignOut = onSignOut,
                                onOpenSos = { showSosDialog = true },
                                onOpenTacticalTools = { showToolsDialog = true },
                            )
                        }
                    }
                }
            }
        }
    }
}
