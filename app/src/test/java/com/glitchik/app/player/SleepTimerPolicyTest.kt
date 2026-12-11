package com.glitchik.app.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SleepTimerPolicyTest {
    @Test
    fun convertsMinutesToMilliseconds() {
        assertEquals(15L * 60_000L, SleepTimerPolicy.durationMillis(15))
        assertEquals(240L * 60_000L, SleepTimerPolicy.durationMillis(240))
    }

    @Test
    fun rejectsOutOfRangeTimerDurations() {
        assertThrows(IllegalArgumentException::class.java) {
            SleepTimerPolicy.durationMillis(0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            SleepTimerPolicy.durationMillis(241)
        }
    }

    @Test
    fun reportsTimeUntilDeadlineAndZeroAfterExpiry() {
        assertEquals(30_000L, SleepTimerPolicy.remainingMillis(90_000L, 60_000L))
        assertEquals(0L, SleepTimerPolicy.remainingMillis(60_000L, 60_000L))
        assertEquals(0L, SleepTimerPolicy.remainingMillis(10L, 20L))
    }
}
