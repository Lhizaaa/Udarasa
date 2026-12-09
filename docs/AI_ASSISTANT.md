# AI_ASSISTANT.md — Asisten "Tanya Udarasa" (Tahap 10)

Taruh di `docs/AI_ASSISTANT.md`. **Tahap 13:** aturan menulis AI, `SYSTEM_INSTRUCTION`, `explainPrompt`, nama tab "Asisten", dan pintu masuk dari Hasil Cek mengikuti `docs/SIMPLE_UX.md` §Asisten AI (mengalahkan bagian di bawah bila berbeda); `AiExplanationCard` dihapus dari Hasil Cek. Nama kelas/file/rute di sini WAJIB dipakai persis (dipakai di worksheet & diagram).

## Prinsip
- **AI bukan model keputusan.** Skor & tingkat risiko tetap dari `AssessRiskUseCase` (fuzzy/GINA). AI hanya: (1) chat edukasi kontekstual,
  (2) "Jelaskan dengan bahasa sederhana" untuk hasil penilaian. Saran waktu aktivitas dihitung kode (bukan AI, Tahap 11 — `docs/ACTIVITY_WINDOW.md`); AI hanya boleh menjelaskannya.
- AI dilarang: diagnosis, mengubah dosis/obat, membantah atau menghitung ulang skor. Gejala berat → arahkan ke IGD/119.
- Data minimal: tanpa nama & tanpa koordinat. Perlu persetujuan pengguna sekali (`aiConsentGiven`).
- Penyedia default **Gemini API** (kunci gratis dari Google AI Studio, ada batas kuota). Diakses lewat interface agar bisa diganti.

## Konfigurasi
- `local.properties` (TIDAK di-commit): `GEMINI_API_KEY=...` dan `GEMINI_MODEL=...` (cek ID model Flash terbaru di
  https://ai.google.dev/gemini-api/docs/models; default `gemini-3.5-flash`). Dibaca di `app/build.gradle.kts` → `BuildConfig.GEMINI_API_KEY`,
  `BuildConfig.GEMINI_MODEL` (`buildFeatures.buildConfig = true`).
- Kunci kosong → `FakeAiChatClient` dipakai otomatis + banner "Mode demo (tanpa kunci API)". Berguna untuk Expo tanpa internet.
- Batasan prototipe (catat di QNA): kunci di APK bisa diekstrak; produksi wajib lewat backend/proxy.

## Kelas (paket `com.udarasa.app`)
| File | Isi |
|---|---|
| `domain/model/ChatRole.kt` | `enum class ChatRole { USER, ASSISTANT }` |
| `domain/model/ChatMessage.kt` | `data class ChatMessage(id:Long=0, role:ChatRole, text:String, createdAt:Long, assessmentId:Long?, isSafetyNotice:Boolean=false)` |
| `domain/assistant/AssistantPrompts.kt` | `object AssistantPrompts { SYSTEM_INSTRUCTION; fun explainPrompt(context:String): String }` |
| `domain/assistant/AssistantContextBuilder.kt` | `class AssistantContextBuilder { fun build(assessment:RiskAssessment?, airQuality:AirQuality?, relieverUses7d:Int, activityAdvice:ActivityAdvice? = null): String }` — tanpa nama/koordinat; parameter `activityAdvice` ditambahkan di Tahap 11 → baris "- Jendela aktivitas (dihitung aplikasi): 07.00–09.00, PM2.5 maks 10 µg/m³, status RECOMMENDED." ("besok …" bila esok hari; "prakiraan belum tersedia." bila NO_DATA). Konstruktor opsional `zoneId` (default zona perangkat) untuk jam lokal; `DefaultAssistantRepository` mengambil nilai pertama `GetActivityAdviceUseCase()` |
| `domain/assistant/RedFlagDetector.kt` | `class RedFlagDetector { fun isEmergency(text:String): Boolean }` — kata kunci bahasa Indonesia |
| `data/ai/AiChatClient.kt` | `interface AiChatClient { val isConfigured:Boolean; suspend fun generate(systemInstruction:String, history:List<ChatMessage>): Result<String> }` |
| `data/ai/GeminiChatClient.kt` | Implementasi #1, memakai `GeminiApi` (Retrofit) |
| `data/ai/FakeAiChatClient.kt` | Implementasi #2, jawaban demo deterministik (tanpa jaringan; dipakai test & mode demo) |
| `data/ai/GeminiApi.kt` | `@POST("v1beta/models/{model}:generateContent") suspend fun generateContent(@Path("model") model:String, @Header("x-goog-api-key") key:String, @Body body:GenerateContentRequest): GenerateContentResponse` |
| `data/ai/dto/GeminiDtos.kt` | `GenerateContentRequest(contents, systemInstruction, generationConfig)`, `ContentDto(role, parts)`, `PartDto(text)`, `GenerationConfigDto(temperature=0.3, maxOutputTokens=512)`, `GenerateContentResponse(candidates, promptFeedback)`, `CandidateDto(content, finishReason)` — `ignoreUnknownKeys` |
| `data/local/entity/ChatMessageEntity.kt` + `dao/ChatMessageDao.kt` | Tabel `chat_messages(id, role, text, createdAt, assessmentId?, isSafetyNotice)`; FK `assessmentId`→risk_assessments (SET_NULL) |
| `RiskAssessmentEntity` | Kolom baru `aiExplanation: String?` (cache penjelasan). `UdarasaDatabase` versi 3 |
| `data/repository/AssistantRepository.kt` | `interface AssistantRepository { fun observeMessages(): Flow<List<ChatMessage>>; suspend fun sendMessage(text:String, assessmentId:Long?): Result<Unit>; suspend fun explainAssessment(assessmentId:Long): Result<String>; suspend fun getCachedExplanation(assessmentId:Long): String?; suspend fun clearHistory() }` — `getCachedExplanation` (Tahap 10C) membaca cache `aiExplanation` tanpa memanggil AI |
| `data/repository/DefaultAssistantRepository.kt` | Room + `AiChatClient` + `AssistantContextBuilder` + `RedFlagDetector`; riwayat yang dikirim maks. 10 pesan terakhir |
| `ui/assistant/AssistantScreen.kt`, `AssistantViewModel.kt` | `AssistantUiState(messages, input, isSending, isDemoMode, needsConsent, isOffline, errorMessage, contextAssessment)`; `onInputChange`, `send`, `onSuggestionClick`, `giveConsent`, `clearHistory` |
| `ui/components/ChatBubble.kt` | Gelembung pengguna (kanan, `primaryContainer`) & asisten (kiri, `surface`, avatar ✨); varian `SafetyNotice` berwarna `zoneRedContainer` |
| `ui/components/AiExplanationCard.kt` | Kartu "Penjelasan sederhana" di `RiskResultScreen`: tombol → loading shimmer → 2–3 kalimat + label "Dibuat AI · bisa keliru" + tombol "Tanya lebih lanjut"; keadaan `sealed interface AiExplanationState { Idle, Loading, Ready(text), Failed }` |
| `ui/components/AiConsentDialog.kt` | `AiConsentDialog(onAgree, onDecline)` — dialog persetujuan data yang dipakai bersama `AssistantScreen` dan `RiskResultScreen`; "Tidak sekarang" = tidak ada data dikirim |

## Navigasi & UI
- Rute baru: `Screen.Assistant` = `assistant?prompt={prompt}&assessmentId={assessmentId}` (keduanya opsional; `prompt` String nullable
  URL-encoded, `assessmentId` Long default -1). Helper `Screen.Assistant.createRoute(prompt:String?=null, assessmentId:Long?=null)`.
- `TopLevelDestination` jadi 5, urutan: DASHBOARD "Beranda", AIR_QUALITY "Udara", **ASSISTANT "Tanya"**, HISTORY "Riwayat", SETTINGS "Profil".
- Pintu masuk kontekstual: chip "✨ Tanya kenapa?" di kartu risiko Beranda (menggantikan chip metode) → `createRoute("Kenapa risiko saya <level> hari ini?", id)`;
  `AiExplanationCard` di `RiskResultScreen` (di antara statistik & kartu aturan; kartu aturan diberi judul "Detail teknis (aturan fuzzy)" untuk metode fuzzy
  atau "Detail teknis (GINA)" untuk metode GINA, bisa dilipat, default terbuka) → "Tanya lebih lanjut" = `createRoute(assessmentId = id)`. Penjelasan dari
  `explainAssessment` disimpan di `aiExplanation`; saat layar dibuka ulang dibaca lewat `getCachedExplanation` (AI tidak dipanggil lagi). Tanpa persetujuan →
  `AiConsentDialog` di tempat; offline → tombol nonaktif + "Butuh internet"; gagal → pesan ramah + "Coba lagi". Selesai di Tahap 10C.
- Layar Tanya: TopAppBar "Tanya Udarasa" + subjudul "Asisten edukasi AI"; banner disclaimer; saat kosong 3 chip saran
  ("Kenapa risiko saya menengah?", "Apa arti zona kuning?", "Kapan harus ke IGD?"; chip pertama memakai level penilaian terakhir, di atas kolom input); daftar pesan `LazyColumn` (`reverseLayout`), indikator mengetik,
  kolom input + tombol kirim (nonaktif saat offline/mengirim). Pertama kali dibuka → dialog persetujuan data.
  Baris konteks (Figma "11 Tanya Udarasa"): `AssistantUiState.contextAssessment: RiskAssessment?` = penilaian dari argumen
  `assessmentId` atau penilaian terakhir; tampil sebagai pill "Konteks: Risiko … · Zona … · PM2.5 …" hanya bila ada (Tahap 10B).
- Settings: bagian "Asisten AI": status persetujuan (bisa dicabut), "Hapus riwayat chat", label mode demo bila tanpa kunci.

## Alur `sendMessage`
1. Simpan pesan pengguna. 2. `RedFlagDetector.isEmergency(text)` → true: simpan balasan tetap (`isSafetyNotice=true`) berisi langkah darurat
   (gunakan pelega sesuai rencana aksi, hubungi 119/ke IGD) TANPA memanggil AI. 3. Selain itu: bangun konteks (`AssistantContextBuilder`),
   panggil `AiChatClient.generate(AssistantPrompts.SYSTEM_INSTRUCTION + konteks, 10 pesan terakhir)`. 4. Respons kosong/diblokir/error →
   pesan ramah "Maaf, asisten sedang tidak bisa menjawab. Coba lagi nanti." 5. Simpan balasan.

## SYSTEM_INSTRUCTION (versi Tahap 10 — diganti di Tahap 13, lihat `docs/SIMPLE_UX.md`)
Kamu "Tanya Udarasa", asisten edukasi asma. Jawab singkat (≤ 5 kalimat), ramah, bahasa awam. Gunakan konteks penilaian yang diberikan, jangan
mengarang angka. Jangan mendiagnosis, jangan menyarankan/mengubah dosis atau obat, jangan membantah skor sistem. Untuk keputusan pengobatan arahkan
ke rencana aksi asma dari dokter. Bila ada tanda bahaya (sesak berat, sulit bicara, bibir kebiruan, pelega tidak membantu) minta segera ke IGD/119.
Tolak topik di luar asma/kualitas udara dengan sopan. Akhiri jawaban klinis dengan pengingat bahwa ini bukan pengganti dokter.

## Test (app/src/test)
`domain/assistant/RedFlagDetectorTest`, `domain/assistant/AssistantContextBuilderTest` (pastikan tanpa nama/koordinat),
`data/ai/GeminiDtosTest` (parse contoh JSON respons), `ui/assistant/AssistantViewModelTest` (Fake client; jalur darurat tidak memanggil AI;
mode demo saat kunci kosong).
