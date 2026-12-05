# Tahap 6 — Layar PEF, Udara, Riwayat, Obat, Profil (Figma 06–10)

Tanggal: 5 Desember 2026

## Ringkasan
Kelima layar sementara ("Segera hadir") diganti dengan layar nyata sesuai frame Figma 06–10. Komponen `ForecastChip` dan `HistoryItemCard` (DESIGN.md §4) ditambahkan.
Jalur **Fuzzy Mamdani** sekarang bisa dicoba dari UI: Catat PEF → Snackbar "Cek risiko" → Cek Gejala → hasil Fuzzy.
Sesuai permintaan, **error jaringan tampil sebagai Snackbar dan data cache tetap tampil** (offline-first), di layar Udara maupun Beranda.

`./gradlew assembleDebug testDebugUnitTest --rerun-tasks` → **BUILD SUCCESSFUL, 99 test lulus, 0 gagal** (78 test lama + 21 baru).
`grep '!!'` di `app/src/main` dan `app/src/test` → 0 hasil. Domain tetap tanpa `import android.*`.

## Komponen baru (`ui/components/`, masing-masing `@PreviewLightDark`)
| Komponen | Isi |
|---|---|
| `ForecastChip(dayLabel, maxPm25, averagePm25, category)` | kartu lebar 60 dp: hari ("Sab"), titik warna AQI 12 dp, maks PM2.5, "µg/m³", "rata² 28". Pembaca layar membaca satu kalimat utuh termasuk nama kategori |
| `HistoryItemCard(assessment, onClick)` | lencana 48 dp berwarna container level (skor bulat atau "–" untuk GINA), "Risiko Menengah", "Sab, 5 Des · 07.12 · Fuzzy", chevron |

## Layar
| Layar | UiState | Perilaku utama |
|---|---|---|
| PeakFlow (frame 06) | `PeakFlowUiState(isLoading, personalBestPef, lastSevenDays: List<DailyPeakFlow>, isSaving, savedEventId, errorRes)` | `OutlinedTextField` angka dengan `rememberSaveable`. `%PEF` dan zona dihitung langsung dengan `derivedStateOf` → teks "75% dari terbaik (500)" dan `ActionZoneBadge` berubah saat mengetik. Skala zona Merah/Kuning/Hijau dengan knob beranimasi. Grafik batang 7 hari (nilai %PEF tertinggi per hari, warna zona, inisial hari M S S R K J S). "Simpan" + haptik → Snackbar "PEF tersimpan" dengan aksi **Cek risiko**. Tanpa PEF terbaik → kartu ajakan ke Profil |
| AirQuality (frame 07) | `sealed interface AirQualityUiState { Loading; Success(current, placeName, forecast, isRefreshing, messageRes); Error(messageRes, isRefreshing) }` | Izin lokasi diminta otomatis sekali via `rememberLauncherForActivityResult`, plus kartu "Izinkan" bila ditolak. Tombol refresh 48 dp (ikon berputar). Baris "Sleman · diperbarui 07.00". `AirQualityCard`. Kartu pedoman WHO ("5,6× di atas pedoman WHO 2021…"). `LazyRow` 5 `ForecastChip` (rata-rata & maks PM2.5 per hari). Atribusi sumber. Cache ada → Success, gagal refresh → Snackbar. Tanpa cache dan gagal → Error + "Coba lagi" |
| History (frame 08) | `HistoryUiState(isLoading, filter, sections: List<HistorySection>, totalCount, pendingDelete, messageRes)` | `sortedByDescending { assessedAt }`. `FilterChip` Semua/Rendah/Menengah/Tinggi (ikon centang saat dipilih). Kelompok "Minggu ini / Minggu lalu / Sebelumnya" (minggu mulai Senin). `LazyColumn` dengan `key` + `animateItem()`. Tap → `risk_result/{id}`. Hapus: geser ke kiri (`SwipeToDismissBox`) atau aksi aksesibilitas "Hapus" → `AlertDialog` konfirmasi → Snackbar "Penilaian dihapus" |
| Medication (frame 09) | `MedicationUiState(isLoading, recentLogs, relieverUsesLast7Days, isSaving, savedEventId, errorRes)` + `showRelieverWarning` | `SingleChoiceSegmentedButtonRow` Pengontrol/Pelega. Stepper jumlah semprot 1–10 (tombol 48 dp). Catatan opsional (maks 60 karakter, kosong → `null`). Peringatan kuning bila pelega > 2× dalam 7 hari. Log 7 hari dikelompokkan "HARI INI"/tanggal. "Catat" + haptik → Snackbar |
| Settings (frame 10 "Profil") | `SettingsUiState(isLoading, preferences, editProfile: ProfileEditState?, messageRes)` | Kartu profil (avatar inisial, PEF terbaik, "Ubah" → dialog dengan validasi yang sama dengan onboarding). Jam pengingat (M3 `TimePickerDialog`, 24 jam). Switch notifikasi (API 33+ meminta `POST_NOTIFICATIONS` saat dinyalakan). Tema Ikuti sistem/Terang/Gelap (dialog radio, langsung berlaku lewat `MainActivity`). Tentang & disclaimer (dialog). Kartu "Sumber data" + versi |

`UdarasaNavHost`: `ComingSoonScreen` dihapus. Kesembilan rute sekarang memakai layar nyata, nama dan argumen tidak berubah.
Catat PEF → "Cek risiko" membuka `symptom_check` dengan `popUpTo(peak_flow) inclusive`, sehingga tombol kembali dari hasil menuju Beranda.

## Perubahan pada kode yang sudah ada
- `MedicationType.RELIEVER_WEEKLY_LIMIT = 2` (companion, domain) dipakai Beranda dan Obat. Konstanta ini menggantikan `DashboardUiState.RELIEVER_WARNING_THRESHOLD`.
- `LocationTracker.getCoordinatesOrLastKnown()`: lokasi saat ini, atau koordinat terakhir di DataStore. Dipakai Beranda dan Udara sehingga logikanya tidak duplikat.
- Beranda: pesan gagal memperbarui udara kini tampil sebagai Snackbar (`onAirQualityMessageShown()`), bukan teks di bawah kartu.
- `util/DateTimeExt.kt`: `toShortDayDateLabel()` ("Sab, 5 Des"), `toLocalDate()`, `LocalDate.toShortDayLabel()` ("Sab"), `toDayLabel()` ("Sabtu"), `toDayInitial()` ("S").
- `OnboardingScreen.kt`: `Context.isGranted()` dan `isNotificationPermissionGranted()` diubah dari `private` menjadi `internal` agar dapat dipakai layar Udara dan Profil.
- `ui/theme/Color.kt`: ditambah nada `surfaceContainerLowest/Low/High/Highest`, `surfaceVariant`, dan `outlineVariant` (bernuansa teal). Nada ini turunan dari token DESIGN.md. Tanpa itu, `AlertDialog`, `TimePicker`, dan sejenisnya memakai warna ungu bawaan M3.

## Test baru
| File | Kasus |
|---|---|
| `ui/peakflow/PeakFlowViewModelTest.kt` (4) | 7 hari berurutan dengan nilai maks per hari dan hari kosong `null`; `save` memakai PEF terbaik dari DataStore (375/500 → 75 %) dan memicu `savedEventId`; nilai di luar 50–900 ditolak; tanpa PEF terbaik → pesan |
| `ui/airquality/AirQualityViewModelTest.kt` (6) | `toDailyForecasts`: rata-rata & maks per hari lokal, `null` diabaikan, batas 5 hari mulai hari ini, data Fake (maks 45/38/28/52/33); cache ada → Success walau refresh gagal; tanpa cache → Loading lalu Error |
| `ui/history/HistoryViewModelTest.kt` (4) | pengelompokan minggu (Senin–Minggu); urut terbaru dulu; filter per `RiskLevel`; hapus hanya setelah konfirmasi (batal tidak menghapus) |
| `ui/medication/MedicationViewModelTest.kt` (3) | hitung hanya pelega ≤ 7 hari; peringatan muncul setelah pelega ke-3; catatan kosong → `null`, jumlah semprot dibatasi 1–10 |
| `ui/settings/SettingsViewModelTest.kt` (4) | dialog terisi nilai saat ini; validasi nama & PEF; simpan profil valid; jam pengingat, notifikasi, dan tema tersimpan |

## Verifikasi di emulator (Pixel, API 37)
1. Onboarding (Raka, 500) → Catat PEF 375: badge "Zona Kuning" dan knob skala langsung muncul saat mengetik. Simpan → batang Sabtu kuning dan Snackbar "Cek risiko".
2. Cek risiko → Cek Gejala (1 "Ya") → hasil **Fuzzy Mamdani 75,8 TINGGI** (PEF 75 %, PM2.5 83). Aturan R6/R8/R9 dan rekomendasi PM2.5 tampil.
3. Udara: tanpa lokasi → state Error + "Coba lagi". Setelah lokasi tersedia → data Open-Meteo asli (Yogyakarta, 5 chip prakiraan, kartu WHO).
4. Riwayat: filter "Menengah", geser → dialog "Hapus penilaian?" → Batal.
5. Catat Obat: pelega 3× → peringatan kuning muncul. Log pengontrol dengan catatan "Sesuai jadwal" tampil di "HARI INI".
6. Profil: dialog jam (07.00), dialog tema → Gelap langsung berlaku. Semua layar baru terbaca baik dalam mode gelap dan font scale 1,3.

## Catatan
- Perbedaan kecil dari Figma 10: switch di Figma berlabel "Peringatan polusi", tetapi DataStore hanya punya satu `notificationsEnabled`. Barisnya diberi label "Notifikasi" dengan keterangan "Pengingat obat & peringatan polusi (PM2.5 ≥ 37,5 µg/m³)".
- Mengubah jam pengingat atau notifikasi baru disimpan ke DataStore. Penjadwalan ulang worker dikerjakan di tahap worker & notifikasi.
- Label input PEF memakai "Nilai PEF saat ini" (Figma: "Nilai PEF pagi ini") karena PEF bisa dicatat kapan saja.
- Teks kartu "Sumber data" belum memuat "Kelompok [nama]" dari Figma karena nama kelompok belum diketahui.
- AVD baru di emulator tidak menerima `geo fix`. Lokasi diuji dengan `cmd location providers set-test-provider-location`.
- Nama pendukung baru (tidak mengganti nama yang ada):
  - `DailyPeakFlow`, `DailyForecast`, `HistorySection`, `HistoryPeriod`, `ProfileEditState`
  - `toDailyForecasts()`, `toLastSevenDays()`, `toHistorySections()`, `toAirQualityUiState()`
  - ekstensi `RiskLevel.containerColor()`, `MedicationType.labelRes()`, `ThemeMode.labelRes()`
  - 5 file test di atas
- Berikutnya: worker & notifikasi (`AirQualityAlertWorker`, `MedicationReminderWorker`, `WorkScheduler`, `NotificationHelper`).
