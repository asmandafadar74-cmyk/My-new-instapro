package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DownloadEntity
import com.example.data.local.DownloadStatus
import com.example.data.remote.InstagramChildItem
import com.example.data.remote.InstagramMediaItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.InstaGradientButton
import com.example.ui.components.MediaTypeBadge
import com.example.ui.state.FormatUtils
import com.example.ui.state.MainUiState
import com.example.ui.state.MediaFilter
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.MagentaSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceStroke
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPrimary

@Composable
fun DownloaderScreen(
    uiState: MainUiState,
    onDirectUrlChange: (String) -> Unit,
    onDirectDownload: () -> Unit,
    onFilterSelected: (MediaFilter) -> Unit,
    onConnectClick: () -> Unit,
    onRefreshFeed: () -> Unit,
    onLoadMore: () -> Unit,
    onDownloadItem: (InstagramMediaItem) -> Unit,
    onDownloadCarouselChild: (parentCaption: String?, child: InstagramChildItem, index: Int) -> Unit,
    onCancelDownload: (DownloadEntity) -> Unit,
    onRetryDownload: (DownloadEntity) -> Unit,
    onViewDownloaded: (DownloadEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeQueue = uiState.downloads.filter {
        it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Media Downloader",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = if (uiState.isConnected && uiState.profile != null) {
                                "Authorized feed for @${uiState.profile.username}"
                            } else {
                                "Save authorized photos & videos in original quality"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    if (uiState.isConnected) {
                        IconButton(
                            onClick = onRefreshFeed,
                            enabled = !uiState.isMediaLoading,
                            modifier = Modifier.testTag("downloader_refresh_button")
                        ) {
                            if (uiState.isMediaLoading) {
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
                }
            }

            // Direct Authorized HTTPS URL Card
            item {
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = MagentaSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.direct_url_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        OutlinedTextField(
                            value = uiState.directUrlInput,
                            onValueChange = onDirectUrlChange,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.direct_url_hint),
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            isError = uiState.directUrlError != null,
                            supportingText = uiState.directUrlError?.let { err ->
                                { Text(err, color = ErrorRose) }
                            },
                            trailingIcon = if (uiState.directUrlInput.isNotEmpty()) {
                                {
                                    IconButton(onClick = { onDirectUrlChange("") }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear URL",
                                            tint = TextMuted
                                        )
                                    }
                                }
                            } else null,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VioletPrimary,
                                unfocusedBorderColor = SurfaceStroke,
                                focusedContainerColor = ObsidianBg,
                                unfocusedContainerColor = ObsidianBg,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("downloader_url_input")
                        )
                        InstaGradientButton(
                            text = "One-Click Download",
                            icon = Icons.Rounded.Download,
                            onClick = onDirectDownload,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "downloader_url_submit_button"
                        )
                    }
                }
            }

            // Active Downloads Queue
            if (activeQueue.isNotEmpty()) {
                item {
                    Text(
                        text = "Active Downloads (${activeQueue.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
                items(activeQueue, key = { "active_${it.id}" }) { entity ->
                    ActiveDownloadCard(
                        entity = entity,
                        onCancel = { onCancelDownload(entity) }
                    )
                }
            }

            // Recent Failed Download Quick Retry
            val failedItems = uiState.downloads.filter { it.status == DownloadStatus.FAILED }.take(3)
            if (failedItems.isNotEmpty()) {
                items(failedItems, key = { "fail_${it.id}" }) { entity ->
                    FailedDownloadCard(
                        entity = entity,
                        onRetry = { onRetryDownload(entity) }
                    )
                }
            }

            // Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MediaFilter.entries.forEach { filter ->
                        val selected = uiState.mediaFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterSelected(filter) },
                            label = { Text(filter.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = SurfaceCard,
                                labelColor = TextSecondary,
                                selectedContainerColor = VioletPrimary.copy(alpha = 0.25f),
                                selectedLabelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = SurfaceStroke,
                                selectedBorderColor = VioletPrimary
                            ),
                            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            // Authorized Instagram Feed
            if (!uiState.isConnected) {
                item {
                    EmptyStateCard(
                        drawableRes = R.drawable.img_empty_media,
                        title = "Connect Official Instagram",
                        subtitle = "Sign in through official Instagram OAuth to browse your own photos, videos, and carousels with a Download button under every post.",
                        ctaLabel = stringResource(R.string.oauth_connect_button),
                        onCtaClick = onConnectClick,
                        ctaTestTag = "downloader_connect_button"
                    )
                }
            } else if (uiState.isMediaLoading && uiState.mediaItems.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = VioletPrimary)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Loading authorized media...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else if (uiState.mediaError != null && uiState.mediaItems.isEmpty()) {
                item {
                    GlassCard(borderColor = ErrorRose.copy(alpha = 0.5f)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Unable to load Instagram media",
                                style = MaterialTheme.typography.titleMedium,
                                color = ErrorRose
                            )
                            Text(
                                text = uiState.mediaError,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            OutlinedButton(
                                onClick = onRefreshFeed,
                                border = BorderStroke(1.dp, VioletPrimary),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = VioletPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Retry", color = VioletPrimary)
                            }
                        }
                    }
                }
            } else if (uiState.filteredMediaItems.isEmpty()) {
                item {
                    EmptyStateCard(
                        drawableRes = R.drawable.img_empty_media,
                        title = "No ${uiState.mediaFilter.label} Found",
                        subtitle = "Your connected Instagram account doesn't have any items matching this filter yet."
                    )
                }
            } else {
                items(uiState.filteredMediaItems, key = { it.id }) { item ->
                    AuthorizedMediaPostCard(
                        item = item,
                        showCaption = uiState.settings.showCaptionsInFeed,
                        completedEntity = uiState.completedEntityForSource(item.id),
                        activeEntity = uiState.activeEntityForSource(item.id),
                        uiState = uiState,
                        onDownload = { onDownloadItem(item) },
                        onDownloadChild = { child, index ->
                            onDownloadCarouselChild(item.caption, child, index)
                        },
                        onCancel = { entity -> onCancelDownload(entity) },
                        onView = { entity -> onViewDownloaded(entity) }
                    )
                }

                if (uiState.nextMediaCursor != null) {
                    item {
                        OutlinedButton(
                            onClick = onLoadMore,
                            enabled = !uiState.isMediaLoading,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, SurfaceStroke),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("downloader_load_more_button")
                        ) {
                            if (uiState.isMediaLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = VioletPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Load More Posts", color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthorizedMediaPostCard(
    item: InstagramMediaItem,
    showCaption: Boolean,
    completedEntity: DownloadEntity?,
    activeEntity: DownloadEntity?,
    uiState: MainUiState,
    onDownload: () -> Unit,
    onDownloadChild: (InstagramChildItem, Int) -> Unit,
    onCancel: (DownloadEntity) -> Unit,
    onView: (DownloadEntity) -> Unit
) {
    GlassCard(padding = PaddingValues(0.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Media Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(SurfaceElevated)
            ) {
                AsyncImage(
                    model = item.displayThumbnail,
                    contentDescription = item.caption ?: "Instagram media",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                MediaTypeBadge(
                    mediaType = item.mediaType,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                )
                if (item.isVideo) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(ObsidianBg.copy(alpha = 0.72f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Video",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showCaption && !item.caption.isNullOrBlank()) {
                    Text(
                        text = item.caption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val dateLabel = FormatUtils.formatInstagramTimestamp(item.timestamp)
                if (dateLabel.isNotBlank()) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }

                // Active progress bar if downloading
                if (activeEntity != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { activeEntity.progress.coerceIn(0f, 1f) },
                            color = MagentaSecondary,
                            trackColor = SurfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Downloading ${(activeEntity.progress * 100).toInt()}% • ${FormatUtils.formatFileSize(activeEntity.fileSizeBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            OutlinedButton(
                                onClick = { onCancel(activeEntity) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, SurfaceStroke),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Cancel", color = TextSecondary)
                            }
                        }
                    }
                }

                // Carousel individual slide downloads
                val children = item.children?.data.orEmpty()
                if (item.isCarousel && children.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Carousel Items (${children.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberTertiary
                        )
                        children.forEachIndexed { idx, child ->
                            val childDone = uiState.completedEntityForSource(child.id)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceElevated,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Slide ${idx + 1} • ${if (child.mediaType.equals("VIDEO", true)) "Video" else "Photo"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (childDone != null) {
                                        Button(
                                            onClick = { onView(childDone) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SuccessContainer),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, null, tint = SuccessEmerald, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("View", color = SuccessEmerald)
                                        }
                                    } else {
                                        Button(
                                            onClick = { onDownloadChild(child, idx + 1) },
                                            colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                                            shape = RoundedCornerShape(10.dp),
                                            enabled = !child.mediaUrl.isNullOrBlank(),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Download, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Save", color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Single photo / video Download button below every post
                    if (completedEntity != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onView(completedEntity) },
                                colors = ButtonDefaults.buttonColors(containerColor = SuccessContainer),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("view_saved_button_${item.id}")
                            ) {
                                Icon(Icons.Rounded.Visibility, null, tint = SuccessEmerald, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Saved • Preview", color = SuccessEmerald, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onDownload,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, SurfaceStroke),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("redownload_button_${item.id}")
                            ) {
                                Icon(Icons.Rounded.Download, null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                    } else {
                        InstaGradientButton(
                            text = if (item.isVideo) "Download Video" else "Download Photo",
                            icon = Icons.Rounded.Download,
                            enabled = activeEntity == null && !item.mediaUrl.isNullOrBlank(),
                            onClick = onDownload,
                            modifier = Modifier.fillMaxWidth(),
                            height = 48.dp,
                            testTag = "download_button_${item.id}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveDownloadCard(
    entity: DownloadEntity,
    onCancel: () -> Unit
) {
    GlassCard(borderColor = MagentaSecondary.copy(alpha = 0.55f)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entity.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${(entity.progress * 100).toInt()}% • ${FormatUtils.formatFileSize(entity.fileSizeBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MagentaSecondary
                    )
                }
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("cancel_download_${entity.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        tint = TextSecondary
                    )
                }
            }
            LinearProgressIndicator(
                progress = { entity.progress.coerceIn(0f, 1f) },
                color = MagentaSecondary,
                trackColor = SurfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
        }
    }
}

@Composable
private fun FailedDownloadCard(
    entity: DownloadEntity,
    onRetry: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, ErrorRose.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = ErrorRose,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entity.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entity.errorMessage ?: "Download failed",
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorRose,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onRetry,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, VioletPrimary),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("retry_download_${entity.id}")
            ) {
                Text("Retry", color = VioletPrimary)
            }
        }
    }
}
