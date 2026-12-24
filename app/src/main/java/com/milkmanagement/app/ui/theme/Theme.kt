package com.milkmanagement.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// DairyFlow - Smart Milk Management color tokens
val DfPrimary = Color(0xFF15803D)
val DfOnPrimary = Color(0xFFFFFFFF)
val DfPrimaryContainer = Color(0xFFDCFCE7)
val DfOnPrimaryContainer = Color(0xFF00210A)
val DfSecondary = Color(0xFFDCFCE7)
val DfOnSecondary = Color(0xFF042014)
val DfSecondaryContainer = Color(0xFFCAEAD6)
val DfOnSecondaryContainer = Color(0xFF042014)
val DfSurface = Color(0xFFF8FAFC)
val DfSurfaceLowest = Color(0xFFFFFFFF)
val DfSurfaceLow = Color(0xFFF1F5F9)
val DfSurfaceContainer = Color(0xFFE2E8F0)
val DfOnSurface = Color(0xFF0F172A)
val DfOnSurfaceVariant = Color(0xFF3F465C)
val DfOutline = Color(0xFF6F778E)
val DfOutlineVariant = Color(0xFFDAE6D7)
val DfSuccess = Color(0xFF15803D)
val DfOnSuccess = Color(0xFFFFFFFF)
val DfSuccessContainer = Color(0xFFDCFCE7)
val DfOnSuccessContainer = Color(0xFF002109)
val DfWarning = Color(0xFFD97706)
val DfOnWarning = Color(0xFF2A2A2A)
val DfWarningContainer = Color(0xFFFFEDE3)
val DfOnWarningContainer = Color(0xFF2F1500)
val DfError = Color(0xFFDC2626)
val DfOnError = Color(0xFFFFFFFF)
val DfErrorContainer = Color(0xFFFFEDEA)
val DfOnErrorContainer = Color(0xFF410002)

object DfText {
    val DisplayLgMobile = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 34.sp,
        letterSpacing = (-0.25).sp,
        color = DfOnSurface,
        fontFeatureSettings = "tnum",
    )
    val HeadlineLg = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp,
        color = DfOnSurface,
        fontFeatureSettings = "tnum",
    )
    val HeadlineMd = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 26.sp,
        letterSpacing = (-0.1).sp,
        color = DfOnSurface,
    )
    val TitleMd = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 22.sp,
        color = DfOnSurface,
    )
    val BodyLg = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 24.sp,
        color = DfOnSurface,
    )
    val BodyMd = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 20.sp,
        color = DfOnSurface,
    )
    val LabelLg = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
        color = DfOnSurface,
    )
    val LabelSm = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
        color = DfOnSurfaceVariant,
    )
    val MonoMd = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 18.sp,
        color = DfOnSurface,
        fontFeatureSettings = "tnum",
    )
}

private val DairyFlowColorScheme = lightColorScheme(
    primary = DfPrimary,
    onPrimary = DfOnPrimary,
    primaryContainer = DfPrimaryContainer,
    onPrimaryContainer = DfOnPrimaryContainer,
    secondary = DfSecondary,
    onSecondary = DfOnSecondary,
    secondaryContainer = DfSecondaryContainer,
    onSecondaryContainer = DfOnSecondaryContainer,
    tertiary = DfSuccess,
    onTertiary = DfOnSuccess,
    tertiaryContainer = DfSuccessContainer,
    onTertiaryContainer = DfOnSuccessContainer,
    background = DfSurface,
    onBackground = DfOnSurface,
    surface = DfSurfaceLowest,
    onSurface = DfOnSurface,
    surfaceVariant = DfSurfaceLow,
    onSurfaceVariant = DfOnSurfaceVariant,
    outline = DfOutline,
    outlineVariant = DfOutlineVariant,
    error = DfError,
    onError = DfOnError,
    errorContainer = DfErrorContainer,
    onErrorContainer = DfOnErrorContainer,
)

private val DairyFlowTypography = Typography(
    displayLarge = DfText.DisplayLgMobile,
    displayMedium = DfText.DisplayLgMobile,
    headlineLarge = DfText.HeadlineLg,
    headlineMedium = DfText.HeadlineMd,
    headlineSmall = DfText.TitleMd,
    titleLarge = DfText.HeadlineMd,
    titleMedium = DfText.TitleMd,
    titleSmall = DfText.LabelLg,
    bodyLarge = DfText.BodyLg,
    bodyMedium = DfText.BodyMd,
    bodySmall = DfText.LabelSm,
    labelLarge = DfText.LabelLg,
    labelMedium = DfText.LabelSm,
    labelSmall = DfText.LabelSm,
)

@Composable
fun MilkManagerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DairyFlowColorScheme,
        typography = DairyFlowTypography,
        content = content,
    )
}
