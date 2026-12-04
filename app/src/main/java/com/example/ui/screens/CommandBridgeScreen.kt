package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.localization.UiStrings
import com.example.model.AlertSeverity
import com.example.model.GeoMath
import com.example.model.SimulationScenario
import com.example.sensors.LiveDeviceSensorsState
import com.example.sensors.MarineAstronomicalEngine
import com.example.ui.MaritimeSafetyUiState
import com.example.ui.ProfileGateState
import com.example.ui.components.SimulationScenarioStrip
import com.example.ui.components.buildSosLocationPayload
import com.example.ui.components.shareGnssPositionChooser
import com.example.ui.theme.BeaconAmber
import com.example.ui.theme.EmergencyFlareRed
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.RescueEmerald
import com.example.ui.theme.SignalCyan
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CommandBridgeScreen(
    uiState: MaritimeSafetyUiState,
    strings: UiStrings,
    sensors: LiveDeviceSensorsState,
    isTorchSosActive: Boolean,
    onToggleTorchSos: (Boolean) -> Unit,
    onToggleDangerDrill: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onRouteToNearestShelter: () -> Unit,
    onOpenLargeMap: () -> Unit,
    onOpenSos: () -> Unit,
    onOpenTacticalTools: () -> Unit,
    onMarkTripSafe: () -> Unit,
    onSelectScenario: (SimulationScenario) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val profile = (uiState.profileGate as? ProfileGateState.Registered)?.profile
    val lunarTide = remember { MarineAstronomicalEngine.estimateLunarTide() }
    val checklistItems = remember {
        mutableStateListOf(
            "Life jackets & signal flare accessible",
            "NavIC / GNSS fix & VHF Ch-16 active",
            "Fresh water & 48h dry rations packed",
            "Home / emergency contact alerted",
        )
    }
    val checklistChecked = remember { mutableStateListOf(true, true, false, false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Explicit Testing / Danger Drill Mode Toggle (OFF by default)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.dp,
                    if (uiState.settings.dangerDrillEnabled) EmergencyFlareRed else MaterialTheme.colorScheme.outline,
                ),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Science,
                                contentDescription = null,
                                tint = if (uiState.settings.dangerDrillEnabled) EmergencyFlareRed else SignalCyan,
                                modifier = Modifier.size(20.dp),
                            )
                            Column {
                                Text(
                                    text = "Danger Drill Mode (Testing)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (uiState.settings.dangerDrillEnabled) {
                                        "ON — Simulated danger alerts & siren active"
                                    } else {
                                        "OFF — Standby for future live location alerts"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(
                            checked = uiState.settings.dangerDrillEnabled,
                            onCheckedChange = onToggleDangerDrill,
                            modifier = Modifier.testTag("danger_drill_switch"),
                        )
                    }

                    if (uiState.settings.dangerDrillEnabled) {
                        Spacer(modifier = Modifier.height(6.dp))
                        SimulationScenarioStrip(
                            strings = strings,
                            selectedScenario = uiState.settings.simulationScenario,
                            onSelectScenario = onSelectScenario,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // Active Voyage Check-In Watchdog Banner (shown whenever a check-in timer is running)
        if (uiState.settings.tripCheckInDeadlineMs > 0L) {
            item {
                val mins = uiState.tripRemainingSeconds / 60L
                val secs = uiState.tripRemainingSeconds % 60L
                val accent = if (uiState.isTripOverdue) EmergencyFlareRed else RescueEmerald
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.14f)),
                    border = BorderStroke(1.2.dp, accent),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Timer, contentDescription = null, tint = accent)
                            Column {
                                Text(
                                    text = if (uiState.isTripOverdue) {
                                        "CHECK-IN OVERDUE • ${uiState.settings.vesselName.ifBlank { "Trip" }}"
                                    } else {
                                        "Voyage Watchdog • ${"%02d:%02d".format(Locale.US, mins, secs)} left"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Crew: ${uiState.settings.crewCount} • Tap I'm Safe or open Tools",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onMarkTripSafe,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            border = BorderStroke(1.dp, accent),
                        ) {
                            Text("I'm Safe", color = accent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Hero NavIC & Vessel Telemetry Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_maritime_hero),
                        contentDescription = strings.navicLiveTitle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(214.dp),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(214.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xBB08131F),
                                        Color(0x6608131F),
                                        Color(0xEE08131F),
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(214.dp)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                color = SignalCyan.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, SignalCyan),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SatelliteAlt,
                                        contentDescription = null,
                                        tint = SignalCyan,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = uiState.gnss.sourceLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("refresh_bridge_btn"),
                            ) {
                                if (uiState.isRefreshing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = SignalCyan,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = strings.refreshAll,
                                        tint = Color.White,
                                    )
                                }
                            }
                        }

                        Column {
                            Text(
                                text = strings.navicLiveTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = SignalCyan,
                            )
                            Text(
                                text = "${"%.4f".format(Locale.US, uiState.gnss.lat)}° N, ${"%.4f".format(Locale.US, uiState.gnss.lon)}° E",
                                style = MonoMetricStyle,
                                color = Color.White,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                TelemetryMiniBadge(
                                    label = strings.navicLabel,
                                    value = "${uiState.gnss.navicSatellites} Sats",
                                )
                                TelemetryMiniBadge(
                                    label = strings.satellitesLabel,
                                    value = "${uiState.gnss.totalSatellites} Fix",
                                )
                                TelemetryMiniBadge(
                                    label = "Accuracy",
                                    value = "±${uiState.gnss.accuracyMeters.toInt()} m",
                                )
                                TelemetryMiniBadge(
                                    label = strings.speedKnots,
                                    value = "${"%.1f".format(Locale.US, uiState.gnss.speedKnots)} kt",
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Action Tactical Dock (Large Map, SOS, Tools & Torch, Nearest Route, Share GNSS)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onOpenLargeMap,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("bridge_open_large_map_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SignalCyan,
                            contentColor = Color.Black,
                        ),
                    ) {
                        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Large Map", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Button(
                        onClick = onOpenSos,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("bridge_sos_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmergencyFlareRed,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(Icons.Filled.Sos, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SOS Dispatch", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onOpenTacticalTools,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("bridge_open_tools_btn"),
                        border = BorderStroke(1.dp, SignalCyan),
                    ) {
                        Icon(Icons.Filled.Build, contentDescription = null, tint = SignalCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Survival Tools", color = SignalCyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onToggleTorchSos(!isTorchSosActive) },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("bridge_torch_sos_btn"),
                        border = BorderStroke(1.dp, if (isTorchSosActive) EmergencyFlareRed else BeaconAmber),
                    ) {
                        Icon(
                            imageVector = if (isTorchSosActive) Icons.Filled.FlashlightOff else Icons.Filled.FlashlightOn,
                            contentDescription = null,
                            tint = if (isTorchSosActive) EmergencyFlareRed else BeaconAmber,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isTorchSosActive) "Stop Torch" else "SOS Torch",
                            color = if (isTorchSosActive) EmergencyFlareRed else BeaconAmber,
                            maxLines = 1,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onRouteToNearestShelter,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("bridge_route_nearest_quick_btn"),
                        border = BorderStroke(1.dp, RescueEmerald),
                    ) {
                        Icon(Icons.Filled.Directions, contentDescription = null, tint = RescueEmerald, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.routeHere, color = RescueEmerald, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            val msg = buildSosLocationPayload(
                                profile = profile,
                                gnss = uiState.gnss,
                                nearestShelter = uiState.safetyAlert.nearestOpenShelter,
                            )
                            shareGnssPositionChooser(context, msg)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("bridge_share_gnss_btn"),
                        border = BorderStroke(1.dp, BeaconAmber),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, tint = BeaconAmber, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share GNSS", color = BeaconAmber, maxLines = 1)
                    }
                }
            }
        }

        // Live Compass Heading + Lunar Tide + Barometer Instrument Card
        item {
            val nearest = uiState.safetyAlert.nearestOpenShelter
            val targetBearing = nearest?.let {
                GeoMath.bearingDegrees(uiState.gnss.lat, uiState.gnss.lon, it.lat, it.lon)
            } ?: 0.0
            val turnHint = MarineAstronomicalEngine.relativeTurnInstruction(
                currentHeadingDeg = sensors.compassHeadingDeg.toDouble(),
                targetBearingDeg = targetBearing,
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SignalCyan.copy(alpha = 0.5f)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Explore, contentDescription = null, tint = SignalCyan, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (sensors.hasHardwareCompass) "Live Compass & Tide" else "Course & Astronomical Tide",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = "${sensors.compassHeadingDeg.toInt()}° ${GeoMath.compassCardinal(sensors.compassHeadingDeg.toDouble())}",
                            style = MonoCaptionStyle,
                            color = SignalCyan,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "To Nearest Shelter: $turnHint",
                        style = MonoCaptionStyle,
                        color = RescueEmerald,
                    )
                    Text(
                        text = "${lunarTide.phaseName} • ${lunarTide.surgeRiskLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = BeaconAmber,
                    )
                }
            }
        }

        // Sea-State Risk Index & NavIC Signal Instrument Card
        item {
            val cycloneDistKm = GeoMath.distanceKm(
                uiState.gnss.lat,
                uiState.gnss.lon,
                uiState.cycloneTrack.eyeLat,
                uiState.cycloneTrack.eyeLon,
            )
            val w = uiState.weather
            val (riskLabel, riskColor, riskAdvice) = when {
                cycloneDistKm <= uiState.cycloneTrack.dangerRadiusKm || w.windGustsKmh >= 75.0 || w.pressureHpa <= 992.0 ->
                    Triple("SEVERE CYCLONE RISK", EmergencyFlareRed, "Seek reinforced cyclone shelter or inland harbour immediately.")
                w.waveHeightM >= 2.5 || w.windGustsKmh >= 55.0 ->
                    Triple("HIGH SEA STATE", BeaconAmber, "Small craft advisory active — stay within harbour shelter range.")
                w.waveHeightM >= 1.4 || w.windGustsKmh >= 35.0 ->
                    Triple("MODERATE SWELL", SignalCyan, "Monitor NavIC L5 broadcasts every 15 minutes.")
                else ->
                    Triple("CALM / SAFE SEAS", RescueEmerald, "Favorable coastal navigation conditions.")
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, riskColor.copy(alpha = 0.65f)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = riskColor, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Sea-State Risk Index",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Surface(
                            color = riskColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = riskLabel,
                                style = MonoCaptionStyle,
                                color = riskColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Text(
                        text = riskAdvice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    val cn0 = uiState.gnss.avgCn0DbHz
                    val cn0Fraction = (cn0 / 50.0).toFloat().coerceIn(0.08f, 1f)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "NavIC / GNSS Signal (C/N0)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${"%.1f".format(Locale.US, cn0)} dB-Hz • Storm Eye ${cycloneDistKm.toInt()} km",
                            style = MonoCaptionStyle,
                            color = SignalCyan,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { cn0Fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (cn0 >= 30.0) RescueEmerald else BeaconAmber,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
            }
        }

        // Radar Scope + Bearing to Shelter / Cyclone
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    MaritimeRadarScope(
                        userLat = uiState.gnss.lat,
                        userLon = uiState.gnss.lon,
                        shelterLat = uiState.safetyAlert.nearestOpenShelter?.lat,
                        shelterLon = uiState.safetyAlert.nearestOpenShelter?.lon,
                        cycloneLat = uiState.cycloneTrack.eyeLat,
                        cycloneLon = uiState.cycloneTrack.eyeLon,
                        modifier = Modifier.size(114.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        val nearest = uiState.safetyAlert.nearestOpenShelter
                        val bearing = nearest?.let {
                            GeoMath.bearingDegrees(uiState.gnss.lat, uiState.gnss.lon, it.lat, it.lon)
                        } ?: 0.0
                        val cardinal = GeoMath.compassCardinal(bearing)
                        Text(
                            text = strings.distanceToShelter,
                            style = MaterialTheme.typography.labelMedium,
                            color = RescueEmerald,
                        )
                        Text(
                            text = nearest?.name ?: "Coastal Harbour",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${"%.1f".format(Locale.US, (nearest?.distanceKm ?: 0.0))} ${strings.kmSuffix} • ${bearing.toInt()}° $cardinal • ETA ${nearest?.etaMinutes ?: 0} ${strings.etaMinSuffix}",
                            style = MonoCaptionStyle,
                            color = SignalCyan,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onRouteToNearestShelter,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("bridge_route_nearest_btn"),
                        ) {
                            Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.routeHere)
                        }
                    }
                }
            }
        }

        // Offline Pre-Evacuation Safety Checklist
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val doneCount = checklistChecked.count { it }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Offline Emergency Readiness",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "$doneCount/${checklistItems.size} READY",
                            style = MonoCaptionStyle,
                            color = if (doneCount == checklistItems.size) RescueEmerald else BeaconAmber,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    checklistItems.forEachIndexed { idx, label ->
                        val checked = checklistChecked[idx]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { checklistChecked[idx] = !checked }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (checked) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = if (checked) "Completed" else "Pending",
                                tint = if (checked) RescueEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (checked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // NavIC Sea Warning Broadcasts
        item {
            Text(
                text = strings.navicBroadcastHeader,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        items(uiState.gnss.activeNavicAlerts, key = { it.id }) { alert ->
            val accent = if (alert.severity == AlertSeverity.SEVERE_WARNING) EmergencyFlareRed else BeaconAmber
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = accent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = alert.bandLabel,
                                style = MonoCaptionStyle,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Text(
                            text = alert.issuedTimeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = alert.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = alert.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${alert.sector} • Wind ${alert.windAdvisoryKnots} kt • Surge ${alert.waveSurgeMeters} m",
                        style = MonoCaptionStyle,
                        color = SignalCyan,
                    )
                }
            }
        }

        // Open-Meteo Marine Conditions Grid
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.weatherHeader,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    color = if (uiState.weather.isLiveFromApi) {
                        RescueEmerald.copy(alpha = 0.16f)
                    } else {
                        BeaconAmber.copy(alpha = 0.16f)
                    },
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = if (uiState.weather.isLiveFromApi) {
                            strings.liveWeatherBadge
                        } else {
                            strings.cachedWeatherBadge
                        },
                        style = MonoCaptionStyle,
                        color = if (uiState.weather.isLiveFromApi) RescueEmerald else BeaconAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        item {
            val w = uiState.weather
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WeatherMetricCard(
                        icon = Icons.Filled.Waves,
                        label = strings.waveHeight,
                        value = "${"%.1f".format(Locale.US, w.waveHeightM)} m",
                        accent = SignalCyan,
                        modifier = Modifier.weight(1f),
                    )
                    WeatherMetricCard(
                        icon = Icons.Filled.Air,
                        label = strings.windGusts,
                        value = "${w.windSpeedKmh.toInt()}/${w.windGustsKmh.toInt()} km/h",
                        accent = BeaconAmber,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WeatherMetricCard(
                        icon = Icons.Filled.CompassCalibration,
                        label = strings.pressure,
                        value = "${(sensors.barometerHpa?.toDouble() ?: w.pressureHpa).toInt()} hPa",
                        accent = EmergencyFlareRed,
                        modifier = Modifier.weight(1f),
                    )
                    WeatherMetricCard(
                        icon = Icons.Filled.Speed,
                        label = strings.oceanCurrent,
                        value = "${"%.1f".format(Locale.US, w.oceanCurrentKmh)} km/h",
                        accent = RescueEmerald,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryMiniBadge(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f),
        )
        Text(
            text = value,
            style = MonoCaptionStyle,
            color = Color.White,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun WeatherMetricCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MonoMetricStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun MaritimeRadarScope(
    userLat: Double,
    userLon: Double,
    shelterLat: Double?,
    shelterLon: Double?,
    cycloneLat: Double,
    cycloneLon: Double,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val infiniteTransition = rememberInfiniteTransition(label = "radar_sweep")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sweep",
    )

    val shelterBearing = if (shelterLat != null && shelterLon != null) {
        GeoMath.bearingDegrees(userLat, userLon, shelterLat, shelterLon)
    } else {
        0.0
    }
    val cycloneBearing = GeoMath.bearingDegrees(userLat, userLon, cycloneLat, cycloneLon)
    val cardinalStyle = TextStyle(color = Color.White.copy(alpha = 0.72f), fontSize = 9.sp, fontWeight = FontWeight.Bold)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xFF071626)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f - 4f

            drawCircle(color = SignalCyan.copy(alpha = 0.25f), radius = radius, style = Stroke(2f))
            drawCircle(color = SignalCyan.copy(alpha = 0.18f), radius = radius * 0.65f, style = Stroke(1.5f))
            drawCircle(color = SignalCyan.copy(alpha = 0.14f), radius = radius * 0.32f, style = Stroke(1.5f))
            drawLine(SignalCyan.copy(alpha = 0.12f), Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), 1f)
            drawLine(SignalCyan.copy(alpha = 0.12f), Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), 1f)

            val north = textMeasurer.measure("N", cardinalStyle)
            drawText(north, topLeft = Offset(center.x - north.size.width / 2f, center.y - radius + 2f))
            val south = textMeasurer.measure("S", cardinalStyle)
            drawText(south, topLeft = Offset(center.x - south.size.width / 2f, center.y + radius - south.size.height - 2f))
            val east = textMeasurer.measure("E", cardinalStyle)
            drawText(east, topLeft = Offset(center.x + radius - east.size.width - 3f, center.y - east.size.height / 2f))
            val west = textMeasurer.measure("W", cardinalStyle)
            drawText(west, topLeft = Offset(center.x - radius + 3f, center.y - west.size.height / 2f))

            val sweepRad = Math.toRadians(sweepAngle.toDouble() - 90.0)
            drawLine(
                color = SignalCyan.copy(alpha = 0.7f),
                start = center,
                end = Offset(
                    center.x + (radius * cos(sweepRad)).toFloat(),
                    center.y + (radius * sin(sweepRad)).toFloat(),
                ),
                strokeWidth = 3f,
                cap = StrokeCap.Round,
            )

            val cycRad = Math.toRadians(cycloneBearing - 90.0)
            drawCircle(
                color = EmergencyFlareRed,
                radius = 7f,
                center = Offset(
                    center.x + (radius * 0.78f * cos(cycRad)).toFloat(),
                    center.y + (radius * 0.78f * sin(cycRad)).toFloat(),
                ),
            )

            val shRad = Math.toRadians(shelterBearing - 90.0)
            val shEnd = Offset(
                center.x + (radius * 0.72f * cos(shRad)).toFloat(),
                center.y + (radius * 0.72f * sin(shRad)).toFloat(),
            )
            drawLine(
                color = RescueEmerald,
                start = center,
                end = shEnd,
                strokeWidth = 4f,
                cap = StrokeCap.Round,
            )
            drawCircle(color = RescueEmerald, radius = 6f, center = shEnd)
            drawCircle(color = SignalCyan, radius = 5f, center = center)
        }
    }
}
