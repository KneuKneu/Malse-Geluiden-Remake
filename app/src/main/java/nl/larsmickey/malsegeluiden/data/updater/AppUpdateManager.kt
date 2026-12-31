package nl.larsmickey.malsegeluiden.data.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import nl.larsmickey.malsegeluiden.BuildConfig
import nl.larsmickey.malsegeluiden.data.remote.AppUpdateManifest
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val manifest: AppUpdateManifest) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object DisabledInFlavor : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

class AppUpdateManager(
    private val context: Context,
    private val httpClient: OkHttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun checkForUpdate(manifestUrl: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (!BuildConfig.ENABLE_SELF_UPDATER) {
            return@withContext UpdateCheckResult.DisabledInFlavor
        }
        if (manifestUrl.isBlank() || manifestUrl.contains("YOUR_USERNAME")) {
            return@withContext UpdateCheckResult.Error(
                "Stel eerst een geldige App Update URL (version.json) in bij Instellingen."
            )
        }

        try {
            val request = Request.Builder().url(manifestUrl).build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext UpdateCheckResult.Error("Server gaf HTTP ${response.code}")
                }
                val body = response.body?.string()
                    ?: return@withContext UpdateCheckResult.Error("Leeg update-manifest")
                val manifest = json.decodeFromString<AppUpdateManifest>(body)
                if (manifest.versionCode > BuildConfig.VERSION_CODE) {
                    UpdateCheckResult.UpdateAvailable(manifest)
                } else {
                    UpdateCheckResult.UpToDate
                }
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.localizedMessage ?: "Kon niet controleren op updates")
        }
    }

    suspend fun downloadApk(
        apkUrl: String,
        onProgress: (Float) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!BuildConfig.ENABLE_SELF_UPDATER) {
            return@withContext Result.failure(IllegalStateException("In-app updates zijn uitgeschakeld in Play Store build"))
        }
        runCatching {
            val updateDir = File(context.cacheDir, "apk_updates").apply { mkdirs() }
            val apkFile = File(updateDir, "malse_geluiden_update.apk")

            val request = Request.Builder().url(apkUrl).build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Download mislukt (HTTP ${response.code})")
                }
                val body = response.body ?: throw IOException("Lege APK-download")
                val totalBytes = body.contentLength()
                var downloaded = 0L

                body.byteStream().use { input ->
                    apkFile.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0) {
                                onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
            }
            onProgress(1f)
            apkFile
        }
    }

    fun canInstallPackages(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallUnknownAppsSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun launchApkInstaller(apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
