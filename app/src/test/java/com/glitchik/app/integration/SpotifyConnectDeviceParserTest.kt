package com.glitchik.app.integration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotifyConnectDeviceParserTest {
    @Test
    fun parsesDeviceFields() {
        val devices = parseSpotifyConnectDevices(
            """{"devices":[{"id":"device-1","name":"Pixel","type":"Smartphone","is_active":true,"is_restricted":false,"volume_percent":65}]}"""
        )
        assertEquals(1, devices.size)
        assertEquals("device-1", devices.single().id)
        assertTrue(devices.single().isActive)
        assertFalse(devices.single().isRestricted)
        assertEquals(65, devices.single().volumePercent)
    }

    @Test
    fun skipsInvalidRowsAndClampsVolume() {
        val devices = parseSpotifyConnectDevices(
            """{"devices":[{"name":"missing id"},{"id":"device-2","volume_percent":140}]}"""
        )
        assertEquals(1, devices.size)
        assertEquals(100, devices.single().volumePercent)
    }

    @Test
    fun malformedPayloadReturnsEmptyList() {
        assertTrue(parseSpotifyConnectDevices("not-json").isEmpty())
    }
}
