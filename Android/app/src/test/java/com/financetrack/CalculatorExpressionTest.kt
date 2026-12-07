package com.financetrack

import com.financetrack.ui.CalculatorExpression
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculatorExpressionTest {
    @Test
    fun `adds multiple expenses`() {
        assertEquals(245.5, CalculatorExpression.evaluate("120 + 45.5 + 80") ?: 0.0, 0.001)
    }

    @Test
    fun `respects multiplication and division precedence`() {
        assertEquals(14.0, CalculatorExpression.evaluate("2 + 3 * 4") ?: 0.0, 0.001)
        assertEquals(5.0, CalculatorExpression.evaluate("(10 + 10) / 4") ?: 0.0, 0.001)
    }

    @Test
    fun `handles unicode operators and negatives`() {
        assertEquals(15.0, CalculatorExpression.evaluate("5 × 3") ?: 0.0, 0.001)
        assertEquals(-5.0, CalculatorExpression.evaluate("-10 ÷ 2") ?: 0.0, 0.001)
    }

    @Test
    fun `rejects invalid expressions`() {
        assertNull(CalculatorExpression.evaluate("10 / 0"))
        assertNull(CalculatorExpression.evaluate("1 +"))
        assertNull(CalculatorExpression.evaluate("abc"))
    }
}
