package pl.chrup.app.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pl.chrup.app.data.ThemeVariant
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

data class ChrupTokens(
    val bg: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val heroBg: Color,
    val heroSubText: Color,
    val ink: Color,
    val mutedInk: Color,
    val accent: Color,
    val borderWidth: Dp,
    val shadowOffset: Dp,
    val radius: Dp
)

val CreamTokens = ChrupTokens(
    bg = Color(0xFFFFFDF5),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFF3EFE1),
    heroBg = Color(0xFF1A1A1A),
    heroSubText = Color(0xFFD4D4D4),
    ink = Color(0xFF111111),
    mutedInk = Color(0xFF555555),
    accent = Color(0xFFFED001),
    borderWidth = 2.5.dp,
    shadowOffset = 4.dp,
    radius = 14.dp
)

val CleanWhiteTokens = CreamTokens.copy(
    bg = Color(0xFFF8F9FA),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFECEFF3)
)

val WarmPaperTokens = CreamTokens.copy(
    bg = Color(0xFFF6EFE2),
    surface = Color(0xFFFFFBF2),
    surfaceMuted = Color(0xFFEAE0CE),
    ink = Color(0xFF1B1612),
    heroBg = Color(0xFF231D17)
)

fun tokensFor(variant: ThemeVariant): ChrupTokens = when (variant) {
    ThemeVariant.CREAM -> CreamTokens
    ThemeVariant.WHITE -> CleanWhiteTokens
    ThemeVariant.PAPER -> WarmPaperTokens
}

val LocalChrupTokens = staticCompositionLocalOf { CreamTokens }

val NeoPaletteHexes = listOf(
    "#FE4E4B", "#36C36F", "#FED001", "#FB841B",
    "#40B9F5", "#FF6CB5", "#8B5EF2", "#C92E2F",
    "#0F766E", "#B45309", "#FFEFC2", "#E5E7EB"
)

fun String.toComposeColor(): Color =
    runCatching { Color(android.graphics.Color.parseColor(this)) }.getOrDefault(Color(0xFFE5E7EB))

fun contrastingInk(bg: Color): Color {
    fun linearize(c: Float): Double =
        if (c <= 0.03928f) (c / 12.92f).toDouble() else ((c + 0.055f) / 1.055f).toDouble().pow(2.4)
    val lum = 0.2126 * linearize(bg.red) + 0.7152 * linearize(bg.green) + 0.0722 * linearize(bg.blue)
    val contrastBlack = (lum + 0.05) / 0.055
    val contrastWhite = 1.05 / (lum + 0.05)
    return if (contrastBlack >= contrastWhite) Color(0xFF111111) else Color.White
}

private val plLocale = Locale.forLanguageTag("pl-PL")

fun formatPacks(packs: Float): String {
    val isWhole = abs(packs - packs.toInt()) < 0.01f
    return if (isWhole) packs.toInt().toString()
    else String.format(plLocale, "%.1f", packs)
}

fun formatGrams(grams: Int): String = "$grams g"

fun formatWeight(grams: Int, useKg: Boolean): String {
    return if (useKg && grams >= 1000) {
        String.format(plLocale, "%.1f kg", grams / 1000.0)
    } else {
        "$grams g"
    }
}

fun formatWeightFloat(grams: Float, useKg: Boolean): String {
    return if (useKg && grams >= 1000f) {
        String.format(plLocale, "%.1f kg", grams / 1000.0)
    } else {
        String.format(plLocale, "%.0f g", grams)
    }
}

fun formatWeightChartLabel(grams: Int, useKg: Boolean): String {
    return if (useKg && grams >= 1000) {
        String.format(plLocale, "%.1f kg", grams / 1000.0)
    } else {
        grams.toString()
    }
}

fun formatKg(grams: Int): String = formatWeight(grams, useKg = true)

fun formatPercent(share: Float): String {
    val pct = (share.coerceIn(0f, 1f) * 100f)
    return if (pct > 0f && pct < 1f) "<1%" else "${pct.roundToInt()}%"
}
