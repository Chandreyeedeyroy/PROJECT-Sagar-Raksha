package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CoastalSeedData
import com.example.localization.UiStrings
import com.example.model.AppLanguage
import com.example.model.HomeAddressConfig
import com.example.ui.MaritimeSafetyUiState
import com.example.ui.ProfileGateState
import com.example.ui.components.buildSosLocationPayload
import com.example.ui.components.dialPhoneNumber
import com.example.ui.components.sendSmsSosToContact
import com.example.ui.theme.BeaconAmber
import com.example.ui.theme.EmergencyFlareRed
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.RescueEmerald
import com.example.ui.theme.SignalCyan
import java.util.Locale

@Composable
fun HomeSetupScreen(
    uiState: MaritimeSafetyUiState,
    strings: UiStrings,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSaveCurrentAsHome: () -> Unit,
    onSelectHomePreset: (HomeAddressConfig) -> Unit,
    onToggleDangerDrill: (Boolean) -> Unit,
    onToggleAlarmAudio: (Boolean) -> Unit,
    onTestAlarmBurst: () -> Unit,
    onToggleDaylightMode: (Boolean) -> Unit,
    onEditProfile: () -> Unit,
    onSignOut: () -> Unit,
    onOpenSos: () -> Unit,
    onOpenTacticalTools: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val profile = (uiState.profileGate as? ProfileGateState.Registered)?.profile

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Emergency SOS, All-India Helplines & Tactical Survival Kit Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, EmergencyFlareRed.copy(alpha = 0.75f)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SOS & All-India Rescue Helplines",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmergencyFlareRed,
                            )
                            Text(
                                text = "112 National • 1554 Coast Guard • 1078 NDRF • Live GNSS SMS",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = onOpenSos,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("home_open_sos_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmergencyFlareRed,
                                contentColor = Color.White,
                            ),
                        ) {
                            Icon(Icons.Filled.Sos, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SOS", fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenTacticalTools,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("home_open_tools_btn"),
                        border = BorderStroke(1.dp, SignalCyan),
                    ) {
                        Icon(Icons.Filled.Build, contentDescription = null, tint = SignalCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Tactical Tools, Torch SOS & Survival Guide", color = SignalCyan)
                    }
                }
            }
        }

        // Registered Profile & Emergency Contacts Card
        if (profile != null) {
            val sosPayload = buildSosLocationPayload(
                profile = profile,
                gnss = uiState.gnss,
                nearestShelter = uiState.safetyAlert.nearestOpenShelter,
            )
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SignalCyan.copy(alpha = 0.65f)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.Person, contentDescription = null, tint = SignalCyan)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.fullName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Mobile: ${profile.mobileNumber}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SignalCyan,
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.ContactPhone, contentDescription = null, tint = RescueEmerald, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Emergency Contacts (${profile.emergencyContacts.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        profile.emergencyContacts.forEach { contact ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = contact.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = contact.phone,
                                            style = MonoCaptionStyle,
                                            color = SignalCyan,
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        IconButton(
                                            onClick = { sendSmsSosToContact(context, contact.phone, sosPayload) },
                                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Sms,
                                                contentDescription = "Send SOS SMS to ${contact.name}",
                                                tint = BeaconAmber,
                                            )
                                        }
                                        IconButton(
                                            onClick = { dialPhoneNumber(context, contact.phone) },
                                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Call,
                                                contentDescription = "Call ${contact.name}",
                                                tint = RescueEmerald,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onEditProfile,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("edit_profile_btn"),
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit Profile & Contacts")
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("sign_out_btn"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Sign Out")
                            }
                        }
                    }
                }
            }
        }

        // Home Safe Coordinates Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, RescueEmerald.copy(alpha = 0.65f)),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.Home, contentDescription = null, tint = RescueEmerald)
                        Text(
                            text = strings.homeAddressTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = uiState.settings.homeAddress.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${"%.4f".format(Locale.US, uiState.settings.homeAddress.lat)}° N, ${"%.4f".format(Locale.US, uiState.settings.homeAddress.lon)}° E",
                        style = MonoCaptionStyle,
                        color = SignalCyan,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onSaveCurrentAsHome,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("set_current_gnss_home_btn"),
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.useCurrentGnssAsHome)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = strings.selectCoastalPortPreset,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    CoastalSeedData.indiaLocationPresets.forEach { preset ->
                        val isCurrent = preset.label == uiState.settings.homeAddress.label
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable { onSelectHomePreset(preset) }
                                .testTag("india_preset_${preset.label.take(6).lowercase()}"),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCurrent) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                            ),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.LocationCity, contentDescription = null, tint = SignalCyan, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    )
                                }
                                if (isCurrent) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = RescueEmerald)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Language Selection Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = SignalCyan)
                        Text(
                            text = strings.languageTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    AppLanguage.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { lang ->
                                val selected = lang == uiState.settings.language
                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable { onSelectLanguage(lang) }
                                        .testTag("settings_lang_${lang.code}"),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                    ),
                                    border = if (selected) BorderStroke(1.5.dp, SignalCyan) else null,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = lang.nativeName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        )
                                        if (selected) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SignalCyan, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Danger Drill Testing Toggle, Audio Alarm & Display Settings
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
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
                            Icon(Icons.Filled.Science, contentDescription = null, tint = EmergencyFlareRed)
                            Column {
                                Text("Danger Drill Mode (Testing)", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = "Keep OFF unless testing storm siren & drills",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(
                            checked = uiState.settings.dangerDrillEnabled,
                            onCheckedChange = onToggleDangerDrill,
                            modifier = Modifier.testTag("settings_danger_drill_switch"),
                        )
                    }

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
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = SignalCyan)
                            Text(strings.alarmAudioTitle, style = MaterialTheme.typography.bodyLarge)
                        }
                        Switch(
                            checked = uiState.settings.alarmAudioEnabled,
                            onCheckedChange = onToggleAlarmAudio,
                            modifier = Modifier.testTag("alarm_audio_switch"),
                        )
                    }

                    OutlinedButton(
                        onClick = onTestAlarmBurst,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("test_alarm_btn"),
                    ) {
                        Text("Test Siren & Voice Alert (${uiState.settings.language.nativeName})")
                    }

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
                            Icon(Icons.Filled.WbSunny, contentDescription = null, tint = SignalCyan)
                            Text(strings.daylightModeTitle, style = MaterialTheme.typography.bodyLarge)
                        }
                        Switch(
                            checked = uiState.settings.daylightSeaMode,
                            onCheckedChange = onToggleDaylightMode,
                            modifier = Modifier.testTag("daylight_mode_switch"),
                        )
                    }
                }
            }
        }
    }
}
