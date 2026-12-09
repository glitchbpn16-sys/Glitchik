package com.glitchik.app.mascot.state

enum class MascotState {
    IDLE,
    HAPPY,
    GRUMPY,
    SLEEPY,
    ABSORBING,
    OFFLINE_GRUMP,
    MUTED
}

enum class MascotDisplayMode { COMPACT, FULLSCREEN }

enum class MascotAccessory {
    NONE,
    MUSIC_NOTE,
    STAR_CLIP,
    HEADPHONES,
    GLASS_AURA,
    PIXEL_PIN,
    LEAF,
    BUBBLE
}

enum class MascotPose {
    RESTING,
    BOUNCING,
    PUFFED,
    DROWSY,
    SUCTION,
    DODGING,
    OFFLINE
}

data class MascotSnapshot(
    /** Public state includes MUTED; renderers should use visualState. */
    val state: MascotState = MascotState.IDLE,
    val visualState: MascotState = MascotState.IDLE,
    val pose: MascotPose = MascotPose.RESTING,
    val accessory: MascotAccessory = MascotAccessory.NONE,
    val isMuted: Boolean = false,
    val soundEnabled: Boolean = true,
    val isPlaying: Boolean = true,
    val isOnline: Boolean = true,
    val isCached: Boolean = false,
    val trackId: String? = null,
    val genre: String? = null,
    val themeName: String = "Material 3 Expressive",
    val presetId: String? = null,
    val accentColorArgb: Int = 0xFFFF8FB7.toInt(),
    val skipStreak: Int = 0,
    val lastErrorCode: String? = null,
    val lastReactionAtMs: Long = 0L
)
