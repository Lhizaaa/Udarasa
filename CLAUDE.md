# CLAUDE.md — Udarasa

Aplikasi Android telemonitoring asma + SPK risiko eksaserbasi (pohon keputusan) dengan data kualitas udara.
Tagline: "Asma terkendali, walau udara tak bersahabat." Bahasa UI: Indonesia, untuk orang awam (semua teks di `strings.xml`, istilah sesuai `docs/SIMPLE_UX.md`).

## Aturan mutlak
- Nama paket, kelas, file, rute, tabel DI BAWAH ini wajib dipakai PERSIS (dipakai di worksheet & diagram). Jangan menambah/mengganti nama tanpa diminta.
- Stack: Kotlin, Jetpack Compose, Material 3, MVVM, StateFlow, Navigation Compose, Room (KSP), Retrofit + kotlinx.serialization, DataStore Preferences, WorkManager, Play Services Location. DI manual (`AppContainer`), TANPA Hilt.
- Gradle Kotlin DSL + `gradle/libs.versions.toml`; gunakan versi stabil terbaru yang kompatibel. minSdk 26, compile/targetSdk = SDK stabil terbaru terpasang.
- ViewModel: `private val _uiState = MutableStateFlow(...)` lalu `val uiState: StateFlow<...> = _uiState.asStateFlow()` (atau `stateIn`). Composable memakai `collectAsStateWithLifecycle()`. Event naik lewat lambda (UDF).
- Null safety: dilarang `!!`. Pakai `?.`, `?:`, `let`, `requireNotNull` dengan pesan.
- Setiap Screen dipecah: `XxxScreen(viewModel, onNavigate…)` (stateful) + `XxxContent(uiState, onEvent…)` (stateless, punya `@Preview`).
- KDoc singkat di kelas domain & repository (apa + kenapa). Jangan komentar per baris.
- Setelah tiap tahap: `./gradlew assembleDebug testDebugUnitTest` harus lulus, lalu tulis ringkasan di `docs/progress/NN-nama-tahap.md`.

## Paket `com.udarasa.app` (app/src/main/java/com/udarasa/app/)
```
UdarasaApplication.kt          MainActivity.kt
di/AppContainer.kt
domain/model/   AsthmaControlLevel.kt(enum) ActionZone.kt(enum) RiskLevel.kt(enum) MedicationType.kt(enum) AqiCategory.kt(enum) ThemeMode.kt(enum)
                DecisionStep.kt(data class: pertanyaan + jawaban pohon keputusan)
                GinaQuestion.kt(enum) SymptomCheck.kt PeakFlowReading.kt MedicationLog.kt AirQuality.kt
                RiskInput.kt RiskAssessment.kt UserPreferences.kt            (data class kecuali enum)
domain/evaluator/ AsthmaRiskEvaluator.kt(interface) DecisionTreeRiskEvaluator.kt
domain/usecase/ AssessRiskUseCase.kt
domain/pef/     PefBaseline.kt(object, Tahap 13E: aturan pencarian angka tiupan terbaik & cek ulang 6 bulan)
data/local/     UdarasaDatabase.kt Converters.kt
data/local/entity/ SymptomCheckEntity.kt PeakFlowEntity.kt MedicationLogEntity.kt AirQualityEntity.kt RiskAssessmentEntity.kt
data/local/dao/    SymptomCheckDao.kt PeakFlowDao.kt MedicationLogDao.kt AirQualityDao.kt RiskAssessmentDao.kt
data/remote/    OpenMeteoAirQualityApi.kt   data/remote/dto/AirQualityResponseDto.kt (+ CurrentAirQualityDto, HourlyAirQualityDto)
data/preferences/UserPreferencesRepository.kt   data/location/LocationTracker.kt   data/mapper/Mappers.kt
data/repository/ AsthmaRepository.kt(interface) OfflineFirstAsthmaRepository.kt
                 AirQualityRepository.kt(interface) OfflineFirstAirQualityRepository.kt
data/repository/fake/ FakeAsthmaRepository.kt FakeAirQualityRepository.kt   (dipakai Preview, demo, test)
worker/         AirQualityAlertWorker.kt MedicationReminderWorker.kt WorkScheduler.kt
notification/   NotificationHelper.kt
util/           DateTimeExt.kt
ui/             UdarasaApp.kt AppViewModelProvider.kt
ui/navigation/  Screen.kt(sealed class) TopLevelDestination.kt(enum) UdarasaNavHost.kt
ui/theme/       Color.kt(+UdarasaColors, LocalUdarasaColors) Theme.kt(UdarasaTheme) Type.kt(PlusJakartaSans) Shape.kt
ui/components/  RiskLevelColors.kt AirQualityCard.kt ActionZoneBadge.kt QuickActionCard.kt ForecastChip.kt QuestionCard.kt HistoryItemCard.kt HeroSkyBackground.kt PefInfoSheet.kt
ui/onboarding/  OnboardingScreen.kt OnboardingViewModel.kt        (UiState di file ViewModel)
ui/dashboard/   DashboardScreen.kt DashboardViewModel.kt
ui/symptom/     SymptomCheckScreen.kt SymptomCheckViewModel.kt
ui/peakflow/    PeakFlowScreen.kt PeakFlowViewModel.kt
ui/airquality/  AirQualityScreen.kt AirQualityViewModel.kt       (AirQualityUiState = sealed interface Loading/Success/Error)
ui/result/      RiskResultScreen.kt RiskResultViewModel.kt        (SavedStateHandle "assessmentId")
ui/history/     HistoryScreen.kt HistoryViewModel.kt
ui/medication/  MedicationScreen.kt MedicationViewModel.kt
ui/settings/    SettingsScreen.kt SettingsViewModel.kt
```
UiState: `OnboardingUiState DashboardUiState SymptomCheckUiState PeakFlowUiState AirQualityUiState RiskResultUiState HistoryUiState MedicationUiState SettingsUiState AssistantUiState`.

## Navigasi (`Screen` sealed class, `UdarasaNavHost`)
| Screen object | route | argumen |
|---|---|---|
| Onboarding | `onboarding` | – (start bila `onboardingCompleted=false`) |
| Dashboard | `dashboard` | – (start bila onboarding selesai) |
| SymptomCheck | `symptom_check` | – |
| PeakFlow | `peak_flow` | – |
| AirQuality | `air_quality` | – |
| RiskResult | `risk_result/{assessmentId}` | `assessmentId: Long`, `createRoute(id)` |
| History | `history` | – |
| Medication | `medication` | – |
| Settings | `settings` | – |
`TopLevelDestination` (enum, di `NavigationSuiteScaffold`): DASHBOARD "Beranda", AIR_QUALITY "Polusi", ASSISTANT "Asisten", HISTORY "Riwayat", SETTINGS "Profil" (label Tahap 13; nama enum & rute tetap).

## Domain & SPK
- `AsthmaControlLevel { TERKONTROL, TERKONTROL_SEBAGIAN, TIDAK_TERKONTROL }` + `companion fromScore(score:Int)`: 0 / 1–2 / 3–4 (GINA 2025, 4 pertanyaan 4 minggu terakhir).
- `GinaQuestion { DAYTIME_SYMPTOMS, NIGHT_WAKING, RELIEVER_NEED, ACTIVITY_LIMITATION }` (teks Indonesia, parafrase).
- `ActionZone { HIJAU, KUNING, MERAH }` + `fromPefPercent(p: Double?): ActionZone?` (≥80 HIJAU, ≥50 KUNING, <50 MERAH, null→null).
- `RiskLevel { RENDAH, MENENGAH, TINGGI }` (UI: Aman / Hati-hati / Waspada).
- `MedicationType { PENGONTROL, PELEGA }` (label UI: "Obat pencegah" / "Obat darurat"); pelega >2×/minggu ditandai di `MedicationScreen` & Dashboard.
- `AirQuality(id:Long=0, latitude, longitude, observedAt:Long, pm25:Double?, pm10:Double?, usAqi:Int?, isForecast:Boolean, source:String, usAqiPm25:Int?=null)`; `usAqiPm25` (sub-indeks US AQI PM2.5) dipakai untuk `AqiCategory`, pill AirQualityCard, HeroSkyBackground & titik ForecastChip.
- `AqiCategory` (US AQI → 6 kategori, lihat DESIGN.md §1) + `ThemeMode { SYSTEM, LIGHT, DARK }`.
- `RiskInput(controlScore:Int, pefPercent:Double?, pm25:Double?)`.
- `RiskAssessment(id:Long=0, assessedAt:Long, controlScore:Int, controlLevel, pefPercent:Double?, pm25:Double?, riskLevel, actionZone:ActionZone?, method:String, firedRules:List<String>, recommendations:List<String>)`.
- `interface AsthmaRiskEvaluator { val methodName:String; fun evaluate(input: RiskInput): RiskAssessment }`
  - `DecisionTreeRiskEvaluator` methodName "Pohon Keputusan" (satu-satunya implementasi).
- `AssessRiskUseCase(evaluator)`: `operator fun invoke(input)` → `evaluator.evaluate(input)`.
- Rekomendasi (umum, edukatif, + disclaimer "bukan pengganti dokter"): per RiskLevel, + zona MERAH → "gunakan pelega sesuai rencana aksi; ke IGD bila tidak membaik", + pm25 ≥37.5 → "kurangi aktivitas luar ruang/masker".

### Pohon keputusan (`DecisionTreeRiskEvaluator`) — urutan & angka WAJIB sama
1. Gejala 3–4 "Ya" (TIDAK_TERKONTROL) ATAU tiupan < 50% (MERAH)? Ya → TINGGI, selesai.
2. Gejala 1–2 "Ya" (SEBAGIAN) ATAU tiupan 50–79% (KUNING)? Ya → MENENGAH, Tidak → RENDAH (level sementara).
3. Polusi tinggi, PM2.5 ≥ 55,5 µg/m³ (`PM25_HIGH_THRESHOLD`, kategori "Tidak Sehat" BMKG)? Ya → naik satu tingkat.
- Data yang tidak ada (`pefPercent`/`pm25` null) dilewati; tidak ada metode cadangan terpisah.
- `firedRules` = jalur yang dilewati, `DecisionStep.toText()` = "pertanyaan? → jawaban" (tanpa karakter "|").
- `PM25_ALERT_THRESHOLD` 37,5 (WHO IT-3) tetap untuk saran masker & notifikasi; berbeda tujuan dengan 55,5.
- Vektor uji (gejala, %tiupan, PM2.5): (4,95,10) TINGGI; (1,75,60) TINGGI; (1,75,45) MENENGAH; (0,95,80) MENENGAH; (0,95,10) RENDAH.

## Signature kunci (dipakai di Class/Sequence Diagram — jangan diganti)
- `AsthmaRepository`: `observeAssessments()`, `observeAssessment(id)`, `observeLatestAssessment()`, `observePeakFlows()`, `observeMedicationLogs()`,
  `saveSymptomCheck(check): Long`, `savePeakFlow(valueLpm, personalBestLpm): Long`, `getLatestPeakFlowSince(since): PeakFlowReading?`,
  `saveAssessment(assessment, symptomCheckId, peakFlowId, airQualityId): Long`, `deleteAssessment(id)`, `logMedication(type, puffs, note): Long`, `countRelieverUsesSince(since): Int`.
- `AirQualityRepository`: `observeLatest(): Flow<AirQuality?>`, `observeForecast(): Flow<List<AirQuality>>`, `refresh(latitude, longitude): Result<AirQuality>`, `getLatestCached(): AirQuality?`.
- `UdarasaDatabase`: `symptomCheckDao()`, `peakFlowDao()`, `medicationLogDao()`, `airQualityDao()`, `riskAssessmentDao()`. `UserPreferencesRepository.userPreferences: Flow<UserPreferences>`.
- `SymptomCheckViewModel.onAnswerChange(question: GinaQuestion, value: Boolean)`, `submit()`; `DashboardViewModel.refreshAirQuality()`; `AirQualityViewModel.refresh()`.

## Data
- Room `UdarasaDatabase` (v3, `exportSchema=false`; `MIGRATION_1_2` = `ALTER TABLE air_quality_snapshots ADD COLUMN usAqiPm25 INTEGER`; v2→v3 tanpa migrasi (belum rilis) via `fallbackToDestructiveMigration(dropAllTables = true)`), tabel: `symptom_checks`, `peak_flow_readings`, `medication_logs`, `air_quality_snapshots`, `risk_assessments` (+ `aiExplanation?`), `chat_messages`.
- `risk_assessments`: FK `symptomCheckId`→symptom_checks (CASCADE), `peakFlowId?`→peak_flow_readings (SET_NULL), `airQualityId?`→air_quality_snapshots (SET_NULL); index pada ketiga FK. `Converters`: enum ↔ String, `List<String>` ↔ String ("|").
- Kolom (sesuai ERD): `symptom_checks(id, checkedAt, daytimeSymptoms, nightWaking, relieverNeed, activityLimitation, controlScore)`;
  `peak_flow_readings(id, measuredAt, valueLpm, personalBestLpm, percentOfBest)`; `medication_logs(id, takenAt, type, puffs, note?)`;
  `air_quality_snapshots(id, latitude, longitude, observedAt, fetchedAt, pm25?, pm10?, usAqi?, usAqiPm25?, isForecast, source)`;
  `risk_assessments(id, assessedAt, symptomCheckId, peakFlowId?, airQualityId?, controlScore, pefPercent?, pm25?, riskScore? (kolom lama, tidak dipakai), riskLevel, actionZone?, method, firedRules, recommendations)`.
- `Mappers.kt`: `AirQualityResponseDto.toEntities(fetchedAt: Long): List<AirQualityEntity>`, `XxxEntity.toDomain()`, `Xxx.toEntity()`.
- `SymptomCheckUiState.savedAssessmentId: Long?` → `SymptomCheckScreen` navigasi lewat `LaunchedEffect`. Pola stateless: `SymptomCheckContent(uiState, onAnswerChange, onSubmit)`.
- DAO: `@Insert`/`@Update`/`@Delete`/`@Query`, query list mengembalikan `Flow`.
- Retrofit base `https://air-quality-api.open-meteo.com/`, `@GET("v1/air-quality")` `getAirQuality(latitude, longitude, current="pm2_5,pm10,us_aqi,us_aqi_pm2_5", hourly="pm2_5,pm10,us_aqi,us_aqi_pm2_5", timezone="auto", forecastDays=5, domains="cams_global")`. JSON `ignoreUnknownKeys=true`, semua field angka nullable `Double?`, pakai `utc_offset_seconds` untuk parse waktu ISO lokal. Tanpa API key; atribusi (lisensi Open-Meteo CC BY 4.0: wajib tautan ke open-meteo.com di setiap tempat data tampil) — lengkap di dialog "Sumber data" (AirQualityScreen) & dialog Tentang (SettingsScreen): "Data kualitas udara: Copernicus Atmosphere Monitoring Service (CAMS) via Open-Meteo.com, lisensi CC BY 4.0. Data diolah oleh Udarasa (maksimum harian & kategori AQI)."; footer AirQualityCard: "Perkiraan · diperbarui HH.mm". "Open-Meteo(.com)" & "CC BY 4.0" berupa tautan; kalimat "Data diolah…" di baris kedua memenuhi syarat CC BY 4.0 "indicate if changes were made".
- Backup: `udarasa.db` (+ `-wal`/`-shm`/`-journal`) dan `files/datastore/` dikecualikan dari cloud backup & device transfer (`res/xml/data_extraction_rules.xml` API 31+, `res/xml/backup_rules.xml` API ≤30) — data kesehatan hanya di perangkat (UU PDP).
- `OfflineFirstAirQualityRepository`: refresh → simpan current (isForecast=false) + hourly (true) ke Room dalam transaksi; UI selalu membaca Room (Flow). Error jaringan → `Result.failure`, cache tetap tampil.
- `UserPreferencesRepository` (DataStore): userName, personalBestPef, onboardingCompleted, reminderHour(7), reminderMinute(0), notificationsEnabled, themeMode(SYSTEM), lastLatitude?, lastLongitude?, aiConsentGiven, showCalculationDetails(false, Tahap 13); Tahap 13E: personalBestPef boleh null, pefBaselineStartedAt?, bestPefUpdatedAt?.
- `LocationTracker`: `FusedLocationProviderClient.getCurrentLocation(PRIORITY_BALANCED_POWER_ACCURACY)` (timeout 10 dtk) → `lastLocation` → koordinat terakhir di DataStore, hanya `ACCESS_COARSE_LOCATION`; tanpa izin → `null`. TIDAK ada background location; worker memakai koordinat terakhir di DataStore.
## Worker & notifikasi
- `AirQualityAlertWorker` (CoroutineWorker): periodik 12 jam (CAMS global diperbarui ±12 jam), constraint CONNECTED, unique "air_quality_alert" KEEP, backoff eksponensial; notifikasi bila maks PM2.5 prakiraan 24 jam ≥ 37.5.
- `MedicationReminderWorker`: periodik 24 jam, delay awal ke reminderHour:reminderMinute, unique "medication_reminder" UPDATE.
- `NotificationHelper`: channel "air_quality_alerts" & "medication_reminders"; cek `POST_NOTIFICATIONS` (API 33+).

## Bahasa sederhana (Tahap 13 — WAJIB `docs/SIMPLE_UX.md`, mengalahkan DESIGN/AI_ASSISTANT/ACTIVITY_WINDOW bila berbeda)
- Layar utama tanpa istilah teknis/angka (skor, µg/m³, AQI, α, GINA, PEF, pohon keputusan): status Aman/Hati-hati/Waspada + ≤3 langkah (`ui/simple/SimpleLabels`, `SimpleAdviceMapper`). Angka & langkah pohon keputusan hanya bila `showCalculationDetails` (sakelar "Detail perhitungan" di Profil).
- AI hanya di tab Asisten (maks 3 kalimat, tanpa angka/istilah teknis); `AiExplanationCard` dihapus dari Hasil Cek.
- Acuan visual: Figma halaman `Layar`, frame `S02`–`S11` (sederhana), `S05b`, `S02b`, `S06b`–`S06d`.
## UI/UX — token dari `docs/DESIGN.md` (warna/font/shape/komponen Figma "Udarasa — UI Mockup")
- `UdarasaTheme` (dynamicColor=false, `ThemeMode` dari DataStore), font Plus Jakarta Sans di `res/font`, warna zona `ZoneGreen/ZoneYellow/ZoneRed` + container, warna AQI & langit via `UdarasaTheme.colors`.
- `NavigationSuiteScaffold` (adaptif bar/rail); zona/AQI selalu + label teks, `contentDescription`, target sentuh ≥48dp, splash `core-splashscreen`, onboarding `HorizontalPager` 3 halaman.
- Animasi: `ActionZoneBadge`/`HeroSkyBackground` (`animateColorAsState`), `AnimatedVisibility` di `RiskResultScreen`, haptik saat submit. `LazyColumn` pakai `key` + `animateItem()`.
- Izin runtime via `rememberLauncherForActivityResult` (tanpa Accompanist) di `OnboardingScreen` & `AirQualityScreen`.
## Test (app/src/test/java/com/udarasa/app/)
`testutil/MainDispatcherRule.kt`, `domain/pef/PefBaselineTest.kt`, `ui/onboarding/OnboardingViewModelTest.kt`, `domain/model/DecisionStepTest.kt`, `domain/evaluator/DecisionTreeRiskEvaluatorTest.kt`, `domain/usecase/AssessRiskUseCaseTest.kt`, `ui/symptom/SymptomCheckViewModelTest.kt` (pakai repository Fake).
## Asisten AI (Tahap 10 — detail & nama WAJIB persis `docs/AI_ASSISTANT.md`)
- AI hanya edukasi/penjelasan (hasil tetap dari `AssessRiskUseCase`); konteks tanpa nama/koordinat; persetujuan `aiConsentGiven` (DataStore); darurat → `RedFlagDetector` tanpa AI. `AiChatClient` → `GeminiChatClient` (kunci `BuildConfig.GEMINI_API_KEY`/`GEMINI_MODEL` dari `local.properties`) atau `FakeAiChatClient` (kunci kosong = mode demo).
- Kelas: `domain/model/ChatRole·ChatMessage`, `domain/assistant/AssistantPrompts·AssistantContextBuilder·RedFlagDetector`, `data/ai/AiChatClient·GeminiApi·GeminiChatClient·FakeAiChatClient·dto/GeminiDtos`, `ChatMessageEntity/Dao`, `AssistantRepository/DefaultAssistantRepository`; UI `ui/assistant/` + `ui/components/ChatBubble.kt`, rute `assistant?prompt={prompt}&assessmentId={assessmentId}` (`Screen.Assistant.createRoute`), tab ke-3 "Asisten"; Profil "Izin Asisten AI" (cabut persetujuan), hapus riwayat di layar Asisten.
## Saran waktu aktivitas (Tahap 11 — detail & nama WAJIB persis `docs/ACTIVITY_WINDOW.md`)
- Dihitung kode, bukan AI: jendela geser atas prakiraan PM2.5 per jam (Room) + penilaian ≤24 jam (TINGGI/MERAH → tunda olahraga); ambang 15/37,5/75. Kelas: `domain/model/ActivityAdvice.kt` (ActivityAdviceStatus, Pm25Band, HourlyPm25, ActivityWindow, ActivityAdvice), `domain/activity/ActivityWindowCalculator`, `domain/usecase/GetActivityAdviceUseCase`, `ui/components/ActivityWindowCard·ActivityWindowFormatter`; tanpa izin/rute/tabel baru; test vektor V1–V10.
## Stretch (JANGAN dikerjakan sebelum diminta)
S1 Asisten AI — sudah selesai (Tahap 10). · S2 `report/ReportExporter.kt`: ekspor laporan PDF (`PdfDocument`) + share Intent (opsional, Tahap 12). Pembagian APK tidak dikerjakan.
