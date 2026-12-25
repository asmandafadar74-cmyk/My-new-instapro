package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DownloadEntity
import com.example.data.local.DownloadStatus
import com.example.data.local.SavedMediaType
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientRingAvatar
import com.example.ui.components.InstaBrandMark
import com.example.ui.components.InstaGradientButton
import com.example.ui.components.PolicyInfoCard
import com.example.ui.components.StatPill
import com.example.ui.state.FormatUtils
import com.example.ui.state.GalleryTab
import com.example.ui.state.MainUiState
import com.example.ui.state.MediaFilter
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.HeroOverlayGradient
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

@Composable
fun HomeScreen(
    uiState: MainUiState,
    onConnectClick: () -> Unit,
    onRefreshAccount: () -> Unit,
    onOpenPhotoDownloader: () -> Unit,
    onOpenVideoDownloader: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onDirectUrlChange: (String) -> Unit,
    onDirectDownload: () -> Unit,
    onOpenHistoryItem: (DownloadEntity) -> Unit,
    onOpenGallery: (GalleryTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_vault)
    } else null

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
            // Top Brand Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InstaBrandMark(size = 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.brand_tagline),
                            style = MaterialTheme.typography.labelSmall,
                            color = MagentaSecondary
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.nav_settings),
                            tint = TextSecondary
                        )
                    }
                }
            }

            // Hero Banner Card
            item {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn() + slideInVertically { it / 6 }
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, SurfaceStroke),
                        color = SurfaceCard
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        ) {
                            AsyncImage(
                                model = R.drawable.img_hero_vault,
                                contentDescription = null,
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(HeroOverlayGradient)
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(18.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = VioletPrimary.copy(alpha = 0.25f),
                                    border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = if (uiState.isConnected) "AUTHORIZED SESSION ACTIVE" else "OFFICIAL OAUTH VAULT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Save Your Media\nIn Original Quality",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "One-click authorized downloads saved straight to Gallery.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Profile / Instagram OAuth Card
            item {
                ProfileOrConnectCard(
                    uiState = uiState,
                    onConnectClick = onConnectClick,
                    onRefreshAccount = onRefreshAccount
                )
            }

            // Stats Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatPill(
                        value = uiState.completedPhotoCount.toString(),
                        label = "Photos",
                        accent = VioletPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenGallery(GalleryTab.PHOTOS) }
                    )
                    StatPill(
                        value = uiState.completedVideoCount.toString(),
                        label = "Videos",
                        accent = MagentaSecondary,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenGallery(GalleryTab.VIDEOS) }
                    )
                    StatPill(
                        value = uiState.downloads.size.toString(),
                        label = "History",
                        accent = AmberTertiary,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenHistory() }
                    )
                }
            }

            // Quick Launcher Grid
            item {
                Text(
                    text = "Quick Tools",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionTile(
                        title = "Photo\nDownloader",
                        subtitle = "HD JPG / PNG",
                        icon = Icons.Rounded.PhotoLibrary,
                        accent = VioletPrimary,
                        onClick = onOpenPhotoDownloader,
                        testTag = "home_photo_downloader_tile",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Video\nDownloader",
                        subtitle = "Full MP4 Reels",
                        icon = Icons.Rounded.VideoLibrary,
                        accent = MagentaSecondary,
                        onClick = onOpenVideoDownloader,
                        testTag = "home_video_downloader_tile",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionTile(
                        title = "Download\nHistory",
                        subtitle = "${uiState.downloads.count { it.status == DownloadStatus.COMPLETED }} completed",
                        icon = Icons.Rounded.History,
                        accent = AmberTertiary,
                        onClick = onOpenHistory,
                        testTag = "home_history_tile",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "App\nSettings",
                        subtitle = "Quality & Wi-Fi",
                        icon = Icons.Rounded.Settings,
                        accent = SuccessEmerald,
                        onClick = onOpenSettings,
                        testTag = "home_settings_tile",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Direct Authorized URL Bar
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
                                tint = AmberTertiary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.direct_url_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "Have a direct HTTPS photo or video file URL you're authorized to save? Paste it below for one-click Gallery download.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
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
                            supportingText = uiState.directUrlError?.let { msg ->
                                { Text(msg, color = ErrorRose) }
                            },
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
                                .testTag("home_direct_url_input")
                        )
                        InstaGradientButton(
                            text = "Save to Gallery",
                            icon = Icons.Rounded.Download,
                            onClick = onDirectDownload,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "home_direct_download_button"
                        )
                    }
                }
            }

            // Recent Completed Downloads Strip
            val recentCompleted = uiState.downloads.filter { it.status == DownloadStatus.COMPLETED }.take(8)
            if (recentCompleted.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Downloads",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        TextButton(onClick = onOpenHistory) {
                            Text("See All", color = VioletPrimary)
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = VioletPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentCompleted, key = { it.id }) { item ->
                            RecentDownloadChipCard(
                                entity = item,
                                onClick = { onOpenHistoryItem(item) }
                            )
                        }
                    }
                }
            }

            // Compliance Transparency Notice
            item {
                PolicyInfoCard()
            }
        }
    }
}

@Composable
private fun ProfileOrConnectCard(
    uiState: MainUiState,
    onConnectClick: () -> Unit,
    onRefreshAccount: () -> Unit
) {
    GlassCard(
        borderColor = if (uiState.isConnected) VioletPrimary.copy(alpha = 0.65f) else SurfaceStroke
    ) {
        if (uiState.isConnected && uiState.profile != null) {
            val profile = uiState.profile
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GradientRingAvatar(
                        imageUrl = profile.profilePictureUrl,
                        fallbackLetter = profile.username,
                        size = 64.dp
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "@${profile.username}",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Connected",
                                tint = SuccessEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (!profile.name.isNullOrBlank()) {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = buildString {
                                append(profile.accountType ?: "Instagram Account")
                                profile.mediaCount?.let { append(" • $it posts") }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = VioletPrimary
                        )
                    }
                    IconButton(
                        onClick = onRefreshAccount,
                        enabled = !uiState.isAuthLoading,
                        modifier = Modifier.testTag("home_refresh_profile_button")
                    ) {
                        if (uiState.isAuthLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = VioletPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.action_refresh),
                                tint = TextSecondary
                            )
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GradientRingAvatar(
                        imageUrl = null,
                        fallbackLetter = "IG",
                        size = 58.dp
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.oauth_connect_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.oauth_connect_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                if (uiState.authError != null) {
                    Text(
                        text = uiState.authError,
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRose
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InstaGradientButton(
                        text = if (uiState.isAuthLoading) "Connecting..." else stringResource(R.string.oauth_connect_button),
                        icon = Icons.AutoMirrored.Rounded.Login,
                        enabled = !uiState.isAuthLoading,
                        onClick = onConnectClick,
                        modifier = Modifier.weight(1f),
                        testTag = "home_connect_instagram_button"
                    )
                    if (uiState.oauthConfig?.isReadyForOAuth != true) {
                        OutlinedButton(
                            onClick = onConnectClick,
                            border = BorderStroke(1.dp, SurfaceStroke),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("home_oauth_status_button")
                        ) {
                            Text("Setup Info", color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, SurfaceStroke.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RecentDownloadChipCard(
    entity: DownloadEntity,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(126.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, SurfaceStroke.copy(alpha = 0.6f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(SurfaceElevated)
            ) {
                if (!entity.localUri.isNullOrBlank()) {
                    AsyncImage(
                        model = android.net.Uri.parse(entity.localUri),
                        contentDescription = entity.fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (entity.mediaType == SavedMediaType.VIDEO) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(ObsidianBg.copy(alpha = 0.72f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = entity.fileName,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = FormatUtils.formatFileSize(entity.fileSizeBytes),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}
