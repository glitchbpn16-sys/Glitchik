package com.glitchik.app.mascot.voice

import com.glitchik.app.mascot.state.MascotEvent
import com.glitchik.app.mascot.state.MascotState

/** Original, non-verbal Bloobby chirps. No existing character voice or recordings are used. */
object VoiceCueMapper {
    fun fromEvent(event: MascotEvent): VoiceCue? = when (event) {
        is MascotEvent.TrackStarted -> VoiceCue.HELLO
        is MascotEvent.TrackSkipped -> if (event.streakCount >= 3) VoiceCue.GRUMPY else null
        is MascotEvent.PlaybackChanged -> if (event.isPlaying) VoiceCue.WAKE else VoiceCue.SIGH
        is MascotEvent.VolumeChanged -> if (event.level >= 0.95f) VoiceCue.GRUMPY else null
        is MascotEvent.StyleApplied -> VoiceCue.ABSORB
        is MascotEvent.NetworkChanged -> if (!event.isOnline && !event.hasCachedTrack) VoiceCue.OFFLINE else if (!event.isOnline) VoiceCue.HAPPY else null
        is MascotEvent.PlaybackError -> VoiceCue.GRUMPY
        is MascotEvent.UserPoke -> VoiceCue.POKE_PUFF
        MascotEvent.TrackLiked -> VoiceCue.HAPPY
        MascotEvent.CacheCompleted -> VoiceCue.CACHE_SUCCESS
        MascotEvent.ListeningPatternChanged, MascotEvent.UserActivity -> null
    }

    fun forState(state: MascotState): VoiceCue? = when (state) {
        MascotState.HAPPY -> VoiceCue.HAPPY
        MascotState.GRUMPY -> VoiceCue.GRUMPY
        MascotState.SLEEPY -> VoiceCue.SIGH
        MascotState.ABSORBING -> VoiceCue.ABSORB
        MascotState.OFFLINE_GRUMP -> VoiceCue.OFFLINE
        MascotState.IDLE, MascotState.MUTED -> null
    }

    fun parameters(cue: VoiceCue, pitchScale: Float = 1f): VoiceCueParameters {
        val base = when (cue) {
            VoiceCue.HELLO -> VoiceCueParameters(660f, 920f, 115, 0.22f)
            VoiceCue.HAPPY -> VoiceCueParameters(720f, 1_120f, 145, 0.24f)
            VoiceCue.GRUMPY -> VoiceCueParameters(260f, 175f, 105, 0.19f)
            VoiceCue.SIGH -> VoiceCueParameters(420f, 240f, 260, 0.10f)
            VoiceCue.WAKE -> VoiceCueParameters(430f, 760f, 105, 0.18f)
            VoiceCue.ABSORB -> VoiceCueParameters(360f, 1_020f, 190, 0.20f)
            VoiceCue.OFFLINE -> VoiceCueParameters(300f, 190f, 220, 0.14f)
            VoiceCue.POKE_DODGE -> VoiceCueParameters(1_000f, 570f, 85, 0.18f)
            VoiceCue.POKE_PUFF -> VoiceCueParameters(390f, 310f, 135, 0.18f)
            VoiceCue.CACHE_SUCCESS -> VoiceCueParameters(650f, 1_000f, 125, 0.20f)
        }
        val scale = pitchScale.coerceIn(0.75f, 1.25f)
        return base.copy(
            startFrequencyHz = base.startFrequencyHz * scale,
            endFrequencyHz = base.endFrequencyHz * scale
        )
    }
}
