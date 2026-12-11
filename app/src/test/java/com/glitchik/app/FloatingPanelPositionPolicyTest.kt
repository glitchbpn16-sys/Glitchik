package com.glitchik.app

import org.junit.Assert.assertEquals
import org.junit.Test

class FloatingPanelPositionPolicyTest {
    @Test
    fun normalizedPositionIsClampedToTheAvailableRange() {
        val result = normalizeFloatingPanelPosition(-0.2f, 1.4f)

        assertEquals(0f, result.xFraction, 0f)
        assertEquals(1f, result.yFraction, 0f)
    }

    @Test
    fun nonFiniteCoordinatesUseSafeDefaults() {
        val result = normalizeFloatingPanelPosition(
            xFraction = Float.NaN,
            yFraction = Float.POSITIVE_INFINITY,
            fallbackX = 0.25f,
            fallbackY = 0.75f
        )

        assertEquals(0.25f, result.xFraction, 0f)
        assertEquals(0.75f, result.yFraction, 0f)
    }

    @Test
    fun pixelOffsetUsesFreeSpaceSoPanelNeverLeavesTheContainer() {
        val result = resolveFloatingPanelOffset(
            containerWidthPx = 400,
            containerHeightPx = 800,
            panelWidthPx = 100,
            panelHeightPx = 120,
            position = FloatingPanelPosition(0.5f, 0.25f)
        )

        assertEquals(150, result.xPx)
        assertEquals(170, result.yPx)
    }

    @Test
    fun oversizedPanelIsPinnedToTheTopLeftInsteadOfUsingNegativeOffsets() {
        val result = resolveFloatingPanelOffset(
            containerWidthPx = 80,
            containerHeightPx = 90,
            panelWidthPx = 120,
            panelHeightPx = 130,
            position = FloatingPanelPosition(1f, 1f)
        )

        assertEquals(0, result.xPx)
        assertEquals(0, result.yPx)
    }
}
