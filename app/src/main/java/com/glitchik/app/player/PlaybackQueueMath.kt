package com.glitchik.app.player

/**
 * Pure index math for persisting a queue from which some items are excluded
 * (for example short-lived SoundCloud stream URLs).
 *
 * The persisted queue contains only items where the matching flag is true,
 * in the original order. The persisted "current index" must therefore be
 * translated into that shorter list; storing the raw player index pointed
 * at a different track whenever an excluded item sat before the current one.
 */
object PlaybackQueueMath {

    /**
     * @param currentIndex index of the currently playing item in the full queue
     * @param persistedFlags one flag per queue item, true when the item is written to the persisted queue
     * @return index of the track to restore in the persisted queue; if the current
     *         item itself is not persisted, the next persisted item (or the last one)
     */
    fun persistedCurrentIndex(currentIndex: Int, persistedFlags: List<Boolean>): Int {
        val totalPersisted = persistedFlags.count { it }
        if (totalPersisted == 0 || persistedFlags.isEmpty()) return 0

        val clampedCurrent = currentIndex.coerceIn(0, persistedFlags.lastIndex)
        var persistedBeforeCurrent = 0
        for (index in 0 until clampedCurrent) {
            if (persistedFlags[index]) persistedBeforeCurrent++
        }
        return if (persistedFlags[clampedCurrent]) {
            persistedBeforeCurrent
        } else {
            // Current item is ephemeral and will not be restored: land on the
            // next persisted track, or on the last persisted one if there is none.
            minOf(persistedBeforeCurrent, totalPersisted - 1)
        }
    }

    /** Position is only meaningful when the current item itself is persisted. */
    fun persistedPositionMs(positionMs: Long, currentPersisted: Boolean): Long {
        val safePosition = positionMs.coerceAtLeast(0L)
        return if (currentPersisted) safePosition else 0L
    }
}
