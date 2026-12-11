package com.glitchik.app.integration

import com.glitchik.app.CatalogItemKind
import com.glitchik.app.CatalogSource
import com.glitchik.app.OnlineCatalogItem

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore

data class SpotifyAccount(
    val id: String,
    val displayName: String
)

internal fun parseSpotifyConnectDevices(jsonText: String): List<SpotifyConnectDevice> =
    SpotifyLibraryParser.parseConnectDevices(jsonText)

private data class SpotifyApiResponse(
    val statusCode: Int,
    val body: String,
    val retryAfterSeconds: Long?
)

private data class SpotifyToken(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochSeconds: Long,
    val scope: String
)

private data class PendingSpotifyAuthorization(
    val verifier: String,
    val state: String,
    val redirectUri: String
)

/**
 * Spotify Web API connection for Android public clients.
 *
 * Authorization uses Authorization Code + PKCE and a dedicated Android
 * callback scheme. The verifier and state are encrypted before the browser
 * opens so the flow can survive activity recreation or process pressure.
 * No Spotify client secret is stored in the APK.
 */
class SpotifyOAuthClient(
    context: Context,
    private val httpTransport: SpotifyHttpTransport = UrlConnectionSpotifyHttpTransport()
) {
    private val appContext = context.applicationContext
    private val tokenStore = SpotifyTokenStore(appContext)

    private fun executeHttp(
        method: String,
        url: String,
        headers: Map<String, String> = emptyMap(),
        body: String? = null
    ): SpotifyApiResponse {
        val response = httpTransport.execute(
            SpotifyHttpRequest(
                method = method,
                url = url,
                headers = headers,
                body = body,
                connectTimeoutMs = NETWORK_TIMEOUT_MS,
                readTimeoutMs = NETWORK_TIMEOUT_MS
            )
        )
        return SpotifyApiResponse(
            statusCode = response.statusCode,
            body = response.body,
            retryAfterSeconds = response.retryAfterSeconds
        )
    }

    private fun apiPathWithQuery(path: String, parameters: Map<String, String?>): String {
        val builder = Uri.parse(path).buildUpon()
        parameters.forEach { (key, value) ->
            value?.takeIf(String::isNotBlank)?.let { builder.appendQueryParameter(key, it) }
        }
        return builder.build().toString()
    }

    private fun hasScope(token: SpotifyToken, scope: String): Boolean =
        token.scope.split(Regex("\\s+")).contains(scope)

    private fun ensurePlaybackCommandSucceeded(response: SpotifyApiResponse, action: String) {
        when {
            response.statusCode in 200..299 -> Unit
            response.statusCode == 404 -> throw IllegalStateException(
                "Spotify не видит активное Connect-устройство. Запусти Spotify и выбери устройство."
            )
            response.statusCode == 403 -> {
                val detail = runCatching {
                    JSONObject(response.body).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty()
                throw IllegalStateException(
                    if (detail.isNotBlank()) detail
                    else "Spotify запретил действие «$action». Проверь Premium-доступ и разрешения приложения."
                )
            }
            response.statusCode == 429 -> throw IllegalStateException(
                "Spotify временно ограничил запросы. Повтори действие позже."
            )
            else -> {
                val detail = runCatching {
                    JSONObject(response.body).optJSONObject("error")?.optString("message")
                }.getOrNull()?.takeIf(String::isNotBlank)
                throw IllegalStateException(detail ?: "Не удалось выполнить «$action» (HTTP ${response.statusCode}).")
            }
        }
    }

    suspend fun beginAuthorization(activity: Activity) = withContext(Dispatchers.IO) {
        val verifier = randomUrlSafe(48)
        val challenge = Base64.encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(StandardCharsets.UTF_8)),
            Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        )
        val state = randomUrlSafe(24)
        tokenStore.savePending(verifier, state, REDIRECT_URI)

        val authorizationUri = buildAuthorizationUri(challenge, state)
        withContext(Dispatchers.Main) {
            activity.startActivity(Intent(Intent.ACTION_VIEW, authorizationUri))
        }
    }

    suspend fun completeAuthorization(
        code: String,
        returnedState: String
    ): SpotifyAccount = withContext(Dispatchers.IO) {
        require(code.isNotBlank()) { "Spotify не вернул код авторизации." }
        val pending = tokenStore.loadPending()
            ?: throw IllegalStateException("Сессия входа Spotify устарела. Запусти вход снова.")
        if (!spotifyOAuthStateMatches(pending.state, returnedState)) {
            tokenStore.clearPending()
            throw SecurityException("Проверка OAuth state не пройдена. Повтори вход в Spotify.")
        }

        val token = requestToken(
            mapOf(
                "grant_type" to "authorization_code",
                "code" to code,
                "redirect_uri" to pending.redirectUri,
                "client_id" to CLIENT_ID,
                "code_verifier" to pending.verifier
            )
        )
        tokenStore.save(token)
        tokenStore.clearPending()
        fetchAccount(token.accessToken)
    }

    fun cancelPendingAuthorization() {
        tokenStore.clearPending()
    }

    suspend fun getStoredAccount(): SpotifyAccount? = withContext(Dispatchers.IO) {
        val saved = tokenStore.load() ?: return@withContext null
        val current = if (saved.expiresAtEpochSeconds <= nowEpochSeconds() + TOKEN_REFRESH_SKEW_SECONDS) {
            refresh(saved)
        } else {
            saved
        }
        tokenStore.save(current)
        fetchAccount(current.accessToken)
    }

    /**
     * Starts a Spotify track on the user's active Spotify Connect device.
     * Audio remains in Spotify's own player; this app receives no Spotify audio URL.
     */
    suspend fun playTrack(trackUri: String, deviceId: String? = null) = withContext(Dispatchers.IO) {
        require(trackUri.matches(Regex("^spotify:track:[A-Za-z0-9]{10,32}$"))) {
            "Некорректный Spotify track URI."
        }
        val response = authenticatedApiRequest(
            method = "PUT",
            path = apiPathWithQuery("/me/player/play", mapOf("device_id" to deviceId)),
            body = JSONObject().put("uris", org.json.JSONArray().put(trackUri)).toString(),
            requiredScope = "user-modify-playback-state",
            scopeError = "Для запуска музыки переподключи Spotify и разреши управление воспроизведением."
        )
        ensurePlaybackCommandSucceeded(response, "воспроизведение")
    }

    suspend fun playContext(
        contextUri: String,
        offsetUri: String? = null,
        deviceId: String? = null
    ) = withContext(Dispatchers.IO) {
        require(
            contextUri.matches(Regex("^spotify:(?:album|playlist):[A-Za-z0-9]{10,32}$"))
        ) { "Некорректная ссылка на альбом или плейлист Spotify." }
        if (offsetUri != null) {
            require(offsetUri.matches(Regex("^spotify:track:[A-Za-z0-9]{10,32}$"))) {
                "Некорректный трек для запуска из плейлиста."
            }
        }
        val payload = JSONObject().put("context_uri", contextUri)
        if (offsetUri != null) payload.put("offset", JSONObject().put("uri", offsetUri))
        val response = authenticatedApiRequest(
            method = "PUT",
            path = apiPathWithQuery("/me/player/play", mapOf("device_id" to deviceId)),
            body = payload.toString(),
            requiredScope = "user-modify-playback-state",
            scopeError = "Для запуска плейлистов переподключи Spotify и разреши управление воспроизведением."
        )
        ensurePlaybackCommandSucceeded(response, "запуск плейлиста")
    }

    /** Lists real Spotify Connect targets exposed to the authorized user. */
    suspend fun getConnectDevices(): List<SpotifyConnectDevice> = withContext(Dispatchers.IO) {
        val response = authenticatedApiRequest(
            method = "GET",
            path = "/me/player/devices",
            requiredScope = "user-read-playback-state",
            scopeError = "Для списка Spotify Connect устройств переподключи аккаунт и разреши чтение состояния воспроизведения."
        )
        when (response.statusCode) {
            200 -> parseSpotifyConnectDevices(response.body)
            403 -> throw IllegalStateException("Spotify отказал в доступе к устройствам Connect (403). Проверь доступ приложения и разрешения.")
            else -> throw IllegalStateException("Не удалось получить устройства Spotify Connect (HTTP ${response.statusCode}).")
        }
    }

    /** Transfers the official Spotify playback session to a selected Connect device. */
    suspend fun transferPlayback(deviceId: String, play: Boolean = false) = withContext(Dispatchers.IO) {
        require(deviceId.isNotBlank() && deviceId.length <= 256) { "Некорректный ID Spotify Connect устройства." }
        val response = authenticatedApiRequest(
            method = "PUT",
            path = "/me/player",
            body = JSONObject()
                .put("device_ids", org.json.JSONArray().put(deviceId))
                .put("play", play)
                .toString(),
            requiredScope = "user-modify-playback-state",
            scopeError = "Для переключения Spotify Connect переподключи аккаунт и разреши управление воспроизведением."
        )
        when {
            response.statusCode in 200..299 -> Unit
            response.statusCode == 404 -> throw IllegalStateException("Spotify не видит выбранное устройство. Открой Spotify и обнови список.")
            response.statusCode == 403 -> throw IllegalStateException("Spotify запретил переключение устройства. Проверь Premium-доступ и разрешения.")
            else -> throw IllegalStateException("Не удалось переключить Spotify Connect (HTTP ${response.statusCode}).")
        }
    }

    private fun authenticatedApiRequest(
        method: String,
        path: String,
        body: String? = null,
        requiredScope: String,
        scopeError: String
    ): SpotifyApiResponse {
        var token = tokenStore.load()
            ?: throw IllegalStateException("Сначала подключи аккаунт Spotify.")
        if (token.expiresAtEpochSeconds <= nowEpochSeconds() + TOKEN_REFRESH_SKEW_SECONDS) {
            token = refresh(token)
            tokenStore.save(token)
        }
        if (!hasScope(token, requiredScope)) throw IllegalStateException(scopeError)

        fun send(accessToken: String) = executeHttp(
            method = method,
            url = API_BASE_URL + path,
            headers = buildMap {
                put("Authorization", "Bearer $accessToken")
                put("Accept", "application/json")
                if (body != null) put("Content-Type", "application/json")
            },
            body = body
        )

        var response = send(token.accessToken)
        if (response.statusCode == 401) {
            token = refresh(token)
            tokenStore.save(token)
            if (!hasScope(token, requiredScope)) throw IllegalStateException(scopeError)
            response = send(token.accessToken)
            if (response.statusCode == 401) {
                throw IllegalStateException("Spotify не принял обновлённую сессию. Подключи аккаунт заново.")
            }
        }
        return response
    }

    suspend fun pausePlayback() = sendPlaybackCommand("PUT", "/pause", "паузы")

    suspend fun resumePlayback() = sendPlaybackCommand("PUT", "/play", "возобновления")

    suspend fun skipToNext() = sendPlaybackCommand("POST", "/next", "следующего трека")

    suspend fun skipToPrevious() = sendPlaybackCommand("POST", "/previous", "предыдущего трека")

    suspend fun getPlaybackState(): SpotifyRemotePlaybackState? = withContext(Dispatchers.IO) {
        val response = authenticatedApiRequest(
            method = "GET",
            path = "/me/player",
            requiredScope = "user-read-playback-state",
            scopeError = "Для чтения текущего плеера переподключи Spotify и разреши чтение состояния воспроизведения."
        )
        when (response.statusCode) {
            200 -> SpotifyLibraryParser.parsePlaybackState(response.body)
            204 -> null
            403 -> throw IllegalStateException("Spotify запретил чтение состояния плеера (403). Проверь разрешения приложения.")
            else -> throw IllegalStateException("Не удалось получить состояние Spotify (HTTP ${response.statusCode}).")
        }
    }

    suspend fun seekTo(positionMs: Long, deviceId: String? = null) = withContext(Dispatchers.IO) {
        require(positionMs >= 0L && positionMs <= MAX_SEEK_POSITION_MS) { "Некорректная позиция перемотки." }
        val response = authenticatedApiRequest(
            method = "PUT",
            path = apiPathWithQuery(
                "/me/player/seek",
                mapOf("position_ms" to positionMs.toString(), "device_id" to deviceId)
            ),
            requiredScope = "user-modify-playback-state",
            scopeError = "Для перемотки переподключи Spotify и разреши управление воспроизведением."
        )
        ensurePlaybackCommandSucceeded(response, "перемотка")
    }

    suspend fun setVolume(percent: Int, deviceId: String? = null) = withContext(Dispatchers.IO) {
        require(percent in 0..100) { "Громкость должна быть от 0 до 100." }
        val response = authenticatedApiRequest(
            method = "PUT",
            path = apiPathWithQuery(
                "/me/player/volume",
                mapOf("volume_percent" to percent.toString(), "device_id" to deviceId)
            ),
            requiredScope = "user-modify-playback-state",
            scopeError = "Для управления громкостью переподключи Spotify и разреши управление воспроизведением."
        )
        if (response.statusCode == 403) {
            throw IllegalStateException("Управление громкостью через Spotify API доступно только с Premium.")
        }
        ensurePlaybackCommandSucceeded(response, "изменение громкости")
    }

    suspend fun setShuffle(enabled: Boolean, deviceId: String? = null) = withContext(Dispatchers.IO) {
        val response = authenticatedApiRequest(
            method = "PUT",
            path = apiPathWithQuery(
                "/me/player/shuffle",
                mapOf("state" to enabled.toString(), "device_id" to deviceId)
            ),
            requiredScope = "user-modify-playback-state",
            scopeError = "Для перемешивания переподключи Spotify и разреши управление воспроизведением."
        )
        ensurePlaybackCommandSucceeded(response, "перемешивание")
    }

    suspend fun setRepeat(mode: String, deviceId: String? = null) = withContext(Dispatchers.IO) {
        require(mode in setOf("off", "track", "context")) { "Режим повтора должен быть off, track или context." }
        val response = authenticatedApiRequest(
            method = "PUT",
            path = apiPathWithQuery(
                "/me/player/repeat",
                mapOf("state" to mode, "device_id" to deviceId)
            ),
            requiredScope = "user-modify-playback-state",
            scopeError = "Для повтора переподключи Spotify и разреши управление воспроизведением."
        )
        ensurePlaybackCommandSucceeded(response, "повтор")
    }

    private suspend fun sendPlaybackCommand(method: String, suffix: String, action: String) =
        withContext(Dispatchers.IO) {
            val response = authenticatedApiRequest(
                method = method,
                path = "/me/player$suffix",
                body = if (method == "PUT" && suffix == "/play") "{}" else null,
                requiredScope = "user-modify-playback-state",
                scopeError = "Для управления Spotify переподключи аккаунт и разреши управление воспроизведением."
            )
            ensurePlaybackCommandSucceeded(response, action)
        }

    /**
     * Loads the current user's saved tracks through the official Spotify Web API.
     * Results stay in memory at the UI layer; they are not written to a local
     * catalogue or retained across app launches.
     */
    suspend fun getSavedTracks(
        onProgress: (loaded: Int, total: Int) -> Unit = { _, _ -> }
    ): List<SpotifySavedTrack> = fetchAllPages(
        endpoint = "/me/tracks",
        requiredScope = "user-library-read",
        pageSize = SAVED_TRACKS_PAGE_SIZE,
        parsePage = SpotifyLibraryParser::parseSavedTracksPage,
        stableKey = { it.id },
        onProgress = onProgress
    )

    suspend fun getSavedAlbums(
        onProgress: (loaded: Int, total: Int) -> Unit = { _, _ -> }
    ): List<SpotifySavedAlbum> = fetchAllPages(
        endpoint = "/me/albums",
        requiredScope = "user-library-read",
        pageSize = SAVED_TRACKS_PAGE_SIZE,
        parsePage = SpotifyLibraryParser::parseSavedAlbumsPage,
        stableKey = { it.id },
        onProgress = onProgress
    )

    suspend fun getCurrentUserPlaylists(
        onProgress: (loaded: Int, total: Int) -> Unit = { _, _ -> }
    ): List<SpotifyUserPlaylist> = fetchAllPages(
        endpoint = "/me/playlists",
        requiredScope = "playlist-read-private",
        pageSize = SAVED_TRACKS_PAGE_SIZE,
        parsePage = SpotifyLibraryParser::parsePlaylistsPage,
        stableKey = { it.id },
        onProgress = onProgress
    )

    suspend fun getPlaylistItems(
        playlistId: String,
        onProgress: (loaded: Int, total: Int) -> Unit = { _, _ -> }
    ): List<SpotifyPlaylistTrack> {
        require(playlistId.matches(Regex("^[A-Za-z0-9]{10,64}$"))) {
            "Некорректный ID плейлиста Spotify."
        }
        return try {
            fetchAllPages(
                endpoint = "/playlists/$playlistId/items",
                requiredScope = "playlist-read-private",
                pageSize = SAVED_TRACKS_PAGE_SIZE,
                parsePage = SpotifyLibraryParser::parsePlaylistItemsPage,
                stableKey = { it.spotifyUri },
                onProgress = onProgress
            )
        } catch (error: IllegalStateException) {
            if (error.message?.contains("403") == true) {
                throw IllegalStateException(
                    "Spotify не разрешил читать содержимое этого плейлиста. API открывает содержимое только плейлистов, которыми владеет пользователь или в которых он соавтор.",
                    error
                )
            }
            throw error
        }
    }

    suspend fun getAlbumTracks(
        albumId: String,
        albumName: String,
        artworkUrl: String?,
        onProgress: (loaded: Int, total: Int) -> Unit = { _, _ -> }
    ): List<SpotifyPlaylistTrack> {
        require(albumId.matches(Regex("^[A-Za-z0-9]{10,64}$"))) {
            "Некорректный ID альбома Spotify."
        }
        return fetchAllPages(
            endpoint = "/albums/$albumId/tracks",
            requiredScope = "user-library-read",
            pageSize = SAVED_TRACKS_PAGE_SIZE,
            parsePage = { SpotifyLibraryParser.parseAlbumTracksPage(it, albumName, artworkUrl) },
            stableKey = { it.spotifyUri },
            onProgress = onProgress
        )
    }

    private suspend fun <T> fetchAllPages(
        endpoint: String,
        requiredScope: String,
        pageSize: Int,
        parsePage: (String) -> SpotifyPage<T>,
        stableKey: (T) -> String,
        onProgress: (loaded: Int, total: Int) -> Unit
    ): List<T> = withContext(Dispatchers.IO) {
        val collected = mutableListOf<T>()
        var offset = 0
        var total = 0
        var pageNumber = 0
        var morePages = true

        while (morePages) {
            if (pageNumber >= MAX_PAGINATION_PAGES) {
                throw IllegalStateException("Spotify вернул слишком много страниц. Синхронизация остановлена.")
            }
            val path = apiPathWithQuery(
                endpoint,
                mapOf(
                    "limit" to pageSize.toString(),
                    "offset" to offset.toString(),
                    "market" to "from_token"
                )
            )

            var rateLimitRetries = 0
            val response = while (true) {
                val current = authenticatedApiRequest(
                    method = "GET",
                    path = path,
                    requiredScope = requiredScope,
                    scopeError = "Для чтения этой части библиотеки переподключи Spotify и выдай необходимые разрешения."
                )
                when (current.statusCode) {
                    200 -> break current
                    403 -> {
                        val reason = spotifyApiError(current.body)
                        throw IllegalStateException(
                            reason ?: "Spotify отказал в доступе к этому разделу библиотеки (HTTP 403)."
                        )
                    }
                    429 -> {
                        val reason = spotifyApiErrorReason(current.body)
                        if (reason == "QUOTA_EXCEEDED") {
                            throw IllegalStateException(
                                "Дневная квота Spotify для приложения исчерпана. Повтори синхронизацию позже."
                            )
                        }
                        if (rateLimitRetries >= MAX_RATE_LIMIT_RETRIES) {
                            throw IllegalStateException("Spotify временно ограничил запросы. Попробуй позже.")
                        }
                        val waitSeconds = (current.retryAfterSeconds ?: DEFAULT_RETRY_AFTER_SECONDS)
                            .coerceIn(1L, MAX_RETRY_AFTER_SECONDS)
                        rateLimitRetries += 1
                        delay(waitSeconds * 1_000L)
                    }
                    else -> throw IllegalStateException(
                        spotifyApiError(current.body)
                            ?: "Не удалось получить данные Spotify (HTTP ${current.statusCode})."
                    )
                }
            }

            val page = parsePage(response.body)
            val rawItemCount = runCatching {
                JSONObject(response.body).optJSONArray("items")?.length() ?: 0
            }.getOrDefault(0)
            total = page.total
            collected.addAll(page.items)
            withContext(Dispatchers.Main) {
                onProgress(collected.size, total)
            }
            pageNumber += 1

            morePages = page.next != null && rawItemCount > 0
            if (morePages) offset += rawItemCount
        }

        collected.distinctBy(stableKey)
    }

    private fun spotifyApiError(body: String): String? =
        runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message")
        }.getOrNull()?.takeIf(String::isNotBlank)

    private fun spotifyApiErrorReason(body: String): String? =
        runCatching {
            JSONObject(body).optJSONObject("error")?.optString("reason")
        }.getOrNull()?.takeIf(String::isNotBlank)

    /**
     * Searches Spotify catalog metadata through the official Web API.
     * The response contains track details and artwork, not a playable audio URL.
     * Search results stay in memory and are not copied into the local library.
     */
    suspend fun searchCatalogTracks(query: String): List<OnlineCatalogItem> = withContext(Dispatchers.IO) {
        val normalizedQuery = query.trim()
        require(normalizedQuery.isNotBlank()) { "Введи название композиции или исполнителя." }

        var token = tokenStore.load()
            ?: throw IllegalStateException("Сначала подключи Spotify в Настройках.")
        if (token.expiresAtEpochSeconds <= nowEpochSeconds() + TOKEN_REFRESH_SKEW_SECONDS) {
            token = refresh(token)
            tokenStore.save(token)
        }

        var response: SpotifyApiResponse? = null
        var refreshAttempted = false
        while (response == null) {
            val requestUri = Uri.parse(SEARCH_ENDPOINT).buildUpon()
                .appendQueryParameter("q", normalizedQuery)
                .appendQueryParameter("type", "track")
                .appendQueryParameter("limit", "20")
                .appendQueryParameter("market", "from_token")
                .build()
            val connection = (URL(requestUri.toString()).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = NETWORK_TIMEOUT_MS
                readTimeout = NETWORK_TIMEOUT_MS
                setRequestProperty("Authorization", "Bearer " + token.accessToken)
                setRequestProperty("Accept", "application/json")
            }
            val page = try {
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                SpotifyApiResponse(
                    statusCode = status,
                    body = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty(),
                    retryAfterSeconds = connection.getHeaderField("Retry-After")?.toLongOrNull()
                )
            } finally {
                connection.disconnect()
            }

            when (page.statusCode) {
                200 -> response = page
                401 -> {
                    if (refreshAttempted) {
                        throw IllegalStateException("Сессия Spotify устарела. Подключи аккаунт заново.")
                    }
                    token = refresh(token)
                    tokenStore.save(token)
                    refreshAttempted = true
                }
                403 -> throw IllegalStateException(
                    "Spotify отказал в поиске (403). Проверь доступ приложения в Spotify Developer Dashboard."
                )
                429 -> {
                    val waitSeconds = (page.retryAfterSeconds ?: DEFAULT_RETRY_AFTER_SECONDS)
                        .coerceIn(1L, MAX_RETRY_AFTER_SECONDS)
                    delay(waitSeconds * 1_000L)
                    throw IllegalStateException("Spotify временно ограничил запросы. Попробуй позже.")
                }
                else -> throw IllegalStateException("Spotify вернул HTTP ${page.statusCode} при поиске.")
            }
        }

        val tracks = JSONObject(response!!.body).optJSONObject("tracks")?.optJSONArray("items")
            ?: return@withContext emptyList()
        buildList {
            for (index in 0 until tracks.length()) {
                val track = tracks.optJSONObject(index) ?: continue
                val id = track.optString("id").takeIf { it.isNotBlank() } ?: continue
                val title = track.optString("name").takeIf { it.isNotBlank() } ?: continue
                val artistsArray = track.optJSONArray("artists")
                val artists = buildList {
                    if (artistsArray != null) {
                        for (artistIndex in 0 until artistsArray.length()) {
                            val name = artistsArray.optJSONObject(artistIndex)?.optString("name")
                            if (!name.isNullOrBlank()) add(name)
                        }
                    }
                }.joinToString(", ").ifBlank { "Неизвестный исполнитель" }
                val album = track.optJSONObject("album")
                val images = album?.optJSONArray("images")
                val artwork = images?.optJSONObject(0)?.optString("url")?.takeIf { it.isNotBlank() }
                val permalink = track.optJSONObject("external_urls")?.optString("spotify")
                    ?.takeIf { it.isNotBlank() }
                    ?: "https://open.spotify.com/track/$id"
                add(
                    OnlineCatalogItem(
                        source = CatalogSource.SPOTIFY,
                        kind = CatalogItemKind.TRACK,
                        id = id,
                        title = title,
                        creator = artists,
                        collection = album?.optString("name")?.takeIf { it.isNotBlank() },
                        artworkUrl = artwork,
                        durationMs = track.optLong("duration_ms").takeIf { it > 0L },
                        permalinkUrl = permalink,
                        playable = false,
                        attribution = "Spotify · каталог и сведения о треке"
                    )
                )
            }
        }
    }

    private fun requestSavedTracksPage(accessToken: String, offset: Int): SpotifyApiResponse {
        val requestUrl = "$SAVED_TRACKS_ENDPOINT?limit=$SAVED_TRACKS_PAGE_SIZE&offset=$offset&market=from_token"
        val connection = (URL(requestUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = NETWORK_TIMEOUT_MS
            readTimeout = NETWORK_TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer " + accessToken)
            setRequestProperty("Accept", "application/json")
        }

        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            return SpotifyApiResponse(
                statusCode = status,
                body = body,
                retryAfterSeconds = connection.getHeaderField("Retry-After")?.toLongOrNull()
            )
        } finally {
            connection.disconnect()
        }
    }

    fun disconnect() {
        tokenStore.clear()
    }

    private fun buildAuthorizationUri(challenge: String, state: String): Uri {
        return Uri.parse(AUTHORIZATION_ENDPOINT).buildUpon()
            .appendQueryParameter("client_id", CLIENT_ID)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("state", state)
            .appendQueryParameter("scope", REQUESTED_SCOPES)
            .build()
    }

    private fun requestToken(fields: Map<String, String>): SpotifyToken {
        val connection = (URL(TOKEN_ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = NETWORK_TIMEOUT_MS
            readTimeout = NETWORK_TIMEOUT_MS
            doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("Accept", "application/json")
        }

        try {
            val body = fields.entries.joinToString("&") {
                encode(it.key) + "=" + encode(it.value)
            }
            connection.outputStream.use { it.write(body.toByteArray(StandardCharsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val description = runCatching {
                    JSONObject(response).optString("error_description")
                }.getOrNull().orEmpty()
                throw IllegalStateException(
                    if (description.isNotBlank()) description else "Spotify token endpoint returned HTTP " + status
                )
            }

            val json = JSONObject(response)
            val access = json.optString("access_token")
            if (access.isBlank()) throw IllegalStateException("Spotify did not return an access token")
            return SpotifyToken(
                accessToken = access,
                refreshToken = json.optString("refresh_token"),
                expiresAtEpochSeconds = nowEpochSeconds() + json.optLong("expires_in", 3600L),
                scope = json.optString("scope")
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun refresh(previous: SpotifyToken): SpotifyToken {
        if (previous.refreshToken.isBlank()) {
            tokenStore.clear()
            throw IllegalStateException("Сессия Spotify истекла. Подключи аккаунт заново.")
        }
        val refreshed = requestToken(
            mapOf(
                "grant_type" to "refresh_token",
                "refresh_token" to previous.refreshToken,
                "client_id" to CLIENT_ID
            )
        )
        return refreshed.copy(
            refreshToken = refreshed.refreshToken.ifBlank { previous.refreshToken },
            scope = refreshed.scope.ifBlank { previous.scope }
        )
    }

    private fun fetchAccount(accessToken: String): SpotifyAccount {
        val connection = (URL(PROFILE_ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = NETWORK_TIMEOUT_MS
            readTimeout = NETWORK_TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer " + accessToken)
            setRequestProperty("Accept", "application/json")
        }

        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                throw IllegalStateException("Не удалось получить профиль Spotify (HTTP " + status + ")")
            }
            val json = JSONObject(response)
            val stableAccountId = json.optString("account_id").ifBlank { json.optString("id") }
            return SpotifyAccount(
                id = stableAccountId,
                displayName = json.optString("display_name").ifBlank { stableAccountId.ifBlank { "Spotify" } }
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun randomUrlSafe(byteCount: Int): String {
        val bytes = ByteArray(byteCount)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(
            bytes,
            Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        )
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun nowEpochSeconds(): Long = System.currentTimeMillis() / 1000L

    companion object {
        const val CLIENT_ID = "091170dba11548b6907eb4c21bae3a0a"
        const val REDIRECT_URI = "com.glitchik.app://spotify/callback"
        private const val NETWORK_TIMEOUT_MS = 20_000
        private const val TOKEN_REFRESH_SKEW_SECONDS = 60L
        private const val AUTHORIZATION_ENDPOINT = "https://accounts.spotify.com/authorize"
        private const val TOKEN_ENDPOINT = "https://accounts.spotify.com/api/token"
        private const val PROFILE_ENDPOINT = "https://api.spotify.com/v1/me"
        private const val SAVED_TRACKS_ENDPOINT = "https://api.spotify.com/v1/me/tracks"
        private const val SEARCH_ENDPOINT = "https://api.spotify.com/v1/search"
        private const val PLAYBACK_ENDPOINT = "https://api.spotify.com/v1/me/player/play"
        private const val SAVED_TRACKS_PAGE_SIZE = 50
        private const val MAX_RATE_LIMIT_RETRIES = 3
        private const val DEFAULT_RETRY_AFTER_SECONDS = 2L
        private const val MAX_RETRY_AFTER_SECONDS = 30L
        private const val REQUESTED_SCOPES = "user-read-private user-read-email user-library-read user-read-playback-state user-modify-playback-state"
    }
}

private class SpotifyTokenStore(context: Context) {
    private val preferences = context.getSharedPreferences("spotify_tokens", Context.MODE_PRIVATE)

    @Synchronized
    fun save(token: SpotifyToken) {
        saveEncrypted(
            PAYLOAD_KEY,
            JSONObject()
                .put("access_token", token.accessToken)
                .put("refresh_token", token.refreshToken)
                .put("expires_at", token.expiresAtEpochSeconds)
                .put("scope", token.scope)
        )
    }

    @Synchronized
    fun load(): SpotifyToken? {
        val json = loadEncrypted(PAYLOAD_KEY) ?: return null
        return runCatching {
            SpotifyToken(
                accessToken = json.optString("access_token"),
                refreshToken = json.optString("refresh_token"),
                expiresAtEpochSeconds = json.optLong("expires_at"),
                scope = json.optString("scope")
            ).takeIf { it.accessToken.isNotBlank() }
        }.getOrNull()
    }

    @Synchronized
    fun savePending(verifier: String, state: String, redirectUri: String) {
        saveEncrypted(
            PENDING_KEY,
            JSONObject()
                .put("verifier", verifier)
                .put("state", state)
                .put("redirect_uri", redirectUri)
        )
    }

    @Synchronized
    fun loadPending(): PendingSpotifyAuthorization? {
        val json = loadEncrypted(PENDING_KEY) ?: return null
        return runCatching {
            PendingSpotifyAuthorization(
                verifier = json.optString("verifier"),
                state = json.optString("state"),
                redirectUri = json.optString("redirect_uri")
            ).takeIf {
                it.verifier.isNotBlank() && it.state.isNotBlank() && it.redirectUri.isNotBlank()
            }
        }.getOrNull()
    }

    @Synchronized
    fun clearPending() {
        preferences.edit().remove(PENDING_KEY).commit()
    }

    @Synchronized
    fun clear() {
        preferences.edit().remove(PAYLOAD_KEY).apply()
    }

    private fun saveEncrypted(key: String, json: JSONObject) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val plainText = json.toString().toByteArray(StandardCharsets.UTF_8)
        val encrypted = cipher.doFinal(plainText)
        val payload = ByteArray(cipher.iv.size + encrypted.size)
        System.arraycopy(cipher.iv, 0, payload, 0, cipher.iv.size)
        System.arraycopy(encrypted, 0, payload, cipher.iv.size, encrypted.size)
        check(
            preferences.edit()
                .putString(key, Base64.encodeToString(payload, Base64.NO_WRAP))
                .commit()
        ) { "Не удалось сохранить защищённую OAuth-сессию Spotify." }
    }

    private fun loadEncrypted(key: String): JSONObject? {
        val encoded = preferences.getString(key, null) ?: return null
        return try {
            val payload = Base64.decode(encoded, Base64.NO_WRAP)
            val ivLength = 12
            require(payload.size > ivLength) { "Invalid encrypted Spotify payload" }
            val iv = payload.copyOfRange(0, ivLength)
            val encrypted = payload.copyOfRange(ivLength, payload.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            JSONObject(String(cipher.doFinal(encrypted), StandardCharsets.UTF_8))
        } catch (_: Exception) {
            preferences.edit().remove(key).commit()
            null
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val KEY_ALIAS = "glitchik.spotify.tokens.v1"
        const val PAYLOAD_KEY = "encrypted_token_bundle"
        const val PENDING_KEY = "encrypted_pending_authorization"
    }
}
