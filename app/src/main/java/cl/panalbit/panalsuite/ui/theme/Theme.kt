package cl.panalbit.panalsuite.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF1F4E9C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9E3FF),
    onPrimaryContainer = Color(0xFF001B3F),
    secondary = Color(0xFF565F71),
    background = Color(0xFFF9F9FF),
    surface = Color(0xFFF9F9FF),
    onSurface = Color(0xFF1A1B20)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFAEC6FF),
    onPrimary = Color(0xFF002D6C),
    primaryContainer = Color(0xFF00429B),
    onPrimaryContainer = Color(0xFFD9E3FF),
    background = Color(0xFF111318),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE2E2E9)
)

@Composable
fun PanalSuiteTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, content = content)
}
