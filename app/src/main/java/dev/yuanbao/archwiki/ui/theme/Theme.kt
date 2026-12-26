package dev.yuanbao.archwiki.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Arch Linux-ish blue, used as the fallback palette on Android < 12.
private val ArchBlueDark = Color(0xFF7FCBFF)

private val LightColors = lightColorScheme(
    primary = Color(0xFF006494),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC7E7FF),
    onPrimaryContainer = Color(0xFF001E30),
    secondary = Color(0xFF50606C),
    secondaryContainer = Color(0xFFD3E5F3),
    surface = Color(0xFFFBFDFD),
    surfaceVariant = Color(0xFFDDE4E9),
    onSurface = Color(0xFF191C1E),
)

private val DarkColors = darkColorScheme(
    primary = ArchBlueDark,
    onPrimary = Color(0xFF00344A),
    primaryContainer = Color(0xFF004C69),
    onPrimaryContainer = Color(0xFFC7E7FF),
    secondary = Color(0xFFB8C8D6),
    secondaryContainer = Color(0xFF394852),
    surface = Color(0xFF191C1E),
    surfaceVariant = Color(0xFF40484D),
    onSurface = Color(0xFFE1E3E4),
)

@Composable
fun ArchWikiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    // Material You: on Android 12+ the palette follows the system wallpaper.
    val colorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && darkTheme ->
            dynamicDarkColorScheme(context)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}
