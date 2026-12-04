# Perhitungan Manual Fuzzy Mamdani — Contoh (1, 75, 45), step 10

Contoh ini menelusuri langkah demi langkah bagaimana `MamdaniEngine` menghitung risiko eksaserbasi untuk satu pasien.
Hasil akhirnya sama dengan keluaran program dan diuji otomatis oleh `MamdaniEngineTest.vector_1_75_45_step10`.

**Data pasien**

| Variabel | Nilai | Arti |
|---|---|---|
| kontrol | 1 | 1 dari 4 jawaban GINA "Ya" |
| PEF | 75 % | arus puncak 75 % dari nilai terbaik pribadi |
| PM2.5 | 45 µg/m³ | kualitas udara saat ini |

**Metode:** AND = min, implikasi = min (clip), agregasi = max, defuzzifikasi centroid diskrit dengan langkah 10 (11 titik z = 0, 10, …, 100).

---

## Langkah 1 — Fuzzifikasi (derajat keanggotaan)

Rumus trapesium (a, b, c, d): μ = (x − a)/(b − a) di lereng naik, 1 di [b, c], (d − x)/(d − c) di lereng turun, 0 di luar [a, d].
Segitiga (a, b, c) = trapesium dengan b = c.

| Variabel | Term | Kurva | Perhitungan | μ |
|---|---|---|---|---|
| kontrol = 1 | TERKONTROL | Trap(0; 0; 0,5; 1) | x = d → 0 | **0** |
| | SEBAGIAN | Trap(0,5; 1; 2; 3) | x = b → 1 | **1** |
| | TIDAK_TERKONTROL | Trap(2; 3; 4; 4) | x < a → 0 | **0** |
| PEF = 75 | MERAH | Trap(0; 0; 50; 60) | x > d → 0 | **0** |
| | KUNING | Tri(50; 65; 80) | (80 − 75)/(80 − 65) = 5/15 | **0,333** |
| | HIJAU | Trap(70; 80; 120; 120) | (75 − 70)/(80 − 70) = 5/10 | **0,5** |
| PM2.5 = 45 | BAIK | Trap(0; 0; 15; 37,5) | x > d → 0 | **0** |
| | SEDANG | Tri(15; 37,5; 75) | (75 − 45)/(75 − 37,5) = 30/37,5 | **0,8** |
| | BURUK | Trap(37,5; 75; 150; 150) | (45 − 37,5)/(75 − 37,5) = 7,5/37,5 | **0,2** |

## Langkah 2 — Evaluasi aturan (α = min derajat antecedent)

| Aturan | JIKA … | MAKA risiko | Perhitungan α | α |
|---|---|---|---|---|
| R1 | kontrol TERKONTROL ∧ PEF HIJAU ∧ PM2.5 BAIK | RENDAH | min(0; 0,5; 0) | 0 |
| R2 | kontrol TERKONTROL ∧ PEF HIJAU ∧ PM2.5 SEDANG | RENDAH | min(0; 0,5; 0,8) | 0 |
| R3 | kontrol TERKONTROL ∧ PEF HIJAU ∧ PM2.5 BURUK | MENENGAH | min(0; 0,5; 0,2) | 0 |
| R4 | kontrol SEBAGIAN ∧ PM2.5 BAIK | MENENGAH | min(1; 0) | 0 |
| **R5** | kontrol SEBAGIAN ∧ PM2.5 SEDANG | MENENGAH | min(1; 0,8) | **0,8** |
| **R6** | kontrol SEBAGIAN ∧ PM2.5 BURUK | TINGGI | min(1; 0,2) | **0,2** |
| R7 | kontrol TIDAK_TERKONTROL | TINGGI | 0 | 0 |
| **R8** | PEF KUNING | MENENGAH | 0,333 | **0,333** |
| **R9** | PEF KUNING ∧ PM2.5 BURUK | TINGGI | min(0,333; 0,2) | **0,2** |
| R10 | PEF MERAH | TINGGI | 0 | 0 |

Aturan yang aktif (α > 0): **R5, R6, R8, R9**. Di aplikasi tampil sebagai, mis.,
"R5: JIKA kontrol SEBAGIAN DAN PM2.5 SEDANG MAKA risiko MENENGAH (α=0,80)".

## Langkah 3 — Agregasi (max α per term output)

| Term output | Aturan penyumbang | Perhitungan | Tinggi potong |
|---|---|---|---|
| RENDAH | R1, R2 | max(0; 0) | **0** |
| MENENGAH | R3, R4, R5, R8 | max(0; 0; 0,8; 0,333) | **0,8** |
| TINGGI | R6, R7, R9, R10 | max(0,2; 0; 0,2; 0) | **0,2** |

Implikasi min memotong (clip) setiap kurva output setinggi nilai di atas; kurva gabungan μ(z) = max dari ketiga kurva terpotong.
Kurva output: RENDAH Trap(0; 0; 20; 40), MENENGAH Tri(30; 50; 70), TINGGI Trap(60; 80; 100; 100).

## Langkah 4 — Defuzzifikasi centroid diskrit (11 titik)

| z | μ RENDAH(z) | μ MENENGAH(z) | μ TINGGI(z) | RENDAH ∧ 0 | MENENGAH ∧ 0,8 | TINGGI ∧ 0,2 | μ(z) = max | z · μ(z) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 0 | 1 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| 10 | 1 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| 20 | 1 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| 30 | 0,5 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| 40 | 0 | 0,5 | 0 | 0 | 0,5 | 0 | 0,5 | 20 |
| 50 | 0 | 1 | 0 | 0 | 0,8 | 0 | 0,8 | 40 |
| 60 | 0 | 0,5 | 0 | 0 | 0,5 | 0 | 0,5 | 30 |
| 70 | 0 | 0 | 0,5 | 0 | 0 | 0,2 | 0,2 | 14 |
| 80 | 0 | 0 | 1 | 0 | 0 | 0,2 | 0,2 | 16 |
| 90 | 0 | 0 | 1 | 0 | 0 | 0,2 | 0,2 | 18 |
| 100 | 0 | 0 | 1 | 0 | 0 | 0,2 | 0,2 | 20 |
| **Σ** | | | | | | | **2,6** | **158** |

## Langkah 5 — Hasil

$$
z^* = \frac{\sum z \cdot \mu(z)}{\sum \mu(z)} = \frac{158}{2{,}6} = \mathbf{60{,}769}
$$

- **Skor risiko (step 10): 60,769.** Nilai ini cocok dengan vektor uji CLAUDE.md (toleransi 0,01).
- Dengan step 1 (101 titik, nilai bawaan aplikasi) hasilnya **58,658**: sampel yang lebih rapat membuat centroid lebih akurat.
- Kedua nilai berada di rentang 35 ≤ skor < 65, sehingga `RiskLevel` = **MENENGAH**. Zona aksi PEF 75 % = **KUNING** (50–79 %).
- Karena PM2.5 45 ≥ 37,5, rekomendasi juga memuat "kurangi aktivitas luar ruang dan gunakan masker".

## Verifikasi
- `./gradlew testDebugUnitTest`: 60 test lulus, 0 gagal (58 test domain + 2 `ExampleUnitTest`).
- `MamdaniEngineTest.vector_1_75_45_step10` (60,769) dan `vector_1_75_45_step1` (58,658) lulus.
- Hitungan di atas juga dicek ulang dengan pecahan eksak: 158 / 2,6 = 790/13 = 60,769230…
