package com.ingatden.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ingatden.app.R

/**
 * Theme: colours, the type scale, the 4dp grid, radii and motion durations. Copied from Dompet DEN.
 */

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun inter(weight: FontWeight) = Font(
    resId = R.font.inter_latin,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val Inter = FontFamily(
    inter(FontWeight.Normal),
    inter(FontWeight.Medium),
    inter(FontWeight.SemiBold),
    inter(FontWeight.Bold),
    inter(FontWeight.ExtraBold),
)

/** Spacing on the 4dp grid. */
object Spacing {
    val s1 = 4.dp
    val s2 = 8.dp
    val s3 = 12.dp
    val s4 = 16.dp
    val s5 = 20.dp
    val s6 = 24.dp
    val s7 = 32.dp
    val s8 = 40.dp
    val margin = 16.dp
    val row = 48.dp
}

object Radius {
    val control = 12.dp
    val group = 20.dp
    val sheet = 28.dp
    val pill = 999.dp
    val card = 16.dp
    val mark = 12.dp
    val small = 9.dp
}

data class AppTypography(
    val large: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val sub: TextStyle,
    val foot: TextStyle,
    val min: TextStyle,
)

private fun scale(base: Int, weight: FontWeight, tracking: Float = 0f, lineHeight: Float = 1.35f) =
    TextStyle(
        fontFamily = Inter,
        fontSize = base.sp,
        fontWeight = weight,
        letterSpacing = tracking.sp,
        lineHeight = (base * lineHeight).sp,
    )

private val Typography = AppTypography(
    large = scale(34, FontWeight.Bold, tracking = -1f, lineHeight = 1.15f),
    title = scale(22, FontWeight.Bold, tracking = -0.9f, lineHeight = 1.2f),
    body = scale(17, FontWeight.Normal),
    sub = scale(15, FontWeight.Normal, tracking = -0.2f),
    foot = scale(13, FontWeight.Normal),
    min = scale(11, FontWeight.Normal),
)

val LocalColors = staticCompositionLocalOf { LightColors }
val LocalTypography = staticCompositionLocalOf { Typography }

object AppTheme {
    val colors: AppColors
        @Composable get() = LocalColors.current

    val typography: AppTypography
        @Composable get() = LocalTypography.current
}

@Composable
fun IngatTheme(
    dark: Boolean,
    content: @Composable () -> Unit,
) {
    val colors = if (dark) DarkColors else LightColors
    // Material keeps the platform's own type for text fields, so its scheme is
    // aligned to these tokens rather than the default purple.
    val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = colors.green,
        onPrimary = colors.actionInk,
        primaryContainer = colors.greenPale,
        onPrimaryContainer = colors.greenDark,
        background = colors.body,
        onBackground = colors.ink,
        surface = colors.field,
        onSurface = colors.ink,
        surfaceVariant = colors.surface3,
        onSurfaceVariant = colors.text2,
        surfaceContainerHigh = colors.surface,
        surfaceContainerHighest = colors.line,
        outline = colors.fieldLine,
        outlineVariant = colors.line,
        error = colors.red,
    )
    CompositionLocalProvider(LocalColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography) {
            content()
        }
    }
}
