package com.glitchik.app

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

val LocalGlass = compositionLocalOf<LayerBackdrop?> { null }
val LocalBottomInset = compositionLocalOf<Dp> { 0.dp }

/** Жидкое стекло: преломление с Android 13, размытие с Android 12, ниже плотная заливка. */
fun Modifier.liquidGlass(backdrop: LayerBackdrop, shape: Shape, tint: Color): Modifier = drawBackdrop(
    backdrop = backdrop,
    shape = { shape },
    effects = {
        vibrancy()
        blur(6.dp.toPx())
        if (Build.VERSION.SDK_INT >= 33) lens(18.dp.toPx(), 36.dp.toPx())
    },
    onDrawSurface = { drawRect(tint.copy(alpha = if (Build.VERSION.SDK_INT < 31) 0.94f else if (tint.luminance() > 0.4f) 0.72f else 0.38f)) }
)

/** Фон, от которого преломляются карточки внутри экранов. */
val LocalCardGlass = compositionLocalOf<LayerBackdrop?> { null }

private fun cardModifier(glass: LayerBackdrop?, shape: Shape, color: Color): Modifier =
    if (glass != null && shape is CornerBasedShape && color.alpha > 0f) Modifier.liquidGlass(glass, shape, color) else Modifier

@Composable
fun AppSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    content: @Composable () -> Unit
) {
    val glass = LocalCardGlass.current
    val effect = cardModifier(glass, shape, color)
    val on = effect != Modifier
    Surface(
        modifier = modifier.then(effect), shape = shape, color = if (on) Color.Transparent else color,
        contentColor = contentColor, tonalElevation = if (on) 0.dp else tonalElevation,
        shadowElevation = if (on) 0.dp else shadowElevation, border = if (on) null else border, content = content
    )
}

@Composable
fun AppSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    content: @Composable () -> Unit
) {
    val glass = LocalCardGlass.current
    val effect = cardModifier(glass, shape, color)
    val on = effect != Modifier
    Surface(
        onClick = onClick, modifier = modifier.then(effect), enabled = enabled, shape = shape,
        color = if (on) Color.Transparent else color, contentColor = contentColor,
        tonalElevation = if (on) 0.dp else tonalElevation, shadowElevation = if (on) 0.dp else shadowElevation,
        border = if (on) null else border, content = content
    )
}


