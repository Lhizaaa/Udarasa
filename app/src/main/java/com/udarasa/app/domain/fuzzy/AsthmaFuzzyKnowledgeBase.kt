package com.udarasa.app.domain.fuzzy

/**
 * Basis pengetahuan SPK risiko eksaserbasi asma: tiga input (kontrol GINA, %PEF, PM2.5),
 * satu output (risiko 0–100), dan aturan R1–R10. Batas PM2.5 mengikuti WHO AQG 2021 (15 / IT-3 37,5 / IT-1 75).
 */
object AsthmaFuzzyKnowledgeBase {
    const val KONTROL = "kontrol"
    const val PEF = "pef"
    const val PM25 = "pm25"
    const val RISIKO = "risiko"

    val kontrol = FuzzyVariable(
        name = KONTROL, min = 0.0, max = 4.0,
        terms = listOf(
            TrapezoidalMF("TERKONTROL", 0.0, 0.0, 0.5, 1.0),
            TrapezoidalMF("SEBAGIAN", 0.5, 1.0, 2.0, 3.0),
            TrapezoidalMF("TIDAK_TERKONTROL", 2.0, 3.0, 4.0, 4.0),
        ),
    )

    val pef = FuzzyVariable(
        name = PEF, min = 0.0, max = 120.0,
        terms = listOf(
            TrapezoidalMF("MERAH", 0.0, 0.0, 50.0, 60.0),
            TriangularMF("KUNING", 50.0, 65.0, 80.0),
            TrapezoidalMF("HIJAU", 70.0, 80.0, 120.0, 120.0),
        ),
    )

    val pm25 = FuzzyVariable(
        name = PM25, min = 0.0, max = 150.0,
        terms = listOf(
            TrapezoidalMF("BAIK", 0.0, 0.0, 15.0, 37.5),
            TriangularMF("SEDANG", 15.0, 37.5, 75.0),
            TrapezoidalMF("BURUK", 37.5, 75.0, 150.0, 150.0),
        ),
    )

    val risiko = FuzzyVariable(
        name = RISIKO, min = 0.0, max = 100.0,
        terms = listOf(
            TrapezoidalMF("RENDAH", 0.0, 0.0, 20.0, 40.0),
            TriangularMF("MENENGAH", 30.0, 50.0, 70.0),
            TrapezoidalMF("TINGGI", 60.0, 80.0, 100.0, 100.0),
        ),
    )

    val rules: List<FuzzyRule> = listOf(
        FuzzyRule(
            "R1", mapOf(KONTROL to "TERKONTROL", PEF to "HIJAU", PM25 to "BAIK"), "RENDAH",
            "JIKA kontrol TERKONTROL DAN PEF HIJAU DAN PM2.5 BAIK MAKA risiko RENDAH",
        ),
        FuzzyRule(
            "R2", mapOf(KONTROL to "TERKONTROL", PEF to "HIJAU", PM25 to "SEDANG"), "RENDAH",
            "JIKA kontrol TERKONTROL DAN PEF HIJAU DAN PM2.5 SEDANG MAKA risiko RENDAH",
        ),
        FuzzyRule(
            "R3", mapOf(KONTROL to "TERKONTROL", PEF to "HIJAU", PM25 to "BURUK"), "MENENGAH",
            "JIKA kontrol TERKONTROL DAN PEF HIJAU DAN PM2.5 BURUK MAKA risiko MENENGAH",
        ),
        FuzzyRule(
            "R4", mapOf(KONTROL to "SEBAGIAN", PM25 to "BAIK"), "MENENGAH",
            "JIKA kontrol SEBAGIAN DAN PM2.5 BAIK MAKA risiko MENENGAH",
        ),
        FuzzyRule(
            "R5", mapOf(KONTROL to "SEBAGIAN", PM25 to "SEDANG"), "MENENGAH",
            "JIKA kontrol SEBAGIAN DAN PM2.5 SEDANG MAKA risiko MENENGAH",
        ),
        FuzzyRule(
            "R6", mapOf(KONTROL to "SEBAGIAN", PM25 to "BURUK"), "TINGGI",
            "JIKA kontrol SEBAGIAN DAN PM2.5 BURUK MAKA risiko TINGGI",
        ),
        FuzzyRule(
            "R7", mapOf(KONTROL to "TIDAK_TERKONTROL"), "TINGGI",
            "JIKA kontrol TIDAK_TERKONTROL MAKA risiko TINGGI",
        ),
        FuzzyRule(
            "R8", mapOf(PEF to "KUNING"), "MENENGAH",
            "JIKA PEF KUNING MAKA risiko MENENGAH",
        ),
        FuzzyRule(
            "R9", mapOf(PEF to "KUNING", PM25 to "BURUK"), "TINGGI",
            "JIKA PEF KUNING DAN PM2.5 BURUK MAKA risiko TINGGI",
        ),
        FuzzyRule(
            "R10", mapOf(PEF to "MERAH"), "TINGGI",
            "JIKA PEF MERAH MAKA risiko TINGGI",
        ),
    )

    fun createEngine(step: Double = 1.0): MamdaniEngine =
        MamdaniEngine(inputs = listOf(kontrol, pef, pm25), output = risiko, rules = rules, step = step)
}
