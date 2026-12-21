package com.glitchik.app.assistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ActionRegistryTest {

    @Test
    fun parsesPlayCommand() {
        val actions = ActionRegistry.parse("включи музыку")
        assertTrue(actions.any { it is AssistantAction.Play })
    }

    @Test
    fun parsesPauseCommand() {
        val actions = ActionRegistry.parse("поставь на паузу")
        assertTrue(actions.any { it is AssistantAction.Pause })
    }

    @Test
    fun parsesNextAndPrevious() {
        assertTrue(ActionRegistry.parse("следующий трек").any { it is AssistantAction.NextTrack })
        assertTrue(ActionRegistry.parse("предыдущий трек").any { it is AssistantAction.PreviousTrack })
    }

    @Test
    fun parsesVolumePercent() {
        val actions = ActionRegistry.parse("громкость 40%")
        val volume = actions.filterIsInstance<AssistantAction.SetVolume>().firstOrNull()
        assertEquals(0.4f, volume!!.volume, 0.0001f)
    }

    @Test
    fun parsesTheme() {
        val actions = ActionRegistry.parse("сделай интерфейс фиолетовым")
        assertTrue(actions.any { it is AssistantAction.SetAccent })
    }

    @Test
    fun parsesSleepTimer() {
        val actions = ActionRegistry.parse("поставь таймер сна на 30 минут")
        val timer = actions.filterIsInstance<AssistantAction.SetSleepTimer>().firstOrNull()
        assertEquals(30, timer!!.minutes)
    }

    @Test
    fun parsesPlaylistCreation() {
        val actions = ActionRegistry.parse("создай плейлист Любимое")
        val create = actions.filterIsInstance<AssistantAction.CreatePlaylist>().firstOrNull()
        assertEquals("Любимое", create!!.name)
    }

    @Test
    fun unknownCommandIsReported() {
        val actions = ActionRegistry.parse("абракадабра")
        assertTrue(actions.any { it is AssistantAction.Unknown })
    }

    @Test
    fun destructiveActionsRequireConfirmation() {
        assertTrue(ActionRegistry.requiresConfirmation(AssistantAction.SetSleepTimer(30)))
        assertTrue(!ActionRegistry.requiresConfirmation(AssistantAction.Play))
    }

    @Test
    fun commandNamesAreStable() {
        assertEquals("play", ActionRegistry.commandName(AssistantAction.Play))
        assertEquals("set_repeat", ActionRegistry.commandName(AssistantAction.SetRepeat(RepeatMode.ALL)))
    }

    @Test
    fun localOnlyActionsNeedNoNetwork() {
        assertTrue(ActionRegistry.isLocalOnly(AssistantAction.NextTrack))
        assertTrue(!ActionRegistry.isLocalOnly(AssistantAction.SetTheme("liquid_glass")))
    }
}
