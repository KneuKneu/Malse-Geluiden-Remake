package nl.larsmickey.malsegeluiden.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import nl.larsmickey.malsegeluiden.BuildConfig
import nl.larsmickey.malsegeluiden.audio.RingtoneKind
import nl.larsmickey.malsegeluiden.data.local.SortMode
import nl.larsmickey.malsegeluiden.data.local.SoundItem
import nl.larsmickey.malsegeluiden.ui.AppDestination
import nl.larsmickey.malsegeluiden.ui.MainUiState
import nl.larsmickey.malsegeluiden.ui.MainViewModel
import nl.larsmickey.malsegeluiden.ui.UiEvent
import nl.larsmickey.malsegeluiden.ui.VideoSection
import nl.larsmickey.malsegeluiden.ui.theme.MalseAmber
import nl.larsmickey.malsegeluiden.ui.theme.MalseAmberDark
import nl.larsmickey.malsegeluiden.ui.theme.MalseCrimson
import nl.larsmickey.malsegeluiden.ui.theme.MalseCrimsonDark
import nl.larsmickey.malsegeluiden.ui.theme.MalseCrimsonExtraDark
import nl.larsmickey.malsegeluiden.ui.theme.MalseSuccess

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MalseGeluidenRoot(
    uiState: MainUiState,
    viewModel: MainViewModel,
    onRequestWriteSettings: (String) -> Unit,
    onRequestInstallUnknownApps: () -> Unit,
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var activeBottomSheetSound by remember { mutableStateOf<SoundItem?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Snackbar -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = if (event.undoSoundId != null) "Ongedaan maken" else null,
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed && event.undoSoundId != null && event.undoRestoreFav != null) {
                        viewModel.undoFavorite(event.undoSoundId, event.undoRestoreFav)
                    }
                }
                is UiEvent.RequestWriteSettings -> onRequestWriteSettings(event.message)
                is UiEvent.RequestInstallUnknownApps -> onRequestInstallUnknownApps()
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawerContent(
                uiState = uiState,
                onSelect = { dest ->
                    viewModel.navigateTo(dest)
                    scope.launch { drawerState.close() }
                },
            )
        },
    ) {
        val isSoundListScreen = uiState.destination is AppDestination.AllSounds ||
            uiState.destination is AppDestination.SourceFilter ||
            uiState.destination is AppDestination.Favorites

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                MalseTopAppBar(
                    uiState = uiState,
                    isSoundListScreen = isSoundListScreen,
                    onMenuClick = { scope.launch { drawerState.open() } },
                    viewModel = viewModel,
                )
            },
            floatingActionButton = {
                AnimatedVisibility(visible = uiState.playingSoundId != null) {
                    FloatingActionButton(
                        onClick = { viewModel.stopPlayback() },
                        containerColor = MalseAmberDark,
                        contentColor = Color.White,
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = "Stop geluid")
                    }
                }
            },
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                when (uiState.destination) {
                    is AppDestination.AllSounds,
                    is AppDestination.SourceFilter,
                    is AppDestination.Favorites -> {
                        SoundListContent(
                            uiState = uiState,
                            onPlay = viewModel::playSound,
                            onToggleSection = viewModel::toggleSection,
                            onToggleFavorite = { viewModel.toggleFavorite(it, showUndo = true) },
                            onShare = viewModel::shareSound,
                            onOpenMore = { activeBottomSheetSound = it },
                            onOpenVideo = viewModel::openVideo,
                            onToggleSelect = viewModel::toggleSelectSound,
                        )
                    }
                    is AppDestination.SettingsAndUpdates -> {
                        SettingsAndUpdatesScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                        )
                    }
                    is AppDestination.Faq -> FaqScreen()
                    is AppDestination.About -> AboutScreen(
                        totalSounds = uiState.flatSounds.size,
                        onCheckUpdates = { viewModel.navigateTo(AppDestination.SettingsAndUpdates) },
                    )
                }
            }
        }
    }

    // Sound action bottom sheet (Share, Save, Ringtone, Notification, YouTube video)
    activeBottomSheetSound?.let { sound ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeBottomSheetSound = null },
            sheetState = sheetState,
        ) {
            SoundActionsSheet(
                sound = sound,
                onPlay = { viewModel.playSound(sound) },
                onToggleFavorite = {
                    viewModel.toggleFavorite(sound, showUndo = false)
                    activeBottomSheetSound = null
                },
                onShare = {
                    viewModel.shareSound(sound)
                    activeBottomSheetSound = null
                },
                onSave = {
                    viewModel.saveSound(sound)
                    activeBottomSheetSound = null
                },
                onRingtone = {
                    viewModel.setAsRingtoneOrNotification(sound, RingtoneKind.RINGTONE)
                    activeBottomSheetSound = null
                },
                onNotification = {
                    viewModel.setAsRingtoneOrNotification(sound, RingtoneKind.NOTIFICATION)
                    activeBottomSheetSound = null
                },
                onWatchVideo = {
                    viewModel.openVideo(sound.videoUrl)
                    activeBottomSheetSound = null
                },
            )
        }
    }

    // In-App Update Dialog (sideload flavor)
    val updateManifest = uiState.updateState.availableAppUpdate
    if (uiState.updateState.showUpdateDialog && updateManifest != null) {
        AppUpdateDialog(
            manifest = updateManifest,
            downloadProgress = uiState.updateState.apkDownloadProgress,
            onDismiss = { viewModel.dismissUpdateDialog() },
            onInstallClick = { viewModel.startApkDownloadAndInstall() },
        )
    }
}

@Composable
private fun AppDrawerContent(
    uiState: MainUiState,
    onSelect: (AppDestination) -> Unit,
) {
    ModalDrawerSheet(modifier = Modifier.width(300.dp)) {
        // Brand crimson gradient header matching v2.1.1 identity
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(MalseCrimson, MalseCrimsonDark, MalseCrimsonExtraDark)
                    )
                )
                .padding(horizontal = 20.dp, vertical = 28.dp),
        ) {
            Column {
                Text(
                    text = "MALSE GELUIDEN",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Fijne geluiden voor je oorschelp",
                    color = Color.White.copy(alpha = 0.88f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "v${BuildConfig.VERSION_NAME} • ${uiState.sources.size} bronnen",
                    color = MalseAmber,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        NavigationDrawerItem(
            label = { Text("Alle Geluiden") },
            icon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null) },
            selected = uiState.destination is AppDestination.AllSounds,
            onClick = { onSelect(AppDestination.AllSounds) },
            modifier = Modifier.padding(horizontal = 12.dp),
        )

        NavigationDrawerItem(
            label = { Text("Favorieten") },
            icon = { Icon(Icons.Default.Star, contentDescription = null) },
            selected = uiState.destination is AppDestination.Favorites,
            onClick = { onSelect(AppDestination.Favorites) },
            modifier = Modifier.padding(horizontal = 12.dp),
        )

        if (uiState.sources.isNotEmpty()) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text(
                text = "BRONNEN",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
            )
            uiState.sources.forEach { source ->
                val selected = (uiState.destination as? AppDestination.SourceFilter)?.sourceId == source.id
                NavigationDrawerItem(
                    label = { Text(source.title) },
                    icon = { Icon(Icons.Default.GraphicEq, contentDescription = null) },
                    selected = selected,
                    onClick = { onSelect(AppDestination.SourceFilter(source.id, source.title)) },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        NavigationDrawerItem(
            label = { Text("Updates & Geluidspakketten") },
            icon = { Icon(Icons.Default.SystemUpdate, contentDescription = null) },
            selected = uiState.destination is AppDestination.SettingsAndUpdates,
            onClick = { onSelect(AppDestination.SettingsAndUpdates) },
            modifier = Modifier.padding(horizontal = 12.dp),
        )

        NavigationDrawerItem(
            label = { Text("FAQ jou!") },
            icon = { Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null) },
            selected = uiState.destination is AppDestination.Faq,
            onClick = { onSelect(AppDestination.Faq) },
            modifier = Modifier.padding(horizontal = 12.dp),
        )

        NavigationDrawerItem(
            label = { Text("Info & Changelog") },
            icon = { Icon(Icons.Default.Info, contentDescription = null) },
            selected = uiState.destination is AppDestination.About,
            onClick = { onSelect(AppDestination.About) },
            modifier = Modifier.padding(horizontal = 12.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MalseTopAppBar(
    uiState: MainUiState,
    isSoundListScreen: Boolean,
    onMenuClick: () -> Unit,
    viewModel: MainViewModel,
) {
    var showSortMenu by remember { mutableStateOf(false) }

    // Contextual selection bar for bulk favorites
    if (uiState.selectedSoundIds.isNotEmpty() && isSoundListScreen) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MalseCrimsonDark,
                titleContentColor = Color.White,
                navigationIconContentColor = Color.White,
                actionIconContentColor = Color.White,
            ),
            navigationIcon = {
                IconButton(onClick = { viewModel.clearSelection() }) {
                    Icon(Icons.Default.Close, contentDescription = "Annuleren")
                }
            },
            title = { Text("${uiState.selectedSoundIds.size} geselecteerd") },
            actions = {
                IconButton(onClick = { viewModel.selectAllVisible() }) {
                    Icon(Icons.Default.SelectAll, contentDescription = "Alles selecteren")
                }
                val isFavoritesScreen = uiState.destination is AppDestination.Favorites
                IconButton(onClick = { viewModel.applyBulkFavorite(!isFavoritesScreen) }) {
                    Icon(
                        imageVector = if (isFavoritesScreen) Icons.Default.StarBorder else Icons.Default.Star,
                        contentDescription = if (isFavoritesScreen) "Verwijder favorieten" else "Markeer als favoriet",
                    )
                }
            },
        )
        return
    }

    val screenTitle = when (val d = uiState.destination) {
        is AppDestination.AllSounds -> "Alle Geluiden"
        is AppDestination.SourceFilter -> d.title
        is AppDestination.Favorites -> "Favorieten"
        is AppDestination.SettingsAndUpdates -> "Instellingen & Updates"
        is AppDestination.Faq -> "FAQ jou!"
        is AppDestination.About -> "Info & Changelog"
    }

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MalseCrimson,
            titleContentColor = Color.White,
            navigationIconContentColor = Color.White,
            actionIconContentColor = Color.White,
        ),
        navigationIcon = {
            IconButton(onClick = onMenuClick) {
                Icon(Icons.Default.Menu, contentDescription = "Menu")
            }
        },
        title = {
            if (uiState.isSearchActive && isSoundListScreen) {
                TextField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    placeholder = {
                        Text("Zoeken…", color = Color.White.copy(alpha = 0.7f))
                    },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = MalseAmber,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Column {
                    Text(
                        text = screenTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold,
                    )
                    if (isSoundListScreen && !uiState.isLoading) {
                        val sub = if (uiState.searchQuery.isNotBlank()) {
                            "${uiState.totalFilteredCount} zoekresultaten"
                        } else {
                            "${uiState.totalFilteredCount} geluiden"
                        }
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        },
        actions = {
            if (isSoundListScreen) {
                if (uiState.isSearchActive) {
                    IconButton(onClick = { viewModel.setSearchActive(false) }) {
                        Icon(Icons.Default.Close, contentDescription = "Zoeken sluiten")
                    }
                } else {
                    IconButton(onClick = { viewModel.setSearchActive(true) }) {
                        Icon(Icons.Default.Search, contentDescription = "Zoeken")
                    }
                }

                Box {
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sorteren")
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Sorteer op video",
                                    fontWeight = if (uiState.settings.sortMode == SortMode.BY_VIDEO) FontWeight.Bold else FontWeight.Normal,
                                )
                            },
                            onClick = {
                                viewModel.setSortMode(SortMode.BY_VIDEO)
                                showSortMenu = false
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Sorteer op geluid (A-Z)",
                                    fontWeight = if (uiState.settings.sortMode == SortMode.BY_SOUND) FontWeight.Bold else FontWeight.Normal,
                                )
                            },
                            onClick = {
                                viewModel.setSortMode(SortMode.BY_SOUND)
                                showSortMenu = false
                            },
                        )
                        if (uiState.settings.sortMode == SortMode.BY_VIDEO) {
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Alles uitklappen") },
                                leadingIcon = { Icon(Icons.Default.UnfoldMore, contentDescription = null) },
                                onClick = {
                                    viewModel.expandAllSections()
                                    showSortMenu = false
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Alles inklappen") },
                                leadingIcon = { Icon(Icons.Default.UnfoldLess, contentDescription = null) },
                                onClick = {
                                    viewModel.collapseAllSections()
                                    showSortMenu = false
                                },
                            )
                        }
                    }
                }
            }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SoundListContent(
    uiState: MainUiState,
    onPlay: (SoundItem) -> Unit,
    onToggleSection: (String) -> Unit,
    onToggleFavorite: (SoundItem) -> Unit,
    onShare: (SoundItem) -> Unit,
    onOpenMore: (SoundItem) -> Unit,
    onOpenVideo: (String) -> Unit,
    onToggleSelect: (String) -> Unit,
) {
    if (uiState.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = MalseCrimson)
                Spacer(Modifier.height(12.dp))
                Text("Malse geluiden laden…", style = MaterialTheme.typography.bodyMedium)
            }
        }
        return
    }

    if (uiState.totalFilteredCount == 0) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (uiState.destination is AppDestination.Favorites) "Geen favorieten" else "Geen geluiden",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Hier zou je geluiden zien…\nALS DIE ER WAREN!",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 88.dp),
    ) {
        if (uiState.settings.sortMode == SortMode.BY_SOUND) {
            items(uiState.flatSounds, key = { it.id }) { sound ->
                SoundSwipeRow(
                    sound = sound,
                    showVideoSubtitle = true,
                    isPlaying = uiState.playingSoundId == sound.id,
                    isSelected = sound.id in uiState.selectedSoundIds,
                    selectionActive = uiState.selectedSoundIds.isNotEmpty(),
                    onPlay = { onPlay(sound) },
                    onToggleFavorite = { onToggleFavorite(sound) },
                    onShare = { onShare(sound) },
                    onOpenMore = { onOpenMore(sound) },
                    onToggleSelect = { onToggleSelect(sound.id) },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            }
        } else {
            uiState.sections.forEach { section ->
                stickyHeader(key = "header_${section.videoId}") {
                    VideoSectionHeader(
                        section = section,
                        onToggle = { onToggleSection(section.videoId) },
                        onOpenVideo = { onOpenVideo(section.url) },
                    )
                }
                if (section.isExpanded) {
                    items(section.sounds, key = { it.id }) { sound ->
                        SoundSwipeRow(
                            sound = sound,
                            showVideoSubtitle = false,
                            isPlaying = uiState.playingSoundId == sound.id,
                            isSelected = sound.id in uiState.selectedSoundIds,
                            selectionActive = uiState.selectedSoundIds.isNotEmpty(),
                            onPlay = { onPlay(sound) },
                            onToggleFavorite = { onToggleFavorite(sound) },
                            onShare = { onShare(sound) },
                            onOpenMore = { onOpenMore(sound) },
                            onToggleSelect = { onToggleSelect(sound.id) },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoSectionHeader(
    section: VideoSection,
    onToggle: () -> Unit,
    onOpenVideo: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
        onClick = onToggle,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (section.isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MalseCrimson,
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${section.sourceTitle} • ${section.sounds.size} geluiden",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (section.url.isNotBlank()) {
                IconButton(onClick = onOpenVideo) {
                    Icon(
                        imageVector = Icons.Default.Movie,
                        contentDescription = "Bekijk bronvideo op YouTube",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun SoundSwipeRow(
    sound: SoundItem,
    showVideoSubtitle: Boolean,
    isPlaying: Boolean,
    isSelected: Boolean,
    selectionActive: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onOpenMore: () -> Unit,
    onToggleSelect: () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onToggleFavorite()
                    false // snap back smoothly after toggling favorite
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onShare()
                    false // snap back smoothly after opening share sheet
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        },
        positionalThreshold = { it * 0.25f },
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = !selectionActive,
        enableDismissFromEndToStart = !selectionActive,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val bgColor = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> MalseAmberDark
                SwipeToDismissBoxValue.EndToStart -> MalseSuccess
                else -> Color.Transparent
            }
            val alignment = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                else -> Alignment.CenterEnd
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgColor)
                    .padding(horizontal = 24.dp),
                contentAlignment = alignment,
            ) {
                if (direction == SwipeToDismissBoxValue.StartToEnd) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (sound.isFavorite) Icons.Default.StarBorder else Icons.Default.Star,
                            contentDescription = null,
                            tint = Color.White,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (sound.isFavorite) "Verwijder favoriet" else "Favoriet",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                } else if (direction == SwipeToDismissBoxValue.EndToStart) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Deel geluid",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Default.Share, contentDescription = null, tint = Color.White)
                    }
                }
            }
        },
    ) {
        val rowBg = when {
            isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            isPlaying -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
            else -> MaterialTheme.colorScheme.surface
        }

        // Flipping Play/Stop circular button inspired by original FlipView
        val rotation by animateFloatAsState(
            targetValue = if (isPlaying) 180f else 0f,
            animationSpec = tween(durationMillis = 240),
            label = "playFlip",
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowBg)
                .combinedClickable(
                    onClick = {
                        if (selectionActive) onToggleSelect() else onPlay()
                    },
                    onLongClick = onToggleSelect,
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .graphicsLayer { rotationY = rotation }
                    .clip(CircleShape)
                    .background(if (isPlaying) MalseAmberDark else MalseCrimson),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Stop" else "Afspelen",
                    tint = Color.White,
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer { rotationY = if (isPlaying) 180f else 0f },
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = sound.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (showVideoSubtitle || sound.isRemote) {
                    val meta = buildString {
                        if (showVideoSubtitle) append("${sound.sourceTitle} • ${sound.videoTitle}")
                        if (sound.isRemote) {
                            if (isNotEmpty()) append(" • ")
                            append("Pakket")
                        }
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (sound.isFavorite) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Favoriet",
                        tint = MalseAmberDark,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            IconButton(onClick = onOpenMore) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Meer opties",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SoundActionsSheet(
    sound: SoundItem,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onRingtone: () -> Unit,
    onNotification: () -> Unit,
    onWatchVideo: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 28.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
            Text(
                text = sound.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${sound.sourceTitle} • ${sound.videoTitle} (${sound.sizeBytes / 1024} KB)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        SheetActionRow(
            icon = Icons.Default.PlayArrow,
            label = "Afspelen",
            onClick = onPlay,
        )
        SheetActionRow(
            icon = if (sound.isFavorite) Icons.Default.StarBorder else Icons.Default.Star,
            label = if (sound.isFavorite) "Verwijder uit favorieten" else "Markeer als favoriet",
            onClick = onToggleFavorite,
        )
        SheetActionRow(
            icon = Icons.Default.Share,
            label = "Deel geluid (WhatsApp, Telegram, …)",
            onClick = onShare,
        )
        SheetActionRow(
            icon = Icons.Default.Download,
            label = "Geluid opslaan op telefoon",
            onClick = onSave,
        )
        SheetActionRow(
            icon = Icons.Default.PhoneInTalk,
            label = "Instellen als ringtone",
            onClick = onRingtone,
        )
        SheetActionRow(
            icon = Icons.Default.NotificationsActive,
            label = "Instellen als notificatie",
            onClick = onNotification,
        )
        if (sound.videoUrl.isNotBlank()) {
            SheetActionRow(
                icon = Icons.Default.Movie,
                label = "Bekijk bronvideo op YouTube",
                onClick = onWatchVideo,
            )
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        ListItem(
            leadingContent = {
                Icon(icon, contentDescription = null, tint = MalseCrimson)
            },
            headlineContent = { Text(label) },
        )
    }
}
