package nl.larsmickey.malsegeluiden.audio

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.FileProvider
import nl.larsmickey.malsegeluiden.data.local.SoundItem
import java.io.File
import java.io.InputStream

enum class RingtoneKind(val managerType: Int, val label: String) {
    RINGTONE(RingtoneManager.TYPE_RINGTONE, "ringtone"),
    NOTIFICATION(RingtoneManager.TYPE_NOTIFICATION, "notificatie"),
}

sealed interface SoundActionResult {
    data class Success(val message: String) : SoundActionResult
    data class NeedsWriteSettingsPermission(val message: String) : SoundActionResult
    data class Error(val message: String) : SoundActionResult
}

object SoundActionsHelper {

    private fun openSoundStream(context: Context, sound: SoundItem): InputStream {
        val local = sound.localPath?.let(::File)
        return if (local != null && local.exists()) {
            local.inputStream()
        } else {
            context.assets.open("sounds/${sound.file}")
        }
    }

    private fun mimeTypeFor(fileName: String): String = when {
        fileName.endsWith(".mp3", ignoreCase = true) -> "audio/mpeg"
        fileName.endsWith(".ogg", ignoreCase = true) -> "audio/ogg"
        else -> "audio/mp4"
    }

    private fun extensionFor(fileName: String): String =
        fileName.substringAfterLast('.', "m4a").lowercase()

    private fun sanitizeFileName(title: String, ext: String): String {
        val clean = title.replace(Regex("[^a-zA-Z0-9\\s\\-_]"), "")
            .trim()
            .replace(Regex("\\s+"), "_")
            .take(50)
            .ifBlank { "mals_geluid" }
        return "$clean.$ext"
    }

    fun shareSound(context: Context, sound: SoundItem): SoundActionResult {
        return try {
            val ext = extensionFor(sound.file)
            val shareDir = File(context.cacheDir, "shared_sounds").apply { mkdirs() }
            val outFile = File(shareDir, sanitizeFileName(sound.title, ext))
            openSoundStream(context, sound).use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeTypeFor(sound.file)
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TITLE, sound.title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Deel '${sound.title}'")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            SoundActionResult.Success("Delen geopend")
        } catch (e: Exception) {
            SoundActionResult.Error("Kon geluid niet delen: ${e.localizedMessage}")
        }
    }

    fun saveSoundToDevice(context: Context, sound: SoundItem): SoundActionResult {
        return try {
            val ext = extensionFor(sound.file)
            val fileName = sanitizeFileName(sound.title, ext)
            val mime = mimeTypeFor(sound.file)

            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.TITLE, sound.title)
                put(MediaStore.Audio.Media.ARTIST, sound.sourceTitle)
                put(MediaStore.Audio.Media.ALBUM, sound.videoTitle)
                put(MediaStore.Audio.Media.MIME_TYPE, mime)
                put(MediaStore.Audio.Media.IS_MUSIC, true)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/Malse Geluiden")
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                ?: return SoundActionResult.Error("Kon bestand niet aanmaken in MediaStore")

            resolver.openOutputStream(uri)?.use { out ->
                openSoundStream(context, sound).use { input -> input.copyTo(out) }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }

            SoundActionResult.Success("${sound.title} - succesvol opgeslagen in Muziek/Malse Geluiden")
        } catch (e: Exception) {
            SoundActionResult.Error("Opslaan mislukt: ${e.localizedMessage}")
        }
    }

    fun setAsRingtoneOrNotification(
        context: Context,
        sound: SoundItem,
        kind: RingtoneKind,
    ): SoundActionResult {
        if (!Settings.System.canWrite(context)) {
            return SoundActionResult.NeedsWriteSettingsPermission(
                "Om een ${kind.label} in te stellen is toegang tot systeeminstellingen vereist."
            )
        }
        return try {
            val ext = extensionFor(sound.file)
            val fileName = sanitizeFileName(sound.title, ext)
            val mime = mimeTypeFor(sound.file)
            val targetDir = if (kind == RingtoneKind.RINGTONE) {
                Environment.DIRECTORY_RINGTONES
            } else {
                Environment.DIRECTORY_NOTIFICATIONS
            }

            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.TITLE, sound.title)
                put(MediaStore.Audio.Media.ARTIST, sound.sourceTitle)
                put(MediaStore.Audio.Media.MIME_TYPE, mime)
                put(MediaStore.Audio.Media.IS_RINGTONE, kind == RingtoneKind.RINGTONE)
                put(MediaStore.Audio.Media.IS_NOTIFICATION, kind == RingtoneKind.NOTIFICATION)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Audio.Media.RELATIVE_PATH, "$targetDir/Malse Geluiden")
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                ?: return SoundActionResult.Error("Kon ${kind.label} niet opslaan")

            resolver.openOutputStream(uri)?.use { out ->
                openSoundStream(context, sound).use { input -> input.copyTo(out) }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }

            RingtoneManager.setActualDefaultRingtoneUri(context, kind.managerType, uri)
            SoundActionResult.Success("${sound.title} - ingesteld als ${kind.label}")
        } catch (e: Exception) {
            SoundActionResult.Error("Instellen als ${kind.label} mislukt: ${e.localizedMessage}")
        }
    }

    fun openWriteSettingsPermission(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openYouTubeVideo(context: Context, url: String) {
        if (url.isBlank()) return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
