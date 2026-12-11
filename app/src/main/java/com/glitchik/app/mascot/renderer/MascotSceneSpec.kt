package com.glitchik.app.mascot.renderer

import androidx.compose.ui.graphics.Color
import com.glitchik.app.mascot.state.MascotAccessory
import com.glitchik.app.mascot.state.MascotPose
import com.glitchik.app.mascot.state.MascotSnapshot
import com.glitchik.app.mascot.state.MascotState

enum class MascotEyes { OPEN, HAPPY, HALF_CLOSED, ANGRY, SLEEPY }
enum class MascotMouth { SMILE, SMALL_O, PUFFED, FLAT, SIGH }
enum class MascotCheeks { NONE, BLUSH, PUFFED }

data class MascotSceneSpec(
    val bodyColor: Color,
    val accentColor: Color,
    val eyeExpression: MascotEyes,
    val mouthExpression: MascotMouth,
    val cheeks: MascotCheeks,
    val accessory: MascotAccessory,
    val pose: MascotPose,
    val eyeLookX: Float,
    val eyeLookY: Float,
    val bounceAmplitudeDp: Float,
    val breathAmplitude: Float,
    val moodLabel: String
) {
    companion object {
        fun from(snapshot: MascotSnapshot): MascotSceneSpec {
            val mood = snapshot.visualState
            val expressions = when (mood) {
                MascotState.HAPPY -> Triple(MascotEyes.HAPPY, MascotMouth.SMILE, MascotCheeks.BLUSH)
                MascotState.GRUMPY -> Triple(MascotEyes.ANGRY, MascotMouth.PUFFED, MascotCheeks.PUFFED)
                MascotState.SLEEPY -> Triple(MascotEyes.SLEEPY, MascotMouth.SIGH, MascotCheeks.NONE)
                MascotState.ABSORBING -> Triple(MascotEyes.OPEN, MascotMouth.SMALL_O, MascotCheeks.BLUSH)
                MascotState.OFFLINE_GRUMP -> Triple(MascotEyes.ANGRY, MascotMouth.FLAT, MascotCheeks.PUFFED)
                MascotState.IDLE, MascotState.MUTED -> Triple(MascotEyes.OPEN, MascotMouth.SMILE, MascotCheeks.NONE)
            }
            return MascotSceneSpec(
                bodyColor = Color(0xFFFFA7CF),
                accentColor = Color(snapshot.accentColorArgb),
                eyeExpression = expressions.first,
                mouthExpression = expressions.second,
                cheeks = expressions.third,
                accessory = snapshot.accessory,
                pose = snapshot.pose,
                eyeLookX = when (snapshot.pose) {
                    MascotPose.DODGING -> -0.45f
                    MascotPose.SUCTION -> 0.30f
                    else -> 0f
                },
                eyeLookY = if (mood == MascotState.SLEEPY) 0.08f else 0f,
                bounceAmplitudeDp = when (snapshot.pose) {
                    MascotPose.BOUNCING -> 3.5f
                    MascotPose.DODGING -> 4.5f
                    MascotPose.PUFFED -> 0.6f
                    else -> 1.2f
                },
                breathAmplitude = if (mood == MascotState.SLEEPY) 0.018f else 0.008f,
                moodLabel = if (snapshot.isMuted) {
                    "Bloobby молчит"
                } else when (mood) {
                    MascotState.IDLE -> "Bloobby ждёт"
                    MascotState.HAPPY -> "Bloobby доволен"
                    MascotState.GRUMPY -> "Bloobby капризничает"
                    MascotState.SLEEPY -> "Bloobby задремал"
                    MascotState.ABSORBING -> "Bloobby впитывает стиль"
                    MascotState.OFFLINE_GRUMP -> "Bloobby без сети"
                    MascotState.MUTED -> "Bloobby молчит"
                }
            )
        }
    }
}
