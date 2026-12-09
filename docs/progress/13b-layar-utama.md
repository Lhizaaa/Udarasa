# Tahap 13B: Beranda, Cek Gejala, dan Hasil Cek (bahasa sederhana)

Tanggal: Rabu, 9 Desember 2026.

Cakupan: susunan ulang tiga layar utama sesuai `docs/SIMPLE_UX.md` §Layar dan Figma S03 (Beranda), S04 (Cek Gejala), S05/S05a (Hasil Cek), dan S05b (Detail perhitungan).

Domain (fuzzy, evaluator, use case, `buildRecommendations`) dan test vektornya **tidak berubah**: `git diff` pada `domain/` dan `test/.../domain/` kosong.

## Keputusan (Figma dan SIMPLE_UX berbeda)
| Hal | Dipilih | Alasan |
|---|---|---|
| Gauge di Beranda | **Tanpa gauge** di mode sederhana; `RiskGauge` dengan skor muncul di dalam kartu status saat Detail perhitungan menyala | Mengikuti Figma S03 |
| Langkah "Yang perlu Anda lakukan" | **Ikon bohlam**, bukan nomor | Mengikuti Figma S05 |
| Cek terakhir > 24 jam | Kartu "Bagaimana napas Anda hari ini?" di atas, lalu kartu status lama berlabel "Hasil cek terakhir · {tanggal}" | Hasil lama tetap terlihat, tetapi tidak dianggap kondisi hari ini |

## Yang dibuat
| File | Isi |
|---|---|
| `ui/components/SimpleStatusCard.kt` | Kartu status besar untuk Beranda dan Hasil Cek: lingkaran ikon warna level, overline, kata status, kalimat status, baris aksi opsional "… ›", dan slot `content` (untuk gauge saat Detail perhitungan). Warna ikon memakai warna tergelap dari pasangan kontainer/on-kontainer tema, agar kontras tetap cukup di tema terang dan gelap. |
| `ui/simple/SimpleAdviceMapper.kt` (tambahan) | `SimpleTone` (GOOD/CAUTION/ALERT/NEUTRAL), `SimpleReason`, dan `simpleReasons(controlLevel, actionZone, pm25)`, yang menghasilkan 3 baris "Kenapa hasilnya begini?". Pita polusi: Baik → hijau; Sedang/Kurang sehat → kuning (Figma S05a); Tidak sehat → merah; tanpa data → "Belum ada data" (netral). |
| `ui/simple/SimpleLabels.kt` (tambahan) | `AqiCategory.simpleAdviceRes()`: Baik "Aman untuk kegiatan di luar." · Sedang "Bawa obat darurat bila keluar." · Kurang sehat ke atas memakai `step_pollution`. |

## Yang diubah
### Hasil Cek
- **`RiskResultViewModel`**:
  - Konstruktor menjadi `(savedStateHandle, asthmaRepository)`. Semua kode AI dihapus: `explain()`, `giveAiConsentAndExplain()`, pembacaan cache, `isOnline`, dan persetujuan.
  - `RiskResultUiState` mendapat `steps`, `showEmergencyBanner`, dan `reasons`. Field `rules`, `otherReasons`, dan `recommendations` tetap ada untuk Detail perhitungan.
- **`RiskResultScreen`**, urutan dari atas:
  1. `SimpleStatusCard` ("Hasil cek hari ini", atau "Hasil cek · {tanggal}" bila bukan hari ini);
  2. banner darurat (zona MERAH);
  3. "Yang perlu Anda lakukan";
  4. "Kenapa hasilnya begini?" (default tertutup);
  5. tombol garis "Tanya Asisten";
  6. satu baris disclaimer.
- **Isi "Kenapa" saat Detail perhitungan menyala:** pill "DETAIL PERHITUNGAN", `RiskGauge` berskor, 3 statistik (x/4, %, PM2.5), "Metode: …", aturan α (atau alasan GINA), lalu "Rekomendasi lengkap" (teks domain).
- **"Tanya Asisten"** → `navigateToAssistant(prompt = "Jelaskan hasil cek saya dengan bahasa sederhana", assessmentId)`, setara dengan `Screen.Assistant.createRoute(...)`. Parameter `onAskMore` diganti `onAskAssistant(prompt, id)`.
- **Dihapus:**
  - `ui/components/AiExplanationCard.kt` (termasuk `AiExplanationState`);
  - `GaugeCard`, ActionZoneBadge, dan MethodChip dari layar utama Hasil Cek;
  - dialog persetujuan AI di layar ini. `AiConsentDialog` tetap ada karena dipakai Asisten.
- Kolom Room `aiExplanation` beserta DAO-nya dibiarkan, tanpa migrasi.

### Beranda
- `DashboardViewModel`: isi `combine` diekstrak ke fungsi murni `buildDashboardUiState(...)`.
- `DashboardUiState` mendapat properti turunan:
  - `needsCheckIn` (tidak ada cek, atau cek > 24 jam; tepat 24 jam masih dianggap segar);
  - `isAssessmentStale`;
  - `airQualityCategory`.
- `DashboardScreen`, urutan:
  1. sapaan;
  2. `CheckInCard` ("Cek kondisi saya");
  3. `SimpleStatusCard` ("Kondisi hari ini", ketuk → Hasil Cek, aksi "Lihat yang perlu dilakukan");
  4. kartu polusi;
  5. baris "Waktu aman keluar";
  6. aksi cepat (ikon Cek Gejala diganti `Assignment`);
  7. peringatan obat darurat.
- `RiskSummaryCard` dan chip "Tanya kenapa?" dihapus, beserta parameter `onAskWhyClick`/`onNavigateToAssistant` di Screen, Content, dan NavHost.
- **`AirQualityCard`** (juga dipakai di layar Polusi):
  - mode sederhana menampilkan kategori kata besar, pill saran dengan titik warna AQI, dan footer "Perkiraan · Open-Meteo · diperbarui" (tautan CC BY 4.0 dipertahankan);
  - angka µg/m³ dan pill AQI hanya tampil saat Detail perhitungan menyala.

### Cek Gejala
- `ScorePreview` ("Skor sementara x dari 4") dihapus.
- Teks pertanyaan, pengantar, dan "Lihat hasil" sudah sesuai sejak 13A.

### Lain-lain
- `AppViewModelProvider` dan `UdarasaNavHost` mengikuti signature baru.
- KDoc `AssistantRepository` menjelaskan kenapa fungsi penjelasan dipertahankan (lihat di bawah).
- **`strings.xml`:**
  - Dihapus: `dashboard_see_reason`, `dashboard_ask_why`, `dashboard_ask_why_prompt`, `symptom_score_preview`, `result_ai_*` (8 key), `result_rules_title_fuzzy`/`_gina`.
  - Baru: `status_overline_*`, `status_see_steps`, `reason_*`, `pollution_no_data`, `air_advice_*`, `dashboard_check_now`, `result_overline_*`, `result_why_title`, `result_detail_pill`, `result_method`, `result_domain_recommendation_title`, `result_ask_assistant(_prompt)`.
- Aturan implementasi dipatuhi:
  - warna hanya dari `MaterialTheme.colorScheme` atau `UdarasaTheme.colors`;
  - semua teks layar di `strings.xml`;
  - target sentuh ≥ 48 dp: kartu status, header "Kenapa", tombol "Tanya Asisten" (52 dp) dan "Cek kondisi saya", kartu polusi, baris aktivitas, aksi cepat (84 dp), dan peringatan obat.

## `explainAssessment` / `getCachedExplanation`: dipertahankan
Menghapusnya sebenarnya tidak merusak test, karena test AI lama ikut ditulis ulang. Keduanya tetap dipertahankan karena:
1. signature `AssistantRepository` tercantum di `docs/AI_ASSISTANT.md` dan `docs/AUDIT.md` sebagai nama wajib (worksheet/diagram);
2. satu-satunya pemakai `AssistantPrompts.explainPrompt` adalah `explainAssessment`, padahal SIMPLE_UX §Asisten masih menjadwalkan versi barunya;
3. cache `aiExplanation` masih ada.

Agar tidak menjadi kode tanpa test, 3 perilaku AI dari test VM lama dipindah ke `data/repository/DefaultAssistantRepositoryTest`.

## Preview
- **Hasil Cek:** `RiskResultPreviewProvider` berisi 5 sampel dari evaluator asli:
  - Aman (0, 95, 10);
  - Hati-hati (1, 75, 45);
  - Waspada dengan tiupan napas baik (4, 85, 10);
  - Waspada + zona MERAH (4, 40, 100);
  - GINA tanpa tiupan napas/polusi.
- Sampel itu dipakai dua preview `@PreviewLightDark`:
  - `RiskResultSimplePreview` (detail mati, "Kenapa" tertutup);
  - `RiskResultDetailPreview` (detail nyala, "Kenapa" terbuka).
  - Ditambah satu preview Font 1.3.
- **Beranda:** `@PreviewLightDark` untuk sederhana, detail, basi, basi + detail, dan kosong. Preview Tablet dan Font 1.3 tetap.
- **`SimpleStatusCard`:** 3 level.
- **`AirQualityCard`:** sederhana, detail, dan kosong.

## Test
| Kelas | Test | Isi |
|---|---|---|
| `ui/result/RiskResultViewModelTest` | 10 (ditulis ulang) | MENENGAH/KUNING/polusi kurang sehat → langkah medium + masker, alasan kuning, tanpa banner; TINGGI + MERAH → banner, langkah tinggi, alasan merah; RENDAH → 2 langkah, alasan hijau; GINA → "Belum diukur"/"Belum ada data" netral; id tidak ada; `parseFiredRule`/`toUiState` lama. Tanpa AI: VM tidak lagi menerima `AssistantRepository`. |
| `ui/dashboard/DashboardViewModelTest` | 5 (baru) | `needsCheckIn` (kosong, 1 jam, tepat 24 jam, 24 jam + 1 ms → basi); status Aman/Hati-hati/Waspada dan kalimatnya; obat darurat 7 hari (batas inklusif, pengontrol tidak dihitung, peringatan > 2); kategori polusi dan saran. |
| `data/repository/DefaultAssistantRepositoryTest` | 3 (pindahan) | cache: AI dipanggil 1×; tanpa persetujuan tidak ada panggilan; kegagalan tidak di-cache, lalu percobaan ulang berhasil. |
| `ui/simple/SimpleAdviceMapperTest` | +4 | urutan dan isi `simpleReasons`; nada per level/zona; pita polusi di 15/37,5/75/80; data kosong → netral. |
| `ui/simple/SimpleLabelsTest` | +1 | `simpleAdviceRes` untuk 6 kategori. |

`./gradlew assembleDebug testDebugUnitTest --rerun-tasks`: **BUILD SUCCESSFUL, 212 test, 0 gagal, 0 error**. Tidak ada peringatan Kotlin di file yang diubah.

`DashboardViewModel` tidak diuji langsung karena `LocationTracker` butuh `Context`, sedangkan proyek tidak memakai Robolectric/mockk. Yang diuji adalah `buildDashboardUiState`, mengikuti pola `AirQualityViewModelTest`.

## Catatan / sisa
- **Label teknis di Detail perhitungan:** label gauge tetap kata status ("HATI-HATI"), bukan "RISIKO MENENGAH" seperti Figma S05b. Label statistik tetap memakai label 13A ("Skor gejala", "dari tiupan terbaik", "PM2.5 µg/m³"), bukan "Kontrol GINA"/"PEF terbaik".
- **Rekomendasi domain tidak ada di Figma S05b**, tetapi diminta SIMPLE_UX. Rekomendasi ditaruh paling bawah di dalam "Kenapa".
- **Beda batas PM2.5:** `Pm25Band.fromPm25(37.5)` = SEDANG, sedangkan `simpleSteps` mengganti langkah mulai 37,5. Nilai tepat 37,5 tertulis "sedang" tetapi langkahnya menyarankan masker. Ini batas di domain/13A; tidak diubah.
- **`AirQualityCard` di layar Polusi** kini ikut sederhana. Kartu WHO, strip aktivitas, dan "Sumber data" dikerjakan di 13C.
- **Belum diverifikasi visual:** preview belum dirender dan aplikasi belum dijalankan di emulator pada tahap ini.
