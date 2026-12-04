package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.IndiaLocationHub
import com.example.data.IndiaOfflineGazetteer
import com.example.localization.UiStrings
import com.example.model.CycloneTrackState
import com.example.model.EvacuationVehicle
import com.example.model.FacilityCategory
import com.example.model.GeoMath
import com.example.model.GeoPoint
import com.example.model.GnssTelemetryState
import com.example.model.HomeAddressConfig
import com.example.model.SearchedLocationState
import com.example.model.ShelterPoint
import com.example.ui.theme.BeaconAmber
import com.example.ui.theme.EmergencyFlareRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.RescueEmerald
import com.example.ui.theme.SignalCyan
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private val GoogleLocationBlue = Color(0xFF1A73E8)
private val GoogleLocationHalo = Color(0xFF4285F4)

@Composable
fun IndiaOfflineVectorMap(
    gnss: GnssTelemetryState,
    home: HomeAddressConfig,
    shelters: List<ShelterPoint>,
    selectedShelter: ShelterPoint?,
    routePolyline: List<GeoPoint>,
    vehicles: List<EvacuationVehicle>,
    cycloneTrack: CycloneTrackState,
    searchedLocation: SearchedLocationState? = null,
    mapFocusSeq: Int = 0,
    compassHeadingDeg: Float = 0f,
    isFullscreen: Boolean = false,
    recenterTrigger: Int = 0,
    focusedVehicle: EvacuationVehicle? = null,
    onSelectShelter: (ShelterPoint) -> Unit = {},
    onSelectVehicle: (EvacuationVehicle) -> Unit = {},
    onToggleFullscreen: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    // Zoom factor: 1.0 = whole India view, > 1.25 = local/regional route view
    var zoomScale by remember { mutableFloatStateOf(10.0f) }
    var focusWholeIndia by remember { mutableStateOf(false) }
    var lockOnUserGnss by remember { mutableStateOf(false) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var showLegend by remember { mutableStateOf(false) }

    LaunchedEffect(mapFocusSeq, searchedLocation?.lat, searchedLocation?.lon) {
        if (searchedLocation != null) {
            focusWholeIndia = false
            lockOnUserGnss = false
            zoomScale = 42.0f
            panOffset = Offset.Zero
        } else {
            focusWholeIndia = false
            lockOnUserGnss = true
            zoomScale = 36.0f
            panOffset = Offset.Zero
        }
    }

    LaunchedEffect(recenterTrigger) {
        if (recenterTrigger > 0) {
            focusWholeIndia = false
            lockOnUserGnss = true
            if (zoomScale < 11.0f) zoomScale = 14.0f
            panOffset = Offset.Zero
        }
    }

    LaunchedEffect(focusedVehicle?.id) {
        if (focusedVehicle != null) {
            focusWholeIndia = false
            lockOnUserGnss = false
            if (zoomScale < 8.0f) zoomScale = 10.5f
            panOffset = Offset.Zero
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "gnss_pulse")
    val gnssPulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_ring",
    )

    val activeHeadingDeg = if (gnss.speedKnots > 1.2 && gnss.bearingDeg > 0f) {
        gnss.bearingDeg
    } else {
        compassHeadingDeg
    }

    val textMeasurer = rememberTextMeasurer()
    val hubMap = remember { IndiaOfflineGazetteer.allIndiaHubs.associateBy { it.id } }
    val mainlandPath = remember { Path() }
    val andamanPath = remember { Path() }
    val cycPath = remember { Path() }
    val routePath = remember { Path() }
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 7f), 0f) }

    val labelStyle = remember {
        TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            color = Color(0xFFD6E9F8),
        )
    }
    val seaLabelStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            letterSpacing = 1.4.sp,
            color = SignalCyan.copy(alpha = 0.42f),
        )
    }
    val gridLabelStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.sp,
            color = Color.White.copy(alpha = 0.35f),
        )
    }
    val badgeLabelStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            color = Color.White,
        )
    }

    fun computeBounds(widthPx: Float, heightPx: Float): DoubleArray {
        return if (focusWholeIndia || zoomScale < 1.25f) {
            doubleArrayOf(6.0, 36.5, 67.5, 97.5)
        } else {
            val anchorLat = when {
                lockOnUserGnss -> gnss.lat
                focusedVehicle != null -> focusedVehicle.lat
                selectedShelter != null -> {
                    val baseLat = searchedLocation?.lat ?: gnss.lat
                    (baseLat + selectedShelter.lat) / 2.0
                }
                searchedLocation != null -> searchedLocation.lat
                else -> gnss.lat
            }
            val anchorLon = when {
                lockOnUserGnss -> gnss.lon
                focusedVehicle != null -> focusedVehicle.lon
                selectedShelter != null -> {
                    val baseLon = searchedLocation?.lon ?: gnss.lon
                    (baseLon + selectedShelter.lon) / 2.0
                }
                searchedLocation != null -> searchedLocation.lon
                else -> gnss.lon
            }
            val span = (10.0 / zoomScale).coerceIn(0.015, 15.0)
            val aspect = if (heightPx > 0f) (widthPx / heightPx).toDouble().coerceIn(0.5, 2.5) else 1.0
            val latSpan = span
            val lonSpan = span * aspect
            val panLonDelta = -(panOffset.x / widthPx.coerceAtLeast(1f)) * lonSpan * 2.0
            val panLatDelta = (panOffset.y / heightPx.coerceAtLeast(1f)) * latSpan * 2.0
            doubleArrayOf(
                anchorLat + panLatDelta - latSpan,
                anchorLat + panLatDelta + latSpan,
                anchorLon + panLonDelta - lonSpan,
                anchorLon + panLonDelta + lonSpan,
            )
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(if (isFullscreen) 0.dp else 18.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0C253E), Color(0xFF071829), Color(0xFF040E19)),
                )
            )
            .onSizeChanged { canvasSize = it }
            .pointerInput(shelters, vehicles, selectedShelter, focusedVehicle, searchedLocation, lockOnUserGnss, zoomScale, focusWholeIndia, panOffset) {
                detectTapGestures { tapOffset ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val bounds = computeBounds(w, h)
                    val minLat = bounds[0]
                    val maxLat = bounds[1]
                    val minLon = bounds[2]
                    val maxLon = bounds[3]

                    fun toScreen(lat: Double, lon: Double): Offset {
                        val x = ((lon - minLon) / (maxLon - minLon).coerceAtLeast(0.0005)).toFloat() * w
                        val y = (1.0 - ((lat - minLat) / (maxLat - minLat).coerceAtLeast(0.0005))).toFloat() * h
                        return Offset(x, y)
                    }

                    val hitThresholdPx = 46f
                    val tappedShelter = shelters.take(25).minByOrNull { s ->
                        val p = toScreen(s.lat, s.lon)
                        hypot(p.x - tapOffset.x, p.y - tapOffset.y)
                    }?.takeIf { s ->
                        val p = toScreen(s.lat, s.lon)
                        hypot(p.x - tapOffset.x, p.y - tapOffset.y) <= hitThresholdPx
                    }

                    if (tappedShelter != null) {
                        onSelectShelter(tappedShelter)
                    } else {
                        val tappedVehicle = vehicles.minByOrNull { v ->
                            val p = toScreen(v.lat, v.lon)
                            hypot(p.x - tapOffset.x, p.y - tapOffset.y)
                        }?.takeIf { v ->
                            val p = toScreen(v.lat, v.lon)
                            hypot(p.x - tapOffset.x, p.y - tapOffset.y) <= hitThresholdPx
                        }
                        if (tappedVehicle != null) {
                            onSelectVehicle(tappedVehicle)
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    zoomScale = (zoomScale * zoom).coerceIn(1.0f, 240.0f)
                    if (zoomScale <= 1.25f) {
                        focusWholeIndia = true
                        panOffset = Offset.Zero
                    } else {
                        focusWholeIndia = false
                        panOffset += pan
                    }
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bounds = computeBounds(size.width, size.height)
            val minLat = bounds[0]
            val maxLat = bounds[1]
            val minLon = bounds[2]
            val maxLon = bounds[3]

            fun toScreen(lat: Double, lon: Double): Offset {
                val x = ((lon - minLon) / (maxLon - minLon).coerceAtLeast(0.0005)).toFloat() * size.width
                val y = (1.0 - ((lat - minLat) / (maxLat - minLat).coerceAtLeast(0.0005))).toFloat() * size.height
                return Offset(x, y)
            }

            // Lat/Lon maritime graticule with degree labels
            for (i in 1..4) {
                val frac = i / 5f
                val y = size.height * frac
                drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, y), Offset(size.width, y), 1f)
                val latTick = maxLat - (maxLat - minLat) * frac
                drawText(
                    textMeasurer = textMeasurer,
                    text = "${"%.2f".format(Locale.US, latTick)}°N",
                    style = gridLabelStyle,
                    topLeft = Offset(6f, y + 2f),
                )
                val x = size.width * frac
                drawLine(Color.White.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, size.height), 1f)
                val lonTick = minLon + (maxLon - minLon) * frac
                drawText(
                    textMeasurer = textMeasurer,
                    text = "${"%.2f".format(Locale.US, lonTick)}°E",
                    style = gridLabelStyle,
                    topLeft = Offset(x + 3f, size.height - 20f),
                )
            }

            // India Mainland Polygon + Coastal Bathymetry Glow
            mainlandPath.reset()
            IndiaOfflineGazetteer.indiaMainlandOutline.forEachIndexed { idx, pt ->
                val p = toScreen(pt.lat, pt.lon)
                if (idx == 0) mainlandPath.moveTo(p.x, p.y) else mainlandPath.lineTo(p.x, p.y)
            }
            mainlandPath.close()
            drawPath(mainlandPath, color = SignalCyan.copy(alpha = 0.08f), style = Stroke(14f))
            drawPath(mainlandPath, color = Color(0xFF143552))
            drawPath(mainlandPath, color = SignalCyan.copy(alpha = 0.52f), style = Stroke(2.5f))

            andamanPath.reset()
            IndiaOfflineGazetteer.andamanOutline.forEachIndexed { idx, pt ->
                val p = toScreen(pt.lat, pt.lon)
                if (idx == 0) andamanPath.moveTo(p.x, p.y) else andamanPath.lineTo(p.x, p.y)
            }
            drawPath(andamanPath, color = SignalCyan.copy(alpha = 0.52f), style = Stroke(3.5f))

            // Sea / Ocean Region Watermark Labels
            val seaLabels = listOf(
                Triple("ARABIAN SEA", 14.5, 70.2),
                Triple("BAY OF BENGAL", 15.0, 87.6),
                Triple("INDIAN OCEAN", 7.2, 78.5),
            )
            seaLabels.forEach { (name, sLat, sLon) ->
                val p = toScreen(sLat, sLon)
                if (p.x in 10f..(size.width - 90f) && p.y in 10f..(size.height - 24f)) {
                    drawText(textMeasurer, name, style = seaLabelStyle, topLeft = p)
                }
            }

            // Offline National Highway & Coastal Evacuation Corridors
            IndiaOfflineGazetteer.majorIndiaCorridors.forEach { (fromId, toId) ->
                val a = hubMap[fromId]
                val b = hubMap[toId]
                if (a != null && b != null) {
                    drawLine(
                        color = Color(0xFF2B648E),
                        start = toScreen(a.lat, a.lon),
                        end = toScreen(b.lat, b.lon),
                        strokeWidth = 2.0f,
                    )
                }
            }

            // City / Port Hubs + Non-Overlapping Labels
            val drawnRects = mutableListOf<Rect>()
            IndiaOfflineGazetteer.allIndiaHubs.forEach { hub ->
                val p = toScreen(hub.lat, hub.lon)
                if (p.x in 8f..(size.width - 8f) && p.y in 8f..(size.height - 8f)) {
                    drawCircle(
                        color = if (hub.isCoastal) SignalCyan.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.5f),
                        radius = if (hub.isCoastal) 4f else 3f,
                        center = p,
                    )
                    val measured = textMeasurer.measure(hub.name, style = labelStyle)
                    val rect = Rect(
                        left = p.x + 6f,
                        top = p.y - measured.size.height / 2f,
                        right = p.x + 6f + measured.size.width + 6f,
                        bottom = p.y + measured.size.height / 2f + 4f,
                    )
                    if (rect.right < size.width - 6f && rect.top > 36f && drawnRects.none { it.overlaps(rect) }) {
                        drawnRects.add(rect)
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(rect.left, rect.top),
                        )
                    }
                }
            }

            // Cyclone Danger Radius, Forecast Uncertainty Cone & Eye
            val eyePos = toScreen(cycloneTrack.eyeLat, cycloneTrack.eyeLon)
            val kmPerPx = GeoMath.distanceKm(minLat, minLon, minLat, maxLon) / size.width.coerceAtLeast(1f)
            val dangerRadiusPx = (cycloneTrack.dangerRadiusKm / kmPerPx.coerceAtLeast(0.01)).toFloat().coerceIn(28f, size.minDimension * 0.6f)
            drawCircle(
                color = EmergencyFlareRed.copy(alpha = 0.13f),
                radius = dangerRadiusPx,
                center = eyePos,
            )
            drawCircle(
                color = EmergencyFlareRed.copy(alpha = 0.45f),
                radius = dangerRadiusPx,
                center = eyePos,
                style = Stroke(width = 2f, pathEffect = dashEffect),
            )

            cycPath.reset()
            cycloneTrack.trackPoints.forEachIndexed { idx, pt ->
                val p = toScreen(pt.lat, pt.lon)
                if (idx == 0) cycPath.moveTo(p.x, p.y) else cycPath.lineTo(p.x, p.y)
                val coneR = (pt.coneRadiusKm / kmPerPx.coerceAtLeast(0.01)).toFloat().coerceIn(8f, 64f)
                drawCircle(color = BeaconAmber.copy(alpha = 0.09f), radius = coneR, center = p)
                drawCircle(color = if (pt.isCurrentEye) EmergencyFlareRed else BeaconAmber, radius = if (pt.isCurrentEye) 9f else 5f, center = p)
            }
            drawPath(
                path = cycPath,
                color = BeaconAmber,
                style = Stroke(width = 3.5f, pathEffect = dashEffect),
            )

            // Active Nearest Evacuation Route Polyline + Waypoints
            if (routePolyline.size >= 2) {
                routePath.reset()
                routePolyline.forEachIndexed { idx, pt ->
                    val p = toScreen(pt.lat, pt.lon)
                    if (idx == 0) routePath.moveTo(p.x, p.y) else routePath.lineTo(p.x, p.y)
                }
                drawPath(
                    path = routePath,
                    color = GoogleLocationHalo.copy(alpha = 0.34f),
                    style = Stroke(width = 16f, cap = StrokeCap.Round),
                )
                drawPath(
                    path = routePath,
                    color = SignalCyan,
                    style = Stroke(width = 6.5f, cap = StrokeCap.Round),
                )
                routePolyline.drop(1).dropLast(1).forEach { wp ->
                    val p = toScreen(wp.lat, wp.lon)
                    drawCircle(color = Color.White, radius = 4.5f, center = p)
                    drawCircle(color = SignalCyan, radius = 2.5f, center = p)
                }
            }

            // Shelters, Hospitals, Schools, Universities
            shelters.take(25).forEach { s ->
                val p = toScreen(s.lat, s.lon)
                if (p.x in -15f..size.width + 15f && p.y in -15f..size.height + 15f) {
                    val col = when {
                        !s.isOpenNow -> Color.Gray
                        s.category == FacilityCategory.CYCLONE_SHELTER -> RescueEmerald
                        s.category == FacilityCategory.HOSPITAL -> EmergencyFlareRed
                        s.category == FacilityCategory.UNIVERSITY -> Color(0xFFA78BFA)
                        else -> Color(0xFF60A5FA)
                    }
                    val isSel = s.id == selectedShelter?.id
                    val radius = if (isSel) 13f else 8.5f
                    if (isSel) {
                        drawCircle(color = col.copy(alpha = 0.30f), radius = 24f, center = p)
                    }
                    drawCircle(color = col, radius = radius, center = p)
                    drawCircle(color = Color.White, radius = radius, center = p, style = Stroke(2.2f))

                    if (!focusWholeIndia && zoomScale >= 4.0f) {
                        val tag = when (s.category) {
                            FacilityCategory.CYCLONE_SHELTER -> "S"
                            FacilityCategory.HOSPITAL -> "H"
                            FacilityCategory.SCHOOL -> "SC"
                            FacilityCategory.UNIVERSITY -> "U"
                        }
                        val m = textMeasurer.measure(tag, style = badgeLabelStyle)
                        drawText(m, topLeft = Offset(p.x - m.size.width / 2f, p.y - m.size.height / 2f))
                    }
                }
            }

            // Live GNSS Evacuation Vehicles with Heading Vectors
            vehicles.forEach { v ->
                val p = toScreen(v.lat, v.lon)
                if (p.x in -15f..size.width + 15f && p.y in -15f..size.height + 15f) {
                    val isFocused = v.id == focusedVehicle?.id
                    if (isFocused) {
                        drawCircle(color = BeaconAmber.copy(alpha = 0.28f), radius = 22f, center = p)
                    }
                    val rad = Math.toRadians(v.headingDeg.toDouble() - 90.0)
                    val tip = Offset(p.x + (16f * cos(rad)).toFloat(), p.y + (16f * sin(rad)).toFloat())
                    drawLine(color = BeaconAmber, start = p, end = tip, strokeWidth = 3f, cap = StrokeCap.Round)
                    drawCircle(color = BeaconAmber, radius = if (isFocused) 9f else 7f, center = p)
                    drawCircle(color = Color.Black, radius = if (isFocused) 9f else 7f, center = p, style = Stroke(1.5f))

                    if (!focusWholeIndia && zoomScale >= 4.5f) {
                        val vTag = textMeasurer.measure(v.callsign, style = badgeLabelStyle)
                        drawText(vTag, topLeft = Offset(p.x + 10f, p.y - 6f))
                    }
                }
            }

            // Home Safe Marker
            if (home.isConfigured) {
                val hp = toScreen(home.lat, home.lon)
                if (hp.x in -15f..size.width + 15f && hp.y in -15f..size.height + 15f) {
                    drawCircle(color = RescueEmerald.copy(alpha = 0.24f), radius = 18f, center = hp)
                    drawCircle(color = RescueEmerald, radius = 9.5f, center = hp)
                    drawCircle(color = Color.White, radius = 9.5f, center = hp, style = Stroke(2.5f))
                }
            }

            // Searched Place Pin Marker (distinct from live GNSS blue dot)
            if (searchedLocation != null) {
                val sp = toScreen(searchedLocation.lat, searchedLocation.lon)
                if (sp.x in -20f..size.width + 20f && sp.y in -20f..size.height + 20f) {
                    drawCircle(color = EmergencyFlareRed.copy(alpha = 0.22f), radius = 22f, center = sp)
                    drawCircle(color = EmergencyFlareRed, radius = 9.5f, center = sp)
                    drawCircle(color = Color.White, radius = 9.5f, center = sp, style = Stroke(2.6f))
                    val pinTitle = textMeasurer.measure(
                        searchedLocation.label.substringBefore(","),
                        style = badgeLabelStyle,
                    )
                    drawText(
                        pinTitle,
                        topLeft = Offset(
                            (sp.x - pinTitle.size.width / 2f).coerceIn(8f, (size.width - pinTitle.size.width - 8f).coerceAtLeast(8f)),
                            (sp.y - 26f).coerceAtLeast(8f),
                        ),
                    )
                }
            }

            // Google Maps-Style Live User GNSS Location: Accuracy Circle + Heading FOV Beam + Pulsing Halo + Blue Dot
            val up = toScreen(gnss.lat, gnss.lon)
            val mPerPx = (kmPerPx * 1000.0).coerceAtLeast(0.5)
            val accuracyRadiusPx = (gnss.accuracyMeters / mPerPx).toFloat().coerceIn(20f, 82f)

            // Soft accuracy circle
            drawCircle(
                color = GoogleLocationHalo.copy(alpha = 0.16f),
                radius = accuracyRadiusPx,
                center = up,
            )
            drawCircle(
                color = GoogleLocationHalo.copy(alpha = 0.45f),
                radius = accuracyRadiusPx,
                center = up,
                style = Stroke(1.5f),
            )

            // Directional heading FOV beam cone (68 deg sweep centered at compass/GNSS heading)
            val beamRadiusPx = 46f
            drawArc(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GoogleLocationHalo.copy(alpha = 0.72f),
                        GoogleLocationHalo.copy(alpha = 0.0f),
                    ),
                    center = up,
                    radius = beamRadiusPx,
                ),
                startAngle = (activeHeadingDeg - 90f) - 34f,
                sweepAngle = 68f,
                useCenter = true,
                topLeft = Offset(up.x - beamRadiusPx, up.y - beamRadiusPx),
                size = Size(beamRadiusPx * 2f, beamRadiusPx * 2f),
            )

            // Pulsing location wave
            drawCircle(
                color = GoogleLocationHalo.copy(alpha = (1f - gnssPulse) * 0.55f),
                radius = 12f + gnssPulse * 26f,
                center = up,
                style = Stroke(2.2f),
            )

            // Subtle drop shadow + White ring + Saturated Google Maps Blue dot
            drawCircle(color = Color.Black.copy(alpha = 0.35f), radius = 12.5f, center = Offset(up.x, up.y + 1.5f))
            drawCircle(color = Color.White, radius = 11f, center = up)
            drawCircle(color = GoogleLocationBlue, radius = 8f, center = up)

            // Compass Rose (Top-Left below badge)
            val compassCenter = Offset(34f, 84f)
            drawCircle(color = Color(0xAA08131F), radius = 18f, center = compassCenter)
            drawCircle(color = SignalCyan.copy(alpha = 0.55f), radius = 18f, center = compassCenter, style = Stroke(1.5f))
            drawLine(EmergencyFlareRed, compassCenter, Offset(compassCenter.x, compassCenter.y - 12f), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.5f), compassCenter, Offset(compassCenter.x, compassCenter.y + 10f), strokeWidth = 2f, cap = StrokeCap.Round)
            val nTxt = textMeasurer.measure("N", style = badgeLabelStyle)
            drawText(nTxt, topLeft = Offset(compassCenter.x - nTxt.size.width / 2f, compassCenter.y - 26f))

            // Dynamic Scale Bar
            val scaleBarPx = 76f
            val scaleKm = scaleBarPx * kmPerPx
            val scaleLabel = if (scaleKm >= 10.0) "${scaleKm.toInt()} km" else "${"%.1f".format(Locale.US, scaleKm)} km"
            val sbLeft = size.width - scaleBarPx - 14f
            val sbY = 66f
            drawLine(Color.White.copy(alpha = 0.8f), Offset(sbLeft, sbY), Offset(sbLeft + scaleBarPx, sbY), 2.5f)
            drawLine(Color.White.copy(alpha = 0.8f), Offset(sbLeft, sbY - 4f), Offset(sbLeft, sbY + 4f), 2.5f)
            drawLine(Color.White.copy(alpha = 0.8f), Offset(sbLeft + scaleBarPx, sbY - 4f), Offset(sbLeft + scaleBarPx, sbY + 4f), 2.5f)
            val sTxt = textMeasurer.measure(scaleLabel, style = badgeLabelStyle)
            drawText(sTxt, topLeft = Offset(sbLeft + (scaleBarPx - sTxt.size.width) / 2f, sbY - sTxt.size.height - 2f))
        }

        // Top-Left Mode & Legend Chip
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = Color(0xCC08131F),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, SignalCyan.copy(alpha = 0.6f)),
                modifier = Modifier.clickable { showLegend = !showLegend },
            ) {
                Text(
                    text = if (focusWholeIndia || zoomScale < 1.25f) "All-India Offline • Legend" else "Tactical Offline • Legend",
                    style = MonoCaptionStyle,
                    color = SignalCyan,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                )
            }
        }

        // Collapsible Legend Popover
        if (showLegend) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 8.dp, top = 42.dp),
                color = Color(0xEE08131F),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SignalCyan.copy(alpha = 0.5f)),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    LegendDotRow(GoogleLocationBlue, "Your Live GNSS Position & Heading")
                    if (searchedLocation != null) {
                        LegendDotRow(EmergencyFlareRed, "Searched Location: ${searchedLocation.label.substringBefore(",")}")
                    }
                    LegendDotRow(RescueEmerald, "Safe Shelter (S) / Home")
                    LegendDotRow(EmergencyFlareRed, "Hospital (H) / Cyclone Eye")
                    LegendDotRow(Color(0xFF60A5FA), "School (SC)")
                    LegendDotRow(Color(0xFFA78BFA), "University (U)")
                    LegendDotRow(BeaconAmber, "Evacuation Vehicle / Storm Track")
                }
            }
        }

        // Top-Right Zoom, Center, All-India, and Fullscreen Controls
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = Color(0xCC08131F),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            focusWholeIndia = false
                            lockOnUserGnss = true
                            if (zoomScale < 11.0f) zoomScale = 14.0f
                            panOffset = Offset.Zero
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("offline_map_center_btn"),
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = "Center on Live GNSS", tint = GoogleLocationHalo, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            focusWholeIndia = !focusWholeIndia
                            lockOnUserGnss = false
                            zoomScale = if (focusWholeIndia) 1.0f else 10.5f
                            panOffset = Offset.Zero
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("offline_map_india_btn"),
                    ) {
                        Icon(Icons.Filled.Public, contentDescription = "Toggle All-India View", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            focusWholeIndia = false
                            zoomScale = (zoomScale * 1.7f).coerceAtMost(240f)
                        },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Zoom in", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            zoomScale = (zoomScale / 1.7f).coerceAtLeast(1.0f)
                            if (zoomScale <= 1.25f) {
                                focusWholeIndia = true
                                panOffset = Offset.Zero
                            }
                        },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Zoom out", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    if (onToggleFullscreen != null) {
                        IconButton(
                            onClick = onToggleFullscreen,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("offline_map_fullscreen_btn"),
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                contentDescription = if (isFullscreen) "Exit Fullscreen Map" else "Expand Map",
                                tint = SignalCyan,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDotRow(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color),
        )
        Text(
            text = label,
            style = MonoCaptionStyle.copy(fontSize = 10.sp),
            color = Color.White,
        )
    }
}

@Composable
fun IndiaSearchDialog(
    strings: UiStrings,
    isInternetConnected: Boolean,
    onSearchLocationsAcrossIndia: suspend (String, String) -> List<IndiaLocationHub>,
    onDismiss: () -> Unit,
    onSelectHub: (IndiaLocationHub) -> Unit,
    onSelectCustomCoords: (String, Double, Double) -> Unit,
    onUseDeviceGnss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    var query by remember { mutableStateOf("") }
    var landmarkOrStreet by remember { mutableStateOf("") }
    var latInput by remember { mutableStateOf("") }
    var lonInput by remember { mutableStateOf("") }
    var coordError by remember { mutableStateOf<String?>(null) }
    var isSearching by remember { mutableStateOf(false) }
    var searchNonce by remember { mutableIntStateOf(0) }
    var results by remember { mutableStateOf(IndiaOfflineGazetteer.searchLocations("")) }

    fun runSearchNow() {
        keyboard?.hide()
        searchNonce++
        scope.launch {
            isSearching = true
            results = runCatching {
                onSearchLocationsAcrossIndia(query.trim(), landmarkOrStreet.trim())
            }.getOrDefault(
                IndiaOfflineGazetteer.searchLocationsWithLandmark(query.trim(), landmarkOrStreet.trim())
            )
            isSearching = false
        }
    }

    LaunchedEffect(query, landmarkOrStreet, searchNonce, isInternetConnected) {
        val trimmedArea = query.trim()
        val trimmedStreet = landmarkOrStreet.trim()
        val offlineInstant = IndiaOfflineGazetteer.searchLocationsWithLandmark(trimmedArea, trimmedStreet)
        results = offlineInstant
        if ((trimmedArea.length >= 2 || trimmedStreet.length >= 2) && isInternetConnected) {
            delay(320L)
            isSearching = true
            results = runCatching { onSearchLocationsAcrossIndia(trimmedArea, trimmedStreet) }
                .getOrDefault(offlineInstant)
            isSearching = false
        } else {
            isSearching = false
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, SignalCyan),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.searchIndiaTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Select a place, street, or landmark for nearest shelters & best route",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close search")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            label = { Text("City, Town, State, or PIN Code") },
                            placeholder = { Text(strings.searchIndiaHint) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear city or area text")
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { runSearchNow() }),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("india_search_input"),
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = landmarkOrStreet,
                            onValueChange = { landmarkOrStreet = it },
                            label = { Text("Enter Landmark or Street Name") },
                            placeholder = { Text("e.g. MG Road, Howrah Station, Marine Drive") },
                            leadingIcon = { Icon(Icons.Filled.Place, contentDescription = null, tint = SignalCyan) },
                            trailingIcon = {
                                if (landmarkOrStreet.isNotEmpty()) {
                                    IconButton(onClick = { landmarkOrStreet = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear landmark or street name")
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { runSearchNow() }),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("india_landmark_street_input"),
                        )
                    }

                    item {
                        Button(
                            onClick = { runSearchNow() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("india_search_submit_btn"),
                        ) {
                            if (isSearching) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Searching Across India...")
                            } else {
                                Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Find Shelters & Best Route", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    item {
                        OutlinedButton(
                            onClick = {
                                onUseDeviceGnss()
                                onDismiss()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("search_use_device_gps_btn"),
                        ) {
                            Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.useDeviceGpsBtn)
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = latInput,
                                    onValueChange = { latInput = it },
                                    label = { Text("Lat") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = lonInput,
                                    onValueChange = { lonInput = it },
                                    label = { Text("Lon") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                Button(
                                    onClick = {
                                        val la = latInput.toDoubleOrNull()
                                        val lo = lonInput.toDoubleOrNull()
                                        if (la == null || lo == null || la !in -90.0..90.0 || lo !in -180.0..180.0) {
                                            coordError = "Enter valid lat/lon"
                                        } else {
                                            coordError = null
                                            val typedLabel = listOf(landmarkOrStreet.trim(), query.trim())
                                                .filter { it.isNotBlank() }
                                                .joinToString(", ")
                                            val customLabel = typedLabel.takeIf { it.length >= 2 }
                                                ?: "Custom (${"%.3f".format(Locale.US, la)}, ${"%.3f".format(Locale.US, lo)})"
                                            onSelectCustomCoords(customLabel, la, lo)
                                            onDismiss()
                                        }
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Text("Go")
                                }
                            }
                            coordError?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = EmergencyFlareRed)
                            }
                        }
                    }

                    if (results.isEmpty() && !isSearching && (query.isNotBlank() || landmarkOrStreet.isNotBlank())) {
                        val combinedDisplay = listOf(landmarkOrStreet.trim(), query.trim()).filter { it.isNotBlank() }.joinToString(", ")
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                border = BorderStroke(1.dp, BeaconAmber.copy(alpha = 0.6f)),
                            ) {
                                Text(
                                    text = if (isInternetConnected) {
                                        "No India match found for \"$combinedDisplay\". Try adding the city or state name, or enter Lat/Lon above."
                                    } else {
                                        "Offline mode: \"$combinedDisplay\" did not match the offline city index. Enter a city/state name above to anchor your street/landmark offline, connect to the internet, or enter Lat/Lon."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }

                    items(results, key = { it.id }) { hub ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectHub(hub)
                                    onDismiss()
                                }
                                .testTag("search_hub_${hub.id}"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = if (hub.state.isNotBlank() && !hub.name.contains(hub.state, ignoreCase = true)) {
                                                "${hub.name}, ${hub.state}"
                                            } else {
                                                hub.name
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = hub.regionTag,
                                            style = MonoCaptionStyle,
                                            color = SignalCyan,
                                        )
                                    }
                                    Text(
                                        text = "${hub.nearbyLandmark} (${"%.3f".format(Locale.US, hub.lat)}°N, ${"%.3f".format(Locale.US, hub.lon)}°E)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.Directions,
                                    contentDescription = "Show nearest shelters & best route",
                                    tint = SignalCyan,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
