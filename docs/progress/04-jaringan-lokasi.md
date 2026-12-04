# Tahap 4 — Jaringan Open-Meteo, Kualitas Udara Offline-First, Lokasi

Status: `./gradlew assembleDebug testDebugUnitTest` → **BUILD SUCCESSFUL**, 66 test lulus (0 gagal; +6 `MappersTest`).
Kompilasi tanpa peringatan; tidak ada `!!` di `data/`/`di/`; domain tetap tanpa `import android`.

## Respons nyata Open-Meteo (curl 5 Des 2026, Yogyakarta, HTTP 200)
```json
{
  "latitude": -7.7999954, "longitude": 110.399994, "utc_offset_seconds": 25200, "timezone": "Asia/Jakarta",
  "current": { "time": "2026-12-05T02:00", "interval": 3600, "pm2_5": 47.7, "pm10": 49.6, "us_aqi": 102 },
  "hourly": {
    "time":   ["2026-12-05T00:00", "2026-12-05T01:00", "…", "2026-12-09T08:00", "2026-12-09T09:00", "…"],
    "pm2_5":  [31.0, 39.3, "…", null, null, "…"],
    "pm10":   [33.1, 41.4, "…", null, null, "…"],
    "us_aqi": [104, 103, "…", 171, null, "…"]
  }
}
```
- 120 titik per jam (5 hari, mulai 00:00 hari ini); ±15 jam terakhir bernilai `null` (di luar horizon CAMS).
- `time` = waktu lokal tanpa offset → dikonversi memakai `utc_offset_seconds` (25200 = UTC+7).
- Koordinat respons = titik grid model, bukan koordinat yang diminta.
- Error: HTTP 400 `{"error":true,"reason":"…"}` → `HttpException` → `Result.failure`.

## DTO (`data/remote/dto/AirQualityResponseDto.kt`)
| Kelas | Field (JSON → Kotlin) |
|---|---|
| `AirQualityResponseDto` | `latitude`, `longitude: Double?`, `utc_offset_seconds → utcOffsetSeconds: Int`, `timezone: String?`, `current`, `hourly` |
| `CurrentAirQualityDto` | `time: String`, `interval: Int?`, `pm2_5 → pm25`, `pm10`, `us_aqi → usAqi` (semua `Double?`) |
| `HourlyAirQualityDto` | `time: List<String>`, `pm2_5 → pm25`, `pm10`, `us_aqi → usAqi` (semua `List<Double?>`) |

`Json { ignoreUnknownKeys = true }` mengabaikan `*_units`, `generationtime_ms`, `elevation`, `timezone_abbreviation`.

## Komponen
- **`OpenMeteoAirQualityApi`**: `suspend getAirQuality(latitude, longitude, current, hourly, timezone="auto", forecastDays=5, domains="cams_global")`, base `https://air-quality-api.open-meteo.com/`.
- **`AirQualityResponseDto.toEntities(fetchedAt)`** (Mappers.kt): current (`isForecast=false`) lalu hourly (`true`); jam yang ketiga nilainya null dilewati; `usAqi` dibulatkan ke `Int`; `source = "CAMS ENSEMBLE via Open-Meteo"`.
- **`AirQualityDao.replaceSnapshot(current, forecast)`** `@Transaction`: hapus prakiraan lama → simpan current → simpan prakiraan baru (atomik). Snapshot current lama tetap disimpan (dirujuk asesmen).
- **`OfflineFirstAirQualityRepository(api, dao, clock, ioDispatcher)`**: `observeLatest/observeForecast` membaca Room; `refresh` → API → mapper → transaksi → `Result.success`; exception apa pun (kecuali pembatalan coroutine) → `Result.failure`, cache tidak disentuh.
- **`LocationTracker(context, userPreferencesRepository)`**: `hasLocationPermission()`, `suspend getCurrentLocation(): Location?` — coarse, `PRIORITY_BALANCED_POWER_ACCURACY`, fallback `lastLocation`, `null` bila tanpa izin/gagal; lokasi berhasil disimpan ke DataStore (`setLastLocation`).
- **`AppContainer`**: OkHttp timeout 15 detik (connect/read/write), `HttpLoggingInterceptor` level BODY hanya bila `BuildConfig.DEBUG`; Retrofit + converter kotlinx.serialization; `airQualityRepository` kini `OfflineFirstAirQualityRepository`; `locationTracker`. `buildFeatures.buildConfig = true` diaktifkan (AGP 9 mematikannya secara default).

## Test `data/mapper/MappersTest` (JSON nyata sebagai string, tanpa jaringan)
Parsing DTO; current pertama dengan offset (02:00 WIB = 19:00Z hari sebelumnya); jam all-null dilewati (7 → 5 prakiraan, jam 08:00 dengan us_aqi saja tetap ada);
DTO → entity → domain (nilai & sumber utuh); offset 0 menggeser 7 jam; respons tanpa koordinat/bagian → kosong atau sebagian.

## Belum diuji
`refresh` ke jaringan nyata, transaksi Room, dan `LocationTracker` di perangkat — baru dapat dijalankan setelah UI/ViewModel memanggilnya (tahap berikutnya).
