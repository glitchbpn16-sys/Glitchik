package com.glitchik.app.mascot.renderer

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.glitchik.app.mascot.state.MascotStateMachine

@Composable
fun MascotVoiceControl(machine: MascotStateMachine, modifier: Modifier = Modifier) {
    val snapshot by machine.state.collectAsState()
    val voiceEngine = LocalBloobbyVoiceEngine.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Звуки Bloobby", modifier = Modifier.weight(1f))
        Switch(
            checked = !snapshot.isMuted,
            onCheckedChange = {
                machine.setMuted(!it)
                voiceEngine?.setMuted(!it)
            }
        )
    }
}
