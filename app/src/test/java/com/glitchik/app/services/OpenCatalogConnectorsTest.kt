package com.glitchik.app.services

import org.junit.Assert.assertThrows
import org.junit.Test

class OpenCatalogConnectorsTest {
    @Test
    fun blankAudiusQueryIsRejectedBeforeNetworkAccess() {
        assertThrows(IllegalArgumentException::class.java) {
            OpenCatalogConnectors().searchAudius("   ")
        }
    }

    @Test
    fun blankRadioQueryIsRejectedBeforeNetworkAccess() {
        assertThrows(IllegalArgumentException::class.java) {
            OpenCatalogConnectors().searchRadioStations("")
        }
    }
}
