package com.glitchik.app.mascot.renderer

import androidx.compose.runtime.staticCompositionLocalOf
import com.glitchik.app.mascot.state.MascotStateMachine
import com.glitchik.app.mascot.voice.BloobbyVoiceEngine

/** Activity-owned objects shared by compact and fullscreen mascot composables. */
val LocalBloobbyMascotMachine = staticCompositionLocalOf<MascotStateMachine?> { null }
val LocalBloobbyVoiceEngine = staticCompositionLocalOf<BloobbyVoiceEngine?> { null }
