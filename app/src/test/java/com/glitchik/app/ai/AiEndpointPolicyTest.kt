package com.glitchik.app.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AiEndpointPolicyTest {
    @Test
    fun acceptsRemoteHttpsEndpointsAndRemovesTrailingSlash() {
        assertEquals(
            "https://api.example.com/v1",
            AiEndpointPolicy.normalizeBaseUrl("  https://api.example.com/v1///  ")
        )
    }

    @Test
    fun rejectsOpenRouterForThisAgeRestrictedBuild() {
        assertThrows(IllegalArgumentException::class.java) {
            AiEndpointPolicy.normalizeBaseUrl("https://openrouter.ai/api/v1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            AiEndpointPolicy.normalizeBaseUrl("https://custom.openrouter.ai/api/v1")
        }
    }

    @Test
    fun acceptsPlainHttpOnlyForLoopbackModelServers() {
        assertEquals(
            "http://127.0.0.1:11434/v1",
            AiEndpointPolicy.normalizeBaseUrl("http://127.0.0.1:11434/v1/")
        )
        assertEquals(
            "http://localhost:1234/v1",
            AiEndpointPolicy.normalizeBaseUrl("http://localhost:1234/v1")
        )
    }

    @Test
    fun rejectsLoopbackHttpThatIsNotPermittedByAndroidNetworkSecurityConfig() {
        assertThrows(IllegalArgumentException::class.java) {
            AiEndpointPolicy.normalizeBaseUrl("http://[::1]:11434/v1")
        }
    }

    @Test
    fun rejectsPlainHttpForRemoteHosts() {
        assertThrows(IllegalArgumentException::class.java) {
            AiEndpointPolicy.normalizeBaseUrl("http://192.168.1.25:1234/v1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            AiEndpointPolicy.normalizeBaseUrl("http://example.com/v1")
        }
    }

    @Test
    fun rejectsCredentialsQueryAndFragmentInEndpoint() {
        assertThrows(IllegalArgumentException::class.java) {
            AiEndpointPolicy.normalizeBaseUrl("https://user:secret@example.com/v1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            AiEndpointPolicy.normalizeBaseUrl("https://example.com/v1?api_key=secret")
        }
        assertThrows(IllegalArgumentException::class.java) {
            AiEndpointPolicy.normalizeBaseUrl("https://example.com/v1#token")
        }
    }

    @Test
    fun rejectsUnsupportedAndMalformedEndpoints() {
        assertThrows(IllegalArgumentException::class.java) {
            AiEndpointPolicy.normalizeBaseUrl("file:///data/local/tmp/model")
        }
        assertThrows(IllegalArgumentException::class.java) {
            AiEndpointPolicy.normalizeBaseUrl("not a url")
        }
        assertThrows(IllegalArgumentException::class.java) {
            AiEndpointPolicy.normalizeBaseUrl("")
        }
    }
}
