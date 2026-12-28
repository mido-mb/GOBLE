package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SessionEntity::class,
        MessageEntity::class,
        ArtifactEntity::class,
        ProjectEntity::class,
        AssistantEntity::class,
        MemoryEntity::class,
        ReminderEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class GobleDatabase : RoomDatabase() {
    abstract fun gobleDao(): GobleDao

    companion object {
        @Volatile
        private var INSTANCE: GobleDatabase? = null

        fun getInstance(context: Context): GobleDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GobleDatabase::class.java,
                    "goble_app.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
