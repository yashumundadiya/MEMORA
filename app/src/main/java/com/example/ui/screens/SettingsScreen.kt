package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.local.ThemeMode
import com.example.data.preferences.UserSettings
import com.example.ui.components.PinPadView
import com.example.util.SecurityUtils
import com.example.util.SmartOrganizer
import com.example.util.ThrowbackNotificationHelper
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun SettingsScreen(
    settings: UserSettings,
    storageBytes: Long,
    onBack: () -> Unit,
    onRefreshStorage: () -> Unit,
    onUpdateName: (String) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onSetPin: (String) -> Unit,
    onDisableLock: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onTestNotification: () -> Unit,
    onExportBackup: (android.net.Uri) -> Unit,
    onRestoreBackup: (android.net.Uri) -> Unit,
    onCreateShareableBackup: suspend () -> File,
    onClearCache: () -> Unit,
    onLoadSampleMemories: () -> Unit,
    onClearVault: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val biometricsSupported = remember(context) { SecurityUtils.canUseBiometrics(context) }

    var showThemeDialog by remember { mutableStateOf(false) }
    var showNameDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { onRefreshStorage() }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onRestoreBackup(uri)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleNotifications(true)
            onTestNotification()
        } else {
            onToggleNotifications(false)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f)
        ) {
            // Appearance & Personalization
            item {
                SettingsGroupCard(title = "Personalization") {
                    SettingsRow(
                        icon = Icons.Outlined.PersonOutline,
                        title = "Your Name",
                        subtitle = settings.userName.ifBlank { "Tap to personalize your greeting" },
                        onClick = { showNameDialog = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    SettingsRow(
                        icon = Icons.Outlined.DarkMode,
                        title = "Theme",
                        subtitle = settings.themeMode.label,
                        onClick = { showThemeDialog = true },
                        testTag = "settings_theme_row"
                    )
                }
            }

            // Privacy & Security
            item {
                SettingsGroupCard(title = "Privacy & Security") {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Lock,
                        title = "App Lock (4-Digit PIN)",
                        subtitle = if (settings.appLockEnabled) "Vault is protected with a salted PIN hash" else "Lock MEMORA with a personal PIN",
                        checked = settings.appLockEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) showPinSetupDialog = true else onDisableLock()
                        },
                        testTag = "settings_applock_switch"
                    )
                    if (settings.appLockEnabled) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        SettingsRow(
                            icon = Icons.Outlined.Lock,
                            title = "Change PIN",
                            subtitle = "Update your 4-digit vault PIN",
                            onClick = { showPinSetupDialog = true }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        SettingsSwitchRow(
                            icon = Icons.Outlined.Fingerprint,
                            title = "Biometric Unlock",
                            subtitle = if (biometricsSupported) "Use fingerprint or face unlock" else "No biometrics enrolled on this device",
                            checked = settings.biometricEnabled && biometricsSupported,
                            enabled = biometricsSupported,
                            onCheckedChange = onToggleBiometric
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        SettingsRow(
                            icon = Icons.Outlined.Lock,
                            title = "Lock Vault Now",
                            subtitle = "Immediately require PIN/biometric",
                            onClick = onLockNow
                        )
                    }
                }
            }

            // Notifications
            item {
                SettingsGroupCard(title = "Throwback Notifications") {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.NotificationsActive,
                        title = "On This Day Reminders",
                        subtitle = "Notify gently about memories from previous years",
                        checked = settings.throwbackNotificationsEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !ThrowbackNotificationHelper.canPostNotifications(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onToggleNotifications(enabled)
                            }
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    SettingsRow(
                        icon = Icons.Outlined.NotificationsActive,
                        title = "Send Test Throwback",
                        subtitle = "Preview how gentle reminders appear",
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !ThrowbackNotificationHelper.canPostNotifications(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onTestNotification()
                            }
                        }
                    )
                }
            }

            // Backup & Restore
            item {
                SettingsGroupCard(title = "Backup & Export") {
                    SettingsRow(
                        icon = Icons.Outlined.CloudUpload,
                        title = "Backup Vault to JSON",
                        subtitle = "Export collections, notes, tags & links locally",
                        onClick = { exportLauncher.launch("memora_backup.json") },
                        testTag = "settings_export_backup"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    SettingsRow(
                        icon = Icons.Outlined.CloudDownload,
                        title = "Restore from Backup",
                        subtitle = "Import a saved MEMORA JSON backup file",
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                        testTag = "settings_restore_backup"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    SettingsRow(
                        icon = Icons.Outlined.Share,
                        title = "Share Exported Backup",
                        subtitle = "Send your vault JSON to another device or drive",
                        onClick = {
                            scope.launch {
                                val file = onCreateShareableBackup()
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file
                                )
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(share, "Share MEMORA Backup"))
                                }
                            }
                        }
                    )
                }
            }

            // Storage & Data
            item {
                SettingsGroupCard(title = "Storage & Data") {
                    SettingsRow(
                        icon = Icons.Outlined.Storage,
                        title = "Private Vault Storage",
                        subtitle = "${SmartOrganizer.formatBytes(storageBytes)} stored strictly offline on this device",
                        onClick = onRefreshStorage
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    SettingsRow(
                        icon = Icons.Outlined.CleaningServices,
                        title = "Clear Export Cache",
                        subtitle = "Remove temporary exported JSON files",
                        onClick = onClearCache
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    SettingsRow(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "Load Sample Memories",
                        subtitle = "Explore Timeline, On This Day & Capsules with examples",
                        onClick = onLoadSampleMemories
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    SettingsRow(
                        icon = Icons.Outlined.DeleteForever,
                        title = "Clear Vault Data",
                        subtitle = "Permanently erase all memories stored on device",
                        isDestructive = true,
                        onClick = { showClearConfirm = true }
                    )
                }
            }

            // About
            item {
                SettingsGroupCard(title = "About") {
                    SettingsRow(
                        icon = Icons.Outlined.Info,
                        title = "About MEMORA",
                        subtitle = "Version 1.0 · Offline-first private sanctuary",
                        onClick = { showAboutDialog = true }
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "“Some moments deserve to live forever.”",
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Choose Theme") },
            text = {
                Column {
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onThemeChange(mode)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            RadioButton(
                                selected = settings.themeMode == mode,
                                onClick = {
                                    onThemeChange(mode)
                                    showThemeDialog = false
                                }
                            )
                            Text(mode.label, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) { Text("Done") }
            }
        )
    }

    if (showNameDialog) {
        var name by remember { mutableStateOf(settings.userName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Your Name") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Displayed in your Home greeting") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateName(name)
                    showNameDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPinSetupDialog) {
        var entered by remember { mutableStateOf("") }
        var firstPin by remember { mutableStateOf<String?>(null) }
        var pinError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = {
                Text(if (firstPin == null) "Set 4-Digit PIN" else "Confirm 4-Digit PIN")
            },
            text = {
                PinPadView(
                    enteredLength = entered.length,
                    errorMessage = pinError,
                    showBiometricButton = false,
                    onDigit = { d ->
                        if (entered.length < 4) {
                            pinError = null
                            val next = entered + d
                            entered = next
                            if (next.length == 4) {
                                if (firstPin == null) {
                                    firstPin = next
                                    entered = ""
                                } else if (firstPin == next) {
                                    onSetPin(next)
                                    showPinSetupDialog = false
                                } else {
                                    pinError = "PINs did not match. Start again."
                                    firstPin = null
                                    entered = ""
                                }
                            }
                        }
                    },
                    onBackspace = { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
                    onBiometricClick = {}
                )
            },
            confirmButton = {
                TextButton(onClick = { showPinSetupDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Erase All Vault Data?") },
            text = { Text("This permanently deletes all saved memories, local copied media, and custom collections on this device.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearVault()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Erase Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("MEMORA") },
            text = {
                Text(
                    "Your Personal Digital Memory Vault.\n\n" +
                        "All personal photos, videos, notes, collections, and dates stay privately on your device inside a local Room database. " +
                        "No media is ever uploaded to a server.\n\n" +
                        "YouTube Unlisted links remain hosted on YouTube—unlisted does not mean private, and bookmarking a link does not download the video.\n\n" +
                        "“Some moments deserve to live forever.”"
                )
            },
            confirmButton = {
                Button(onClick = { showAboutDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isDestructive: Boolean = false,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}
