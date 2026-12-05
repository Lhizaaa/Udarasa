# Tahap 7 — Verifikasi worker dengan Background Task Inspector

Tanggal: 5 Desember 2026

## Hasil build
`./gradlew assembleDebug testDebugUnitTest --rerun-tasks` → **BUILD SUCCESSFUL, 108 test lulus, 0 gagal, 0 error** (17 kelas test).
`grep '!!'` di berkas `.kt` = 0. Implementasi worker dan notifikasi dijelaskan di [07-worker-notifikasi.md](07-worker-notifikasi.md).

## Yang seharusnya terlihat
| Work | Jenis | Unique name / policy | Constraint | Interval |
|---|---|---|---|---|
| `AirQualityAlertWorker` | periodik | `air_quality_alert` / KEEP | Network: CONNECTED, backoff EXPONENTIAL 30 menit | 12 jam |
| `MedicationReminderWorker` | periodik | `medication_reminder` / UPDATE | – | 24 jam, run pertama pada jam pengingat |
| keduanya (tombol debug) | sekali (`OneTimeWorkRequest`) | – | – | – (input `force = true`) |

Kedua work periodik hanya ada bila onboarding selesai **dan** switch Notifikasi di Profil menyala.

## Membuka Background Task Inspector
Syarat: build debug (`debuggable`), perangkat/emulator API 26+, WorkManager ≥ 2.5 (proyek memakai 2.12.0).

1. Jalankan konfigurasi **app** (Run ▶) ke emulator.
2. Buka **View → Tool Windows → App Inspection**.
3. Di dropdown proses, pilih perangkat dan `com.udarasa.app`.
4. Buka tab **Background Task Inspector**. Tabel *Workers* menampilkan kolom *Class name*, *State*, *Start*, dan *Result*.
5. Klik satu baris untuk membuka panel **Work Details**:
   - *Description*: class, tag, UUID.
   - *Execution*: *Enqueued by*, *Constraints*, *Frequency*, *State*.
   - *WorkContinuation*: termasuk *unique work name*.
   - *Results*: waktu mulai, jumlah *retries*, *output data*.
6. Di bagian kiri inspector, filter juga bisa diganti ke **Jobs**, **Alarms**, dan **Wakelocks**. WorkManager di API 23+ menjalankan work lewat JobScheduler, sehingga tiap work periodik juga muncul sebagai job.

> Inspector hanya dapat menempel ke proses yang sedang berjalan. Jika aplikasi dihentikan, buka lagi lalu pilih ulang prosesnya.

## Skenario verifikasi
| # | Langkah | Yang dicek di inspector | Harapan |
|---|---|---|---|
| 1 | Install bersih → buka aplikasi (belum onboarding) | Tabel *Workers* | Tidak ada work Udarasa |
| 2 | Selesaikan onboarding (izinkan notifikasi) | Dua baris baru | `AirQualityAlertWorker`: *Frequency* 12 jam, *Constraints* Network CONNECTED, unique `air_quality_alert`. Langsung RUNNING → SUCCEEDED sekali (run pertama periodik), lalu ENQUEUED lagi. `MedicationReminderWorker`: 24 jam, tanpa constraint, unique `medication_reminder`, state ENQUEUED |
| 3 | Profil → **Uji notifikasi sekarang** | Dua baris *one-time* baru | RUNNING → **SUCCEEDED** dalam beberapa detik; dua notifikasi muncul. Data input (`force`) terlihat di detail work |
| 4 | Profil → Jam pengingat diubah (mis. 2–3 menit dari sekarang) | Baris `MedicationReminderWorker` | UUID **tetap sama** (policy UPDATE memperbarui work yang ada, tidak membuat baru). Pada jam itu state RUNNING → kembali ENQUEUED, dan notifikasi "Waktunya obat pengontrol" muncul |
| 5 | Matikan switch Notifikasi | Kedua work periodik | State **CANCELLED** |
| 6 | Nyalakan lagi | Tabel *Workers* | Dua work periodik baru (UUID baru) berstatus ENQUEUED |
| 7 | Pilih `AirQualityAlertWorker` → tombol **Cancel** di toolbar inspector → tutup aplikasi lalu buka lagi | Tabel *Workers* | Setelah dibuka ulang, work baru ENQUEUED lagi, karena `UdarasaApplication` menyelaraskan jadwal saat start dan KEEP tidak menahan work yang sudah CANCELLED |
| 8 | (Opsional) Matikan internet saat work 12 jam menunggu | Detail work → *Constraints* | Tetap ENQUEUED (constraint CONNECTED belum terpenuhi) dan tidak dijalankan sampai internet kembali |

Kolom *Retries* di *Results* bertambah bila `refresh()` gagal ketika jaringan ada (mis. API Open-Meteo error). Worker mengembalikan `retry()` sampai percobaan ke-3 dengan backoff eksponensial 30 menit.

## Pemeriksaan silang lewat adb
Inspector tidak menampilkan jam run berikutnya secara eksplisit. Untuk itu gunakan JobScheduler:

```bash
adb shell dumpsys jobscheduler | grep -A40 "systemjobscheduler@com.udarasa.app"
#   "Minimum latency: +Xh Ym" = sisa waktu ke run berikutnya; "Required constraints" memuat CONNECTIVITY untuk work udara
adb logcat -s WM-WorkerWrapper WM-SystemJobScheduler WM-Processor
#   "Worker result SUCCESS for Work [ ... MedicationReminderWorker ]"
```

Hasil cara ini pada uji 5 Desember 2026 (lihat 07-worker-notifikasi.md):
- Onboarding pukul 10.23 → pengingat *latency* 20 j 36 m (07.00 besok), udara 12 jam + CONNECTIVITY.
- Pengingat diset 10.30 → berbunyi tepat 10.30.00.
- Jam diubah setelah run pertama → jadwal ikut berubah (bukan +24 jam).
- Switch OFF → 0 job, ON → 2 job.

## Catatan
- Langkah inspector di atas adalah panduan; pengujian di sesi ini dilakukan lewat `adb dumpsys jobscheduler` dan `logcat`, yang membaca data yang sama (database WorkManager → JobScheduler). Skenario 1–6 sudah terbukti lewat adb. Skenario 7–8 belum dijalankan.
- Work sekali-jalan yang sudah selesai tetap tampil sebagai SUCCEEDED sampai WorkManager membersihkannya (±1 hari), jadi tabel bisa berisi beberapa baris uji.
- Di API 34+ job WorkManager memakai *namespace* `androidx.work.systemjobscheduler`. Untuk memaksa job lewat adb, perlu `cmd jobscheduler run -f -n androidx.work.systemjobscheduler com.udarasa.app <id>`. WorkManager tetap menunda work periodik yang dipaksa sebelum jadwalnya ("being executed before schedule"), sehingga untuk demo gunakan tombol **Uji notifikasi sekarang**.
