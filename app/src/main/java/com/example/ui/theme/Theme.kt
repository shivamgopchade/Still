package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class StillPalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkSubtle: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val invertedBg: Color,
    val invertedInk: Color,
    val isDark: Boolean,
)

// 12:00 PM – 11:59 PM: Pure OLED black background, pure white ink & arc
private val PmBlackPalette = StillPalette(
    background = Color(0xFF000000),
    surface = Color(0xFF0A0A0A),
    surfaceElevated = Color(0xFF141414),
    ink = Color(0xFFFFFFFF),
    inkMuted = Color(0xFFB3B3B3),
    inkSubtle = Color(0xFF707070),
    hairline = Color(0xFF262626),
    hairlineStrong = Color(0xFF4F4F4F),
    invertedBg = Color(0xFFFFFFFF),
    invertedInk = Color(0xFF000000),
    isDark = true,
)

// 12:00 AM – 11:59 AM: Deep charcoal gray shade close to black, crisp soft-white ink & arc
private val AmGrayPalette = StillPalette(
    background = Color(0xFF181818),
    surface = Color(0xFF212121),
    surfaceElevated = Color(0xFF2A2A2A),
    ink = Color(0xFFF2F2F2),
    inkMuted = Color(0xFFB5B5B5),
    inkSubtle = Color(0xFF808080),
    hairline = Color(0xFF333333),
    hairlineStrong = Color(0xFF5A5A5A),
    invertedBg = Color(0xFFF2F2F2),
    invertedInk = Color(0xFF181818),
    isDark = true,
)

private val PmColorScheme = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF000000),
    secondary = Color(0xFFB3B3B3),
    onSecondary = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF0A0A0A),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF141414),
    onSurfaceVariant = Color(0xFFB3B3B3),
    outline = Color(0xFF4F4F4F),
    outlineVariant = Color(0xFF262626),
)

private val AmColorScheme = darkColorScheme(
    primary = Color(0xFFF2F2F2),
    onPrimary = Color(0xFF181818),
    secondary = Color(0xFFB5B5B5),
    onSecondary = Color(0xFF181818),
    background = Color(0xFF181818),
    onBackground = Color(0xFFF2F2F2),
    surface = Color(0xFF212121),
    onSurface = Color(0xFFF2F2F2),
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFFB5B5B5),
    outline = Color(0xFF5A5A5A),
    outlineVariant = Color(0xFF333333),
)

private val StillShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(2.dp),
    extraLarge = RoundedCornerShape(4.dp),
)

val LocalStillPalette = staticCompositionLocalOf { PmBlackPalette }

@Composable
fun StillTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    // darkTheme = true -> PM pure black (#000000); darkTheme = false -> AM dark gray (#181818)
    val palette = if (darkTheme) PmBlackPalette else AmGrayPalette
    val colorScheme = if (darkTheme) PmColorScheme else AmColorScheme

    CompositionLocalProvider(LocalStillPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StillTypography,
            shapes = StillShapes,
            content = content,
        )
    }
}
