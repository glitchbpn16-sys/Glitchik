package com.glitch.agentconnect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class NativeMcpToolClientTest {
    private val client = NativeMcpToolClient()
    private val tools = listOf(
        McpToolInfo(
            name = "list_launchable_apps",
            description = "List apps that Android exposes in the launcher.",
            inputSchema = """{"type":"object","properties":{}}"""
        )
    )

    @Test
    fun parsesAnthropicToolUseIntoAnApprovalProposal() {
        val result = client.parseAnthropicProposal(
            """{
              "content": [
                {"type":"text","text":"I will inspect the available apps."},
                {"type":"tool_use","id":"toolu_test_1","name":"list_launchable_apps","input":{}}
              ]
            }""",
            tools
        )

        val proposal = result.proposal
        assertNotNull(proposal)
        assertEquals("list_launchable_apps", proposal?.toolName)
        assertEquals("toolu_test_1", proposal?.toolCallId)
        assertEquals("{}", proposal?.argumentsJson)
    }

    @Test
    fun returnsAnthropicTextWhenNoToolWasRequested() {
        val result = client.parseAnthropicProposal(
            """{"content":[{"type":"text","text":"No app launch is needed."}]}""",
            tools
        )

        assertNull(result.proposal)
        assertEquals("No app launch is needed.", result.text)
    }

    @Test
    fun rejectsMultipleAnthropicToolCalls() {
        assertThrows(IllegalArgumentException::class.java) {
            client.parseAnthropicProposal(
                """{"content":[
                  {"type":"tool_use","id":"one","name":"list_launchable_apps","input":{}},
                  {"type":"tool_use","id":"two","name":"list_launchable_apps","input":{}}
                ]}""",
                tools
            )
        }
    }

    @Test
    fun rejectsToolNamesNotProvidedByTheConnectedMcpServer() {
        assertThrows(IllegalStateException::class.java) {
            client.parseAnthropicProposal(
                """{"content":[{"type":"tool_use","id":"bad","name":"erase_device","input":{}}]}""",
                tools
            )
        }
    }

    @Test
    fun parsesGeminiFunctionCallIntoAnApprovalProposal() {
        val result = client.parseGeminiProposal(
            """{
              "candidates": [{
                "content": {
                  "role": "model",
                  "parts": [
                    {"functionCall":{"name":"list_launchable_apps","args":{}}}
                  ]
                }
              }]
            }""",
            tools
        )

        val proposal = result.proposal
        assertNotNull(proposal)
        assertEquals("list_launchable_apps", proposal?.toolName)
        assertEquals("list_launchable_apps", proposal?.toolCallId)
        assertEquals("{}", proposal?.argumentsJson)
    }

    @Test
    fun rejectsMultipleGeminiFunctionCalls() {
        assertThrows(IllegalArgumentException::class.java) {
            client.parseGeminiProposal(
                """{
                  "candidates": [{
                    "content": {
                      "role": "model",
                      "parts": [
                        {"functionCall":{"name":"list_launchable_apps","args":{}}},
                        {"functionCall":{"name":"list_launchable_apps","args":{}}}
                      ]
                    }
                  }]
                }""",
                tools
            )
        }
    }
}
