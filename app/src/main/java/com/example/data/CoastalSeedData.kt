package com.example.data

import com.example.model.AlertSeverity
import com.example.model.CycloneTrackPoint
import com.example.model.CycloneTrackState
import com.example.model.EvacuationVehicle
import com.example.model.FacilityCategory
import com.example.model.HomeAddressConfig
import com.example.model.NavicAlertMessage
import com.example.model.ShelterPoint
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

object CoastalSeedData {

    val indiaLocationPresets: List<HomeAddressConfig> = listOf(
        HomeAddressConfig("Puri, Odisha", 19.7983, 85.8249, true),
        HomeAddressConfig("Mumbai, Maharashtra", 19.0760, 72.8777, true),
        HomeAddressConfig("Chennai, Tamil Nadu", 13.0827, 80.2707, true),
        HomeAddressConfig("Kolkata, West Bengal", 22.5726, 88.3639, true),
        HomeAddressConfig("New Delhi, Delhi", 28.6139, 77.2090, true),
        HomeAddressConfig("Bengaluru, Karnataka", 12.9716, 77.5946, true),
        HomeAddressConfig("Visakhapatnam, Andhra Pradesh", 17.6945, 83.2994, true),
        HomeAddressConfig("Kochi, Kerala", 9.9312, 76.2673, true),
    )

    val demoCycloneTrack: CycloneTrackState = CycloneTrackState(
        stormName = "Cyclonic Storm VAYU-SHAKTI (Demo)",
        basin = "Bay of Bengal / India",
        category = "Severe Cyclonic Storm (Cat 2)",
        eyeLat = 19.38,
        eyeLon = 86.28,
        dangerRadiusKm = 135.0,
        movementText = "NNW at 16 km/h toward Eastern India",
        maxSustainedWindKmh = 115,
        trackPoints = listOf(
            CycloneTrackPoint("-24h", 16.85, 88.40, 75, 996, 35.0, "Deep Depression"),
            CycloneTrackPoint("-12h", 18.10, 87.35, 95, 988, 45.0, "Cyclonic Storm"),
            CycloneTrackPoint("NOW", 19.38, 86.28, 115, 978, 55.0, "Severe Cyclone", isCurrentEye = true),
            CycloneTrackPoint("+12h", 20.02, 85.72, 105, 982, 70.0, "Landfall Sector"),
            CycloneTrackPoint("+24h", 20.85, 85.15, 70, 992, 95.0, "Inland Depression"),
            CycloneTrackPoint("+36h", 21.60, 84.70, 45, 998, 120.0, "Weakening Low"),
        ),
    )

    val defaultNavicAlerts: List<NavicAlertMessage> = listOf(
        NavicAlertMessage(
            id = "NAVIC-IND-402",
            title = "RED WEATHER WARNING: Severe Storm Advisory",
            body = "All residents, travellers, and vessels at sea are advised to move immediately to your home or the nearest open safe shelter.",
            sector = "All-India NavIC Emergency Channel",
            windAdvisoryKnots = 62,
            waveSurgeMeters = 3.4,
            severity = AlertSeverity.SEVERE_WARNING,
            issuedTimeLabel = "NavIC Msg #402 • Live Broadcast",
        ),
        NavicAlertMessage(
            id = "NAVIC-IND-401",
            title = "Evacuation Corridor Active: NDRF & Ambulance Units",
            body = "GNSS-tracked rescue buses, coastal interceptors, and 108 medical units are active near open shelters.",
            sector = "National Emergency Grid",
            windAdvisoryKnots = 48,
            waveSurgeMeters = 2.6,
            severity = AlertSeverity.WATCH,
            issuedTimeLabel = "NavIC Msg #401 • Active",
        ),
    )

    val curatedCoastalShelters: List<ShelterPoint> = listOf(
        ShelterPoint(
            id = "seed_puri_cyclone_1",
            name = "Pentakota Multipurpose Cyclone Shelter",
            category = FacilityCategory.CYCLONE_SHELTER,
            lat = 19.7998,
            lon = 85.8394,
            address = "Pentakota Marine Drive, Puri, Odisha",
            nearbyLandmark = "Near Sea Beach Police Station & Lighthouse Road",
            openHoursLabel = "24/7 Emergency Open",
            isOpenNow = true,
            capacity = 1200,
            phone = "1070",
        ),
        ShelterPoint(
            id = "seed_puri_hospital_1",
            name = "Puri District Headquarters Hospital",
            category = FacilityCategory.HOSPITAL,
            lat = 19.8112,
            lon = 85.8286,
            address = "Hospital Square, Grand Road, Puri, Odisha",
            nearbyLandmark = "Opposite Gundicha Temple Crossing",
            openHoursLabel = "24 Hours Trauma & ER",
            isOpenNow = true,
            capacity = 450,
            phone = "108",
        ),
        ShelterPoint(
            id = "seed_puri_school_1",
            name = "Puri Zilla School Relief Campus",
            category = FacilityCategory.SCHOOL,
            lat = 19.8104,
            lon = 85.8211,
            address = "Station Road, Puri, Odisha",
            nearbyLandmark = "200m West of Puri Railway Station",
            openHoursLabel = "Open 06:00–22:00 (Alert 24h)",
            isOpenNow = true,
            capacity = 650,
            phone = "06752-222014",
        ),
        ShelterPoint(
            id = "seed_puri_univ_1",
            name = "Sri Jagannath Sanskrit University Hall",
            category = FacilityCategory.UNIVERSITY,
            lat = 19.8257,
            lon = 85.8442,
            address = "Srivihar, Puri, Odisha",
            nearbyLandmark = "Near Balagandi High School & NH-316",
            openHoursLabel = "08:00–20:00 (Storm Shelter Open)",
            isOpenNow = isSchoolOrUniversityOpen(allowStormExtension = true),
            capacity = 1500,
            phone = "06752-251663",
        ),
        ShelterPoint(
            id = "seed_paradip_shelter_1",
            name = "Paradip Sandhakuda Cyclone Shelter",
            category = FacilityCategory.CYCLONE_SHELTER,
            lat = 20.2610,
            lon = 86.6705,
            address = "Sandhakuda Fishing Jetty, Paradip, Odisha",
            nearbyLandmark = "Adjacent to Paradip Fishing Harbour Gate 1",
            openHoursLabel = "24/7 Emergency Open",
            isOpenNow = true,
            capacity = 1400,
            phone = "1077",
        ),
        ShelterPoint(
            id = "seed_vizag_shelter_1",
            name = "Jalaripeta Coastal Cyclone Shelter",
            category = FacilityCategory.CYCLONE_SHELTER,
            lat = 17.7168,
            lon = 83.3315,
            address = "Beach Road, Visakhapatnam, Andhra Pradesh",
            nearbyLandmark = "Near RK Beach Submarine Museum",
            openHoursLabel = "24/7 Emergency Open",
            isOpenNow = true,
            capacity = 1000,
            phone = "1077",
        ),
        ShelterPoint(
            id = "seed_chennai_shelter_1",
            name = "Kasimedu Harbour Relief & Shelter Hub",
            category = FacilityCategory.CYCLONE_SHELTER,
            lat = 13.1268,
            lon = 80.2925,
            address = "Royapuram Fishing Harbour, Chennai, Tamil Nadu",
            nearbyLandmark = "Near Kasimedu Signal & Fish Market",
            openHoursLabel = "24/7 Emergency Open",
            isOpenNow = true,
            capacity = 1100,
            phone = "1070",
        ),
        ShelterPoint(
            id = "seed_mumbai_shelter_1",
            name = "Colaba Municipal Relief & Shelter Center",
            category = FacilityCategory.CYCLONE_SHELTER,
            lat = 18.9128,
            lon = 72.8288,
            address = "Sassoon Dock Road, Colaba, Mumbai, Maharashtra",
            nearbyLandmark = "Near Sassoon Dock Gate & Navy Nagar Bus Stop",
            openHoursLabel = "24/7 Emergency Open",
            isOpenNow = true,
            capacity = 1300,
            phone = "1916",
        ),
        ShelterPoint(
            id = "seed_delhi_shelter_1",
            name = "Connaught Place NDMC Disaster Relief Hub",
            category = FacilityCategory.CYCLONE_SHELTER,
            lat = 28.6289,
            lon = 77.2189,
            address = "Sansad Marg, New Delhi, Delhi",
            nearbyLandmark = "Near Palika Kendra & Patel Chowk Metro Gate 2",
            openHoursLabel = "24/7 Emergency Open",
            isOpenNow = true,
            capacity = 1600,
            phone = "1077",
        ),
        ShelterPoint(
            id = "seed_kolkata_shelter_1",
            name = "Esplanade Municipal Disaster Relief Campus",
            category = FacilityCategory.CYCLONE_SHELTER,
            lat = 22.5646,
            lon = 88.3522,
            address = "SN Banerjee Road, Kolkata, West Bengal",
            nearbyLandmark = "Opposite KMC Headquarters & New Market",
            openHoursLabel = "24/7 Emergency Open",
            isOpenNow = true,
            capacity = 1500,
            phone = "1070",
        ),
    )

    fun isSchoolOrUniversityOpen(allowStormExtension: Boolean = false): Boolean {
        if (allowStormExtension) return true
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return hour in 7..19
    }

    fun buildEvacuationVehicles(anchorLat: Double, anchorLon: Double, tick: Int): List<EvacuationVehicle> {
        val phase = (tick % 40) / 40.0
        val angle1 = phase * 2.0 * Math.PI
        val angle2 = ((tick + 14) % 40) / 40.0 * 2.0 * Math.PI
        val angle3 = ((tick + 27) % 40) / 40.0 * 2.0 * Math.PI

        return listOf(
            EvacuationVehicle(
                id = "evac_ndrf_1",
                callsign = "NDRF-RESCUE-04",
                unitType = "High-Clearance Evacuation Bus",
                lat = anchorLat + 0.011 * sin(angle1) + 0.008,
                lon = anchorLon - 0.009 * cos(angle1) - 0.006,
                speedKmh = 38,
                headingDeg = ((Math.toDegrees(angle1) + 90.0) % 360.0).toFloat(),
                assignedShelterName = "Nearest Open Shelter",
                statusText = "En route to emergency pickup",
                etaMinutes = 6 + ((1.0 - phase) * 5).toInt(),
            ),
            EvacuationVehicle(
                id = "evac_amb_108",
                callsign = "EMRI-108-RESCUE",
                unitType = "Emergency Trauma Ambulance",
                lat = anchorLat + 0.016 * cos(angle2) + 0.012,
                lon = anchorLon - 0.013 * sin(angle2) - 0.009,
                speedKmh = 46,
                headingDeg = ((Math.toDegrees(angle2) + 180.0) % 360.0).toFloat(),
                assignedShelterName = "District Trauma Hospital",
                statusText = "Active patrol near shelter route",
                etaMinutes = 4 + (tick % 5),
            ),
            EvacuationVehicle(
                id = "evac_sdrf_patrol",
                callsign = "SDRF-SAR-412",
                unitType = "Rapid Response Rescue Unit",
                lat = anchorLat - 0.018 + 0.007 * sin(angle3),
                lon = anchorLon + 0.022 + 0.008 * cos(angle3),
                speedKmh = 52,
                headingDeg = ((Math.toDegrees(angle3) + 45.0) % 360.0).toFloat(),
                assignedShelterName = "Regional Evacuation Corridor",
                statusText = "Guiding citizens to safe shelter",
                etaMinutes = 8,
            ),
        )
    }
}
