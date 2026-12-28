package com.example.data

import android.content.Context
import com.example.data.local.MemoraDatabase
import com.example.data.preferences.UserPreferences
import com.example.data.repository.MemoraRepository
import com.example.util.BackupManager

class AppContainer(context: Context) {
    val database: MemoraDatabase = MemoraDatabase.getInstance(context)
    val repository: MemoraRepository = MemoraRepository(context, database.memoraDao())
    val preferences: UserPreferences = UserPreferences(context)
    val backupManager: BackupManager = BackupManager(context, database.memoraDao())
}
