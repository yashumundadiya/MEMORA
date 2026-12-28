package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MemoryWithDetails
import com.example.ui.components.MemoraEmptyState
import com.example.ui.components.MemoryVisualThumbnail
import com.example.ui.components.TimelineMemoryRow
import com.example.ui.viewmodel.VaultStats
import com.example.util.DateUtils
import java.util.Calendar

@Composable
fun MemoryCalendarScreen(
    memories: List<MemoryWithDetails>,
    onBack: () -> Unit,
    onOpenMemory: (Long) -> Unit,
    onToggleFavourite: (Long, Boolean) -> Unit
) {
    BackHandler { onBack() }
    val now = remember { Calendar.getInstance() }
    var currentYear by remember { mutableIntStateOf(now.get(Calendar.YEAR)) }
    var currentMonth by remember { mutableIntStateOf(now.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableIntStateOf(now.get(Calendar.DAY_OF_MONTH)) }

    val memoriesByDay = remember(memories) { memories.groupBy { DateUtils.dateKey(it.memory.memoryDate) } }
    val firstDayOfWeek = remember(currentYear, currentMonth) { Calendar.getInstance().apply { set(currentYear, currentMonth, 1) }.get(Calendar.DAY_OF_WEEK) - 1 }
    val daysInMonth = remember(currentYear, currentMonth) { Calendar.getInstance().apply { set(currentYear, currentMonth, 1) }.getActualMaximum(Calendar.DAY_OF_MONTH) }
    val selectedDayMemories = memoriesByDay[DateUtils.dateKey(currentYear, currentMonth, selectedDay)].orEmpty()

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
            Text("Memory Calendar", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        }
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    IconButton(onClick = { if (currentMonth == 0) { currentMonth = 11; currentYear-- } else currentMonth--; selectedDay = 1 }) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Previous month") }
                    Text(DateUtils.formatMonthYear(currentYear, currentMonth), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    IconButton(onClick = { if (currentMonth == 11) { currentMonth = 0; currentYear++ } else currentMonth++; selectedDay = 1 }) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Next month") }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                        Text(d, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(8.dp))
                val totalCells = ((firstDayOfWeek + daysInMonth + 6) / 7) * 7
                for (row in 0 until totalCells / 7) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (col in 0 until 7) {
                            val dayNum = row * 7 + col - firstDayOfWeek + 1
                            if (dayNum in 1..daysInMonth) {
                                val hasMemories = memoriesByDay.containsKey(DateUtils.dateKey(currentYear, currentMonth, dayNum))
                                val isSelected = dayNum == selectedDay
                                Box(
                                    modifier = Modifier.weight(1f).aspectRatio(1f).padding(2.dp).clip(CircleShape)
                                        .background(when { isSelected -> MaterialTheme.colorScheme.primary; hasMemories -> MaterialTheme.colorScheme.secondaryContainer; else -> MaterialTheme.colorScheme.surfaceContainerLowest })
                                        .clickable { selectedDay = dayNum },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("$dayNum", style = MaterialTheme.typography.bodySmall, color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, fontWeight = if (hasMemories || isSelected) FontWeight.SemiBold else FontWeight.Normal)
                                        if (hasMemories && !isSelected) Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary))
                                    }
                                }
                            } else Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("${DateUtils.formatMonthYear(currentYear, currentMonth).substringBefore(' ')} $selectedDay, $currentYear", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(8.dp))
        if (selectedDayMemories.isEmpty()) {
            Text("No memories recorded on this date.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                items(selectedDayMemories, key = { "cal_${it.memory.id}" }) { item ->
                    TimelineMemoryRow(item, { onOpenMemory(item.memory.id) }, { onToggleFavourite(item.memory.id, item.memory.isFavourite) })
                }
            }
        }
    }
}

@Composable
fun TimeCapsulesScreen(
    capsules: List<MemoryWithDetails>,
    onBack: () -> Unit,
    onOpenMemory: (Long) -> Unit,
    onCreateCapsule: () -> Unit
) {
    BackHandler { onBack() }
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
            Text("Digital Time Capsules", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        }
        if (capsules.isEmpty()) {
            MemoraEmptyState("No Time Capsules Yet", "Write a letter or save a moment sealed until a meaningful date in the future.", icon = Icons.Outlined.HourglassTop, actionLabel = "Create a Capsule", onAction = onCreateCapsule, modifier = Modifier.weight(1f))
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                items(capsules, key = { "cap_${it.memory.id}" }) { item ->
                    TimelineMemoryRow(item, { onOpenMemory(item.memory.id) }, {})
                }
            }
        }
    }
}

@Composable
fun VaultInsightsScreen(
    stats: VaultStats,
    onBack: () -> Unit,
    onOpenMemory: (Long) -> Unit
) {
    BackHandler { onBack() }
    LazyColumn(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
                Text("Vault Statistics & Highlights", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatHeroTile("Memories", stats.totalMemories, Modifier.weight(1f))
                StatHeroTile("Collections", stats.collectionsCount, Modifier.weight(1f))
                StatHeroTile("Favourites", stats.favouritesCount, Modifier.weight(1f))
            }
        }
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Collection Breakdown", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    val total = stats.totalMemories.coerceAtLeast(1)
                    StatBarRow("Photos", stats.photosCount, total)
                    StatBarRow("Local Videos", stats.videosCount, total)
                    StatBarRow("YouTube Links", stats.youtubeCount, total)
                    StatBarRow("Notes & Stories", stats.notesCount, total)
                    StatBarRow("Special Dates", stats.specialDatesCount, total)
                    StatBarRow("Time Capsules", stats.capsulesCount, total)
                }
            }
        }
        item { Text("Memory of the Year", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) }
        if (stats.yearHighlights.isEmpty()) {
            item { MemoraEmptyState("No Highlights Yet", "As you preserve memories over the years, your yearly highlights will appear automatically.", icon = Icons.Outlined.Insights) }
        } else {
            stats.yearHighlights.forEach { (year, items) ->
                item(key = "year_$year") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("$year", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(horizontal = 20.dp))
                        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(items, key = { "yr_${it.memory.id}" }) { item ->
                                Card(onClick = { onOpenMemory(item.memory.id) }, shape = RoundedCornerShape(18.dp), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp), modifier = Modifier.width(180.dp)) {
                                    Column {
                                        MemoryVisualThumbnail(item.memory.thumbnailUri ?: item.memory.mediaUri, item.memory.youtubeUrl, item.memory.typeEnum, false, item.memory.title, Modifier.fillMaxWidth().aspectRatio(4f / 3f))
                                        Text(item.memory.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(10.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatHeroTile(label: String, value: Int, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$value", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StatBarRow(label: String, count: Int, total: Int) {
    val fraction = (count.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text("$count", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)), color = MaterialTheme.colorScheme.secondary, trackColor = MaterialTheme.colorScheme.surfaceContainer, strokeCap = StrokeCap.Round)
    }
}
