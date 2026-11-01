package com.glitchik.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TrackEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GlitchikDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao

    companion object {
        @Volatile
        private var instance: GlitchikDatabase? = null

        fun getInstance(context: Context): GlitchikDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GlitchikDatabase::class.java,
                    "glitchik-library.db"
                ).build().also { instance = it }
            }
    }
}
