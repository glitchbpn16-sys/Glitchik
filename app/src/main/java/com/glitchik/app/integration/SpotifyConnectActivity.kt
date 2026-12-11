package com.glitchik.app.integration

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import coil3.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glitchik.app.DesignVisualPreset
import com.glitchik.app.ui.GlitchikMaterialTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@androidx.compose.runtime.Composable
private fun SpotifyGlitchikTheme(
    preset: DesignVisualPreset,
    content: @androidx.compose.runtime.Composable () -> Unit
) {
    val colors = preset.colors
    val background = Color(colors.backgroundTop)
    val foreground = Color(colors.text)
    val scheme = if (background.luminance() >= 0.45f) {
        lightColorScheme(
            primary = Color.White,
            onPrimary = Color.Black,
            secondary = Color(0xFFB3B3B3),
            background = background,
            surface = Color(colors.surfaceStrong),
            surfaceVariant = Color(colors.surface),
            onSurface = foreground,
            onSurfaceVariant = Color(colors.muted),
            outline = Color(colors.border)
        )
    } else {
        darkColorScheme(
            primary = Color.White,
            onPrimary = Color.Black,
            secondary = Color(0xFFB3B3B3),
            background = background,
            surface = Color(colors.surfaceStrong),
            surfaceVariant = Color(colors.surface),
            onSurface = foreground,
            onSurfaceVariant = Color(colors.muted),
            outline = Color(colors.border)
        )
    }
    val radius = preset.radiusDp.dp
    val shapes = Shapes(
        extraSmall = RoundedCornerShape(radius * 0.35f),
        small = RoundedCornerShape(radius * 0.55f),
        medium = RoundedCornerShape(radius),
        large = RoundedCornerShape(radius * 1.15f),
        extraLarge = RoundedCornerShape(radius * 1.3f)
    )
    GlitchikMaterialTheme(preset = preset, colorScheme = scheme, shapes = shapes, content = content)
}

/**
 * Native Spotify account connection and saved-library metadata screen.
 *
 * This Activity deliberately contains no WebView and no fake playback controls.
 * Search results are rendered in Glitchik's native Search tab. Spotify catalog
 * metadata is not an audio stream. Track selection and transport commands are
 * sent to an active official Spotify Connect device; Spotify renders the audio.
 */
class SpotifyConnectActivity : ComponentActivity() {
    private val screenScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val oauthClient by lazy { SpotifyOAuthClient(applicationContext) }
    private val libraryStore by lazy { ProviderLibraryStore(applicationContext) }

    private var account by mutableStateOf<SpotifyAccount?>(null)
    private var savedTracks by mutableStateOf<List<SpotifySavedTrack>>(emptyList())
    private var status by mutableStateOf("Проверяю подключение Spotify…")
    private var busy by mutableStateOf(false)
    private var loadedCount by mutableStateOf(0)
    private var totalCount by mutableStateOf(0)
    private var devices by mutableStateOf<List<SpotifyConnectDevice>>(emptyList())
    private var selectedDeviceId by mutableStateOf<String?>(null)
    private var deviceStatus by mutableStateOf("Открой Spotify на устройстве и обнови список.")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // This provider screen deliberately uses Spotify's dark/green presentation.
        val selectedPreset = DesignVisualPreset.SPOTIFY
        savedTracks = libraryStore.loadSpotifyTracks()
        setContent {
            SpotifyGlitchikTheme(selectedPreset) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        Text(
                            "Spotify",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            "Нативное API-подключение · без встроенного веб-плеера",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(16.dp))

                        val currentAccount = account
                        if (currentAccount == null) {
                            Button(
                                onClick = { connectSpotify() },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF1DB954),
                                    contentColor = Color.Black
                                )
                            ) {
                                Text("Войти через Spotify")
                            }
                            TextButton(
                                onClick = { loadStoredAccount() },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Проверить сохранённую сессию", color = MaterialTheme.colorScheme.onSurface) }
                            Text(
                                "Client ID: ${SpotifyOAuthClient.CLIENT_ID}\nRedirect URI: ${SpotifyOAuthClient.REDIRECT_URI}",
                                modifier = Modifier.padding(top = 8.dp),
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(
                                        "Аккаунт подключён",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        currentAccount.displayName,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { syncSavedTracks() },
                                            enabled = !busy,
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = MaterialTheme.colorScheme.onSurface
                                            )
                                        ) {
                                            Text("Синхронизировать")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                oauthClient.disconnect()
                                                account = null
                                                savedTracks = emptyList()
                                                libraryStore.clearSpotifyTracks()
                                                libraryStore.clearSpotifyAlbums()
                                                libraryStore.clearSpotifyPlaylists()
                                                devices = emptyList()
                                                selectedDeviceId = null
                                                loadedCount = 0
                                                totalCount = 0
                                                status = "Spotify отключён."
                                            },
                                            enabled = !busy
                                        ) {
                                            Text("Отключить")
                                        }
                                    }
                                }
                            }
                            TextButton(
                                onClick = { connectSpotify() },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Обновить разрешения Spotify") }
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Spotify Connect", color = MaterialTheme.colorScheme.onSurface, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                    Text("Устройства, на которых можно продолжить воспроизведение", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                                }
                                TextButton(onClick = { refreshDevices() }, enabled = !busy) { Text("Обновить") }
                            }
                            if (devices.isEmpty()) {
                                Text(deviceStatus, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            } else {
                                devices.forEach { device ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                                            .clickable(enabled = !busy && !device.isRestricted) { activateDevice(device) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (device.isActive) Color(0xFF282828) else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(device.name, color = if (device.isActive) Color.White else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    device.type + if (device.isActive) " · Активно" else if (device.isRestricted) " · Недоступно" else " · Нажми для переключения",
                                                    color = if (device.isActive) Color(0xFF1DB954) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontSize = 10.sp
                                                )
                                            }
                                            if (device.isActive) Text("Подключено", color = Color(0xFF1DB954), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            else if (!device.isRestricted) Text("Подключить", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { runPlaybackCommand("previous") },
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f)
                                ) { Text("Назад") }
                                OutlinedButton(
                                    onClick = { runPlaybackCommand("pause") },
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f)
                                ) { Text("Пауза") }
                                OutlinedButton(
                                    onClick = { runPlaybackCommand("resume") },
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f)
                                ) { Text("Play") }
                                OutlinedButton(
                                    onClick = { runPlaybackCommand("next") },
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f)
                                ) { Text("Далее") }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        if (busy) {
                            LinearProgressIndicator(
                                progress = {
                                    if (totalCount > 0) {
                                        (loadedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
                                    } else 0f
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(5.dp))
                            if (totalCount > 0) {
                                Text(
                                    "Получено $loadedCount из $totalCount",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Text(
                            status,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Важно о воспроизведении",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Spotify Web API возвращает метаданные, а не аудиофайлы. Выбор композиции и команды паузы/переключения отправляются на активное устройство Spotify Connect; звук воспроизводит Spotify, а не Media3.",
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (savedTracks.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "Liked Songs · ${savedTracks.size}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            items(savedTracks, key = { it.id }) { track ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth().clickable(enabled = !busy && track.isPlayable) {
                                        playSavedTrack(track)
                                    },
                                    shape = RoundedCornerShape(15.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(48.dp),
                                            shape = RoundedCornerShape(5.dp),
                                            color = MaterialTheme.colorScheme.surface
                                        ) {
                                            if (!track.artworkUrl.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = track.artworkUrl,
                                                    contentDescription = "Обложка ${track.title}",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(1.dp))
                                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                            Text(
                                                track.title,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                if (track.isPlayable) track.artists + if (track.album.isBlank()) "" else " · ${track.album}" else "Недоступно для воспроизведения в текущем регионе",
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 11.sp
                                            )
                                        }
                                        Text(
                                            "Spotify",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        dispatchInboundIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dispatchInboundIntent(intent)
    }

    /** Handles the direct Spotify deep link and the legacy internal callback action. */
    private fun dispatchInboundIntent(inbound: Intent?) {
        if (inbound?.action == Intent.ACTION_VIEW) {
            val payload = inbound.dataString?.let(::parseSpotifyRedirectPayload)
            if (payload == null) {
                // Do not discard the PKCE verifier when an unrelated deep link reaches this activity.
                setIntent(Intent(this, SpotifyConnectActivity::class.java))
                status = "Glitchik получил неизвестную ссылку возврата Spotify. Проверь Redirect URI в Developer Dashboard."
                busy = false
                return
            }
            val callback = Intent(this, SpotifyConnectActivity::class.java).apply {
                action = ACTION_AUTH_CALLBACK
                putExtra(EXTRA_CODE, payload.code.orEmpty())
                putExtra(EXTRA_STATE, payload.state.orEmpty())
                putExtra(EXTRA_ERROR, payload.error.orEmpty())
            }
            handleAuthorizationIntent(callback)
            return
        }
        if (inbound?.action == ACTION_AUTH_CALLBACK) handleAuthorizationIntent(inbound)
        else loadStoredAccount()
    }

    private fun loadStoredAccount() {
        screenScope.launch {
            runCatching { oauthClient.getStoredAccount() }
                .onSuccess { saved ->
                    account = saved
                    status = if (saved == null) {
                        "Spotify пока не подключён."
                    } else {
                        "Подключение сохранено. Обновляю сохранённую медиатеку через официальный API…"
                    }
                    if (saved != null) {
                        refreshDevices()
                        syncSavedTracks()
                    }
                }
                .onFailure { error ->
                    // Keep the stored session intact. A transient /me failure must not look like logout.
                    status = error.message?.takeIf(String::isNotBlank)
                        ?: "Не удалось проверить сессию. Данные не удалены; повтори проверку."
                }
        }
    }

    private fun connectSpotify() {
        screenScope.launch {
            busy = true
            status = "Открываю страницу Spotify для подтверждения доступа…"
            runCatching { oauthClient.beginAuthorization(this@SpotifyConnectActivity) }
                .onSuccess {
                    status = "Подтверди доступ в Spotify. После согласия Glitchik откроется автоматически."
                }
                .onFailure { error ->
                    oauthClient.cancelPendingAuthorization()
                    status = error.message?.takeIf { it.isNotBlank() }
                        ?: "Не удалось начать вход Spotify. Проверь Redirect URI в настройках приложения."
                }
            busy = false
        }
    }

    private fun handleAuthorizationIntent(callbackIntent: android.content.Intent?) {
        if (callbackIntent?.action != ACTION_AUTH_CALLBACK) return
        val error = callbackIntent.getStringExtra(EXTRA_ERROR).orEmpty()
        val code = callbackIntent.getStringExtra(EXTRA_CODE).orEmpty()
        val state = callbackIntent.getStringExtra(EXTRA_STATE).orEmpty()
        callbackIntent.action = null
        callbackIntent.data = null
        setIntent(Intent(this, SpotifyConnectActivity::class.java))

        if (error.isNotBlank()) {
            screenScope.launch {
                busy = true
                runCatching { oauthClient.rejectAuthorizationError(state) }
                    .onSuccess {
                        status = if (error == "access_denied") {
                            "Вход Spotify отменён. Можно повторить подключение."
                        } else {
                            "Spotify вернул ошибку авторизации: " + error
                        }
                    }
                    .onFailure { failure ->
                        status = failure.message ?: "Не удалось проверить ответ Spotify."
                    }
                busy = false
            }
            return
        }
        if (code.isBlank() || state.isBlank()) {
            // A malformed callback has not proven ownership of the pending PKCE session.
            // Keep it intact; the next valid callback must still pass state verification.
            status = "Spotify вернул неполный ответ авторизации. Ожидающая PKCE-сессия сохранена; повтори вход."
            busy = false
            return
        }

        screenScope.launch {
            busy = true
            status = "Проверяю ответ Spotify и завершаю защищённый вход…"
            runCatching { oauthClient.completeAuthorization(code, state) }
                .onSuccess { connected ->
                    account = connected
                    status = "Spotify подключён: ${connected.displayName}. Проверяю Spotify Connect…"
                    refreshDevices()
                }
                .onFailure { failure ->
                    val savedSession = runCatching { oauthClient.hasStoredAuthorization() }.getOrDefault(false)
                    status = if (savedSession) {
                        "Токены сохранены, но не удалось загрузить профиль Spotify. Проверь сеть и нажми «Проверить сохранённую сессию». Причина: ${failure.message ?: "ошибка профиля"}"
                    } else {
                        failure.message?.takeIf(String::isNotBlank)
                            ?: "Не удалось завершить вход Spotify. Сверь Client ID и Redirect URI с Developer Dashboard."
                    }
                }
            busy = false
            if (account != null) syncSavedTracks()
        }
    }

    private fun refreshDevices() {
        screenScope.launch {
            runCatching { oauthClient.getConnectDevices() }
                .onSuccess { available ->
                    devices = available
                    selectedDeviceId = available.firstOrNull { it.isActive }?.id
                        ?: selectedDeviceId?.takeIf { id -> available.any { it.id == id } }
                    deviceStatus = if (available.isEmpty()) {
                        "Активных устройств Spotify Connect пока нет. Открой Spotify на устройстве и обнови список."
                    } else {
                        "Найдено устройств: ${available.size}. Выбери устройство, чтобы переключить воспроизведение."
                    }
                }
                .onFailure { error ->
                    deviceStatus = error.message ?: "Не удалось получить устройства Spotify Connect."
                }
        }
    }

    private fun activateDevice(device: SpotifyConnectDevice) {
        screenScope.launch {
            busy = true
            status = "Переключаю Spotify Connect на ${device.name}…"
            runCatching { oauthClient.transferPlayback(device.id, play = false) }
                .onSuccess {
                    selectedDeviceId = device.id
                    status = "Spotify Connect переключён на ${device.name}."
                    deviceStatus = "Подключено: ${device.name}"
                    refreshDevices()
                }
                .onFailure { error ->
                    status = error.message ?: "Не удалось переключить устройство Spotify Connect."
                }
            busy = false
        }
    }

    private fun playSavedTrack(track: SpotifySavedTrack) {
        if (!track.isPlayable) {
            status = "Эта композиция недоступна для воспроизведения в текущем регионе."
            return
        }
        screenScope.launch {
            busy = true
            status = "Запускаю «${track.title}» на активном Spotify Connect-устройстве…"
            runCatching { oauthClient.playTrack("spotify:track:${track.id}", selectedDeviceId) }
                .onSuccess {
                    val current = runCatching { oauthClient.getPlaybackState() }.getOrNull()
                    status = if (current?.track?.id == track.id && current.isPlaying) {
                        "Воспроизводится: ${track.title} · ${track.artists}"
                    } else {
                        "Spotify принял команду. Ожидаю подтверждения воспроизведения на устройстве."
                    }
                }
                .onFailure { error ->
                    status = error.message ?: "Не удалось запустить композицию Spotify."
                }
            busy = false
        }
    }

    private fun runPlaybackCommand(action: String) {
        screenScope.launch {
            busy = true
            status = when (action) {
                "previous" -> "Переключаю на предыдущую композицию…"
                "pause" -> "Ставлю Spotify на паузу…"
                "resume" -> "Возобновляю Spotify…"
                else -> "Переключаю на следующую композицию…"
            }
            runCatching {
                when (action) {
                    "previous" -> oauthClient.skipToPrevious()
                    "pause" -> oauthClient.pausePlayback()
                    "resume" -> oauthClient.resumePlayback()
                    else -> oauthClient.skipToNext()
                }
            }.onSuccess {
                val current = runCatching { oauthClient.getPlaybackState() }.getOrNull()
                status = when {
                    current == null -> "Spotify не сообщил об активном воспроизведении."
                    current.isPlaying -> "Spotify воспроизводит: ${current.track?.title ?: "контент другого типа"}"
                    else -> "Spotify подтвердил состояние паузы."
                }
            }.onFailure { error ->
                status = error.message ?: "Не удалось выполнить команду Spotify."
            }
            busy = false
        }
    }

    private fun syncSavedTracks() {
        screenScope.launch {
            busy = true
            loadedCount = 0
            totalCount = 0
            status = "Загружаю сохранённую медиатеку Spotify…"
            runCatching {
                oauthClient.getSavedTracks { loaded, total ->
                    loadedCount = loaded
                    totalCount = total
                }
            }
                .onSuccess { tracks ->
                    savedTracks = tracks
                    val cacheSaved = runCatching {
                        withContext(Dispatchers.IO) { libraryStore.saveSpotifyTracks(tracks) }
                    }.isSuccess
                    status = if (cacheSaved) {
                        "Синхронизировано ${tracks.size} треков. Метаданные сохранены локально; аудио Spotify API не передаёт."
                    } else {
                        "Получено ${tracks.size} треков, но локальный кэш не удалось обновить."
                    }
                }
                .onFailure { error ->
                    status = error.message?.takeIf { it.isNotBlank() }
                        ?: "Не удалось загрузить Liked Songs. Повтори попытку позже."
                }
            busy = false
        }
    }

    override fun onDestroy() {
        screenScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_AUTH_CALLBACK = "com.glitchik.app.action.SPOTIFY_AUTH_CALLBACK"
        const val EXTRA_CODE = "com.glitchik.app.extra.SPOTIFY_CODE"
        const val EXTRA_STATE = "com.glitchik.app.extra.SPOTIFY_STATE"
        const val EXTRA_ERROR = "com.glitchik.app.extra.SPOTIFY_ERROR"
    }
}
