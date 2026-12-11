package com.glitchik.app.mascot.state

import com.glitchik.app.mascot.voice.VoiceCue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.Closeable
import kotlin.math.abs

/**
 * One lifecycle-owned state machine shared by compact and fullscreen renderers.
 * State transitions are synchronized; renderers only observe immutable snapshots.
 */
class MascotStateMachine(
    private val idleTimeoutMs: Long = DEFAULT_IDLE_TIMEOUT_MS,
    private val skipWindowMs: Long = DEFAULT_SKIP_WINDOW_MS,
    private val clockMs: () -> Long = System::currentTimeMillis,
    private val autoSleep: Boolean = true,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
) : Closeable {
    private val lock = Any()
    private val mutableState = MutableStateFlow(MascotSnapshot())
    private val mutableVoiceCues = MutableSharedFlow<VoiceCue>(extraBufferCapacity = 16)
    private var mood = MascotState.IDLE
    private var muted = false
    private var playing = true
    private var online = true
    private var cached = false
    private var lastActivityAt = clockMs()
    private var lastVolume = 1f
    private var skipStreak = 0
    private var grumpyLock = false
    private var accessory = MascotAccessory.NONE
    private var pose = MascotPose.RESTING
    private var trackId: String? = null
    private var genre: String? = null
    private var themeName = "Material 3 Expressive"
    private var presetId: String? = null
    private var accentColor = 0xFFFF8FB7.toInt()
    private var lastError: String? = null
    private var errorLock = false
    private var lastVoiceCueAtMs = Long.MIN_VALUE
    private var currentBitrate: Int? = null
    private var lastReactionAt = 0L
    private val skipTimes = ArrayDeque<Long>()
    private var idleJob: Job? = null
    private var reactionJob: Job? = null
    @Volatile private var closed = false

    val state: StateFlow<MascotSnapshot> = mutableState.asStateFlow()
    val voiceCues: SharedFlow<VoiceCue> = mutableVoiceCues.asSharedFlow()

    init {
        require(idleTimeoutMs in 20_000L..30_000L) { "Idle timeout must be between 20 and 30 seconds" }
        require(skipWindowMs in 2_000L..20_000L) { "Skip window must be between 2 and 20 seconds" }
        publishSnapshot()
        scheduleIdleTimeout()
    }

    fun dispatch(event: MascotEvent) {
        if (closed) return
        val now = clockMs()
        var cue: VoiceCue? = null
        synchronized(lock) {
            if (closed) return
            if (skipTimes.isNotEmpty() && now - skipTimes.last() > skipWindowMs) {
                skipTimes.clear()
                skipStreak = 0
                grumpyLock = false
            }
            when (event) {
                is MascotEvent.TrackStarted -> {
                    trackId = event.trackId
                    val previousGenre = genre
                    genre = event.genre?.take(48)
                    cached = event.isCached
                    currentBitrate = event.bitrate
                    lastError = null
                    errorLock = false
                    if (!previousGenre.isNullOrBlank() && !event.genre.isNullOrBlank() && event.genre != previousGenre) {
                        accessory = accessoryFor(event.genre, presetId)
                        mood = MascotState.ABSORBING
                        pose = MascotPose.SUCTION
                        cue = VoiceCue.ABSORB
                    } else if (grumpyLock && skipStreak >= 3) {
                        mood = MascotState.GRUMPY
                    } else {
                        grumpyLock = false
                        skipStreak = 0
                        mood = if (event.isCached || (event.bitrate ?: 0) >= GOOD_BITRATE_BPS) {
                            MascotState.HAPPY
                        } else {
                            MascotState.IDLE
                        }
                    }
                    if (mood != MascotState.ABSORBING) {
                        pose = if (mood == MascotState.HAPPY) MascotPose.BOUNCING else MascotPose.RESTING
                        cue = if (mood == MascotState.HAPPY) VoiceCue.HAPPY else VoiceCue.HELLO
                    } else {
                        scheduleReactionReturn()
                    }
                    touch(now)
                }
                is MascotEvent.TrackSkipped -> {
                    while (skipTimes.isNotEmpty() && now - skipTimes.first() > skipWindowMs) {
                        skipTimes.removeFirst()
                    }
                    skipTimes.addLast(now)
                    skipStreak = maxOf(event.streakCount, skipTimes.size)
                    if (skipStreak >= 3) {
                        grumpyLock = true
                        mood = MascotState.GRUMPY
                        pose = MascotPose.PUFFED
                        cue = VoiceCue.GRUMPY
                    } else {
                        mood = if (!online && !cached) MascotState.OFFLINE_GRUMP else MascotState.IDLE
                        pose = MascotPose.RESTING
                    }
                    touch(now)
                }
                is MascotEvent.PlaybackChanged -> {
                    playing = event.isPlaying
                    touch(now)
                    mood = priorityMood()
                    pose = poseFor(mood)
                    cue = when {
                        !playing && mood == MascotState.SLEEPY -> VoiceCue.SIGH
                        playing -> VoiceCue.WAKE
                        else -> null
                    }
                }
                is MascotEvent.VolumeChanged -> {
                    val level = event.level.coerceIn(0f, 1f)
                    val jump = level - lastVolume
                    lastVolume = level
                    if ((level >= 0.95f && jump > 0f) || jump >= 0.30f) {
                        mood = MascotState.GRUMPY
                        pose = MascotPose.PUFFED
                        cue = VoiceCue.GRUMPY
                    }
                    touch(now)
                }
                is MascotEvent.StyleApplied -> {
                    themeName = event.themeName.take(48)
                    accentColor = event.accentColorArgb
                    presetId = event.presetId?.take(64)
                    accessory = accessoryFor(event.themeName, event.presetId)
                    mood = MascotState.ABSORBING
                    pose = MascotPose.SUCTION
                    cue = VoiceCue.ABSORB
                    touch(now)
                    scheduleReactionReturn()
                }
                is MascotEvent.NetworkChanged -> {
                    val networkChanged = online != event.isOnline || cached != event.hasCachedTrack
                    online = event.isOnline
                    cached = event.hasCachedTrack
                    touch(now)
                    mood = when {
                        errorLock -> MascotState.GRUMPY
                        !online && !cached -> MascotState.OFFLINE_GRUMP
                        !online && cached -> MascotState.HAPPY
                        grumpyLock -> MascotState.GRUMPY
                        !playing -> MascotState.SLEEPY
                        else -> MascotState.IDLE
                    }
                    pose = poseFor(mood)
                    cue = if (!networkChanged) null
                        else if (!online && !cached) VoiceCue.OFFLINE
                        else if (!online) VoiceCue.HAPPY
                        else null
                }
                is MascotEvent.PlaybackError -> {
                    lastError = event.errorCode.take(80)
                    errorLock = true
                    mood = MascotState.GRUMPY
                    pose = MascotPose.PUFFED
                    cue = VoiceCue.GRUMPY
                    touch(now)
                }
                is MascotEvent.UserPoke -> {
                    touch(now)
                    val dodge = event.x < 0.42f || event.x > 0.78f
                    pose = if (dodge) MascotPose.DODGING else MascotPose.PUFFED
                    mood = when {
                        errorLock || grumpyLock -> MascotState.GRUMPY
                        !online && !cached -> MascotState.OFFLINE_GRUMP
                        else -> MascotState.HAPPY
                    }
                    cue = if (dodge) VoiceCue.POKE_DODGE else VoiceCue.POKE_PUFF
                }
                MascotEvent.TrackLiked, MascotEvent.CacheCompleted -> {
                    touch(now)
                    if (!errorLock && !grumpyLock && !( !online && !cached)) {
                        mood = MascotState.HAPPY
                        pose = MascotPose.BOUNCING
                        cue = if (event == MascotEvent.CacheCompleted) VoiceCue.CACHE_SUCCESS else VoiceCue.HAPPY
                    }
                }
                MascotEvent.ListeningPatternChanged -> {
                    skipTimes.clear()
                    skipStreak = 0
                    grumpyLock = false
                    touch(now)
                    mood = priorityMood()
                    pose = poseFor(mood)
                }
                MascotEvent.UserActivity -> {
                    touch(now)
                    if (playing && mood == MascotState.SLEEPY) {
                        mood = priorityMood()
                        pose = poseFor(mood)
                    }
                }
            }
            if (cue != null && muted) cue = null
            if (cue != null && lastVoiceCueAtMs != Long.MIN_VALUE &&
                now - lastVoiceCueAtMs < MIN_VOICE_INTERVAL_MS
            ) cue = null
            if (cue != null) lastVoiceCueAtMs = now
            lastReactionAt = now
            publishSnapshotLocked()
        }
        cue?.let { mutableVoiceCues.tryEmit(it) }
        scheduleIdleTimeout()
    }

    fun setMuted(value: Boolean) {
        if (closed) return
        synchronized(lock) {
            muted = value
            publishSnapshotLocked()
        }
    }

    /** Deterministic entry point for tests and lifecycle restoration. */
    fun refreshIdleState() {
        if (closed) return
        synchronized(lock) {
            if (playing && clockMs() - lastActivityAt >= idleTimeoutMs &&
                mood in setOf(MascotState.IDLE, MascotState.HAPPY)
            ) {
                mood = MascotState.SLEEPY
                pose = MascotPose.DROWSY
                publishSnapshotLocked()
            }
        }
    }

    private fun touch(now: Long) {
        lastActivityAt = now
        if (skipTimes.isNotEmpty() && now - skipTimes.last() > skipWindowMs) {
            skipTimes.clear()
            skipStreak = 0
            grumpyLock = false
        }
    }

    private fun priorityMood(): MascotState = when {
        errorLock -> MascotState.GRUMPY
        !online && !cached -> MascotState.OFFLINE_GRUMP
        grumpyLock -> MascotState.GRUMPY
        !playing -> MascotState.SLEEPY
        cached || (currentBitrate ?: 0) >= GOOD_BITRATE_BPS -> MascotState.HAPPY
        else -> MascotState.IDLE
    }

    private fun poseFor(state: MascotState): MascotPose = when (state) {
        MascotState.HAPPY -> MascotPose.BOUNCING
        MascotState.GRUMPY -> MascotPose.PUFFED
        MascotState.SLEEPY -> MascotPose.DROWSY
        MascotState.ABSORBING -> MascotPose.SUCTION
        MascotState.OFFLINE_GRUMP -> MascotPose.OFFLINE
        MascotState.IDLE, MascotState.MUTED -> MascotPose.RESTING
    }

    private fun accessoryFor(theme: String, preset: String?): MascotAccessory {
        val value = "${theme.lowercase()} ${preset.orEmpty().lowercase()}"
        return when {
            "glass" in value -> MascotAccessory.GLASS_AURA
            "material" in value || "expressive" in value -> MascotAccessory.STAR_CLIP
            "pixel" in value || "retro" in value || "winamp" in value -> MascotAccessory.PIXEL_PIN
            "nature" in value || "leaf" in value -> MascotAccessory.LEAF
            "bubble" in value || "aqua" in value -> MascotAccessory.BUBBLE
            "audio" in value || "music" in value -> MascotAccessory.HEADPHONES
            else -> MascotAccessory.MUSIC_NOTE
        }
    }

    private fun publishSnapshot() = synchronized(lock) { publishSnapshotLocked() }

    private fun publishSnapshotLocked() {
        mutableState.value = MascotSnapshot(
            state = if (muted) MascotState.MUTED else mood,
            visualState = mood,
            pose = pose,
            accessory = accessory,
            isMuted = muted,
            soundEnabled = !muted,
            isPlaying = playing,
            isOnline = online,
            isCached = cached,
            trackId = trackId,
            genre = genre,
            themeName = themeName,
            presetId = presetId,
            accentColorArgb = accentColor,
            skipStreak = skipStreak,
            lastErrorCode = lastError,
            lastReactionAtMs = lastReactionAt
        )
    }

    private fun scheduleIdleTimeout() {
        if (!autoSleep || closed) return
        synchronized(lock) {
            idleJob?.cancel()
            if (!playing) return
            idleJob = scope.launch {
                delay(idleTimeoutMs)
                refreshIdleState()
            }
        }
    }

    private fun scheduleReactionReturn() {
        if (!autoSleep || closed) return
        synchronized(lock) {
            reactionJob?.cancel()
            reactionJob = scope.launch {
                delay(ABSORB_DURATION_MS)
                synchronized(lock) {
                    if (closed || mood != MascotState.ABSORBING) return@synchronized
                    mood = priorityMood()
                    pose = poseFor(mood)
                    publishSnapshotLocked()
                }
            }
        }
    }

    override fun close() {
        if (closed) return
        closed = true
        synchronized(lock) {
            idleJob?.cancel()
            reactionJob?.cancel()
            idleJob = null
            reactionJob = null
        }
        scope.cancel()
    }

    companion object {
        const val GOOD_BITRATE_BPS = 192_000
        const val DEFAULT_IDLE_TIMEOUT_MS = 25_000L
        const val DEFAULT_SKIP_WINDOW_MS = 8_000L
        const val ABSORB_DURATION_MS = 1_800L
        const val MIN_VOICE_INTERVAL_MS = 260L
    }
}
