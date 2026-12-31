package nl.larsmickey.malsegeluiden

import android.app.Application
import nl.larsmickey.malsegeluiden.audio.SoundPlayerManager
import nl.larsmickey.malsegeluiden.data.local.AppDatabase
import nl.larsmickey.malsegeluiden.data.local.UserPreferences
import nl.larsmickey.malsegeluiden.data.repository.SoundRepository
import nl.larsmickey.malsegeluiden.data.updater.AppUpdateManager
import nl.larsmickey.malsegeluiden.data.updater.UpdateCheckWorker
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class MalseApp : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var userPreferences: UserPreferences
        private set

    lateinit var httpClient: OkHttpClient
        private set

    lateinit var soundRepository: SoundRepository
        private set

    lateinit var updateManager: AppUpdateManager
        private set

    lateinit var soundPlayer: SoundPlayerManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        userPreferences = UserPreferences(this)
        httpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
        soundRepository = SoundRepository(this, database, userPreferences, httpClient)
        updateManager = AppUpdateManager(this, httpClient)
        soundPlayer = SoundPlayerManager(this)

        UpdateCheckWorker.ensureChannel(this)
        UpdateCheckWorker.schedule(this)
    }
}
