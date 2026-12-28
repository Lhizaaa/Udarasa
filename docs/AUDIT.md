# Audit Akhir terhadap CLAUDE.md

Tanggal: 5 Desember 2026 · Cabang `main`. **Diperbarui 6 Desember 2026** untuk Tahap 10 (Asisten AI, 10A–10C): kelas dan rute baru di §9, baris yang berubah ditandai "(Tahap 10)". **Diperbarui lagi 6 Desember 2026** untuk Tahap 11 (saran waktu aktivitas, 11A–11C): kelas baru di §10. **Diperbarui 16 Desember 2026** untuk Tahap 13 (tampilan sederhana) dan 13E (tiupan napas fleksibel): kelas baru dan yang dihapus di §11. Perubahan 13E belum di-commit.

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
| `UdarasaDatabase` (v3, `exportSchema=false`, 6 tabel termasuk `chat_messages`) (Tahap 10) | ADA | `data/local/UdarasaDatabase.kt:40–48` |
| `MIGRATION_1_2` + `fallbackToDestructiveMigration(dropAllTables = true)` (v2→v3 tanpa migrasi) | ADA | `data/local/UdarasaDatabase.kt:27`, `:70` |
| `Converters` (enum ↔ String, `List<String>` ↔ "\|") | ADA | `data/local/Converters.kt:12` |
| `SymptomCheckEntity` → `symptom_checks` | ADA | `data/local/entity/SymptomCheckEntity.kt:6` |
| `PeakFlowEntity` → `peak_flow_readings` | ADA | `data/local/entity/PeakFlowEntity.kt:6` |
| `MedicationLogEntity` → `medication_logs` | ADA | `data/local/entity/MedicationLogEntity.kt:7` |
| `AirQualityEntity` → `air_quality_snapshots` (+ `usAqiPm25?`) | ADA | `data/local/entity/AirQualityEntity.kt:6`, `:16` |
| `RiskAssessmentEntity` → `risk_assessments` (+ `aiExplanation?`, Tahap 10) | ADA | `data/local/entity/RiskAssessmentEntity.kt:15`, `:54` |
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
| 9 kunci DataStore (userName … lastLongitude, default jam 7:00, tema SYSTEM) + `aiConsentGiven` (Tahap 10) | ADA | `data/preferences/UserPreferencesRepository.kt:35–43`, `domain/model/UserPreferences.kt` |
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
| `TopLevelDestination` (enum: Beranda, Udara, **Tanya**, Riwayat, Profil) (Tahap 10) | ADA | `ui/navigation/TopLevelDestination.kt:25–29` |
| `UdarasaNavHost` (10 rute) | ADA | `ui/navigation/UdarasaNavHost.kt` |
| `Color.kt` (`UdarasaColors`, `LocalUdarasaColors`) | ADA | `ui/theme/Color.kt:143`, `:194` |
| `Theme.kt` (`UdarasaTheme`, dynamicColor=false) | ADA | `ui/theme/Theme.kt:14–18` |
| `Type.kt` (`PlusJakartaSans`, 5 bobot di `res/font`) | ADA | `ui/theme/Type.kt:11` |
| `Shape.kt` | ADA | `ui/theme/Shape.kt` |
| `RiskGauge`, `AirQualityCard`, `ActionZoneBadge`, `QuickActionCard` | ADA | `ui/components/RiskGauge.kt:87`, `AirQualityCard.kt:70`, `ActionZoneBadge.kt:58`, `QuickActionCard.kt:35` |
| `ForecastChip`, `QuestionCard`, `HistoryItemCard`, `HeroSkyBackground` | ADA | `ui/components/ForecastChip.kt:33`, `QuestionCard.kt:45`, `HistoryItemCard.kt:52`, `HeroSkyBackground.kt:32` |

## 2. Rute navigasi

| Screen object | route (CLAUDE.md) | Status | Path |
|---|---|---|---|
| Onboarding | `onboarding` | ADA | `ui/navigation/Screen.kt:7` |
| Dashboard | `dashboard` | ADA | `ui/navigation/Screen.kt:8` |
| SymptomCheck | `symptom_check` | ADA | `ui/navigation/Screen.kt:9` |
| PeakFlow | `peak_flow` | ADA | `ui/navigation/Screen.kt:10` |
| AirQuality | `air_quality` | ADA | `ui/navigation/Screen.kt:11` |
| History | `history` | ADA | `ui/navigation/Screen.kt:12` |
| Medication | `medication` | ADA | `ui/navigation/Screen.kt:13` |
| Settings | `settings` | ADA | `ui/navigation/Screen.kt:14` |
| RiskResult | `risk_result/{assessmentId}` + `createRoute(id)` | ADA | `ui/navigation/Screen.kt:16–19` |
| **Assistant** (Tahap 10) | `assistant?prompt={prompt}&assessmentId={assessmentId}` + `createRoute(prompt?, assessmentId?)`; `prompt` String nullable (default `null`), `assessmentId` Long (default `-1` = `NO_ASSESSMENT_ID`) | ADA | `ui/navigation/Screen.kt:26`, `:32`; NavHost `ui/navigation/UdarasaNavHost.kt:108–119` |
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
| RiskResult | ADA/ADA | 3 | `RiskResultUiState` ADA (SavedStateHandle "assessmentId"; + `aiExplanation`, `isOffline`, `needsAiConsent`, Tahap 10) | `stateIn` | `ui/result/` |
| History | ADA/ADA | 2 | `HistoryUiState` ADA | `stateIn` | `ui/history/` |
| Medication | ADA/ADA | 1 | `MedicationUiState` ADA | `stateIn` | `ui/medication/` |
| Settings | ADA/ADA | 2 | `SettingsUiState` ADA (+ `isAiDemoMode`, Tahap 10) | `stateIn` | `ui/settings/` |
| **Assistant** (Tahap 10) | ADA/ADA | 3 | `AssistantUiState` ADA | `combine(…).stateIn` | `ui/assistant/` |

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
| `collectAsStateWithLifecycle` | 10/10 Screen (termasuk `AssistantScreen`); `collectAsState()` biasa = 0 | ADA (patuh) |
| KDoc di domain dan repository | semua file `domain/` dan `data/repository/` punya KDoc | ADA (patuh) |
| Tanpa komentar per baris | hanya judul bagian (`// ---- … ----`) dan 1 catatan alasan di `NotificationHelper.kt:98` | ADA (patuh) |
| Teks UI di `strings.xml` | `Text("…")` literal di `ui/` = 0 | ADA (patuh) |
| Izin hanya `ACCESS_COARSE_LOCATION` (tanpa FINE/BACKGROUND) | manifest: INTERNET, ACCESS_NETWORK_STATE, ACCESS_COARSE_LOCATION, POST_NOTIFICATIONS. Tahap 10 tidak menambah izin (status online memakai `ACCESS_NETWORK_STATE` yang sudah ada) | ADA (patuh) |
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
- Tahap 10:
  - `data/ai/GeminiDtosTest.kt`, `domain/assistant/AssistantContextBuilderTest.kt`, `domain/assistant/RedFlagDetectorTest.kt`;
  - `ui/assistant/AssistantViewModelTest.kt`, `ui/navigation/ScreenTest.kt`, `ui/components/ChatTextFormatTest.kt`;
  - `ui/result/RiskResultViewModelTest.kt` ditambah 4 test cache penjelasan AI;
  - `testutil/InMemoryChatMessageDao.kt`, `testutil/InMemoryRiskAssessmentDao.kt`, `testutil/CountingAiChatClient.kt`.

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

## 9. Tahap 10: Asisten AI (kelas dan rute baru)

Acuan nama: CLAUDE.md bagian "Asisten AI" dan `docs/AI_ASSISTANT.md`. Semua nama dicari dengan `grep`; semuanya **ADA**.

### 9.1 Domain dan data

| Butir | Status | Path |
|---|---|---|
| `ChatRole` (enum `USER`, `ASSISTANT`) | ADA | `domain/model/ChatRole.kt:4` |
| `ChatMessage(id, role, text, createdAt, assessmentId?, isSafetyNotice)` | ADA | `domain/model/ChatMessage.kt:7` |
| `AssistantPrompts` (object: `SYSTEM_INSTRUCTION`, `EMERGENCY_REPLY`, `FALLBACK_REPLY`, `explainPrompt`) | ADA | `domain/assistant/AssistantPrompts.kt:7`, `:9`, `:18`, `:24`, `:27` |
| `AssistantContextBuilder.build(assessment, airQuality, relieverUses7d)` (tanpa nama/koordinat) | ADA | `domain/assistant/AssistantContextBuilder.kt:16`, `:18` |
| `RedFlagDetector.isEmergency(text)` | ADA | `domain/assistant/RedFlagDetector.kt:8`, `:10` |
| `AiChatClient` (interface: `isConfigured`, `generate`) | ADA | `data/ai/AiChatClient.kt:9–11` |
| `GeminiApi` (header `x-goog-api-key`, base `https://generativelanguage.googleapis.com/`) | ADA | `data/ai/GeminiApi.kt:11`, `:20–21` |
| `GeminiChatClient` (default model, respons diblokir → `Result.failure`) | ADA | `data/ai/GeminiChatClient.kt:16` |
| `FakeAiChatClient` (mode demo, `isConfigured = false`) | ADA | `data/ai/FakeAiChatClient.kt:10` |
| `dto/GeminiDtos.kt` (`GenerateContentRequest`, `ContentDto`, `PartDto`, `GenerationConfigDto` 0,3/512, `GenerateContentResponse`, `CandidateDto`, `PromptFeedbackDto`, `firstText()`) | ADA | `data/ai/dto/GeminiDtos.kt:10–51` |
| `ChatMessageEntity` → `chat_messages` (indeks `assessmentId`) | ADA | `data/local/entity/ChatMessageEntity.kt:14`, `:23`, `:25` |
| `ChatMessageDao` (`insert`, `observeAll`, `observeRecent`, `deleteAll`) | ADA | `data/local/dao/ChatMessageDao.kt:10–24` |
| `RiskAssessmentDao.getAiExplanation` / `updateAiExplanation` | ADA | `data/local/dao/RiskAssessmentDao.kt:35`, `:38` |
| `UdarasaDatabase.chatMessageDao()` | ADA | `data/local/UdarasaDatabase.kt:58` |
| `AssistantRepository` (`observeMessages`, `sendMessage`, `explainAssessment`, `getCachedExplanation`, `clearHistory`) | ADA | `data/repository/AssistantRepository.kt:10–17` |
| `DefaultAssistantRepository` (darurat → tanpa AI; persetujuan; riwayat 10 pesan; cache `aiExplanation`) | ADA | `data/repository/DefaultAssistantRepository.kt:28` |
| `UserPreferences.aiConsentGiven` + `setAiConsentGiven` | ADA | `domain/model/UserPreferences.kt:18`, `data/preferences/UserPreferencesRepository.kt:44`, `:88` |
| `BuildConfig.GEMINI_API_KEY` / `GEMINI_MODEL` dari `local.properties` (di `.gitignore`) | ADA | `app/build.gradle.kts:34–35`, `:51` |
| `AppContainer.aiChatClient` (Gemini bila ada kunci, selain itu Fake), `assistantRepository`, `isOnline`; log Gemini BASIC + `redactHeader` | ADA | `di/AppContainer.kt:148`, `:160`, `:177`, `:124` |

### 9.2 UI dan navigasi

| Butir | Status | Path |
|---|---|---|
| `AssistantScreen(viewModel, onDeclineConsent)` + `AssistantContent(…)` (+ 3 `@Preview`) | ADA | `ui/assistant/AssistantScreen.kt:94`, `:114` |
| `AssistantViewModel` + `AssistantUiState` (`canSend`; `onInputChange`, `send`, `onSuggestionClick`, `giveConsent`, `clearHistory`) | ADA | `ui/assistant/AssistantViewModel.kt:31`, `:55`, `:112–128` |
| `ChatBubble`, `AssistantAvatar`, `TypingIndicator`, `formatChatText` (internal) | ADA | `ui/components/ChatBubble.kt:67`, `:77`, `:93`, `:212` |
| `AiExplanationCard` + `AiExplanationState` (`Idle`/`Loading`/`Ready`/`Failed`) | ADA | `ui/components/AiExplanationCard.kt:63`, `:76` |
| `AiConsentDialog(onAgree, onDecline)` (dipakai Tanya dan Hasil Risiko) | ADA | `ui/components/AiConsentDialog.kt:21`; `ui/assistant/AssistantScreen.kt:212`, `ui/result/RiskResultScreen.kt:149` |
| `RiskResultViewModel.explain()` / `giveAiConsentAndExplain()` | ADA | `ui/result/RiskResultViewModel.kt:87`, `:92` |
| Kartu "Detail teknis (aturan fuzzy)" / "Detail teknis (GINA)" (`TechnicalDetailCard`, bisa dilipat) | ADA | `ui/result/RiskResultScreen.kt:185`, `:288` |
| Chip "Tanya kenapa?" di Beranda (`AskWhyChip`, `onNavigateToAssistant`) | ADA | `ui/dashboard/DashboardScreen.kt:85`, `:261` |
| Settings "Asisten AI": `revokeAiConsent()`, `clearChatHistory()` | ADA | `ui/settings/SettingsViewModel.kt:146`, `:152` |
| `navigateToTopLevel` (tab Tanya → `assistant`) dan `navigateToAssistant(prompt, assessmentId)` | ADA | `ui/navigation/UdarasaNavHost.kt:151`, `:171` |
| Navigasi disembunyikan saat keyboard tampil (`WindowInsets.isImeVisible`) | ADA | `ui/UdarasaApp.kt:47` |
| `AppViewModelProvider`: initializer `AssistantViewModel`, dependensi baru `RiskResultViewModel` dan `SettingsViewModel` | ADA | `ui/AppViewModelProvider.kt:47`, `:77`, `:86` |

### 9.3 Aturan mutlak setelah Tahap 10

| Aturan | Hasil cek (6 Des 2026) |
|---|---|
| `!!` di `app/src` | 0 |
| `import android` di `domain/` (termasuk `domain/assistant/`) | 0 |
| `MutableStateFlow` publik di `ui/` | 0 |
| `Text("…")` literal | 0 (semua teks AI di `strings.xml`) |
| Kunci Gemini di file repo (termasuk file baru yang belum di-*track*) | 0. Hanya jumlah kemunculan yang dihitung, nilainya tidak ditampilkan |
| Izin baru | Tidak ada |

### 9.4 Temuan dan perbaikan dalam verifikasi Tahap 10

| Temuan | Tindakan |
|---|---|
| Tab "Beranda" tidak berpindah setelah Tanya dibuka dari chip Beranda (`restoreState` memulihkan tumpukan Tanya) | Diperbaiki di 10C: `navigateToTopLevel(DASHBOARD)` memakai `popBackStack(dashboard, saveState = true)`; masuk kontekstual memakai `navigateToAssistant` |
| Jawaban demo `FakeAiChatClient` masih merujuk kartu lama "Mengapa hasil ini?" | Diganti menjadi "Detail teknis" di Hasil Risiko |
| Teks miring `*…*` dari Gemini tampil dengan tanda bintang | `formatChatText` kini merender miring; diuji `ChatTextFormatTest` |
| Baris "Aktivitas luar terbaik" (`ActivityRow`) di frame Figma "03 Beranda" belum ada di aplikasi | Bukan bagian Tahap 10; **selesai di Tahap 11B** (lihat §10) |

## 10. Tahap 11: Saran waktu aktivitas (kelas baru)

Acuan nama: CLAUDE.md bagian "Saran waktu aktivitas" dan `docs/ACTIVITY_WINDOW.md`. Semua nama dicari dengan `grep`; semuanya **ADA**. Tidak ada izin, rute, tabel, atau versi database baru: `git diff` pada manifest, `data/local/`, dan `ui/navigation/` kosong.

### 10.1 Domain

| Butir | Status | Path |
|---|---|---|
| `ActivityAdviceStatus { RECOMMENDED, CAUTION, STAY_INDOOR, POSTPONE_HEALTH, NO_DATA }` | ADA | `domain/model/ActivityAdvice.kt:13` |
| `Pm25Band { BAIK, SEDANG, BURUK, SANGAT_BURUK }` + `fromPm25(v)` (≤15 / ≤37,5 = `PM25_ALERT_THRESHOLD` / ≤75 / >75) | ADA | `domain/model/ActivityAdvice.kt:16`, `:25` |
| `HourlyPm25(time, pm25?)`, `ActivityWindow(startAt, endAt, maxPm25, meanPm25)` | ADA | `domain/model/ActivityAdvice.kt:35`, `:38` |
| `ActivityAdvice(status, bestWindow?, avoidWindow?, durationHours, hours, basedOnRiskLevel?, generatedAt)` | ADA | `domain/model/ActivityAdvice.kt:44` |
| `ActivityWindowCalculator(zoneId, dayStartHour = 6, dayEndHour = 20)` + `calculate(forecast, now, durationHours = 2, latestAssessment?)` (fungsi murni, java.time) | ADA | `domain/activity/ActivityWindowCalculator.kt:22`, `:28` |
| Urutan terbaik maks → rata-rata → paling awal; hindari kebalikannya, hanya bila > 37,5 | ADA | `domain/activity/ActivityWindowCalculator.kt:40`, `:45` |
| `GetActivityAdviceUseCase(airQualityRepository, asthmaRepository, calculator, nowProvider)` + `invoke(durationHours = 2)` = `combine(observeForecast(), observeLatestAssessment())`; penilaian > 24 jam diabaikan | ADA | `domain/usecase/GetActivityAdviceUseCase.kt:15`, `:22` |
| `AssistantContextBuilder(zoneId)` + `build(…, activityAdvice?)`, baris "Jendela aktivitas (dihitung aplikasi): …" | ADA | `domain/assistant/AssistantContextBuilder.kt:24`, `:30`, `:59` |
| `AppContainer.activityWindowCalculator`, `getActivityAdviceUseCase`; diteruskan ke `DefaultAssistantRepository` | ADA | `di/AppContainer.kt:112`, `:114`, `:178`; `data/repository/DefaultAssistantRepository.kt:38`, `:110` |
| `FakeAirQualityRepository.setForecast(forecast)` (untuk test) | ADA | `data/repository/fake/FakeAirQualityRepository.kt:41` |

### 10.2 UI, worker, notifikasi

| Butir | Status | Path |
|---|---|---|
| `ActivityWindowFormatter.timeRange(window, zoneId)` / `dayOffset(window, now, zoneId)` | ADA | `ui/components/ActivityWindowFormatter.kt:13`, `:15`, `:18` |
| `ActivityWindowCard(advice, onDurationChange)` + `Pm25HourlyStrip(hours, highlight)` (stateless, `@PreviewLightDark` 5 status + Font 1.3) | ADA | `ui/components/ActivityWindowCard.kt:78`, `:132`, `:412`, `:431` |
| `activityWindowLabel(…, inline)` ("Besok …" / "besok …"), `previewActivityAdvice(…)` (internal) | ADA | `ui/components/ActivityWindowCard.kt:231`, `:386` |
| `AirQualityUiState.Success.activityAdvice` / `activityDurationHours`; `AirQualityViewModel.onActivityDurationChange(hours)`; `activityAdviceFlow` | ADA | `ui/airquality/AirQualityViewModel.kt:44–45`, `:149`, `:63` |
| Kartu di `SuccessBody` setelah info WHO (posisi Figma "07 Udara") | ADA | `ui/airquality/AirQualityScreen.kt:286` |
| `DashboardUiState.activityAdvice` + baris `ActivityRow` (private) di bawah `AirQualityCard` → tab Udara | ADA | `ui/dashboard/DashboardViewModel.kt:36`, `:82`; `ui/dashboard/DashboardScreen.kt:180`, `:317` |
| `AppViewModelProvider`: `getActivityAdviceUseCase` untuk Dashboard dan AirQuality | ADA | `ui/AppViewModelProvider.kt:34`, `:68` |
| `AirQualityAlertWorker.bestWindowForAlert(advice)` (maks ≤ 37,5 dan bukan `POSTPONE_HEALTH`) | ADA | `worker/AirQualityAlertWorker.kt:46`, `:70` |
| `NotificationHelper.showAirQualityAlert(maxPm25, bestWindow?, now)` + `notification_air_quality_best_window` | ADA | `notification/NotificationHelper.kt:61`, `:75` |

### 10.3 Test baru

| File | Isi |
|---|---|
| `test/domain/activity/ActivityWindowCalculatorTest.kt` | 11 test: V1–V10 + titik ganda/`isForecast = false` |
| `test/domain/model/Pm25BandTest.kt` | 2 test: batas 15 / 37,5 / 75 |
| `test/domain/usecase/GetActivityAdviceUseCaseTest.kt` | 3 test: penilaian > 24 jam diabaikan, TINGGI → `POSTPONE_HEALTH`, Flow memancar ulang |
| `test/ui/components/ActivityWindowFormatterTest.kt` | 4 test: format, `dayOffset` (V8 = 1, WIB vs UTC) |
| Ditambah: `AirQualityViewModelTest` (+2), `AssistantContextBuilderTest` (+4), `AirQualityAlertWorkerTest` (+2) | ganti durasi, baris konteks AI, aturan notifikasi |

### 10.4 Aturan mutlak setelah Tahap 11

| Aturan | Hasil cek (6 Des 2026) |
|---|---|
| `!!` di `app/src` | 0 |
| `import android` di `domain/` (termasuk `domain/activity/`) | 0 |
| `MutableStateFlow` publik di `ui/` | 0 (`_activityDuration` private) |
| `Text("…")` literal | 0 (semua teks di `strings.xml`, grup `activity_*`, `dashboard_activity_*`) |
| Warna hard-coded di file UI baru/diubah | 0 (`UdarasaTheme.colors.aqi*`, `zone*Container`, `MaterialTheme`) |
| Kunci Gemini di file repo | 0 (hanya jumlah kemunculan yang dihitung) |
| Izin, rute, tabel baru | Tidak ada |
| `CLAUDE.md` < 150 baris | 149 |

### 10.5 Temuan dalam verifikasi Tahap 11 (11C)

| Temuan | Tindakan |
|---|---|
| Baris hindari tertulis "Hindari **B**esok 06.00–08.00", padahal `ACTIVITY_WINDOW.md` meminta "besok" huruf kecil di tengah kalimat | Diperbaiki: `AvoidRow` memakai `activityWindowLabel(…, inline = true)` (`ui/components/ActivityWindowCard.kt:370`), lalu dicek ulang di emulator |
| Batang > 75 µg/m³ berwarna merah (`aqiTidakSehat`), tetapi legenda hanya 3 titik (sesuai `DESIGN.md`) | Tidak diubah. Bisa ditambah titik ">75 Sangat buruk" bila diminta |
| Saat status `POSTPONE_HEALTH`, Gemini menyebut jendela 09.00–11.00 "yang disarankan" lalu menyarankan konsultasi dokter, bukan "tunda olahraga" | Angkanya benar dan tidak dikarang. Pengetatan instruksi menunggu keputusan pengguna (lihat `docs/progress/11c-activity-verifikasi.md`) |
| Baris "Aktivitas luar terbaik" di Figma "03 Beranda" (catatan §9.4) | Selesai di Tahap 11B (`ActivityRow`) |

## 11. Tahap 13 dan 13E: tampilan sederhana dan tiupan napas (kelas baru/dihapus)

Acuan: CLAUDE.md bagian "Bahasa sederhana" dan `docs/SIMPLE_UX.md`. Pembanding: `git diff --name-status a900f9d` + berkas yang belum di-commit. Tidak ada rute, izin, tabel Room, atau versi database baru. `domain/fuzzy/`, `domain/evaluator/`, `AssessRiskUseCase` dan test vektornya tidak berubah (`git diff` kosong).

### 11.1 Ditambah

| Butir | Status | Path |
|---|---|---|
| `ui/simple/SimpleLabels.kt`: `RiskLevel.statusLabelRes()` (Aman/Hati-hati/Waspada), `statusSentenceRes()`, `AsthmaControlLevel.simpleLabelRes()`, `ActionZone?.simpleLabelRes()`, `Pm25Band.simpleLabelRes()/shortLabelRes()`, `AqiCategory.simpleLabelRes()/simpleAdviceRes()` | ADA | `ui/simple/SimpleLabels.kt:19–86` |
| `ui/simple/SimpleAdviceMapper.kt`: `simpleSteps(riskLevel, actionZone, pm25)` (≤ 3 langkah), `showEmergencyBanner`, `SimpleTone`, `SimpleReason`, `simpleReasons(…)` | ADA | `ui/simple/SimpleAdviceMapper.kt:21`, `:37`, `:40`, `:43`, `:49` |
| `ui/components/SimpleStatusCard.kt` (`SimpleStatusCard`, status + kalimat + ikon) | ADA | `ui/components/SimpleStatusCard.kt:61` |
| `ui/components/DataSourceDialog.kt` (`DataSourceDialog`, `DataSourceText`; atribusi CC BY 4.0) | ADA | `ui/components/DataSourceDialog.kt:27`, `:39` |
| `UserPreferences.showCalculationDetails` (sakelar "Detail perhitungan", bawaan `false`) + kunci `show_calculation_details` | ADA | `domain/model/UserPreferences.kt:22`; `data/preferences/UserPreferencesRepository.kt:46`, `:109` |
| **13E** `domain/pef/PefBaseline.kt` (object, fungsi murni: `rawDayIndex`, `dayIndex`, `readingsSince`, `bestSoFar`, `isComplete`, `isNewBest`, `recheckDate`, `recheckDue`, `isMorning`) | ADA | `domain/pef/PefBaseline.kt:15` |
| **13E** `ui/components/PefInfoSheet.kt` (`PefInfoLink`, `PefInfoSheet`: 4 poin + catatan + "Mengerti") | ADA | `ui/components/PefInfoSheet.kt:47`, `:73` |
| **13E** Kunci DataStore `pef_baseline_started_at`, `best_pef_updated_at`; `setPersonalBestPef(valueLpm, updatedAt)`, `startPefBaselineSearch(startedAt)`; `UserPreferences.isSearchingBestPef` | ADA | `data/preferences/UserPreferencesRepository.kt:47–48`, `:78`, `:85`; `domain/model/UserPreferences.kt:27` |
| **13E** `OnboardingUiState.pefUnknown` + `onPefUnknownChange` | ADA | `ui/onboarding/OnboardingViewModel.kt:48` |
| **13E** `BaselineProgress`, `NewBestOffer`, `DailyPeakFlow.bestValueLpm`; `acceptNewBest`, `dismissNewBest`, `finalizeBaselineIfComplete`; UI `BaselineProgressCard`, `RecordedDaysChartCard`, `NewBestSheet` | ADA | `ui/peakflow/PeakFlowViewModel.kt:30–42`, `:155`, `:170`, `:187`; `ui/peakflow/PeakFlowScreen.kt:423`, `:492`, `:544` |
| **13E** `PefBestEditState`, `startEditPefBest`, `savePefBest`, `restartPefBaseline`; dialog `PefBestDialog` | ADA | `ui/settings/SettingsViewModel.kt:33`, `:127`, `:152`, `:165`; `ui/settings/SettingsScreen.kt:665` |
| **13E** `DashboardUiState.pefRecheckDue` + kartu cek ulang di Beranda | ADA | `ui/dashboard/DashboardViewModel.kt:43`; `ui/dashboard/DashboardScreen.kt:199` |
| **13E** `LocalDate.toMonthYearLabel()` ("Jun 2027") | ADA | `util/DateTimeExt.kt:54` |

### 11.2 Dihapus

| Butir | Alasan |
|---|---|
| `ui/components/AiExplanationCard.kt` | AI hanya di tab Asisten (SIMPLE_UX.md); Hasil Cek tidak memanggil AI otomatis (QNA no. 38) |
| `HowToMeasureRow` (private, `PeakFlowScreen.kt`) + string `peak_flow_help_*`, `peak_flow_input_label` | Diganti tautan "Apa itu tiupan napas?" → `PefInfoSheet` (13E) |
| Kolom PEF di dialog "Ubah profil" (`ProfileEditState` kini nama saja) | Angka terbaik diubah dari barisnya sendiri di Profil (S10), supaya tidak ada dua tempat ubah |
| Signature lama `setPersonalBestPef(Int)` | Diganti `setPersonalBestPef(valueLpm, updatedAt)` |

### 11.3 Test baru

| File | Isi |
|---|---|
| `test/ui/simple/SimpleLabelsTest.kt` | 8 test: pemetaan level/zona/pita/kategori ke label sederhana |
| `test/ui/simple/SimpleAdviceMapperTest.kt` | 11 test: ≤ 3 langkah, banner darurat, alasan |
| `test/notification/NotificationHelperTest.kt` | 5 test: teks notifikasi tanpa istilah terlarang |
| `test/ui/dashboard/DashboardViewModelTest.kt` | 5 test |
| `test/data/preferences/UserPreferencesRepositoryTest.kt` | 5 test (termasuk 2 untuk 13E) |
| `test/data/ai/FakeAiChatClientTest.kt`, `test/domain/assistant/AssistantPromptsTest.kt`, `test/data/repository/DefaultAssistantRepositoryTest.kt` | 4 + 6 + 3 test: jawaban ≤ 3 kalimat, aturan menulis AI |
| **13E** `test/domain/pef/PefBaselineTest.kt` | 15 test: hari 1/14/15, 14 hari × 6 vs 5 catatan, 28 hari × 1 vs 0, `bestSoFar` mengabaikan bacaan lama, `isNewBest` tegas `>`, cek ulang H-1 / tepat 6 bulan / null |
| **13E** `test/ui/onboarding/OnboardingViewModelTest.kt` | 6 test: "Belum tahu" → best null + tanggal mulai; validasi angka |
| **13E** ditambah: `PeakFlowViewModelTest`, `SettingsViewModelTest`, `SymptomCheckViewModelTest` (best null → GINA) | mode mencari, tawaran angka baru, ubah manual, cari ulang |

Total setelah `gradlew.bat clean assembleDebug testDebugUnitTest` (16 Des 2026): **38 kelas test, 286 test, 0 gagal**. Setelah perbaikan §11.5 (`gradlew.bat assembleDebug testDebugUnitTest`): **38 kelas test, 288 test, 0 gagal**.

### 11.4 Aturan mutlak setelah Tahap 13E

| Aturan | Hasil cek (16 Des 2026) |
|---|---|
| `!!` di `app/src/main` | 0 |
| `import android` di `domain/` (termasuk `domain/pef/`) | 0 |
| `Text("…")` literal di `ui/` | 0 |
| Istilah terlarang di layar utama (detail mati), dicek uiautomator di emulator | 0 (kecuali "Dibantu AI" di subjudul Asisten dan "Izin Asisten AI" di Profil, sesuai SIMPLE_UX) |
| Tabel, migrasi, rute, izin baru | Tidak ada |
| `CLAUDE.md` < 150 baris | 149 |

### 11.5 Temuan verifikasi emulator (16 Des 2026)

| Temuan | Tindakan |
|---|---|
| Saat mencari angka terbaik, bagian lipat Hasil Cek menulis "Tiupan napas: belum diukur" walau ada tiupan hari itu (tiupan memang tidak dinilai karena angka terbaik belum ada) | **Diperbaiki:** `simpleReasons(…, searchingBestPef)` + string `pef_searching_best` "Sedang mencari angka terbaik"; `RiskResultViewModel` membaca `UserPreferences.isSearchingBestPef`. Test: `SimpleAdviceMapperTest`, `RiskResultViewModelTest` (+1 masing-masing). Dicek di emulator (`docs/screens/simple/03e-hasil-cek-mencari-angka-terbaik.png`) |
| Beranda "Sedang" (US AQI PM2.5, 24 jam) vs Hasil Cek "Polusi saat dicek: baik" (pita PM2.5 jam itu) | Perbedaan skala yang sudah ada sejak awal (QNA no. 23, 41). **Dibiarkan** (keputusan pengguna) |
| S05b: label gauge "HATI-HATI" vs Figma "RISIKO MENENGAH", "Skor gejala" vs "Kontrol GINA", baris metode tanpa "· 10 aturan · centroid", ada bagian "Rekomendasi lengkap" tambahan | **Diperbaiki:** gauge "RISIKO RENDAH/MENENGAH/TINGGI" (`gauge_risk_*`), "Kontrol GINA", "PEF terbaik", baris metode fuzzy "Metode: Fuzzy Mamdani · 10 aturan · centroid" (jumlah aturan dari `AsthmaFuzzyKnowledgeBase.rules.size`; GINA tetap "Metode: GINA (crisp)"). "Rekomendasi lengkap" tetap ada (disetujui). Domain tidak diubah |
| S06c: setelah simpan, isian tiupan dikosongkan, sedangkan Figma masih menampilkan angkanya di belakang lembar | **Dibiarkan** (keputusan pengguna); lembar "Tiupan tertinggi Anda sejauh ini" sudah menampilkan angkanya ("420 L/menit · sebelumnya 400") |
| Ketebalan font lebih tipis dari Figma. Kelima font statis Plus Jakarta Sans (400/500/600/700/800, OFL) sudah ada di `res/font` dan bobotnya benar (dicek dari tabel OS/2 `usWeightClass`, bukan variable font). Penyebabnya `headlineMedium`, `headlineLarge`, `display*`, `titleSmall`, `bodySmall` masih memakai default M3: Regular, atau Medium untuk `titleSmall`. Akibatnya "Hati-hati" dan "Sedang" tampil Regular, padahal di Figma Bold | **Diperbaiki:** semua style di `ui/theme/Type.kt` diberi bobot eksplisit sesuai text style Figma (S03/S05/S06/S07: status Bold 30 → `StatusTextStyle`, kategori polusi Bold 28 → `headlineMedium`, angka tiupan ExtraBold 56, judul kartu SemiBold 16, tautan dan "Tercatat" SemiBold 14 → `titleSmall`, label kartu tiupan SemiBold 14 → `labelLarge`, chip prakiraan SemiBold 13). Tangkapan layar Beranda, Hasil Cek, Polusi, dan Ukur Tiupan Napas diambil ulang |
| Lencana zona di Ukur Tiupan Napas terpotong ("Ba / ik") bila kalimat "Tiupan napas Anda: baik (89% dari terbaik)" panjang | **Diperbaiki:** teks diberi `weight(1f, fill = false)` sehingga teks yang membungkus, bukan lencana |
| Tombol "Tanya Asisten" bergaris abu-abu, sedangkan di Figma S05 garis dan teksnya teal (`primary`) | Belum diubah (di luar permintaan) |

## 12. Penggantian fuzzy menjadi pohon keputusan (23 Des 2026)

Bagian 1–11 mencatat keadaan sebelum tanggal ini. Rujukan ke `domain/fuzzy/`, `FuzzyExacerbationRiskEvaluator`, `GinaSymptomControlEvaluator`, dan `RiskGauge` di sana sudah tidak berlaku. Rincian: `docs/progress/14-pohon-keputusan.md`.

| Butir | Hasil |
|---|---|
| `testDebugUnitTest` di Android Studio | 36 kelas test, 243 test, 0 gagal |
| Emulator (API 37): cek gejala 1 "Ya", tiupan belum ada, PM2.5 22 | Hati-hati; langkah Tidak → Ya → Tidak |
| Versi database, izin, rute | Tidak berubah |
| Belum diuji di emulator | Status Waspada, mode gelap, font 1,3, membuka hasil lama versi fuzzy (baru lewat unit test) |
