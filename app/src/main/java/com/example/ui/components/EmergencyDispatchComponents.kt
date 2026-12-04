package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.EmergencyContact
import com.example.model.GnssTelemetryState
import com.example.model.ShelterPoint
import com.example.model.UserProfile
import com.example.ui.theme.BeaconAmber
import com.example.ui.theme.EmergencyFlareRed
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.RescueEmerald
import com.example.ui.theme.SignalCyan
import java.util.Locale

data class NationalHelpline(
    val title: String,
    val number: String,
    val subtitle: String,
)

val IndiaEmergencyHelplines = listOf(
    NationalHelpline("National Emergency", "112", "Police, Fire & All-India Distress"),
    NationalHelpline("Indian Coast Guard SAR", "1554", "Maritime Sea Search & Rescue"),
    NationalHelpline("NDRF Cyclone Relief", "1078", "National Disaster Response Force"),
    NationalHelpline("State Disaster Control", "1070", "24/7 Cyclone & Flood Control Room"),
    NationalHelpline("Emergency Ambulance", "108", "Medical Evacuation & Trauma"),
)

fun dialPhoneNumber(context: Context, phone: String) {
    val clean = phone.trim()
    if (clean.isEmpty()) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")))
    }
}

fun buildSosLocationPayload(
    profile: UserProfile?,
    gnss: GnssTelemetryState,
    nearestShelter: ShelterPoint?,
): String {
    val name = profile?.fullName ?: "SagarRaksha User"
    val mobile = profile?.mobileNumber?.takeIf { it.isNotBlank() } ?: "Not specified"
    val coords = "${"%.5f".format(Locale.US, gnss.lat)}, ${"%.5f".format(Locale.US, gnss.lon)}"
    val mapsUrl = "https://maps.google.com/?q=${"%.5f".format(Locale.US, gnss.lat)},${"%.5f".format(Locale.US, gnss.lon)}"
    val shelterInfo = nearestShelter?.let {
        "${it.name} (${"%.1f".format(Locale.US, it.distanceKm)} km)"
    } ?: "Searching nearest open shelter"
    return "SOS EMERGENCY - $name ($mobile)\n" +
        "NavIC/GNSS Coords: $coords (Acc ±${gnss.accuracyMeters.toInt()}m)\n" +
        "Map: $mapsUrl\n" +
        "Nearest Shelter: $shelterInfo"
}

fun sendSmsSosToContact(context: Context, phone: String, message: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:${phone.trim()}")
            putExtra("sms_body", message)
        }
        context.startActivity(intent)
    }
}

fun shareGnssPositionChooser(context: Context, message: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "SagarRaksha NavIC/GNSS SOS Position")
            putExtra(Intent.EXTRA_TEXT, message)
        }
        context.startActivity(Intent.createChooser(intent, "Share Emergency GNSS Position"))
    }
}

@Composable
fun SosHelplineDialog(
    profile: UserProfile?,
    gnss: GnssTelemetryState,
    nearestShelter: ShelterPoint?,
    context: Context,
    onOpenTools: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val sosMessage = buildSosLocationPayload(profile, gnss, nearestShelter)
    val registeredContacts: List<EmergencyContact> = profile?.emergencyContacts.orEmpty()

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, EmergencyFlareRed),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.Sos, contentDescription = null, tint = EmergencyFlareRed, modifier = Modifier.size(26.dp))
                        Text(
                            text = "SOS Dispatch & Helplines",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close SOS dialog")
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        Surface(
                            color = EmergencyFlareRed.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmergencyFlareRed.copy(alpha = 0.5f)),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "LIVE GNSS: ${"%.5f".format(Locale.US, gnss.lat)}°N, ${"%.5f".format(Locale.US, gnss.lon)}°E",
                                    style = MonoCaptionStyle,
                                    color = SignalCyan,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Button(
                                    onClick = { shareGnssPositionChooser(context, sosMessage) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("share_gnss_sos_btn"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmergencyFlareRed,
                                        contentColor = Color.White,
                                    ),
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share Live GNSS SOS Message", fontWeight = FontWeight.Bold)
                                }
                                if (onOpenTools != null) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = {
                                            onDismiss()
                                            onOpenTools()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp),
                                        border = BorderStroke(1.dp, BeaconAmber),
                                    ) {
                                        Text("Open Morse Torch, Beacon & VHF Script", color = BeaconAmber, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    if (registeredContacts.isNotEmpty()) {
                        item {
                            Text(
                                text = "Your Registered Emergency Contacts",
                                style = MaterialTheme.typography.labelLarge,
                                color = RescueEmerald,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        items(registeredContacts) { contact ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                border = BorderStroke(1.dp, RescueEmerald.copy(alpha = 0.5f)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Filled.ContactPhone, contentDescription = null, tint = RescueEmerald)
                                        Column {
                                            Text(contact.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(contact.phone, style = MonoCaptionStyle, color = SignalCyan)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(
                                            onClick = { sendSmsSosToContact(context, contact.phone, sosMessage) },
                                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                                        ) {
                                            Icon(Icons.Filled.Sms, contentDescription = "SMS SOS to ${contact.name}", tint = BeaconAmber)
                                        }
                                        IconButton(
                                            onClick = { dialPhoneNumber(context, contact.phone) },
                                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                                        ) {
                                            Icon(Icons.Filled.Call, contentDescription = "Call ${contact.name}", tint = RescueEmerald)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "All-India Rescue & Disaster Helplines",
                            style = MaterialTheme.typography.labelLarge,
                            color = SignalCyan,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    items(IndiaEmergencyHelplines) { helpline ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { dialPhoneNumber(context, helpline.number) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(helpline.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(helpline.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(
                                    onClick = { dialPhoneNumber(context, helpline.number) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                    border = BorderStroke(1.dp, SignalCyan),
                                ) {
                                    Icon(Icons.Filled.Call, contentDescription = "Call ${helpline.number}", modifier = Modifier.size(16.dp), tint = SignalCyan)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(helpline.number, style = MonoCaptionStyle, color = SignalCyan, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
