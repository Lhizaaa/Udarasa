# Tahap 13A: Bahasa sederhana, istilah, label, dan preferensi

Tanggal: Rabu, 9 Desember 2026.

Cakupan: teks di `strings.xml` dan notifikasi diganti sesuai "Kamus istilah" `docs/SIMPLE_UX.md`, ditambah pemetaan label/langkah murni (`ui/simple/`), preferensi `showCalculationDetails` + `LocalShowCalculationDetails`, serta label dan ikon tab.

Yang **tidak** berubah:
- Susunan layar: kartu, gauge, "Kenapa hasilnya begini?", dan dialog Sumber data dikerjakan di tahap layar berikutnya.
- Domain: fuzzy, evaluator, use case, `buildRecommendations`, beserta test vektornya.

## Yang dibuat
| File | Isi |
|---|---|
| `ui/simple/SimpleLabels.kt` | `RiskLevel.statusLabelRes()` (Aman/Hati-hati/Waspada), `RiskLevel.statusSentenceRes()`, `AsthmaControlLevel.simpleLabelRes()`, `ActionZone?.simpleLabelRes()` (`null` → "Belum diukur"), `Pm25Band.simpleLabelRes()`, `AqiCategory.simpleLabelRes()`. Semua mengembalikan `@StringRes`. |
| `ui/simple/SimpleAdviceMapper.kt` | `simpleSteps(riskLevel, actionZone, pm25)` (maks `MAX_SIMPLE_STEPS` = 3; pada PM2.5 ≥ `PM25_ALERT_THRESHOLD` langkah terakhir diganti saran masker) dan `showEmergencyBanner(actionZone, riskLevel)` (true hanya untuk zona MERAH). |
| `LocalShowCalculationDetails` (di `ui/UdarasaApp.kt`) | `staticCompositionLocalOf { false }`; disediakan `UdarasaApp(showCalculationDetails)` dari `MainActivity` (preferensi yang sudah di-collect di sana). Preview otomatis mode sederhana. |

## Yang diubah
- **`strings.xml`:**
  - Semua teks yang ditandai "13A" di tabel audit rencana diganti: "Anda", Polusi, Asisten, Aman/Hati-hati/Waspada, tiupan napas, obat pencegah/darurat, Hasil Cek, Perkiraan.
  - Key baru: `status_sentence_*`, `pef_not_measured`, `step_*`, `emergency_banner`.
  - Dihapus karena tidak terpakai lagi: `risk_label` dan `assistant_suggestion_yellow_zone` (diganti `assistant_suggestion_medication`).
- **Satu sumber label:** fungsi lama `RiskLevel.labelRes()` (RiskGauge), `ActionZone.labelRes()` (ActionZoneBadge), `AqiCategory.labelRes()` (AirQualityCard), dan `AsthmaControlLevel.labelRes()` (SymptomCheckScreen) dihapus. Pemanggilnya dialihkan ke `ui/simple`: RiskGauge, HistoryItemCard, HistoryScreen, DashboardScreen, AssistantScreen, ForecastChip, AirQualityCard, ActionZoneBadge, SymptomCheckScreen.
- **Argumen format dibuang** (teks baru tanpa angka/jam):
  - `activity_status_recommended/caution/stay_indoor` (ActivityWindowCard);
  - `medication_reliever_warning` argumen ke-2 (MedicationScreen);
  - `notification_air_quality_body/ok_body` (NotificationHelper; `maxPm25` tetap dipakai untuk memilih teks).
- **`UserPreferences.showCalculationDetails = false`:**
  - `UserPreferencesRepository`: key `show_calculation_details` + `setShowCalculationDetails()`.
  - `SettingsViewModel.setShowCalculationDetails()`. Sakelarnya dibuat di 13D.
- **`TopLevelDestination.ASSISTANT`:** ikon `Rounded/Outlined.ChatBubbleOutline`; label tab "Polusi" dan "Asisten". Nama enum dan rute tetap.
- **Data contoh `@Preview`** (AssistantScreen, ChatBubble) dan beberapa KDoc memakai istilah baru.

## Sengaja ditunda (tahap layar)
- Key yang akan dihapus: `dashboard_ask_why`, `symptom_score_preview`, `result_ai_*`, `air_quality_who_guideline`, `activity_subtitle_*`, `settings_data_source_*`.
- Key yang nanti hanya tampil saat Detail perhitungan: µg/m³, AQI, `history_method_*`, `assistant_context_pm25`, `activity_avoid`, `forecast_chip_description`, `activity_strip_description*`.
- `AiExplanationCard` beserta data contohnya.
- Teks AI (`AssistantPrompts`, `FakeAiChatClient`, `AssistantContextBuilder`) dikerjakan di tahap Asisten.
- Belum dipakai UI: `app_tagline` (sudah tak terpakai sebelum 13A) dan `emergency_banner` (untuk Hasil Cek).

## Konflik CLAUDE.md / dokumen (dilaporkan, CLAUDE.md tidak diubah)
1. Nama `Pm25Band` di SIMPLE_UX (`GOOD/MODERATE/UNHEALTHY_SENSITIVE/UNHEALTHY`) berbeda dengan kode (`BAIK/SEDANG/BURUK/SANGAT_BURUK`). Dipetakan berdasarkan urutan.
2. CLAUDE.md mewajibkan tautan Open-Meteo di setiap tempat data tampil, tetapi footer AirQualityCard diberi teks "Perkiraan · diperbarui HH.mm" tanpa tautan. Tautan "Open-Meteo" tetap dipertahankan.
3. Kamus memakai Kurang sehat/Tidak sehat untuk pita PM2.5, sedangkan chip dan legenda Polusi memakai "Buruk". `simpleLabelRes()` mengikuti kamus; legenda memakai "Buruk".
4. Petunjuk onboarding punya dua versi (SIMPLE_UX baris 113 vs §13E). Dipakai versi 13E.
5. Sakelar Profil "Peringatan polusi" berbeda dari `notificationsEnabled`, yang juga mematikan pengingat obat. Diputuskan di 13D.
6. Hapus riwayat chat masih di Profil (dijadwalkan pindah ke Asisten di 13D).
7. **Keselamatan (belum dikerjakan):** `RedFlagDetector` tidak mengenali "obat darurat tidak membantu", padahal UI kini memakai istilah itu. Usul: tambahkan ke pola + test.

## Test
| Kelas | Test | Isi |
|---|---|---|
| `ui/simple/SimpleLabelsTest` | 6 | semua nilai enum → id; `null` zona → "Belum diukur"; id berbeda per nilai |
| `ui/simple/SimpleAdviceMapperTest` | 7 | 3 level × PM2.5 (null/10/37,4/37,5/80) × zona; ganti langkah terakhir mulai 37,5; zona merah tidak mengubah langkah; selalu 1–3 langkah unik; banner hanya MERAH |
| `data/preferences/UserPreferencesRepositoryTest` | 3 | default false; set true/false; preferensi lain tetap |
| `ui/settings/SettingsViewModelTest` | +1 | toggle `showCalculationDetails` memperbarui `uiState` dan DataStore |

`./gradlew assembleDebug testDebugUnitTest`: lulus, 198 test, 0 gagal.
