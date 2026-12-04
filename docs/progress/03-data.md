# Tahap 3 — Skema Data Udarasa (bahan ERD Worksheet 7.7)

Sumber: skema SQL yang dihasilkan Room (`UdarasaDatabase_Impl`, database `udarasa.db`, versi 1).
Nama tabel, kolom, urutan kolom, FK, dan index sudah dicek otomatis terhadap CLAUDE.md §Data → **semua cocok**.
Build: `./gradlew assembleDebug testDebugUnitTest` → BUILD SUCCESSFUL, 60 test lulus.

Keterangan: **PK** = primary key (auto increment), **FK** = foreign key, **NULL** = boleh kosong.
Boolean disimpan sebagai INTEGER (0/1), waktu sebagai epoch milidetik (INTEGER), enum & daftar teks sebagai TEXT.

## 1. Daftar tabel & kolom

### `symptom_checks` — cek gejala GINA (4 pertanyaan, 4 minggu terakhir)
| Kolom | Tipe Kotlin | Tipe SQLite | Kunci | NULL | Keterangan |
|---|---|---|---|---|---|
| id | Long | INTEGER | PK | – | |
| checkedAt | Long | INTEGER | | – | waktu pengisian |
| daytimeSymptoms | Boolean | INTEGER | | – | gejala siang > 2×/minggu |
| nightWaking | Boolean | INTEGER | | – | terbangun malam karena asma |
| relieverNeed | Boolean | INTEGER | | – | pelega > 2×/minggu |
| activityLimitation | Boolean | INTEGER | | – | aktivitas terbatas |
| controlScore | Int | INTEGER | | – | jumlah "Ya" (0–4) |

### `peak_flow_readings` — pengukuran arus puncak ekspirasi (PEF)
| Kolom | Tipe Kotlin | Tipe SQLite | Kunci | NULL | Keterangan |
|---|---|---|---|---|---|
| id | Long | INTEGER | PK | – | |
| measuredAt | Long | INTEGER | | – | waktu ukur |
| valueLpm | Int | INTEGER | | – | nilai PEF (L/menit) |
| personalBestLpm | Int | INTEGER | | – | nilai terbaik pribadi saat itu |
| percentOfBest | Double | REAL | | – | % terhadap nilai terbaik |

### `medication_logs` — catatan pemakaian obat inhaler
| Kolom | Tipe Kotlin | Tipe SQLite | Kunci | NULL | Keterangan |
|---|---|---|---|---|---|
| id | Long | INTEGER | PK | – | |
| takenAt | Long | INTEGER | | – | waktu pemakaian |
| type | MedicationType | TEXT | | – | PENGONTROL / PELEGA |
| puffs | Int | INTEGER | | – | jumlah semprotan |
| note | String? | TEXT | | ✓ | catatan bebas |

### `air_quality_snapshots` — cache kualitas udara (kondisi kini & prakiraan per jam)
| Kolom | Tipe Kotlin | Tipe SQLite | Kunci | NULL | Keterangan |
|---|---|---|---|---|---|
| id | Long | INTEGER | PK | – | |
| latitude | Double | REAL | | – | |
| longitude | Double | REAL | | – | |
| observedAt | Long | INTEGER | | – | jam data berlaku |
| fetchedAt | Long | INTEGER | | – | kapan diambil dari API |
| pm25 | Double? | REAL | | ✓ | PM2.5 (µg/m³) |
| pm10 | Double? | REAL | | ✓ | PM10 (µg/m³) |
| usAqi | Int? | INTEGER | | ✓ | US AQI |
| isForecast | Boolean | INTEGER | | – | 0 = kondisi kini, 1 = prakiraan |
| source | String | TEXT | | – | "CAMS ENSEMBLE via Open-Meteo" |

### `risk_assessments` — hasil SPK risiko eksaserbasi
| Kolom | Tipe Kotlin | Tipe SQLite | Kunci | NULL | Keterangan |
|---|---|---|---|---|---|
| id | Long | INTEGER | PK | – | |
| assessedAt | Long | INTEGER | | – | waktu penilaian |
| symptomCheckId | Long | INTEGER | FK → symptom_checks.id | – | cek gejala sumber (wajib) |
| peakFlowId | Long? | INTEGER | FK → peak_flow_readings.id | ✓ | PEF yang dipakai (opsional) |
| airQualityId | Long? | INTEGER | FK → air_quality_snapshots.id | ✓ | snapshot udara yang dipakai (opsional) |
| controlScore | Int | INTEGER | | – | skor kontrol GINA 0–4 |
| pefPercent | Double? | REAL | | ✓ | input %PEF |
| pm25 | Double? | REAL | | ✓ | input PM2.5 |
| riskScore | Double? | REAL | | ✓ | skor 0–100 (null untuk metode GINA) |
| riskLevel | RiskLevel | TEXT | | – | RENDAH / MENENGAH / TINGGI |
| actionZone | ActionZone? | TEXT | | ✓ | HIJAU / KUNING / MERAH |
| method | String | TEXT | | – | "Fuzzy Mamdani" / "GINA (crisp)" |
| firedRules | List&lt;String&gt; | TEXT | | – | aturan aktif, dipisah "\|" |
| recommendations | List&lt;String&gt; | TEXT | | – | rekomendasi, dipisah "\|" |

## 2. Relasi

| Relasi | Kolom FK | Kardinalitas | ON DELETE | Index |
|---|---|---|---|---|
| symptom_checks → risk_assessments | `risk_assessments.symptomCheckId` | 1 : N (wajib) | CASCADE (asesmen ikut terhapus) | `index_risk_assessments_symptomCheckId` |
| peak_flow_readings → risk_assessments | `risk_assessments.peakFlowId` | 0..1 : N (opsional) | SET NULL (asesmen tetap ada) | `index_risk_assessments_peakFlowId` |
| air_quality_snapshots → risk_assessments | `risk_assessments.airQualityId` | 0..1 : N (opsional) | SET NULL (asesmen tetap ada) | `index_risk_assessments_airQualityId` |

`medication_logs` berdiri sendiri (tanpa FK); dipakai untuk menghitung frekuensi pelega per minggu.
Dalam alur aplikasi, satu cek gejala menghasilkan satu asesmen, tetapi skema tidak membatasinya (FK tanpa index unik).

```mermaid
erDiagram
    symptom_checks ||--o{ risk_assessments : "symptomCheckId (CASCADE)"
    peak_flow_readings |o--o{ risk_assessments : "peakFlowId (SET NULL)"
    air_quality_snapshots |o--o{ risk_assessments : "airQualityId (SET NULL)"

    symptom_checks {
        Long id PK
        Long checkedAt
        Boolean daytimeSymptoms
        Boolean nightWaking
        Boolean relieverNeed
        Boolean activityLimitation
        Int controlScore
    }
    peak_flow_readings {
        Long id PK
        Long measuredAt
        Int valueLpm
        Int personalBestLpm
        Double percentOfBest
    }
    medication_logs {
        Long id PK
        Long takenAt
        String type
        Int puffs
        String note "nullable"
    }
    air_quality_snapshots {
        Long id PK
        Double latitude
        Double longitude
        Long observedAt
        Long fetchedAt
        Double pm25 "nullable"
        Double pm10 "nullable"
        Int usAqi "nullable"
        Boolean isForecast
        String source
    }
    risk_assessments {
        Long id PK
        Long assessedAt
        Long symptomCheckId FK
        Long peakFlowId FK "nullable"
        Long airQualityId FK "nullable"
        Int controlScore
        Double pefPercent "nullable"
        Double pm25 "nullable"
        Double riskScore "nullable"
        String riskLevel
        String actionZone "nullable"
        String method
        String firedRules
        String recommendations
    }
```

## 3. Daftar method DAO

Fungsi tulis & baca tunggal adalah `suspend`; query daftar/observasi mengembalikan `Flow` (UI otomatis diperbarui).

### `SymptomCheckDao`
| Method | Anotasi | Kembalian |
|---|---|---|
| `insert(entity: SymptomCheckEntity)` | @Insert | `Long` (id baru) |
| `update(entity: SymptomCheckEntity)` | @Update | – |
| `delete(entity: SymptomCheckEntity)` | @Delete | – |
| `getById(id: Long)` | @Query | `SymptomCheckEntity?` |
| `observeAll()` | @Query, terbaru dulu | `Flow<List<SymptomCheckEntity>>` |

### `PeakFlowDao`
| Method | Anotasi | Kembalian |
|---|---|---|
| `insert(entity: PeakFlowEntity)` | @Insert | `Long` |
| `update(entity: PeakFlowEntity)` | @Update | – |
| `delete(entity: PeakFlowEntity)` | @Delete | – |
| `observeAll()` | @Query, terbaru dulu | `Flow<List<PeakFlowEntity>>` |
| `getLatestSince(since: Long)` | @Query | `PeakFlowEntity?` (PEF terbaru sejak waktu tertentu) |

### `MedicationLogDao`
| Method | Anotasi | Kembalian |
|---|---|---|
| `insert(entity: MedicationLogEntity)` | @Insert | `Long` |
| `update(entity: MedicationLogEntity)` | @Update | – |
| `delete(entity: MedicationLogEntity)` | @Delete | – |
| `observeAll()` | @Query, terbaru dulu | `Flow<List<MedicationLogEntity>>` |
| `countByTypeSince(type: MedicationType, since: Long)` | @Query COUNT | `Int` (mis. jumlah pemakaian pelega minggu ini) |

### `AirQualityDao`
| Method | Anotasi | Kembalian |
|---|---|---|
| `insert(entity: AirQualityEntity)` | @Insert | `Long` |
| `insertAll(entities: List<AirQualityEntity>)` | @Insert | `List<Long>` |
| `update(entity: AirQualityEntity)` | @Update | – |
| `delete(entity: AirQualityEntity)` | @Delete | – |
| `observeLatestCurrent()` | @Query (isForecast = 0) | `Flow<AirQualityEntity?>` |
| `getLatestCurrent()` | @Query (isForecast = 0) | `AirQualityEntity?` |
| `observeForecast()` | @Query (isForecast = 1, urut waktu) | `Flow<List<AirQualityEntity>>` |
| `deleteForecasts()` | @Query DELETE | `Int` (jumlah baris terhapus) |

### `RiskAssessmentDao`
| Method | Anotasi | Kembalian |
|---|---|---|
| `insert(entity: RiskAssessmentEntity)` | @Insert | `Long` |
| `update(entity: RiskAssessmentEntity)` | @Update | – |
| `delete(entity: RiskAssessmentEntity)` | @Delete | – |
| `deleteById(id: Long)` | @Query DELETE | `Int` |
| `observeAll()` | @Query, terbaru dulu | `Flow<List<RiskAssessmentEntity>>` |
| `observeById(id: Long)` | @Query | `Flow<RiskAssessmentEntity?>` |
| `observeLatest()` | @Query LIMIT 1 | `Flow<RiskAssessmentEntity?>` |

### `UdarasaDatabase`
`symptomCheckDao()`, `peakFlowDao()`, `medicationLogDao()`, `airQualityDao()`, `riskAssessmentDao()`; `getDatabase(context)` (singleton).
