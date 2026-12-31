package nl.larsmickey.malsegeluiden.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import nl.larsmickey.malsegeluiden.BuildConfig

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "malse_prefs")

enum class SortMode {
    BY_VIDEO,
    BY_SOUND,
}

enum class ThemeMode(val label: String) {
    LIGHT("Licht"),
    DARK("Donker"),
    SYSTEM("Systeem"),
}

data class AppSettings(
    val sortMode: SortMode = SortMode.BY_VIDEO,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val allowOverlap: Boolean = false,
    val autoCollapseSections: Boolean = false,
    val autoCheckUpdates: Boolean = true,
    val remoteCatalogUrl: String = BuildConfig.DEFAULT_REMOTE_CATALOG_URL,
    val updateManifestUrl: String = BuildConfig.DEFAULT_UPDATE_MANIFEST_URL,
    val bundledCatalogVersion: Int = 0,
    val remoteCatalogVersion: Int = 0,
)

class UserPreferences(private val context: Context) {

    private object Keys {
        val SORT_MODE = stringPreferencesKey("sort_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ALLOW_OVERLAP = booleanPreferencesKey("allow_overlap")
        val AUTO_COLLAPSE = booleanPreferencesKey("auto_collapse")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val REMOTE_CATALOG_URL = stringPreferencesKey("remote_catalog_url")
        val UPDATE_MANIFEST_URL = stringPreferencesKey("update_manifest_url")
        val BUNDLED_CATALOG_VERSION = intPreferencesKey("bundled_catalog_version")
        val REMOTE_CATALOG_VERSION = intPreferencesKey("remote_catalog_version")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            sortMode = prefs[Keys.SORT_MODE]?.let { runCatching { SortMode.valueOf(it) }.getOrNull() }
                ?: SortMode.BY_VIDEO,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.LIGHT,
            allowOverlap = prefs[Keys.ALLOW_OVERLAP] ?: false,
            autoCollapseSections = prefs[Keys.AUTO_COLLAPSE] ?: false,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            remoteCatalogUrl = prefs[Keys.REMOTE_CATALOG_URL] ?: BuildConfig.DEFAULT_REMOTE_CATALOG_URL,
            updateManifestUrl = prefs[Keys.UPDATE_MANIFEST_URL] ?: BuildConfig.DEFAULT_UPDATE_MANIFEST_URL,
            bundledCatalogVersion = prefs[Keys.BUNDLED_CATALOG_VERSION] ?: 0,
            remoteCatalogVersion = prefs[Keys.REMOTE_CATALOG_VERSION] ?: 0,
        )
    }

    suspend fun setSortMode(mode: SortMode) {
        context.dataStore.edit { it[Keys.SORT_MODE] = mode.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAllowOverlap(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ALLOW_OVERLAP] = enabled }
    }

    suspend fun setAutoCollapse(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_COLLAPSE] = enabled }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun setRemoteCatalogUrl(url: String) {
        context.dataStore.edit { it[Keys.REMOTE_CATALOG_URL] = url.trim() }
    }

    suspend fun setUpdateManifestUrl(url: String) {
        context.dataStore.edit { it[Keys.UPDATE_MANIFEST_URL] = url.trim() }
    }

    suspend fun setBundledCatalogVersion(version: Int) {
        context.dataStore.edit { it[Keys.BUNDLED_CATALOG_VERSION] = version }
    }

    suspend fun setRemoteCatalogVersion(version: Int) {
        context.dataStore.edit { it[Keys.REMOTE_CATALOG_VERSION] = version }
    }
}
