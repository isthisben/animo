package com.animo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import com.animo.R

enum class FlamePalette { EMBER, COOL }

data class AnimoTokens(
    // Surfaces
    val bgWarm: Color,
    val bgWarmDeep: Color,
    val card: Color,
    val cardBorder: Color,
    val hairline: Color,
    // Glass — frosted variant for cards/tab bar
    val glass: Color,         // semi-transparent card fill
    val glassEdge: Color,     // 1px white inner stroke
    val glassShadow: Color,   // warm ember shadow underlay
    // Ink
    val ink: Color,
    val inkSoft: Color,
    val inkDark: Color,
    // Ember ramp
    val emberDeep: Color,
    val emberBase: Color,
    val emberMid: Color,
    val emberHot: Color,
    val emberGlow: Color,
    // Misc
    val coolDeep: Color,
    val chipNeutralBg: Color,
    val chipWarmBg: Color,
    val chipCoolBg: Color,
    val chipDangerBg: Color,
    val danger: Color,
    // Type
    val fontDisplay: FontFamily,
    val fontSans: FontFamily,
    val fontMono: FontFamily,
    // Flame default
    val flamePalette: FlamePalette = FlamePalette.EMBER,
)

private val googleFontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs,
)

private val instrumentSerif = FontFamily(
    Font(
        googleFont = GoogleFont("Instrument Serif"),
        fontProvider = googleFontProvider,
        weight = FontWeight.Normal,
        style = FontStyle.Normal,
    ),
    Font(
        googleFont = GoogleFont("Instrument Serif"),
        fontProvider = googleFontProvider,
        weight = FontWeight.Normal,
        style = FontStyle.Italic,
    ),
)

private val inter = FontFamily(
    Font(googleFont = GoogleFont("Inter"), fontProvider = googleFontProvider, weight = FontWeight.Normal),
    Font(googleFont = GoogleFont("Inter"), fontProvider = googleFontProvider, weight = FontWeight.Medium),
    Font(googleFont = GoogleFont("Inter"), fontProvider = googleFontProvider, weight = FontWeight.SemiBold),
    Font(googleFont = GoogleFont("Inter"), fontProvider = googleFontProvider, weight = FontWeight.Bold),
)

private val jetbrainsMono = FontFamily(
    Font(googleFont = GoogleFont("JetBrains Mono"), fontProvider = googleFontProvider, weight = FontWeight.Normal),
    Font(googleFont = GoogleFont("JetBrains Mono"), fontProvider = googleFontProvider, weight = FontWeight.Medium),
)

private val EmberTokens = AnimoTokens(
    bgWarm = Color(0xFFFAF3E8),
    bgWarmDeep = Color(0xFFF3E5D0),
    card = Color(0xFFFFFAF0),
    cardBorder = Color(0xFFE8DCC4),
    hairline = Color(0xFFE8DCC4),
    glass = Color(0xCCFFFAF0),       // 80% alpha cream
    glassEdge = Color(0x60FFFFFF),    // soft white inner highlight
    glassShadow = Color(0x227A1E0A),  // warm ember underlay
    ink = Color(0xFF2A1810),
    inkSoft = Color(0xFF78604C),
    inkDark = Color(0xFF1A1108),
    emberDeep = Color(0xFF7A1E0A),
    emberBase = Color(0xFFC73A1A),
    emberMid = Color(0xFFE0521C),
    emberHot = Color(0xFFFF9A3C),
    emberGlow = Color(0xFFFDEAD0),
    coolDeep = Color(0xFF1A2E66),
    chipNeutralBg = Color(0xFFEFE4D1),
    chipWarmBg = Color(0xFFFCE2C4),
    chipCoolBg = Color(0xFFDDE4F2),
    chipDangerBg = Color(0xFFF7D6CC),
    danger = Color(0xFF8A1E0A),
    fontDisplay = instrumentSerif,
    fontSans = inter,
    fontMono = jetbrainsMono,
)

val LocalAnimoTokens = staticCompositionLocalOf<AnimoTokens> {
    error("AnimoTokens not provided — wrap in AnimoTheme { }")
}

@Composable
fun AnimoTheme(content: @Composable () -> Unit) {
    val tokens = EmberTokens
    val m3 = lightColorScheme(
        primary = tokens.emberDeep,
        onPrimary = Color(0xFFFFFAF0),
        secondary = tokens.emberMid,
        onSecondary = Color(0xFFFFFAF0),
        background = tokens.bgWarm,
        onBackground = tokens.ink,
        surface = tokens.card,
        onSurface = tokens.ink,
        error = tokens.danger,
        onError = Color(0xFFFFFAF0),
    )
    CompositionLocalProvider(LocalAnimoTokens provides tokens) {
        MaterialTheme(colorScheme = m3, content = content)
    }
}

// Flame palette (separate from surface tokens — stays warm even on cool themes)
data class FlameColors(
    val core: Color,
    val hot: Color,
    val mid: Color,
    val base: Color,
    val deep: Color,
    val glow: Color,
    val ash: Color,
)

val EmberFlameColors = FlameColors(
    core = Color(0xFFFFF5C8),
    hot = Color(0xFFFFD36B),
    mid = Color(0xFFFF9A3C),
    base = Color(0xFFE0521C),
    deep = Color(0xFF8A1E0A),
    glow = Color(0x73FF963C), // rgba(255,150,60,0.45)
    ash = Color(0xFF6B4A3A),
)

val CoolFlameColors = FlameColors(
    core = Color(0xFFFFFFFF),
    hot = Color(0xFFCFE7FF),
    mid = Color(0xFF7FB0FF),
    base = Color(0xFF3A6FD8),
    deep = Color(0xFF1A2E66),
    glow = Color(0x5978AAFF),
    ash = Color(0xFF4A5A7A),
)

fun FlamePalette.colors(): FlameColors = when (this) {
    FlamePalette.EMBER -> EmberFlameColors
    FlamePalette.COOL -> CoolFlameColors
}
