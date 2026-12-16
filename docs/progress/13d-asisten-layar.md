# Tahap 13D: Asisten AI, Riwayat, Profil, Onboarding, Tiupan Napas, Obat (bahasa sederhana)

Tanggal: Minggu, 13 Desember 2026.

Acuan:
- `docs/SIMPLE_UX.md` §Asisten AI dan §Layar (Riwayat, Profil, Onboarding, Ukur Tiupan Napas, Catat Obat);
- Figma S02 (75:745), S06 (75:1073), S08 (75:1310), S09 (75:1403), S10 (75:1458), S11 (75:1552).

Fitur 13E **tidak** dikerjakan: centang "Belum tahu", pencarian angka terbaik 14 hari, sheet "Apa itu tiupan napas?", dan "cek ulang" angka terbaik.

## Build dan test
- `gradlew assembleDebug testDebugUnitTest --rerun`: **BUILD SUCCESSFUL**.
  - 36 kelas test, **248 test, 0 gagal, 0 error** (13C: 225).
- `git diff` pada `domain/fuzzy`, `domain/evaluator`, `domain/usecase` beserta test-nya **kosong**.
- Tidak ada peringatan Kotlin baru. Satu-satunya peringatan ada di `LocationTrackerTest`: lama, tidak disentuh.

## Keputusan
| Hal | Dipilih | Alasan |
|---|---|---|
| Sumber baris "Label untuk pengguna" | Teks ditulis di `AssistantContextBuilder` (fungsi `simpleStatus/simpleControl/simpleZone/simplePm25/simpleAqi`) | Domain tetap bebas Android. Test `simpleLabels_matchStringsXml` memastikan teksnya sama dengan `ui/simple/SimpleLabels` di strings.xml. |
| "Pengguna sejak {bulan tahun}" | `PackageInfo.firstInstallTime` | Tanpa field DataStore baru. Data tidak ikut cadangan cloud, jadi pasang ulang = mulai dari awal dan tanggalnya tetap cocok. |
| Sakelar notifikasi Profil | Satu sakelar, teks jujur: "Peringatan & pengingat · Kabari saya bila polusi tinggi dan saat waktunya obat" | `notificationsEnabled` mematikan kedua worker. Label Figma S10 "Peringatan polusi" akan menyembunyikan bahwa pengingat obat ikut mati. |
| Prompt "Tanya Asisten" dari Hasil Cek | Perilaku lama dipertahankan: langsung terkirim tepat sekali bila izin AI ada dan online; bila belum ada izin, `AiConsentDialog` dulu, lalu terkirim setelah "Setuju" | Sudah sesuai usulan. Kini dikunci dengan 2 test. |
| Chip saran Asisten | Tetap tampil setelah percakapan dimulai (S11); chip yang sudah ditanyakan disembunyikan; chip "Kenapa hasil saya …?" hanya bila ada hasil cek | Isi chip mengikuti SIMPLE_UX (Figma S11 punya "Tips saat polusi tinggi"; SIMPLE_UX menang). |

## Yang diubah
### AI
- **`AssistantPrompts`**: `SYSTEM_INSTRUCTION` dan `explainPrompt` persis SIMPLE_UX. `EMERGENCY_REPLY` memakai "obat darurat" (2 kalimat).
- **`GenerationConfigDto.maxOutputTokens`**: 512 → 256.
- **`AssistantContextBuilder`**: baris kedua konteks, contohnya `- Label untuk pengguna: status Hati-hati; gejala belum sepenuhnya terkendali; tiupan napas menurun; polusi kurang sehat; waktu paling aman 07.00–09.00.`
  - Polusi dari `Pm25Band` PM2.5 saat cek. Cadangannya kategori AQI udara terkini, lalu "belum ada data".
  - POSTPONE_HEALTH → "tunda olahraga hari ini". NO_DATA → bagian waktu tidak ditulis.
  - Baris angka lama tetap ada. Tetap tanpa nama/koordinat.
- **`RedFlagDetector`**: pola "… tidak membantu/mempan" kini mengenali "obat darurat" (istilah UI baru) dan mengizinkan hingga 2 kata di antaranya ("obat darurat saya sudah tidak membantu").
- **`FakeAiChatClient`**: jawaban demo 2–3 kalimat tanpa angka atau istilah teknis, diakhiri "(Mode demo)".
  - "Jelaskan/kenapa/hasil" disusun dari baris label konteks, misalnya "Kondisi Anda hari ini perlu hati-hati. Gejala … dan polusi …. Pakai …".
  - Urutan kata kunci menjaga agar "obat darurat" tidak dijawab sebagai IGD.

### Layar
- **Asisten**:
  - ikon header `ChatBubbleOutline` (parameter baru `icon` di `AssistantAvatar`);
  - pill konteks hanya "Hasil cek terakhir: {status}", sedangkan tiupan napas dan PM2.5 hanya muncul saat Detail perhitungan;
  - chip dalam satu baris gulir (`remainingSuggestions`).
- **Riwayat (`HistoryItemCard`)**:
  - kotak warna tanpa angka, kata status, dan "Sab, 5 Des · 07.12";
  - skor dan metode hanya muncul saat Detail perhitungan (`historyItemDetail`);
  - deskripsi TalkBack "{status}, {tanggal}".
- **Profil**:
  - kartu profil "Pengguna sejak Des 2026";
  - kartu pengaturan: pengingat, baris "Angka tiupan terbaik" (ketuk → dialog Ubah profil), sakelar notifikasi, tema, dan Tentang;
  - kartu bawah: sakelar Izin Asisten AI (mati = cabut; nonaktif bila belum diberikan), sakelar **Detail perhitungan**, label mode demo, dan "Udarasa v1.0 · Kelompok Javagers";
  - dialog "Tentang Udarasa": 3 kalimat, versi, dan "Sumber data" (`DataSourceText`, dipakai bersama dialog Polusi; `air_quality_attribution` tidak diubah, tautan Open-Meteo.com & CC BY 4.0 tetap).
- **Ukur Tiupan Napas**:
  - "Hasil tiupan napas";
  - "Tiupan napas Anda: menurun (75% dari terbaik)" + badge zona kecil;
  - baris "? Apa itu tiupan napas?" yang membuka kalimat "Tiup sekuat-kuatnya ke alat peak flow, lalu masukkan angkanya.";
  - skala "Posisi Anda" berlabel kata (persen hanya saat Detail perhitungan).
- **Onboarding**: teks S02 ("Dipakai untuk menilai…", "Untuk melihat polusi…", "Pengingat obat dan peringatan polusi.").
- **Catat Obat**: sudah sesuai S09 sejak 13A, tanpa perubahan.

## Elemen yang dihapus
| Layar | Elemen |
|---|---|
| Profil | Kartu "Sumber data" panjang (`DataSourceCard`, `settings_data_source_*`) |
| Profil | Baris "Hapus riwayat chat" + dialognya, `SettingsViewModel.clearChatHistory`, parameter `assistantRepository` VM. Hapus riwayat tetap lewat ikon tong sampah di Asisten. |
| Profil | Judul seksi "Asisten AI", tombol "Cabut" (diganti sakelar), angka tiupan terbaik di kartu profil (pindah ke baris sendiri) |
| `strings.xml` | `history_item_detail`, `settings_pef_best`, `settings_ai_title`, `settings_ai_revoke`, `settings_ai_clear_history_body`, `settings_ai_history_cleared` |

## Test
| Kelas | Test | Isi |
|---|---|---|
| `domain/assistant/AssistantPromptsTest` | 6 (baru) | Batas 3 kalimat/15 kata, "Anda", larangan angka/istilah, kosakata sederhana, pola jawaban, aturan keselamatan, tanpa teks lama; `explainPrompt`; `EMERGENCY_REPLY` tanpa "pelega". |
| `domain/assistant/AssistantContextBuilderTest` | +4 | Baris label tepat setelah judul (fuzzy + jendela V1), GINA tanpa PEF, tanpa hasil cek, POSTPONE; kesamaan label dengan strings.xml. |
| `data/ai/FakeAiChatClientTest` | 4 (baru) | Tanpa µg/%/skor/PM2.5/PEF/AQI/GINA/pelega/angka (kecuali 119), maks 3 kalimat, beda obat ≠ IGD, penjelasan dari label konteks. |
| `ui/assistant/AssistantViewModelTest` | +3 | Prompt Hasil Cek: dengan izin langsung terkirim (`assessmentId`, instruksi baru + label); tanpa izin menunggu dialog; `remainingSuggestions`. |
| `ui/history/HistoryViewModelTest` | +3 | Filter Aman/Hati-hati/Waspada, filter tanpa hasil, `historyItemDetail`. |
| `ui/settings/SettingsViewModelTest` | +2 | `showCalculationDetails` bertahan saat VM dibuat ulang; cabut izin AI. |
| `domain/assistant/RedFlagDetectorTest`, `data/ai/GeminiDtosTest`, `util/DateTimeExtTest` | ubah/+1 | "obat darurat tidak mempan"; 256 token; "Des 2026". |
| `testutil/StringsXml` | util baru | Pembaca strings.xml (dari `NotificationHelperTest`) + id `R.string` → teks. |

## Catatan dan risiko
- **`maxOutputTokens` 256 belum dicoba dengan kunci Gemini asli.**
  - Pada model dengan *thinking*, token berpikir bisa ikut terhitung sehingga jawaban terpotong atau kosong.
  - Jawaban kosong ditangani `FALLBACK_REPLY`, tetapi perlu diuji di perangkat.
- **Belum diverifikasi visual:**
  - Preview baru (Asisten detail, Riwayat detail, Profil, Tiupan Napas) belum dirender.
  - Aplikasi belum dijalankan di emulator.
- **Konflik dokumen (dilaporkan, CLAUDE.md tidak diubah):**
  1. Chip S11 berbeda dengan SIMPLE_UX. Yang dipakai SIMPLE_UX.
  2. Label notifikasi S10 diganti teks jujur.
  3. Baris "Angka tiupan terbaik" belum memuat "cek ulang {bulan tahun}" (13E).
