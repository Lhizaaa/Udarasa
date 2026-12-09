# SIMPLE_UX.md — Tampilan & bahasa sederhana (Tahap 13)

Taruh di `docs/SIMPLE_UX.md`. Dokumen ini **mengalahkan** teks/label di `DESIGN.md`, `AI_ASSISTANT.md`, dan `ACTIVITY_WINDOW.md` bila berbeda.
Tujuan: aplikasi mudah dipahami pengguna yang baru terdiagnosis asma (tanpa istilah teknis, teks pendek).
Acuan visual: Figma "Udarasa — UI Mockup", halaman `Layar`, baris "Tahap 13": frame `S02`–`S11` (sederhana) dan `S05b Hasil Cek – Detail perhitungan`. Baris atas (frame lama) disimpan sebagai pembanding "sebelum".

## Prinsip
1. **Perhitungan tidak berubah.** Mesin fuzzy, GINA, zona PEF, jendela aktivitas, Room, dan semua test domain tetap sama.
   Yang berubah hanya lapisan tampilan (UI, `strings.xml`) dan cara AI menulis.
2. **Satu layar, satu pesan utama.** Status berwarna + satu kalimat + paling banyak 3 langkah.
3. **Kata, bukan angka.** Pengguna awam tidak melihat skor, µg/m³, AQI, α, "2/4", atau nama metode. Angka hanya muncul di **Detail perhitungan**.
4. **Teks pendek.** Isi kartu ≤ 2 kalimat, tiap kalimat ≤ 15 kata. Tidak ada paragraf di layar utama.
5. **Sapaan "Anda"** di seluruh aplikasi (bukan campuran "kamu/Anda").
6. Warna selalu disertai kata (aksesibilitas tetap).

## Kamus istilah (WAJIB dipakai di UI, notifikasi, dan jawaban AI)
| Istilah lama | Istilah baru |
|---|---|
| Tab "Udara" | **Polusi** |
| Tab "Tanya", "Tanya Udarasa" | **Asisten**, "Asisten Udarasa" |
| Risiko RENDAH / MENENGAH / TINGGI | **Aman / Hati-hati / Waspada** (warna zona hijau / kuning / merah) |
| Risiko eksaserbasi, kambuh berat | **risiko kambuh** |
| Skor 50,0/100 | disembunyikan (Detail perhitungan saja) |
| Kontrol GINA 2/4; Terkontrol / Terkontrol sebagian / Tidak terkontrol | Gejala: **terkendali / belum sepenuhnya terkendali / belum terkendali** |
| Cek Kontrol Asma | **Cek Gejala** |
| PEF, arus puncak ekspirasi, Catat Arus Puncak | **Tiupan napas** (alat *peak flow*), "Ukur Tiupan Napas" |
| PEF terbaik | **Tiupan napas terbaik** (angka tertinggi saat Anda sehat) |
| Zona Hijau / Kuning / Merah (PEF) | Tiupan napas **baik / menurun / sangat menurun** (zona warna tetap boleh disebut kecil) |
| PM2.5, µg/m³, AQI, kategori AQI | **Polusi**: Baik / Sedang / Kurang sehat / Tidak sehat / Sangat tidak sehat / Berbahaya |
| `Pm25Band` GOOD / MODERATE / UNHEALTHY_SENSITIVE / UNHEALTHY | Baik / Sedang / Kurang sehat / Tidak sehat |
| Obat pengontrol | **Obat pencegah** (dipakai rutin setiap hari) |
| Obat pelega | **Obat darurat** (dipakai saat sesak) |
| Hasil Penilaian | **Hasil Cek** |
| Detail teknis (aturan fuzzy/GINA) | **Kenapa hasilnya begini?** |
| Penjelasan sederhana + badge AI | dihapus dari Hasil Cek; diganti tombol **Tanya Asisten** |
| Waktu terbaik aktivitas luar; jendela 2 jam | **Waktu aman keluar rumah** (Beranda: "Waktu aman keluar"); chip 1 jam · 2 jam · 3 jam |
| DISARANKAN / HATI-HATI / DI DALAM RUANGAN / TUNDA OLAHRAGA | **Aman / Hati-hati / Di dalam saja / Tunda olahraga** |
| Prakiraan, model CAMS | **Perkiraan** (detail sumber di Profil › Tentang › Sumber data) |
| Persetujuan data (AI) | **Izin Asisten AI** |

## Pemetaan kode (lapisan UI, fungsi murni + test)
File baru `ui/simple/SimpleLabels.kt`:
- `@StringRes fun RiskLevel.statusLabelRes()` → Aman/Hati-hati/Waspada; `statusSentenceRes()` → satu kalimat:
  RENDAH "Asma Anda terkendali hari ini." · MENENGAH "Asma Anda perlu diperhatikan hari ini." · TINGGI "Asma Anda butuh perhatian lebih hari ini."
- `AsthmaControlLevel.simpleLabelRes()`, `ActionZone?.simpleLabelRes()` (null → "belum diukur"), `Pm25Band.simpleLabelRes()`, `AqiCategory.simpleLabelRes()`.
File baru `ui/simple/SimpleAdviceMapper.kt`:
- `fun simpleSteps(riskLevel: RiskLevel, actionZone: ActionZone?, pm25: Double?): List<Int>` (resource id, maks 3):
  - RENDAH: "Tetap pakai obat pencegah sesuai anjuran dokter." · "Bawa obat darurat saat bepergian."
  - MENENGAH: "Pakai obat pencegah setiap hari." · "Selalu bawa obat darurat." · "Ukur tiupan napas lebih sering."
  - TINGGI: "Ikuti rencana aksi dari dokter Anda." · "Siapkan obat darurat." · "Hubungi dokter bila tidak membaik."
  - Bila `pm25 >= 37.5`: langkah terakhir diganti "Kurangi kegiatan di luar dan pakai masker."
- `fun showEmergencyBanner(actionZone: ActionZone?, riskLevel: RiskLevel): Boolean` → true bila zona MERAH.
  Banner merah: "Sesak berat? Pakai obat darurat dan segera ke IGD atau hubungi 119."
- `RiskAssessment.recommendations` di domain **tidak diubah** (tetap tersimpan, ditampilkan hanya di Detail perhitungan).
Test: `ui/simple/SimpleAdviceMapperTest` (3 level × PM2.5 tinggi/rendah × zona merah, maks 3 langkah), `ui/simple/SimpleLabelsTest`.

## Detail perhitungan (sakelar di Profil)
- `UserPreferences.showCalculationDetails: Boolean = false` (DataStore), sakelar di Profil (kartu bawah, di bawah "Izin Asisten AI"): "Detail perhitungan — Skor dan aturan penilaian".
- Mati (bawaan): tampilan sederhana di bawah ini. Nyala: Hasil Cek menampilkan `RiskGauge` dengan skor, 3 statistik angka (kontrol x/4, %PEF, PM2.5),
  metode, kartu aturan fuzzy (α) dan rekomendasi asli domain di dalam "Kenapa hasilnya begini?" (terbuka); Polusi menampilkan µg/m³, AQI, legenda angka,
  dan baris "Hindari … · maks n µg/m³"; Riwayat menampilkan skor & metode. Satu sumber: `CompositionLocal` `LocalShowCalculationDetails`.

## Layar
**Navigasi (5 tab):** Beranda · **Polusi** (ikon `Air`) · **Asisten** (ikon `ChatBubbleOutline`, tidak lagi `AutoAwesome`) · Riwayat · Profil.

**Beranda**
- Sapaan "Halo, {nama}". Kartu status besar (warna level): kata status (headlineSmall) + kalimat status. Tanpa skor (gauge tanpa angka; Detail perhitungan: angka tampil).
- Bila belum ada cek atau cek > 24 jam: kartu "Bagaimana napas Anda hari ini?" + tombol utama **Cek kondisi saya**.
- Ketuk kartu → Hasil Cek. Chip "Tanya kenapa?" dihapus.
- Aksi cepat: **Cek Gejala · Ukur Napas · Catat Obat**.
- Kartu polusi ringkas: "Polusi hari ini: {kategori}" + satu kalimat saran (Baik "Aman untuk kegiatan di luar." · Sedang "Bawa obat darurat bila keluar." ·
  Kurang sehat ke atas "Kurangi kegiatan di luar dan pakai masker."). Tanpa µg/m³/AQI.
- Baris aktivitas: "Waktu aman keluar  15.00–17.00 ›" (POSTPONE_HEALTH: "Tunda olahraga hari ini").
- Peringatan obat darurat: "Obat darurat dipakai {n}× minggu ini. Sebaiknya periksa ke dokter."

**Cek Gejala** — judul "Cek Gejala", pengantar "Ingat-ingat 4 minggu terakhir." Pertanyaan:
"Sesak, batuk, atau mengi di siang hari lebih dari 2× seminggu?" · "Pernah terbangun malam karena asma?" ·
"Perlu obat darurat lebih dari 2× seminggu?" · "Ada kegiatan yang terganggu karena asma?". Pratinjau skor "x dari 4" dihapus. Tombol "Lihat hasil".

**Hasil Cek** (urutan, dari atas):
1. Kartu status besar `ui/components/SimpleStatusCard.kt` (dipakai juga di Beranda; warna level, ikon, kata status, kalimat status).
2. Banner darurat bila `showEmergencyBanner`.
3. "Yang perlu Anda lakukan" — langkah bernomor dari `simpleSteps` (maks 3).
4. "Kenapa hasilnya begini?" — dilipat, default **tertutup**; isi 3 baris bertitik warna:
   "Gejala: belum sepenuhnya terkendali" · "Tiupan napas: baik" · "Polusi saat dicek: sedang". (Detail perhitungan: + gauge skor, statistik, metode, aturan α, rekomendasi domain.)
5. Tombol garis **Tanya Asisten** → `Screen.Assistant.createRoute(prompt = "Jelaskan hasil cek saya dengan bahasa sederhana", assessmentId = id)`.
6. Satu baris kecil: "Edukasi, bukan pengganti dokter."
`AiExplanationCard` **dihapus** dari layar ini (file dan pemanggilnya). Kolom Room `aiExplanation` dibiarkan (tanpa migrasi DB).

**Ukur Tiupan Napas** (PeakFlowScreen) — judul "Ukur Tiupan Napas"; satu baris "?" yang bisa diketuk: "Tiup sekuat-kuatnya ke alat peak flow, lalu masukkan angkanya.";
hasil "Tiupan napas Anda: baik (82% dari terbaik)" — persen boleh tampil di sini karena dipakai bersama dokter; skala zona tetap berlabel kata.

**Catat Obat** — pilihan "Obat pencegah" / "Obat darurat"; "Jumlah semprot"; peringatan "Obat darurat dipakai {n}× dalam 7 hari. Ini tanda asma belum terkendali."

**Polusi** (AirQualityScreen)
- Kartu utama: "Polusi hari ini" + kategori besar + satu kalimat saran (sama dengan Beranda) + lokasi kota + "diperbarui 07.00".
- Kartu pedoman WHO **dihapus**.
- `ActivityWindowCard`: judul "Waktu aman keluar rumah", rentang besar + pill status baru, satu kalimat:
  Aman "Udara paling bersih di jam ini. Tetap bawa obat darurat." · Hati-hati "Pilih kegiatan ringan dan bawa obat darurat." ·
  Di dalam saja "Udara kurang baik seharian. Bila harus keluar, pilih jam ini dan pakai masker." · Tunda "Kondisi asma Anda perlu perhatian. Tunda olahraga hari ini."
  Chip "1 jam · 2 jam · 3 jam". Strip batang tetap (tanpa angka sumbu kecuali jam); legenda "Baik · Sedang · Buruk".
  Baris hindari: "Hindari besok 06.00–08.00" (tanpa angka). Footer: "Perkiraan, bukan pengukuran langsung." Subjudul "Prakiraan hari ini · jendela 2 jam" dihapus.
- Perkiraan 5 hari: judul "Perkiraan 5 hari"; tiap chip: hari + titik warna + kata pendek dari `Pm25Band` maks harian (Baik / Sedang / Buruk; tanpa angka; Detail perhitungan: angka maks & rata²).
- Atribusi CAMS/Open-Meteo/CC BY 4.0 dan catatan model: dipindah ke satu tautan kecil "Sumber data" di bawah layar → dialog (lisensi tetap terpenuhi), juga di Profil › Tentang.

**Riwayat** — item: kata status berwarna + "Sen, 7 Des · 09.30" (tanpa "Fuzzy"/skor; Detail perhitungan: tampil). Filter: Semua · Aman · Hati-hati · Waspada.

**Profil** — subjudul "Pengguna sejak {bulan tahun}"; baris "Angka tiupan terbaik" (§Tiupan napas fleksibel); "Pengingat obat pencegah · Setiap hari · 07.00"; "Peringatan polusi — Kabari saya bila polusi tinggi" (sakelar);
"Tentang Udarasa — Versi dan sumber data" → dialog singkat 3 kalimat + atribusi sumber data. Kartu bawah: "Izin Asisten AI — Diberikan · tanpa nama" (sakelar = cabut)
+ sakelar **Detail perhitungan** + "Udarasa v1.0 · Kelompok Javagers". "Hapus riwayat chat" pindah ke ikon tong sampah di layar Asisten. Kartu "Sumber data" panjang dihapus.

**Onboarding** — (lihat juga §Tiupan napas fleksibel) intro 2: "Jawab 4 pertanyaan singkat dan ukur tiupan napas. Udarasa menggabungkannya dengan kondisi polusi untuk melihat risiko kambuh."
Form: "Tiupan napas terbaik (L/menit)", petunjuk "Angka tertinggi saat Anda sehat. Biasanya dari dokter."

**Notifikasi**
- Polusi tinggi: judul "Polusi diperkirakan tinggi"; isi "Kurangi kegiatan di luar, pakai masker, bawa obat darurat." + (bila ada) "Waktu paling aman: 15.00–17.00."
- Polusi aman: judul "Perkiraan polusi hari ini"; isi "Polusi masih aman. Tetap perhatikan gejala Anda."
- Obat: judul "Waktunya obat pencegah"; isi "Pakai obat pencegah sesuai anjuran dokter, lalu catat di Udarasa."

## Asisten AI — aturan menulis (berlaku untuk chat dan penjelasan hasil)
**SYSTEM_INSTRUCTION (baru):**
> Kamu "Asisten Udarasa", pendamping edukasi asma untuk orang awam yang baru terdiagnosis.
> Aturan menulis: jawab paling banyak 3 kalimat pendek (≤ 15 kata per kalimat), bahasa sehari-hari, sapa dengan "Anda", tanpa salam pembuka.
> Jangan menulis angka hasil ukur, satuan, persen, skor, atau istilah teknis (PM2.5, µg/m³, AQI, PEF, GINA, fuzzy, eksaserbasi). Jam seperti 15.00–17.00 boleh. Pakai kata: Aman/Hati-hati/Waspada,
> gejala terkendali/belum terkendali, tiupan napas baik/menurun, polusi baik/sedang/kurang sehat/tidak sehat, obat pencegah, obat darurat, kambuh.
> Pola jawaban hasil cek: (1) kondisi Anda, (2) alasannya, (3) yang perlu dilakukan.
> Gunakan hanya konteks yang diberikan, jangan mengarang. Jangan mendiagnosis, jangan menyarankan atau mengubah obat/dosis, jangan membantah hasil aplikasi.
> Untuk keputusan pengobatan arahkan ke dokter. Bila ada tanda bahaya (sesak berat, sulit bicara, bibir kebiruan, obat darurat tidak membantu) minta segera ke IGD atau 119.
> Tolak topik di luar asma dan polusi dengan sopan. Jangan menulis disclaimer; aplikasi sudah menampilkannya.

**`explainPrompt(context)` (baru):** "Jelaskan hasil cek asma berikut untuk orang awam dalam 3 kalimat dengan pola kondisi–alasan–tindakan.
Jangan menulis angka hasil ukur, skor, satuan, atau istilah teknis. Pakai label sederhana di konteks.\n\n" + context

**`AssistantContextBuilder`:** tambahkan di awal blok konteks satu baris label sederhana dari `SimpleLabels` (tanpa angka), mis.
"- Label untuk pengguna: status Hati-hati; gejala belum sepenuhnya terkendali; tiupan napas baik; polusi sedang; waktu paling aman 15.00–17.00."
Baris angka lama tetap ada (untuk ketepatan), tetapi instruksi melarang menuliskannya. Tetap tanpa nama/koordinat.

**Contoh jawaban yang benar:** "Kondisi Anda hari ini perlu hati-hati. Gejala belum sepenuhnya terkendali dan polusi sedang.
Pakai obat pencegah, bawa obat darurat, dan kurangi kegiatan di luar."

**UI Asisten:** judul "Asisten Udarasa"; subjudul "Dibantu AI · bisa keliru"; banner disclaimer satu baris "Bukan pengganti dokter. Darurat? Hubungi 119.";
pill konteks "Hasil cek terakhir: Hati-hati"; chip saran: "Kenapa hasil saya {status}?" · "Apa beda obat pencegah dan obat darurat?" · "Kapan harus ke IGD?".
`FakeAiChatClient` (mode demo) memakai gaya jawaban yang sama (3 kalimat, tanpa angka). `generationConfig.maxOutputTokens` 256.
Test: `AssistantPromptsTest` (instruksi memuat larangan angka/istilah & batas 3 kalimat), `AssistantContextBuilderTest` (baris label sederhana ada, tanpa nama/koordinat),
`FakeAiChatClientTest` (jawaban demo tanpa "µg", "%", "skor", "PM2.5", "PEF").

## Tiupan napas fleksibel (Tahap 13E)
Masalah: tidak semua pasien punya alat peak flow atau tahu angka terbaiknya; angka terbaik yang diisi saat asma sedang buruk terlalu rendah.
Acuan visual: Figma `S02` & `S02b` (Onboarding), `S06` (Ukur Tiupan Napas + tautan "?"), `S06b` (mencari angka terbaik),
`S06c` (angka terbaik baru), `S06d` (Apa itu tiupan napas?), `S10` (Profil).
- **Onboarding:** di bawah kolom "Tiupan napas terbaik (L/menit)": petunjuk "Angka tiupan tertinggi saat asma Anda terasa baik. Biasanya dari dokter.",
  centang **"Belum tahu atau belum punya alat"**, tautan **"Apa itu tiupan napas?"**. Dicentang → kolom nonaktif (isi "—"), kotak info:
  "Tidak apa-apa. Hasil cek tetap dihitung dari gejala dan polusi. Udarasa akan membantu mencari angka terbaik Anda selama 2 minggu."
  Simpan → `bestPef = null`, `pefBaselineStartedAt = sekarang`.
- **Mencari angka terbaik** (aktif bila `bestPef == null` dan `pefBaselineStartedAt != null`), di Ukur Tiupan Napas:
  kartu "Mencari angka terbaik Anda" · "Ukur pagi dan sore selama 2 minggu saat asma terasa baik. Angka tertinggi menjadi angka terbaik." ·
  bilah progres "Hari {d} dari 14" · "Pagi ✓ · Sore nanti" (pagi = sebelum 12.00) · "Angka terbaik sementara: {maks} L/menit".
  Hasil hari ini berlabel "Tercatat · pagi ini"; tanpa zona dan tanpa kartu posisi; grafik "Catatan {n} hari" berwarna netral (primary).
- **Aturan `PefBaseline`** (fungsi murni): `dayIndex = hari sejak mulai + 1` (maks 14 sebelum selesai); `bestSoFar` = tiupan tertinggi sejak mulai;
  selesai bila hari ≥ 14 **dan** ≥ 6 catatan → `bestPef = bestSoFar`, `bestPefUpdatedAt = sekarang`, `pefBaselineStartedAt = null`,
  snackbar "Angka terbaik Anda: {n} L/menit". Hari ≥ 14 tetapi < 6 catatan → lanjut sampai 6 catatan (maks hari 28, lalu pakai yang ada bila ≥ 1).
  Selama mencari, %PEF = null → penilaian memakai jalur cadangan GINA yang sudah ada.
- **Angka terbaik baru:** setelah simpan, bila tiupan > `bestPef` → ModalBottomSheet "Tiupan tertinggi Anda sejauh ini",
  kotak "{n} L/menit · sebelumnya {lama}", "Jadikan {n} sebagai angka terbaik baru? Pilih "Ya" hanya bila asma Anda sedang terasa baik.",
  tombol "Ya, perbarui" / "Nanti saja". Ya → `bestPef = n`, `bestPefUpdatedAt = sekarang`.
- **Apa itu tiupan napas?** (ModalBottomSheet, dari Onboarding dan Ukur Tiupan Napas), 4 poin bernomor:
  1 "Tarik napas dalam, lalu tiup sekuat dan secepat mungkin ke alat peak flow." · 2 "Angkanya (L/menit) menunjukkan seberapa lega saluran napas Anda.
  Makin sempit, makin kecil." · 3 "Angka dibandingkan dengan angka terbaik Anda sendiri, bukan orang lain." · 4 "Angka bisa turun sebelum Anda
  merasa sesak, jadi berguna sebagai tanda awal." · catatan kecil "Belum punya angka terbaik? Ukur pagi dan sore selama 2 minggu saat asma terasa
  baik, atau tanyakan ke dokter." · tombol "Mengerti".
- **Profil:** baris "Angka tiupan terbaik" — "{n} L/menit · cek ulang {bulan tahun}" (`bestPefUpdatedAt` + 6 bulan) atau
  "Sedang dicari · hari {d} dari 14"; ketuk → dialog: ubah manual / "Cari ulang (2 minggu)". Subjudul di bawah nama: "Pengguna sejak {bulan tahun}".
- **Beranda:** bila `recheckDue` (lewat 6 bulan) → kartu kecil "Saatnya cek ulang angka tiupan terbaik ›" (ke Profil). Tanpa worker baru.
- Test `PefBaselineTest`: hari 1/14/15, ≥6 vs <6 catatan, batas hari 28, bestSoFar, isNewBest (> bukan ≥), recheckDue tepat 6 bulan.
