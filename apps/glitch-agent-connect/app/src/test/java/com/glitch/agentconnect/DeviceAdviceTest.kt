package com.glitch.agentconnect

import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceAdviceTest {
    @Test
    fun recommendsCoolingWhenThermalStatusIsHigh() {
        val result = DeviceAdvice.recommendations(1024, false, false, 80, "Сильный нагрев")
        assertTrue(result.any { it.contains("остыть") })
    }

    @Test
    fun recommendsBuiltInBatterySaverAtLowCharge() {
        val result = DeviceAdvice.recommendations(2048, false, false, 15, "Нормальная")
        assertTrue(result.any { it.contains("энергосбережения") })
    }

    @Test
    fun recommendsClosingUnusedAppsWhenMemoryIsLow() {
        val result = DeviceAdvice.recommendations(256, false, false, 75, "Нормальная")
        assertTrue(result.any { it.contains("памяти мало") })
    }

    @Test
    fun doesNotRecommendChangesWhenSnapshotLooksNormal() {
        val result = DeviceAdvice.recommendations(2048, false, true, 75, "Нормальная")
        assertTrue(result.single().contains("нет явных проблем"))
    }
}
