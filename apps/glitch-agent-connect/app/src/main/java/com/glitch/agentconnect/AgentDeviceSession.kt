package com.glitch.agentconnect

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class SettingsProposal(val target: String, val title: String)

object AgentDeviceSession {
    var pendingSettings by mutableStateOf<SettingsProposal?>(null)
}
