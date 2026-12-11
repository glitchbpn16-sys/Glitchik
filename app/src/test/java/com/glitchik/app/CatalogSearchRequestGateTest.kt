package com.glitchik.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogSearchRequestGateTest {
    @Test
    fun aNewSearchInvalidatesEveryPreviousRequest() {
        val gate = CatalogSearchRequestGate()

        val firstRequest = gate.begin()
        val secondRequest = gate.begin()

        assertFalse(gate.isCurrent(firstRequest))
        assertTrue(gate.isCurrent(secondRequest))
    }

    @Test
    fun currentRequestRemainsValidUntilAnotherSearchStarts() {
        val gate = CatalogSearchRequestGate()

        val request = gate.begin()

        assertTrue(gate.isCurrent(request))
        assertTrue(gate.isCurrent(request))
    }
}
