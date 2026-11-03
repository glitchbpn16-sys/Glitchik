package com.glitchik.app.integration

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Icon
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class SpotifyConnectActivity : ComponentActivity() {
    private val screenScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val oauthClient by lazy { SpotifyOAuthClient(applicationContext) }

    private var account by mutableStateOf<SpotifyAccount?>(null)
    private var savedTracks by mutableStateOf<List<SpotifySavedTrack>>(emptyList())
    private var status by mutableStateOf("Проверяю сохранённое подключение…")
    private var busy by mutableStateOf(false)
    private var loadedCount by mutableStateOf(0)
    private var totalCount by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        Text(
                            "Spotify",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            "Подключение и быстрые переходы к сохранённой музыке",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(16.dp))

                        val currentAccount = account
                        if (currentAccount == null) {
                            Button(
                                onClick = { connectSpotify() },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Войти через Spotify")
                            }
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
                                        Button(
                                            onClick = { syncSavedTracks() },
                                            enabled = !busy,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Загрузить любимые")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                oauthClient.disconnect()
                                                account = null
                                                savedTracks = emptyList()
                                                loadedCount = 0
                                                totalCount = 0
                                                status = "Аккаунт отключён, данные Spotify удалены из экрана."
                                            },
                                            enabled = !busy
                                        ) {
                                            Text("Отключить")
                                        }
                                    }
                                }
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
                        if (savedTracks.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Сохранённые треки · ${savedTracks.size}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                "Нажми на строку, чтобы открыть трек в Spotify.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            items(savedTracks, key = { it.id }) { track ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(15.dp))
                                        .clickable { openInSpotify(track) },
                                    shape = RoundedCornerShape(15.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(11.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Filled.MusicNote,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(Modifier.size(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                track.title,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                track.artists,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 12.sp
                                            )
                                            if (track.album.isNotBlank()) {
                                                Text(
                                                    track.album,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }
                                        Text(
                                            "Spotify ↗",
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Список загружается по запросу и хранится только в памяти экрана. Глитчик не скачивает и не воспроизводит аудио Spotify; каждая запись ведёт в официальный Spotify. После закрытия экрана данные списка не сохраняются.",
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        screenScope.launch {
            runCatching { oauthClient.getStoredAccount() }
                .onSuccess { saved ->
                    account = saved
                    status = if (saved == null) {
                        "Spotify пока не подключён."
                    } else {
                        "Подключение сохранено на этом устройстве. Список можно загрузить отдельно."
                    }
                }
                .onFailure {
                    account = null
                    status = "Не удалось проверить сессию. Можно подключить аккаунт заново."
                }
        }
    }

    private fun connectSpotify() {
        screenScope.launch {
            busy = true
            status = "Открой Spotify в браузере и подтверди доступ…"
            runCatching { oauthClient.connect(this@SpotifyConnectActivity) }
                .onSuccess { connected ->
                    account = connected
                    status = "Подключение завершено. Теперь можно загрузить сохранённые треки."
                }
                .onFailure { error ->
                    status = error.message?.takeIf { it.isNotBlank() }
                        ?: "Не удалось подключить Spotify. Попробуй ещё раз."
                }
            busy = false
        }
    }

    private fun syncSavedTracks() {
        screenScope.launch {
            busy = true
            loadedCount = 0
            totalCount = 0
            status = "Загружаю список из Spotify…"
            runCatching {
                oauthClient.getSavedTracks { loaded, total ->
                    loadedCount = loaded
                    totalCount = total
                }
            }
                .onSuccess { tracks ->
                    savedTracks = tracks
                    status = "Список получен. Треков: ${tracks.size}. Выбери композицию, чтобы открыть её в Spotify."
                }
                .onFailure { error ->
                    status = error.message?.takeIf { it.isNotBlank() }
                        ?: "Не удалось загрузить список Spotify. Повтори попытку позже."
                }
            busy = false
        }
    }

    private fun openInSpotify(track: SpotifySavedTrack) {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(track.spotifyUrl)))
        }.onFailure {
            Toast.makeText(
                this,
                "Не удалось открыть Spotify. Проверь, установлено ли приложение.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onDestroy() {
        screenScope.cancel()
        super.onDestroy()
    }
}
