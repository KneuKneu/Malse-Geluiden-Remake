package nl.larsmickey.malsegeluiden.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import nl.larsmickey.malsegeluiden.BuildConfig
import nl.larsmickey.malsegeluiden.data.local.ThemeMode
import nl.larsmickey.malsegeluiden.data.remote.AppUpdateManifest
import nl.larsmickey.malsegeluiden.ui.MainUiState
import nl.larsmickey.malsegeluiden.ui.MainViewModel
import nl.larsmickey.malsegeluiden.ui.theme.MalseCrimson

@Composable
fun SettingsAndUpdatesScreen(
    uiState: MainUiState,
    viewModel: MainViewModel,
) {
    val settings = uiState.settings
    val updateState = uiState.updateState
    var catalogUrl by remember { mutableStateOf(settings.remoteCatalogUrl) }
    var updateUrl by remember { mutableStateOf(settings.updateManifestUrl) }

    LaunchedEffect(settings.remoteCatalogUrl, settings.updateManifestUrl) {
        catalogUrl = settings.remoteCatalogUrl
        updateUrl = settings.updateManifestUrl
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Remote Sound Packs Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Remote Geluidspakketten",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Download nieuwe geluiden zonder de hele app opnieuw te installeren. Alleen nieuwe of gewijzigde clips worden binnengehaald.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Lokaal pakket: v${maxOf(settings.bundledCatalogVersion, settings.remoteCatalogVersion)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MalseCrimson,
                )

                val syncProgress = updateState.packSyncProgress
                if (updateState.syncingPacks && syncProgress != null) {
                    val fraction = if (syncProgress.total > 0) {
                        syncProgress.downloaded.toFloat() / syncProgress.total.toFloat()
                    } else 0f
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth(),
                        color = MalseCrimson,
                    )
                    Text(
                        text = "${syncProgress.downloaded}/${syncProgress.total}: ${syncProgress.currentTitle}",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }

                Button(
                    onClick = { viewModel.syncRemoteSoundPacks() },
                    enabled = !updateState.syncingPacks,
                    colors = ButtonDefaults.buttonColors(containerColor = MalseCrimson),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (updateState.syncingPacks) "Synchroniseren…" else "Check voor nieuwe geluiden")
                }
            }
        }

        // In-App APK Self-Updater Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "App-Updates",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Huidige versie: v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (BuildConfig.ENABLE_SELF_UPDATER) {
                    Text(
                        text = "Sideload-versie actief: updates worden direct binnen de app gedownload en geïnstalleerd.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Button(
                        onClick = { viewModel.checkAppUpdateManual() },
                        enabled = !updateState.checkingAppUpdate,
                        colors = ButtonDefaults.buttonColors(containerColor = MalseCrimson),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.SystemUpdate, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (updateState.checkingAppUpdate) "Controleren…" else "Check voor app-update")
                    }
                } else {
                    Text(
                        text = "Play Store-versie: app-updates lopen automatisch via de Google Play Store.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                updateState.statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Playback & UI preferences
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Afspeel- & Lijstinstellingen",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Thema",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = { Text(mode.label) },
                            )
                        }
                    }
                }
                HorizontalDivider()

                SettingSwitchRow(
                    title = "Geluiden over elkaar afspelen",
                    subtitle = "Speel meerdere geluiden tegelijk af in plaats van het vorige geluid te stoppen.",
                    checked = settings.allowOverlap,
                    onCheckedChange = viewModel::setAllowOverlap,
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "Auto inklappen",
                    subtitle = "Klap andere video-secties automatisch in wanneer je een sectie opent.",
                    checked = settings.autoCollapseSections,
                    onCheckedChange = viewModel::setAutoCollapse,
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "Automatisch op updates checken",
                    subtitle = "Stuur een melding als er een nieuwe app-versie of nieuw geluidspakket is.",
                    checked = settings.autoCheckUpdates,
                    onCheckedChange = viewModel::setAutoCheckUpdates,
                )
            }
        }

        // Remote URLs Configuration
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Bron-URL's (GitHub / Server)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                OutlinedTextField(
                    value = catalogUrl,
                    onValueChange = { catalogUrl = it },
                    label = { Text("Remote catalog.json URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (BuildConfig.ENABLE_SELF_UPDATER) {
                    OutlinedTextField(
                        value = updateUrl,
                        onValueChange = { updateUrl = it },
                        label = { Text("App version.json URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedButton(
                    onClick = { viewModel.saveRemoteUrls(catalogUrl, updateUrl) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("URL's opslaan")
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun AppUpdateDialog(
    manifest: AppUpdateManifest,
    downloadProgress: Float?,
    onDismiss: () -> Unit,
    onInstallClick: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!manifest.mandatory && downloadProgress == null) onDismiss() },
        title = { Text("Nieuwe versie beschikbaar: v${manifest.versionName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (manifest.releaseDate.isNotBlank()) {
                    Text(
                        text = "Uitgebracht: ${manifest.releaseDate}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = manifest.changelog.ifBlank { "Nieuwe verbeteringen en malse geluiden." },
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (downloadProgress != null) {
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { downloadProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = MalseCrimson,
                    )
                    Text(
                        text = "Downloaden… ${(downloadProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onInstallClick,
                enabled = downloadProgress == null,
                colors = ButtonDefaults.buttonColors(containerColor = MalseCrimson),
            ) {
                Text(if (downloadProgress != null) "Bezig…" else "Update nu")
            }
        },
        dismissButton = {
            if (!manifest.mandatory && downloadProgress == null) {
                TextButton(onClick = onDismiss) {
                    Text("Later")
                }
            }
        },
    )
}

@Composable
fun FaqScreen() {
    val items = listOf(
        "Hoe speel ik geluiden af?" to
            "Gewoon op het geluid (of de rode Play-knop) tikken. Tik nogmaals om te stoppen, of schakel 'Geluiden over elkaar afspelen' in bij Instellingen.",
        "Hoe werken swipen en favorieten?" to
            "Swipe naar rechts op een geluid om het als favoriet te markeren (of te verwijderen). Swipe naar links om het geluid direct te delen naar WhatsApp, Telegram of andere apps.",
        "Hoe stel ik een geluid in als ringtone of notificatie?" to
            "Tik op de drie puntjes naast een geluid en kies 'Instellen als ringtone' of 'Instellen als notificatie'. Android vraagt eenmalig toestemming om systeeminstellingen te wijzigen.",
        "Hoe voeg ik zelf nieuwe geluiden toe?" to
            "Gebruik het meegeleverde Python-script (tools/add_sound_pack.py) om clips te comprimeren naar AAC (.m4a) en upload ze naar je GitHub-repo. In de app tik je daarna op 'Check voor nieuwe geluiden'.",
        "Waarom kan de app zichzelf updaten zonder Play Store?" to
            "De sideload-versie controleert een version.json bestand (bijv. op GitHub Releases), downloadt de nieuwe APK en opent het Android-installatiescherm. De Play Store-versie laat dit bewust weg.",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items.forEach { (q, a) ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = q,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MalseCrimson,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(text = a, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
fun AboutScreen(
    totalSounds: Int,
    onCheckUpdates: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MalseCrimson),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Malse Geluiden v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Fijne geluiden voor je oorschelp",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Package: ${BuildConfig.APPLICATION_ID} • $totalSounds geluiden geladen",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Changelog", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("v3.0.2 — In-app update test & Changelog", fontWeight = FontWeight.SemiBold)
                Text(
                    text = "• Changelog uitgebreid met volledige versiegeschiedenis\n" +
                        "• In-app update-test release via GitHub Releases",
                    style = MaterialTheme.typography.bodySmall,
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("v3.0.1 — WhatsApp padding, Thema & Auto Inklappen", fontWeight = FontWeight.SemiBold)
                Text(
                    text = "• 0.5s padding toegevoegd aan alle 520 geluiden zodat WhatsApp niets afkapt\n" +
                        "• Thema-keuze toegevoegd (Licht / Donker / Systeem, standaard Licht)\n" +
                        "• Auto Inklappen gerepareerd (accordion-modus)\n" +
                        "• Gekoppeld aan KneuKneu/Malse-Geluiden-Remake",
                    style = MaterialTheme.typography.bodySmall,
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("v3.0.0 — Volledige herbouw (Kotlin + Jetpack Compose)", fontWeight = FontWeight.SemiBold)
                Text(
                    text = "• Alle 520 originele Kud & Lekker Spelen geluiden gecomprimeerd en genormaliseerd (AAC .m4a)\n" +
                        "• Modern Material 3 ontwerp met swipen, favorieten en bulk-selectie\n" +
                        "• Delen, opslaan (MediaStore) en ringtone/notificatie compatibel met Android 14/15+\n" +
                        "• Remote geluidspakketten met delta-sync (voeg geluiden toe zonder app-update)\n" +
                        "• In-app APK updater met meldingen (sideload-build) & Play Store-build ondersteuning\n" +
                        "• Geen advertenties",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        Button(
            onClick = onCheckUpdates,
            colors = ButtonDefaults.buttonColors(containerColor = MalseCrimson),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Ga naar Updates & Geluidspakketten")
        }
    }
}
