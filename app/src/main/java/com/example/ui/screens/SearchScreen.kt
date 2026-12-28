package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.CollectionEntity
import com.example.data.local.MemoryType
import com.example.data.local.MemoryWithDetails
import com.example.ui.components.MemoraEmptyState
import com.example.ui.components.TimelineMemoryRow
import com.example.util.DateUtils

@Composable
fun SearchScreen(
    memories: List<MemoryWithDetails>,
    collections: List<CollectionEntity>,
    onBack: () -> Unit,
    onOpenMemory: (Long) -> Unit,
    onToggleFavourite: (Long, Boolean) -> Unit
) {
    BackHandler { onBack() }
    var query by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf("ALL") }
    var selectedCollectionId by remember { mutableStateOf<Long?>(null) }

    val results = remember(memories, query, selectedTypeFilter, selectedCollectionId) {
        val q = query.trim().lowercase()
        memories.filter { item ->
            val mem = item.memory
            val matchesType = when (selectedTypeFilter) { "ALL" -> true; "FAV" -> mem.isFavourite; else -> mem.mediaType == selectedTypeFilter }
            val matchesCol = selectedCollectionId == null || mem.collectionId == selectedCollectionId
            val matchesQuery = q.isEmpty() || mem.title.lowercase().contains(q) || mem.description.lowercase().contains(q) ||
                (mem.location?.lowercase()?.contains(q) == true) || (item.collection?.name?.lowercase()?.contains(q) == true) ||
                item.tags.any { it.name.lowercase().contains(q) } || mem.tagsText.lowercase().contains(q) || DateUtils.formatShortDate(mem.memoryDate).lowercase().contains(q)
            matchesType && matchesCol && matchesQuery
        }
    }

    val typeFilters = listOf("ALL" to "All", MemoryType.PHOTO.name to "Photos", MemoryType.VIDEO.name to "Videos", MemoryType.YOUTUBE.name to "YouTube", MemoryType.NOTE.name to "Notes", "FAV" to "Favourites")

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search title, story, tags, date...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, contentDescription = "Clear search") } },
                singleLine = true,
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1f).padding(end = 12.dp).testTag("search_input")
            )
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(typeFilters, key = { it.first }) { (key, label) ->
                FilterChip(selected = selectedTypeFilter == key, onClick = { selectedTypeFilter = key }, label = { Text(label) }, shape = RoundedCornerShape(50), colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary))
            }
        }
        if (collections.isNotEmpty()) {
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(selected = selectedCollectionId == null, onClick = { selectedCollectionId = null }, label = { Text("All Collections") }, shape = RoundedCornerShape(50)) }
                items(collections, key = { "sc_${it.id}" }) { col ->
                    FilterChip(selected = selectedCollectionId == col.id, onClick = { selectedCollectionId = if (selectedCollectionId == col.id) null else col.id }, label = { Text(col.name) }, shape = RoundedCornerShape(50))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("${results.size} ${if (results.size == 1) "memory" else "memories"} found", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        if (results.isEmpty()) {
            MemoraEmptyState("No Matching Memories", "Try searching another keyword, tag, collection, or clear your filters.", icon = Icons.Outlined.SearchOff, actionLabel = if (query.isNotEmpty() || selectedTypeFilter != "ALL" || selectedCollectionId != null) "Clear Filters" else null, onAction = { query = ""; selectedTypeFilter = "ALL"; selectedCollectionId = null }, modifier = Modifier.weight(1f))
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                items(results, key = { "sr_${it.memory.id}" }) { item ->
                    TimelineMemoryRow(item, { onOpenMemory(item.memory.id) }, { onToggleFavourite(item.memory.id, item.memory.isFavourite) })
                }
            }
        }
    }
}
