package com.example

import com.example.ui.screens.evaluateExpression
import com.example.util.ArabicFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MizanUnitTest {
    @Test
    fun evaluateExpression_respectsOperatorPrecedence() {
        assertEquals(14.0, evaluateExpression("2+3×4") ?: 0.0, 0.001)
        assertEquals(20.0, evaluateExpression("15+30-25") ?: 0.0, 0.001)
        assertEquals(12.5, evaluateExpression("25÷2") ?: 0.0, 0.001)
        assertEquals(-5.0, evaluateExpression("-5") ?: 0.0, 0.001)
    }

    @Test
    fun evaluateExpression_handlesDivisionByZero() {
        assertNull(evaluateExpression("100÷0"))
    }

    @Test
    fun arabicFormatters_formatsCurrencyAndMonthLabels() {
        assertEquals("ديسمبر 2026", ArabicFormatters.formatMonthLabel("2026-12"))
        assertEquals("يناير 2027", ArabicFormatters.formatMonthLabel(ArabicFormatters.shiftYearMonth("2026-12", 1)))
        assertEquals("2,480 ر.س", ArabicFormatters.formatCurrency(2480.0))
        assertEquals("18.5 ر.س", ArabicFormatters.formatCurrency(18.5))
    }
}
