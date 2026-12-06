package com.glitchik.app.mascot.renderer

import androidx.compose.runtime.staticCompositionLocalOf
import com.glitchik.app.mascot.state.MascotStateMachine

/** The activity supplies one instance; all mascot UI slots read the same state machine. */
val LocalBloobbyMascotMachine = staticCompositionLocalOf<MascotStateMachine?> { null }
