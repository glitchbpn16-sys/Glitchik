package com.glitch.jellybridge

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class TrimProposal(
    val startMs: Long,
    val endMs: Long,
    val note: String
)

object EditorSession {
    var sourceName by mutableStateOf("Видео не выбрано")
    var durationMs by mutableStateOf(0L)
    var sourceReady by mutableStateOf(false)
    var proposal by mutableStateOf<TrimProposal?>(null)
}
