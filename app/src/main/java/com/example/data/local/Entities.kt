package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val coverImage: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "memories",
    foreignKeys = [
        ForeignKey(
            entity = CollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collectionId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["collectionId"]),
        Index(value = ["memoryDate"]),
        Index(value = ["isFavourite"])
    ]
)
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val mediaType: String = MemoryType.NOTE.name,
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
) {
    val typeEnum: MemoryType
        get() = MemoryType.entries.firstOrNull { it.name == mediaType } ?: MemoryType.NOTE

    val isCapsuleLocked: Boolean
        get() = capsuleUnlockDate != null && capsuleUnlockDate > System.currentTimeMillis()
}

@Entity(
    tableName = "tags",
    indices = [Index(value = ["name"], unique = true)]
)
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

@Entity(
    tableName = "memory_tag_cross_ref",
    primaryKeys = ["memoryId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = MemoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["memoryId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tagId")]
)
data class MemoryTagCrossRef(
    val memoryId: Long,
    val tagId: Long
)

data class MemoryWithDetails(
    @Embedded val memory: MemoryEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = MemoryTagCrossRef::class,
            parentColumn = "memoryId",
            entityColumn = "tagId"
        )
    )
    val tags: List<TagEntity> = emptyList(),
    @Relation(
        parentColumn = "collectionId",
        entityColumn = "id"
    )
    val collection: CollectionEntity? = null
)

data class CollectionWithCount(
    @Embedded val collection: CollectionEntity,
    @ColumnInfo(name = "memoryCount") val memoryCount: Int = 0
)
