package com.example

import com.example.alarm.RepeatingAlertController
import com.example.alarm.SafeZoneEvaluator
import com.example.data.CoastalSeedData
import com.example.data.CountryDialCodes
import com.example.data.IndiaOfflineGazetteer
import com.example.localization.LocalizedStrings
import com.example.model.AppLanguage
import com.example.model.GeoMath
import com.example.model.GeoPoint
import com.example.model.HomeAddressConfig
import com.example.model.SafeZoneMatch
import com.example.sensors.MarineAstronomicalEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SagarSafetyLogicTest {

    @Test
    fun offshorePosition_triggersWarningUntilSafe() {
        val home = HomeAddressConfig("Puri Home", 19.7983, 85.8249, true)
        val result = SafeZoneEvaluator.evaluate(
            userLat = 19.7000,
            userLon = 85.9500,
            home = home,
            shelters = CoastalSeedData.curatedCoastalShelters,
            cycloneTrack = CoastalSeedData.demoCycloneTrack,
            hasSevereNavicAdvisory = true,
            isAlarmStoppedAtSafeZone = false,
            nextWarningInSeconds = RepeatingAlertController.WARNING_REPEAT_INTERVAL_SECONDS,
            alarmPulseCount = 0,
        )
        assertTrue(result.isInDangerZone)
        assertTrue(result.isWarningActive)
        assertEquals(SafeZoneMatch.NONE, result.safeZoneMatch)
    }

    @Test
    fun matchingHomeCoordinates_silencesWarning() {
        val home = HomeAddressConfig("Puri Home", 19.7983, 85.8249, true)
        val result = SafeZoneEvaluator.evaluate(
            userLat = 19.7984,
            userLon = 85.8250,
            home = home,
            shelters = CoastalSeedData.curatedCoastalShelters,
            cycloneTrack = CoastalSeedData.demoCycloneTrack,
            hasSevereNavicAdvisory = true,
            isAlarmStoppedAtSafeZone = true,
            nextWarningInSeconds = 900,
            alarmPulseCount = 3,
        )
        assertEquals(SafeZoneMatch.HOME, result.safeZoneMatch)
        assertFalse(result.isWarningActive)
        assertTrue(result.isAlarmStoppedAtSafeZone)
    }

    @Test
    fun matchingOpenShelterCoordinates_silencesWarning() {
        val home = HomeAddressConfig("Puri Home", 19.7983, 85.8249, true)
        val shelter = CoastalSeedData.curatedCoastalShelters.first()
        val result = SafeZoneEvaluator.evaluate(
            userLat = shelter.lat,
            userLon = shelter.lon,
            home = home,
            shelters = CoastalSeedData.curatedCoastalShelters,
            cycloneTrack = CoastalSeedData.demoCycloneTrack,
            hasSevereNavicAdvisory = true,
            isAlarmStoppedAtSafeZone = true,
            nextWarningInSeconds = 900,
            alarmPulseCount = 5,
        )
        assertEquals(SafeZoneMatch.SHELTER, result.safeZoneMatch)
        assertFalse(result.isWarningActive)
        assertTrue(result.isAlarmStoppedAtSafeZone)
    }

    @Test
    fun warningRepeatInterval_isAtLeast15Minutes() {
        assertTrue(RepeatingAlertController.WARNING_REPEAT_INTERVAL_SECONDS >= 900)
    }

    @Test
    fun allSixLanguages_haveExactShelterWarningPhraseAndNoExtraText() {
        assertEquals("Please reach to nearby safe shelter", LocalizedStrings.get(AppLanguage.EN).spokenWarningPrefix)
        AppLanguage.entries.forEach { lang ->
            val strings = LocalizedStrings.get(lang)
            assertTrue(strings.appTitle.isNotBlank())
            assertTrue(strings.dangerAlarmTitle.isNotBlank())
            assertTrue(strings.spokenWarningPrefix.isNotBlank())
            assertFalse(strings.spokenWarningPrefix.contains("km", ignoreCase = true))
        }
    }

    @Test
    fun allIndiaOfflineGazetteer_searchesAcrossIndiaAndBuildsSheltersWithLandmarks() {
        val delhi = IndiaOfflineGazetteer.searchLocations("Delhi")
        val mumbai = IndiaOfflineGazetteer.searchLocations("Mumbai")
        val bengaluru = IndiaOfflineGazetteer.searchLocations("Bengaluru")
        val thane = IndiaOfflineGazetteer.searchLocations("Thane")
        val andheri = IndiaOfflineGazetteer.searchLocations("Andheri")
        val cuttack = IndiaOfflineGazetteer.searchLocations("Cuttack")
        assertTrue(delhi.isNotEmpty())
        assertTrue(mumbai.isNotEmpty())
        assertTrue(bengaluru.isNotEmpty())
        assertEquals("Thane", thane.first().name)
        assertTrue(andheri.first().name.contains("Andheri"))
        assertEquals("Cuttack", cuttack.first().name)

        // Searching an arbitrary place near Mumbai (e.g. Vasai / Custom Sector) must keep its exact coordinates and name
        val customFacilities = IndiaOfflineGazetteer.generateOfflineFacilitiesAround(
            centerLat = 19.3919,
            centerLon = 72.8397,
            userLat = 19.0760,
            userLon = 72.8777,
            placeNameOverride = "Vasai-Virar, Maharashtra",
            stateNameOverride = "Maharashtra",
        )
        assertEquals(4, customFacilities.size)
        customFacilities.forEach { facility ->
            assertTrue(facility.address.isNotBlank())
            assertTrue(facility.nearbyLandmark.isNotBlank())
            assertTrue(facility.name.contains("Vasai-Virar"))
            assertFalse(facility.name.contains("Colaba"))
        }

        // Landmark / street name combined with city works even offline
        val streetMatches = IndiaOfflineGazetteer.searchLocationsWithLandmark("Kolkata", "Park Street")
        assertTrue(streetMatches.isNotEmpty())
        assertTrue(streetMatches.first().name.contains("Park Street"))
        assertTrue(streetMatches.first().name.contains("Kolkata"))

        val routeDist = GeoMath.polylineDistanceKm(
            IndiaOfflineGazetteer.buildOfflineRouteWaypoints(22.55, 88.35, 22.58, 88.38)
        )
        assertTrue(routeDist > 3.0)
    }

    @Test
    fun worldwideCountryDialCodes_formatsAndValidatesE164() {
        assertTrue(CountryDialCodes.allCountries.size > 150)
        assertTrue(CountryDialCodes.search("Japan").any { it.dialCode == "+81" })
        assertTrue(CountryDialCodes.search("United Kingdom").any { it.dialCode == "+44" })

        val e164India = CountryDialCodes.formatE164("+91", "098765 43210")
        assertEquals("+919876543210", e164India)
        assertTrue(CountryDialCodes.isValidInternationalPhone(e164India))

        val e164US = CountryDialCodes.formatE164("+1", "415-555-2671")
        assertEquals("+14155552671", e164US)
        assertTrue(CountryDialCodes.isValidInternationalPhone(e164US))
        assertFalse(CountryDialCodes.isValidInternationalPhone("+9112"))
    }

    @Test
    fun drillModeOff_keepsStandbyWithoutTriggeringDangerAlarm() {
        val home = HomeAddressConfig("Puri Home", 19.7983, 85.8249, true)
        val result = SafeZoneEvaluator.evaluate(
            userLat = 19.7000,
            userLon = 85.9500,
            home = home,
            shelters = CoastalSeedData.curatedCoastalShelters,
            cycloneTrack = CoastalSeedData.demoCycloneTrack,
            hasSevereNavicAdvisory = true,
            isAlarmStoppedAtSafeZone = false,
            nextWarningInSeconds = RepeatingAlertController.WARNING_REPEAT_INTERVAL_SECONDS,
            alarmPulseCount = 0,
            alertsEnabled = false,
        )
        assertFalse(result.isInDangerZone)
        assertFalse(result.isWarningActive)
        assertTrue(result.distanceToNearestShelterMeters > 0.0)
    }

    @Test
    fun marineAstronomicalEngine_computesTideHeadingAndFuelEstimate() {
        val tide = MarineAstronomicalEngine.estimateLunarTide(1735689600000L)
        assertTrue(tide.phaseName.isNotBlank())
        assertTrue(tide.illuminationPercent in 0..100)

        assertTrue(MarineAstronomicalEngine.relativeTurnInstruction(10.0, 35.0).contains("RIGHT"))
        assertTrue(MarineAstronomicalEngine.relativeTurnInstruction(35.0, 10.0).contains("LEFT"))
        assertTrue(MarineAstronomicalEngine.relativeTurnInstruction(90.0, 92.0).contains("ON COURSE"))

        val passage = MarineAstronomicalEngine.estimatePassage(
            distanceKm = 20.0,
            speedKnots = 10.0,
            fuelBurnLitersPerHour = 5.0,
            availableFuelLiters = 30.0,
            waveHeightM = 2.0,
        )
        assertTrue(passage.etaMinutes > 0)
        assertTrue(passage.recommendedReserveLiters > passage.estimatedFuelLiters)
        assertTrue(passage.safeMarginOk)
    }
}
