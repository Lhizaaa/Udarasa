# Skenario Demo Expo Udarasa (3 menit)

Alur: Onboarding → Cek gejala → Hasil risiko dan aturan aktif → Udara dan prakiraan → Riwayat → Uji notifikasi.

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
| 7 | Video cadangan 3 menit sudah direkam (untuk antisipasi Wi-Fi expo gagal) | Rekam satu kali jalan lengkap |

**Angka demo** (dipilih supaya metode **Fuzzy Mamdani** yang berjalan, bukan GINA):

| Isian | Nilai | Akibat |
|---|---|---|
| PEF terbaik | **450** L/menit | Dasar perhitungan zona PEF |
| PEF saat ini | **340** L/menit | ≈ 75,6% dari terbaik → zona **KUNING** |
| Jawaban cek gejala | **Ya** hanya di 1 pertanyaan | Skor 1/4 → **terkontrol sebagian** |

Dengan PM2.5 nyata dari Open-Meteo, hasilnya biasanya **MENENGAH**, dengan aturan aktif R4/R5 dan R8 (ditambah R6/R9 bila PM2.5 > 37,5).

---

## Naskah

### 0:00–0:30 · Onboarding

| Ketuk | Narasi |
|---|---|
| Buka aplikasi. Splash, lalu halaman 1 "Napas lega, setiap hari" | "Udarasa membantu penderita asma memantau kontrol asma dan kualitas udara, lalu menilai risiko kambuh." |
| Geser ke halaman 2 | "Penilaiannya menggabungkan 4 pertanyaan kontrol GINA 2025, arus puncak napas atau PEF, dan PM2.5." |
| Halaman 3: isi "Nama panggilan" = Rani, "PEF terbaik (L/menit)" = **450** | "PEF terbaik dipakai untuk menghitung zona hijau, kuning, atau merah." |
| Ketuk kartu "Lokasi perkiraan" → **Izinkan** (perkiraan). Ketuk "Notifikasi" → **Izinkan** | "Kami hanya meminta lokasi *perkiraan*. Grid data udara sekitar 45 km, jadi GPS presisi tidak perlu. Ini juga sejalan dengan minimisasi data di UU PDP." |
| "Simpan & Mulai" | — |

### 0:30–1:00 · Catat PEF dan cek gejala

| Ketuk | Narasi |
|---|---|
| Beranda → "Catat PEF" → ketik **340** | "Saat diketik, persentase dan zona langsung dihitung: sekitar 76%, zona kuning." |
| Simpan → Snackbar "PEF tersimpan." → ketuk "Cek risiko" | — |
| "Cek Kontrol Asma": jawab **Ya** di "Gejala asma di siang hari lebih dari 2× per minggu?", sisanya **Tidak** | "Empat pertanyaan GINA untuk 4 minggu terakhir. Skornya tampil langsung: 1 dari 4, terkontrol sebagian." |
| "Hitung Risiko" (ponsel bergetar) | — |

### 1:00–1:40 · Hasil risiko dan aturan aktif

| Ketuk | Narasi |
|---|---|
| Layar "Hasil Penilaian": gauge beranimasi ke skor, badge level | "Tiga input masuk ke mesin Fuzzy Mamdani: kontrol 1, PEF 76%, dan PM2.5 dari data udara terkini. Keluarannya skor risiko 0–100." |
| Tunjuk tiga angka: Kontrol GINA, PEF terbaik, PM2.5 | "Semua input ditampilkan, jadi tidak ada kotak hitam." |
| (Opsional, perlu internet) Kartu "Penjelasan sederhana" → "Jelaskan dengan bahasa sederhana" | "AI hanya menjelaskan hasil sistem dengan bahasa awam. Skornya tetap dari mesin fuzzy, dan penjelasannya disimpan, jadi AI tidak dipanggil ulang." |
| Gulir ke "Detail teknis (aturan fuzzy)" | "Ini aturan yang aktif beserta derajat α-nya, misalnya R5: kontrol sebagian dan PM2.5 sedang, maka risiko menengah. Skor akhir dihitung dengan centroid dari semua aturan aktif." |
| Gulir ke "Rekomendasi" dan disclaimer | "Rekomendasinya umum dan edukatif, dan selalu diakhiri disclaimer: bukan pengganti dokter." |
| Kembali ke Beranda | "Kalau PEF atau data udara tidak ada, misalnya offline, aplikasi otomatis beralih ke metode GINA, jadi pengguna tetap mendapat hasil." |

### 1:40–2:10 · Udara dan prakiraan

| Ketuk | Narasi |
|---|---|
| Tab "Udara" | "Warna langit di bagian atas mengikuti kategori AQI PM2.5." |
| Tunjuk "PM2.5 saat ini" dan pill "AQI PM2.5 (rata-rata 24 jam)" | "Ada dua angka: PM2.5 jam ini, dan indeks AQI yang berbasis rata-rata 24 jam. Karena itu keduanya bisa berbeda." |
| Tunjuk 5 chip "Prakiraan 5 hari (maks. PM2.5)" | "Prakiraan lima hari dari model CAMS lewat Open-Meteo. Data disimpan di perangkat (offline-first), jadi tetap tampil tanpa internet." |
| Tunjuk baris atribusi di bawah | "Sumber dan keterbatasannya kami tulis terbuka: model sekitar 45 km, bukan sensor lokal." |

### 2:10–2:35 · Riwayat

| Ketuk | Narasi |
|---|---|
| Tab "Riwayat" | "Semua penilaian tersimpan lokal di Room dan dikelompokkan: Minggu ini, Minggu lalu, Sebelumnya." |
| Ketuk filter level, lalu "Semua" | "Bisa difilter per level risiko. Label 'Fuzzy' atau 'GINA' menunjukkan metode yang dipakai." |
| (Opsional) ketuk satu item | "Setiap item membuka kembali hasil lengkap beserta aturannya." |

### 2:35–3:00 · Uji notifikasi

| Ketuk | Narasi |
|---|---|
| Tab "Profil" → bagian "Debug" → "Uji notifikasi sekarang" | "Di latar belakang ada dua worker WorkManager: cek polusi tiap 12 jam, dan pengingat obat harian di jam yang dipilih. Tombol ini menjalankannya sekarang juga." |
| Tarik panel notifikasi: "Waktunya obat pengontrol" dan "Udara diprakirakan tidak sehat" (atau "Prakiraan udara 24 jam" bila PM2.5 < 37,5) | "Peringatan polusi muncul bila PM2.5 prakiraan 24 jam ke depan mencapai 37,5 µg/m³, interim target WHO. Tetap jalan walau aplikasi ditutup." |
| Penutup | "Udarasa: asma terkendali, walau udara tak bersahabat. Terima kasih!" |

---

## Rencana cadangan

| Masalah | Tindakan cepat |
|---|---|
| Tidak ada internet | Lanjutkan saja. Hasil keluar dengan metode **GINA (crisp)** tanpa angka skor. Jelaskan fallback (QNA no. 9), lalu putar video cadangan untuk bagian Fuzzy |
| "Lokasi belum tersedia" | Ketuk "Coba lagi". Di emulator, set ulang lokasi di Extended controls |
| Izin notifikasi terlanjur ditolak | Profil → Notifikasi akan mengarahkan ke pengaturan. Bila waktu habis, tunjukkan tangkapan layar di `docs/screens/` |
| Onboarding sudah terlewat (data lama) | `adb shell pm clear com.udarasa.app`, atau mulai demo dari Beranda dan lewati bagian onboarding |
| Pengunjung bertanya teknis | Buka `docs/QNA.md`, yang memuat 32 jawaban dengan rujukan file |
