package com.asmrhelper.ui.theme

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import com.asmrhelper.R

// Names are persisted (also in backups). Never use an ordinal for a saved theme.
enum class ThemeStyle(val label: Int, val dark: Boolean?, val duration: Int, val panelRadius: Int) {
    CLASSIC(R.string.ui_classic, null, 300, 14),
    PEARL(R.string.ui_pearl, null, 220, 24),
    GLASS(R.string.ui_liquid, false, 320, 26),
    FRESH(R.string.ui_fresh, false, 480, 10),
    ACID(R.string.ui_acid, true, 85, 0),
    VAPOR(R.string.ui_vapor, true, 350, 12);

    val illustrated get() = this != CLASSIC && this != PEARL

    fun motion(reduced: Boolean, fallback: Int = duration) = when {
        reduced -> 0
        illustrated -> duration
        else -> fallback
    }

    companion object {
        fun restore(key: String?, soft: Boolean) = entries.find { it.name == key }
            ?: if (soft) PEARL else CLASSIC
    }
}

internal val Style: ThemeStyle @Composable @ReadOnlyComposable get() = LocalAppearance.current.style
internal val Styled: Boolean @Composable @ReadOnlyComposable get() = Ios || Style != ThemeStyle.CLASSIC
internal val Illustrated: Boolean @Composable @ReadOnlyComposable get() = Style.illustrated
internal val LocalThemeColors = staticCompositionLocalOf { DarkAppColors }
internal val LocalThemeAccent = staticCompositionLocalOf { AppleBlue }

private val marine = AppColors(
    Color(0xFFD6F7FB), Color(0xFFE9FCFF), Color(0xFFB7EBF3),
    Color(0xFF053451), Color(0xFF174D62), Color(0xFF365C6D), Color.White,
    Color(0xFFAD254B), Color(0xFF12652D)
)
private val paper = AppColors(
    Color(0xFFFAFAF8), Color(0xFFFFFEFC), Color(0xFFE4EEED),
    Color(0xFF303E43), Color(0xFF505E62), Color(0xFF5C6B71), Color.White,
    Color(0xFFB3445B), Color(0xFF27735E)
)
private val rave = AppColors(
    Color(0xFF0A0A0A), Color(0xFF111210), Color(0xFF26301F),
    Color(0xFFE6FF00), Color(0xFFC2F7A6), Color(0xFFA2CF92), Color(0xFF0A0A0A),
    Color(0xFFFF6EC7), Color(0xFF00FFFF)
)
private val midnight = AppColors(
    Color(0xFF0D0221), Color(0xFF1A0B34), Color(0xFF352055),
    Color(0xFFFFF4FF), Color(0xFFE4CCFF), Color(0xFFC7B3ED), Color(0xFF14022A),
    Color(0xFFFF9F95), Color(0xFF05FFA1)
)

internal fun ThemeStyle.colors(isDark: Boolean = dark != false) = when (this) {
    ThemeStyle.CLASSIC -> if (isDark) DarkAppColors else LightAppColors
    ThemeStyle.PEARL -> if (isDark) DarkPearlColors else PearlColors
    ThemeStyle.GLASS -> marine
    ThemeStyle.FRESH -> paper
    ThemeStyle.ACID -> rave
    ThemeStyle.VAPOR -> midnight
}

internal fun ThemeStyle.accent() = when (this) {
    ThemeStyle.CLASSIC -> AppleBlue
    ThemeStyle.PEARL -> Iris
    ThemeStyle.GLASS -> Color(0xFF006082)
    ThemeStyle.FRESH -> Color(0xFF246FA2)
    ThemeStyle.ACID -> Color(0xFF39FF14)
    ThemeStyle.VAPOR -> Color(0xFFFF71CE)
}

internal fun ThemeStyle.secondary() = when (this) {
    ThemeStyle.GLASS -> Color(0xFF158154)
    ThemeStyle.FRESH -> Color(0xFF307765)
    ThemeStyle.ACID -> Color(0xFFE6FF00)
    ThemeStyle.VAPOR -> Color(0xFF01CDFE)
    else -> accent()
}
