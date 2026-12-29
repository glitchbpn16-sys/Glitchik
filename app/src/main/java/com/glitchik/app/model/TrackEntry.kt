package com.glitchik.app.model

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

data class TrackEntry(
    val uri: Uri,
    val title: String,
    val artist: String = "Локальный файл",
    val album: String? = null,
    val artworkUri: Uri? = null,
    val sourceId: String? = null,
    val playbackMimeType: String? = null
) {
    fun toMediaItem(): MediaItem {
        val builder = MediaItem.Builder()
            .setMediaId(sourceId ?: uri.toString())
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .setArtworkUri(artworkUri)
                    .build()
            )
        playbackMimeType?.let(builder::setMimeType)
        return builder.build()
    }
}
