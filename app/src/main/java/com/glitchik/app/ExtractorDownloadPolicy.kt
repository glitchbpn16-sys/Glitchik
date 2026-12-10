package com.glitchik.app

/**
 * A public audio representation resolved by a provider extractor.
 *
 * HLS/DASH URLs may be played by Media3 but are not direct download files.
 * A download is exposed only when a provider separately authorizes it.
 */
internal data class ExtractedAudioStream(
    val url: String,
    val mimeType: String,
    val fileExtension: String?,
    val isDirectDownload: Boolean
)

/**
 * PeerTube's standard licences 1..6 are Creative Commons variants and 7 is
 * Public Domain Dedication. A default/no-licence value is intentionally denied.
 */
internal fun peerTubeDownloadAllowed(downloadEnabled: Boolean, licenceId: Int): Boolean =
    downloadEnabled && licenceId in setOf(1, 2, 4, 5, 7)
