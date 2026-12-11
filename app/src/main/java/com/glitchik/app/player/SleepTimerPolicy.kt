package com.glitchik.app.player

/**
 * Pure policy for the service-owned sleep timer.
 * The service stores an absolute wall-clock deadline so it can restore a timer
 * if Android recreates the playback service while the process remains alive.
 */
object SleepTimerPolicy {
    const val MIN_MINUTES = 1
    const val MAX_MINUTES = 240
    const val MINUTE_MS = 60_000L

    fun durationMillis(minutes: Int): Long {
        require(minutes in MIN_MINUTES..MAX_MINUTES) {
            "Таймер сна должен быть от 1 до 240 минут."
        }
        return minutes.toLong() * MINUTE_MS
    }

    fun remainingMillis(deadlineAtMillis: Long, nowMillis: Long): Long {
        if (deadlineAtMillis <= nowMillis) return 0L
        return deadlineAtMillis - nowMillis
    }
}
