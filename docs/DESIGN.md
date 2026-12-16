# DESIGN.md — Bahasa Visual Udarasa

Sumber kebenaran visual: **Figma "Udarasa — UI Mockup"** → https://www.figma.com/design/2efkoMEyH3qAlYouqxYtnO
Halaman `Layar` (12 frame, 360×800 dp, termasuk "11 Tanya Udarasa") dan `Token & Komponen` (variabel, gaya teks, komponen). Nama frame = nama Screen di kode.
> **Tahap 13:** label, teks, dan susunan layar untuk pengguna awam mengikuti `docs/SIMPLE_UX.md` (mengalahkan dokumen ini bila berbeda); acuan visualnya frame Figma `S02`–`S11` (sederhana) dan `S05b Hasil Cek – Detail perhitungan` di baris "Tahap 13". Token warna, font, bentuk, dan gerak di bawah tetap berlaku.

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
| displayMedium / displaySmall | 40 / 48 · 36 / 44, −0.5 | ExtraBold | (cadangan) |
| headlineLarge / headlineMedium | 32 / 40 · 28 / 36, −0.2 | Bold | Kategori polusi ("Sedang", Figma Bold 28) |
| `StatusTextStyle` | 30 / 38, −0.2 | Bold | Status Aman/Hati-hati/Waspada (Figma S03/S05) |
| headlineSmall | 24 / 32, −0.2 | Bold | Judul layar top-level, sapaan |
| titleLarge | 20 / 28 | SemiBold | TopAppBar, angka statistik |
| titleMedium | 16 / 24 | SemiBold | Judul kartu, pertanyaan GINA |
| titleSmall | 14 / 20, +0.1 | SemiBold | Tautan kartu, chip prakiraan (13 sp) |
| bodyLarge / bodyMedium / bodySmall | 16 / 24 · 14 / 20 · 12 / 16 | Regular | Paragraf |
| labelLarge | 14 / 20, +0.1 | SemiBold | Tombol, tautan, label kartu tiupan |
| labelMedium | 12 / 16, +0.2 | Medium | Keterangan, chip |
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
| `ChatBubble` | Pesan pengguna: rata kanan, `primaryContainer`, sudut 20 dp (kanan-bawah 6 dp). Pesan asisten: rata kiri, `surface` + bayangan, avatar lingkaran 28 dp `primaryContainer` berisi ikon ✨ (`AutoAwesome`), sudut kiri-bawah 6 dp. Varian darurat: `zoneRedContainer` + ikon `WarningAmber`. Lebar maks 80%. |
| `AiExplanationCard` | **Dihapus di Tahap 13** (diganti tombol "Tanya Asisten"). Spesifikasi lama: kartu di Hasil Risiko (Figma "05 Hasil Risiko"), di antara statistik dan kartu detail teknis: `surface` + garis tepi 1 dp `primaryContainer`; header avatar ✨ 28 dp + "Penjelasan sederhana" `titleMedium` + badge "AI" (`surfaceContainer`). Keadaan awal: tombol tonal "✨ Jelaskan dengan bahasa sederhana". Memuat: shimmer 3 baris. Terisi: 2–3 kalimat `bodyMedium`, label `labelSmall` "Dibuat AI · bisa keliru", tombol teks "Tanya lebih lanjut ›". Gagal: pesan ramah + "Coba lagi". Offline: tombol nonaktif + "Butuh internet" (penjelasan tersimpan tetap tampil). |
| `AiConsentDialog` | `AlertDialog` persetujuan data AI (ikon `PrivacyTip`), dipakai bersama layar Tanya dan Hasil Risiko; tidak tertutup saat ketuk di luar; "Setuju" / "Tidak sekarang" (tidak ada data dikirim). |
| Kartu detail teknis (Hasil Risiko) | **Tahap 13:** bagian lipat "Kenapa hasilnya begini?" (default tertutup) berisi 3 baris kata; kartu aturan α hanya tampil di Detail perhitungan. Lama: judul "Detail teknis (aturan fuzzy)" untuk metode fuzzy, "Detail teknis (GINA)" untuk metode GINA; header bisa diketuk (≥ 48 dp) dengan chevron berputar, isi dilipat dengan `AnimatedVisibility`, default terbuka. |
| `ActivityWindowCard` | Kartu di layar Udara (di bawah kartu PM2.5, di atas prakiraan 5 hari). Header ikon `DirectionsWalk` dalam lingkaran 40 dp `primaryContainer` + "Waktu terbaik aktivitas luar" `titleMedium` + subjudul "Prakiraan hari ini · jendela 2 jam" `labelMedium`; rentang "07.00–09.00" `titleLarge` + pill status (Disarankan = `zoneGreenContainer`, Hati-hati = `zoneYellowContainer`, Di dalam ruangan/Tunda = `zoneRedContainer`); teks saran `bodyMedium`; `FilterChip` 1 jam · 2 jam · 3 jam; `Pm25HourlyStrip`; baris "Hindari 18.00–20.00 · PM2.5 maks 46 µg/m³" (`WarningAmber`, `onSurfaceVariant`); footer `labelSmall` "Dihitung dari prakiraan PM2.5 (CAMS) · bukan AI · bukan pengganti saran dokter" (versi panjang, lebih lengkap dari mockup). |
| `Pm25HourlyStrip` | Satu batang per jam dari jam berjalan s.d. 19.00 (maks. 14; isi = `ActivityAdvice.hours`), lebar sama, jarak 3 dp, tinggi 12–48 dp sebanding PM2.5 (maks skala 75), sudut 4 dp, warna `Pm25Band` (≤15 AQI Baik, ≤37,5 Sedang, ≤75 Tidak sehat (sensitif), >75 Tidak sehat); jendela terbaik dibingkai stroke 2 dp `primary` sudut 8 dp; label tiap 3 jam `labelSmall`; legenda titik "≤15 Baik · ≤37,5 Sedang · >37,5 Buruk". `contentDescription` merangkum jendela terbaik (warna bukan satu-satunya informasi). |
| `SimpleStatusCard` (Tahap 13) | Kartu status besar di Beranda & Hasil Cek: latar `zone*Container`, ikon 40 dp, kata status `headlineSmall` (Aman/Hati-hati/Waspada), satu kalimat `bodyLarge`. Tanpa skor kecuali Detail perhitungan. |
| `HeroSkyBackground` | Box latar atas yang warnanya mengikuti `AqiCategory` dengan `animateColorAsState` (latar "bernapas" sesuai udara). |

## 5. Gerak & umpan balik
- **Napas**: `rememberInfiniteTransition` skala gauge 1.00→1.02, siklus 4 s (ritme napas tenang), hanya di Beranda.
- Transisi navigasi: `fadeIn + slideInHorizontally` 250 ms. Daftar memakai `animateItem()` pada `LazyColumn`.
- Haptik `LocalHapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)` saat "Hitung Risiko" & "Simpan".
- Splash: `androidx.core:core-splashscreen`, latar `primary`, ikon aplikasi putih.
- Onboarding: `HorizontalPager` 3 halaman (2 intro + 1 form profil & izin) + indikator titik (aktif 24×8 dp).
- Layar **Tanya** (frame Figma "11 Tanya Udarasa"): banner disclaimer `surfaceContainer`, chip saran `AssistChip`, indikator mengetik 3 titik berdenyut, kolom input pill + tombol kirim lingkaran `primary` 48 dp.
- Bilah navigasi **5 item**: Beranda · **Polusi** · **Asisten** · Riwayat · Profil (Tahap 13; Asisten di tengah, ikon `ChatBubbleOutline`). Kartu risiko Beranda: chip kedua = "✨ Tanya kenapa?" (`primaryContainer`, ikon `AutoAwesome`) menggantikan chip metode → Tanya dengan prompt "Kenapa risiko saya <level> hari ini?"; tautan "Lihat alasan & rekomendasi" tetap. Chip metode tetap ada di Hasil Risiko.
- **Saran waktu aktivitas** (Tahap 11, dihitung kode): kartu `ActivityWindowCard` di frame "07 Udara" (kini layar gulir, tinggi 1095); di Beranda baris `surfaceContainer` sudut 16 dp di bawah `AirQualityCard`: ikon `DirectionsWalk` + "Aktivitas luar terbaik" `labelMedium` + "07.00–09.00" `labelLarge` + chevron → tab Udara (komponen Figma `ActivityRow`; frame "03 Beranda"/"03b" kini layar gulir, tinggi 850). Contoh mockup: risiko Menengah → status "HATI-HATI" (`zoneYellowContainer`), jendela 13.00–15.00. Saat status `POSTPONE_HEALTH` baris Beranda berbunyi "Tunda olahraga hari ini" (tanpa jam) dan notifikasi PM2.5 tinggi tidak menyertakan "Waktu terbaik".

## 6. Ikon (Material Icons Rounded, `material-icons-extended`)
Beranda `Home` · Udara `Air` · Riwayat `History` · Profil `Person` · Cek Gejala `FactCheck` · PEF `MonitorHeart` · Obat `Medication` · Lokasi `LocationOn` · Refresh `Refresh` · Info `Info` · Notifikasi `Notifications` · Peringatan `WarningAmber` · Rekomendasi `Lightbulb` · Tema `DarkMode` · Jam `Schedule` · Lanjut `ChevronRight` · Selesai `CheckCircle` · Asisten `ChatBubbleOutline` (Tahap 13; sebelumnya `AutoAwesome`) · Kirim `Send` · Hapus riwayat `DeleteOutline` · Aktivitas luar `DirectionsWalk`.
(Mockup Figma memakai ikon garis serupa; di kode pakai padanan Material di atas.)

## 7. Ikon aplikasi & aksesibilitas
- Adaptive icon: latar `#0E7C86`, foreground glyph `Air` putih. Nama aplikasi "Udarasa".
- Kontras teks ≥ 4.5:1; warna zona/AQI selalu disertai teks; `contentDescription` semua ikon fungsional; uji font scale 1.3 tanpa terpotong; mode gelap mengikuti sistem (Pengaturan dapat memaksa Terang/Gelap).
