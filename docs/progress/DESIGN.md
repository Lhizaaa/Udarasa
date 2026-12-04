# DESIGN.md — Bahasa Visual Udarasa

Sumber kebenaran visual: **Figma "Udarasa — UI Mockup"** → https://www.figma.com/design/2efkoMEyH3qAlYouqxYtnO
Halaman `Layar` (11 frame, 360×800 dp) dan `Token & Komponen` (variabel, gaya teks, komponen). Nama frame = nama Screen di kode.
Tema: **"udara & napas"** — tenang, lega, ramah; teal sebagai warna utama, warna zona hanya untuk makna klinis.

## 1. Warna (`ui/theme/Color.kt`)
Material 3 `ColorScheme` (light / dark). `dynamicColor = false` agar identitas konsisten.

| Peran M3 | Light | Dark |
|---|---|---|
| primary / onPrimary | `#0E7C86` / `#FFFFFF` | `#63D3DB` / `#00363A` |
| primaryContainer / onPrimaryContainer | `#C9EEF0` / `#002F33` | `#0B4F55` / `#C9EEF0` |
| secondary | `#3B7FC4` | `#9CC6F2` |
| secondaryContainer / onSecondaryContainer | `#DCEBFA` / `#0B2E52` | `#1E4A75` / `#DCEBFA` |
| background | `#F4F8F9` | `#0B1517` |
| surface | `#FFFFFF` | `#122023` |
| surfaceContainer | `#EAF2F3` | `#1A2B2E` |
| onSurface / onSurfaceVariant | `#102326` / `#4D6266` | `#E3EEF0` / `#A8BEC2` |
| outline | `#C2D3D6` | `#3C5256` |

Warna tambahan lewat `data class UdarasaColors` + `LocalUdarasaColors` (CompositionLocal), diakses `UdarasaTheme.colors`:

| Token | Light | Dark |
|---|---|---|
| `zoneGreen` / `zoneGreenContainer` / `onZoneGreenContainer` | `#2E9E5B` / `#E2F4E9` / `#0F4D2A` | `#5CC98A` / `#133523` / `#C9F0D8` |
| `zoneYellow` / `zoneYellowContainer` / `onZoneYellowContainer` | `#E8A317` / `#FFF3D6` / `#5A3D00` | `#F5C04E` / `#3D2E08` / `#FFE7B0` |
| `zoneRed` / `zoneRedContainer` / `onZoneRedContainer` | `#D64545` / `#FCE4E4` / `#6B1414` | `#F07B7B` / `#431818` / `#FFD9D9` |
| `skyBaik` / `skySedang` / `skyBuruk` (latar hero) | `#D7F1F5` / `#FFF0CC` / `#F8DCD2` | `#10343A` / `#3A3215` / `#3D2420` |
| AQI (sama di kedua mode) | Baik `#3FB66B` · Sedang `#F2C94C` · Tidak sehat (sensitif) `#F2994A` · Tidak sehat `#E04F4F` · Sangat tidak sehat `#8E5BD6` · Berbahaya `#7A1F3D` | |

`ZoneGreen/ZoneYellow/ZoneRed` di CLAUDE.md = tiga warna `zone*` di atas. `RiskLevel` memakai warna zona: RENDAH→green, MENENGAH→yellow, TINGGI→red.
`AqiCategory` (domain) memetakan US AQI: 0–50 BAIK, 51–100 SEDANG, 101–150 TIDAK_SEHAT_SENSITIF, 151–200 TIDAK_SEHAT, 201–300 SANGAT_TIDAK_SEHAT, ≥301 BERBAHAYA. Hero memakai `skyBaik` (BAIK), `skySedang` (SEDANG & SENSITIF), `skyBuruk` (≥ TIDAK_SEHAT).

## 2. Tipografi (`ui/theme/Type.kt`)
Font **Plus Jakarta Sans** (OFL, karya desainer Indonesia) dibundel di `res/font/`:
`plus_jakarta_sans_regular.ttf`, `_medium`, `_semibold`, `_bold`, `_extrabold` → `val PlusJakartaSans = FontFamily(...)`.

| M3 style | Ukuran / line height | Bobot | Dipakai untuk |
|---|---|---|---|
| displayLarge | 44 / 52 sp, −0.5 | ExtraBold | Angka skor di `RiskGauge`, nilai PEF (56 sp) |
| headlineSmall | 24 / 32 | Bold | Judul layar top-level, sapaan |
| titleLarge | 20 / 28 | SemiBold | TopAppBar, angka statistik |
| titleMedium | 16 / 24 | SemiBold | Judul kartu, pertanyaan GINA |
| bodyLarge / bodyMedium | 16 / 24 · 14 / 20 | Regular | Paragraf |
| labelLarge | 14 / 20 | SemiBold | Tombol, tautan |
| labelMedium | 12 / 16 | Medium | Keterangan, chip |
| labelSmall | 11 / 14, +0.4 | SemiBold | Label huruf kapital (RISIKO MENENGAH) |

## 3. Bentuk, jarak, elevasi (`ui/theme/Shape.kt`)
- `Shapes(small = 12.dp, medium = 20.dp, large = 24.dp, extraLarge = 28.dp)`; tombol & chip `CircleShape`/pill.
- Padding layar 20 dp, jarak antar-kartu 12–16 dp, padding kartu 16–18 dp. Target sentuh ≥ 48 dp.
- Kartu: `surface` + `CardDefaults.cardElevation(2.dp)` (bayangan lembut). Hero langit: tinggi 300 dp, sudut bawah 32 dp.

## 4. Komponen (`ui/components/`)
| Komponen | Spesifikasi |
|---|---|
| `RiskGauge` | Canvas setengah lingkaran 240×140 dp, stroke 18 dp round cap. Track `surfaceContainer`; busur nilai `Brush.sweepGradient`/linear hijau→kuning→merah; panjang = skor/100 × 180°. Knob r 12 dp `surface` + stroke 5 dp warna level. Skor `displayLarge` (koma desimal, mis. 58,7), level `labelSmall` kapital. Animasi `animateFloatAsState(tween(900, FastOutSlowInEasing))`. Skor null (GINA) → tampil label level saja. |
| `ActionZoneBadge` | Pill `zone*Container`, titik 8 dp `zone*`, teks "Zona Kuning" `labelMedium`; warna via `animateColorAsState`. |
| `AirQualityCard` | Header ikon Air + "Kualitas Udara" + lokasi; PM2.5 36 sp + "µg/m³ PM2.5"; pill `surfaceContainer` dengan titik warna AQI + "AQI 124 · Tidak sehat (sensitif)"; footer "Prakiraan · CAMS via Open-Meteo · 07.00 WIB". |
| `QuickActionCard` | Kartu 1/3 lebar, ikon dalam lingkaran 40 dp `primaryContainer`, label `labelMedium`. |
| `ForecastChip` | Kartu 60 dp: hari, titik warna AQI 12 dp, nilai maks PM2.5, satuan. |
| `QuestionCard` | Kartu pertanyaan GINA + `Switch`; saat "Ya" latar `primaryContainer`. Seluruh kartu dapat di-tap (toggle). |
| `HistoryItemCard` | Lencana skor 48 dp (warna zona level), judul "Risiko Menengah", detail "Sab, 5 Des · 07.12 · Fuzzy", chevron. |
| `HeroSkyBackground` | Box latar atas yang warnanya mengikuti `AqiCategory` dengan `animateColorAsState` (latar "bernapas" sesuai udara). |

## 5. Gerak & umpan balik
- **Napas**: `rememberInfiniteTransition` skala gauge 1.00→1.02, siklus 4 s (ritme napas tenang), hanya di Beranda.
- Transisi navigasi: `fadeIn + slideInHorizontally` 250 ms. Daftar memakai `animateItem()` pada `LazyColumn`.
- Haptik `LocalHapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)` saat "Hitung Risiko" & "Simpan".
- Splash: `androidx.core:core-splashscreen`, latar `primary`, ikon aplikasi putih.
- Onboarding: `HorizontalPager` 3 halaman (2 intro + 1 form profil & izin) + indikator titik (aktif 24×8 dp).

## 6. Ikon (Material Icons Rounded, `material-icons-extended`)
Beranda `Home` · Udara `Air` · Riwayat `History` · Profil `Person` · Cek Gejala `FactCheck` · PEF `MonitorHeart` · Obat `Medication` · Lokasi `LocationOn` · Refresh `Refresh` · Info `Info` · Notifikasi `Notifications` · Peringatan `WarningAmber` · Rekomendasi `Lightbulb` · Tema `DarkMode` · Jam `Schedule` · Lanjut `ChevronRight` · Selesai `CheckCircle`.
(Mockup Figma memakai ikon garis serupa; di kode pakai padanan Material di atas.)

## 7. Ikon aplikasi & aksesibilitas
- Adaptive icon: latar `#0E7C86`, foreground glyph `Air` putih. Nama aplikasi "Udarasa".
- Kontras teks ≥ 4.5:1; warna zona/AQI selalu disertai teks; `contentDescription` semua ikon fungsional; uji font scale 1.3 tanpa terpotong; mode gelap mengikuti sistem (Pengaturan dapat memaksa Terang/Gelap).
