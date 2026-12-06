package com.glitchik.app.mascot.renderer

import androidx.compose.runtime.staticCompositionLocalOf
import com.glitchik.app.mascot.state.MascotStateMachine
import com.glitchik.app.mascot.voice.BloobbyVoiceEngine

/** The activity supplies one instance; all mascot UI slots read the same state machine. */
val LocalBloobbyMascotMachine = staticCompositionLocalOf<MascotStateMachine?> { null }

/** Activity-owned short-cue engine; composition reads it only while visible. */
val LocalBloobbyVoiceEngine = staticCompositionLocalOf<BloobbyVoiceEngine?> { null }
