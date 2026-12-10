package com.glitchik.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * YouTube and YouTube Music search results are played through YouTube's
 * official visible embedded player. This deliberately does not extract audio,
 * remove ads, hide the video, or provide background playback.
 */
class YouTubeEmbeddedPlayerActivity : ComponentActivity() {
    private var playerWebView: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val videoId = extractYouTubeVideoId(
            intent.getStringExtra(EXTRA_VIDEO_ID).orEmpty()
        )
        if (videoId == null) {
            finish()
            return
        }

        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "YouTube Music" }
        val creator = intent.getStringExtra(EXTRA_CREATOR).orEmpty()
        val providerLabel = intent.getStringExtra(EXTRA_PROVIDER_LABEL)
            ?.takeIf(String::isNotBlank)
            ?: "YOUTUBE MUSIC"

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFFFF5252),
                    onPrimary = Color.Black,
                    background = Color(0xFF121212),
                    surface = Color(0xFF1E1E1E),
                    onBackground = Color.White,
                    onSurface = Color.White,
                    onSurfaceVariant = Color(0xFFB3B3B3)
                )
            ) {
                YouTubePlayerScreen(
                    title = title,
                    creator = creator,
                    providerLabel = providerLabel,
                    onBack = { finish() },
                    createPlayer = {
                        createPlayerWebView(videoId)
                    }
                )
            }
        }
    }

    private fun createPlayerWebView(videoId: String): WebView {
        playerWebView?.let { return it }
        return WebView(this).apply {
            setBackgroundColor(AndroidColor.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            webChromeClient = WebChromeClient()
            webViewClient = WebViewClient()
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            loadDataWithBaseURL(
                APP_REFERER,
                buildEmbedHtml(videoId),
                "text/html",
                "UTF-8",
                null
            )
            playerWebView = this
        }
    }

    override fun onPause() {
        playerWebView?.evaluateJavascript("window.glitchikPauseYouTube && window.glitchikPauseYouTube();", null)
        playerWebView?.onPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        playerWebView?.onResume()
    }

    override fun onDestroy() {
        playerWebView?.let { webView ->
            webView.evaluateJavascript("window.glitchikPauseYouTube && window.glitchikPauseYouTube();", null)
            webView.stopLoading()
            webView.loadUrl("about:blank")
            webView.removeAllViews()
            webView.destroy()
        }
        playerWebView = null
        super.onDestroy()
    }

    private fun buildEmbedHtml(videoId: String): String = """
        <!doctype html>
        <html lang="en">
        <head>
          <meta charset="utf-8">
          <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
          <meta name="referrer" content="strict-origin-when-cross-origin">
          <style>
            html, body, #player-container {
              margin: 0;
              padding: 0;
              width: 100%;
              height: 100%;
              overflow: hidden;
              background: #000;
            }
            iframe { width: 100%; height: 100%; border: 0; }
          </style>
        </head>
        <body>
          <div id="player-container">
            <div id="player"></div>
          </div>
          <script>
            var player;
            function onYouTubeIframeAPIReady() {
              player = new YT.Player('player', {
                width: '100%',
                height: '100%',
                videoId: '$videoId',
                playerVars: {
                  autoplay: 1,
                  controls: 1,
                  playsinline: 1,
                  rel: 0,
                  origin: '$APP_ORIGIN'
                },
                events: {
                  onReady: function(event) { event.target.playVideo(); }
                }
              });
            }
            window.glitchikPauseYouTube = function() {
              if (player && typeof player.pauseVideo === 'function') player.pauseVideo();
            };
          </script>
          <script src="https://www.youtube.com/iframe_api"></script>
        </body>
        </html>
    """.trimIndent()

    companion object {
        const val EXTRA_VIDEO_ID = "com.glitchik.app.extra.YOUTUBE_VIDEO_ID"
        const val EXTRA_TITLE = "com.glitchik.app.extra.YOUTUBE_TITLE"
        const val EXTRA_CREATOR = "com.glitchik.app.extra.YOUTUBE_CREATOR"
        const val EXTRA_PROVIDER_LABEL = "com.glitchik.app.extra.YOUTUBE_PROVIDER_LABEL"
        private const val APP_ORIGIN = "https://com.glitchik.app"
        private const val APP_REFERER = "https://com.glitchik.app/"
    }
}

@Composable
private fun YouTubePlayerScreen(
    title: String,
    creator: String,
    providerLabel: String,
    onBack: () -> Unit,
    createPlayer: () -> WebView
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
    ) {
        val reservedHeight = 178.dp
        val availablePlayerHeight = (maxHeight - reservedHeight).coerceAtLeast(200.dp)
        val preferredPlayerHeight = maxWidth * 9f / 16f
        val playerHeight = minOf(preferredPlayerHeight.coerceAtLeast(200.dp), availablePlayerHeight)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.Filled.ArrowBack,
                        contentDescription = "Назад",
                        tint = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        providerLabel,
                        color = Color(0xFFFF5252),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        title,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (creator.isNotBlank()) {
                        Text(
                            creator,
                            color = Color(0xFFB3B3B3),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            AndroidView(
                factory = { createPlayer() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(playerHeight)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "Воспроизведение остаётся внутри Glitchik через официальный плеер YouTube. Его элементы управления и реклама не изменяются.",
                color = Color(0xFFB3B3B3),
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
            Spacer(Modifier.weight(1f))
            Text(
                "Плеер должен оставаться видимым на экране. Фоновое воспроизведение и отделение аудио от видео не поддерживаются.",
                color = Color(0xFF858585),
                fontSize = 10.sp,
                lineHeight = 14.sp
            )
        }
    }
}
