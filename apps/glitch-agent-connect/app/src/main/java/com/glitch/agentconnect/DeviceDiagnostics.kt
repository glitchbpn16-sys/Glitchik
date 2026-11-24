package com.glitch.agentconnect

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager

data class DeviceReport(
    val model: String,
    val android: String,
    val availableMemoryMb: Long,
    val lowMemory: Boolean,
    val batterySaver: Boolean,
    val thermalStatus: String,
    val batteryPercent: Int?,
    val recommendations: List<String>
)

object DeviceDiagnostics {
    fun collect(context: Context): DeviceReport {
        val activityManager = context.getSystemService(ActivityManager::class.java)
        val memory = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memory)
        val power = context.getSystemService(PowerManager::class.java)
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) level * 100 / scale else null
        val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { power.currentThermalStatus }.getOrDefault(-1)
        } else -1

        val thermalText = when (thermal) {
            PowerManager.THERMAL_STATUS_NONE -> "Нормальная"
            PowerManager.THERMAL_STATUS_LIGHT -> "Небольшой нагрев"
            PowerManager.THERMAL_STATUS_MODERATE -> "Умеренный нагрев"
            PowerManager.THERMAL_STATUS_SEVERE -> "Сильный нагрев"
            PowerManager.THERMAL_STATUS_CRITICAL -> "Критический нагрев"
            PowerManager.THERMAL_STATUS_EMERGENCY -> "Аварийный режим"
            PowerManager.THERMAL_STATUS_SHUTDOWN -> "Перегрев — отключение"
            else -> "Недоступно"
        }
        val recommendations = DeviceAdvice.recommendations(
            availableMemoryMb = memory.availMem / (1024 * 1024),
            lowMemory = memory.lowMemory,
            batterySaver = power.isPowerSaveMode,
            batteryPercent = percent,
            thermalStatus = thermalText
        )
        return DeviceReport(
            model = Build.MANUFACTURER + " " + Build.MODEL,
            android = "Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")",
            availableMemoryMb = memory.availMem / (1024 * 1024),
            lowMemory = memory.lowMemory,
            batterySaver = power.isPowerSaveMode,
            thermalStatus = thermalText,
            batteryPercent = percent,
            recommendations = recommendations
        )
    }
}
