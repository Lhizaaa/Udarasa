# Tahap 5 — Navigasi, Komponen, dan Layar Inti (Figma 01–05)

Tanggal: 5 Desember 2026

## Ringkasan
Aplikasi sekarang bisa dipakai dari ujung ke ujung: splash → onboarding (3 halaman + izin) → Beranda → Cek Gejala →
Hasil Penilaian → kembali ke Beranda dengan gauge terbaru. Layar PEF, Udara, Riwayat, Obat, dan Profil (frame 06–10)
sudah punya rute, tetapi masih menampilkan layar sementara "Segera hadir".

`./gradlew assembleDebug testDebugUnitTest` → **BUILD SUCCESSFUL, 78 test lulus, 0 gagal** (66 test lama + 12 baru).
`grep '!!'` di `app/src/main` dan `app/src/test` → tidak ada hasil.

## Navigasi (`ui/navigation/`)
| Screen | route | Catatan |
|---|---|---|
| `Onboarding` | `onboarding` | start bila `onboardingCompleted = false`; selesai → `dashboard` dengan `popUpTo(onboarding) inclusive` |
| `Dashboard` | `dashboard` | start bila onboarding selesai |
| `SymptomCheck` | `symptom_check` | ke hasil dengan `popUpTo(symptom_check) inclusive` → tombol kembali dari hasil menuju Beranda |
| `RiskResult` | `risk_result/{assessmentId}` | `navArgument(LongType)`, `createRoute(id)`, `ARG_ASSESSMENT_ID` |
| `PeakFlow`, `Medication` | `peak_flow`, `medication` | sementara ("Segera hadir"), dengan tombol kembali |
| `AirQuality`, `History`, `Settings` | `air_quality`, `history`, `settings` | sementara, tab top-level |

- `TopLevelDestination`: DASHBOARD "Beranda" (Home), AIR_QUALITY "Udara" (Air), HISTORY "Riwayat" (History), SETTINGS "Profil" (Person); ikon Rounded saat aktif, Outlined saat tidak.
- `UdarasaApp`: `NavigationSuiteScaffold` (material3-adaptive-navigation-suite 1.5.0, adaptif bar/rail).
  Bilah navigasi hanya tampil di 4 tujuan top-level (`state.show()` / `state.hide()`); warna item aktif = pill `primaryContainer` + label `onSurface` (sesuai Figma).
- Pindah tab: `navigateToTopLevel()` → `popUpTo(dashboard) { saveState }`, `launchSingleTop`, `restoreState`.
- Transisi: `fadeIn + slideInHorizontally` 250 ms (DESIGN §5).
- `MainActivity`: splash ditahan (`setKeepOnScreenCondition`) sampai `UserPreferences` pertama terbaca. `startDestination` disimpan sekali (`rememberSaveable`). Tema `ThemeMode` SYSTEM/LIGHT/DARK → `UdarasaTheme(darkTheme)`.

## `AppViewModelProvider`
`viewModelFactory { initializer { … } }` untuk Onboarding, Dashboard, SymptomCheck, dan RiskResult (`createSavedStateHandle()`).
Dependensi diambil dari `UdarasaApplication.container`; extras tanpa Application → `requireNotNull` dengan pesan.

## Komponen (`ui/components/`, masing-masing `@PreviewLightDark`)
| Komponen | Isi |
|---|---|
| `RiskGauge(score, level, breathing)` | busur 180° dengan gradasi hijau→kuning→merah, knob, skor "58,7", "RISIKO MENENGAH", label 0/100; `animateFloatAsState` 900 ms + napas `rememberInfiniteTransition` (1,00→1,02); skor null (GINA) → hanya label level |
| `ActionZoneBadge(zone)` + `MethodChip(method)` | pill zona (titik + teks) dengan `animateColorAsState` |
| `AirQualityCard(airQuality, placeName, onClick)` | PM2.5, pill AQI (warna + teks kategori), nama wilayah, footer sumber + jam; keadaan kosong |
| `QuickActionCard(icon, label, onClick)` | kartu aksi cepat, target sentuh ≥ 84 dp |
| `QuestionCard(text, supportingText, checked, onCheckedChange)` | seluruh kartu `toggleable(Role.Switch)`, latar `primaryContainer` saat "Ya" |
| `HeroSkyBackground(category, height)` | langit `skyBaik/skySedang/skyBuruk` sesuai kategori AQI, `animateColorAsState` |

## Layar
| Layar | UiState | Perilaku utama |
|---|---|---|
| Onboarding | `OnboardingUiState(name, pefText, nameError, pefError, saveError, isSaving, isCompleted)` | `HorizontalPager` 3 halaman, indikator titik, Lanjut/Lewati. Halaman 3: validasi nama wajib & PEF 50–900 L/menit, izin lokasi perkiraan dan notifikasi (API 33+) via `rememberLauncherForActivityResult` dengan centang bila diberikan, haptik saat "Simpan & Mulai" |
| Dashboard | `DashboardUiState(…, latestAssessment, airQuality, placeName, relieverUsesLast7Days, isRefreshing, airQualityMessage)` | `combine(5 Flow).stateIn`; `refreshAirQuality()` di `init` dan saat pull-to-refresh: lokasi saat ini → fallback koordinat DataStore → `refresh` → nama wilayah (Geocoder). Gauge "bernapas", keadaan kosong, 3 aksi cepat, peringatan pelega > 2× dalam 7 hari |
| SymptomCheck | `SymptomCheckUiState(answers, isSubmitting, savedAssessmentId, errorRes)` + turunan `score`, `controlLevel` | `onAnswerChange(question, value)`, `submit()`, chip "Skor sementara", haptik, navigasi lewat `LaunchedEffect(savedAssessmentId)` |
| RiskResult | `RiskResultUiState(isLoading, assessment, rules, otherReasons, recommendations)` | gauge, 3 tile (Kontrol GINA, % PEF terbaik, PM2.5), "Mengapa hasil ini?" (aturan urut α menurun + bar selebar α berwarna sesuai konsekuen), rekomendasi, disclaimer; tiap bagian `AnimatedVisibility` bertahap 80 ms |

### Alur `SymptomCheckViewModel.submit()`
1. `saveSymptomCheck(check)` → `symptomCheckId`
2. `getLatestPeakFlowSince(now − 24 jam)` → PEF (boleh null)
3. Bila DataStore punya `lastLatitude/lastLongitude` → `airQualityRepository.refresh(...)` (hasil gagal diabaikan)
4. `getLatestCached()` → udara terbaru (boleh null)
5. `assessRiskUseCase(RiskInput(score, pef?.percentOfBest, air?.pm25))` → Fuzzy bila PEF & PM2.5 ada, selain itu GINA
6. `saveAssessment(assessment, symptomCheckId, pef?.id, air?.id)` (ketiga FK)
7. `savedAssessmentId = id` → `SymptomCheckScreen` menavigasi ke `risk_result/{id}`

### Penjelasan aturan di layar hasil
`RiskAssessment.firedRules` tersimpan sebagai teks, misalnya `R5: JIKA kontrol SEBAGIAN DAN PM2.5 SEDANG MAKA risiko MENENGAH (α=0,80)`.
`parseFiredRule()` mengurainya kembali menjadi `FiredRule("R5", 0.80, "MENENGAH", "Kontrol SEBAGIAN & PM2.5 SEDANG")`.
Teks yang tidak cocok (alasan GINA) ditampilkan apa adanya. Kalimat disclaimer domain (`RECOMMENDATION_DISCLAIMER`) disaring dari daftar rekomendasi karena sudah tampil sebagai baris info di bawah.

## Test baru
| File | Kasus |
|---|---|
| `testutil/MainDispatcherRule.kt` | `StandardTestDispatcher` sebagai `Dispatchers.Main` |
| `ui/symptom/SymptomCheckViewModelTest.kt` (7) | state awal; skor & level berubah; PEF 375/500 + PM2.5 45 → Fuzzy 58,66 MENENGAH dengan ketiga FK tercatat; cek gejala tersimpan dengan skor benar; tanpa PEF → GINA; PEF > 24 jam diabaikan; refresh udara gagal → tetap memakai cache |
| `ui/result/RiskResultViewModelTest.kt` (5) | parsing aturan; teks GINA → null; urutan α (R5 .80, R8 .33, R6 .20, R9 .20) & disclaimer tersaring; asesmen GINA; asesmen tidak ada |

Test ViewModel memakai repository Fake, use case asli, dan DataStore asli di folder sementara (dispatcher uji → deterministik).

## Verifikasi di emulator (Pixel, API 37)
- Onboarding: halaman intro sesuai frame 01; halaman profil sesuai frame 02. Validasi error tampil, dialog izin lokasi & notifikasi muncul, centang muncul setelah diizinkan.
- Beranda: data Open-Meteo asli tersimpan & tampil (cache langsung muncul saat aplikasi dibuka ulang); nama wilayah dari Geocoder; keadaan kosong sebelum ada penilaian.
- Cek Gejala → Hasil: skor sementara berubah saat switch diketuk; hasil GINA (belum ada PEF karena layar PEF belum dibuat); tombol kembali → Beranda dengan gauge terbaru.
- Mode gelap: semua layar terbaca baik.
- Jalur Fuzzy di UI baru bisa dicoba setelah layar PEF (Tahap berikutnya); sudah diverifikasi lewat unit test dan Preview.

## Catatan
- Nama baru di luar daftar CLAUDE.md, semuanya pendukung (tidak mengganti nama yang ada):
  - `LocationTracker.getLocalityName()`
  - `RECOMMENDATION_DISCLAIMER`
  - `util/DateTimeExt.kt`
  - `navigateToTopLevel()`
  - `parseFiredRule()` / `toRiskResultUiState()`
  - ekstensi label/warna (`RiskLevel.labelRes()`, `AqiCategory.color()`, dll.)
  - `MethodChip`
  - `RiskResultViewModelTest`
- Cache udara dipakai apa adanya sesuai alur yang disepakati (tanpa batas umur data). Bila nanti perlu, bisa ditambah syarat `observedAt` ≤ 12 jam.
- Label zona waktu memakai pola `zzz`: di emulator (zona `Asia/Bangkok`) tampil "GMT+07:00"; di perangkat berzona `Asia/Jakarta` diharapkan "WIB" (belum dicek di perangkat).
- Di emulator, `getCurrentLocation` bisa lambat (±20 detik) bila belum ada lokasi; indikator pull-to-refresh tampil selama itu dan cache tetap terlihat.
- Berikutnya: frame 06–10 (PEF, Udara + `ForecastChip`, Riwayat + `HistoryItemCard`, Obat, Profil), worker & notifikasi.
