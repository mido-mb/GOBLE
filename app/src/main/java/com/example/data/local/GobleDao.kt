package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GobleDao {
    // Sessions
    @Query("SELECT * FROM sessions ORDER BY isPinned DESC, updatedAt DESC")
    fun observeSessions(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions ORDER BY isPinned DESC, updatedAt DESC")
    suspend fun getAllSessionsOnce(): List<SessionEntity>

    @Query("SELECT * FROM sessions WHERE id = :id LIMIT 1")
    suspend fun getSessionById(id: Long): SessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionEntity): Long

    @Update
    suspend fun updateSession(session: SessionEntity)

    @Delete
    suspend fun deleteSession(session: SessionEntity)

    @Query("DELETE FROM sessions")
    suspend fun deleteAllSessions()

    // Messages
    @Query("SELECT * FROM messages WHERE sessionId = :sessionId ORDER BY createdAt ASC, id ASC")
    fun observeMessages(sessionId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE sessionId = :sessionId ORDER BY createdAt ASC, id ASC")
    suspend fun getMessagesOnce(sessionId: Long): List<MessageEntity>

    @Query("SELECT * FROM messages ORDER BY createdAt ASC")
    suspend fun getAllMessagesOnce(): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE isSaved = 1 ORDER BY createdAt DESC")
    fun observeSavedMessages(): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Update
    suspend fun updateMessage(message: MessageEntity)

    @Delete
    suspend fun deleteMessage(message: MessageEntity)

    @Query("DELETE FROM messages WHERE sessionId = :sessionId AND id > :afterMessageId")
    suspend fun deleteMessagesAfter(sessionId: Long, afterMessageId: Long)

    // Artifacts
    @Query("SELECT * FROM artifacts ORDER BY createdAt DESC")
    fun observeArtifacts(): Flow<List<ArtifactEntity>>

    @Query("SELECT * FROM artifacts WHERE groupId = :groupId ORDER BY version DESC")
    suspend fun getArtifactVersions(groupId: String): List<ArtifactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArtifact(artifact: ArtifactEntity): Long

    @Query("DELETE FROM artifacts WHERE groupId = :groupId")
    suspend fun deleteArtifactGroup(groupId: String)

    @Query("DELETE FROM artifacts")
    suspend fun deleteAllArtifacts()

    // Projects
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity): Long

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Delete
    suspend fun deleteProject(project: ProjectEntity)

    @Query("DELETE FROM projects")
    suspend fun deleteAllProjects()

    // Assistants
    @Query("SELECT * FROM assistants ORDER BY createdAt DESC")
    fun observeAssistants(): Flow<List<AssistantEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssistant(assistant: AssistantEntity): Long

    @Update
    suspend fun updateAssistant(assistant: AssistantEntity)

    @Delete
    suspend fun deleteAssistant(assistant: AssistantEntity)

    @Query("SELECT * FROM assistants WHERE id = :id LIMIT 1")
    suspend fun getAssistantById(id: Long): AssistantEntity?

    @Query("DELETE FROM assistants")
    suspend fun deleteAllAssistants()

    // Assistant Private Memory
    @Query("SELECT * FROM assistant_memories ORDER BY updatedAt DESC")
    fun observeAllAssistantMemories(): Flow<List<AssistantMemoryEntity>>

    @Query("SELECT * FROM assistant_memories WHERE assistantId = :assistantId ORDER BY updatedAt DESC")
    fun observeAssistantMemories(assistantId: Long): Flow<List<AssistantMemoryEntity>>

    @Query("SELECT * FROM assistant_memories WHERE assistantId = :assistantId ORDER BY updatedAt DESC")
    suspend fun getAssistantMemoriesOnce(assistantId: Long): List<AssistantMemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssistantMemory(memory: AssistantMemoryEntity): Long

    @Update
    suspend fun updateAssistantMemory(memory: AssistantMemoryEntity)

    @Delete
    suspend fun deleteAssistantMemory(memory: AssistantMemoryEntity)

    @Query("DELETE FROM assistant_memories WHERE assistantId = :assistantId")
    suspend fun deleteAllMemoriesForAssistant(assistantId: Long)

    @Query("DELETE FROM assistant_memories")
    suspend fun deleteAllAssistantMemories()

    // Memory
    @Query("SELECT * FROM memories ORDER BY updatedAt DESC")
    fun observeMemories(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories ORDER BY updatedAt DESC")
    suspend fun getMemoriesOnce(): List<MemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: MemoryEntity): Long

    @Update
    suspend fun updateMemory(memory: MemoryEntity)

    @Delete
    suspend fun deleteMemory(memory: MemoryEntity)

    @Query("DELETE FROM memories")
    suspend fun deleteAllMemories()

    // Reminders
    @Query("SELECT * FROM reminders ORDER BY isDone ASC, triggerAtMillis ASC")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Update
    suspend fun updateReminder(reminder: ReminderEntity)

    @Delete
    suspend fun deleteReminder(reminder: ReminderEntity)

    @Query("DELETE FROM reminders")
    suspend fun deleteAllReminders()
}
