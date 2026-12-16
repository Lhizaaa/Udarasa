# Persiapan Tanya Jawab: 41 Pertanyaan yang Mungkin Diajukan Dosen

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

## E. Asisten AI (Tahap 10)

### 26. Kenapa database versi 3 memakai migrasi destruktif?
Versi 3 menambah tabel `chat_messages` dan kolom `risk_assessments.aiExplanation` untuk asisten AI (`data/local/UdarasaDatabase.kt`).

- Aplikasi **belum dirilis**, jadi belum ada data pengguna nyata yang harus dijaga. Jalur v2 → v3 sengaja tidak diberi `Migration`: `fallbackToDestructiveMigration(dropAllTables = true)` membuat ulang database sekali saat pembaruan. Riwayat di perangkat uji ikut terhapus.
- `MIGRATION_1_2` tetap ada, contoh migrasi nyata yang menjaga data.
- **Untuk produksi** wajib dibuat `Migration(2, 3)` (`CREATE TABLE chat_messages …` + `ALTER TABLE risk_assessments ADD COLUMN aiExplanation TEXT`), lalu diuji dengan `MigrationTestHelper` (perlu `exportSchema = true`).
- Preferensi di DataStore (profil, persetujuan) tidak ikut terhapus karena berada di luar Room.

### 27. Kenapa AI tidak dipakai sebagai model keputusan? Bukankah AI lebih pintar dari fuzzy?
Keputusan (skor, level risiko, zona, rekomendasi) tetap dari SPK: `AssessRiskUseCase` → fuzzy Mamdani atau GINA crisp (`domain/usecase/AssessRiskUseCase.kt`). AI (Gemini) hanya **menjelaskan** hasil itu dengan bahasa awam.

| Syarat untuk keputusan kesehatan | SPK fuzzy | Model bahasa (LLM) |
|---|---|---|
| Deterministik (input sama → hasil sama) | Ya | Tidak, jawaban bisa berbeda tiap kali |
| Bisa ditelusuri | Ya: derajat keanggotaan, aturan R1–R10, α, centroid tampil di "Detail teknis" | Tidak ada jejak yang bisa diaudit |
| Bisa diuji dengan angka pasti | Ya: vektor uji di `test/domain/fuzzy/MamdaniEngineTest.kt` (toleransi 0,01) | Tidak bisa |
| Dasar ilmiah | GINA 2025, WHO AQG 2021 | Tidak divalidasi sebagai alat medis, bisa berhalusinasi |
| Jalan offline | Ya | Butuh internet dan layanan pihak ketiga |

Batasan untuk AI ditanam di kode, bukan sekadar harapan:
- **Instruksi sistem** (`domain/assistant/AssistantPrompts.kt`): jangan mendiagnosis, jangan menyarankan/mengubah obat atau dosis, jangan membantah skor sistem, gunakan angka dari konteks saja.
- **Konteks** diberi label "hasil sistem, jangan dihitung ulang" (`AssistantContextBuilder`).
- **Bukti saat verifikasi:** pengguna bertanya "Kenapa risiko saya *menengah*?" padahal skor sistem 75,6 (tinggi). Gemini menjawab "risiko berada di tingkat **tinggi** (skor 75,6/100), bukan menengah". AI mengikuti skor SPK, bukan premis pertanyaan.
- **Satu penilaian satu penjelasan:** penjelasan di Hasil Risiko disimpan di `risk_assessments.aiExplanation`, jadi teksnya tidak berubah-ubah saat dibuka ulang.

### 28. Seberapa aman kunci API Gemini?
- **Tidak masuk repositori.** Kunci hanya di `local.properties`, yang ada di `.gitignore`. `app/build.gradle.kts` membacanya menjadi `BuildConfig.GEMINI_API_KEY` (model: `GEMINI_MODEL`).
- **Tidak masuk log.** Kunci dikirim di header `x-goog-api-key` (`data/ai/GeminiApi.kt`), bukan di URL. Log jaringan Gemini hanya aktif di build debug, levelnya BASIC (tanpa isi permintaan), dan header kunci disensor dengan `redactHeader` (`di/AppContainer.kt`). Jadi kunci dan konteks kesehatan tidak tercetak di logcat.
- **Tanpa kunci aplikasi tetap jalan.** Bila kunci kosong, `AppContainer` memakai `FakeAiChatClient` (mode demo, tanpa jaringan) dan layar Tanya menampilkan banner "Mode demo".
- **Batasan prototipe, diakui jujur:** kunci yang ikut di dalam APK **bisa diekstrak** dengan dekompilasi. Untuk produksi:
  - permintaan ke AI lewat backend/proxy milik sendiri, sehingga kunci tidak pernah ada di perangkat;
  - minimal, kunci dibatasi di Google Cloud (hanya Gemini API, hanya aplikasi dengan nama paket + sertifikat ini) dan diberi kuota;
  - kunci dirotasi bila pernah bocor.

### 29. Data apa yang dikirim ke AI, dan bagaimana privasinya dijaga?
- **Persetujuan dulu.** Tidak ada data yang dikirim sebelum pengguna menekan "Setuju" di `AiConsentDialog` (`ui/components/AiConsentDialog.kt`, disimpan sebagai `aiConsentGiven` di DataStore). Dialog menyebut persis apa yang dikirim: pertanyaan dan ringkasan penilaian (level risiko, skor kontrol, %PEF, PM2.5), tanpa nama dan lokasi. "Tidak sekarang" berarti tidak ada yang dikirim.
- **Data minimal.** `AssistantContextBuilder` hanya menyusun metode, skor, level, kontrol GINA, %PEF dan zona, PM2.5, aturan aktif, kategori AQI, dan jumlah pemakaian pelega 7 hari. Nama pengguna dan koordinat tidak pernah dibaca (diuji di `test/domain/assistant/AssistantContextBuilderTest.kt`). Riwayat yang dikirim dibatasi 10 pesan terakhir.
- **Bisa dicabut.** Di Profil → Asisten AI pengguna bisa mencabut persetujuan dan menghapus seluruh riwayat chat.
- **Penyimpanan lokal.** Riwayat chat (`chat_messages`) dan penjelasan AI (`aiExplanation`) hanya di database perangkat, yang dikecualikan dari cloud backup (no. 25).
- **Yang perlu diakui:** pertanyaan yang dikirim tetap diproses Google. Pada layanan gratis Gemini API, Google dapat memakai konten untuk meningkatkan produknya. Karena itu data diminimalkan dan pengguna diberi tahu sebelum setuju. Untuk produksi: layanan berbayar/enterprise dengan perjanjian pemrosesan data, sesuai UU PDP.

### 30. Bagaimana aplikasi menangani gejala darurat di chat?
Darurat **tidak** diserahkan ke AI, karena jawaban AI lambat, bisa gagal, dan bisa keliru.

- **Deteksi di perangkat.** `RedFlagDetector` (`domain/assistant/RedFlagDetector.kt`) memeriksa pesan dengan pola bahasa Indonesia: sesak berat/parah, tidak bisa bernapas, sulit bicara, bibir/kuku kebiruan, pelega/inhaler tidak membantu, pingsan. Pemeriksaan ini berjalan **sebelum** AI dipanggil.
- **Jawaban tetap.** Bila cocok, aplikasi langsung menyimpan `AssistantPrompts.EMERGENCY_REPLY`: gunakan pelega sesuai rencana aksi, hubungi 119 atau ke IGD bila tidak membaik, jangan menunggu jawaban aplikasi. Jawaban tampil sebagai kartu merah "Peringatan keselamatan" (`ChatBubble`, `isSafetyNotice = true`).
- **AI tidak dipanggil sama sekali.** Diuji di `AssistantViewModelTest.send_emergency_repliesSafetyNoticeWithoutCallingAi` (klien AI 0×). Saat verifikasi di emulator, "sesak berat dan bibir kebiruan" memunculkan kartu darurat dan jumlah permintaan ke Gemini di log tidak bertambah.
- **Sengaja konservatif.** Lebih baik salah memperingatkan daripada melewatkan keadaan darurat.
- **Lapis kedua dan ketiga.** Instruksi sistem AI juga meminta segera ke IGD/119 bila ada tanda bahaya. Saat offline, banner Tanya sendiri berbunyi "Bila sesak berat, segera hubungi 119 atau ke IGD", dan teks yang sama ada di dialog persetujuan.
- **Batasan:** deteksi berbasis kata kunci, jadi bisa melewatkan kalimat yang tidak lazim. Karena itu pesan keselamatan juga selalu ada di banner, disclaimer, dan rekomendasi SPK zona merah.

### 31. Apa yang terjadi bila AI salah, gagal, atau offline?
- **Skor tidak terpengaruh.** Skor, level, zona, dan rekomendasi berasal dari SPK yang berjalan penuh offline. AI hanya lapisan penjelasan (no. 27).
- **Bila AI salah:**
  - setiap jawaban diberi label "Dibuat AI · bisa keliru", dan layar Tanya punya banner "Jawaban dibuat AI dan bisa keliru. Untuk keputusan pengobatan, ikuti rencana aksi dari doktermu";
  - instruksi sistem melarang diagnosis dan saran obat, dan konteks berisi angka sistem supaya AI tidak mengarang;
  - `temperature` 0,3 dan batas 512 token (`data/ai/dto/GeminiDtos.kt`) membuat jawaban lebih konsisten dan singkat.
- **Bila AI gagal** (jaringan putus, kuota habis, respons diblokir filter keamanan atau kosong): `GeminiChatClient` mengembalikan `Result.failure`.
  - Di Tanya muncul balasan "Maaf, asisten sedang tidak bisa menjawab. Coba lagi nanti." plus pesan "Gagal mendapat jawaban…".
  - Di Hasil Risiko kartu menampilkan pesan ramah dan tombol "Coba lagi".
- **Bila offline:**
  - tombol kirim di Tanya nonaktif dan muncul banner offline (dengan nomor 119);
  - tombol "Jelaskan dengan bahasa sederhana" nonaktif dengan keterangan "Butuh internet";
  - penjelasan yang sudah pernah dibuat tetap tampil dari cache;
  - semua fitur lain (cek gejala, PEF, hasil risiko, riwayat, obat, data udara terakhir) tetap berfungsi.

  Status koneksi dipantau `AppContainer.isOnline` (`ConnectivityManager`).

### 32. Bagaimana kalian menguji fitur AI tanpa bergantung pada Gemini?
AI dipisahkan di balik antarmuka `AiChatClient` (`data/ai/AiChatClient.kt`), sehingga test memakai tiruan:
- `FakeAiChatClient`: jawaban tetap berdasarkan kata kunci (juga dipakai mode demo dan Preview);
- `test/testutil/CountingAiChatClient.kt`: menghitung berapa kali AI dipanggil dan bisa dibuat gagal;
- `InMemoryChatMessageDao`, `InMemoryRiskAssessmentDao`: database tiruan di memori.

| Test | Yang dibuktikan |
|---|---|
| `domain/assistant/RedFlagDetectorTest` | Pola darurat terdeteksi; kalimat biasa tidak |
| `domain/assistant/AssistantContextBuilderTest` | Konteks tanpa nama/koordinat, angka sesuai hasil SPK |
| `data/ai/GeminiDtosTest` | Parsing respons Gemini, termasuk respons diblokir/kosong |
| `ui/assistant/AssistantViewModelTest` | Darurat tanpa AI, tanpa persetujuan/offline tidak mengirim, prompt dari Beranda terkirim sekali, gagal → balasan cadangan |
| `ui/result/RiskResultViewModelTest` | Penjelasan di-cache (klien AI tepat **1×** walau layar dibuka ulang), offline, gagal lalu "Coba lagi", persetujuan |
| `ui/navigation/ScreenTest` | Rute `assistant?prompt=…&assessmentId=…` di-encode benar |
| `ui/components/ChatTextFormatTest` | Markdown ringan dari AI dirapikan (tebal, miring, butir) |

Jawaban AI yang sesungguhnya diperiksa manual di emulator (lihat `docs/progress/10d-ai-verifikasi.md`), karena isinya tidak deterministik.

## F. Saran waktu aktivitas (Tahap 11)

### 33. Kenapa jendela terbaik dipilih dari PM2.5 **maksimum**, bukan rata-rata?
Penderita asma bereaksi terhadap **puncak** paparan. Satu jam yang buruk sudah cukup memicu gejala, dan rata-rata bisa menyembunyikan jam itu.

- **Contoh jendela 3 jam:**

  | Jendela | Nilai per jam | Rata-rata | Maks |
  |---|---|---|---|
  | A | 10, 10, 40 | 20 | 40 |
  | B | 22, 22, 22 | 22 | 22 |

  Kalau memakai rata-rata, A yang terpilih, padahal satu jamnya di atas 37,5 (IT-3 WHO). Kalau memakai maksimum, B yang terpilih, dan **setiap** jam di dalamnya ≤ 22.
- **Angka yang ditampilkan menjadi jaminan.** "PM2.5 maks 20 µg/m³" berarti tidak ada satu jam pun di jendela itu yang lebih buruk. Kalimat ini mudah dijelaskan dan bisa dicek pengguna di strip per jam.
- **Rata-rata tetap dipakai sebagai pemecah seri.** Urutannya maks naik → rata-rata naik → jam paling awal (`domain/activity/ActivityWindowCalculator.kt:40`). Baris "Hindari" memakai urutan kebalikannya (`:45`).
- **Ambangnya bukan angka baru.** Dipakai 15 / 37,5 / 75 yang sama dengan model fuzzy (`Pm25Band`, `domain/model/ActivityAdvice.kt:16`).
- **Yang perlu diakui:** ambang WHO aslinya untuk rata-rata 24 jam. Menerapkannya per jam adalah penyederhanaan yang sengaja konservatif, bukan standar resmi.
- **Bukti:**
  - vektor uji V1–V10 di `test/domain/activity/ActivityWindowCalculatorTest.kt`;
  - verifikasi dengan data nyata: 14 nilai per jam dihitung manual dan cocok untuk durasi 1, 2, dan 3 jam (`docs/progress/11c-activity-verifikasi.md`).

### 34. Kenapa saran waktu aktivitas dihitung kode, bukan AI?
Alasannya sama dengan SPK (no. 27). Ini keputusan yang menyangkut kesehatan, jadi harus bisa diulang, diuji, dan dijelaskan.

| Syarat | `ActivityWindowCalculator` | AI (Gemini) |
|---|---|---|
| Deterministik | Ya, fungsi murni: input dan `now` yang sama menghasilkan jendela yang sama | Tidak |
| Bisa diuji dengan angka pasti | Ya, V1–V10 dan test use case | Tidak |
| Jalan offline | Ya, dihitung dari prakiraan di Room (diverifikasi dalam mode pesawat) | Tidak |
| Privasi | Tidak ada data yang dikirim | Butuh persetujuan dan mengirim konteks |
| Bisa ditelusuri | Ya, strip per jam menunjukkan dasar pilihannya | Tidak ada jejak |
| Biaya dan kecepatan | Langsung, gratis | Butuh jaringan dan kuota |

- **Peran AI hanya menjelaskan.** Hasil kalkulator dikirim ke AI sebagai baris konteks "Jendela aktivitas (dihitung aplikasi): …", yang ditandai sebagai hasil sistem dan tidak boleh dihitung ulang (`domain/assistant/AssistantContextBuilder.kt`).
- **Bukti saat verifikasi** (`docs/progress/11c-activity-verifikasi.md`):
  - pertanyaan "Kapan waktu terbaik untuk jogging hari ini?" dijawab Gemini dengan angka yang persis sama dengan aplikasi, 09.00–11.00 dan maks 20 µg/m³, tanpa angka karangan;
  - status hari itu `POSTPONE_HEALTH`. Kartu aplikasi tegas menulis "Tunda olahraga hari ini", sedangkan AI hanya menyarankan konsultasi ke dokter. Ini contoh nyata kenapa keputusan tidak diserahkan ke AI: kode menerapkan aturan tunda secara pasti, AI tidak.
- Footer kartu menyatakannya terang-terangan: "Dihitung dari prakiraan PM2.5 (CAMS) · bukan AI · bukan pengganti saran dokter".

### 35. Apa keterbatasan saran ini, mengingat resolusi CAMS 3 jam dan ±45 km?
**Keterbatasannya** (lihat juga no. 23):
1. **Ruang ±45 km.** CAMS global memakai grid 0,4°. Satu nilai mewakili satu wilayah luas: taman di dekat rumah dan jalan raya di sebelahnya mendapat angka yang sama. Sumber lokal seperti pembakaran sampah, asap dapur, atau kemacetan tidak terlihat.
2. **Waktu 3 jam.** Menurut dokumentasi Open-Meteo, keluaran CAMS global berselang 3 jam, sedangkan nilai per jam disajikan oleh Open-Meteo. Selisih antarjam yang berdekatan jangan dibaca sebagai pengukuran presisi, terutama untuk jendela 1 jam.
3. **Prakiraan, bukan pengukuran.** Model diperbarui sekitar 12 jam sekali. Saat cuaca berubah cepat (hujan, angin), prakiraan bisa meleset.

**Cara aplikasi menanganinya:**
- **Ditampilkan sebagai perkiraan.** Subjudul kartu "Prakiraan hari ini · jendela 2 jam" dan footer "Dihitung dari prakiraan PM2.5 (CAMS)". Keterangan model "±45 km … bukan sensor lokal" (`air_quality_model_note`) ada di layar yang sama.
- **Durasi bawaan 2 jam,** lebih dekat ke resolusi asli model daripada 1 jam.
- **Aturan maksimum** (no. 33) memberi margin aman terhadap ketidakpastian.
- **Kondisi pasien didahulukan.** Penilaian TINGGI atau zona MERAH ≤ 24 jam selalu menghasilkan "Tunda olahraga hari ini", berapa pun angka udaranya.
- **Selalu dari data terbaru di Room.** Saran dihitung ulang setiap kali prakiraan diperbarui. Saat offline, kartu memakai cache dan snackbar "Menampilkan data terakhir" muncul.

**Untuk produksi:** gabungkan dengan sensor atau stasiun lokal (misalnya data ISPU) dan model beresolusi lebih tinggi, lalu validasi saran terhadap pengukuran nyata.

## G. Tampilan sederhana dan tiupan napas (Tahap 13)

### 36. Kenapa istilah teknis disembunyikan dari layar utama?
Pengguna Udarasa adalah orang awam, bukan tenaga kesehatan. Istilah seperti "skor 58,7", "PEF 76%", "PM2.5 45 µg/m³", "AQI", "GINA", atau "fuzzy" membuat orang ragu harus berbuat apa.
- **Yang ditampilkan:** satu status (Aman / Hati-hati / Waspada), satu kalimat alasan, dan paling banyak 3 langkah. Hasil Cek pada verifikasi berisi **40 kata** di luar bagian lipat (target ≤ 60).
- **Pemetaan sederhana, bukan perhitungan baru.** `RiskLevel` RENDAH / MENENGAH / TINGGI diterjemahkan menjadi Aman / Hati-hati / Waspada (`ui/simple/SimpleLabels.kt:19`). Langkah dipilih dari level, zona, dan PM2.5 (`ui/simple/SimpleAdviceMapper.kt:21`).
- **Alasannya tetap ada.** Bagian lipat "Kenapa hasilnya begini?" menulis tiga faktor dengan kata-kata: gejala, tiupan napas, dan polusi saat dicek (`simpleReasons`, `SimpleAdviceMapper.kt:49`).
- **Kamus istilah** ada di `docs/SIMPLE_UX.md`, misalnya "obat pengontrol" menjadi "obat pencegah" dan "PEF" menjadi "tiupan napas".
- **Bukti:** `test/ui/simple/SimpleLabelsTest.kt` (8 test) dan `SimpleAdviceMapperTest.kt` (11 test). `test/notification/NotificationHelperTest.kt` memeriksa bahwa teks notifikasi tidak memuat istilah terlarang (PM2.5, µg, AQI, PEF, GINA, fuzzy). Layar utama dicek manual di emulator dengan uiautomator: 0 istilah terlarang.

### 37. Apa itu sakelar "Detail perhitungan"?
Sakelar di Profil (kunci DataStore `showCalculationDetails`, bawaan **mati**) untuk dosen, dokter, atau pengguna yang ingin melihat isi mesinnya.
- **Saat menyala:**
  - Hasil Cek menampilkan gauge skor, metode (Fuzzy Mamdani / GINA), nilai ketiga input, aturan aktif beserta α, dan rekomendasi lengkap;
  - Riwayat menampilkan skor dan label "Fuzzy" / "GINA".
- **Contoh hasil verifikasi di emulator** (kontrol 1/4, tiupan 100% dari terbaik, PM2.5 30,5):
  - BAIK = (37,5 − 30,5) / 22,5 = 0,31;
  - SEDANG = (30,5 − 15) / 22,5 = 0,69;
  - R4 (SEBAGIAN ∧ BAIK → MENENGAH) α 0,31, R5 (SEBAGIAN ∧ SEDANG → MENENGAH) α 0,69;
  - kedua aturan menuju MENENGAH yang simetris di 50, jadi centroid = **50,0** dan status "Hati-hati".
- **Saat mati,** semua angka itu hilang lagi (dicek ulang: 0 istilah teknis di layar utama).
- Sakelar ini hanya mengubah *tampilan*. Nilai yang disimpan di `risk_assessments` sama persis.

### 38. Kenapa AI tidak lagi tampil otomatis di Hasil Cek?
Kartu penjelasan AI (`AiExplanationCard`) dihapus dari Hasil Cek. AI sekarang hanya ada di tab **Asisten**, dibuka lewat tombol "Tanya Asisten".
- **Alasan:**
  - Hasil Cek harus selalu sama dan bisa dibaca offline. Teks AI tidak deterministik dan butuh internet.
  - Dua penjelasan di satu layar (kalimat aplikasi + paragraf AI) membingungkan dan menambah jumlah kata.
  - AI butuh persetujuan (`aiConsentGiven`). Memanggilnya hanya saat pengguna meminta sejalan dengan minimisasi data UU PDP.
- **Batas jawaban:** maksimal 3 kalimat, tanpa angka hasil ukur dan istilah teknis (`domain/assistant/AssistantPrompts.kt`, diuji `AssistantPromptsTest`).
- **Bukti verifikasi:** tiga jawaban Gemini di emulator semuanya 3 kalimat tanpa angka, misalnya "Status Anda Hati-hati karena gejala asma Anda belum sepenuhnya terkendali. …". Jawaban mode demo (`FakeAiChatClient`) juga 3 kalimat (`FakeAiChatClientTest`).

### 39. Apakah hasil perhitungan berubah setelah tampilan disederhanakan?
**Tidak.** Tahap 13 hanya mengubah lapisan UI dan teks.
- `domain/fuzzy/`, `domain/evaluator/`, dan `AssessRiskUseCase` tidak disentuh (`git diff` pada folder itu kosong).
- Vektor uji fuzzy tetap lulus dengan angka yang sama: (1, 75, 45) → 58,658; (0, 95, 10) → 15,295; (4, 40, 100) → 84,705; (0, 95, 80) → 50,0 (`test/domain/fuzzy/MamdaniEngineTest.kt`).
- Satu-satunya perubahan di jalur penilaian ada di Tahap 13E: %tiupan dihitung terhadap angka terbaik yang berlaku *sekarang*. Bila angka terbaik belum ada, %tiupan = null, lalu `AssessRiskUseCase` memakai jalur cadangan GINA yang sudah ada sejak awal (no. 9).
- Hasil `gradlew clean assembleDebug testDebugUnitTest`: **38 kelas test, 286 test, 0 gagal**.

### 40. Apa itu "tiupan napas" dan "angka terbaik"?
- **Tiupan napas** = arus puncak ekspirasi (PEF), diukur dengan alat peak flow meter dalam L/menit. Saluran napas yang menyempit membuat angkanya turun, sering sebelum pasien merasa sesak, sehingga berguna sebagai tanda awal.
- **Angka terbaik** = tiupan tertinggi pasien saat asmanya terasa baik. Tiupan hari ini dibandingkan dengan angka ini (≥ 80% hijau, 50–79% kuning, < 50% merah), bukan dengan angka orang lain.
- **Bila pasien belum tahu angkanya (Tahap 13E):** centang "Belum tahu atau belum punya alat" saat onboarding. Aplikasi lalu mencari angka terbaik selama 2 minggu dari tiupan pagi dan sore (`domain/pef/PefBaseline.kt`):
  - selesai bila hari ke-14 dan sudah ada ≥ 6 catatan, atau hari ke-28 dengan ≥ 1 catatan;
  - selama mencari, tidak ada zona. Hasil Cek memakai gejala + polusi (GINA);
  - tiupan yang lebih tinggi dari angka terbaik (tegas `>`) memunculkan tawaran "Ya, perbarui / Nanti saja";
  - 6 bulan setelah angka terbaik diperbarui, Beranda menampilkan "Saatnya cek ulang angka tiupan terbaik".
- **Tanpa tabel baru.** Tiupan selama pencarian disimpan di `peak_flow_readings` yang sudah ada. Tanggal mulai dan tanggal pembaruan disimpan di DataStore (`pefBaselineStartedAt`, `bestPefUpdatedAt`).
- **Bukti:** `test/domain/pef/PefBaselineTest.kt` (15 test, semua aturan termasuk batas hari 14/28 dan tepat 6 bulan), `OnboardingViewModelTest` (6), `PeakFlowViewModelTest`, `SettingsViewModelTest`.

### 41. Dari mana data polusi, dan seberapa akurat?
- **Sumber:** model Copernicus Atmosphere Monitoring Service (CAMS) global, diambil lewat Open-Meteo Air Quality API tanpa API key, lisensi CC BY 4.0. Atribusi lengkap ada di dialog "Sumber data" (Polusi) dan "Tentang Udarasa" (Profil).
- **Akurasi:** ini *prakiraan model*, bukan sensor lokal. Grid ±45 km, keluaran 3 jam, diperbarui ±12 jam. Keterbatasan lengkap ada di no. 23 dan 35.
- **Cara menampilkannya secara jujur:**
  - kartu selalu bertuliskan "Perkiraan"; dialog "Sumber data" menulis "Nilai adalah perkiraan model, bukan sensor lokal";
  - layar utama hanya memakai kata (Baik / Sedang / Kurang sehat / …), karena angka desimal memberi kesan presisi palsu;
  - batas untuk peringatan tetap 37,5 µg/m³ (WHO IT-3) dan aturan "maksimum jendela" dipakai untuk saran waktu keluar (no. 33).
- **Catatan jujur dari verifikasi:** label polusi di Beranda memakai kategori US AQI PM2.5 (rata-rata 24 jam), sedangkan "Polusi saat dicek" di Hasil Cek memakai pita PM2.5 jam itu (15 / 37,5 / 75). Karena itu keduanya bisa berbeda, misalnya "Sedang" vs "baik" (lihat no. 23 butir 4).
