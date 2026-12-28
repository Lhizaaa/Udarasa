# Skenario Demo Expo Udarasa (3 menit)

Alur (Tahap 13): **versi awam dulu, lalu isi mesinnya.**
Onboarding → Cek kondisi (versi awam) → Polusi → Asisten → nyalakan **Detail perhitungan** → langkah pohon keputusan di Hasil Cek → Riwayat → Uji notifikasi.

Pesan utamanya: pengguna awam cukup melihat **Aman / Hati-hati / Waspada** dan ≤ 3 langkah. Dosen atau dokter bisa menyalakan sakelar untuk melihat tiga pertanyaan yang menentukan hasilnya.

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

**Angka demo** (semua pertanyaan pohon keputusan terjawab):

| Isian | Nilai | Akibat |
|---|---|---|
| Tiupan napas terbaik | **450** L/menit | Dasar perbandingan tiupan |
| Tiupan hari ini | **340** L/menit | ≈ 75,6% dari terbaik → zona **KUNING** |
| Jawaban cek gejala | **Ya** hanya di pertanyaan pertama | Skor 1/4 → **terkontrol sebagian** |

Dengan PM2.5 nyata dari Open-Meteo, hasilnya **Hati-hati** bila PM2.5 di bawah 55,5, dan **Waspada** bila 55,5 atau lebih.

Contoh lengkap bila ditanya ada di QNA no. 20.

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
| Kembali ke Hasil Cek → "Tanya Asisten" (perlu internet; tanpa kunci API berjalan mode demo) | "AI tidak muncul otomatis. Hanya bila pasien bertanya, dan jawabannya dibatasi 3 kalimat tanpa angka. Hasilnya tetap dari sistem, AI hanya menjelaskan." |

### 1:30–2:20 · Nyalakan Detail perhitungan (untuk dosen)

| Ketuk | Narasi |
|---|---|
| Tab "Profil" → nyalakan "Detail perhitungan" | "Sekarang kita buka isi mesinnya. Sakelar ini hanya mengubah tampilan; hasil yang tersimpan sama persis." |
| Tab "Riwayat" → ketuk hasil terakhir | "Riwayat sekarang menampilkan nama metodenya, Pohon Keputusan." |
| Di Hasil Cek: tunjuk ketiga angka masukan dan "Metode: Pohon Keputusan" | "Ada tiga masukan: gejala 1 dari 4, tiupan sekitar 76% dari terbaik, dan PM2.5 terkini." |
| Gulir ke daftar pertanyaan | "Aplikasi bertanya paling banyak tiga kali. Kondisinya berat? Tidak. Ada gejala atau tiupan menurun? Ya, jadi Hati-hati. Polusinya tinggi? Kalau ya, naik satu tingkat menjadi Waspada." |
| Kembali ke Profil → matikan "Detail perhitungan" | "Begitu dimatikan, pasien kembali melihat versi sederhana. Kalau tiupan atau data polusi tidak ada, aplikasi menilai dari data yang tersedia." |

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
| Tidak ada internet | Lanjutkan saja. Hasil tetap keluar dari gejala dan tiupan napas (dengan detail menyala, polusi tertulis "Belum ada data"). Jelaskan dengan QNA no. 9 |
| Asisten tidak menjawab | Tunjukkan bahwa Hasil Cek tetap lengkap tanpa AI (QNA no. 38). Tanpa kunci API, asisten berjalan dalam mode demo |
| "Lokasi belum tersedia" | Ketuk "Coba lagi". Di emulator, set ulang lokasi di Extended controls |
| Izin notifikasi terlanjur ditolak | Profil → "Peringatan & pengingat" akan mengarahkan ke pengaturan. Bila waktu habis, tunjukkan tangkapan layar di `docs/screens/simple/` |
| Onboarding sudah terlewat (data lama) | `adb shell pm clear com.udarasa.app`, atau mulai demo dari Beranda dan lewati bagian onboarding |
| Pengunjung bertanya teknis | Buka `docs/QNA.md`, yang memuat 41 jawaban dengan rujukan file |
