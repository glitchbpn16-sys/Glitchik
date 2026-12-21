package com.glitchik.app.nativebridge

/** Thin JNI boundary. Domain rules live in the Rust workspace. */
internal object GlitchikNative {
    init {
        System.loadLibrary("glitchik_android")
    }

    @JvmStatic
    external fun nativeRecordHistory(historyJson: String, trackJson: String): String

    @JvmStatic
    external fun nativeRecentHistory(historyJson: String, limit: Int): String

    @JvmStatic
    external fun nativeNormalizePlaylists(playlistsJson: String): String

    @JvmStatic
    external fun nativeSearchYouTube(query: String, apiKey: String): String

    @JvmStatic
    external fun nativeSearchSoundCloud(query: String, gatewayBase: String): String

    @JvmStatic
    external fun nativeResolveSoundCloud(itemId: String, gatewayBase: String): String
}
