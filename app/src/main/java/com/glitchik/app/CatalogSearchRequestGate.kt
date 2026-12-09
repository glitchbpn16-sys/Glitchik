package com.glitchik.app

/**
 * Tracks the newest catalogue search so a delayed response cannot replace
 * the results of a more recent user query.
 *
 * Access is confined to the main coroutine context by the search screen.
 */
internal class CatalogSearchRequestGate {
    private var generation: Long = 0L

    fun begin(): Long {
        generation += 1L
        return generation
    }

    fun isCurrent(requestId: Long): Boolean = requestId == generation
}
