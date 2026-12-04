package com.example.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.model.GnssTelemetryState
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class GnssLocationTracker(private val context: Context) {

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @Suppress("MissingPermission")
    fun observeGnssTelemetry(permissionGranted: Boolean): Flow<GnssTelemetryState> = callbackFlow {
        if (!permissionGranted || !hasLocationPermission()) {
            trySend(
                GnssTelemetryState(
                    permissionGranted = false,
                    hasHardwareFix = false,
                    sourceLabel = "Location permission needed",
                    activeNavicAlerts = CoastalSeedData.defaultNavicAlerts,
                )
            )
            awaitClose { }
            return@callbackFlow
        }

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (locationManager == null) {
            trySend(
                GnssTelemetryState(
                    permissionGranted = true,
                    hasHardwareFix = false,
                    sourceLabel = "LocationManager unavailable",
                    activeNavicAlerts = CoastalSeedData.defaultNavicAlerts,
                )
            )
            awaitClose { }
            return@callbackFlow
        }

        var currentNavicCount = 0
        var currentTotalCount = 0
        var currentAvgCn0 = 0.0
        var latestLocation: Location? = runCatching {
            locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        }.getOrNull()

        fun emitState() {
            val loc = latestLocation
            if (loc != null) {
                val knots = loc.speed * 1.943844
                trySend(
                    GnssTelemetryState(
                        lat = loc.latitude,
                        lon = loc.longitude,
                        accuracyMeters = loc.accuracy,
                        speedKnots = knots,
                        bearingDeg = loc.bearing,
                        navicSatellites = currentNavicCount,
                        totalSatellites = currentTotalCount,
                        avgCn0DbHz = currentAvgCn0,
                        hasHardwareFix = true,
                        permissionGranted = true,
                        sourceLabel = if (currentNavicCount > 0) "NavIC + Multi-GNSS" else "Device GNSS",
                        lastUpdatedMs = System.currentTimeMillis(),
                        activeNavicAlerts = CoastalSeedData.defaultNavicAlerts,
                    )
                )
            } else {
                trySend(
                    GnssTelemetryState(
                        permissionGranted = true,
                        hasHardwareFix = false,
                        navicSatellites = currentNavicCount,
                        totalSatellites = currentTotalCount,
                        avgCn0DbHz = currentAvgCn0,
                        sourceLabel = "Acquiring GNSS Satellites...",
                        activeNavicAlerts = CoastalSeedData.defaultNavicAlerts,
                    )
                )
            }
        }

        emitState()

        val locationListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                latestLocation = location
                emitState()
            }

            @Deprecated("Deprecated in Android API")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }

        var lastStatusEmitMs = 0L
        var lastEmittedCn0 = 0.0
        val gnssCallback = object : GnssStatus.Callback() {
            override fun onSatelliteStatusChanged(status: GnssStatus) {
                var navic = 0
                var total = 0
                var cn0Sum = 0.0
                var cn0Count = 0
                for (i in 0 until status.satelliteCount) {
                    total++
                    if (status.getConstellationType(i) == GnssStatus.CONSTELLATION_IRNSS) {
                        navic++
                    }
                    val cn0 = status.getCn0DbHz(i)
                    if (cn0 > 0f) {
                        cn0Sum += cn0
                        cn0Count++
                    }
                }
                val newCn0 = if (cn0Count > 0) cn0Sum / cn0Count else 0.0
                val now = System.currentTimeMillis()
                val countsChanged = navic != currentNavicCount || total != currentTotalCount
                val cn0ChangedSignificantly = kotlin.math.abs(newCn0 - lastEmittedCn0) >= 1.5 && (now - lastStatusEmitMs) >= 3_000L
                currentNavicCount = navic
                currentTotalCount = total
                currentAvgCn0 = newCn0
                if (countsChanged || cn0ChangedSignificantly) {
                    lastEmittedCn0 = newCn0
                    lastStatusEmitMs = now
                    emitState()
                }
            }
        }

        runCatching {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    2500L,
                    5f,
                    locationListener,
                    Looper.getMainLooper(),
                )
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    5000L,
                    15f,
                    locationListener,
                    Looper.getMainLooper(),
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                locationManager.registerGnssStatusCallback(context.mainExecutor, gnssCallback)
            } else {
                @Suppress("DEPRECATION")
                locationManager.registerGnssStatusCallback(gnssCallback)
            }
        }

        awaitClose {
            runCatching {
                locationManager.removeUpdates(locationListener)
                locationManager.unregisterGnssStatusCallback(gnssCallback)
            }
        }
    }
}
