package com.roadguide.app.core.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Single source of truth for color tokens.
 *
 * Consolidated from design/figma-export/styles/colors.json and the Figma screen
 * SVGs in design/figma-export/road_guide/ (light theme only — no dark mode per
 * ADR-20241112-010). Semantic/state colors alias the base palette so each hex
 * value is declared exactly once.
 */
object RgColor {
    // --- Brand ---
    val Primary = Color(0xFF317854)          // icon/stroke green (SVG strokes)
    val PrimaryContainer = Color(0xFFE7F2EB)
    val PrimaryBrand = Color(0xFF6FAF8E)     // brand fill green (colors.json, chart bars)
    val OnPrimary = Color(0xFFFFFFFF)
    val OnPrimaryContainer get() = Primary

    // --- Secondary ---
    val Secondary = Color(0xFF5A8FCF)
    val SecondaryContainer = Color(0xFFDCECF3)
    val OnSecondary get() = OnPrimary

    // --- Surfaces ---
    val Background = Color(0xFFF7F9F7)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceVariant = Color(0xFFF0F2F0)
    val SurfaceContainer get() = SurfaceVariant

    // --- Text ---
    val OnBackground = Color(0xFF26352D)
    val OnSurface = Color(0xFF26352D)
    val OnSurfaceVariant = Color(0xFF596B61)

    // --- Outlines / dividers ---
    val Outline = Color(0xFFDEE7E0)
    val OutlineVariant = Color(0xFFD0D8D3)
    val DragHandle get() = Outline

    // --- Chart / data-viz ---
    val ChartTeal = Color(0xFF83BCC8)
    val ChartAmber get() = ExposureModerate
    val ChartTerracotta get() = ExposureHigh
    val ChartCoral get() = ExposureVeryHigh
    val TimelineLine = Color(0xFFB8D4C2)

    // --- Warning / amber (SVG: bg #F8EFCE, text #816822) ---
    val WarningContainer = Color(0xFFF8EFCE)
    val OnWarningContainer = Color(0xFF816822)

    // --- Exposure status (data-driven only) ---
    val ExposureGood = Color(0xFF8FC9A8)
    val ExposureModerate = Color(0xFFE7D18B)
    val ExposureHigh = Color(0xFFE8A77F)
    val ExposureVeryHigh = Color(0xFFD98787)

    // --- Semantic state aliases (single source, no duplicate hex) ---
    val Success get() = ExposureGood
    val Warning get() = ExposureHigh
    val Error get() = ExposureVeryHigh
    val Info get() = Secondary

    // --- Map (colors.json map tokens) ---
    val MapLand = Color(0xFFF7F9F7)
    val MapWater = Color(0xFFDCECF3)
    val MapPark = Color(0xFFE7F2EB)
    val MapMajorRoad = Color(0xFFB8C5BC)
    val MapMinorRoad = Color(0xFFE8EDE8)
    val MapBuilding = Color(0xFFF0F2F0)
}