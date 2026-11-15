package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = BhuMaroon,
    onPrimary = Color.White,
    primaryContainer = BhuMaroonContainer,
    onPrimaryContainer = BhuOnMaroonContainer,
    secondary = BhuSaffron,
    onSecondary = Color.White,
    secondaryContainer = BhuSaffronContainer,
    onSecondaryContainer = BhuOnSaffronContainer,
    tertiary = BhuSaffronDeep,
    onTertiary = Color.White,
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
    tertiary = BhuSaffron,
    onTertiary = Color.White,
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

val FestShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = FestShapes,
        content = content
    )
}
