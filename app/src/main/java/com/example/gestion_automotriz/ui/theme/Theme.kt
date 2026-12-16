package com.example.gestion_automotriz.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Colores institucionales del taller automotriz
val RedPrimary = Color(0xFFB71C1C)
val RedSecondary = Color(0xFFD32F2F)
val LightBackground = Color(0xFFF8F9FA)
val CardLightBackground = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFF1F3F5)

private val LightColorScheme = lightColorScheme(
    primary = RedPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFEBEE),
    onPrimaryContainer = Color(0xFF5C000B),
    secondary = RedSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3F2FD),
    onSecondaryContainer = Color(0xFF0D47A1),
    background = LightBackground,
    onBackground = Color(0xFF1A1A1A),
    surface = CardLightBackground,
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = Color(0xFF2B2D42),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF8A80),
    onPrimary = Color(0xFF69000D),
    primaryContainer = Color(0xFF98222E),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFFFFB4AB),
    onSecondary = Color(0xFF561E1E),
    background = Color(0xFF121212),
    onBackground = Color(0xFFF8F9FA),
    surface = Color(0xFF1E1E1E),
    onSurface = Color(0xFFF8F9FA),
    surfaceVariant = Color(0xFF2C2C2C),
    onSurfaceVariant = Color(0xFFE2E8F0)
)

@Composable
fun AppTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
