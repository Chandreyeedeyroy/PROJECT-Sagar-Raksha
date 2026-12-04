package com.example.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

data class LiveDeviceSensorsState(
    val compassHeadingDeg: Float,
    val hasHardwareCompass: Boolean,
    val barometerHpa: Float?,
)

@Composable
fun rememberLiveSensorTelemetry(fallbackBearingDeg: Float): LiveDeviceSensorsState {
    val context = LocalContext.current
    var headingDeg by remember { mutableFloatStateOf(fallbackBearingDeg) }
    var hasCompass by remember { mutableStateOf(false) }
    var barometerHpa by remember { mutableStateOf<Float?>(null) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val pressureSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_PRESSURE)

        val accelReading = FloatArray(3)
        val magReading = FloatArray(3)
        var hasAccel = false
        var hasMag = false
        val rotationMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientationAngles)
                        val deg = ((Math.toDegrees(orientationAngles[0].toDouble()) + 360.0) % 360.0).toFloat()
                        headingDeg = deg
                        hasCompass = true
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, accelReading, 0, 3)
                        hasAccel = true
                        if (hasMag && rotationSensor == null) {
                            if (SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magReading)) {
                                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                                headingDeg = ((Math.toDegrees(orientationAngles[0].toDouble()) + 360.0) % 360.0).toFloat()
                                hasCompass = true
                            }
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, magReading, 0, 3)
                        hasMag = true
                        if (hasAccel && rotationSensor == null) {
                            if (SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magReading)) {
                                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                                headingDeg = ((Math.toDegrees(orientationAngles[0].toDouble()) + 360.0) % 360.0).toFloat()
                                hasCompass = true
                            }
                        }
                    }
                    Sensor.TYPE_PRESSURE -> {
                        barometerHpa = event.values.firstOrNull()
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (sensorManager != null) {
            if (rotationSensor != null) {
                sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
            } else {
                accelSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
                magSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
            }
            pressureSensor?.let {
                sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_NORMAL)
            }
        }

        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    return LiveDeviceSensorsState(
        compassHeadingDeg = if (hasCompass) headingDeg else fallbackBearingDeg,
        hasHardwareCompass = hasCompass,
        barometerHpa = barometerHpa,
    )
}

/**
 * Hardware camera LED torch Morse SOS (... --- ...) strobe controller.
 * Uses CameraManager.setTorchMode (requires zero CAMERA runtime permission).
 */
class SosTorchController(context: Context) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val torchCameraId: String? = runCatching {
        cameraManager?.cameraIdList?.firstOrNull { id ->
            val chars = cameraManager.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        } ?: cameraManager?.cameraIdList?.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrNull()

    private var strobeJob: Job? = null

    val hasHardwareTorch: Boolean get() = torchCameraId != null

    fun setStrobeActive(scope: CoroutineScope, active: Boolean) {
        strobeJob?.cancel()
        strobeJob = null
        if (!active) {
            setTorch(false)
            return
        }
        if (torchCameraId == null) return

        // International Morse SOS: dot=180ms, dash=540ms, intra-gap=180ms, char-gap=450ms, word-gap=1200ms
        val pattern = listOf(
            // S (...)
            true to 180L, false to 180L, true to 180L, false to 180L, true to 180L, false to 450L,
            // O (---)
            true to 540L, false to 180L, true to 540L, false to 180L, true to 540L, false to 450L,
            // S (...)
            true to 180L, false to 180L, true to 180L, false to 180L, true to 180L, false to 1200L,
        )

        strobeJob = scope.launch(Dispatchers.Default) {
            try {
                while (isActive) {
                    for ((on, ms) in pattern) {
                        if (!isActive) break
                        setTorch(on)
                        delay(ms)
                    }
                }
            } finally {
                setTorch(false)
            }
        }
    }

    private fun setTorch(enabled: Boolean) {
        val id = torchCameraId ?: return
        runCatching {
            cameraManager?.setTorchMode(id, enabled)
        }
    }
}

data class LunarTideEstimate(
    val phaseName: String,
    val surgeRiskLabel: String,
    val illuminationPercent: Int,
    val tidalAmplitudeFactor: Double,
)

data class NauticalPassageEstimate(
    val etaMinutes: Int,
    val estimatedFuelLiters: Double,
    val recommendedReserveLiters: Double,
    val safeMarginOk: Boolean,
)

object MarineAstronomicalEngine {
    // Reference New Moon epoch: Jan 6, 2000 18:14 UTC
    private const val NEW_MOON_EPOCH_MS = 947182440000L
    private const val SYNODIC_MONTH_DAYS = 29.53058867

    fun estimateLunarTide(timestampMs: Long = System.currentTimeMillis()): LunarTideEstimate {
        val daysSince = (timestampMs - NEW_MOON_EPOCH_MS) / 86_400_000.0
        val cyclePos = ((daysSince % SYNODIC_MONTH_DAYS) + SYNODIC_MONTH_DAYS) % SYNODIC_MONTH_DAYS
        val phaseFraction = cyclePos / SYNODIC_MONTH_DAYS
        val illum = ((1.0 - cos(2.0 * PI * phaseFraction)) / 2.0 * 100.0).roundToInt().coerceIn(0, 100)

        val phaseName = when {
            phaseFraction < 0.06 || phaseFraction >= 0.94 -> "New Moon"
            phaseFraction < 0.19 -> "Waxing Crescent"
            phaseFraction < 0.31 -> "First Quarter"
            phaseFraction < 0.44 -> "Waxing Gibbous"
            phaseFraction < 0.56 -> "Full Moon"
            phaseFraction < 0.69 -> "Waning Gibbous"
            phaseFraction < 0.81 -> "Last Quarter"
            else -> "Waning Crescent"
        }

        // Spring tides occur near New Moon (0.0 / 1.0) and Full Moon (0.5)
        val springProximity = kotlin.math.abs(cos(2.0 * PI * phaseFraction))
        val tideFactor = 0.85 + 0.45 * springProximity
        val surgeLabel = when {
            springProximity >= 0.82 -> "SPRING TIDE (High Coastal Surge Risk)"
            springProximity >= 0.45 -> "MODERATE TIDE AMPLITUDE"
            else -> "NEAP TIDE (Lower Astronomical Tide)"
        }

        return LunarTideEstimate(
            phaseName = phaseName,
            surgeRiskLabel = surgeLabel,
            illuminationPercent = illum,
            tidalAmplitudeFactor = tideFactor,
        )
    }

    fun relativeTurnInstruction(currentHeadingDeg: Double, targetBearingDeg: Double): String {
        val diff = ((targetBearingDeg - currentHeadingDeg + 540.0) % 360.0) - 180.0
        val absDiff = kotlin.math.abs(diff).roundToInt()
        return when {
            absDiff <= 8 -> "ON COURSE (${targetBearingDeg.roundToInt()}°)"
            diff > 0 -> "TURN +$absDiff° RIGHT (STARBOARD)"
            else -> "TURN -$absDiff° LEFT (PORT)"
        }
    }

    fun estimatePassage(
        distanceKm: Double,
        speedKnots: Double,
        fuelBurnLitersPerHour: Double,
        availableFuelLiters: Double,
        waveHeightM: Double,
    ): NauticalPassageEstimate {
        val effectiveKnots = speedKnots.coerceAtLeast(3.0)
        // Heavy swell reduces net ground speed
        val swellPenalty = (1.0 - (waveHeightM * 0.06).coerceAtMost(0.35)).coerceAtLeast(0.65)
        val netSpeedKmh = effectiveKnots * 1.852 * swellPenalty
        val hours = (distanceKm / netSpeedKmh.coerceAtLeast(1.0))
        val etaMin = maxOf(1, (hours * 60.0).roundToInt())
        val baseFuel = hours * fuelBurnLitersPerHour.coerceAtLeast(1.0)
        val withReserve = baseFuel * 1.30 // 30% storm reserve margin
        return NauticalPassageEstimate(
            etaMinutes = etaMin,
            estimatedFuelLiters = baseFuel,
            recommendedReserveLiters = withReserve,
            safeMarginOk = availableFuelLiters >= withReserve,
        )
    }
}
