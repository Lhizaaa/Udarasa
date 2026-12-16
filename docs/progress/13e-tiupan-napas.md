# Tahap 13E: Tiupan napas fleksibel

Tanggal: Rabu, 16 Desember 2026.

Acuan:
- `docs/SIMPLE_UX.md` §Tiupan napas fleksibel (Tahap 13E);
- Figma S02b (90:1301), S06b (90:1362), S06c (90:1441), S06d (90:1522), S10 (75:1458).

Masalah yang diselesaikan: tidak semua pasien punya alat peak flow atau tahu angka terbaiknya. Selain itu, angka terbaik yang diisi saat asma sedang buruk terlalu rendah. Sekarang angka terbaik boleh dikosongkan. Udarasa membantu mencarinya selama 2 minggu, menawarkan pembaruan bila ada tiupan yang lebih tinggi, dan mengingatkan cek ulang setiap 6 bulan.

## Build dan test
- `gradlew.bat assembleDebug testDebugUnitTest`: **BUILD SUCCESSFUL**.
  - **286 test, 0 gagal, 0 error** (13D: 248).
- Domain fuzzy, evaluator, use case, dan test vektornya **tidak diubah**. `git status` tidak menunjukkan berkas di `domain/fuzzy`, `domain/evaluator`, atau `domain/usecase`.
- Tidak ada tabel, kolom, atau migrasi Room baru. Versi DB tetap 3.

## Keputusan
| Hal | Dipilih | Alasan |
|---|---|---|
| Menyimpan tiupan selama mencari | `savePeakFlow(value, personalBestLpm = max(bestSoFar, value))` | Kolom `personalBestLpm` wajib diisi dan harus > 0. Dengan cara ini tidak perlu migrasi. `percentOfBest` yang tersimpan tidak dipakai selama mencari. |
| %PEF untuk penilaian | Dihitung ulang terhadap angka terbaik **saat ini** di `SymptomCheckViewModel`: `valueLpm × 100 / personalBestPef`. Bila angka terbaik `null`, hasilnya `null` | Bila `personalBestPef == null`, `AssessRiskUseCase` otomatis memakai jalur cadangan GINA yang sudah ada. Setelah "Ya, perbarui" atau setelah pencarian selesai, %PEF langsung konsisten. |
| Grafik 7 hari (mode biasa) | `toLastSevenDays(today, zone, currentBest)`: persen dihitung terhadap angka terbaik saat ini | Alasannya sama: bacaan dari masa pencarian tidak tampil "100%" palsu. |
| Hitungan hari | Per tanggal kalender lokal. Hari mulai = hari 1 | Sesuai cara pengguna memahami "pagi dan sore selama 2 minggu". |
| Kapan pencarian diselesaikan | Di `PeakFlowViewModel`: saat layar dibuka (`init`) dan setelah setiap simpan | Tanpa worker baru. Kasus "hari 28 tanpa tiupan baru" tertangani saat layar dibuka. |
| Pagi/sore | Pagi = sebelum 12.00. Teks: "Pagi ✓"/"Pagi —", "Sore ✓"/"Sore nanti" | Mengikuti S06b. Pembaca layar mendengar "Pagi sudah dicatat, sore belum dicatat". |
| Ubah angka terbaik di Profil | Dialog sendiri, dibuka dari baris "Angka tiupan terbaik": ubah manual atau "Cari ulang (2 minggu)". Dialog "Ubah profil" kini hanya untuk nama | Sesuai S10 (kartu profil: "Ubah" untuk nama; baris tersendiri untuk tiupan). Dengan begitu tidak ada dua tempat untuk mengedit angka yang sama. |
| Pengguna lama (angka terbaik ada, `bestPefUpdatedAt` kosong) | `recheckDue = false`. Profil menampilkan "{n} L/menit" tanpa "cek ulang" | Tanggal mulai terisi saat angka terbaik diubah berikutnya. Tidak ada migrasi DataStore. |
| Pengingat cek ulang | `PefBaseline.recheckDue`: hari ini ≥ tanggal pembaruan + 6 bulan (tepat 6 bulan dihitung jatuh tempo) | Kartu kecil di Beranda, tanpa worker. |

## Yang diubah
### Data & domain
- **`UserPreferences`**: `pefBaselineStartedAt: Long?`, `bestPefUpdatedAt: Long?`, dan properti `isSearchingBestPef`. `personalBestPef` sudah nullable sebelumnya.
- **`UserPreferencesRepository`**: kunci `pef_baseline_started_at` dan `best_pef_updated_at`.
  - `setPersonalBestPef(valueLpm, updatedAt)` mengisi angka terbaik, mengisi tanggal, dan menghapus tanggal mulai pencarian.
  - `startPefBaselineSearch(startedAt)` menghapus angka terbaik dan tanggalnya, lalu mengisi tanggal mulai.
  - Kedua fungsi atomik (satu `edit`).
- **`domain/pef/PefBaseline.kt`** (object, fungsi murni):
  - `dayIndex`/`rawDayIndex`, `readingsSince`, `bestSoFar`;
  - `isComplete`: hari ≥ 14 ∧ ≥ 6 catatan, atau hari ≥ 28 ∧ ≥ 1 catatan;
  - `isNewBest` (`>`, bukan `≥`), `recheckDate`, `recheckDue`, `isMorning`.
- **`SymptomCheckViewModel`**: %PEF dihitung dari angka terbaik saat ini. `peakFlowId` tetap disimpan sebagai relasi.

### UI
- **Onboarding (S02b)**:
  - centang "Belum tahu atau belum punya alat". Bila dicentang, kolom nonaktif berisi "—" dan kotak info muncul;
  - tautan "Apa itu tiupan napas?";
  - Simpan: `startPefBaselineSearch(now)`, atau `setPersonalBestPef(n, now)` bila angka diisi.
  - `UdarasaTextField` mendapat parameter `enabled`.
- **Ukur Tiupan Napas**:
  - judul kartu "Hasil tiupan napas pagi ini" atau "sore ini";
  - tautan "Apa itu tiupan napas?" menggantikan baris bantuan lama yang bisa dibuka-tutup.
  - Mode mencari (S06b):
    - status "Tercatat · pagi ini";
    - kartu "Mencari angka terbaik Anda" dengan bilah progres, "Hari d dari 14", pagi/sore, dan pill "Angka terbaik sementara";
    - grafik "Catatan n hari" (hanya hari yang punya catatan, batang primary, tanpa zona);
    - tanpa zona, kartu "Posisi Anda", atau grafik 7 hari.
  - Setelah simpan dengan tiupan > angka terbaik: `ModalBottomSheet` "Tiupan tertinggi Anda sejauh ini" (S06c).
  - Snackbar "Angka terbaik Anda: n L/menit" muncul setelah pencarian selesai atau setelah "Ya, perbarui".
- **`ui/components/PefInfoSheet.kt`**: `PefInfoLink` dan `PefInfoSheet` (S06d) berisi 4 poin bernomor, catatan, dan tombol "Mengerti". Dipakai di Onboarding dan Ukur Tiupan Napas.
- **Profil (S10)**:
  - teks baris: "500 L/menit · cek ulang Jun 2027" atau "Sedang dicari · hari d dari 14";
  - dialog angka terbaik: ubah manual dengan validasi 50–900, atau "Cari ulang (2 minggu)".
- **Beranda**: kartu "Saatnya cek ulang angka tiupan terbaik ›" membuka Profil bila `pefRecheckDue`.
- Semua teks baru ada di `strings.xml`. String bantuan lama `peak_flow_help_*` dan `peak_flow_input_label` dihapus karena tidak dipakai lagi.

## Test
- **Baru** `domain/pef/PefBaselineTest` (15):
  - hari 1, 14, dan 15 (tampilan dibatasi 14);
  - hari 14 dengan 6 catatan dibanding 5 catatan; hari 13;
  - hari 27/28 dengan 1 catatan; hari 28 dengan 0 catatan;
  - `bestSoFar` mengabaikan catatan sebelum mulai;
  - `isNewBest` memakai `>` dan bernilai salah bila angka terbaik `null`;
  - `recheckDue` sehari sebelum, tepat 6 bulan, dan `null`; `isMorning`.
- **Baru** `ui/onboarding/OnboardingViewModelTest` (6):
  - "belum tahu" → angka terbaik `null` dan tanggal mulai = clock;
  - nilai tidak valid diabaikan saat dicentang;
  - PEF tidak valid → pesan error;
  - PEF valid → angka terbaik dan tanggal pembaruan tersimpan;
  - nama kosong → pesan error;
  - mencentang menghapus pesan error.
- `PeakFlowViewModelTest` (+8):
  - mode mencari menyimpan dengan nilai maksimum berjalan; progres pagi/sore;
  - selesai di hari 14 dengan 6 catatan; berlanjut bila catatan kurang;
  - selesai saat layar dibuka di hari 28;
  - tawaran angka terbaik baru: diterima, ditolak, dan tidak muncul bila nilainya sama;
  - `toLastSevenDays` memakai angka terbaik saat ini.
- `SettingsViewModelTest`:
  - test dialog profil disesuaikan (nama saja);
  - baru: tanggal cek ulang +6 bulan; hari pencarian; ubah manual (tidak valid dan valid); cari ulang.
- `SymptomCheckViewModelTest`:
  - `setUp` mengisi angka terbaik 500 di DataStore (sebelumnya %PEF diambil dari baris yang tersimpan);
  - baru: mode mencari → GINA dengan `pefPercent = null`; %PEF dihitung terhadap angka terbaik saat ini.
- `UserPreferencesRepositoryTest` (+2): `startPefBaselineSearch` dan `setPersonalBestPef` mengubah tiga kunci secara konsisten.

## Verifikasi emulator (16 Des 2026)
Emulator Medium_Phone_3 (API 36), font 1,0 dan 1,3, mode terang dan gelap. Tangkapan layar ada di `docs/screens/simple/`.

| Langkah | Hasil |
|---|---|
| 1. Alur awam Beranda → Cek Gejala → Hasil Cek | Lulus. "Hati-hati" + 3 langkah, **40 kata** di luar bagian lipat (target ≤ 60). Bagian "Kenapa hasilnya begini?" sesuai S05a. Istilah terlarang di layar utama: 0, kecuali "Dibantu AI" (Asisten) dan "Izin Asisten AI" (Profil) |
| 2. Tanya Asisten (Gemini, 3 kali) | Lulus. Ketiga jawaban 3 kalimat, tanpa angka atau istilah teknis. Mode demo diperiksa lewat kode dan `FakeAiChatClientTest`, tidak di emulator (kunci di `local.properties` tidak diubah) |
| 3. Detail perhitungan | Lulus. Skor **50,0**, R5 α 0,69, R4 α 0,31 (kontrol 1, tiupan 100%, PM2.5 30,5). Dimatikan → hilang |
| 4. Polusi | Lulus. Kartu utama, waktu aman keluar, dan perkiraan 5 hari tanpa angka. "Sumber data" membuka dialog atribusi |
| 5. Uji notifikasi | Lulus. "Polusi diperkirakan tinggi …" dan "Waktunya obat pencegah …" tanpa angka |
| 6. Tiupan napas 13E | Lulus. "Belum tahu" (S02b), "Mencari angka terbaik · Hari 1 dari 14" (S06b), lembar angka terbaik baru 400 → 420 (S06c), "Apa itu tiupan napas?" (S06d), Profil "Sedang dicari · hari 1 dari 14" lalu "420 L/menit · cek ulang Jun 2027" |
| Font 1,3 dan mode gelap | Font 1,3: Beranda, Hasil Cek, Polusi, Profil. Gelap: Beranda, Hasil Cek, Polusi, Asisten. Teks membungkus, tidak terpotong |
| 9. `gradlew.bat clean assembleDebug testDebugUnitTest` | BUILD SUCCESSFUL. **38 kelas test, 286 test, 0 gagal** |

Belum dicoba: memajukan jam perangkat 6 bulan untuk kartu cek ulang di Beranda (aturannya diuji di `PefBaselineTest`, kartunya punya `@Preview`).

Temuan (lihat `docs/AUDIT.md` §11.5):
- Saat mencari angka terbaik, bagian lipat Hasil Cek menulis "Tiupan napas: belum diukur" walau sudah ada tiupan.
- Beranda "Sedang" (US AQI PM2.5) bisa berbeda dengan "Polusi saat dicek: baik" (pita PM2.5 jam itu).
- S05b: label mode detail sedikit berbeda dari Figma.
- S06c: isian tiupan dikosongkan setelah simpan.
