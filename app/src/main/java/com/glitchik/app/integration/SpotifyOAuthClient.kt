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
    val displayName: String,
    val email: String? = null
)

internal class SpotifyProfileFetchException(cause: Exception) : IllegalStateException(
    "Токен Spotify сохранён, но профиль не загрузился: ${cause.message ?: "ошибка API профиля"}",
    cause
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
            // Do not let an unsolicited callback invalidate the user's pending login.
            throw SecurityException("Проверка OAuth state не пройдена. Повтори вход в Spotify.")
        }

        val exchangedToken = requestToken(
            mapOf(
                "grant_type" to "authorization_code",
                "code" to code,
                "redirect_uri" to pending.redirectUri,
                "client_id" to CLIENT_ID,
                "code_verifier" to pending.verifier
            )
        )
        // OAuth 2.0 allows the token response to omit scope when it is identical
        // to the requested scope. Do not lose the granted permissions in that case.
        val token = exchangedToken.copy(
            scope = exchangedToken.scope.ifBlank { SPOTIFY_REQUESTED_SCOPES }
        )
        if (token.refreshToken.isBlank()) {
            throw IllegalStateException(
                "Spotify не вернул refresh token. Защищённое долговременное подключение не создано; повтори вход."
            )
        }
        tokenStore.save(token)
        tokenStore.clearPending()
        try {
            fetchAccount(token.accessToken)
        } catch (error: Exception) {
            throw SpotifyProfileFetchException(error)
        }
    }

    fun cancelPendingAuthorization() {
        tokenStore.clearPending()
    }

    suspend fun hasStoredAuthorization(): Boolean = withContext(Dispatchers.IO) {
        tokenStore.load() != null
    }

    suspend fun rejectAuthorizationError(returnedState: String) = withContext(Dispatchers.IO) {
        val pending = tokenStore.loadPending()
            ?: throw IllegalStateException("Нет ожидающего входа Spotify. Начни авторизацию заново.")
        if (!spotifyOAuthStateMatches(pending.state, returnedState)) {
            throw SecurityException("Spotify вернул ошибку с несовпадающим OAuth state. Ожидающий вход сохранён.")
        }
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

    suspend fun playTracks(trackUris: List<String>, deviceId: String? = null) = withContext(Dispatchers.IO) {
        require(trackUris.isNotEmpty() && trackUris.size <= 100) { "Можно запустить от 1 до 100 треков за один запрос." }
        require(trackUris.all { it.matches(Regex("^spotify:track:[A-Za-z0-9]{10,32}$")) }) {
            "Список содержит некорректный Spotify track URI."
        }
        val bodyUris = org.json.JSONArray().apply { trackUris.forEach { put(it) } }
        val response = authenticatedApiRequest(
            method = "PUT",
            path = apiPathWithQuery("/me/player/play", mapOf("device_id" to deviceId)),
            body = JSONObject().put("uris", bodyUris).toString(),
            requiredScope = "user-modify-playback-state",
            scopeError = "Для запуска музыки переподключи Spotify и разреши управление воспроизведением."
        )
        ensurePlaybackCommandSucceeded(response, "воспроизведение очереди Spotify")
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
        scopeError: String,
        accessTokenOverride: String? = null
    ): SpotifyApiResponse {
        var token = tokenStore.load()
            ?: throw IllegalStateException("Сначала подключи аккаунт Spotify.")
        if (!accessTokenOverride.isNullOrBlank()) token = token.copy(accessToken = accessTokenOverride)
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
     * Results are parsed from the real API and may be persisted as metadata
     * by ProviderLibraryStore; audio bytes are never stored.
     */
    suspend fun getRecentlyPlayed(limit: Int = 50): List<SpotifyRecentlyPlayedTrack> = withContext(Dispatchers.IO) {
        require(limit in 1..50) { "Лимит истории Spotify должен быть от 1 до 50." }
        var rateLimitRetries = 0
        var successfulResponse: SpotifyApiResponse? = null
        while (successfulResponse == null) {
            val response = authenticatedApiRequest(
                method = "GET",
                path = apiPathWithQuery(
                    "/me/player/recently-played",
                    mapOf("limit" to limit.toString())
                ),
                requiredScope = "user-read-recently-played",
                scopeError = "Для истории прослушивания переподключи Spotify и разреши чтение недавно воспроизведённых треков."
            )
            when (response.statusCode) {
                200 -> successfulResponse = response
                403 -> throw IllegalStateException(
                    spotifyApiError(response.body) ?: "Spotify не разрешил читать историю прослушивания (403)."
                )
                429 -> {
                    if (spotifyIsQuotaExceeded(response.body)) {
                        throw IllegalStateException(
                            "История Spotify временно недоступна: квота приложения исчерпана. Повтори попытку позже."
                        )
                    }
                    if (rateLimitRetries >= MAX_RATE_LIMIT_RETRIES) {
                        throw IllegalStateException(
                            "Spotify продолжает ограничивать запросы. Подожди и повтори поиск позже."
                        )
                    }
                    val waitSeconds = spotifyAutomaticRetryDelaySeconds(response.retryAfterSeconds)
                        ?: throw IllegalStateException(
                            "Spotify просит подождать ${response.retryAfterSeconds} сек. Повтори поиск позже."
                        )
                    rateLimitRetries += 1
                    delay(waitSeconds * 1_000L)
                }
                else -> throw IllegalStateException(
                    spotifyApiError(response.body) ?: "Не удалось получить историю Spotify (HTTP ${response.statusCode})."
                )
            }
        }
        SpotifyLibraryParser.parseRecentlyPlayed(requireNotNull(successfulResponse).body)
    }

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

    /** Loads the current user's top tracks for a Spotify-supported affinity window. */
    suspend fun getTopTracks(
        timeRange: String = "medium_term",
        limit: Int = 20
    ): List<SpotifyPlaylistTrack> = withContext(Dispatchers.IO) {
        require(timeRange in setOf("short_term", "medium_term", "long_term")) {
            "Неизвестный период Top Tracks Spotify."
        }
        require(limit in 1..50) { "Лимит Top Tracks должен быть от 1 до 50." }
        val response = authenticatedApiRequest(
            method = "GET",
            path = apiPathWithQuery(
                "/me/top/tracks",
                mapOf("time_range" to timeRange, "limit" to limit.toString())
            ),
            requiredScope = "user-top-read",
            scopeError = "Для Top Tracks переподключи Spotify и разреши чтение персональных рекомендаций."
        )
        when (response.statusCode) {
            in 200..299 -> SpotifyLibraryParser.parseTopTracks(response.body)
            403 -> throw IllegalStateException(
                spotifyApiError(response.body)
                    ?: "Spotify не разрешил читать Top Tracks. Проверь доступ приложения и разрешение user-top-read."
            )
            429 -> throw IllegalStateException(
                if (spotifyIsQuotaExceeded(response.body)) {
                    "Квота Spotify для приложения исчерпана. Повтори загрузку Top Tracks позже."
                } else {
                    "Spotify ограничил частоту запросов Top Tracks. Повтори позже."
                }
            )
            else -> throw IllegalStateException(
                spotifyApiError(response.body) ?: "Не удалось получить Top Tracks (HTTP ${response.statusCode})."
            )
        }
    }

    /** Creates a playlist owned by the signed-in Spotify user. */
    suspend fun createPlaylist(
        name: String,
        description: String = "",
        isPublic: Boolean = false
    ): SpotifyUserPlaylist = withContext(Dispatchers.IO) {
        val normalizedName = name.trim()
        val normalizedDescription = description.trim()
        require(normalizedName.isNotBlank()) { "Укажи название плейлиста." }
        require(normalizedName.length <= 100) { "Название плейлиста не должно превышать 100 символов." }
        require(normalizedDescription.length <= 300) { "Описание плейлиста не должно превышать 300 символов." }

        val requiredScope = if (isPublic) "playlist-modify-public" else "playlist-modify-private"
        val response = authenticatedApiRequest(
            method = "POST",
            path = "/me/playlists",
            body = JSONObject()
                .put("name", normalizedName)
                .put("description", normalizedDescription)
                .put("public", isPublic)
                .put("collaborative", false)
                .toString(),
            requiredScope = requiredScope,
            scopeError = "Для создания плейлиста переподключи Spotify и разреши управление ${if (isPublic) "публичными" else "приватными"} плейлистами."
        )
        if (response.statusCode !in 200..299) {
            throw spotifyPlaylistMutationError(response, "создать плейлист")
        }
        SpotifyLibraryParser.parseCreatedPlaylist(response.body)
            ?: throw IllegalStateException("Spotify создал плейлист, но вернул неполные данные.")
    }

    /** Adds Spotify tracks to a playlist using the current /items endpoint. */
    suspend fun addTracksToPlaylist(
        playlistId: String,
        trackUris: List<String>,
        isPublic: Boolean
    ) = withContext(Dispatchers.IO) {
        require(playlistId.matches(Regex("^[A-Za-z0-9]{10,64}$"))) {
            "Некорректный ID плейлиста Spotify."
        }
        require(trackUris.isNotEmpty() && trackUris.size <= 100) {
            "За один запрос можно добавить от 1 до 100 треков."
        }
        require(trackUris.all { it.matches(Regex("^spotify:track:[A-Za-z0-9]{10,64}$")) }) {
            "Список содержит ссылку, которая не является Spotify-треком."
        }

        val requiredScope = if (isPublic) "playlist-modify-public" else "playlist-modify-private"
        val response = authenticatedApiRequest(
            method = "POST",
            path = "/playlists/$playlistId/items",
            body = JSONObject()
                .put("uris", org.json.JSONArray().apply { trackUris.forEach { put(it) } })
                .toString(),
            requiredScope = requiredScope,
            scopeError = "Для добавления треков переподключи Spotify и разреши управление плейлистами."
        )
        if (response.statusCode !in 200..299) {
            throw spotifyPlaylistMutationError(response, "добавить треки")
        }
    }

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
                    "offset" to offset.toString()
                )
            )

            var rateLimitRetries = 0
            var pageResponse: SpotifyApiResponse? = null
            while (pageResponse == null) {
                val current = authenticatedApiRequest(
                    method = "GET",
                    path = path,
                    requiredScope = requiredScope,
                    scopeError = "Для чтения этой части библиотеки переподключи Spotify и выдай необходимые разрешения."
                )
                when (current.statusCode) {
                    200 -> pageResponse = current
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

            val successfulPageResponse = requireNotNull(pageResponse)
            val page = parsePage(successfulPageResponse.body)
            val rawItemCount = runCatching {
                JSONObject(successfulPageResponse.body).optJSONArray("items")?.length() ?: 0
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

        val path = apiPathWithQuery(
            "/search",
            mapOf(
                "q" to normalizedQuery,
                "type" to "track",
                "limit" to "20"
            )
        )
        var rateLimitRetries = 0
        var response: SpotifyApiResponse? = null
        while (response == null) {
            val current = authenticatedApiRequest(
                method = "GET",
                path = path,
                requiredScope = "user-read-private",
                scopeError = "Для поиска переподключи аккаунт Spotify и разреши чтение профиля."
            )
            when (current.statusCode) {
                200 -> response = current
                403 -> throw IllegalStateException(
                    spotifyApiError(current.body)
                        ?: "Spotify отказал в поиске (403). Проверь доступ приложения в Spotify Developer Dashboard."
                )
                429 -> {
                    if (rateLimitRetries >= MAX_RATE_LIMIT_RETRIES) {
                        throw IllegalStateException("Spotify временно ограничил поиск. Попробуй позже.")
                    }
                    val waitSeconds = (current.retryAfterSeconds ?: DEFAULT_RETRY_AFTER_SECONDS)
                        .coerceIn(1L, MAX_RETRY_AFTER_SECONDS)
                    rateLimitRetries += 1
                    delay(waitSeconds * 1_000L)
                }
                else -> throw IllegalStateException(
                    spotifyApiError(current.body)
                        ?: "Spotify вернул HTTP ${current.statusCode} при поиске."
                )
            }
        }

        val successfulResponse = requireNotNull(response)
        val tracks = JSONObject(successfulResponse.body).optJSONObject("tracks")?.optJSONArray("items")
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
                }.joinToString(", ")
                val album = track.optJSONObject("album")
                val images = album?.optJSONArray("images")
                val artwork = images?.optJSONObject(0)?.optString("url")?.takeIf { it.startsWith("https://") }
                val permalink = track.optJSONObject("external_urls")?.optString("spotify")
                    ?.takeIf { it.startsWith("https://open.spotify.com/") }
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
                        playable = track.optBoolean("is_playable", true),
                        attribution = "Spotify · каталог и сведения о треке"
                    )
                )
            }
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
            .appendQueryParameter("scope", SPOTIFY_REQUESTED_SCOPES)
            .build()
    }

    private fun requestToken(fields: Map<String, String>): SpotifyToken {
        val body = fields.entries.joinToString("&") {
            encode(it.key) + "=" + encode(it.value)
        }
        val response = executeHttp(
            method = "POST",
            url = TOKEN_ENDPOINT,
            headers = mapOf(
                "Content-Type" to "application/x-www-form-urlencoded",
                "Accept" to "application/json"
            ),
            body = body
        )
        if (response.statusCode !in 200..299) {
            val error = runCatching { JSONObject(response.body) }.getOrNull()
            val description = error?.optString("error_description")
                ?.takeIf(String::isNotBlank)
                ?: error?.optString("error")?.takeIf(String::isNotBlank)
                ?: "Spotify token endpoint returned HTTP ${response.statusCode}"
            throw IllegalStateException(description)
        }

        val json = JSONObject(response.body)
        val access = json.optString("access_token")
        if (access.isBlank()) throw IllegalStateException("Spotify не вернул access token.")
        return SpotifyToken(
            accessToken = access,
            refreshToken = json.optString("refresh_token"),
            expiresAtEpochSeconds = nowEpochSeconds() + json.optLong("expires_in", 3600L),
            scope = json.optString("scope")
        )
    }

    private fun refresh(previous: SpotifyToken): SpotifyToken = synchronized(TOKEN_REFRESH_LOCK) {
        // Several API calls can receive 401 at the same time. Reuse a token
        // another request has already refreshed instead of rotating twice.
        val latest = tokenStore.load() ?: previous
        if (
            latest.accessToken != previous.accessToken &&
            latest.expiresAtEpochSeconds > nowEpochSeconds() + TOKEN_REFRESH_SKEW_SECONDS
        ) {
            return@synchronized latest
        }
        if (latest.refreshToken.isBlank()) {
            throw IllegalStateException("В сохранённой сессии Spotify отсутствует refresh token. Данные не удалены; подключи аккаунт заново.")
        }
        val response = requestToken(
            mapOf(
                "grant_type" to "refresh_token",
                "refresh_token" to latest.refreshToken,
                "client_id" to CLIENT_ID
            )
        )
        val refreshed = response.copy(
            refreshToken = response.refreshToken.ifBlank { latest.refreshToken },
            scope = response.scope.ifBlank { latest.scope }
        )
        tokenStore.save(refreshed)
        refreshed
    }

    private fun fetchAccount(accessToken: String): SpotifyAccount {
        val response = authenticatedApiRequest(
            method = "GET",
            path = PROFILE_PATH,
            requiredScope = "user-read-private",
            scopeError = "Для чтения профиля переподключи Spotify и разреши чтение профиля.",
            accessTokenOverride = accessToken
        )
        if (response.statusCode !in 200..299) {
            throw IllegalStateException(
                spotifyApiError(response.body)
                    ?: "Не удалось получить профиль Spotify (HTTP ${response.statusCode})."
            )
        }
        val json = JSONObject(response.body)
        val accountId = json.optString("id")
        if (accountId.isBlank()) throw IllegalStateException("Spotify вернул профиль без ID.")
        return SpotifyAccount(
            id = accountId,
            displayName = json.optString("display_name").ifBlank { accountId },
            email = json.optString("email").takeIf { it.isNotBlank() && it != "null" }
        )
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
        private const val API_BASE_URL = "https://api.spotify.com/v1"
        private const val PROFILE_PATH = "/me"
        private const val MAX_SEEK_POSITION_MS = 86_400_000L
        private const val MAX_PAGINATION_PAGES = 2_000
        private const val TOKEN_REFRESH_SKEW_SECONDS = 60L
        private const val AUTHORIZATION_ENDPOINT = "https://accounts.spotify.com/authorize"
        private const val TOKEN_ENDPOINT = "https://accounts.spotify.com/api/token"
        private const val SAVED_TRACKS_PAGE_SIZE = 50
        private const val MAX_RATE_LIMIT_RETRIES = 3
        private const val DEFAULT_RETRY_AFTER_SECONDS = 2L
        private const val MAX_RETRY_AFTER_SECONDS = 30L
        private val TOKEN_REFRESH_LOCK = Any()

    }
}

private const val DEFAULT_HISTORY_RETRY_AFTER_SECONDS = 2L
private const val MAX_HISTORY_AUTOMATIC_RETRY_AFTER_SECONDS = 30L

/**
 * Returns a short retry delay suitable for an interactive screen.
 * A long server-provided Retry-After is surfaced to the user instead of
 * suspending the screen for minutes or hours.
 */
private fun spotifyPlaylistMutationError(
    response: SpotifyApiResponse,
    action: String
): IllegalStateException {
    val detail = runCatching {
        JSONObject(response.body).optJSONObject("error")?.optString("message")
    }.getOrNull()?.takeIf(String::isNotBlank)

    return when (response.statusCode) {
        403 -> IllegalStateException(
            detail ?: "Spotify отказал в операции «$action». Проверь разрешения аккаунта и доступ приложения."
        )
        429 -> IllegalStateException(
            if (spotifyIsQuotaExceeded(response.body)) {
                "Квота Spotify исчерпана. Повтори операцию позже."
            } else {
                "Spotify временно ограничил запросы. Повтори операцию позже."
            }
        )
        else -> IllegalStateException(
            detail ?: "Не удалось выполнить операцию «$action» (HTTP ${response.statusCode})."
        )
    }
}

internal fun spotifyAutomaticRetryDelaySeconds(retryAfterSeconds: Long?): Long? =
    (retryAfterSeconds ?: DEFAULT_HISTORY_RETRY_AFTER_SECONDS)
        .takeIf { it <= MAX_HISTORY_AUTOMATIC_RETRY_AFTER_SECONDS }
        ?.coerceAtLeast(1L)

internal fun spotifyIsQuotaExceeded(responseBody: String): Boolean = runCatching {
    val json = JSONObject(responseBody)
    val nestedReason = json.optJSONObject("error")?.optString("reason")
    val topLevelReason = json.optString("reason")
    nestedReason == "QUOTA_EXCEEDED" || topLevelReason == "QUOTA_EXCEEDED"
}.getOrDefault(false)

internal const val SPOTIFY_REQUESTED_SCOPES =
    "user-read-private user-read-email user-library-read playlist-read-private " +
        "playlist-read-collaborative playlist-modify-private playlist-modify-public " +
        "user-read-playback-state user-modify-playback-state user-read-recently-played user-top-read"

internal val SPOTIFY_REQUIRED_SCOPES: Set<String> = setOf(
    "user-read-private",
    "user-read-email",
    "user-library-read",
    "playlist-read-private",
    "playlist-read-collaborative",
    "playlist-modify-private",
    "playlist-modify-public",
    "user-read-playback-state",
    "user-modify-playback-state",
    "user-read-recently-played",
    "user-top-read"
)

internal fun spotifyMissingRequiredScopes(grantedScope: String): Set<String> {
    val granted = grantedScope.split(Regex("\\s+")).filter(String::isNotBlank).toSet()
    return SPOTIFY_REQUIRED_SCOPES - granted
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
        val token = SpotifyToken(
            accessToken = json.optString("access_token"),
            refreshToken = json.optString("refresh_token"),
            expiresAtEpochSeconds = json.optLong("expires_at"),
            scope = json.optString("scope")
        )
        if (token.accessToken.isBlank()) {
            throw IllegalStateException("Сохранённая сессия Spotify не содержит access token. Запись сохранена; подключи аккаунт заново.")
        }
        return token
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
        val pending = PendingSpotifyAuthorization(
            verifier = json.optString("verifier"),
            state = json.optString("state"),
            redirectUri = json.optString("redirect_uri")
        )
        if (pending.verifier.isBlank() || pending.state.isBlank() || pending.redirectUri.isBlank()) {
            throw IllegalStateException("Сохранённые данные входа Spotify повреждены. Запись сохранена; начни вход заново.")
        }
        return pending
    }

    @Synchronized
    fun clearPending() {
        preferences.edit().remove(PENDING_KEY).commit()
    }

    @Synchronized
    fun clear() {
        preferences.edit()
            .remove(PAYLOAD_KEY)
            .remove(PENDING_KEY)
            .commit()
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
        } catch (error: Exception) {
            throw IllegalStateException(
                "Не удалось расшифровать сохранённые данные Spotify через Android Keystore. Запись не удалена; проверь состояние хранилища устройства или подключи аккаунт заново.",
                error
            )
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
