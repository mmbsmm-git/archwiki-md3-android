package dev.yuanbao.archwiki.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.materialkolor.PaletteStyle
import com.materialkolor.material3.rememberDynamicColorScheme
import dev.yuanbao.archwiki.data.Settings

/** The ten Monet styles shipped by ColorBlendr, mapped to MaterialKolor palettes. */
data class MonetStyle(val colorBlendrName: String, val label: String, val hint: String)

val MONET_STYLES = listOf(
    MonetStyle("TONAL_SPOT", "柔和", "Tonal Spot · 默认"),
    MonetStyle("SPRITZ", "淡彩", "Neutral · 近 Spritz"),
    MonetStyle("VIBRANT", "鲜艳", "Vibrant"),
    MonetStyle("EXPRESSIVE", "表现", "Expressive · M3E 默认"),
    MonetStyle("RAINBOW", "彩虹", "Rainbow"),
    MonetStyle("FRUIT_SALAD", "果盘", "Fruit Salad"),
    MonetStyle("MONOCHROMATIC", "单色", "Monochrome"),
    MonetStyle("FIDELITY", "保真", "Fidelity"),
    MonetStyle("CONTENT", "内容", "Content"),
    MonetStyle("CMF", "CMF", "2026 双种子规范"),
)

val SEED_PRESETS = listOf(
    "#1793D1" to "Arch 蓝",
    "#6750A4" to "基线紫",
    "#4285F4" to "Google 蓝",
    "#B3261E" to "砖红",
    "#006C4C" to "松绿",
    "#E8710A" to "琥珀",
    "#7D5260" to "玫瑰",
    "#3F6374" to "石板",
    "#000000" to "纯黑",
)

fun parseSeed(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (e: Exception) {
    Color(0xFF1793D1)
}

private fun cornerShapes(corner: Int): Shapes {
    val base = when (corner) {
        0 -> 6.dp
        1 -> 12.dp
        2 -> 20.dp
        else -> 28.dp
    }
    return Shapes(
        extraSmall = RoundedCornerShape(base / 2),
        small = RoundedCornerShape(base),
        medium = RoundedCornerShape(base + 4.dp),
        large = RoundedCornerShape(base + 8.dp),
        extraLarge = RoundedCornerShape(base + 16.dp),
    )
}

@Composable
fun ArchWikiTheme(settings: Settings, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (settings.darkMode) {
        1 -> false
        2 -> true
        else -> systemDark
    }
    val style = PaletteStyle.KnownStyles.getOrElse(settings.paletteStyleIndex) { PaletteStyle.TonalSpot }
    val seed = parseSeed(settings.seedHex)

    val colorScheme = when {
        settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && darkTheme ->
            dynamicDarkColorScheme(context)
        settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            dynamicLightColorScheme(context)
        else -> rememberDynamicColorScheme(
            seedColor = seed,
            isDark = darkTheme,
            isAmoled = settings.amoled,
            style = style,
            contrastLevel = settings.contrast,
        )
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        shapes = cornerShapes(settings.corner),
        content = content,
    )
}
