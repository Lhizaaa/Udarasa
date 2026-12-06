# ACTIVITY_WINDOW.md — Saran Waktu Aktivitas (Tahap 11)

Taruh di `docs/ACTIVITY_WINDOW.md`. Nama kelas/file/fungsi di sini WAJIB dipakai persis (dipakai di worksheet & diagram).

## Prinsip
- **Dihitung kode, bukan AI.** Algoritma jendela geser (sliding window) atas prakiraan PM2.5 per jam yang sudah tersimpan di Room. Deterministik, bisa diuji, jalan offline dari cache.
- Ambang sama dengan model fuzzy (WHO AQG 2021): **15** (pedoman) dan **37,5 µg/m³** (IT-3). Tidak ada angka baru.
- Dipersonalisasi dengan **penilaian terakhir ≤ 24 jam**: risiko TINGGI atau zona MERAH → saran menunda olahraga, apa pun kualitas udaranya.
- Tidak ada izin baru, rute baru, atau perubahan database.
- Keterbatasan: resolusi asli CAMS global 3 jam & ±45 km → tampilkan sebagai **perkiraan**; durasi bawaan 2 jam.

## Kelas (paket `com.udarasa.app`)
| File | Isi |
|---|---|
| `domain/model/ActivityAdvice.kt` | `enum class ActivityAdviceStatus { RECOMMENDED, CAUTION, STAY_INDOOR, POSTPONE_HEALTH, NO_DATA }`<br>`enum class Pm25Band { BAIK, SEDANG, BURUK, SANGAT_BURUK; companion fun fromPm25(v: Double): Pm25Band }` (≤15 / ≤37,5 / ≤75 / >75)<br>`data class HourlyPm25(time: Long, pm25: Double?)`<br>`data class ActivityWindow(startAt: Long, endAt: Long, maxPm25: Double, meanPm25: Double)`<br>`data class ActivityAdvice(status, bestWindow: ActivityWindow?, avoidWindow: ActivityWindow?, durationHours: Int, hours: List<HourlyPm25>, basedOnRiskLevel: RiskLevel?, generatedAt: Long)` |
| `domain/activity/ActivityWindowCalculator.kt` | `class ActivityWindowCalculator(zoneId: ZoneId = ZoneId.systemDefault(), dayStartHour: Int = 6, dayEndHour: Int = 20)`<br>`fun calculate(forecast: List<AirQuality>, now: Long, durationHours: Int = 2, latestAssessment: RiskAssessment? = null): ActivityAdvice` — fungsi murni, tanpa Android |
| `domain/usecase/GetActivityAdviceUseCase.kt` | `class GetActivityAdviceUseCase(airQualityRepository, asthmaRepository, calculator, nowProvider: () -> Long = System::currentTimeMillis)`<br>`operator fun invoke(durationHours: Int = 2): Flow<ActivityAdvice>` = `combine(observeForecast(), observeLatestAssessment())`; penilaian lebih lama dari 24 jam → `null` |
| `ui/components/ActivityWindowCard.kt` | `ActivityWindowCard(advice, onDurationChange)` + `Pm25HourlyStrip(hours, highlight)` |
| `ui/components/ActivityWindowFormatter.kt` | `object ActivityWindowFormatter { fun timeRange(window, zoneId): String /* "07.00–09.00" */; fun dayOffset(window, now, zoneId): Int /* 0 hari ini, 1 besok */ }` |

## Algoritma `calculate`
1. **Kandidat jam**: titik prakiraan (`isForecast = true`, `pm25` boleh null) dengan `observedAt` ≥ awal jam berjalan dan < `now + 24 jam`, dan jam lokal di `[dayStartHour, dayEndHour)` (06.00–20.00). Urutkan menurut waktu; bila `observedAt` ganda, pakai yang terakhir dalam daftar. Hasilnya juga dikembalikan sebagai `hours` (untuk strip).
2. **Jendela**: setiap rangkaian `durationHours` titik **berurutan tepat 1 jam**, pada hari yang sama, tanpa `pm25` null. `startAt` = titik pertama, `endAt` = `startAt + durationHours jam`. Hitung `maxPm25` & `meanPm25`.
3. Tidak ada jendela → `NO_DATA` (best & avoid null).
4. **Terbaik**: urut `maxPm25` naik → `meanPm25` naik → `startAt` paling awal. (Pakai maksimum, bukan rata-rata: konservatif untuk penderita asma.)
5. **Hindari**: urut `maxPm25` turun → `meanPm25` turun → paling awal; hanya diisi bila `maxPm25 > 37,5`.
6. **Status** (urutan cek):
   1. `latestAssessment.riskLevel == TINGGI` atau `actionZone == MERAH` → `POSTPONE_HEALTH`
   2. best.maxPm25 > 37,5 → `STAY_INDOOR`
   3. best.maxPm25 > 15, atau `riskLevel == MENENGAH`, atau `actionZone == KUNING` → `CAUTION`
   4. selain itu → `RECOMMENDED`

## Vektor uji (`ActivityWindowCalculatorTest`, `ZoneId.of("Asia/Jakarta")`, Senin 7 Des 2026)
Data A (jam → PM2.5): 06:12 · 07:10 · 08:9 · 09:14 · 10:20 · 11:28 · 12:35 · 13:40 · 14:42 · 15:38 · 16:30 · 17:22 · 18:18 · 19:16 · 20:15 (jam 20 di luar rentang).
Data B: 06:48 · 07:45 · 08:40 · 09:34 · 10:26 · 11:20 · 12:16 · 13:14 · 14:15 · 15:18 · 16:24 · 17:33 · 18:42 · 19:46.

| # | Kasus | Hasil yang diharapkan |
|---|---|---|
| V1 | Data A, now 05.30, durasi 2, tanpa penilaian | `RECOMMENDED`; best 07.00–09.00 (maks 10, rata 9,5); avoid 13.00–15.00 (maks 42, rata 41) |
| V2 | V1 + penilaian MENENGAH | `CAUTION`, best sama |
| V3 | V1 + penilaian TINGGI; atau RENDAH dengan zona MERAH | `POSTPONE_HEALTH`, best tetap dihitung |
| V4 | Data A, durasi 1 / durasi 3 | best 08.00–09.00 (maks 9) / 06.00–09.00 (maks 12, rata 10,33); avoid 14.00–15.00 / 13.00–16.00 |
| V5 | 06–19 semua PM2.5 = 40 + jam | `STAY_INDOOR`; best 06.00–08.00 (maks 47); avoid 18.00–20.00 (maks 59) |
| V6 | 06:12, 07:null, 08:20, 09:22 | `CAUTION`; best 08.00–10.00 (maks 22); tidak melintasi null; avoid null |
| V7 | daftar kosong; atau semua titik sudah lewat | `NO_DATA` |
| V8 | now 18.30; hari ini 18:30, 19:26; besok 06:11, 07:9, 08:13 | `RECOMMENDED`; best **besok** 06.00–08.00 (maks 11); `dayOffset` = 1 |
| V9 | Data A, now 07.40 | jam berjalan ikut: best 07.00–09.00 |
| V10 | Data B (contoh mockup Figma), now 07.00 | tanpa penilaian → `RECOMMENDED`; dengan penilaian MENENGAH/zona KUNING → `CAUTION`; best 13.00–15.00 (maks 15, rata 14,5); avoid 18.00–20.00 (maks 46, rata 44); jam 06 tidak ikut (sudah lewat) |

`GetActivityAdviceUseCaseTest` (repository Fake): penilaian 25 jam lalu diabaikan (status dari udara saja); penilaian 2 jam lalu TINGGI → `POSTPONE_HEALTH`; Flow memancarkan ulang saat prakiraan berubah.

## Teks UI (strings.xml)
| Status | Teks |
|---|---|
| RECOMMENDED | "Udara paling bersih {waktu}. Cocok untuk aktivitas luar — tetap bawa pelega." |
| CAUTION | "Waktu terbaik {waktu}. Pilih aktivitas ringan, bawa pelega, berhenti bila gejala muncul." |
| STAY_INDOOR | "Udara kurang baik sepanjang hari. Utamakan aktivitas di dalam ruangan; bila harus keluar, pilih {waktu} dan pakai masker." |
| POSTPONE_HEALTH | "Kondisi asma Anda sedang perlu perhatian. Tunda olahraga hari ini dan ikuti rencana aksi Anda." |
| NO_DATA | "Prakiraan belum tersedia. Perbarui data saat online." |
Label pill status (`labelSmall` kapital): DISARANKAN (hijau) · HATI-HATI (kuning) · DI DALAM RUANGAN (merah) · TUNDA OLAHRAGA (merah) · tanpa pill untuk NO_DATA.
`{waktu}` = "07.00–09.00" atau "Besok 06.00–08.00" (di tengah kalimat ditulis "besok 06.00–08.00").
Footer (versi panjang, diputuskan Tahap 11B): "Dihitung dari prakiraan PM2.5 (CAMS) · bukan AI · bukan pengganti saran dokter".
Baris hindari: "Hindari {waktu} · PM2.5 maks {n} µg/m³" ({n} = `avoidWindow.maxPm25` dibulatkan).

## Tampilan & integrasi
- **`AirQualityScreen`** (frame Figma "07 Udara"): `ActivityWindowCard` di bawah kartu PM2.5 saat ini, di atas prakiraan 5 hari.
  Isi: judul "Waktu terbaik aktivitas luar" + ikon `DirectionsWalk`; rentang waktu `titleLarge`; teks status; `FilterChip` durasi **1 jam · 2 jam · 3 jam**;
  `Pm25HourlyStrip` (satu batang per jam dari jam berjalan s.d. 19.00, warna `Pm25Band` → AQI Baik/Sedang/Sensitif/Tidak sehat, jendela terbaik diberi bingkai `primary`);
  baris "Hindari 13.00–15.00 · PM2.5 maks 42 µg/m³" (ikon `WarningAmber`) bila ada; footer versi panjang.
  Subjudul "Prakiraan hari ini · jendela 2 jam" (menjadi "Prakiraan besok · …" bila jendela terbaik esok hari).
  Strip hanya memuat jam pada tanggal jendela terbaik (jam berjalan s.d. 19.00), karena `hours` bisa ikut memuat jam besok pagi.
  `AirQualityUiState` + `activityAdvice: ActivityAdvice?`, `activityDurationHours: Int = 2`; `AirQualityViewModel.onActivityDurationChange(hours: Int)` (state ViewModel saja).
- **Beranda**: di bawah `AirQualityCard`, baris/chip "🚶 Aktivitas luar terbaik: 07.00–09.00 ›" → tab Udara. Saat `POSTPONE_HEALTH`: "Tunda olahraga hari ini"; `NO_DATA`: disembunyikan.
  `DashboardUiState.activityAdvice`.
- **Notifikasi** `AirQualityAlertWorker`: bila notifikasi PM2.5 tinggi dikirim, ada `bestWindow` dengan maks ≤ 37,5, **dan status bukan
  `POSTPONE_HEALTH`** → tambahkan "Waktu terbaik: 07.00–09.00" (fungsi `AirQualityAlertWorker.bestWindowForAlert`). Saat kondisi asma
  perlu perhatian, aplikasi tidak menyarankan waktu olahraga, sejalan dengan status kartu.
- **Asisten AI**: `AssistantContextBuilder.build(..., activityAdvice: ActivityAdvice? = null)` menambah baris
  "Jendela aktivitas (dihitung aplikasi): 07.00–09.00, PM2.5 maks 10 µg/m³, status RECOMMENDED" → AI boleh menjelaskan, tidak boleh menghitung sendiri.
- `AppContainer`: `activityWindowCalculator`, `getActivityAdviceUseCase`.
