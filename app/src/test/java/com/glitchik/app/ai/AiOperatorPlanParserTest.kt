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
        repeatMode = "OFF"
    )

    @Test
    fun acceptsPlaybackCommandsOnly() {
        val plan = AiOperatorPlanParser.parse(
            """
                {
                  "reply": "Ставлю на паузу.",
                  "actions": [
                    {"type": "pause"},
                    {"type": "search", "query": "не разрешено"},
                    {"type": "run_shell", "command": "not allowed"}
                  ]
                }
            """.trimIndent(),
            snapshot
        )

        assertEquals("Ставлю на паузу.", plan.reply)
        assertEquals(listOf("pause"), plan.commands.map { it.type })
    }

    @Test
    fun validatesAbsoluteAndRelativeSeeking() {
        val plan = AiOperatorPlanParser.parse(
            """
                {
                  "reply": "Перематываю.",
                  "actions": [
                    {"type": "seek_ms", "position_ms": 95000}
                  ]
                }
            """.trimIndent(),
            snapshot
        )
        assertEquals(1, plan.commands.size)
        assertEquals(95_000L, plan.commands.single().positionMs)

        val relative = AiOperatorPlanParser.parse(
            """{"reply":"На 10 секунд назад.","actions":[{"type":"seek_relative_ms","delta_ms":-10000}]}""",
            snapshot
        )
        assertEquals(-10_000L, relative.commands.single().deltaMs)
    }

    @Test
    fun rejectsOutOfRangeSeekAndUnsupportedActions() {
        val plan = AiOperatorPlanParser.parse(
            """
                {
                  "reply": "Не могу выполнить эту команду.",
                  "actions": [
                    {"type": "seek_percent", "percent": 130},
                    {"type": "play_library", "index": 0},
                    {"type": "seek_ms", "position_ms": 95000}
                  ]
                }
            """.trimIndent(),
            snapshot
        )

        assertEquals(1, plan.commands.size)
        assertEquals("seek_ms", plan.commands.single().type)
    }

    @Test
    fun acceptsOnlyOneActionPerInstruction() {
        val plan = AiOperatorPlanParser.parse(
            """
                {
                  "reply": "Выполняю.",
                  "actions": [
                    {"type": "next"},
                    {"type": "pause"}
                  ]
                }
            """.trimIndent(),
            snapshot
        )

        assertEquals(1, plan.commands.size)
        assertTrue(plan.commands.none { it.type == "pause" })
    }
}
