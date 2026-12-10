package com.glitchik.app.integration

import android.app.DownloadManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.glitchik.app.DesignVisualPreset
import com.glitchik.app.ui.GlitchikMaterialTheme
import com.glitchik.app.player.PlaybackService
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun SoundCloudGlitchikTheme(
    preset: DesignVisualPreset,
    content: @Composable () -> Unit
) {
    val colors = preset.colors
    val background = Color(colors.backgroundTop)
    val foreground = Color(colors.text)
    val scheme = if (background.luminance() >= 0.45f) {
        lightColorScheme(
            primary = Color(colors.primary),
            onPrimary = Color(colors.onPrimary),
            secondary = Color(colors.secondary),
            background = background,
            surface = Color(colors.surfaceStrong),
            surfaceVariant = Color(colors.surface),
            onSurface = foreground,
            onSurfaceVariant = Color(colors.muted),
            outline = Color(colors.border)
        )
    } else {
        darkColorScheme(
            primary = Color(colors.primary),
            onPrimary = Color(colors.onPrimary),
            secondary = Color(colors.secondary),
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

private data class SoundCloudScreenState(
    val busy: Boolean = false,
    val status: String = "Подключи SoundCloud, чтобы загрузить собственные лайки и плейлисты.",
    val account: SoundCloudAccount? = null,
    val tracks: List<SoundCloudSavedTrack> = emptyList(),
    val recommendations: List<SoundCloudSavedTrack> = emptyList()
)

@UnstableApi
class SoundCloudConnectActivity : ComponentActivity() {
    private val screenState = mutableStateOf(SoundCloudScreenState())
    private val libraryStore by lazy { ProviderLibraryStore(applicationContext) }
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var oauthClient: SoundCloudOAuthClient
    private var gatewayUrl: String = ""
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        gatewayUrl = intent.getStringExtra(EXTRA_GATEWAY_URL)
            ?.takeIf(String::isNotBlank)
            ?: getSharedPreferences("glitchik_ui_preferences", MODE_PRIVATE)
                .getString("soundcloud_gateway_url", "").orEmpty()
        if (gatewayUrl.isBlank()) {
            screenState.value = screenState.value.copy(
                status = "Сначала укажи HTTPS-адрес SoundCloud gateway в Настройках и сохрани его."
            )
        } else {
            oauthClient = SoundCloudOAuthClient(applicationContext, gatewayUrl)
        }

        val savedPresetName = getSharedPreferences("glitchik_ui_preferences", MODE_PRIVATE)
            .getString("visual_preset", DesignVisualPreset.MATERIAL3_EXPRESSIVE.name)
        val selectedPreset = DesignVisualPreset.entries.firstOrNull { it.name == savedPresetName }
            ?: DesignVisualPreset.MATERIAL3_EXPRESSIVE
        val cachedTracks = libraryStore.loadSoundCloudTracks()
        if (cachedTracks.isNotEmpty()) {
            screenState.value = screenState.value.copy(
                tracks = cachedTracks,
                status = "Показан сохранённый список: ${cachedTracks.size} треков. Проверяю синхронизацию…"
            )
        }
        setContent {
            SoundCloudGlitchikTheme(selectedPreset) {
                SoundCloudLibraryScreen(
                    state = screenState.value,
                    onConnect = ::beginAuthorization,
                    onRefresh = ::loadLikedTracks,
                    onRelated = ::loadRelatedTracks,
                    onDisconnect = ::disconnectAccount,
                    onPlay = ::playTrack,
                    onDownload = ::downloadTrack,
                    onClose = { finish() }
                )
            }
        }
        handleAuthorizationIntent(intent)
        if (gatewayUrl.isNotBlank() && intent?.action != ACTION_AUTH_CALLBACK) {
            loadAccount()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAuthorizationIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        connectPlaybackController()
    }

    override fun onStop() {
        controllerFuture?.let(MediaController::releaseFuture)
        controllerFuture = null
        mediaController = null
        super.onStop()
    }

    override fun onDestroy() {
        activityScope.cancel()
        super.onDestroy()
    }

    @UnstableApi
    private fun connectPlaybackController() {
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    runCatching { future.get() }
                        .onSuccess { mediaController = it }
                        .onFailure { screenState.value = screenState.value.copy(status = "Медиасессия не подключилась: " + (it.message ?: "ошибка")) }
                }
            }
        }, MoreExecutors.directExecutor())
    }

    private fun beginAuthorization() {
        if (gatewayUrl.isBlank()) {
            screenState.value = screenState.value.copy(
                status = "Не задан SoundCloud gateway. Сохрани HTTPS-адрес в Настройках."
            )
            return
        }
        activityScope.launch {
            screenState.value = screenState.value.copy(busy = true, status = "Проверяю настройки OAuth gateway…")
            runCatching { oauthClient.buildAuthorizationUri() }
                .onSuccess { uri ->
                    screenState.value = screenState.value.copy(
                        busy = false,
                        status = "Открой SoundCloud и подтверди доступ для Глитчика."
                    )
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                }
                .onFailure { error ->
                    screenState.value = screenState.value.copy(
                        busy = false,
                        status = error.message ?: "Не удалось начать вход SoundCloud."
                    )
                }
        }
    }

    private fun handleAuthorizationIntent(intent: Intent?) {
        if (intent?.action != ACTION_AUTH_CALLBACK) return
        val error = intent.getStringExtra(EXTRA_ERROR)
        if (!error.isNullOrBlank()) {
            screenState.value = screenState.value.copy(
                status = if (error == "access_denied") "Вход SoundCloud отменён пользователем."
                else "SoundCloud вернул ошибку авторизации: " + error
            )
            intent.action = null
            return
        }
        val code = intent.getStringExtra(EXTRA_CODE).orEmpty()
        val state = intent.getStringExtra(EXTRA_STATE).orEmpty()
        if (code.isBlank() || state.isBlank()) {
            screenState.value = screenState.value.copy(
                status = "SoundCloud вернул неполный ответ. Повтори подключение."
            )
            intent.action = null
            return
        }
        if (gatewayUrl.isBlank()) {
            gatewayUrl = getSharedPreferences("glitchik_ui_preferences", MODE_PRIVATE)
                .getString("soundcloud_gateway_url", "").orEmpty()
        }
        if (gatewayUrl.isBlank()) {
            screenState.value = screenState.value.copy(status = "SoundCloud gateway не настроен.")
            intent.action = null
            return
        }
        if (!::oauthClient.isInitialized) {
            oauthClient = SoundCloudOAuthClient(applicationContext, gatewayUrl)
        }
        intent.action = null
        activityScope.launch {
            screenState.value = screenState.value.copy(busy = true, status = "Завершаю OAuth и проверяю профиль…")
            runCatching { oauthClient.completeAuthorization(code, state) }
                .onSuccess { account ->
                    screenState.value = screenState.value.copy(
                        busy = false,
                        account = account,
                        status = "Подключён аккаунт " + account.username + ". Загружаю лайки…"
                    )
                    loadLikedTracks()
                }
                .onFailure { error ->
                    screenState.value = screenState.value.copy(
                        busy = false,
                        status = error.message ?: "Не удалось завершить вход SoundCloud."
                    )
                }
        }
    }

    private fun loadAccount() {
        if (!::oauthClient.isInitialized) return
        activityScope.launch {
            runCatching { oauthClient.getStoredAccount() }
                .onSuccess { account ->
                    screenState.value = screenState.value.copy(
                        account = account,
                        status = if (account == null) "SoundCloud пока не подключён."
                        else "Подключён аккаунт " + account.username + "."
                    )
                    if (account != null) loadLikedTracks()
                }
                .onFailure { error ->
                    screenState.value = screenState.value.copy(
                        status = error.message ?: "Не удалось проверить SoundCloud-сессию."
                    )
                }
        }
    }

    private fun loadLikedTracks() {
        if (!::oauthClient.isInitialized) return
        activityScope.launch {
            screenState.value = screenState.value.copy(busy = true, status = "Загружаю лайки SoundCloud…")
            runCatching {
                oauthClient.getLikedTracks { loaded, page ->
                    runOnUiThread {
                        screenState.value = screenState.value.copy(
                            status = "Загружено " + loaded + " треков · страница " + page
                        )
                    }
                }
            }.onSuccess { tracks ->
                val cacheSaved = runCatching {
                    withContext(Dispatchers.IO) { libraryStore.saveSoundCloudTracks(tracks) }
                }.isSuccess
                screenState.value = screenState.value.copy(
                    busy = false,
                    tracks = tracks,
                    status = if (cacheSaved) {
                        "Синхронизировано ${tracks.size} треков SoundCloud. Список сохранён на устройстве."
                    } else {
                        "Получено ${tracks.size} треков SoundCloud, но локальный кэш не удалось обновить."
                    }
                )
            }.onFailure { error ->
                screenState.value = screenState.value.copy(
                    busy = false,
                    status = error.message ?: "Не удалось загрузить лайки SoundCloud."
                )
            }
        }
    }

    private fun loadRelatedTracks(track: SoundCloudSavedTrack) {
        if (!::oauthClient.isInitialized) return
        activityScope.launch {
            screenState.value = screenState.value.copy(
                busy = true,
                status = "Подбираю похожие композиции к «" + track.title + "»…"
            )
            runCatching { oauthClient.getRelatedTracks(track.id) }
                .onSuccess { recommendations ->
                    screenState.value = screenState.value.copy(
                        busy = false,
                        recommendations = recommendations,
                        status = "SoundCloud предложил " + recommendations.size + " похожих треков."
                    )
                }
                .onFailure { error ->
                    screenState.value = screenState.value.copy(
                        busy = false,
                        status = error.message ?: "Не удалось получить рекомендации SoundCloud."
                    )
                }
        }
    }

    private fun playTrack(track: SoundCloudSavedTrack) {
        val controller = mediaController
        if (controller == null) {
            screenState.value = screenState.value.copy(status = "Медиасессия ещё подключается. Повтори нажатие.")
            return
        }
        activityScope.launch {
            screenState.value = screenState.value.copy(busy = true, status = "Получаю разрешённый поток SoundCloud…")
            runCatching { oauthClient.resolveStream(track.id) }
                .onSuccess { stream ->
                    val item = MediaItem.Builder()
                        .setMediaId(track.id)
                        .setUri(stream.url)
                        .setMimeType(stream.mimeType)
                        .setMediaMetadata(
                            MediaMetadata.Builder()
                                .setTitle(track.title)
                                .setArtist(track.artist)
                                .setArtworkUri(track.artworkUrl?.let(Uri::parse))
                                .setExtras(android.os.Bundle().apply {
                                    putString("source", "SoundCloud")
                                    putString("source_url", track.permalinkUrl)
                                    putString("attribution", "SoundCloud · " + track.artist)
                                })
                                .build()
                        )
                        .build()
                    controller.setMediaItem(item)
                    controller.prepare()
                    controller.play()
                    screenState.value = screenState.value.copy(
                        busy = false,
                        status = "Воспроизведение в Глитчике: " + track.title
                    )
                }
                .onFailure { error ->
                    screenState.value = screenState.value.copy(
                        busy = false,
                        status = error.message ?: "Не удалось запустить SoundCloud-трек."
                    )
                }
        }
    }

    private fun downloadTrack(track: SoundCloudSavedTrack) {
        if (!track.downloadable) {
            screenState.value = screenState.value.copy(
                status = "Автор не разрешил скачивание этого трека."
            )
            return
        }
        activityScope.launch {
            screenState.value = screenState.value.copy(busy = true, status = "Проверяю право на скачивание у SoundCloud…")
            runCatching { oauthClient.downloadEndpoint(track.id) }
                .onSuccess { (url, accessToken) ->
                    runCatching {
                        val request = DownloadManager.Request(Uri.parse(url))
                            .addRequestHeader("Authorization", "Bearer " + accessToken)
                            .setTitle(track.title)
                            .setDescription("Глитчик · SoundCloud · " + track.artist)
                            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        val manager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                        manager.enqueue(request)
                    }.onSuccess {
                        screenState.value = screenState.value.copy(
                            busy = false,
                            status = "Загрузка добавлена: " + track.title
                        )
                    }.onFailure { error ->
                        screenState.value = screenState.value.copy(
                            busy = false,
                            status = error.message ?: "Не удалось поставить скачивание в очередь."
                        )
                    }
                }
                .onFailure { error ->
                    screenState.value = screenState.value.copy(
                        busy = false,
                        status = error.message ?: "SoundCloud не разрешил скачать этот трек."
                    )
                }
        }
    }

    private fun disconnectAccount() {
        activityScope.launch {
            screenState.value = screenState.value.copy(busy = true, status = "Отключаю SoundCloud…")
            runCatching { oauthClient.disconnect() }
                .onSuccess {
                    libraryStore.clearSoundCloudTracks()
                    screenState.value = SoundCloudScreenState(
                        status = "SoundCloud отключён; локальные токены и кэш библиотеки удалены. Локальные аудиофайлы не затронуты."
                    )
                }
                .onFailure { error ->
                    libraryStore.clearSoundCloudTracks()
                    screenState.value = SoundCloudScreenState(
                        status = "Локальные токены удалены, но серверный отзыв доступа не подтверждён: " +
                            (error.message ?: "ошибка gateway")
                    )
                }
        }
    }

    companion object {
        const val EXTRA_GATEWAY_URL = "com.glitchik.app.extra.SOUNDCLOUD_GATEWAY_URL"
        const val ACTION_AUTH_CALLBACK = "com.glitchik.app.action.SOUNDCLOUD_AUTH_CALLBACK"
        const val EXTRA_CODE = "com.glitchik.app.extra.SOUNDCLOUD_CODE"
        const val EXTRA_STATE = "com.glitchik.app.extra.SOUNDCLOUD_STATE"
        const val EXTRA_ERROR = "com.glitchik.app.extra.SOUNDCLOUD_ERROR"
    }
}

@androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])
class SoundCloudRedirectActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        forwardCallback(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        forwardCallback(intent)
    }

    private fun forwardCallback(callback: Intent?) {
        val data = callback?.data
        val target = Intent(this, SoundCloudConnectActivity::class.java).apply {
            action = SoundCloudConnectActivity.ACTION_AUTH_CALLBACK
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(SoundCloudConnectActivity.EXTRA_CODE, data?.getQueryParameter("code").orEmpty())
            putExtra(SoundCloudConnectActivity.EXTRA_STATE, data?.getQueryParameter("state").orEmpty())
            putExtra(SoundCloudConnectActivity.EXTRA_ERROR, data?.getQueryParameter("error").orEmpty())
        }
        startActivity(target)
        finish()
    }
}

@Composable
private fun SoundCloudLibraryScreen(
    state: SoundCloudScreenState,
    onConnect: () -> Unit,
    onRefresh: () -> Unit,
    onDisconnect: () -> Unit,
    onRelated: (SoundCloudSavedTrack) -> Unit,
    onPlay: (SoundCloudSavedTrack) -> Unit,
    onDownload: (SoundCloudSavedTrack) -> Unit,
    onClose: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("SoundCloud", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        state.account?.username ?: "Личная медиатека",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(onClick = onClose) { Text("Закрыть") }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Text(state.status, style = MaterialTheme.typography.bodyMedium)
                    if (state.busy) {
                        Spacer(Modifier.height(9.dp))
                        CircularProgressIndicator()
                    }
                    Spacer(Modifier.height(10.dp))
                    if (state.account == null) {
                        Button(onClick = onConnect, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
                            Text("Войти через SoundCloud")
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onRefresh, enabled = !state.busy, modifier = Modifier.weight(1f)) {
                                Text("Обновить лайки")
                            }
                            OutlinedButton(onClick = onDisconnect, enabled = !state.busy) {
                                Text("Отключить")
                            }
                        }
                    }
                }
            }

            Text(
                "Понравившиеся треки · " + state.tracks.size,
                style = MaterialTheme.typography.titleMedium
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.tracks, key = { it.id }) { track ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                                Text(
                                    track.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                if (track.playable) {
                                    Button(onClick = { onPlay(track) }, enabled = !state.busy) {
                                        Text("Играть")
                                    }
                                } else {
                                    Text("Недоступно", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = { onRelated(track) },
                                    enabled = !state.busy
                                ) { Text("Похожие") }
                            }
                        }
                        if (track.downloadable) {
                            OutlinedButton(
                                onClick = { onDownload(track) },
                                enabled = !state.busy,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Скачать · разрешено автором")
                            }
                        }
                    }
                }
                if (state.recommendations.isNotEmpty()) {
                    item {
                        Text(
                            "Рекомендации SoundCloud · " + state.recommendations.size,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    items(state.recommendations, key = { "related:" + it.id }) { track ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(track.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                                    Text(
                                        track.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                if (track.playable) {
                                    Button(onClick = { onPlay(track) }, enabled = !state.busy) {
                                        Text("Играть")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
