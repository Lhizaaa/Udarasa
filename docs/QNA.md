# Persiapan Tanya Jawab: 25 Pertanyaan yang Mungkin Diajukan Dosen

Jawaban sengaja singkat (bisa diucapkan dalam 30–60 detik) dan selalu menunjuk ke file kode supaya bisa langsung dibuka saat ditanya.

Ketentuan path:
- Path relatif terhadap `app/src/main/java/com/udarasa/app/`.
- `test/` = `app/src/test/java/com/udarasa/app/`.
- `res/` = `app/src/main/res/`.

---

## A. Arsitektur dan desain kode

### 1. Jelaskan arsitektur aplikasi.
MVVM dengan aliran data satu arah (UDF), dalam tiga lapisan:

- **UI (Compose):** `ui/*/XxxScreen.kt` menampilkan state dan mengirim event lewat lambda.
- **ViewModel:** `ui/*/XxxViewModel.kt` menyimpan `UiState` di `StateFlow` dan memanggil use case atau repository.
- **Data:**
  - `data/repository/` menggabungkan Room (`data/local/`), Retrofit (`data/remote/`), dan DataStore (`data/preferences/`).
  - Logika SPK berada di `domain/` sebagai Kotlin murni, tanpa `android.*`.
  - Semua objek dirangkai di `di/AppContainer.kt`.

### 2. Kenapa memakai `StateFlow` dan `collectAsStateWithLifecycle()`?
- `StateFlow` selalu punya nilai terkini dan aman dibaca ulang setelah rotasi layar.
- `_uiState` dibuat privat dan yang diekspos hanya `StateFlow` read-only, sehingga hanya ViewModel yang bisa mengubah state. Contoh: `ui/symptom/SymptomCheckViewModel.kt`.
- `collectAsStateWithLifecycle()` berhenti mengumpulkan data saat aplikasi di latar belakang. Ini menghemat baterai dan mencegah pembaruan UI yang tidak terlihat.

### 3. Kenapa setiap layar dipecah menjadi `XxxScreen` dan `XxxContent`?
- `XxxScreen` bersifat stateful: mengambil ViewModel dan menangani navigasi.
- `XxxContent` bersifat stateless: hanya menerima `uiState` dan lambda.

Karena itu `XxxContent` bisa di-`@Preview` dengan data palsu tanpa database atau jaringan, dan mudah diuji. Contoh: `SymptomCheckContent(uiState, onAnswerChange, onSubmit)` di `ui/symptom/SymptomCheckScreen.kt:89`.

### 4. Kenapa DI manual (`AppContainer`), bukan Hilt?
- Skala aplikasi kecil, yaitu sekitar 10 dependensi utama.
- DI manual membuat graf objek terlihat eksplisit dalam satu file (`di/AppContainer.kt`), tanpa anotasi atau kode yang dibangkitkan, sehingga mudah dijelaskan di diagram kelas.
- ViewModel dibuat lewat `ui/AppViewModelProvider.kt`.
- Kekurangannya, kode perangkaian ditulis sendiri. Itu dapat diterima untuk ukuran proyek ini.

### 5. Kenapa `AsthmaRiskEvaluator` berupa interface?
Ini pola *Strategy* atau polimorfisme. Ada dua cara menilai risiko dengan kontrak yang sama, `evaluate(input): RiskAssessment` (`domain/evaluator/AsthmaRiskEvaluator.kt:12`):

- `FuzzyExacerbationRiskEvaluator`: Fuzzy Mamdani, dipakai bila data lengkap.
- `GinaSymptomControlEvaluator`: GINA crisp, sebagai fallback.

`AssessRiskUseCase` hanya bergantung pada interface, sehingga:
- metode bisa ditukar tanpa mengubah use case;
- di test, evaluator bisa diganti versi palsu (`test/domain/usecase/AssessRiskUseCaseTest.kt`).

### 6. Di mana inheritance dipakai, dan kenapa `MembershipFunction` dibuat abstract class?
- `abstract class MembershipFunction(val label)` (`domain/fuzzy/MembershipFunction.kt:7`) menyimpan data bersama (`label`) dan memaksa subkelas mengisi `degree(x)`.
- `TrapezoidalMF` dan `TriangularMF` mewarisinya. `FuzzyVariable` cukup menyimpan `List<MembershipFunction>` tanpa peduli bentuk kurvanya.
- Dipilih abstract class (bukan interface) karena ada state bersama, yaitu `label`.
- `TriangularMF` sendiri memakai komposisi: segitiga dihitung sebagai trapesium dengan b = c (`domain/fuzzy/TriangularMF.kt`), supaya perilaku tepi kurva identik.

### 7. Kenapa repository dibuat interface dan punya versi `Fake`?
- `AsthmaRepository` dan `AirQualityRepository` (`data/repository/`) punya dua implementasi:
  - `OfflineFirst…`: dipakai aplikasi sungguhan.
  - `Fake…` (`data/repository/fake/`): dipakai `@Preview`, mode demo, dan unit test ViewModel.
- Dengan begitu test berjalan cepat di JVM tanpa Room atau internet (`test/ui/symptom/SymptomCheckViewModelTest.kt`).

## B. Data, offline-first, dan izin

### 8. Apa maksud offline-first di aplikasi ini?
- UI tidak pernah membaca langsung dari internet. UI selalu mengamati Room lewat `Flow` (`observeLatest()`, `observeForecast()`).
- `refresh()` mengambil data dari Open-Meteo, lalu menyimpan kondisi saat ini dan prakiraan dalam satu transaksi (`data/local/dao/AirQualityDao.kt:40`, `replaceSnapshot`).
- Bila gagal, hasilnya `Result.failure` dan data cache tetap tampil (`data/repository/OfflineFirstAirQualityRepository.kt:33–46`). Pengguna hanya melihat Snackbar "Coba lagi".

### 9. Apa yang terjadi bila cek gejala dilakukan tanpa internet?
- Jawaban tetap tersimpan.
- `AssessRiskUseCase` hanya menjalankan fuzzy bila **PEF dan PM2.5 tersedia**. Bila salah satunya tidak ada, atau fuzzy tidak menghasilkan skor, sistem beralih ke GINA crisp (`domain/usecase/AssessRiskUseCase.kt:15–19`). Jadi pengguna selalu mendapat hasil, ditandai "GINA (crisp)" dan tanpa angka skor.
- PM2.5 diambil dari cache terakhir bila ada (`ui/symptom/SymptomCheckViewModel.kt`, `getLatestCached()`).

### 10. Kenapa ada Room dan DataStore sekaligus?
- **Room** untuk data relasional yang tumbuh: cek gejala, PEF, obat, kualitas udara, dan asesmen. Datanya punya foreign key (`risk_assessments` → tiga tabel) dan query `Flow`.
- **DataStore Preferences** untuk pengaturan kecil berbentuk kunci-nilai: nama, PEF terbaik, jam pengingat, tema, koordinat terakhir (`data/preferences/UserPreferencesRepository.kt:35–43`).

### 11. Bagaimana migrasi database v1 ke v2?
- Kolom baru `usAqiPm25` ditambahkan dengan `MIGRATION_1_2`, yaitu `ALTER TABLE air_quality_snapshots ADD COLUMN usAqiPm25 INTEGER` (`data/local/UdarasaDatabase.kt:25`). Riwayat pengguna tidak hilang.
- `fallbackToDestructiveMigration(dropAllTables = true)` hanya jaring pengaman untuk jalur versi tanpa migrasi, misalnya downgrade saat pengembangan.
- Sudah diuji di emulator: data v1 tetap ada setelah upgrade (`docs/progress/09-beranda-figma.md`).

### 12. Kenapa hanya `ACCESS_COARSE_LOCATION`, tanpa lokasi presisi atau lokasi latar belakang?
- **Cukup:** grid CAMS global sekitar 45 km, jadi lokasi tingkat kota (±1–3 km) sudah memberi sel grid yang sama dengan GPS presisi.
- **Minimisasi data:** sesuai prinsip privasi dan UU PDP.
- **Tanpa background location:** worker memakai koordinat terakhir yang disimpan di DataStore (`worker/AirQualityAlertWorker.kt:29`), sehingga tidak perlu izin latar belakang yang ketat di kebijakan Play Store.

Manifest hanya berisi INTERNET, ACCESS_NETWORK_STATE, ACCESS_COARSE_LOCATION, dan POST_NOTIFICATIONS.

### 13. Bagaimana kalau lokasi tidak didapat?
`data/location/LocationTracker.kt` mencoba bertahap:

1. `getCurrentLocation(PRIORITY_BALANCED_POWER_ACCURACY)` dengan batas 10 detik;
2. `lastLocation`;
3. koordinat terakhir di DataStore.

Bila semuanya kosong, muncul pesan "Lokasi belum tersedia…" dengan tombol "Coba lagi", sementara data cache tetap tampil. Urutan ini diuji di `test/data/location/LocationTrackerTest.kt`.

### 14. Kenapa WorkManager, bukan AlarmManager atau Service?
WorkManager adalah API resmi untuk pekerjaan latar yang **harus tetap jalan** walau aplikasi ditutup atau perangkat di-restart:

- mendukung constraint, misalnya hanya saat ada jaringan (`NetworkType.CONNECTED`);
- mendukung backoff eksponensial saat gagal;
- menghormati Doze dan batasan baterai.

Alarm presisi tidak diperlukan karena peringatan polusi dan pengingat obat boleh bergeser beberapa menit. Penjadwalan ada di `worker/WorkScheduler.kt`.

### 15. Kenapa interval 12 jam, dan apa beda KEEP dengan UPDATE?
- **12 jam:** model CAMS global diperbarui sekitar 2× sehari, jadi lebih sering tidak memberi data baru dan hanya membuang baterai (`worker/WorkScheduler.kt:79`).
- **KEEP** untuk `air_quality_alert`: jadwal yang sudah berjalan tidak di-reset setiap aplikasi dibuka.
- **UPDATE** untuk `medication_reminder`: bila pengguna mengganti jam pengingat, jadwal langsung diganti (`worker/WorkScheduler.kt:52–59`).
- Pengingat obat periodik 24 jam dengan delay awal ke jam yang dipilih (`millisUntilNext`, `:84`).

## C. SPK Fuzzy Mamdani

### 16. Kenapa memakai Fuzzy Mamdani, bukan aturan crisp atau Sugeno?
- **Bukan crisp:** batas tegas seperti "PEF 79% = kuning, 80% = hijau" membuat hasil melompat. Fuzzy memberi transisi halus di daerah peralihan.
- **Bukan Sugeno:** aturan Mamdani berbentuk kalimat "JIKA … MAKA risiko TINGGI" yang bisa dibaca dan dijelaskan ke pengguna. Layar hasil menampilkan aturan yang aktif beserta α-nya. Sugeno butuh fungsi output yang biasanya dicari dari data, sedangkan data klinis tidak tersedia.
- Basis pengetahuan ada di `domain/fuzzy/AsthmaFuzzyKnowledgeBase.kt`.

### 17. Kenapa batas PM2.5 15 / 37,5 / 75?
Ketiganya titik resmi **WHO Air Quality Guidelines 2021** untuk PM2.5 rata-rata 24 jam:

| Titik WHO | Nilai | Dipakai sebagai |
|---|---|---|
| AQG (pedoman) | 15 µg/m³ | `BAIK` penuh sampai 15 |
| Interim Target 3 | 37,5 µg/m³ | Puncak `SEDANG` |
| Interim Target 1 | 75 µg/m³ | `BURUK` penuh mulai 75 |

Di antara titik-titik itu kurvanya tumpang tindih, sehingga perubahan risikonya bertahap (`AsthmaFuzzyKnowledgeBase.kt:31–38`).

Ambang notifikasi 37,5 juga diambil dari IT-3 (`PM25_ALERT_THRESHOLD`, `domain/evaluator/AsthmaRiskEvaluator.kt`).

### 18. Dari mana batas PEF dan skor kontrol?
- **PEF:** zona rencana aksi asma, ≥80% terbaik hijau, 50–79% kuning, <50% merah (`domain/model/ActionZone.kt:13`).
  - Di fuzzy, batas ini dibuat tumpang tindih: MERAH turun di 50–60, KUNING puncak 65, HIJAU naik di 70–80.
- **Kontrol:** 4 pertanyaan GINA 2025 untuk 4 minggu terakhir, dengan skor 0 / 1–2 / 3–4 menjadi terkontrol / sebagian / tidak terkontrol (`domain/model/AsthmaControlLevel.kt:14`).

### 19. Kenapa hanya 10 aturan, bukan 3 × 3 × 3 = 27?
Aturan disusun berprioritas klinis dan memakai variabel "bebas" (yang tidak disebut di aturan):

- **R10 (PEF MERAH → TINGGI):** PEF di zona merah langsung berarti risiko tinggi, apa pun nilai variabel lain.
- **R7 (TIDAK_TERKONTROL → TINGGI):** begitu juga kontrol yang buruk.
- **R8–R9:** zona kuning, dengan PM2.5 sebagai pemberat.
- **R4–R6:** kontrol sebagian, diperberat oleh PM2.5.
- **R1–R3:** kondisi terbaik.

Kesepuluh aturan sudah mencakup seluruh kombinasi kategori. Kombinasi yang tersisa dari 27 akan memberi kesimpulan yang sama, jadi hanya menambah redundansi dan mempersulit penjelasan. Lihat `AsthmaFuzzyKnowledgeBase.kt:49–90`.

### 20. Jelaskan perhitungan centroid dengan contoh.
**Input:** kontrol 1, PEF 75%, PM2.5 45 µg/m³ (`domain/fuzzy/MamdaniEngine.kt:36–76`).

1. **Fuzzifikasi:**
   - kontrol: SEBAGIAN = 1;
   - PEF: KUNING = 0,333, HIJAU = 0,5;
   - PM2.5: SEDANG = 0,8, BURUK = 0,2.
2. **Inferensi** (AND = min):
   - R5 = 0,8 → MENENGAH;
   - R6 = 0,2 → TINGGI;
   - R8 = 0,333 → MENENGAH;
   - R9 = 0,2 → TINGGI.
3. **Agregasi** (max): MENENGAH = 0,8, TINGGI = 0,2.
4. **Defuzzifikasi centroid diskrit:** z* = Σ z·μ(z) / Σ μ(z).
   - Dengan step 10, titik z = 40…100 punya μ = 0,5; 0,8; 0,5; 0,2; 0,2; 0,2; 0,2.
   - Σ z·μ = 158 dan Σ μ = 2,6, sehingga **z\* = 60,769**.
   - Dengan step 1 (yang dipakai aplikasi), hasilnya **58,658 → MENENGAH**.
5. Bila tidak ada aturan aktif, Σ μ = 0 dan hasilnya `null`, sehingga sistem beralih ke GINA.

### 21. Kenapa batas level risiko 35 dan 65, dan kenapa step 1?
- **35 dan 65** adalah titik potong kurva output:
  - RENDAH (turun 20→40) berpotongan dengan MENENGAH (naik 30→50) di z = 35;
  - MENENGAH (turun 50→70) berpotongan dengan TINGGI (naik 60→80) di z = 65.

  Di titik itulah keanggotaan dua kategori sama besar (`domain/model/RiskLevel.kt:13`).
- **Step 1:** sampling lebih rapat (101 titik) sehingga mendekati centroid kontinu. Step 10 hanya dipakai untuk verifikasi hitung tangan.

### 22. Bagaimana kalian yakin perhitungan fuzzy benar?
Dengan TDD: vektor uji dihitung manual lebih dulu, lalu dikunci dalam unit test dengan toleransi 0,01.

| Input (kontrol, PEF, PM2.5) | Hasil | Level |
|---|---|---|
| (1, 75, 45), step 10 | 60,769 | – |
| (1, 75, 45), step 1 | 58,658 | MENENGAH |
| (0, 95, 10) | 15,295 | RENDAH |
| (4, 40, 100) | 84,705 | TINGGI |
| (0, 95, 80) | 50,0 | MENENGAH |

- Lokasi test: `test/domain/fuzzy/MamdaniEngineTest.kt` dan `test/domain/evaluator/FuzzyExacerbationRiskEvaluatorTest.kt`.
- Total 124 unit test lulus (`./gradlew testDebugUnitTest`).

## D. Data udara, etika, dan hukum

### 23. Apa keterbatasan data kualitas udara (CAMS)?
1. **Resolusi kasar.** Model CAMS global memakai grid sekitar 0,4° (±45 km), jadi satu nilai mewakili satu wilayah luas, bukan jalan di depan rumah.
2. **Resolusi waktu.** Keluaran asli model berselang 3 jam dan disajikan per jam oleh Open-Meteo lewat interpolasi. Model diperbarui sekitar setiap 12 jam.
3. **Model, bukan sensor.** Nilainya prakiraan dan bisa meleset saat ada kejadian lokal seperti pembakaran sampah atau kemacetan.
4. **Dua angka bisa tampak bertentangan.** PM2.5 jam ini bisa rendah sementara AQI PM2.5 (berbasis rata-rata 24 jam) masih tinggi. Karena itu labelnya dibedakan:
   - "PM2.5 saat ini";
   - "AQI PM2.5 (rata-rata 24 jam)".

Keterbatasan ini ditulis di layar Udara (`air_quality_model_note`, `res/values/strings.xml:147`): "Model CAMS global ±45 km, diperbarui tiap 12 jam. Nilai adalah prakiraan model, bukan sensor lokal."

**Atribusi.** Lisensi Open-Meteo (CC BY 4.0, `https://open-meteo.com/en/licence`) mewajibkan kredit dan *tautan* ke Open-Meteo di setiap tempat datanya ditampilkan. Dokumentasi Air Quality API juga meminta atribusi yang jelas ke CAMS. Karena itu teksnya dibuat seragam:
- **Lengkap**, di layar Udara dan Profil (`air_quality_attribution`, `res/values/strings.xml:146`): "Data kualitas udara: Copernicus Atmosphere Monitoring Service (CAMS) via Open-Meteo.com, lisensi CC BY 4.0. Data diolah oleh Udarasa (maksimum harian & kategori AQI).".
- **Singkat**, di footer kartu Beranda (`air_quality_footer`, `:47`): "Prakiraan · CAMS via Open-Meteo · 13.00 WIB".

Kalimat kedua ("Data diolah…") memenuhi syarat CC BY 4.0 untuk menyebut bila data diubah: Udarasa menghitung maksimum PM2.5 harian untuk chip prakiraan dan memetakan US AQI ke 6 kategori.

Di kedua teks, "Open-Meteo" dan "CC BY 4.0" berupa tautan yang dapat diketuk (`linkedStringResource`, `ui/components/AirQualityCard.kt`).

### 24. Bagaimana aspek etika dan disclaimer medisnya?
- Aplikasi ini **alat bantu edukasi dan pemantauan mandiri**, bukan alat diagnosis.
- Setiap daftar rekomendasi diakhiri "Informasi ini bersifat edukatif dan bukan pengganti dokter." (`RECOMMENDATION_DISCLAIMER`, `domain/evaluator/AsthmaRiskEvaluator.kt:21`).
- Disclaimer juga tampil di layar hasil (`result_disclaimer`) dan di Profil → "Tentang & disclaimer".
- Rekomendasi bersifat umum, tidak menyebut dosis obat. Untuk zona merah, aplikasi selalu mengarahkan ke rencana aksi dan IGD.
- Hasil selalu transparan: metode, input, dan aturan aktif ditampilkan, sehingga pengguna tidak hanya menerima angka.

### 25. Bagaimana aplikasi melindungi data kesehatan pengguna? (UU PDP)
Riwayat gejala, PEF, obat, dan asesmen adalah data kesehatan, yang termasuk **data pribadi yang bersifat spesifik** menurut UU No. 27/2022 tentang Pelindungan Data Pribadi.

- **Tidak keluar dari perangkat.** Tidak ada server atau akun. Yang dikirim ke Open-Meteo hanya koordinat perkiraan, tanpa identitas.
- **Tidak ikut backup.** `allowBackup` tetap aktif, tetapi `udarasa.db` (beserta `-wal`, `-shm`, `-journal`) dan DataStore preferences (`files/datastore/`) dikecualikan dari **cloud backup dan transfer antarperangkat**:
  - `res/xml/data_extraction_rules.xml` untuk Android 12+;
  - `res/xml/backup_rules.xml` (`fullBackupContent`) untuk Android 8–11, karena minSdk 26.

  Alasannya juga ditulis sebagai komentar di kedua file. Akibatnya, saat pindah ponsel atau pasang ulang, riwayat tidak ikut pindah dan pengguna mulai dari onboarding. Itu disengaja demi privasi.
- **Minimisasi.** Hanya lokasi perkiraan (`ACCESS_COARSE_LOCATION`), tanpa lokasi latar belakang, nama lengkap, atau nomor identitas.
- **Persetujuan.** Izin lokasi dan notifikasi diminta eksplisit dengan penjelasan tujuannya (`ui/onboarding/OnboardingScreen.kt`).
- **Hak menghapus.** Asesmen bisa dihapus permanen di Riwayat (`deleteAssessment`).

Yang **belum** dan jujur diakui: belum ada tombol "hapus semua data" sekaligus. Saat ini pengguna bisa memakai "Hapus data" aplikasi di Pengaturan Android. Fitur ini rencana pengembangan berikutnya.
