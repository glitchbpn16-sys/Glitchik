package com.glitchik.app.integration

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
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
            val id = json.optString("id")
            return SpotifyAccount(
                id = id,
                displayName = json.optString("display_name").ifBlank { id.ifBlank { "Spotify" } }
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
        private const val REQUESTED_SCOPES = "user-read-private user-library-read"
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
