package com.glitchik.app.mascot.renderer

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.glitchik.app.mascot.state.MascotAccessory

/** Lightweight vector renderer: one canvas, no bitmaps, shaders, or per-frame allocations. */
internal fun DrawScope.drawBloobby(scene: MascotSceneSpec, compact: Boolean, blinkFactor: Float = 1f) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.5f, h * 0.51f)
    val bodyRx = w * if (compact) 0.43f else 0.405f
    val bodyRy = h * if (compact) 0.42f else 0.39f
    val outline = Color(0xFF9E527E)
    val eyeColor = Color(0xFF45243B)
    val bodyColor = scene.bodyColor

    // Small feet merge into the silhouette so the mascot remains readable at 28 dp.
    drawOval(bodyColor, Offset(w * 0.18f, h * 0.75f), Size(w * 0.25f, h * 0.14f))
    drawOval(bodyColor, Offset(w * 0.57f, h * 0.75f), Size(w * 0.25f, h * 0.14f))
    drawOval(bodyColor, Offset(center.x - bodyRx, center.y - bodyRy), Size(bodyRx * 2f, bodyRy * 2f))
    drawOval(
        outline.copy(alpha = 0.58f),
        Offset(center.x - bodyRx, center.y - bodyRy),
        Size(bodyRx * 2f, bodyRy * 2f),
        style = Stroke((w * 0.018f).coerceAtLeast(0.8f))
    )

    val eyeY = h * 0.46f + scene.eyeLookY * h
    val eyeOffset = w * 0.115f
    val eyeRadius = (w * 0.035f).coerceAtLeast(1.3f)
    val leftEye = Offset(center.x - eyeOffset + scene.eyeLookX * w * 0.06f, eyeY)
    val rightEye = Offset(center.x + eyeOffset + scene.eyeLookX * w * 0.06f, eyeY)

    when (scene.eyeExpression) {
        MascotEyes.SLEEPY, MascotEyes.HALF_CLOSED -> {
            drawLine(eyeColor, leftEye + Offset(-eyeRadius, 0f), leftEye + Offset(eyeRadius, 0f), eyeRadius * 0.55f)
            drawLine(eyeColor, rightEye + Offset(-eyeRadius, 0f), rightEye + Offset(eyeRadius, 0f), eyeRadius * 0.55f)
        }
        MascotEyes.ANGRY -> {
            drawCircle(eyeColor, eyeRadius * 0.9f, leftEye)
            drawCircle(eyeColor, eyeRadius * 0.9f, rightEye)
            drawLine(eyeColor, leftEye + Offset(-eyeRadius, -eyeRadius), leftEye + Offset(eyeRadius, -eyeRadius * 0.2f), eyeRadius * 0.45f)
            drawLine(eyeColor, rightEye + Offset(-eyeRadius, -eyeRadius * 0.2f), rightEye + Offset(eyeRadius, -eyeRadius), eyeRadius * 0.45f)
        }
        else -> {
            val eyeHeight = (eyeRadius * 2f * blinkFactor.coerceIn(0.06f, 1f)).coerceAtLeast(0.8f)
            drawOval(eyeColor, Offset(leftEye.x - eyeRadius * 0.55f, leftEye.y - eyeHeight * 0.5f), Size(eyeRadius * 1.1f, eyeHeight))
            drawOval(eyeColor, Offset(rightEye.x - eyeRadius * 0.55f, rightEye.y - eyeHeight * 0.5f), Size(eyeRadius * 1.1f, eyeHeight))
            if (!compact) {
                drawCircle(Color.White, eyeRadius * 0.24f, leftEye + Offset(-eyeRadius * 0.08f, -eyeRadius * 0.38f))
                drawCircle(Color.White, eyeRadius * 0.24f, rightEye + Offset(-eyeRadius * 0.08f, -eyeRadius * 0.38f))
            }
        }
    }

    if (scene.cheeks != MascotCheeks.NONE) {
        val cheekAlpha = if (scene.cheeks == MascotCheeks.PUFFED) 0.62f else 0.42f
        drawOval(Color(0xFFEF6F9E).copy(alpha = cheekAlpha), Offset(w * 0.25f, h * 0.58f), Size(w * 0.105f, h * 0.052f))
        drawOval(Color(0xFFEF6F9E).copy(alpha = cheekAlpha), Offset(w * 0.645f, h * 0.58f), Size(w * 0.105f, h * 0.052f))
    }

    val mouth = Offset(center.x, h * 0.605f)
    when (scene.mouthExpression) {
        MascotMouth.SMILE, MascotMouth.SIGH -> {
            val path = Path().apply {
                moveTo(mouth.x - w * 0.045f, mouth.y)
                quadraticTo(
                    mouth.x,
                    mouth.y + if (scene.mouthExpression == MascotMouth.SMILE) h * 0.05f else h * 0.025f,
                    mouth.x + w * 0.045f,
                    mouth.y
                )
            }
            drawPath(path, Color(0xFF8C385E), style = Stroke((w * 0.015f).coerceAtLeast(0.8f)))
        }
        MascotMouth.SMALL_O -> drawCircle(Color(0xFF8C385E), w * 0.018f, mouth)
        MascotMouth.PUFFED -> drawLine(Color(0xFF8C385E), mouth + Offset(-w * 0.035f, 0f), mouth + Offset(w * 0.035f, 0f), w * 0.018f)
        MascotMouth.FLAT -> drawLine(Color(0xFF8C385E), mouth + Offset(-w * 0.03f, h * 0.01f), mouth + Offset(w * 0.03f, h * 0.01f), w * 0.013f)
    }
    drawBloobbyAccessory(scene, w, h)
}

private fun DrawScope.drawBloobbyAccessory(scene: MascotSceneSpec, width: Float, height: Float) {
    val accent = scene.accentColor
    when (scene.accessory) {
        MascotAccessory.NONE -> Unit
        MascotAccessory.MUSIC_NOTE -> {
            drawCircle(accent, width * 0.055f, Offset(width * 0.76f, height * 0.25f))
            drawLine(accent, Offset(width * 0.79f, height * 0.25f), Offset(width * 0.79f, height * 0.13f), width * 0.022f)
        }
        MascotAccessory.STAR_CLIP -> {
            drawCircle(accent, width * 0.065f, Offset(width * 0.72f, height * 0.18f))
            drawCircle(Color.White.copy(alpha = 0.8f), width * 0.018f, Offset(width * 0.72f, height * 0.18f))
        }
        MascotAccessory.HEADPHONES -> drawArc(
            accent, 180f, 180f, false,
            Offset(width * 0.20f, height * 0.16f),
            Size(width * 0.60f, height * 0.56f),
            style = Stroke(width * 0.045f)
        )
        MascotAccessory.GLASS_AURA -> drawCircle(
            accent.copy(alpha = 0.20f),
            width * 0.46f,
            Offset(width * 0.50f, height * 0.50f),
            style = Stroke(width * 0.055f)
        )
        MascotAccessory.PIXEL_PIN -> drawRect(
            accent,
            Offset(width * 0.66f, height * 0.16f),
            Size(width * 0.12f, height * 0.12f)
        )
        MascotAccessory.LEAF -> {
            val leaf = Path().apply {
                moveTo(width * 0.70f, height * 0.22f)
                quadraticTo(width * 0.82f, height * 0.08f, width * 0.84f, height * 0.24f)
                quadraticTo(width * 0.77f, height * 0.34f, width * 0.70f, height * 0.22f)
            }
            drawPath(leaf, accent)
        }
        MascotAccessory.BUBBLE -> {
            drawCircle(accent.copy(alpha = 0.30f), width * 0.075f, Offset(width * 0.76f, height * 0.22f))
            drawCircle(Color.White.copy(alpha = 0.8f), width * 0.018f, Offset(width * 0.74f, height * 0.20f))
        }
    }
}
