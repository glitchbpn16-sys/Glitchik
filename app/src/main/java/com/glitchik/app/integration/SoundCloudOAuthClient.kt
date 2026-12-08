package com.glitchik.app.integration

import android.content.Context
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class SoundCloudAccount(val urn: String, val username: String, val avatarUrl: String?)

data class SoundCloudSavedTrack(
    val id: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val artworkUrl: String?,
    val permalinkUrl: String,
    val playable: Boolean,
    val downloadable: Boolean
)

data class SoundCloudResolvedStream(val url: String, val mimeType: String)

/**
 * SoundCloud OAuth 2.1 + PKCE client.
 * The Client Secret stays in the configured HTTPS gateway; tokens and the
 * short-lived PKCE verifier are encrypted with Android Keystore.
 */
class SoundCloudOAuthClient(context: Context, gatewayUrl: String) {
    private val appContext = context.applicationContext
    private val baseUrl = normalizeGatewayUrl(gatewayUrl)
    private val tokenStore = SoundCloudTokenStore(appContext)

    suspend fun buildAuthorizationUri(): Uri = withContext(Dispatchers.IO) {
        val config = getJson("$baseUrl/api/soundcloud/oauth/config")
        val clientId = config.optString("client_id").takeIf(String::isNotBlank)
            ?: throw IllegalStateException("SoundCloud gateway не вернул Client ID.")
        val redirectUri = config.optString("redirect_uri").takeIf(String::isNotBlank)
            ?: throw IllegalStateException("SoundCloud gateway не вернул Redirect URI.")

        val verifier = randomUrlSafe(48)
        val challenge = Base64.encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(StandardCharsets.US_ASCII)),
            Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        )
        val state = randomUrlSafe(24)
        tokenStore.savePending(verifier, state, redirectUri)

        Uri.parse(AUTHORIZATION_ENDPOINT).buildUpon()
            .appendQueryParameter("client_id", clientId)
            .appendQueryParameter("redirect_uri", redirectUri)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("state", state)
            .appendQueryParameter("display", "popup")
            .build()
    }

    suspend fun completeAuthorization(code: String, returnedState: String): SoundCloudAccount =
        withContext(Dispatchers.IO) {
            require(code.isNotBlank()) { "SoundCloud не вернул код авторизации." }
            val pending = tokenStore.loadPending()
                ?: throw IllegalStateException("Сессия входа SoundCloud устарела. Запусти вход снова.")
            val expected = pending.state.toByteArray(StandardCharsets.UTF_8)
            val actual = returnedState.toByteArray(StandardCharsets.UTF_8)
            if (!MessageDigest.isEqual(expected, actual)) {
                tokenStore.clearPending()
                throw SecurityException("OAuth state не совпал. Вход SoundCloud отменён.")
            }

            val response = postJson(
                "$baseUrl/api/soundcloud/oauth/token",
                JSONObject()
                    .put("code", code)
                    .put("code_verifier", pending.verifier)
                    .put("redirect_uri", pending.redirectUri)
            )
            tokenStore.saveToken(parseToken(response, null))
            tokenStore.clearPending()
            fetchAccount()
        }

    suspend fun getStoredAccount(): SoundCloudAccount? = withContext(Dispatchers.IO) {
        if (tokenStore.loadToken() == null) return@withContext null
        fetchAccount()
    }

    suspend fun getLikedTracks(
        onProgress: (loaded: Int, page: Int) -> Unit = { _, _ -> }
    ): List<SoundCloudSavedTrack> = withContext(Dispatchers.IO) {
        var token = requireFreshToken()
        val tracks = LinkedHashMap<String, SoundCloudSavedTrack>()
        var nextHref: String? = null
        var page = 0
        do {
            val url = if (nextHref == null) {
                "$baseUrl/api/soundcloud/me/likes/tracks?limit=200"
            } else {
                "$baseUrl/api/soundcloud/me/likes/tracks?next_href=" + encode(nextHref)
            }
            val response = try {
                getJson(url, token.accessToken)
            } catch (error: SoundCloudHttpException) {
                if (error.statusCode != 401) throw error
                token = refreshToken(token)
                getJson(url, token.accessToken)
            }
            val collection = response.optJSONArray("collection")
            if (collection != null) {
                for (index in 0 until collection.length()) {
                    val item = collection.optJSONObject(index) ?: continue
                    val track = parseTrack(item) ?: continue
                    tracks[track.id] = track
                }
            }
            nextHref = response.optString("next_href").takeIf(String::isNotBlank)
            page += 1
            onProgress(tracks.size, page)
        } while (!nextHref.isNullOrBlank() && page < MAX_LIBRARY_PAGES)
        tracks.values.toList()
    }

    suspend fun getRelatedTracks(trackUrn: String, limit: Int = 20): List<SoundCloudSavedTrack> =
        withContext(Dispatchers.IO) {
            requireValidTrackUrn(trackUrn)
            var token = requireFreshToken()
            val url = "$baseUrl/api/soundcloud/tracks/" + Uri.encode(trackUrn) +
                "/related?limit=" + limit.coerceIn(1, 50)
            val response = try {
                getJson(url, token.accessToken)
            } catch (error: SoundCloudHttpException) {
                if (error.statusCode != 401) throw error
                token = refreshToken(token)
                getJson(url, token.accessToken)
            }
            val collection = response.optJSONArray("items") ?: return@withContext emptyList()
            buildList {
                for (index in 0 until collection.length()) {
                    val item = collection.optJSONObject(index) ?: continue
                    val track = parseTrack(item) ?: continue
                    if (track.playable && track.id != trackUrn) add(track)
                }
            }
        }

    suspend fun resolveStream(trackUrn: String): SoundCloudResolvedStream = withContext(Dispatchers.IO) {
        requireValidTrackUrn(trackUrn)
        var token = requireFreshToken()
        val url = "$baseUrl/api/soundcloud/tracks/" + Uri.encode(trackUrn) + "/stream"
        val response = try {
            getJson(url, token.accessToken)
        } catch (error: SoundCloudHttpException) {
            if (error.statusCode != 401) throw error
            token = refreshToken(token)
            getJson(url, token.accessToken)
        }
        val streamUrl = response.optString("stream_url")
        require(streamUrl.startsWith("https://")) { "SoundCloud не вернул HTTPS-поток." }
        SoundCloudResolvedStream(
            streamUrl,
            response.optString("mime_type").ifBlank { "application/x-mpegURL" }
        )
    }

    suspend fun downloadEndpoint(trackUrn: String): Pair<String, String> = withContext(Dispatchers.IO) {
        requireValidTrackUrn(trackUrn)
        val token = requireFreshToken()
        val url = "$baseUrl/api/soundcloud/tracks/" + Uri.encode(trackUrn) + "/download"
        url to token.accessToken
    }

    suspend fun disconnect() = withContext(Dispatchers.IO) {
        val token = tokenStore.loadToken()
        try {
            if (token != null) {
                postJson("$baseUrl/api/soundcloud/disconnect", JSONObject(), token.accessToken)
            }
        } finally {
            // Remove local credentials even if SoundCloud's revoke endpoint is temporarily unavailable.
            tokenStore.clearAll()
        }
    }

    private fun fetchAccount(): SoundCloudAccount {
        var token = requireFreshToken()
        val url = "$baseUrl/api/soundcloud/me"
        val response = try {
            getJson(url, token.accessToken)
        } catch (error: SoundCloudHttpException) {
            if (error.statusCode != 401) throw error
            token = refreshToken(token)
            getJson(url, token.accessToken)
        }
        val urn = response.optString("urn").ifBlank { response.optString("id") }
        return SoundCloudAccount(
            urn = urn,
            username = response.optString("username").ifBlank { "SoundCloud" },
            avatarUrl = response.optString("avatar_url").takeIf(String::isNotBlank)
        )
    }

    private fun requireFreshToken(): SoundCloudToken {
        var token = tokenStore.loadToken()
            ?: throw IllegalStateException("Сначала подключи аккаунт SoundCloud.")
        if (token.expiresAtEpochSeconds <= nowEpochSeconds() + TOKEN_REFRESH_SKEW_SECONDS) {
            token = refreshToken(token)
        }
        return token
    }

    private fun refreshToken(old: SoundCloudToken): SoundCloudToken {
        if (old.refreshToken.isBlank()) {
            tokenStore.clearToken()
            throw IllegalStateException("Сессия SoundCloud истекла. Подключи аккаунт снова.")
        }
        val response = postJson(
            "$baseUrl/api/soundcloud/oauth/refresh",
            JSONObject().put("refresh_token", old.refreshToken)
        )
        return parseToken(response, old).also(tokenStore::saveToken)
    }

    private fun parseToken(response: JSONObject, old: SoundCloudToken?): SoundCloudToken {
        val access = response.optString("access_token").takeIf(String::isNotBlank)
            ?: throw IllegalStateException("SoundCloud не вернул access token.")
        return SoundCloudToken(
            accessToken = access,
            refreshToken = response.optString("refresh_token").ifBlank { old?.refreshToken.orEmpty() },
            expiresAtEpochSeconds = nowEpochSeconds() + response.optLong("expires_in", 3600L).coerceAtLeast(60L),
            scope = response.optString("scope").ifBlank { old?.scope.orEmpty() }
        )
    }

    private fun parseTrack(item: JSONObject): SoundCloudSavedTrack? {
        val id = item.optString("urn").ifBlank {
            val numeric = item.optString("id")
            if (numeric.isBlank()) "" else "soundcloud:tracks:$numeric"
        }
        if (!id.startsWith("soundcloud:tracks:")) return null
        val title = item.optString("title").takeIf(String::isNotBlank) ?: return null
        val user = item.optJSONObject("user")
        val artist = item.optString("metadata_artist")
            .ifBlank { user?.optString("username").orEmpty() }
            .ifBlank { "SoundCloud creator" }
        return SoundCloudSavedTrack(
            id = id,
            title = title,
            artist = artist,
            durationMs = item.optLong("duration", 0L).coerceAtLeast(0L),
            artworkUrl = item.optString("artwork_url").takeIf(String::isNotBlank)
                ?: user?.optString("avatar_url")?.takeIf(String::isNotBlank),
            permalinkUrl = item.optString("permalink_url"),
            playable = item.optString("access") == "playable" || item.optBoolean("streamable", false),
            downloadable = item.optBoolean("downloadable", false)
        )
    }

    private fun getJson(rawUrl: String, userToken: String? = null): JSONObject {
        val connection = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = NETWORK_TIMEOUT_MS
            readTimeout = NETWORK_TIMEOUT_MS
            setRequestProperty("Accept", "application/json; charset=utf-8")
            if (!userToken.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $userToken")
        }
        return readJsonResponse(connection)
    }

    private fun postJson(rawUrl: String, body: JSONObject, userToken: String? = null): JSONObject {
        val connection = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = NETWORK_TIMEOUT_MS
            readTimeout = NETWORK_TIMEOUT_MS
            doOutput = true
            setRequestProperty("Accept", "application/json; charset=utf-8")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            if (!userToken.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $userToken")
        }
        try {
            connection.outputStream.use {
                it.write(body.toString().toByteArray(StandardCharsets.UTF_8))
            }
            return readJsonResponse(connection)
        } finally {
            connection.disconnect()
        }
    }

    private fun readJsonResponse(connection: HttpURLConnection): JSONObject {
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val detail = runCatching {
                    val error = JSONObject(body)
                    error.optString("error_description")
                        .ifBlank { error.optString("error") }
                        .ifBlank { error.optString("message") }
                }.getOrNull().orEmpty()
                throw SoundCloudHttpException(status, detail.ifBlank { "HTTP $status" })
            }
            return if (body.isBlank()) JSONObject() else JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun normalizeGatewayUrl(value: String): String {
        val normalized = value.trim()
        require(normalized.length in 1..2_048) {
            "SoundCloud gateway URL должен быть длиной до 2048 символов."
        }
        val uri = Uri.parse(normalized)
        require(
            uri.scheme == "https" &&
                !uri.host.isNullOrBlank() &&
                uri.userInfo == null &&
                uri.encodedQuery == null &&
                uri.encodedFragment == null
        ) {
            "Для SoundCloud gateway нужен чистый HTTPS URL без логина, query-параметров и фрагмента."
        }
        return uri.toString().trimEnd('/')
    }

    private fun requireValidTrackUrn(value: String) {
        require(value.matches(Regex("soundcloud:tracks:[0-9]{1,24}"))) {
            "Некорректный идентификатор SoundCloud."
        }
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun randomUrlSafe(byteCount: Int): String {
        val bytes = ByteArray(byteCount)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    private fun nowEpochSeconds(): Long = System.currentTimeMillis() / 1000L

    private companion object {
        const val AUTHORIZATION_ENDPOINT = "https://secure.soundcloud.com/authorize"
        const val TOKEN_REFRESH_SKEW_SECONDS = 60L
        const val NETWORK_TIMEOUT_MS = 20_000
        const val MAX_LIBRARY_PAGES = 20
    }
}

private data class SoundCloudToken(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochSeconds: Long,
    val scope: String
)

private data class PendingSoundCloudAuthorization(
    val verifier: String,
    val state: String,
    val redirectUri: String
)

private class SoundCloudTokenStore(context: Context) {
    private val preferences = context.getSharedPreferences("soundcloud_secure_tokens", Context.MODE_PRIVATE)

    @Synchronized
    fun saveToken(token: SoundCloudToken) {
        saveEncrypted(TOKEN_KEY, JSONObject()
            .put("access_token", token.accessToken)
            .put("refresh_token", token.refreshToken)
            .put("expires_at", token.expiresAtEpochSeconds)
            .put("scope", token.scope))
    }

    @Synchronized
    fun loadToken(): SoundCloudToken? {
        val json = loadEncrypted(TOKEN_KEY) ?: return null
        return runCatching {
            SoundCloudToken(
                json.optString("access_token"),
                json.optString("refresh_token"),
                json.optLong("expires_at"),
                json.optString("scope")
            ).takeIf { it.accessToken.isNotBlank() }
        }.getOrNull()
    }

    @Synchronized
    fun savePending(verifier: String, state: String, redirectUri: String) {
        saveEncrypted(PENDING_KEY, JSONObject()
            .put("verifier", verifier)
            .put("state", state)
            .put("redirect_uri", redirectUri))
    }

    @Synchronized
    fun loadPending(): PendingSoundCloudAuthorization? {
        val json = loadEncrypted(PENDING_KEY) ?: return null
        return runCatching {
            PendingSoundCloudAuthorization(
                json.optString("verifier"),
                json.optString("state"),
                json.optString("redirect_uri")
            ).takeIf { it.verifier.isNotBlank() && it.state.isNotBlank() && it.redirectUri.isNotBlank() }
        }.getOrNull()
    }

    @Synchronized
    fun clearPending() { preferences.edit().remove(PENDING_KEY).apply() }

    @Synchronized
    fun clearToken() { preferences.edit().remove(TOKEN_KEY).apply() }

    @Synchronized
    fun clearAll() { preferences.edit().remove(TOKEN_KEY).remove(PENDING_KEY).apply() }

    private fun saveEncrypted(key: String, json: JSONObject) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(json.toString().toByteArray(StandardCharsets.UTF_8))
        val payload = ByteArray(cipher.iv.size + encrypted.size)
        System.arraycopy(cipher.iv, 0, payload, 0, cipher.iv.size)
        System.arraycopy(encrypted, 0, payload, cipher.iv.size, encrypted.size)
        preferences.edit().putString(key, Base64.encodeToString(payload, Base64.NO_WRAP)).apply()
    }

    private fun loadEncrypted(key: String): JSONObject? {
        val encoded = preferences.getString(key, null) ?: return null
        return try {
            val payload = Base64.decode(encoded, Base64.NO_WRAP)
            require(payload.size > 12)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateKey(),
                GCMParameterSpec(128, payload.copyOfRange(0, 12))
            )
            JSONObject(String(
                cipher.doFinal(payload.copyOfRange(12, payload.size)),
                StandardCharsets.UTF_8
            ))
        } catch (_: Exception) {
            preferences.edit().remove(key).apply()
            null
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build())
        return generator.generateKey()
    }

    private companion object {
        const val KEY_ALIAS = "glitchik.soundcloud.tokens.v1"
        const val TOKEN_KEY = "encrypted_user_token"
        const val PENDING_KEY = "encrypted_pending_authorization"
    }
}

private class SoundCloudHttpException(
    val statusCode: Int,
    detail: String
) : IllegalStateException("SoundCloud API отказал (HTTP " + statusCode + "): " + detail)
