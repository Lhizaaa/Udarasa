# Tahap 13A: Verifikasi istilah lama

Tanggal: Rabu, 9 Desember 2026. Melengkapi `13a-bahasa-sederhana.md` (isi perubahan 13A).

## Build dan test
- `gradlew.bat assembleDebug testDebugUnitTest`: **BUILD SUCCESSFUL**.
- Test sempat UP-TO-DATE, jadi dijalankan ulang dengan `gradlew.bat testDebugUnitTest --rerun`: **198 test, 0 gagal, 0 error**.
- `git diff -- app/src/test/java/com/udarasa/app/domain` **kosong**, dan tidak ada file baru di folder itu.
- Perubahan test hanya:
  - `ui/settings/SettingsViewModelTest.kt` (+1 test);
  - file baru `ui/simple/SimpleLabelsTest.kt`, `ui/simple/SimpleAdviceMapperTest.kt`, `data/preferences/UserPreferencesRepositoryTest.kt`.
- `git diff` pada `domain/fuzzy`, `domain/evaluator`, `domain/usecase` **kosong**. Di `domain/` hanya `model/UserPreferences.kt` yang berubah (field `showCalculationDetails`).

## Pencarian istilah lama di `app/src/main`
Kata yang dicari: "PM2.5", "µg", "AQI", "PEF", "GINA", "pengontrol", "pelega", "eksaserbasi", "fuzzy", dan label tab "Udara"/"Tanya". Komentar dan KDoc tidak dihitung karena tidak tampil.

**Label tab "Udara" dan "Tanya": tidak ada lagi.** `nav_air_quality` = "Polusi", `nav_assistant` = "Asisten". "Udara" hanya tersisa di catatan obat data demo ("Udara berdebu", `FakeAsthmaRepository`) dan sebagai bagian kata "Udarasa".

Karena 13A sengaja belum mengubah susunan layar, sebagian sisa di bawah **masih tampil saat ini**. Sisa itu akan dibatasi ke Detail perhitungan (`LocalShowCalculationDetails`) atau dihapus di tahap layar.

### A. `strings.xml`: masih tampil sekarang, dibatasi/dihapus di tahap layar
| key | istilah | tampil di | rencana |
|---|---|---|---|
| `air_quality_unit_pm25`, `air_quality_aqi_label` | µg/m³, PM2.5, AQI | AirQualityCard (Beranda, Polusi) | Detail perhitungan |
| `unit_pm25`, `forecast_chip_description` | µg/m³ (teks + deskripsi TalkBack) | ForecastChip (Polusi) | angka: Detail perhitungan; deskripsi versi kata |
| `result_pm25_label` | PM2.5 µg/m³ | statistik Hasil Cek | Detail perhitungan |
| `air_quality_who_guideline` | PM2.5, µg/m³ | kartu WHO (Polusi) | dihapus |
| `activity_avoid` | PM2.5, µg/m³ | ActivityWindowCard | "Hindari {waktu}"; angka hanya di Detail perhitungan |
| `activity_strip_description(_no_window)` | PM2.5, µg/m³ (deskripsi TalkBack) | strip batang ActivityWindowCard | versi kata |
| `history_method_fuzzy`, `history_method_gina` | Fuzzy, GINA | HistoryItemCard (Riwayat) | Detail perhitungan |
| `settings_data_source_body` | fuzzy, GINA | kartu Sumber data (Profil) | dihapus (13D) |
| `assistant_context_pm25` | PM2.5 | pill konteks Asisten | Detail perhitungan |

### B. `strings.xml`: tetap, karena alasan lisensi
| key | istilah | alasan |
|---|---|---|
| `air_quality_attribution` | AQI ("maksimum harian & kategori AQI") | Kalimat atribusi CC BY 4.0 yang ditetapkan CLAUDE.md ("indicate if changes were made"). Tetap persis; nanti dipindah ke dialog "Sumber data". |

`result_rules_title_fuzzy` hanya cocok karena nama key-nya; teksnya sudah "Kenapa hasilnya begini?".

### C. Teks dari domain yang masih tampil di UI (domain tidak boleh diubah)
| sumber | istilah | tampil di | rencana |
|---|---|---|---|
| `AsthmaRiskEvaluator` → `RiskAssessment.recommendations` | eksaserbasi, pengontrol, pelega, PEF, PM2.5 | RecommendationCard di Hasil Cek (judul baru "Yang perlu Anda lakukan") | Diganti `simpleSteps()` di layar utama; rekomendasi domain hanya di Detail perhitungan (SIMPLE_UX §Pemetaan kode). **Paling terlihat sampai tahap Hasil Cek.** |
| `FuzzyExacerbationRiskEvaluator.methodName` "Fuzzy Mamdani", `GinaSymptomControlEvaluator.methodName` "GINA (crisp)" | Fuzzy, GINA | MethodChip di Hasil Cek dan ActionZoneBadge | Detail perhitungan |
| `AsthmaFuzzyKnowledgeBase` (deskripsi aturan), `GinaSymptomControlEvaluator.firedRules` | PEF, PM2.5, GINA | kartu "Kenapa hasilnya begini?" (tertutup), diurai `RiskResultViewModel` | Isi kartu diganti 3 baris kata; aturan α hanya di Detail perhitungan |

### D. Tidak tampil sebagai teks layar
| sumber | istilah | alasan |
|---|---|---|
| `domain/assistant/AssistantContextBuilder` | GINA, PEF, PM2.5, µg/m³, AQI, pelega | Konteks yang dikirim ke AI, tidak tampil. SIMPLE_UX: baris angka tetap ada untuk ketepatan; label sederhana ditambahkan di tahap Asisten. |
| `domain/assistant/AssistantPrompts.SYSTEM_INSTRUCTION` | "Tanya Udarasa", pelega | Instruksi untuk model; diganti SYSTEM_INSTRUCTION baru di tahap Asisten. |
| `domain/assistant/AssistantPrompts.EMERGENCY_REPLY` | "obat pelega" | **Tampil** sebagai balasan darurat di chat. Diganti "obat darurat" di tahap Asisten. |
| `data/ai/FakeAiChatClient` | PEF, PM2.5, µg/m³, pelega | **Tampil** sebagai jawaban mode demo. Gaya baru (3 kalimat, tanpa angka) dikerjakan di tahap Asisten, beserta `FakeAiChatClientTest`. |
| `domain/assistant/RedFlagDetector` | pelega (regex) | Pola pengenal input pengguna, tidak tampil. Usulan: tambah "obat darurat" (belum disetujui). |
| `domain/model/GinaQuestion.text` | pelega | Tidak dipakai UI; layar memakai `GinaQuestion.shortTextRes()` → `gina_*` (sudah "obat darurat"). |
| `AsthmaControlLevel.fromScore`, `FuzzyVariable` (`require`) | GINA, FuzzyVariable | Pesan exception/log untuk pengembang. |
| `AiExplanationCard.kt:257` (Preview) | PM2.5, -mu | Data contoh Preview; file dihapus di tahap Hasil Cek. |
| `res/xml/data_extraction_rules.xml` | PEF | Komentar XML. |

## Kesimpulan
- Semua teks yang direncanakan berubah di 13A sudah memakai istilah baru. Label tab, notifikasi, Cek Gejala, obat, tiupan napas, dan sapaan "Anda" bersih.
- Sisa istilah teknis yang masih terlihat pengguna (tabel A dan C, plus `EMERGENCY_REPLY` dan `FakeAiChatClient`) semuanya terikat ke perubahan susunan layar atau tahap Asisten. Karena itu belum disentuh di 13A.
- Prioritas paling terasa untuk tahap berikutnya: RecommendationCard domain di Hasil Cek, lalu angka µg/m³/AQI di AirQualityCard.
