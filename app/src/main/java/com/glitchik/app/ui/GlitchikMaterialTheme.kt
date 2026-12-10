package com.glitchik.app.ui

import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import com.glitchik.app.DesignVisualPreset

/**
 * Uses the same Material 3 Expressive motion system on secondary activities
 * whenever the active visual preset is Expressive. Other presets keep their
 * own color and shape treatment without silently blending styles.
 */
@Composable
internal fun GlitchikMaterialTheme(
    preset: DesignVisualPreset,
    colorScheme: ColorScheme,
    shapes: Shapes = Shapes(),
    content: @Composable () -> Unit
) {
    if (preset.isExpressive) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = shapes,
            content = content
        )
    } else {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = shapes,
            content = content
        )
    }
}
