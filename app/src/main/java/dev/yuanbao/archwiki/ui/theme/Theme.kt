package dev.yuanbao.archwiki.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.materialkolor.PaletteStyle
import com.materialkolor.material3.rememberDynamicColorScheme

@Composable
fun ArchWikiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    seed: Color = Color(0xFF1793D1),
    paletteStyle: PaletteStyle = PaletteStyle.TonalSpot,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && darkTheme ->
            dynamicDarkColorScheme(context)
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            dynamicLightColorScheme(context)
        else -> rememberDynamicColorScheme(
            seedColor = seed,
            isDark = darkTheme,
            style = paletteStyle,
        )
    }
    MaterialExpressiveTheme(colorScheme = colorScheme, content = content)
}
