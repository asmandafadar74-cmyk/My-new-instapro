package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class SavedMediaType {
    PHOTO,
    VIDEO
}

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    COMPLETED,
    FAILED,
    CANCELLED
}

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sourceMediaId: String?,
    val sourceUrl: String,
    val sourceLabel: String,
    val fileName: String,
    val mimeType: String,
    val mediaType: SavedMediaType,
    val localUri: String? = null,
    val fileSizeBytes: Long = 0L,
    val progress: Float = 0f,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val errorMessage: String? = null,
    val caption: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
