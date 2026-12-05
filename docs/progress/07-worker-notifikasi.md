# Tahap 7 — Worker & notifikasi

Tanggal: 5 Desember 2026

## Ringkasan
Empat kelas dari CLAUDE.md "Worker & notifikasi" sekarang ada:
- `NotificationHelper`
- `AirQualityAlertWorker`
- `MedicationReminderWorker`
- `WorkScheduler`

Jadwal worker otomatis mengikuti DataStore. Aktif setelah onboarding selesai, ikut berubah saat jam pengingat atau switch notifikasi di Profil diubah, dan dibatalkan saat notifikasi dimatikan.
Tap notifikasi membuka `MainActivity` → Beranda.
Sesuai permintaan, ada tombol debug tersembunyi **"Uji notifikasi sekarang"** di Profil untuk demo Expo (hanya `BuildConfig.DEBUG`).

`./gradlew assembleDebug testDebugUnitTest` → **BUILD SUCCESSFUL, 108 test lulus, 0 gagal** (99 lama + 9 baru).
`grep '!!'` di berkas `.kt` = 0. Domain tetap tanpa `import android.*`.

## Kelas baru
| Kelas | Isi |
|---|---|
| `notification/NotificationHelper` | Lihat rincian di bawah tabel |
| `worker/AirQualityAlertWorker` (`CoroutineWorker`) | Lihat rincian di bawah tabel |
| `worker/MedicationReminderWorker` (`CoroutineWorker`) | Menampilkan pengingat bila `onboardingCompleted && notificationsEnabled` (atau `KEY_FORCE`). `WORK_NAME = "medication_reminder"` |
| `worker/WorkScheduler` | Lihat rincian di bawah tabel |

**`NotificationHelper`**
- `createChannels()`: membuat channel `air_quality_alerts` ("Peringatan polusi", DEFAULT) dan `medication_reminders` ("Pengingat obat", HIGH). Dipanggil di `UdarasaApplication.onCreate()`.
- `canPostNotifications()`: di API 33+ memeriksa izin `POST_NOTIFICATIONS`; juga memeriksa `areNotificationsEnabled()`.
- `showAirQualityAlert(maxPm25)` dan `showMedicationReminder()`: memakai `BigTextStyle`, warna `udarasa_primary`, ikon `ic_notification` (glyph Air), dan `autoCancel`.
- Tanpa izin, notifikasi tidak ditampilkan (tanpa crash).
- Tap memakai `PendingIntent` ke `MainActivity` dengan `NEW_TASK | CLEAR_TASK` (`FLAG_IMMUTABLE`). Task dibuat ulang sehingga NavHost mulai dari `dashboard`.

**`AirQualityAlertWorker`**
1. Membaca preferensi. Jika notifikasi mati atau onboarding belum selesai → `success()`.
2. Memperbarui data udara di `lastLatitude/lastLongitude` (DataStore, tanpa lokasi latar belakang). Bila gagal: `retry()` sampai percobaan ke-3, setelah itu memakai cache.
3. `maxForecastPm25(forecast, now)` = PM2.5 maksimum prakiraan per jam dalam [now − 1 jam, now + 24 jam].
4. Notifikasi bila nilainya ≥ `PM25_ALERT_THRESHOLD` (37,5, konstanta domain yang sudah ada).

Konstanta: `WORK_NAME = "air_quality_alert"`, `KEY_FORCE`.

**`WorkScheduler`**
- `sync(preferences)`: menjadwalkan keduanya bila `onboardingCompleted && notificationsEnabled`, selain itu `cancelAll()`.
- `scheduleAirQualityAlert()`: periodik 12 jam, `CONNECTED`, backoff `EXPONENTIAL` 30 menit, unique KEEP.
- `scheduleMedicationReminder(hour, minute)`: periodik 24 jam, `setInitialDelay` + `setNextScheduleTimeOverride` ke jam:menit berikutnya, unique UPDATE.
- `runAllNow()`: `OneTimeWorkRequest` kedua worker dengan `KEY_FORCE`.
- `millisUntilNext(now, hour, minute, zone)`.

## Kapan jadwal disinkronkan
`UdarasaApplication` (scope aplikasi `SupervisorJob + Dispatchers.Default`) mengamati `userPreferences`, disaring dengan `distinctUntilChangedBy(onboardingCompleted, notificationsEnabled, reminderHour, reminderMinute)`, lalu memanggil `workScheduler.sync(it)`.

Dengan satu jalur ini:
- jadwal dibuat tepat setelah `setOnboardingCompleted(true)`;
- jadwal ikut berubah saat Profil menyimpan jam atau switch notifikasi;
- ViewModel tidak memegang `Context`/`WorkManager`.

`AppContainer` menambah `notificationHelper` dan `workScheduler`. Worker mengambil dependensi dari `(applicationContext as UdarasaApplication).container`.

**Kenapa ada `setNextScheduleTimeOverride`:** dengan policy `UPDATE`, WorkManager mempertahankan riwayat periodik, tetapi `initialDelay` hanya berlaku sebelum run pertama. Tanpa override, jam pengingat yang diubah setelah pengingat pertama berbunyi tidak akan berlaku. Policy tetap `UPDATE` sesuai CLAUDE.md.

## Profil
- **Tombol debug** (`DebugToolsCard`, label "DEBUG", tombol "Uji notifikasi sekarang" 48 dp).
  - Hanya tampil bila `showDebugTools = BuildConfig.DEBUG`.
  - Memanggil `SettingsViewModel.runNotificationTestNow()` → `WorkScheduler.runAllNow()`, lalu menampilkan Snackbar "Worker uji dijalankan…".
  - Bila izin notifikasi belum ada, izin diminta dulu dan uji dijalankan setelah diizinkan.
  - Dengan `KEY_FORCE`, kedua worker mengabaikan preferensi dan tidak melakukan retry. Bila PM2.5 di bawah 37,5, notifikasi udara memakai teks "Prakiraan udara 24 jam … masih di bawah ambang", sehingga demo selalu menampilkan notifikasi.
- **Izin notifikasi ditolak permanen** (catatan 06-ui-2):
  - Keterangan switch berganti menjadi "Izin notifikasi ditolak. Aktifkan lewat pengaturan notifikasi aplikasi."
  - Menyalakan switch membuka `Settings.ACTION_APP_NOTIFICATION_SETTINGS`.
  - `LifecycleResumeEffect` menyalakan preferensi setelah izin diberikan dari sana.
- `SettingsViewModel` menerima `workScheduler: WorkScheduler? = null` (default `null` sehingga test lama tidak berubah). `NotificationRow` menerima `subtitle`. `SettingsContent` mendapat `notificationPermanentlyDenied`, `showDebugTools`, dan `onTestNotifications`.

## Test baru
| File | Kasus |
|---|---|
| `worker/WorkSchedulerTest.kt` (5) | 06.00 → 07.00 = 1 jam; menit dihitung (06.59 → 07.30 = 31 menit); sesudah jam → besok (23 jam); tepat jam → besok (24 jam); zona dipakai (00.00 UTC = 07.00 WIB) |
| `worker/AirQualityAlertWorkerTest.kt` (4) | maks hanya dalam 24 jam ke depan; jam berjalan ikut dihitung; `null` diabaikan & kosong → `null`; ambang = 37,5 |

## Verifikasi di emulator (Medium_Phone_3, API 37, data baru)
Daftar job dilihat dengan `adb shell dumpsys jobscheduler`. Job WorkManager berada di namespace `androidx.work.systemjobscheduler`.

| Langkah | Hasil |
|---|---|
| Sebelum onboarding | Tidak ada job Udarasa (benar: `sync` → `cancelAll`) |
| Onboarding (Raka/500, izin lokasi & notifikasi) pukul 10.23 | 2 job: (0) periodik, *minimum latency* 12 jam, `CONNECTIVITY`, backoff 30 menit = `air_quality_alert`; (1) *latency* 20 j 36 m = pukul 07.00 besok, tanpa constraint jaringan = `medication_reminder` |
| Profil → "Uji notifikasi sekarang" | ±2 detik kemudian muncul "Udara diprakirakan tidak sehat — PM2.5 hingga 97 µg/m³…" dan "Waktunya obat pengontrol…". Channel benar (`air_quality_alerts` importance 3, `medication_reminders` importance 4), warna #0E7C86, ikon Air |
| Aplikasi di layar Profil → buka grup notifikasi → tap "Waktunya obat pengontrol" | Aplikasi terbuka di **Beranda** |
| Jam pengingat diubah ke 11.00 (pukul 10.25) | Job pengingat diganti, *latency* 34 m → pukul 11.00 |
| Jam pengingat diubah ke 10.30 (pukul 10.27) | *Latency* 2 m 40 d |
| Menunggu tanpa interaksi | Pukul **10.30.00** worker periodik berjalan dan notifikasi "Waktunya obat pengontrol" muncul. Run berikutnya dijadwalkan +24 jam |
| Setelah run pertama, jam diubah ke 10.35 (pukul 10.31) | *Latency* 13 m 52 d (→ 10.45), **bukan 24 jam**: override bekerja. WorkManager menahan run periodik berikutnya minimal 15 menit setelah run terakhir (10.30 + 15 menit) |
| Switch Notifikasi dimatikan → dinyalakan | 0 job → 2 job (pengingat kembali ke 10.35, udara 12 jam) |
| `POST_NOTIFICATIONS` dicabut + `user-fixed`, lalu tap switch | Sistem langsung menolak. Keterangan berganti menjadi "Izin notifikasi ditolak…" |
| Tap switch lagi | `AppNotificationSettingsActivity` terbuka. Notifikasi diaktifkan → kembali: switch ON, keterangan normal, 2 job terjadwal lagi |

## Catatan
- Worker periodik pertama (`air_quality_alert`) langsung berjalan sekali saat dijadwalkan (perilaku bawaan WorkManager), lalu setiap ±12 jam. Jadi pemeriksaan udara pertama terjadi tepat setelah onboarding.
- Batas 15 menit setelah run terakhir hanya terasa bila jam pengingat diubah tak lama setelah pengingat berbunyi. Setelah itu jadwal kembali tepat ke jam yang dipilih.
- Jadwal periodik bisa bergeser beberapa menit karena Doze/kuota JobScheduler (wajar untuk WorkManager). Pengingat yang tepat ke menit membutuhkan `AlarmManager` + izin alarm tepat, di luar cakupan CLAUDE.md.
- Android mengelompokkan dua notifikasi Udarasa secara otomatis. Tap pada **ringkasan grup** yang tertutup hanya menutup grup. Tap pada notifikasinya (setelah grup dibuka) membuka Beranda.
- Selama pengujian, System UI emulator dua kali ANR ("System UI isn't responding"). Ini masalah emulator, tidak terkait aplikasi.
- Pukul 10.28.59 log mencatat satu pemanggilan `runAllNow()` yang tidak berasal dari skrip uji (kemungkinan tombol debug ditekan langsung di jendela emulator). Kedua worker berjalan normal.
- Nama tambahan (tidak mengganti nama CLAUDE.md):
  - `WORK_NAME`, `KEY_FORCE`, `maxForecastPm25`
  - `sync`, `scheduleAirQualityAlert`, `scheduleMedicationReminder`, `cancelAll`, `runAllNow`, `millisUntilNext`
  - `runNotificationTestNow`, `DebugToolsCard`, `scheduleSettings` (privat)
  - `ic_notification`, string `notification_*` / `settings_debug_*` / `settings_notifications_denied`
  - 2 file test
- Berikutnya: stretch S1/S2 hanya bila diminta.
