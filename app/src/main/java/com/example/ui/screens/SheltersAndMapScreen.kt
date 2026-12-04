package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.localization.LocalizedStrings
import com.example.localization.UiStrings
import com.example.model.EvacuationVehicle
import com.example.model.FacilityCategory
import com.example.model.GeoMath
import com.example.model.ShelterFilter
import com.example.model.ShelterPoint
import com.example.ui.MaritimeSafetyUiState
import com.example.ui.components.IndiaOfflineVectorMap
import com.example.ui.components.OsmMaritimeMapView
import com.example.ui.components.dialPhoneNumber
import com.example.ui.theme.BeaconAmber
import com.example.ui.theme.EmergencyFlareRed
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.RescueEmerald
import com.example.ui.theme.SignalCyan
import java.util.Locale

@Composable
fun SheltersAndMapScreen(
    uiState: MaritimeSafetyUiState,
    strings: UiStrings,
    compassHeadingDeg: Float = 0f,
    onSelectFilter: (ShelterFilter) -> Unit,
    onSelectShelterAndRoute: (ShelterPoint) -> Unit,
    onClearRoute: () -> Unit,
    onOpenSearch: () -> Unit,
    onToggleOnlineMap: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var isMapFullscreen by remember { mutableStateOf(false) }
    var compactMapHeight by remember { mutableStateOf(false) }
    var recenterTrigger by remember { mutableIntStateOf(0) }
    var focusedVehicle by remember { mutableStateOf<EvacuationVehicle?>(null) }

    val activeAnchorLat = uiState.searchedLocation?.lat ?: uiState.gnss.lat
    val activeAnchorLon = uiState.searchedLocation?.lon ?: uiState.gnss.lon

    val filteredShelters = remember(uiState.shelters, uiState.shelterFilter) {
        when (uiState.shelterFilter) {
            ShelterFilter.ALL -> uiState.shelters
            ShelterFilter.OPEN_ONLY -> uiState.shelters.filter { it.isOpenNow }
            ShelterFilter.CYCLONE_SHELTER -> uiState.shelters.filter { it.category == FacilityCategory.CYCLONE_SHELTER }
            ShelterFilter.HOSPITAL -> uiState.shelters.filter { it.category == FacilityCategory.HOSPITAL }
            ShelterFilter.SCHOOL -> uiState.shelters.filter { it.category == FacilityCategory.SCHOOL }
            ShelterFilter.UNIVERSITY -> uiState.shelters.filter { it.category == FacilityCategory.UNIVERSITY }
        }
    }

    if (isMapFullscreen) {
        BackHandler { isMapFullscreen = false }
        FullscreenInteractiveMapDialog(
            uiState = uiState,
            filteredShelters = filteredShelters,
            strings = strings,
            compassHeadingDeg = compassHeadingDeg,
            recenterTrigger = recenterTrigger,
            focusedVehicle = focusedVehicle,
            onSelectFilter = onSelectFilter,
            onSelectShelter = { s ->
                focusedVehicle = null
                onSelectShelterAndRoute(s)
            },
            onSelectVehicle = { v -> focusedVehicle = v },
            onRecenterGnss = {
                focusedVehicle = null
                recenterTrigger++
            },
            onClearRoute = {
                focusedVehicle = null
                onClearRoute()
            },
            onOpenSearch = onOpenSearch,
            onToggleOnlineMap = onToggleOnlineMap,
            onExitFullscreen = { isMapFullscreen = false },
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // Use side-by-side split only on tall wide tablets; phones (portrait or landscape) get unified full-page scroll
        val isWideTablet = maxWidth >= 700.dp && maxHeight >= 520.dp

        if (isWideTablet) {
            Column(modifier = Modifier.fillMaxSize()) {
                MapControlHeaderRow(
                    uiState = uiState,
                    strings = strings,
                    compactMapHeight = compactMapHeight,
                    showHeightToggle = false,
                    onOpenSearch = onOpenSearch,
                    onToggleOnlineMap = onToggleOnlineMap,
                    onToggleCompactMap = { compactMapHeight = !compactMapHeight },
                    onExpandFullscreen = { isMapFullscreen = true },
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MapContainerCard(
                        uiState = uiState,
                        filteredShelters = filteredShelters,
                        strings = strings,
                        compassHeadingDeg = compassHeadingDeg,
                        isFullscreen = false,
                        recenterTrigger = recenterTrigger,
                        focusedVehicle = focusedVehicle,
                        onSelectShelter = { s ->
                            focusedVehicle = null
                            onSelectShelterAndRoute(s)
                        },
                        onSelectVehicle = { v -> focusedVehicle = v },
                        onRecenterGnss = {
                            focusedVehicle = null
                            recenterTrigger++
                        },
                        onClearRoute = {
                            focusedVehicle = null
                            onClearRoute()
                        },
                        onToggleFullscreen = { isMapFullscreen = true },
                        modifier = Modifier
                            .weight(1.35f)
                            .fillMaxHeight(),
                    )
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item {
                            ShelterFilterChipsRow(
                                selectedFilter = uiState.shelterFilter,
                                strings = strings,
                                onSelectFilter = onSelectFilter,
                            )
                        }
                        item {
                            EvacuationVehiclesStrip(
                                vehicles = uiState.evacuationVehicles,
                                userLat = activeAnchorLat,
                                userLon = activeAnchorLon,
                                focusedVehicle = focusedVehicle,
                                strings = strings,
                                onSelectVehicle = { v ->
                                    focusedVehicle = if (focusedVehicle?.id == v.id) null else v
                                },
                            )
                        }
                        if (filteredShelters.isEmpty()) {
                            item {
                                EmptySheltersCard(strings.noSheltersMatch)
                            }
                        } else {
                            items(filteredShelters, key = { it.id }) { shelter ->
                                ShelterItemCard(
                                    shelter = shelter,
                                    isSelected = uiState.selectedShelter?.id == shelter.id,
                                    strings = strings,
                                    onRouteHere = {
                                        focusedVehicle = null
                                        onSelectShelterAndRoute(shelter)
                                    },
                                    onCallFacility = { dialPhoneNumber(context, shelter.phone) },
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val mapHeight = if (compactMapHeight) 225.dp else 360.dp
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    MapControlHeaderRow(
                        uiState = uiState,
                        strings = strings,
                        compactMapHeight = compactMapHeight,
                        showHeightToggle = true,
                        onOpenSearch = onOpenSearch,
                        onToggleOnlineMap = onToggleOnlineMap,
                        onToggleCompactMap = { compactMapHeight = !compactMapHeight },
                        onExpandFullscreen = { isMapFullscreen = true },
                        horizontalPadding = 0.dp,
                    )
                }

                item {
                    MapContainerCard(
                        uiState = uiState,
                        filteredShelters = filteredShelters,
                        strings = strings,
                        compassHeadingDeg = compassHeadingDeg,
                        isFullscreen = false,
                        recenterTrigger = recenterTrigger,
                        focusedVehicle = focusedVehicle,
                        onSelectShelter = { s ->
                            focusedVehicle = null
                            onSelectShelterAndRoute(s)
                        },
                        onSelectVehicle = { v -> focusedVehicle = v },
                        onRecenterGnss = {
                            focusedVehicle = null
                            recenterTrigger++
                        },
                        onClearRoute = {
                            focusedVehicle = null
                            onClearRoute()
                        },
                        onToggleFullscreen = { isMapFullscreen = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(mapHeight),
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val searchedPlace = uiState.searchedLocation?.label?.substringBefore(",")
                        Text(
                            text = if (searchedPlace != null) {
                                "Nearest Safe Shelters • $searchedPlace (${filteredShelters.size})"
                            } else {
                                "${strings.sheltersTitle} (${filteredShelters.size})"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    ShelterFilterChipsRow(
                        selectedFilter = uiState.shelterFilter,
                        strings = strings,
                        onSelectFilter = onSelectFilter,
                    )
                }

                item {
                    EvacuationVehiclesStrip(
                        vehicles = uiState.evacuationVehicles,
                        userLat = activeAnchorLat,
                        userLon = activeAnchorLon,
                        focusedVehicle = focusedVehicle,
                        strings = strings,
                        onSelectVehicle = { v ->
                            focusedVehicle = if (focusedVehicle?.id == v.id) null else v
                        },
                    )
                }

                if (filteredShelters.isEmpty()) {
                    item {
                        EmptySheltersCard(strings.noSheltersMatch)
                    }
                } else {
                    items(filteredShelters, key = { it.id }) { shelter ->
                        ShelterItemCard(
                            shelter = shelter,
                            isSelected = uiState.selectedShelter?.id == shelter.id,
                            strings = strings,
                            onRouteHere = {
                                focusedVehicle = null
                                onSelectShelterAndRoute(shelter)
                            },
                            onCallFacility = { dialPhoneNumber(context, shelter.phone) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MapControlHeaderRow(
    uiState: MaritimeSafetyUiState,
    strings: UiStrings,
    compactMapHeight: Boolean,
    showHeightToggle: Boolean,
    onOpenSearch: () -> Unit,
    onToggleOnlineMap: (Boolean) -> Unit,
    onToggleCompactMap: () -> Unit,
    onExpandFullscreen: () -> Unit,
    horizontalPadding: androidx.compose.ui.unit.Dp = 12.dp,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(
            onClick = onOpenSearch,
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("shelters_search_india_btn"),
            border = BorderStroke(1.dp, SignalCyan),
            contentPadding = PaddingValues(horizontal = 10.dp),
        ) {
            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = uiState.searchedLocation?.label ?: strings.searchIndiaTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        val showingOnline = uiState.useOnlineOsmTiles && uiState.isInternetConnected
        FilterChip(
            selected = !showingOnline,
            onClick = {
                if (uiState.isInternetConnected) {
                    onToggleOnlineMap(!uiState.useOnlineOsmTiles)
                } else {
                    onToggleOnlineMap(false)
                }
            },
            leadingIcon = {
                Icon(
                    imageVector = if (showingOnline) Icons.Filled.Public else Icons.Filled.Map,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            },
            label = {
                Text(
                    text = if (showingOnline) "Online" else "Offline",
                    maxLines = 1,
                )
            },
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("map_mode_toggle_chip"),
        )

        if (showHeightToggle) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clickable(onClick = onToggleCompactMap)
                    .testTag("shelters_toggle_map_height_btn"),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Icon(
                        imageVector = if (compactMapHeight) Icons.Filled.UnfoldMore else Icons.Filled.UnfoldLess,
                        contentDescription = if (compactMapHeight) "Expand Map Height" else "Compact Map Height",
                        tint = SignalCyan,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Surface(
            color = SignalCyan.copy(alpha = 0.16f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, SignalCyan),
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clickable(onClick = onExpandFullscreen)
                .testTag("shelters_expand_map_btn"),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                Icon(
                    imageVector = Icons.Filled.Fullscreen,
                    contentDescription = "Open Fullscreen Map",
                    tint = SignalCyan,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun EvacuationVehiclesStrip(
    vehicles: List<EvacuationVehicle>,
    userLat: Double,
    userLon: Double,
    focusedVehicle: EvacuationVehicle?,
    strings: UiStrings,
    onSelectVehicle: (EvacuationVehicle) -> Unit,
) {
    Column {
        Text(
            text = "${strings.evacVehiclesTitle} (Tap to Track)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = BeaconAmber,
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(vehicles, key = { it.id }) { vehicle ->
                val distKm = GeoMath.distanceKm(userLat, userLon, vehicle.lat, vehicle.lon)
                EvacuationVehicleCard(
                    vehicle = vehicle,
                    distanceKm = distKm,
                    isFocused = focusedVehicle?.id == vehicle.id,
                    strings = strings,
                    onClick = { onSelectVehicle(vehicle) },
                )
            }
        }
    }
}

@Composable
private fun EmptySheltersCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
private fun FullscreenInteractiveMapDialog(
    uiState: MaritimeSafetyUiState,
    filteredShelters: List<ShelterPoint>,
    strings: UiStrings,
    compassHeadingDeg: Float,
    recenterTrigger: Int,
    focusedVehicle: EvacuationVehicle?,
    onSelectFilter: (ShelterFilter) -> Unit,
    onSelectShelter: (ShelterPoint) -> Unit,
    onSelectVehicle: (EvacuationVehicle) -> Unit,
    onRecenterGnss: () -> Unit,
    onClearRoute: () -> Unit,
    onOpenSearch: () -> Unit,
    onToggleOnlineMap: (Boolean) -> Unit,
    onExitFullscreen: () -> Unit,
) {
    Dialog(
        onDismissRequest = onExitFullscreen,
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
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onOpenSearch,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp),
                        border = BorderStroke(1.dp, SignalCyan),
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = uiState.searchedLocation?.label ?: strings.searchIndiaTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    val showingOnline = uiState.useOnlineOsmTiles && uiState.isInternetConnected
                    FilterChip(
                        selected = !showingOnline,
                        onClick = {
                            if (uiState.isInternetConnected) {
                                onToggleOnlineMap(!uiState.useOnlineOsmTiles)
                            } else {
                                onToggleOnlineMap(false)
                            }
                        },
                        label = { Text(if (showingOnline) "Online" else "Offline") },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    )

                    Button(
                        onClick = onExitFullscreen,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Icon(Icons.Filled.FullscreenExit, contentDescription = "Close Fullscreen Map", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Exit")
                    }
                }

                ShelterFilterChipsRow(
                    selectedFilter = uiState.shelterFilter,
                    strings = strings,
                    onSelectFilter = onSelectFilter,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                )

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    MapContainerCard(
                        uiState = uiState,
                        filteredShelters = filteredShelters,
                        strings = strings,
                        compassHeadingDeg = compassHeadingDeg,
                        isFullscreen = true,
                        recenterTrigger = recenterTrigger,
                        focusedVehicle = focusedVehicle,
                        onSelectShelter = onSelectShelter,
                        onSelectVehicle = onSelectVehicle,
                        onRecenterGnss = onRecenterGnss,
                        onClearRoute = onClearRoute,
                        onToggleFullscreen = onExitFullscreen,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun MapContainerCard(
    uiState: MaritimeSafetyUiState,
    filteredShelters: List<ShelterPoint>,
    strings: UiStrings,
    compassHeadingDeg: Float,
    isFullscreen: Boolean,
    recenterTrigger: Int,
    focusedVehicle: EvacuationVehicle?,
    onSelectShelter: (ShelterPoint) -> Unit,
    onSelectVehicle: (EvacuationVehicle) -> Unit,
    onRecenterGnss: () -> Unit,
    onClearRoute: () -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activeHeadingDeg = if (uiState.gnss.speedKnots > 1.2 && uiState.gnss.bearingDeg > 0f) {
        uiState.gnss.bearingDeg
    } else {
        compassHeadingDeg
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(if (isFullscreen) 0.dp else 18.dp),
        border = if (isFullscreen) null else BorderStroke(1.dp, SignalCyan.copy(alpha = 0.45f)),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (uiState.useOnlineOsmTiles && uiState.isInternetConnected) {
                OsmMaritimeMapView(
                    gnss = uiState.gnss,
                    home = uiState.settings.homeAddress,
                    shelters = filteredShelters,
                    selectedShelter = uiState.selectedShelter,
                    routePolyline = uiState.activeRoutePolyline,
                    vehicles = uiState.evacuationVehicles,
                    cycloneTrack = uiState.cycloneTrack,
                    onSelectShelter = onSelectShelter,
                    searchedLocation = uiState.searchedLocation,
                    mapFocusSeq = uiState.mapFocusSeq,
                    compassHeadingDeg = compassHeadingDeg,
                    isFullscreen = isFullscreen,
                    recenterTrigger = recenterTrigger,
                    focusedVehicle = focusedVehicle,
                    onToggleFullscreen = onToggleFullscreen,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(if (isFullscreen) 0.dp else 18.dp)),
                )
            } else {
                IndiaOfflineVectorMap(
                    gnss = uiState.gnss,
                    home = uiState.settings.homeAddress,
                    shelters = filteredShelters,
                    selectedShelter = uiState.selectedShelter,
                    routePolyline = uiState.activeRoutePolyline,
                    vehicles = uiState.evacuationVehicles,
                    cycloneTrack = uiState.cycloneTrack,
                    searchedLocation = uiState.searchedLocation,
                    mapFocusSeq = uiState.mapFocusSeq,
                    compassHeadingDeg = compassHeadingDeg,
                    isFullscreen = isFullscreen,
                    recenterTrigger = recenterTrigger,
                    focusedVehicle = focusedVehicle,
                    onSelectShelter = onSelectShelter,
                    onSelectVehicle = onSelectVehicle,
                    onToggleFullscreen = onToggleFullscreen,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            if (uiState.isRoutingLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    color = SignalCyan,
                )
            }

            // Bottom stack: Google Maps Live GNSS HUD Pill + My Location FAB + optional route/vehicle sheet
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Surface(
                        color = Color(0xD908131F),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF4285F4).copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(end = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF1A73E8),
                                border = BorderStroke(1.5.dp, Color.White),
                                modifier = Modifier.size(10.dp),
                            ) {}
                            Text(
                                text = "${"%.5f".format(Locale.US, uiState.gnss.lat)}°N, ${"%.5f".format(Locale.US, uiState.gnss.lon)}°E • ±${uiState.gnss.accuracyMeters.toInt()}m • ${activeHeadingDeg.toInt()}° ${GeoMath.compassCardinal(activeHeadingDeg.toDouble())}",
                                style = MonoCaptionStyle,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(onClick = onRecenterGnss)
                            .testTag("google_maps_my_location_fab"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = "Center map on your GNSS position",
                                tint = Color(0xFF1A73E8),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                val activeShelter = uiState.selectedShelter
                if (activeShelter != null) {
                    val originLat = uiState.searchedLocation?.lat ?: uiState.gnss.lat
                    val originLon = uiState.searchedLocation?.lon ?: uiState.gnss.lon
                    val bearing = GeoMath.bearingDegrees(originLat, originLon, activeShelter.lat, activeShelter.lon)
                    val cardinal = GeoMath.compassCardinal(bearing)
                    val routeDistanceKm = GeoMath.polylineDistanceKm(uiState.activeRoutePolyline)
                        .takeIf { it > 0.05 }
                        ?: activeShelter.distanceKm
                    val driveEta = maxOf(2, ((routeDistanceKm / 26.0) * 60.0).toInt())
                    val walkEta = maxOf(2, ((routeDistanceKm / 4.5) * 60.0).toInt())
                    val originLabel = uiState.searchedLocation?.label?.substringBefore(",") ?: "Your GNSS"
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, SignalCyan),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(Icons.Filled.Navigation, contentDescription = null, tint = SignalCyan, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = activeShelter.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = "Best Route ($originLabel) • ${"%.1f".format(Locale.US, routeDistanceKm)} ${strings.kmSuffix} • ${bearing.toInt()}° $cardinal • Drive ${driveEta}m / Walk ${walkEta}m",
                                    style = MonoCaptionStyle,
                                    color = SignalCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${activeShelter.address}${if (activeShelter.nearbyLandmark.isNotBlank()) " • ${activeShelter.nearbyLandmark}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { dialPhoneNumber(context, activeShelter.phone) },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = "Call ${activeShelter.name}", tint = RescueEmerald)
                            }
                            IconButton(
                                onClick = onClearRoute,
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear route")
                            }
                        }
                    }
                } else if (focusedVehicle != null) {
                    val anchorLat = uiState.searchedLocation?.lat ?: uiState.gnss.lat
                    val anchorLon = uiState.searchedLocation?.lon ?: uiState.gnss.lon
                    val distKm = GeoMath.distanceKm(anchorLat, anchorLon, focusedVehicle.lat, focusedVehicle.lon)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, BeaconAmber),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.DirectionsBus, contentDescription = null, tint = BeaconAmber, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${focusedVehicle.callsign} • ${focusedVehicle.unitType}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${"%.2f".format(Locale.US, distKm)} km away • ${focusedVehicle.speedKmh} km/h • ETA ${focusedVehicle.etaMinutes} ${strings.etaMinSuffix}",
                                    style = MonoCaptionStyle,
                                    color = BeaconAmber,
                                )
                            }
                            IconButton(
                                onClick = onClearRoute,
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear focused vehicle")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShelterFilterChipsRow(
    selectedFilter: ShelterFilter,
    strings: UiStrings,
    onSelectFilter: (ShelterFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filters = listOf(
        ShelterFilter.OPEN_ONLY to strings.filterOpenNow,
        ShelterFilter.ALL to strings.filterAll,
        ShelterFilter.CYCLONE_SHELTER to strings.categoryShelter,
        ShelterFilter.HOSPITAL to strings.categoryHospital,
        ShelterFilter.SCHOOL to strings.categorySchool,
        ShelterFilter.UNIVERSITY to strings.categoryUniversity,
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        filters.forEach { (filter, label) ->
            FilterChip(
                selected = selectedFilter == filter,
                onClick = { onSelectFilter(filter) },
                label = { Text(label, maxLines = 1) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("shelter_filter_${filter.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun EvacuationVehicleCard(
    vehicle: EvacuationVehicle,
    distanceKm: Double,
    isFocused: Boolean,
    strings: UiStrings,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .width(245.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isFocused) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, BeaconAmber.copy(alpha = if (isFocused) 1f else 0.6f)),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DirectionsBus,
                        contentDescription = vehicle.callsign,
                        tint = BeaconAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = vehicle.callsign,
                        style = MonoCaptionStyle,
                        color = BeaconAmber,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "${"%.1f".format(Locale.US, distanceKm)} km",
                    style = MonoCaptionStyle,
                    color = RescueEmerald,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = vehicle.unitType,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = vehicle.statusText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${vehicle.speedKmh} km/h • ETA ${vehicle.etaMinutes} ${strings.etaMinSuffix}",
                style = MonoCaptionStyle,
                color = SignalCyan,
            )
        }
    }
}

@Composable
private fun ShelterItemCard(
    shelter: ShelterPoint,
    isSelected: Boolean,
    strings: UiStrings,
    onRouteHere: () -> Unit,
    onCallFacility: () -> Unit,
) {
    val categoryIcon = when (shelter.category) {
        FacilityCategory.CYCLONE_SHELTER -> Icons.Filled.Shield
        FacilityCategory.HOSPITAL -> Icons.Filled.LocalHospital
        FacilityCategory.SCHOOL -> Icons.Filled.School
        FacilityCategory.UNIVERSITY -> Icons.Filled.Apartment
    }
    val statusColor = if (shelter.isOpenNow) RescueEmerald else EmergencyFlareRed

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shelter_card_${shelter.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) SignalCyan else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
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
                    Icon(
                        imageVector = categoryIcon,
                        contentDescription = LocalizedStrings.categoryLabel(strings, shelter.category),
                        tint = SignalCyan,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = shelter.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    color = statusColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = if (shelter.isOpenNow) strings.openNowBadge else strings.closedBadge,
                        style = MonoCaptionStyle,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${LocalizedStrings.categoryLabel(strings, shelter.category)} • ${shelter.address}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (shelter.nearbyLandmark.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Place,
                        contentDescription = null,
                        tint = BeaconAmber,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "${strings.landmarkLabel}: ${shelter.nearbyLandmark}",
                        style = MaterialTheme.typography.bodySmall,
                        color = BeaconAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "${shelter.openHoursLabel} • ${strings.capacityLabel}: ${shelter.capacity} • Tel: ${shelter.phone}",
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
                    text = "${"%.1f".format(Locale.US, shelter.distanceKm)} ${strings.kmSuffix} • ${shelter.etaMinutes} ${strings.etaMinSuffix}",
                    style = MonoCaptionStyle,
                    color = SignalCyan,
                    fontWeight = FontWeight.Bold,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = onCallFacility,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        border = BorderStroke(1.dp, RescueEmerald.copy(alpha = 0.7f)),
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = "Call ${shelter.name}", tint = RescueEmerald, modifier = Modifier.size(16.dp))
                    }

                    Button(
                        onClick = onRouteHere,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("route_btn_${shelter.id}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) RescueEmerald else MaterialTheme.colorScheme.primary,
                            contentColor = Color.Black,
                        ),
                    ) {
                        Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isSelected) strings.routingActive else strings.routeHere)
                    }
                }
            }
        }
    }
}
