package com.glitchik.app

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

/** Lightweight 2D cel-shaded companion. No 3D assets or camera effects. */
@Composable
fun BlobbyMascot(
    size: Dp,
    behavior: MascotBehavior = MascotBehavior.preview(),
    character: MascotCharacter = MascotCharacter.BLOBBY,
    modifier: Modifier = Modifier,
    onTap: () -> Unit = {}
) {
    val context = LocalContext.current
    val powerSaveState = remember(context) {
        mutableStateOf(context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true)
    }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                powerSaveState.value =
                    context?.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
            }
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }
    val powerSave = powerSaveState.value
    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) <= 0f
        }.getOrDefault(false)
    }
    val animationValues = if (behavior.isPlaying && !powerSave && !reduceMotion) {
        val motion = rememberInfiniteTransition(label="mascot-motion")
        val bounce by motion.animateFloat(
            -1.5f, 2f,
            infiniteRepeatable(tween(if(behavior.pose==MascotPose.DANCE)330 else 1650), RepeatMode.Reverse),
            label="mascot-bounce"
        )
        val step by motion.animateFloat(
            -1f, 1f,
            infiniteRepeatable(tween(if(behavior.pose==MascotPose.WALK || behavior.pose==MascotPose.BICYCLE)420 else 1400), RepeatMode.Reverse),
            label="mascot-step"
        )
        bounce to step
    } else {
        0f to 0f
    }
    val bounce = animationValues.first
    val step = animationValues.second

    Canvas(modifier=modifier.size(size).clipToBounds().clickable(onClick=onTap)) {
        val w=this.size.width
        val h=this.size.height
        val u=minOf(w,h)/100f
        val main=Color(character.mainColor)
        val shadow=Color(character.shadowColor)
        val highlight=Color(character.highlightColor)
        val sceneGlow=when(behavior.scene) {
            MascotScene.SUNRISE -> Color(0xFFFFB56B)
            MascotScene.DAY -> Color(0xFFFFE39B)
            MascotScene.SUNSET -> Color(0xFFFF8E77)
            MascotScene.TWILIGHT -> Color(0xFFB59BFF)
            MascotScene.NIGHT -> Color(0xFF8BAEFF)
        }
        if(behavior.scene==MascotScene.NIGHT||behavior.scene==MascotScene.TWILIGHT) {
            drawCircle(sceneGlow.copy(alpha=.82f),6.5f*u,Offset(w*.82f,h*.16f))
            drawCircle(Color(0xFF111629),5.5f*u,Offset(w*.85f,h*.14f))
            listOf(Offset(.16f,.20f),Offset(.75f,.33f),Offset(.24f,.57f)).forEach {
                drawCircle(Color.White.copy(alpha=.8f),1.2f*u,Offset(w*it.x,h*it.y))
            }
        } else drawCircle(sceneGlow.copy(alpha=.85f),7.5f*u,Offset(w*.82f,h*.16f))

        val footShift=if(behavior.pose==MascotPose.WALK) step*2.8f*u else 0f
        val jump=if(behavior.pose==MascotPose.DANCE) bounce*1.4f*u else 0f
        drawOval(shadow,Offset(w*.27f+footShift,h*.80f-jump),Size(w*.20f,h*.11f))
        drawOval(shadow,Offset(w*.54f-footShift,h*.80f-jump),Size(w*.20f,h*.11f))
        val armSwing=if(behavior.pose==MascotPose.DANCE) step*6f*u else 0f
        drawLine(shadow,Offset(w*.22f,h*.58f-jump),Offset(w*.11f,h*.68f+armSwing),5.5f*u,StrokeCap.Round)
        drawLine(shadow,Offset(w*.78f,h*.58f-jump),Offset(w*.89f,h*.68f-armSwing),5.5f*u,StrokeCap.Round)

        val body=Path().apply {
            moveTo(w*.12f,h*.65f)
            cubicTo(w*.08f,h*.48f,w*.14f,h*.26f,w*.31f,h*.20f)
            cubicTo(w*.34f,h*.06f,w*.47f,h*.09f,w*.50f,h*.19f)
            cubicTo(w*.60f,h*.12f,w*.72f,h*.19f,w*.82f,h*.31f)
            cubicTo(w*.91f,h*.44f,w*.89f,h*.68f,w*.72f,h*.76f)
            cubicTo(w*.59f,h*.84f,w*.34f,h*.84f,w*.21f,h*.75f)
            cubicTo(w*.16f,h*.72f,w*.13f,h*.69f,w*.12f,h*.65f)
            close()
        }
        drawPath(body,Brush.linearGradient(listOf(highlight,main,shadow),Offset(w*.20f,h*.12f),Offset(w*.83f,h*.88f)))
        drawPath(body,Color.White.copy(alpha=.8f),style=Stroke(width=1.7f*u))
        drawOval(Color.White.copy(alpha=.55f),Offset(w*.25f,h*.25f),Size(w*.14f,h*.07f))

        // Bloop has his own fringe and scarf silhouette rather than being only a recolor.
        when (character) {
            MascotCharacter.BLOOP -> {
                val fringe = Path().apply {
                    moveTo(w*.28f,h*.34f)
                    cubicTo(w*.31f,h*.19f,w*.44f,h*.17f,w*.54f,h*.25f)
                    lineTo(w*.61f,h*.19f)
                    lineTo(w*.60f,h*.32f)
                    lineTo(w*.53f,h*.29f)
                    lineTo(w*.48f,h*.35f)
                    lineTo(w*.42f,h*.30f)
                    close()
                }
                drawPath(fringe, Color(0xFF26396F))
                drawCircle(Color(0xFFB9ECFF), 2.3f*u, Offset(w*.61f,h*.30f))
                drawLine(Color(0xFF294C9B),Offset(w*.39f,h*.70f),Offset(w*.51f,h*.76f),3.4f*u,StrokeCap.Round)
                drawLine(Color(0xFF294C9B),Offset(w*.51f,h*.76f),Offset(w*.62f,h*.69f),3.4f*u,StrokeCap.Round)
            }
            MascotCharacter.NOX -> {
                val fringe = Path().apply {
                    moveTo(w*.26f,h*.31f)
                    cubicTo(w*.33f,h*.15f,w*.54f,h*.15f,w*.70f,h*.30f)
                    lineTo(w*.62f,h*.29f)
                    lineTo(w*.57f,h*.38f)
                    lineTo(w*.49f,h*.30f)
                    lineTo(w*.41f,h*.37f)
                    close()
                }
                drawPath(fringe, Color(0xFF35295F))
                drawCircle(Color(0xFFB8A8FF), 2.0f*u, Offset(w*.30f,h*.31f))
                drawLine(Color(0xFF51419A),Offset(w*.39f,h*.70f),Offset(w*.50f,h*.77f),3.2f*u,StrokeCap.Round)
                drawLine(Color(0xFF51419A),Offset(w*.50f,h*.77f),Offset(w*.62f,h*.70f),3.2f*u,StrokeCap.Round)
            }
            MascotCharacter.BLOBBY -> Unit
        }

        val angry=behavior.mood==MascotMood.CAPRICIOUS
        val sad=behavior.mood==MascotMood.MELANCHOLIC
        val sleepy=behavior.pose==MascotPose.SLEEP||behavior.mood==MascotMood.SLEEPY
        val eyeY=h*.46f
        val left=Offset(w*.39f,eyeY)
        val right=Offset(w*.62f,eyeY)
        val eyeSize=Size(w*.105f,h*.15f)
        listOf(left,right).forEach { eye ->
            drawOval(Color(0xFF24162F),Offset(eye.x-eyeSize.width/2,eye.y-eyeSize.height/2),eyeSize)
            drawCircle(Color(0xFF9F55FA),3.4f*u,Offset(eye.x,eye.y+2f*u))
            drawCircle(Color.White,1.7f*u,Offset(eye.x-2f*u,eye.y-4f*u))
        }
        if(angry) {
            drawLine(Color(0xFF32162D),Offset(w*.31f,h*.36f),Offset(w*.43f,h*.39f),2.4f*u,StrokeCap.Round)
            drawLine(Color(0xFF32162D),Offset(w*.57f,h*.39f),Offset(w*.70f,h*.35f),2.4f*u,StrokeCap.Round)
        }
        if(sad||sleepy) {
            drawLine(Color(0xFF6D235D),Offset(w*.45f,h*.62f),Offset(w*.55f,h*.62f),2.2f*u,StrokeCap.Round)
        } else {
            val mouth=Path().apply {
                moveTo(w*.45f,h*.61f)
                quadraticTo(w*.50f,h*(if(angry).64f else .68f),w*.55f,h*.61f)
            }
            drawPath(mouth,Color(0xFF572044),style=Stroke(width=2.2f*u,cap=StrokeCap.Round))
        }
        drawCircle(Color(0xFFFF91B9).copy(alpha=.55f),3.2f*u,Offset(w*.28f,h*.56f))
        drawCircle(Color(0xFFFF91B9).copy(alpha=.55f),3.2f*u,Offset(w*.73f,h*.56f))

        if(behavior.scarVisible) {
            val scar=Path().apply {
                moveTo(w*.71f,h*.35f); lineTo(w*.74f,h*.39f); lineTo(w*.71f,h*.43f); lineTo(w*.77f,h*.47f)
            }
            if(behavior.scarGlowing) drawPath(scar,Color(0xFFFF1F46).copy(alpha=.36f),style=Stroke(width=7f*u,cap=StrokeCap.Round))
            drawPath(scar,Color(0xFFFF244F),style=Stroke(width=2.8f*u,cap=StrokeCap.Round))
            drawLine(Color(0xFFFFA7B6),Offset(w*.725f,h*.385f),Offset(w*.75f,h*.405f),.9f*u,StrokeCap.Round)
        }
        when(behavior.pose) {
            MascotPose.DANCE -> {
                drawCircle(Color(0xFFFFD75E),2.8f*u,Offset(w*.14f,h*.20f))
                drawCircle(Color(0xFF8EDCFF),2.8f*u,Offset(w*.86f,h*.25f))
            }
            MascotPose.ROCK -> drawLine(Color(0xFFFF244F),Offset(w*.82f,h*.30f),Offset(w*.91f,h*.22f),2.4f*u,StrokeCap.Round)
            MascotPose.SLEEP -> drawLine(Color.White.copy(alpha=.7f),Offset(w*.83f,h*.50f),Offset(w*.89f,h*.46f),1.3f*u,StrokeCap.Round)
            else -> Unit
        }
        if(behavior.pose==MascotPose.BICYCLE) {
            val y=h*.86f; val x1=w*.25f; val x2=w*.75f; val radius=7f*u
            drawCircle(Color(0xFF3A315D),radius,Offset(x1,y),style=Stroke(width=1.6f*u))
            drawCircle(Color(0xFF3A315D),radius,Offset(x2,y),style=Stroke(width=1.6f*u))
            drawLine(Color(0xFFFFD45E),Offset(x1,y),Offset(w*.49f,h*.75f),1.5f*u)
            drawLine(Color(0xFFFFD45E),Offset(w*.49f,h*.75f),Offset(x2,y),1.5f*u)
            drawLine(Color(0xFFFFD45E),Offset(x1,y),Offset(x2,y),1.5f*u)
        }
    }
}
