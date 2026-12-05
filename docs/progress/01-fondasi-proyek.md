# Tahap 1 — Fondasi Proyek

Status: `./gradlew assembleDebug testDebugUnitTest` → **BUILD SUCCESSFUL** (5 Des 2026).

## Ringkasan
- Paket/namespace/applicationId diganti dari paket template bawaan Android Studio ke `com.udarasa.app` (sesuai CLAUDE.md).
- `gradle/libs.versions.toml` & `app/build.gradle.kts` dirapikan; semua dependensi stack dipasang (Compose, Room+KSP, Retrofit+kotlinx.serialization, DataStore, WorkManager, Location, splashscreen) + test (junit4, coroutines-test).
- Kotlin bawaan AGP 9 dinaikkan dari KGP 2.2.10 ke 2.4.21 lewat `buildscript { classpath(libs.kotlin.gradle.plugin) }` di root, karena `kotlinx-serialization-json` 1.13.0 dikompilasi dengan Kotlin 2.4.
- Manifest: izin `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_COARSE_LOCATION`, `POST_NOTIFICATIONS`; `android:name=".UdarasaApplication"`; activity memakai `Theme.Udarasa.Starting`.
- `UdarasaApplication` (memegang `AppContainer`), `di/AppContainer` (kerangka, properti `by lazy` menyusul).
- `ui/theme` sesuai DESIGN.md §1–3: `Color.kt` (ColorScheme light/dark, `UdarasaColors`, `LocalUdarasaColors`), `Type.kt` (`PlusJakartaSans`), `Shape.kt`, `Theme.kt` (`UdarasaTheme`, `dynamicColor = false`, `UdarasaTheme.colors`).
- Splash `core-splashscreen` (latar `#0E7C86`, glyph Air putih) dan adaptive icon (latar `#0E7C86`, foreground/monochrome glyph Material Rounded `Air`).
- Font `res/font/*.ttf.ttf` diganti nama ke `*.ttf` (ekstensi ganda membuat nama resource tidak valid).
- Semua paket CLAUDE.md dibuat kosong (folder + `.gitkeep`) di `main` dan `test`.
- `MainActivity` menampilkan layar placeholder (nama + tagline) di dalam `UdarasaTheme`; `UdarasaApp` dibuat di tahap UI.

## Versi
| Item | Versi |
|---|---|
| AGP | 9.3.3 |
| Kotlin (KGP, compose compiler, serialization plugin) | 2.4.21 |
| KSP | 2.3.15 |
| Compose BOM | 2026.12.00 (material3 1.5.0, adaptive-navigation-suite 1.5.0, icons-extended 1.7.8) |
| core-ktx / core-splashscreen / activity-compose | 1.19.1 / 1.2.0 / 1.13.0 |
| lifecycle / navigation-compose | 2.11.1 / 2.10.2 |
| Room | 2.8.5 |
| Retrofit + converter-kotlinx-serialization / OkHttp logging | 3.0.0 / 5.5.1 |
| kotlinx-serialization-json / kotlinx-coroutines | 1.13.0 / 1.11.0 |
| datastore-preferences / work-runtime-ktx / play-services-location | 1.3.0 / 2.12.0 / 21.4.0 |
| junit | 4.13.2 |

SDK: minSdk 26, compileSdk 37.2, targetSdk 37, Java 17.

## Catatan
- AGP 9.3.3 diuji sampai compileSdk 37.1; dengan 37.2 muncul peringatan (bukan error). Pilihan: naikkan AGP bila Android Studio mendukung, atau turunkan `minorApiLevel` ke 1.
- Dark mode splash tetap `#0E7C86` (glyph putih tidak kontras di atas primary gelap `#63D3DB`).
- Peran `ColorScheme` yang tidak ada di DESIGN.md §1 memakai default M3 (kecuali `onBackground` = `onSurface`).
