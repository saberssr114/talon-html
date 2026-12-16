<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/banner-dark.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/assets/banner-light.png">
    <img alt="TALON — offline encrypted vault for Android" src="docs/assets/banner-dark.png" width="100%">
  </picture>
</p>

<p align="center">
  <img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white">
  <img alt="Kotlin 2.0.20" src="https://img.shields.io/badge/Kotlin-2.0.20-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white">
  <img alt="Material 3" src="https://img.shields.io/badge/Material%203-6750A4?style=for-the-badge&logo=materialdesign&logoColor=white">
  <img alt="Version 1.1.0" src="https://img.shields.io/badge/version-1.1.0-FF3B4D?style=for-the-badge">
  <img alt="AES-256-GCM" src="https://img.shields.io/badge/AES--256--GCM-0EA5E9?style=for-the-badge&logo=letsencrypt&logoColor=white">
  <img alt="No system permissions" src="https://img.shields.io/badge/permissions-none-22C55E?style=for-the-badge&logo=shield&logoColor=white">
</p>

<h3 align="center">Your files. Encrypted. On your device.</h3>

<p align="center">
  A native Android vault for photos, videos, audio, PDFs, text and any other file.<br>
  <strong>No account. No cloud. No network permission.</strong>
</p>

## Download

<p align="center">
  <a href="../dist/setup.apk" download>
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/assets/download-android-dark.png">
      <source media="(prefers-color-scheme: light)" srcset="docs/assets/download-android-light.png">
      <img alt="Download TALON for Android — setup.apk, 2.7 MB, Android 10+" src="docs/assets/download-android-dark.png" width="48%">
    </picture>
  </a>
  <a href="../dist/TalonSetup.exe" download>
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/assets/download-windows-dark.png">
      <source media="(prefers-color-scheme: light)" srcset="docs/assets/download-windows-light.png">
      <img alt="Download TALON for Windows — TalonSetup.exe, 46.9 MB, Windows 10/11" src="docs/assets/download-windows-dark.png" width="48%">
    </picture>
  </a>
</p>

<p align="center">
  <strong>Android 10+</strong> — sideload <code>setup.apk</code> (allow install from this source). &nbsp;·&nbsp;
  <strong>Windows 10/11</strong> — run <code>TalonSetup.exe</code> (per-user, no admin).
</p>

---

## About TALON

TALON is a local-first Android app built with **Kotlin + Jetpack Compose + Material 3**. It keeps
private files inside an encrypted, app-private vault instead of a gallery or cloud drive. The UI is
fast and native, the storage is offline by design, and the only way in is a 6-digit PIN or a
one-time recovery code.

It is a from-scratch native rewrite of the original TALON private-vault concept: same red-on-black
identity, same offline promise, no WebView and no telemetry.

## What it can do

| | | |
| :--: | :--: | :--: |
| 🔐 **PIN + recovery**<br>6-digit unlock, one-time recovery code, 5-attempt / 30-second lockout. | 🗂️ **Any file type**<br>Images, video, audio, PDF, text, JSON, CSV, ZIP and arbitrary documents. | 🎬 **Built-in viewer**<br>Image zoom, video, audio player, PDF first page, text and a safe fallback. |
| 🛡️ **AES-256-GCM**<br>Random master key, encrypted index, encrypted blobs — all on-device. | 📥 **SAF import / export**<br>Pick files and save copies with the system picker; no storage permission. | 📤 **Share a copy**<br>Share a decrypted copy through a non-exported FileProvider. |
| 🔎 **Search + filters**<br>Find by name or MIME, filter images, videos, docs, audio and other. | 🌗 **Themes + languages**<br>Dark, light, system; English, العربية (RTL), Русский, Français. | 🔒 **Auto-lock + privacy**<br>Locks on background, wipes decrypted cache, blocks screenshots. |

Plus: rename, delete, vault statistics, storage/cache controls, a recovery-code copy button, loading
skeletons, clear error states with retry, and a "lock now" action everywhere.

## See it in action

<p align="center">
  <img src="docs/assets/demo.gif" alt="TALON demo: PIN lock, themes and languages" width="86%">
</p>

## Themes & brand

<p align="center">
  <img src="docs/assets/themes.png" alt="TALON dark and light themes" width="100%">
</p>

<p align="center">
  <img src="docs/assets/palette.png" alt="TALON brand palette" width="86%">
</p>

| Theme | What it does |
| :-- | :-- |
| 🌗 **System** | Follows the Android dark/light setting automatically. |
| 🌙 **Dark** | OLED-friendly `#07080C` background with the signature `#FF3B4D` accent. |
| ☀️ **Light** | Clean `#F7F8FA` surfaces with a deeper `#D91F33` accent for contrast. |

The brand style is deliberately flat: solid surfaces, thin outlines, no glows or gradients. Red is
used only for the primary action, selected chips, the lock/FAB and security highlights.

## Languages

| | Language | Code | Layout |
| :--: | :-- | :--: | :-- |
| <img src="docs/assets/flag-en.png" width="26" alt="English"> | **English** | `en` | LTR |
| <img src="docs/assets/flag-ar.png" width="26" alt="Arabic"> | **العربية** (Arabic) | `ar` | **RTL** |
| <img src="docs/assets/flag-ru.png" width="26" alt="Russian"> | **Русский** (Russian) | `ru` | LTR |
| <img src="docs/assets/flag-fr.png" width="26" alt="French"> | **Français** (French) | `fr` | LTR |

Switching language is instant and persists across launches. Arabic flips the entire Compose layout
direction to RTL without restarting the app.

## Security at a glance

- 🔑 A random **256-bit master key** encrypts every file and the vault index.
- 🧂 The master key is wrapped with **PBKDF2-HMAC-SHA256** (120,000 iterations, random salt) from
  the PIN and from the recovery code. Neither secret is ever stored.
- 🧱 Each blob is `IV(12) ‖ AES-256-GCM ciphertext ‖ tag(16)`; the index itself is AES-GCM encrypted.
- ⏳ **5 wrong attempts → 30-second lockout**; recovery rotates the recovery code and lets you set a
  new PIN.
- 🚪 Going to the background locks the vault, zeroes the in-memory key and deletes decrypted previews
  (SAF pickers and the share chooser are excluded so they can finish).
- 🖼️ `FLAG_SECURE` blocks screenshots and recents thumbnails; `allowBackup=false` plus data-extraction
  rules exclude the vault from cloud backup and device transfer.
- 🌐 **No INTERNET permission** and no network code. Import/export uses per-document SAF grants;
  sharing uses a non-exported `FileProvider`. No analytics, ads or accounts.

## Screens

| Screen | What it does |
| :-- | :-- |
| 🚀 **Splash** | Animated brand mark, then routes to onboarding, setup or unlock. |
| 👋 **Onboarding** | Three swipeable pages: encryption, PIN protection, offline operation. |
| 🔢 **Setup PIN** | Choose + confirm a 6-digit PIN, then save the one-time recovery code. |
| 🔓 **Unlock** | PIN pad with 3 + 3 boxes, attempt errors, lockout countdown and recovery flow. |
| 🏠 **Home** | Offline/AES badge, file count and encrypted-size tiles, search, filters, file list, skeletons, error/empty states, add-files FAB, per-file actions. |
| 👁️ **Viewer** | Image pinch/double-tap zoom, video player, audio player with seek, PDF first page, text preview and an export fallback. |
| ⚙️ **Settings** | Change PIN, lock now, theme, language, vault/cache sizes, clear cache and about. |
| 🔁 **Change PIN** | Verify the old PIN and re-wrap the master key with the new one. |

## Build & install

One command builds, signs, verifies and publishes the release APK:

```powershell
powershell -ExecutionPolicy Bypass -File F:\bm-build\android-compose\build-apk.ps1
```

**Signed APK:** `F:\bm-build\dist\setup.apk`  
**Play bundle:** `F:\bm-build\dist\setup.aab` (use `-Bundle`)

Install on a USB-debugging device:

```powershell
& 'F:\bm-build\tools\android-sdk\platform-tools\adb.exe' install -r F:\bm-build\dist\setup.apk
```

<details>
<summary><strong>Manual Gradle commands, signing and low-memory notes</strong></summary>

```powershell
$env:JAVA_HOME        = 'F:\bm-build\tools\jdk\jdk-17.0.21.1+2'
$env:ANDROID_HOME     = 'F:\bm-build\tools\android-sdk'
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:GRADLE_USER_HOME = 'F:\bm-build\tools\gradle-home'

cd F:\bm-build\android-compose
F:\bm-build\tools\gradle-8.7\bin\gradle.bat --no-daemon assembleRelease
F:\bm-build\tools\gradle-8.7\bin\gradle.bat --no-daemon bundleRelease
```

Release signing is read from `keystore.properties`:

```properties
storeFile=../android/build/talon.jks
storePassword=talon-build-2026
keyAlias=talon
keyPassword=talon-build-2026
```

The APK is signed with **APK Signature Scheme v3** (minSdk 29 / Android 10+). The certificate is the
existing TALON release key, so the APK updates an installed `com.talon.vault` signed with the same key.

This build machine has limited RAM, so `gradle.properties` runs tasks sequentially with two workers
and `android.lint.checkReleaseBuilds = false` for release. Release lint previously crashed the Gradle
daemon with a native OOM while running next to R8; it had already reported “No issues found”. Run
`gradle lintRelease` manually on a larger machine if you need a fresh lint pass.

</details>

## Verified release

| Check | Result |
| :-- | :-- |
| Build | `BUILD SUCCESSFUL` — `assembleRelease` + R8 minify + resource shrinking |
| APK | `F:\bm-build\dist\setup.apk` · 2,708,553 bytes · SHA-256 `EBC0DEFD…1C52F7` |
| Signature | `apksigner verify` passes; APK Signature Scheme **v3**, RSA 2048, 1 signer |
| Certificate | `CN=Talon, OU=Talon, O=Talon, L=Local, ST=Local, C=US` |
| Cert SHA-256 | `9bab2469c15c0ca20d46db18966cad5871e616999dd8714fbb58bdea2b36f2ed` |
| Package | `com.talon.vault` · versionCode `2` · versionName `1.1.0` · minSdk `29` · targetSdk `34` |
| Launcher | `com.talon.vault.MainActivity` · application `com.talon.vault.TalonApp` |
| Permissions | No system permissions; only AndroidX's signature-level `…DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` self permission |
| Hardening | `allowBackup=false`, `fullBackupContent=false`, `dataExtractionRules` set, `usesCleartextTraffic=false` |
| Alignment | `zipalign -c -p 4` passes |
| AAB | `F:\bm-build\dist\setup.aab` · 3,458,871 bytes · `jarsigner -verify` exit 0, `CN=Talon` |

> **Runtime testing:** the project was built in a terminal-only environment without a device or
> emulator. Verification above is static (build, signature, manifest, badging, alignment). Recommended
> on-device smoke test: setup + recovery, add/open each media kind, share/export, change PIN, Arabic
> RTL switch, and background auto-lock.

## Project structure

<details>
<summary><strong>Show the source tree</strong></summary>

```text
android-compose/
├─ settings.gradle.kts
├─ build.gradle.kts              AGP 8.5.2 · Kotlin 2.0.20 · Compose compiler
├─ gradle.properties             AndroidX, caching, conservative JVM settings
├─ keystore.properties           Release signing (keep out of version control)
├─ local.properties              SDK path
├─ build-apk.ps1                 Build + sign + verify + publish to dist/
├─ README.md
├─ docs/
│  ├─ make_assets.py             Generates the README banners, themes, flags and GIF
│  └─ assets/                    Local README images (no external hosting)
└─ app/
   ├─ build.gradle.kts           SDK levels, signing, R8, dependencies
   ├─ proguard-rules.pro
   └─ src/main/
      ├─ AndroidManifest.xml     No system permissions; FileProvider; allowBackup=false
      ├─ res/                    Logo, launcher icons, strings, themes, XML rules
      └─ java/com/talon/vault/
         ├─ TalonApp.kt          Application + manual DI container
         ├─ MainActivity.kt      Edge-to-edge host, FLAG_SECURE, SAF, share, auto-lock
         ├─ core/
         │  ├─ crypto/           PBKDF2, AES-256-GCM, recovery code
         │  ├─ i18n/             en / ar / ru / fr tables + formatting
         │  └─ util/             Byte, date and MIME helpers
         ├─ domain/
         │  ├─ model/            VaultItem, stats, errors, language, theme
         │  └─ repository/       VaultRepository contract
         ├─ data/
         │  ├─ prefs/            Non-sensitive settings only
         │  └─ vault/            Encrypted config, index and blobs
         └─ ui/
            ├─ AppViewModel.kt   Single state holder (routes, flows, epoch locking)
            ├─ TalonRoot.kt      Theme, RTL direction, routes, snackbar
            ├─ Dialogs.kt        Recovery-code and import-progress dialogs
            ├─ theme/            Brand palette + Material 3 schemes
            ├─ components/       Logo, PIN boxes, keypad, skeletons, pills
            └─ screens/          Splash, onboarding, setup, unlock, home, viewer, settings, change PIN
```

</details>

## Tech

**Kotlin 2.0.20** · **Jetpack Compose BOM 2024.09.03** · **Material 3** · **AGP 8.5.2** ·
**Gradle 8.7** · **JDK 17** · **minSdk 29** · **target/compileSdk 34** · single Activity ·
manual DI (`AppContainer`) · StateFlow + coroutines · R8 minified release.

---

<p align="center">
  <img src="docs/assets/logo-mark.png" width="46" alt="TALON logo"><br>
  <sub><strong>TALON</strong> — built with Kotlin, Compose and zero network calls.</sub>
</p>
