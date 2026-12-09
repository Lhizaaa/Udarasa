# Tahap 13B: Hasil Cek dan Beranda (bahasa sederhana)

Tanggal: Rabu, 9 Desember 2026.

Acuan:
- `docs/SIMPLE_UX.md` §Layar;
- Figma S03 Beranda, S04 Cek Gejala, S05 Hasil Cek, S05a (Kenapa terbuka), dan S05b (Detail perhitungan).

Rincian teknis per file ada di `13b-layar-utama.md`.

## Build dan test
- `gradlew.bat assembleDebug testDebugUnitTest --rerun`: **BUILD SUCCESSFUL**.
  - 33 kelas test, **212 test, 0 gagal, 0 error**. Hasil test ditulis ulang pada run ini (16.36).
  - APK: `app/build/outputs/apk/debug/app-debug.apk`.
- `git diff` pada `domain/` dan `test/.../domain/` **kosong**. Fuzzy, evaluator, use case, dan test vektor tidak berubah.
- Tidak ada peringatan Kotlin di file yang diubah.

## Susunan layar baru
**Hasil Cek** (dari atas):
1. Kartu status `SimpleStatusCard`: ikon, "Hasil cek hari ini", Aman/Hati-hati/Waspada, satu kalimat.
2. Banner darurat (hanya zona MERAH): "Sesak berat? Pakai obat darurat dan segera ke IGD atau hubungi 119."
3. "Yang perlu Anda lakukan": maksimal 3 langkah dari `simpleSteps`, ikon bohlam.
4. "Kenapa hasilnya begini?" (default **tertutup**): 3 baris bertitik warna, yaitu Gejala, Tiupan napas, Polusi saat dicek.
5. Tombol garis "Tanya Asisten" → tab Asisten dengan prompt "Jelaskan hasil cek saya dengan bahasa sederhana".
6. "Edukasi, bukan pengganti dokter."

**Beranda** (dari atas):
1. Sapaan "Halo, {nama}".
2. "Bagaimana napas Anda hari ini?" + tombol **Cek kondisi saya**. Tampil bila belum ada cek atau cek lebih dari 24 jam.
3. Kartu status "Kondisi hari ini" (cek lama: "Hasil cek terakhir · {tanggal}") + "Lihat yang perlu dilakukan ›". Ketuk → Hasil Cek.
4. "Polusi hari ini": kategori kata + satu kalimat saran + "Perkiraan · Open-Meteo · diperbarui".
5. "Waktu aman keluar 15.00–17.00 ›" (atau "Tunda olahraga hari ini").
6. Aksi cepat: Cek Gejala · Ukur Napas · Catat Obat.
7. Peringatan obat darurat (> 2× seminggu).

## Elemen yang dihapus
| Layar | Elemen | Keterangan |
|---|---|---|
| Hasil Cek | `AiExplanationCard` (kartu "Penjelasan sederhana" + badge AI, tombol "Jelaskan", status memuat/gagal/butuh internet, "Tanya lebih lanjut") | File `ui/components/AiExplanationCard.kt` dihapus beserta `AiExplanationState`. Diganti tombol "Tanya Asisten". |
| Hasil Cek | Dialog persetujuan AI | Hanya dari layar ini. `AiConsentDialog` tetap ada di Asisten. |
| Hasil Cek | Pemanggilan `explainAssessment` / `getCachedExplanation` di `RiskResultViewModel` (`explain()`, `giveAiConsentAndExplain()`, cache saat dibuka, `isOnline`, `needsAiConsent`) | Konstruktor VM kini hanya `savedStateHandle` + `asthmaRepository`. Fungsi repository tetap ada (lihat di bawah). |
| Hasil Cek | Pill zona PEF (`ActionZoneBadge`) | Digantikan baris "Tiupan napas: …" di "Kenapa". |
| Hasil Cek | Kartu "Detail teknis" yang default **terbuka** | Diganti "Kenapa hasilnya begini?" yang default **tertutup**. |
| Beranda | Chip "✨ Tanya kenapa?" | Beserta parameter `onAskWhyClick`/`onNavigateToAssistant`. |
| Beranda | `RiskSummaryCard` (gauge besar + pill zona + "Lihat hasil cek") | Diganti `SimpleStatusCard` tanpa gauge (Figma S03). |
| Beranda | Tombol "Cek Gejala" di kartu kosong | Diganti tombol utama "Cek kondisi saya". |
| Cek Gejala | Pratinjau "Skor sementara x dari 4 · …" | Dihapus seluruhnya, tidak dipindah. |
| `strings.xml` | `result_ai_*` (8), `dashboard_ask_why`, `dashboard_ask_why_prompt`, `dashboard_see_reason`, `symptom_score_preview`, `result_rules_title_fuzzy/_gina` | Diganti key baru, mis. `result_why_title` dan `dashboard_check_now`. |

Yang **tidak** dihapus (sengaja):
- Kolom Room `aiExplanation` dan DAO `getAiExplanation`/`updateAiExplanation` (tanpa migrasi DB).
- `AssistantRepository.explainAssessment` dan `getCachedExplanation`. Keduanya:
  - tercantum di `docs/AI_ASSISTANT.md` (nama wajib untuk diagram);
  - satu-satunya pemakai `explainPrompt`, yang masih dijadwalkan di SIMPLE_UX §Asisten.
  - Test-nya dipindah ke `DefaultAssistantRepositoryTest`.

## Elemen yang dipindah ke Detail perhitungan
Tampil hanya bila sakelar **Detail perhitungan** di Profil menyala (`LocalShowCalculationDetails`). Di Hasil Cek, semuanya ada di dalam "Kenapa hasilnya begini?" yang terbuka, di bawah pill "DETAIL PERHITUNGAN".

| Layar | Elemen | Sebelumnya | Sekarang (detail menyala) |
|---|---|---|---|
| Hasil Cek | `RiskGauge` dengan skor 0–100 (mis. 58,7) | Kartu paling atas | Di dalam "Kenapa", setelah 3 baris alasan |
| Hasil Cek | 3 statistik angka: skor gejala x/4, % dari tiupan terbaik, PM2.5 µg/m³ | Baris kartu di bawah gauge | Di bawah gauge |
| Hasil Cek | Metode ("Fuzzy Mamdani" / "GINA (crisp)") | Pill `MethodChip` di samping zona | Baris "Metode: …" |
| Hasil Cek | Aturan fuzzy aktif beserta bar α (mis. "R5 Kontrol SEBAGIAN & PM2.5 SEDANG → MENENGAH α 0,80"), atau alasan GINA | Kartu "Kenapa" (terbuka) | Di bawah metode |
| Hasil Cek | Rekomendasi asli domain (`RiskAssessment.recommendations`, tanpa disclaimer) | Kartu "Yang perlu Anda lakukan" | Bagian "Rekomendasi lengkap", paling bawah. Kartu utama memakai `simpleSteps`. |
| Beranda | `RiskGauge` dengan skor (bernapas) | Kartu risiko utama | Di dalam kartu status, di bawah kalimat status |
| Beranda & Polusi | PM2.5 µg/m³ saat ini dan pill "AQI PM2.5 (rata-rata 24 jam) · nilai · kategori" | Isi utama `AirQualityCard` | Di bawah kategori kata dan saran |

Saat detail mati, layar utama tidak menampilkan skor, µg/m³, AQI, α, "x/4", maupun nama metode.

## Test yang diperbarui
| Kelas | Test | Isi |
|---|---|---|
| `ui/result/RiskResultViewModelTest` | 10 | Tanpa AI. Status, langkah, banner, dan 3 alasan untuk Hati-hati (1, 75, 45), Waspada + MERAH (4, 40, 100), Aman (0, 95, 10), dan GINA tanpa data. Juga id tidak ditemukan dan pengurai aturan α. |
| `ui/dashboard/DashboardViewModelTest` | 5 (baru) | Batas 24 jam `needsCheckIn`/`isAssessmentStale`, status dan kalimat per level, hitung obat darurat 7 hari, kategori polusi dan saran. |
| `data/repository/DefaultAssistantRepositoryTest` | 3 (pindahan) | Cache AI 1×, tanpa persetujuan tidak ada panggilan, kegagalan tidak di-cache. |
| `ui/simple/SimpleAdviceMapperTest` | +4 | `simpleReasons`: urutan, warna titik, pita polusi 15/37,5/75/80, data kosong → netral. |
| `ui/simple/SimpleLabelsTest` | +1 | `simpleAdviceRes` untuk 6 kategori polusi. |

## Catatan
- **Belum diverifikasi visual:** Preview (Hasil Cek 5 sampel × detail mati/nyala × terang/gelap; Beranda sederhana/detail/basi/kosong) belum dirender, dan aplikasi belum dijalankan di emulator.
- **Layar Polusi:** `AirQualityCard` ikut menjadi sederhana. Bagian lain layar Polusi menunggu 13C.
- **Batas PM2.5 37,5 µg/m³:** nilai tepat 37,5 tertulis "sedang" (`Pm25Band`), tetapi langkahnya sudah menyarankan masker (`simpleSteps`). Ini batas domain/13A; tidak diubah.
