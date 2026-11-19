package com.glitch.jellybridge

/**
 * Validates a trim range before it can be exported or proposed through MCP.
 * All values are milliseconds in the source clip's timeline.
 */
object TrimRangeValidator {
    fun isValid(durationMs: Long, startMs: Long, endMs: Long): Boolean {
        return durationMs > 0L &&
            startMs >= 0L &&
            endMs > startMs &&
            endMs <= durationMs
    }
}
