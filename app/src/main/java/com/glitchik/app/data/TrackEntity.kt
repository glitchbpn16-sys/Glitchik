package com.glitchik.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A locally granted media URI and the minimum metadata needed to rebuild the library.
 * The file itself is never copied into the app database.
 */
@Entity(
    tableName = "library_tracks",
    indices = [Index(value = ["addedAt"])]
)
data class TrackEntity(
    @PrimaryKey val uri: String,
    val title: String,
    val artist: String,
    val addedAt: Long = System.currentTimeMillis()
)
