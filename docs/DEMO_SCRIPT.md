# Skenario Demo Expo Udarasa (3 menit)

Alur (Tahap 13): **versi awam dulu, lalu isi mesinnya.**
Onboarding → Cek kondisi (versi awam) → Polusi → Asisten → nyalakan **Detail perhitungan** → Hasil Cek dengan fuzzy → Riwayat → Uji notifikasi.

Pesan utamanya: pengguna awam cukup melihat **Aman / Hati-hati / Waspada** dan ≤ 3 langkah. Dosen atau dokter bisa menyalakan sakelar untuk melihat bahwa di baliknya tetap ada Fuzzy Mamdani yang sama persis.

Pembagian peran:
- **Operator** memegang ponsel atau emulator dan hanya mengetuk.
- **Narator** berbicara.

Teks dalam tanda kutip di kolom "Ketuk" adalah label persis di aplikasi.

---

## Persiapan (sebelum pengunjung datang)

| # | Cek | Cara |
|---|---|---|
| 1 | Build **debug** terpasang (tombol uji notifikasi hanya ada di build debug) | `./gradlew installDebug` |
| 2 | Data bersih supaya onboarding muncul | `adb shell pm clear com.udarasa.app` |
| 3 | Internet aktif dan Lokasi perangkat **ON** | Panel cepat ponsel |
| 4 | Di emulator: lokasi diset ke kota demo, misalnya Yogyakarta -7.7956, 110.3695 | Extended controls → Location → Set location |
| 5 | Mode Jangan Ganggu **OFF** supaya notifikasi terlihat | Panel cepat |
| 6 | Kecerahan penuh, rotasi terkunci potret, font sistem default | Pengaturan |
| 7 | Profil → "Detail perhitungan" **mati** (bawaan) | Supaya demo mulai dari versi awam |
| 8 | Video cadangan 3 menit sudah direkam (untuk antisipasi Wi-Fi expo gagal) | Rekam satu kali jalan lengkap |

**Angka demo** (dipilih supaya metode **Fuzzy Mamdani** yang berjalan, bukan GINA):

| Isian | Nilai | Akibat |
|---|---|---|
| Tiupan napas terbaik | **450** L/menit | Dasar perbandingan tiupan |
| Tiupan hari ini | **340** L/menit | ≈ 75,6% dari terbaik → zona **KUNING** |
| Jawaban cek gejala | **Ya** hanya di pertanyaan pertama | Skor 1/4 → **terkontrol sebagian** |

Dengan PM2.5 nyata dari Open-Meteo, hasilnya biasanya **Hati-hati** (MENENGAH), dengan aturan aktif R4/R5 dan R8 (ditambah R6/R9 bila PM2.5 > 37,5).

Contoh hitungan untuk dijelaskan bila ditanya (QNA no. 37): kontrol 1/4, tiupan ≥ 80%, PM2.5 30,5 → R4 α 0,31 dan R5 α 0,69 → skor **50,0**.

---

## Naskah

### 0:00–0:25 · Onboarding

| Ketuk | Narasi |
|---|---|
| Buka aplikasi. Splash, lalu halaman 1 "Napas lega, setiap hari" | "Udarasa membantu penderita asma memantau kondisi dan polusi udara, lalu memberi tahu harus berbuat apa." |
| Geser ke halaman 3: isi "Nama panggilan" = Rani, "Tiupan napas terbaik (L/menit)" = **450** | "Angka tiupan terbaik dipakai sebagai patokan pribadi." |
| (Sebut saja, jangan dicentang) tunjuk "Belum tahu atau belum punya alat" dan tautan "Apa itu tiupan napas?" | "Kalau pasien belum tahu angkanya, cukup centang. Aplikasi akan membantu mencarinya selama 2 minggu, dan hasil cek tetap jalan dari gejala dan polusi." |
| Izinkan lokasi *perkiraan* dan notifikasi → "Simpan & Mulai" | "Kami hanya meminta lokasi perkiraan. Data udara berbasis grid ±45 km, jadi GPS presisi tidak perlu (minimisasi data, UU PDP)." |

### 0:25–1:05 · Versi awam: cek kondisi

| Ketuk | Narasi |
|---|---|
| Beranda → "Ukur Napas" → ketik **340** → "Simpan" | "Pasien meniup alat, lalu mengetik angkanya. Tidak ada persen atau rumus di layar." |
| Kembali → "Cek kondisi saya" → jawab **Ya** di pertanyaan pertama, sisanya **Tidak** → "Lihat hasil" (ponsel bergetar) | "Empat pertanyaan untuk 4 minggu terakhir, cukup ya/tidak." |
| Layar Hasil Cek: status, satu kalimat, 3 langkah | "Ini yang dilihat pasien: **Hati-hati**, alasannya satu kalimat, dan tiga langkah. Tidak ada skor, tidak ada istilah teknis, total sekitar 40 kata." |
| Buka "Kenapa hasilnya begini?" | "Alasannya tetap terbuka, dalam kata-kata: gejala, tiupan napas, dan polusi saat dicek." |

### 1:05–1:30 · Polusi dan Asisten

| Ketuk | Narasi |
|---|---|
| Tab "Polusi" | "Polusi hari ini dalam kata, waktu aman keluar rumah, dan perkiraan 5 hari. Semua dihitung kode dari prakiraan, bukan AI." |
| Ketuk "Sumber data" | "Datanya dari model CAMS lewat Open-Meteo, lisensi CC BY 4.0. Kami tulis terbuka bahwa ini perkiraan model, bukan sensor lokal." |
| Kembali ke Hasil Cek → "Tanya Asisten" (perlu internet; tanpa kunci API berjalan mode demo) | "AI tidak muncul otomatis. Hanya bila pasien bertanya, dan jawabannya dibatasi 3 kalimat tanpa angka. Skornya tetap dari sistem, AI hanya menjelaskan." |

### 1:30–2:20 · Nyalakan Detail perhitungan (untuk dosen)

| Ketuk | Narasi |
|---|---|
| Tab "Profil" → nyalakan "Detail perhitungan" | "Sekarang kita buka isi mesinnya. Sakelar ini hanya mengubah tampilan; hasil yang tersimpan sama persis." |
| Tab "Riwayat" → ketuk hasil terakhir | "Riwayat sekarang menampilkan skor dan label Fuzzy atau GINA." |
| Di Hasil Cek: tunjuk gauge skor, "Metode: Fuzzy Mamdani", dan ketiga input | "Tiga input masuk ke Fuzzy Mamdani: skor gejala 1 dari 4, tiupan sekitar 76% dari terbaik, dan PM2.5 terkini. Keluarannya skor 0–100." |
| Gulir ke daftar aturan aktif | "Ini aturan yang aktif beserta derajat α-nya, misalnya R5: kontrol sebagian dan PM2.5 sedang, maka risiko menengah; R8: tiupan kuning, maka menengah. Skor akhir dari centroid semua aturan aktif. Batas: di bawah 35 Aman, 35–65 Hati-hati, 65 ke atas Waspada." |
| Kembali ke Profil → matikan "Detail perhitungan" | "Begitu dimatikan, pasien kembali melihat versi sederhana. Kalau tiupan atau data udara tidak ada, aplikasi otomatis memakai jalur cadangan GINA." |

### 2:20–2:40 · Tiupan napas fleksibel (opsional)

| Ketuk | Narasi |
|---|---|
| Profil → "Angka tiupan terbaik" (subjudul "450 L/menit · cek ulang …") | "Angka terbaik bisa diubah manual atau dicari ulang selama 2 minggu. Enam bulan kemudian Beranda mengingatkan untuk cek ulang." |
| (Bila waktu cukup) Ukur Napas → simpan **470** → lembar "Tiupan tertinggi Anda sejauh ini" → "Nanti saja" | "Kalau ada tiupan yang lebih tinggi, aplikasi menawarkan untuk memperbarui, tapi keputusannya tetap di pasien." |

### 2:40–3:00 · Uji notifikasi

| Ketuk | Narasi |
|---|---|
| Profil → bagian "Debug" → "Uji notifikasi sekarang" | "Di latar belakang ada dua worker: cek polusi tiap 12 jam dan pengingat obat harian. Tombol ini menjalankannya sekarang." |
| Tarik panel notifikasi: "Polusi diperkirakan tinggi" dan "Waktunya obat pencegah" | "Teks notifikasinya juga tanpa angka: kurangi kegiatan di luar, pakai masker, bawa obat darurat, plus waktu paling aman keluar." |
| Penutup | "Udarasa: asma terkendali, walau udara tak bersahabat. Terima kasih!" |

---

## Rencana cadangan

| Masalah | Tindakan cepat |
|---|---|
| Tidak ada internet | Lanjutkan saja. Hasil keluar dengan jalur **GINA** (dengan detail menyala tampil "Metode: GINA" tanpa skor). Jelaskan fallback (QNA no. 9), lalu putar video cadangan untuk bagian Fuzzy |
| Asisten tidak menjawab | Tunjukkan bahwa Hasil Cek tetap lengkap tanpa AI (QNA no. 38). Tanpa kunci API, asisten berjalan dalam mode demo |
| "Lokasi belum tersedia" | Ketuk "Coba lagi". Di emulator, set ulang lokasi di Extended controls |
| Izin notifikasi terlanjur ditolak | Profil → "Peringatan & pengingat" akan mengarahkan ke pengaturan. Bila waktu habis, tunjukkan tangkapan layar di `docs/screens/simple/` |
| Onboarding sudah terlewat (data lama) | `adb shell pm clear com.udarasa.app`, atau mulai demo dari Beranda dan lewati bagian onboarding |
| Pengunjung bertanya teknis | Buka `docs/QNA.md`, yang memuat 41 jawaban dengan rujukan file |
