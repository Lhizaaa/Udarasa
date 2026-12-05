# Tahap 10C: Pintu masuk kontekstual asisten AI (Beranda & Hasil Risiko)

Acuan: `docs/AI_ASSISTANT.md` §Navigasi & UI, `docs/DESIGN.md` (§`AiExplanationCard`, §`AiConsentDialog`, §Beranda), serta frame Figma "03 Beranda" dan "05 Hasil Risiko".

Tahap ini menambahkan dua jalan masuk ke asisten dari hasil penilaian:
- **Beranda:** chip "✨ Tanya kenapa?" di kartu risiko.
- **Hasil Risiko:** kartu "Penjelasan sederhana" (`AiExplanationCard`). Penjelasannya disimpan di `risk_assessments.aiExplanation`, sehingga satu penilaian hanya sekali memanggil AI.

Skor tetap dihitung `AssessRiskUseCase`. AI hanya menjelaskan.

## Hasil build & test
Perintah `./gradlew assembleDebug testDebugUnitTest`, Minggu 6 Desember 2026 pukul 05.44:

| Ukuran | Hasil |
|---|---|
| Status | **BUILD SUCCESSFUL** (exit 0) |
| Kelas test | 23 |
| Test | **151** lulus, 0 gagal, 0 error, 0 dilewati (sebelum 10C: 147) |
| Test 10C | `ui/result/RiskResultViewModelTest`: 9 (5 lama + 4 baru) |
| Test asisten lainnya | `AssistantViewModelTest` 7, `ScreenTest` 5, `AssistantContextBuilderTest` 4 |
| Peringatan kompilator (`w:`) | 0 |
| `!!` di `app/src` | 0 |
| `Text("…")` hardcode di `app/src/main` | 0 |
| Kunci Gemini di file repo (termasuk file baru yang belum di-*track*) dan log build | 0. Hanya jumlah kemunculan yang dihitung; nilainya tidak pernah ditampilkan. |

Pemanggilan pertama berstatus *up-to-date*, karena kode tidak berubah sejak proses `--rerun` sebelumnya. Perintah lalu diulang dengan `--rerun`, sehingga **semua** 23 file hasil test berstempel waktu proses ini.

## Yang dikerjakan
### 1. Beranda (`DashboardScreen`)
- **Chip baru:** `RiskSummaryCard` memakai `AskWhyChip` sebagai ganti `MethodChip`:
  - `Surface(onClick)` berbentuk pil dengan warna `primaryContainer`;
  - ikon `AutoAwesome` 14dp dan teks "Tanya kenapa?";
  - kliknya terpisah dari klik kartu.
- **Prompt:** chip membuka `Screen.Assistant.createRoute(prompt, assessmentId)` lewat `navigateToAssistant` (lihat §4). Teks prompt dibangun dari string `dashboard_ask_why_prompt` "Kenapa risiko saya %1$s hari ini?" dengan level di-*lowercase* (locale `id-ID`).
- **Tetap ada:** badge zona dan tautan "Lihat alasan & rekomendasi".
- **Pengiriman prompt:** memakai mekanisme 10B. Prompt dikirim sekali setelah ada persetujuan dan perangkat online, lalu dihapus dari `SavedStateHandle`.

### 2. Hasil Risiko (`RiskResultScreen`)
**Urutan isi:** Gauge (chip metode tetap ada) → Statistik → **`AiExplanationCard`** → **kartu detail teknis** → Rekomendasi → Disclaimer.

**`AiExplanationCard`** (`ui/components/AiExplanationCard.kt`):
- Header: avatar ✨ 28dp, judul "Penjelasan sederhana", dan badge "AI".
- Tampilan per keadaan `AiExplanationState`:

  | Keadaan | Tampilan |
  |---|---|
  | `Idle` | tombol tonal "Jelaskan dengan bahasa sederhana" |
  | `Loading` | shimmer 3 baris (tanpa library), `contentDescription` "Membuat penjelasan…" |
  | `Ready(text)` | teks penjelasan, label "Dibuat AI · bisa keliru", dan tombol "Tanya lebih lanjut ›" |
  | `Failed` | pesan ramah dan tombol "Coba lagi" |

- Saat **offline** (keadaan Idle atau Failed), tombol nonaktif dan muncul ikon awan dengan teks "Butuh internet". Penjelasan yang sudah tersimpan tetap tampil walau offline.
- **Persetujuan:** bila belum ada persetujuan, menekan "Jelaskan" membuka `AiConsentDialog` di tempat.
  - "Setuju" menyimpan `aiConsentGiven`, lalu penjelasan dibuat.
  - "Tidak sekarang" menutup dialog. Tidak ada data yang dikirim, dan kartu kembali ke keadaan awal.
- **"Tanya lebih lanjut"** membuka Tanya dengan `assessmentId`, sehingga pill konteks menampilkan penilaian ini.

**`TechnicalDetailCard`** (privat, menggantikan `WhyCard`):
- Judul "Detail teknis (aturan fuzzy)" bila ada aturan fuzzy, atau "Detail teknis (GINA)" untuk metode GINA.
- Header bisa diklik: tinggi ≥48dp, `Role.Button`, dan `stateDescription`.
- Chevron berputar dengan `animateFloatAsState`, isi tampil di `AnimatedVisibility`, dan status `rememberSaveable` **default terbuka**.

### 3. ViewModel (`RiskResultViewModel`)
- **Konstruktor:** `(savedStateHandle, asthmaRepository, assistantRepository, userPreferencesRepository, isOnline: Flow<Boolean>)`.
- **`RiskResultUiState`** mendapat field baru: `aiExplanation: AiExplanationState = Idle`, `isOffline`, dan `needsAiConsent`.
- **`uiState`** dibentuk dengan `combine(observeAssessment, _explanation, isOnline, consent).stateIn(WhileSubscribed(5000))`.
- **`init`:** memanggil `assistantRepository.getCachedExplanation(id)`. Bila ada cache, status menjadi `Ready` **tanpa** memanggil AI.
- **`explain()`:**
  - tidak melakukan apa pun tanpa persetujuan, saat offline, saat sedang `Loading`, atau bila sudah `Ready`;
  - selain itu status menjadi `Loading` secara sinkron, lalu `explainAssessment(id)` menghasilkan `Ready` atau `Failed`. `CancellationException` dilempar ulang.
- **`giveAiConsentAndExplain()`:** menyimpan persetujuan, lalu membuat penjelasan.

### 4. Navigasi (`UdarasaNavHost`)
- **`navigateToAssistant(prompt, assessmentId)`** (baru) dipakai chip Beranda dan "Tanya lebih lanjut". Pindahnya seperti ke tab Tanya: `popUpTo(dashboard){ saveState }` dan `launchSingleTop`. Pemanggilan ini **tanpa** `restoreState`, supaya argumen baru selalu dipakai.
- **Perbaikan bug di `navigateToTopLevel(DASHBOARD)`** (ditemukan saat cek visual):
  - **Gejala:** setelah membuka Tanya lewat chip Beranda, menekan tab "Beranda" tidak berpindah.
  - **Penyebab:** `restoreState` memulihkan tumpukan yang baru saja disimpan, yaitu Tanya di atas Beranda.
  - **Perbaikan:** tab Beranda (tujuan awal) kini cukup memakai `popBackStack(dashboard, inclusive = false, saveState = true)`. Tab lain tidak berubah.

### 5. Data
- `AssistantRepository.getCachedExplanation(assessmentId): String?` (baru) hanya membaca `riskAssessmentDao.getAiExplanation`, tanpa memanggil AI.
- `explainAssessment` tetap memeriksa cache lebih dulu, lalu persetujuan, lalu memanggil AI, lalu menyimpan ke `aiExplanation`.

## Nama baru (sudah dicatat di `docs/AI_ASSISTANT.md` / `docs/DESIGN.md`)
- **Komponen:**
  - `ui/components/AiConsentDialog.kt`: `AiConsentDialog(onAgree, onDecline)`. Dipindah dari `AssistantScreen` (sebelumnya privat) dan dipakai bersama Tanya dan Hasil Risiko.
  - `ui/components/AiExplanationCard.kt`: `AiExplanationCard(state, isOffline, onExplain, onAskMore)` dan `sealed interface AiExplanationState { Idle, Loading, Ready(text), Failed }`.
- **Judul kartu yang bisa dilipat:** "Detail teknis (aturan fuzzy)" (`result_rules_title_fuzzy`) dan "Detail teknis (GINA)" (`result_rules_title_gina`).
- **Repository:** `AssistantRepository.getCachedExplanation`.
- **ViewModel:** `RiskResultUiState.aiExplanation/isOffline/needsAiConsent` dan `RiskResultViewModel.explain/giveAiConsentAndExplain`.
- **Navigasi:** `NavHostController.navigateToAssistant`.
- **Parameter callback:**
  - `DashboardScreen(onNavigateToAssistant)`, `DashboardContent(onAskWhyClick)`;
  - `RiskResultScreen(onAskMore)`, `RiskResultContent(onExplain, onGiveAiConsent, onAskMore)`.
- **Fungsi privat:** `AskWhyChip`, `TechnicalDetailCard`.
- **`formatChatText`** di `ChatBubble.kt` kini `internal`, supaya juga dipakai `AiExplanationCard`.
- **String baru:**
  - `dashboard_ask_why`, `dashboard_ask_why_prompt`;
  - `result_ai_title`, `result_ai_badge`, `result_ai_explain`, `result_ai_loading`, `result_ai_label`, `result_ai_ask_more`, `result_ai_needs_internet`, `result_ai_error`;
  - `result_rules_title_fuzzy`, `result_rules_title_gina`, `result_rules_expanded`, `result_rules_collapsed`.

  `result_why_title` dihapus.

## Test
- **Test util bersama** (`app/src/test/.../testutil/`) dipakai `RiskResultViewModelTest` dan `AssistantViewModelTest`. Tiruan privat di `AssistantViewModelTest` dihapus.
  - `InMemoryChatMessageDao`;
  - `InMemoryRiskAssessmentDao`, yang benar-benar menyimpan `aiExplanation`;
  - `CountingAiChatClient`, yang menghitung `calls` dan bisa diberi `failure`.
- **`RiskResultViewModelTest`** memakai `DefaultAssistantRepository` asli dan `FakeAsthmaRepository` berisi satu penilaian fuzzy:

  | Test | Yang diperiksa |
  |---|---|
  | `explain_usesCachedAiExplanation_clientCalledOnce` | `explain()` → `Ready`, klien 1×. `explain()` lagi → tetap 1×. ViewModel baru dengan id yang sama langsung `Ready` dari cache, klien tetap **1×**, dan teksnya sama dengan yang tersimpan di DAO. |
  | `explain_offline_doesNothing` | `isOffline = true`, status tetap `Idle`, klien 0×. |
  | `explain_failure_showsFailedThenRetrySucceeds` | Klien gagal → `Failed`. "Coba lagi" setelah pulih → `Ready`. |
  | `explain_withoutConsent_sendsNothingUntilConsentGiven` | Tanpa persetujuan klien 0× dan `needsAiConsent = true`. `giveAiConsentAndExplain()` → `Ready`, klien 1×. |

## Cek visual (AVD `Udarasa_Check`, emulator-5558; emulator lain tidak disentuh)
APK dipasang dengan `adb -s emulator-5558 install -r`, tanpa `installDebug`. Semua skenario lulus:

| Skenario | Hasil |
|---|---|
| Beranda: chip "Tanya kenapa?" | Tampil sesuai Figma; badge zona dan tautan "Lihat alasan & rekomendasi" tetap ada. |
| Chip → Tanya | Prompt "Kenapa risiko saya menengah hari ini?" terkirim **satu kali** (1 gelembung pengguna) dan dijawab Gemini. |
| Chip → Tanya → tab Beranda (setelah perbaikan) | Kembali ke Beranda. |
| Hasil, metode GINA (lokasi emulator tidak terbaca, jadi tanpa PM2.5) | Judul kartu "Detail teknis (GINA)"; kartu bisa dilipat dan dibuka lagi. |
| "Jelaskan" tanpa persetujuan | `AiConsentDialog` muncul. "Tidak sekarang" mengembalikan kartu ke keadaan awal. "Setuju" → shimmer → teks Gemini → "Dibuat AI · bisa keliru / Tanya lebih lanjut ›". |
| Buka ulang dari Riwayat | Teks langsung tampil dari cache, tanpa shimmer. |
| "Tanya lebih lanjut" | Tanya terbuka dengan pill "Konteks: Risiko Menengah · Zona Kuning". |
| Mode pesawat, penilaian baru | Tombol "Jelaskan…" nonaktif + "Butuh internet"; layar Tanya menampilkan banner offline. |

## Perbedaan dengan Figma / catatan
- **Kartu AI:** di dokumen awal judulnya "Mengapa hasil ini?". Mengikuti frame Figma "05 Hasil Risiko" terbaru, judulnya menjadi "Penjelasan sederhana" dengan badge "AI". Spesifikasi di DESIGN.md sudah diperbarui.
- **Chip metode** ("Fuzzy Mamdani"/"GINA (crisp)") tetap ada di gauge Hasil Risiko. Di Beranda chip ini digantikan "Tanya kenapa?".
- **Panjang jawaban:** Gemini sering menjawab ±5 kalimat, padahal prompt meminta 2–3. Ini soal kepatuhan model terhadap prompt, bukan bug. Bila perlu, bisa dipertegas di `AssistantPrompts.explainPrompt` atau dengan membatasi `maxOutputTokens`.
- **Prompt chip saat offline:** prompt menunggu di `SavedStateHandle` dan baru dikirim setelah perangkat online lagi (perilaku 10B).
- Belum ada commit.
