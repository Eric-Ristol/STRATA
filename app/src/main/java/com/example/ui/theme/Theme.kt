package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class TelemetryColors(
    val protein: Color,
    val carbs: Color,
    val fat: Color,
    val complianceGood: Color,
    val fatigueHigh: Color
)

val LocalTelemetryColors = staticCompositionLocalOf {
    TelemetryColors(
        protein = MacroProteinLight,
        carbs = MacroCarbsLight,
        fat = MacroFatLight,
        complianceGood = ComplianceGoodLight,
        fatigueHigh = ErrorLight
    )
}

private val IronMetricLightColorScheme = lightColorScheme(
    primary = EmeraldLightPrimary,
    onPrimary = EmeraldLightOnPrimary,
    primaryContainer = EmeraldLightContainer,
    onPrimaryContainer = EmeraldLightOnContainer,
    secondary = CobaltLightSecondary,
    onSecondary = CobaltLightOnSecondary,
    secondaryContainer = CobaltLightContainer,
    onSecondaryContainer = CobaltLightOnContainer,
    tertiary = AmberLightTertiary,
    onTertiary = AmberLightOnTertiary,
    tertiaryContainer = AmberLightContainer,
    onTertiaryContainer = AmberLightOnContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = ErrorLight,
    onError = Color.White
)

private val IronMetricDarkColorScheme = darkColorScheme(
    primary = EmeraldDarkPrimary,
    onPrimary = EmeraldDarkOnPrimary,
    primaryContainer = EmeraldDarkContainer,
    onPrimaryContainer = EmeraldDarkOnContainer,
    secondary = CobaltDarkSecondary,
    onSecondary = CobaltDarkOnSecondary,
    secondaryContainer = CobaltDarkContainer,
    onSecondaryContainer = CobaltDarkOnContainer,
    tertiary = AmberDarkTertiary,
    onTertiary = AmberDarkOnTertiary,
    tertiaryContainer = AmberDarkContainer,
    onTertiaryContainer = AmberDarkOnContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ErrorDark,
    onError = Color(0xFF3F0A0A)
)

val IronMetricShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(10.dp)
)

@Composable
fun IronMetricTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) IronMetricDarkColorScheme else IronMetricLightColorScheme
    val telemetryColors = if (darkTheme) {
        TelemetryColors(
            protein = MacroProteinDark,
            carbs = MacroCarbsDark,
            fat = MacroFatDark,
            complianceGood = ComplianceGoodDark,
            fatigueHigh = ErrorDark
        )
    } else {
        TelemetryColors(
            protein = MacroProteinLight,
            carbs = MacroCarbsLight,
            fat = MacroFatLight,
            complianceGood = ComplianceGoodLight,
            fatigueHigh = ErrorLight
        )
    }

    CompositionLocalProvider(LocalTelemetryColors provides telemetryColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = IronMetricShapes,
            content = content
        )
    }
}
