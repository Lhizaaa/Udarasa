package com.udarasa.app.domain.fuzzy

import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase.KONTROL
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase.PEF
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase.PM25
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class MamdaniEngineTest {

    private val tol = 0.01

    private fun input(kontrol: Double, pef: Double, pm25: Double) =
        mapOf(KONTROL to kontrol, PEF to pef, PM25 to pm25)

    private fun crisp(result: FuzzyResult): Double =
        requireNotNull(result.crispOutput) { "crispOutput seharusnya tidak null" }

    // ---- Vektor uji CLAUDE.md ----

    @Test
    fun vector_1_75_45_step10() {
        val result = AsthmaFuzzyKnowledgeBase.createEngine(step = 10.0).infer(input(1.0, 75.0, 45.0))
        assertEquals(60.769, crisp(result), tol)
    }

    @Test
    fun vector_1_75_45_step1() {
        val result = AsthmaFuzzyKnowledgeBase.createEngine(step = 1.0).infer(input(1.0, 75.0, 45.0))
        assertEquals(58.658, crisp(result), tol)
    }

    @Test
    fun vector_1_75_45_defaultStepIsOne() {
        val result = AsthmaFuzzyKnowledgeBase.createEngine().infer(input(1.0, 75.0, 45.0))
        assertEquals(58.658, crisp(result), tol)
    }

    @Test
    fun vector_1_75_45_firedRules() {
        val result = AsthmaFuzzyKnowledgeBase.createEngine().infer(input(1.0, 75.0, 45.0))
        assertEquals(listOf("R5", "R6", "R8", "R9"), result.firedRules.map { it.ruleId })
        val strength = result.firedRules.associate { it.ruleId to it.strength }
        assertEquals(0.8, strength.getValue("R5"), tol)
        assertEquals(0.2, strength.getValue("R6"), tol)
        assertEquals(0.333, strength.getValue("R8"), tol)
        assertEquals(0.2, strength.getValue("R9"), tol)
        assertEquals(
            listOf("MENENGAH", "TINGGI", "MENENGAH", "TINGGI"),
            result.firedRules.map { it.consequent },
        )
    }

    @Test
    fun vector_1_75_45_aggregatedAndMemberships() {
        val result = AsthmaFuzzyKnowledgeBase.createEngine().infer(input(1.0, 75.0, 45.0))
        assertEquals(0.0, result.aggregated.getValue("RENDAH"), tol)
        assertEquals(0.8, result.aggregated.getValue("MENENGAH"), tol)
        assertEquals(0.2, result.aggregated.getValue("TINGGI"), tol)
        assertEquals(1.0, result.inputMemberships.getValue(KONTROL).getValue("SEBAGIAN"), tol)
        assertEquals(0.5, result.inputMemberships.getValue(PEF).getValue("HIJAU"), tol)
        assertEquals(0.8, result.inputMemberships.getValue(PM25).getValue("SEDANG"), tol)
    }

    @Test
    fun vector_0_95_10() {
        val result = AsthmaFuzzyKnowledgeBase.createEngine().infer(input(0.0, 95.0, 10.0))
        assertEquals(15.295, crisp(result), tol)
        assertEquals(listOf("R1"), result.firedRules.map { it.ruleId })
    }

    @Test
    fun vector_4_40_100() {
        val result = AsthmaFuzzyKnowledgeBase.createEngine().infer(input(4.0, 40.0, 100.0))
        assertEquals(84.705, crisp(result), tol)
        assertEquals(listOf("R7", "R10"), result.firedRules.map { it.ruleId })
    }

    @Test
    fun vector_0_95_80() {
        val result = AsthmaFuzzyKnowledgeBase.createEngine().infer(input(0.0, 95.0, 80.0))
        assertEquals(50.0, crisp(result), tol)
        assertEquals(listOf("R3"), result.firedRules.map { it.ruleId })
    }

    // ---- Batas & kasus khusus ----

    @Test
    fun inputsOutsideRange_areCoerced() {
        val engine = AsthmaFuzzyKnowledgeBase.createEngine()
        val outside = engine.infer(input(-1.0, 200.0, -5.0))
        val clamped = engine.infer(input(0.0, 120.0, 0.0))
        assertEquals(15.295, crisp(outside), tol)
        assertEquals(crisp(clamped), crisp(outside), 1e-9)
        assertEquals(1.0, outside.inputMemberships.getValue(KONTROL).getValue("TERKONTROL"), tol)
    }

    @Test
    fun noRules_crispOutputIsNull() {
        val kb = AsthmaFuzzyKnowledgeBase
        val engine = MamdaniEngine(listOf(kb.kontrol, kb.pef, kb.pm25), kb.risiko, rules = emptyList())
        val result = engine.infer(input(1.0, 75.0, 45.0))
        assertNull(result.crispOutput)
        assertTrue(result.firedRules.isEmpty())
        assertTrue(result.aggregated.values.all { it == 0.0 })
    }

    @Test
    fun ruleThatDoesNotFire_crispOutputIsNull() {
        val kb = AsthmaFuzzyKnowledgeBase
        val onlyR7 = kb.rules.filter { it.id == "R7" }
        val engine = MamdaniEngine(listOf(kb.kontrol, kb.pef, kb.pm25), kb.risiko, onlyR7)
        val result = engine.infer(input(0.0, 95.0, 10.0))
        assertNull(result.crispOutput)
        assertTrue(result.firedRules.isEmpty())
    }

    @Test
    fun customAndOperator_product() {
        val kb = AsthmaFuzzyKnowledgeBase
        val product = MamdaniEngine(
            inputs = listOf(kb.kontrol, kb.pef, kb.pm25),
            output = kb.risiko,
            rules = kb.rules,
            andOperator = { degrees -> degrees.fold(1.0) { acc, d -> acc * d } },
        )
        val r9 = product.infer(input(1.0, 75.0, 45.0)).firedRules.first { it.ruleId == "R9" }
        assertEquals(0.067, r9.strength, tol)

        // Di (0.75, 75, 45) dua term kontrol aktif sehingga agregasi berubah: min → 41.105, produk → 44.964.
        val withMin = AsthmaFuzzyKnowledgeBase.createEngine().infer(input(0.75, 75.0, 45.0))
        val withProduct = product.infer(input(0.75, 75.0, 45.0))
        assertEquals(41.105, crisp(withMin), tol)
        assertEquals(44.964, crisp(withProduct), tol)
        assertNotEquals(crisp(withMin), crisp(withProduct), tol)
    }

    @Test
    fun firedRuleDescription_isIndonesianWithCommaDecimal() {
        val result = AsthmaFuzzyKnowledgeBase.createEngine().infer(input(1.0, 75.0, 45.0))
        val r5 = result.firedRules.first { it.ruleId == "R5" }
        assertEquals("R5: JIKA kontrol SEBAGIAN DAN PM2.5 SEDANG MAKA risiko MENENGAH (α=0,80)", r5.description)
        val r8 = result.firedRules.first { it.ruleId == "R8" }
        assertEquals("R8: JIKA PEF KUNING MAKA risiko MENENGAH (α=0,33)", r8.description)
    }

    @Test
    fun missingInput_throws() {
        val engine = AsthmaFuzzyKnowledgeBase.createEngine()
        assertThrows(IllegalArgumentException::class.java) {
            engine.infer(mapOf(KONTROL to 1.0, PEF to 75.0))
        }
    }

    @Test
    fun ruleWithUnknownTerm_throwsOnConstruction() {
        val kb = AsthmaFuzzyKnowledgeBase
        val bad = FuzzyRule("RX", mapOf(PEF to "UNGU"), "TINGGI", "JIKA PEF UNGU MAKA risiko TINGGI")
        assertThrows(IllegalArgumentException::class.java) {
            MamdaniEngine(listOf(kb.kontrol, kb.pef, kb.pm25), kb.risiko, listOf(bad))
        }
    }

    @Test
    fun knowledgeBase_hasTenRulesInOrder() {
        assertEquals(
            listOf("R1", "R2", "R3", "R4", "R5", "R6", "R7", "R8", "R9", "R10"),
            AsthmaFuzzyKnowledgeBase.rules.map { it.id },
        )
    }
}
