package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MaritimeDarkColorScheme = darkColorScheme(
    primary = SignalCyan,
    onPrimary = AbyssalNavy,
    primaryContainer = SignalCyanContainer,
    onPrimaryContainer = MistText,
    secondary = RescueEmerald,
    onSecondary = AbyssalNavy,
    secondaryContainer = RescueEmeraldContainer,
    onSecondaryContainer = MistText,
    tertiary = BeaconAmber,
    onTertiary = AbyssalNavy,
    tertiaryContainer = BeaconAmberContainer,
    onTertiaryContainer = MistText,
    background = AbyssalNavy,
    onBackground = MistText,
    surface = StormSlate,
    onSurface = MistText,
    surfaceVariant = RaisedDeck,
    onSurfaceVariant = MutedSeaText,
    outline = MarineBorder,
    error = EmergencyFlareRed,
    onError = Color.White,
    errorContainer = EmergencyFlareContainer,
    onErrorContainer = MistText,
)

private val DaylightSeaColorScheme = lightColorScheme(
    primary = SignalCyanDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F4FF),
    onPrimaryContainer = DeepNavyInk,
    secondary = RescueEmeraldDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = DeepNavyInk,
    tertiary = BeaconAmberDark,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = DeepNavyInk,
    background = SeafoamLight,
    onBackground = DeepNavyInk,
    surface = DeckWhite,
    onSurface = DeepNavyInk,
    surfaceVariant = SoftMarineCard,
    onSurfaceVariant = SlateInk,
    outline = LightMarineBorder,
    error = EmergencyFlareDark,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = DeepNavyInk,
)

val SagarShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
)

@Composable
fun SagarRakshaTheme(
    daylightSeaMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (daylightSeaMode) DaylightSeaColorScheme else MaritimeDarkColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = SagarTypography,
        shapes = SagarShapes,
        content = content,
    )
}
