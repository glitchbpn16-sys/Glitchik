package com.glitchik.app.providers

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Runs catalog searches independently so one slow or unavailable provider
 * cannot block results from the other enabled sources.
 *
 * This coordinator only handles catalog metadata. It never turns a provider
 * permalink into a Media3 stream or implies offline/download permission.
 */
class ProviderSearchCoordinator(
    private val registry: ProviderRegistry,
    private val perProviderTimeoutMs: Long = DEFAULT_TIMEOUT_MS
) {
    init {
        require(perProviderTimeoutMs in MIN_TIMEOUT_MS..MAX_TIMEOUT_MS) {
            "Тайм-аут поиска должен быть от 1 до 60 секунд"
        }
    }

    suspend fun search(
        query: String,
        limitPerProvider: Int = DEFAULT_LIMIT
    ): ProviderSearchBatch {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isEmpty()) return ProviderSearchBatch(normalizedQuery, emptyList())

        val limit = limitPerProvider.coerceIn(1, MAX_LIMIT)
        val providers = registry.availableFor(ProviderCapability.SEARCH_CATALOG)

        val results = supervisorScope {
            providers.map { provider ->
                async {
                    val result = try {
                        withTimeoutOrNull(perProviderTimeoutMs) {
                            provider.search(normalizedQuery, limit)
                        } ?: ProviderResult.Failure(
                            message = "Источник не ответил за ${perProviderTimeoutMs / 1000} с"
                        )
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        ProviderResult.Failure(
                            message = error.message?.takeIf(String::isNotBlank)
                                ?: "Ошибка поиска источника",
                            cause = error
                        )
                    }
                    ProviderSearchResult(provider.id, result)
                }
            }.awaitAll()
        }

        return ProviderSearchBatch(normalizedQuery, results)
    }

    companion object {
        const val DEFAULT_TIMEOUT_MS = 8_000L
        const val MIN_TIMEOUT_MS = 1_000L
        const val MAX_TIMEOUT_MS = 60_000L
        const val DEFAULT_LIMIT = 25
        const val MAX_LIMIT = 50
    }
}

data class ProviderSearchResult(
    val provider: ProviderId,
    val result: ProviderResult<List<ProviderTrack>>
)

data class ProviderSearchBatch(
    val query: String,
    val providers: List<ProviderSearchResult>
) {
    val tracks: List<ProviderTrack>
        get() = providers.flatMap { entry ->
            (entry.result as? ProviderResult.Success)?.value.orEmpty()
        }

    val failedProviders: List<ProviderSearchResult>
        get() = providers.filter { it.result !is ProviderResult.Success }
}
