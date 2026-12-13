# Tahap 13C: Layar Polusi dan notifikasi (bahasa sederhana)

Tanggal: Rabu, 9 Desember 2026.

Acuan:
- `docs/SIMPLE_UX.md` §Polusi dan §Notifikasi;
- Figma "S07 Polusi (sederhana)" (node 75:1136).

## Build dan test
- `gradlew.bat assembleDebug testDebugUnitTest --rerun`: **BUILD SUCCESSFUL**.
  - 34 kelas test, **225 test, 0 gagal, 0 error** (13B: 212). Hasil test ditulis ulang pada run ini (17.35).
  - APK: `app/build/outputs/apk/debug/app-debug.apk`.
- `git diff` pada `domain/` dan `test/.../domain/` **kosong**.
  - `ActivityWindowCalculator`, `Pm25Band`, dan ambang 15/37,5/75 tidak berubah.
  - `ActivityWindowCalculatorTest` (V1–V10) tidak disentuh.
- Tidak ada peringatan Kotlin (`assembleDebug --rerun-tasks`).
- Semua teks baru ada di `strings.xml`. Kapital pada pill hanya transformasi tampilan (`uppercase`).

## Susunan layar Polusi (dari atas)
1. Judul layar "Polusi" (sebelumnya "Polusi hari ini") + tombol muat ulang.
2. Baris lokasi "Sleman · diperbarui 07.00".
3. `AirQualityCard` "Polusi hari ini": kategori kata + satu kalimat saran. Kartu ini sudah dibuat di 13B dan tidak diubah.
4. `ActivityWindowCard` "Waktu aman keluar rumah":
   - rentang besar + pill KAPITAL ("HATI-HATI");
   - satu kalimat saran;
   - chip 1 jam · 2 jam · 3 jam;
   - strip per jam (label sumbu hanya jam);
   - legenda "Baik · Sedang · Buruk";
   - "Hindari 18.00–20.00";
   - footer "Perkiraan, bukan pengukuran langsung."
5. "Perkiraan 5 hari": tiap chip berisi hari + titik warna + kata (Baik/Sedang/Buruk).
6. Tautan kecil "Sumber data" (ikon info, tinggi ≥ 48dp) → `DataSourceDialog`.

## Elemen yang dihapus
| Elemen | Keterangan |
|---|---|
| Kartu pedoman WHO ("PM2.5 rata-rata 24 jam ≤ 15 µg/m³") | `WhoGuidelineCard`, `InfoCard`, key `air_quality_who_guideline` dihapus. |
| Subjudul kartu aktivitas "Prakiraan hari ini/besok · jendela n jam" | Key `activity_subtitle_today/_tomorrow` dihapus. Label "Besok …" tetap ada di rentang besar. |
| Paragraf atribusi + catatan model di bawah layar | Dipindah ke dialog "Sumber data" (lihat bawah). |
| Parameter `category: AqiCategory?` di `ForecastChip` | Kata dan titik kini dari `Pm25Band` PM2.5 maks harian. |

## Dipindah ke dialog "Sumber data"
File baru `ui/components/DataSourceDialog.kt` (publik). Profil › Tentang dapat memakainya di 13D.
- Isi: `air_quality_attribution`, **tidak diubah sedikit pun**, dengan tautan Open-Meteo.com dan CC BY 4.0, ditambah baris "Data diolah oleh Udarasa …".
- Lalu `air_quality_model_note` dan tombol "Tutup".
- Tautan dialog tampil di semua state (Memuat/Gagal/Berhasil), jadi atribusi selalu mudah ditemukan.
- Footer `AirQualityCard` tetap memuat tautan "Open-Meteo" (keputusan 13A).

## Hanya saat Detail perhitungan (`LocalShowCalculationDetails`)
| Tempat | Mati (bawaan) | Nyala |
|---|---|---|
| Legenda strip | Baik · Sedang · Buruk | ≤15 Baik · ≤37,5 Sedang · >37,5 Buruk (teks pra-13A) |
| Baris hindari | "Hindari 18.00–20.00" | "Hindari 18.00–20.00 · PM2.5 maks n µg/m³" |
| Deskripsi TalkBack strip | "Polusi per jam pukul … sampai … Waktu aman …" | Teks lama dengan PM2.5 maks µg/m³ |
| ForecastChip | hari · titik · kata | + angka maks (besar), µg/m³, "rata² n" |
| Deskripsi TalkBack chip | "Sabtu, polusi buruk" | "Sabtu, maksimum 45, rata-rata 33 µg/m³, Buruk" |
| `AirQualityCard` | (13B) kategori + saran | (13B) µg/m³ + AQI |

## Kode
- **`ActivityWindowFormatter`**: fungsi murni baru (bisa dites tanpa Compose):
  - `statusTextRes` menggantikan `statusText()` privat. Logikanya sama: POSTPONE_HEALTH selalu menang, dan tanpa jendela → no_data.
  - `pillLabelRes`, `avoidTextRes`, `legendRes`, `stripDescriptionRes`.
- **`ActivityWindowCard`**:
  - membaca `LocalShowCalculationDetails`;
  - `Header()` tanpa subjudul;
  - warna pita disatukan di `Pm25Band.color()` (internal), dipakai strip, legenda, dan chip.
- **`SimpleLabels`**: `Pm25Band.shortLabelRes()` → Baik/Sedang/Buruk. BURUK dan SANGAT_BURUK sama-sama "Buruk" (titik oranye vs merah).
- **`NotificationHelper`**:
  - pemilihan teks dipisah ke `airQualityAlertText(maxPm25, bestWindow, now, zoneId)` → `AirQualityAlertText(titleRes, bodyRes, bestWindowRange, bestWindowTomorrow)`;
  - perilaku sama: di bawah ambang tidak ada baris "Waktu paling aman";
  - teks dan nama channel ("Peringatan polusi", "Pengingat obat") sudah sesuai sejak 13A.
- **`AirQualityAlertWorker`**: hanya KDoc ("Waktu paling aman"). Penyaringan POSTPONE_HEALTH di `bestWindowForAlert` tetap.

## `strings.xml`
- **Ditambah:** `air_quality_screen_title`, `air_quality_data_source`, `forecast_chip_description_simple`, `activity_avoid_simple`, `activity_legend_*_detail` (3), `activity_strip_description_simple`, `activity_strip_description_no_window_simple`.
- **Dihapus:** `air_quality_who_guideline`, `activity_subtitle_today`, `activity_subtitle_tomorrow`.
- **Tetap untuk Detail perhitungan:** `activity_avoid`, `activity_strip_description*`, `forecast_chip_description`, `forecast_average`, `unit_pm25`.

## Test
| Kelas | Test | Isi |
|---|---|---|
| `ui/components/ActivityWindowFormatterTest` | +5 | Teks per status. POSTPONE menang walau ada jendela; tanpa jendela → no_data. Pill (NO_DATA tanpa pill). Versi kata vs angka untuk hindari, legenda, dan deskripsi strip. |
| `ui/airquality/AirQualityViewModelTest` | +2 | Data contoh Fake → Buruk, Buruk, Sedang, Buruk, Sedang. Batas 15 / 15,1 / 37,5 / 37,6 / 75,1. |
| `ui/simple/SimpleLabelsTest` | +1 | `Pm25Band.shortLabelRes()` 4 nilai. |
| `notification/NotificationHelperTest` | 5 (baru) | 37,5 → tinggi + rentang; 37,4 → aman tanpa rentang; tanpa jendela; jendela besok. Plus `strings.xml` notifikasi tanpa PM2.5/µg/AQI/PEF/GINA/fuzzy/pelega/pengontrol, judul/isi tanpa angka, nama channel. |
| `worker/AirQualityAlertWorkerTest` | tetap | Sudah mencakup ambang dan POSTPONE_HEALTH. |

## Konflik dokumen (dilaporkan, CLAUDE.md tidak diubah)
1. CLAUDE.md: "`usAqiPm25` dipakai untuk … titik ForecastChip". SIMPLE_UX dan Figma S07 memakai `Pm25Band` PM2.5 maks harian.
   - Atas keputusan pengguna, chip mengikuti SIMPLE_UX.
   - `DailyForecast.maxUsAqiPm25` tetap dihitung, tetapi tidak lagi dipakai chip.
2. Figma S07 menulis footer kartu "Perkiraan · diperbarui 07.00" tanpa tautan. Tautan Open-Meteo tetap dipertahankan, karena lisensi mewajibkan tautan di setiap tempat data tampil (sama dengan 13A).
3. Deskripsi channel "Kabar bila polusi diperkirakan tinggi dalam 24 jam." memuat angka durasi. Ini dibiarkan karena SIMPLE_UX membolehkan jam/durasi; test angka hanya untuk judul dan isi notifikasi.

## Catatan
- **Belum diverifikasi visual:**
  - Preview baru belum dirender: AirQualityContent detail nyala, ActivityWindowCard detail nyala, ForecastChip mati/nyala, DataSourceDialog.
  - Aplikasi belum dijalankan di emulator.
  - Notifikasi uji (KEY_FORCE) belum dicoba di perangkat.
