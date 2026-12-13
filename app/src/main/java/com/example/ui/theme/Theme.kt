package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ApexDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = CarbonMidnight,
    primaryContainer = ColorTokens.CyanContainer,
    onPrimaryContainer = IceWhite,
    secondary = NitroCrimson,
    onSecondary = IceWhite,
    secondaryContainer = ColorTokens.CrimsonContainer,
    onSecondaryContainer = IceWhite,
    tertiary = ChampionshipGold,
    onTertiary = CarbonMidnight,
    background = CarbonMidnight,
    onBackground = IceWhite,
    surface = AsphaltDeep,
    onSurface = IceWhite,
    surfaceVariant = PitSlate,
    onSurfaceVariant = SteelGray,
    outline = PitCardBorder,
    error = NitroCrimson,
    onError = IceWhite
)

private object ColorTokens {
    val CyanContainer = androidx.compose.ui.graphics.Color(0xFF003847)
    val CrimsonContainer = androidx.compose.ui.graphics.Color(0xFF4A0E1C)
}

val ApexShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ApexDriftTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ApexDarkColorScheme,
        typography = ApexTypography,
        shapes = ApexShapes,
        content = content
    )
}
