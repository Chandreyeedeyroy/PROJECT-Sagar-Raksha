package com.example.data

import android.content.Context
import android.location.Geocoder
import android.os.Build
import com.example.model.FacilityCategory
import com.example.model.GeoMath
import com.example.model.GeoPoint
import com.example.model.ShelterPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.roundToInt

class ShelterAndRouteRepository {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(9, TimeUnit.SECONDS)
        .build()

    /**
     * Resolves ANY location across India (city, town, suburb, village, district, landmark, street, or 6-digit PIN)
     * via OpenStreetMap Nominatim restricted to India (`countrycodes=in`) with Android Geocoder fallback.
     */
    suspend fun geocodeIndiaLocationsOnline(
        context: Context,
        rawQuery: String,
        landmarkOrStreet: String = "",
    ): List<IndiaLocationHub> = withContext(Dispatchers.IO) {
        val cleanArea = rawQuery.trim()
        val cleanStreet = landmarkOrStreet.trim()
        val combinedQuery = listOf(cleanStreet, cleanArea)
            .filter { it.isNotBlank() }
            .joinToString(", ")
        if (combinedQuery.length < 2) return@withContext emptyList()

        val nominatimCombined = runCatching {
            queryNominatimIndia(combinedQuery, isStreetOrLandmark = cleanStreet.isNotBlank())
        }.getOrDefault(emptyList())
        if (nominatimCombined.isNotEmpty()) {
            return@withContext nominatimCombined
        }

        val geocoderCombined = runCatching {
            queryPlatformGeocoderIndia(context, combinedQuery)
        }.getOrDefault(emptyList())
        if (geocoderCombined.isNotEmpty()) {
            return@withContext geocoderCombined
        }

        if (cleanStreet.isNotBlank() && cleanArea.isNotBlank()) {
            val nominatimArea = runCatching {
                queryNominatimIndia(cleanArea, isStreetOrLandmark = false)
            }.getOrDefault(emptyList())
            if (nominatimArea.isNotEmpty()) {
                return@withContext nominatimArea
            }
            return@withContext runCatching {
                queryPlatformGeocoderIndia(context, cleanArea)
            }.getOrDefault(emptyList())
        }

        emptyList()
    }

    private fun queryNominatimIndia(
        query: String,
        isStreetOrLandmark: Boolean = false,
    ): List<IndiaLocationHub> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&addressdetails=1&countrycodes=in&limit=8&q=$encoded"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "SagarRakshaSafety/1.0")
            .header("Accept-Language", "en-IN,en")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val body = response.body?.string() ?: return emptyList()
            val arr = JSONArray(body)
            val list = mutableListOf<IndiaLocationHub>()
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val lat = item.optString("lat").toDoubleOrNull() ?: continue
                val lon = item.optString("lon").toDoubleOrNull() ?: continue
                if (lat !in 6.0..37.5 || lon !in 68.0..98.0) continue

                val address = item.optJSONObject("address")
                val state = address?.optString("state")
                    ?.takeIf { it.isNotBlank() }
                    ?: address?.optString("region")
                        ?.takeIf { it.isNotBlank() }
                    ?: "India"

                val roadOrAmenity = address?.optString("road")?.takeIf { it.isNotBlank() }
                    ?: address?.optString("pedestrian")?.takeIf { it.isNotBlank() }
                    ?: address?.optString("amenity")?.takeIf { it.isNotBlank() }
                val locality = address?.optString("city")?.takeIf { it.isNotBlank() }
                    ?: address?.optString("town")?.takeIf { it.isNotBlank() }
                    ?: address?.optString("village")?.takeIf { it.isNotBlank() }
                    ?: address?.optString("suburb")?.takeIf { it.isNotBlank() }
                    ?: address?.optString("state_district")?.takeIf { it.isNotBlank() }

                val rawName = item.optString("name").takeIf { it.isNotBlank() }
                    ?: roadOrAmenity
                    ?: locality
                    ?: query
                val primaryName = if (
                    isStreetOrLandmark &&
                    !locality.isNullOrBlank() &&
                    !rawName.contains(locality, ignoreCase = true)
                ) {
                    "$rawName, $locality"
                } else {
                    rawName
                }

                val districtOrSuburb = listOfNotNull(
                    roadOrAmenity?.takeIf { !primaryName.contains(it, ignoreCase = true) },
                    address?.optString("neighbourhood")?.takeIf { it.isNotBlank() && !primaryName.contains(it, true) },
                    address?.optString("suburb")?.takeIf { it.isNotBlank() && !primaryName.contains(it, true) },
                    address?.optString("state_district")?.takeIf { it.isNotBlank() && !primaryName.contains(it, true) },
                    address?.optString("postcode")?.takeIf { it.isNotBlank() },
                ).distinct().joinToString(" • ")

                val displaySummary = districtOrSuburb.ifBlank {
                    item.optString("display_name")
                        .split(",")
                        .drop(1)
                        .take(3)
                        .joinToString(",") { it.trim() }
                        .ifBlank { "India Live Geocode" }
                }

                list.add(
                    IndiaLocationHub(
                        id = "nom_${item.optLong("place_id", i.toLong())}_${(lat * 1000).roundToInt()}",
                        name = primaryName,
                        state = state,
                        lat = lat,
                        lon = lon,
                        regionTag = if (isStreetOrLandmark || roadOrAmenity != null) "Street / Landmark" else "Live India",
                        nearbyLandmark = displaySummary,
                        isCoastal = false,
                    )
                )
            }
            return list.distinctBy { "${it.name.lowercase(Locale.US)}_${(it.lat * 400).roundToInt()}_${(it.lon * 400).roundToInt()}" }
        }
    }

    private suspend fun queryPlatformGeocoderIndia(
        context: Context,
        query: String,
    ): List<IndiaLocationHub> {
        if (!Geocoder.isPresent()) return emptyList()
        val geocoder = Geocoder(context, Locale("en", "IN"))
        val fullQuery = if (query.contains("india", ignoreCase = true)) query else "$query, India"

        val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    geocoder.getFromLocationName(fullQuery, 6, 6.0, 68.0, 37.5, 98.0) { list ->
                        if (cont.isActive) cont.resume(list)
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(emptyList())
                }
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                geocoder.getFromLocationName(fullQuery, 6, 6.0, 68.0, 37.5, 98.0).orEmpty()
            }.getOrDefault(emptyList())
        }

        return addresses.mapIndexedNotNull { idx, addr ->
            val lat = addr.latitude
            val lon = addr.longitude
            if (lat !in 6.0..37.5 || lon !in 68.0..98.0) return@mapIndexedNotNull null
            val name = addr.locality
                ?: addr.subLocality
                ?: addr.subAdminArea
                ?: addr.featureName
                ?: query
            val state = addr.adminArea ?: "India"
            val summary = listOfNotNull(addr.subAdminArea, addr.postalCode, addr.countryName)
                .distinct()
                .joinToString(", ")
                .ifBlank { "India Geocoder Match" }

            IndiaLocationHub(
                id = "geo_${idx}_${(lat * 1000).roundToInt()}",
                name = name,
                state = state,
                lat = lat,
                lon = lon,
                regionTag = "India Match",
                nearbyLandmark = summary,
                isCoastal = false,
            )
        }
    }

    suspend fun fetchNearbyShelters(
        anchorLat: Double,
        anchorLon: Double,
        userLat: Double,
        userLon: Double,
        isOnline: Boolean,
        placeNameOverride: String? = null,
        stateNameOverride: String? = null,
    ): List<ShelterPoint> = withContext(Dispatchers.IO) {
        val offlineGenerated = IndiaOfflineGazetteer.generateOfflineFacilitiesAround(
            centerLat = anchorLat,
            centerLon = anchorLon,
            userLat = userLat,
            userLon = userLon,
            placeNameOverride = placeNameOverride,
            stateNameOverride = stateNameOverride,
        )

        val overpassShelters = if (isOnline) {
            runCatching { queryOverpassShelters(anchorLat, anchorLon) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        // Only merge curated coastal shelters that are genuinely near the queried anchor (prevents Colaba/Mumbai from leaking into other cities)
        val nearbyCurated = CoastalSeedData.curatedCoastalShelters.filter { shelter ->
            GeoMath.distanceKm(anchorLat, anchorLon, shelter.lat, shelter.lon) <= 22.0
        }

        val combined = (overpassShelters + offlineGenerated + nearbyCurated)
            .distinctBy { "${it.name.lowercase(Locale.US)}_${(it.lat * 100).roundToInt()}" }
            .map { shelter ->
                val distKm = GeoMath.distanceKm(anchorLat, anchorLon, shelter.lat, shelter.lon)
                val etaMin = max(2, ((distKm / 26.0) * 60.0).roundToInt())
                shelter.copy(distanceKm = distKm, etaMinutes = etaMin)
            }
            .sortedWith(
                compareByDescending<ShelterPoint> { it.isOpenNow }
                    .thenBy { it.distanceKm }
            )

        combined
    }

    private fun queryOverpassShelters(lat: Double, lon: Double): List<ShelterPoint> {
        val south = lat - 0.14
        val west = lon - 0.14
        val north = lat + 0.14
        val east = lon + 0.14
        val bbox = "$south,$west,$north,$east"

        val query = """
            [out:json][timeout:10];
            (
              nwr["amenity"~"hospital|school|university|college"]($bbox);
              nwr["shelter_type"="cyclone_shelter"]($bbox);
              nwr["emergency"="shelter"]($bbox);
              nwr["amenity"="social_facility"]["social_facility"="shelter"]($bbox);
            );
            out center 25;
        """.trimIndent()

        val request = Request.Builder()
            .url("https://overpass-api.de/api/interpreter")
            .post(FormBody.Builder().add("data", query).build())
            .header("User-Agent", "SagarRakshaSafety/1.0")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val body = response.body?.string() ?: return emptyList()
            val root = JSONObject(body)
            val elements = root.optJSONArray("elements") ?: return emptyList()
            val results = mutableListOf<ShelterPoint>()
            val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

            for (i in 0 until elements.length()) {
                val el = elements.optJSONObject(i) ?: continue
                val tags = el.optJSONObject("tags") ?: continue
                val name = tags.optString("name").takeIf { it.isNotBlank() } ?: continue

                val center = el.optJSONObject("center")
                val elLat = center?.optDouble("lat") ?: el.optDouble("lat", Double.NaN)
                val elLon = center?.optDouble("lon") ?: el.optDouble("lon", Double.NaN)
                if (elLat.isNaN() || elLon.isNaN()) continue

                val amenity = tags.optString("amenity")
                val shelterType = tags.optString("shelter_type")
                val emergency = tags.optString("emergency")

                val category = when {
                    shelterType == "cyclone_shelter" || emergency == "shelter" || amenity == "social_facility" ->
                        FacilityCategory.CYCLONE_SHELTER
                    amenity == "hospital" -> FacilityCategory.HOSPITAL
                    amenity == "university" || amenity == "college" -> FacilityCategory.UNIVERSITY
                    else -> FacilityCategory.SCHOOL
                }

                val openingHoursRaw = tags.optString("opening_hours")
                val isOpen = evaluateOpenStatus(category, openingHoursRaw, currentHour)
                val hoursLabel = when {
                    openingHoursRaw.isNotBlank() -> openingHoursRaw
                    category == FacilityCategory.HOSPITAL -> "24/7 Emergency"
                    category == FacilityCategory.CYCLONE_SHELTER -> "24/7 Shelter Open"
                    isOpen -> "Open Today (07:00–19:00)"
                    else -> "Closed Now (07:00–19:00)"
                }

                val street = tags.optString("addr:street").ifBlank { tags.optString("addr:city") }
                val address = street.ifBlank { "Verified OpenStreetMap Facility" }
                val landmark = tags.optString("addr:suburb")
                    .ifBlank { tags.optString("addr:district") }
                    .ifBlank { "Near $address" }

                results.add(
                    ShelterPoint(
                        id = "osm_${el.optLong("id")}",
                        name = name,
                        category = category,
                        lat = elLat,
                        lon = elLon,
                        address = address,
                        nearbyLandmark = landmark,
                        openHoursLabel = hoursLabel,
                        isOpenNow = isOpen,
                        capacity = when (category) {
                            FacilityCategory.CYCLONE_SHELTER -> 950
                            FacilityCategory.UNIVERSITY -> 1200
                            FacilityCategory.SCHOOL -> 500
                            FacilityCategory.HOSPITAL -> 280
                        },
                        phone = tags.optString("phone").ifBlank { "112" },
                        isFromOverpass = true,
                    )
                )
            }
            return results
        }
    }

    private fun evaluateOpenStatus(
        category: FacilityCategory,
        openingHours: String,
        currentHour: Int,
    ): Boolean {
        if (openingHours.contains("24/7", ignoreCase = true)) return true
        return when (category) {
            FacilityCategory.CYCLONE_SHELTER, FacilityCategory.HOSPITAL -> true
            FacilityCategory.SCHOOL, FacilityCategory.UNIVERSITY -> currentHour in 7..19
        }
    }

    suspend fun fetchRoutePolyline(
        fromLat: Double,
        fromLon: Double,
        toLat: Double,
        toLon: Double,
        isOnline: Boolean,
    ): List<GeoPoint> = withContext(Dispatchers.IO) {
        val offlineRoute = IndiaOfflineGazetteer.buildOfflineRouteWaypoints(fromLat, fromLon, toLat, toLon)
        if (!isOnline) return@withContext offlineRoute

        try {
            val url =
                "https://router.project-osrm.org/route/v1/driving/$fromLon,$fromLat;$toLon,$toLat?overview=full&geometries=geojson"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "SagarRakshaSafety/1.0")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext offlineRoute
                val json = JSONObject(response.body?.string() ?: return@withContext offlineRoute)
                val routes = json.optJSONArray("routes") ?: return@withContext offlineRoute
                if (routes.length() == 0) return@withContext offlineRoute
                val geometry = routes.getJSONObject(0).optJSONObject("geometry") ?: return@withContext offlineRoute
                val coords = geometry.optJSONArray("coordinates") ?: return@withContext offlineRoute
                val points = mutableListOf<GeoPoint>()
                for (i in 0 until coords.length()) {
                    val pair = coords.getJSONArray(i)
                    val lon = pair.getDouble(0)
                    val lat = pair.getDouble(1)
                    points.add(GeoPoint(lat, lon))
                }
                if (points.size >= 2) points else offlineRoute
            }
        } catch (_: Exception) {
            offlineRoute
        }
    }
}
