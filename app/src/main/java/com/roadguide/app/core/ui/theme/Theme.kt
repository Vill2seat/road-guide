package com.roadguide.app.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * App theme entry point.
 *
 * Design tokens live in [RgColor] (Color.kt), [RgDimens] (Dimens.kt) and
 * [RgTypography] (Typography.kt). This file only wires them into Material 3.
 */
@Composable
fun RoadGuideTheme(
    content: @Composable () -> Unit
) {
    val colorScheme = lightColorScheme(
        primary = RgColor.Primary,
        onPrimary = RgColor.OnPrimary,
        primaryContainer = RgColor.PrimaryContainer,
        onPrimaryContainer = RgColor.OnPrimaryContainer,
        secondary = RgColor.Secondary,
        onSecondary = RgColor.OnPrimary,
        secondaryContainer = RgColor.SecondaryContainer,
        background = RgColor.Background,
        onBackground = RgColor.OnBackground,
        surface = RgColor.Surface,
        onSurface = RgColor.OnSurface,
        surfaceVariant = RgColor.SurfaceVariant,
        onSurfaceVariant = RgColor.OnSurfaceVariant,
        outline = RgColor.Outline,
        outlineVariant = RgColor.OutlineVariant,
        error = RgColor.Error,
        onError = RgColor.OnPrimary,
        errorContainer = RgColor.WarningContainer,
        onErrorContainer = RgColor.OnWarningContainer
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RoadGuideTypography,
        shapes = RoadGuideShapes,
        content = content
    )
}