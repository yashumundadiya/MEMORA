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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CollectionEntity
import com.example.data.local.MemoryType
import com.example.data.local.MemoryWithDetails
import com.example.ui.components.MemoryVisualThumbnail
import com.example.ui.components.memoryTypeIcon
import com.example.ui.viewmodel.PendingSharePayload
import com.example.util.DateUtils
import com.example.util.SmartOrganizer
import com.example.util.YouTubeUtils
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditMemoryScreen(
    existingMemory: MemoryWithDetails?,
    initialType: MemoryType,
    prefillShare: PendingSharePayload?,
    collections: List<CollectionEntity>,
    onBack: () -> Unit,
    onSave: (
        id: Long, title: String, description: String, type: MemoryType, mediaUri: String?,
        youtubeUrl: String?, thumbnailUri: String?, memoryDate: Long, location: String?,
        collectionId: Long?, isFavourite: Boolean, tags: List<String>, capsuleUnlockDate: Long?, dateCreated: Long
    ) -> Unit
) {
    BackHandler { onBack() }

    val editing = existingMemory?.memory
    var selectedType by remember(editing, initialType, prefillShare) { mutableStateOf(editing?.typeEnum ?: prefillShare?.type ?: initialType) }
    var title by remember(editing, prefillShare) { mutableStateOf(editing?.title ?: prefillShare?.title ?: "") }
    var description by remember(editing, prefillShare) { mutableStateOf(editing?.description ?: prefillShare?.description ?: "") }
    var mediaUri by remember(editing, prefillShare) { mutableStateOf(editing?.mediaUri ?: prefillShare?.mediaUri) }
    var youtubeUrl by remember(editing, prefillShare) { mutableStateOf(editing?.youtubeUrl ?: prefillShare?.youtubeUrl ?: "") }
    var customThumbUri by remember(editing) { mutableStateOf(editing?.thumbnailUri) }
    var location by remember(editing) { mutableStateOf(editing?.location ?: "") }
    var memoryDate by remember(editing) { mutableLongStateOf(editing?.memoryDate ?: System.currentTimeMillis()) }
    var selectedCollectionId by remember(editing) { mutableStateOf(editing?.collectionId) }
    var isFavourite by remember(editing) { mutableStateOf(editing?.isFavourite ?: false) }
    var tags by remember(existingMemory) {
        mutableStateOf(
            existingMemory?.tags?.map { it.name }
                ?: editing?.tagsText?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }
                ?: emptyList()
        )
    }
    var tagInput by remember { mutableStateOf("") }
    var capsuleEnabled by remember(editing) { mutableStateOf(editing?.capsuleUnlockDate != null) }
    var capsuleUnlockDate by remember(editing) { mutableLongStateOf(editing?.capsuleUnlockDate ?: Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 30) }.timeInMillis) }

    var showMemoryDatePicker by remember { mutableStateOf(false) }
    var showCapsuleDatePicker by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? -> if (uri != null) mediaUri = uri.toString() }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? -> if (uri != null) mediaUri = uri.toString() }
    val thumbPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? -> if (uri != null) customThumbUri = uri.toString() }

    val suggestedCollection = remember(title, description, location, tags, collections, selectedCollectionId) {
        if (selectedCollectionId != null) null else SmartOrganizer.suggestCollection(title, description, location, tags, collections)
    }
    val ytVideoId = remember(youtubeUrl) { YouTubeUtils.extractVideoId(youtubeUrl) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("add_edit_back")) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
            Text(if (editing == null) "Preserve a Memory" else "Edit Memory", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
            IconButton(onClick = { isFavourite = !isFavourite }, modifier = Modifier.testTag("add_edit_fav_toggle")) {
                Icon(if (isFavourite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = "Favourite", tint = if (isFavourite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MemoryType.entries) { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type; errorMessage = null },
                        leadingIcon = { Icon(memoryTypeIcon(type), contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(type.label) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary, selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary),
                        modifier = Modifier.testTag("type_chip_${type.name.lowercase()}")
                    )
                }
            }

            when (selectedType) {
                MemoryType.PHOTO -> {
                    if (!mediaUri.isNullOrBlank()) {
                        MemoryVisualThumbnail(mediaUri, null, MemoryType.PHOTO, false, "Selected photo", Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(20.dp)))
                    }
                    OutlinedButton(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().testTag("pick_photo_button")) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (mediaUri.isNullOrBlank()) "Choose Photo from Device" else "Change Photo")
                    }
                }
                MemoryType.VIDEO -> {
                    if (!mediaUri.isNullOrBlank()) {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Outlined.VideoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Video selected — will be copied privately into your vault.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    OutlinedButton(onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().testTag("pick_video_button")) {
                        Icon(Icons.Outlined.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (mediaUri.isNullOrBlank()) "Choose Video from Device" else "Change Video")
                    }
                }
                MemoryType.YOUTUBE -> {
                    OutlinedTextField(
                        value = youtubeUrl,
                        onValueChange = { youtubeUrl = it; errorMessage = null },
                        label = { Text("YouTube or Unlisted Video URL") },
                        placeholder = { Text("https://youtu.be/... or youtube.com/watch?v=...") },
                        singleLine = true,
                        isError = youtubeUrl.isNotBlank() && ytVideoId == null,
                        supportingText = {
                            if (youtubeUrl.isNotBlank() && ytVideoId == null) Text("Enter a valid youtube.com or youtu.be link")
                            else if (ytVideoId != null) Text("Video ID recognized: $ytVideoId")
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("youtube_url_input")
                    )
                    if (ytVideoId != null) {
                        MemoryVisualThumbnail(customThumbUri, youtubeUrl, MemoryType.YOUTUBE, false, "YouTube thumbnail preview", Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(18.dp)))
                    }
                    OutlinedButton(onClick = { thumbPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (customThumbUri.isNullOrBlank()) "Add Custom Thumbnail (Optional)" else "Change Custom Thumbnail")
                    }
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f), border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.youtube_unlisted_notice), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                }
                MemoryType.NOTE, MemoryType.SPECIAL_DATE -> {
                    if (!mediaUri.isNullOrBlank()) {
                        MemoryVisualThumbnail(mediaUri, null, selectedType, false, "Attached cover photo", Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(18.dp)))
                    }
                    OutlinedButton(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (mediaUri.isNullOrBlank()) "Attach Photo (Optional)" else "Change Attached Photo")
                    }
                }
            }

            OutlinedTextField(value = title, onValueChange = { title = it; errorMessage = null }, label = { Text("Memory Title") }, placeholder = { Text("Give this moment a name") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().testTag("memory_title_input"))
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Story, Notes & Reflections") }, placeholder = { Text("What do you want to remember about this moment?") }, minLines = 4, maxLines = 8, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().testTag("memory_description_input"))

            Surface(onClick = { showMemoryDatePicker = true }, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Memory Date", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(DateUtils.formatShortDate(memoryDate), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Text("Change", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                }
            }

            OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location (Optional)") }, placeholder = { Text("Where did this happen?") }, leadingIcon = { Icon(Icons.Outlined.LocationOn, contentDescription = null) }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())

            if (suggestedCollection != null) {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { selectedCollectionId = suggestedCollection.id }) {
                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("Suggested collection: ${suggestedCollection.name}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.weight(1f))
                        Text("Apply", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            if (collections.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Collection", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { FilterChip(selected = selectedCollectionId == null, onClick = { selectedCollectionId = null }, label = { Text("None") }, shape = RoundedCornerShape(50)) }
                        items(collections, key = { it.id }) { col ->
                            FilterChip(selected = selectedCollectionId == col.id, onClick = { selectedCollectionId = col.id }, label = { Text(col.name) }, shape = RoundedCornerShape(50))
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tags", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = tagInput, onValueChange = { tagInput = it }, placeholder = { Text("Add a tag (e.g., summer, friends)") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                    IconButton(onClick = { val clean = tagInput.trim().removePrefix("#"); if (clean.isNotEmpty() && tags.none { it.equals(clean, true) }) tags = tags + clean; tagInput = "" }) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add tag")
                    }
                }
                if (tags.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        tags.forEach { tag ->
                            InputChip(selected = false, onClick = { tags = tags - tag }, label = { Text("#$tag") }, trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = "Remove tag $tag", modifier = Modifier.size(16.dp)) })
                        }
                    }
                }
            }

            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Outlined.HourglassTop, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Digital Time Capsule", style = MaterialTheme.typography.titleSmall)
                            Text("Seal this memory until a future date", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = capsuleEnabled, onCheckedChange = { capsuleEnabled = it })
                    }
                    if (capsuleEnabled) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = { showCapsuleDatePicker = true }, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth()) {
                            Text("Open on ${DateUtils.formatShortDate(capsuleUnlockDate)}")
                        }
                    }
                }
            }

            if (errorMessage != null) Text(errorMessage!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(8.dp))
        }

        Surface(color = MaterialTheme.colorScheme.background, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    if (trimmedTitle.isEmpty()) { errorMessage = "Please enter a title for this memory."; return@Button }
                    if (selectedType == MemoryType.YOUTUBE && !YouTubeUtils.isValidYouTubeUrl(youtubeUrl)) { errorMessage = "Please enter a valid YouTube or youtu.be URL."; return@Button }
                    val finalTags = if (tagInput.isNotBlank()) {
                        val extra = tagInput.trim().removePrefix("#")
                        if (tags.none { it.equals(extra, true) }) tags + extra else tags
                    } else tags
                    val finalYtUrl = if (selectedType == MemoryType.YOUTUBE) YouTubeUtils.normalizeWatchUrl(youtubeUrl) ?: youtubeUrl.trim() else null
                    val unlockDate = if (capsuleEnabled) capsuleUnlockDate else null
                    onSave(editing?.id ?: 0L, trimmedTitle, description, selectedType, mediaUri, finalYtUrl, customThumbUri, memoryDate, location, selectedCollectionId, isFavourite, finalTags, unlockDate, editing?.dateCreated ?: System.currentTimeMillis())
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp).height(54.dp).testTag("save_memory_button")
            ) {
                Text(if (editing == null) "Save to Vault" else "Save Changes", style = MaterialTheme.typography.titleSmall)
            }
        }
    }

    if (showMemoryDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = memoryDate)
        DatePickerDialog(onDismissRequest = { showMemoryDatePicker = false }, confirmButton = { TextButton(onClick = { state.selectedDateMillis?.let { memoryDate = it }; showMemoryDatePicker = false }) { Text("Select") } }, dismissButton = { TextButton(onClick = { showMemoryDatePicker = false }) { Text("Cancel") } }) {
            DatePicker(state = state)
        }
    }
    if (showCapsuleDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = capsuleUnlockDate)
        DatePickerDialog(onDismissRequest = { showCapsuleDatePicker = false }, confirmButton = { TextButton(onClick = { state.selectedDateMillis?.let { capsuleUnlockDate = it }; showCapsuleDatePicker = false }) { Text("Seal Until Date") } }, dismissButton = { TextButton(onClick = { showCapsuleDatePicker = false }) { Text("Cancel") } }) {
            DatePicker(state = state)
        }
    }
}
