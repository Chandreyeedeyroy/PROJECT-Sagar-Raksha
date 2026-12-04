package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.RectF as AndroidRectF
import android.graphics.RadialGradient as AndroidRadialGradient
import android.graphics.Shader as AndroidShader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.GradientDrawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.localization.UiStrings
import com.example.model.AppLanguage
import com.example.model.CycloneTrackState
import com.example.model.EvacuationVehicle
import com.example.model.FacilityCategory
import com.example.model.GeoPoint
import com.example.model.GnssTelemetryState
import com.example.model.HomeAddressConfig
import com.example.model.SafeZoneMatch
import com.example.model.SafetyAlertState
import com.example.model.SearchedLocationState
import com.example.model.ShelterPoint
import com.example.model.SimulationScenario
import com.example.ui.theme.BeaconAmber
import com.example.ui.theme.EmergencyFlareRed
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.RescueEmerald
import com.example.ui.theme.SignalCyan
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint as OsmGeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline
import java.util.Locale

@Composable
fun LanguageToggleRow(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppLanguage.entries.forEach { lang ->
            val selected = lang == selectedLanguage
            FilterChip(
                selected = selected,
                onClick = { onSelectLanguage(lang) },
                label = {
                    Text(
                        text = lang.shortLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("lang_chip_${lang.code}"),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

@Composable
fun SimulationScenarioStrip(
    strings: UiStrings,
    selectedScenario: SimulationScenario,
    onSelectScenario: (SimulationScenario) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scenarios = listOf(
        SimulationScenario.LIVE_DEVICE to strings.modeLiveGnss,
        SimulationScenario.OFFSHORE_DANGER to strings.modeOffshoreDanger,
        SimulationScenario.APPROACHING_SHELTER to strings.modeNearShelter,
        SimulationScenario.AT_HOME_SAFE to strings.modeAtHome,
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        scenarios.forEach { (scenario, label) ->
            val selected = scenario == selectedScenario
            FilterChip(
                selected = selected,
                onClick = { onSelectScenario(scenario) },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("scenario_chip_${scenario.name.lowercase()}"),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                ),
            )
        }
    }
}

@Composable
fun RepeatingDangerAlertBanner(
    strings: UiStrings,
    safetyAlert: SafetyAlertState,
    dangerDrillEnabled: Boolean,
    onToggleStopAlarmWhenSafe: (Boolean) -> Unit,
    onRouteToNearestShelter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "alarm_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    when {
        safetyAlert.isWarningActive -> {
            val containerColor by animateColorAsState(
                targetValue = MaterialTheme.colorScheme.errorContainer,
                label = "danger_bg",
            )
            val mins = safetyAlert.nextWarningInSeconds / 60
            val secs = safetyAlert.nextWarningInSeconds % 60
            val countdownText = "%02d:%02d".format(Locale.US, mins, secs)

            Card(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("danger_alert_banner"),
                colors = CardDefaults.cardColors(containerColor = containerColor),
                border = BorderStroke(2.dp, EmergencyFlareRed),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = EmergencyFlareRed,
                            modifier = Modifier
                                .size(36.dp)
                                .graphicsLayer { alpha = pulseAlpha },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = strings.dangerAlarmTitle,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.dangerAlarmTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = strings.repeatingUntilSafe,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.88f),
                            )
                        }
                        Surface(
                            color = EmergencyFlareRed.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, EmergencyFlareRed),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = strings.nextWarningInLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Text(
                                    text = countdownText,
                                    style = MonoCaptionStyle,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val homeKm = safetyAlert.distanceToHomeMeters / 1000.0
                    val shelterKm = safetyAlert.distanceToNearestShelterMeters / 1000.0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "${strings.distanceToHome}: ${"%.1f".format(Locale.US, homeKm)} ${strings.kmSuffix}",
                            style = MonoCaptionStyle,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Text(
                            text = "${strings.distanceToShelter}: ${"%.1f".format(Locale.US, shelterKm)} ${strings.kmSuffix}",
                            style = MonoCaptionStyle,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = onRouteToNearestShelter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("banner_route_nearest_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmergencyFlareRed,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Directions,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.routeNearestShelter,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        safetyAlert.safeZoneMatch == SafeZoneMatch.HOME ||
            safetyAlert.safeZoneMatch == SafeZoneMatch.SHELTER -> {
            val safeTitle = if (safetyAlert.safeZoneMatch == SafeZoneMatch.HOME) {
                strings.safeAtHomeTitle
            } else {
                strings.safeAtShelterTitle
            }
            Card(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("safe_zone_banner"),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                ),
                border = BorderStroke(1.5.dp, RescueEmerald),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = safeTitle,
                            tint = RescueEmerald,
                            modifier = Modifier.size(28.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = safeTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            safetyAlert.matchedPlaceName?.let { place ->
                                Text(
                                    text = place,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VolumeOff,
                                    contentDescription = null,
                                    tint = if (safetyAlert.isAlarmStoppedAtSafeZone) RescueEmerald else BeaconAmber,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (safetyAlert.isAlarmStoppedAtSafeZone) {
                                        "${strings.stopAlarmToggleLabel} (${strings.alarmStoppedLabel})"
                                    } else {
                                        strings.stopAlarmToggleLabel
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Switch(
                                checked = safetyAlert.isAlarmStoppedAtSafeZone,
                                onCheckedChange = onToggleStopAlarmWhenSafe,
                                modifier = Modifier.testTag("safe_zone_stop_alarm_switch"),
                            )
                        }
                    }
                }
            }
        }

        else -> {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp)
                    .testTag("standby_banner"),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(12.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = RescueEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (!dangerDrillEnabled) {
                                "TESTING STANDBY • DRILL MODE OFF"
                            } else {
                                strings.safeStandbyTitle
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "${"%.1f".format(Locale.US, safetyAlert.distanceToNearestShelterMeters / 1000.0)} ${strings.kmSuffix}",
                        style = MonoCaptionStyle,
                        color = SignalCyan,
                    )
                }
            }
        }
    }
}

@Composable
fun LocationPermissionCard(
    strings: UiStrings,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("permission_rationale_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        border = BorderStroke(1.dp, SignalCyan),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = SignalCyan,
                )
                Text(
                    text = strings.permissionRationaleTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = strings.permissionRationaleBody,
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onRequestPermission,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("grant_location_button"),
            ) {
                Text(strings.grantLocationPermission)
            }
        }
    }
}

@Composable
fun OsmMaritimeMapView(
    gnss: GnssTelemetryState,
    home: HomeAddressConfig,
    shelters: List<ShelterPoint>,
    selectedShelter: ShelterPoint?,
    routePolyline: List<GeoPoint>,
    vehicles: List<EvacuationVehicle>,
    cycloneTrack: CycloneTrackState,
    onSelectShelter: (ShelterPoint) -> Unit,
    searchedLocation: SearchedLocationState? = null,
    mapFocusSeq: Int = 0,
    compassHeadingDeg: Float = 0f,
    isFullscreen: Boolean = false,
    recenterTrigger: Int = 0,
    focusedVehicle: EvacuationVehicle? = null,
    onToggleFullscreen: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val activeHeadingDeg = if (gnss.speedKnots > 1.2 && gnss.bearingDeg > 0f) {
        gnss.bearingDeg
    } else {
        compassHeadingDeg
    }

    val initialLat = searchedLocation?.lat ?: gnss.lat
    val initialLon = searchedLocation?.lon ?: gnss.lon

    val mapView = remember {
        val osmdroidRoot = java.io.File(context.cacheDir, "osmdroid").apply { mkdirs() }
        val osmdroidTiles = java.io.File(osmdroidRoot, "tiles").apply { mkdirs() }
        Configuration.getInstance().apply {
            userAgentValue = context.packageName
            osmdroidBasePath = osmdroidRoot
            osmdroidTileCache = osmdroidTiles
        }
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            setBuiltInZoomControls(false)
            controller.setZoom(14.0)
            controller.setCenter(OsmGeoPoint(initialLat, initialLon))
        }
    }

    val lastRenderKey = remember { mutableStateOf<Any?>(null) }
    val lastFocusKey = remember { mutableStateOf<Any?>(null) }
    val lastRecenterHandled = remember { mutableStateOf(recenterTrigger) }
    val lastSearchSeqHandled = remember { mutableStateOf(mapFocusSeq) }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            update = { map ->
                val headingBucket = (activeHeadingDeg / 8f).toInt()
                val renderKey = listOf(
                    (gnss.lat * 100000).toInt(),
                    (gnss.lon * 100000).toInt(),
                    gnss.accuracyMeters.toInt(),
                    headingBucket,
                    searchedLocation?.lat,
                    searchedLocation?.lon,
                    searchedLocation?.label,
                    home.label,
                    home.lat,
                    home.lon,
                    selectedShelter?.id,
                    focusedVehicle?.id,
                    routePolyline.size,
                    shelters.take(25).map { it.id to it.isOpenNow },
                    vehicles.map { it.id to ((it.lat * 10000).toInt() to (it.lon * 10000).toInt()) },
                    cycloneTrack.eyeLat,
                    cycloneTrack.eyeLon,
                )
                if (lastRenderKey.value != renderKey) {
                    lastRenderKey.value = renderKey

                    map.overlays.clear()

                    // Cyclone danger zone circle around eye
                    val dangerCircle = Polygon(map).apply {
                        points = Polygon.pointsAsCircle(
                            OsmGeoPoint(cycloneTrack.eyeLat, cycloneTrack.eyeLon),
                            cycloneTrack.dangerRadiusKm * 1000.0,
                        )
                        fillPaint.color = AndroidColor.argb(36, 239, 68, 68)
                        outlinePaint.color = AndroidColor.argb(180, 239, 68, 68)
                        outlinePaint.strokeWidth = 3f
                    }
                    map.overlays.add(dangerCircle)

                    // Cyclone track polyline
                    val trackLine = Polyline(map).apply {
                        setPoints(cycloneTrack.trackPoints.map { OsmGeoPoint(it.lat, it.lon) })
                        outlinePaint.color = AndroidColor.argb(220, 245, 158, 11)
                        outlinePaint.strokeWidth = 6f
                    }
                    map.overlays.add(trackLine)

                    // Active route polyline to selected shelter
                    if (routePolyline.size >= 2) {
                        val routeOverlay = Polyline(map).apply {
                            setPoints(routePolyline.map { OsmGeoPoint(it.lat, it.lon) })
                            outlinePaint.color = AndroidColor.rgb(26, 115, 232)
                            outlinePaint.strokeWidth = 11f
                        }
                        map.overlays.add(routeOverlay)
                    }

                    // Shelter / Hospital / School / University markers
                    shelters.take(25).forEach { shelter ->
                        val markerColor = when {
                            !shelter.isOpenNow -> AndroidColor.GRAY
                            shelter.category == FacilityCategory.CYCLONE_SHELTER -> AndroidColor.rgb(16, 185, 129)
                            shelter.category == FacilityCategory.HOSPITAL -> AndroidColor.rgb(239, 68, 68)
                            shelter.category == FacilityCategory.UNIVERSITY -> AndroidColor.rgb(139, 92, 246)
                            else -> AndroidColor.rgb(59, 130, 246)
                        }
                        val marker = Marker(map).apply {
                            position = OsmGeoPoint(shelter.lat, shelter.lon)
                            title = "${shelter.name} (${if (shelter.isOpenNow) "OPEN" else "CLOSED"})"
                            snippet = "${shelter.openHoursLabel} • ${"%.1f".format(Locale.US, shelter.distanceKm)} km"
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = createCircleDrawable(markerColor, if (shelter.id == selectedShelter?.id) 44 else 30)
                            setOnMarkerClickListener { m, _ ->
                                m.showInfoWindow()
                                onSelectShelter(shelter)
                                true
                            }
                        }
                        map.overlays.add(marker)
                    }

                    // Moving Evacuation Vehicle GNSS markers
                    vehicles.forEach { vehicle ->
                        val vMarker = Marker(map).apply {
                            position = OsmGeoPoint(vehicle.lat, vehicle.lon)
                            title = "${vehicle.callsign} • ${vehicle.unitType}"
                            snippet = "${vehicle.statusText} (ETA ${vehicle.etaMinutes} min)"
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = createCircleDrawable(
                                AndroidColor.rgb(245, 158, 11),
                                if (vehicle.id == focusedVehicle?.id) 40 else 30,
                            )
                        }
                        map.overlays.add(vMarker)
                    }

                    // Home Safe Point marker
                    if (home.isConfigured) {
                        val homeMarker = Marker(map).apply {
                            position = OsmGeoPoint(home.lat, home.lon)
                            title = "HOME SAFE ZONE"
                            snippet = home.label
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = createCircleDrawable(AndroidColor.rgb(34, 197, 94), 34)
                        }
                        map.overlays.add(homeMarker)
                    }

                    // Searched Destination Pin (separate from user's live GNSS blue puck)
                    if (searchedLocation != null) {
                        val searchMarker = Marker(map).apply {
                            position = OsmGeoPoint(searchedLocation.lat, searchedLocation.lon)
                            title = searchedLocation.label
                            snippet = "${"%.4f".format(Locale.US, searchedLocation.lat)}°N, ${"%.4f".format(Locale.US, searchedLocation.lon)}°E"
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = createCircleDrawable(AndroidColor.rgb(239, 68, 68), 38)
                        }
                        map.overlays.add(searchMarker)
                    }

                    // Google Maps-Style User GNSS Accuracy Halo Polygon
                    val accuracyMeters = maxOf(gnss.accuracyMeters.toDouble(), 20.0)
                    val accuracyCircle = Polygon(map).apply {
                        points = Polygon.pointsAsCircle(
                            OsmGeoPoint(gnss.lat, gnss.lon),
                            accuracyMeters,
                        )
                        fillPaint.color = AndroidColor.argb(42, 66, 133, 244)
                        outlinePaint.color = AndroidColor.argb(135, 66, 133, 244)
                        outlinePaint.strokeWidth = 2.5f
                    }
                    map.overlays.add(accuracyCircle)

                    // Google Maps-Style User GNSS Blue Puck + Directional Heading Cone
                    val userMarker = Marker(map).apply {
                        position = OsmGeoPoint(gnss.lat, gnss.lon)
                        title = "Your Live GNSS Position (${gnss.sourceLabel})"
                        snippet = "${"%.5f".format(Locale.US, gnss.lat)}°N, ${"%.5f".format(Locale.US, gnss.lon)}°E • ±${gnss.accuracyMeters.toInt()}m"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = createGoogleMapsLocationDrawable(context.resources, activeHeadingDeg)
                    }
                    map.overlays.add(userMarker)
                    map.invalidate()
                }

                val recenterRequested = lastRecenterHandled.value != recenterTrigger
                val searchChanged = lastSearchSeqHandled.value != mapFocusSeq
                val focusKey = listOf(
                    (gnss.lat * 1000).toInt(),
                    (gnss.lon * 1000).toInt(),
                    searchedLocation?.lat,
                    searchedLocation?.lon,
                    selectedShelter?.id,
                    focusedVehicle?.id,
                    recenterTrigger,
                    mapFocusSeq,
                )
                if (lastFocusKey.value != focusKey) {
                    lastFocusKey.value = focusKey
                    lastRecenterHandled.value = recenterTrigger
                    lastSearchSeqHandled.value = mapFocusSeq

                    val focusPoint = when {
                        recenterRequested -> {
                            map.controller.setZoom(15.5)
                            OsmGeoPoint(gnss.lat, gnss.lon)
                        }
                        focusedVehicle != null -> OsmGeoPoint(focusedVehicle.lat, focusedVehicle.lon)
                        selectedShelter != null -> {
                            val baseLat = searchedLocation?.lat ?: gnss.lat
                            val baseLon = searchedLocation?.lon ?: gnss.lon
                            OsmGeoPoint(
                                (baseLat + selectedShelter.lat) / 2.0,
                                (baseLon + selectedShelter.lon) / 2.0,
                            )
                        }
                        searchedLocation != null -> {
                            if (searchChanged) map.controller.setZoom(13.8)
                            OsmGeoPoint(searchedLocation.lat, searchedLocation.lon)
                        }
                        else -> {
                            if (searchChanged) map.controller.setZoom(15.0)
                            OsmGeoPoint(gnss.lat, gnss.lon)
                        }
                    }
                    map.controller.animateTo(focusPoint)
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Floating OSM Map Controls (Center on Live GNSS, Zoom, Expand/Fullscreen)
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            color = Color(0xCC08131F),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, SignalCyan.copy(alpha = 0.5f)),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        mapView.controller.animateTo(OsmGeoPoint(gnss.lat, gnss.lon))
                        mapView.controller.setZoom(15.5)
                    },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = "Center on Live GNSS",
                        tint = Color(0xFF4285F4),
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(
                    onClick = { mapView.controller.zoomIn() },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    Text("+", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                }
                IconButton(
                    onClick = { mapView.controller.zoomOut() },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    Text("-", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                }
                if (onToggleFullscreen != null) {
                    IconButton(
                        onClick = onToggleFullscreen,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("osm_map_fullscreen_btn"),
                    ) {
                        Text(
                            text = if (isFullscreen) "⤢" else "⛶",
                            style = MaterialTheme.typography.titleMedium,
                            color = SignalCyan,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

private fun createGoogleMapsLocationDrawable(
    resources: android.content.res.Resources,
    headingDeg: Float,
): BitmapDrawable {
    val sizePx = 112
    val center = sizePx / 2f
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)

    // 1. Directional FOV cone rotated to headingDeg (0° = North / top)
    val beamRadius = 48f
    val beamPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidRadialGradient(
            center,
            center,
            beamRadius,
            intArrayOf(
                AndroidColor.argb(190, 66, 133, 244),
                AndroidColor.argb(0, 66, 133, 244),
            ),
            null,
            AndroidShader.TileMode.CLAMP,
        )
    }
    val arcRect = AndroidRectF(
        center - beamRadius,
        center - beamRadius,
        center + beamRadius,
        center + beamRadius,
    )
    val startAngle = (headingDeg - 90f) - 34f
    canvas.drawArc(arcRect, startAngle, 68f, true, beamPaint)

    // 2. Subtle drop shadow
    val shadowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(85, 0, 0, 0)
    }
    canvas.drawCircle(center, center + 2f, 20f, shadowPaint)

    // 3. White crisp outer ring
    val whitePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
    }
    canvas.drawCircle(center, center, 18f, whitePaint)

    // 4. Google Maps saturated blue inner dot
    val bluePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.rgb(26, 115, 232)
    }
    canvas.drawCircle(center, center, 13f, bluePaint)

    return BitmapDrawable(resources, bmp)
}

private fun createCircleDrawable(fillColor: Int, sizePx: Int): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(fillColor)
        setStroke(4, AndroidColor.WHITE)
        setSize(sizePx, sizePx)
    }
