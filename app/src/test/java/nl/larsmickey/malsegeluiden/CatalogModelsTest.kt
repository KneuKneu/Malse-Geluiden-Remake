package nl.larsmickey.malsegeluiden

import kotlinx.serialization.json.Json
import nl.larsmickey.malsegeluiden.data.remote.AppUpdateManifest
import nl.larsmickey.malsegeluiden.data.remote.CatalogManifest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CatalogModelsTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parsesCatalogManifest() {
        val raw = """
            {
              "schemaVersion": 1,
              "catalogVersion": 2,
              "sources": [{"id": "kud", "title": "Kud", "url": "https://youtube.com", "folder": "kud"}],
              "videos": [{"id": "kud/aandacht", "sourceId": "kud", "title": "Aandacht", "url": "https://youtu.be/1", "folder": "aandacht"}],
              "sounds": [{"id": "kud/aandacht/aandacht", "videoId": "kud/aandacht", "sourceId": "kud", "title": "Aandacht", "file": "kud/aandacht/aandacht.m4a", "sha256": "abc123", "sizeBytes": 12345}]
            }
        """.trimIndent()
        val manifest = json.decodeFromString<CatalogManifest>(raw)
        assertEquals(2, manifest.catalogVersion)
        assertEquals(1, manifest.sources.size)
        assertEquals(1, manifest.videos.size)
        assertEquals("Aandacht", manifest.sounds.first().title)
    }

    @Test
    fun parsesAppUpdateManifest() {
        val raw = """
            {
              "versionCode": 301,
              "versionName": "3.0.1",
              "apkUrl": "https://example.com/app.apk",
              "changelog": "Nieuwe geluiden",
              "mandatory": false
            }
        """.trimIndent()
        val update = json.decodeFromString<AppUpdateManifest>(raw)
        assertEquals(301, update.versionCode)
        assertEquals("3.0.1", update.versionName)
        assertFalse(update.mandatory)
    }
}
