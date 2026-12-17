package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Fixed spacing scale (4, 8, 12, 16, 24 dp) used consistently across every screen.
 */
object FestSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
}

/**
 * Unified corner radius, elevation, and touch-target dimensions for the Kashi Yuva Mahotsav design system.
 */
object FestDimens {
    val CornerRadius = 0.dp
    val CardElevation = 0.dp
    val BorderWidth = 1.dp
    val MinTouchTarget = 48.dp
    val CardShape = RoundedCornerShape(0.dp)
    val PillShape = RoundedCornerShape(2.dp)
}

object FestCardDefaults {
    @Composable
    fun colors(containerColor: Color = MaterialTheme.colorScheme.surface): CardColors =
        CardDefaults.cardColors(containerColor = containerColor)

    @Composable
    fun elevation(): CardElevation =
        CardDefaults.cardElevation(defaultElevation = FestDimens.CardElevation)

    @Composable
    fun border(color: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)): BorderStroke =
        BorderStroke(FestDimens.BorderWidth, color)
}

val LocalFestDarkTheme = staticCompositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFFF7941D),
    onPrimary = Color(0xFF3A1A1A),
    primaryContainer = BhuSaffronContainer,
    onPrimaryContainer = BhuOnSaffronContainer,
    secondary = Color(0xFF7E1616),
    onSecondary = Color.White,
    secondaryContainer = BhuMaroonContainer,
    onSecondaryContainer = BhuOnMaroonContainer,
    tertiary = KashiGold,
    onTertiary = BhuInk,
    background = BhuCream,
    onBackground = BhuInk,
    surface = BhuIvory,
    onSurface = BhuInk,
    surfaceVariant = BhuSand,
    onSurfaceVariant = BhuInkMuted,
    outline = BhuSandBorder,
    error = AlertCrimson,
    onError = Color.White,
    errorContainer = AlertCrimsonContainer,
    onErrorContainer = Color(0xFF410002)
)

private val DarkColorScheme = darkColorScheme(
    primary = BhuDarkPrimary,
    onPrimary = BhuDarkOnPrimary,
    primaryContainer = BhuDarkPrimaryContainer,
    onPrimaryContainer = BhuDarkCreamText,
    secondary = BhuDarkSecondary,
    onSecondary = BhuDarkOnSecondary,
    secondaryContainer = BhuDarkSecondaryContainer,
    onSecondaryContainer = BhuDarkCreamText,
    tertiary = KashiGold,
    onTertiary = BhuDarkOnSecondary,
    background = BhuDarkBg,
    onBackground = BhuDarkCreamText,
    surface = BhuDarkSurface,
    onSurface = BhuDarkCreamText,
    surfaceVariant = BhuDarkSurfaceVariant,
    onSurfaceVariant = BhuDarkMutedText,
    outline = BhuDarkBorder,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

// One corner radius (16.dp) across all cards, surfaces, inputs, and buttons.
val FestShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(2.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(4.dp)
)

@Composable
fun AiuYouthFestTheme(
    themeMode: String = "system",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalFestDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = FestShapes,
            content = content
        )
    }
}
