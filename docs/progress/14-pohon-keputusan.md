# Tahap 14 — Fuzzy diganti pohon keputusan

Alasan: tim sulit menjelaskan perhitungan fuzzy. Masukan dan status yang tampil tetap sama.

## Alur
1. Gejala 3–4 "Ya" atau tiupan napas < 50%? Ya → Waspada, selesai.
2. Gejala 1–2 "Ya" atau tiupan napas 50–79%? Ya → Hati-hati, Tidak → Aman (sementara).
3. PM2.5 ≥ 55,5 µg/m³? Ya → naik satu tingkat.

Data yang belum ada dilewati.

## Perubahan kode
- **Baru:** `domain/evaluator/DecisionTreeRiskEvaluator.kt`, `domain/model/DecisionStep.kt`, `ui/components/RiskLevelColors.kt` (warna level, dipindah dari `RiskGauge.kt`).
- **Dihapus:** folder `domain/fuzzy/`, `FuzzyExacerbationRiskEvaluator`, `GinaSymptomControlEvaluator`, `RiskGauge`, beserta test-nya.
- **Disederhanakan:** `AssessRiskUseCase` menerima satu evaluator; `RiskAssessment.riskScore` dan `RiskLevel.fromScore` dihapus.
- **Detail perhitungan:** Hasil Cek menampilkan pertanyaan dan jawabannya. Gauge skor di Beranda dan skor di Riwayat dihapus.
- **Database tetap v3.** Kolom `riskScore` dibiarkan kosong supaya riwayat di ponsel tidak terhapus.

## Perilaku yang berubah
- Tanpa data polusi atau tiupan, versi lama hanya melihat gejala. Sekarang data yang tersedia tetap dihitung. Contoh: tanpa polusi, 0 "Ya", tiupan 75% dulu Aman, sekarang Hati-hati.
- Batasnya tegas (79% dan 80% berbeda kelompok).

## Sumber batas
Gejala: GINA 2025. Tiupan napas: zona rencana aksi asma. PM2.5 55,5: batas bawah kategori "Tidak Sehat" di halaman PM2.5 BMKG.

## Verifikasi
`testDebugUnitTest`: 243 test, 0 gagal. Aplikasi dipasang dan dicoba di emulator API 37. Belum di-commit.
