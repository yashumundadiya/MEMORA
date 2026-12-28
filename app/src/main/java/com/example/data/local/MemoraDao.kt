package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoraDao {

    @Query(
        """
        SELECT c.*, COUNT(m.id) AS memoryCount
        FROM collections c
        LEFT JOIN memories m ON m.collectionId = c.id
        GROUP BY c.id
        ORDER BY c.createdAt DESC
        """
    )
    fun observeCollectionsWithCounts(): Flow<List<CollectionWithCount>>

    @Query("SELECT * FROM collections ORDER BY name ASC")
    fun observeAllCollections(): Flow<List<CollectionEntity>>

    @Query("SELECT * FROM collections ORDER BY id ASC")
    suspend fun getAllCollectionsOnce(): List<CollectionEntity>

    @Query("SELECT * FROM collections WHERE id = :id LIMIT 1")
    suspend fun getCollectionById(id: Long): CollectionEntity?

    @Query("SELECT COUNT(*) FROM collections")
    suspend fun getCollectionCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollection(collection: CollectionEntity): Long

    @Update
    suspend fun updateCollection(collection: CollectionEntity)

    @Delete
    suspend fun deleteCollection(collection: CollectionEntity)

    @Transaction
    @Query("SELECT * FROM memories ORDER BY memoryDate DESC, dateCreated DESC")
    fun observeAllMemoriesWithDetails(): Flow<List<MemoryWithDetails>>

    @Transaction
    @Query("SELECT * FROM memories WHERE isFavourite = 1 ORDER BY memoryDate DESC")
    fun observeFavouriteMemories(): Flow<List<MemoryWithDetails>>

    @Transaction
    @Query("SELECT * FROM memories WHERE collectionId = :collectionId ORDER BY memoryDate DESC")
    fun observeMemoriesByCollection(collectionId: Long): Flow<List<MemoryWithDetails>>

    @Transaction
    @Query("SELECT * FROM memories WHERE id = :memoryId LIMIT 1")
    fun observeMemoryById(memoryId: Long): Flow<MemoryWithDetails?>

    @Transaction
    @Query("SELECT * FROM memories WHERE id = :memoryId LIMIT 1")
    suspend fun getMemoryByIdOnce(memoryId: Long): MemoryWithDetails?

    @Query("SELECT * FROM memories ORDER BY id ASC")
    suspend fun getAllMemoriesOnce(): List<MemoryEntity>

    @Query("SELECT COUNT(*) FROM memories")
    suspend fun getMemoryCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: MemoryEntity): Long

    @Update
    suspend fun updateMemory(memory: MemoryEntity)

    @Query("UPDATE memories SET isFavourite = :favourite WHERE id = :id")
    suspend fun setFavourite(id: Long, favourite: Boolean)

    @Query("UPDATE memories SET collectionId = :collectionId WHERE id = :id")
    suspend fun moveMemoryToCollection(id: Long, collectionId: Long?)

    @Query("UPDATE memories SET capsuleUnlockDate = NULL WHERE id = :id")
    suspend fun unlockCapsule(id: Long)

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteMemoryById(id: Long)

    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun observeAllTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun findTagByName(name: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMemoryTagCrossRef(crossRef: MemoryTagCrossRef)

    @Query("DELETE FROM memory_tag_cross_ref WHERE memoryId = :memoryId")
    suspend fun clearTagsForMemory(memoryId: Long)

    @Transaction
    suspend fun upsertMemoryWithTags(memory: MemoryEntity, tagNames: List<String>): Long {
        val cleanTags = tagNames
            .map { it.trim().removePrefix("#") }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }

        val normalizedMemory = memory.copy(tagsText = cleanTags.joinToString(", "))
        val memoryId = if (normalizedMemory.id == 0L) {
            insertMemory(normalizedMemory)
        } else {
            updateMemory(normalizedMemory)
            normalizedMemory.id
        }

        clearTagsForMemory(memoryId)
        for (rawName in cleanTags) {
            val existing = findTagByName(rawName)
            val tagId = existing?.id ?: run {
                val inserted = insertTag(TagEntity(name = rawName))
                if (inserted > 0L) inserted else findTagByName(rawName)?.id ?: continue
            }
            insertMemoryTagCrossRef(MemoryTagCrossRef(memoryId = memoryId, tagId = tagId))
        }
        return memoryId
    }

    @Query("DELETE FROM memory_tag_cross_ref")
    suspend fun clearAllCrossRefs()

    @Query("DELETE FROM memories")
    suspend fun clearAllMemories()

    @Query("DELETE FROM tags")
    suspend fun clearAllTags()

    @Query("DELETE FROM collections")
    suspend fun clearAllCollections()

    @Transaction
    suspend fun clearVaultCompletely() {
        clearAllCrossRefs()
        clearAllMemories()
        clearAllTags()
        clearAllCollections()
    }
}
