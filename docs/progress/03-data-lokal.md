# Tahap 3 — Lapisan Data Lokal, Preferensi & Repository

Status: `./gradlew assembleDebug testDebugUnitTest` → **BUILD SUCCESSFUL**, 60 test lulus (0 gagal). KSP Room menghasilkan
`UdarasaDatabase_Impl` + 5 `*Dao_Impl` (tabel, FK, query, dan konverter tervalidasi saat kompilasi). Tidak ada `!!` di `data/` & `di/`.

## data/local
| Entity | Tabel | Catatan |
|---|---|---|
| `SymptomCheckEntity` | `symptom_checks` | `controlScore` disimpan (kolom ERD) |
| `PeakFlowEntity` | `peak_flow_readings` | `percentOfBest` disimpan |
| `MedicationLogEntity` | `medication_logs` | `type` enum → TEXT |
| `AirQualityEntity` | `air_quality_snapshots` | `fetchedAt` hanya di lapisan data |
| `RiskAssessmentEntity` | `risk_assessments` | FK `symptomCheckId` CASCADE, `peakFlowId` SET NULL, `airQualityId` SET NULL; index di ketiga FK |

- `Converters`: `MedicationType`, `RiskLevel`, `ActionZone?` ↔ nama enum; `List<String>` ↔ teks dipisah `|` (string kosong ↔ list kosong).
- `UdarasaDatabase` v1, `exportSchema = false`, file `udarasa.db`, singleton `getDatabase(context)`.

### DAO
| DAO | Fungsi |
|---|---|
| `SymptomCheckDao` | `insert`, `update`, `delete`, `getById(id)`, `observeAll(): Flow` |
| `PeakFlowDao` | `insert`, `update`, `delete`, `observeAll(): Flow`, `getLatestSince(since)` |
| `MedicationLogDao` | `insert`, `update`, `delete`, `observeAll(): Flow`, `countByTypeSince(type, since)` |
| `AirQualityDao` | `insert`, `insertAll`, `update`, `delete`, `observeLatestCurrent(): Flow`, `getLatestCurrent()`, `observeForecast(): Flow`, `deleteForecasts()` |
| `RiskAssessmentDao` | `insert`, `update`, `delete`, `deleteById(id)`, `observeAll()`, `observeById(id)`, `observeLatest()` (semua `Flow`) |

## data/mapper/Mappers.kt
`toDomain()` / `toEntity()` untuk kelima pasangan. Pengecualian: `AirQuality.toEntity(fetchedAt)` dan
`RiskAssessment.toEntity(symptomCheckId, peakFlowId, airQualityId)`; `controlLevel` dihitung ulang dari `controlScore` saat `toDomain()`.
`AirQualityResponseDto.toEntities(fetchedAt)` menyusul di Tahap 4.

## data/preferences
`UserPreferencesRepository(dataStore, ioDispatcher = Dispatchers.IO)`: `userPreferences: Flow<UserPreferences>` (IOException → nilai default)
dan setter `setUserName`, `setPersonalBestPef`, `setOnboardingCompleted`, `setReminderTime`, `setNotificationsEnabled`, `setThemeMode`, `setLastLocation`.
DataStore `user_preferences` lewat `Context.userPreferencesDataStore`.

## data/repository
- `AsthmaRepository` & `AirQualityRepository`: signature persis CLAUDE.md.
- `OfflineFirstAsthmaRepository(4 DAO, clock, ioDispatcher)`: semua fungsi `suspend` dibungkus `withContext(ioDispatcher)`;
  waktu dari `clock` agar dapat diuji; `countRelieverUsesSince` menghitung jumlah pemakaian PELEGA (bukan jumlah semprotan).
- `fake/FakeAsthmaRepository`: `MutableStateFlow` di memori, id otomatis, urutan terbaru dulu; `withSampleData()` berisi
  asesmen fuzzy (1, 75 %, 45) = 58,66 MENENGAH, asesmen GINA, 7 PEF, 4 log obat (3× pelega minggu ini).
- `fake/FakeAirQualityRepository`: Yogyakarta (−7,7956; 110,3695), kondisi kini PM2.5 45 µg/m³ · US AQI 124;
  prakiraan 5 hari × 8 slot (maks harian 45/38/28/52/33), AQI dihitung dengan titik potong EPA 2024; `refreshError` untuk simulasi gagal.

## di/AppContainer
`database`, 5 DAO, `userPreferencesRepository`, `asthmaRepository` (OfflineFirst), `airQualityRepository` (sementara Fake, diganti di Tahap 4),
`assessRiskUseCase` (Fuzzy KB step 1 + GINA). Semua `by lazy`.
