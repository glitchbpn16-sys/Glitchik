package com.glitch.jellybridge

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Explicitly user-started local MCP service.
 * It keeps the loopback-only editor endpoint alive while the user switches to an MCP client.
 * No periodic work, wake lock or external network binding is used.
 */
class EditorMcpService : Service() {
    private var server: EditorMcpServer? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopServer()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf(startId)
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val token = intent.getStringExtra(EXTRA_TOKEN).orEmpty()
                if (token.length < 24) {
                    EditorMcpRuntime.status = "Не удалось запустить MCP: отсутствует корректный токен."
                    EditorMcpRuntime.starting = false
                    EditorMcpRuntime.token = ""
                    stopSelf(startId)
                    return START_NOT_STICKY
                }
                if (server != null) {
                    EditorMcpRuntime.starting = false
                    EditorMcpRuntime.running = true
                    EditorMcpRuntime.token = token
                    return START_NOT_STICKY
                }

                runCatching {
                    // Promote before binding the local socket so Android can keep this
                    // explicitly user-started endpoint alive while the user switches apps.
                    startForegroundCompat()
                    val instance = EditorMcpServer()
                    instance.start(token)
                    server = instance
                    EditorMcpRuntime.token = token
                    EditorMcpRuntime.running = true
                    EditorMcpRuntime.status =
                        "MCP активен на 127.0.0.1:${EditorMcpServer.PORT}. Остановить можно в приложении или через системное уведомление."
                }.onFailure { error ->
                    server?.stop()
                    server = null
                    EditorMcpRuntime.running = false
                    EditorMcpRuntime.token = ""
                    EditorMcpRuntime.status =
                        "Ошибка запуска MCP: " + (error.message ?: "неизвестная ошибка")
                    runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
                    stopSelf(startId)
                }.also {
                    EditorMcpRuntime.starting = false
                }
            }
            else -> {
                stopSelf(startId)
                return START_NOT_STICKY
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopServer()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun stopServer() {
        runCatching { server?.stop() }
        server = null
        EditorMcpRuntime.running = false
        EditorMcpRuntime.starting = false
        EditorMcpRuntime.token = ""
        EditorMcpRuntime.status = "MCP остановлен."
    }

    private fun startForegroundCompat() {
        val stopIntent = Intent(this, EditorMcpService::class.java).setAction(ACTION_STOP)
        val stopPendingIntent = PendingIntent.getService(
            this,
            9001,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("Jelly Bridge MCP")
            .setContentText("Локальное подключение AI-инструментов активно")
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "Остановить", stopPendingIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Jelly Bridge MCP",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Показывает, когда пользователь включил локальный MCP-сервер."
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    companion object {
        const val ACTION_START = "com.glitch.jellybridge.action.START_MCP"
        const val ACTION_STOP = "com.glitch.jellybridge.action.STOP_MCP"
        const val EXTRA_TOKEN = "mcp_token"
        private const val CHANNEL_ID = "jelly_bridge_mcp"
        private const val NOTIFICATION_ID = 8765

        fun start(context: Context, token: String) {
            val intent = Intent(context, EditorMcpService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_TOKEN, token)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, EditorMcpService::class.java).setAction(ACTION_STOP)
            )
        }
    }
}

object EditorMcpRuntime {
    var running by mutableStateOf(false)
    var starting by mutableStateOf(false)
    var token by mutableStateOf("")
    var status by mutableStateOf("MCP выключен.")
}
