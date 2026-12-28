package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import com.example.data.local.CollectionEntity
import com.example.data.local.CollectionWithCount
import com.example.data.local.MemoraDao
import com.example.data.local.MemoryEntity
import com.example.data.local.MemoryType
import com.example.data.local.MemoryWithDetails
import com.example.data.local.TagEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import java.util.UUID

class MemoraRepository(
    private val context: Context,
    private val dao: MemoraDao
) {
    val allMemories: Flow<List<MemoryWithDetails>> = dao.observeAllMemoriesWithDetails()
    val favouriteMemories: Flow<List<MemoryWithDetails>> = dao.observeFavouriteMemories()
    val collectionsWithCounts: Flow<List<CollectionWithCount>> = dao.observeCollectionsWithCounts()
    val allCollections: Flow<List<CollectionEntity>> = dao.observeAllCollections()
    val allTags: Flow<List<TagEntity>> = dao.observeAllTags()

    fun observeMemoryById(id: Long): Flow<MemoryWithDetails?> = dao.observeMemoryById(id)

    fun observeMemoriesByCollection(collectionId: Long): Flow<List<MemoryWithDetails>> =
        dao.observeMemoriesByCollection(collectionId)

    suspend fun getMemoryByIdOnce(id: Long): MemoryWithDetails? = dao.getMemoryByIdOnce(id)

    suspend fun saveMemory(memory: MemoryEntity, tags: List<String>): Long =
        dao.upsertMemoryWithTags(memory, tags)

    suspend fun toggleFavourite(id: Long, currentlyFavourite: Boolean) {
        dao.setFavourite(id, !currentlyFavourite)
    }

    suspend fun moveMemoryToCollection(id: Long, collectionId: Long?) {
        dao.moveMemoryToCollection(id, collectionId)
    }

    suspend fun unlockCapsule(id: Long) {
        dao.unlockCapsule(id)
    }

    suspend fun deleteMemory(id: Long) {
        val details = dao.getMemoryByIdOnce(id)
        dao.deleteMemoryById(id)
        details?.memory?.let { mem ->
            deletePrivateFileIfManaged(mem.mediaUri)
            deletePrivateFileIfManaged(mem.thumbnailUri)
        }
    }

    suspend fun saveCollection(collection: CollectionEntity): Long {
        return if (collection.id == 0L) {
            dao.insertCollection(collection)
        } else {
            dao.updateCollection(collection)
            collection.id
        }
    }

    suspend fun deleteCollection(collection: CollectionEntity) {
        dao.deleteCollection(collection)
    }

    suspend fun clearAllVaultData() {
        dao.clearVaultCompletely()
        withContext(Dispatchers.IO) {
            val mediaDir = File(context.filesDir, "memories")
            if (mediaDir.exists()) mediaDir.deleteRecursively()
        }
    }

    suspend fun copyMediaToVault(sourceUri: Uri, prefix: String = "mem"): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val mime = resolver.getType(sourceUri)
                val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
                    ?: if (prefix == "vid") "mp4" else "jpg"
                val mediaDir = File(context.filesDir, "memories").apply { mkdirs() }
                val destFile = File(mediaDir, "${prefix}_${UUID.randomUUID()}.$ext")
                resolver.openInputStream(sourceUri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null
                destFile.absolutePath
            }.getOrNull()
        }

    suspend fun calculateStorageBytes(): Long = withContext(Dispatchers.IO) {
        val mediaDir = File(context.filesDir, "memories")
        val mediaBytes = if (mediaDir.exists()) {
            mediaDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } else 0L
        val dbFile = context.getDatabasePath("memora_vault.db")
        val dbBytes = if (dbFile.exists()) dbFile.length() else 0L
        mediaBytes + dbBytes
    }

    suspend fun clearExportCache(): Long = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "exports")
        val cleared = if (exportDir.exists()) {
            val size = exportDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            exportDir.deleteRecursively()
            size
        } else 0L
        cleared
    }

    private fun deletePrivateFileIfManaged(path: String?) {
        if (path.isNullOrBlank()) return
        if (path.startsWith(context.filesDir.absolutePath)) {
            runCatching { File(path).delete() }
        }
    }

    suspend fun ensureDefaultCollections() {
        if (dao.getCollectionCount() > 0) return
        val now = System.currentTimeMillis()
        val defaults = listOf(
            CollectionEntity(
                name = "Family Moments",
                description = "Warm gatherings, quiet Sunday dinners, and the people who feel like home.",
                coverImage = "res://img_collection_family",
                createdAt = now - 5_000
            ),
            CollectionEntity(
                name = "Travel Diaries",
                description = "Coastal drives, boarding passes, sunsets, and places that stayed with you.",
                coverImage = "res://img_collection_travel",
                createdAt = now - 4_000
            ),
            CollectionEntity(
                name = "College Memories",
                description = "Late-night talks, campus walks, and unforgettable chapters.",
                coverImage = "res://img_onboarding_moments",
                createdAt = now - 3_000
            ),
            CollectionEntity(
                name = "2026 Memories",
                description = "The highlights, small joys, and milestones of this year.",
                coverImage = "res://img_hero_vault",
                createdAt = now - 2_000
            ),
            CollectionEntity(
                name = "My Childhood",
                description = "Early photographs, keepsakes, and stories from growing up.",
                coverImage = "res://img_collection_family",
                createdAt = now - 1_500
            ),
            CollectionEntity(
                name = "Special People",
                description = "Letters, birthdays, and moments shared with those who matter most.",
                coverImage = "res://img_onboarding_moments",
                createdAt = now - 1_000
            )
        )
        defaults.forEach { dao.insertCollection(it) }
    }

    suspend fun loadSampleMemories() {
        ensureDefaultCollections()
        val cols = dao.getAllCollectionsOnce()
        val familyId = cols.firstOrNull { it.name.contains("Family", true) }?.id
        val travelId = cols.firstOrNull { it.name.contains("Travel", true) }?.id
        val collegeId = cols.firstOrNull { it.name.contains("College", true) }?.id
        val year2026Id = cols.firstOrNull { it.name.contains("2026", true) }?.id
        val specialId = cols.firstOrNull { it.name.contains("Special", true) }?.id

        val now = System.currentTimeMillis()
        fun daysAgo(days: Int): Long = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, -days)
        }.timeInMillis
        fun yearsAgo(years: Int): Long = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.YEAR, -years)
        }.timeInMillis
        fun daysAhead(days: Int): Long = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, days)
        }.timeInMillis

        dao.upsertMemoryWithTags(
            MemoryEntity(
                title = "Golden Hour Along the Coast",
                description = "We pulled over by the quiet cliffside road just before sunset. The wind smelled like salt and wild sage, and nobody checked their phone for an hour.",
                mediaType = MemoryType.PHOTO.name,
                mediaUri = "res://img_collection_travel",
                memoryDate = daysAgo(0),
                location = "Pacific Coast Highway",
                collectionId = travelId,
                isFavourite = true
            ),
            listOf("travel", "sunset", "roadtrip")
        )

        dao.upsertMemoryWithTags(
            MemoryEntity(
                title = "Sunday Tea & Wildflowers",
                description = "Slow morning at the wooden table with warm chamomile tea, homemade toast, and stories that stretched into the afternoon.",
                mediaType = MemoryType.PHOTO.name,
                mediaUri = "res://img_collection_family",
                memoryDate = daysAgo(1),
                location = "Home Kitchen",
                collectionId = familyId,
                isFavourite = true
            ),
            listOf("family", "home", "cozy")
        )

        dao.upsertMemoryWithTags(
            MemoryEntity(
                title = "Quiet Notes from My Journal",
                description = "Some seasons move fast, so I want to remember how peaceful this week felt—opening the window early, brewing coffee, and celebrating small wins.",
                mediaType = MemoryType.NOTE.name,
                mediaUri = "res://img_hero_vault",
                memoryDate = daysAgo(4),
                location = "Desk by the Window",
                collectionId = year2026Id,
                isFavourite = false
            ),
            listOf("journal", "gratitude", "2026")
        )

        dao.upsertMemoryWithTags(
            MemoryEntity(
                title = "Film Camera & Old Albums",
                description = "Found a roll of undeveloped film tucked inside my college backpack. Looking through those candid prints brought back every laugh immediately.",
                mediaType = MemoryType.PHOTO.name,
                mediaUri = "res://img_onboarding_moments",
                memoryDate = yearsAgo(1),
                location = "Campus Library Lawn",
                collectionId = collegeId,
                isFavourite = true
            ),
            listOf("college", "film", "nostalgia")
        )

        dao.upsertMemoryWithTags(
            MemoryEntity(
                title = "Anniversary Dinner Celebration",
                description = "Marked another year of shared adventures with candlelight, warm bread, and a handwritten toast we tucked inside the envelope.",
                mediaType = MemoryType.SPECIAL_DATE.name,
                mediaUri = "res://img_hero_vault",
                memoryDate = yearsAgo(2),
                location = "Old Town Courtyard",
                collectionId = specialId,
                isFavourite = true
            ),
            listOf("anniversary", "celebration", "milestone")
        )

        dao.upsertMemoryWithTags(
            MemoryEntity(
                title = "Letter to My Future Self",
                description = "When this capsule opens next year, remember the promises you made to slow down, travel somewhere new, and call the people you love more often.",
                mediaType = MemoryType.NOTE.name,
                mediaUri = "res://img_onboarding_moments",
                memoryDate = now,
                location = "MEMORA Vault",
                collectionId = year2026Id,
                isFavourite = false,
                capsuleUnlockDate = daysAhead(180)
            ),
            listOf("capsule", "future", "reflection")
        )
    }
}
