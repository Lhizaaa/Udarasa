# Tahap 2 — Domain & SPK Fuzzy Mamdani (TDD)

Status: `./gradlew assembleDebug testDebugUnitTest` → **BUILD SUCCESSFUL**, 58 test domain lulus (0 gagal).

## Alur TDD
1. **Red** — 5 file test ditulis lebih dulu; `testDebugUnitTest` gagal kompilasi (236 referensi belum ada).
2. **Green** — implementasi `domain/model`, `domain/fuzzy`, `domain/evaluator`, `domain/usecase`; semua test lulus.
3. Vektor uji CLAUDE.md juga diverifikasi dengan perhitungan referensi independen (Python) sebelum menulis test.

| Test | Jumlah | Cakupan |
|---|---|---|
| `fuzzy/MembershipFunctionTest` | 15 | titik a/b/c/d, lereng, bahu kiri/kanan (Trap & Tri), di luar support, parameter tak urut, `fuzzify` + coerce |
| `fuzzy/MamdaniEngineTest` | 16 | 4 vektor + step 10/1, aturan aktif & α, agregasi, coerce input, `crispOutput` null, `andOperator` produk, format deskripsi, validasi |
| `evaluator/GinaSymptomControlEvaluatorTest` | 12 | skor 0–4 → level, batas `fromScore`/`fromPefPercent`, rekomendasi (IGD, masker 37,5, disclaimer) |
| `evaluator/FuzzyExacerbationRiskEvaluatorTest` | 8 | 4 vektor → skor/level/zona, input tak lengkap & tanpa aturan → `riskScore` null, batas `RiskLevel.fromScore` |
| `usecase/AssessRiskUseCaseTest` | 7 | pemilihan fuzzy vs GINA, fallback `crispOutput` null, evaluator pencatat panggilan |

## Hasil vektor uji (toleransi 0,01)
| (kontrol, PEF %, PM2.5) | step | crisp | level | aturan aktif |
|---|---|---|---|---|
| (1, 75, 45) | 10 | 60,769 | – | R5 .8 · R6 .2 · R8 .333 · R9 .2 |
| (1, 75, 45) | 1 | 58,658 | MENENGAH | sama |
| (0, 95, 10) | 1 | 15,295 | RENDAH | R1 |
| (4, 40, 100) | 1 | 84,705 | TINGGI | R7, R10 |
| (0, 95, 80) | 1 | 50,0 | MENENGAH | R3 |
| (−1, 200, −5) → coerce | 1 | 15,295 | RENDAH | R1 |

Tambahan (bukan dari CLAUDE.md): (0,75; 75; 45) AND=min → 41,105, AND=produk → 44,964. Kasus ini dipakai menguji `andOperator`,
karena pada (1, 75, 45) agregasi max per term tidak berubah sehingga crisp-nya sama (58,658) untuk kedua operator.

## Keputusan desain
- Domain murni Kotlin (tidak ada `import android`); hanya `java.util.Locale` untuk format α "0,80".
- `TriangularMF` = trapesium dengan b == c → perilaku tepi & bahu identik. `degree()` tidak meng-coerce; coerce di `FuzzyVariable.fuzzify`.
- `MamdaniEngine` memvalidasi aturan saat konstruksi dan memakai `require` untuk input hilang. `firedRules` hanya α > 0; `aggregated` berisi semua term output.
- `FuzzyExacerbationRiskEvaluator` tidak melempar exception bila PEF/PM2.5 null atau tidak ada aturan aktif: `riskScore = null`, level dari kontrol → use case beralih ke GINA.
- Rekomendasi & teks `GinaQuestion` ada di domain (bukan `strings.xml`) karena domain tanpa Android dan teks disimpan di DB. Fungsi `internal buildRecommendations` + konstanta `PM25_ALERT_THRESHOLD` di `AsthmaRiskEvaluator.kt` (tanpa file baru).
- `SymptomCheck.controlScore/controlLevel` dan `PeakFlowReading.percentOfBest` adalah properti turunan; kolom ERD diisi mapper pada Tahap 3.
- Tambahan kecil di luar signature CLAUDE.md: `FuzzyVariable.term(label)`, konstanta `AsthmaFuzzyKnowledgeBase.KONTROL/PEF/PM25/RISIKO`, `AqiCategory.fromUsAqi`.

## Catatan
- Sisa paket template bawaan (dihapus pada Tahap 9) dan `mipmap-*dpi/*.webp` masih ada (penghapusan pada Tahap 1 diblokir izin).
