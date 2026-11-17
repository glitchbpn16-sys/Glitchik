package com.glitchik.app.storage

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.withTransaction
import com.glitchik.app.history.PlayedTrack
import com.glitchik.app.playlists.StoredPlaylist
import com.glitchik.app.playlists.StoredPlaylistTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "saved_playlists")
data class PlaylistEntity(
    @PrimaryKey val playlistId: String,
    val name: String,
    val updatedAtMs: Long
)

@Entity(
    tableName = "saved_playlist_tracks",
    primaryKeys = ["playlistId", "position"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["playlistId"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId")]
)
data class PlaylistTrackEntity(
    val playlistId: String,
    val position: Int,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String?,
    val artworkUri: String?
)

data class PlaylistWithTracks(
    @Embedded val playlist: PlaylistEntity,
    @Relation(
        parentColumn = "playlistId",
        entityColumn = "playlistId",
        entity = PlaylistTrackEntity::class
    )
    val tracks: List<PlaylistTrackEntity>
)

@Entity(tableName = "listening_history", indices = [Index("playedAtMs"), Index("uri")])
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String?,
    val artworkUri: String?,
    val playedAtMs: Long
)

@Entity(tableName = "playback_queue")
data class PlaybackQueueEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val itemsJson: String,
    val currentIndex: Int,
    val positionMs: Long,
    val shuffleEnabled: Boolean,
    val repeatMode: Int,
    val updatedAtMs: Long
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}

@Entity(tableName = "storage_migrations")
data class StorageMigrationEntity(
    @PrimaryKey val migrationKey: String,
    val completedAtMs: Long
)

@Dao
abstract class PlaylistDao {
    @Transaction
    @Query("SELECT * FROM saved_playlists ORDER BY name COLLATE NOCASE ASC")
    abstract suspend fun loadAllWithTracks(): List<PlaylistWithTracks>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertPlaylists(playlists: List<PlaylistEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertTracks(tracks: List<PlaylistTrackEntity>)

    @Query("DELETE FROM saved_playlists")
    abstract suspend fun deleteAll()

    @Transaction
    open suspend fun replaceAll(
        playlists: List<PlaylistEntity>,
        tracks: List<PlaylistTrackEntity>
    ) {
        deleteAll()
        if (playlists.isNotEmpty()) insertPlaylists(playlists)
        if (tracks.isNotEmpty()) insertTracks(tracks)
    }

    @Query("SELECT COUNT(*) FROM saved_playlists")
    abstract suspend fun count(): Int
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM listening_history ORDER BY playedAtMs DESC LIMIT :limit")
    suspend fun loadRecent(limit: Int): List<HistoryEntity>

    @Query("SELECT * FROM listening_history WHERE uri = :uri ORDER BY playedAtMs DESC LIMIT 1")
    suspend fun findNewestForUri(uri: String): HistoryEntity?

    @Insert
    suspend fun insert(entry: HistoryEntity)

    @Query(
        "DELETE FROM listening_history WHERE id NOT IN " +
            "(SELECT id FROM listening_history ORDER BY playedAtMs DESC LIMIT :maxEntries)"
    )
    suspend fun trimTo(maxEntries: Int)

    @Query("DELETE FROM listening_history")
    suspend fun clear()
}

@Dao
interface PlaybackQueueDao {
    @Query("SELECT * FROM playback_queue WHERE id = :id LIMIT 1")
    suspend fun get(id: Int = PlaybackQueueEntity.SINGLETON_ID): PlaybackQueueEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(state: PlaybackQueueEntity)
}

@Dao
interface StorageMigrationDao {
    @Query("SELECT EXISTS(SELECT 1 FROM storage_migrations WHERE migrationKey = :key)")
    suspend fun isComplete(key: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun markComplete(marker: StorageMigrationEntity)
}

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        HistoryEntity::class,
        PlaybackQueueEntity::class,
        StorageMigrationEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GlitchikDatabase : RoomDatabase() {
    abstract fun playlists(): PlaylistDao
    abstract fun history(): HistoryDao
    abstract fun playbackQueue(): PlaybackQueueDao
    abstract fun migrations(): StorageMigrationDao

    /**
     * Copies the existing JSON/SharedPreferences data into Room exactly once.
     * Legacy values are intentionally kept as a recovery copy; nothing is
     * deleted until a later release has verified migration on user devices.
     */
    suspend fun importLegacyData(context: Context) = withContext(Dispatchers.IO) {
        withTransaction {
            val key = LEGACY_IMPORT_KEY
            if (migrations().isComplete(key)) return@withTransaction

            val playlistPreferences = context.getSharedPreferences("glitchik_playlists", Context.MODE_PRIVATE)
            val playlistJson = runCatching {
                JSONArray(playlistPreferences.getString("saved_playlists_json", "[]") ?: "[]")
            }.getOrDefault(JSONArray())
            val playlistRows = mutableListOf<PlaylistEntity>()
            val playlistTrackRows = mutableListOf<PlaylistTrackEntity>()

            for (index in 0 until playlistJson.length()) {
                val item = playlistJson.optJSONObject(index) ?: continue
                val id = item.optString("id").takeIf { it.isNotBlank() } ?: continue
                val name = item.optString("name").trim().takeIf { it.isNotBlank() } ?: continue
                playlistRows += PlaylistEntity(id, name, System.currentTimeMillis())
                val tracks = item.optJSONArray("tracks") ?: JSONArray()
                for (trackIndex in 0 until tracks.length()) {
                    val track = tracks.optJSONObject(trackIndex) ?: continue
                    val uri = track.optString("uri").takeIf { it.isNotBlank() } ?: continue
                    playlistTrackRows += PlaylistTrackEntity(
                        playlistId = id,
                        position = trackIndex,
                        uri = uri,
                        title = track.optString("title").ifBlank { "Без названия" },
                        artist = track.optString("artist").ifBlank { "Неизвестный исполнитель" },
                        album = track.optString("album").takeIf { it.isNotBlank() && it != "null" },
                        artworkUri = track.optString("artworkUri").takeIf { it.isNotBlank() && it != "null" }
                    )
                }
            }

            if (playlistRows.isNotEmpty()) playlists().insertPlaylists(playlistRows)
            if (playlistTrackRows.isNotEmpty()) playlists().insertTracks(playlistTrackRows)

            val historyPreferences = context.getSharedPreferences("glitchik_listening_history", Context.MODE_PRIVATE)
            val historyJson = runCatching {
                JSONArray(historyPreferences.getString("history_json", "[]") ?: "[]")
            }.getOrDefault(JSONArray())
            val historyRows = buildList {
                for (index in 0 until historyJson.length()) {
                    val item = historyJson.optJSONObject(index) ?: continue
                    val uri = item.optString("uri").takeIf { it.isNotBlank() } ?: continue
                    add(
                        HistoryEntity(
                            uri = uri,
                            title = item.optString("title").ifBlank { "Аудиофайл" },
                            artist = item.optString("artist").ifBlank { "Локальный файл" },
                            album = item.optString("album").takeIf { it.isNotBlank() && it != "null" },
                            artworkUri = item.optString("artwork").takeIf { it.isNotBlank() && it != "null" },
                            playedAtMs = item.optLong("played_at", 0L)
                        )
                    )
                }
            }
            if (historyRows.isNotEmpty()) {
                historyRows.sortedBy { it.playedAtMs }.forEach { history().insert(it) }
                history().trimTo(MAX_HISTORY_ENTRIES)
            }

            val playbackPreferences = context.getSharedPreferences("glitchik_playback_state", Context.MODE_PRIVATE)
            val legacyQueue = playbackPreferences.getString("queue_json", null)
            if (!legacyQueue.isNullOrBlank()) {
                val queueJson = runCatching { JSONArray(legacyQueue) }.getOrNull()
                if (queueJson != null) {
                    val normalizedQueue = JSONArray()
                    for (index in 0 until queueJson.length()) {
                        val row = queueJson.optJSONObject(index) ?: continue
                        val uri = row.optString("uri").takeIf { it.isNotBlank() } ?: continue
                        normalizedQueue.put(
                            JSONObject()
                                .put("uri", uri)
                                .put("title", row.optString("title"))
                                .put("artist", row.optString("artist"))
                                .put("album", row.optString("album"))
                                .put("artwork", row.optString("artwork"))
                        )
                    }
                    if (normalizedQueue.length() > 0) {
                        playbackQueue().save(
                            PlaybackQueueEntity(
                                itemsJson = normalizedQueue.toString(),
                                currentIndex = playbackPreferences.getInt("current_index", 0)
                                    .coerceIn(0, normalizedQueue.length() - 1),
                                positionMs = playbackPreferences.getLong("position_ms", 0L).coerceAtLeast(0L),
                                shuffleEnabled = playbackPreferences.getBoolean("shuffle_enabled", false),
                                repeatMode = playbackPreferences.getInt("repeat_mode", 0),
                                updatedAtMs = System.currentTimeMillis()
                            )
                        )
                    }
                }
            }

            migrations().markComplete(
                StorageMigrationEntity(key, System.currentTimeMillis())
            )
        }
    }

    companion object {
        private const val LEGACY_IMPORT_KEY = "shared_preferences_to_room_v1"
        private const val MAX_HISTORY_ENTRIES = 500

        @Volatile
        private var instance: GlitchikDatabase? = null

        fun get(context: Context): GlitchikDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GlitchikDatabase::class.java,
                    "glitchik-local.db"
                ).build().also { instance = it }
            }
    }
}
