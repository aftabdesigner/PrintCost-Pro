package com.printcostpro.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ShopNavy = Color(0xFF0B3A4A)
private val ShopTeal = Color(0xFF0F7A6C)
private val ShopAmber = Color(0xFFC47B00)
private val ShopInk = Color(0xFF102027)
private val ShopPaper = Color(0xFFF4F7F8)
private val ShopCard = Color(0xFFFFFFFF)
private val ShopDanger = Color(0xFFB3261E)

private val LightColors = lightColorScheme(
    primary = ShopTeal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDEDE7),
    onPrimaryContainer = ShopNavy,
    secondary = ShopNavy,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5E4EA),
    onSecondaryContainer = ShopNavy,
    tertiary = ShopAmber,
    onTertiary = Color.White,
    background = ShopPaper,
    onBackground = ShopInk,
    surface = ShopCard,
    onSurface = ShopInk,
    surfaceVariant = Color(0xFFE3EBED),
    onSurfaceVariant = Color(0xFF24343A),
    error = ShopDanger,
    onError = Color.White,
    outline = Color(0xFF4A5C63),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4ED0BE),
    onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF0B5348),
    onPrimaryContainer = Color(0xFFCDEDE7),
    secondary = Color(0xFF9FCBD8),
    onSecondary = Color(0xFF003544),
    secondaryContainer = Color(0xFF1B4654),
    onSecondaryContainer = Color(0xFFD5E4EA),
    tertiary = Color(0xFFFFC14D),
    onTertiary = Color(0xFF3F2A00),
    background = Color(0xFF0C1417),
    onBackground = Color(0xFFF2F6F7),
    surface = Color(0xFF142024),
    onSurface = Color(0xFFF2F6F7),
    surfaceVariant = Color(0xFF243338),
    onSurfaceVariant = Color(0xFFD5E0E3),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    outline = Color(0xFFB0BEC3),
)

@Composable
fun PrintCostTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = PrintCostTypography,
        content = content,
    )
}
