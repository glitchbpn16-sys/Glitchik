package com.glitchik.app.player

import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.glitchik.app.online.ArchiveMediaRepository

@androidx.annotation.OptIn(UnstableApi::class)
class ArchiveVideoActivity : ComponentActivity() {
    private var exoPlayer: ExoPlayer? = null
    private var playerView: PlayerView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri: Uri = intent?.data ?: run {
            finish()
            return
        }
        if (!ArchiveMediaRepository.isTrustedDownload(uri)) {
            finish()
            return
        }

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Видео из открытого архива" }
        val view = PlayerView(this).apply {
            useController = true
            setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
            contentDescription = "Видеоплеер: $title"
        }
        playerView = view
        setContentView(view)

        exoPlayer = ExoPlayer.Builder(this).build().also { player ->
            view.player = player
            player.setMediaItem(
                MediaItem.Builder()
                    .setUri(uri)
                    .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build())
                    .build()
            )
            player.prepare()
            player.playWhenReady = true
        }
    }

    override fun onStop() {
        playerView?.player = null
        playerView = null
        exoPlayer?.release()
        exoPlayer = null
        super.onStop()
    }

    companion object {
        const val EXTRA_TITLE = "com.glitchik.app.extra.ARCHIVE_VIDEO_TITLE"
    }
}
