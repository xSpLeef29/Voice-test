package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AudioClipDao {
    @Query("SELECT * FROM audio_clips ORDER BY createdAt DESC")
    fun getAllClips(): Flow<List<AudioClipEntity>>

    @Query("SELECT * FROM audio_clips WHERE id = :id LIMIT 1")
    suspend fun getClipById(id: Long): AudioClipEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClip(clip: AudioClipEntity): Long

    @Query("UPDATE audio_clips SET title = :newTitle WHERE id = :id")
    suspend fun renameClip(id: Long, newTitle: String)

    @Query("DELETE FROM audio_clips WHERE id = :id")
    suspend fun deleteClipById(id: Long)
}
