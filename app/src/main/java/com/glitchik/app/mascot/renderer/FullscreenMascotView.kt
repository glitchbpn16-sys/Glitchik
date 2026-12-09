package com.glitchik.app.mascot.renderer

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glitchik.app.mascot.state.MascotDisplayMode
import com.glitchik.app.mascot.state.MascotEvent
import com.glitchik.app.mascot.state.MascotPose
import com.glitchik.app.mascot.state.MascotStateMachine

/** Full-focus renderer. It reads the same state stream as CompactMascotView. */
@Composable
fun FullscreenMascotView(
    machine: MascotStateMachine,
    modifier: Modifier = Modifier,
    size: Dp = 208.dp,
    showMoodLabel: Boolean = true
) {
    val snapshot by machine.state.collectAsState()
    val scene = MascotSceneSpec.from(snapshot)
    val motion = rememberInfiniteTransition(label = "bloobby-fullscreen-idle")
    val breathe by motion.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.015f,
        animationSpec = infiniteRepeatable(tween(if (scene.pose == MascotPose.DROWSY) 3_200 else 2_100), RepeatMode.Reverse),
        label = "bloobby-fullscreen-breathe"
    )
    val blinkFactor by motion.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3_200
                1f at 0
                1f at 2_940
                0.08f at 2_995
                1f at 3_060
                1f at 3_200
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "bloobby-fullscreen-blink"
    )
    val walkProgress by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(18_000, easing = LinearEasing),
            RepeatMode.Restart
        ),
        label = "bloobby-fullscreen-walk"
    )
    val reactionScale by animateFloatAsState(
        targetValue = when (scene.pose) {
            MascotPose.BOUNCING -> 1.045f
            MascotPose.PUFFED -> 1.025f
            MascotPose.DODGING -> 0.96f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 340f),
        label = "bloobby-fullscreen-reaction"
    )

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.TopStart) {
        val maxX = (maxWidth - size).coerceAtLeast(0.dp)
        val maxY = (maxHeight - size).coerceAtLeast(0.dp)
        val progress = if (snapshot.isPlaying) walkProgress.coerceIn(0f, 0.999999f) else 0f
        val mascotX: Dp
        val mascotY: Dp
        when {
            progress < 0.25f -> {
                mascotX = maxX * (progress * 4f)
                mascotY = 0.dp
            }
            progress < 0.50f -> {
                mascotX = maxX
                mascotY = maxY * ((progress - 0.25f) * 4f)
            }
            progress < 0.75f -> {
                mascotX = maxX * (1f - (progress - 0.50f) * 4f)
                mascotY = maxY
            }
            else -> {
                mascotX = 0.dp
                mascotY = maxY * (1f - (progress - 0.75f) * 4f)
            }
        }
        Canvas(
            modifier = Modifier
                .offset(x = mascotX, y = mascotY)
                .size(size)
                .scale(breathe * reactionScale)
                .semantics {
                    contentDescription = scene.moodLabel
                    role = Role.Button
                }
                .clickable {
                    machine.dispatch(MascotEvent.UserPoke(0.76f, 0.5f, MascotDisplayMode.FULLSCREEN))
                }
        ) {
            drawBloobby(
                scene,
                compact = false,
                blinkFactor = if (scene.eyeExpression == MascotEyes.SLEEPY) 1f else blinkFactor
            )
        }
        IconButton(
            onClick = { machine.setMuted(!snapshot.isMuted) },
            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
        ) {
            Icon(
                imageVector = if (snapshot.isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                contentDescription = if (snapshot.isMuted) "Включить звуки Bloobby" else "Выключить звуки Bloobby",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        if (showMoodLabel) {
            Text(
                scene.moodLabel,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}
