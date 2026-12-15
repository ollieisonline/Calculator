/*
 * Copyright 2014 A.C.R. Development
 */
package acr.browser.lightning.calculator

import org.assertj.core.api.Assertions.assertThat
import org.junit.Test

class CalculatorEvaluatorTest {

    @Test
    fun `single number evaluates to itself`() {
        assertThat(CalculatorEvaluator.evaluate("1234")).isEqualTo("1234")
    }

    @Test
    fun `addition and subtraction are evaluated`() {
        assertThat(CalculatorEvaluator.evaluate("1+2")).isEqualTo("3")
        assertThat(CalculatorEvaluator.evaluate("10-4")).isEqualTo("6")
        assertThat(CalculatorEvaluator.evaluate("2-5")).isEqualTo("-3")
    }

    @Test
    fun `multiplication and division take precedence`() {
        assertThat(CalculatorEvaluator.evaluate("2+3×4")).isEqualTo("14")
        assertThat(CalculatorEvaluator.evaluate("10÷4")).isEqualTo("2.5")
        assertThat(CalculatorEvaluator.evaluate("2×3+4×5")).isEqualTo("26")
    }

    @Test
    fun `percent divides the preceding number by one hundred`() {
        assertThat(CalculatorEvaluator.evaluate("50+10%")).isEqualTo("50.1")
        assertThat(CalculatorEvaluator.evaluate("50%")).isEqualTo("0.5")
    }

    @Test
    fun `floating point rounding is cleaned up`() {
        assertThat(CalculatorEvaluator.evaluate("0.1+0.2")).isEqualTo("0.3")
    }

    @Test
    fun `unary minus is supported`() {
        assertThat(CalculatorEvaluator.evaluate("-4+6")).isEqualTo("2")
        assertThat(CalculatorEvaluator.evaluate("5×-2")).isEqualTo("-10")
    }

    @Test
    fun `division by zero returns null`() {
        assertThat(CalculatorEvaluator.evaluate("5÷0")).isNull()
    }

    @Test
    fun `incomplete expressions return null`() {
        assertThat(CalculatorEvaluator.evaluate("")).isNull()
        assertThat(CalculatorEvaluator.evaluate("5+")).isNull()
        assertThat(CalculatorEvaluator.evaluate("×5")).isNull()
    }

    @Test
    fun `pin hash is stable and default pin is valid when unset`() {
        val hash = PinLock.hash("9876")
        assertThat(PinLock.hash("9876")).isEqualTo(hash)
        assertThat(PinLock.hash("6789")).isNotEqualTo(hash)

        assertThat(PinLock.isPinValid("1234", "")).isTrue()
        assertThat(PinLock.isPinValid("4321", "")).isFalse()
        assertThat(PinLock.isPinValid("9876", hash)).isTrue()
        assertThat(PinLock.isPinValid("9877", hash)).isFalse()
    }
}
