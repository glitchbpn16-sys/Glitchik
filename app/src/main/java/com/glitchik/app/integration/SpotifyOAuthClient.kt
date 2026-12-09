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
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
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

data class SpotifySavedTrack(
    val id: String,
    val title: String,
    val artists: String,
    val album: String,
    val spotifyUrl: String,
    val addedAt: String?
)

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

/**
 * Spotify Web API connection for Android public clients.
 *
 * Authorization uses Authorization Code + PKCE. No client secret is stored
 * in the APK. The redirect URI intentionally matches the loopback URI
 * currently registered for this app in Spotify Developer Dashboard.
 */
class SpotifyOAuthClient(context: Context) {
    private val appContext = context.applicationContext
    private val tokenStore = SpotifyTokenStore(appContext)

    suspend fun connect(activity: Activity): SpotifyAccount = withContext(Dispatchers.IO) {
        val verifier = randomUrlSafe(32)
        val challenge = Base64.encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(StandardCharsets.UTF_8)),
            Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        )
        val state = randomUrlSafe(24)

        ServerSocket().use { server ->
            server.reuseAddress = false
            server.bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), LOOPBACK_PORT))
            server.soTimeout = CALLBACK_TIMEOUT_MS

            val authorizationUri = buildAuthorizationUri(challenge, state)
            withContext(Dispatchers.Main) {
                activity.startActivity(Intent(Intent.ACTION_VIEW, authorizationUri))
            }

            val authorizationCode = awaitAuthorizationCode(server, state)
            val token = requestToken(
                mapOf(
                    "grant_type" to "authorization_code",
                    "code" to authorizationCode,
                    "redirect_uri" to REDIRECT_URI,
                    "client_id" to CLIENT_ID,
                    "code_verifier" to verifier
                )
            )
            tokenStore.save(token)
            fetchAccount(token.accessToken)
        }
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
    suspend fun playTrack(trackUri: String) = withContext(Dispatchers.IO) {
        require(trackUri.matches(Regex("^spotify:track:[A-Za-z0-9]{10,32}$"))) {
            "Некорректный Spotify track URI."
        }

        var token = tokenStore.load()
            ?: throw IllegalStateException("Сначала подключи аккаунт Spotify.")

        if (token.expiresAtEpochSeconds <= nowEpochSeconds() + TOKEN_REFRESH_SKEW_SECONDS) {
            token = refresh(token)
            tokenStore.save(token)
        }

        fun hasPlaybackScope(value: SpotifyToken): Boolean =
            value.scope.split(Regex("\\s+")).contains("user-modify-playback-state")

        if (!hasPlaybackScope(token)) {
            throw IllegalStateException(
                "Для управления Spotify нужно повторно подключить аккаунт и выдать разрешение управления воспроизведением."
            )
        }

        fun sendPlayRequest(accessToken: String): Pair<Int, String> {
            val connection = (URL(PLAYBACK_ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                connectTimeout = NETWORK_TIMEOUT_MS
                readTimeout = NETWORK_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Content-Type", "application/json")
            }
            try {
                val body = JSONObject()
                    .put("uris", org.json.JSONArray().put(trackUri))
                    .toString()
                connection.outputStream.use { it.write(body.toByteArray(StandardCharsets.UTF_8)) }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val response = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
                return status to response
            } finally {
                connection.disconnect()
            }
        }

        var response = sendPlayRequest(token.accessToken)
        if (response.first == 401) {
            token = refresh(token)
            tokenStore.save(token)
            if (!hasPlaybackScope(token)) {
                throw IllegalStateException("Spotify не выдал разрешение на управление воспроизведением. Подключи аккаунт заново.")
            }
            response = sendPlayRequest(token.accessToken)
        }

        when {
            response.first in 200..299 -> Unit
            response.first == 404 -> throw IllegalStateException(
                "Spotify не нашёл активное устройство. Запусти Spotify на телефоне или выбери активное Spotify Connect-устройство."
            )
            response.first == 403 -> throw IllegalStateException(
                "Spotify запретил запуск на этом устройстве. Проверь Premium-доступ и разрешения аккаунта."
            )
            else -> {
                val detail = runCatching {
                    JSONObject(response.second).optJSONObject("error")?.optString("message")
                }.getOrNull()?.takeIf(String::isNotBlank)
                throw IllegalStateException(detail ?: "Spotify не принял команду воспроизведения (HTTP ${response.first}).")
            }
        }
    }

    suspend fun pausePlayback() = sendPlaybackCommand("PUT", "/pause")

    suspend fun resumePlayback() = sendPlaybackCommand("PUT", "/play")

    suspend fun skipToNext() = sendPlaybackCommand("POST", "/next")

    suspend fun skipToPrevious() = sendPlaybackCommand("POST", "/previous")

    /**
     * Controls the official Spotify Connect player. Audio remains in Spotify;
     * Glitchik sends only documented playback commands.
     */
    private suspend fun sendPlaybackCommand(method: String, suffix: String) = withContext(Dispatchers.IO) {
        var token = tokenStore.load()
            ?: throw IllegalStateException("Сначала подключи аккаунт Spotify.")
        if (token.expiresAtEpochSeconds <= nowEpochSeconds() + TOKEN_REFRESH_SKEW_SECONDS) {
            token = refresh(token)
            tokenStore.save(token)
        }
        if (!token.scope.split(Regex("\\s+")).contains("user-modify-playback-state")) {
            throw IllegalStateException("Для управления Spotify переподключи аккаунт и разреши управление воспроизведением.")
        }

        fun request(accessToken: String): Pair<Int, String> {
            val connection = (URL("https://api.spotify.com/v1/me/player$suffix").openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = NETWORK_TIMEOUT_MS
                readTimeout = NETWORK_TIMEOUT_MS
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Content-Type", "application/json")
                if (method == "PUT" && suffix == "/play") doOutput = true
            }
            return try {
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                status to (stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty())
            } finally {
                connection.disconnect()
            }
        }

        var response = request(token.accessToken)
        if (response.first == 401) {
            token = refresh(token)
            tokenStore.save(token)
            response = request(token.accessToken)
        }
        when {
            response.first in 200..299 -> Unit
            response.first == 404 -> throw IllegalStateException("В Spotify нет активного Connect-устройства. Сначала запусти Spotify.")
            response.first == 403 -> throw IllegalStateException("Spotify отказал в команде. Проверь Premium и разрешения аккаунта.")
            else -> {
                val detail = runCatching {
                    JSONObject(response.second).optJSONObject("error")?.optString("message")
                }.getOrNull()?.takeIf(String::isNotBlank)
                throw IllegalStateException(detail ?: "Команда Spotify не выполнена (HTTP " + response.first + ").")
            }
        }
    }

    /**
     * Loads the current user's saved tracks through the official Spotify Web API.
     * Results stay in memory at the UI layer; they are not written to a local
     * catalogue or retained across app launches.
     */
    suspend fun getSavedTracks(
        onProgress: (loaded: Int, total: Int) -> Unit
    ): List<SpotifySavedTrack> = withContext(Dispatchers.IO) {
        var token = tokenStore.load()
            ?: throw IllegalStateException("Сначала подключи аккаунт Spotify.")
        if (token.expiresAtEpochSeconds <= nowEpochSeconds() + TOKEN_REFRESH_SKEW_SECONDS) {
            token = refresh(token)
            tokenStore.save(token)
        }

        val result = mutableListOf<SpotifySavedTrack>()
        var offset = 0
        var reportedTotal = 0
        var hasNextPage = true

        while (hasNextPage) {
            var unauthorizedRetried = false
            var rateLimitRetries = 0
            var pageResponse: SpotifyApiResponse? = null
            while (pageResponse == null) {
                val response = requestSavedTracksPage(token.accessToken, offset)
                when (response.statusCode) {
                    200 -> pageResponse = response
                    401 -> {
                        if (unauthorizedRetried) {
                            throw IllegalStateException("Сессия Spotify недействительна. Подключи аккаунт заново.")
                        }
                        token = refresh(token)
                        tokenStore.save(token)
                        unauthorizedRetried = true
                    }
                    403 -> throw IllegalStateException(
                        "Spotify отклонил чтение медиатеки (403). Проверь доступ приложения в Spotify Developer Dashboard и повтори вход."
                    )
                    429 -> {
                        val errorReason = runCatching {
                            JSONObject(response.body)
                                .optJSONObject("error")
                                ?.optString("reason")
                                .orEmpty()
                        }.getOrDefault("")
                        if (errorReason == "QUOTA_EXCEEDED") {
                            throw IllegalStateException(
                                "Дневная квота Spotify для приложения исчерпана. Повтори синхронизацию позже."
                            )
                        }
                        if (rateLimitRetries >= MAX_RATE_LIMIT_RETRIES) {
                            throw IllegalStateException("Spotify временно ограничил запросы. Попробуй позже.")
                        }
                        val waitSeconds = (response.retryAfterSeconds ?: DEFAULT_RETRY_AFTER_SECONDS)
                            .coerceIn(1L, MAX_RETRY_AFTER_SECONDS)
                        rateLimitRetries += 1
                        delay(waitSeconds * 1_000L)
                    }
                    else -> throw IllegalStateException(
                        "Не удалось получить сохранённые треки Spotify (HTTP ${response.statusCode})."
                    )
                }
            }

            val page = pageResponse ?: throw IllegalStateException("Spotify вернул пустой ответ.")
            val json = JSONObject(page.body)
            val items = json.optJSONArray("items") ?: org.json.JSONArray()
            reportedTotal = json.optInt("total", offset + items.length())

            for (index in 0 until items.length()) {
                val wrapper = items.optJSONObject(index) ?: continue
                val track = wrapper.optJSONObject("track") ?: continue
                val id = track.optString("id").takeIf { it.isNotBlank() } ?: continue
                val title = track.optString("name").takeIf { it.isNotBlank() } ?: continue
                val artistArray = track.optJSONArray("artists")
                val artists = (0 until (artistArray?.length() ?: 0))
                    .mapNotNull { artistArray?.optJSONObject(it)?.optString("name") }
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
                    .ifBlank { "Неизвестный исполнитель" }
                val album = track.optJSONObject("album")?.optString("name").orEmpty()
                val addedAt = wrapper.optString("added_at").takeIf { it.isNotBlank() }
                val externalUrl = track.optJSONObject("external_urls")
                    ?.optString("spotify")
                    ?.takeIf { it.startsWith("https://open.spotify.com/") }
                    ?: "https://open.spotify.com/track/$id"

                result += SpotifySavedTrack(
                    id = id,
                    title = title,
                    artists = artists,
                    album = album,
                    spotifyUrl = externalUrl,
                    addedAt = addedAt
                )
            }

            offset += items.length()
            val next = json.optString("next").takeIf { it.isNotBlank() && it != "null" }
            hasNextPage = next != null && items.length() > 0

            withContext(Dispatchers.Main) {
                onProgress(result.size, reportedTotal)
            }
        }

        result.distinctBy { it.id }
    }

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

    private fun awaitAuthorizationCode(server: ServerSocket, expectedState: String): String {
        while (true) {
            val socket = server.accept()
            val authorizationCode = socket.use { connection ->
                connection.soTimeout = 10_000
                val reader = BufferedReader(InputStreamReader(connection.getInputStream(), StandardCharsets.US_ASCII))
                val requestLine = reader.readLine().orEmpty()
                var header = reader.readLine()
                while (!header.isNullOrEmpty()) {
                    header = reader.readLine()
                }

                val parts = requestLine.split(" ", limit = 3)
                if (parts.size < 2 || parts[0] != "GET") {
                    respond(connection, 405, "Метод не поддерживается", false)
                    null
                } else {
                    val callback = Uri.parse("http://127.0.0.1:" + LOOPBACK_PORT + parts[1])
                    if (callback.path != CALLBACK_PATH) {
                        respond(connection, 404, "Адрес не найден", false)
                        null
                    } else {
                        val returnedState = callback.getQueryParameter("state")
                        if (returnedState.isNullOrBlank() || returnedState != expectedState) {
                            respond(connection, 400, "Проверка безопасности не пройдена. Вернись в Глитчик и попробуй снова.", false)
                            throw SecurityException("Spotify authorization state did not match")
                        }

                        val error = callback.getQueryParameter("error")
                        if (!error.isNullOrBlank()) {
                            respond(connection, 400, "Вход в Spotify отменён или отклонён. Вернись в Глитчик.", false)
                            throw IllegalStateException("Spotify authorization was denied")
                        }

                        val code = callback.getQueryParameter("code")
                        if (code.isNullOrBlank()) {
                            respond(connection, 400, "Spotify не вернул код авторизации. Попробуй ещё раз.", false)
                            throw IllegalStateException("Spotify authorization code was missing")
                        }

                        respond(connection, 200, "Spotify подключён. Можно вернуться в приложение.", true)
                        code
                    }
                }
            }
            if (!authorizationCode.isNullOrBlank()) return authorizationCode
        }
    }

    private fun respond(socket: Socket, status: Int, message: String, success: Boolean) {
        val title = if (success) "Готово" else "Не удалось завершить вход"
        val body = (
            "<!doctype html><html lang=\"ru\"><meta charset=\"utf-8\">" +
                "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">" +
                "<title>" + title + "</title><body style=\"font:16px sans-serif;padding:32px;background:#111;color:#fff\">" +
                "<h2>" + title + "</h2><p>" + message + "</p><p>Окно можно закрыть.</p></body></html>"
            ).toByteArray(StandardCharsets.UTF_8)
        val reason = if (status == 200) "OK" else "Error"
        val header = (
            "HTTP/1.1 " + status + " " + reason + "\r\n" +
                "Content-Type: text/html; charset=utf-8\r\n" +
                "Content-Length: " + body.size + "\r\n" +
                "Cache-Control: no-store\r\n" +
                "Connection: close\r\n\r\n"
            ).toByteArray(StandardCharsets.US_ASCII)
        socket.getOutputStream().use { output ->
            output.write(header)
            output.write(body)
            output.flush()
        }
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
        const val REDIRECT_URI = "http://127.0.0.1:5588/login"
        private const val CALLBACK_PATH = "/login"
        private const val LOOPBACK_PORT = 5588
        private const val CALLBACK_TIMEOUT_MS = 180_000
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
        private const val REQUESTED_SCOPES = "user-read-private user-read-email user-library-read user-modify-playback-state"
    }
}

private class SpotifyTokenStore(context: Context) {
    private val preferences = context.getSharedPreferences("spotify_tokens", Context.MODE_PRIVATE)

    @Synchronized
    fun save(token: SpotifyToken) {
        val json = JSONObject()
            .put("access_token", token.accessToken)
            .put("refresh_token", token.refreshToken)
            .put("expires_at", token.expiresAtEpochSeconds)
            .put("scope", token.scope)
            .toString()
            .toByteArray(StandardCharsets.UTF_8)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(json)
        val payload = ByteArray(cipher.iv.size + encrypted.size)
        System.arraycopy(cipher.iv, 0, payload, 0, cipher.iv.size)
        System.arraycopy(encrypted, 0, payload, cipher.iv.size, encrypted.size)
        preferences.edit()
            .putString(PAYLOAD_KEY, Base64.encodeToString(payload, Base64.NO_WRAP))
            .apply()
    }

    @Synchronized
    fun load(): SpotifyToken? {
        val encoded = preferences.getString(PAYLOAD_KEY, null) ?: return null
        return try {
            val payload = Base64.decode(encoded, Base64.NO_WRAP)
            val ivLength = 12
            if (payload.size <= ivLength) throw IllegalStateException("Invalid encrypted token payload")
            val iv = payload.copyOfRange(0, ivLength)
            val encrypted = payload.copyOfRange(ivLength, payload.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            val json = JSONObject(String(cipher.doFinal(encrypted), StandardCharsets.UTF_8))
            SpotifyToken(
                accessToken = json.optString("access_token"),
                refreshToken = json.optString("refresh_token"),
                expiresAtEpochSeconds = json.optLong("expires_at"),
                scope = json.optString("scope")
            ).takeIf { it.accessToken.isNotBlank() }
        } catch (_: Exception) {
            clear()
            null
        }
    }

    @Synchronized
    fun clear() {
        preferences.edit().remove(PAYLOAD_KEY).apply()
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
    }
}
