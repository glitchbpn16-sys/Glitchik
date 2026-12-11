package com.glitchik.app

import kotlin.math.pow

internal fun shouldUseSpotifyNowPlayingShell(preset: DesignVisualPreset, isNowPlaying: Boolean): Boolean =
    isNowPlaying && preset == DesignVisualPreset.SPOTIFY

internal enum class PlayerLayoutMode {
    PORTRAIT,
    COMPACT_LANDSCAPE,
    EXPANDED_LANDSCAPE
}

/**
 * Selects a player composition from the available window size rather than device labels.
 * Compact landscape retains readable transport controls on narrower phones.
 */
internal fun resolvePlayerLayoutMode(widthDp: Int, heightDp: Int): PlayerLayoutMode {
    require(widthDp > 0) { "widthDp must be positive" }
    require(heightDp > 0) { "heightDp must be positive" }

    return when {
        widthDp <= heightDp -> PlayerLayoutMode.PORTRAIT
        widthDp >= 720 -> PlayerLayoutMode.EXPANDED_LANDSCAPE
        else -> PlayerLayoutMode.COMPACT_LANDSCAPE
    }
}

/**
 * Uses WCAG relative luminance to pick a light or dark Material color scheme.
 * The alpha channel is ignored because these tokens describe resolved surface colors.
 */
internal fun isLightSurface(argb: Long): Boolean {
    fun channel(shift: Int): Double =
        ((argb ushr shift) and 0xFFL).toDouble() / 255.0

    fun linearize(value: Double): Double =
        if (value <= 0.04045) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)

    val red = linearize(channel(16))
    val green = linearize(channel(8))
    val blue = linearize(channel(0))
    val luminance = 0.2126 * red + 0.7152 * green + 0.0722 * blue

    return luminance >= 0.45
}
