package com.example.data

import com.example.model.AudioClip
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

class AudioLibraryRepository(private val dao: AudioClipDao) {
    val clips: Flow<List<AudioClip>> = dao.getAllClips().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun insertClip(clip: AudioClip): Long {
        return dao.insertClip(clip.toEntity())
    }

    suspend fun renameClip(id: Long, newTitle: String) {
        dao.renameClip(id, newTitle)
    }

    suspend fun deleteClip(clip: AudioClip) {
        dao.deleteClipById(clip.id)
        runCatching {
            val file = File(clip.filePath)
            if (file.exists()) file.delete()
        }
    }
}
