package com.example.service

/**
 * Recursive-descent safe arithmetic evaluator for inline amount expressions
 * like "2500+1500", "10 000*2-3500", "(1500+500)/2", or "12,5*3".
 * Never invokes any script engine or reflection.
 */
object SafeCalculator {
    fun evaluate(rawInput: String): Double? {
        val cleaned = rawInput
            .replace(" ", "")
            .replace("\u00A0", "")
            .replace(",", ".")
            .replace("×", "*")
            .replace("x", "*")
            .replace("X", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("–", "-")
            .trim()
        if (cleaned.isEmpty()) return null
        if (!cleaned.all { it.isDigit() || it in ".+-*/()" }) return null
        return try {
            val parser = Parser(cleaned)
            val result = parser.parseExpression()
            if (parser.hasMore() || result.isNaN() || result.isInfinite()) null else result
        } catch (_: Exception) {
            null
        }
    }

    fun hasOperator(input: String): Boolean {
        val trimmed = input.trim().removePrefix("-").removePrefix("+")
        return trimmed.any { it in "+-*/×÷−" }
    }

    private class Parser(private val src: String) {
        private var pos = 0

        fun hasMore(): Boolean = pos < src.length

        private fun peek(): Char? = if (pos < src.length) src[pos] else null

        private fun consume(): Char = src[pos++]

        fun parseExpression(): Double {
            var value = parseTerm()
            while (true) {
                when (peek()) {
                    '+' -> {
                        consume()
                        value += parseTerm()
                    }
                    '-' -> {
                        consume()
                        value -= parseTerm()
                    }
                    else -> return value
                }
            }
        }

        private fun parseTerm(): Double {
            var value = parseFactor()
            while (true) {
                when (peek()) {
                    '*' -> {
                        consume()
                        value *= parseFactor()
                    }
                    '/' -> {
                        consume()
                        val divisor = parseFactor()
                        if (divisor == 0.0) throw ArithmeticException("Division by zero")
                        value /= divisor
                    }
                    else -> return value
                }
            }
        }

        private fun parseFactor(): Double {
            return when (peek()) {
                '+' -> {
                    consume()
                    parseFactor()
                }
                '-' -> {
                    consume()
                    -parseFactor()
                }
                '(' -> {
                    consume()
                    val v = parseExpression()
                    if (peek() != ')') throw IllegalArgumentException("Unclosed parenthesis")
                    consume()
                    v
                }
                else -> parseNumber()
            }
        }

        private fun parseNumber(): Double {
            val start = pos
            var dotSeen = false
            while (hasMore()) {
                val c = peek()!!
                when {
                    c.isDigit() -> consume()
                    c == '.' && !dotSeen -> {
                        dotSeen = true
                        consume()
                    }
                    else -> break
                }
            }
            if (pos == start) throw IllegalArgumentException("Expected number")
            return src.substring(start, pos).toDouble()
        }
    }
}
