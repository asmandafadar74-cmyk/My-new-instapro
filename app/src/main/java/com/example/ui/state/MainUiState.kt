package com.example.ui.state

import android.net.Uri
import com.example.data.local.AppSettings
import com.example.data.local.DownloadEntity
import com.example.data.local.SavedMediaType
import com.example.data.media.DeviceGalleryItem
import com.example.data.remote.InstagramMediaItem
import com.example.data.remote.InstagramOAuthManager
import com.example.data.remote.InstagramProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppDestination(val route: String, val label: String) {
    HOME("home", "Home"),
    DOWNLOADER("downloader", "Download"),
    GALLERY("gallery", "Gallery"),
    SETTINGS("settings", "Settings")
}

enum class MediaFilter(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos"),
    CAROUSELS("Carousels")
}

enum class GalleryTab(val label: String) {
    PHOTOS("Photos"),
    VIDEOS("Videos"),
    HISTORY("History")
}

sealed class ViewerTarget {
    data class Photo(
        val uriString: String,
        val title: String,
        val mimeType: String,
        val sizeBytes: Long,
        val dateMillis: Long,
        val historyEntity: DownloadEntity? = null,
        val galleryItem: DeviceGalleryItem? = null
    ) : ViewerTarget()

    data class Video(
        val uriString: String,
        val title: String,
        val mimeType: String,
        val sizeBytes: Long,
        val dateMillis: Long,
        val durationMs: Long,
        val historyEntity: DownloadEntity? = null,
        val galleryItem: DeviceGalleryItem? = null
    ) : ViewerTarget()
}

data class MainUiState(
    val currentTab: AppDestination = AppDestination.HOME,
    val oauthConfig: InstagramOAuthManager.OAuthConfigStatus? = null,
    val isConnected: Boolean = false,
    val isAuthLoading: Boolean = false,
    val profile: InstagramProfile? = null,
    val authError: String? = null,
    val mediaItems: List<InstagramMediaItem> = emptyList(),
    val isMediaLoading: Boolean = false,
    val nextMediaCursor: String? = null,
    val mediaError: String? = null,
    val mediaFilter: MediaFilter = MediaFilter.ALL,
    val galleryTab: GalleryTab = GalleryTab.PHOTOS,
    val downloads: List<DownloadEntity> = emptyList(),
    val galleryItems: List<DeviceGalleryItem> = emptyList(),
    val isGalleryLoading: Boolean = false,
    val directUrlInput: String = "",
    val directUrlError: String? = null,
    val activeViewer: ViewerTarget? = null,
    val showOAuthSetupDialog: Boolean = false,
    val showLogoutDialog: Boolean = false,
    val showClearHistoryDialog: Boolean = false,
    val settings: AppSettings = AppSettings()
) {
    val activeDownloadCount: Int
        get() = downloads.count { it.status == com.example.data.local.DownloadStatus.DOWNLOADING || it.status == com.example.data.local.DownloadStatus.QUEUED }

    val completedPhotoCount: Int
        get() = galleryItems.count { it.mediaType == SavedMediaType.PHOTO }

    val completedVideoCount: Int
        get() = galleryItems.count { it.mediaType == SavedMediaType.VIDEO }

    val filteredMediaItems: List<InstagramMediaItem>
        get() = when (mediaFilter) {
            MediaFilter.ALL -> mediaItems
            MediaFilter.PHOTOS -> mediaItems.filter { it.mediaType.equals("IMAGE", ignoreCase = true) }
            MediaFilter.VIDEOS -> mediaItems.filter { it.isVideo }
            MediaFilter.CAROUSELS -> mediaItems.filter { it.isCarousel }
        }

    val galleryPhotos: List<DeviceGalleryItem>
        get() = galleryItems.filter { it.mediaType == SavedMediaType.PHOTO }

    val galleryVideos: List<DeviceGalleryItem>
        get() = galleryItems.filter { it.mediaType == SavedMediaType.VIDEO }

    fun completedEntityForSource(sourceId: String): DownloadEntity? =
        downloads.firstOrNull {
            it.sourceMediaId == sourceId && it.status == com.example.data.local.DownloadStatus.COMPLETED
        }

    fun activeEntityForSource(sourceId: String): DownloadEntity? =
        downloads.firstOrNull {
            it.sourceMediaId == sourceId &&
                (it.status == com.example.data.local.DownloadStatus.DOWNLOADING ||
                    it.status == com.example.data.local.DownloadStatus.QUEUED)
        }
}

sealed class UiEvent {
    data class ShowMessage(val message: String, val isError: Boolean = false) : UiEvent()
    data class OpenExternalBrowser(val uri: Uri) : UiEvent()
    data object RequestLegacyStoragePermission : UiEvent()
}

object FormatUtils {
    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "—"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }

    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "0:00"
        val totalSeconds = durationMs / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val hours = minutes / 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes % 60L, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatDate(millis: Long): String {
        if (millis <= 0L) return ""
        val sdf = SimpleDateFormat("MMM d, yyyy", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatInstagramTimestamp(iso: String?): String {
        if (iso.isNullOrBlank()) return ""
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US)
            val date = parser.parse(iso)
            if (date != null) formatDate(date.time) else iso.take(10)
        }.getOrDefault(iso.take(10))
    }
}
