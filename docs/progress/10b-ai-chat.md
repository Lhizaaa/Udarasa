# Tahap 10B: Asisten chat "Tanya Udarasa" (UI)

Acuan: `docs/AI_ASSISTANT.md` §Navigasi & UI, `docs/DESIGN.md`, dan frame Figma "11 Tanya Udarasa" (`47:593`).

Tahap ini memasang layar Tanya di atas fondasi Tahap 10A (`docs/progress/10a-ai-data.md`):
- tab ke-3 di navigasi;
- bagian "Asisten AI" di Profil;
- `AssistantViewModelTest`.

Skor risiko tetap dihitung `AssessRiskUseCase`. AI hanya memberi penjelasan edukatif.

## Hasil build & test
`./gradlew assembleDebug testDebugUnitTest --rerun`, 6 Desember 2026:

| Ukuran | Hasil |
|---|---|
| Status | **BUILD SUCCESSFUL** |
| Kelas test | 23 |
| Test | **147** lulus, 0 gagal, 0 error, 0 dilewati (sebelum 10B: 135) |
| Test baru | `ui/assistant/AssistantViewModelTest` (7), `ui/navigation/ScreenTest` (5) |
| Peringatan kompilator | 0 |

Hasil test memang baru. `--rerun` memaksa test dijalankan ulang, dan stempel waktu file hasilnya adalah waktu proses ini.

## Tabel rute NavHost terbaru (`UdarasaNavHost`)
| # | `Screen` | Rute | Argumen (tipe, default) | Layar | Dibuka dari |
|---|---|---|---|---|---|
| 1 | `Onboarding` | `onboarding` | – | `OnboardingScreen` | Start bila `onboardingCompleted=false`; selesai → Dashboard (onboarding dibuang dari back stack) |
| 2 | `Dashboard` | `dashboard` | – | `DashboardScreen` | Start bila onboarding selesai; tab "Beranda"; "Tidak sekarang" di dialog persetujuan Tanya |
| 3 | `SymptomCheck` | `symptom_check` | – | `SymptomCheckScreen` | Beranda; PeakFlow "Cek risiko" |
| 4 | `PeakFlow` | `peak_flow` | – | `PeakFlowScreen` | Beranda |
| 5 | `AirQuality` | `air_quality` | – | `AirQualityScreen` | Tab "Udara"; Beranda |
| 6 | `RiskResult` | `risk_result/{assessmentId}` | `assessmentId`: `LongType`, wajib | `RiskResultScreen` | SymptomCheck setelah submit; Beranda; Riwayat |
| 7 | **`Assistant`** | **`assistant?prompt={prompt}&assessmentId={assessmentId}`** | `prompt`: `StringType`, nullable, default `null`; `assessmentId`: `LongType`, default `-1` (`NO_ASSESSMENT_ID`) | `AssistantScreen` | Tab "Tanya" (`createRoute()` = `assistant`); di 10C juga chip Beranda dan `AiExplanationCard` |
| 8 | `History` | `history` | – | `HistoryScreen` | Tab "Riwayat" |
| 9 | `Medication` | `medication` | – | `MedicationScreen` | Beranda |
| 10 | `Settings` | `settings` | – | `SettingsScreen` | Tab "Profil"; Beranda; PeakFlow (atur PEF terbaik) |

Tab `TopLevelDestination` (`NavigationSuiteScaffold`), dari kiri ke kanan:

| Urutan | Enum | Label | Ikon | Rute yang dinavigasikan |
|---|---|---|---|---|
| 1 | DASHBOARD | Beranda | `Home` | `dashboard` |
| 2 | AIR_QUALITY | Udara | `Air` | `air_quality` |
| 3 | **ASSISTANT** | **Tanya** | `AutoAwesome` | `assistant` (lewat `Screen.Assistant.createRoute()`) |
| 4 | HISTORY | Riwayat | `History` | `history` |
| 5 | SETTINGS | Profil | `Person` | `settings` |

## Perbandingan dengan `docs/AI_ASSISTANT.md` §Navigasi & UI
| Ketentuan dokumen | Di kode | Status |
|---|---|---|
| Rute `Screen.Assistant` = `assistant?prompt={prompt}&assessmentId={assessmentId}` | `Screen.kt`: string persis sama; diuji `ScreenTest.assistantRoutePattern_matchesDocument` | Sesuai |
| Kedua argumen opsional | `navArgument`: `prompt` punya `defaultValue = null`, `assessmentId` punya `defaultValue = -1L` | Sesuai |
| `prompt` String nullable, URL-encoded | `StringType`, `nullable = true`; `createRoute` memakai percent-encoding UTF-8 (spasi → `%20`); diuji bolak-balik encode/decode | Sesuai |
| `assessmentId` Long default -1 | `LongType`, `NO_ASSESSMENT_ID = -1L`; ViewModel menganggap nilai < 0 sebagai "penilaian terbaru" | Sesuai |
| `createRoute(prompt:String?=null, assessmentId:Long?=null)` | Signature sama; argumen null tidak ditulis ke rute (`createRoute()` = `assistant`) | Sesuai |
| `TopLevelDestination` 5 item: DASHBOARD, AIR_QUALITY, ASSISTANT "Tanya", HISTORY, SETTINGS | `TopLevelDestination.kt`, urutan dan label sama | Sesuai |
| Pintu masuk kontekstual: chip "✨ Tanya kenapa?" di Beranda dan `AiExplanationCard` di `RiskResultScreen` | Belum dipasang. Sesuai keputusan, dipindah ke **Tahap 10C** dan sudah ditandai di dokumen | Ditunda (disengaja) |
| Layar Tanya: TopAppBar, banner, 3 chip saat kosong, `LazyColumn(reverseLayout)`, indikator mengetik, input nonaktif saat offline/mengirim, dialog persetujuan | `AssistantScreen.kt` | Sesuai |
| `AssistantUiState(...)` | Ditambah `contextAssessment` untuk baris konteks Figma; sudah dicatat di dokumen | Sesuai (dokumen diperbarui) |
| Settings "Asisten AI" | `SettingsScreen` `AssistantSettingsCard` | Sesuai |

**Tambahan di kode yang tidak diatur dokumen (bukan konflik):**
- `navigateToTopLevel(ASSISTANT)` membuka rute konkret `assistant`, karena pola rutenya berisi placeholder `{prompt}`.
- Tombol "Tidak sekarang" di dialog persetujuan kembali ke Beranda.
- Bilah navigasi disembunyikan saat keyboard terbuka.

**Catatan CLAUDE.md:** tabel Navigasi di CLAUDE.md masih 9 baris. Rute Assistant hanya tercatat di bagian "Asisten AI", supaya CLAUDE.md tetap di bawah 150 baris (saat ini 149). Baris `TopLevelDestination` sudah memuat ASSISTANT "Tanya".

## Keputusan cakupan
- **Pintu masuk kontekstual dipindah ke Tahap 10C.** Yang dipindah: chip Beranda "✨ Tanya kenapa?", `AiExplanationCard` di Hasil Risiko, dan kartu aturan yang bisa dilipat. `Screen.Assistant.createRoute(prompt, assessmentId)` sudah dibuat dan diuji, jadi 10C tinggal memasang tombolnya.
- **Baris konteks Figma ditampilkan.** Field baru `AssistantUiState.contextAssessment` sudah dicatat di `docs/AI_ASSISTANT.md`.
- **Chip saran mengikuti dokumen.** Ada 3 chip, hanya muncul saat percakapan kosong, dan diletakkan di atas kolom input. Chip pertama memakai level penilaian terakhir, dengan default "menengah".

## Navigasi (implementasi)
- `createRoute` hanya menambahkan parameter yang tidak null. Prompt di-*percent-encode* UTF-8, dengan spasi ditulis `%20` (bukan `+`) supaya didekode utuh oleh Navigation.
- `UdarasaApp`: tab aktif dicocokkan lewat `hierarchy.any { it.route == screen.route }`; pola rute Assistant cocok dengan `destination.route`.
- Bilah navigasi disembunyikan selama keyboard terbuka (`WindowInsets.isImeVisible`), supaya kolom input menempel tepat di atas keyboard.

## ViewModel: `AssistantViewModel`
- **State:** `AssistantUiState(messages, input, isSending, isDemoMode, needsConsent, isOffline, errorMessage, contextAssessment)`, digabung dengan `combine(...).stateIn(WhileSubscribed)`.
- **Fungsi:** `onInputChange`, `send`, `onSuggestionClick`, `giveConsent`, `clearHistory`.
- **Prompt dari argumen rute dikirim sekali:**
  - ViewModel menunggu sampai persetujuan sudah diberikan dan perangkat online.
  - Prompt lalu **dihapus dari `SavedStateHandle` sebelum dikirim**.
  - Karena itu prompt tidak terkirim ulang saat rekomposisi (tidak ada `LaunchedEffect`), rotasi, atau pemulihan proses.
- **Status offline:** dari `AppContainer.isOnline`, yaitu `callbackFlow` di atas `ConnectivityManager.registerDefaultNetworkCallback`. Callback hanya terdaftar selama layar mengamati.
- **Mode demo:** `isDemoMode = !aiChatClient.isConfigured`, yaitu saat kunci API kosong sehingga `FakeAiChatClient` yang dipakai.

## UI
- **`ui/components/ChatBubble.kt`:**
  - `ChatBubble` punya tiga varian:
    - **pengguna:** di kanan, `primaryContainer`;
    - **asisten:** di kiri, `surface` dengan bayangan dan avatar ✨;
    - **peringatan keselamatan:** `zoneRedContainer` dengan avatar `WarningAmber`.
  - Lebar maksimum 80%.
  - Markdown ringan dari Gemini dirapikan.
  - Juga berisi `AssistantAvatar` dan `TypingIndicator` (3 titik berdenyut).
- **`ui/assistant/AssistantScreen.kt`:** `AssistantScreen` (stateful) dan `AssistantContent` (stateless). Isinya:
  - TopAppBar dengan avatar 40dp, "Tanya Udarasa" / "Asisten edukasi AI", dan tombol hapus;
  - banner disclaimer, banner mode demo, dan banner offline (memuat pengingat 119/IGD);
  - pill konteks;
  - `LazyColumn(reverseLayout)` dengan `key` dan `animateItem()`;
  - chip saran;
  - input berbentuk pill dengan tombol kirim bulat 48dp, nonaktif saat offline atau sedang mengirim;
  - dialog persetujuan data. Dialog tidak bisa ditutup dengan ketuk di luar; tombol "Tidak sekarang" kembali ke Beranda.
- **Preview:** kosong (terang/gelap), berisi termasuk indikator mengetik dan bubble darurat (terang/gelap), serta offline + mode demo.
- **Profil, bagian "Asisten AI":**
  - status persetujuan dengan tombol "Cabut";
  - "Hapus riwayat chat" dengan konfirmasi;
  - label mode demo.

  Fungsi baru: `SettingsViewModel.revokeAiConsent()` dan `clearChatHistory()`.
- Semua teks ada di `strings.xml`: `nav_assistant`, `assistant_*`, dan `settings_ai_*`.
- Semua warna diambil dari `MaterialTheme` atau `UdarasaTheme.colors`.

## Nama baru di luar tabel dokumen
- `AssistantUiState.contextAssessment` (dicatat di dokumen) dan `AssistantUiState.canSend`
- `Screen.Assistant.ARG_PROMPT/ARG_ASSESSMENT_ID/NO_ASSESSMENT_ID`
- `AssistantAvatar`, `TypingIndicator`
- `AppContainer.isOnline`
- `SettingsUiState.isAiDemoMode`, `SettingsViewModel.revokeAiConsent/clearChatHistory`
- parameter `onDeclineConsent`, `onRevokeAiConsent`, `onClearChatHistory`

## Test
**`ui/assistant/AssistantViewModelTest`** memakai `DefaultAssistantRepository` asli dengan DAO in-memory, `FakeAsthmaRepository`/`FakeAirQualityRepository`, dan `FakeAiChatClient` yang dibungkus penghitung panggilan.

| Test | Yang dibuktikan |
|---|---|
| `send_normalQuestion_savesUserAndAiReply` | Kirim normal: pesan USER lalu ASSISTANT; AI dipanggil 1× |
| `send_emergency_repliesSafetyNoticeWithoutCallingAi` | Jalur darurat menghasilkan `EMERGENCY_REPLY` (`isSafetyNotice`); **AI dipanggil 0×** |
| `demoMode_followsClientConfiguration` | Kunci kosong: `isDemoMode` true dan jawaban memuat "Mode demo"; klien terkonfigurasi: false |
| `initialPrompt_sentOnceAfterConsent_notResentOnRecreate` | Tanpa persetujuan, prompt belum terkirim. Setelah `giveConsent`, prompt terkirim tepat 1×; ViewModel baru dengan handle yang sama tidak mengirim ulang |
| `send_offlineOrWithoutConsent_doesNothing` | Saat offline atau tanpa persetujuan, tidak ada pesan tersimpan |
| `send_aiFailure_showsErrorAndFallbackReply` | AI gagal: balasan `FALLBACK_REPLY` dan `errorMessage`; error hilang saat input diubah |
| `clearHistory_removesAllMessages` | Riwayat terhapus |

**`ui/navigation/ScreenTest`** (5 test) memeriksa `createRoute`:
- tanpa argumen;
- prompt dan id;
- karakter khusus (bolak-balik encode/decode);
- hanya id;
- pola rute sesuai dokumen.

## Cek visual (AVD `Udarasa_Check`, emulator-5558; emulator lain tidak disentuh)
- Tab "Tanya" berada di tengah bilah navigasi. Saat dibuka pertama kali, dialog persetujuan muncul. "Tidak sekarang" kembali ke Beranda.
- Saat percakapan kosong: sambutan dan 3 chip saran di atas input. Chip pertama mengikuti level penilaian terakhir.
- Pill konteks muncul setelah ada penilaian ("Konteks: Risiko Menengah"; penilaian GINA tanpa PEF/PM2.5).
- "sesak berat, pelega tidak membantu" menghasilkan bubble merah "Peringatan keselamatan" tanpa memanggil AI.
- Dengan kunci Gemini nyata, dua pertanyaan dijawab lengkap dan tidak ada kasus `MAX_TOKENS` pada uji ini.
- Indikator mengetik tampil selama menunggu jawaban.
- Saat keyboard terbuka, bilah navigasi tersembunyi dan input menempel di atas keyboard.
- **Perbaikan dari cek ini:** daftar `reverseLayout` sebelumnya tidak menggulir ke pesan baru, sehingga balasan terpotong di bawah. Sekarang `LaunchedEffect(newestMessageId, isSending)` memanggil `animateScrollToItem(0)`.
- Di Profil, bagian "Asisten AI" tampil benar:
  - "Cabut" mengubah status menjadi "Belum diberikan", dan tab Tanya meminta persetujuan lagi;
  - "Hapus riwayat chat" dengan konfirmasi mengosongkan percakapan.

## Catatan untuk 10C
- Chip Beranda memanggil `navController.navigate(Screen.Assistant.createRoute("Kenapa risiko saya <level> hari ini?", id))`. Prompt otomatis terkirim sekali setelah persetujuan.
- Perlu dipertimbangkan apakah membuka Tanya dari Beranda lewat `navigateToTopLevel`-style (state tab) atau `navigate` biasa. Bila pola tab, prompt baru tidak boleh tertimpa `restoreState`.
- **Risiko 10A yang masih terbuka:** dengan kunci Gemini nyata, cek apakah `MAX_TOKENS` tanpa teks sering terjadi. Bila sering, tambahkan `thinkingConfig`.
