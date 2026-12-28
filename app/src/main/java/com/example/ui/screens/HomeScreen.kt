package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CollectionWithCount
import com.example.data.local.MemoryWithDetails
import com.example.ui.components.BundledImage
import com.example.ui.components.CollectionCoverCard
import com.example.ui.components.MemoraEmptyState
import com.example.ui.components.MemoryVisualThumbnail
import com.example.ui.components.SectionHeader
import com.example.ui.components.TimelineMemoryRow
import com.example.ui.viewmodel.VaultStats
import com.example.util.DateUtils

@Composable
fun HomeScreen(
    userName: String,
    memories: List<MemoryWithDetails>,
    onThisDay: List<MemoryWithDetails>,
    collections: List<CollectionWithCount>,
    stats: VaultStats,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQuickAdd: () -> Unit,
    onOpenMemory: (Long) -> Unit,
    onOpenCollection: (Long) -> Unit,
    onOpenCollectionsTab: () -> Unit,
    onOpenMemoriesTab: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenCapsules: () -> Unit,
    onOpenInsights: () -> Unit,
    onToggleFavourite: (Long, Boolean) -> Unit,
    onLoadSampleMemories: () -> Unit,
    modifier: Modifier = Modifier
) {
    val greeting = if (userName.isNotBlank()) "${DateUtils.timeGreeting()}, $userName" else DateUtils.timeGreeting()

    LazyColumn(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(DateUtils.formatGreetingDate(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(2.dp))
                    Text(greeting, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("home_search_button")) {
                    Icon(Icons.Outlined.Search, contentDescription = "Search memories", tint = MaterialTheme.colorScheme.onBackground)
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("home_settings_button")) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onBackground)
                }
            }
        }

        item {
            Card(
                onClick = onOpenQuickAdd,
                shape = RoundedCornerShape(26.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).testTag("home_hero_card")
            ) {
                Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
                    BundledImage(R.drawable.img_hero_vault, "MEMORA digital memory vault", Modifier.fillMaxSize())
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.08f), Color.Black.copy(alpha = 0.42f), Color.Black.copy(alpha = 0.72f)))
                        )
                    )
                    Surface(color = Color.White.copy(alpha = 0.90f), shape = RoundedCornerShape(50), modifier = Modifier.align(Alignment.TopStart).padding(14.dp)) {
                        Text(
                            text = "${stats.totalMemories} memories · ${stats.collectionsCount} collections",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF292724),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                        Text("Some moments deserve to live forever.", style = MaterialTheme.typography.headlineSmall.copy(fontStyle = FontStyle.Italic), color = Color.White)
                        Spacer(Modifier.height(4.dp))
                        Text("Tap to preserve a photo, video, YouTube link, or note", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.88f))
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VaultShortcutTile(Icons.Outlined.CalendarMonth, "Calendar", "${stats.specialDatesCount} dates", onOpenCalendar, "shortcut_calendar", Modifier.weight(1f))
                VaultShortcutTile(Icons.Outlined.HourglassTop, "Capsules", "${stats.capsulesCount} sealed", onOpenCapsules, "shortcut_capsules", Modifier.weight(1f))
                VaultShortcutTile(Icons.Outlined.Insights, "Highlights", "${stats.yearHighlights.size} years", onOpenInsights, "shortcut_insights", Modifier.weight(1f))
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("On This Day", modifier = Modifier.padding(horizontal = 20.dp))
                if (onThisDay.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(44.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Future Throwbacks Live Here", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text("Memories saved on today's date from previous years will gently reappear here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                } else {
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(onThisDay, key = { "otd_${it.memory.id}" }) { item ->
                            OnThisDayCard(item = item, onClick = { onOpenMemory(item.memory.id) })
                        }
                    }
                }
            }
        }

        if (collections.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader("Memory Collections", actionLabel = "See All", onActionClick = onOpenCollectionsTab, modifier = Modifier.padding(horizontal = 20.dp))
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(collections.take(6), key = { "home_col_${it.collection.id}" }) { col ->
                            CollectionCoverCard(item = col, onClick = { onOpenCollection(col.collection.id) }, modifier = Modifier.width(196.dp))
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Recent Memories",
                actionLabel = if (memories.isNotEmpty()) "Timeline" else null,
                onActionClick = if (memories.isNotEmpty()) onOpenMemoriesTab else null,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        if (memories.isEmpty()) {
            item {
                MemoraEmptyState(
                    title = "Your Story Starts Here",
                    message = "Save your first photo, video, YouTube link, or personal reflection—stored privately offline on your device.",
                    actionLabel = "Add First Memory",
                    onAction = onOpenQuickAdd,
                    secondaryActionLabel = "Explore with Sample Memories",
                    onSecondaryAction = onLoadSampleMemories
                )
            }
        } else {
            items(memories.take(5), key = { "recent_${it.memory.id}" }) { item ->
                TimelineMemoryRow(
                    item = item,
                    onClick = { onOpenMemory(item.memory.id) },
                    onFavouriteToggle = { onToggleFavourite(item.memory.id, item.memory.isFavourite) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
    }
}

@Composable
private fun VaultShortcutTile(icon: ImageVector, label: String, countLabel: String, onClick: () -> Unit, testTag: String, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier.testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text(countLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun OnThisDayCard(item: MemoryWithDetails, onClick: () -> Unit) {
    Card(onClick = onClick, shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp), modifier = Modifier.width(236.dp).clickable(onClick = onClick)) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f)) {
            MemoryVisualThumbnail(item.memory.thumbnailUri ?: item.memory.mediaUri, item.memory.youtubeUrl, item.memory.typeEnum, item.memory.isCapsuleLocked, item.memory.title, Modifier.fillMaxSize())
            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)))))
            Surface(color = MaterialTheme.colorScheme.secondary, shape = RoundedCornerShape(50), modifier = Modifier.align(Alignment.TopStart).padding(10.dp)) {
                Text(DateUtils.yearsAgoLabel(item.memory.memoryDate), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondary, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
            }
            Column(modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                Text(item.memory.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(DateUtils.formatShortDate(item.memory.memoryDate), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
            }
        }
    }
}
