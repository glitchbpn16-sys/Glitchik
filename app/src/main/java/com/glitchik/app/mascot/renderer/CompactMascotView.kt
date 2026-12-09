package com.glitchik.app.mascot.renderer

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.layout.offset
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

/** Small companion for mini-player bars. The machine is shared with the full scene. */
@Composable
fun CompactMascotView(
    machine: MascotStateMachine,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    onOpenPlayer: (() -> Unit)? = null
) {
    val snapshot by machine.state.collectAsState()
    val scene = MascotSceneSpec.from(snapshot)
    val idleMotion = rememberInfiniteTransition(label = "bloobby-compact-idle")
    val idleBob by idleMotion.animateFloat(
        initialValue = -0.8f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(2_500), RepeatMode.Reverse),
        label = "bloobby-compact-bob"
    )
    val blinkFactor by idleMotion.animateFloat(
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
        label = "bloobby-compact-blink"
    )
    val reactionScale by animateFloatAsState(
        targetValue = when (scene.pose) {
            MascotPose.BOUNCING -> 1.07f
            MascotPose.PUFFED -> 1.035f
            MascotPose.DODGING -> 0.94f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 520f),
        label = "bloobby-compact-reaction"
    )
    Canvas(
        modifier = modifier
            .size(size)
            .offset(y = if (snapshot.isPlaying) idleBob.dp else 0.dp)
            .scale(reactionScale)
            .semantics {
                contentDescription = scene.moodLabel
                role = Role.Button
            }
            .clickable {
                machine.dispatch(MascotEvent.UserPoke(0.5f, 0.5f, MascotDisplayMode.COMPACT))
                onOpenPlayer?.invoke()
            }
    ) {
        drawBloobby(scene, compact = true, blinkFactor = if (scene.eyeExpression == MascotEyes.SLEEPY) 1f else blinkFactor)
    }
}
