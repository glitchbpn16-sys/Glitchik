package com.glitchik.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MascotEngineTest {

    @Test
    fun threeDaysRainScarTracksShowScarWithoutGlow() {
        val nonstop = resolveMascotBehavior(
            title = "Nonstop Obsession",
            artist = "Три дня дождя",
            isPlaying = true,
            localHour = 14
        )
        val lookUp = resolveMascotBehavior(
            title = "Не смотри наверх",
            artist = "Три дня дождя",
            isPlaying = true,
            localHour = 14
        )

        assertTrue(nonstop.scarVisible)
        assertFalse(nonstop.scarGlowing)
        assertEquals(MascotPose.POUT, nonstop.pose)
        assertTrue(lookUp.scarVisible)
        assertFalse(lookUp.scarGlowing)
    }

    @Test
    fun guitarAndCryptoniteTracksGlowScarOnlyForThreeDaysRain() {
        listOf("Гитары", "Криптонайт").forEach { title ->
            val behavior = resolveMascotBehavior(
                title = title,
                artist = "Три дня дождя",
                isPlaying = true,
                localHour = 21
            )
            assertTrue("$title should show a scar", behavior.scarVisible)
            assertTrue("$title should glow", behavior.scarGlowing)
            assertEquals(MascotPose.ROCK, behavior.pose)
        }

        val unrelated = resolveMascotBehavior(
            title = "Гитары",
            artist = "Другой исполнитель",
            isPlaying = true,
            localHour = 21
        )
        assertFalse(unrelated.scarVisible)
        assertFalse(unrelated.scarGlowing)
    }

    @Test
    fun peopleByDaiteTankTriggersDance() {
        val behavior = resolveMascotBehavior(
            title = "Люди",
            artist = "Дайте Танк (!) ",
            isPlaying = true,
            localHour = 12
        )
        assertEquals(MascotPose.DANCE, behavior.pose)
        assertEquals(MascotMood.EXCITED, behavior.mood)
    }

    @Test
    fun unrelatedPeopleTrackDoesNotTriggerSpecialDance() {
        val behavior = resolveMascotBehavior(
            title = "Люди",
            artist = "Другой исполнитель",
            isPlaying = true,
            localHour = 12
        )
        assertFalse(behavior.pose == MascotPose.DANCE)
    }

    @Test
    fun localTimeMapsToFiveScenes() {
        assertEquals(MascotScene.SUNRISE, resolveMascotBehavior("", "", false, 6).scene)
        assertEquals(MascotScene.DAY, resolveMascotBehavior("", "", false, 12).scene)
        assertEquals(MascotScene.SUNSET, resolveMascotBehavior("", "", false, 18).scene)
        assertEquals(MascotScene.TWILIGHT, resolveMascotBehavior("", "", false, 20).scene)
        assertEquals(MascotScene.NIGHT, resolveMascotBehavior("", "", false, 23).scene)
    }

    @Test
    fun pausedNightMascotSleeps() {
        val behavior = resolveMascotBehavior(
            title = "Любой трек",
            artist = "Любой исполнитель",
            isPlaying = false,
            localHour = 2
        )
        assertEquals(MascotPose.SLEEP, behavior.pose)
        assertEquals(MascotMood.SLEEPY, behavior.mood)
    }

    @Test
    fun highEnergyAudioFeaturesCreateExcitedMood() {
        val mood = moodFromAudioFeatures(
            AudioMoodFeatures(
                rmsEnergy = 0.42f,
                spectralCentroidHz = 3_100f
            )
        )
        assertEquals(MascotMood.EXCITED, mood)
    }

    @Test
    fun quietLowBrightnessAudioCreatesSleepyMood() {
        val mood = moodFromAudioFeatures(
            AudioMoodFeatures(
                rmsEnergy = 0.04f,
                spectralCentroidHz = 900f
            )
        )
        assertEquals(MascotMood.SLEEPY, mood)
    }
}
