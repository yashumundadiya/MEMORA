package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CollectionEntity::class,
        MemoryEntity::class,
        TagEntity::class,
        MemoryTagCrossRef::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MemoraDatabase : RoomDatabase() {
    abstract fun memoraDao(): MemoraDao

    companion object {
        @Volatile
        private var INSTANCE: MemoraDatabase? = null

        fun getInstance(context: Context): MemoraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MemoraDatabase::class.java,
                    "memora_vault.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
