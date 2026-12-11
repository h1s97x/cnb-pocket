package dev.h1s97x.cnbpocket.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** CNB 官方彩色标识的主色，只用于品牌强调。 */
val CnbOrange = Color(0xFFFF6200)
val CnbOrangeInk = Color(0xFFC2410C)
val CnbOrangeOnDark = Color(0xFFFF9A52)

val CnbInk = Color(0xFF1B1917)
val CnbSurfaceDark = Color(0xFF111110)
val CnbCardDark = Color(0xFF1C1B1A)

val CnbDanger = Color(0xFFB3261E)
val CnbSuccess = Color(0xFF146C2E)
val CnbWarning = Color(0xFF8A5300)
val CnbNeutral = Color(0xFF5F5B57)

val CnbSuccessDark = Color(0xFF7BD88F)
val CnbWarningDark = Color(0xFFFFC56E)
val CnbDangerDark = Color(0xFFFFB4AB)
val CnbNeutralDark = Color(0xFFABA7A2)

@Immutable
data class CnbSemanticColors(
    val success: Color,
    val warning: Color,
    val danger: Color,
    val neutral: Color,
)

internal val LightSemanticColors = CnbSemanticColors(
    success = CnbSuccess,
    warning = CnbWarning,
    danger = CnbDanger,
    neutral = CnbNeutral,
)

internal val DarkSemanticColors = CnbSemanticColors(
    success = CnbSuccessDark,
    warning = CnbWarningDark,
    danger = CnbDangerDark,
    neutral = CnbNeutralDark,
)
