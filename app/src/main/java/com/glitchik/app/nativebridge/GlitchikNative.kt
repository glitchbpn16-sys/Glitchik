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
}
