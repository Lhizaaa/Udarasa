# Tahap 11B: Saran waktu aktivitas, UI & integrasi

Tanggal: Minggu, 6 Desember 2026. Cakupan: `docs/ACTIVITY_WINDOW.md` §Tampilan & integrasi. Tahap 11A sudah menyediakan domain-nya.

## Keputusan pengguna
1. **Footer versi panjang:** "Dihitung dari prakiraan PM2.5 (CAMS) · bukan AI · bukan pengganti saran dokter".
2. **Baris hindari mengikuti Figma terbaru:** "Hindari {waktu} · PM2.5 maks {n} µg/m³".
3. **Notifikasi:** "Waktu terbaik: …" hanya ditambahkan bila `bestWindow` maks ≤ 37,5 **dan** status bukan `POSTPONE_HEALTH`.

Ketiganya sudah dicatat di `docs/ACTIVITY_WINDOW.md` dan `docs/DESIGN.md`.

## Yang dibuat
| File | Isi |
|---|---|
| `ui/components/ActivityWindowFormatter.kt` | `timeRange(window, zoneId)` menghasilkan "07.00–09.00"; `dayOffset(window, now, zoneId)` menghasilkan 0 (hari ini) atau 1 (besok), dihitung di zona lokal. |
| `ui/components/ActivityWindowCard.kt` | `ActivityWindowCard(advice, onDurationChange)` dan `Pm25HourlyStrip(hours, highlight)`, keduanya stateless; `activityWindowLabel(...)` (menambah "Besok"/"besok"); `previewActivityAdvice(...)` untuk Preview. `@PreviewLightDark` mencakup 5 status, ditambah preview Font 1.3. |

## Integrasi
- **Udara:**
  - `ActivityWindowCard` diletakkan di antara kartu info WHO dan "Prakiraan 5 hari", sesuai Figma "07 Udara" (y=358).
  - `AirQualityUiState.Success` ditambah `activityAdvice` dan `activityDurationHours`.
  - `AirQualityViewModel.onActivityDurationChange(hours)` menerima 1–3; nilai lain diabaikan. Durasi hanya disimpan di ViewModel.
  - Durasi baru memicu perhitungan ulang lewat `activityAdviceFlow` (`distinctUntilChanged` + `flatMapLatest`).
- **Beranda:**
  - `DashboardUiState.activityAdvice` diisi dari `GetActivityAdviceUseCase()` dengan durasi 2 jam.
  - `ActivityRow` (private) berada di bawah `AirQualityCard`: `surfaceContainer`, sudut 16 dp, tinggi minimal 48 dp. Ketukan membuka tab Udara lewat `onAirQualityClick` yang sudah ada.
  - `POSTPONE_HEALTH` → "Tunda olahraga hari ini". `NO_DATA` → baris disembunyikan.
- **Notifikasi:**
  - `AirQualityAlertWorker.bestWindowForAlert(advice)` menerapkan aturan keputusan 3.
  - `NotificationHelper.showAirQualityAlert(maxPm25, bestWindow, now)` menambahkan "Waktu terbaik: …" (atau "Besok …") hanya pada peringatan PM2.5 tinggi.
- **Asisten AI:**
  - `AssistantContextBuilder(zoneId).build(..., activityAdvice)` menambah baris "- Jendela aktivitas (dihitung aplikasi): 07.00–09.00, PM2.5 maks 10 µg/m³, status RECOMMENDED." Ada varian "besok …" dan "prakiraan belum tersedia.".
  - `DefaultAssistantRepository` mengambil nilai pertama dari `GetActivityAdviceUseCase()`.
  - Tidak ada nama maupun koordinat yang dikirim.
- **Teks dan warna:**
  - semua teks baru ada di `strings.xml`: grup `activity_*`, `dashboard_activity_*`, `notification_air_quality_best_window`;
  - warna hanya dari `MaterialTheme` dan `UdarasaTheme.colors`: pill `zone*Container`, strip `aqi*`, bingkai `primary`.

## Keputusan implementasi kecil
- **Isi strip:** strip hanya memuat jam pada **tanggal jendela terbaik**, yaitu jam berjalan s.d. 19.00. Daftar `hours` dari kalkulator bisa ikut memuat jam besok pagi karena horizon-nya 24 jam.
- **Subjudul:** menjadi "Prakiraan besok · jendela N jam" bila jendela terbaik jatuh esok hari.
- **`{waktu}` di tengah kalimat** memakai huruf kecil ("pilih besok 06.00–08.00").
- **Pembulatan:** PM2.5 di baris hindari, deskripsi strip, notifikasi, dan konteks AI dibulatkan ke bilangan bulat.
- **Strategi test ViewModel:** `AirQualityViewModel` tidak bisa dibuat di test JVM karena `LocationTracker` adalah kelas final yang bergantung pada Android. Karena itu yang diuji adalah fungsi Flow murni `activityAdviceFlow`, yang juga dipakai ViewModel.

## Test
| Kelas | Baru | Isi |
|---|---|---|
| `ui/components/ActivityWindowFormatterTest` | 4 | format "07.00–09.00"; `dayOffset` 0; **V8 → `dayOffset` = 1** (tertunda dari 11A); zona lokal vs UTC |
| `ui/airquality/AirQualityViewModelTest` | +2 | ganti durasi 2 → 1 → 3 menghasilkan jendela 07–09 → 08–09 → 06–09; `Success` membawa advice dan durasi |
| `domain/assistant/AssistantContextBuilderTest` | +4 | baris jendela persis; varian besok dan NO_DATA; tanpa advice tidak ada baris; tetap tanpa nama/koordinat |
| `worker/AirQualityAlertWorkerTest` | +2 | maks ≤ 37,5 (termasuk tepat 37,5) dipakai, 38 dan NO_DATA → null; **POSTPONE_HEALTH → null** |

`AssistantViewModelTest` dan `RiskResultViewModelTest` disesuaikan dengan konstruktor baru `DefaultAssistantRepository`.

## Cek visual
Dilakukan di AVD `Udarasa_Check` (emulator-5558), dengan APK dipasang lewat `adb -s emulator-5558 install -r`. Emulator lain tidak disentuh, dan emulator 5558 dimatikan setelah selesai.

**Data saat cek:**
- Yogyakarta: PM2.5 kini 73, prakiraan hari ini 85 maks;
- penilaian terakhir 75,6 TINGGI dari Tahap 10D, masih ≤ 24 jam, sehingga statusnya **POSTPONE_HEALTH**.

**Hasil:**
- **`03-beranda.png`:** baris "Tunda olahraga hari ini ›" tampil di bawah `AirQualityCard`. Ketukan membuka tab Udara.
- **`07-udara.png`, `07b-udara-aktivitas.png`:**
  - kartu tampil di posisi Figma;
  - rentang 15.00–17.00 dengan pill "TUNDA OLAHRAGA" dan teks tunda;
  - strip 06–19 dengan bingkai pada jendela, label 06·09·12·15·18, dan legenda;
  - "Hindari 06.00–08.00 · PM2.5 maks 73 µg/m³";
  - footer versi panjang.
- **Durasi:**
  - 1 jam (`07c-udara-aktivitas-1jam.png`): 16.00–17.00, "Hindari Besok 06.00–07.00 · PM2.5 maks 136 µg/m³";
  - 3 jam: 15.00–18.00.

  Bingkai strip ikut bergeser setiap kali durasi diganti.
- **Pembaruan 11C:** screenshot di `docs/screens/` sudah diganti dengan hasil verifikasi 11C, dan "Hindari Besok" kini "Hindari besok" (lihat `11c-activity-verifikasi.md`).
- **Pembanding Figma:** frame Figma "07 Udara" dan "03 Beranda" terbaru diekspor ke `docs/screens/figma/`.

**Perbedaan dengan Figma:**
- status dan pill berbeda karena data (mockup: Menengah / HATI-HATI);
- footer lebih panjang, sesuai keputusan 1;
- teks saran mengikuti `ACTIVITY_WINDOW.md`, sedangkan mockup menulis "siang ini (PM2.5 maks 15 µg/m³)".

## Hasil build & test
`./gradlew assembleDebug testDebugUnitTest`: **BUILD SUCCESSFUL**. Dijalankan ulang penuh dengan `--rerun-tasks` (tanpa cache Gradle) pada 6 Desember 2026 pukul 06.58, dan hasilnya sama. `app-debug.apk` berhasil dibuat.

| Ukuran | Hasil |
|---|---|
| Test | **181**, dari 28 kelas: 0 gagal, 0 error, 0 dilewati. Sebelumnya 169 (+12). |
| Peringatan kompilator baru | 0 |
| `!!`, `Text("…")` literal, `import android` di `domain/`, warna hard-coded di file UI baru/diubah | 0 |
| Kunci Gemini di `app/src`, `docs`, `CLAUDE.md` | 0 (hanya dihitung) |
| `CLAUDE.md` | 149 baris (tidak diubah) |

## Catatan
- **Status lain di perangkat:** RECOMMENDED, CAUTION, STAY_INDOOR, dan NO_DATA hanya dicek lewat Preview, karena data perangkat saat ini memberi POSTPONE_HEALTH.
- **Pembaruan "sekarang":** "sekarang" untuk saran dihitung ulang saat prakiraan di-refresh atau layar dibuka lagi (`WhileSubscribed`). Tidak ada detak jam per menit.
- Belum ada commit.
