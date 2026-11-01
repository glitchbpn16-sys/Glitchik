package com.glitchik.app.integrations.spotify

import android.app.Activity
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.URLEncoder
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.net.ssl.HttpsURLConnection

data class SpotifyAccount(
    val accountId: String,
    val displayName: String,
    val spotifyUrl: String,
    val isPremium: Boolean
)

data class SpotifySavedTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val spotifyUrl: String,
    val artworkUrl: String?
)

data class SpotifyConnectDevice(
    val id: String,
    val name: String,
    val type: String,
    val isActive: Boolean,
    val isRestricted: Boolean
)

data class SpotifyPlaybackState(
    val isPlaying: Boolean,
    val trackTitle: String,
    val artist: String,
    val deviceId: String?,
    val deviceName: String?
)

private data class SpotifyTokens(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtMillis: Long
)

/**
 * Official Spotify Web API integration for profile + saved-track metadata.
 *
 * This uses Authorization Code + PKCE. No Spotify client secret is embedded in
 * the APK. It does not stream music or circumvent Spotify's own app/offline rules.
 */
class SpotifyAuthManager(context: android.content.Context) {
    private val tokenStore = SpotifyTokenStore(context)

    suspend fun connect(activity: Activity, clientId: String): SpotifyAccount =
        withContext(Dispatchers.IO) {
            require(clientId.isNotBlank()) { "Укажи Spotify Client ID" }

            val verifier = randomUrlToken(64)
            val challenge = Base64Url.encode(
                MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
            )
            val state = UUID.randomUUID().toString()
            val server = ServerSocket()
            server.reuseAddress = true
            server.bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0))
            server.soTimeout = 180_000

            val redirectUri = "http://127.0.0.1:${server.localPort}/callback"
            try {
                val authorizeUri = Uri.parse("https://accounts.spotify.com/authorize").buildUpon()
                    .appendQueryParameter("client_id", clientId.trim())
                    .appendQueryParameter("response_type", "code")
                    .appendQueryParameter("redirect_uri", redirectUri)
                    .appendQueryParameter("scope", "user-read-private user-library-read user-read-playback-state user-modify-playback-state")
                    .appendQueryParameter("state", state)
                    .appendQueryParameter("code_challenge_method", "S256")
                    .appendQueryParameter("code_challenge", challenge)
                    .build()

                withContext(Dispatchers.Main) {
                    activity.startActivity(Intent(Intent.ACTION_VIEW, authorizeUri))
                }

                val callbackParams = waitForCallback(server)
                require(callbackParams.first == state) { "Ответ авторизации не совпал. Попробуй подключить аккаунт ещё раз." }
                val code = callbackParams.second
                require(code.isNotBlank()) { "Spotify не вернул код авторизации" }

                val body = formBody(
                    "grant_type" to "authorization_code",
                    "code" to code,
                    "redirect_uri" to redirectUri,
                    "client_id" to clientId.trim(),
                    "code_verifier" to verifier
                )
                val tokensJson = httpJson(
                    url = "https://accounts.spotify.com/api/token",
                    method = "POST",
                    body = body,
                    bearer = null,
                    contentType = "application/x-www-form-urlencoded"
                )
                val tokens = tokensFromJson(tokensJson, oldRefreshToken = "")
                tokenStore.write(tokens.toJson())
                loadAccount(tokens.accessToken)
            } finally {
                runCatching { server.close() }
            }
        }

    suspend fun getAccount(clientId: String): SpotifyAccount? = withContext(Dispatchers.IO) {
        val tokens = validTokens(clientId) ?: return@withContext null
        loadAccount(tokens.accessToken)
    }

    suspend fun getSavedTracks(clientId: String, limit: Int = 50): List<SpotifySavedTrack> =
        withContext(Dispatchers.IO) {
            val tokens = validTokens(clientId) ?: return@withContext emptyList()
            val safeLimit = limit.coerceIn(1, 50)
            val json = httpJson(
                url = "https://api.spotify.com/v1/me/tracks?limit=$safeLimit&offset=0",
                method = "GET",
                body = null,
                bearer = tokens.accessToken,
                contentType = null
            )
            val items = json.optJSONArray("items") ?: return@withContext emptyList()
            buildList {
                for (index in 0 until items.length()) {
                    val item = items.optJSONObject(index) ?: continue
                    val track = item.optJSONObject("track") ?: continue
                    if (track.optBoolean("is_local", false)) continue
                    val id = track.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val artists = track.optJSONArray("artists")
                    val artistNames = buildList {
                        if (artists != null) for (artistIndex in 0 until artists.length()) {
                            val name = artists.optJSONObject(artistIndex)?.optString("name").orEmpty()
                            if (name.isNotBlank()) add(name)
                        }
                    }
                    val album = track.optJSONObject("album")
                    val images = album?.optJSONArray("images")
                    val artwork = images?.optJSONObject(0)?.optString("url")?.takeIf { it.startsWith("https://") }
                    add(
                        SpotifySavedTrack(
                            id = id,
                            title = track.optString("name", "Без названия"),
                            artist = artistNames.joinToString(", ").ifBlank { "Spotify" },
                            album = album?.optString("name").orEmpty(),
                            spotifyUrl = track.optJSONObject("external_urls")?.optString("spotify").orEmpty(),
                            artworkUrl = artwork
                        )
                    )
                }
            }
        }

    suspend fun getConnectDevices(clientId: String): List<SpotifyConnectDevice> =
        withContext(Dispatchers.IO) {
            val tokens = validTokens(clientId) ?: return@withContext emptyList()
            val json = httpJson(
                url = "https://api.spotify.com/v1/me/player/devices",
                method = "GET",
                body = null,
                bearer = tokens.accessToken,
                contentType = null
            )
            val devices = json.optJSONArray("devices") ?: return@withContext emptyList()
            buildList {
                for (index in 0 until devices.length()) {
                    val item = devices.optJSONObject(index) ?: continue
                    val id = item.optString("id").takeIf { it.isNotBlank() } ?: continue
                    add(
                        SpotifyConnectDevice(
                            id = id,
                            name = item.optString("name", "Spotify device"),
                            type = item.optString("type", "unknown"),
                            isActive = item.optBoolean("is_active"),
                            isRestricted = item.optBoolean("is_restricted")
                        )
                    )
                }
            }
        }

    suspend fun getPlaybackState(clientId: String): SpotifyPlaybackState? =
        withContext(Dispatchers.IO) {
            val tokens = validTokens(clientId) ?: return@withContext null
            val json = httpJson(
                url = "https://api.spotify.com/v1/me/player",
                method = "GET",
                body = null,
                bearer = tokens.accessToken,
                contentType = null
            )
            val device = json.optJSONObject("device")
            val item = json.optJSONObject("item")
            if (device == null && item == null) return@withContext null
            val artists = item?.optJSONArray("artists")
            val artistName = buildList {
                if (artists != null) for (i in 0 until artists.length()) {
                    artists.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() }?.let(::add)
                }
            }.joinToString(", ")
            SpotifyPlaybackState(
                isPlaying = json.optBoolean("is_playing"),
                trackTitle = item?.optString("name").orEmpty(),
                artist = artistName,
                deviceId = device?.optString("id")?.takeIf { it.isNotBlank() },
                deviceName = device?.optString("name")?.takeIf { it.isNotBlank() }
            )
        }

    suspend fun transferPlayback(clientId: String, deviceId: String) =
        withContext(Dispatchers.IO) {
            val tokens = validTokens(clientId) ?: error("Аккаунт Spotify не подключён")
            httpJson(
                url = "https://api.spotify.com/v1/me/player",
                method = "PUT",
                body = JSONObject().put("device_ids", org.json.JSONArray().put(deviceId)).toString(),
                bearer = tokens.accessToken,
                contentType = "application/json"
            )
        }

    suspend fun setPlaybackPlaying(clientId: String, deviceId: String?, play: Boolean) =
        withContext(Dispatchers.IO) {
            val tokens = validTokens(clientId) ?: error("Аккаунт Spotify не подключён")
            val action = if (play) "play" else "pause"
            val target = if (deviceId.isNullOrBlank()) "" else "?device_id=${java.net.URLEncoder.encode(deviceId, "UTF-8")}"
            httpJson(
                url = "https://api.spotify.com/v1/me/player/$action$target",
                method = "PUT",
                body = null,
                bearer = tokens.accessToken,
                contentType = null
            )
        }

    suspend fun skipPlayback(clientId: String, next: Boolean, deviceId: String?) =
        withContext(Dispatchers.IO) {
            val tokens = validTokens(clientId) ?: error("Аккаунт Spotify не подключён")
            val action = if (next) "next" else "previous"
            val target = if (deviceId.isNullOrBlank()) "" else "?device_id=${java.net.URLEncoder.encode(deviceId, "UTF-8")}"
            httpJson(
                url = "https://api.spotify.com/v1/me/player/$action$target",
                method = "POST",
                body = null,
                bearer = tokens.accessToken,
                contentType = null
            )
        }

    fun disconnect() {
        tokenStore.clear()
    }

    private suspend fun validTokens(clientId: String): SpotifyTokens? {
        val existing = tokenStore.read()?.let(::parseTokens) ?: return null
        if (existing.expiresAtMillis > System.currentTimeMillis() + 60_000L) return existing

        val json = httpJson(
            url = "https://accounts.spotify.com/api/token",
            method = "POST",
            body = formBody(
                "grant_type" to "refresh_token",
                "refresh_token" to existing.refreshToken,
                "client_id" to clientId.trim()
            ),
            bearer = null,
            contentType = "application/x-www-form-urlencoded"
        )
        val refreshed = tokensFromJson(json, existing.refreshToken)
        tokenStore.write(refreshed.toJson())
        return refreshed
    }

    private fun loadAccount(accessToken: String): SpotifyAccount {
        val json = httpJson(
            url = "https://api.spotify.com/v1/me",
            method = "GET",
            body = null,
            bearer = accessToken,
            contentType = null
        )
        val product = json.optString("product").equals("premium", ignoreCase = true)
        return SpotifyAccount(
            accountId = json.optString("account_id", json.optString("id")),
            displayName = json.optString("display_name").ifBlank { "Spotify account" },
            spotifyUrl = json.optJSONObject("external_urls")?.optString("spotify").orEmpty(),
            isPremium = product
        )
    }

    private fun waitForCallback(server: ServerSocket): Pair<String, String> {
        server.use { socketServer ->
            socketServer.accept().use { socket ->
                socket.soTimeout = 20_000
                val reader = socket.getInputStream().bufferedReader(Charsets.US_ASCII)
                val requestLine = reader.readLine().orEmpty()
                while (!reader.readLine().isNullOrEmpty()) {
                    // Consume headers before writing the HTTP response.
                }
                val requestTarget = requestLine.split(" ").getOrNull(1).orEmpty()
                val callback = Uri.parse("http://127.0.0.1$requestTarget")
                val response = if (callback.getQueryParameter("code") != null) {
                    "Glitchik: авторизация завершена. Можно вернуться в приложение."
                } else {
                    "Glitchik: авторизация не завершилась. Можно вернуться в приложение."
                }
                val bytes = response.toByteArray(Charsets.UTF_8)
                val output = socket.getOutputStream()
                output.write(
                    ("HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\n" +
                        "Content-Length: ${bytes.size}\r\nConnection: close\r\n\r\n").toByteArray(Charsets.US_ASCII)
                )
                output.write(bytes)
                output.flush()
                val returnedState = callback.getQueryParameter("state").orEmpty()
                val code = callback.getQueryParameter("code").orEmpty()
                require(callback.path == "/callback") { "Неверный адрес возврата" }
                return returnedState to code
            }
        }
    }

    private fun httpJson(
        url: String,
        method: String,
        body: String?,
        bearer: String?,
        contentType: String?
    ): JSONObject {
        val connection = URL(url).openConnection() as HttpsURLConnection
        connection.requestMethod = method
        connection.connectTimeout = 15_000
        connection.readTimeout = 20_000
        connection.setRequestProperty("Accept", "application/json")
        bearer?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
        contentType?.let { connection.setRequestProperty("Content-Type", it) }
        if (body != null) {
            connection.doOutput = true
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        connection.disconnect()
        if (status !in 200..299) {
            val message = runCatching { JSONObject(response).optJSONObject("error")?.optString("message") }.getOrNull()
            error(message?.takeIf { it.isNotBlank() } ?: "Spotify API ответил с кодом $status")
        }
        return if (response.isBlank()) JSONObject() else JSONObject(response)
    }

    private fun tokensFromJson(json: JSONObject, oldRefreshToken: String): SpotifyTokens {
        val access = json.optString("access_token")
        require(access.isNotBlank()) { "Spotify не вернул access token" }
        return SpotifyTokens(
            accessToken = access,
            refreshToken = json.optString("refresh_token").ifBlank { oldRefreshToken },
            expiresAtMillis = System.currentTimeMillis() + json.optLong("expires_in", 3600L) * 1000L
        )
    }

    private fun formBody(vararg fields: Pair<String, String>): String =
        fields.joinToString("&") { (key, value) -> "${encode(key)}=${encode(value)}" }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun randomUrlToken(bytes: Int): String {
        val random = ByteArray(bytes)
        SecureRandom().nextBytes(random)
        return Base64Url.encode(random)
    }

    private fun parseTokens(raw: String): SpotifyTokens {
        val json = JSONObject(raw)
        return SpotifyTokens(
            accessToken = json.getString("access"),
            refreshToken = json.getString("refresh"),
            expiresAtMillis = json.getLong("expires")
        )
    }

    private fun SpotifyTokens.toJson(): String = JSONObject()
        .put("access", accessToken)
        .put("refresh", refreshToken)
        .put("expires", expiresAtMillis)
        .toString()

    private object Base64Url {
        fun encode(bytes: ByteArray): String =
            android.util.Base64.encodeToString(
                bytes,
                android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP
            )
    }
}
