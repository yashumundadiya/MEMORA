package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.local.CollectionEntity
import com.example.data.local.MemoraDao
import com.example.data.local.MemoryEntity
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class BackupCollection(
    val id: Long,
    val name: String,
    val description: String = "",
    val coverImage: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class BackupMemory(
    val id: Long,
    val title: String,
    val description: String = "",
    val mediaType: String = "NOTE",
    val mediaUri: String? = null,
    val youtubeUrl: String? = null,
    val thumbnailUri: String? = null,
    val dateCreated: Long = System.currentTimeMillis(),
    val memoryDate: Long = System.currentTimeMillis(),
    val location: String? = null,
    val collectionId: Long? = null,
    val isFavourite: Boolean = false,
    val tagsText: String = "",
    val capsuleUnlockDate: Long? = null
)

data class MemoraBackupPayload(
    val app: String = "MEMORA",
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val collections: List<BackupCollection> = emptyList(),
    val memories: List<BackupMemory> = emptyList()
)

class BackupManager(
    private val context: Context,
    private val dao: MemoraDao
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val adapter = moshi.adapter(MemoraBackupPayload::class.java).indent("  ")

    suspend fun buildBackupJson(): String = withContext(Dispatchers.IO) {
        val collections = dao.getAllCollectionsOnce().map {
            BackupCollection(
                id = it.id,
                name = it.name,
                description = it.description,
                coverImage = it.coverImage,
                createdAt = it.createdAt
            )
        }
        val memories = dao.getAllMemoriesOnce().map {
            BackupMemory(
                id = it.id,
                title = it.title,
                description = it.description,
                mediaType = it.mediaType,
                mediaUri = it.mediaUri,
                youtubeUrl = it.youtubeUrl,
                thumbnailUri = it.thumbnailUri,
                dateCreated = it.dateCreated,
                memoryDate = it.memoryDate,
                location = it.location,
                collectionId = it.collectionId,
                isFavourite = it.isFavourite,
                tagsText = it.tagsText,
                capsuleUnlockDate = it.capsuleUnlockDate
            )
        }
        adapter.toJson(
            MemoraBackupPayload(
                exportedAt = System.currentTimeMillis(),
                collections = collections,
                memories = memories
            )
        )
    }

    suspend fun exportToUri(targetUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val json = buildBackupJson()
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Unable to open destination file.")
            dao.getMemoryCount()
        }
    }

    suspend fun createShareableBackupFile(): File = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "memora_backup_${System.currentTimeMillis()}.json")
        file.writeText(buildBackupJson(), Charsets.UTF_8)
        file
    }

    suspend fun restoreFromUri(sourceUri: Uri): Result<Pair<Int, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val json = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Unable to read backup file.")
            restoreFromJson(json)
        }
    }

    suspend fun restoreFromJson(json: String): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val payload = adapter.fromJson(json) ?: error("Invalid backup format.")
        require(payload.app == "MEMORA") { "Selected file is not a MEMORA backup." }

        val collectionIdMap = mutableMapOf<Long, Long>()
        var restoredCollections = 0
        val existingCollections = dao.getAllCollectionsOnce()

        for (bc in payload.collections) {
            val existingMatch = existingCollections.firstOrNull {
                it.name.equals(bc.name, ignoreCase = true)
            }
            val newId = existingMatch?.id ?: dao.insertCollection(
                CollectionEntity(
                    name = bc.name,
                    description = bc.description,
                    coverImage = bc.coverImage,
                    createdAt = bc.createdAt
                )
            ).also { restoredCollections++ }
            collectionIdMap[bc.id] = newId
        }

        var restoredMemories = 0
        for (bm in payload.memories) {
            val mappedColId = bm.collectionId?.let { collectionIdMap[it] }
            val tags = bm.tagsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            dao.upsertMemoryWithTags(
                memory = MemoryEntity(
                    id = 0,
                    title = bm.title,
                    description = bm.description,
                    mediaType = bm.mediaType,
                    mediaUri = bm.mediaUri,
                    youtubeUrl = bm.youtubeUrl,
                    thumbnailUri = bm.thumbnailUri,
                    dateCreated = bm.dateCreated,
                    memoryDate = bm.memoryDate,
                    location = bm.location,
                    collectionId = mappedColId,
                    isFavourite = bm.isFavourite,
                    tagsText = bm.tagsText,
                    capsuleUnlockDate = bm.capsuleUnlockDate
                ),
                tagNames = tags
            )
            restoredMemories++
        }
        restoredCollections to restoredMemories
    }
}
