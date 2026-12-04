package com.example.model

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class AppLanguage(
    val code: String,
    val shortLabel: String,
    val nativeName: String,
    val localeTag: String,
) {
    EN("en", "EN", "English", "en-IN"),
    HI("hi", "हिं", "हिन्दी", "hi-IN"),
    OR("or", "ଓଡ଼", "ଓଡ଼ିଆ", "or-IN"),
    TA("ta", "தமி", "தமிழ்", "ta-IN"),
    TE("te", "తె", "తెలుగు", "te-IN"),
    BN("bn", "বাং", "বাংলা", "bn-IN");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: EN
    }
}

data class GeoPoint(
    val lat: Double,
    val lon: Double,
)

enum class AlertSeverity {
    INFO,
    WATCH,
    SEVERE_WARNING,
}

enum class FacilityCategory {
    CYCLONE_SHELTER,
    HOSPITAL,
    SCHOOL,
    UNIVERSITY,
}

enum class ShelterFilter {
    ALL,
    OPEN_ONLY,
    CYCLONE_SHELTER,
    HOSPITAL,
    SCHOOL,
    UNIVERSITY,
}

enum class SafeZoneMatch {
    NONE,
    HOME,
    SHELTER,
}

enum class SimulationScenario {
    LIVE_DEVICE,
    OFFSHORE_DANGER,
    APPROACHING_SHELTER,
    AT_HOME_SAFE,
}

data class NavicAlertMessage(
    val id: String,
    val title: String,
    val body: String,
    val sector: String,
    val windAdvisoryKnots: Int,
    val waveSurgeMeters: Double,
    val severity: AlertSeverity,
    val issuedTimeLabel: String,
    val bandLabel: String = "NavIC L5 / S-Band",
)

data class GnssTelemetryState(
    val lat: Double = 19.8045,
    val lon: Double = 85.8312,
    val accuracyMeters: Float = 4.2f,
    val speedKnots: Double = 0.0,
    val bearingDeg: Float = 0f,
    val navicSatellites: Int = 0,
    val totalSatellites: Int = 0,
    val avgCn0DbHz: Double = 0.0,
    val hasHardwareFix: Boolean = false,
    val permissionGranted: Boolean = false,
    val sourceLabel: String = "GNSS Standby",
    val lastUpdatedMs: Long = System.currentTimeMillis(),
    val activeNavicAlerts: List<NavicAlertMessage> = emptyList(),
)

data class HourlyMarinePoint(
    val timeLabel: String,
    val waveHeightM: Double,
    val windSpeedKmh: Double,
)

data class MarineWeatherState(
    val waveHeightM: Double = 2.8,
    val windWaveHeightM: Double = 2.1,
    val swellHeightM: Double = 1.4,
    val oceanCurrentKmh: Double = 3.6,
    val windSpeedKmh: Double = 54.0,
    val windGustsKmh: Double = 78.0,
    val pressureHpa: Double = 994.0,
    val hourlyPoints: List<HourlyMarinePoint> = emptyList(),
    val isLiveFromApi: Boolean = false,
    val isLoading: Boolean = false,
    val lastFetchedLabel: String = "Coastal Cache",
    val errorMessage: String? = null,
)

data class CycloneTrackPoint(
    val label: String,
    val lat: Double,
    val lon: Double,
    val windSpeedKmh: Int,
    val centralPressureHpa: Int,
    val coneRadiusKm: Double,
    val category: String,
    val isCurrentEye: Boolean = false,
)

data class CycloneTrackState(
    val stormName: String,
    val basin: String,
    val category: String,
    val eyeLat: Double,
    val eyeLon: Double,
    val dangerRadiusKm: Double,
    val movementText: String,
    val maxSustainedWindKmh: Int,
    val trackPoints: List<CycloneTrackPoint>,
)

data class ShelterPoint(
    val id: String,
    val name: String,
    val category: FacilityCategory,
    val lat: Double,
    val lon: Double,
    val address: String,
    val nearbyLandmark: String = "",
    val openHoursLabel: String,
    val isOpenNow: Boolean,
    val capacity: Int,
    val phone: String,
    val distanceKm: Double = 0.0,
    val etaMinutes: Int = 0,
    val isFromOverpass: Boolean = false,
)

data class EvacuationVehicle(
    val id: String,
    val callsign: String,
    val unitType: String,
    val lat: Double,
    val lon: Double,
    val speedKmh: Int,
    val headingDeg: Float,
    val assignedShelterName: String,
    val statusText: String,
    val etaMinutes: Int,
)

data class HomeAddressConfig(
    val label: String = "Puri, Odisha",
    val lat: Double = 19.7983,
    val lon: Double = 85.8249,
    val isConfigured: Boolean = true,
)

data class SearchedLocationState(
    val label: String,
    val state: String,
    val lat: Double,
    val lon: Double,
    val isUsingCustomSearch: Boolean = true,
)

data class NewsArticle(
    val id: String,
    val title: String,
    val summary: String,
    val source: String,
    val publishedAt: String,
    val link: String,
    val severityTag: String,
    val isFallback: Boolean = false,
)

data class SafetyAlertState(
    val isInDangerZone: Boolean = false,
    val isWarningActive: Boolean = false,
    val safeZoneMatch: SafeZoneMatch = SafeZoneMatch.NONE,
    val matchedPlaceName: String? = null,
    val distanceToHomeMeters: Double = 0.0,
    val distanceToNearestShelterMeters: Double = 0.0,
    val nearestOpenShelter: ShelterPoint? = null,
    val isAlarmStoppedAtSafeZone: Boolean = true,
    val nextWarningInSeconds: Int = 900,
    val alarmPulseCount: Int = 0,
)

object GeoMath {
    private const val EARTH_RADIUS_METERS = 6_371_000.0
    const val SAFE_ARRIVAL_RADIUS_METERS = 150.0

    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_METERS * c
    }

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double =
        distanceMeters(lat1, lon1, lat2, lon2) / 1000.0

    fun polylineDistanceKm(points: List<GeoPoint>): Double {
        if (points.size < 2) return 0.0
        var total = 0.0
        for (i in 0 until points.lastIndex) {
            total += distanceKm(points[i].lat, points[i].lon, points[i + 1].lat, points[i + 1].lon)
        }
        return total
    }

    fun bearingDegrees(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLambda = Math.toRadians(lon2 - lon1)
        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    fun compassCardinal(bearingDeg: Double): String {
        val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = (((bearingDeg + 22.5) % 360.0) / 45.0).toInt()
        return dirs[idx.coerceIn(0, dirs.lastIndex)]
    }
}
