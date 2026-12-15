/*
 * Copyright 2014 A.C.R. Development
 */
package acr.browser.lightning.calculator

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.ln

/**
 * Evaluates the arithmetic expressions typed into the calculator disguise.
 */
object CalculatorEvaluator {

    private const val MAX_SIGNIFICANT_DIGITS = 12

    private sealed interface Token {
        data class Number(val value: Double) : Token
        data class Operator(val symbol: Char) : Token
    }

    /**
     * Evaluates the expression and returns the formatted result, or null if the
     * expression is incomplete or invalid.
     */
    fun evaluate(expression: String): String? {
        if (expression.isBlank()) {
            return null
        }
        val tokens = tokenize(expression) ?: return null
        val rpn = toReversePolishNotation(tokens)
        val result = evaluateReversePolishNotation(rpn) ?: return null
        return format(result)
    }

    private fun tokenize(expression: String): List<Token>? {
        val tokens = mutableListOf<Token>()
        var index = 0
        var sign = 1.0
        var expectOperand = true
        while (index < expression.length) {
            val char = expression[index]
            when {
                char.isDigit() || char == '.' -> {
                    val start = index
                    while (index < expression.length && (expression[index].isDigit() || expression[index] == '.')) {
                        index++
                    }
                    val value = expression.substring(start, index).toDoubleOrNull() ?: return null
                    tokens.add(Token.Number(sign * value))
                    sign = 1.0
                    expectOperand = false
                }

                char == '%' -> {
                    val last = tokens.lastOrNull() as? Token.Number ?: return null
                    tokens[tokens.lastIndex] = Token.Number(last.value / 100.0)
                    index++
                }

                char == '+' || char == '-' || char == '×' || char == '÷' -> {
                    if (expectOperand) {
                        when (char) {
                            '-' -> sign = -sign
                            '+' -> Unit
                            else -> return null
                        }
                    } else {
                        tokens.add(Token.Operator(char))
                        expectOperand = true
                    }
                    index++
                }

                char.isWhitespace() -> index++

                else -> return null
            }
        }
        if (tokens.isEmpty() || expectOperand) {
            return null
        }
        return tokens
    }

    private fun precedence(symbol: Char): Int = when (symbol) {
        '×', '÷' -> 2
        else -> 1
    }

    private fun toReversePolishNotation(tokens: List<Token>): List<Token> {
        val output = mutableListOf<Token>()
        val operators = ArrayDeque<Token.Operator>()
        for (token in tokens) {
            when (token) {
                is Token.Number -> output.add(token)
                is Token.Operator -> {
                    while (operators.isNotEmpty() && precedence(operators.last().symbol) >= precedence(token.symbol)) {
                        output.add(operators.removeLast())
                    }
                    operators.addLast(token)
                }
            }
        }
        while (operators.isNotEmpty()) {
            output.add(operators.removeLast())
        }
        return output
    }

    private fun evaluateReversePolishNotation(rpn: List<Token>): Double? {
        val stack = ArrayDeque<Double>()
        for (token in rpn) {
            when (token) {
                is Token.Number -> stack.addLast(token.value)

                is Token.Operator -> {
                    val right = stack.removeLastOrNull() ?: return null
                    val left = stack.removeLastOrNull() ?: return null
                    val value = when (token.symbol) {
                        '+' -> left + right
                        '-' -> left - right
                        '×' -> left * right
                        '÷' -> if (right == 0.0) return null else left / right
                        else -> return null
                    }
                    stack.addLast(value)
                }
            }
        }
        if (stack.size != 1) {
            return null
        }
        return stack.removeLast()
    }

    private fun format(value: Double): String? {
        if (value.isNaN() || value.isInfinite()) {
            return null
        }
        if (abs(value) < 1e15) {
            val integerDigits = ln(abs(value).coerceAtLeast(1.0)).div(ln(10.0)).toInt() + 1
            val scale = (MAX_SIGNIFICANT_DIGITS - integerDigits).coerceIn(0, MAX_SIGNIFICANT_DIGITS)
            return BigDecimal(value)
                .setScale(scale, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString()
        }
        return BigDecimal(value).stripTrailingZeros().toPlainString()
    }
}
