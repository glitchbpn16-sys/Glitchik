package com.glitch.agentconnect

data class ProviderToolProposal(
    val toolName: String,
    val argumentsJson: String,
    val toolCallId: String,
    val assistantMessageJson: String,
    val description: String,
    val inputSchema: String
)

data class ProviderAgentResult(
    val text: String? = null,
    val proposal: ProviderToolProposal? = null
)
