# 10A — Data & Fondasi Asisten AI "Tanya Udarasa" (tanpa UI)

Status: `./gradlew assembleDebug testDebugUnitTest` **lulus**.
- 135 test di 21 kelas, 0 gagal (sebelumnya 124 di 18 kelas). Dijalankan ulang dengan `--rerun` (5 Des 2026, 16.27 UTC), karena run biasa melaporkan task test UP-TO-DATE.
- `!!` = 0; `import android.*` di `domain/` = 0.
- Nilai kunci API tidak pernah dicetak atau di-commit (`local.properties` ada di `.gitignore`).

Acuan: `docs/AI_ASSISTANT.md`. UI (`ui/assistant/*`, `ChatBubble`, `AiExplanationCard`, rute `Screen.Assistant`, tab "Tanya", bagian Settings, `AssistantViewModelTest`) dikerjakan di Tahap 10B.

## Verifikasi keamanan kunci API
Diperiksa 5 Des 2026 setelah build dan test lulus.

| Cek | Hasil | Cara |
|---|---|---|
| (a) `GEMINI_API_KEY` di kode hanya ada di `build.gradle.kts`, `BuildConfig`, `AppContainer` | ✅ Ya | `grep -rn` pada `*.kt`, `*.kts`, `*.java` di luar `build/`: hanya `app/build.gradle.kts:34` (`buildConfigField`), `di/AppContainer.kt:141–142` (pilih klien), dan `BuildConfig.java` hasil generate. Nama variabel juga disebut di dokumen (CLAUDE.md, AI_ASSISTANT.md, QNA.md, catatan ini) dan di `local.properties` sebagai sumber nilai. Itu wajar, bukan kode |
| (b) Nilai kunci tidak tercetak di log | ✅ Ya | Nilai dibaca ke variabel shell lalu hanya **dihitung** kemunculannya (tidak dicetak). Hasilnya 0 di log Gradle dan log task sesi ini, hasil/laporan unit test, `app/src`, `docs/`, CLAUDE.md, dan seluruh file ter-track git. Nilai hanya ada di `local.properties` dan artefak `app/build/` (BuildConfig, dex, serta `AppContainer.class` karena konstanta `BuildConfig` di-*inline*), sesuai desain |
| (b) Jalur log saat runtime | ✅ Aman (dicek dari kode; logcat belum diuji karena belum ada UI) | Tidak ada `Log.*`, `println`, atau `printStackTrace` di `data/ai`, `di`, dan `DefaultAssistantRepository`. Klien Gemini: `HttpLoggingInterceptor.Level.BASIC` (metode, URL, status; tanpa header/isi) + `redactHeader(GeminiApi.API_KEY_HEADER)`, hanya di build debug. Kunci dikirim lewat header, bukan URL. `Level.BODY` hanya dipakai klien Open-Meteo, yang tidak membawa kunci |
| (c) `local.properties` di `.gitignore` | ✅ Ya | `git check-ignore -v` → `.gitignore:15`; `git ls-files local.properties` = 0; riwayat commit yang memuat file itu = 0 |

**Batasan yang tetap berlaku** (QNA no. 27): kunci ikut di dalam APK (`BuildConfig`), jadi bisa diekstrak dengan dekompilasi. Untuk produksi, permintaan ke AI harus lewat backend/proxy.

## Yang dibuat

**Build:**
- `app/build.gradle.kts` membaca `local.properties` dengan `java.util.Properties`.
- Dua `buildConfigField` dibuat: `BuildConfig.GEMINI_API_KEY` dan `BuildConfig.GEMINI_MODEL`, default `""`. `buildConfig = true` sudah aktif sebelumnya.
- Di mesin ini kunci terisi, jadi `AppContainer` memilih `GeminiChatClient`.

**Domain (Kotlin murni):**
- `ChatRole`, `ChatMessage`, dan `UserPreferences.aiConsentGiven`.
- `AssistantPrompts`:
  - `SYSTEM_INSTRUCTION` persis paragraf di dokumen;
  - `explainPrompt()`;
  - `EMERGENCY_REPLY` (pelega sesuai rencana aksi, 119/IGD);
  - `FALLBACK_REPLY` ("Maaf, asisten sedang tidak bisa menjawab. Coba lagi nanti.").
- `AssistantContextBuilder.build(assessment, airQuality, relieverUses7d)`:
  - isi: metode, skor atau "tanpa skor (metode GINA)", level, kontrol x/4, %PEF dan zona, PM2.5 saat penilaian, aturan aktif, PM2.5 kini dan AQI PM2.5 beserta kategori, pemakaian pelega 7 hari;
  - `latitude`/`longitude` tidak pernah dibaca, dan nama pengguna tidak tersedia sebagai parameter;
  - parameter `activityAdvice` baru ditambahkan di Tahap 11.
- `RedFlagDetector.isEmergency()`:
  - teks dinormalisasi (huruf kecil, tanpa tanda baca), lalu dicocokkan dengan regex untuk sesak berat, tidak bisa bernapas, sulit bicara, kebiruan, pelega/inhaler tidak membantu/mempan, dan pingsan;
  - sengaja konservatif.

**`data/ai`:**
- **`AiChatClient`** (interface).
- **`GeminiApi`:** `@POST("v1beta/models/{model}:generateContent")`, kunci lewat header `x-goog-api-key`.
- **`dto/GeminiDtos`:**
  - DTO sesuai dokumen + `PromptFeedbackDto`;
  - `GenerateContentResponse.firstText()`.
- **`GeminiChatClient`:**
  - model kosong → `DEFAULT_MODEL = "gemini-3.5-flash"`;
  - peran `user`/`model`;
  - balasan darurat tidak dikirim, dan riwayat dimulai dari pesan pengguna;
  - `Result.failure` bila diblokir, kosong, `finishReason` keamanan, atau galat jaringan.
- **`FakeAiChatClient`:** jawaban demo deterministik berdasarkan kata kunci, `isConfigured = false`.

**Room v3:**
- `ChatMessageEntity` (`chat_messages`, FK `assessmentId` → `risk_assessments` SET_NULL, beserta indeks).
- `ChatMessageDao`: `insert`, `observeAll`, `observeRecent(limit)` (Flow), `deleteAll`.
- `RiskAssessmentEntity.aiExplanation: String? = null`.
- `RiskAssessmentDao`: `getAiExplanation(id)`, `updateAiExplanation(id, text)`.
- `Converters`: `ChatRole`.
- `Mappers`: `ChatMessageEntity.toDomain()` dan `ChatMessage.toEntity()`.
- `UdarasaDatabase`: `version = 3`, `chatMessageDao()`.
- v2 → v3 **tanpa migrasi** (belum rilis). `fallbackToDestructiveMigration(dropAllTables = true)` menghapus data sekali saat pembaruan (QNA no. 26). Domain `RiskAssessment` tidak diubah, sesuai signature di CLAUDE.md.

**Repository:** `AssistantRepository` dan `DefaultAssistantRepository`.

`sendMessage(text, assessmentId)`:
1. Teks kosong → `failure`.
2. Tanda bahaya diperiksa. Bila **bukan** darurat dan persetujuan belum ada → `failure`, tanpa menyimpan dan tanpa mengirim apa pun.
3. Simpan pesan pengguna.
4. Darurat → simpan `EMERGENCY_REPLY` (`isSafetyNotice = true`), `success`, **AI tidak dipanggil**.
5. Konteks dari asesmen terkait (atau yang terbaru), cache udara terakhir, dan jumlah pelega 7 hari. Lalu `generate(SYSTEM_INSTRUCTION + konteks, 10 pesan terakhir)`.
6. Gagal → simpan `FALLBACK_REPLY` dan kembalikan `failure`. Berhasil → simpan balasan.

Fungsi lain:
- `explainAssessment(id)`: cek cache `aiExplanation`, lalu persetujuan, lalu `generate(SYSTEM_INSTRUCTION, [explainPrompt(konteks)])`, lalu simpan ke cache. Penjelasan tidak masuk riwayat chat.
- `clearHistory()`.

**`AppContainer`:**
- `chatMessageDao`.
- `geminiApi`:
  - Retrofit terpisah, base `https://generativelanguage.googleapis.com/`;
  - OkHttp **baru** dengan timeout 30 detik;
  - log debug `BASIC` + `redactHeader("x-goog-api-key")`;
  - `Json { ignoreUnknownKeys; encodeDefaults; explicitNulls = false }`.
- `aiChatClient`: Gemini bila kunci tidak kosong, selain itu Fake.
- `assistantContextBuilder`, `redFlagDetector`, `assistantRepository`.

## Test baru (11)
- **`domain/assistant/RedFlagDetectorTest` (3):**
  - tanda bahaya: sesak berat, "TIDAK BISA bernapas!", kebiruan, susah bicara, pelega/inhaler tidak mempan, pingsan;
  - bukan darurat: "Apa arti zona kuning?", "Kapan harus ke IGD?", sesak ringan, teks kosong.
- **`domain/assistant/AssistantContextBuilderTest` (4):**
  - tanpa koordinat (format titik dan koma), tanpa kata latitude/longitude/koordinat/nama;
  - isi konteks fuzzy (skor 58,7, menengah, zona kuning, AQI PM2.5 124, pelega 3 kali);
  - GINA tanpa skor;
  - semua input null tetap menghasilkan teks yang valid.
- **`data/ai/GeminiDtosTest` (4):**
  - parse respons sukses (2 part digabung, field tak dikenal diabaikan);
  - respons diblokir → `firstText() == null`;
  - respons kosong dan `MAX_TOKENS` tanpa teks → `null`;
  - serialisasi request (`systemInstruction` tanpa `role`, peran `user`/`model`, `temperature = 0.3`, `maxOutputTokens = 512`).

## Nama tambahan (pendukung, di luar tabel dokumen)
- `AssistantPrompts.EMERGENCY_REPLY` / `FALLBACK_REPLY`
- `PromptFeedbackDto`, `GenerateContentResponse.firstText()`
- `GeminiApi.BASE_URL` / `API_KEY_HEADER`, `GeminiChatClient.DEFAULT_MODEL`
- `ChatMessageDao.insert/observeAll/observeRecent/deleteAll`, `RiskAssessmentDao.getAiExplanation/updateAiExplanation`
- `UserPreferencesRepository.setAiConsentGiven`
- `AppContainer.chatMessageDao/geminiApi/aiChatClient/assistantContextBuilder/redFlagDetector/assistantRepository`, konstanta privat `AI_TIMEOUT_SECONDS`

## Dokumen
- `CLAUDE.md` (149 baris): baris Room menjadi v3 (tabel `chat_messages`, kolom `aiExplanation?`, v2→v3 destruktif), ditambah bagian "Asisten AI" yang merujuk `docs/AI_ASSISTANT.md`.
- `docs/QNA.md`: bagian E, no. 26 (migrasi destruktif) dan no. 27 (keamanan kunci API dan data yang dikirim). Judul menjadi 27 pertanyaan. `docs/DEMO_SCRIPT.md` ikut menyebut 27.

## Catatan untuk 10B
- **Belum diuji dengan kunci nyata** (tahap ini tanpa UI).
- **Risiko token "thinking".** Model Flash generasi baru memakai sebagian kuota token untuk "berpikir". Dengan `maxOutputTokens = 512`, jawaban bisa terpotong (`MAX_TOKENS` tanpa teks). Kasus ini sudah menjadi `failure` → `FALLBACK_REPLY`. Bila sering terjadi, tambahkan `thinkingConfig` setelah dicek ke dokumentasi Gemini.
- **Pemasangan ulang di perangkat uji.** Upgrade ke v3 menghapus riwayat sekali. Preferensi DataStore tetap ada.
