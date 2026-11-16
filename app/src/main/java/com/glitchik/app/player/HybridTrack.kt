package com.glitchik.app.player

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

enum class TrackOrigin {
    DEVICE_MEDIA_STORE,
    USER_DOCUMENT,
    OFFLINE_DOWNLOAD,
    CACHED_REMOTE_STREAM,
    LIVE_STREAM
}

/** Unified player-facing model for device files, downloads and open streams. */
data class HybridTrack(
    val mediaId: String,
    val uri: Uri,
    val title: String,
    val artist: String?,
    val album: String?,
    val artworkUri: Uri?,
    val durationMs: Long?,
    val origin: TrackOrigin,
    val providerId: String? = null,
    val canonicalUrl: String? = null
) {
    fun toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(artworkUri)
            .build()
        return MediaItem.Builder()
            .setMediaId(mediaId.ifBlank { uri.toString() })
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    val isDeviceLocal: Boolean
        get() = origin == TrackOrigin.DEVICE_MEDIA_STORE ||
            origin == TrackOrigin.USER_DOCUMENT ||
            origin == TrackOrigin.OFFLINE_DOWNLOAD

    val isLive: Boolean
        get() = origin == TrackOrigin.LIVE_STREAM
}
