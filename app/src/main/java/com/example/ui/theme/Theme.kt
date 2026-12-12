package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.ThemeMode

data class RescueSemanticColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val emergency: Color,
    val emergencyContainer: Color,
    val info: Color,
    val infoContainer: Color
)

private val LightSemanticColors = RescueSemanticColors(
    success = SuccessGreen,
    successContainer = SuccessGreenContainer,
    warning = WarningOrange,
    warningContainer = WarningOrangeContainer,
    emergency = EmergencyRed,
    emergencyContainer = EmergencyRedContainer,
    info = InfoBlue,
    infoContainer = InfoBlueContainer
)

private val DarkSemanticColors = RescueSemanticColors(
    success = Color(0xFF4ADE80),
    successContainer = Color(0xFF143D23),
    warning = Color(0xFFFB923C),
    warningContainer = Color(0xFF4A280A),
    emergency = Color(0xFFF87171),
    emergencyContainer = Color(0xFF4B1414),
    info = Color(0xFF60A5FA),
    infoContainer = Color(0xFF172E52)
)

val LocalRescueColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealPrimaryContainer,
    onPrimaryContainer = OnTealPrimaryContainer,
    secondary = NavySecondary,
    onSecondary = Color.White,
    secondaryContainer = NavySecondaryContainer,
    onSecondaryContainer = OnNavySecondaryContainer,
    tertiary = AmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = AmberTertiaryContainer,
    onTertiaryContainer = OnAmberTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = EmergencyRed,
    onError = Color.White,
    errorContainer = EmergencyRedContainer,
    onErrorContainer = EmergencyRed
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkTealPrimary,
    onPrimary = Color(0xFF04262A),
    primaryContainer = DarkTealPrimaryContainer,
    onPrimaryContainer = DarkOnTealPrimaryContainer,
    secondary = DarkNavySecondary,
    onSecondary = Color(0xFF0F1E38),
    secondaryContainer = DarkNavySecondaryContainer,
    onSecondaryContainer = DarkOnNavySecondaryContainer,
    tertiary = DarkAmberTertiary,
    onTertiary = Color(0xFF3A2102),
    tertiaryContainer = DarkAmberTertiaryContainer,
    onTertiaryContainer = DarkOnAmberTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF4B1414),
    onErrorContainer = Color(0xFFFECACA)
)

val RescueShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun StreetAnimalRescueTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val semanticColors = if (isDark) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalRescueColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = RescueShapes,
            content = content
        )
    }
}
