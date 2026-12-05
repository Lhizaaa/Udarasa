# 09 — Perbaikan Beranda sesuai Figma "03 Beranda" + AQI PM2.5

Status: `./gradlew assembleDebug testDebugUnitTest` **lulus**.
- 124 test di 18 kelas, 0 gagal (sebelumnya 110; 119 sebelum bagian 9B).
- `!!` = 0.
- Grep nama paket template lama di seluruh proyek = 0 (lihat tabel status, poin 5).

## Tabel status P8B + keputusan 9B
Diperiksa langsung di kode (grep/baca file), bukan dari catatan. Satu-satunya temuan "belum": dokumen ini sendiri masih menulis nama paket lama (saat menjelaskan grep), sehingga grep = 2. Sudah diperbaiki di pemeriksaan ini.

| # | Poin | Status | Bukti (file → fungsi/elemen) |
|---|---|---|---|
| 1 | RiskGauge mode GINA: busur sampai titik tengah level, opacity 60%, "Catat PEF untuk skor lengkap", @Preview | ✅ Sudah | `ui/components/RiskGauge.kt`: `RiskLevel.midpointScore()` (20/50/80), `levelColor.copy(alpha = 0.6f)`, `onRecordPefClick` → `TextButton` (`gauge_record_pef_for_full_score`), `RiskGaugeGinaPreview`. `ui/dashboard/DashboardScreen.kt`: `RiskSummaryCard(onRecordPefClick = onPeakFlowClick)` → rute `peak_flow`, `DashboardContentGinaPreview` |
| 2 | `us_aqi_pm2_5` → kolom `usAqiPm25`, DB v2, label "AQI PM2.5 (rata-rata 24 jam)", dipakai AqiCategory/HeroSkyBackground, CLAUDE.md | ✅ Sudah | `OpenMeteoAirQualityApi.getAirQuality` (`current`/`hourly`), `CurrentAirQualityDto`/`HourlyAirQualityDto.usAqiPm25`, `AirQualityEntity.usAqiPm25`, `AirQuality.usAqiPm25`, `Mappers.toEntities()`. `UdarasaDatabase` `version = 2` + `MIGRATION_1_2`. String `air_quality_aqi_label` di `AirQualityCard`. `AqiCategory.fromUsAqi(usAqiPm25)` di `DashboardContent`/`AirQualityContent` (hero) dan `ForecastChip` (`maxUsAqiPm25`). CLAUDE.md bagian Domain & Data |
| 3 | Format waktu "HH.mm WIB" | ✅ Sudah | `util/DateTimeExt.kt` `Long.toTimeZoneLabel()` berbasis offset (WIB/WITA/WIT/GMT±x), dipakai di footer `AirQualityCard`. `DateTimeExtTest` (7 test). Di emulator: "14.00 WIB" |
| 4 | Proporsi Beranda sesuai Figma "03 Beranda" (jarak 12 dp, NavigationBar `surface`) | ✅ Sudah, dengan catatan | `DashboardContent`: hero 330, `spacedBy(12.dp)`. `RiskGauge` 280×176. `RiskSummaryCard` padding 20×12, elevasi 2. `AirQualityCard` padding 18×16. `UdarasaApp`: `NavigationSuiteDefaults.colors(... = surface)`, terukur `#FFFFFF`. Catatan: jarak 12 dp sesuai permintaan (Figma 10); lonceng 48 dp (Figma 44) demi target sentuh; kartu udara ±20 dp lebih tinggi karena label AQI (poin 7) |
| 5 | Paket template `.example.udarasa` terhapus, grep = 0 | ✅ Sudah (temuan dokumen diperbaiki) | `main`/`test`/`androidTest` paket lama dihapus (`git rm -r`). `namespace`/`applicationId` = `com.udarasa.app`. Grep seluruh proyek (kecuali `build`, `.gradle`, `.git`) = 0 setelah 2 baris dokumen ini diubah |
| 6 | LocationTracker: coarse saja, getCurrentLocation → lastLocation → DataStore, pesan + Coba lagi | ✅ Sudah | `data/location/LocationTracker.kt`: `firstAvailableLocation()` (timeout `CURRENT_LOCATION_TIMEOUT_MILLIS` = 10 000), `requestCurrentLocation()` (`PRIORITY_BALANCED_POWER_ACCURACY`), `requestLastLocation()`, `getCoordinatesOrLastKnown()` (DataStore). Manifest hanya `ACCESS_COARSE_LOCATION`. Pesan `air_quality_no_location` via `noLocationMessage()`. Snackbar `actionLabel = "Coba lagi"` di Beranda & Udara, `ErrorCard` tanpa cache. `LocationTrackerTest` (6 test) |
| 7 | Label "PM2.5 saat ini" + kalimat WHO netral | ✅ Sudah | `air_quality_unit_pm25` = "µg/m³ PM2.5 saat ini" (`AirQualityCard`). `WhoGuidelineCard()` memakai `air_quality_who_guideline` "Pedoman WHO 2021: PM2.5 rata-rata 24 jam ≤ 15 µg/m³". `who_above`/`who_below`/`toRatioLabel` sudah tidak ada |

Diverifikasi di emulator uji `Medium_Phone_3` (port 5556, zona Asia/Bangkok), 360 dp, tema terang & gelap.

## 1. RiskGauge untuk metode GINA (`riskScore == null`)
- `ui/components/RiskGauge.kt`:
  - Busur polos `level.color()` dengan alfa 60% sampai titik tengah level (`RiskLevel.midpointScore()` privat: RENDAH 20 / MENENGAH 50 / TINGGI 80), dianimasikan 900 ms.
  - Tanpa knob dan tanpa angka. Label level `titleMedium` di dalam busur.
- Parameter baru `onRecordPefClick: (() -> Unit)? = null`:
  - Bila terisi dan skor null, tampil `TextButton` "Catat PEF untuk skor lengkap" (`gauge_record_pef_for_full_score`, tinggi ≥ 48 dp).
  - Beranda (`RiskSummaryCard`) meneruskan `onPeakFlowClick` → rute `peak_flow`.
  - `RiskResultScreen` tidak meneruskannya.
- Semantik: `contentDescription` gauge ada di Box gauge saja, sehingga tombol tetap fokus terpisah untuk TalkBack.
- @Preview baru:
  - `RiskGaugeGinaPreview`: tiga level, terang/gelap.
  - `DashboardContentGinaPreview`: asesmen dari `GinaSymptomControlEvaluator`.

## 2. AQI PM2.5 (`us_aqi_pm2_5`)

| Lapisan | Perubahan |
|---|---|
| `OpenMeteoAirQualityApi` | `current`/`hourly` = `pm2_5,pm10,us_aqi,us_aqi_pm2_5` |
| `AirQualityResponseDto` | `CurrentAirQualityDto.usAqiPm25: Double?`, `HourlyAirQualityDto.usAqiPm25: List<Double?>` |
| `AirQualityEntity` / `AirQuality` | kolom/field `usAqiPm25: Int?` (domain default `null`) |
| `Mappers.kt` | dibulatkan. Jam prakiraan dilewati hanya bila keempat nilai null |
| `UdarasaDatabase` | v2 + `MIGRATION_1_2` + `fallbackToDestructiveMigration(dropAllTables = true)` |
| `AirQualityCard` | pill AQI PM2.5 (label & format akhir lihat 9B-3). Disembunyikan bila `usAqiPm25` null (cache lama), tanpa fallback ke AQI gabungan |
| Dashboard & AirQualityScreen | kategori `HeroSkyBackground` dari `usAqiPm25` |
| `AirQualityViewModel` | `DailyForecast.maxUsAqi` → `maxUsAqiPm25` (titik warna `ForecastChip`) |
| `FakeAirQualityRepository` | `usAqiPm25` = 124 (kondisi kini) / `pm25ToUsAqi(pm25)` (prakiraan) |
| `CLAUDE.md` | parameter API, signature `AirQuality`, kolom `air_quality_snapshots`, DB v2 + migrasi |

`AirQualityAlertWorker` tidak berubah, karena ambangnya memakai µg/m³ PM2.5, bukan AQI.

### Migrasi v1 → v2 (diverifikasi di perangkat)
```sql
ALTER TABLE air_quality_snapshots ADD COLUMN usAqiPm25 INTEGER
```
Langkah: APK lama (DB v1) membuat 1 cek gejala dan 1 asesmen GINA, lalu APK baru dipasang dengan `install -r`. DB diperiksa sebelum dan sesudah:
- `PRAGMA user_version` 1 → 2;
- `symptom_checks` = 1 dan `risk_assessments` = 1 tetap utuh;
- kolom `usAqiPm25` ada;
- setelah refresh, 2 baris kondisi kini dan 117 baris prakiraan semuanya berisi `usAqiPm25` (kini 109; prakiraan 102–178);
- tidak ada crash maupun error migrasi di logcat.

## 3. Label waktu WIB/WITA/WIT
`util/DateTimeExt.kt` `toTimeZoneLabel()` kini berbasis offset, bukan nama zona ICU:

| Offset | Label |
|---|---|
| +7 | WIB |
| +8 | WITA |
| +9 | WIT |
| 0 | GMT |
| lainnya | "GMT+5.30" / "GMT−3" |

Di emulator Asia/Bangkok, footer kini "Prakiraan · CAMS via Open-Meteo · 14.00 WIB" (sebelumnya "GMT+07:00").
Test baru: `util/DateTimeExtTest` (7 test).

## 4. Proporsi sesuai Figma

| Elemen | Ukuran |
|---|---|
| RiskGauge (Beranda & Hasil) | wadah 280×176. Busur 240×140 di y 6, angka y 86, label y 142, "0"/"100" y 150 (start 34 / end 31) |
| RiskSummaryCard | padding 20×12, jarak 4, elevasi 2 dp. "Lihat alasan & rekomendasi" = `Row(Text + Icon)`, karena seluruh kartu bisa di-tap |
| Beranda | hero 330, padding atas 4, jarak antar-kartu 12 dp, baris aksi cepat tetap 10 dp, lonceng tetap 48 dp (target sentuh) |
| AirQualityCard | padding 18×16, jarak nilai → pill 12 |
| NavigationBar/Rail | `NavigationSuiteDefaults.colors(...)` dengan `surface`. Terverifikasi `#FFFFFF` di mode terang |

## Test
| Kelas | Jumlah |
|---|---|
| `MappersTest` | 8 (+2): `toEntities_hourWithOnlyUsAqiPm25_isKept`, `entityDomainRoundTrip_keepsUsAqiPm25`, plus asersi `usAqiPm25` di test lama |
| `AirQualityViewModelTest` | 6 (helper memakai `usAqiPm25`) |
| `DateTimeExtTest` | 7 (baru) |
| **Total proyek** | **119** |

## 9B — Keputusan lanjutan

### 9B-1. Paket template dihapus
- Paket template bawaan Android Studio dihapus seluruhnya (`git rm -r` di source set `main`, `test`, `androidTest`):
  - `MainActivity`, `ui/theme/Color.kt`/`Theme.kt`/`Type.kt`;
  - `ExampleUnitTest`, `ExampleInstrumentedTest`.
- `ExampleUnitTest`/`ExampleInstrumentedTest` di `com.udarasa.app` dipertahankan.
- Penyebutan paket lama di dokumen progres 01, 02, 05, 08 dan 08a diganti menjadi "paket template bawaan", agar grep nama paket lama di seluruh proyek = 0.
- `namespace` dan `applicationId` tetap `com.udarasa.app`.

### 9B-2. `LocationTracker` (tetap hanya `ACCESS_COARSE_LOCATION`)
Urutan sumber lokasi:
1. `getCurrentLocation(PRIORITY_BALANCED_POWER_ACCURACY)` dengan batas 10 detik (`CURRENT_LOCATION_TIMEOUT_MILLIS`, `withTimeoutOrNull`). Permintaan GMS ikut dibatalkan lewat `await(cancellation)`.
2. `lastLocation`. Kini tetap dicoba walau langkah 1 melempar exception (sebelumnya exception melewatinya).
3. Koordinat terakhir di DataStore.

Detail implementasi:
- Urutan dan timeout ada di fungsi murni `firstAvailableLocation(current, last, stored, timeoutMillis)`, diuji oleh `data/location/LocationTrackerTest` (6 test, waktu virtual `runTest`).
- Pesan bila semuanya null (`LocationTracker.noLocationMessage()` di `AirQualityViewModel.kt`, dipakai juga oleh `DashboardViewModel`):

  | Kondisi | String | Pesan |
  |---|---|---|
  | Izin ada | `air_quality_no_location` | "Lokasi belum tersedia. Pastikan Lokasi di perangkat aktif, lalu coba lagi." |
  | Izin belum diberikan | `air_quality_no_location_permission` | "Izin lokasi belum diberikan. Izinkan akses lokasi untuk data udara." |

  Sebelumnya pesan "Izinkan akses lokasi" muncul walau izin sudah diberikan.
- Ada cache: data udara tetap tampil, pesan muncul sebagai Snackbar dengan aksi **Coba lagi** (`SnackbarDuration.Long`) di Beranda dan layar Udara. Aksi ini memanggil `refreshAirQuality()` / `refresh()`.
- Tanpa cache: `ErrorCard` dengan tombol Coba lagi (sudah ada).

### 9B-3. Label PM2.5 vs AQI PM2.5 (perhitungan tidak berubah)

| Lokasi | Sebelum | Sesudah |
|---|---|---|
| `AirQualityCard`, satuan nilai per jam | "µg/m³ PM2.5" | "µg/m³ PM2.5 saat ini" |
| `AirQualityCard`, di atas pill | – | label "AQI PM2.5 (rata-rata 24 jam)" |
| `AirQualityCard`, pill | "AQI PM2.5 109 · Tidak sehat (sensitif)" | "109 · Tidak sehat (sensitif)" |
| Layar Udara, kartu WHO | "Di bawah / N× di atas pedoman WHO…" (dihitung dari nilai per jam) | teks netral "Pedoman WHO 2021: PM2.5 rata-rata 24 jam ≤ 15 µg/m³", selalu tampil |

- `WHO_DAILY_PM25`, `WHO_RATIO_THRESHOLD` dan `toRatioLabel()` dihapus.
- String `air_quality_who_above`/`air_quality_who_below` diganti `air_quality_who_guideline`.
- Kartu udara kini ±20 dp lebih tinggi dari Figma (178 dp) karena baris label tambahan.
- Diverifikasi di emulator 360 dp: Beranda dan layar Udara.

## Catatan
- Kartu menampilkan PM2.5 jam ini (mis. 14 µg/m³), sedangkan AQI PM2.5 EPA memakai rata-rata 24 jam (109). Sejak 9B-3 keduanya diberi label eksplisit, dan kartu WHO tidak lagi membandingkan nilai per jam.
- Lokasi emulator: provider `network` nonaktif (Google Location Accuracy mati), jadi `getCurrentLocation(BALANCED)` bisa `null` sampai ada fix GPS. Penyebabnya sama dengan kasus "Lokasi belum tersedia" di emulator pengguna.
