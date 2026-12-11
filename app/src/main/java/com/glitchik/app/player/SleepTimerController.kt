package com.glitchik.app.player

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.Player
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A service-process sleep timer. It keeps running while the Activity is in the
 * background and pauses the MediaSession player when the selected interval ends.
 * The timer is intentionally session-scoped and is cleared if Android kills the process.
 */
object SleepTimerController {
    private val handler = Handler(Looper.getMainLooper())
    private val mutableRemainingSeconds = MutableStateFlow(0L)
    private val mutableSelectedMinutes = MutableStateFlow(0)

    val remainingSeconds: StateFlow<Long> = mutableRemainingSeconds.asStateFlow()
    val selectedMinutes: StateFlow<Int> = mutableSelectedMinutes.asStateFlow()

    private var targetPlayer: Player? = null
    private var deadlineElapsedRealtimeMs = 0L

    private val ticker = object : Runnable {
        override fun run() {
            val target = targetPlayer ?: return
            val remainingMs = (deadlineElapsedRealtimeMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            mutableRemainingSeconds.value = (remainingMs + 999L) / 1_000L

            if (remainingMs == 0L) {
                runCatching {
                    if (target.isCommandAvailable(Player.COMMAND_PLAY_PAUSE)) target.pause()
                }
                clearTimer()
            } else {
                handler.postDelayed(this, minOf(1_000L, remainingMs))
            }
        }
    }

    fun start(player: Player, minutes: Int) {
        val durationMs = PlayerToolsPolicy.sleepTimerDurationMs(minutes)
        cancel()
        targetPlayer = player
        deadlineElapsedRealtimeMs = SystemClock.elapsedRealtime() + durationMs
        mutableSelectedMinutes.value = minutes
        mutableRemainingSeconds.value = (durationMs + 999L) / 1_000L
        handler.post(ticker)
    }

    fun cancel() {
        handler.removeCallbacks(ticker)
        clearTimer()
    }

    private fun clearTimer() {
        targetPlayer = null
        deadlineElapsedRealtimeMs = 0L
        mutableRemainingSeconds.value = 0L
        mutableSelectedMinutes.value = 0
    }
}
