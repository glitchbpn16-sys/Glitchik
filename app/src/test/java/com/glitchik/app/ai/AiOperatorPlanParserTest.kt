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
    fun promptDoesNotExposeLocalPlaybackIdentityToken() {
        val privateSnapshot = snapshot.copy(playbackToken = "content://private/local-track/123")

        assertTrue(!privateSnapshot.toPromptJson().has("playbackToken"))
        assertTrue(!privateSnapshot.toPromptJson().has("playback_token"))
    }

    @Test
    fun acceptsOnePlaybackCommand() {
        val plan = AiOperatorPlanParser.parse(
            """
                {
                  "reply": "Ставлю на паузу.",
                  "actions": [
                    {"type": "pause"}
                  ]
                }
            """.trimIndent(),
            snapshot
        )

        assertEquals("Ставлю на паузу.", plan.reply)
        assertEquals(listOf("pause"), plan.commands.map { it.type })
        assertTrue(!plan.rejectedAction)
    }

    @Test
    fun rejectsUnsupportedSingleAction() {
        val plan = AiOperatorPlanParser.parse(
            """{"reply":"Недоступно.","actions":[{"type":"search","query":"не разрешено"}]}""",
            snapshot
        )

        assertTrue(plan.commands.isEmpty())
        assertTrue(plan.rejectedAction)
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
    fun rejectsOutOfRangeSeek() {
        val plan = AiOperatorPlanParser.parse(
            """{"reply":"Недопустимая позиция.","actions":[{"type":"seek_percent","percent":130}]}""",
            snapshot
        )

        assertTrue(plan.commands.isEmpty())
        assertTrue(plan.rejectedAction)
    }

    @Test
    fun rejectsInvalidShuffleAndRepeatParameters() {
        val shuffle = AiOperatorPlanParser.parse(
            """{"reply":"Не задано состояние.","actions":[{"type":"shuffle"}]}""",
            snapshot
        )
        val repeat = AiOperatorPlanParser.parse(
            """{"reply":"Неверный режим.","actions":[{"type":"repeat","mode":"FOREVER"}]}""",
            snapshot
        )

        assertTrue(shuffle.commands.isEmpty())
        assertTrue(shuffle.rejectedAction)
        assertTrue(repeat.commands.isEmpty())
        assertTrue(repeat.rejectedAction)
    }

    @Test
    fun rejectsMultipleActionsInsteadOfPartiallyExecutingThem() {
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

        assertTrue(plan.commands.isEmpty())
        assertTrue(plan.rejectedAction)
    }
}
