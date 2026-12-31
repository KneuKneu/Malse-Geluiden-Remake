package nl.larsmickey.malsegeluiden.data.updater

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import nl.larsmickey.malsegeluiden.MainActivity
import nl.larsmickey.malsegeluiden.MalseApp
import nl.larsmickey.malsegeluiden.R
import java.util.concurrent.TimeUnit

class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? MalseApp ?: return Result.success()
        val settings = app.userPreferences.settings.first()
        if (!settings.autoCheckUpdates) return Result.success()

        // 1. Check APK update (only active in sideload flavor)
        when (val update = app.updateManager.checkForUpdate(settings.updateManifestUrl)) {
            is UpdateCheckResult.UpdateAvailable -> {
                showUpdateNotification(
                    id = NOTIF_APP_UPDATE,
                    title = "Nieuwe versie beschikbaar: v${update.manifest.versionName}",
                    text = "Tik om Malse Geluiden direct in de app bij te werken.",
                )
            }
            else -> Unit
        }

        // 2. Check remote sound pack updates
        val newCatalogVersion = app.soundRepository.checkRemoteCatalogAvailable(settings.remoteCatalogUrl)
        if (newCatalogVersion != null) {
            showUpdateNotification(
                id = NOTIF_PACK_UPDATE,
                title = "Nieuwe malse geluiden beschikbaar!",
                text = "Geluidspakket v$newCatalogVersion staat klaar. Tik om te synchroniseren.",
            )
        }

        return Result.success()
    }

    private fun showUpdateNotification(id: Int, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(applicationContext)

        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATES, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(id, notification)
    }

    companion object {
        const val CHANNEL_ID = "malse_updates"
        const val EXTRA_OPEN_UPDATES = "open_updates"
        private const val WORK_NAME = "malse_periodic_update_check"
        private const val NOTIF_APP_UPDATE = 1001
        private const val NOTIF_PACK_UPDATE = 1002

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "App- en geluiden-updates",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Meldingen wanneer een nieuwe app-versie of nieuwe geluidspakketten beschikbaar zijn."
                }
                val mgr = context.getSystemService(NotificationManager::class.java)
                mgr?.createNotificationChannel(channel)
            }
        }

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(24, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
