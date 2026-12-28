package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.local.CollectionEntity
import com.example.data.local.MemoryType
import com.example.data.local.MemoryWithDetails
import com.example.ui.components.LocalVideoPlayerCard
import com.example.ui.components.MemoryVisualThumbnail
import com.example.ui.components.YouTubePlayerCard
import com.example.ui.components.memoryTypeIcon
import com.example.ui.components.resolveBundledDrawable
import com.example.util.DateUtils
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoryDetailScreen(
    item: MemoryWithDetails?,
    allCollections: List<CollectionEntity>,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onToggleFavourite: (Long, Boolean) -> Unit,
    onMoveCollection: (Long, Long?) -> Unit,
    onUnlockCapsule: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showMoveDialog by remember { mutableStateOf(false) }
    var showUnlockConfirm by remember { mutableStateOf(false) }
    var showFullscreenPhoto by remember { mutableStateOf(false) }

    if (item == null) {
        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
            Text("Memory not found", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    val memory = item.memory
    val type = memory.typeEnum
    val isLocked = memory.isCapsuleLocked

    val shareMemory: () -> Unit = {
        val shareText = buildString {
            append(memory.title).append("\n")
            append(DateUtils.formatShortDate(memory.memoryDate)).append("\n")
            if (!memory.location.isNullOrBlank()) append("Location: ${memory.location}\n")
            if (memory.description.isNotBlank()) append("\n${memory.description}\n")
            if (!memory.youtubeUrl.isNullOrBlank()) append("\nWatch: ${memory.youtubeUrl}")
            append("\n\n— Preserved in MEMORA")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            this.type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, memory.title)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share Memory")) }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { onToggleFavourite(memory.id, memory.isFavourite) }, modifier = Modifier.testTag("detail_fav_button")) {
                Icon(if (memory.isFavourite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = "Toggle favourite", tint = if (memory.isFavourite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onBackground)
            }
            if (!isLocked) {
                IconButton(onClick = { showMoveDialog = true }, modifier = Modifier.testTag("detail_move_button")) { Icon(Icons.Outlined.DriveFileMove, contentDescription = "Move to collection") }
                IconButton(onClick = shareMemory, modifier = Modifier.testTag("detail_share_button")) { Icon(Icons.Outlined.Share, contentDescription = "Share memory") }
                IconButton(onClick = { onEdit(memory.id) }, modifier = Modifier.testTag("detail_edit_button")) { Icon(Icons.Outlined.Edit, contentDescription = "Edit memory") }
            }
            IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.testTag("detail_delete_button")) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete memory", tint = MaterialTheme.colorScheme.error)
            }
        }

        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (isLocked && memory.capsuleUnlockDate != null) {
                val daysLeft = DateUtils.daysUntil(memory.capsuleUnlockDate)
                Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))).padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.2f), modifier = Modifier.size(64.dp)) {
                            Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Lock, contentDescription = "Sealed capsule", tint = Color.White, modifier = Modifier.size(30.dp)) }
                        }
                        Text(memory.title, style = MaterialTheme.typography.headlineMedium, color = Color.White, textAlign = TextAlign.Center)
                        Text("Sealed until ${DateUtils.formatShortDate(memory.capsuleUnlockDate)}\n($daysLeft ${if (daysLeft == 1L) "day" else "days"} remaining)", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f), textAlign = TextAlign.Center)
                        OutlinedButton(onClick = { showUnlockConfirm = true }, shape = RoundedCornerShape(50), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.8f)), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)) {
                            Text("Open Capsule Early")
                        }
                    }
                }
            } else {
                when {
                    type == MemoryType.YOUTUBE && !memory.youtubeUrl.isNullOrBlank() -> YouTubePlayerCard(memory.youtubeUrl, memory.thumbnailUri)
                    type == MemoryType.VIDEO && !memory.mediaUri.isNullOrBlank() -> LocalVideoPlayerCard(memory.mediaUri)
                    !memory.mediaUri.isNullOrBlank() -> MemoryVisualThumbnail(memory.mediaUri, null, type, false, memory.title, Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(22.dp)).clickable { showFullscreenPhoto = true })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(50)) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(memoryTypeIcon(type), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(type.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                    if (item.collection != null) {
                        Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(50), modifier = Modifier.clip(RoundedCornerShape(50)).clickable { showMoveDialog = true }) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(item.collection.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Text(memory.title, style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.onBackground)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(DateUtils.formatDateTime(memory.memoryDate), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!memory.location.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(memory.location, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (memory.description.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)), modifier = Modifier.fillMaxWidth()) {
                        Text(memory.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(18.dp))
                    }
                }
                if (item.tags.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        item.tags.forEach { tag -> AssistChip(onClick = {}, label = { Text("#${tag.name}") }, shape = RoundedCornerShape(50)) }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(onDismissRequest = { showDeleteConfirm = false }, title = { Text("Delete this memory?") }, text = { Text("This action permanently removes \"${memory.title}\" from your local vault.") }, confirmButton = { Button(onClick = { showDeleteConfirm = false; onDelete(memory.id) }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("Delete") } }, dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } })
    }
    if (showUnlockConfirm) {
        AlertDialog(onDismissRequest = { showUnlockConfirm = false }, title = { Text("Open Time Capsule Early?") }, text = { Text("Are you sure you want to unseal this memory before its scheduled date?") }, confirmButton = { Button(onClick = { showUnlockConfirm = false; onUnlockCapsule(memory.id) }) { Text("Open Now") } }, dismissButton = { TextButton(onClick = { showUnlockConfirm = false }) { Text("Keep Sealed") } })
    }
    if (showMoveDialog) {
        var pickedId by remember { mutableStateOf(memory.collectionId) }
        AlertDialog(
            onDismissRequest = { showMoveDialog = false },
            title = { Text("Move to Collection") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { pickedId = null }.padding(vertical = 6.dp)) {
                        RadioButton(selected = pickedId == null, onClick = { pickedId = null })
                        Text("No Collection", modifier = Modifier.padding(start = 8.dp))
                    }
                    allCollections.forEach { col ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { pickedId = col.id }.padding(vertical = 6.dp)) {
                            RadioButton(selected = pickedId == col.id, onClick = { pickedId = col.id })
                            Text(col.name, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { onMoveCollection(memory.id, pickedId); showMoveDialog = false }) { Text("Move") } },
            dismissButton = { TextButton(onClick = { showMoveDialog = false }) { Text("Cancel") } }
        )
    }
    if (showFullscreenPhoto && !memory.mediaUri.isNullOrBlank()) {
        val bundled = resolveBundledDrawable(memory.mediaUri)
        val model: Any? = when { bundled != null -> bundled; memory.mediaUri.startsWith("content://") -> Uri.parse(memory.mediaUri); File(memory.mediaUri).exists() -> File(memory.mediaUri); else -> null }
        Dialog(onDismissRequest = { showFullscreenPhoto = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black).clickable { showFullscreenPhoto = false }) {
                if (model != null) AsyncImage(model = model, contentDescription = memory.title, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                IconButton(onClick = { showFullscreenPhoto = false }, modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close preview", tint = Color.White)
                }
            }
        }
    }
}
