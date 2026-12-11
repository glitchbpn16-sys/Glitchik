package com.glitchik.app.mascot.state

sealed interface MascotEvent {
    data class TrackStarted(
        val trackId: String?,
        val bitrate: Int?,
        val isCached: Boolean,
        val genre: String?
    ) : MascotEvent

    data class TrackSkipped(
        val deltaMs: Long,
        val streakCount: Int
    ) : MascotEvent

    data class PlaybackChanged(
        val isPlaying: Boolean,
        val reason: String? = null
    ) : MascotEvent

    data class VolumeChanged(val level: Float) : MascotEvent

    data class StyleApplied(
        val themeName: String,
        val accentColorArgb: Int,
        val presetId: String?
    ) : MascotEvent

    data class NetworkChanged(
        val isOnline: Boolean,
        val hasCachedTrack: Boolean
    ) : MascotEvent

    data class PlaybackError(val errorCode: String) : MascotEvent

    data class UserPoke(
        val x: Float,
        val y: Float,
        val mode: MascotDisplayMode
    ) : MascotEvent

    data object TrackLiked : MascotEvent
    data object CacheCompleted : MascotEvent
    data object ListeningPatternChanged : MascotEvent
    data object UserActivity : MascotEvent
}
