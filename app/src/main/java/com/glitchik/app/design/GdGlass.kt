package com.glitchik.app.design

import android.graphics.ColorMatrixColorFilter
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.RenderEffect as PlatformEffect

/*
 * Liquid Glass.
 * Всё, что лежит внутри gdBackdropSource, записывается в GraphicsLayer.
 * gdGlass берёт эту запись, сдвигает под свою позицию, размывает, насыщает и (Android 13+) преломляет у краёв,
 * затем рисует блик и ободок. Стеклянные элементы должны лежать СНАРУЖИ источника, рядом с ним в Box.
 * Android 12 и ниже: без размытия, остаётся матовая полупрозрачная плашка.
 */

@Stable
class GdBackdrop internal constructor(internal val layer: GraphicsLayer) {
    internal var origin by mutableStateOf(Offset.Zero)
}

@Composable
fun rememberGdBackdrop(): GdBackdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { GdBackdrop(layer) }
}

fun Modifier.gdBackdropSource(backdrop: GdBackdrop): Modifier = this
    .onGloballyPositioned { backdrop.origin = it.positionInRoot() }
    .drawWithContent {
        val w = size.width.roundToInt().coerceAtLeast(1)
        val h = size.height.roundToInt().coerceAtLeast(1)
        backdrop.layer.record(this, layoutDirection, IntSize(w, h)) {
            this@drawWithContent.drawContent()
        }
        drawLayer(backdrop.layer)
    }

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object GdLens {
    private const val SRC = """
uniform shader content;
uniform float2 rectSize;
uniform float2 inset;
uniform float radius;
uniform float depth;
float sdf(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r, r);
    return length(max(q, float2(0.0, 0.0))) + min(max(q.x, q.y), 0.0) - r;
}
half4 main(float2 xy) {
    float2 hs = rectSize * 0.5;
    float2 p = xy - inset - hs;
    float d = sdf(p, hs, radius);
    float k = clamp(-d / depth, 0.0, 1.0);
    float bend = pow(1.0 - k, 3.0);
    float2 g = float2(
        sdf(p + float2(1.0, 0.0), hs, radius) - sdf(p - float2(1.0, 0.0), hs, radius),
        sdf(p + float2(0.0, 1.0), hs, radius) - sdf(p - float2(0.0, 1.0), hs, radius));
    float2 n = g / max(length(g), 0.0001);
    float2 o = -n * bend * depth;
    half4 a = content.eval(xy + o);
    half4 b = content.eval(xy + o * 1.12);
    half4 c = content.eval(xy + o * 1.24);
    return half4(a.r, b.g, c.b, a.a);
}
"""

    fun wrap(inner: PlatformEffect, pad: Float, w: Float, h: Float, r: Float, depth: Float): PlatformEffect {
        val sh = RuntimeShader(SRC)
        sh.setFloatUniform("rectSize", w, h)
        sh.setFloatUniform("inset", pad, pad)
        sh.setFloatUniform("radius", r)
        sh.setFloatUniform("depth", depth)
        return PlatformEffect.createChainEffect(PlatformEffect.createRuntimeShaderEffect(sh, "content"), inner)
    }
}

private fun glassEffect(blurPx: Float, full: Boolean, pad: Float, w: Float, h: Float, r: Float, depth: Float): RenderEffect? {
    if (Build.VERSION.SDK_INT < 31) return null
    return try {
        val sat = AndroidColorMatrix().apply { setSaturation(1.6f) }
        var fx = PlatformEffect.createColorFilterEffect(ColorMatrixColorFilter(sat))
        fx = PlatformEffect.createChainEffect(PlatformEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP), fx)
        if (full && Build.VERSION.SDK_INT >= 33) fx = GdLens.wrap(fx, pad, w, h, r, depth)
        fx.asComposeRenderEffect()
    } catch (e: Throwable) {
        null
    }
}

fun Modifier.gdGlass(
    backdrop: GdBackdrop?,
    radius: Dp,
    dark: Boolean,
    quality: GdGlassQuality,
    tint: Color? = null,
    blurDp: Dp = 22.dp,
    bendDp: Dp = 14.dp,
): Modifier = composed {
    val layer = rememberGraphicsLayer()
    var pos by remember { mutableStateOf(Offset.Zero) }
    val real = backdrop != null && quality != GdGlassQuality.OFF && Build.VERSION.SDK_INT >= 31
    val fill = tint ?: Color.White.copy(
        alpha = if (dark) (if (real) 0.09f else 0.16f) else (if (real) 0.34f else 0.62f),
    )
    val lift = if (real) {
        Modifier.shadow(
            14.dp, RoundedCornerShape(radius), clip = false,
            ambientColor = Color.Black.copy(alpha = 0.30f), spotColor = Color.Black.copy(alpha = 0.30f),
        )
    } else {
        Modifier
    }
    lift
        .onGloballyPositioned { pos = it.positionInRoot() }
        .drawWithCache {
            val w = size.width
            val h = size.height
            val r = min(radius.toPx(), min(w, h) / 2f)
            val blurPx = blurDp.toPx()
            val bendPx = bendDp.toPx()
            val pad = ceil(blurPx * 2f + bendPx)
            val shapePath = Path().apply { addRoundRect(RoundRect(0f, 0f, w, h, CornerRadius(r, r))) }
            if (real) layer.renderEffect = glassEffect(blurPx, quality == GdGlassQuality.FULL, pad, w, h, r, bendPx)
            val hi = Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.30f), Color.Transparent, Color.White.copy(alpha = 0.07f)),
                Offset.Zero, Offset(w, h),
            )
            val rim = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.90f), Color.White.copy(alpha = 0.10f),
                    Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.60f),
                ),
                Offset.Zero, Offset(w, h),
            )
            val sw = 1.2f * density
            onDrawWithContent {
                if (real && backdrop != null) {
                    val gw = (w + 2f * pad).roundToInt().coerceAtLeast(1)
                    val gh = (h + 2f * pad).roundToInt().coerceAtLeast(1)
                    val dx = pos.x - backdrop.origin.x
                    val dy = pos.y - backdrop.origin.y
                    layer.record(this, layoutDirection, IntSize(gw, gh)) {
                        translate(left = pad - dx, top = pad - dy) { drawLayer(backdrop.layer) }
                    }
                    clipPath(shapePath) {
                        translate(left = -pad, top = -pad) { drawLayer(layer) }
                    }
                }
                drawRoundRect(color = fill, cornerRadius = CornerRadius(r, r))
                drawRoundRect(brush = hi, cornerRadius = CornerRadius(r, r))
                drawRoundRect(
                    brush = rim,
                    topLeft = Offset(sw / 2f, sw / 2f),
                    size = Size(w - sw, h - sw),
                    cornerRadius = CornerRadius(r - sw / 2f, r - sw / 2f),
                    style = Stroke(width = sw),
                )
                drawContent()
            }
        }
}

/** Панель под блок управления: стекло, плотная плашка (Expressive или solid) или ничего. */
fun Modifier.gdPanel(spec: GdSpec, bd: GdBackdrop?, radius: Dp, solid: Boolean = false): Modifier = when {
    spec.glass -> this.gdGlass(bd, radius, spec.dark, spec.glassQuality)
    solid || spec.style == GdStyle.EXPRESSIVE -> this.clip(RoundedCornerShape(radius)).background(spec.c.surface)
    else -> this
}

@Composable
fun GdBackground(spec: GdSpec, track: GdTrack?, animate: Boolean, modifier: Modifier = Modifier) {
    val tint = track?.tintColor() ?: spec.c.accent
    val c = spec.c
    Box(modifier.fillMaxSize().background(c.bg)) {
        when (spec.style) {
            GdStyle.SPOTIFY -> Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(0f to tint.copy(alpha = 0.40f), 0.6f to Color.Transparent),
                ),
            )
            GdStyle.YOUTUBE_MUSIC -> Box(
                Modifier.fillMaxSize().background(
                    Brush.radialGradient(listOf(tint.copy(alpha = 0.32f), Color.Transparent), Offset(200f, 0f), 1500f),
                ),
            )
            GdStyle.SOUNDCLOUD -> Unit
            GdStyle.TELEGRAM,
            GdStyle.DISCORD,
            GdStyle.STEAM,
            GdStyle.MYSPOTI,
            GdStyle.MATERIAL_YOU -> Unit
            GdStyle.EXPRESSIVE -> Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(0f to c.container.copy(alpha = 0.55f), 0.5f to Color.Transparent),
                ),
            )
            GdStyle.LIQUID_GLASS -> GdAmbient(spec, track, tint, animate)
            // New palette-only presets use the base GdColors background without extra ambient layers.
            else -> Unit
        }
    }
}

@Composable
private fun GdAmbient(spec: GdSpec, track: GdTrack?, tint: Color, animate: Boolean) {
    val phase = if (animate) {
        rememberInfiniteTransition(label = "ambient").animateFloat(
            0f, 1f, infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Reverse), label = "ph",
        ).value
    } else {
        0.5f
    }
    val dark = spec.dark
    val art = track?.artwork
    Box(Modifier.fillMaxSize()) {
        if (art != null && Build.VERSION.SDK_INT >= 31 && spec.glassQuality != GdGlassQuality.OFF) {
            AsyncImage(
                model = art,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(56.dp, BlurredEdgeTreatment.Unbounded)
                    .alpha(if (dark) 0.75f else 0.55f),
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            fun orb(col: Color, cx: Float, cy: Float, rad: Float) =
                drawCircle(Brush.radialGradient(listOf(col, Color.Transparent), Offset(cx, cy), rad), rad, Offset(cx, cy))
            orb(tint.copy(alpha = if (dark) 0.55f else 0.40f), w * (0.15f + 0.45f * phase), h * 0.12f, w * 0.95f)
            orb(spec.c.accent.copy(alpha = if (dark) 0.35f else 0.30f), w * (0.95f - 0.5f * phase), h * 0.55f, w * 0.85f)
            orb(lerp(tint, Color(0xFFB066FF), 0.6f).copy(alpha = if (dark) 0.28f else 0.22f), w * (0.2f + 0.3f * phase), h * 0.95f, w * 0.9f)
        }
    }
}