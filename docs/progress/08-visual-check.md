# 08 — Verifikasi visual terhadap Figma "Udarasa — UI Mockup"

Status: `./gradlew assembleDebug testDebugUnitTest` **lulus** (124 test, 18 kelas, 0 gagal; test dijalankan ulang dengan `--rerun`). `!!` = 0.

## Cara pengambilan
- **Aplikasi**
  - Emulator uji tersendiri `Udarasa_Check`: API 36, 1080×2400, density 480 = **360×800 dp**, sama dengan frame Figma.
  - Zona waktu Asia/Jakarta. Lokasi Yogyakarta dari *test provider* `cmd location`.
  - Screenshot dengan `adb exec-out screencap -p > docs/screens/NN-nama.png`.
  - Emulator pengguna (`Medium_Phone_3` / `Medium_Phone` dari Android Studio) tidak disentuh.
- **Figma**
  - `get_screenshot` (hanya baca) pada halaman `Layar`, disimpan di `docs/screens/figma/NN-nama.png` (360×800, 05 = 360×932).
- **Data contoh disamakan dengan mockup** bila memungkinkan:
  - nama Raka, PEF terbaik 500;
  - PEF 375 (75%), cek gejala skor 1;
  - pelega >2×/minggu.
- **Data yang berbeda:** PM2.5 berasal dari data nyata CAMS hari itu (14 µg/m³, AQI PM2.5 108), bukan 45/124 seperti di mockup. Perbedaan angka seperti ini tidak dihitung sebagai perbedaan desain.

| Layar | Aplikasi | Figma |
|---|---|---|
| 01 Onboarding – Intro | `docs/screens/01-onboarding-intro.png` | `docs/screens/figma/01-onboarding-intro.png` |
| 02 Onboarding – Profil | `02-onboarding-profil.png` | `figma/02-onboarding-profil.png` |
| 03 Beranda | `03-beranda.png` | `figma/03-beranda.png` |
| 03b Beranda – Mode Gelap | `03b-beranda-gelap.png` | `figma/03b-beranda-gelap.png` |
| 04 Cek Gejala | `04-cek-gejala.png` | `figma/04-cek-gejala.png` |
| 05 Hasil Risiko | `05-hasil-risiko.png` + `05b-hasil-risiko-gulir.png` | `figma/05-hasil-risiko.png` |
| 06 Catat PEF | `06-catat-pef.png` | `figma/06-catat-pef.png` |
| 07 Udara | `07-udara.png` | `figma/07-udara.png` |
| 08 Riwayat | `08-riwayat.png` | `figma/08-riwayat.png` |
| 09 Catat Obat | `09-catat-obat.png` | `figma/09-catat-obat.png` |
| 10 Profil | `10-profil.png` | `figma/10-profil.png` |

Screenshot aplikasi di atas adalah hasil **setelah** perbaikan. Layar yang diperbaiki (01, 02, 06, 07, 08, 09) diambil ulang.

## Tabel perbandingan

Kriteria:
- **Besar** = warna, font, susunan, komponen hilang/terpotong → diperbaiki.
- **Kecil** = selisih jarak beberapa dp, ikon Material vs ikon garis (DESIGN §6), isi teks/data → dicatat saja.

| Layar | Perbedaan | Tingkat | Rencana perbaikan / status |
|---|---|---|---|
| 01 Intro | Titik dekorasi kanan atas merah marun (`colorScheme.tertiary`, tidak didefinisikan di DESIGN), Figma biru | **Besar** (warna) | ✅ Diperbaiki → `colorScheme.secondary` (#3B7FC4) di `OnboardingScreen` |
| 01 Intro | Ikon angin Material terisi vs ikon garis | Kecil | Dicatat (DESIGN §6 memakai Material Icons Rounded) |
| 01 Intro | Tombol "Lanjut"/"Lewati" ±36 dp lebih tinggi: status bar Android 24 dp vs 36 dp di mockup, dan ada padding gesture bar | Kecil | Dicatat |
| 02 Profil | Kolom isian `OutlinedTextField` (label menempel di garis tepi, latar `background`); Figma: kotak putih bergaris dengan label kecil teal **di dalam** kotak | **Besar** (komponen beda gaya) | ✅ Diperbaiki → komponen baru `UdarasaTextField` (di `ui/components/QuestionCard.kt`): `TextField` latar `surface`, garis `outline` 1 dp (fokus/eror 2 dp), label `primary`, teks bantuan `labelMedium` rata kiri. Dipakai di Onboarding, Catat Obat, dan dialog Ubah profil |
| 02 Profil | Tinggi kolom 56 dp vs 71 dp; jarak antarkolom 12 vs 16 dp | Kecil | Dicatat |
| 02 Profil | Judul izin ("Lokasi perkiraan") bobot Regular vs SemiBold; ikon izin terisi vs garis | Kecil | Dicatat |
| 03 Beranda | Konten ±12 dp lebih tinggi karena status bar 24 dp | Kecil | Dicatat |
| 03 Beranda | Kartu udara ±20 dp lebih tinggi karena baris "AQI PM2.5 (rata-rata 24 jam)" (keputusan 9B-3); kartu peringatan pelega perlu digulir sedikit | Kecil (disengaja) | Dicatat |
| 03 Beranda | Lonceng 48 dp vs 44 dp (target sentuh); jarak antarkartu 12 vs 10 dp (sesuai permintaan) | Kecil (disengaja) | Dicatat |
| 03 Beranda | Ikon aksi cepat & bilah navigasi Material vs ikon garis | Kecil | Dicatat |
| 03b Gelap | Gradasi busur gauge memakai warna zona mode gelap (lebih pastel); isi knob `surface` gelap vs putih di mockup | Kecil | Dicatat |
| 04 Cek Gejala | Thumb `Switch` saat "Tidak" lebih pucat (default M3 `outline`) vs abu gelap di mockup | Kecil | Dicatat |
| 04 Cek Gejala | Judul TopBar mulai di x 56 vs 68 dp | Kecil | Dicatat |
| 05 Hasil | Susunan (gauge, badge, 3 statistik, "Mengapa hasil ini?" dengan bar α, Rekomendasi, disclaimer) sama | – | – |
| 05 Hasil | Rekomendasi: aplikasi 1 butir per level (+ butir zona MERAH / PM2.5 ≥ 37,5 bila berlaku, sesuai aturan CLAUDE.md); mockup menampilkan 3 butir (termasuk "Ikuti langkah zona kuning…" dan peringatan IGD umum) | Kecil (isi, mengikuti aturan domain yang teruji) | Dicatat. Perlu keputusan bila butir mockup ingin dijadikan aturan |
| 05 Hasil | Teks aturan "R8 PEF KUNING → MENENGAH" vs "R8 PEF zona KUNING → MENENGAH" | Kecil | Dicatat |
| 06 Catat PEF | Angka PEF 44 sp di `TextField` lebar 240 dp; "L/menit" sebagai *suffix* jauh di kanan dan tidak sebaris dengan angka; garis 240 dp | **Besar** (susunan) | ✅ Diperbaiki → `BasicTextField` (state-based) lebar mengikuti isi, 56 sp; "L/menit" tepat di kanan, sejajar *baseline*; garis `primary` 200×2 dp; seluruh area dapat di-tap untuk fokus; placeholder "0" |
| 06 Catat PEF | Label "Nilai PEF saat ini" vs "pagi ini" (aplikasi tidak bergantung jam) | Kecil | Dicatat |
| 06 Catat PEF | Grafik 7 hari hanya berisi hari ini (data uji baru) | Kecil (data) | – |
| 07 Udara | Chip prakiraan ke-5 ("Rab") terpotong: 5 × 60 dp + jarak 6 dp > 320 dp; mockup 5 chip pas | **Besar** (komponen terpotong) | ✅ Diperbaiki → lebar chip = (lebar − 4 × 8 dp) / 5 = 57,6 dp (min 56 dp; baru menggulir bila layar lebih sempit) di `AirQualityScreen`; min lebar `ForecastChip` 60 → 56 dp |
| 07 Udara | Teks kartu WHO netral ("Pedoman WHO 2021: …") vs "3× di atas pedoman…" | Kecil (disengaja, keputusan 9B-3) | Dicatat |
| 07 Udara | Label "PM2.5 saat ini" + "AQI PM2.5 (rata-rata 24 jam)" di kartu (keputusan 9B-3) | Kecil (disengaja) | Dicatat |
| 07 Udara | Chip menampilkan baris tambahan "rata² 36"; chip berbayang vs datar | Kecil | Dicatat |
| 07 Udara | Teks sumber "CAMS ENSEMBLE…, per jam" vs "CAMS global…, per 3 jam" (aplikasi mengikuti data nyata) | Kecil | Dicatat |
| 08 Riwayat | Filter memakai `FilterChip` M3 (`labelLarge`, ikon centang, padding 16 dp) sehingga chip "Tinggi" terpotong di luar layar; mockup 4 pill kecil muat satu baris | **Besar** (susunan, komponen terpotong) | ✅ Diperbaiki → pill `Surface(selected, onClick)` `CircleShape`, teks `labelMedium`, padding 12×6 dp, warna sesuai level, terpilih = `primary`. Target sentuh tetap ≥ 48 dp (`minimumInteractiveComponentSize` bawaan) dan semantik *selected* tetap ada |
| 08 Riwayat | Kartu item berbayang vs hampir datar | Kecil | Dicatat |
| 09 Catat Obat | Tombol "−" berlatar `secondaryContainer` (biru muda); mockup `surfaceContainer` (abu) | **Besar** (warna) | ✅ Diperbaiki → `filledTonalIconButtonColors(containerColor = surfaceContainer)` |
| 09 Catat Obat | Kolom "Catatan (opsional)" bergaya outlined | **Besar** (komponen) | ✅ Diperbaiki → `UdarasaTextField` (lihat 02) |
| 09 Catat Obat | Ikon pelega `Medication` vs ikon pil; teks peringatan 14 sp vs ±13 sp; tombol ± 48 dp vs 40 dp (target sentuh) | Kecil | Dicatat |
| 10 Profil | Pemisah (divider) antarbaris pengaturan; mockup tanpa pemisah | Kecil | Dicatat |
| 10 Profil | Baris notifikasi "Notifikasi · Pengingat obat & peringatan polusi" vs "Peringatan polusi": satu sakelar di aplikasi mengatur kedua kanal | Kecil (isi) | Dicatat |
| 10 Profil | Teks "Sumber data" 14 sp vs 12 sp; "Udarasa v1.0" tanpa "· Kelompok [nama]" | Kecil | Dicatat. Nama kelompok belum diketahui |
| 10 Profil | Tombol "Uji notifikasi sekarang" (bagian DEBUG) tidak ada di mockup; hanya tampil di build debug | Kecil (disengaja) | Dicatat |

## Ringkasan perubahan kode

| File | Perubahan |
|---|---|
| `ui/components/QuestionCard.kt` | + `UdarasaTextField` (+ `@PreviewLightDark` `UdarasaTextFieldPreview`) |
| `ui/onboarding/OnboardingScreen.kt` | 2 kolom → `UdarasaTextField`; titik dekorasi `tertiary` → `secondary` |
| `ui/medication/MedicationScreen.kt` | Kolom catatan → `UdarasaTextField`; tombol "−" `surfaceContainer` |
| `ui/settings/SettingsScreen.kt` | Dialog Ubah profil → `UdarasaTextField` (konsisten dengan onboarding) |
| `ui/peakflow/PeakFlowScreen.kt` | `InputCard`: `BasicTextField(TextFieldState)` + satuan sebaris baseline + garis 200 dp. Sinkron dua arah dengan `valueText` ViewModel (UDF tetap) |
| `ui/history/HistoryScreen.kt` | `FilterRow`: `FilterChip` → pill `Surface` ringkas |
| `ui/airquality/AirQualityScreen.kt` | Jarak chip 8 dp, lebar chip mengisi 5 kolom (`FORECAST_CHIP_MIN_WIDTH` 56 dp) |
| `ui/components/ForecastChip.kt` | Lebar minimum 60 → 56 dp |
| `res/values/strings.xml` | + `peak_flow_input_placeholder` ("0") |

Nama baru: `UdarasaTextField`, `UdarasaTextFieldPreview`, `FORECAST_CHIP_MIN_WIDTH` (privat), string `peak_flow_input_placeholder`. Tidak ada nama di CLAUDE.md yang diganti.
