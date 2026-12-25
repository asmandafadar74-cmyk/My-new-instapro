package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.R
import com.example.data.media.MediaStoreDownloadEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientRingAvatar
import com.example.ui.components.InstaGradientButton
import com.example.ui.components.PolicyInfoCard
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

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onConnectClick: () -> Unit,
    onLogoutRequest: () -> Unit,
    onLogoutConfirm: () -> Unit,
    onLogoutDismiss: () -> Unit,
    onHighestQualityToggle: (Boolean) -> Unit,
    onWifiOnlyToggle: (Boolean) -> Unit,
    onNotificationsToggle: (Boolean) -> Unit,
    onShowCaptionsToggle: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onClearHistoryRequest: () -> Unit,
    onClearHistoryConfirm: () -> Unit,
    onClearHistoryDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true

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
            item {
                Column {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Account, downloads, storage & privacy",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Account Card
            item {
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "Instagram Account",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        if (uiState.isConnected) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                GradientRingAvatar(
                                    imageUrl = uiState.profile?.profilePictureUrl,
                                    fallbackLetter = uiState.profile?.username ?: "IG",
                                    size = 52.dp,
                                    animated = false
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "@${uiState.profile?.username ?: "connected"}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Authorized via official OAuth",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SuccessEmerald
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onLogoutRequest,
                                border = BorderStroke(1.dp, ErrorRose.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_logout_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = ErrorRose, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.oauth_logout_button), color = ErrorRose)
                            }
                        } else {
                            Text(
                                text = "Not connected. Authenticate with official Instagram OAuth to browse and save your authorized posts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            InstaGradientButton(
                                text = stringResource(R.string.oauth_connect_button),
                                icon = Icons.AutoMirrored.Rounded.Login,
                                onClick = onConnectClick,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "settings_connect_button"
                            )
                        }
                    }
                }
            }

            // Download Preferences
            item {
                GlassCard(padding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Download Preferences",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        SettingSwitchRow(
                            icon = Icons.Rounded.HighQuality,
                            accent = VioletPrimary,
                            title = "Highest available quality",
                            subtitle = "Always request original authorized media URL",
                            checked = uiState.settings.highestQuality,
                            onCheckedChange = onHighestQualityToggle,
                            testTag = "setting_highest_quality_switch"
                        )
                        HorizontalDivider(color = SurfaceStroke.copy(alpha = 0.5f))
                        SettingSwitchRow(
                            icon = Icons.Rounded.Wifi,
                            accent = AmberTertiary,
                            title = "Wi-Fi only downloads",
                            subtitle = "Pause cellular downloads to save mobile data",
                            checked = uiState.settings.wifiOnlyDownloads,
                            onCheckedChange = onWifiOnlyToggle,
                            testTag = "setting_wifi_only_switch"
                        )
                        HorizontalDivider(color = SurfaceStroke.copy(alpha = 0.5f))
                        SettingSwitchRow(
                            icon = Icons.Rounded.Notifications,
                            accent = MagentaSecondary,
                            title = "Download notifications",
                            subtitle = "Show progress, completion, and error alerts",
                            checked = uiState.settings.notificationsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    onRequestNotificationPermission()
                                }
                                onNotificationsToggle(enabled)
                            },
                            testTag = "setting_notifications_switch"
                        )
                        HorizontalDivider(color = SurfaceStroke.copy(alpha = 0.5f))
                        SettingSwitchRow(
                            icon = Icons.Rounded.Subtitles,
                            accent = SuccessEmerald,
                            title = "Show post captions",
                            subtitle = "Display authorized captions under media cards",
                            checked = uiState.settings.showCaptionsInFeed,
                            onCheckedChange = onShowCaptionsToggle,
                            testTag = "setting_captions_switch"
                        )
                    }
                }
            }

            // Storage & Permissions
            item {
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Storage & Permissions",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        InfoRow(
                            icon = Icons.Rounded.Folder,
                            accent = VioletPrimary,
                            title = "Photos folder",
                            value = MediaStoreDownloadEngine.IMAGE_RELATIVE_PATH
                        )
                        InfoRow(
                            icon = Icons.Rounded.Folder,
                            accent = MagentaSecondary,
                            title = "Videos folder",
                            value = MediaStoreDownloadEngine.VIDEO_RELATIVE_PATH
                        )
                        InfoRow(
                            icon = Icons.Rounded.Security,
                            accent = SuccessEmerald,
                            title = "Storage mode",
                            value = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                "Scoped MediaStore (Android ${Build.VERSION.RELEASE})"
                            } else {
                                "Legacy External Storage (Android ${Build.VERSION.RELEASE})"
                            }
                        )
                        InfoRow(
                            icon = Icons.Rounded.Notifications,
                            accent = if (notifGranted) SuccessEmerald else AmberTertiary,
                            title = "Notifications permission",
                            value = if (notifGranted) "Granted" else "Not granted"
                        )
                        if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            OutlinedButton(
                                onClick = onRequestNotificationPermission,
                                border = BorderStroke(1.dp, VioletPrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_request_notif_button")
                            ) {
                                Text("Enable Notifications", color = VioletPrimary)
                            }
                        }
                        OutlinedButton(
                            onClick = onClearHistoryRequest,
                            enabled = uiState.downloads.isNotEmpty(),
                            border = BorderStroke(1.dp, SurfaceStroke),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_clear_history_button")
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Clear Download History", color = TextSecondary)
                        }
                    }
                }
            }

            // Policy & About
            item {
                PolicyInfoCard()
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCard
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Encrypted token store • Keystore AES-256-GCM",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelMedium,
                            color = VioletPrimary
                        )
                    }
                }
            }
        }
    }

    if (uiState.showLogoutDialog) {
        AlertDialog(
            onDismissRequest = onLogoutDismiss,
            containerColor = SurfaceCard,
            title = { Text("Disconnect Instagram?", color = TextPrimary) },
            text = {
                Text(
                    "Your encrypted OAuth session will be cleared from this device. Files already saved to Gallery remain untouched.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = onLogoutConfirm,
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRose),
                    modifier = Modifier.testTag("confirm_logout_button")
                ) {
                    Text("Log Out", color = ObsidianBg)
                }
            },
            dismissButton = {
                TextButton(onClick = onLogoutDismiss) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (uiState.showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = onClearHistoryDismiss,
            containerColor = SurfaceCard,
            title = { Text("Clear history?", color = TextPrimary) },
            text = {
                Text(
                    "This clears the Download History list only. Your downloaded photos and videos stay safe in your Gallery.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = onClearHistoryConfirm,
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                    modifier = Modifier.testTag("confirm_clear_history_button")
                ) {
                    Text("Clear", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = onClearHistoryDismiss) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = VioletPrimary,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SurfaceElevated,
                uncheckedBorderColor = SurfaceStroke
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = TextMuted)
            Text(value, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        }
    }
}
