package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.data.local.MemoryType
import com.example.data.local.MemoryWithDetails
import com.example.data.local.SortOrder
import com.example.ui.components.MemoraEmptyState
import com.example.ui.components.MemoryGridCard
import com.example.ui.components.TimelineMemoryRow
import com.example.util.DateUtils
import com.example.util.TimelineBucket

@Composable
fun MemoriesScreen(
    memories: List<MemoryWithDetails>,
    activeFilter: String,
    sortOrder: SortOrder,
    isGridView: Boolean,
    onFilterChange: (String) -> Unit,
    onSortChange: (SortOrder) -> Unit,
    onToggleView: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenQuickAdd: () -> Unit,
    onOpenMemory: (Long) -> Unit,
    onToggleFavourite: (Long, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var sortMenuOpen by remember { mutableStateOf(false) }
    val filters = listOf(
        "ALL" to "All",
        MemoryType.PHOTO.name to "Photos",
        MemoryType.VIDEO.name to "Videos",
        MemoryType.YOUTUBE.name to "YouTube",
        MemoryType.NOTE.name to "Notes",
        MemoryType.SPECIAL_DATE.name to "Dates",
        "FAV" to "Favourites",
        "CAPSULE" to "Capsules"
    )

    val filteredMemories = remember(memories, activeFilter, sortOrder) {
        val base = when (activeFilter) {
            "ALL" -> memories
            "FAV" -> memories.filter { it.memory.isFavourite }
            "CAPSULE" -> memories.filter { it.memory.capsuleUnlockDate != null }
            else -> memories.filter { it.memory.mediaType == activeFilter }
        }
        when (sortOrder) {
            SortOrder.NEWEST -> base.sortedByDescending { it.memory.memoryDate }
            SortOrder.OLDEST -> base.sortedBy { it.memory.memoryDate }
            SortOrder.TITLE -> base.sortedBy { it.memory.title.lowercase() }
        }
    }

    val groupedByTimeline = remember(filteredMemories, sortOrder) {
        if (sortOrder == SortOrder.TITLE) emptyMap()
        else {
            val orderedBuckets = listOf(TimelineBucket.TODAY, TimelineBucket.YESTERDAY, TimelineBucket.THIS_WEEK, TimelineBucket.THIS_MONTH, TimelineBucket.PREVIOUS_YEARS)
            val grouped = filteredMemories.groupBy { DateUtils.bucketFor(it.memory.memoryDate) }
            orderedBuckets.mapNotNull { bucket -> grouped[bucket]?.takeIf { it.isNotEmpty() }?.let { bucket to it } }.toMap()
        }
    }

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Memories", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                Text("${filteredMemories.size} saved in your timeline", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onOpenCalendar, modifier = Modifier.testTag("memories_calendar_button")) { Icon(Icons.Outlined.CalendarMonth, contentDescription = "Memory Calendar") }
            IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("memories_search_button")) { Icon(Icons.Outlined.Search, contentDescription = "Search") }
            Box {
                IconButton(onClick = { sortMenuOpen = true }, modifier = Modifier.testTag("memories_sort_button")) { Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = "Sort memories") }
                DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                    SortOrder.entries.forEach { order ->
                        DropdownMenuItem(text = { Text(order.label) }, onClick = { onSortChange(order); sortMenuOpen = false })
                    }
                }
            }
            IconButton(onClick = onToggleView, modifier = Modifier.testTag("memories_view_toggle")) {
                Icon(if (isGridView) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView, contentDescription = "Toggle layout")
            }
        }

        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filters, key = { it.first }) { (key, label) ->
                FilterChip(
                    selected = activeFilter == key,
                    onClick = { onFilterChange(key) },
                    label = { Text(label) },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary),
                    modifier = Modifier.testTag("memories_filter_${key.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        if (filteredMemories.isEmpty()) {
            MemoraEmptyState("No Memories Here Yet", "Try another filter or tap + to preserve a new moment.", actionLabel = "Add Memory", onAction = onOpenQuickAdd, modifier = Modifier.weight(1f))
        } else if (isGridView) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 104.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredMemories, key = { it.memory.id }) { item ->
                    MemoryGridCard(item, { onOpenMemory(item.memory.id) }, { onToggleFavourite(item.memory.id, item.memory.isFavourite) })
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (groupedByTimeline.isNotEmpty()) {
                    groupedByTimeline.forEach { (bucket, itemsInBucket) ->
                        item(key = "bucket_${bucket.name}") {
                            Text(bucket.label, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
                        }
                        items(itemsInBucket, key = { "tl_${it.memory.id}" }) { item ->
                            TimelineMemoryRow(item, { onOpenMemory(item.memory.id) }, { onToggleFavourite(item.memory.id, item.memory.isFavourite) })
                        }
                    }
                } else {
                    items(filteredMemories, key = { "sort_${it.memory.id}" }) { item ->
                        TimelineMemoryRow(item, { onOpenMemory(item.memory.id) }, { onToggleFavourite(item.memory.id, item.memory.isFavourite) })
                    }
                }
            }
        }
    }
}
