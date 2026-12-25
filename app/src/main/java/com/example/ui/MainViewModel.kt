package com.example.ui

import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DownloadEntity
import com.example.data.local.SavedMediaType
import com.example.data.media.DeviceGalleryItem
import com.example.data.remote.InstagramChildItem
import com.example.data.remote.InstagramMediaItem
import com.example.data.remote.InstagramOAuthManager
import com.example.data.repository.InstaSaveRepository
import com.example.data.security.UrlValidator
import com.example.ui.state.AppDestination
import com.example.ui.state.GalleryTab
import com.example.ui.state.MainUiState
import com.example.ui.state.MediaFilter
import com.example.ui.state.UiEvent
import com.example.ui.state.ViewerTarget
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: InstaSaveRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val activeJobs = mutableMapOf<String, Job>()
    private var pendingDownloadAction: (() -> Unit)? = null

    init {
        _uiState.update {
            it.copy(
                oauthConfig = repository.getOAuthConfigStatus(),
                isConnected = repository.hasSavedSession()
            )
        }

        viewModelScope.launch {
            repository.downloadsFlow.collect { list ->
                _uiState.update { it.copy(downloads = list) }
            }
        }

        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }

        refreshGallery()
        if (repository.hasSavedSession()) {
            refreshAuthorizedAccount()
        }
    }

    fun selectTab(destination: AppDestination) {
        _uiState.update { it.copy(currentTab = destination) }
        if (destination == AppDestination.GALLERY) {
            refreshGallery()
        }
    }

    fun openDownloaderFiltered(filter: MediaFilter) {
        _uiState.update {
            it.copy(
                currentTab = AppDestination.DOWNLOADER,
                mediaFilter = filter
            )
        }
    }

    fun openGalleryTab(tab: GalleryTab) {
        _uiState.update {
            it.copy(
                currentTab = AppDestination.GALLERY,
                galleryTab = tab
            )
        }
        refreshGallery()
    }

    fun setMediaFilter(filter: MediaFilter) {
        _uiState.update { it.copy(mediaFilter = filter) }
    }

    fun setGalleryTab(tab: GalleryTab) {
        _uiState.update { it.copy(galleryTab = tab) }
        if (tab != GalleryTab.HISTORY) {
            refreshGallery()
        }
    }

    fun updateDirectUrlInput(value: String) {
        _uiState.update { it.copy(directUrlInput = value, directUrlError = null) }
    }

    fun handleIncomingSharedText(sharedText: String) {
        val url = UrlValidator.extractFirstHttpsUrl(sharedText)
        if (url != null) {
            _uiState.update {
                it.copy(
                    currentTab = AppDestination.DOWNLOADER,
                    directUrlInput = url,
                    directUrlError = null
                )
            }
            _events.tryEmit(UiEvent.ShowMessage("Authorized link loaded. Tap Download to save."))
        } else {
            _events.tryEmit(UiEvent.ShowMessage("No HTTPS media link found in shared text.", isError = true))
        }
    }

    fun startInstagramOAuth() {
        val config = repository.getOAuthConfigStatus()
        _uiState.update { it.copy(oauthConfig = config) }
        if (!config.isReadyForOAuth) {
            _uiState.update { it.copy(showOAuthSetupDialog = true) }
            return
        }
        val authUri = repository.buildAuthorizationUri()
        if (authUri != null) {
            _events.tryEmit(UiEvent.OpenExternalBrowser(authUri))
        } else {
            _uiState.update { it.copy(showOAuthSetupDialog = true) }
        }
    }

    fun handleOAuthCallback(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true, authError = null) }
            when (val result = repository.handleOAuthRedirect(uri)) {
                is InstagramOAuthManager.CallbackResult.Success -> {
                    _uiState.update { it.copy(isConnected = true, isAuthLoading = false) }
                    _events.tryEmit(UiEvent.ShowMessage("Instagram account connected securely."))
                    refreshAuthorizedAccount()
                }
                is InstagramOAuthManager.CallbackResult.Error -> {
                    _uiState.update { it.copy(isAuthLoading = false, authError = result.message) }
                    _events.tryEmit(UiEvent.ShowMessage(result.message, isError = true))
                }
            }
        }
    }

    fun refreshAuthorizedAccount() {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true, isMediaLoading = true, authError = null, mediaError = null) }
            val profileResult = repository.fetchProfile()
            profileResult.onSuccess { profile ->
                _uiState.update { it.copy(profile = profile, isConnected = true, isAuthLoading = false) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isAuthLoading = false,
                        authError = err.message ?: "Unable to verify Instagram session."
                    )
                }
            }

            val mediaResult = repository.fetchMedia(afterCursor = null)
            mediaResult.onSuccess { response ->
                _uiState.update {
                    it.copy(
                        mediaItems = response.data,
                        nextMediaCursor = response.paging?.cursors?.after,
                        isMediaLoading = false,
                        mediaError = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isMediaLoading = false,
                        mediaError = err.message ?: "Unable to load authorized media."
                    )
                }
            }
        }
    }

    fun loadMoreMedia() {
        val cursor = _uiState.value.nextMediaCursor ?: return
        if (_uiState.value.isMediaLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isMediaLoading = true) }
            repository.fetchMedia(afterCursor = cursor).onSuccess { response ->
                _uiState.update {
                    it.copy(
                        mediaItems = (it.mediaItems + response.data).distinctBy { item -> item.id },
                        nextMediaCursor = response.paging?.cursors?.after,
                        isMediaLoading = false
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isMediaLoading = false) }
                _events.tryEmit(UiEvent.ShowMessage(err.message ?: "Failed to load more media.", isError = true))
            }
        }
    }

    fun dismissOAuthSetupDialog() {
        _uiState.update { it.copy(showOAuthSetupDialog = false) }
    }

    fun requestLogoutConfirmation() {
        _uiState.update { it.copy(showLogoutDialog = true) }
    }

    fun dismissLogoutDialog() {
        _uiState.update { it.copy(showLogoutDialog = false) }
    }

    fun confirmLogout() {
        repository.logout()
        _uiState.update {
            it.copy(
                showLogoutDialog = false,
                isConnected = false,
                profile = null,
                mediaItems = emptyList(),
                nextMediaCursor = null,
                authError = null,
                mediaError = null
            )
        }
        _events.tryEmit(UiEvent.ShowMessage("Signed out of Instagram."))
    }

    fun requestClearHistoryDialog() {
        _uiState.update { it.copy(showClearHistoryDialog = true) }
    }

    fun dismissClearHistoryDialog() {
        _uiState.update { it.copy(showClearHistoryDialog = false) }
    }

    fun confirmClearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            _uiState.update { it.copy(showClearHistoryDialog = false) }
            _events.tryEmit(UiEvent.ShowMessage("Download history cleared. Saved Gallery files were kept."))
        }
    }

    fun downloadDirectUrl(hasLegacyStoragePermission: Boolean) {
        val raw = _uiState.value.directUrlInput.trim()
        when (val validation = UrlValidator.validateDownloadUrl(raw)) {
            is UrlValidator.ValidationResult.Invalid -> {
                _uiState.update { it.copy(directUrlError = validation.reason) }
                return
            }
            is UrlValidator.ValidationResult.Valid -> {
                val action = {
                    val fileName = validation.normalizedUrl.substringAfterLast('/').substringBefore('?')
                        .ifBlank { "media_${System.currentTimeMillis()}" }
                    startDownloadJob(
                        jobKey = "direct_${validation.normalizedUrl}",
                        sourceMediaId = null,
                        sourceUrl = validation.normalizedUrl,
                        sourceLabel = validation.host,
                        preferredFileName = fileName,
                        hintType = null,
                        caption = null,
                        clearInputOnStart = true
                    )
                }
                runWithStorageCheck(hasLegacyStoragePermission, action)
            }
        }
    }

    fun downloadInstagramItem(item: InstagramMediaItem, hasLegacyStoragePermission: Boolean) {
        val url = item.mediaUrl
        if (url.isNullOrBlank()) {
            _events.tryEmit(
                UiEvent.ShowMessage("This post does not expose a downloadable media URL via the official API.", isError = true)
            )
            return
        }
        val type = if (item.isVideo) SavedMediaType.VIDEO else SavedMediaType.PHOTO
        val ext = if (item.isVideo) "mp4" else "jpg"
        runWithStorageCheck(hasLegacyStoragePermission) {
            startDownloadJob(
                jobKey = "ig_${item.id}",
                sourceMediaId = item.id,
                sourceUrl = url,
                sourceLabel = "Instagram @${_uiState.value.profile?.username ?: "account"}",
                preferredFileName = "ig_${item.id}.$ext",
                hintType = type,
                caption = item.caption
            )
        }
    }

    fun downloadCarouselChild(
        parentCaption: String?,
        child: InstagramChildItem,
        index: Int,
        hasLegacyStoragePermission: Boolean
    ) {
        val url = child.mediaUrl ?: return
        val isVideo = child.mediaType.equals("VIDEO", ignoreCase = true)
        val type = if (isVideo) SavedMediaType.VIDEO else SavedMediaType.PHOTO
        val ext = if (isVideo) "mp4" else "jpg"
        runWithStorageCheck(hasLegacyStoragePermission) {
            startDownloadJob(
                jobKey = "ig_${child.id}",
                sourceMediaId = child.id,
                sourceUrl = url,
                sourceLabel = "Instagram Carousel #$index",
                preferredFileName = "ig_${child.id}_$index.$ext",
                hintType = type,
                caption = parentCaption
            )
        }
    }

    fun retryDownload(entity: DownloadEntity, hasLegacyStoragePermission: Boolean) {
        runWithStorageCheck(hasLegacyStoragePermission) {
            startDownloadJob(
                jobKey = "retry_${entity.id}",
                sourceMediaId = entity.sourceMediaId,
                sourceUrl = entity.sourceUrl,
                sourceLabel = entity.sourceLabel,
                preferredFileName = entity.fileName,
                hintType = entity.mediaType,
                caption = entity.caption,
                existingRowId = entity.id
            )
        }
    }

    fun onLegacyStoragePermissionResult(granted: Boolean) {
        val action = pendingDownloadAction
        pendingDownloadAction = null
        if (granted) {
            action?.invoke()
        } else {
            _events.tryEmit(UiEvent.ShowMessage("Storage permission is required on Android 9 and earlier to save media.", isError = true))
        }
    }

    private fun runWithStorageCheck(hasLegacyPermission: Boolean, action: () -> Unit) {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P && !hasLegacyPermission) {
            pendingDownloadAction = action
            _events.tryEmit(UiEvent.RequestLegacyStoragePermission)
        } else {
            action()
        }
    }

    private fun startDownloadJob(
        jobKey: String,
        sourceMediaId: String?,
        sourceUrl: String,
        sourceLabel: String,
        preferredFileName: String,
        hintType: SavedMediaType?,
        caption: String?,
        existingRowId: Long? = null,
        clearInputOnStart: Boolean = false
    ) {
        if (activeJobs[jobKey]?.isActive == true) {
            _events.tryEmit(UiEvent.ShowMessage("This file is already downloading."))
            return
        }
        if (clearInputOnStart) {
            _uiState.update { it.copy(directUrlInput = "", directUrlError = null) }
        }
        val job = viewModelScope.launch {
            val result = repository.enqueueAndExecuteDownload(
                sourceMediaId = sourceMediaId,
                sourceUrl = sourceUrl,
                sourceLabel = sourceLabel,
                preferredFileName = preferredFileName,
                hintType = hintType,
                caption = caption,
                existingRowId = existingRowId
            )
            result.onSuccess { saved ->
                val kind = if (saved.mediaType == SavedMediaType.VIDEO) "Video" else "Photo"
                _events.tryEmit(UiEvent.ShowMessage("$kind saved to Gallery: ${saved.fileName}"))
                refreshGallery()
            }.onFailure { err ->
                _events.tryEmit(UiEvent.ShowMessage(err.message ?: "Download failed.", isError = true))
            }
            activeJobs.remove(jobKey)
        }
        activeJobs[jobKey] = job
    }

    fun cancelDownload(entity: DownloadEntity) {
        val matchingKeys = activeJobs.keys.filter { key ->
            key == "retry_${entity.id}" ||
                (entity.sourceMediaId != null && key == "ig_${entity.sourceMediaId}") ||
                key == "direct_${entity.sourceUrl}"
        }
        matchingKeys.forEach { key -> activeJobs.remove(key)?.cancel() }
        viewModelScope.launch {
            repository.markCancelled(entity.id)
        }
    }

    fun refreshGallery() {
        viewModelScope.launch {
            _uiState.update { it.copy(isGalleryLoading = true) }
            val items = repository.scanGallery()
            _uiState.update { it.copy(galleryItems = items, isGalleryLoading = false) }
        }
    }

    fun openGalleryItem(item: DeviceGalleryItem) {
        val target = if (item.mediaType == SavedMediaType.VIDEO) {
            ViewerTarget.Video(
                uriString = item.contentUri.toString(),
                title = item.displayName,
                mimeType = item.mimeType,
                sizeBytes = item.sizeBytes,
                dateMillis = item.dateAddedSeconds * 1000L,
                durationMs = item.durationMs,
                galleryItem = item
            )
        } else {
            ViewerTarget.Photo(
                uriString = item.contentUri.toString(),
                title = item.displayName,
                mimeType = item.mimeType,
                sizeBytes = item.sizeBytes,
                dateMillis = item.dateAddedSeconds * 1000L,
                galleryItem = item
            )
        }
        _uiState.update { it.copy(activeViewer = target) }
    }

    fun openHistoryItem(entity: DownloadEntity) {
        val uriStr = entity.localUri ?: run {
            _events.tryEmit(UiEvent.ShowMessage("File has not finished saving yet.", isError = true))
            return
        }
        val target = if (entity.mediaType == SavedMediaType.VIDEO) {
            ViewerTarget.Video(
                uriString = uriStr,
                title = entity.fileName,
                mimeType = entity.mimeType,
                sizeBytes = entity.fileSizeBytes,
                dateMillis = entity.createdAt,
                durationMs = 0L,
                historyEntity = entity
            )
        } else {
            ViewerTarget.Photo(
                uriString = uriStr,
                title = entity.fileName,
                mimeType = entity.mimeType,
                sizeBytes = entity.fileSizeBytes,
                dateMillis = entity.createdAt,
                historyEntity = entity
            )
        }
        _uiState.update { it.copy(activeViewer = target) }
    }

    fun closeViewer() {
        _uiState.update { it.copy(activeViewer = null) }
    }

    fun shareMedia(uriString: String, mimeType: String, title: String) {
        if (!repository.mediaEngine.shareMedia(uriString, mimeType, title)) {
            _events.tryEmit(UiEvent.ShowMessage("Unable to open share sheet for this file.", isError = true))
        }
    }

    fun openMediaExternally(uriString: String, mimeType: String) {
        if (!repository.mediaEngine.openMedia(uriString, mimeType)) {
            _events.tryEmit(UiEvent.ShowMessage("No compatible app found to open this file.", isError = true))
        }
    }

    fun deleteHistoryEntity(entity: DownloadEntity, deleteFile: Boolean = true) {
        viewModelScope.launch {
            repository.deleteDownload(entity, deleteFileFromDevice = deleteFile)
            if (_uiState.value.activeViewer?.uriStringOrNull() == entity.localUri) {
                _uiState.update { it.copy(activeViewer = null) }
            }
            refreshGallery()
            _events.tryEmit(UiEvent.ShowMessage(if (deleteFile) "Deleted file and history entry." else "Removed from history."))
        }
    }

    fun deleteGalleryItem(item: DeviceGalleryItem) {
        viewModelScope.launch {
            val removed = repository.deleteDeviceGalleryItem(item)
            if (removed) {
                // Also remove matching history row if present
                _uiState.value.downloads.firstOrNull { it.localUri == item.contentUri.toString() }?.let {
                    repository.deleteDownload(it, deleteFileFromDevice = false)
                }
                if (_uiState.value.activeViewer?.uriStringOrNull() == item.contentUri.toString()) {
                    _uiState.update { it.copy(activeViewer = null) }
                }
                refreshGallery()
                _events.tryEmit(UiEvent.ShowMessage("Deleted ${item.displayName} from Gallery."))
            } else {
                _events.tryEmit(UiEvent.ShowMessage("Could not delete file from device.", isError = true))
            }
        }
    }

    fun setHighestQuality(enabled: Boolean) {
        viewModelScope.launch { repository.setHighestQuality(enabled) }
    }

    fun setWifiOnly(enabled: Boolean) {
        viewModelScope.launch { repository.setWifiOnly(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNotificationsEnabled(enabled) }
    }

    fun setShowCaptions(enabled: Boolean) {
        viewModelScope.launch { repository.setShowCaptions(enabled) }
    }

    private fun ViewerTarget.uriStringOrNull(): String = when (this) {
        is ViewerTarget.Photo -> uriString
        is ViewerTarget.Video -> uriString
    }

    class Factory(private val repository: InstaSaveRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
