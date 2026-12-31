package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SessionEntity::class,
        MessageEntity::class,
        ArtifactEntity::class,
        ProjectEntity::class,
        AssistantEntity::class,
        AssistantMemoryEntity::class,
        MemoryEntity::class,
        ReminderEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class GobleDatabase : RoomDatabase() {
    abstract fun gobleDao(): GobleDao

    companion object {
        @Volatile
        private var INSTANCE: GobleDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE assistants ADD COLUMN avatarPath TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS assistant_memories (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        assistantId INTEGER NOT NULL,
                        content TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        FOREIGN KEY(assistantId) REFERENCES assistants(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_assistant_memories_assistantId ON assistant_memories(assistantId)")
            }
        }

        fun getInstance(context: Context): GobleDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GobleDatabase::class.java,
                    "goble_app.db",
                ).addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
