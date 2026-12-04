package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Sailing
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.GeoMath
import com.example.sensors.LiveDeviceSensorsState
import com.example.sensors.MarineAstronomicalEngine
import com.example.ui.MaritimeSafetyUiState
import com.example.ui.ProfileGateState
import com.example.ui.theme.BeaconAmber
import com.example.ui.theme.EmergencyFlareRed
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.RescueEmerald
import com.example.ui.theme.SignalCyan
import kotlinx.coroutines.delay
import java.util.Locale

private data class SurvivalProtocol(
    val title: String,
    val badge: String,
    val steps: List<String>,
)

private val OfflineSurvivalProtocols = listOf(
    SurvivalProtocol(
        title = "Cyclone Landfall & Storm Surge",
        badge = "SEA & COAST",
        steps = listOf(
            "Reach a reinforced Cyclone Shelter or high-ground inland structure at least 2 hours before peak winds.",
            "Stay inside during the brief 'Calm Eye' — violent winds reverse direction immediately after it passes.",
            "Avoid floodwater near downed power lines, submerged bridges, and river mouths during spring tide.",
            "Keep fresh water sealed and store phones in waterproof pouches on Battery Saver mode.",
        ),
    ),
    SurvivalProtocol(
        title = "Vessel Capsize / Man Overboard",
        badge = "MARITIME SAR",
        steps = listOf(
            "Do NOT swim away from a capsized hull unless fire or sinking is imminent — stay with floating wreckage.",
            "Keep life jackets buckled, cluster together (HELP posture) to conserve body heat, and tie gear with line.",
            "Flash SOS (... --- ...) using the hardware torch or screen flare toward passing vessels or aircraft.",
            "Hail Indian Coast Guard on VHF Channel 16 (156.8 MHz) or dial 1554 / 112 when signal returns.",
        ),
    ),
    SurvivalProtocol(
        title = "Hypothermia, Heatstroke & First Aid",
        badge = "MEDICAL",
        steps = listOf(
            "Never drink seawater — it accelerates kidney failure and fatal dehydration.",
            "For hypothermia: remove wet outer layers if sheltered, cover head/neck, and share dry warmth gradually.",
            "For trauma bleeding: apply firm continuous pressure with clean cloth above the wound for 10+ minutes.",
        ),
    ),
    SurvivalProtocol(
        title = "Inland Flash Flood & Earthquake",
        badge = "ALL-INDIA",
        steps = listOf(
            "Floods: 15 cm of fast water can sweep a person; 60 cm floats most vehicles. Move to upper floors/roofs.",
            "Earthquake: Drop, Cover under sturdy desk/lintel, Hold On until shaking stops, then move to open ground.",
            "Shut off main LPG gas valve and electrical breakers before evacuating.",
        ),
    ),
)

@Composable
fun SosBeaconOverlayDialog(
    onDismiss: () -> Unit,
) {
    var flashOn by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        while (true) {
            flashOn = !flashOn
            delay(380L)
        }
    }
    BackHandler { onDismiss() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (flashOn) EmergencyFlareRed else Color(0xFF050A12))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Text(
                    text = "SOS",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 84.sp),
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                )
                Text(
                    text = "• • •   — — —   • • •",
                    style = MonoMetricStyle.copy(fontSize = 24.sp),
                    color = Color.White,
                )
                Text(
                    text = "HIGH-VISIBILITY DISTRESS BEACON ACTIVE",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 200.dp, minHeight = 54.dp)
                        .testTag("stop_screen_beacon_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                    ),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("STOP BEACON", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun AdvancedTacticalToolsDialog(
    uiState: MaritimeSafetyUiState,
    sensors: LiveDeviceSensorsState,
    isTorchSosActive: Boolean,
    hasHardwareTorch: Boolean,
    onToggleTorchSos: (Boolean) -> Unit,
    onLaunchScreenBeacon: () -> Unit,
    onStartTripWatchdog: (vesselName: String, crewCount: Int, durationMinutes: Int) -> Unit,
    onMarkTripSafe: () -> Unit,
    onCancelTripWatchdog: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val profile = (uiState.profileGate as? ProfileGateState.Registered)?.profile
    val lunarTide = remember { MarineAstronomicalEngine.estimateLunarTide() }

    var vesselInput by remember(uiState.settings.vesselName) {
        mutableStateOf(uiState.settings.vesselName.ifBlank { "Vessel / Team 01" })
    }
    var crewInput by remember(uiState.settings.crewCount) {
        mutableIntStateOf(uiState.settings.crewCount.coerceIn(1, 50))
    }
    var selectedDurationMin by remember(uiState.settings.tripDurationMinutes) {
        mutableIntStateOf(uiState.settings.tripDurationMinutes)
    }

    var speedKnotsInput by remember {
        mutableStateOf(
            if (uiState.gnss.speedKnots >= 2.0) "%.1f".format(Locale.US, uiState.gnss.speedKnots) else "8.5"
        )
    }
    var fuelBurnInput by remember { mutableStateOf("6.0") }
    var availableFuelInput by remember { mutableStateOf("45.0") }
    var expandedProtocolIdx by remember { mutableIntStateOf(0) }

    val nearest = uiState.safetyAlert.nearestOpenShelter
    val targetDistKm = nearest?.distanceKm ?: 10.0
    val targetBearing = nearest?.let {
        GeoMath.bearingDegrees(uiState.gnss.lat, uiState.gnss.lon, it.lat, it.lon)
    } ?: 0.0
    val turnHint = MarineAstronomicalEngine.relativeTurnInstruction(
        currentHeadingDeg = sensors.compassHeadingDeg.toDouble(),
        targetBearingDeg = targetBearing,
    )

    val passage = MarineAstronomicalEngine.estimatePassage(
        distanceKm = targetDistKm,
        speedKnots = speedKnotsInput.toDoubleOrNull() ?: 8.0,
        fuelBurnLitersPerHour = fuelBurnInput.toDoubleOrNull() ?: 6.0,
        availableFuelLiters = availableFuelInput.toDoubleOrNull() ?: 40.0,
        waveHeightM = uiState.weather.waveHeightM,
    )

    val vhfMaydayScript = buildString {
        append("MAYDAY, MAYDAY, MAYDAY. This is $vesselInput (${profile?.fullName ?: "SagarRaksha"}).\n")
        append("Position: ${"%.4f".format(Locale.US, uiState.gnss.lat)} N, ${"%.4f".format(Locale.US, uiState.gnss.lon)} E.\n")
        append("Persons on board: $crewInput. Nearest shelter: ${nearest?.name ?: "Coastal Harbour"} (${"%.1f".format(Locale.US, targetDistKm)} km).\n")
        append("Request immediate Coast Guard / NDRF assistance. Over.")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tactical Tools & Survival Kit",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "100% Offline Sensors, Morse SOS, Fuel & Field Guide",
                            style = MaterialTheme.typography.bodySmall,
                            color = SignalCyan,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close tools")
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // 1. SOS Morse Flashlight & Visual Beacon
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.2.dp, EmergencyFlareRed.copy(alpha = 0.7f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "Distress Signaling (Hardware Torch & Screen Flare)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmergencyFlareRed,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Button(
                                        onClick = { onToggleTorchSos(!isTorchSosActive) },
                                        enabled = hasHardwareTorch,
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("torch_sos_btn"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isTorchSosActive) EmergencyFlareRed else MaterialTheme.colorScheme.primary,
                                            contentColor = Color.White,
                                        ),
                                    ) {
                                        Icon(
                                            imageVector = if (isTorchSosActive) Icons.Filled.FlashlightOff else Icons.Filled.FlashlightOn,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (!hasHardwareTorch) "No LED" else if (isTorchSosActive) "Stop Torch" else "SOS Torch",
                                            maxLines = 1,
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = onLaunchScreenBeacon,
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("screen_beacon_btn"),
                                        border = BorderStroke(1.dp, BeaconAmber),
                                    ) {
                                        Text("Screen Flare", color = BeaconAmber, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // 2. Live Compass, Turn Guidance & Tide/Barometer
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, SignalCyan.copy(alpha = 0.6f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Filled.Explore, contentDescription = null, tint = SignalCyan)
                                    Text(
                                        text = if (sensors.hasHardwareCompass) "Live Compass & Shelter Vector" else "GNSS Course & Tide Telemetry",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(
                                    text = "Heading: ${sensors.compassHeadingDeg.toInt()}° ${GeoMath.compassCardinal(sensors.compassHeadingDeg.toDouble())}  ->  $turnHint",
                                    style = MonoCaptionStyle,
                                    color = RescueEmerald,
                                    fontWeight = FontWeight.Bold,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Filled.Waves, contentDescription = null, tint = BeaconAmber, modifier = Modifier.size(16.dp))
                                            Text("${lunarTide.phaseName} (${lunarTide.illuminationPercent}%)", style = MaterialTheme.typography.labelMedium)
                                        }
                                        Text(lunarTide.surgeRiskLabel, style = MonoCaptionStyle, color = BeaconAmber)
                                    }
                                    val pressText = sensors.barometerHpa?.let { "${it.toInt()} hPa (Sensor)" }
                                        ?: "${uiState.weather.pressureHpa.toInt()} hPa (Marine)"
                                    Text(pressText, style = MonoCaptionStyle, color = SignalCyan)
                                }
                            }
                        }
                    }

                    // 3. Voyage / Trip Check-In Watchdog Timer
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (uiState.isTripOverdue) EmergencyFlareRed else RescueEmerald.copy(alpha = 0.65f),
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Filled.Timer, contentDescription = null, tint = RescueEmerald)
                                        Text(
                                            text = "Voyage Safety Check-In Timer",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    if (uiState.settings.tripCheckInDeadlineMs > 0L) {
                                        val mins = uiState.tripRemainingSeconds / 60L
                                        val secs = uiState.tripRemainingSeconds % 60L
                                        Text(
                                            text = if (uiState.isTripOverdue) "OVERDUE!" else "%02d:%02d".format(Locale.US, mins, secs),
                                            style = MonoCaptionStyle,
                                            color = if (uiState.isTripOverdue) EmergencyFlareRed else RescueEmerald,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = vesselInput,
                                    onValueChange = { vesselInput = it },
                                    label = { Text("Boat / Vessel / Team Name") },
                                    leadingIcon = { Icon(Icons.Filled.Sailing, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Crew / People Aboard: $crewInput", style = MaterialTheme.typography.labelLarge)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        IconButton(
                                            onClick = { if (crewInput > 1) crewInput-- },
                                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                                        ) {
                                            Icon(Icons.Filled.Remove, contentDescription = "Decrease crew")
                                        }
                                        IconButton(
                                            onClick = { if (crewInput < 50) crewInput++ },
                                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = "Increase crew")
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    listOf(30, 60, 120, 240).forEach { mins ->
                                        FilterChip(
                                            selected = selectedDurationMin == mins,
                                            onClick = { selectedDurationMin = mins },
                                            label = { Text(if (mins < 60) "${mins}m" else "${mins / 60}h") },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Button(
                                        onClick = {
                                            onStartTripWatchdog(vesselInput, crewInput, selectedDurationMin)
                                            Toast.makeText(context, "Check-in timer set for $selectedDurationMin min", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("start_trip_timer_btn"),
                                    ) {
                                        Text(if (uiState.settings.tripCheckInDeadlineMs > 0L) "Restart Timer" else "Start Watchdog")
                                    }
                                    if (uiState.settings.tripCheckInDeadlineMs > 0L) {
                                        OutlinedButton(
                                            onClick = onMarkTripSafe,
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = RescueEmerald, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("I'm Safe")
                                        }
                                        OutlinedButton(
                                            onClick = onCancelTripWatchdog,
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                        ) {
                                            Text("Stop")
                                        }
                                    }
                                }

                                val primaryPhone = profile?.emergencyContacts?.firstOrNull()?.phone.orEmpty()
                                if (primaryPhone.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            val tripNote = "TRIP CHECK-IN [$vesselInput, Crew: $crewInput]\n" +
                                                buildSosLocationPayload(profile, uiState.gnss, nearest)
                                            sendSmsSosToContact(context, primaryPhone, tripNote)
                                        },
                                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                                        border = BorderStroke(1.dp, BeaconAmber),
                                    ) {
                                        Icon(Icons.Filled.Sms, contentDescription = null, tint = BeaconAmber, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Send Position Check-In SMS to ${profile?.emergencyContacts?.firstOrNull()?.name}", color = BeaconAmber)
                                    }
                                }
                            }
                        }
                    }

                    // 4. Nautical Range & Fuel-to-Shelter Calculator
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.LocalGasStation, contentDescription = null, tint = SignalCyan)
                                    Text(
                                        text = "Fuel & Swell-Adjusted Return Calculator",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    OutlinedTextField(
                                        value = speedKnotsInput,
                                        onValueChange = { speedKnotsInput = it },
                                        label = { Text("Speed (kt)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = fuelBurnInput,
                                        onValueChange = { fuelBurnInput = it },
                                        label = { Text("Burn (L/h)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = availableFuelInput,
                                        onValueChange = { availableFuelInput = it },
                                        label = { Text("Tank (L)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Text(
                                    text = "Target: ${nearest?.name ?: "Shelter"} (${"%.1f".format(Locale.US, targetDistKm)} km) • ETA ${passage.etaMinutes} min • Fuel Need ${"%.1f".format(Locale.US, passage.recommendedReserveLiters)} L (incl. 30% storm reserve)",
                                    style = MonoCaptionStyle,
                                    color = if (passage.safeMarginOk) RescueEmerald else EmergencyFlareRed,
                                )
                            }
                        }
                    }

                    // 5. Auto-Populated VHF Channel 16 Mayday Script
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, EmergencyFlareRed.copy(alpha = 0.55f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "VHF Ch-16 Distress Radio Script (Auto-Filled)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmergencyFlareRed,
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        text = vhfMaydayScript,
                                        style = MonoCaptionStyle,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("VHF Mayday", vhfMaydayScript))
                                            Toast.makeText(context, "Distress script copied", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Copy Script")
                                    }
                                    Button(
                                        onClick = { dialPhoneNumber(context, "1554") },
                                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = EmergencyFlareRed, contentColor = Color.White),
                                    ) {
                                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Call 1554")
                                    }
                                }
                            }
                        }
                    }

                    // 6. Offline First-Aid & Survival Field Guide
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 4.dp),
                        ) {
                            Icon(Icons.Filled.HealthAndSafety, contentDescription = null, tint = RescueEmerald)
                            Text(
                                text = "Offline Disaster & Sea Survival Field Guide",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    itemsIndexed(OfflineSurvivalProtocols) { idx, protocol ->
                        val expanded = expandedProtocolIdx == idx
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedProtocolIdx = if (expanded) -1 else idx },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = protocol.badge,
                                            style = MonoCaptionStyle,
                                            color = SignalCyan,
                                        )
                                        Text(
                                            text = protocol.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Icon(
                                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = if (expanded) "Collapse" else "Expand",
                                    )
                                }
                                if (expanded) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    protocol.steps.forEachIndexed { stepIdx, step ->
                                        Text(
                                            text = "${stepIdx + 1}. $step",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
