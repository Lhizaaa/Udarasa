# Audit Akhir terhadap CLAUDE.md

Tanggal: 5 Desember 2026 · Cabang `main` (perubahan 8B, 9B, dan cek visual belum di-commit).

**Cara audit:** setiap nama paket, kelas, file, rute, tabel, signature, dan angka di CLAUDE.md dicari di kode dengan `grep`. Statusnya ditulis ADA atau TIDAK ADA beserta lokasinya. Semua path relatif terhadap `app/src/main/java/com/udarasa/app/`, kecuali yang diawali `app/`, `test/`, atau `res/`. `test/` berarti `app/src/test/java/com/udarasa/app/`, dan `res/` berarti `app/src/main/res/`.

**Ringkasan hasil:**

- Semua butir **ADA** dan sesuai.
- Tidak ada kode yang perlu diperbaiki.
- Ada satu perbaikan dokumen: CLAUDE.md bagian `LocationTracker` sekarang ikut menulis rantai fallback lokasi dari keputusan 9B (getCurrentLocation 10 dtk → lastLocation → DataStore). Rantai ini sudah ada di kode, tetapi belum tercatat di CLAUDE.md.
- Dua temuan di luar CLAUDE.md, yaitu backup data kesehatan dan atribusi data udara, sudah **selesai** diperbaiki atas persetujuan pengguna (lihat §8).

---

## 1. Paket dan file

### 1.1 Akar, DI, domain

| Butir CLAUDE.md | Status | Path |
|---|---|---|
| `UdarasaApplication.kt` | ADA | `UdarasaApplication.kt:17` |
| `MainActivity.kt` | ADA | `MainActivity.kt:18` |
| `di/AppContainer.kt` (DI manual, tanpa Hilt) | ADA | `di/AppContainer.kt:37` |
| `AsthmaControlLevel` (enum) + `fromScore(score:Int)` | ADA | `domain/model/AsthmaControlLevel.kt:7`, `:14` |
| `ActionZone` (enum) + `fromPefPercent(p: Double?): ActionZone?` | ADA | `domain/model/ActionZone.kt:6`, `:13` |
| `RiskLevel` (enum) + `fromScore(s)` | ADA | `domain/model/RiskLevel.kt:6`, `:13` |
| `MedicationType` (enum) | ADA | `domain/model/MedicationType.kt:4` |
| `AqiCategory` (enum, 6 kategori) | ADA | `domain/model/AqiCategory.kt:6` |
| `ThemeMode` (enum) | ADA | `domain/model/ThemeMode.kt:4` |
| `GinaQuestion` (enum, 4 pertanyaan) | ADA | `domain/model/GinaQuestion.kt:7` |
| `SymptomCheck` | ADA | `domain/model/SymptomCheck.kt:7` |
| `PeakFlowReading` | ADA | `domain/model/PeakFlowReading.kt:7` |
| `MedicationLog` | ADA | `domain/model/MedicationLog.kt:4` |
| `AirQuality(…, usAqiPm25:Int?=null)` | ADA | `domain/model/AirQuality.kt:9` |
| `RiskInput(controlScore, pefPercent?, pm25?)` | ADA | `domain/model/RiskInput.kt:7` |
| `RiskAssessment` (12 properti) | ADA | `domain/model/RiskAssessment.kt:7` |
| `UserPreferences` | ADA | `domain/model/UserPreferences.kt:7` |
| `MembershipFunction(val label)` (abstract) | ADA | `domain/fuzzy/MembershipFunction.kt:7` |
| `TriangularMF` | ADA | `domain/fuzzy/TriangularMF.kt:7` |
| `TrapezoidalMF` | ADA | `domain/fuzzy/TrapezoidalMF.kt:7` |
| `FuzzyVariable` + `fuzzify(x)` | ADA | `domain/fuzzy/FuzzyVariable.kt:7`, `:20` |
| `FuzzyRule(id, antecedents, consequent, description)` | ADA | `domain/fuzzy/FuzzyRule.kt:7` |
| `FuzzyResult` + `FiredRule` (satu file) | ADA | `domain/fuzzy/FuzzyResult.kt:8`, `:16` |
| `MamdaniEngine(inputs, output, rules, step=1.0, andOperator)` + `infer` | ADA | `domain/fuzzy/MamdaniEngine.kt:13`, `:36` |
| `AsthmaFuzzyKnowledgeBase` (object) + `createEngine(step=1.0)` | ADA | `domain/fuzzy/AsthmaFuzzyKnowledgeBase.kt:7`, `:92` |
| `AsthmaRiskEvaluator` (interface, `methodName`, `evaluate`) | ADA | `domain/evaluator/AsthmaRiskEvaluator.kt:12` |
| `GinaSymptomControlEvaluator` "GINA (crisp)" | ADA | `domain/evaluator/GinaSymptomControlEvaluator.kt:13`, `:15` |
| `FuzzyExacerbationRiskEvaluator(engine)` "Fuzzy Mamdani" | ADA | `domain/evaluator/FuzzyExacerbationRiskEvaluator.kt:16`, `:18` |
| `AssessRiskUseCase(fuzzy, gina)` + `operator fun invoke` | ADA | `domain/usecase/AssessRiskUseCase.kt:11`, `:15` |

### 1.2 Data

| Butir CLAUDE.md | Status | Path |
|---|---|---|
| `UdarasaDatabase` (v2, `exportSchema=false`) | ADA | `data/local/UdarasaDatabase.kt:43–47` |
| `MIGRATION_1_2` + `fallbackToDestructiveMigration(dropAllTables = true)` | ADA | `data/local/UdarasaDatabase.kt:25`, `:64` |
| `Converters` (enum ↔ String, `List<String>` ↔ "\|") | ADA | `data/local/Converters.kt:12` |
| `SymptomCheckEntity` → `symptom_checks` | ADA | `data/local/entity/SymptomCheckEntity.kt:6` |
| `PeakFlowEntity` → `peak_flow_readings` | ADA | `data/local/entity/PeakFlowEntity.kt:6` |
| `MedicationLogEntity` → `medication_logs` | ADA | `data/local/entity/MedicationLogEntity.kt:7` |
| `AirQualityEntity` → `air_quality_snapshots` (+ `usAqiPm25?`) | ADA | `data/local/entity/AirQualityEntity.kt:6`, `:16` |
| `RiskAssessmentEntity` → `risk_assessments` | ADA | `data/local/entity/RiskAssessmentEntity.kt:15` |
| FK CASCADE (`symptomCheckId`) / SET_NULL (`peakFlowId`, `airQualityId`) + 3 indeks | ADA | `data/local/entity/RiskAssessmentEntity.kt:21`, `:27`, `:36` |
| `SymptomCheckDao`, `PeakFlowDao`, `MedicationLogDao`, `AirQualityDao`, `RiskAssessmentDao` | ADA | `data/local/dao/*.kt` (query list → `Flow`) |
| `OpenMeteoAirQualityApi` `@GET("v1/air-quality")` | ADA | `data/remote/OpenMeteoAirQualityApi.kt:11`, `:13` |
| Base URL `https://air-quality-api.open-meteo.com/` | ADA | `data/remote/OpenMeteoAirQualityApi.kt:25` |
| `current`/`hourly` = `pm2_5,pm10,us_aqi,us_aqi_pm2_5`, `domains=cams_global`, `forecastDays=5` | ADA | `data/remote/OpenMeteoAirQualityApi.kt:8`, `:17` |
| `AirQualityResponseDto` + `CurrentAirQualityDto` + `HourlyAirQualityDto` | ADA | `data/remote/dto/AirQualityResponseDto.kt:12`, `:22`, `:32` |
| JSON `ignoreUnknownKeys = true` | ADA | `di/AppContainer.kt:55` |
| `utc_offset_seconds` untuk parse waktu | ADA | `data/mapper/Mappers.kt:110` |
| `Mappers.kt`: `AirQualityResponseDto.toEntities(fetchedAt)`, `toDomain()`, `toEntity()` | ADA | `data/mapper/Mappers.kt:113` |
| `UserPreferencesRepository.userPreferences: Flow<UserPreferences>` | ADA | `data/preferences/UserPreferencesRepository.kt:30`, `:48` |
| 9 kunci DataStore (userName … lastLongitude, default jam 7:00, tema SYSTEM) | ADA | `data/preferences/UserPreferencesRepository.kt:35–43`, `domain/model/UserPreferences.kt` |
| `LocationTracker` coarse, `PRIORITY_BALANCED_POWER_ACCURACY`, tanpa izin → `null` | ADA | `data/location/LocationTracker.kt:46`, `:57`, `:61` |
| `AsthmaRepository` (13 fungsi sesuai signature) | ADA | `data/repository/AsthmaRepository.kt:14–27` |
| `OfflineFirstAsthmaRepository` | ADA | `data/repository/OfflineFirstAsthmaRepository.kt:25` |
| `AirQualityRepository` (`observeLatest`, `observeForecast`, `refresh`, `getLatestCached`) | ADA | `data/repository/AirQualityRepository.kt:10–14` |
| `OfflineFirstAirQualityRepository` (transaksi, `Result.failure`) | ADA | `data/repository/OfflineFirstAirQualityRepository.kt:20`, `:33` |
| `FakeAsthmaRepository`, `FakeAirQualityRepository` | ADA | `data/repository/fake/` |

### 1.3 Worker, notifikasi, util

| Butir CLAUDE.md | Status | Path |
|---|---|---|
| `AirQualityAlertWorker` (CoroutineWorker, ambang 37,5) | ADA | `worker/AirQualityAlertWorker.kt:18`, `:40` |
| `MedicationReminderWorker` | ADA | `worker/MedicationReminderWorker.kt:14` |
| `WorkScheduler`: 12 jam CONNECTED KEEP backoff eksponensial "air_quality_alert" | ADA | `worker/WorkScheduler.kt:40–45`, `:79` |
| `WorkScheduler`: 24 jam, delay ke jam pengingat, UPDATE "medication_reminder" | ADA | `worker/WorkScheduler.kt:52–59`, `:80` |
| `NotificationHelper`: kanal "air_quality_alerts" dan "medication_reminders", cek `POST_NOTIFICATIONS` | ADA | `notification/NotificationHelper.kt:25`, `:48`, `:115–116` |
| `util/DateTimeExt.kt` | ADA | `util/DateTimeExt.kt` |

### 1.4 UI

| Butir CLAUDE.md | Status | Path |
|---|---|---|
| `ui/UdarasaApp.kt` (`NavigationSuiteScaffold`) | ADA | `ui/UdarasaApp.kt:29` |
| `ui/AppViewModelProvider.kt` | ADA | `ui/AppViewModelProvider.kt:21` |
| `Screen` (sealed class) | ADA | `ui/navigation/Screen.kt:4` |
| `TopLevelDestination` (enum: Beranda, Udara, Riwayat, Profil) | ADA | `ui/navigation/TopLevelDestination.kt:23–26` |
| `UdarasaNavHost` | ADA | `ui/navigation/UdarasaNavHost.kt:31` |
| `Color.kt` (`UdarasaColors`, `LocalUdarasaColors`) | ADA | `ui/theme/Color.kt:143`, `:194` |
| `Theme.kt` (`UdarasaTheme`, dynamicColor=false) | ADA | `ui/theme/Theme.kt:14–18` |
| `Type.kt` (`PlusJakartaSans`, 5 bobot di `res/font`) | ADA | `ui/theme/Type.kt:11` |
| `Shape.kt` | ADA | `ui/theme/Shape.kt` |
| `RiskGauge`, `AirQualityCard`, `ActionZoneBadge`, `QuickActionCard` | ADA | `ui/components/RiskGauge.kt:87`, `AirQualityCard.kt:70`, `ActionZoneBadge.kt:58`, `QuickActionCard.kt:35` |
| `ForecastChip`, `QuestionCard`, `HistoryItemCard`, `HeroSkyBackground` | ADA | `ui/components/ForecastChip.kt:33`, `QuestionCard.kt:45`, `HistoryItemCard.kt:52`, `HeroSkyBackground.kt:32` |

## 2. Rute navigasi

| Screen object | route (CLAUDE.md) | Status | Path |
|---|---|---|---|
| Onboarding | `onboarding` | ADA | `ui/navigation/Screen.kt:5` |
| Dashboard | `dashboard` | ADA | `ui/navigation/Screen.kt:6` |
| SymptomCheck | `symptom_check` | ADA | `ui/navigation/Screen.kt:7` |
| PeakFlow | `peak_flow` | ADA | `ui/navigation/Screen.kt:8` |
| AirQuality | `air_quality` | ADA | `ui/navigation/Screen.kt:9` |
| History | `history` | ADA | `ui/navigation/Screen.kt:10` |
| Medication | `medication` | ADA | `ui/navigation/Screen.kt:11` |
| Settings | `settings` | ADA | `ui/navigation/Screen.kt:12` |
| RiskResult | `risk_result/{assessmentId}` + `createRoute(id)` | ADA | `ui/navigation/Screen.kt:14–17` |
| Start: onboarding bila `onboardingCompleted=false`, selain itu dashboard | ADA | `MainActivity.kt:34–36` |

## 3. Layar, ViewModel, UiState

Kolom "Screen/Content" mengecek pasangan `XxxScreen` (stateful) dan `XxxContent` (stateless). Kolom "@Preview" berisi jumlah anotasi preview di file Screen. Kolom "StateFlow" berisi pola yang dipakai ViewModel: `_uiState` privat + `asStateFlow()`, atau `stateIn`. Semua Screen memakai `collectAsStateWithLifecycle()`.

| Layar | Screen/Content | @Preview | UiState | StateFlow | Path |
|---|---|---|---|---|---|
| Onboarding | ADA/ADA | 2 | `OnboardingUiState` ADA | `_uiState` privat + `asStateFlow()` | `ui/onboarding/` |
| Dashboard | ADA/ADA | 5 | `DashboardUiState` ADA | `stateIn` | `ui/dashboard/` |
| SymptomCheck | ADA/ADA | 2 | `SymptomCheckUiState` (+ `savedAssessmentId: Long?`) ADA | `_uiState` privat + `asStateFlow()` | `ui/symptom/` |
| PeakFlow | ADA/ADA | 2 | `PeakFlowUiState` ADA | `stateIn` | `ui/peakflow/` |
| AirQuality | ADA/ADA | 3 | `AirQualityUiState` (sealed interface) ADA | `stateIn` | `ui/airquality/` |
| RiskResult | ADA/ADA | 3 | `RiskResultUiState` ADA (SavedStateHandle "assessmentId") | `stateIn` | `ui/result/` |
| History | ADA/ADA | 2 | `HistoryUiState` ADA | `stateIn` | `ui/history/` |
| Medication | ADA/ADA | 1 | `MedicationUiState` ADA | `stateIn` | `ui/medication/` |
| Settings | ADA/ADA | 2 | `SettingsUiState` ADA | `stateIn` | `ui/settings/` |

Signature kunci:

| Signature | Status | Path |
|---|---|---|
| `SymptomCheckContent(uiState, onAnswerChange, onSubmit)` | ADA | `ui/symptom/SymptomCheckScreen.kt:89` |
| `SymptomCheckViewModel.onAnswerChange(question: GinaQuestion, value: Boolean)`, `submit()` | ADA | `ui/symptom/SymptomCheckViewModel.kt:49`, `:53` |
| `DashboardViewModel.refreshAirQuality()` | ADA | `ui/dashboard/DashboardViewModel.kt:88` |
| `AirQualityViewModel.refresh()` | ADA | `ui/airquality/AirQualityViewModel.kt:91` |

## 4. Angka SPK dan aturan domain

| Butir | Nilai CLAUDE.md | Status | Path |
|---|---|---|---|
| Fungsi keanggotaan `kontrol` | Trap(0,0,.5,1) / Trap(.5,1,2,3) / Trap(2,3,4,4) | ADA, sama | `domain/fuzzy/AsthmaFuzzyKnowledgeBase.kt:13–20` |
| Fungsi keanggotaan `pef` | Trap(0,0,50,60) / Tri(50,65,80) / Trap(70,80,120,120) | ADA, sama | `…KnowledgeBase.kt:22–29` |
| Fungsi keanggotaan `pm25` | Trap(0,0,15,37.5) / Tri(15,37.5,75) / Trap(37.5,75,150,150) | ADA, sama | `…KnowledgeBase.kt:31–38` |
| Fungsi keanggotaan `risiko` | Trap(0,0,20,40) / Tri(30,50,70) / Trap(60,80,100,100) | ADA, sama | `…KnowledgeBase.kt:40–47` |
| Aturan R1–R10 | 10 aturan | ADA, sama | `…KnowledgeBase.kt:49–90` |
| Mamdani: AND=min, clip, max, centroid diskrit, penyebut 0 → `null` | – | ADA | `domain/fuzzy/MamdaniEngine.kt:36–76` |
| `AsthmaControlLevel.fromScore` | 0 / 1–2 / 3–4 | ADA | `domain/model/AsthmaControlLevel.kt:14` |
| `ActionZone.fromPefPercent` | ≥80 / ≥50 / <50 / null | ADA | `domain/model/ActionZone.kt:13` |
| `RiskLevel.fromScore` | <35 / <65 / ≥65 | ADA | `domain/model/RiskLevel.kt:13` |
| Use case | fuzzy bila PEF dan PM2.5 ada; bila tidak, atau crisp null → GINA | ADA | `domain/usecase/AssessRiskUseCase.kt:15–19` |
| GINA crisp | riskScore=null; TERKONTROL→RENDAH, SEBAGIAN→MENENGAH, TIDAK→TINGGI | ADA | `domain/evaluator/GinaSymptomControlEvaluator.kt:19–22` |
| Rekomendasi | per level + zona MERAH + PM2.5 ≥ 37,5 + disclaimer | ADA | `domain/evaluator/AsthmaRiskEvaluator.kt:21–44` |
| Pelega > 2×/minggu ditandai | MedicationScreen dan Dashboard | ADA | `ui/medication/MedicationViewModel.kt:28`, `ui/dashboard/DashboardViewModel.kt:35` |
| Vektor uji (1,75,45) step 10 / step 1 | 60.769 / 58.658 | ADA | `test/domain/fuzzy/MamdaniEngineTest.kt:28`, `:34` |
| Vektor uji (0,95,10), (4,40,100), (0,95,80) | 15.295, 84.705, 50.0 | ADA | `test/domain/fuzzy/MamdaniEngineTest.kt:72–86` |

## 5. Aturan mutlak dan UI/UX

| Aturan | Hasil cek | Status |
|---|---|---|
| Dilarang `!!` | `grep '!!'` di `main` = 0 | ADA (patuh) |
| Domain tanpa `android.*` | `grep '^import android' domain` = 0 | ADA (patuh) |
| `MutableStateFlow` selalu privat | tidak ada `MutableStateFlow` publik di `ui/` | ADA (patuh) |
| `collectAsStateWithLifecycle` | 9/9 Screen; `collectAsState()` biasa = 0 | ADA (patuh) |
| KDoc di domain dan repository | semua file `domain/` dan `data/repository/` punya KDoc | ADA (patuh) |
| Tanpa komentar per baris | hanya judul bagian (`// ---- … ----`) dan 1 catatan alasan di `NotificationHelper.kt:98` | ADA (patuh) |
| Teks UI di `strings.xml` | `Text("…")` literal di `ui/` = 0 | ADA (patuh) |
| Izin hanya `ACCESS_COARSE_LOCATION` (tanpa FINE/BACKGROUND) | manifest: INTERNET, ACCESS_NETWORK_STATE, ACCESS_COARSE_LOCATION, POST_NOTIFICATIONS | ADA (patuh) |
| `rememberLauncherForActivityResult` di Onboarding dan AirQuality | 3 dan 2 pemakaian | ADA |
| Splash `core-splashscreen` | `installSplashScreen` di `MainActivity.kt:11`; dependensi di `app/build.gradle.kts:46` | ADA |
| Onboarding `HorizontalPager` 3 halaman | `ui/onboarding/OnboardingScreen.kt` | ADA |
| `RiskGauge`: `animateFloatAsState` + napas `rememberInfiniteTransition` | `ui/components/RiskGauge.kt:96`, `:103` | ADA |
| `animateColorAsState` (ActionZoneBadge/HeroSkyBackground) | `ui/components/ActionZoneBadge.kt`, `HeroSkyBackground.kt` | ADA |
| `AnimatedVisibility` di `RiskResultScreen` | 2 pemakaian | ADA |
| Haptik saat submit | `ui/symptom/SymptomCheckScreen.kt:124` | ADA |
| `LazyColumn` pakai `key` + `animateItem()` | semua `items(` memakai `key` | ADA |
| Atribusi data udara, bertautan sesuai lisensi Open-Meteo: lengkap "Data kualitas udara: Copernicus Atmosphere Monitoring Service (CAMS) via Open-Meteo.com, lisensi CC BY 4.0. Data diolah oleh Udarasa (maksimum harian & kategori AQI)."; singkat "Prakiraan · CAMS via Open-Meteo · HH.mm WIB" | `res/values/strings.xml:146` (lengkap), `:47` (singkat); dipakai di `ui/airquality/AirQualityScreen.kt`, `ui/settings/SettingsScreen.kt`, `ui/components/AirQualityCard.kt` | ADA |
| Data kesehatan dan DataStore dikecualikan dari backup | `res/xml/data_extraction_rules.xml` (API 31+), `res/xml/backup_rules.xml` (API ≤30) | ADA |
| Stretch S1/S2 belum dikerjakan | `ui/inhaler/`, `report/`, `inhaler_check`, `PdfDocument` = 0 | ADA (patuh) |

## 6. Test yang disebut CLAUDE.md

| File | Status |
|---|---|
| `testutil/MainDispatcherRule.kt` | ADA |
| `domain/fuzzy/MembershipFunctionTest.kt` | ADA |
| `domain/fuzzy/MamdaniEngineTest.kt` | ADA |
| `domain/evaluator/GinaSymptomControlEvaluatorTest.kt` | ADA |
| `domain/evaluator/FuzzyExacerbationRiskEvaluatorTest.kt` | ADA |
| `domain/usecase/AssessRiskUseCaseTest.kt` | ADA |
| `ui/symptom/SymptomCheckViewModelTest.kt` (pakai repository Fake) | ADA |

Test tambahan (tidak disebut CLAUDE.md, tidak bertentangan):

- `data/location/LocationTrackerTest.kt`
- `data/mapper/MappersTest.kt`
- `util/DateTimeExtTest.kt`
- `ui/airquality/AirQualityViewModelTest.kt`, `ui/history/HistoryViewModelTest.kt`, `ui/medication/MedicationViewModelTest.kt`, `ui/peakflow/PeakFlowViewModelTest.kt`, `ui/result/RiskResultViewModelTest.kt`, `ui/settings/SettingsViewModelTest.kt`
- `worker/AirQualityAlertWorkerTest.kt`, `worker/WorkSchedulerTest.kt`
- `testutil/InMemoryPreferencesDataStore.kt`

## 7. Yang diperbaiki dalam audit ini

| Temuan | Tindakan |
|---|---|
| CLAUDE.md bagian `LocationTracker` belum menulis rantai fallback dari keputusan 9B, padahal sudah ada di kode (`data/location/LocationTracker.kt:34–39`, `:75–80`) | Baris CLAUDE.md dilengkapi: "(timeout 10 dtk) → `lastLocation` → koordinat terakhir di DataStore". Tidak ada nama baru |

## 8. Catatan dan temuan di luar CLAUDE.md

- `ExampleUnitTest.kt` dan `ExampleInstrumentedTest.kt` di paket `com.udarasa.app` adalah test bawaan template (`2 + 2 = 4`). Keduanya tidak disebut CLAUDE.md dan tidak mengganggu build. Bisa dihapus bila diminta.
- **Nama tambahan pendukung** (bukan pengganti nama CLAUDE.md):
  - `UdarasaTextField`
  - `MedicationType.RELIEVER_WEEKLY_LIMIT`
  - `PM25_ALERT_THRESHOLD`
  - `RECOMMENDATION_DISCLAIMER`
  - `firstAvailableLocation`
  - `CURRENT_LOCATION_TIMEOUT_MILLIS`
  - `maxUsAqiPm25`
  - `MIGRATION_1_2`
  - `linkedStringResource` (di `ui/components/AirQualityCard.kt`)
  - string `air_quality_model_note`

  Semuanya tercatat di `docs/progress/` atau di bagian ini.
- **Atribusi vs domain data. Status: selesai.**
  - **Temuan:** teks lama "CAMS ENSEMBLE via Open-Meteo (CC BY 4.0)" merujuk ke ensemble CAMS Eropa, padahal domain yang dipanggil adalah `cams_global` (model global CAMS ±45 km).
  - **Sumber yang dicek (5 Des 2026):**
    - `https://open-meteo.com/en/license` (dialihkan ke `/en/licence`): data API berlisensi CC BY 4.0, wajib kredit dan tautan ke lisensi, serta *"You must include a link next to any location Open-Meteo data are displayed"* (contoh: tautan "Weather data by Open-Meteo.com" ke `https://open-meteo.com/`). Tidak ada kalimat khusus yang diwajibkan untuk CAMS.
    - Dokumentasi Air Quality API: wajib atribusi yang jelas ke CAMS plus rujukan ke Open-Meteo. Baris CAMS global: 0,4° (~45 km), 3-jam, prakiraan 5 hari, diperbarui tiap 12 jam.
  - **Tindakan:**
    - Teks lengkap "Data kualitas udara: Copernicus Atmosphere Monitoring Service (CAMS) via Open-Meteo.com, lisensi CC BY 4.0. Data diolah oleh Udarasa (maksimum harian & kategori AQI)." dipakai di layar Udara dan Profil. Teks singkat "Prakiraan · CAMS via Open-Meteo · HH.mm WIB" dipakai di footer `AirQualityCard`.
    - "Open-Meteo(.com)" ditautkan ke `https://open-meteo.com/` dan "CC BY 4.0" ke `https://creativecommons.org/licenses/by/4.0/`, sesuai kewajiban tautan.
    - Kalimat "Data diolah oleh Udarasa (maksimum harian & kategori AQI)." ditambahkan di baris kedua teks lengkap, untuk memenuhi syarat CC BY 4.0 *"indicate if changes were made"*: aplikasi menghitung maksimum PM2.5 harian dan kategori AQI dari data mentah.
    - Keterangan model dipindah ke string terpisah, `air_quality_model_note`.
    - Konstanta `source` di Room diganti menjadi "CAMS via Open-Meteo" (`OPEN_METEO_SOURCE`, `FakeAirQualityRepository.SOURCE`).
    - CLAUDE.md dan `docs/QNA.md` diperbarui.
- **Backup data kesehatan. Status: selesai.**
  - **Temuan:** `allowBackup="true"` dengan aturan bawaan template membuat database kesehatan ikut Auto Backup Google.
  - **Tindakan:** `allowBackup` tetap `true`. Yang dikecualikan dari **cloud backup dan device transfer** adalah `udarasa.db`, `udarasa.db-wal`, `udarasa.db-shm`, `udarasa.db-journal`, dan folder `files/datastore/` (berisi `user_preferences.preferences_pb`). Aturannya ada di dua file:
    - `res/xml/data_extraction_rules.xml` untuk Android 12+;
    - `res/xml/backup_rules.xml` (`fullBackupContent`) untuk Android 8–11, karena minSdk 26.
  - Alasannya ditulis sebagai komentar di kedua XML dan di `docs/QNA.md` no. 25.

