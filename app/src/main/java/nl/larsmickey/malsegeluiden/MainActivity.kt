package nl.larsmickey.malsegeluiden

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.larsmickey.malsegeluiden.audio.SoundActionsHelper
import nl.larsmickey.malsegeluiden.data.local.ThemeMode
import nl.larsmickey.malsegeluiden.data.updater.UpdateCheckWorker
import nl.larsmickey.malsegeluiden.ui.AppDestination
import nl.larsmickey.malsegeluiden.ui.MainViewModel
import nl.larsmickey.malsegeluiden.ui.screens.MalseGeluidenRoot
import nl.larsmickey.malsegeluiden.ui.theme.MalseCrimson
import nl.larsmickey.malsegeluiden.ui.theme.MalseGeluidenTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* User choice respected */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (intent?.getBooleanExtra(UpdateCheckWorker.EXTRA_OPEN_UPDATES, false) == true) {
            viewModel.navigateTo(AppDestination.SettingsAndUpdates)
        }

        requestNotificationPermissionIfNeeded()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (uiState.settings.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            MalseGeluidenTheme(darkTheme = darkTheme) {
                var writeSettingsMessage by remember { mutableStateOf<String?>(null) }
                var showInstallPermissionDialog by remember { mutableStateOf(false) }

                MalseGeluidenRoot(
                    uiState = uiState,
                    viewModel = viewModel,
                    onRequestWriteSettings = { msg -> writeSettingsMessage = msg },
                    onRequestInstallUnknownApps = { showInstallPermissionDialog = true },
                )

                writeSettingsMessage?.let { msg ->
                    AlertDialog(
                        onDismissRequest = { writeSettingsMessage = null },
                        title = { Text("Rechten vereist") },
                        text = { Text(msg) },
                        confirmButton = {
                            Button(
                                onClick = {
                                    writeSettingsMessage = null
                                    SoundActionsHelper.openWriteSettingsPermission(this@MainActivity)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MalseCrimson),
                            ) {
                                Text("Ok, vooruit")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { writeSettingsMessage = null }) {
                                Text("Stik erin")
                            }
                        },
                    )
                }

                if (showInstallPermissionDialog) {
                    AlertDialog(
                        onDismissRequest = { showInstallPermissionDialog = false },
                        title = { Text("Onbekende apps installeren") },
                        text = {
                            Text("Sta eenmalig toe dat Malse Geluiden updates mag installeren, en tik daarna opnieuw op 'Update nu'.")
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showInstallPermissionDialog = false
                                    (application as MalseApp).updateManager.openInstallUnknownAppsSettings()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MalseCrimson),
                            ) {
                                Text("Instellingen openen")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showInstallPermissionDialog = false }) {
                                Text("Annuleren")
                            }
                        },
                    )
                }
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
