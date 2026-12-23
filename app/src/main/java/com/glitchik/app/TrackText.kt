package com.glitchik.app

import java.util.Locale

/** Normalizes a title/artist for conservative equality matching (no punctuation, no case). */
fun normalizeTrackText(value: String): String =
    value.lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}]"), "")

/**
 * Conservative artist check used to match an online catalog entry against a
 * local file.
 *
 * Both sides must contribute a non-blank normalized name. An empty local
 * artist must never match: `String.contains("")` is always true, which used
 * to let any local track with the right title match any catalog entry.
 */
fun catalogArtistMatches(localArtist: String, catalogArtists: List<String>): Boolean {
    val local = normalizeTrackText(localArtist)
    if (local.isBlank()) return false
    return catalogArtists.any { rawArtist ->
        val artist = normalizeTrackText(rawArtist)
        artist.isNotBlank() &&
            (local == artist || local.contains(artist) || artist.contains(local))
    }
}
