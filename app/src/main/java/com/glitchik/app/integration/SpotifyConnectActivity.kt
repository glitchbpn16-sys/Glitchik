package com.glitchik.app.integration

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class SpotifyConnectActivity : ComponentActivity() {
    private val screenScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val oauthClient by lazy { SpotifyOAuthClient(applicationContext) }

    private var account by mutableStateOf<SpotifyAccount?>(null)
    private var status by mutableStateOf("Проверяю сохранённое подключение…")
    private var busy by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                "Spotify",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Подключение через официальный экран Spotify",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(20.dp))

                            if (busy) {
                                LinearProgressIndicator(Modifier.fillMaxWidth())
                                Spacer(Modifier.height(14.dp))
                            }

                            val currentAccount = account
                            if (currentAccount != null) {
                                Text(
                                    "Подключён аккаунт",
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    currentAccount.displayName,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    "ID: " + currentAccount.id,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(14.dp))
                                OutlinedButton(
                                    onClick = {
                                        oauthClient.disconnect()
                                        account = null
                                        status = "Аккаунт Spotify отключён на этом устройстве."
                                    },
                                    enabled = !busy,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Отключить аккаунт")
                                }
                            } else {
                                Button(
                                    onClick = { connectSpotify() },
                                    enabled = !busy,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors()
                                ) {
                                    Text("Войти через Spotify")
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                            Text(
                                status,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "Подключение открывает доступ только к данным, разрешённым API и выданным тобой правам. Оно не включает воспроизведение защищённых Spotify-потоков внутри Глитчика.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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
                        "Подключение сохранено на этом устройстве."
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
                    status = "Подключение завершено. Токены сохранены в защищённом хранилище Android."
                }
                .onFailure { error ->
                    status = error.message?.takeIf { it.isNotBlank() }
                        ?: "Не удалось подключить Spotify. Попробуй ещё раз."
                }
            busy = false
        }
    }

    override fun onDestroy() {
        screenScope.cancel()
        super.onDestroy()
    }
}
