package nl.larsmickey.malsegeluiden.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class CatalogManifest(
    val schemaVersion: Int = 1,
    val catalogVersion: Int = 1,
    val generatedAt: String = "",
    val baseAudioUrl: String? = null,
    val sources: List<CatalogSource> = emptyList(),
    val videos: List<CatalogVideo> = emptyList(),
    val sounds: List<CatalogSound> = emptyList(),
)

@Serializable
data class CatalogSource(
    val id: String,
    val title: String,
    val url: String = "",
    val folder: String,
)

@Serializable
data class CatalogVideo(
    val id: String,
    val sourceId: String,
    val title: String,
    val url: String = "",
    val folder: String,
)

@Serializable
data class CatalogSound(
    val id: String,
    val videoId: String,
    val sourceId: String,
    val title: String,
    val file: String,
    val sha256: String = "",
    val sizeBytes: Long = 0,
    val downloadUrl: String? = null,
)

@Serializable
data class AppUpdateManifest(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val changelog: String = "",
    val mandatory: Boolean = false,
    val releaseDate: String = "",
)
