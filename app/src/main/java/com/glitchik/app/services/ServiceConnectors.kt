package com.glitchik.app.services

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.glitchik.app.network.readUtf8Limited
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.URL
import java.net.URLEncoder
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.Executors
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val MAX_API_RESPONSE_BYTES = 2 * 1024 * 1024

/**
 * Encrypted local token storage. OAuth tokens are encrypted with an AES/GCM key
 * held by Android Keystore; only ciphertext is written to SharedPreferences.
 */
class OAuthTokenVault(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("glitchik_oauth_vault", Context.MODE_PRIVATE)

    fun save(provider: String, payload: JSONObject) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(payload.toString().toByteArray(Charsets.UTF_8))
        val combined = cipher.iv + encrypted
        prefs.edit().putString(provider, Base64.encodeToString(combined, Base64.NO_WRAP)).apply()
    }

    fun read(provider: String): JSONObject? {
        val encoded = prefs.getString(provider, null) ?: return null
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            require(combined.size > 12)
            val iv = combined.copyOfRange(0, 12)
            val encrypted = combined.copyOfRange(12, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            JSONObject(String(cipher.doFinal(encrypted), Charsets.UTF_8))
        }.getOrNull()
    }

    fun remove(provider: String) {
        prefs.edit().remove(provider).apply()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val alias = KEY_ALIAS
        val existing = keyStore.getKey(alias, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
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
        const val KEY_ALIAS = "com.glitchik.oauth.tokens.aes.v1"
    }
}

data class SpotifyTrackResult(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String?,
    val spotifyUrl: String
)

data class SpotifyAccount(
    val id: String,
    val displayName: String
)

data class SpotifySavedTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String?,
    val spotifyUrl: String,
    val addedAt: String?
)

/**
 * Spotify Web API connector for Android public clients.
 *
 * Login uses Authorization Code + PKCE and a loopback listener on 127.0.0.1.
 * The Spotify dashboard redirect URI must be registered as http://127.0.0.1
 * (without a port); the actual ephemeral port is supplied in the request.
 * No client secret is embedded in the APK.
 */
class SpotifyPkceConnector(
    context: Context,
    private val vault: OAuthTokenVault
) : AutoCloseable {
    private val appContext = context.applicationContext
    private val executor = Executors.newSingleThreadExecutor()

    fun isConnected(): Boolean = vault.read(TOKEN_KEY)?.optString("access_token").orEmpty().isNotBlank()

    fun disconnect() {
        vault.remove(TOKEN_KEY)
    }

    fun connect(clientId: String, callback: (Result<SpotifyAccount>) -> Unit) {
        if (clientId.isBlank()) {
            callback(Result.failure(IllegalArgumentException("Сначала укажи Spotify Client ID")))
            return
        }
        executor.execute {
            var server: ServerSocket? = null
            try {
                val verifier = randomUrlSafe(64)
                val challenge = Base64.encodeToString(
                    MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)),
                    Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
                )
                val state = randomUrlSafe(24)

                server = ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0))
                    soTimeout = AUTH_TIMEOUT_MS
                }
                val redirectUri = "http://127.0.0.1:${server.localPort}"
                val authorizationUri = Uri.parse("https://accounts.spotify.com/authorize").buildUpon()
                    .appendQueryParameter("client_id", clientId.trim())
                    .appendQueryParameter("response_type", "code")
                    .appendQueryParameter("redirect_uri", redirectUri)
                    .appendQueryParameter("state", state)
                    .appendQueryParameter("code_challenge_method", "S256")
                    .appendQueryParameter("code_challenge", challenge)
                    .appendQueryParameter("scope", SPOTIFY_SCOPES)
                    .build()

                appContext.startActivity(
                    Intent(Intent.ACTION_VIEW, authorizationUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )

                val callbackCode = server.accept().use { socket ->
                    socket.soTimeout = 20_000
                    val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                    val requestLine = reader.readLine().orEmpty()
                    while (true) {
                        val header = reader.readLine() ?: break
                        if (header.isEmpty()) break
                    }
                    val requestTarget = requestLine.split(' ').getOrNull(1)
                        ?: throw IllegalStateException("Не удалось разобрать ответ Spotify")
                    val callbackUri = Uri.parse(redirectUri + requestTarget)
                    val returnedState = callbackUri.getQueryParameter("state")
                    val authError = callbackUri.getQueryParameter("error")
                    val code = callbackUri.getQueryParameter("code")
                    val html = if (code != null && returnedState == state) {
                        "Авторизация завершена. Вернись в Глитчик."
                    } else {
                        "Авторизация не завершена. Вернись в Глитчик."
                    }
                    val response = "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nConnection: close\r\n\r\n<html><meta name=\"viewport\" content=\"width=device-width\"><body style=\"font-family:sans-serif;padding:32px\"><h2>$html</h2><p>Это окно можно закрыть.</p></body></html>"
                    socket.getOutputStream().write(response.toByteArray(Charsets.UTF_8))
                    socket.getOutputStream().flush()

                    if (authError != null) throw IllegalStateException("Spotify отменил авторизацию: $authError")
                    if (returnedState != state) throw SecurityException("Проверка OAuth state не прошла")
                    code ?: throw IllegalStateException("Spotify не вернул код авторизации")
                }

                val tokenJson = postForm(
                    TOKEN_URL,
                    listOf(
                        "client_id" to clientId.trim(),
                        "grant_type" to "authorization_code",
                        "code" to callbackCode,
                        "redirect_uri" to redirectUri,
                        "code_verifier" to verifier
                    )
                )
                val expiresIn = tokenJson.optLong("expires_in", 3600L)
                tokenJson.put("expires_at_ms", System.currentTimeMillis() + expiresIn * 1000L)
                vault.save(TOKEN_KEY, tokenJson)

                val profile = getJson("https://api.spotify.com/v1/me", validAccessToken(clientId.trim()))
                callback(
                    Result.success(
                        SpotifyAccount(
                            id = profile.optString("id"),
                            displayName = profile.optString("display_name").ifBlank { profile.optString("id") }
                        )
                    )
                )
            } catch (error: Exception) {
                callback(Result.failure(error))
            } finally {
                runCatching { server?.close() }
            }
        }
    }

    fun searchTracks(clientId: String, query: String, callback: (Result<List<SpotifyTrackResult>>) -> Unit) {
        if (query.isBlank()) {
            callback(Result.success(emptyList()))
            return
        }
        executor.execute {
            try {
                val token = validAccessToken(clientId.trim())
                val url = Uri.parse("https://api.spotify.com/v1/search").buildUpon()
                    .appendQueryParameter("q", query.trim())
                    .appendQueryParameter("type", "track")
                    .appendQueryParameter("limit", "12")
                    .build()
                val root = getJson(url.toString(), token)
                val items = root.optJSONObject("tracks")?.optJSONArray("items") ?: JSONArray()
                val tracks = buildList {
                    for (index in 0 until items.length()) {
                        val item = items.optJSONObject(index) ?: continue
                        val artists = item.optJSONArray("artists") ?: JSONArray()
                        val artistNames = (0 until artists.length()).mapNotNull { artists.optJSONObject(it)?.optString("name") }
                        val albumObject = item.optJSONObject("album")
                        val images = albumObject?.optJSONArray("images")
                        add(
                            SpotifyTrackResult(
                                id = item.optString("id"),
                                title = item.optString("name").ifBlank { "Без названия" },
                                artist = artistNames.joinToString(", ").ifBlank { "Неизвестный исполнитель" },
                                album = albumObject?.optString("name").orEmpty(),
                                artworkUrl = images?.optJSONObject(0)?.optString("url")?.takeIf { it.isNotBlank() },
                                spotifyUrl = item.optJSONObject("external_urls")?.optString("spotify").orEmpty()
                            )
                        )
                    }
                }
                callback(Result.success(tracks))
            } catch (error: Exception) {
                callback(Result.failure(error))
            }
        }
    }

    /**
     * Reads the signed-in user's saved tracks through Spotify's official Web API.
     * This returns metadata and source links only; it does not provide playable
     * audio bytes or an offline-download path.
     */
    fun loadSavedTracks(
        clientId: String,
        onProgress: (loaded: Int, total: Int) -> Unit,
        callback: (Result<List<SpotifySavedTrack>>) -> Unit
    ) {
        if (clientId.isBlank()) {
            callback(Result.failure(IllegalArgumentException("Укажи Spotify Client ID")))
            return
        }
        executor.execute {
            try {
                val token = validAccessToken(clientId.trim())
                val savedTracks = mutableListOf<SpotifySavedTrack>()
                var offset = 0
                var total = Int.MAX_VALUE
                var pages = 0

                while (offset < total && pages < MAX_SAVED_TRACK_PAGES) {
                    val requestUrl = Uri.parse("https://api.spotify.com/v1/me/tracks").buildUpon()
                        .appendQueryParameter("limit", SAVED_TRACK_PAGE_SIZE.toString())
                        .appendQueryParameter("offset", offset.toString())
                        .build()
                    val page = getJson(requestUrl.toString(), token)
                    val items = page.optJSONArray("items") ?: JSONArray()
                    total = page.optInt("total", offset + items.length()).coerceAtLeast(0)
                    if (items.length() == 0) {
                        if (offset < total) {
                            throw IllegalStateException("Spotify вернул неполную страницу медиатеки. Повтори синхронизацию.")
                        }
                        break
                    }

                    for (index in 0 until items.length()) {
                        val wrapper = items.optJSONObject(index) ?: continue
                        val track = wrapper.optJSONObject("track") ?: continue
                        val id = track.optString("id").takeIf { it.matches(Regex("[A-Za-z0-9]{10,40}")) }
                            ?: continue
                        val title = track.optString("name").ifBlank { "Без названия" }
                        val artists = track.optJSONArray("artists") ?: JSONArray()
                        val artist = (0 until artists.length())
                            .mapNotNull { artists.optJSONObject(it)?.optString("name") }
                            .filter { it.isNotBlank() }
                            .joinToString(", ")
                            .ifBlank { "Неизвестный исполнитель" }
                        val albumObject = track.optJSONObject("album")
                        val images = albumObject?.optJSONArray("images")
                        val artwork = (0 until (images?.length() ?: 0))
                            .asSequence()
                            .mapNotNull { images?.optJSONObject(it)?.optString("url") }
                            .firstOrNull { it.startsWith("https://") }
                        val spotifyUrl = track.optJSONObject("external_urls")
                            ?.optString("spotify")
                            ?.takeIf { it.startsWith("https://open.spotify.com/track/") }
                            ?: "https://open.spotify.com/track/$id"

                        savedTracks += SpotifySavedTrack(
                            id = id,
                            title = title,
                            artist = artist,
                            album = albumObject?.optString("name").orEmpty(),
                            artworkUrl = artwork,
                            spotifyUrl = spotifyUrl,
                            addedAt = wrapper.optString("added_at").takeIf { it.isNotBlank() }
                        )
                    }

                    offset += items.length()
                    pages += 1
                    onProgress(savedTracks.size, total)
                }

                if (offset < total && pages >= MAX_SAVED_TRACK_PAGES) {
                    throw IllegalStateException(
                        "Слишком большая медиатека: загружено " + savedTracks.size +
                            " из " + total + ". Повтори синхронизацию позже."
                    )
                }
                callback(Result.success(savedTracks.distinctBy { it.id }))
            } catch (error: Exception) {
                callback(Result.failure(error))
            }
        }
    }

    private fun validAccessToken(clientId: String): String {
        val saved = vault.read(TOKEN_KEY) ?: throw IllegalStateException("Spotify не подключён")
        val access = saved.optString("access_token")
        val expiresAt = saved.optLong("expires_at_ms", 0L)
        if (access.isNotBlank() && expiresAt > System.currentTimeMillis() + TOKEN_REFRESH_MARGIN_MS) return access

        val refresh = saved.optString("refresh_token")
        if (refresh.isBlank()) throw IllegalStateException("Токен Spotify истёк. Подключи аккаунт заново.")
        val refreshed = postForm(
            TOKEN_URL,
            listOf(
                "client_id" to clientId,
                "grant_type" to "refresh_token",
                "refresh_token" to refresh
            )
        )
        refreshed.put("expires_at_ms", System.currentTimeMillis() + refreshed.optLong("expires_in", 3600L) * 1000L)
        if (!refreshed.has("refresh_token")) refreshed.put("refresh_token", refresh)
        vault.save(TOKEN_KEY, refreshed)
        return refreshed.getString("access_token")
    }

    private fun getJson(url: String, token: String): JSONObject {
        var retries = 0
        while (true) {
            val connection = URL(url).openConnection() as java.net.HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = NETWORK_TIMEOUT_MS
            connection.readTimeout = NETWORK_TIMEOUT_MS
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("Accept", "application/json")
            try {
                val status = connection.responseCode
                if (status == 429 && retries < MAX_RATE_LIMIT_RETRIES) {
                    val retryAfter = connection.getHeaderField("Retry-After")
                        ?.toLongOrNull()
                        ?.coerceIn(1L, MAX_RETRY_AFTER_SECONDS)
                        ?: DEFAULT_RETRY_AFTER_SECONDS
                    retries += 1
                    try {
                        Thread.sleep(retryAfter * 1_000L)
                    } catch (interrupted: InterruptedException) {
                        Thread.currentThread().interrupt()
                        throw IllegalStateException("Запрос Spotify был прерван.")
                    }
                    continue
                }
                return readJson(connection)
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun postForm(url: String, values: List<Pair<String, String>>): JSONObject {
        val body = values.joinToString("&") { (key, value) ->
            formEncode(key) + "=" + formEncode(value)
        }
        val connection = URL(url).openConnection() as java.net.HttpURLConnection
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.connectTimeout = NETWORK_TIMEOUT_MS
        connection.readTimeout = NETWORK_TIMEOUT_MS
        connection.instanceFollowRedirects = false
        connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        connection.setRequestProperty("Accept", "application/json")
        try {
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            return readJson(connection)
        } catch (error: Exception) {
            connection.disconnect()
            throw error
        }
    }

    private fun readJson(connection: java.net.HttpURLConnection): JSONObject {
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.use { it.readUtf8Limited(MAX_API_RESPONSE_BYTES) }.orEmpty()
            if (code !in 200..299) {
                val detail = runCatching {
                    val errorBody = JSONObject(body)
                    errorBody.optString("error_description").ifBlank {
                        errorBody.optJSONObject("error")?.optString("message").orEmpty()
                    }
                }.getOrNull()
                throw IllegalStateException(detail?.takeIf { it.isNotBlank() } ?: "HTTP $code")
            }
            if (body.isBlank()) throw IllegalStateException("API вернул пустой ответ")
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun randomUrlSafe(bytes: Int): String {
        val data = ByteArray(bytes)
        SecureRandom().nextBytes(data)
        return Base64.encodeToString(data, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    override fun close() {
        executor.shutdownNow()
    }

    private companion object {
        const val TOKEN_KEY = "spotify_token"
        const val TOKEN_URL = "https://accounts.spotify.com/api/token"
        const val SPOTIFY_SCOPES = "user-read-private user-read-email user-library-read"
        const val NETWORK_TIMEOUT_MS = 20_000
        const val AUTH_TIMEOUT_MS = 240_000
        const val TOKEN_REFRESH_MARGIN_MS = 60_000L
        const val SAVED_TRACK_PAGE_SIZE = 50
        const val MAX_SAVED_TRACK_PAGES = 100
        const val MAX_RATE_LIMIT_RETRIES = 2
        const val DEFAULT_RETRY_AFTER_SECONDS = 2L
        const val MAX_RETRY_AFTER_SECONDS = 30L
    }
}

data class SponsorSegment(
    val startSeconds: Double,
    val endSeconds: Double,
    val category: String
)

class SponsorBlockClient {
    private val executor = Executors.newSingleThreadExecutor()

    fun fetch(videoId: String, callback: (Result<List<SponsorSegment>>) -> Unit) {
        executor.execute {
            try {
                require(videoId.matches(Regex("[A-Za-z0-9_-]{11}"))) { "Нужен корректный YouTube video ID" }
                val categories = JSONArray(listOf("sponsor", "intro", "outro", "selfpromo", "interaction"))
                val uri = Uri.parse("https://sponsor.ajay.app/api/skipSegments").buildUpon()
                    .appendQueryParameter("videoID", videoId)
                    .appendQueryParameter("categories", categories.toString())
                    .build()
                val connection = URL(uri.toString()).openConnection() as java.net.HttpURLConnection
                connection.connectTimeout = 15_000
                connection.readTimeout = 15_000
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("User-Agent", "Bloobbyfy-Android/0.21")
                try {
                    val code = connection.responseCode
                    if (code == 404) {
                        callback(Result.success(emptyList()))
                        return@execute
                    }
                    val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                    val body = stream?.use { it.readUtf8Limited(MAX_API_RESPONSE_BYTES) }.orEmpty()
                    if (code !in 200..299) throw IllegalStateException("SponsorBlock вернул HTTP $code")
                    if (body.isBlank()) throw IllegalStateException("SponsorBlock вернул пустой ответ")
                    val json = JSONArray(body)
                    val segments = buildList {
                        for (index in 0 until json.length()) {
                            val item = json.optJSONObject(index) ?: continue
                            val pair = item.optJSONArray("segment") ?: continue
                            if (pair.length() < 2) continue
                            val start = pair.optDouble(0, -1.0)
                            val end = pair.optDouble(1, -1.0)
                            if (start >= 0 && end > start) {
                                add(SponsorSegment(start, end, item.optString("category", "unknown")))
                            }
                        }
                    }
                    callback(Result.success(segments))
                } finally {
                    connection.disconnect()
                }
            } catch (error: Exception) {
                callback(Result.failure(error))
            }
        }
    }

    fun close() {
        executor.shutdownNow()
    }
}

fun parseYouTubeVideoId(input: String): String? {
    val raw = input.trim()
    if (raw.matches(Regex("[A-Za-z0-9_-]{11}"))) return raw
    val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return null
    val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
    val candidate = when {
        host == "youtu.be" || host.endsWith(".youtu.be") -> uri.lastPathSegment
        host == "youtube.com" || host.endsWith(".youtube.com") -> {
            uri.getQueryParameter("v")
                ?: uri.pathSegments.firstOrNull { it == "shorts" || it == "embed" || it == "live" }
                    ?.let { marker -> uri.pathSegments.getOrNull(uri.pathSegments.indexOf(marker) + 1) }
        }
        else -> null
    }
    return candidate?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{11}")) }
}

data class PeerTubeVideo(
    val id: String,
    val title: String,
    val description: String,
    val licence: String,
    val instanceUrl: String,
    val watchUrl: String,
    val streamUrl: String?,
    val downloadUrl: String?
)

/**
 * Documented PeerTube REST API adapter. It only returns public file URLs
 * exposed by the instance; it does not scrape arbitrary players or bypass DRM.
 * The app must still ask the user to confirm download rights before saving a file.
 */
class PeerTubeExtractor {
    fun search(instanceUrl: String, query: String): List<PeerTubeVideo> {
        require(query.isNotBlank()) { "Введи поисковый запрос" }
        val base = validateInstance(instanceUrl)
        val uri = Uri.parse("$base/api/v1/search/videos").buildUpon()
            .appendQueryParameter("search", query.trim())
            .appendQueryParameter("count", "15")
            .build()
        val response = requestJson(uri.toString())
        val data = response.optJSONArray("data") ?: JSONArray()
        return buildList {
            for (index in 0 until data.length()) {
                val item = data.optJSONObject(index) ?: continue
                add(parseVideo(base, item))
            }
        }
    }

    fun resolve(instanceUrl: String, videoIdOrUuid: String): PeerTubeVideo {
        val base = validateInstance(instanceUrl)
        val safeId = videoIdOrUuid.trim()
        require(safeId.matches(Regex("[A-Za-z0-9_-]{1,80}"))) { "Некорректный ID видео" }
        val response = requestJson("$base/api/v1/videos/${Uri.encode(safeId)}")
        return parseVideo(base, response)
    }

    private fun parseVideo(base: String, item: JSONObject): PeerTubeVideo {
        val id = item.optString("uuid").ifBlank { item.optString("shortUUID").ifBlank { item.optString("id") } }
        val files = item.optJSONArray("files")
        var stream: String? = null
        var download: String? = null
        if (files != null) {
            for (index in 0 until files.length()) {
                val file = files.optJSONObject(index) ?: continue
                if (stream == null) stream = file.optString("fileUrl").takeIf { it.startsWith("https://") }
                if (download == null) download = file.optString("fileDownloadUrl").takeIf { it.startsWith("https://") }
            }
        }
        val licence = item.optJSONObject("licence")?.optString("label").orEmpty()
        val watchUrl = item.optString("url").takeIf { it.startsWith("https://") }
            ?: "$base/videos/watch/${Uri.encode(id)}"
        return PeerTubeVideo(
            id = id,
            title = item.optString("name").ifBlank { "Видео PeerTube" },
            description = item.optString("description"),
            licence = licence,
            instanceUrl = base,
            watchUrl = watchUrl,
            streamUrl = stream,
            downloadUrl = download
        )
    }

    private fun requestJson(url: String): JSONObject {
        val connection = URL(url).openConnection() as java.net.HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 20_000
        connection.instanceFollowRedirects = false
        connection.setRequestProperty("Accept", "application/json")
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.use { it.readUtf8Limited(MAX_API_RESPONSE_BYTES) }.orEmpty()
            if (code !in 200..299) throw IllegalStateException("PeerTube HTTP $code")
            if (body.isBlank()) throw IllegalStateException("PeerTube вернул пустой ответ")
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun validateInstance(value: String): String {
        val uri = Uri.parse(value.trim())
        require(uri.scheme == "https" && !uri.host.isNullOrBlank()) { "Укажи HTTPS-адрес PeerTube-инстанса" }
        return "https://${uri.host}" + (uri.port.takeIf { it > 0 }?.let { ":$it" } ?: "")
    }
}

private fun formEncode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())


data class YouTubeSearchResult(
    val videoId: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String,
    val watchUrl: String
)

/**
 * Official YouTube Data API v3 search. The API key is provided by the user
 * and should be restricted to this app/package and YouTube Data API in Google Cloud.
 * The result is metadata plus a watch URL; this API does not expose media files.
 */
class YouTubeDataApiClient {
    fun search(apiKey: String, query: String): List<YouTubeSearchResult> {
        require(apiKey.isNotBlank()) { "Укажи YouTube Data API key" }
        require(query.isNotBlank()) { "Введи поисковый запрос" }
        val uri = Uri.parse("https://www.googleapis.com/youtube/v3/search").buildUpon()
            .appendQueryParameter("part", "snippet")
            .appendQueryParameter("type", "video")
            .appendQueryParameter("maxResults", "10")
            .appendQueryParameter("q", query.trim())
            .build()
        val connection = URL(uri.toString()).openConnection() as java.net.HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 20_000
        connection.instanceFollowRedirects = false
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("X-Goog-Api-Key", apiKey.trim())
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.use { it.readUtf8Limited(MAX_API_RESPONSE_BYTES) }.orEmpty()
            if (code !in 200..299) {
                val reason = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull()
                throw IllegalStateException(reason?.takeIf { it.isNotBlank() } ?: "YouTube API HTTP $code")
            }
            if (body.isBlank()) throw IllegalStateException("YouTube API вернул пустой ответ")
            val items = JSONObject(body).optJSONArray("items") ?: JSONArray()
            return buildList {
                for (index in 0 until items.length()) {
                    val item = items.optJSONObject(index) ?: continue
                    val videoId = item.optJSONObject("id")?.optString("videoId").orEmpty()
                    if (videoId.isBlank()) continue
                    val snippet = item.optJSONObject("snippet") ?: JSONObject()
                    val thumbnails = snippet.optJSONObject("thumbnails")
                    val thumbnail = sequenceOf("high", "medium", "default")
                        .mapNotNull { key -> thumbnails?.optJSONObject(key)?.optString("url")?.takeIf { it.startsWith("https://") } }
                        .firstOrNull().orEmpty()
                    add(
                        YouTubeSearchResult(
                            videoId = videoId,
                            title = snippet.optString("title").ifBlank { "YouTube video" },
                            channelTitle = snippet.optString("channelTitle"),
                            thumbnailUrl = thumbnail,
                            watchUrl = "https://www.youtube.com/watch?v=$videoId"
                        )
                    )
                }
            }
        } finally {
            connection.disconnect()
        }
    }
}
