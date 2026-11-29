package com.kyle.catandice.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyle.catandice.R

val JakartaFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
)

val FrauncesFamily = FontFamily(
    Font(R.font.fraunces_semibold, FontWeight.SemiBold),
)

object DicePalette {
    val face = Color(0xFFF7F1E6)
    val pip = Color(0xFF1C1612)
    val shadow = Color(0xFF102026)
}

private val Sand = Color(0xFFF4EDE3)
private val Ivory = Color(0xFFFFFBF6)
private val Ink = Color(0xFF1C1915)
private val Lagoon = Color(0xFF1B6A72)
private val Clay = Color(0xFF9C4034)
private val Night = Color(0xFF10181B)
private val NightSurface = Color(0xFF1A2428)
private val SeaGlass = Color(0xFF8ED0CB)
private val ClayBright = Color(0xFFE07A68)
private val Cream = Color(0xFFF3EBE1)

private val LightColors = lightColorScheme(
    primary = Lagoon,
    onPrimary = Color(0xFFF7FFFE),
    primaryContainer = Color(0xFFD3EDED),
    onPrimaryContainer = Color(0xFF062F33),
    secondary = Color(0xFF8A6A32),
    onSecondary = Ivory,
    secondaryContainer = Color(0xFFF3E4C4),
    onSecondaryContainer = Color(0xFF2A1E08),
    tertiary = Clay,
    onTertiary = Color(0xFFFFF8F6),
    tertiaryContainer = Color(0xFFF6D9D3),
    onTertiaryContainer = Color(0xFF3E120C),
    background = Sand,
    onBackground = Ink,
    surface = Ivory,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE7DCCB),
    onSurfaceVariant = Color(0xFF534C44),
    outline = Color(0xFFD4C6B4),
    outlineVariant = Color(0xFFE6D9C8),
)

private val DarkColors = darkColorScheme(
    primary = SeaGlass,
    onPrimary = Color(0xFF043034),
    primaryContainer = Color(0xFF1A454A),
    onPrimaryContainer = Color(0xFFD4F3F0),
    secondary = Color(0xFFE4C48A),
    onSecondary = Color(0xFF2C210C),
    secondaryContainer = Color(0xFF3E3422),
    onSecondaryContainer = Color(0xFFF6E6C4),
    tertiary = ClayBright,
    onTertiary = Color(0xFF3A100C),
    tertiaryContainer = Color(0xFF5C2A24),
    onTertiaryContainer = Color(0xFFFFDAD4),
    background = Night,
    onBackground = Cream,
    surface = NightSurface,
    onSurface = Cream,
    surfaceVariant = Color(0xFF243034),
    onSurfaceVariant = Color(0xFFC9C0B4),
    outline = Color(0xFF3C4A4E),
    outlineVariant = Color(0xFF2C383C),
)

private fun jakarta(
    weight: FontWeight,
    size: TextUnit,
    line: TextUnit,
    spacing: TextUnit = 0.sp,
) = TextStyle(
    fontFamily = JakartaFamily,
    fontWeight = weight,
    fontSize = size,
    lineHeight = line,
    letterSpacing = spacing,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

private val CatanTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FrauncesFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 92.sp,
        lineHeight = 92.sp,
        letterSpacing = (-2).sp,
        fontFeatureSettings = "lnum, tnum",
        platformStyle = PlatformTextStyle(includeFontPadding = false),
    ),
    headlineLarge = TextStyle(
        fontFamily = FrauncesFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.6).sp,
        fontFeatureSettings = "lnum, tnum",
        platformStyle = PlatformTextStyle(includeFontPadding = false),
    ),
    headlineMedium = jakarta(FontWeight.SemiBold, 28.sp, 34.sp, (-0.3).sp),
    titleLarge = jakarta(FontWeight.SemiBold, 22.sp, 28.sp),
    titleMedium = jakarta(FontWeight.SemiBold, 16.sp, 22.sp),
    bodyLarge = jakarta(FontWeight.Normal, 16.sp, 24.sp),
    bodyMedium = jakarta(FontWeight.Normal, 14.sp, 20.sp),
    labelLarge = jakarta(FontWeight.Medium, 14.sp, 18.sp, 0.2.sp),
    labelMedium = jakarta(FontWeight.Medium, 12.sp, 16.sp, 0.4.sp),
)

private val CatanShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(32.dp),
)

@Composable
fun CatanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = CatanTypography,
        shapes = CatanShapes,
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
            content()
        }
    }
}
