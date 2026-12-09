package com.glitchik.app.mascot.state

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MascotStateMachineTest {
    private class FakeClock(var now: Long = 0L) {
        fun read(): Long = now
    }

    private fun machine(clock: FakeClock): MascotStateMachine =
        MascotStateMachine(
            idleTimeoutMs = 25_000L,
            clockMs = clock::read,
            autoSleep = false
        )

    @Test
    fun cachedTrackStartsHappyEvenAtLowBitrate() {
        val clock = FakeClock()
        val machine = machine(clock)

        machine.dispatch(MascotEvent.TrackStarted("track-1", bitrate = 96_000, isCached = true, genre = "ambient"))

        assertEquals(MascotState.HAPPY, machine.state.value.visualState)
        assertTrue(machine.state.value.isCached)
        machine.close()
    }

    @Test
    fun highQualityTrackStartsHappyAndUnknownQualityStaysIdle() {
        val clock = FakeClock()
        val machine = machine(clock)

        machine.dispatch(MascotEvent.TrackStarted("track-1", bitrate = 256_000, isCached = false, genre = null))
        assertEquals(MascotState.HAPPY, machine.state.value.visualState)

        machine.dispatch(MascotEvent.TrackStarted("track-2", bitrate = null, isCached = false, genre = null))
        assertEquals(MascotState.IDLE, machine.state.value.visualState)
        machine.close()
    }

    @Test
    fun threeRapidSkipsMakeMascotGrumpyAndSuppressNextTrackCelebration() {
        val clock = FakeClock()
        val machine = machine(clock)

        repeat(3) {
            machine.dispatch(MascotEvent.TrackSkipped(deltaMs = 1_200L, streakCount = it + 1))
            clock.now += 1_000L
        }
        machine.dispatch(MascotEvent.TrackStarted("next", bitrate = 320_000, isCached = true, genre = null))

        assertEquals(MascotState.GRUMPY, machine.state.value.visualState)
        assertTrue(machine.state.value.skipStreak >= 3)
        machine.close()
    }

    @Test
    fun muteKeepsVisualMoodButExposesMutedStateAndSuppressesSound() {
        val clock = FakeClock()
        val machine = machine(clock)
        machine.dispatch(MascotEvent.TrackStarted("track-1", 320_000, true, null))
        machine.setMuted(true)

        assertEquals(MascotState.MUTED, machine.state.value.state)
        assertEquals(MascotState.HAPPY, machine.state.value.visualState)
        assertTrue(machine.state.value.isMuted)
        machine.dispatch(MascotEvent.UserPoke(0.5f, 0.5f, MascotDisplayMode.COMPACT))
        assertFalse(machine.state.value.soundEnabled)
        machine.close()
    }

    @Test
    fun offlineCachedTrackIsHappyAndOfflineUncachedTrackIsGrumpy() {
        val clock = FakeClock()
        val machine = machine(clock)

        machine.dispatch(MascotEvent.NetworkChanged(isOnline = false, hasCachedTrack = true))
        assertEquals(MascotState.HAPPY, machine.state.value.visualState)

        machine.dispatch(MascotEvent.NetworkChanged(isOnline = false, hasCachedTrack = false))
        assertEquals(MascotState.OFFLINE_GRUMP, machine.state.value.visualState)
        machine.close()
    }

    @Test
    fun pauseMakesMascotSleepyAndIdleTimeoutCanAlsoMakeItSleepy() {
        val clock = FakeClock()
        val machine = machine(clock)

        machine.dispatch(MascotEvent.PlaybackChanged(isPlaying = true, reason = "tap"))
        clock.now = 25_001L
        machine.refreshIdleState()
        assertEquals(MascotState.SLEEPY, machine.state.value.visualState)

        machine.dispatch(MascotEvent.PlaybackChanged(isPlaying = false, reason = "user"))
        assertEquals(MascotState.SLEEPY, machine.state.value.visualState)
        machine.close()
    }

    @Test
    fun styleApplicationEntersAbsorbingAndRetainsNewAccessoryAndAccent() {
        val clock = FakeClock()
        val machine = machine(clock)

        machine.dispatch(MascotEvent.StyleApplied("LIQUID_GLASS", 0xFFFF88AA.toInt(), "liquid_glass"))

        assertEquals(MascotState.ABSORBING, machine.state.value.visualState)
        assertEquals("LIQUID_GLASS", machine.state.value.themeName)
        assertEquals(0xFFFF88AA.toInt(), machine.state.value.accentColorArgb)
        assertTrue(machine.state.value.accessory != MascotAccessory.NONE)
        machine.close()
    }

    
    @Test
    fun upwardVolumeSpikeMakesBloobbyGrumpyButLoweringVolumeDoesNot() {
        val clock = FakeClock()
        val machine = machine(clock)

        machine.dispatch(MascotEvent.VolumeChanged(0.6f))
        assertEquals(MascotState.IDLE, machine.state.value.visualState)

        machine.dispatch(MascotEvent.VolumeChanged(1.0f))
        assertEquals(MascotState.GRUMPY, machine.state.value.visualState)
        machine.close()
    }

    @Test
    fun skipStreakExpiresAfterTheBehaviorChanges() {
        val clock = FakeClock()
        val machine = machine(clock)

        repeat(3) {
            machine.dispatch(MascotEvent.TrackSkipped(deltaMs = 500L, streakCount = it + 1))
            clock.now += 1_000L
        }
        assertEquals(MascotState.GRUMPY, machine.state.value.visualState)

        clock.now += MascotStateMachine.DEFAULT_SKIP_WINDOW_MS + 1L
        machine.dispatch(MascotEvent.TrackStarted("new-pattern", 256_000, false, null))

        assertEquals(MascotState.HAPPY, machine.state.value.visualState)
        assertEquals(0, machine.state.value.skipStreak)
        machine.close()
    }

    @Test
    fun newGenreIsAbsorbedButFirstTrackStillGetsQualityReaction() {
        val clock = FakeClock()
        val machine = machine(clock)

        machine.dispatch(MascotEvent.TrackStarted("one", 256_000, false, "ambient"))
        assertEquals(MascotState.HAPPY, machine.state.value.visualState)

        machine.dispatch(MascotEvent.TrackStarted("two", 256_000, false, "jazz"))
        assertEquals(MascotState.ABSORBING, machine.state.value.visualState)
        assertEquals("jazz", machine.state.value.genre)
        machine.close()
    }

    @Test
    fun playbackErrorsTakePriorityOverSleepAndMuteNeverReenablesSound() {
        val clock = FakeClock()
        val machine = machine(clock)
        machine.setMuted(true)
        machine.dispatch(MascotEvent.PlaybackError("decoder"))

        assertEquals(MascotState.MUTED, machine.state.value.state)
        assertEquals(MascotState.GRUMPY, machine.state.value.visualState)
        assertFalse(machine.state.value.soundEnabled)
        machine.close()
    }
}
