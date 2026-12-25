package com.example.ui.screens

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DownloadEntity
import com.example.data.local.DownloadStatus
import com.example.data.local.SavedMediaType
import com.example.data.media.DeviceGalleryItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.state.FormatUtils
import com.example.ui.state.GalleryTab
import com.example.ui.state.MainUiState
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.MagentaSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceStroke
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun GalleryScreen(
    uiState: MainUiState,
    onTabSelected: (GalleryTab) -> Unit,
    onRefreshGallery: () -> Unit,
    onOpenGalleryItem: (DeviceGalleryItem) -> Unit,
    onOpenHistoryItem: (DownloadEntity) -> Unit,
    onShare: (uri: String, mime: String, title: String) -> Unit,
    onOpenExternal: (uri: String, mime: String) -> Unit,
    onDeleteHistory: (DownloadEntity) -> Unit,
    onRetryHistory: (DownloadEntity) -> Unit,
    onGoToDownloader: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<DownloadEntity?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Gallery & Manager",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Saved in Pictures & Movies / InstaSavePro",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                IconButton(
                    onClick = onRefreshGallery,
                    modifier = Modifier.testTag("gallery_refresh_button")
                ) {
                    if (uiState.isGalleryLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = VioletPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                            tint = TextPrimary
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                GalleryTab.entries.forEachIndexed { idx, tab ->
                    val count = when (tab) {
                        GalleryTab.PHOTOS -> uiState.completedPhotoCount
                        GalleryTab.VIDEOS -> uiState.completedVideoCount
                        GalleryTab.HISTORY -> uiState.downloads.size
                    }
                    SegmentedButton(
                        selected = uiState.galleryTab == tab,
                        onClick = { onTabSelected(tab) },
                        shape = SegmentedButtonDefaults.itemShape(idx, GalleryTab.entries.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = VioletPrimary.copy(alpha = 0.28f),
                            activeContentColor = Color.White,
                            inactiveContainerColor = SurfaceCard,
                            inactiveContentColor = TextSecondary,
                            activeBorderColor = VioletPrimary,
                            inactiveBorderColor = SurfaceStroke
                        ),
                        modifier = Modifier.testTag("gallery_tab_${tab.name.lowercase()}")
                    ) {
                        Text(
                            text = "${tab.label} ($count)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            when (uiState.galleryTab) {
                GalleryTab.PHOTOS -> MediaGridSection(
                    items = uiState.galleryPhotos,
                    emptyTitle = "No Saved Photos Yet",
                    emptySubtitle = "Downloaded photos from your authorized Instagram account or HTTPS links appear here automatically.",
                    onOpenItem = onOpenGalleryItem,
                    onGoToDownloader = onGoToDownloader
                )
                GalleryTab.VIDEOS -> MediaGridSection(
                    items = uiState.galleryVideos,
                    emptyTitle = "No Saved Videos Yet",
                    emptySubtitle = "Downloaded videos and reels are stored in Movies/InstaSavePro with built-in playback.",
                    onOpenItem = onOpenGalleryItem,
                    onGoToDownloader = onGoToDownloader
                )
                GalleryTab.HISTORY -> HistoryListSection(
                    downloads = uiState.downloads,
                    onOpenItem = onOpenHistoryItem,
                    onShare = onShare,
                    onOpenExternal = onOpenExternal,
                    onDeleteRequest = { pendingDelete = it },
                    onRetry = onRetryHistory,
                    onGoToDownloader = onGoToDownloader
                )
            }
        }
    }

    pendingDelete?.let { entity ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = SurfaceCard,
            title = { Text("Delete downloaded item?", color = TextPrimary) },
            text = {
                Text(
                    text = "Remove ${entity.fileName} from your download history and device Gallery?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDelete = null
                        onDeleteHistory(entity)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRose),
                    modifier = Modifier.testTag("history_confirm_delete_button")
                ) {
                    Text("Delete", color = ObsidianBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun MediaGridSection(
    items: List<DeviceGalleryItem>,
    emptyTitle: String,
    emptySubtitle: String,
    onOpenItem: (DeviceGalleryItem) -> Unit,
    onGoToDownloader: () -> Unit
) {
    if (items.isEmpty()) {
        LazyColumn(contentPadding = PaddingValues(bottom = 28.dp)) {
            item {
                EmptyStateCard(
                    drawableRes = R.drawable.img_empty_gallery,
                    title = emptyTitle,
                    subtitle = emptySubtitle,
                    ctaLabel = "Open Downloader",
                    onCtaClick = onGoToDownloader,
                    ctaTestTag = "gallery_empty_open_downloader"
                )
            }
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 112.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(items, key = { "${it.mediaType}_${it.mediaStoreId}" }) { item ->
                GalleryGridTile(item = item, onClick = { onOpenItem(item) })
            }
        }
    }
}

@Composable
private fun GalleryGridTile(
    item: DeviceGalleryItem,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceCard)
            .clickable(onClick = onClick)
            .testTag("gallery_tile_${item.mediaStoreId}")
    ) {
        if (item.mediaType == SavedMediaType.VIDEO) {
            LocalVideoThumbnail(uri = item.contentUri, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(ObsidianBg.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play video",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (item.durationMs > 0) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ObsidianBg.copy(alpha = 0.8f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = FormatUtils.formatDuration(item.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
        } else {
            AsyncImage(
                model = item.contentUri,
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun LocalVideoThumbnail(
    uri: Uri,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(uri) {
        bitmap = withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            runCatching {
                retriever.setDataSource(context, uri)
                retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }.getOrNull().also {
                runCatching { retriever.release() }
            }
        }
    }

    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(SurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun HistoryListSection(
    downloads: List<DownloadEntity>,
    onOpenItem: (DownloadEntity) -> Unit,
    onShare: (uri: String, mime: String, title: String) -> Unit,
    onOpenExternal: (uri: String, mime: String) -> Unit,
    onDeleteRequest: (DownloadEntity) -> Unit,
    onRetry: (DownloadEntity) -> Unit,
    onGoToDownloader: () -> Unit
) {
    if (downloads.isEmpty()) {
        LazyColumn(contentPadding = PaddingValues(bottom = 28.dp)) {
            item {
                EmptyStateCard(
                    drawableRes = R.drawable.img_empty_gallery,
                    title = "Download History Empty",
                    subtitle = "Every photo and video download will be tracked here with preview, share, open, and delete controls.",
                    ctaLabel = "Start Downloading",
                    onCtaClick = onGoToDownloader,
                    ctaTestTag = "history_empty_open_downloader"
                )
            }
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(downloads, key = { it.id }) { entity ->
                HistoryItemCard(
                    entity = entity,
                    onOpen = { onOpenItem(entity) },
                    onShare = {
                        entity.localUri?.let { onShare(it, entity.mimeType, entity.fileName) }
                    },
                    onOpenExternal = {
                        entity.localUri?.let { onOpenExternal(it, entity.mimeType) }
                    },
                    onDelete = { onDeleteRequest(entity) },
                    onRetry = { onRetry(entity) }
                )
            }
        }
    }
}

@Composable
private fun HistoryItemCard(
    entity: DownloadEntity,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onOpenExternal: () -> Unit,
    onDelete: () -> Unit,
    onRetry: () -> Unit
) {
    val isCompleted = entity.status == DownloadStatus.COMPLETED && !entity.localUri.isNullOrBlank()
    val statusColor = when (entity.status) {
        DownloadStatus.COMPLETED -> SuccessEmerald
        DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> MagentaSecondary
        DownloadStatus.FAILED -> ErrorRose
        DownloadStatus.CANCELLED -> AmberTertiary
    }

    GlassCard(padding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = isCompleted, onClick = onOpen),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        if (entity.mediaType == SavedMediaType.VIDEO) {
                            LocalVideoThumbnail(
                                uri = Uri.parse(entity.localUri),
                                modifier = Modifier.fillMaxSize()
                            )
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(ObsidianBg.copy(alpha = 0.72f))
                                    .padding(3.dp)
                            )
                        } else {
                            AsyncImage(
                                model = Uri.parse(entity.localUri),
                                contentDescription = entity.fileName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        Icon(
                            imageVector = if (entity.status == DownloadStatus.FAILED) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entity.fileName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append(if (entity.mediaType == SavedMediaType.VIDEO) "Video" else "Photo")
                            append(" • ")
                            append(FormatUtils.formatFileSize(entity.fileSizeBytes))
                            val date = FormatUtils.formatDate(entity.createdAt)
                            if (date.isNotEmpty()) append(" • $date")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = entity.status.name + (entity.errorMessage?.let { " — $it" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (entity.status == DownloadStatus.DOWNLOADING) {
                LinearProgressIndicator(
                    progress = { entity.progress.coerceIn(0f, 1f) },
                    color = MagentaSecondary,
                    trackColor = SurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isCompleted) {
                    IconButton(onClick = onShare, modifier = Modifier.testTag("history_share_${entity.id}")) {
                        Icon(Icons.Rounded.Share, stringResource(R.string.cd_share_media), tint = TextSecondary)
                    }
                    IconButton(onClick = onOpenExternal, modifier = Modifier.testTag("history_open_${entity.id}")) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, stringResource(R.string.cd_open_media), tint = TextSecondary)
                    }
                } else if (entity.status == DownloadStatus.FAILED || entity.status == DownloadStatus.CANCELLED) {
                    TextButton(onClick = onRetry, modifier = Modifier.testTag("history_retry_${entity.id}")) {
                        Text("Retry", color = VioletPrimary)
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("history_delete_${entity.id}")) {
                    Icon(Icons.Rounded.Delete, stringResource(R.string.cd_delete_media), tint = ErrorRose)
                }
            }
        }
    }
}
