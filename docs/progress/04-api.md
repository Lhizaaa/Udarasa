# Tahap 4 — Dokumentasi API Kualitas Udara (Open-Meteo)

Build: `./gradlew assembleDebug testDebugUnitTest` → BUILD SUCCESSFUL, 66 test lulus (termasuk `MappersTest` dengan potongan respons nyata).

## 1. Endpoint

```
GET https://air-quality-api.open-meteo.com/v1/air-quality
    ?latitude=-7.797&longitude=110.370
    &current=pm2_5,pm10,us_aqi
    &hourly=pm2_5,pm10,us_aqi
    &timezone=auto
    &forecast_days=5
    &domains=cams_global
```
- Tanpa API key, tanpa header khusus; respons JSON (UTF-8).
- Di kode: `OpenMeteoAirQualityApi.getAirQuality(latitude, longitude)`; base URL `https://air-quality-api.open-meteo.com/`, path `v1/air-quality`.
- Klien: Retrofit + `converter-kotlinx-serialization` (`Json { ignoreUnknownKeys = true }`), OkHttp timeout 15 detik, logging hanya di build debug.

## 2. Parameter

| Parameter | Nilai | Tipe | Keterangan |
|---|---|---|---|
| `latitude` | mis. `-7.797` | Double | lintang lokasi pengguna (dari `LocationTracker`, atau koordinat terakhir di DataStore) |
| `longitude` | mis. `110.370` | Double | bujur lokasi pengguna |
| `current` | `pm2_5,pm10,us_aqi` | String | variabel kondisi kini |
| `hourly` | `pm2_5,pm10,us_aqi` | String | variabel prakiraan per jam |
| `timezone` | `auto` | String | waktu dikembalikan dalam zona lokal lokasi (Yogyakarta → Asia/Jakarta, UTC+7) |
| `forecast_days` | `5` | Int | panjang prakiraan (5 × 24 = 120 jam) |
| `domains` | `cams_global` | String | model CAMS global (CAMS Europe tidak mencakup Indonesia); diperbarui ±12 jam |

## 3. Contoh respons (dipotong)

Hasil nyata 5 Des 2026, HTTP 200, ±4,5 KB:
```json
{
  "latitude": -7.7999954,
  "longitude": 110.399994,
  "generationtime_ms": 0.5565881729125977,
  "utc_offset_seconds": 25200,
  "timezone": "Asia/Jakarta",
  "timezone_abbreviation": "GMT+7",
  "elevation": 101.0,
  "current_units": { "time": "iso8601", "interval": "seconds", "pm2_5": "μg/m³", "pm10": "μg/m³", "us_aqi": "USAQI" },
  "current": { "time": "2026-12-05T02:00", "interval": 3600, "pm2_5": 47.7, "pm10": 49.6, "us_aqi": 102 },
  "hourly_units": { "time": "iso8601", "pm2_5": "μg/m³", "pm10": "μg/m³", "us_aqi": "USAQI" },
  "hourly": {
    "time":   ["2026-12-05T00:00", "2026-12-05T01:00", "2026-12-05T02:00", "…", "2026-12-09T07:00", "2026-12-09T08:00", "2026-12-09T09:00", "…"],
    "pm2_5":  [31.0, 39.3, 47.7, "…", 144.4, null, null, "…"],
    "pm10":   [33.1, 41.4, 49.6, "…", 144.4, null, null, "…"],
    "us_aqi": [104, 103, 102, "…", 171, 171, null, "…"]
  }
}
```

Hal penting:
- `time` adalah **waktu lokal tanpa offset**. Offset diambil dari `utc_offset_seconds` (25200 detik = +07:00).
- `hourly` berupa **array paralel**: indeks *i* pada `time`, `pm2_5`, `pm10`, dan `us_aqi` membentuk satu jam.
- Jam-jam terakhir hari ke-5 bernilai `null` (di luar horizon prakiraan CAMS).
- `latitude`/`longitude` respons = titik grid model terdekat, sedikit berbeda dari koordinat yang diminta.
- `us_aqi` dihitung Open-Meteo dari rata-rata bergerak, sehingga bisa berbeda dari konversi PM2.5 sesaat.

**Contoh respons error** (HTTP 400):
```json
{"error": true, "reason": "Latitude must be in range of -90 to 90°. Given: 999.0."}
```
Di aplikasi, error HTTP, timeout, atau tanpa internet → `refresh()` mengembalikan `Result.failure`; data cache terakhir tetap tampil.

## 4. Pemetaan field → kolom `air_quality_snapshots`

Setiap respons menghasilkan **1 baris kondisi kini** (`isForecast = 0`) + **≤ 120 baris prakiraan** (`isForecast = 1`).
Fungsi: `AirQualityResponseDto.toEntities(fetchedAt)` di `data/mapper/Mappers.kt`.

| Kolom tabel | Tipe | Sumber (baris kondisi kini) | Sumber (baris prakiraan, indeks *i*) | Transformasi |
|---|---|---|---|---|
| `id` | INTEGER PK | – | – | auto increment oleh Room |
| `latitude` | REAL | `latitude` | `latitude` | apa adanya (titik grid) |
| `longitude` | REAL | `longitude` | `longitude` | apa adanya |
| `observedAt` | INTEGER | `current.time` | `hourly.time[i]` | `LocalDateTime.parse(t)` + `ZoneOffset.ofTotalSeconds(utc_offset_seconds)` → epoch ms |
| `fetchedAt` | INTEGER | – | – | waktu perangkat saat `refresh()` (`clock()`) |
| `pm25` | REAL NULL | `current.pm2_5` | `hourly.pm2_5[i]` | apa adanya (µg/m³) |
| `pm10` | REAL NULL | `current.pm10` | `hourly.pm10[i]` | apa adanya (µg/m³) |
| `usAqi` | INTEGER NULL | `current.us_aqi` | `hourly.us_aqi[i]` | `Double?` → `roundToInt()` |
| `isForecast` | INTEGER | – | – | `0` untuk current, `1` untuk hourly |
| `source` | TEXT | – | – | konstanta `"CAMS ENSEMBLE via Open-Meteo"` |

Contoh konversi waktu: `current.time = "2026-12-05T02:00"`, offset 25200 → `2026-12-04T19:00:00Z` → `observedAt = 1796410800000`.

Field yang **diabaikan**: `generationtime_ms`, `timezone`, `timezone_abbreviation`, `elevation`, `current.interval`, `current_units`, `hourly_units`.

Aturan penyimpanan:
- Jam prakiraan yang `pm2_5`, `pm10`, **dan** `us_aqi`-nya semuanya `null` tidak disimpan. Jam dengan sebagian nilai (mis. hanya `us_aqi`) tetap disimpan.
- Respons tanpa `latitude`/`longitude` dianggap tidak valid (tidak ada baris). Respons tanpa `current` → `refresh()` gagal dan tidak menulis apa pun.
- Penulisan memakai `AirQualityDao.replaceSnapshot()` dalam **satu transaksi**: hapus semua prakiraan lama → simpan kondisi kini baru → simpan prakiraan baru.
  Baris kondisi kini yang lama tidak dihapus, karena bisa dirujuk `risk_assessments.airQualityId`.

## 5. Atribusi & lisensi

- Data kualitas udara berasal dari **CAMS** (Copernicus Atmosphere Monitoring Service) melalui **Open-Meteo**, berlisensi **CC BY 4.0**, sehingga sumber wajib dicantumkan.
- Teks atribusi yang ditampilkan di UI: **"CAMS ENSEMBLE via Open-Meteo (CC BY 4.0)"**
  - di footer `AirQualityCard` (Beranda), mis. "Prakiraan · CAMS via Open-Meteo · 07.00 WIB" (DESIGN.md §4);
  - lengkap di `AirQualityScreen` (layar Udara).
- Kolom `source` setiap baris menyimpan `"CAMS ENSEMBLE via Open-Meteo"`; UI menambahkan "(CC BY 4.0)". Semua teks UI berasal dari `strings.xml`.
- API gratis Open-Meteo ditujukan untuk penggunaan non-komersial dengan batas jumlah panggilan harian; aplikasi hanya memanggil saat
  refresh manual dan dari worker tiap 12 jam, jauh di bawah batas tersebut.
