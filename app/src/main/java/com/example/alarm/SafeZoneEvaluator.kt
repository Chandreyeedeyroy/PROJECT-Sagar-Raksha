package com.example.alarm

import com.example.model.CycloneTrackState
import com.example.model.GeoMath
import com.example.model.HomeAddressConfig
import com.example.model.SafeZoneMatch
import com.example.model.SafetyAlertState
import com.example.model.ShelterPoint

object SafeZoneEvaluator {

    fun evaluate(
        userLat: Double,
        userLon: Double,
        home: HomeAddressConfig,
        shelters: List<ShelterPoint>,
        cycloneTrack: CycloneTrackState,
        hasSevereNavicAdvisory: Boolean,
        isAlarmStoppedAtSafeZone: Boolean,
        nextWarningInSeconds: Int,
        alarmPulseCount: Int,
        alertsEnabled: Boolean = true,
    ): SafetyAlertState {
        val distHomeMeters = if (home.isConfigured) {
            GeoMath.distanceMeters(userLat, userLon, home.lat, home.lon)
        } else {
            Double.MAX_VALUE
        }

        val openShelters = shelters.filter { it.isOpenNow }
        val nearestOpen = openShelters.minByOrNull {
            GeoMath.distanceMeters(userLat, userLon, it.lat, it.lon)
        }
        val distShelterMeters = nearestOpen?.let {
            GeoMath.distanceMeters(userLat, userLon, it.lat, it.lon)
        } ?: Double.MAX_VALUE

        val safeZoneMatch = when {
            home.isConfigured && distHomeMeters <= GeoMath.SAFE_ARRIVAL_RADIUS_METERS ->
                SafeZoneMatch.HOME
            nearestOpen != null && distShelterMeters <= GeoMath.SAFE_ARRIVAL_RADIUS_METERS ->
                SafeZoneMatch.SHELTER
            else -> SafeZoneMatch.NONE
        }

        val matchedName = when (safeZoneMatch) {
            SafeZoneMatch.HOME -> home.label
            SafeZoneMatch.SHELTER -> nearestOpen?.name
            SafeZoneMatch.NONE -> null
        }

        val distFromCycloneEyeKm = GeoMath.distanceKm(
            userLat,
            userLon,
            cycloneTrack.eyeLat,
            cycloneTrack.eyeLon,
        )
        val inCycloneCone = distFromCycloneEyeKm <= cycloneTrack.dangerRadiusKm
        val isInDangerZone = alertsEnabled && (inCycloneCone || hasSevereNavicAdvisory)
        val isWarningActive = isInDangerZone && safeZoneMatch == SafeZoneMatch.NONE

        return SafetyAlertState(
            isInDangerZone = isInDangerZone,
            isWarningActive = isWarningActive,
            safeZoneMatch = safeZoneMatch,
            matchedPlaceName = matchedName,
            distanceToHomeMeters = distHomeMeters,
            distanceToNearestShelterMeters = distShelterMeters,
            nearestOpenShelter = nearestOpen,
            isAlarmStoppedAtSafeZone = if (safeZoneMatch != SafeZoneMatch.NONE) isAlarmStoppedAtSafeZone else false,
            nextWarningInSeconds = nextWarningInSeconds,
            alarmPulseCount = alarmPulseCount,
        )
    }
}
