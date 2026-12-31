# Malse Geluiden Remake (`nl.larsmickey.malsegeluiden`)

Moderne herbouw van de klassieke **Malse Geluiden** soundboard-app (Kotlin + Jetpack Compose + Material 3) met alle 520 originele **Kud** & **Lekker Spelen** geluiden, AAC-compressie met WhatsApp-padding, remote geluidspakketten en in-app APK-updates.

## Belangrijkste features
- **520 geoptimaliseerde geluiden:** Gecomprimeerd naar AAC `.m4a` (64 kbps mono, stilte aan het begin getrimd, `-16 LUFS` genormaliseerd, en **0.5s padding** aan het einde zodat WhatsApp niets afkapt) — **48% kleiner** (24.09 MB → 12.52 MB).
- **Moderne UI (Material 3):** Origineel `#E81C4F` kleurenschema, Thema-keuze (**Licht / Donker / Systeem**, standaard Licht), inklapbare video-secties met sticky headers, **Auto Inklappen** (accordion-modus), live zoeken, sorteren op video of geluid, favorieten, bulk-selectie en draaiende Play/Stop-knop.
- **Swipen & Acties:** Swipe naar rechts = Favoriet (met Ongedaan maken), Swipe naar links = Delen naar WhatsApp/Telegram. Via het menu: Opslaan (`MediaStore`), Instellen als Ringtone/Notificatie en bronvideo op YouTube openen.
- **Remote Geluidspakketten (delta-sync):** Voeg nieuwe bronnen, video's en geluiden toe via `remote-packs/catalog.json` op GitHub zonder een APK-update.
- **Twee build-flavors:**
  - `sideload`: Inclusief in-app APK self-updater (`remote-packs/version.json` + achtergrondmeldingen via `WorkManager`).
  - `playstore`: Zonder `REQUEST_INSTALL_PACKAGES` permissie, geschikt voor de Google Play Store.

---

## GitHub Repo Setup (`KneuKneu/Malse-Geluiden-Remake`)

De app is vooraf geconfigureerd op:
- **Remote Catalog:** `https://raw.githubusercontent.com/KneuKneu/Malse-Geluiden-Remake/main/remote-packs/catalog.json`
- **APK Update Manifest:** `https://raw.githubusercontent.com/KneuKneu/Malse-Geluiden-Remake/main/remote-packs/version.json`

### 1. Nieuwe geluiden toevoegen (zonder app-update)
Zet je nieuwe `.mp3`/`.wav`/`.m4a` bestanden in een mapje en draai:
```powershell
python tools/add_sound_pack.py `
  --catalog remote-packs/catalog.json `
  --sounds-root remote-packs/sounds `
  --source-id eigen `
  --source-title "Eigen Geluiden" `
  --video-folder mijn_pack `
  --video-title "Mijn Nieuwe Pack" `
  --video-url "https://youtu.be/..." `
  --input-dir ./mijn_nieuwe_clips
```
Commit & push `remote-packs/` naar `main`. Gebruikers krijgen automatisch een melding (of tikken op **Check voor nieuwe geluiden**) en alleen de nieuwe clips worden gedownload!

### 2. Nieuwe App-Versie uitbrengen (In-App Update)
1. Verhoog `versionCode` en `versionName` in `app/build.gradle.kts`.
2. Werk `remote-packs/version.json` bij met dezelfde `versionCode`, `versionName`, `changelog` en `apkUrl` (bijv. `.../releases/download/v3.0.2/malse-geluiden-sideload-release.apk`).
3. Commit, push naar `main`, en push een git tag (bijv. `git tag v3.0.2 && git push origin v3.0.2`).
4. **GitHub Actions** (`.github/workflows/release.yml`) bouwt automatisch beide APKs en maakt een GitHub Release aan.

> **Tip voor vaste Release Keystore:** Voeg in GitHub Repo → *Settings → Secrets and variables → Actions* de 4 secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` en `KEY_PASSWORD` toe. Dan worden alle releases met dezelfde vaste sleutel gesigned zodat in-app updates altijd zonder herinstallatie werken.

## Lokaal bouwen
```powershell
.\gradlew.bat testSideloadDebugUnitTest
.\gradlew.bat assembleSideloadRelease assemblePlaystoreRelease
```
