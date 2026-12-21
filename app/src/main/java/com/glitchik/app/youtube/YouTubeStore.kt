package com.glitchik.app.youtube

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local state of the YouTube client: subscriptions, liked videos, watch
 * history, playlists, playback preferences and SponsorBlock configuration.
 * Everything stays on the device (SharedPreferences JSON), no accounts.
 */
class YouTubeStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("youtube_client_store", Context.MODE_PRIVATE)

    // ---- Subscriptions (local) ----

    fun subscriptions(): List<YouTubeChannel> {
        val raw = prefs.getString("subscriptions", "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val o = array.optJSONObject(i) ?: continue
                    add(
                        YouTubeChannel(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            imageUrl = o.optString("image").ifBlank { null },
                            subscriberCount = if (o.has("subs")) o.optLong("subs") else null
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun isSubscribed(channelId: String): Boolean =
        subscriptions().any { it.id == channelId.removePrefix("ytch:") }

    fun toggleSubscription(channel: YouTubeChannel): Boolean {
        val current = subscriptions().toMutableList()
        val id = channel.id.removePrefix("ytch:")
        val existing = current.indexOfFirst { it.id == id }
        return if (existing >= 0) {
            current.removeAt(existing)
            writeSubscriptions(current)
            false
        } else {
            current.add(channel.copy(id = id))
            writeSubscriptions(current)
            true
        }
    }

    private fun writeSubscriptions(list: List<YouTubeChannel>) {
        val array = JSONArray()
        list.forEach { ch ->
            array.put(
                JSONObject()
                    .put("id", ch.id)
                    .put("name", ch.name)
                    .putOpt("image", ch.imageUrl)
                    .putOpt("subs", ch.subscriberCount)
            )
        }
        prefs.edit().putString("subscriptions", array.toString()).apply()
    }

    // ---- Liked videos (local) ----

    fun liked(): List<YouTubeVideo> = readVideos("liked")

    fun toggleLiked(video: YouTubeVideo): Boolean {
        val current = liked().toMutableList()
        val idx = current.indexOfFirst { it.id == video.id }
        return if (idx >= 0) {
            current.removeAt(idx)
            writeVideos("liked", current)
            false
        } else {
            current.add(0, video)
            writeVideos("liked", current)
            true
        }
    }

    fun isLiked(videoId: String): Boolean = liked().any { it.id == videoId }

    // ---- Watch history (local, capped) ----

    fun history(): List<YouTubeVideo> = readVideos("history").take(200)

    fun recordWatch(video: YouTubeVideo) {
        val current = history().toMutableList()
        current.removeAll { it.id == video.id }
        current.add(0, video)
        writeVideos("history", current.take(200))
    }

    fun clearHistory() {
        prefs.edit().remove("history").apply()
    }

    // ---- Playlists (local) ----

    fun playlists(): Map<String, List<YouTubeVideo>> {
        val raw = prefs.getString("playlists", "{}") ?: "{}"
        return try {
            val obj = JSONObject(raw)
            obj.keys().asSequence().associateWith { key ->
                val array = obj.optJSONArray(key) ?: JSONArray()
                buildList {
                    for (i in 0 until array.length()) {
                        array.optJSONObject(i)?.let { parseVideoJson(it) }?.let { add(it) }
                    }
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun savePlaylist(name: String, videos: List<YouTubeVideo>) {
        val obj = JSONObject(prefs.getString("playlists", "{}") ?: "{}")
        obj.put(name, videosToJson(videos))
        prefs.edit().putString("playlists", obj.toString()).apply()
    }

    fun deletePlaylist(name: String) {
        val obj = JSONObject(prefs.getString("playlists", "{}") ?: "{}")
        obj.remove(name)
        prefs.edit().putString("playlists", obj.toString()).apply()
    }

    // ---- Playback preferences ----

    /** Preferred quality hint ("auto", "hd720", "small"...). Embeds may override. */
    var preferredQuality: String
        get() = prefs.getString("quality", "auto") ?: "auto"
        set(value) {
            prefs.edit().putString("quality", value).apply()
        }

    /** Preferred playback speed (1.0 default). */
    var preferredSpeed: Float
        get() = prefs.getFloat("speed", 1.0f)
        set(value) {
            prefs.edit().putFloat("speed", value.coerceIn(0.25f, 2.0f)).apply()
        }

    /** Whether captions/subtitles should request translation when available. */
    var captionsEnabled: Boolean
        get() = prefs.getBoolean("captions", false)
        set(value) {
            prefs.edit().putBoolean("captions", value).apply()
        }

    // ---- SponsorBlock configuration ----

    /** Categories the user wants auto-skipped. */
    fun sponsorCategories(): Set<String> {
        val raw = prefs.getString(
            "sponsor_categories",
            """["sponsor","intro","outro","selfpromo","interaction","preview"]"""
        ) ?: "[]"
        return try {
            val array = JSONArray(raw)
            buildSet {
                for (i in 0 until array.length()) {
                    array.optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
                }
            }
        } catch (_: Exception) {
            emptySet()
        }
    }

    fun setSponsorCategories(categories: Set<String>) {
        val array = JSONArray()
        categories.forEach { array.put(it) }
        prefs.edit().putString("sponsor_categories", array.toString()).apply()
    }

    var sponsorEnabled: Boolean
        get() = prefs.getBoolean("sponsor_enabled", true)
        set(value) {
            prefs.edit().putBoolean("sponsor_enabled", value).apply()
        }

    var sponsorAutoSkip: Boolean
        get() = prefs.getBoolean("sponsor_autoskip", true)
        set(value) {
            prefs.edit().putBoolean("sponsor_autoskip", value).apply()
        }

    var sponsorShowOnTimeline: Boolean
        get() = prefs.getBoolean("sponsor_timeline", true)
        set(value) {
            prefs.edit().putBoolean("sponsor_timeline", value).apply()
        }

    /** Preferred Invidious instance ("" = automatic rotation). */
    var invidiousInstance: String
        get() = prefs.getString("invidious_instance", "") ?: ""
        set(value) {
            prefs.edit().putString("invidious_instance", value.trim()).apply()
        }

    // ---- (de)serialization helpers ----

    private fun readVideos(key: String): List<YouTubeVideo> {
        val raw = prefs.getString(key, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    array.optJSONObject(i)?.let { parseVideoJson(it) }?.let { add(it) }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeVideos(key: String, videos: List<YouTubeVideo>) {
        prefs.edit().putString(key, videosToJson(videos).toString()).apply()
    }

    private fun videosToJson(videos: List<YouTubeVideo>): JSONArray {
        val array = JSONArray()
        videos.forEach { v ->
            array.put(
                JSONObject()
                    .put("id", v.id)
                    .put("title", v.title)
                    .put("channel", v.channelName)
                    .putOpt("channelId", v.channelId)
                    .put("duration", v.durationSec)
                    .putOpt("views", v.viewCount)
                    .putOpt("artwork", v.artworkUrl)
                    .put("short", v.isShort)
            )
        }
        return array
    }

    private fun parseVideoJson(o: JSONObject): YouTubeVideo? {
        val id = o.optString("id")
        if (id.isBlank()) return null
        return YouTubeVideo(
            id = id,
            title = o.optString("title"),
            channelName = o.optString("channel").ifBlank { "YouTube" },
            channelId = o.optString("channelId").ifBlank { null },
            durationSec = o.optLong("duration"),
            viewCount = if (o.has("views")) o.optLong("views") else null,
            artworkUrl = o.optString("artwork").ifBlank { null },
            isShort = o.optBoolean("short", false)
        )
    }
}
