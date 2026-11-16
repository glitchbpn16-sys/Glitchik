package com.glitchik.app

import java.util.Locale

internal fun formatTime(milliseconds: Float): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0f) / 1_000f).toLong()
    return String.format(Locale.getDefault(), "%d:%02d", totalSeconds / 60, totalSeconds % 60)
}

internal fun trackWord(count: Int): String = when {
    count % 10 == 1 && count % 100 != 11 -> "трек"
    count % 10 in 2..4 && count % 100 !in 12..14 -> "трека"
    else -> "треков"
}
