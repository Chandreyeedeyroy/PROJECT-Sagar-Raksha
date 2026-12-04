package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.HomeAddressConfig
import com.example.model.SimulationScenario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sagarDataStore: DataStore<Preferences> by preferencesDataStore(name = "sagar_raksha_prefs")

data class UserSettings(
    val language: AppLanguage = AppLanguage.EN,
    val homeAddress: HomeAddressConfig = HomeAddressConfig(),
    val daylightSeaMode: Boolean = false,
    val alarmAudioEnabled: Boolean = true,
    val dangerDrillEnabled: Boolean = false,
    val simulationScenario: SimulationScenario = SimulationScenario.LIVE_DEVICE,
    val vesselName: String = "",
    val crewCount: Int = 1,
    val tripDurationMinutes: Int = 60,
    val tripCheckInDeadlineMs: Long = 0L,
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val HOME_LABEL = stringPreferencesKey("home_label")
        val HOME_LAT = doublePreferencesKey("home_lat")
        val HOME_LON = doublePreferencesKey("home_lon")
        val HOME_CONFIGURED = booleanPreferencesKey("home_configured")
        val DAYLIGHT_MODE = booleanPreferencesKey("daylight_sea_mode")
        val ALARM_AUDIO = booleanPreferencesKey("alarm_audio_enabled")
        val DANGER_DRILL_ENABLED = booleanPreferencesKey("danger_drill_enabled_v2")
        val SIM_SCENARIO = stringPreferencesKey("sim_scenario_v2")
        val VESSEL_NAME = stringPreferencesKey("vessel_name")
        val CREW_COUNT = intPreferencesKey("crew_count")
        val TRIP_DURATION_MIN = intPreferencesKey("trip_duration_minutes")
        val TRIP_DEADLINE_MS = longPreferencesKey("trip_checkin_deadline_ms")
    }

    val settingsFlow: Flow<UserSettings> = context.sagarDataStore.data.map { prefs ->
        val defaultHome = HomeAddressConfig()
        val drillEnabled = prefs[Keys.DANGER_DRILL_ENABLED] ?: false
        val savedScenario = prefs[Keys.SIM_SCENARIO]
            ?.let { name -> SimulationScenario.entries.firstOrNull { it.name == name } }
            ?: SimulationScenario.LIVE_DEVICE
        UserSettings(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            homeAddress = HomeAddressConfig(
                label = prefs[Keys.HOME_LABEL] ?: defaultHome.label,
                lat = prefs[Keys.HOME_LAT] ?: defaultHome.lat,
                lon = prefs[Keys.HOME_LON] ?: defaultHome.lon,
                isConfigured = prefs[Keys.HOME_CONFIGURED] ?: true,
            ),
            daylightSeaMode = prefs[Keys.DAYLIGHT_MODE] ?: false,
            alarmAudioEnabled = prefs[Keys.ALARM_AUDIO] ?: true,
            dangerDrillEnabled = drillEnabled,
            simulationScenario = if (drillEnabled) savedScenario else SimulationScenario.LIVE_DEVICE,
            vesselName = prefs[Keys.VESSEL_NAME] ?: "",
            crewCount = prefs[Keys.CREW_COUNT] ?: 1,
            tripDurationMinutes = prefs[Keys.TRIP_DURATION_MIN] ?: 60,
            tripCheckInDeadlineMs = prefs[Keys.TRIP_DEADLINE_MS] ?: 0L,
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.sagarDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setHomeAddress(home: HomeAddressConfig) {
        context.sagarDataStore.edit { prefs ->
            prefs[Keys.HOME_LABEL] = home.label
            prefs[Keys.HOME_LAT] = home.lat
            prefs[Keys.HOME_LON] = home.lon
            prefs[Keys.HOME_CONFIGURED] = true
        }
    }

    suspend fun setDaylightSeaMode(enabled: Boolean) {
        context.sagarDataStore.edit { it[Keys.DAYLIGHT_MODE] = enabled }
    }

    suspend fun setAlarmAudioEnabled(enabled: Boolean) {
        context.sagarDataStore.edit { it[Keys.ALARM_AUDIO] = enabled }
    }

    suspend fun setDangerDrillEnabled(enabled: Boolean) {
        context.sagarDataStore.edit { prefs ->
            prefs[Keys.DANGER_DRILL_ENABLED] = enabled
            prefs[Keys.SIM_SCENARIO] = if (enabled) {
                SimulationScenario.OFFSHORE_DANGER.name
            } else {
                SimulationScenario.LIVE_DEVICE.name
            }
        }
    }

    suspend fun setSimulationScenario(scenario: SimulationScenario) {
        context.sagarDataStore.edit { prefs ->
            prefs[Keys.SIM_SCENARIO] = scenario.name
            prefs[Keys.DANGER_DRILL_ENABLED] = scenario != SimulationScenario.LIVE_DEVICE
        }
    }

    suspend fun setTripWatchdog(
        vesselName: String,
        crewCount: Int,
        durationMinutes: Int,
        deadlineMs: Long,
    ) {
        context.sagarDataStore.edit { prefs ->
            prefs[Keys.VESSEL_NAME] = vesselName.trim()
            prefs[Keys.CREW_COUNT] = crewCount.coerceIn(1, 99)
            prefs[Keys.TRIP_DURATION_MIN] = durationMinutes
            prefs[Keys.TRIP_DEADLINE_MS] = deadlineMs
        }
    }

    suspend fun clearTripWatchdog() {
        context.sagarDataStore.edit { prefs ->
            prefs[Keys.TRIP_DEADLINE_MS] = 0L
        }
    }
}
