package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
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
import androidx.compose.ui.unit.dp
import com.example.data.local.MemoryWithDetails
import com.example.ui.components.MemoraEmptyState
import com.example.ui.components.MemoryGridCard
import com.example.ui.components.TimelineMemoryRow

@Composable
fun FavouritesScreen(
    favourites: List<MemoryWithDetails>,
    onOpenMemory: (Long) -> Unit,
    onToggleFavourite: (Long, Boolean) -> Unit,
    onExploreMemories: () -> Unit,
    modifier: Modifier = Modifier
) {
    var gridView by remember { mutableStateOf(true) }
    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Favourites", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                Text("${favourites.size} cherished keepsakes", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { gridView = !gridView }) {
                Icon(if (gridView) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView, contentDescription = "Toggle layout")
            }
        }
        if (favourites.isEmpty()) {
            MemoraEmptyState("No Favourites Yet", "Tap the heart on any photo, video, link, or story to keep it close here.", icon = Icons.Outlined.FavoriteBorder, actionLabel = "Browse Memories", onAction = onExploreMemories, modifier = Modifier.weight(1f))
        } else if (gridView) {
            LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 156.dp), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 104.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                items(favourites, key = { it.memory.id }) { item ->
                    MemoryGridCard(item, { onOpenMemory(item.memory.id) }, { onToggleFavourite(item.memory.id, item.memory.isFavourite) })
                }
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 104.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                items(favourites, key = { it.memory.id }) { item ->
                    TimelineMemoryRow(item, { onOpenMemory(item.memory.id) }, { onToggleFavourite(item.memory.id, item.memory.isFavourite) })
                }
            }
        }
    }
}
