package com.roadguide.app.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Typography scale tokens.
 *
 * Consolidated from design/figma-export/styles/typography.json (Roboto / Roboto)
 * and the Material 3 type scale already in use. Sizes/line-heights live here as
 * tokens so composables and [RoadGuideTypography] never carry raw `sp` values.
 */
object RgTypography {
    // Font families (single family, weight-driven hierarchy per typography.json)
    val FontFamilyDefault = FontFamily.Default

    // Display
    val DisplayLargeSize = 57.sp
    val DisplayLargeLineHeight = 64.sp
    val DisplayMediumSize = 45.sp
    val DisplayMediumLineHeight = 52.sp
    val DisplaySmallSize = 36.sp
    val DisplaySmallLineHeight = 44.sp

    // Headline
    val HeadlineLargeSize = 32.sp
    val HeadlineLargeLineHeight = 40.sp
    val HeadlineMediumSize = 28.sp
    val HeadlineMediumLineHeight = 36.sp
    val HeadlineSmallSize = 24.sp
    val HeadlineSmallLineHeight = 32.sp

    // Title
    val TitleLargeSize = 22.sp
    val TitleLargeLineHeight = 28.sp
    val TitleMediumSize = 16.sp
    val TitleMediumLineHeight = 24.sp
    val TitleSmallSize = 14.sp
    val TitleSmallLineHeight = 20.sp

    // Body
    val BodyLargeSize = 16.sp
    val BodyLargeLineHeight = 24.sp
    val BodyMediumSize = 14.sp
    val BodyMediumLineHeight = 20.sp
    val BodySmallSize = 12.sp
    val BodySmallLineHeight = 16.sp

    // Label
    val LabelLargeSize = 14.sp
    val LabelLargeLineHeight = 20.sp
    val LabelMediumSize = 12.sp
    val LabelMediumLineHeight = 16.sp
    val LabelSmallSize = 11.sp
    val LabelSmallLineHeight = 16.sp
}

/** Material 3 type scale built from [RgTypography] tokens. */
val RoadGuideTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = RgTypography.FontFamilyDefault,
        fontWeight = FontWeight.Normal,
        fontSize = RgTypography.DisplayLargeSize,
        lineHeight = RgTypography.DisplayLargeLineHeight,
        letterSpacing = (-0.25).sp
    ),
    displayMedium = TextStyle(
        fontFamily = RgTypography.FontFamilyDefault,
        fontWeight = FontWeight.Normal,
        fontSize = RgTypography.DisplayMediumSize,
        lineHeight = RgTypography.DisplayMediumLineHeight
    ),
    displaySmall = TextStyle(
        fontFamily = RgTypography.FontFamilyDefault,
        fontWeight = FontWeight.Normal,
        fontSize = RgTypography.DisplaySmallSize,
        lineHeight = RgTypography.DisplaySmallLineHeight
    ),
    headlineLarge = TextStyle(
        fontFamily = RgTypography.FontFamilyDefault,
        fontWeight = FontWeight.Normal,
        fontSize = RgTypography.HeadlineLargeSize,
        lineHeight = RgTypography.HeadlineLargeLineHeight
    ),
    headlineMedium = TextStyle(
        fontFamily = RgTypography.FontFamilyDefault,
        fontWeight = FontWeight.Normal,
        fontSize = RgTypography.HeadlineMediumSize,
        lineHeight = RgTypography.HeadlineMediumLineHeight
    ),
    headlineSmall = TextStyle(
        fontFamily = RgTypography.FontFamilyDefault,
        fontWeight = FontWeight.Normal,
        fontSize = RgTypography.HeadlineSmallSize,
        lineHeight = RgTypography.HeadlineSmallLineHeight
    ),
    titleLarge = TextStyle(
        fontFamily = RgTypography.FontFamilyDefault,
        fontWeight = FontWeight.Medium,
        fontSize = RgTypography.TitleLargeSize,
        lineHeight = RgTypography.TitleLargeLineHeight
    ),
    titleMedium = TextStyle(
        fontFamily = RgTypography.FontFamilyDefault,
        fontWeight = FontWeight.Medium,
        fontSize = RgTypography.TitleMediumSize,
        lineHeight = RgTypography.TitleMediumLineHeight,
        letterSpacing = 0.15.sp
    ),
    titleSmall = TextStyle(
        fontFamily = RgTypography.FontFamilyDefault,
        fontWeight = FontWeight.Medium,
        fontSize = RgTypography.TitleSmallSize,
        lineHeight = RgTypography.TitleSmallLineHeight,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = RgTypography.FontFamilyDefault,
        fontWeight = FontWeight.Normal,
        fontSize = RgTypography.BodyLargeSize,
        lineHeight = RgTypography.BodyLargeLineHeight,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = RgTypography.FontFamilyDefault,
        fontWeight = FontWeight.Normal,
        fontSize = RgTypography.BodyMediumSize,
        lineHeight = RgTypography.BodyMediumLineHeight,
        letterSpacing = 0.25.sp
    ),
    bodySmall = TextStyle(
        fontFamily = RgTypography.FontFamilyDefault,
        fontWeight = FontWeight.Normal,
        fontSize = RgTypography.BodySmallSize,
        lineHeight = RgTypography.BodySmallLineHeight,
        letterSpacing = 0.4.sp
    ),
    labelLarge = TextStyle(
        fontFamily = RgTypography.FontFamilyDefault,
        fontWeight = FontWeight.Medium,
        fontSize = RgTypography.LabelLargeSize,
        lineHeight = RgTypography.LabelLargeLineHeight,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = RgTypography.FontFamilyDefault,
        fontWeight = FontWeight.Medium,
        fontSize = RgTypography.LabelMediumSize,
        lineHeight = RgTypography.LabelMediumLineHeight,
        letterSpacing = 0.5.sp
    ),
    labelSmall = TextStyle(
        fontFamily = RgTypography.FontFamilyDefault,
        fontWeight = FontWeight.Medium,
        fontSize = RgTypography.LabelSmallSize,
        lineHeight = RgTypography.LabelSmallLineHeight,
        letterSpacing = 0.5.sp
    )
)

/** Corner-shape scale built from [RgDimens] radius tokens (no raw dp). */
val RoadGuideShapes = Shapes(
    small = RoundedCornerShape(RgDimens.RadiusSmall),
    medium = RoundedCornerShape(RgDimens.RadiusMedium),
    large = RoundedCornerShape(RgDimens.RadiusLarge),
    extraLarge = RoundedCornerShape(RgDimens.RadiusFull)
)