package com.example.ui.navigation

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.MemoryType
import com.example.ui.components.QuickAddBottomSheet
import com.example.ui.components.QuickAddOption
import com.example.ui.screens.AddEditMemoryScreen
import com.example.ui.screens.CollectionDetailScreen
import com.example.ui.screens.CollectionEditorDialog
import com.example.ui.screens.CollectionsScreen
import com.example.ui.screens.FavouritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.MemoriesScreen
import com.example.ui.screens.MemoryCalendarScreen
import com.example.ui.screens.MemoryDetailScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TimeCapsulesScreen
import com.example.ui.screens.VaultInsightsScreen
import com.example.ui.viewmodel.MemoraViewModel

object Routes {
    const val HOME = "home"
    const val MEMORIES = "memories"
    const val COLLECTIONS = "collections"
    const val FAVOURITES = "favourites"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val CALENDAR = "calendar"
    const val CAPSULES = "capsules"
    const val INSIGHTS = "insights"
    const val COLLECTION_DETAIL = "collection_detail/{collectionId}"
    const val MEMORY_DETAIL = "memory_detail/{memoryId}"
    const val ADD_EDIT_MEMORY = "add_edit_memory?memoryId={memoryId}&type={type}"

    fun collectionDetail(id: Long) = "collection_detail/$id"
    fun memoryDetail(id: Long) = "memory_detail/$id"
    fun addEditMemory(memoryId: Long = 0L, type: MemoryType = MemoryType.NOTE) =
        "add_edit_memory?memoryId=$memoryId&type=${type.name}"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainTabs = listOf(
    BottomTab(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "tab_home"),
    BottomTab(Routes.MEMORIES, "Memories", Icons.Filled.PhotoLibrary, Icons.Outlined.PhotoLibrary, "tab_memories"),
    BottomTab(Routes.COLLECTIONS, "Collections", Icons.Filled.CollectionsBookmark, Icons.Outlined.CollectionsBookmark, "tab_collections"),
    BottomTab(Routes.FAVOURITES, "Favourites", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, "tab_favourites")
)

@Composable
fun MemoraApp(viewModel: MemoraViewModel) {
    val settings by viewModel.userSettings.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isAppUnlocked.collectAsStateWithLifecycle()
    val lockChecked by viewModel.lockChecked.collectAsStateWithLifecycle()
    var splashDone by remember { mutableStateOf(false) }

    val stage = when {
        !splashDone || !lockChecked -> "splash"
        !settings.hasCompletedOnboarding -> "onboarding"
        settings.appLockEnabled && !isUnlocked -> "lock"
        else -> "main"
    }

    AnimatedContent(
        targetState = stage,
        transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(220)) },
        label = "app_stage"
    ) { currentStage ->
        when (currentStage) {
            "splash" -> SplashScreen(onFinished = { splashDone = true })
            "onboarding" -> OnboardingScreen(onFinish = { name -> viewModel.completeOnboarding(name) })
            "lock" -> LockScreen(
                biometricEnabled = settings.biometricEnabled,
                onVerifyPin = { pin -> viewModel.verifyPinAndUnlock(pin) },
                onBiometricUnlocked = { viewModel.unlockWithBiometric() }
            )
            else -> MemoraMainScaffold(viewModel = viewModel)
        }
    }
}

@Composable
private fun MemoraMainScaffold(viewModel: MemoraViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.userSettings.collectAsStateWithLifecycle()
    val memories by viewModel.allMemories.collectAsStateWithLifecycle()
    val favourites by viewModel.favouriteMemories.collectAsStateWithLifecycle()
    val collectionsWithCounts by viewModel.collectionsWithCounts.collectAsStateWithLifecycle()
    val allCollections by viewModel.allCollections.collectAsStateWithLifecycle()
    val onThisDay by viewModel.onThisDayMemories.collectAsStateWithLifecycle()
    val capsules by viewModel.capsuleMemories.collectAsStateWithLifecycle()
    val stats by viewModel.vaultStats.collectAsStateWithLifecycle()
    val storageBytes by viewModel.storageBytes.collectAsStateWithLifecycle()
    val pendingShare by viewModel.pendingShare.collectAsStateWithLifecycle()

    val memoriesFilter by viewModel.memoriesFilter.collectAsStateWithLifecycle()
    val memoriesSort by viewModel.memoriesSort.collectAsStateWithLifecycle()
    val isGridView by viewModel.isGridView.collectAsStateWithLifecycle()

    var showQuickAdd by remember { mutableStateOf(false) }
    var showCreateCollectionDialog by remember { mutableStateOf(false) }
    var showShareGuideDialog by remember { mutableStateOf(false) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.saveQuickMediaMemories(uris, MemoryType.PHOTO)
    }

    val multiVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.saveQuickMediaMemories(uris, MemoryType.VIDEO)
    }

    // Listen to toast/snackbar messages
    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Route incoming Android Share Intent directly to Add/Edit screen
    LaunchedEffect(pendingShare) {
        val share = pendingShare ?: return@LaunchedEffect
        navController.navigate(Routes.addEditMemory(0L, share.type)) {
            launchSingleTop = true
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isTopLevelTab = mainTabs.any { it.route == currentRoute }

    val handleQuickAddOption: (QuickAddOption) -> Unit = { option ->
        when (option) {
            QuickAddOption.UPLOAD_PHOTOS -> multiPhotoPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
            QuickAddOption.UPLOAD_VIDEOS -> multiVideoPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
            )
            QuickAddOption.ADD_YOUTUBE -> navController.navigate(Routes.addEditMemory(0L, MemoryType.YOUTUBE))
            QuickAddOption.SHARE_VIDEO_GUIDE -> showShareGuideDialog = true
            QuickAddOption.WRITE_MEMORY -> navController.navigate(Routes.addEditMemory(0L, MemoryType.NOTE))
            QuickAddOption.ADD_SPECIAL_DATE -> navController.navigate(Routes.addEditMemory(0L, MemoryType.SPECIAL_DATE))
            QuickAddOption.CREATE_COLLECTION -> showCreateCollectionDialog = true
        }
    }

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (isTopLevelTab) {
                    FloatingActionButton(
                        onClick = { showQuickAdd = true },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                        modifier = Modifier.testTag("fab_add_memory")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add memory")
                    }
                }
            },
            bottomBar = {
                if (isTopLevelTab && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 2.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevelTab && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        Spacer(Modifier.weight(1f))
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            userName = settings.userName,
                            memories = memories,
                            onThisDay = onThisDay,
                            collections = collectionsWithCounts,
                            stats = stats,
                            onOpenSearch = { navController.navigate(Routes.SEARCH) },
                            onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                            onOpenQuickAdd = { showQuickAdd = true },
                            onOpenMemory = { id -> navController.navigate(Routes.memoryDetail(id)) },
                            onOpenCollection = { id -> navController.navigate(Routes.collectionDetail(id)) },
                            onOpenCollectionsTab = { navigateTab(Routes.COLLECTIONS) },
                            onOpenMemoriesTab = { navigateTab(Routes.MEMORIES) },
                            onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                            onOpenCapsules = { navController.navigate(Routes.CAPSULES) },
                            onOpenInsights = { navController.navigate(Routes.INSIGHTS) },
                            onToggleFavourite = { id, fav -> viewModel.toggleFavourite(id, fav) },
                            onLoadSampleMemories = { viewModel.loadSampleMemories() }
                        )
                    }

                    composable(Routes.MEMORIES) {
                        MemoriesScreen(
                            memories = memories,
                            activeFilter = memoriesFilter,
                            sortOrder = memoriesSort,
                            isGridView = isGridView,
                            onFilterChange = viewModel::setMemoriesFilter,
                            onSortChange = viewModel::setMemoriesSort,
                            onToggleView = viewModel::toggleGridView,
                            onOpenSearch = { navController.navigate(Routes.SEARCH) },
                            onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                            onOpenQuickAdd = { showQuickAdd = true },
                            onOpenMemory = { id -> navController.navigate(Routes.memoryDetail(id)) },
                            onToggleFavourite = { id, fav -> viewModel.toggleFavourite(id, fav) }
                        )
                    }

                    composable(Routes.COLLECTIONS) {
                        CollectionsScreen(
                            collections = collectionsWithCounts,
                            onOpenCollection = { id -> navController.navigate(Routes.collectionDetail(id)) },
                            onCreateCollection = { name, desc, cover ->
                                viewModel.saveCollection(0L, name, desc, cover)
                            }
                        )
                    }

                    composable(Routes.FAVOURITES) {
                        FavouritesScreen(
                            favourites = favourites,
                            onOpenMemory = { id -> navController.navigate(Routes.memoryDetail(id)) },
                            onToggleFavourite = { id, fav -> viewModel.toggleFavourite(id, fav) },
                            onExploreMemories = { navigateTab(Routes.MEMORIES) }
                        )
                    }

                    composable(Routes.SEARCH) {
                        SearchScreen(
                            memories = memories,
                            collections = allCollections,
                            onBack = { navController.popBackStack() },
                            onOpenMemory = { id -> navController.navigate(Routes.memoryDetail(id)) },
                            onToggleFavourite = { id, fav -> viewModel.toggleFavourite(id, fav) }
                        )
                    }

                    composable(Routes.CALENDAR) {
                        MemoryCalendarScreen(
                            memories = memories,
                            onBack = { navController.popBackStack() },
                            onOpenMemory = { id -> navController.navigate(Routes.memoryDetail(id)) },
                            onToggleFavourite = { id, fav -> viewModel.toggleFavourite(id, fav) }
                        )
                    }

                    composable(Routes.CAPSULES) {
                        TimeCapsulesScreen(
                            capsules = capsules,
                            onBack = { navController.popBackStack() },
                            onOpenMemory = { id -> navController.navigate(Routes.memoryDetail(id)) },
                            onCreateCapsule = { navController.navigate(Routes.addEditMemory(0L, MemoryType.NOTE)) }
                        )
                    }

                    composable(Routes.INSIGHTS) {
                        VaultInsightsScreen(
                            stats = stats,
                            onBack = { navController.popBackStack() },
                            onOpenMemory = { id -> navController.navigate(Routes.memoryDetail(id)) }
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            storageBytes = storageBytes,
                            onBack = { navController.popBackStack() },
                            onRefreshStorage = viewModel::refreshStorageSize,
                            onUpdateName = viewModel::setUserName,
                            onThemeChange = viewModel::setThemeMode,
                            onSetPin = viewModel::setPinAndEnableLock,
                            onDisableLock = viewModel::disableAppLock,
                            onToggleBiometric = viewModel::setBiometricEnabled,
                            onLockNow = {
                                navController.popBackStack(Routes.HOME, false)
                                viewModel.lockVaultNow()
                            },
                            onToggleNotifications = viewModel::setThrowbackNotifications,
                            onTestNotification = viewModel::sendTestThrowbackNotification,
                            onExportBackup = viewModel::exportBackupToUri,
                            onRestoreBackup = viewModel::restoreBackupFromUri,
                            onCreateShareableBackup = { viewModel.createShareableBackupFile() },
                            onClearCache = viewModel::clearExportCache,
                            onLoadSampleMemories = viewModel::loadSampleMemories,
                            onClearVault = viewModel::clearAllVaultData
                        )
                    }

                    composable(
                        route = Routes.COLLECTION_DETAIL,
                        arguments = listOf(navArgument("collectionId") { type = NavType.LongType })
                    ) { entry ->
                        val colId = entry.arguments?.getLong("collectionId") ?: 0L
                        val col = allCollections.firstOrNull { it.id == colId }
                        val colMemories by viewModel.observeCollectionMemories(colId)
                            .collectAsState(initial = emptyList())
                        CollectionDetailScreen(
                            collection = col,
                            memories = colMemories,
                            onBack = { navController.popBackStack() },
                            onOpenMemory = { id -> navController.navigate(Routes.memoryDetail(id)) },
                            onToggleFavourite = { id, fav -> viewModel.toggleFavourite(id, fav) },
                            onUpdateCollection = { updated ->
                                viewModel.saveCollection(updated.id, updated.name, updated.description, updated.coverImage)
                            },
                            onDeleteCollection = viewModel::deleteCollection,
                            onAddMemory = { navController.navigate(Routes.addEditMemory(0L, MemoryType.PHOTO)) }
                        )
                    }

                    composable(
                        route = Routes.MEMORY_DETAIL,
                        arguments = listOf(navArgument("memoryId") { type = NavType.LongType })
                    ) { entry ->
                        val memId = entry.arguments?.getLong("memoryId") ?: 0L
                        val mem by viewModel.observeMemory(memId).collectAsState(initial = null)
                        MemoryDetailScreen(
                            item = mem,
                            allCollections = allCollections,
                            onBack = { navController.popBackStack() },
                            onEdit = { id -> navController.navigate(Routes.addEditMemory(id)) },
                            onToggleFavourite = { id, fav -> viewModel.toggleFavourite(id, fav) },
                            onMoveCollection = { id, colId -> viewModel.moveMemoryToCollection(id, colId) },
                            onUnlockCapsule = viewModel::unlockCapsule,
                            onDelete = { id ->
                                viewModel.deleteMemory(id) { navController.popBackStack() }
                            }
                        )
                    }

                    composable(
                        route = Routes.ADD_EDIT_MEMORY,
                        arguments = listOf(
                            navArgument("memoryId") {
                                type = NavType.LongType
                                defaultValue = 0L
                            },
                            navArgument("type") {
                                type = NavType.StringType
                                defaultValue = MemoryType.NOTE.name
                            }
                        )
                    ) { entry ->
                        val memId = entry.arguments?.getLong("memoryId") ?: 0L
                        val rawType = entry.arguments?.getString("type") ?: MemoryType.NOTE.name
                        val initType = MemoryType.entries.firstOrNull { it.name == rawType } ?: MemoryType.NOTE
                        val existing by viewModel.observeMemory(memId).collectAsState(initial = null)
                        val sharePrefill = remember { if (memId == 0L) viewModel.consumePendingSharePayload() else null }

                        AddEditMemoryScreen(
                            existingMemory = if (memId > 0L) existing else null,
                            initialType = initType,
                            prefillShare = sharePrefill,
                            collections = allCollections,
                            onBack = { navController.popBackStack() },
                            onSave = { id, title, desc, type, mediaUri, ytUrl, thumbUri, memDate, loc, colId, fav, tags, unlockDate, dateCreated ->
                                viewModel.saveMemory(
                                    id = id,
                                    title = title,
                                    description = desc,
                                    type = type,
                                    mediaUri = mediaUri,
                                    youtubeUrl = ytUrl,
                                    thumbnailUri = thumbUri,
                                    memoryDate = memDate,
                                    location = loc,
                                    collectionId = colId,
                                    isFavourite = fav,
                                    tags = tags,
                                    capsuleUnlockDate = unlockDate,
                                    dateCreated = dateCreated
                                ) {
                                    navController.popBackStack()
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showQuickAdd) {
        QuickAddBottomSheet(
            onDismiss = { showQuickAdd = false },
            onSelect = handleQuickAddOption
        )
    }

    if (showCreateCollectionDialog) {
        CollectionEditorDialog(
            initial = null,
            onDismiss = { showCreateCollectionDialog = false },
            onSave = { name, desc, cover ->
                viewModel.saveCollection(0L, name, desc, cover)
                showCreateCollectionDialog = false
            }
        )
    }

    if (showShareGuideDialog) {
        AlertDialog(
            onDismissRequest = { showShareGuideDialog = false },
            title = { Text("Share Directly to MEMORA") },
            text = {
                Text(
                    "MEMORA is registered as an Android Share target for YouTube links, videos, and photos.\n\n" +
                        "1. Open YouTube, Gallery, or Google Photos.\n" +
                        "2. Tap Share on any video, photo, or Unlisted link.\n" +
                        "3. Select MEMORA from the share sheet to save it straight into your vault with notes and collections."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showShareGuideDialog = false
                        val testShare = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "MEMORA — Your Life, Beautifully Remembered.")
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(testShare, "Open Share Sheet"))
                        }
                    },
                    shape = RoundedCornerShape(50)
                ) { Text("Got It") }
            },
            dismissButton = {
                TextButton(onClick = { showShareGuideDialog = false }) { Text("Close") }
            }
        )
    }
}
