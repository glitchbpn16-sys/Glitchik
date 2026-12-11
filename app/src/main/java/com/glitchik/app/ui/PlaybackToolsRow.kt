package com.glitchik.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.glitchik.app.player.PlaybackTuningPolicy
import java.util.Locale

@Composable
internal fun PlaybackToolsRow(
    speed: Float,
    pitch: Float,
    enabled: Boolean,
    onSpeedChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit
) {
    var showSpeedMenu by remember { mutableStateOf(false) }
    var showPitchMenu by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Column {
            TextButton(onClick = { showSpeedMenu = true }, enabled = enabled) {
                Text(String.format(Locale.ROOT, "%.2fx скорость", speed))
            }
            DropdownMenu(
                expanded = showSpeedMenu,
                onDismissRequest = { showSpeedMenu = false }
            ) {
                PlaybackTuningPolicy.speedPresets.forEach { preset ->
                    DropdownMenuItem(
                        text = { Text(String.format(Locale.ROOT, "%.2fx", preset)) },
                        onClick = {
                            onSpeedChange(preset)
                            showSpeedMenu = false
                        }
                    )
                }
            }
        }
        Column {
            TextButton(onClick = { showPitchMenu = true }, enabled = enabled) {
                Text(String.format(Locale.ROOT, "%.2fx тон", pitch))
            }
            DropdownMenu(
                expanded = showPitchMenu,
                onDismissRequest = { showPitchMenu = false }
            ) {
                PlaybackTuningPolicy.pitchPresets.forEach { preset ->
                    DropdownMenuItem(
                        text = { Text(String.format(Locale.ROOT, "%.2fx", preset)) },
                        onClick = {
                            onPitchChange(preset)
                            showPitchMenu = false
                        }
                    )
                }
            }
        }
        TextButton(onClick = { showSleepTimer = true }, enabled = enabled) {
            Text("Таймер сна")
        }
    }

    if (showSleepTimer) {
        AlertDialog(
            onDismissRequest = { showSleepTimer = false },
            title = { Text("Остановить воспроизведение") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Таймер продолжит работать, когда приложение свёрнуто.")
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(15, 30, 45).forEach { minutes ->
                            TextButton(onClick = {
                                onStartSleepTimer(minutes)
                                showSleepTimer = false
                            }) { Text("$minutes мин") }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(60, 90, 120).forEach { minutes ->
                            TextButton(onClick = {
                                onStartSleepTimer(minutes)
                                showSleepTimer = false
                            }) { Text("$minutes мин") }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onCancelSleepTimer()
                    showSleepTimer = false
                }) { Text("Отменить таймер") }
            },
            dismissButton = {
                TextButton(onClick = { showSleepTimer = false }) { Text("Закрыть") }
            }
        )
    }
}
