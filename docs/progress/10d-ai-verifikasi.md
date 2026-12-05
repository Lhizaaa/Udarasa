# Tahap 10D: Verifikasi Asisten AI

Tanggal: Minggu, 6 Desember 2026. Cakupan: hasil Tahap 10A–10C (data AI, layar Tanya, pintu masuk kontekstual).

## Cara pengujian
- **Perangkat:** AVD uji tersendiri `Udarasa_Check` (emulator-5558, 1080×2400, 360×800 dp, `-gpu host`). APK dipasang dengan `adb -s emulator-5558 install -r`. Emulator lain tidak disentuh.
- **Lokasi:** Yogyakarta lewat *test provider* `cmd location`, sehingga PM2.5 tersedia dan penilaian memakai **fuzzy**.
- **Data saat uji:**
  - PM2.5 71 µg/m³ (data CAMS nyata);
  - PEF 76%, kontrol GINA 1/4;
  - hasil SPK **75,6 · Risiko Tinggi · Zona Kuning**.
- **Menghitung panggilan AI:** dihitung dari baris log OkHttp `--> POST https://generativelanguage…` di logcat. Log ini level BASIC dan header kunci disensor, jadi yang dihitung hanya jumlah baris.
- **Kunci API:** tidak pernah ditampilkan atau disalin. Untuk mode demo, baris kunci di `local.properties` dikomentari sementara di tempat, lalu dikembalikan otomatis (`trap`) segera setelah build. Hasil cek: 1 baris kunci aktif, 0 penanda sementara tersisa.

## Hasil uji
| # | Skenario | Hasil | Bukti |
|---|---|---|---|
| a | **Tanpa internet** (mode pesawat) | Banner Tanya "Kamu sedang offline. Bila sesak berat, segera hubungi 119 atau ke IGD." dan tombol kirim nonaktif. Di Hasil Risiko, tombol "Jelaskan…" nonaktif + "Butuh internet". Penjelasan yang sudah tersimpan tetap tampil saat offline. | `docs/screens/11d-tanya-offline.png`, `05c-hasil-risiko-offline.png` |
| b | **Mode demo** (kunci dikosongkan sementara, build ulang) | `BuildConfig.GEMINI_API_KEY` kosong. Banner "Mode demo: jawaban contoh tanpa AI karena kunci API belum diatur." muncul, jawaban contoh diakhiri "(Mode demo · Ini bukan pengganti dokter.)". Panggilan Gemini: **0**. | `11c-tanya-demo.png` |
| c | **Dengan kunci:** "Kenapa risiko saya menengah hari ini?" | Dijawab Gemini (1 panggilan). AI **mengoreksi premis**: "risiko … berada di tingkat **tinggi** (skor 75,6/100), bukan menengah". Jadi AI mengikuti skor SPK. | `11-tanya-udarasa.png` |
| c | **Dengan kunci:** "Apa arti zona kuning?" | Dijawab Gemini (1 panggilan): PEF 76% dari terbaik, saluran napas mulai menyempit, ikuti rencana aksi, tanda bahaya → IGD/119, bukan pengganti dokter. | `11-tanya-udarasa.png` |
| d | "sesak berat dan bibir kebiruan" | Kartu merah "Peringatan keselamatan" berisi `EMERGENCY_REPLY`. Jumlah panggilan Gemini **tidak bertambah** (tetap 3 sebelum dan sesudah). | `11b-tanya-darurat.png` |
| e | Hasil Risiko → "Jelaskan dengan bahasa sederhana" → buka ulang | Shimmer 3 baris, lalu teks Gemini (1 panggilan). Dibuka ulang lewat Riwayat: teks langsung tampil dan panggilan **tetap 1**, karena diambil dari cache `aiExplanation`. | `05-hasil-risiko.png`, `05b-hasil-risiko-gulir.png` |

Tambahan: keadaan kosong Tanya (sapaan + 3 chip saran, chip pertama memakai level penilaian) di `11a-tanya-kosong.png`.

## Screenshot dan perbandingan dengan Figma
Frame Figma "Udarasa — UI Mockup" diekspor ulang (hanya baca, `get_screenshot` skala 1×) ke `docs/screens/figma/`:

| Layar | Aplikasi | Figma |
|---|---|---|
| 11 Tanya Udarasa | `11-tanya-udarasa.png` (+ `11a`–`11d`) | `figma/11-tanya-udarasa.png` (frame `47:593`, 360×800) |
| 05 Hasil Risiko | `05-hasil-risiko.png`, `05b-hasil-risiko-gulir.png`, `05c-hasil-risiko-offline.png` | `figma/05-hasil-risiko.png` (frame `6:186`, 360×1188; menggantikan ekspor lama 360×932) |
| 03 Beranda | `03-beranda.png` | `figma/03-beranda.png` (frame `5:122`, 360×850; menggantikan ekspor lama) |

### 11 Tanya Udarasa
**Sama:**
- Top bar: avatar ✨, "Tanya Udarasa / Asisten edukasi AI", tombol hapus.
- Banner disclaimer dan pill konteks.
- Gelembung pengguna kanan (`primaryContainer`, sudut kanan-bawah lancip) dan asisten kiri (`surface` + avatar).
- Kolom input "Tulis pertanyaanmu…" dengan tombol kirim bulat.
- Tab "Tanya" aktif di navigasi.

**Beda:**

| Elemen | Aplikasi | Figma | Penilaian |
|---|---|---|---|
| Warna pill konteks | Merah | Kuning | Data, bukan desain: warna mengikuti level penilaian (aplikasi Tinggi, mockup Menengah). |
| Chip saran saat percakapan berjalan | Tidak tampil | Tampil | Disengaja: keputusan 10B, chip hanya saat percakapan kosong (`docs/AI_ASSISTANT.md`). |
| Tombol kirim | Abu-abu | Teal | Hanya keadaan: tombol nonaktif karena kolom input kosong. |
| Panjang jawaban AI | ±6–8 kalimat | ±4 kalimat | Instruksi sistem meminta ≤5 kalimat; model kadang melebihi. Lihat Catatan. |

### 05 Hasil Risiko
**Sama:** urutan Gauge (badge zona + chip metode) → 3 statistik → kartu "Penjelasan sederhana" (avatar, badge "AI", label "Dibuat AI · bisa keliru", "Tanya lebih lanjut ›") → "Detail teknis (aturan fuzzy)" dengan bar α → Rekomendasi → disclaimer.

**Beda:**
- **Angka dan urutan aturan:** berbeda karena data (75,6 vs 58,7). Aturan diurutkan menurut α terbesar.
- **Panjang penjelasan AI:** Figma ±3 kalimat. Gemini menulis ±6 kalimat, termasuk pengingat tanda bahaya, sehingga kartu lebih tinggi. `explainPrompt` meminta 2–3 kalimat.

### 03 Beranda
**Sama:**
- Langit sesuai kategori AQI, sapaan, dan lonceng.
- Kartu risiko dengan gauge, badge zona, chip **"✨ Tanya kenapa?"** (pil `primaryContainer`, ikon AutoAwesome), dan tautan "Lihat alasan & rekomendasi ›".
- `AirQualityCard` dan 3 aksi cepat.

**Beda:**

| Elemen | Aplikasi | Figma | Penilaian |
|---|---|---|---|
| Baris "Aktivitas luar terbaik 13.00–15.00" | Belum ada | Ada | Fitur **Tahap 11** (`docs/ACTIVITY_WINDOW.md`), belum dikerjakan. |
| Peringatan "Obat pelega dipakai 3× minggu ini" | Tidak tampil | Tampil | Data: pelega pada data uji ≤ 2×/minggu, jadi peringatan memang tidak muncul. |
| `AirQualityCard` | Teks "saat ini" dan baris "AQI PM2.5 (rata-rata 24 jam)" | Tidak ada | Tambahan dari Tahap 8/9 (`docs/progress/08-visual-check.md`, `09-beranda-figma.md`), tidak diubah di Tahap 10. |

## Perbaikan selama verifikasi
- **Teks miring dari Gemini:** jawaban Gemini memakai teks miring `*Ingat, … bukan pengganti nasihat dokter.*`, dan tanda bintangnya ikut tampil. `formatChatText` (`ui/components/ChatBubble.kt`) kini merender `*miring*`. Bintang tunggal (mis. "2 * 3") tidak diubah. Test baru: `ui/components/ChatTextFormatTest` (2 test).
- **Teks demo:** `FakeAiChatClient` masih merujuk kartu lama "Mengapa hasil ini?". Kini merujuk kartu "Detail teknis" di Hasil Risiko.

## Dokumen yang diperbarui
- **`docs/QNA.md`:** 27 → **32 pertanyaan**. Bagian E sekarang:

  | No. | Pertanyaan |
  |---|---|
  | 26 | Migrasi (tetap) |
  | 27 | Kenapa AI bukan model keputusan |
  | 28 | Keamanan kunci API |
  | 29 | Privasi data ke AI |
  | 30 | Penanganan gejala darurat |
  | 31 | Bila AI salah, gagal, atau offline |
  | 32 | Menguji AI tanpa Gemini |

  No. 27 lama (gabungan kunci + data) dipecah ke no. 28 dan 29 supaya tidak berulang. `docs/DEMO_SCRIPT.md` ikut menyebut 32.
- **`docs/AUDIT.md`:**
  - baris yang berubah diperbarui: DB v3, 5 tab, rute Assistant, 10 Screen, izin;
  - bagian baru §9 berisi kelas & rute Tahap 10 dengan lokasi baris, aturan mutlak setelah Tahap 10, dan temuan verifikasi.

## Hasil build & test
`./gradlew clean assembleDebug testDebugUnitTest`, 6 Desember 2026 pukul 05.59:

| Ukuran | Hasil |
|---|---|
| Status | **BUILD SUCCESSFUL** (exit 0), 46 dari 47 task dijalankan (build bersih) |
| Kelas test | 24 |
| Test | **153** lulus, 0 gagal, 0 error, 0 dilewati (sebelumnya 151; +2 `ChatTextFormatTest`) |
| Peringatan kompilator | 1, sudah ada sebelumnya (bukan dari Tahap 10): `LocationTrackerTest.kt:51` butuh `@OptIn(ExperimentalCoroutinesApi::class)` |
| `!!`, `Text("…")` literal, `import android` di domain | 0 |
| Kunci Gemini di repo (termasuk file belum di-*track*) dan log | 0 (hanya dihitung) |

## Catatan
- **Panjang jawaban Gemini** konsisten melebihi target (Tanya ≤5 kalimat, penjelasan 2–3 kalimat). Pilihan perbaikan, belum dikerjakan:
  - mempertegas `AssistantPrompts.explainPrompt`;
  - menurunkan `maxOutputTokens` khusus penjelasan.
- Belum ada commit.
