package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.AudioClip
import com.example.model.AudioMarker
import com.example.model.ClipSourceType

@Entity(tableName = "audio_clips")
data class AudioClipEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val filePath: String,
    val durationMs: Long,
    val sourceType: String,
    val sampleRate: Int = 44100,
    val waveformData: String = "",
    val markersData: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

fun AudioClipEntity.toDomain(): AudioClip {
    val peaks = if (waveformData.isBlank()) {
        emptyList()
    } else {
        waveformData.split(",").mapNotNull { it.toFloatOrNull() }
    }
    val markers = if (markersData.isBlank()) {
        emptyList()
    } else {
        markersData.split(";").mapNotNull { entry ->
            val parts = entry.split("|")
            if (parts.size >= 3) {
                val id = parts[0].toLongOrNull() ?: return@mapNotNull null
                val ts = parts[1].toLongOrNull() ?: return@mapNotNull null
                val label = parts.drop(2).joinToString("|")
                AudioMarker(id = id, timestampMs = ts, label = label)
            } else null
        }
    }
    val type = runCatching { ClipSourceType.valueOf(sourceType) }.getOrDefault(ClipSourceType.RECORDED)
    return AudioClip(
        id = id,
        title = title,
        filePath = filePath,
        durationMs = durationMs,
        sourceType = type,
        sampleRate = sampleRate,
        waveformPeaks = peaks,
        createdAt = createdAt,
        markers = markers
    )
}

fun AudioClip.toEntity(): AudioClipEntity {
    val waveStr = waveformPeaks.joinToString(",") { "%.3f".format(java.util.Locale.US, it) }
    val markersStr = markers.joinToString(";") { "${it.id}|${it.timestampMs}|${it.label.replace(";", " ")}" }
    return AudioClipEntity(
        id = id,
        title = title,
        filePath = filePath,
        durationMs = durationMs,
        sourceType = sourceType.name,
        sampleRate = sampleRate,
        waveformData = waveStr,
        markersData = markersStr,
        createdAt = createdAt
    )
}
