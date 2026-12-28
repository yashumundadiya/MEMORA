package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.MemoraApplication
import com.example.data.local.CollectionEntity
import com.example.data.local.CollectionWithCount
import com.example.data.local.MemoryEntity
import com.example.data.local.MemoryType
import com.example.data.local.MemoryWithDetails
import com.example.data.local.SortOrder
import com.example.data.local.TagEntity
import com.example.data.local.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserSettings
import com.example.data.repository.MemoraRepository
import com.example.util.BackupManager
import com.example.util.DateUtils
import com.example.util.SecurityUtils
import com.example.util.ThrowbackNotificationHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class PendingSharePayload(
    val type: MemoryType,
    val mediaUri: String? = null,
    val youtubeUrl: String? = null,
    val title: String = "",
    val description: String = ""
)

data class VaultStats(
    val totalMemories: Int = 0,
    val photosCount: Int = 0,
    val videosCount: Int = 0,
    val youtubeCount: Int = 0,
    val notesCount: Int = 0,
    val specialDatesCount: Int = 0,
    val favouritesCount: Int = 0,
    val capsulesCount: Int = 0,
    val collectionsCount: Int = 0,
    val yearHighlights: Map<Int, List<MemoryWithDetails>> = emptyMap()
)

class MemoraViewModel(
    app: Application,
    private val repository: MemoraRepository,
    private val preferences: UserPreferences,
    private val backupManager: BackupManager
) : AndroidViewModel(app) {

    val userSettings: StateFlow<UserSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val allMemories: StateFlow<List<MemoryWithDetails>> = repository.allMemories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favouriteMemories: StateFlow<List<MemoryWithDetails>> = repository.favouriteMemories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val collectionsWithCounts: StateFlow<List<CollectionWithCount>> = repository.collectionsWithCounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCollections: StateFlow<List<CollectionEntity>> = repository.allCollections
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTags: StateFlow<List<TagEntity>> = repository.allTags
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val onThisDayMemories: StateFlow<List<MemoryWithDetails>> = combine(allMemories) { (list) ->
        list.filter { DateUtils.isOnThisDay(it.memory.memoryDate) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val capsuleMemories: StateFlow<List<MemoryWithDetails>> = combine(allMemories) { (list) ->
        list.filter { it.memory.capsuleUnlockDate != null }
            .sortedBy { it.memory.capsuleUnlockDate }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vaultStats: StateFlow<VaultStats> = combine(allMemories, allCollections) { memories, collections ->
        val groupedByYear = memories
            .filter { !it.memory.isCapsuleLocked }
            .groupBy { DateUtils.getYear(it.memory.memoryDate) }
            .toSortedMap(compareByDescending { it })
            .mapValues { (_, items) ->
                items.sortedWith(
                    compareByDescending<MemoryWithDetails> { it.memory.isFavourite }
                        .thenByDescending { it.memory.memoryDate }
                ).take(4)
            }

        VaultStats(
            totalMemories = memories.size,
            photosCount = memories.count { it.memory.typeEnum == MemoryType.PHOTO },
            videosCount = memories.count { it.memory.typeEnum == MemoryType.VIDEO },
            youtubeCount = memories.count { it.memory.typeEnum == MemoryType.YOUTUBE },
            notesCount = memories.count { it.memory.typeEnum == MemoryType.NOTE },
            specialDatesCount = memories.count { it.memory.typeEnum == MemoryType.SPECIAL_DATE },
            favouritesCount = memories.count { it.memory.isFavourite },
            capsulesCount = memories.count { it.memory.capsuleUnlockDate != null },
            collectionsCount = collections.size,
            yearHighlights = groupedByYear
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VaultStats())

    private val _isAppUnlocked = MutableStateFlow(false)
    val isAppUnlocked: StateFlow<Boolean> = _isAppUnlocked.asStateFlow()

    private val _lockChecked = MutableStateFlow(false)
    val lockChecked: StateFlow<Boolean> = _lockChecked.asStateFlow()

    private val _storageBytes = MutableStateFlow(0L)
    val storageBytes: StateFlow<Long> = _storageBytes.asStateFlow()

    private val _pendingShare = MutableStateFlow<PendingSharePayload?>(null)
    val pendingShare: StateFlow<PendingSharePayload?> = _pendingShare.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _memoriesFilter = MutableStateFlow("ALL")
    val memoriesFilter: StateFlow<String> = _memoriesFilter.asStateFlow()

    private val _memoriesSort = MutableStateFlow(SortOrder.NEWEST)
    val memoriesSort: StateFlow<SortOrder> = _memoriesSort.asStateFlow()

    private val _isGridView = MutableStateFlow(false)
    val isGridView: StateFlow<Boolean> = _isGridView.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = preferences.settingsFlow.first()
            if (!settings.defaultSeeded) {
                repository.ensureDefaultCollections()
                preferences.setDefaultSeeded()
            }
            _isAppUnlocked.value = !settings.appLockEnabled
            _lockChecked.value = true
            refreshStorageSize()

            if (settings.throwbackNotificationsEnabled) {
                val memories = repository.allMemories.first()
                val onThisDay = memories.filter { DateUtils.isOnThisDay(it.memory.memoryDate) }
                if (onThisDay.isNotEmpty()) {
                    val sample = onThisDay.first().memory
                    ThrowbackNotificationHelper.sendThrowbackNotification(
                        getApplication(),
                        "On This Day in MEMORA",
                        "\"${sample.title}\" — ${DateUtils.yearsAgoLabel(sample.memoryDate)}"
                    )
                }
            }
        }
    }

    fun observeMemory(id: Long) = repository.observeMemoryById(id)
    fun observeCollectionMemories(collectionId: Long) = repository.observeMemoriesByCollection(collectionId)

    fun setMemoriesFilter(filter: String) { _memoriesFilter.value = filter }
    fun setMemoriesSort(sort: SortOrder) { _memoriesSort.value = sort }
    fun toggleGridView() { _isGridView.value = !_isGridView.value }

    fun emitMessage(msg: String) { _toastMessage.tryEmit(msg) }

    fun completeOnboarding(userName: String) {
        viewModelScope.launch {
            if (userName.isNotBlank()) preferences.setUserName(userName)
            preferences.setOnboardingCompleted(true)
            repository.ensureDefaultCollections()
        }
    }

    fun setUserName(name: String) {
        viewModelScope.launch {
            preferences.setUserName(name)
            emitMessage("Name updated")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setPinAndEnableLock(pin: String) {
        viewModelScope.launch {
            preferences.setPinAndEnableLock(pin)
            _isAppUnlocked.value = true
            emitMessage("App Lock enabled")
        }
    }

    fun disableAppLock() {
        viewModelScope.launch {
            preferences.disableAppLock()
            _isAppUnlocked.value = true
            emitMessage("App Lock disabled")
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setBiometricEnabled(enabled) }
    }

    fun verifyPinAndUnlock(pin: String): Boolean {
        val settings = userSettings.value
        val ok = SecurityUtils.verifyPin(pin, settings.pinHash, settings.pinSalt)
        if (ok) _isAppUnlocked.value = true
        return ok
    }

    fun unlockWithBiometric() { _isAppUnlocked.value = true }

    fun lockVaultNow() {
        if (userSettings.value.appLockEnabled) _isAppUnlocked.value = false
    }

    fun setThrowbackNotifications(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setThrowbackNotificationsEnabled(enabled)
            if (enabled) emitMessage("Throwback notifications enabled")
        }
    }

    fun sendTestThrowbackNotification() {
        val onThisDay = onThisDayMemories.value.firstOrNull()
        val fallback = allMemories.value.firstOrNull()
        val msg = when {
            onThisDay != null -> "Revisit \"${onThisDay.memory.title}\" (${DateUtils.yearsAgoLabel(onThisDay.memory.memoryDate)})."
            fallback != null -> "Take a quiet moment with \"${fallback.memory.title}\" in your vault."
            else -> "Your MEMORA vault is ready whenever a special moment arrives."
        }
        ThrowbackNotificationHelper.sendThrowbackNotification(getApplication(), "MEMORA Throwback", msg)
        emitMessage("Notification sent")
    }

    fun saveMemory(
        id: Long,
        title: String,
        description: String,
        type: MemoryType,
        mediaUri: String?,
        youtubeUrl: String?,
        thumbnailUri: String?,
        memoryDate: Long,
        location: String?,
        collectionId: Long?,
        isFavourite: Boolean,
        tags: List<String>,
        capsuleUnlockDate: Long?,
        dateCreated: Long = System.currentTimeMillis(),
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val persistedMedia = if (mediaUri != null && mediaUri.startsWith("content://")) {
                val prefix = if (type == MemoryType.VIDEO) "vid" else "img"
                repository.copyMediaToVault(Uri.parse(mediaUri), prefix) ?: mediaUri
            } else mediaUri

            val persistedThumb = if (thumbnailUri != null && thumbnailUri.startsWith("content://")) {
                repository.copyMediaToVault(Uri.parse(thumbnailUri), "thm") ?: thumbnailUri
            } else thumbnailUri

            val entity = MemoryEntity(
                id = id,
                title = title.trim(),
                description = description.trim(),
                mediaType = type.name,
                mediaUri = persistedMedia,
                youtubeUrl = youtubeUrl?.trim()?.ifBlank { null },
                thumbnailUri = persistedThumb,
                dateCreated = dateCreated,
                memoryDate = memoryDate,
                location = location?.trim()?.ifBlank { null },
                collectionId = collectionId,
                isFavourite = isFavourite,
                capsuleUnlockDate = capsuleUnlockDate
            )
            val savedId = repository.saveMemory(entity, tags)
            refreshStorageSize()
            emitMessage(if (id == 0L) "Memory preserved" else "Memory updated")
            onSaved(savedId)
        }
    }

    fun saveQuickMediaMemories(uris: List<Uri>, type: MemoryType) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val defaultTitle = if (type == MemoryType.VIDEO) "Saved Video" else "Saved Photo"
            val prefix = if (type == MemoryType.VIDEO) "vid" else "img"
            var count = 0
            for (uri in uris) {
                val copied = repository.copyMediaToVault(uri, prefix) ?: uri.toString()
                repository.saveMemory(
                    MemoryEntity(
                        title = if (uris.size > 1) "$defaultTitle ${count + 1}" else defaultTitle,
                        description = "",
                        mediaType = type.name,
                        mediaUri = copied,
                        memoryDate = System.currentTimeMillis()
                    ),
                    emptyList()
                )
                count++
            }
            refreshStorageSize()
            emitMessage(if (count == 1) "$defaultTitle preserved in vault" else "$count memories preserved")
        }
    }

    fun toggleFavourite(id: Long, currentlyFavourite: Boolean) {
        viewModelScope.launch { repository.toggleFavourite(id, currentlyFavourite) }
    }

    fun moveMemoryToCollection(id: Long, collectionId: Long?) {
        viewModelScope.launch {
            repository.moveMemoryToCollection(id, collectionId)
            emitMessage("Moved to collection")
        }
    }

    fun unlockCapsule(id: Long) {
        viewModelScope.launch {
            repository.unlockCapsule(id)
            emitMessage("Time Capsule unlocked")
        }
    }

    fun deleteMemory(id: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteMemory(id)
            refreshStorageSize()
            emitMessage("Memory removed")
            onDeleted()
        }
    }

    fun saveCollection(id: Long = 0, name: String, description: String, coverImage: String?) {
        viewModelScope.launch {
            val persistedCover = if (coverImage != null && coverImage.startsWith("content://")) {
                repository.copyMediaToVault(Uri.parse(coverImage), "cov") ?: coverImage
            } else coverImage
            repository.saveCollection(
                CollectionEntity(
                    id = id,
                    name = name.trim(),
                    description = description.trim(),
                    coverImage = persistedCover
                )
            )
            refreshStorageSize()
            emitMessage(if (id == 0L) "Collection created" else "Collection updated")
        }
    }

    fun deleteCollection(collection: CollectionEntity) {
        viewModelScope.launch {
            repository.deleteCollection(collection)
            emitMessage("Collection deleted")
        }
    }

    fun loadSampleMemories() {
        viewModelScope.launch {
            repository.loadSampleMemories()
            refreshStorageSize()
            emitMessage("Sample memories added to explore")
        }
    }

    fun clearAllVaultData() {
        viewModelScope.launch {
            repository.clearAllVaultData()
            repository.ensureDefaultCollections()
            refreshStorageSize()
            emitMessage("Vault cleared")
        }
    }

    fun refreshStorageSize() {
        viewModelScope.launch { _storageBytes.value = repository.calculateStorageBytes() }
    }

    fun clearExportCache() {
        viewModelScope.launch {
            val cleared = repository.clearExportCache()
            refreshStorageSize()
            emitMessage(if (cleared > 0) "Cache cleared" else "Cache is already clean")
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            backupManager.exportToUri(uri)
                .onSuccess { count -> emitMessage("Backup saved ($count memories)") }
                .onFailure { emitMessage("Backup failed: ${it.localizedMessage ?: "Unknown error"}") }
        }
    }

    fun restoreBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            backupManager.restoreFromUri(uri)
                .onSuccess { (cols, mems) ->
                    refreshStorageSize()
                    emitMessage("Restored $mems memories & $cols collections")
                }
                .onFailure { emitMessage("Restore failed: ${it.localizedMessage ?: "Invalid file"}") }
        }
    }

    suspend fun createShareableBackupFile(): File = backupManager.createShareableBackupFile()

    fun setPendingSharePayload(payload: PendingSharePayload?) { _pendingShare.value = payload }

    fun consumePendingSharePayload(): PendingSharePayload? {
        val current = _pendingShare.value
        _pendingShare.value = null
        return current
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(
                modelClass: Class<T>,
                extras: androidx.lifecycle.viewmodel.CreationExtras
            ): T {
                val app = extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MemoraApplication
                val c = app.container
                return MemoraViewModel(app, c.repository, c.preferences, c.backupManager) as T
            }
        }
    }
}
