package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.CollectionEntity
import com.example.data.local.CollectionWithCount
import com.example.data.local.MemoryWithDetails
import com.example.ui.components.CollectionCoverCard
import com.example.ui.components.MemoraEmptyState
import com.example.ui.components.TimelineMemoryRow
import com.example.ui.components.resolveBundledDrawable
import com.example.util.DateUtils

private val presetCovers = listOf(
    "res://img_hero_vault" to "Vault",
    "res://img_collection_travel" to "Travel",
    "res://img_collection_family" to "Family",
    "res://img_onboarding_moments" to "Journal"
)

@Composable
fun CollectionsScreen(
    collections: List<CollectionWithCount>,
    onOpenCollection: (Long) -> Unit,
    onCreateCollection: (name: String, description: String, coverImage: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Collections", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                Text("${collections.size} curated chapters of your life", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = { showCreateDialog = true }, shape = RoundedCornerShape(50), modifier = Modifier.testTag("create_collection_button")) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(4.dp))
                Text("New")
            }
        }

        if (collections.isEmpty()) {
            MemoraEmptyState("No Collections Yet", "Group childhood, college, travel, and family moments into timeless chapters.", actionLabel = "Create Collection", onAction = { showCreateDialog = true }, modifier = Modifier.weight(1f))
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 160.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 104.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(collections, key = { it.collection.id }) { col ->
                    CollectionCoverCard(item = col, onClick = { onOpenCollection(col.collection.id) })
                }
            }
        }
    }

    if (showCreateDialog) {
        CollectionEditorDialog(initial = null, onDismiss = { showCreateDialog = false }, onSave = { name, desc, cover -> onCreateCollection(name, desc, cover); showCreateDialog = false })
    }
}

@Composable
fun CollectionDetailScreen(
    collection: CollectionEntity?,
    memories: List<MemoryWithDetails>,
    onBack: () -> Unit,
    onOpenMemory: (Long) -> Unit,
    onToggleFavourite: (Long, Boolean) -> Unit,
    onUpdateCollection: (CollectionEntity) -> Unit,
    onDeleteCollection: (CollectionEntity) -> Unit,
    onAddMemory: () -> Unit
) {
    BackHandler { onBack() }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
            Column(modifier = Modifier.weight(1f)) {
                Text(collection?.name ?: "Collection", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                if (collection != null) {
                    Text("${memories.size} memories · Created ${DateUtils.formatShortDate(collection.createdAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (collection != null) {
                IconButton(onClick = { showEditDialog = true }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit collection") }
                IconButton(onClick = { showDeleteConfirm = true }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete collection") }
            }
        }
        if (!collection?.description.isNullOrBlank()) {
            Text(collection!!.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        }
        if (memories.isEmpty()) {
            MemoraEmptyState("Empty Chapter", "Add photos, videos, YouTube links, or notes to bring this collection to life.", actionLabel = "Add Memory", onAction = onAddMemory, modifier = Modifier.weight(1f))
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                items(memories, key = { it.memory.id }) { item ->
                    TimelineMemoryRow(item, { onOpenMemory(item.memory.id) }, { onToggleFavourite(item.memory.id, item.memory.isFavourite) })
                }
            }
        }
    }

    if (showEditDialog && collection != null) {
        CollectionEditorDialog(initial = collection, onDismiss = { showEditDialog = false }, onSave = { name, desc, cover -> onUpdateCollection(collection.copy(name = name, description = desc, coverImage = cover)); showEditDialog = false })
    }
    if (showDeleteConfirm && collection != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete \"${collection.name}\"?") },
            text = { Text("Memories inside this collection will remain safely in your vault without a collection.") },
            confirmButton = {
                Button(onClick = { onDeleteCollection(collection); showDeleteConfirm = false; onBack() }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun CollectionEditorDialog(
    initial: CollectionEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, coverImage: String?) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var coverImage by remember { mutableStateOf(initial?.coverImage ?: presetCovers.first().first) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? -> if (uri != null) coverImage = uri.toString() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Collection" else "Edit Collection", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Collection Name") }, placeholder = { Text("e.g., Summer in Kyoto") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().testTag("collection_name_input"))
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description (optional)") }, maxLines = 2, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                Text("Cover Image", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presetCovers) { (resKey, label) ->
                        val selected = coverImage == resKey
                        val resId = resolveBundledDrawable(resKey)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).clickable { coverImage = resKey }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (resId != null) AsyncImage(model = resId, contentDescription = label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().aspectRatio(1f))
                            }
                        }
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                        ) {
                            Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Image, contentDescription = "Pick custom cover", tint = MaterialTheme.colorScheme.primary) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onSave(name.trim(), description.trim(), coverImage) }, enabled = name.isNotBlank(), shape = RoundedCornerShape(50), modifier = Modifier.testTag("collection_save_button")) {
                Text(if (initial == null) "Create" else "Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
