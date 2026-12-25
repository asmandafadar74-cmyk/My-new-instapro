package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.InstaBrandMark
import com.example.ui.components.OAuthSetupDialog
import com.example.ui.screens.DownloaderScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MediaViewerOverlay
import com.example.ui.screens.SettingsScreen
import com.example.ui.state.AppDestination
import com.example.ui.state.GalleryTab
import com.example.ui.state.MediaFilter
import com.example.ui.state.UiEvent
import com.example.ui.state.ViewerTarget
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.MagentaSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VioletContainer
import com.example.ui.theme.VioletPrimary

@Composable
fun InstaSaveScaffold(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val legacyStorageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onLegacyStoragePermissionResult(granted)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setNotificationsEnabled(granted)
    }

    fun hasLegacyStoragePermission(): Boolean =
        Build.VERSION.SDK_INT > Build.VERSION_CODES.P ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is UiEvent.OpenExternalBrowser -> {
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, event.uri).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }.onFailure {
                        snackbarHostState.showSnackbar("No browser available to open Instagram sign-in.")
                    }
                }
                is UiEvent.RequestLegacyStoragePermission -> {
                    legacyStorageLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 700.dp

            Scaffold(
                containerColor = ObsidianBg,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = SurfaceCard,
                            contentColor = TextPrimary,
                            actionColor = VioletPrimary
                        )
                    }
                },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = SurfaceDark,
                            windowInsets = WindowInsets.navigationBars,
                            tonalElevation = 0.dp
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = uiState.currentTab == dest
                                val badgeCount = if (dest == AppDestination.DOWNLOADER) uiState.activeDownloadCount else 0
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest) },
                                    icon = {
                                        NavIconWithBadge(dest, selected, badgeCount)
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = VioletPrimary,
                                        selectedTextColor = TextPrimary,
                                        indicatorColor = VioletContainer,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = SurfaceDark,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(Modifier.height(12.dp))
                            InstaBrandMark(size = 40.dp)
                            Spacer(Modifier.height(20.dp))
                            AppDestination.entries.forEach { dest ->
                                val selected = uiState.currentTab == dest
                                val badgeCount = if (dest == AppDestination.DOWNLOADER) uiState.activeDownloadCount else 0
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest) },
                                    icon = { NavIconWithBadge(dest, selected, badgeCount) },
                                    label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = VioletPrimary,
                                        selectedTextColor = TextPrimary,
                                        indicatorColor = VioletContainer,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    ),
                                    modifier = Modifier.testTag("rail_tab_${dest.route}")
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = uiState.currentTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "tab_content",
                        modifier = Modifier.weight(1f)
                    ) { destination ->
                        when (destination) {
                            AppDestination.HOME -> HomeScreen(
                                uiState = uiState,
                                onConnectClick = viewModel::startInstagramOAuth,
                                onRefreshAccount = viewModel::refreshAuthorizedAccount,
                                onOpenPhotoDownloader = { viewModel.openDownloaderFiltered(MediaFilter.PHOTOS) },
                                onOpenVideoDownloader = { viewModel.openDownloaderFiltered(MediaFilter.VIDEOS) },
                                onOpenHistory = { viewModel.openGalleryTab(GalleryTab.HISTORY) },
                                onOpenSettings = { viewModel.selectTab(AppDestination.SETTINGS) },
                                onDirectUrlChange = viewModel::updateDirectUrlInput,
                                onDirectDownload = { viewModel.downloadDirectUrl(hasLegacyStoragePermission()) },
                                onOpenHistoryItem = viewModel::openHistoryItem,
                                onOpenGallery = viewModel::openGalleryTab
                            )
                            AppDestination.DOWNLOADER -> DownloaderScreen(
                                uiState = uiState,
                                onDirectUrlChange = viewModel::updateDirectUrlInput,
                                onDirectDownload = { viewModel.downloadDirectUrl(hasLegacyStoragePermission()) },
                                onFilterSelected = viewModel::setMediaFilter,
                                onConnectClick = viewModel::startInstagramOAuth,
                                onRefreshFeed = viewModel::refreshAuthorizedAccount,
                                onLoadMore = viewModel::loadMoreMedia,
                                onDownloadItem = { item ->
                                    viewModel.downloadInstagramItem(item, hasLegacyStoragePermission())
                                },
                                onDownloadCarouselChild = { caption, child, index ->
                                    viewModel.downloadCarouselChild(caption, child, index, hasLegacyStoragePermission())
                                },
                                onCancelDownload = viewModel::cancelDownload,
                                onRetryDownload = { entity ->
                                    viewModel.retryDownload(entity, hasLegacyStoragePermission())
                                },
                                onViewDownloaded = viewModel::openHistoryItem
                            )
                            AppDestination.GALLERY -> GalleryScreen(
                                uiState = uiState,
                                onTabSelected = viewModel::setGalleryTab,
                                onRefreshGallery = viewModel::refreshGallery,
                                onOpenGalleryItem = viewModel::openGalleryItem,
                                onOpenHistoryItem = viewModel::openHistoryItem,
                                onShare = viewModel::shareMedia,
                                onOpenExternal = viewModel::openMediaExternally,
                                onDeleteHistory = { viewModel.deleteHistoryEntity(it, deleteFile = true) },
                                onRetryHistory = { entity ->
                                    viewModel.retryDownload(entity, hasLegacyStoragePermission())
                                },
                                onGoToDownloader = { viewModel.selectTab(AppDestination.DOWNLOADER) }
                            )
                            AppDestination.SETTINGS -> SettingsScreen(
                                uiState = uiState,
                                onConnectClick = viewModel::startInstagramOAuth,
                                onLogoutRequest = viewModel::requestLogoutConfirmation,
                                onLogoutConfirm = viewModel::confirmLogout,
                                onLogoutDismiss = viewModel::dismissLogoutDialog,
                                onHighestQualityToggle = viewModel::setHighestQuality,
                                onWifiOnlyToggle = viewModel::setWifiOnly,
                                onNotificationsToggle = viewModel::setNotificationsEnabled,
                                onShowCaptionsToggle = viewModel::setShowCaptions,
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onClearHistoryRequest = viewModel::requestClearHistoryDialog,
                                onClearHistoryConfirm = viewModel::confirmClearHistory,
                                onClearHistoryDismiss = viewModel::dismissClearHistoryDialog
                            )
                        }
                    }
                }
            }
        }

        // Full-Screen Media Viewer Overlay (Photo Pinch-Zoom or Video Player)
        AnimatedVisibility(
            visible = uiState.activeViewer != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            uiState.activeViewer?.let { viewer ->
                MediaViewerOverlay(
                    target = viewer,
                    onClose = viewModel::closeViewer,
                    onShare = viewModel::shareMedia,
                    onOpenExternal = viewModel::openMediaExternally,
                    onDelete = { target ->
                        when (target) {
                            is ViewerTarget.Photo -> {
                                when {
                                    target.historyEntity != null -> viewModel.deleteHistoryEntity(target.historyEntity, true)
                                    target.galleryItem != null -> viewModel.deleteGalleryItem(target.galleryItem)
                                }
                            }
                            is ViewerTarget.Video -> {
                                when {
                                    target.historyEntity != null -> viewModel.deleteHistoryEntity(target.historyEntity, true)
                                    target.galleryItem != null -> viewModel.deleteGalleryItem(target.galleryItem)
                                }
                            }
                        }
                    }
                )
            }
        }

        if (uiState.showOAuthSetupDialog) {
            OAuthSetupDialog(
                config = uiState.oauthConfig,
                onDismiss = viewModel::dismissOAuthSetupDialog
            )
        }
    }
}

@Composable
private fun NavIconWithBadge(
    dest: AppDestination,
    selected: Boolean,
    badgeCount: Int
) {
    val icon: ImageVector = when (dest) {
        AppDestination.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
        AppDestination.DOWNLOADER -> if (selected) Icons.Rounded.Download else Icons.Outlined.Download
        AppDestination.GALLERY -> if (selected) Icons.Rounded.PhotoLibrary else Icons.Outlined.PhotoLibrary
        AppDestination.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
    }
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MagentaSecondary,
                    contentColor = Color.White
                ) {
                    Text(badgeCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = dest.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = dest.label)
    }
}
