package nl.larsmickey.malsegeluiden.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.larsmickey.malsegeluiden.BuildConfig
import nl.larsmickey.malsegeluiden.MalseApp
import nl.larsmickey.malsegeluiden.audio.RingtoneKind
import nl.larsmickey.malsegeluiden.audio.SoundActionResult
import nl.larsmickey.malsegeluiden.audio.SoundActionsHelper
import nl.larsmickey.malsegeluiden.data.local.AppSettings
import nl.larsmickey.malsegeluiden.data.local.SortMode
import nl.larsmickey.malsegeluiden.data.local.SoundItem
import nl.larsmickey.malsegeluiden.data.local.SourceEntity
import nl.larsmickey.malsegeluiden.data.local.ThemeMode
import nl.larsmickey.malsegeluiden.data.remote.AppUpdateManifest
import nl.larsmickey.malsegeluiden.data.repository.PackSyncProgress
import nl.larsmickey.malsegeluiden.data.repository.PackSyncResult
import nl.larsmickey.malsegeluiden.data.updater.UpdateCheckResult
import java.io.File

sealed interface AppDestination {
    data object AllSounds : AppDestination
    data class SourceFilter(val sourceId: String, val title: String) : AppDestination
    data object Favorites : AppDestination
    data object SettingsAndUpdates : AppDestination
    data object Faq : AppDestination
    data object About : AppDestination
}

data class VideoSection(
    val videoId: String,
    val title: String,
    val url: String,
    val sourceTitle: String,
    val sounds: List<SoundItem>,
    val isExpanded: Boolean,
)

sealed interface UiEvent {
    data class Snackbar(val message: String, val undoSoundId: String? = null, val undoRestoreFav: Boolean? = null) : UiEvent
    data class RequestWriteSettings(val message: String) : UiEvent
    data object RequestInstallUnknownApps : UiEvent
}

data class UpdateUiState(
    val checkingAppUpdate: Boolean = false,
    val availableAppUpdate: AppUpdateManifest? = null,
    val showUpdateDialog: Boolean = false,
    val apkDownloadProgress: Float? = null,
    val downloadedApk: File? = null,
    val syncingPacks: Boolean = false,
    val packSyncProgress: PackSyncProgress? = null,
    val statusMessage: String? = null,
)

data class MainUiState(
    val destination: AppDestination = AppDestination.AllSounds,
    val sources: List<SourceEntity> = emptyList(),
    val sections: List<VideoSection> = emptyList(),
    val flatSounds: List<SoundItem> = emptyList(),
    val totalFilteredCount: Int = 0,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val selectedSoundIds: Set<String> = emptySet(),
    val playingSoundId: String? = null,
    val settings: AppSettings = AppSettings(),
    val updateState: UpdateUiState = UpdateUiState(),
    val isLoading: Boolean = true,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MalseApp
    private val repository = app.soundRepository
    private val preferences = app.userPreferences
    private val player = app.soundPlayer
    private val updateManager = app.updateManager

    private val _destination = MutableStateFlow<AppDestination>(AppDestination.AllSounds)
    private val _searchQuery = MutableStateFlow("")
    private val _isSearchActive = MutableStateFlow(false)
    private val _sectionState = MutableStateFlow(SectionExpansionState())
    private val _selectedIds = MutableStateFlow<Set<String>>(emptySet())
    private val _updateState = MutableStateFlow(UpdateUiState())
    private val _isLoading = MutableStateFlow(true)

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val navAndFilterFlow = combine(
        _destination,
        _searchQuery,
        _isSearchActive,
        _sectionState,
        _selectedIds,
    ) { dest, query, searchActive, sectionState, selected ->
        NavFilterState(dest, query, searchActive, sectionState, selected)
    }

    val uiState: StateFlow<MainUiState> = combine(
        navAndFilterFlow,
        repository.sources,
        repository.allSounds,
        player.playingSoundId,
        preferences.settings,
        _updateState,
        _isLoading,
    ) { values ->
        val nav = values[0] as NavFilterState
        @Suppress("UNCHECKED_CAST")
        val sources = values[1] as List<SourceEntity>
        @Suppress("UNCHECKED_CAST")
        val allSounds = values[2] as List<SoundItem>
        val playingId = values[3] as String?
        val settings = values[4] as AppSettings
        val updateState = values[5] as UpdateUiState
        val loading = values[6] as Boolean

        val destinationFiltered = when (val d = nav.destination) {
            is AppDestination.AllSounds -> allSounds
            is AppDestination.SourceFilter -> allSounds.filter { it.sourceId == d.sourceId }
            is AppDestination.Favorites -> allSounds.filter { it.isFavorite }
            else -> allSounds
        }

        val query = nav.searchQuery.trim()
        val filtered = if (query.isEmpty()) {
            destinationFiltered
        } else {
            destinationFiltered.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.videoTitle.contains(query, ignoreCase = true) ||
                    it.sourceTitle.contains(query, ignoreCase = true)
            }
        }

        val sortedFlat = when (settings.sortMode) {
            SortMode.BY_SOUND -> filtered.sortedBy { it.title.lowercase() }
            SortMode.BY_VIDEO -> filtered.sortedWith(
                compareBy<SoundItem> { it.videoTitle.lowercase() }.thenBy { it.title.lowercase() }
            )
        }

        val sections = filtered
            .groupBy { it.videoId }
            .values
            .map { group ->
                val first = group.first()
                VideoSection(
                    videoId = first.videoId,
                    title = first.videoTitle,
                    url = first.videoUrl,
                    sourceTitle = first.sourceTitle,
                    sounds = group.sortedBy { it.title.lowercase() },
                    isExpanded = SectionAccordion.isExpanded(
                        videoId = first.videoId,
                        autoCollapse = settings.autoCollapseSections,
                        hasSearchQuery = query.isNotEmpty(),
                        state = nav.sectionState,
                    ),
                )
            }
            .sortedBy { it.title.lowercase() }

        MainUiState(
            destination = nav.destination,
            sources = sources,
            sections = sections,
            flatSounds = sortedFlat,
            totalFilteredCount = filtered.size,
            searchQuery = nav.searchQuery,
            isSearchActive = nav.isSearchActive,
            selectedSoundIds = nav.selectedIds,
            playingSoundId = playingId,
            settings = settings,
            updateState = updateState,
            isLoading = loading,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureBundledCatalogLoaded()
            _isLoading.value = false

            val currentSettings = preferences.settings.first()
            if (currentSettings.autoCheckUpdates) {
                checkForUpdatesSilently()
            }
        }
    }

    private suspend fun checkForUpdatesSilently() {
        val currentSettings = preferences.settings.first()
        if (BuildConfig.ENABLE_SELF_UPDATER) {
            when (val res = updateManager.checkForUpdate(currentSettings.updateManifestUrl)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _updateState.update {
                        it.copy(
                            availableAppUpdate = res.manifest,
                            showUpdateDialog = true,
                        )
                    }
                }
                else -> Unit
            }
        }
        val newPackVersion = repository.checkRemoteCatalogAvailable(currentSettings.remoteCatalogUrl)
        if (newPackVersion != null) {
            _events.emit(
                UiEvent.Snackbar("Nieuw geluidspakket v$newPackVersion beschikbaar! Open Instellingen om te synchroniseren.")
            )
        }
    }

    fun navigateTo(destination: AppDestination) {
        _destination.value = destination
        _selectedIds.value = emptySet()
    }

    fun setSearchActive(active: Boolean) {
        _isSearchActive.value = active
        if (!active) _searchQuery.value = ""
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleSection(videoId: String) {
        val autoCollapse = uiState.value.settings.autoCollapseSections
        _sectionState.update { current ->
            SectionAccordion.toggle(videoId = videoId, autoCollapse = autoCollapse, state = current)
        }
    }

    fun expandAllSections() {
        viewModelScope.launch {
            if (uiState.value.settings.autoCollapseSections) {
                preferences.setAutoCollapse(false)
            }
            _sectionState.value = SectionExpansionState(
                collapsedIds = emptySet(),
                autoCollapseExpandedId = null,
            )
        }
    }

    fun collapseAllSections() {
        val allIds = uiState.value.sections.map { it.videoId }.toSet()
        _sectionState.value = SectionExpansionState(
            collapsedIds = allIds,
            autoCollapseExpandedId = null,
        )
    }

    fun playSound(sound: SoundItem) {
        val allowOverlap = uiState.value.settings.allowOverlap
        player.playOrToggle(sound, allowOverlap)
    }

    fun stopPlayback() {
        player.stopAll()
    }

    fun toggleFavorite(sound: SoundItem, showUndo: Boolean = true) {
        viewModelScope.launch {
            repository.toggleFavorite(sound.id, sound.isFavorite)
            if (showUndo) {
                val msg = if (sound.isFavorite) "Favoriet verwijderd" else "Favoriet toegevoegd"
                _events.emit(
                    UiEvent.Snackbar(
                        message = msg,
                        undoSoundId = sound.id,
                        undoRestoreFav = sound.isFavorite,
                    )
                )
            }
        }
    }

    fun undoFavorite(soundId: String, restoreFavorite: Boolean) {
        viewModelScope.launch {
            repository.setFavorites(listOf(soundId), restoreFavorite)
        }
    }

    fun toggleSelectSound(soundId: String) {
        _selectedIds.update { current ->
            if (soundId in current) current - soundId else current + soundId
        }
    }

    fun selectAllVisible() {
        _selectedIds.value = uiState.value.flatSounds.map { it.id }.toSet()
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
    }

    fun applyBulkFavorite(favorite: Boolean) {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.setFavorites(ids, favorite)
            _selectedIds.value = emptySet()
            val msg = if (favorite) {
                "${ids.size} favorieten toegevoegd"
            } else {
                "${ids.size} favorieten verwijderd"
            }
            _events.emit(UiEvent.Snackbar(msg))
        }
    }

    fun shareSound(sound: SoundItem) {
        viewModelScope.launch {
            when (val res = SoundActionsHelper.shareSound(app, sound)) {
                is SoundActionResult.Error -> _events.emit(UiEvent.Snackbar(res.message))
                else -> Unit
            }
        }
    }

    fun saveSound(sound: SoundItem) {
        viewModelScope.launch {
            when (val res = SoundActionsHelper.saveSoundToDevice(app, sound)) {
                is SoundActionResult.Success -> _events.emit(UiEvent.Snackbar(res.message))
                is SoundActionResult.Error -> _events.emit(UiEvent.Snackbar(res.message))
                else -> Unit
            }
        }
    }

    fun setAsRingtoneOrNotification(sound: SoundItem, kind: RingtoneKind) {
        viewModelScope.launch {
            when (val res = SoundActionsHelper.setAsRingtoneOrNotification(app, sound, kind)) {
                is SoundActionResult.Success -> _events.emit(UiEvent.Snackbar(res.message))
                is SoundActionResult.NeedsWriteSettingsPermission ->
                    _events.emit(UiEvent.RequestWriteSettings(res.message))
                is SoundActionResult.Error -> _events.emit(UiEvent.Snackbar(res.message))
            }
        }
    }

    fun openVideo(url: String) {
        SoundActionsHelper.openYouTubeVideo(app, url)
    }

    fun setSortMode(mode: SortMode) {
        viewModelScope.launch { preferences.setSortMode(mode) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setAllowOverlap(enabled: Boolean) {
        viewModelScope.launch { preferences.setAllowOverlap(enabled) }
    }

    fun setAutoCollapse(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAutoCollapse(enabled)
            if (enabled) {
                _sectionState.update { it.copy(autoCollapseExpandedId = null) }
            }
        }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoCheckUpdates(enabled) }
    }

    fun saveRemoteUrls(catalogUrl: String, updateUrl: String) {
        viewModelScope.launch {
            preferences.setRemoteCatalogUrl(catalogUrl)
            preferences.setUpdateManifestUrl(updateUrl)
            _events.emit(UiEvent.Snackbar("URL's opgeslagen"))
        }
    }

    fun syncRemoteSoundPacks() {
        if (_updateState.value.syncingPacks) return
        viewModelScope.launch {
            val url = preferences.settings.first().remoteCatalogUrl
            _updateState.update { it.copy(syncingPacks = true, statusMessage = "Verbinding maken…") }
            val result = repository.syncRemoteCatalog(url) { progress ->
                _updateState.update { it.copy(packSyncProgress = progress) }
            }
            val message = when (result) {
                is PackSyncResult.Success ->
                    "Klaar! ${result.addedCount} nieuw, ${result.updatedCount} bijgewerkt (pakket v${result.catalogVersion})."
                is PackSyncResult.UpToDate ->
                    "Alle geluiden zijn al up-to-date (v${result.catalogVersion})."
                is PackSyncResult.Error -> result.message
            }
            _updateState.update {
                it.copy(syncingPacks = false, packSyncProgress = null, statusMessage = message)
            }
            _events.emit(UiEvent.Snackbar(message))
        }
    }

    fun checkAppUpdateManual() {
        if (_updateState.value.checkingAppUpdate) return
        viewModelScope.launch {
            val url = preferences.settings.first().updateManifestUrl
            _updateState.update { it.copy(checkingAppUpdate = true, statusMessage = "Controleren op app-update…") }
            when (val res = updateManager.checkForUpdate(url)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _updateState.update {
                        it.copy(
                            checkingAppUpdate = false,
                            availableAppUpdate = res.manifest,
                            showUpdateDialog = true,
                            statusMessage = "Nieuwe versie gevonden: v${res.manifest.versionName}",
                        )
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    _updateState.update {
                        it.copy(checkingAppUpdate = false, statusMessage = "Je draait de nieuwste versie (v${BuildConfig.VERSION_NAME}).")
                    }
                    _events.emit(UiEvent.Snackbar("Je draait de nieuwste versie (v${BuildConfig.VERSION_NAME})"))
                }
                is UpdateCheckResult.DisabledInFlavor -> {
                    _updateState.update {
                        it.copy(checkingAppUpdate = false, statusMessage = "App-updates lopen via de Google Play Store.")
                    }
                }
                is UpdateCheckResult.Error -> {
                    _updateState.update {
                        it.copy(checkingAppUpdate = false, statusMessage = res.message)
                    }
                    _events.emit(UiEvent.Snackbar(res.message))
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        _updateState.update { it.copy(showUpdateDialog = false) }
    }

    fun startApkDownloadAndInstall() {
        val manifest = _updateState.value.availableAppUpdate ?: return
        if (!updateManager.canInstallPackages()) {
            viewModelScope.launch { _events.emit(UiEvent.RequestInstallUnknownApps) }
            return
        }
        viewModelScope.launch {
            _updateState.update { it.copy(apkDownloadProgress = 0f, statusMessage = "APK downloaden…") }
            val result = updateManager.downloadApk(manifest.apkUrl) { progress ->
                _updateState.update { it.copy(apkDownloadProgress = progress) }
            }
            result.onSuccess { file ->
                _updateState.update {
                    it.copy(
                        apkDownloadProgress = null,
                        downloadedApk = file,
                        showUpdateDialog = false,
                        statusMessage = "Installatie openen…",
                    )
                }
                updateManager.launchApkInstaller(file)
            }.onFailure { err ->
                val msg = "Download mislukt: ${err.localizedMessage}"
                _updateState.update { it.copy(apkDownloadProgress = null, statusMessage = msg) }
                _events.emit(UiEvent.Snackbar(msg))
            }
        }
    }

    private data class NavFilterState(
        val destination: AppDestination,
        val searchQuery: String,
        val isSearchActive: Boolean,
        val sectionState: SectionExpansionState,
        val selectedIds: Set<String>,
    )
}

data class SectionExpansionState(
    val collapsedIds: Set<String> = emptySet(),
    val autoCollapseExpandedId: String? = null,
)

object SectionAccordion {
    fun isExpanded(
        videoId: String,
        autoCollapse: Boolean,
        hasSearchQuery: Boolean,
        state: SectionExpansionState,
    ): Boolean {
        if (hasSearchQuery) return true
        return if (autoCollapse) {
            state.autoCollapseExpandedId == videoId
        } else {
            videoId !in state.collapsedIds
        }
    }

    fun toggle(
        videoId: String,
        autoCollapse: Boolean,
        state: SectionExpansionState,
    ): SectionExpansionState {
        return if (autoCollapse) {
            val next = if (state.autoCollapseExpandedId == videoId) null else videoId
            state.copy(autoCollapseExpandedId = next)
        } else {
            val nextCollapsed = if (videoId in state.collapsedIds) {
                state.collapsedIds - videoId
            } else {
                state.collapsedIds + videoId
            }
            state.copy(collapsedIds = nextCollapsed)
        }
    }
}
