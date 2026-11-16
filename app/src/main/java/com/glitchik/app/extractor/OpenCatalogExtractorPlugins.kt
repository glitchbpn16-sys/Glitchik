package com.glitchik.app.extractor

import android.net.Uri
import com.glitchik.app.services.AudiusTrackResult
import com.glitchik.app.services.OpenCatalogConnectors
import com.glitchik.app.services.RadioBrowserStation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Adapters for Glitchik's documented public Audius and Radio Browser endpoints. */
object OpenCatalogExtractorPlugins {
    fun createRegistry(connectors: OpenCatalogConnectors = OpenCatalogConnectors()) =
        ExtractorPluginRegistry(
            listOf(AudiusExtractorPlugin(connectors), RadioBrowserExtractorPlugin(connectors))
        )
}

class AudiusExtractorPlugin(
    private val connectors: OpenCatalogConnectors
) : ExtractorPlugin {
    override val id = "audius"
    override val displayName = "Audius"
    override val capabilities = setOf(
        ExtractorCapability.CATALOG_SEARCH,
        ExtractorCapability.PUBLIC_AUDIO_STREAM
    )

    override suspend fun search(query: String, limit: Int): List<ExtractorTrack> =
        withContext(Dispatchers.IO) {
            connectors.searchAudius(query, limit).map(::toExtractorTrack)
        }

    override suspend fun resolve(track: ExtractorTrack): ResolvedAudioStream {
        require(track.pluginId == id) { "Трек принадлежит другому источнику" }
        val streamUrl = track.directStreamUrl
            ?: throw IllegalArgumentException("У трека нет открытого URL потока")
        return ResolvedAudioStream(id, track.id, requireHttps(streamUrl), null, null)
    }

    private fun toExtractorTrack(track: AudiusTrackResult) = ExtractorTrack(
        id = track.id,
        pluginId = id,
        title = track.title,
        artist = track.artist,
        album = track.album,
        artworkUrl = track.artworkUrl,
        durationMs = track.durationMs,
        canonicalUrl = track.permalink,
        directStreamUrl = track.streamUrl
    )
}

class RadioBrowserExtractorPlugin(
    private val connectors: OpenCatalogConnectors
) : ExtractorPlugin {
    override val id = "radio-browser"
    override val displayName = "Radio Browser"
    override val capabilities = setOf(
        ExtractorCapability.CATALOG_SEARCH,
        ExtractorCapability.PUBLIC_AUDIO_STREAM
    )

    override suspend fun search(query: String, limit: Int): List<ExtractorTrack> =
        withContext(Dispatchers.IO) {
            connectors.searchRadioStations(query, limit).map(::toExtractorTrack)
        }

    override suspend fun resolve(track: ExtractorTrack): ResolvedAudioStream {
        require(track.pluginId == id) { "Станция принадлежит другому источнику" }
        val station = RadioBrowserStation(
            id = track.id,
            name = track.title,
            country = track.metadata["country"].orEmpty(),
            tags = track.metadata["tags"].orEmpty(),
            codec = track.metadata["codec"].orEmpty(),
            bitrateKbps = track.metadata["bitrate"]?.toIntOrNull() ?: 0,
            faviconUrl = track.artworkUrl,
            homepageUrl = track.canonicalUrl,
            streamUrl = track.directStreamUrl
                ?: throw IllegalArgumentException("У станции нет HTTPS-потока")
        )
        val resolved = withContext(Dispatchers.IO) {
            connectors.resolveRadioStation(station)
        }
        return ResolvedAudioStream(id, track.id, requireHttps(resolved), null, station.codec)
    }

    private fun toExtractorTrack(station: RadioBrowserStation) = ExtractorTrack(
        id = station.id,
        pluginId = id,
        title = station.name,
        artist = station.country,
        album = station.tags,
        artworkUrl = station.faviconUrl,
        durationMs = null,
        canonicalUrl = station.homepageUrl,
        directStreamUrl = station.streamUrl,
        metadata = mapOf(
            "country" to station.country,
            "tags" to station.tags,
            "codec" to station.codec,
            "bitrate" to station.bitrateKbps.toString()
        )
    )
}

private fun requireHttps(value: String): Uri {
    val uri = Uri.parse(value)
    require(uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()) {
        "Источник вернул недопустимый адрес потока"
    }
    return uri
}
