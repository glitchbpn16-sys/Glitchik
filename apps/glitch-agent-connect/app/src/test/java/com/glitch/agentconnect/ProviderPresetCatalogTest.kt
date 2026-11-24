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
        assertEquals("http://127.0.0.1:11434/v1", local?.baseUrl)
    }

    @Test
    fun everyPresetUsesAProviderProtocolSupportedByTheClient() {
        val supported = setOf("openai-responses", "openai-compatible", "anthropic", "cohere", "gemini", "yandex-ai-studio")
        ProviderPresetCatalog.presets.forEach { assertTrue(it.protocol in supported) }
    }

    @Test
    fun newRegionalProvidersHaveOfficialHttpsDocumentation() {
        val ids = listOf(
            "alibaba-model-studio",
            "scaleway-generative",
            "volcengine-ark",
            "ovhcloud-ai-endpoints",
            "zai-glm",
            "moonshot-kimi",
            "deepinfra",
            "cerebras",
            "together-ai",
            "fireworks-ai",
            "perplexity"
        )
        ids.forEach { id ->
            val preset = ProviderPresetCatalog.find(id)
            assertTrue("Missing provider profile: $id", preset != null)
            assertTrue("Missing HTTPS docs URL: $id", preset?.docsUrl?.startsWith("https://") == true)
            assertEquals("openai-compatible", preset?.protocol)
        }
    }

    @Test
    fun alibabaPresetMakesSingaporeWorkspaceRequirementExplicit() {
        val preset = ProviderPresetCatalog.find("alibaba-model-studio")
        assertTrue(preset?.baseUrl?.contains("workspace-id") == true)
        assertTrue(preset?.note?.contains("Singapore") == true)
        assertTrue(preset?.note?.contains("Free Quota Only") == true)
    }

    @Test
    fun scalewayAndVolcengineFreeUsageIsBoundedAndNotClaimedAsUnlimited() {
        val scaleway = ProviderPresetCatalog.find("scaleway-generative")
        val volcengine = ProviderPresetCatalog.find("volcengine-ark")
        assertTrue(scaleway?.note?.contains("beta") == true)
        assertTrue(volcengine?.note?.contains("500,000-token") == true)
        assertTrue(volcengine?.note?.contains("pauses requests") == true)
    }

    @Test
    fun yandexAiStudioPresetUsesRussianEndpointAndManualModelUri() {
        val preset = ProviderPresetCatalog.find("yandex-ai-studio")
        assertEquals("yandex-ai-studio", preset?.protocol)
        assertEquals("https://ai.api.cloud.yandex.net/v1", preset?.baseUrl)
        assertEquals("", preset?.model)
        assertTrue(preset?.note?.contains("Api-Key") == true)
        assertTrue(preset?.note?.contains("folder-id") == true)
    }

    @Test
    fun yandexAiStudioUsesApiKeyAuthorizationNotBearer() {
        val client = ProviderClient()
        assertEquals("Api-Key test-key", client.authorizationHeaderValue("yandex-ai-studio", "test-key"))
        assertEquals("Bearer test-key", client.authorizationHeaderValue("openai-compatible", "test-key"))
    }

    @Test
    fun yandexAiStudioModelUriExtractsFolderId() {
        val client = ProviderClient()
        assertEquals("b1g-folder-123", client.yandexFolderIdFromModel("gpt://b1g-folder-123/yandexgpt/latest"))
    }

    @Test
    fun yandexAiStudioModelUriRejectsExtraPathSegments() {
        org.junit.Assert.assertThrows(IllegalStateException::class.java) {
            ProviderClient().yandexFolderIdFromModel("gpt://b1g-folder-123/yandexgpt/latest/extra")
        }
    }

    @Test
    fun cloudProviderPresetsDoNotEmbedCredentials() {
        ProviderPresetCatalog.presets.forEach {
            assertFalse(it.baseUrl.contains("@"))
            assertFalse(it.baseUrl.contains("api_key", ignoreCase = true))
            assertFalse(it.baseUrl.contains("token=", ignoreCase = true))
        }
    }

    private val providerClient = ProviderClient()
    private val mcpTools = listOf(
        McpToolInfo(
            name = "list_launchable_apps",
            description = "List apps that Android exposes in the launcher.",
            inputSchema = """{"type":"object","properties":{}}"""
        )
    )

    @Test
    fun parsesOpenAiResponsesFunctionCallIntoApprovalProposal() {
        val result = providerClient.parseOpenAiResponsesProposal(
            """{
              "output": [
                {
                  "type": "reasoning",
                  "id": "rs_test_1",
                  "summary": []
                },
                {
                  "type": "function_call",
                  "call_id": "call_test_1",
                  "name": "list_launchable_apps",
                  "arguments": "{}"
                }
              ]
            }""",
            mcpTools
        )
        assertEquals("list_launchable_apps", result.proposal?.toolName)
        assertEquals("call_test_1", result.proposal?.toolCallId)
        assertEquals("{}", result.proposal?.argumentsJson)
        val preserved = org.json.JSONObject(result.proposal?.assistantMessageJson)
            .optJSONArray("output")
        assertEquals(2, preserved?.length())
        assertEquals("reasoning", preserved?.optJSONObject(0)?.optString("type"))
    }

    @Test
    fun rejectsMultipleOpenAiResponsesFunctionCalls() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            providerClient.parseOpenAiResponsesProposal(
                """{
                  "output": [
                    {"type":"function_call","call_id":"one","name":"list_launchable_apps","arguments":"{}"},
                    {"type":"function_call","call_id":"two","name":"list_launchable_apps","arguments":"{}"}
                  ]
                }""",
                mcpTools
            )
        }
    }

    @Test
    fun rejectsUnknownOpenAiResponsesFunction() {
        org.junit.Assert.assertThrows(IllegalStateException::class.java) {
            providerClient.parseOpenAiResponsesProposal(
                """{
                  "output": [{
                    "type":"function_call",
                    "call_id":"bad",
                    "name":"erase_device",
                    "arguments":"{}"
                  }]
                }""",
                mcpTools
            )
        }
    }

    @Test
    fun cohereV2TextContentIsExtracted() {
        val parsed = ProviderClient().extractCohereText(
            org.json.JSONObject(
                """{"message":{"content":[
                    {"type":"text","text":"Cohere reply"},
                    {"type":"tool_call","name":"unused","parameters":{}},
                    {"type":"text","text":"second line"}
                ]}}"""
            )
        )
        assertEquals("Cohere reply\nsecond line", parsed)
    }

    @Test
    fun deepseekPresetUsesChatCompletionsRatherThanResponsesProtocol() {
        val preset = ProviderPresetCatalog.find("deepseek")
        assertEquals("openai-compatible", preset?.protocol)
        assertEquals("https://api.deepseek.com", preset?.baseUrl)
        assertEquals("", preset?.model)
        assertTrue(preset?.note?.contains("GET /models") == true)
    }

    @Test
    fun nvidiaNimPresetUsesOpenAiCompatibleChatEndpoint() {
        val preset = ProviderPresetCatalog.find("nvidia-nim")
        assertEquals("openai-compatible", preset?.protocol)
        assertEquals("https://integrate.api.nvidia.com/v1", preset?.baseUrl)
    }

    @Test
    fun coherePresetIsMarkedTextOnlyAndUsesOfficialV2BaseUrl() {
        val preset = ProviderPresetCatalog.find("cohere")
        assertEquals("cohere", preset?.protocol)
        assertEquals("https://api.cohere.com", preset?.baseUrl)
        assertTrue(preset?.note?.contains("MCP tool calling") == true)
    }

    @Test
    fun novitaPresetUsesOpenAiCompatibleEndpoint() {
        val preset = ProviderPresetCatalog.find("novita")
        assertEquals("openai-compatible", preset?.protocol)
        assertEquals("https://api.novita.ai/openai/v1", preset?.baseUrl)
        assertTrue(preset?.note?.contains("not guaranteed") == true ||
            preset?.note?.contains("Не считать") == true)
    }

    @Test
    fun cloudflarePresetUsesCurrentFreePoolCandidateAndExplainsSharedQuota() {
        val preset = ProviderPresetCatalog.find("cloudflare-workers-ai")
        assertEquals("@cf/qwen/qwen3.8-27b", preset?.model)
        assertTrue(preset?.note?.contains("10 000 Neurons") == true)
    }

    @Test
    fun hugfacePresetDoesNotPromiseIncludedFreeCredits() {
        val preset = ProviderPresetCatalog.find("huggingface")
        assertTrue(preset?.note?.contains("не рассчитывай на бесплатный баланс") == true)
    }


    @Test
    fun mistralPresetDoesNotClaimFreeApiAccess() {
        val preset = ProviderPresetCatalog.find("mistral")
        assertTrue(preset?.note?.contains("не Developer API") == true)
        assertTrue(preset?.note?.contains("оплачиваются по токенам") == true)
    }

    @Test
    fun huggingFacePresetDoesNotPromiseFreeCredits() {
        val preset = ProviderPresetCatalog.find("huggingface")
        assertTrue(preset?.note?.contains("не рассчитывай на бесплатный баланс") == true)
    }


    @Test
    fun senseNovaPresetUsesCurrentOpenAiCompatibleEndpointAndModel() {
        val preset = ProviderPresetCatalog.find("sensenova")
        assertEquals("openai-compatible", preset?.protocol)
        assertEquals("https://token.sensenova.ai/v1", preset?.baseUrl)
        assertEquals("sensenova-6.8-flash-lite", preset?.model)
        assertTrue(preset?.note?.contains("1 500") == true)
    }

    @Test
    fun openCodeZenPresetWarnsThatBillingDetailsAreRequired() {
        val preset = ProviderPresetCatalog.find("opencode-zen")
        assertEquals("https://opencode.ai/zen/v1", preset?.baseUrl)
        assertTrue(preset?.note?.contains("billing details") == true)
    }

    @Test
    fun pollinationsPresetIsMarkedUserBalanceBased() {
        val preset = ProviderPresetCatalog.find("pollinations")
        assertEquals("https://gen.pollinations.ai/v1", preset?.baseUrl)
        assertTrue(preset?.note?.contains("баланс Quest/paid") == true)
    }


    @Test
    fun senseNovaPresetUsesCurrentModelAndRegionSpecificEndpoint() {
        val preset = ProviderPresetCatalog.find("sensenova")
        assertEquals("openai-compatible", preset?.protocol)
        assertEquals("https://token.sensenova.ai/v1", preset?.baseUrl)
        assertEquals("sensenova-6.8-flash-lite", preset?.model)
        assertTrue(preset?.note?.contains("1 500") == true)
    }

    @Test
    fun openCodeZenDoesNotClaimPermanentNoCardFreeAccess() {
        val preset = ProviderPresetCatalog.find("opencode-zen")
        assertEquals("https://opencode.ai/zen/v1", preset?.baseUrl)
        assertTrue(preset?.note?.contains("billing details") == true)
    }

    @Test
    fun pollinationsPresetDisclosesUserBalanceSpend() {
        val preset = ProviderPresetCatalog.find("pollinations")
        assertEquals("https://gen.pollinations.ai/v1", preset?.baseUrl)
        assertTrue(preset?.note?.contains("Quest/paid balance") == true)
    }


}
