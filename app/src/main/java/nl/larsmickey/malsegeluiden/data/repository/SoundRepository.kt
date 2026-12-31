package nl.larsmickey.malsegeluiden.data.repository

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import nl.larsmickey.malsegeluiden.data.local.AppDatabase
import nl.larsmickey.malsegeluiden.data.local.SoundEntity
import nl.larsmickey.malsegeluiden.data.local.SoundItem
import nl.larsmickey.malsegeluiden.data.local.SourceEntity
import nl.larsmickey.malsegeluiden.data.local.UserPreferences
import nl.larsmickey.malsegeluiden.data.local.VideoEntity
import nl.larsmickey.malsegeluiden.data.remote.CatalogManifest
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException

sealed interface PackSyncResult {
    data class Success(val addedCount: Int, val updatedCount: Int, val catalogVersion: Int) : PackSyncResult
    data class UpToDate(val catalogVersion: Int) : PackSyncResult
    data class Error(val message: String) : PackSyncResult
}

data class PackSyncProgress(
    val downloaded: Int,
    val total: Int,
    val currentTitle: String,
)

class SoundRepository(
    private val context: Context,
    private val database: AppDatabase,
    private val preferences: UserPreferences,
    private val httpClient: OkHttpClient,
) {
    private val dao = database.soundDao()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    val sources: Flow<List<SourceEntity>> = dao.observeSources()
    val allSounds: Flow<List<SoundItem>> = dao.observeAllSounds()

    suspend fun ensureBundledCatalogLoaded() = withContext(Dispatchers.IO) {
        val rawJson = context.assets.open("catalog.json").bufferedReader().use { it.readText() }
        val manifest = json.decodeFromString<CatalogManifest>(rawJson)
        val currentSettings = preferences.settings.first()
        val count = dao.getSoundCount()

        if (count == 0 || manifest.catalogVersion > currentSettings.bundledCatalogVersion) {
            val existingById = dao.getAllSoundEntities().associateBy { it.id }

            dao.upsertSources(manifest.sources.map {
                SourceEntity(id = it.id, title = it.title, url = it.url, folder = it.folder)
            })
            dao.upsertVideos(manifest.videos.map {
                VideoEntity(id = it.id, sourceId = it.sourceId, title = it.title, url = it.url, folder = it.folder)
            })
            dao.upsertSounds(manifest.sounds.map { sound ->
                val existing = existingById[sound.id]
                SoundEntity(
                    id = sound.id,
                    videoId = sound.videoId,
                    sourceId = sound.sourceId,
                    title = sound.title,
                    file = sound.file,
                    sha256 = sound.sha256,
                    sizeBytes = sound.sizeBytes,
                    isFavorite = existing?.isFavorite ?: false,
                    isRemote = false,
                    localPath = null,
                )
            })
            preferences.setBundledCatalogVersion(manifest.catalogVersion)
        }
    }

    suspend fun toggleFavorite(soundId: String, currentlyFavorite: Boolean) {
        dao.setFavorite(soundId, !currentlyFavorite)
    }

    suspend fun setFavorites(soundIds: List<String>, favorite: Boolean) {
        if (soundIds.isNotEmpty()) {
            dao.setFavorites(soundIds, favorite)
        }
    }

    suspend fun checkRemoteCatalogAvailable(catalogUrl: String): Int? = withContext(Dispatchers.IO) {
        if (catalogUrl.isBlank() || catalogUrl.contains("YOUR_USERNAME")) return@withContext null
        runCatching {
            val req = Request.Builder().url(catalogUrl).build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string() ?: return@use null
                val manifest = json.decodeFromString<CatalogManifest>(body)
                val settings = preferences.settings.first()
                val localVersion = maxOf(settings.bundledCatalogVersion, settings.remoteCatalogVersion)
                if (manifest.catalogVersion > localVersion) manifest.catalogVersion else null
            }
        }.getOrNull()
    }

    suspend fun syncRemoteCatalog(
        catalogUrl: String,
        onProgress: (PackSyncProgress) -> Unit = {},
    ): PackSyncResult = withContext(Dispatchers.IO) {
        if (catalogUrl.isBlank() || catalogUrl.contains("YOUR_USERNAME")) {
            return@withContext PackSyncResult.Error(
                "Stel eerst een geldige Remote Catalog URL in bij Instellingen."
            )
        }

        try {
            val req = Request.Builder().url(catalogUrl).build()
            val body = httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext PackSyncResult.Error("Server gaf HTTP ${resp.code}")
                }
                resp.body?.string() ?: return@withContext PackSyncResult.Error("Leeg antwoord van server")
            }

            val manifest = json.decodeFromString<CatalogManifest>(body)
            val existingMap = dao.getAllSoundEntities().associateBy { it.id }

            // Base URL for audio files defaults to `<catalogDir>/sounds/` if baseAudioUrl not provided
            val baseAudioUrl = manifest.baseAudioUrl?.trimEnd('/')
                ?: (catalogUrl.substringBeforeLast('/') + "/sounds")

            val packDir = File(context.filesDir, "sound_packs").apply { mkdirs() }

            // Delta check: find sounds that are either new, or have a different sha256 than local/bundled
            val toDownload = manifest.sounds.filter { remote ->
                val existing = existingMap[remote.id]
                when {
                    existing == null -> true
                    remote.sha256.isNotBlank() && existing.sha256 != remote.sha256 -> true
                    existing.isRemote && (existing.localPath == null || !File(existing.localPath).exists()) -> true
                    else -> false
                }
            }

            if (toDownload.isEmpty()) {
                // Still sync metadata (titles/URLs) cleanly
                dao.upsertSources(manifest.sources.map {
                    SourceEntity(it.id, it.title, it.url, it.folder)
                })
                dao.upsertVideos(manifest.videos.map {
                    VideoEntity(it.id, it.sourceId, it.title, it.url, it.folder)
                })
                preferences.setRemoteCatalogVersion(manifest.catalogVersion)
                return@withContext PackSyncResult.UpToDate(manifest.catalogVersion)
            }

            var added = 0
            var updated = 0
            val syncedEntities = mutableListOf<SoundEntity>()

            toDownload.forEachIndexed { index, remote ->
                onProgress(PackSyncProgress(index, toDownload.size, remote.title))
                val audioUrl = remote.downloadUrl ?: "$baseAudioUrl/${remote.file}"
                val targetFile = File(packDir, remote.file)
                targetFile.parentFile?.mkdirs()

                val audioReq = Request.Builder().url(audioUrl).build()
                httpClient.newCall(audioReq).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IOException("Kon '${remote.title}' niet downloaden (HTTP ${resp.code})")
                    }
                    resp.body?.byteStream()?.use { input ->
                        targetFile.outputStream().use { output -> input.copyTo(output) }
                    } ?: throw IOException("Lege audiostream voor '${remote.title}'")
                }

                val existing = existingMap[remote.id]
                if (existing == null) added++ else updated++

                syncedEntities += SoundEntity(
                    id = remote.id,
                    videoId = remote.videoId,
                    sourceId = remote.sourceId,
                    title = remote.title,
                    file = remote.file,
                    sha256 = remote.sha256,
                    sizeBytes = targetFile.length(),
                    isFavorite = existing?.isFavorite ?: false,
                    isRemote = true,
                    localPath = targetFile.absolutePath,
                )
            }

            onProgress(PackSyncProgress(toDownload.size, toDownload.size, "Opslaan…"))

            dao.upsertSources(manifest.sources.map {
                SourceEntity(it.id, it.title, it.url, it.folder)
            })
            dao.upsertVideos(manifest.videos.map {
                VideoEntity(it.id, it.sourceId, it.title, it.url, it.folder)
            })
            dao.upsertSounds(syncedEntities)
            preferences.setRemoteCatalogVersion(manifest.catalogVersion)

            PackSyncResult.Success(
                addedCount = added,
                updatedCount = updated,
                catalogVersion = manifest.catalogVersion,
            )
        } catch (e: Exception) {
            PackSyncResult.Error(e.localizedMessage ?: "Fout bij synchroniseren van geluidspakketten")
        }
    }
}
