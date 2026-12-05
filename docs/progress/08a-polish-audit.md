# Tahap 8A — Test ViewModel, polishing DESIGN.md, audit

Tanggal: 5 Desember 2026

## Hasil build
`./gradlew assembleDebug testDebugUnitTest --rerun-tasks` → **BUILD SUCCESSFUL, 110 test lulus, 0 gagal, 0 error** (17 kelas test; 108 lama + 2 baru).

## 1. `SymptomCheckViewModelTest`
`testutil/MainDispatcherRule.kt` dan sebagian besar test sudah ada sejak Tahap 5, berisi:
- skenario fuzzy lengkap: 58,658, MENENGAH, ketiga FK tersimpan;
- fallback GINA tanpa PEF;
- PEF lebih dari 24 jam diabaikan;
- refresh udara gagal → memakai cache.

Yang ditambahkan:

| Test | Kondisi | Harapan |
|---|---|---|
| `submit_withPefButNoPm25_fallsBackToGina` | PEF 375/500 ada, cache udara berisi `pm25 = null` | `savedAssessmentId` terisi, metode **GINA (crisp)**, `riskScore` null, `pefPercent` 75, `pm25` null, FK PEF & udara tetap tersimpan |
| `submit_withPefAndNoAirCache_fallsBackToGina` | PEF ada, belum pernah ada data udara (`getLatestCached() == null`) | `savedAssessmentId` terisi, metode GINA, `airQualityId` null |

- Pembungkus khusus test `CachedAirQualityRepository(delegate, cached) : AirQualityRepository by delegate`. Polanya sama dengan `RecordingAsthmaRepository`. `FakeAirQualityRepository` dan kode main tidak diubah.
- Nama metode dibandingkan lewat `FuzzyExacerbationRiskEvaluator.methodName` dan `GinaSymptomControlEvaluator.methodName`, tidak lagi lewat string literal.

## 2. Polishing terhadap DESIGN.md + Figma
**Cara membandingkan:**
- Frame Figma (03, 03b, 04–10) diambil lewat `get_screenshot`.
- Pembandingnya tangkapan emulator `Medium_Phone_3` (411 dp) dengan data: Raka/500, PEF 375, 1 jawaban "Ya", lokasi Yogyakarta, data udara Open-Meteo asli.

| # | Temuan | Perbaikan |
|---|---|---|
| 1 | **Catat PEF**: Figma memakai label di atas, angka besar di tengah, dan garis bawah teal. Kode memakai `OutlinedTextField` berkotak | Diganti `TextField` transparan dengan indikator `primary`, label teks di tengah, lebar maks 240 dp. Baris "75% dari terbaik" + badge zona ditengahkan. Label dipasang lewat `semantics { contentDescription }` agar TalkBack tetap membacanya |
| 2 | **Catat Obat**: Figma memakai trek pil `surfaceContainer` dengan pilihan aktif berupa pil `surface` timbul. Kode memakai `SegmentedButton` M3 bergaris dengan ikon centang | `TypeSelector` dibuat dari `Row` + `selectableGroup()` dan `Surface(selected, onClick)` `CircleShape` (shadow 2 dp untuk pilihan aktif), dengan `Role.RadioButton` dan tinggi ≥ 48 dp |
| 3 | **Prakiraan 5 hari**: di ponsel 411 dp, kelima chip (60 dp) tidak mengisi lebar baris seperti di Figma | Lebar chip dihitung dari ruang tersedia (`BoxWithConstraints`, 5 chip mengisi baris) sebagai **lebar minimum** |
| 4 | Gerak napas `RiskGauge` memakai `LinearEasing`, terasa kaku | Diganti `FastOutSlowInEasing` (tetap 1,00→1,02, siklus 4 s, hanya `breathing = true` di Beranda; layar Hasil tidak) |
| 5 | Haptik: DESIGN §5 menulis `LongPress`, kode memakai `Confirm` | Disamakan menjadi `HapticFeedbackType.LongPress` di Cek Gejala, PEF, Obat, dan Onboarding |
| 6 | Footer waktu tampil "12.00 GMT+07:00" | Bukan bug. Emulator memakai zona `Asia/Bangkok`. Setelah zona diganti `Asia/Jakarta`, tampil **"12.00 WIB"** sesuai Figma. Kode tidak diubah |

Layar lain sudah sesuai Figma (warna, font Plus Jakarta Sans, jarak 20 dp, kartu 2 dp, pill, hero langit):
- Beranda, Hasil, Cek Gejala, Udara, Riwayat, Profil.
- Perbedaan yang disengaja:
  - ikon garis di mockup → ikon Material Rounded (DESIGN §6);
  - baris rata-rata di chip prakiraan (tambahan Tahap 6);
  - judul switch "Notifikasi" (menggabungkan pengingat & peringatan).

### Mode gelap (frame "03b")
Beranda, Udara, Hasil, dan Profil dicek dengan `cmd uimode night yes`:
- latar `#0B1517`, kartu `surface` gelap;
- hero `skySedang` gelap;
- track gauge `surfaceContainer`;
- badge Zona Kuning `zoneYellowContainer` gelap.

Semuanya cocok dengan 03b. Kontras teks dan warna zona/AQI tetap terbaca.

### Font scale 1,3
Dicek dengan `settings put system font_scale 1.3` di Beranda, Udara, Riwayat, Profil, PEF, Obat, dan Cek Gejala.

| Temuan | Perbaikan |
|---|---|
| `ForecastChip` "rata² 102" terbungkus dua baris → tinggi chip tidak seragam, lalu terpotong saat lebar tetap | Chip `widthIn(min = 60.dp)` (bukan `width`), teks rata-rata `maxLines = 1, softWrap = false`, padding horizontal 4 dp. Bila tidak muat, baris chip bisa digeser (`LazyRow`) |

Filter Riwayat ("Tinggi") masuk ke luar layar pada 1,3. Ini wajar karena barisnya `LazyRow` yang bisa digeser. Tidak ada teks lain yang terpotong.

Preview baru: `@Preview(fontScale = 1.3f)` pada `DashboardContent`, `RiskResultContent`, `SymptomCheckContent`, dan `AirQualityContent`.

### Tablet (`NavigationSuiteScaffold` → rail)
Emulator diubah ke 2560×1600 @ 320 dpi (`wm size`/`wm density`, lebar 1280 dp). Cara ini setara dengan `Medium_Tablet` untuk kelas ukuran jendela.
- Navigasi berubah menjadi **navigation rail** di kiri. Konten Beranda, Udara, Riwayat, dan Profil dibatasi 640 dp di tengah.

| Temuan | Perbaikan |
|---|---|
| `HistoryScreen`: `fillMaxSize()` dipasang **sebelum** `widthIn(max = 640.dp)`, sehingga batas lebar tidak berlaku | Urutan diganti `align → widthIn(max) → fillMaxSize` |
| `SymptomCheckScreen`: `LazyColumn` belum dibatasi lebarnya | Dibungkus `Box(TopCenter)` + `widthIn(max = 640.dp)` |
| Tombol bawah "Hitung Risiko", "Simpan", "Catat" melebar penuh 1280 dp | Dibungkus `Box(Center)` + `widthIn(max = 640.dp)` |

Preview baru: `@Preview(device = Devices.TABLET)` pada `DashboardContent`.

### Pemeriksaan lain
- **`LazyColumn`**: semua `item`/`items` punya `key` + `animateItem()` (Cek Gejala, Riwayat, Obat, chip prakiraan). Chip filter Riwayat ditambah `animateItem()`.
- **`contentDescription`**: semua ikon fungsional punya label dari `strings.xml`:
  - `IconButton` kembali, refresh, notifikasi, ±semprot;
  - gauge, chip prakiraan, dan swipe-hapus memakai semantics/`customActions`.
  - ~35 `contentDescription = null` yang tersisa adalah ikon dekoratif di samping teks (benar untuk TalkBack).
- **Target sentuh**: `IconButton`/`FilledIconButton` 48 dp, tombol utama 52 dp, baris Profil ≥ 64 dp, segmen Obat ≥ 48 dp, `QuestionCard`/`QuickActionCard` > 48 dp.
- **Teks/warna hardcode**:
  - tidak ada `Color(0x…)` di luar `ui/theme`;
  - tidak ada teks literal di Composable;
  - teks di preview `QuestionCard`/`QuickActionCard` diganti `stringResource(...)`;
  - preview `MethodChip` dan `RiskResultScreen` tidak lagi memakai string metode literal.

## 3. Audit
| Pemeriksaan | Hasil |
|---|---|
| `grep '!!'` di semua `.kt` (`app/src`) | **0** |
| `MutableStateFlow` publik | **0**: 14 deklarasi, semuanya `private` (`_uiState`/`_controls`/… di ViewModel, state Fake repository) |
| `import android.*` di `domain/` | 0 |
| `collectAsState()` tanpa lifecycle | 0; semua `XxxScreen` memakai `collectAsStateWithLifecycle` |
| `XxxContent` tanpa `@Preview` | 0 |
| `Color(0x…)` di luar `ui/theme` (paket `com.udarasa.app`) | 0 |

**Temuan yang belum diperbaiki:** sisa template Android Studio dari commit pertama di paket `com.example.udarasa`:
- `app/src/main/java/com/example/udarasa/` (`MainActivity`, `ui/theme/Color.kt`/`Theme.kt`/`Type.kt`);
- `app/src/test/java/com/example/udarasa/ExampleUnitTest.kt`;
- `app/src/androidTest/java/com/example/udarasa/ExampleInstrumentedTest.kt`.

Paket ini tidak dirujuk manifest atau kode mana pun, tetapi ikut dikompilasi ke APK (berisi `Color(0x…)` dan teks "Android"). Penghapusan (`git rm -r`) ditolak oleh pengaman mode otomatis, sehingga masih menunggu persetujuan pengguna.

## Catatan
- Emulator 5556 sempat gagal boot (crash 139, lalu macet *offline*). Berhasil di-cold boot dengan `-no-snapshot -gpu swiftshader_indirect`. Data aplikasi kosong sehingga onboarding diulang.
- Zona waktu emulator dibiarkan `Asia/Jakarta`. Ukuran layar, density, font scale, dan mode malam sudah dikembalikan.
- Nama tambahan (tidak mengganti nama CLAUDE.md):
  - di main: `FORECAST_VISIBLE_DAYS` (privat);
  - di test: `CachedAirQualityRepository`, `createViewModel`, `fuzzyMethod`, `ginaMethod`.
