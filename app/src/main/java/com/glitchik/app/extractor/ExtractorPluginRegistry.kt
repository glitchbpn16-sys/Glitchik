package com.glitchik.app.extractor

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withTimeout

data class ExtractorSearchOutcome(
    val pluginId: String,
    val tracks: List<ExtractorTrack>,
    val errorMessage: String? = null
)

/** Thread-safe registry that isolates provider failures during parallel search. */
class ExtractorPluginRegistry(
    plugins: Collection<ExtractorPlugin> = emptyList()
) {
    private val lock = Any()
    private val pluginsById = LinkedHashMap<String, ExtractorPlugin>()

    init {
        plugins.forEach(::register)
    }

    fun register(plugin: ExtractorPlugin) {
        val normalizedId = plugin.id.trim().lowercase()
        require(normalizedId.matches(Regex("[a-z0-9][a-z0-9._-]{1,63}"))) {
            "Некорректный идентификатор плагина"
        }
        synchronized(lock) {
            require(!pluginsById.containsKey(normalizedId)) {
                "Плагин " + normalizedId + " уже зарегистрирован"
            }
            pluginsById[normalizedId] = plugin
        }
    }

    fun unregister(pluginId: String): Boolean =
        synchronized(lock) { pluginsById.remove(pluginId.trim().lowercase()) != null }

    fun all(): List<ExtractorPlugin> =
        synchronized(lock) { pluginsById.values.toList() }

    suspend fun search(
        query: String,
        limitPerPlugin: Int = DEFAULT_LIMIT,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS
    ): List<ExtractorSearchOutcome> {
        val normalized = query.trim()
        if (normalized.isEmpty()) return emptyList()
        require(timeoutMs in 1_000L..60_000L)
        val limit = limitPerPlugin.coerceIn(1, MAX_LIMIT)
        val searchers = all().filter {
            ExtractorCapability.CATALOG_SEARCH in it.capabilities
        }

        return supervisorScope {
            searchers.map { plugin ->
                async {
                    try {
                        val rows = withTimeout(timeoutMs) { plugin.search(normalized, limit) }
                        ExtractorSearchOutcome(plugin.id, rows)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        ExtractorSearchOutcome(
                            pluginId = plugin.id,
                            tracks = emptyList(),
                            errorMessage = error.message?.take(160)
                                ?: "Источник временно недоступен"
                        )
                    }
                }
            }.awaitAll()
        }
    }

    suspend fun searchPlugin(
        pluginId: String,
        query: String,
        limit: Int = DEFAULT_LIMIT,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS
    ): List<ExtractorTrack> {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isEmpty()) return emptyList()
        require(timeoutMs in 1_000L..60_000L)
        val plugin = synchronized(lock) { pluginsById[pluginId.trim().lowercase()] }
            ?: throw IllegalArgumentException("Плагин не зарегистрирован: " + pluginId)
        require(ExtractorCapability.CATALOG_SEARCH in plugin.capabilities) {
            "Плагин не поддерживает поиск каталога"
        }
        return withTimeout(timeoutMs) {
            plugin.search(normalizedQuery, limit.coerceIn(1, MAX_LIMIT))
        }
    }

    suspend fun resolve(track: ExtractorTrack): ResolvedAudioStream {
        val plugin = synchronized(lock) { pluginsById[track.pluginId.lowercase()] }
            ?: throw IllegalArgumentException("Плагин не зарегистрирован: " + track.pluginId)
        require(ExtractorCapability.PUBLIC_AUDIO_STREAM in plugin.capabilities) {
            "Источник не поддерживает прямые аудиопотоки"
        }
        require(track.pluginId.equals(plugin.id, ignoreCase = true)) {
            "Запись не принадлежит выбранному плагину"
        }
        return plugin.resolve(track)
    }

    companion object {
        const val DEFAULT_LIMIT = 20
        const val MAX_LIMIT = 50
        const val DEFAULT_TIMEOUT_MS = 8_000L
    }
}
