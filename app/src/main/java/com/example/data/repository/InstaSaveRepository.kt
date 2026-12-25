package com.example.data.repository

import android.net.Uri
import com.example.data.local.AppSettings
import com.example.data.local.DownloadDao
import com.example.data.local.DownloadEntity
import com.example.data.local.DownloadStatus
import com.example.data.local.SavedMediaType
import com.example.data.local.SettingsStore
import com.example.data.media.DeviceGalleryItem
import com.example.data.media.DownloadNotifications
import com.example.data.media.MediaStoreDownloadEngine
import com.example.data.remote.InstagramApiService
import com.example.data.remote.InstagramMediaResponse
import com.example.data.remote.InstagramOAuthManager
import com.example.data.remote.InstagramProfile
import com.example.data.security.SecureAuthStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.io.IOException

class InstaSaveRepository(
    private val downloadDao: DownloadDao,
    private val settingsStore: SettingsStore,
    private val secureAuthStore: SecureAuthStore,
    private val instagramApi: InstagramApiService,
    private val oauthManager: InstagramOAuthManager,
    val mediaEngine: MediaStoreDownloadEngine,
    private val notifications: DownloadNotifications
) {

    val downloadsFlow: Flow<List<DownloadEntity>> = downloadDao.observeAll()
    val settingsFlow: Flow<AppSettings> = settingsStore.settingsFlow

    fun getOAuthConfigStatus(): InstagramOAuthManager.OAuthConfigStatus = oauthManager.getConfigStatus()

    fun hasSavedSession(): Boolean = !secureAuthStore.getAccessToken().isNullOrBlank()

    fun buildAuthorizationUri(): Uri? = oauthManager.buildAuthorizationUri()

    suspend fun handleOAuthRedirect(uri: Uri): InstagramOAuthManager.CallbackResult =
        oauthManager.handleOAuthRedirect(uri)

    fun logout() {
        secureAuthStore.clearSession()
    }

    suspend fun fetchProfile(): Result<InstagramProfile> = runCatching {
        val token = secureAuthStore.getAccessToken()
            ?: throw IOException("No connected Instagram session.")
        instagramApi.getProfile(accessToken = token)
    }

    suspend fun fetchMedia(afterCursor: String? = null): Result<InstagramMediaResponse> = runCatching {
        val token = secureAuthStore.getAccessToken()
            ?: throw IOException("Connect your Instagram account to view authorized media.")
        instagramApi.getUserMedia(after = afterCursor, accessToken = token)
    }

    suspend fun scanGallery(): List<DeviceGalleryItem> = mediaEngine.scanSavedGallery()

    suspend fun enqueueAndExecuteDownload(
        sourceMediaId: String?,
        sourceUrl: String,
        sourceLabel: String,
        preferredFileName: String,
        hintType: SavedMediaType?,
        caption: String?,
        existingRowId: Long? = null
    ): Result<DownloadEntity> {
        val settings = settingsFlow.first()
        if (!mediaEngine.isNetworkAvailable()) {
            return Result.failure(IOException("No active internet connection."))
        }
        if (settings.wifiOnlyDownloads && !mediaEngine.isWifiConnected()) {
            return Result.failure(IOException("Wi-Fi only downloads is enabled in Settings."))
        }

        val mediaType = hintType ?: SavedMediaType.PHOTO
        val initialMime = if (mediaType == SavedMediaType.VIDEO) "video/mp4" else "image/jpeg"
        val rowId = if (existingRowId != null) {
            downloadDao.updateProgress(existingRowId, 0f, DownloadStatus.DOWNLOADING, 0L)
            existingRowId
        } else {
            downloadDao.insert(
                DownloadEntity(
                    sourceMediaId = sourceMediaId,
                    sourceUrl = sourceUrl,
                    sourceLabel = sourceLabel,
                    fileName = preferredFileName,
                    mimeType = initialMime,
                    mediaType = mediaType,
                    status = DownloadStatus.DOWNLOADING,
                    caption = caption
                )
            )
        }

        val notifId = rowId.toInt()
        if (settings.notificationsEnabled) {
            notifications.showProgress(notifId, preferredFileName, 0)
        }

        return try {
            val saved = mediaEngine.downloadToGallery(
                url = sourceUrl,
                preferredName = preferredFileName,
                hintType = hintType,
                onProgress = { progress, bytesRead, _ ->
                    downloadDao.updateProgress(rowId, progress, DownloadStatus.DOWNLOADING, bytesRead)
                    if (settings.notificationsEnabled) {
                        notifications.showProgress(notifId, preferredFileName, (progress * 100).toInt())
                    }
                }
            )
            downloadDao.markCompleted(
                id = rowId,
                localUri = saved.contentUri.toString(),
                fileName = saved.fileName,
                mimeType = saved.mimeType,
                bytes = saved.sizeBytes
            )
            if (settings.notificationsEnabled) {
                notifications.showCompleted(notifId, saved.fileName, saved.mediaType == SavedMediaType.VIDEO)
            }
            val completed = downloadDao.getById(rowId)
                ?: DownloadEntity(
                    id = rowId,
                    sourceMediaId = sourceMediaId,
                    sourceUrl = sourceUrl,
                    sourceLabel = sourceLabel,
                    fileName = saved.fileName,
                    mimeType = saved.mimeType,
                    mediaType = saved.mediaType,
                    localUri = saved.contentUri.toString(),
                    fileSizeBytes = saved.sizeBytes,
                    progress = 1f,
                    status = DownloadStatus.COMPLETED,
                    caption = caption
                )
            Result.success(completed)
        } catch (ce: CancellationException) {
            downloadDao.markStopped(rowId, DownloadStatus.CANCELLED, "Cancelled by user")
            notifications.cancel(notifId)
            throw ce
        } catch (e: Exception) {
            val msg = e.message ?: "Download failed"
            downloadDao.markStopped(rowId, DownloadStatus.FAILED, msg)
            if (settings.notificationsEnabled) {
                notifications.showError(notifId, preferredFileName, msg)
            }
            Result.failure(e)
        }
    }

    suspend fun markCancelled(id: Long) {
        downloadDao.markStopped(id, DownloadStatus.CANCELLED, "Cancelled by user")
        notifications.cancel(id.toInt())
    }

    suspend fun deleteDownload(entity: DownloadEntity, deleteFileFromDevice: Boolean) {
        if (deleteFileFromDevice) {
            mediaEngine.deleteMedia(entity.localUri)
        }
        downloadDao.deleteById(entity.id)
    }

    suspend fun deleteDeviceGalleryItem(item: DeviceGalleryItem): Boolean {
        val removed = mediaEngine.deleteMedia(item.contentUri.toString())
        return removed
    }

    suspend fun clearHistory() {
        downloadDao.clearAll()
    }

    suspend fun setHighestQuality(enabled: Boolean) = settingsStore.setHighestQuality(enabled)
    suspend fun setWifiOnly(enabled: Boolean) = settingsStore.setWifiOnlyDownloads(enabled)
    suspend fun setNotificationsEnabled(enabled: Boolean) = settingsStore.setNotificationsEnabled(enabled)
    suspend fun setShowCaptions(enabled: Boolean) = settingsStore.setShowCaptionsInFeed(enabled)
}
