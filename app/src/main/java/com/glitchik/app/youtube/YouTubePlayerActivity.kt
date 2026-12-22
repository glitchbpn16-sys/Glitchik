package com.glitchik.app.youtube

import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.Gravity
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Video player built on YouTube's official embedded player (iframe API).
 *
 * What this activity does and does NOT do:
 * * Plays via the official YouTube embed player — no stream extraction, no
 *   DRM interaction, no download of protected media.
 * * Supports Picture-in-Picture, lock-screen / headset media keys through a
 *   platform MediaSession, background audio while the activity is alive.
 * * SponsorBlock: segments are fetched from the public API and skipped
 *   through the embed player's public seekTo(); SponsorBlock never mixes
 *   with YouTube advertising.
 * * Quality selection is best-effort (YouTube negotiates quality for
 *   embeds); audio-track selection is not exposed by the embed API — the UI
 *   says so instead of showing fake controls.
 */
class YouTubePlayerActivity : ComponentActivity() {

    companion object {
        const val EXTRA_VIDEO_ID = "video_id"
        const val EXTRA_TITLE = "title"
        const val EXTRA_CHANNEL = "channel"
        const val EXTRA_ARTWORK = "artwork"
        const val EXTRA_SPEED = "speed"
        const val EXTRA_CAPTIONS = "captions"
        const val EXTRA_QUALITY = "quality"
        const val EXTRA_SB_ENABLED = "sb_enabled"
        const val EXTRA_SB_AUTOSKIP = "sb_autoskip"
        const val EXTRA_SB_TIMELINE = "sb_timeline"
        const val EXTRA_SB_CATEGORIES = "sb_categories"

        private const val STATE_PLAYING = 1
        private const val STATE_PAUSED = 2
        private const val STATE_ENDED = 0
    }

    private lateinit var webView: WebView
    private lateinit var overlay: FrameLayout
    private lateinit var store: YouTubeStore
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var mediaSession: MediaSession? = null
    private var videoId: String = ""
    private var videoTitle: String = ""
    private var videoChannel: String = ""
    private var isPlaying: Boolean = false
    private var positionSec: Double = 0.0
    private var durationSec: Double = 0.0
    private var lastSessionUpdateMs: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = YouTubeStore(this)
        videoId = intent.getStringExtra(EXTRA_VIDEO_ID).orEmpty()
        videoTitle = intent.getStringExtra(EXTRA_TITLE) ?: "YouTube"
        videoChannel = intent.getStringExtra(EXTRA_CHANNEL) ?: "YouTube"
        if (videoId.isBlank()) {
            finish()
            return
        }

        overlay = FrameLayout(this)
        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.mediaPlaybackRequiresUserGesture = false
        webView.settings.allowFileAccess = true
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                applyPlayerSettings()
                fetchSponsorSegments()
            }
        }
        webView.addJavascriptInterface(Bridge(), "AndroidBridge")
        overlay.addView(
            webView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        addOverlayBar()
        setContentView(overlay)

        setupMediaSession()
        webView.loadUrl("file:///android_asset/youtube_player.html?vid=" +
            java.net.URLEncoder.encode(videoId, "UTF-8"))
    }

    private fun addOverlayBar() {
        val bar = FrameLayout(this)
        val title = TextView(this).apply {
            text = "$videoTitle\n$videoChannel"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 13f
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(6), dp(14), dp(6))
        }
        val params = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP
        )
        bar.addView(title, params)

        val close = ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setBackgroundColor(0x66000000)
            setOnClickListener { finish() }
        }
        val closeParams = FrameLayout.LayoutParams(dp(40), dp(40), Gravity.TOP or Gravity.END)
        closeParams.topMargin = dp(8)
        closeParams.rightMargin = dp(8)
        bar.addView(close, closeParams)

        overlay.addView(
            bar,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP
            )
        )
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    // ---- SponsorBlock ----

    private fun fetchSponsorSegments() {
        val enabled = intent.getBooleanExtra(EXTRA_SB_ENABLED, true)
        val categories = try {
            JSONArray(intent.getStringExtra(EXTRA_SB_CATEGORIES) ?: "[]").let { arr ->
                buildSet { for (i in 0 until arr.length()) arr.optString(i)?.takeIf { it.isNotBlank() }?.let { add(it) } }
            }
        } catch (_: Exception) {
            emptySet()
        }
        val autoSkip = intent.getBooleanExtra(EXTRA_SB_AUTOSKIP, true)
        val timeline = intent.getBooleanExtra(EXTRA_SB_TIMELINE, true)
        evaluateJs(
            "setSponsorOptions(" + JSONObject()
                .put("categories", JSONArray(categories.toList()))
                .put("autoSkip", autoSkip)
                .put("timeline", timeline) + ")"
        )
        if (!enabled || categories.isEmpty()) return
        scope.launch(Dispatchers.IO) {
            val result = SponsorBlockClient.fetchSegments(videoId, categories, enabled)
            result.onSuccess { segments ->
                val json = JSONArray()
                segments.forEach { s ->
                    json.put(
                        JSONObject()
                            .put("category", s.category)
                            .put("startSec", s.startSec)
                            .put("endSec", s.endSec)
                    )
                }
                val payload = JSONObject().put("segments", json).toString()
                runOnUiThread { evaluateJs("setSegments(" + payload.escapeForJs() + ")") }
            }
            result.onFailure { error ->
                // Show the real reason; segments may simply not exist (404 is
                // already mapped to an empty success).
                runOnUiThread {
                    evaluateJs("note(" + ("SponsorBlock: " + (error.message ?: "нет данных")).escapeForJs() + ")")
                }
            }
        }
    }

    // ---- JS bridge ----

    inner class Bridge {
        @JavascriptInterface
        fun onPlayerEvent(type: String, value: String) {
            runOnUiThread {
                when (type) {
                    "state" -> {
                        val state = value.toIntOrNull() ?: -1
                        isPlaying = state == STATE_PLAYING
                        if (state == STATE_ENDED) updateSessionState(PlaybackState.STATE_STOPPED)
                        else updateSessionState(
                            if (isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
                        )
                    }
                    "error" -> updateSessionState(PlaybackState.STATE_ERROR)
                }
            }
        }

        @JavascriptInterface
        fun onProgress(position: Double, duration: Double, state: Int) {
            runOnUiThread {
                positionSec = position
                durationSec = duration
                isPlaying = state == STATE_PLAYING
                val now = System.currentTimeMillis()
                if (now - lastSessionUpdateMs >= 1000) {
                    lastSessionUpdateMs = now
                    updateSessionState(
                        when {
                            state == STATE_PLAYING -> PlaybackState.STATE_PLAYING
                            state == STATE_PAUSED -> PlaybackState.STATE_PAUSED
                            state == STATE_ENDED -> PlaybackState.STATE_STOPPED
                            else -> PlaybackState.STATE_NONE
                        }
                    )
                }
            }
        }
    }

    private fun evaluateJs(script: String) {
        if (!::webView.isInitialized) return
        webView.evaluateJavascript(script, null)
    }

    // ---- MediaSession (lock screen / Bluetooth / media keys) ----

    private fun setupMediaSession() {
        mediaSession = MediaSession(this, "GlitchikYouTube").apply {
            setMetadata(
                MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, videoTitle)
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, videoChannel)
                    .putLong(
                        MediaMetadata.METADATA_KEY_DURATION,
                        (durationSec * 1000).toLong()
                    )
                    .build()
            )
            setPlaybackState(
                PlaybackState.Builder()
                    .setActions(
                        PlaybackState.ACTION_PLAY or
                            PlaybackState.ACTION_PAUSE or
                            PlaybackState.ACTION_PLAY_PAUSE or
                            PlaybackState.ACTION_SEEK_TO or
                            PlaybackState.ACTION_STOP
                    )
                    .setState(PlaybackState.STATE_PAUSED, 0, 1f)
                    .build()
            )
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    evaluateJs("play()")
                    isPlaying = true
                    updateSessionState(PlaybackState.STATE_PLAYING)
                }

                override fun onPause() {
                    evaluateJs("pause()")
                    isPlaying = false
                    updateSessionState(PlaybackState.STATE_PAUSED)
                }

                override fun onStop() {
                    evaluateJs("pause()")
                    finish()
                }

                override fun onSeekTo(pos: Long) {
                    val sec = pos / 1000.0
                    positionSec = sec
                    evaluateJs("seek($sec)")
                    updateSessionState(PlaybackState.STATE_PLAYING)
                }
            })
            isActive = true
        }
        // Best-effort artwork for lock screen.
        val artworkUrl = intent.getStringExtra(EXTRA_ARTWORK)
        if (!artworkUrl.isNullOrBlank()) {
            scope.launch(Dispatchers.IO) {
                try {
                    val connection = URL(artworkUrl).openConnection() as HttpURLConnection
                    connection.connectTimeout = 8_000
                    connection.readTimeout = 8_000
                    val stream = connection.inputStream
                    val bitmap = BitmapFactory.decodeStream(stream)
                    stream.close()
                    connection.disconnect()
                    if (bitmap != null) {
                        runOnUiThread {
                            mediaSession?.setMetadata(
                                MediaMetadata.Builder()
                                    .putString(MediaMetadata.METADATA_KEY_TITLE, videoTitle)
                                    .putString(MediaMetadata.METADATA_KEY_ARTIST, videoChannel)
                                    .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, bitmap)
                                    .putLong(
                                        MediaMetadata.METADATA_KEY_DURATION,
                                        (durationSec * 1000).toLong()
                                    )
                                    .build()
                            )
                        }
                    }
                } catch (_: Exception) {
                    // Artwork is optional; playback continues without it.
                }
            }
        }
    }

    private fun updateSessionState(state: Int) {
        mediaSession?.setPlaybackState(
            PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or
                        PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_PLAY_PAUSE or
                        PlaybackState.ACTION_SEEK_TO or
                        PlaybackState.ACTION_STOP
                )
                .setState(
                    state,
                    (positionSec * 1000).toLong(),
                    if (state == PlaybackState.STATE_PLAYING) 1f else 0f
                )
                .build()
        )
    }

    // ---- Player settings from intent/store ----

    private fun applyPlayerSettings() {
        val speed = intent.getFloatExtra(EXTRA_SPEED, store.preferredSpeed)
        val captions = intent.getBooleanExtra(EXTRA_CAPTIONS, store.captionsEnabled)
        val quality = intent.getStringExtra(EXTRA_QUALITY) ?: store.preferredQuality
        evaluateJs("setRate($speed)")
        evaluateJs("setCaptions($captions)")
        evaluateJs("setQuality(${quality.escapeForJs()})")
    }

    // ---- Picture-in-Picture ----

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isPlaying && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            enterPip()
        }
    }

    private fun enterPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                enterPictureInPictureMode(
                    PictureInPictureParams.Builder()
                        .setAspectRatio(Rational(16, 9))
                        .build()
                )
            } catch (_: Exception) {
                // Some OEMs reject PiP; playback keeps working normally.
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        // In PiP only the video surface stays visible.
        overlay.children().forEach { it.visibility =
            if (isInPictureInPictureMode && it !== webView) android.view.View.GONE
            else android.view.View.VISIBLE
        }
    }

    private fun FrameLayout.children(): List<android.view.View> =
        (0 until childCount).map { getChildAt(it) }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
    }

    // ---- Lifecycle: keep audio alive when stopped; release on destroy ----

    override fun onStop() {
        super.onStop()
        // Deliberately NOT calling webView.onPause(): audio must continue in
        // the background (screen off / app switch) while the activity lives.
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            webView.removeJavascriptInterface("AndroidBridge")
            webView.destroy()
        }
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        scope.cancel()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && isInPictureInPictureMode) {
            finish()
        } else {
            super.onBackPressed()
        }
    }
}

/** Escape a raw string so it can be embedded inside a JS string literal. */
private fun String.escapeForJs(): String {
    val json = JSONObject()
    // JSONObject.quote produces a safely quoted JS string literal.
    return JSONObject.quote(this)
}
