package com.tune.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    primaryContainer = TealSoft,
    onPrimaryContainer = TealDark,
    secondary = TealDark,
    onSecondary = Color.White,
    background = Bg,
    onBackground = Ink,
    surface = Card,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF0EFEB),
    onSurfaceVariant = Muted,
    outline = Line,
    error = Danger,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4DB6AC),
    onPrimary = Color(0xFF003732),
    primaryContainer = TealSoftDark,
    onPrimaryContainer = Color(0xFFBFEDE7),
    secondary = Color(0xFF8CD3C9),
    onSecondary = Color(0xFF003732),
    background = BgDark,
    onBackground = InkDark,
    surface = CardDark,
    onSurface = InkDark,
    surfaceVariant = Color(0xFF232726),
    onSurfaceVariant = MutedDark,
    outline = LineDark,
    error = Color(0xFFFF8A80),
    onError = Color.Black
)

@Composable
fun TuneTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = androidx.compose.material3.Typography(),
        content = content
    )
}
