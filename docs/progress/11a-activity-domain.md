# Tahap 11A: Saran waktu aktivitas, lapisan domain

Tanggal: Minggu, 6 Desember 2026. Cakupan: model, kalkulator, use case, DI, dan test sesuai `docs/ACTIVITY_WINDOW.md`. **Belum ada UI** (itu Tahap 11B).

## Yang dibuat
| File | Isi |
|---|---|
| `domain/model/ActivityAdvice.kt` | `ActivityAdviceStatus`, `Pm25Band` + `fromPm25` (≤15 / ≤37,5 / ≤75 / >75), `HourlyPm25`, `ActivityWindow`, `ActivityAdvice` |
| `domain/activity/ActivityWindowCalculator.kt` | `ActivityWindowCalculator(zoneId, dayStartHour = 6, dayEndHour = 20).calculate(forecast, now, durationHours = 2, latestAssessment = null)`. Fungsi murni `java.time`, tanpa Android. |
| `domain/usecase/GetActivityAdviceUseCase.kt` | `GetActivityAdviceUseCase(airQualityRepository, asthmaRepository, calculator, nowProvider).invoke(durationHours = 2): Flow<ActivityAdvice>`, berupa `combine(observeForecast(), observeLatestAssessment())`. Penilaian yang lebih tua dari 24 jam dianggap `null`. |

## Yang diubah
- **`di/AppContainer.kt`:** `activityWindowCalculator`, `getActivityAdviceUseCase` (lazy). Belum dipakai UI.
- **`data/repository/fake/FakeAirQualityRepository.kt`:** fungsi baru `setForecast(forecast)` untuk menguji Flow yang bereaksi pada prakiraan baru. Nama ini disetujui di rencana.
- **`CLAUDE.md`:** bagian baru "Saran waktu aktivitas" yang merujuk `docs/ACTIVITY_WINDOW.md`. Supaya tetap **149 baris**, daftar file test dan baris S1/S2 digabung; tidak ada isi yang dibuang.

## Keputusan implementasi
- **Ambang:**
  - 37,5 memakai `PM25_ALERT_THRESHOLD` yang sudah ada (`domain/evaluator/AsthmaRiskEvaluator.kt`);
  - 15 dan 75 menjadi konstanta privat di `ActivityAdvice.kt`, nilainya sama dengan himpunan pm25 di `AsthmaFuzzyKnowledgeBase`;
  - status dan kriteria "hindari" dibandingkan lewat `Pm25Band`, jadi ambang hanya didefinisikan di satu tempat.
- **Jam berjalan:** awal jam berjalan dihitung di `zoneId` (`truncatedTo(HOURS)`). Jendela hanya terbentuk dari titik yang berselisih tepat 1 jam, pada tanggal lokal yang sama, dan tanpa PM2.5 null.
- **Titik ganda dan kondisi kini:** untuk `observedAt` ganda, titik terakhir di daftar yang menang (`associateBy`). Titik `isForecast = false` diabaikan.
- **Urutan status mengikuti dokumen:** bila tidak ada jendela, status `NO_DATA` walaupun penilaian TINGGI.
- **Validasi:** `require(durationHours >= 1)`.

## Pemeriksaan `observeForecast()`: hanya batch terbaru
`AirQualityDao.replaceSnapshot` (`@Transaction`) menghapus semua baris `isForecast = 1`, lalu memasukkan batch baru. Fungsi ini satu-satunya jalur tulis prakiraan. DAO tidak diubah.

Batch dimulai pukul 00.00 lokal hari ini. Jam yang sudah lewat dan celah karena jam bernilai null sama-sama ditangani langkah 1–2 algoritma.

## Test
| Kelas | Test | Isi |
|---|---|---|
| `domain/activity/ActivityWindowCalculatorTest` | 11 | V1–V10 (`Asia/Jakarta`, Senin 7 Des 2026) + titik ganda/`isForecast=false` |
| `domain/model/Pm25BandTest` | 2 | batas 15 / 37,5 / 75 (nilai batas masuk pita bawah), urutan pita |
| `domain/usecase/GetActivityAdviceUseCaseTest` | 3 | penilaian 25 jam lalu diabaikan; TINGGI 2 jam lalu → `POSTPONE_HEALTH`; Flow memancarkan ulang saat prakiraan berubah |

Untuk V8, test memeriksa `bestWindow.startAt` = Selasa 8 Des 06.00. Pengecekan `dayOffset` = 1 dilakukan di 11B, karena `ActivityWindowFormatter` ada di `ui/components`.

### V1–V10: harapan dokumen vs hasil kalkulator
Nilai "hasil" diambil dari keluaran `calculate` yang sebenarnya. Untuk itu dipakai test pencetak sementara: memanggil kalkulator dengan data yang sama, mencetak best/avoid/status, lalu dihapus. Angka di `ActivityWindowCalculatorTest` tidak diubah.

Format sel: rentang (maks / rata-rata PM2.5, µg/m³).

| # | Kasus | Diharapkan: best · avoid · status | Hasil: best · avoid · status | Cocok |
|---|---|---|---|---|
| V1 | Data A, 05.30, 2 jam | 07–09 (10 / 9,5) · 13–15 (42 / 41) · RECOMMENDED | 07–09 (10 / 9,5) · 13–15 (42 / 41) · RECOMMENDED | ✓ |
| V2 | V1 + MENENGAH | best sama · CAUTION | 07–09 (10 / 9,5) · 13–15 · CAUTION | ✓ |
| V3 | V1 + TINGGI | best tetap · POSTPONE_HEALTH | 07–09 (10 / 9,5) · 13–15 · POSTPONE_HEALTH | ✓ |
| V3 | V1 + RENDAH, zona MERAH | best tetap · POSTPONE_HEALTH | 07–09 (10 / 9,5) · 13–15 · POSTPONE_HEALTH | ✓ |
| V4 | durasi 1 | 08–09 (9) · 14–15 | 08–09 (9 / 9) · 14–15 (42 / 42) · RECOMMENDED | ✓ |
| V4 | durasi 3 | 06–09 (12 / 10,33) · 13–16 | 06–09 (12 / 10,33) · 13–16 (42 / 40) · RECOMMENDED | ✓ |
| V5 | 40 + jam | 06–08 (47) · 18–20 (59) · STAY_INDOOR | 06–08 (47 / 46,5) · 18–20 (59 / 58,5) · STAY_INDOOR | ✓ |
| V6 | jam 07 null | 08–10 (22) · null · CAUTION | 08–10 (22 / 21) · null · CAUTION | ✓ |
| V7 | daftar kosong | NO_DATA, best & avoid null | null · null · NO_DATA | ✓ |
| V7 | Data A, now 20.30 | NO_DATA | null · null · NO_DATA | ✓ |
| V8 | now 18.30, besok pagi | besok 06–08 (11) · RECOMMENDED | besok 06–08 (11 / 10) · null · RECOMMENDED | ✓ |
| V9 | Data A, now 07.40 | 07–09 | 07–09 (10 / 9,5) · 13–15 · RECOMMENDED (jam 07 ikut) | ✓ |
| V10 | Data B, 07.00, tanpa penilaian | 13–15 (15 / 14,5) · 18–20 (46 / 44) · RECOMMENDED | 13–15 (15 / 14,5) · 18–20 (46 / 44) · RECOMMENDED (jam 06 tidak ikut) | ✓ |
| V10 | + MENENGAH | CAUTION | 13–15 · 18–20 · CAUTION | ✓ |
| V10 | + zona KUNING | CAUTION | 13–15 · 18–20 · CAUTION | ✓ |

**Semua 15 kasus cocok.** Tidak ada perbedaan, jadi kalkulator tidak perlu diperbaiki.

## Hasil build & test
- `./gradlew assembleDebug testDebugUnitTest`: **BUILD SUCCESSFUL**.
- Diulang dengan `./gradlew testDebugUnitTest --rerun` (6 Des 2026 pukul 06.25) setelah folder hasil test dihapus: **BUILD SUCCESSFUL**, tanpa peringatan kompilator baru. File test sementara sudah dihapus sebelum run ini.

| Ukuran | Hasil |
|---|---|
| Test | **169**, dari 27 kelas: 0 gagal, 0 error, 0 dilewati. Sebelumnya 153 (+16). |
| `!!`, `import android` di `domain/` | 0 |
| `CLAUDE.md` | 149 baris |

## Catatan untuk Tahap 11B
- **Data contoh 3-jaman:** sampel prakiraan `FakeAirQualityRepository` berjarak **3 jam**, sehingga Preview dan demo yang memakainya menghasilkan `NO_DATA` untuk durasi ≥ 2 jam. Perlu sampel per jam atau `setForecast`.
- **Tidak ada detak jam:** use case hanya menghitung ulang saat prakiraan atau penilaian berubah. ViewModel perlu memicu ulang, misalnya saat layar dibuka atau setelah refresh, supaya "jam berjalan" tetap mutakhir.
- Belum ada commit.
