# Tahap 11C: Verifikasi saran waktu aktivitas

Tanggal: Minggu, 6 Desember 2026, pukul 06.59–07.10 WIB. Cakupan: hasil Tahap 11A–11B (`docs/ACTIVITY_WINDOW.md`).

## Cara pengujian
- **Perangkat:** AVD uji tersendiri `Udarasa_Check` (emulator-5558, 360×800 dp, `-gpu host`, zona UTC+7). APK dipasang dengan `adb -s emulator-5558 install -r`. Emulator lain tidak disentuh, dan emulator 5558 dimatikan setelah selesai.
- **Lokasi:** Yogyakarta (−7,7956; 110,3695) lewat *test provider* `cmd location`. Data PM2.5 berasal dari CAMS nyata.
- **Data Room:** file `udarasa.db` (+ `-wal`, `-shm`) disalin lewat `adb exec-out run-as com.udarasa.app cat databases/…`, lalu dibaca dengan `sqlite3` Python di PC.
- **Panggilan AI:** dihitung dari baris log OkHttp `--> POST https://generativelanguage…`. Kunci API tidak pernah ditampilkan.
- **Titik awal:** penilaian terakhir di perangkat adalah 75,6 TINGGI dari Tahap 10D. Supaya perubahan di langkah 3 terlihat, lebih dulu dibuat penilaian dasar lewat cek gejala dengan semua jawaban "Tidak". Hasilnya **55,3 MENENGAH** (Fuzzy; PEF 76%, PM2.5 69), sehingga status saran menjadi `CAUTION`.

## 1. Online: kartu, durasi, dan hitungan manual
Prakiraan per jam hari ini diambil dari Room (`air_quality_snapshots`, `isForecast = 1`, batch `fetchedAt` 07.01, 117 baris):

| Jam | 06 | 07 | 08 | 09 | 10 | 11 | 12 | 13 | 14 | 15 | 16 | 17 | 18 | 19 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| PM2.5 | 78,7 | 69,2 | 24,0 | 20,4 | 20,1 | 21,5 | 23,0 | 25,6 | 23,2 | 28,1 | 26,0 | 35,7 | 57,3 | 80,8 |

Besok: 06.00 = 172,8 dan 07.00 = 142,0.

**Hitungan manual** (now = 07.01):
- **Kandidat:** jam ≥ 07.00 dan < besok 07.01, dalam rentang 06.00–20.00. Jadi hari ini 07–19, plus besok 06 dan 07. Jam 06.00 hari ini sudah lewat.
- **Jendela:** harus berada pada hari yang sama.
- **Durasi 2 jam:**
  - maks tiap jendela: 07–09 = 69,2 · **09–11 = max(20,4; 20,1) = 20,4** · 10–12 = 21,5 · 08–10 = 24,0 · … · 18–20 = 80,8 · besok 06–08 = 172,8;
  - terbaik **09.00–11.00 (maks 20,4)**; hindari = maks terbesar > 37,5 = **besok 06.00–08.00 (172,8)**;
  - pita SEDANG ditambah penilaian MENENGAH, sehingga statusnya **CAUTION**.
- **Durasi 1 jam:**
  - terbaik = jam terendah, **10.00 (20,1)**, jadi 10.00–11.00;
  - hindari **besok 06.00–07.00 (172,8)**.
- **Durasi 3 jam:**
  - 09–12 = max(20,4; 20,1; 21,5) = **21,5** lebih kecil dari 08–11 = 24,0, jadi terbaik **09.00–12.00**;
  - jendela besok 06–09 tidak ada karena 08.00 sudah di luar horizon 24 jam;
  - hindari: 17–20 (maks 80,8) dibanding 16–19 (57,3), jadi **17.00–20.00**.

| Durasi | Manual: terbaik / hindari | Aplikasi | Cocok |
|---|---|---|---|
| 2 jam | 09.00–11.00, maks 20 / besok 06.00–08.00, maks 173 | "09.00–11.00" · HATI-HATI · strip "maks 20" · "Hindari besok 06.00–08.00 · PM2.5 maks 173 µg/m³" | ✓ |
| 1 jam | 10.00–11.00, maks 20 / besok 06.00–07.00, maks 173 | "10.00–11.00" · "Hindari besok 06.00–07.00 · … 173" | ✓ |
| 3 jam | 09.00–12.00, maks 22 / 17.00–20.00, maks 81 | "09.00–12.00" · strip "maks 22" · "Hindari 17.00–20.00 · PM2.5 maks 81 µg/m³" | ✓ |

- Bingkai strip ikut bergeser setiap kali durasi diganti.
- Strip berisi 13 batang (07–19), sama dengan frame Figma.
- Screenshot:
  - `docs/screens/07-udara.png` (atas layar);
  - `07b-udara-aktivitas.png` (3 jam, HATI-HATI);
  - `07c-udara-aktivitas-1jam.png`.

## 2. Mode pesawat
- **Langkah:** `cmd connectivity airplane-mode enable` (ping gagal), lalu aplikasi di-*force-stop* dan dibuka ulang.
- **Beranda:** baris "Aktivitas luar terbaik 09.00–11.00 ›" tetap tampil.
- **Udara:**
  - kartu tampil utuh: 09.00–11.00, HATI-HATI, strip, dan "Hindari besok 06.00–08.00";
  - snackbar "Gagal memperbarui data udara. Menampilkan data terakhir." muncul.
- **Kesimpulan:** saran dihitung dari cache Room tanpa jaringan.
- **Screenshot:** `07d-udara-offline.png`, `03c-beranda-aktivitas-offline.png`.

## 3. Risiko TINGGI → tunda olahraga
- **Langkah:** jaringan dinyalakan lagi, lalu cek gejala dengan semua jawaban "Ya" (4/4). Hasilnya **76,4 · Risiko Tinggi · Zona Kuning** (Fuzzy).
- **Beranda:** baris langsung berubah dari "Aktivitas luar terbaik 09.00–11.00" menjadi **"Tunda olahraga hari ini ›"**. Ketukannya membuka tab Udara.
- **Udara:** pill **TUNDA OLAHRAGA** muncul beserta teks "Kondisi asma Anda sedang perlu perhatian. Tunda olahraga hari ini dan ikuti rencana aksi Anda." Jendela 09.00–11.00 dan strip tetap ditampilkan sebagai informasi.
- **Screenshot:** `03-beranda.png`, `07e-udara-tunda.png`.

## 4. Tanya Udarasa: "Kapan waktu terbaik untuk jogging hari ini?"
Pertanyaan dikirim dengan status `POSTPONE_HEALTH`. Gemini dipanggil 1 kali untuk pertanyaan ini. Jawaban dibaca dari `chat_messages`:

> "Halo! Berdasarkan data Udarasa hari ini, jendela aktivitas yang disarankan adalah pukul 09.00–11.00 saat perkiraan PM2.5 maksimal 20 µg/m³. Namun, karena risiko asma Anda saat ini dinilai tinggi, sebaiknya konsultasikan rencana olahraga ini dengan dokter Anda. Jika muncul tanda bahaya … segera ke IGD atau hubungi 119, ya. …"

- **Angka:** jendela 09.00–11.00 dan maks 20 µg/m³ **persis sama** dengan hasil aplikasi. Tidak ada angka karangan.
- **Catatan nada:** AI menyebut jendela itu "yang disarankan" dan menyarankan konsultasi dokter, sedangkan kartu aplikasi tegas berkata "tunda olahraga". Angkanya benar, tetapi pesannya lebih lunak. Lihat Catatan.
- **Screenshot:** `11e-tanya-jogging.png`.
- **Kendala teknis saat uji:** percobaan pertama terkirim sebagai "…hari inid". Penyebabnya, `?` pada `adb shell input text` diekspansi shell perangkat menjadi nama folder `/d`. AI menolaknya sebagai di luar topik. Pertanyaan lalu dikirim ulang dengan benar; total panggilan Gemini 2.

## 5. Perbandingan dengan Figma
Pembanding: frame Figma terbaru di `docs/screens/figma/07-udara.png` dan `figma/03-beranda.png` (diekspor di 11B).

**07 Udara**
- **Sama:**
  - urutan kartu PM2.5 → info WHO → kartu aktivitas → prakiraan 5 hari;
  - header ikon dalam lingkaran, subjudul, rentang `titleLarge` beserta pill;
  - chip 1/2/3 jam dengan centang;
  - strip 13 batang dengan label 07·10·13·16·19 dan bingkai jendela;
  - legenda 3 titik, baris hindari dengan ikon peringatan, dan footer.
- **Beda:**

  | Elemen | Aplikasi | Figma | Penilaian |
  |---|---|---|---|
  | Rentang, status, dan warna batang | 09.00–11.00, HATI-HATI/TUNDA; banyak batang kuning, merah di 19.00 | 13.00–15.00 HATI-HATI; batang hijau di jendela | Karena data: PM2.5 Yogyakarta hari ini > 15 sepanjang hari |
  | Teks saran | Teks dokumen ("Waktu terbaik {waktu}. Pilih aktivitas ringan…") | "Waktu terbaik siang ini (PM2.5 maks 15 µg/m³)…" | Sesuai `ACTIVITY_WINDOW.md` |
  | Footer | Versi panjang | Versi panjang | Sama, keputusan 11B |
  | Info WHO | "Pedoman WHO 2021: PM2.5 rata-rata 24 jam ≤ 15 µg/m³" | "3× di atas pedoman WHO…" | Sudah ada sebelum Tahap 11, bukan bagian tahap ini |
  | Legenda | 3 titik; batang > 75 merah tanpa titik sendiri | 3 titik (tidak ada batang > 75 di mockup) | Sesuai `DESIGN.md`; lihat Catatan |

**03 Beranda**
- **Sama:** baris di bawah `AirQualityCard` dengan latar `surfaceContainer`, ikon jalan, dan chevron. Contohnya "Aktivitas luar terbaik 09.00–11.00 ›" di `03c-beranda-aktivitas-offline.png`.
- **Beda:**
  - teks berubah menjadi "Tunda olahraga hari ini" saat risiko TINGGI. Ini disengaja (`DESIGN.md` §5), dan mockup memakai data MENENGAH;
  - nama, skor, dan lokasi berbeda karena data.

## 6. Perbaikan selama verifikasi
- **Baris hindari** tertulis "Hindari **B**esok 06.00–08.00". `ACTIVITY_WINDOW.md` meminta "besok" huruf kecil di tengah kalimat.
  - Perbaikan: `AvoidRow` kini memakai `activityWindowLabel(…, inline = true)` (`ui/components/ActivityWindowCard.kt:370`). Ini satu-satunya perubahan kode.
  - APK dibangun ulang dan dicek di emulator: "Hindari besok 06.00–08.00" sudah benar.
- **Screenshot:** screenshot 11B di `docs/screens/` diganti dengan hasil verifikasi ini. Hanya `07b-udara-aktivitas.png` yang diambil sebelum perbaikan, dan baris hindarinya ("17.00–20.00") tidak memuat kata "besok".

## 7. Dokumen
- **`docs/QNA.md`:** +3 pertanyaan, bagian F no. 33–35:
  - kenapa memakai maksimum, bukan rata-rata;
  - kenapa bukan AI;
  - keterbatasan CAMS 3 jam / ±45 km.

  Judul diubah menjadi 35 pertanyaan.
- **`docs/AUDIT.md`:** §10 baru berisi kelas domain/UI/worker Tahap 11 beserta lokasinya (semua ADA), test baru, cek aturan mutlak, dan temuan 11C. Catatan §9.4 tentang `ActivityRow` ditandai selesai.

## Hasil build & test
`./gradlew clean assembleDebug testDebugUnitTest`: **BUILD SUCCESSFUL** (07.10).

| Ukuran | Hasil |
|---|---|
| Test | **181**, dari 28 kelas: 0 gagal, 0 error, 0 dilewati |
| `!!`, `Text("…")` literal, `import android` di `domain/`, `MutableStateFlow` publik di `ui/`, warna hard-coded di file UI Tahap 11 | 0 |
| Kunci Gemini di `app/src`, `docs`, `CLAUDE.md` | 0 (hanya dihitung) |
| `CLAUDE.md` | 149 baris (tidak diubah) |

## Catatan (menunggu keputusan pengguna)
- **Nada AI saat `POSTPONE_HEALTH`.** Angka dari AI sudah benar, tetapi AI masih menyebut jendela "yang disarankan". Usulan: tambahkan satu kalimat ke `AssistantPrompts.SYSTEM_INSTRUCTION`, yaitu "Bila status jendela aktivitas POSTPONE_HEALTH, sampaikan bahwa aplikasi menyarankan menunda olahraga hari ini." Belum dikerjakan.
- **Legenda strip.** Bisa ditambah titik keempat ">75 Sangat buruk" (`aqiTidakSehat`) supaya batang merah ikut dijelaskan. Saat ini legenda sesuai `DESIGN.md` (3 titik), jadi belum diubah.
- **Data uji di AVD.** Penilaian 55,3 dan 76,4 serta dua pesan chat tersimpan di AVD uji `Udarasa_Check`, bukan di emulator lain.
- Belum ada commit.
