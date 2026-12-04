package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Cyclone
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.UiStrings
import com.example.model.CycloneTrackPoint
import com.example.model.CycloneTrackState
import com.example.model.GeoMath
import com.example.model.NewsArticle
import com.example.sensors.MarineAstronomicalEngine
import com.example.ui.MaritimeSafetyUiState
import com.example.ui.theme.BeaconAmber
import com.example.ui.theme.EmergencyFlareRed
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.RescueEmerald
import com.example.ui.theme.SignalCyan
import java.util.Locale

@Composable
fun StormAndNewsScreen(
    uiState: MaritimeSafetyUiState,
    strings: UiStrings,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val lunarTide = MarineAstronomicalEngine.estimateLunarTide()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Cyclone Track & Forecast Cone Card
        item {
            val eyeDistKm = GeoMath.distanceKm(
                uiState.gnss.lat,
                uiState.gnss.lon,
                uiState.cycloneTrack.eyeLat,
                uiState.cycloneTrack.eyeLon,
            )
            val eyeBearing = GeoMath.bearingDegrees(
                uiState.gnss.lat,
                uiState.gnss.lon,
                uiState.cycloneTrack.eyeLat,
                uiState.cycloneTrack.eyeLon,
            )
            val cpaKm = uiState.cycloneTrack.trackPoints.minOfOrNull { pt ->
                GeoMath.distanceKm(uiState.gnss.lat, uiState.gnss.lon, pt.lat, pt.lon)
            } ?: eyeDistKm

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, EmergencyFlareRed.copy(alpha = 0.6f)),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.Cyclone, contentDescription = null, tint = EmergencyFlareRed)
                            Text(
                                text = strings.cycloneTrackTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Surface(
                            color = BeaconAmber.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = strings.demoTrackBadge,
                                style = MonoCaptionStyle,
                                color = BeaconAmber,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${uiState.cycloneTrack.stormName} • ${uiState.cycloneTrack.category}",
                        style = MaterialTheme.typography.titleSmall,
                        color = EmergencyFlareRed,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${uiState.cycloneTrack.movementText} • Max Wind ${uiState.cycloneTrack.maxSustainedWindKmh} km/h",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Tide Cycle: ${lunarTide.phaseName} (${lunarTide.surgeRiskLabel})",
                        style = MonoCaptionStyle,
                        color = BeaconAmber,
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Distance to Eye & Closest Point of Approach strip
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("Eye Distance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "${eyeDistKm.toInt()} km (${GeoMath.compassCardinal(eyeBearing)})",
                                    style = MonoCaptionStyle,
                                    color = EmergencyFlareRed,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Closest Track Approach", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "${cpaKm.toInt()} km CPA",
                                    style = MonoCaptionStyle,
                                    color = if (cpaKm <= uiState.cycloneTrack.dangerRadiusKm) EmergencyFlareRed else SignalCyan,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    CycloneTrackCanvas(
                        track = uiState.cycloneTrack,
                        userLat = uiState.gnss.lat,
                        userLon = uiState.gnss.lon,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(195.dp),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Wind Intensity Timeline Bars
                    WindIntensityTimeline(points = uiState.cycloneTrack.trackPoints)

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.cycloneTrack.trackPoints, key = { it.label }) { point ->
                            TrackPointChip(point = point)
                        }
                    }
                }
            }
        }

        // RSS News Header (Online Only)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Newspaper, contentDescription = null, tint = SignalCyan)
                    Text(
                        text = if (uiState.isInternetConnected) {
                            "${strings.newsTitle} • ${uiState.newsAreaName}"
                        } else {
                            strings.newsTitle
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("refresh_news_btn"),
                ) {
                    if (uiState.isNewsLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = strings.refreshAll)
                    }
                }
            }
        }

        if (!uiState.isInternetConnected) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offline_news_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, BeaconAmber.copy(alpha = 0.7f)),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WifiOff,
                            contentDescription = null,
                            tint = BeaconAmber,
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            text = strings.offlineNewsNotice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else if (uiState.news.isEmpty() && !uiState.isNewsLoading) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Text(
                        text = "No recent cyclone alerts reported near ${uiState.newsAreaName}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(uiState.news, key = { it.id }) { article ->
                NewsArticleCard(
                    article = article,
                    strings = strings,
                    onOpenLink = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(article.link))
                            context.startActivity(intent)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun WindIntensityTimeline(points: List<CycloneTrackPoint>) {
    if (points.isEmpty()) return
    val maxWind = (points.maxOfOrNull { it.windSpeedKmh } ?: 140).coerceAtLeast(80)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Forecast Wind Intensity (km/h)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            points.forEach { pt ->
                val ratio = (pt.windSpeedKmh.toFloat() / maxWind.toFloat()).coerceIn(0.18f, 1f)
                val barColor = when {
                    pt.isCurrentEye -> EmergencyFlareRed
                    pt.windSpeedKmh >= 110 -> BeaconAmber
                    else -> SignalCyan
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Text(
                        text = "${pt.windSpeedKmh}",
                        style = MonoCaptionStyle.copy(fontSize = 9.sp),
                        color = barColor,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.58f)
                            .height((34f * ratio).dp)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(barColor.copy(alpha = 0.85f)),
                    )
                    Text(
                        text = pt.label,
                        style = MonoCaptionStyle.copy(fontSize = 9.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun CycloneTrackCanvas(
    track: CycloneTrackState,
    userLat: Double,
    userLon: Double,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val points = track.trackPoints
    val labelStyle = TextStyle(color = Color.White.copy(alpha = 0.88f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
    val userLabelStyle = TextStyle(color = SignalCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)

    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF061523), Color(0xFF0E2942)),
                ),
                shape = RoundedCornerShape(14.dp),
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
            if (points.isEmpty()) return@Canvas

            val lats = points.map { it.lat } + userLat
            val lons = points.map { it.lon } + userLon
            val minLat = (lats.minOrNull() ?: 16.0) - 0.7
            val maxLat = (lats.maxOrNull() ?: 22.0) + 0.7
            val minLon = (lons.minOrNull() ?: 84.0) - 0.7
            val maxLon = (lons.maxOrNull() ?: 89.0) + 0.7

            fun toOffset(lat: Double, lon: Double): Offset {
                val x = ((lon - minLon) / (maxLon - minLon).coerceAtLeast(0.1)).toFloat() * size.width
                val y = (1.0 - ((lat - minLat) / (maxLat - minLat).coerceAtLeast(0.1))).toFloat() * size.height
                return Offset(x, y)
            }

            // Grid lines
            for (i in 1..3) {
                val y = size.height * (i / 4f)
                drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, y), Offset(size.width, y), 1f)
                val x = size.width * (i / 4f)
                drawLine(Color.White.copy(alpha = 0.08f), Offset(x, 0f), Offset(x, size.height), 1f)
            }

            // Uncertainty cone circles
            points.forEach { pt ->
                val center = toOffset(pt.lat, pt.lon)
                val r = (pt.coneRadiusKm / 4.5).toFloat().coerceIn(10f, 38f)
                drawCircle(
                    color = EmergencyFlareRed.copy(alpha = 0.14f),
                    radius = r,
                    center = center,
                )
            }

            // Range line from user to storm eye
            val userPos = toOffset(userLat, userLon)
            val eyePos = toOffset(track.eyeLat, track.eyeLon)
            drawLine(
                color = SignalCyan.copy(alpha = 0.45f),
                start = userPos,
                end = eyePos,
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
            )

            // Track path
            val path = Path()
            points.forEachIndexed { idx, pt ->
                val o = toOffset(pt.lat, pt.lon)
                if (idx == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
            }
            drawPath(
                path = path,
                color = BeaconAmber,
                style = Stroke(
                    width = 5f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                ),
            )

            // Plot points + time labels
            points.forEach { pt ->
                val o = toOffset(pt.lat, pt.lon)
                drawCircle(
                    color = if (pt.isCurrentEye) EmergencyFlareRed else BeaconAmber,
                    radius = if (pt.isCurrentEye) 11f else 6.5f,
                    center = o,
                )
                val measured = textMeasurer.measure(pt.label, labelStyle)
                drawText(
                    measured,
                    topLeft = Offset(
                        (o.x - measured.size.width / 2f).coerceIn(0f, (size.width - measured.size.width).coerceAtLeast(0f)),
                        (o.y - measured.size.height - 10f).coerceAtLeast(0f),
                    ),
                )
            }

            // User GNSS dot + label
            drawCircle(color = SignalCyan, radius = 9f, center = userPos)
            drawCircle(color = Color.White, radius = 9f, center = userPos, style = Stroke(2.5f))
            val youTag = textMeasurer.measure("YOU", userLabelStyle)
            drawText(
                youTag,
                topLeft = Offset(
                    (userPos.x - youTag.size.width / 2f).coerceIn(0f, (size.width - youTag.size.width).coerceAtLeast(0f)),
                    (userPos.y + 11f).coerceAtMost((size.height - youTag.size.height).coerceAtLeast(0f)),
                ),
            )
        }
    }
}

@Composable
private fun TrackPointChip(point: CycloneTrackPoint) {
    val accent = if (point.isCurrentEye) EmergencyFlareRed else BeaconAmber
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = point.label,
                style = MonoCaptionStyle,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "${point.windSpeedKmh} km/h",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "${"%.1f".format(Locale.US, point.lat)}°N, ${"%.1f".format(Locale.US, point.lon)}°E",
                style = MonoCaptionStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NewsArticleCard(
    article: NewsArticle,
    strings: UiStrings,
    onOpenLink: () -> Unit,
) {
    val tagColor = when {
        "RED" in article.severityTag || "SEVERE" in article.severityTag -> EmergencyFlareRed
        "EVAC" in article.severityTag -> BeaconAmber
        else -> SignalCyan
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = tagColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = article.severityTag,
                        style = MonoCaptionStyle,
                        color = tagColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = article.publishedAt,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = article.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = article.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = article.source,
                    style = MaterialTheme.typography.labelMedium,
                    color = RescueEmerald,
                )
                OutlinedButton(
                    onClick = onOpenLink,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(strings.openArticle)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
