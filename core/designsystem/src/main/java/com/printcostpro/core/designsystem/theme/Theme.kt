package com.printcostpro.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class PressQuotePalette(
    val bg: Color,
    val paper: Color,
    val ink: Color,
    val mut: Color,
    val faint: Color,
    val line: Color,
    val accent: Color,
    val tone: Color,
    val soft: Color,
    val gain: Color,
    val positive: Color,
    val danger: Color,
    val warn: Color,
    val amber: Color,
)

val LightPressQuote = PressQuotePalette(
    bg = Color(0xFFF4F3EC),
    paper = Color(0xFFFFFFFF),
    ink = Color(0xFF111413),
    mut = Color(0xFF595D58),
    faint = Color(0xFFE9EAE2),
    line = Color(0xFFD8DBD2),
    accent = Color(0xFF193FEB),
    tone = Color(0xFFE3EAFF),
    soft = Color(0xFFF4F5F0),
    gain = Color(0xFF067555),
    positive = Color(0xFFDAF7ED),
    danger = Color(0xFFBB314C),
    warn = Color(0xFFFFF0D3),
    amber = Color(0xFF924A0B),
)

val DarkPressQuote = PressQuotePalette(
    bg = Color(0xFF111413),
    paper = Color(0xFF1C211F),
    ink = Color(0xFFFAF9EF),
    mut = Color(0xFFC3C7BD),
    faint = Color(0xFF2D3431),
    line = Color(0xFF3B423F),
    accent = Color(0xFF9DB7FF),
    tone = Color(0xFF20365A),
    soft = Color(0xFF252B29),
    gain = Color(0xFF70F2C9),
    positive = Color(0xFF133F36),
    danger = Color(0xFFFF95AC),
    warn = Color(0xFF51391D),
    amber = Color(0xFFFFD28A),
)

val MidnightStart = Color(0xFF16201D)
val MidnightEnd = Color(0xFF101412)
val AcidLime = Color(0xFFDBFF46)
val CobaltStart = Color(0xFF214CFF)
val CobaltEnd = Color(0xFF1236DE)
val SplashCobalt = Color(0xFF183FF0)

val ProductGradients = listOf(
    listOf(Color(0xFFDDFF54), Color(0xFFCBEF34)),
    listOf(Color(0xFFFFD098), Color(0xFFFFAC52)),
    listOf(Color(0xFFC7DEFF), Color(0xFF8FBAFF)),
    listOf(Color(0xFF93F3DA), Color(0xFF62DBBE)),
    listOf(Color(0xFFFFBEAF), Color(0xFFFF9375)),
    listOf(Color(0xFFDDE6FF), Color(0xFF90B9FF)),
)

val MidnightBrush = Brush.linearGradient(listOf(MidnightStart, MidnightEnd))
val CobaltBrush = Brush.linearGradient(listOf(CobaltStart, CobaltEnd))

val LocalPressQuotePalette = staticCompositionLocalOf { LightPressQuote }

val PressQuoteShapes = Shapes(
    extraSmall = RoundedCornerShape(9.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(13.dp),
    large = RoundedCornerShape(13.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private fun scheme(p: PressQuotePalette, dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = p.accent,
        onPrimary = Color(0xFF111413),
        primaryContainer = p.tone,
        onPrimaryContainer = p.ink,
        secondary = p.gain,
        onSecondary = p.ink,
        background = p.bg,
        onBackground = p.ink,
        surface = p.paper,
        onSurface = p.ink,
        surfaceVariant = p.soft,
        onSurfaceVariant = p.mut,
        error = p.danger,
        outline = p.line,
    )
} else {
    lightColorScheme(
        primary = p.accent,
        onPrimary = Color.White,
        primaryContainer = p.tone,
        onPrimaryContainer = p.ink,
        secondary = p.gain,
        onSecondary = Color.White,
        background = p.bg,
        onBackground = p.ink,
        surface = p.paper,
        onSurface = p.ink,
        surfaceVariant = p.soft,
        onSurfaceVariant = p.mut,
        error = p.danger,
        outline = p.line,
    )
}

@Composable
fun PrintCostTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkPressQuote else LightPressQuote
    CompositionLocalProvider(LocalPressQuotePalette provides palette) {
        MaterialTheme(
            colorScheme = scheme(palette, darkTheme),
            typography = PrintCostTypography,
            shapes = PressQuoteShapes,
            content = content,
        )
    }
}

@Composable
fun pressQuotePalette(): PressQuotePalette = LocalPressQuotePalette.current
