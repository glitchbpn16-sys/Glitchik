package com.glitchik.app.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiOperatorPlanParserTest {
    private val snapshot = AiOperatorSnapshot(
        isPlaying = true,
        currentTitle = "Тест",
        currentArtist = "Исполнитель",
        positionMs = 30_000L,
        durationMs = 120_000L,
        shuffle = false,
        repeatMode = "OFF",
        currentQueueIndex = 0,
        queue = listOf(AiOperatorTrack("Тест", "Исполнитель")),
        library = listOf(
            AiOperatorTrack("Тест", "Исполнитель"),
            AiOperatorTrack("Второй", "Исполнитель")
        )
    )

    @Test
    fun parsesOnlyAllowlistedCommands() {
        val plan = AiOperatorPlanParser.parse(
            """
                {
                  "reply": "Включаю следующий трек.",
                  "actions": [
                    {"type": "next"},
                    {"type": "run_shell", "command": "rm -rf /"},
                    {"type": "pause"}
                  ]
                }
            """.trimIndent(),
            snapshot
        )

        assertEquals("Включаю следующий трек.", plan.reply)
        assertEquals(listOf("next", "pause"), plan.commands.map { it.type })
    }

    @Test
    fun rejectsOutOfRangeIndexesAndSeekValues() {
        val plan = AiOperatorPlanParser.parse(
            """
                {
                  "reply": "Готово",
                  "actions": [
                    {"type": "play_library", "index": 99},
                    {"type": "seek_percent", "percent": 130},
                    {"type": "play_library", "index": 1}
                  ]
                }
            """.trimIndent(),
            snapshot
        )

        assertEquals(1, plan.commands.size)
        assertEquals("play_library", plan.commands.single().type)
        assertEquals(1, plan.commands.single().index)
    }

    @Test
    fun acceptsNoMoreThanThreeActions() {
        val plan = AiOperatorPlanParser.parse(
            """
                {
                  "reply": "Выполняю.",
                  "actions": [
                    {"type": "play"},
                    {"type": "pause"},
                    {"type": "next"},
                    {"type": "previous"}
                  ]
                }
            """.trimIndent(),
            snapshot
        )

        assertEquals(3, plan.commands.size)
        assertTrue(plan.commands.none { it.type == "previous" })
    }
}
