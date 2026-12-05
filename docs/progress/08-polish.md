# Tahap 8 — Polish & bukti checklist worksheet

Tanggal: 5 Desember 2026. Rincian polishing dan audit ada di [08a-polish-audit.md](08a-polish-audit.md).

## Hasil build
`./gradlew clean assembleDebug testDebugUnitTest` → **BUILD SUCCESSFUL**: 110 test, 0 gagal, 0 error, 0 dilewati.

| Kelas test (`app/src/test/java/com/udarasa/app/`) | Test |
|---|---:|
| `domain/fuzzy/MamdaniEngineTest` | 16 |
| `domain/fuzzy/MembershipFunctionTest` | 15 |
| `domain/evaluator/GinaSymptomControlEvaluatorTest` | 12 |
| `domain/evaluator/FuzzyExacerbationRiskEvaluatorTest` | 8 |
| `domain/usecase/AssessRiskUseCaseTest` | 7 |
| `data/mapper/MappersTest` | 6 |
| `ui/symptom/SymptomCheckViewModelTest` | 9 |
| `ui/airquality/AirQualityViewModelTest` | 6 |
| `ui/result/RiskResultViewModelTest` | 5 |
| `ui/history/HistoryViewModelTest` | 4 |
| `ui/peakflow/PeakFlowViewModelTest` | 4 |
| `ui/settings/SettingsViewModelTest` | 4 |
| `ui/medication/MedicationViewModelTest` | 3 |
| `worker/WorkSchedulerTest` | 5 |
| `worker/AirQualityAlertWorkerTest` | 4 |
| `ExampleUnitTest` (template, `com.udarasa.app`) | 1 |
| `ExampleUnitTest` paket template bawaan (sisa template, dihapus pada Tahap 9) | 1 |
| **Total: 17 kelas** | **110** |

Path di bawah relatif terhadap `app/src/main/java/com/udarasa/app/`.

## Tabel 3 — OOP Requirement
| Konsep | Bukti di kode |
|---|---|
| Interface | `domain/evaluator/AsthmaRiskEvaluator.kt`: `interface AsthmaRiskEvaluator { val methodName; fun evaluate(input: RiskInput): RiskAssessment }` |
| Implementasi #1 | `domain/evaluator/FuzzyExacerbationRiskEvaluator.kt`: `methodName = "Fuzzy Mamdani"`, memakai `MamdaniEngine` |
| Implementasi #2 | `domain/evaluator/GinaSymptomControlEvaluator.kt`: `methodName = "GINA (crisp)"`, `riskScore = null` |
| Polimorfisme | `domain/usecase/AssessRiskUseCase.kt`: `operator fun invoke(input)` memanggil `evaluate()` lewat tipe `AsthmaRiskEvaluator` |
| Abstract class + inheritance | `domain/fuzzy/MembershipFunction.kt` (`abstract fun degree(x)`), diturunkan oleh `TriangularMF.kt` dan `TrapezoidalMF.kt` (`override fun degree`) |
| Interface repository | `AsthmaRepository`, diimplementasikan oleh `OfflineFirstAsthmaRepository` dan `FakeAsthmaRepository`. `AirQualityRepository`, diimplementasikan oleh `OfflineFirstAirQualityRepository` dan `FakeAirQualityRepository` (`data/repository/`, `data/repository/fake/`) |
| Inheritance framework | `worker/AirQualityAlertWorker.kt`, `worker/MedicationReminderWorker.kt` (`: CoroutineWorker`, `override suspend fun doWork()`); `UdarasaApplication : Application`; setiap ViewModel `: ViewModel()` |
| Sealed | `ui/navigation/Screen.kt` (`sealed class Screen`); `ui/airquality/AirQualityViewModel.kt` (`sealed interface AirQualityUiState` Loading/Success/Error) |
| Visibility | `private val _uiState`/`_controls`/`_refreshState` + `val uiState: StateFlow` di setiap ViewModel; `MamdaniEngine.inputsByName` `private`; `internal fun buildRecommendations` |
| Null safety | `RiskInput.pefPercent/pm25: Double?`; `ActionZone.fromPefPercent(p: Double?): ActionZone?`; `LocationTracker.getCurrentLocation(): Location?` (null tanpa izin); `lastLatitude ?: return null`; `requireNotNull(...) { pesan }`. Jumlah `!!` = 0 |

## Tabel 4 — Coverage Checklist (21 topik)
| # | Topik | Bukti (kelas/file → fungsi) |
|---|---|---|
| 1 | Kotlin essentials: variabel, control flow, fungsi | `MamdaniEngine.infer()` (`if (strength > 0.0)`, `for (i in 0..samples)` di centroid, `if (denominator == 0.0) null`); `TrapezoidalMF.degree()` (`when`); `RiskLevel.fromScore()` (`when`); `AssessRiskUseCase.invoke()` (`if`/`return`) |
| 2 | OOP: class, inheritance, abstract, interface, visibility, override, null safety | Lihat Tabel 3: `MembershipFunction` → `TriangularMF`/`TrapezoidalMF`, `AsthmaRiskEvaluator`, `private val _uiState`, `RiskInput.pefPercent: Double?` |
| 3 | Data class, enum, companion object, extension function, collections | Data class `RiskAssessment`, `RiskInput`, `AirQuality`, `UserPreferences`; enum `RiskLevel`, `ActionZone`, `GinaQuestion`, `AqiCategory`, `TopLevelDestination`; `companion object { fun fromScore() }` di `AsthmaControlLevel`, `RiskLevel`, `ActionZone.fromPefPercent`; extension `AirQualityResponseDto.toEntities()`, `RiskAssessmentEntity.toDomain()`, `RiskAssessment.toEntity()` di `data/mapper/Mappers.kt`, dan `Long.toDayDateLabel()`/`toTimeZoneLabel()` di `util/DateTimeExt.kt`; `List<FuzzyRule>`, `Map<String, Double>` di `MamdaniEngine`/`FuzzyResult` |
| 4 | Lambda, higher-order function, map/filter/sortedBy, scope function | `MamdaniEngine(andOperator: (List<Double>) -> Double = { it.min() })`; di `infer()`: `associate`, `mapNotNull`, `map`, `filter { it.consequent == … }.maxOfOrNull`, `fold`; `HistoryViewModel`: `sortedByDescending { it.assessedAt }` + `filter?.let { … } ?: sorted`; `.apply { description = … }` di `NotificationHelper.createChannels()`; `buildList` di `buildRecommendations()` |
| 5 | Compose basics: `@Composable`, Modifier, Button, TextField, event handler | `SymptomCheckScreen` (`QuestionCard` + `Switch`, `Button(onClick = onSubmit)`); `PeakFlowScreen` (`TextField(onValueChange)`); `OnboardingScreen` dan `SettingsScreen` (`OutlinedTextField`); `MedicationScreen` (`FilledIconButton` ±semprot) |
| 6 | Layout: Column, Row, Box, Scaffold, Material 3 | `SymptomCheckScreen`/`RiskResultScreen`/`MedicationScreen` (`Scaffold` + `TopAppBar` + `bottomBar`); `DashboardScreen` (`Surface`, `PullToRefreshBox`, `Column`, `Row`, `Card`); `RiskGauge` (`Box` + `Canvas`); `UdarasaApp` (`NavigationSuiteScaffold`); `SettingsScreen` (`AlertDialog`, `TimePicker`) |
| 7 | State: remember, rememberSaveable, mutableStateOf, recomposition, hoisting | `PeakFlowScreen`: `rememberSaveable { mutableStateOf(...) }` + `derivedStateOf` (%PEF); `MedicationScreen` (`rememberSaveable` jenis/semprot/catatan); `RiskGauge` (`mutableFloatStateOf`); hoisting `SymptomCheckScreen(viewModel, …)` → `SymptomCheckContent(uiState, onAnswerChange, onSubmit)` (pola sama di 9 layar) |
| 8 | LazyColumn/LazyRow, Card, Material 3 theme | `HistoryScreen` (`LazyColumn` + `key` + `animateItem`, `LazyRow` `FilterChip`); `SymptomCheckScreen`/`MedicationScreen` (`LazyColumn`); `AirQualityScreen` (`LazyRow` `ForecastChip`); `ui/theme/Theme.kt` (`UdarasaTheme`, `LocalUdarasaColors`), `Type.kt` (Plus Jakarta Sans), `Shape.kt` |
| 9 | UI/UX: hierarki visual, konsistensi, aksesibilitas, layout adaptif | `RiskGauge` di atas Beranda; `ActionZoneBadge` (warna + teks); `contentDescription` di `IconButton`, `semantics` di `RiskGauge`/`ForecastChip`, `customActions` hapus di `HistoryScreen`; target ≥ 48 dp; `NavigationSuiteScaffold` (bar ↔ rail) + `widthIn(max = 640.dp)`; mode gelap (`ThemeMode`); diuji pada font 1,3 (lihat 08a) |
| 10 | MVVM: separation of concerns, ViewModel, lifecycle | 9 ViewModel di `ui/*/`; `ui/AppViewModelProvider.kt` (`viewModelFactory { initializer { … } }`); `viewModelScope.launch` di `SymptomCheckViewModel.submit()`; `domain/` murni Kotlin (0 `import android.*`) |
| 11 | UI State + StateFlow + UDF | `SymptomCheckUiState`, `DashboardUiState`, `AirQualityUiState` (sealed); `MutableStateFlow` → `asStateFlow()` dan `combine(...).stateIn(...)` di `DashboardViewModel`/`AirQualityViewModel`/`HistoryViewModel`; `collectAsStateWithLifecycle()` di setiap `XxxScreen`; event naik lewat lambda (`onSubmit`, `onRefresh`, `onAnswerChange`) |
| 12 | Navigation Compose: NavController, NavHost, route, argument | `ui/navigation/UdarasaNavHost.kt` (`NavHost`, 9 `composable`, `navArgument(ARG_ASSESSMENT_ID) { type = NavType.LongType }`); `Screen.RiskResult.createRoute(id)`; `RiskResultViewModel` membaca `SavedStateHandle["assessmentId"]` |
| 13 | Coroutines: suspend, scope, dispatcher, error handling | `OfflineFirstAirQualityRepository.refresh()` (`withContext(ioDispatcher)` + `try/catch` → `Result.failure`, `CancellationException` dilempar ulang); `SymptomCheckViewModel.submit()` (`viewModelScope.launch` + `try/catch`); `UdarasaApplication` (`CoroutineScope(SupervisorJob() + Dispatchers.Default)`); `CoroutineWorker.doWork()` |
| 14 | REST API / HTTP / JSON / Retrofit | `data/remote/OpenMeteoAirQualityApi.kt` (`@GET("v1/air-quality") suspend fun getAirQuality(...)`); `data/remote/dto/AirQualityResponseDto.kt` (`@Serializable`, `CurrentAirQualityDto`, `HourlyAirQualityDto`); `ignoreUnknownKeys = true` |
| 15 | Repository Pattern | Interface `AsthmaRepository`/`AirQualityRepository` + `OfflineFirst*Repository` + `Fake*Repository`; dirakit di `di/AppContainer.kt` |
| 16 | Room: Entity, DAO, Database, CRUD, Flow | `data/local/UdarasaDatabase.kt` (`@Database`, 5 `abstract fun xxxDao()`); 5 entity di `data/local/entity/` (FK CASCADE/SET_NULL + `Index` di `RiskAssessmentEntity`); `RiskAssessmentDao` (`@Insert`, `@Update`, `@Delete`, `@Query … Flow<List<…>>`); `AirQualityDao.replaceSnapshot()` (`@Transaction`); `Converters` |
| 17 | DataStore / offline-first | `data/preferences/UserPreferencesRepository.kt` (`preferencesDataStore`, 9 key, `userPreferences: Flow<UserPreferences>`); UI selalu membaca Room, cache `air_quality_snapshots` tetap tampil saat offline (`AirQualityViewModelTest`, `SymptomCheckViewModelTest.submit_airRefreshFails_stillUsesCachedAirQuality`) |
| 18 | Device feature: permission + location | `data/location/LocationTracker.kt` (`FusedLocationProviderClient.getCurrentLocation(PRIORITY_BALANCED_POWER_ACCURACY)`, cek `ACCESS_COARSE_LOCATION`); `rememberLauncherForActivityResult(RequestPermission)` di `OnboardingScreen`, `AirQualityScreen`, `SettingsScreen` (POST_NOTIFICATIONS) |
| 19 | WorkManager / Notification | `worker/AirQualityAlertWorker.kt` (periodik 12 jam, CONNECTED, KEEP); `worker/MedicationReminderWorker.kt` (24 jam, UPDATE); `worker/WorkScheduler.kt` (`sync`, `enqueueUniquePeriodicWork`); `notification/NotificationHelper.kt` (2 channel, `canPostNotifications()`) |
| 20 | Automated test | 110 unit test di 17 kelas (tabel di atas): mesin fuzzy dengan vektor uji CLAUDE.md, evaluator, use case, mapper, 7 ViewModel (repository Fake + `MainDispatcherRule` + `InMemoryPreferencesDataStore`), dan worker |
| 21 | Compose animation / performance / polishing | `RiskGauge` (`animateFloatAsState` 900 ms + napas `rememberInfiniteTransition`); `ActionZoneBadge`/`HeroSkyBackground`/`QuestionCard` (`animateColorAsState`); `AnimatedVisibility` di `RiskResultScreen` & `PeakFlowScreen`; `animateItem()` + `key` di `LazyColumn`; `derivedStateOf` di `PeakFlowScreen`; haptik `LongPress`; splash `installSplashScreen()` di `MainActivity` |

## Bukti fitur inti (Tabel 6)
| Fitur | Bukti |
|---|---|
| 1. Onboarding & profil | `OnboardingScreen` (`HorizontalPager` 3 halaman, baris izin lokasi/notifikasi), `OnboardingViewModel`, `UserPreferencesRepository.setOnboardingCompleted()`; start destination dipilih di `MainActivity` dari `onboardingCompleted`, lalu diteruskan ke `UdarasaApp` → `UdarasaNavHost` |
| 2. Cek GINA & PEF | `SymptomCheckScreen`/`SymptomCheckViewModel.onAnswerChange()`/`submit()`; `PeakFlowScreen` (%PEF + zona langsung, grafik 7 hari), `PeakFlowViewModel` |
| 3. Kualitas udara | `AirQualityScreen` (kartu kini, `LazyRow` prakiraan 5 hari, refresh, kartu izin, atribusi), `AirQualityViewModel.refresh()`, `OfflineFirstAirQualityRepository` |
| 4. Penilaian risiko + riwayat | `AssessRiskUseCase`, `RiskResultScreen` ("Mengapa hasil ini?" + α, rekomendasi, disclaimer), `HistoryScreen` (filter, geser untuk hapus + dialog) |
| 5. Obat, pengingat, peringatan | `MedicationScreen`/`MedicationViewModel` (tanda pelega > 2×/minggu, juga di Beranda), `MedicationReminderWorker`, `AirQualityAlertWorker`, `NotificationHelper` |

## Perbedaan draf worksheet dengan kode (perlu diperbarui di worksheet)
| Bagian worksheet | Tertulis | Di kode |
|---|---|---|
| Tabel 3 "Bukti tambahan" (visibility) | `MamdaniEngine` menyimpan `inputs, output, rules` sebagai `private val` | Ketiganya `val` publik (konstruktor). Yang `private` hanya `inputsByName`. Ganti contoh visibility dengan `private val _uiState` / `internal fun buildRecommendations`, atau minta kodenya diubah |
| Tabel 3 (null safety) | `crispOutput` dengan `?:` fallback ke GINA di `AssessRiskUseCase` | `AssessRiskUseCase` memakai `if (fuzzy.riskScore == null) gina…`, tanpa `?:`. Contoh `?:` ada di `LocationTracker` (`lastLatitude ?: return null`) dan `HistoryViewModel` |
| Tabel 4 baris 4 | `filter { it.strength > 0 }`; `let/apply` di `AssessRiskUseCase` | `mapNotNull` + `if (strength > 0.0)`, `filter { it.consequent == … }.maxOfOrNull` di `MamdaniEngine.infer()`. `let` di `HistoryViewModel`, `apply` di `NotificationHelper`. `AssessRiskUseCase` tidak memakai scope function |
| Tabel 4 baris 5 & Tabel 9 | `PeakFlowScreen (OutlinedTextField…)` | Sejak Tahap 8A memakai `TextField` bergaris bawah (sesuai Figma). `OutlinedTextField` ada di Onboarding/Settings/Medication |
| Tabel 4 baris 6 | `DashboardScreen (Scaffold, …, TopAppBar)` | Beranda memakai `Surface` + `PullToRefreshBox` + hero (tanpa `TopAppBar`). `Scaffold` + `TopAppBar` ada di `SymptomCheckScreen`/`RiskResultScreen`/`MedicationScreen`/`PeakFlowScreen` |
| 7.2 / 7.3 / Tabel 9 | `RiskResultScreen` … tombol "Selesai" → Dashboard | Tidak ada tombol "Selesai". Kembali lewat panah ← di `TopAppBar` |
| Tabel 9 | `PeakFlowScreen` … `LazyColumn` riwayat | Riwayat PEF berupa kartu grafik batang 7 hari (`HistoryChartCard`) |
| Tabel 9 | Onboarding "tombol Izinkan lokasi & notifikasi" | Dua baris izin yang dapat di-tap (lokasi, notifikasi) di halaman ke-3 pager |

## Catatan
- Sisa paket template bawaan (`MainActivity`, `ui/theme/*`, 2 test contoh) saat itu masih ada dan ikut terhitung (1 test). Sudah dihapus pada Tahap 9 (lihat 09-beranda-figma.md).
- Stretch S1/S2 belum dikerjakan.
