package com.monsterquest.app.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontVariation
import com.monsterquest.app.R
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.text.font.FontWeight
import com.monsterquest.core.ColorStyle
import com.monsterquest.core.ThemeMode

/**
 * The game's accent colors (the Quest Log look): cobalt for things you can
 * tap, amber for gold and XP, green for health. Material You swaps gold and
 * mint for the system's own accent colors.
 */
data class GamePalette(
    val gold: Color,
    val mint: Color,
    val hpGreen: Color,
    val hpYellow: Color,
    val hpRed: Color,
    val mpBlue: Color,
    val xpPurple: Color,
    val bossRed: Color,
    val silver: Color,
    val line: Color,
    /** Text drawn on top of a gold or mint fill. */
    val onAccent: Color,
    val dark: Boolean,
)

private val DarkPalette = GamePalette(
    gold = Color(0xFFE8B860), mint = Color(0xFF7BD3A6), hpGreen = Color(0xFF7BD3A6), hpYellow = Color(0xFFE8C46B),
    hpRed = Color(0xFFF2A198), mpBlue = Color(0xFF9DB4FF), xpPurple = Color(0xFFC3A6F0), bossRed = Color(0xFFE88A7E),
    silver = Color(0xFFC0C7D1), line = Color(0xFF2C313A), onAccent = Color(0xFF15120A), dark = true,
)

private val LightPalette = GamePalette(
    gold = Color(0xFF9A5A00), mint = Color(0xFF1E8E5A), hpGreen = Color(0xFF1E8E5A), hpYellow = Color(0xFFA86B00),
    hpRed = Color(0xFFB3261E), mpBlue = Color(0xFF2F5BEA), xpPurple = Color(0xFF7046B8), bossRed = Color(0xFFB53A2E),
    silver = Color(0xFF6B6E73), line = Color(0xFFD5D6D0), onAccent = Color(0xFFFFFFFF), dark = false,
)

/** The palette in use; set by [MonsterQuestTheme] (the color names below read it). */
internal object GameColors {
    @Volatile
    var palette: GamePalette = DarkPalette
}

val Gold: Color get() = GameColors.palette.gold
val Mint: Color get() = GameColors.palette.mint
val HpGreen: Color get() = GameColors.palette.hpGreen
val HpYellow: Color get() = GameColors.palette.hpYellow
val HpRed: Color get() = GameColors.palette.hpRed
val MpBlue: Color get() = GameColors.palette.mpBlue
val XpPurple: Color get() = GameColors.palette.xpPurple
val BossRed: Color get() = GameColors.palette.bossRed
val SilverColor: Color get() = GameColors.palette.silver
val Line: Color get() = GameColors.palette.line
/** Text on a gold or mint fill. */
val OnAccent: Color get() = GameColors.palette.onAccent

/** The game's gold in both themes, for things drawn the same everywhere (e.g. the level-up ribbon). */
val FixedGold = Color(0xFFEBC678)

/** Button/accent color per attack type. */
fun typeColor(e: com.monsterquest.core.Element): Color = when (e) {
    com.monsterquest.core.Element.NEUTRAL -> Color(0xFF4E5E5B)
    com.monsterquest.core.Element.FIRE -> Color(0xFF9A4A33)
    com.monsterquest.core.Element.ELECTRIC -> Color(0xFF8C7426)
    com.monsterquest.core.Element.FLIGHT -> Color(0xFF3F6684)
    com.monsterquest.core.Element.WATER -> Color(0xFF2E5C8A)
    com.monsterquest.core.Element.GAS -> Color(0xFF5B7334)
    com.monsterquest.core.Element.CORRUPT -> Color(0xFF5B4580)
    com.monsterquest.core.Element.EARTH -> Color(0xFF5E7A36)
    com.monsterquest.core.Element.MYTHICAL -> Color(0xFF6A4E9A)
}

/** Quest Log, dark: near-black ink with a soft cobalt accent. */
private val DarkScheme = darkColorScheme(
    primary = Color(0xFF9DB4FF),
    onPrimary = Color(0xFF0E1630),
    primaryContainer = Color(0xFF243566),
    onPrimaryContainer = Color(0xFFDDE4FF),
    secondary = DarkPalette.mint,
    onSecondary = Color(0xFF0B2117),
    tertiary = DarkPalette.mint,
    background = Color(0xFF101215),
    onBackground = Color(0xFFE8EAED),
    surface = Color(0xFF171A1F),
    onSurface = Color(0xFFE8EAED),
    surfaceVariant = Color(0xFF20242B),
    onSurfaceVariant = Color(0xFFA9B0BA),
    surfaceContainer = Color(0xFF1B1F25),
    outline = DarkPalette.line,
    outlineVariant = DarkPalette.line,
    secondaryContainer = Color(0xFF1F3A2E),
    onSecondaryContainer = Color(0xFFBDEBD3),
    error = DarkPalette.hpRed,
)

/** Quest Log, light: warm off-white paper, near-black ink, one cobalt accent. */
private val LightScheme = lightColorScheme(
    primary = Color(0xFF2F5BEA),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE5FF),
    onPrimaryContainer = Color(0xFF0E2A80),
    secondary = LightPalette.mint,
    onSecondary = Color(0xFFFFFFFF),
    tertiary = LightPalette.mint,
    background = Color(0xFFF7F7F4),
    onBackground = Color(0xFF17181A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF17181A),
    surfaceVariant = Color(0xFFEEEFEA),
    onSurfaceVariant = Color(0xFF4A4D52),
    surfaceContainer = Color(0xFFF1F1EE),
    outline = LightPalette.line,
    outlineVariant = LightPalette.line,
    secondaryContainer = Color(0xFFD5EEDF),
    onSecondaryContainer = Color(0xFF0E3B25),
    error = LightPalette.hpRed,
)

/** Material You: gold and mint follow the system's accent colors. */
private fun dynamicPalette(scheme: ColorScheme, dark: Boolean): GamePalette =
    (if (dark) DarkPalette else LightPalette).copy(
        gold = scheme.primary,
        mint = scheme.tertiary,
        line = scheme.outlineVariant,
        onAccent = scheme.onPrimary,
    )

/** IBM Plex Sans for reading; Bricolage Grotesque for headings and big numbers. */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun plex(weight: FontWeight) = Font(
    R.font.plex_sans, weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun bricolage(weight: FontWeight) = Font(
    R.font.bricolage, weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)
val PlexSans = FontFamily(plex(FontWeight.Normal), plex(FontWeight.Medium), plex(FontWeight.SemiBold), plex(FontWeight.Bold))
val Display = FontFamily(bricolage(FontWeight.Medium), bricolage(FontWeight.SemiBold), bricolage(FontWeight.Bold))

private val Type = Typography().let { t ->
    fun TextStyle.body() = copy(fontFamily = PlexSans)
    fun TextStyle.head(w: FontWeight = FontWeight.Bold) = copy(fontFamily = Display, fontWeight = w, letterSpacing = (-0.01).em)
    t.copy(
        displayLarge = t.displayLarge.head(), displayMedium = t.displayMedium.head(), displaySmall = t.displaySmall.head(),
        headlineLarge = t.headlineLarge.head(), headlineMedium = t.headlineMedium.head(), headlineSmall = t.headlineSmall.head(),
        titleLarge = t.titleLarge.head(), titleMedium = t.titleMedium.head(FontWeight.SemiBold), titleSmall = t.titleSmall.body(),
        bodyLarge = t.bodyLarge.body(), bodyMedium = t.bodyMedium.body(), bodySmall = t.bodySmall.body(),
        labelLarge = t.labelLarge.body(), labelMedium = t.labelMedium.body(), labelSmall = t.labelSmall.body(),
    ).let { ty ->
        // Line height in proportion to the text size: the default 24sp line made
        // small (11-13sp) text look double-spaced on every screen.
        fun TextStyle.tight() = copy(lineHeight = (lineHeight.value / fontSize.value).coerceAtMost(1.4f).em)
        ty.copy(
            displayLarge = ty.displayLarge.tight(), displayMedium = ty.displayMedium.tight(), displaySmall = ty.displaySmall.tight(),
            headlineLarge = ty.headlineLarge.tight(), headlineMedium = ty.headlineMedium.tight(), headlineSmall = ty.headlineSmall.tight(),
            titleLarge = ty.titleLarge.tight(), titleMedium = ty.titleMedium.tight(), titleSmall = ty.titleSmall.tight(),
            bodyLarge = ty.bodyLarge.tight(), bodyMedium = ty.bodyMedium.tight(), bodySmall = ty.bodySmall.tight(),
            labelLarge = ty.labelLarge.tight(), labelMedium = ty.labelMedium.tight(), labelSmall = ty.labelSmall.tight(),
        )
    }
}

/** Changes whenever the palette does, so everything below redraws in the new colors. */
private val LocalPalette = staticCompositionLocalOf { DarkPalette }

/** True when Material You colors are available (Android 12+). */
val dynamicColorSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Whether the game is showing dark screens right now. */
@Composable
fun isDarkTheme(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun MonsterQuestTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    colorStyle: ColorStyle = ColorStyle.GAME,
    content: @Composable () -> Unit,
) {
    val dark = isDarkTheme(themeMode)
    val context = LocalContext.current
    val dynamic = colorStyle == ColorStyle.SYSTEM && dynamicColorSupported
    val scheme = when {
        dynamic && dark -> dynamicDarkColorScheme(context)
        dynamic -> dynamicLightColorScheme(context)
        dark -> DarkScheme
        else -> LightScheme
    }
    val palette = when {
        dynamic -> dynamicPalette(scheme, dark)
        dark -> DarkPalette
        else -> LightPalette
    }
    GameColors.palette = palette
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = scheme, typography = Type, content = content)
    }
}
