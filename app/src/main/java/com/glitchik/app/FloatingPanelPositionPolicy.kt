package com.glitchik.app

import kotlin.math.roundToInt

internal data class FloatingPanelPosition(
    val xFraction: Float,
    val yFraction: Float
)

internal data class FloatingPanelPixelOffset(
    val xPx: Int,
    val yPx: Int
)

/**
 * Normalizes persisted position fractions. Corrupt or non-finite preferences
 * fall back to a safe location instead of producing an invalid Compose offset.
 */
internal fun normalizeFloatingPanelPosition(
    xFraction: Float,
    yFraction: Float,
    fallbackX: Float = 0.86f,
    fallbackY: Float = 0.76f
): FloatingPanelPosition {
    val safeFallbackX = fallbackX.takeIf(Float::isFinite)?.coerceIn(0f, 1f) ?: 0.86f
    val safeFallbackY = fallbackY.takeIf(Float::isFinite)?.coerceIn(0f, 1f) ?: 0.76f

    return FloatingPanelPosition(
        xFraction = xFraction.takeIf(Float::isFinite)?.coerceIn(0f, 1f) ?: safeFallbackX,
        yFraction = yFraction.takeIf(Float::isFinite)?.coerceIn(0f, 1f) ?: safeFallbackY
    )
}

/**
 * Converts normalized coordinates to pixels using only the free area outside
 * the panel itself. Oversized panels stay pinned at zero rather than moving
 * outside the visible container.
 */
internal fun resolveFloatingPanelOffset(
    containerWidthPx: Int,
    containerHeightPx: Int,
    panelWidthPx: Int,
    panelHeightPx: Int,
    position: FloatingPanelPosition
): FloatingPanelPixelOffset {
    require(containerWidthPx >= 0) { "containerWidthPx must not be negative" }
    require(containerHeightPx >= 0) { "containerHeightPx must not be negative" }
    require(panelWidthPx >= 0) { "panelWidthPx must not be negative" }
    require(panelHeightPx >= 0) { "panelHeightPx must not be negative" }

    val normalized = normalizeFloatingPanelPosition(position.xFraction, position.yFraction)
    val freeWidth = (containerWidthPx - panelWidthPx).coerceAtLeast(0)
    val freeHeight = (containerHeightPx - panelHeightPx).coerceAtLeast(0)

    return FloatingPanelPixelOffset(
        xPx = (freeWidth * normalized.xFraction).roundToInt().coerceIn(0, freeWidth),
        yPx = (freeHeight * normalized.yFraction).roundToInt().coerceIn(0, freeHeight)
    )
}
