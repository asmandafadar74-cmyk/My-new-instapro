package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {

    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE status = 'COMPLETED' AND mediaType = :mediaType ORDER BY createdAt DESC")
    fun observeCompletedByType(mediaType: SavedMediaType): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE sourceMediaId = :sourceMediaId AND status = 'COMPLETED' LIMIT 1")
    suspend fun findCompletedBySourceId(sourceMediaId: String): DownloadEntity?

    @Query("SELECT * FROM downloads WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DownloadEntity): Long

    @Update
    suspend fun update(entity: DownloadEntity)

    @Query("UPDATE downloads SET progress = :progress, status = :status, fileSizeBytes = :bytes WHERE id = :id")
    suspend fun updateProgress(id: Long, progress: Float, status: DownloadStatus, bytes: Long)

    @Query("UPDATE downloads SET status = 'COMPLETED', progress = 1.0, localUri = :localUri, fileName = :fileName, mimeType = :mimeType, fileSizeBytes = :bytes, errorMessage = NULL WHERE id = :id")
    suspend fun markCompleted(id: Long, localUri: String, fileName: String, mimeType: String, bytes: Long)

    @Query("UPDATE downloads SET status = :status, errorMessage = :errorMessage WHERE id = :id")
    suspend fun markStopped(id: Long, status: DownloadStatus, errorMessage: String?)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM downloads")
    suspend fun clearAll()
}
