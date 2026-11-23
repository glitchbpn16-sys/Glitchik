package com.glitch.agentconnect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderPresetCatalogTest {
    @Test
    fun presetIdsAreUniqueAndUsableAsSecretAliases() {
        val ids = ProviderPresetCatalog.presets.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        ids.forEach { id ->
            assertTrue(id.matches(Regex("[a-zA-Z0-9_.-]{1,32}")))
            assertTrue(("ai_" + id + "_model").length <= 64)
        }
    }

    @Test
    fun remotePresetsUseHttpsAndLocalPresetUsesLoopbackOnly() {
        ProviderPresetCatalog.presets.filter { it.id != "local-ollama" }.forEach {
            assertTrue(it.baseUrl.startsWith("https://"))
        }
        val local = ProviderPresetCatalog.find("local-ollama")
        assertTrue(local?.baseUrl == "http://127.0.0.1:11434/v1")
    }

    @Test
    fun everyPresetUsesAProviderProtocolSupportedByTheClient() {
        val supported = setOf("openai-responses", "openai-compatible", "anthropic", "gemini")
        ProviderPresetCatalog.presets.forEach { assertTrue(it.protocol in supported) }
    }

    @Test
    fun cloudProviderPresetsDoNotEmbedCredentials() {
        ProviderPresetCatalog.presets.forEach {
            assertFalse(it.baseUrl.contains("@"))
            assertFalse(it.baseUrl.contains("api_key", ignoreCase = true))
            assertFalse(it.baseUrl.contains("token=", ignoreCase = true))
        }
    }
}
