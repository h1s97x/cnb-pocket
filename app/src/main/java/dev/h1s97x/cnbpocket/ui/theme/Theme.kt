package dev.h1s97x.cnbpocket.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.h1s97x.cnbpocket.R

internal val LocalCnbSemanticColors = staticCompositionLocalOf { LightSemanticColors }

internal val CnbMono = FontFamily(
    Font(R.font.geist_mono, FontWeight.Normal),
    Font(R.font.geist_mono, FontWeight.Medium),
)

internal val LightColors = lightColorScheme(
    primary = CnbOrangeInk,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE4D1),
    onPrimaryContainer = Color(0xFF4A1A00),
    secondary = Color(0xFF5F5B57),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9E4),
    onSecondaryContainer = Color(0xFF211F1D),
    tertiary = Color(0xFF6B5B4D),
    onTertiary = Color.White,
    background = Color(0xFFFAF9F7),
    onBackground = CnbInk,
    surface = Color(0xFFFAF9F7),
    onSurface = CnbInk,
    surfaceVariant = Color(0xFFF0EDE9),
    onSurfaceVariant = Color(0xFF5F5B57),
    outline = Color(0xFF8A8580),
    outlineVariant = Color(0xFFE2DED9),
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF4F2EF),
    surfaceContainerHigh = Color(0xFFEAE7E3),
    surfaceContainerHighest = Color(0xFFE5E1DC),
    error = CnbDanger,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

internal val DarkColors = darkColorScheme(
    primary = CnbOrangeOnDark,
    onPrimary = Color(0xFF3A1800),
    primaryContainer = Color(0xFF5A2A0A),
    onPrimaryContainer = Color(0xFFFFDBC7),
    secondary = Color(0xFFC9C5C0),
    onSecondary = Color(0xFF31302E),
    secondaryContainer = Color(0xFF302E2C),
    onSecondaryContainer = Color(0xFFE6E1DC),
    tertiary = Color(0xFFD7C2B0),
    onTertiary = Color(0xFF3B2E22),
    background = CnbSurfaceDark,
    onBackground = Color(0xFFECEAE7),
    surface = CnbSurfaceDark,
    onSurface = Color(0xFFECEAE7),
    surfaceVariant = Color(0xFF262422),
    onSurfaceVariant = Color(0xFFABA7A2),
    outline = Color(0xFF76726E),
    outlineVariant = Color(0xFF3D3A37),
    surfaceContainerLow = CnbCardDark,
    surfaceContainer = Color(0xFF242321),
    surfaceContainerHigh = Color(0xFF2E2C2A),
    surfaceContainerHighest = Color(0xFF383633),
    error = CnbDangerDark,
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

private val AppTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = (-0.02).sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.08.sp),
)

@Composable
fun CnbPocketTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalCnbSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
