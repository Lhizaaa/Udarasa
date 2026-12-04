package com.udarasa.app.domain.fuzzy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MembershipFunctionTest {

    private val tol = 0.01

    // ---- TrapezoidalMF ----

    @Test
    fun trapezoid_exactlyAtBreakpoints() {
        val mf = TrapezoidalMF("SEBAGIAN", 0.5, 1.0, 2.0, 3.0)
        assertEquals(0.0, mf.degree(0.5), tol)
        assertEquals(1.0, mf.degree(1.0), tol)
        assertEquals(1.0, mf.degree(2.0), tol)
        assertEquals(0.0, mf.degree(3.0), tol)
    }

    @Test
    fun trapezoid_slopes() {
        val mf = TrapezoidalMF("SEBAGIAN", 0.5, 1.0, 2.0, 3.0)
        assertEquals(0.5, mf.degree(0.75), tol)
        assertEquals(1.0, mf.degree(1.5), tol)
        assertEquals(0.5, mf.degree(2.5), tol)
    }

    @Test
    fun trapezoid_outsideSupport_isZero() {
        val mf = TrapezoidalMF("SEBAGIAN", 0.5, 1.0, 2.0, 3.0)
        assertEquals(0.0, mf.degree(-1.0), tol)
        assertEquals(0.0, mf.degree(0.49), tol)
        assertEquals(0.0, mf.degree(3.01), tol)
        assertEquals(0.0, mf.degree(10.0), tol)
    }

    @Test
    fun trapezoid_leftShoulder() {
        val mf = TrapezoidalMF("MERAH", 0.0, 0.0, 50.0, 60.0)
        assertEquals(1.0, mf.degree(0.0), tol)
        assertEquals(1.0, mf.degree(50.0), tol)
        assertEquals(0.5, mf.degree(55.0), tol)
        assertEquals(0.0, mf.degree(60.0), tol)
    }

    @Test
    fun trapezoid_leftShoulder_degreeIsNotCoerced() {
        val mf = TrapezoidalMF("MERAH", 0.0, 0.0, 50.0, 60.0)
        assertEquals(0.0, mf.degree(-1.0), tol)
    }

    @Test
    fun trapezoid_rightShoulder() {
        val mf = TrapezoidalMF("HIJAU", 70.0, 80.0, 120.0, 120.0)
        assertEquals(0.0, mf.degree(70.0), tol)
        assertEquals(0.5, mf.degree(75.0), tol)
        assertEquals(1.0, mf.degree(80.0), tol)
        assertEquals(1.0, mf.degree(120.0), tol)
        assertEquals(0.0, mf.degree(120.5), tol)
    }

    @Test
    fun trapezoid_unorderedParameters_throws() {
        assertThrows(IllegalArgumentException::class.java) {
            TrapezoidalMF("X", 3.0, 2.0, 1.0, 0.0)
        }
    }

    // ---- TriangularMF ----

    @Test
    fun triangle_exactlyAtBreakpoints() {
        val mf = TriangularMF("KUNING", 50.0, 65.0, 80.0)
        assertEquals(0.0, mf.degree(50.0), tol)
        assertEquals(1.0, mf.degree(65.0), tol)
        assertEquals(0.0, mf.degree(80.0), tol)
    }

    @Test
    fun triangle_slopes() {
        val mf = TriangularMF("KUNING", 50.0, 65.0, 80.0)
        assertEquals(0.5, mf.degree(57.5), tol)
        assertEquals(0.333, mf.degree(75.0), tol)
        assertEquals(0.0, mf.degree(40.0), tol)
        assertEquals(0.0, mf.degree(90.0), tol)
    }

    @Test
    fun triangle_shoulders() {
        val left = TriangularMF("L", 0.0, 0.0, 10.0)
        assertEquals(1.0, left.degree(0.0), tol)
        assertEquals(0.5, left.degree(5.0), tol)
        val right = TriangularMF("R", 0.0, 10.0, 10.0)
        assertEquals(1.0, right.degree(10.0), tol)
        assertEquals(0.5, right.degree(5.0), tol)
    }

    @Test
    fun triangle_unorderedParameters_throws() {
        assertThrows(IllegalArgumentException::class.java) {
            TriangularMF("X", 80.0, 65.0, 50.0)
        }
    }

    // ---- FuzzyVariable ----

    @Test
    fun fuzzify_pm25_45() {
        val mu = AsthmaFuzzyKnowledgeBase.pm25.fuzzify(45.0)
        assertEquals(0.0, mu.getValue("BAIK"), tol)
        assertEquals(0.8, mu.getValue("SEDANG"), tol)
        assertEquals(0.2, mu.getValue("BURUK"), tol)
    }

    @Test
    fun fuzzify_returnsEveryTermInOrder() {
        val mu = AsthmaFuzzyKnowledgeBase.pef.fuzzify(75.0)
        assertEquals(listOf("MERAH", "KUNING", "HIJAU"), mu.keys.toList())
        assertEquals(0.333, mu.getValue("KUNING"), tol)
        assertEquals(0.5, mu.getValue("HIJAU"), tol)
    }

    @Test
    fun fuzzify_aboveRange_isCoercedToMax() {
        val pef = AsthmaFuzzyKnowledgeBase.pef
        assertEquals(pef.fuzzify(120.0), pef.fuzzify(150.0))
        assertEquals(1.0, pef.fuzzify(150.0).getValue("HIJAU"), tol)
    }

    @Test
    fun fuzzify_belowRange_isCoercedToMin() {
        val mu = AsthmaFuzzyKnowledgeBase.kontrol.fuzzify(-2.0)
        assertEquals(1.0, mu.getValue("TERKONTROL"), tol)
        assertEquals(0.0, mu.getValue("SEBAGIAN"), tol)
        assertEquals(0.0, mu.getValue("TIDAK_TERKONTROL"), tol)
    }
}
