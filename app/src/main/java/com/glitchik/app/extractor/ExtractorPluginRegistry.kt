package com.glitchik.app.extractor

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withTimeout
import java.util.Locale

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
        val normalizedId = plugin.id.trim().lowercase(Locale.ROOT)
        require(normalizedId.matches(PLUGIN_ID_PATTERN)) {
            "Некорректный идентификатор плагина"
        }
        require(plugin.id == normalizedId) {
            "ID плагина должен быть в нижнем регистре без пробелов"
        }
        synchronized(lock) {
            require(!pluginsById.containsKey(normalizedId)) {
                "Плагин $normalizedId уже зарегистрирован"
            }
            pluginsById[normalizedId] = plugin
        }
    }

    fun unregister(pluginId: String): Boolean =
        synchronized(lock) {
            pluginsById.remove(pluginId.trim().lowercase(Locale.ROOT)) != null
        }

    fun all(): List<ExtractorPlugin> =
        synchronized(lock) { pluginsById.values.toList() }

    suspend fun search(
        query: String,
        limitPerPlugin: Int = DEFAULT_LIMIT,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS
    ): List<ExtractorSearchOutcome> {
        val normalized = query.trim()
        if (normalized.isEmpty()) return emptyList()
        require(timeoutMs in MIN_TIMEOUT_MS..MAX_TIMEOUT_MS)

        val limit = limitPerPlugin.coerceIn(1, MAX_LIMIT)
        val searchers = all().filter {
            ExtractorCapability.CATALOG_SEARCH in it.capabilities
        }

        return supervisorScope {
            searchers.map { plugin ->
                async {
                    try {
                        val rows = withTimeout(timeoutMs) {
                            plugin.search(normalized, limit)
                        }
                        ExtractorSearchOutcome(
                            pluginId = plugin.id,
                            tracks = validateSearchRows(plugin, rows, limit)
                        )
                    } catch (timeout: TimeoutCancellationException) {
                        ExtractorSearchOutcome(
                            pluginId = plugin.id,
                            tracks = emptyList(),
                            errorMessage = "Источник не ответил за ${timeoutMs / 1_000L} с"
                        )
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        ExtractorSearchOutcome(
                            pluginId = plugin.id,
                            tracks = emptyList(),
                            errorMessage = error.message?.take(MAX_ERROR_LENGTH)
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
        require(timeoutMs in MIN_TIMEOUT_MS..MAX_TIMEOUT_MS)

        val normalizedId = pluginId.trim().lowercase(Locale.ROOT)
        val plugin = synchronized(lock) { pluginsById[normalizedId] }
            ?: throw IllegalArgumentException("Плагин не зарегистрирован: $pluginId")
        require(ExtractorCapability.CATALOG_SEARCH in plugin.capabilities) {
            "Плагин не поддерживает поиск каталога"
        }

        val safeLimit = limit.coerceIn(1, MAX_LIMIT)
        val rows = try {
            withTimeout(timeoutMs) { plugin.search(normalizedQuery, safeLimit) }
        } catch (timeout: TimeoutCancellationException) {
            throw IllegalStateException(
                "Источник не ответил за ${timeoutMs / 1_000L} с",
                timeout
            )
        }
        return validateSearchRows(plugin, rows, safeLimit)
    }

    suspend fun resolve(
        track: ExtractorTrack,
        timeoutMs: Long = DEFAULT_RESOLVE_TIMEOUT_MS
    ): ResolvedAudioStream {
        require(timeoutMs in MIN_TIMEOUT_MS..MAX_TIMEOUT_MS)
        require(track.id.isNotBlank() && track.id == track.id.trim()) {
            "Некорректный ID трека"
        }

        val normalizedId = track.pluginId.trim().lowercase(Locale.ROOT)
        val plugin = synchronized(lock) { pluginsById[normalizedId] }
            ?: throw IllegalArgumentException("Плагин не зарегистрирован: ${track.pluginId}")
        require(track.pluginId == plugin.id) {
            "ID источника трека не совпадает с зарегистрированным плагином"
        }
        require(ExtractorCapability.PUBLIC_AUDIO_STREAM in plugin.capabilities) {
            "Источник не поддерживает прямые аудиопотоки"
        }

        val stream = try {
            withTimeout(timeoutMs) { plugin.resolve(track) }
        } catch (timeout: TimeoutCancellationException) {
            throw IllegalStateException(
                "Источник не разрешил поток за ${timeoutMs / 1_000L} с",
                timeout
            )
        }

        require(stream.pluginId == plugin.id) {
            "Поток принадлежит другому плагину"
        }
        require(stream.trackId == track.id) {
            "Разрешённый поток не соответствует запрошенному треку"
        }
        return stream
    }

    private fun validateSearchRows(
        plugin: ExtractorPlugin,
        rows: List<ExtractorTrack>,
        limit: Int
    ): List<ExtractorTrack> {
        require(rows.all { row ->
            row.id.isNotBlank() &&
                row.id == row.id.trim() &&
                row.pluginId == plugin.id
        }) {
            "Плагин вернул запись с некорректным ID или чужим источником"
        }
        return rows.distinctBy { it.id }.take(limit)
    }

    companion object {
        const val DEFAULT_LIMIT = 20
        const val MAX_LIMIT = 50
        const val DEFAULT_TIMEOUT_MS = 8_000L
        const val DEFAULT_RESOLVE_TIMEOUT_MS = 15_000L
        const val MIN_TIMEOUT_MS = 1_000L
        const val MAX_TIMEOUT_MS = 60_000L
        private const val MAX_ERROR_LENGTH = 160
        private val PLUGIN_ID_PATTERN = Regex("[a-z0-9][a-z0-9._-]{1,63}")
    }
}
