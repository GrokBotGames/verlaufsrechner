package de.grokbotgames.rechner.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

class CalcException(message: String) : Exception(message)

/**
 * Eigener, sicherer Ausdrucksparser (kein eval, keine Script-Engine).
 * Rekursiver Abstieg über BigDecimal. Unterstützt + − × ÷ ^ ! % ( ) √ π sin cos tan ln log sqrt.
 * Prozent: „100 + 10 %“ = 110, „200 × 10 %“ = 20, „50 %“ = 0,5.
 */
object ExprParser {
    val MC = MathContext(34, RoundingMode.HALF_UP)
    private const val MAX_LEN = 500
    private const val MAX_DEPTH = 60

    private class V(val n: BigDecimal, val pct: Boolean = false)

    fun evaluate(input: String): BigDecimal {
        if (input.length > MAX_LEN) throw CalcException("Ausdruck zu lang")
        val p = P(input)
        val v = p.parseExpr()
        p.skipWs()
        if (!p.atEnd()) throw CalcException("Unerwartetes Zeichen „${p.peek()}“")
        return v.n
    }

    /** Fehlende schließende Klammern ergänzen, abschließende Operatoren entfernen (für Vorschau). */
    fun autoClose(expr: String, dropTrailingOperator: Boolean): String {
        var s = expr.trim()
        if (dropTrailingOperator) {
            while (s.isNotEmpty() && s.last() in "+−-×÷*/^(") s = s.dropLast(1)
        }
        val open = s.count { it == '(' } - s.count { it == ')' }
        return if (open > 0) s + ")".repeat(open) else s
    }

    private class P(val s: String) {
        var i = 0
        var depth = 0

        fun atEnd() = i >= s.length
        fun peek(): Char = if (i < s.length) s[i] else '\u0000'
        fun skipWs() { while (i < s.length && s[i] == ' ') i++ }

        fun parseExpr(): V {
            if (++depth > MAX_DEPTH) throw CalcException("Zu viele Klammern")
            var left = parseTerm()
            while (true) {
                skipWs()
                val c = peek()
                if (c == '+' || c == '−' || c == '-') {
                    i++
                    val right = parseTerm()
                    val delta = if (right.pct) left.n.multiply(right.n, MC) else right.n
                    left = V(if (c == '+') left.n.add(delta, MC) else left.n.subtract(delta, MC))
                } else break
            }
            depth--
            return left
        }

        private fun startsFactor(): Boolean {
            skipWs()
            val c = peek()
            return c == '(' || c == 'π' || c == '√' || c in 'a'..'z'
        }

        fun parseTerm(): V {
            var left = parseUnary()
            while (true) {
                skipWs()
                val c = peek()
                if (c == '×' || c == '*' || c == '÷' || c == '/' || c == ':') {
                    i++
                    val right = parseUnary()
                    left = if (c == '×' || c == '*') V(left.n.multiply(right.n, MC))
                    else {
                        if (right.n.signum() == 0) throw CalcException("Division durch 0")
                        V(left.n.divide(right.n, MC))
                    }
                } else if (startsFactor()) {
                    // implizite Multiplikation: 2(3+4), 2π, 3√9
                    val right = parseUnary()
                    left = V(left.n.multiply(right.n, MC))
                } else break
            }
            return left
        }

        fun parseUnary(): V {
            skipWs()
            val c = peek()
            if (c == '−' || c == '-') { i++; val v = parseUnary(); return V(v.n.negate(), v.pct) }
            if (c == '+') { i++; return parseUnary() }
            return parsePower()
        }

        fun parsePower(): V {
            val base = parsePostfix()
            skipWs()
            if (peek() == '^') {
                i++
                if (++depth > MAX_DEPTH) throw CalcException("Zu viele Potenzen")
                val exp = parseUnary()
                depth--
                return V(power(base.n, exp.n))
            }
            return base
        }

        fun parsePostfix(): V {
            var v = parsePrimary()
            while (true) {
                skipWs()
                val c = peek()
                if (c == '!') { i++; v = V(factorial(v.n)) }
                else if (c == '%') { i++; v = V(v.n.divide(BigDecimal(100), MC), true) }
                else break
            }
            return v
        }

        fun parsePrimary(): V {
            skipWs()
            val c = peek()
            when {
                c.isDigit() || c == ',' || c == '.' -> return V(number())
                c == '(' -> {
                    i++
                    val v = parseExpr()
                    skipWs()
                    if (peek() != ')') throw CalcException("Klammer nicht geschlossen")
                    i++
                    return V(v.n)
                }
                c == 'π' -> { i++; return V(BigDecimal("3.141592653589793238462643383279503")) }
                c == '√' -> { i++; val v = parseFuncArg(); return V(sqrt(v)) }
                c in 'a'..'z' -> {
                    val start = i
                    while (i < s.length && s[i] in 'a'..'z') i++
                    val name = s.substring(start, i)
                    val arg = parseFuncArg()
                    return V(func(name, arg))
                }
                c == '\u0000' -> throw CalcException("Ausdruck unvollständig")
                else -> throw CalcException("Unerwartetes Zeichen „$c“")
            }
        }

        private fun parseFuncArg(): BigDecimal {
            skipWs()
            return if (peek() == '(') {
                i++
                val v = parseExpr()
                skipWs()
                if (peek() != ')') throw CalcException("Klammer nicht geschlossen")
                i++
                v.n
            } else parsePostfix().n
        }

        fun number(): BigDecimal {
            val start = i
            var seenSep = false
            while (i < s.length) {
                val ch = s[i]
                if (ch.isDigit() && ch in '0'..'9') i++
                else if ((ch == ',' || ch == '.') && !seenSep) { seenSep = true; i++ }
                else break
            }
            var text = s.substring(start, i).replace(',', '.')
            if (text == ".") throw CalcException("Ungültige Zahl")
            if (text.endsWith(".")) text += "0"
            if (text.startsWith(".")) text = "0$text"
            if (peek() == 'E' && (i + 1 < s.length)) {
                var j = i + 1
                if (s[j] == '+' || s[j] == '−' || s[j] == '-') j++
                val ds = j
                while (j < s.length && s[j] in '0'..'9') j++
                if (j > ds) {
                    val expText = s.substring(i + 1, j).replace('−', '-')
                    val e = expText.toIntOrNull() ?: throw CalcException("Exponent zu groß")
                    if (e > 300 || e < -300) throw CalcException("Exponent zu groß")
                    text += "E$e"
                    i = j
                }
            }
            if (text.length > 80) throw CalcException("Zahl zu lang")
            return try { BigDecimal(text) } catch (_: NumberFormatException) { throw CalcException("Ungültige Zahl") }
        }
    }

    fun sqrt(x: BigDecimal): BigDecimal {
        if (x.signum() < 0) throw CalcException("Wurzel aus negativer Zahl")
        if (x.signum() == 0) return BigDecimal.ZERO
        // Newton-Verfahren mit hoher Genauigkeit (BigDecimal.sqrt gibt es erst ab Android 13)
        val mc = MathContext(40, RoundingMode.HALF_EVEN)
        var g = BigDecimal(Math.sqrt(x.toDouble()).takeIf { it.isFinite() && it > 0 } ?: 1.0)
        val two = BigDecimal(2)
        repeat(60) {
            val next = g.add(x.divide(g, mc), mc).divide(two, mc)
            if (next.compareTo(g) == 0) return round(next)
            g = next
        }
        return round(g)
    }

    private fun round(x: BigDecimal) = x.round(MathContext(30, RoundingMode.HALF_UP))

    fun power(b: BigDecimal, e: BigDecimal): BigDecimal {
        if (e.signum() == 0) return BigDecimal.ONE
        val isInt = e.stripTrailingZeros().scale() <= 0
        if (isInt) {
            val n = try { e.toBigIntegerExact().intValueExact() } catch (_: ArithmeticException) { throw CalcException("Exponent zu groß") }
            if (kotlin.math.abs(n) > 999) throw CalcException("Exponent zu groß")
            if (b.signum() == 0 && n < 0) throw CalcException("Division durch 0")
            return if (n >= 0) b.pow(n, MC) else BigDecimal.ONE.divide(b.pow(-n, MC), MC)
        }
        if (b.signum() < 0) throw CalcException("Potenz mit negativer Basis")
        if (b.signum() == 0) return BigDecimal.ZERO
        val r = Math.pow(b.toDouble(), e.toDouble())
        return fromDouble(r)
    }

    private fun factorial(x: BigDecimal): BigDecimal {
        val isInt = x.stripTrailingZeros().scale() <= 0
        if (!isInt || x.signum() < 0) throw CalcException("Fakultät nur für ganze Zahlen ≥ 0")
        val n = try { x.toBigIntegerExact().intValueExact() } catch (_: ArithmeticException) { throw CalcException("Zahl zu groß") }
        if (n > 170) throw CalcException("Zahl zu groß")
        var r = BigDecimal.ONE
        for (k in 2..n) r = r.multiply(BigDecimal(k))
        return r
    }

    private fun fromDouble(d: Double): BigDecimal {
        if (!d.isFinite()) throw CalcException("Ergebnis nicht definiert")
        return BigDecimal(d).round(MathContext(14, RoundingMode.HALF_UP))
    }

    private fun func(name: String, x: BigDecimal): BigDecimal {
        val d = x.toDouble()
        return when (name) {
            "sqrt" -> sqrt(x)
            "sin" -> fromDouble(Math.sin(Math.toRadians(d)))
            "cos" -> fromDouble(Math.cos(Math.toRadians(d)))
            "tan" -> {
                val r = x.remainder(BigDecimal(180))
                if (r.abs().compareTo(BigDecimal(90)) == 0) throw CalcException("tan nicht definiert")
                fromDouble(Math.tan(Math.toRadians(d)))
            }
            "ln" -> { if (x.signum() <= 0) throw CalcException("ln nur für Zahlen > 0"); fromDouble(Math.log(d)) }
            "log" -> { if (x.signum() <= 0) throw CalcException("log nur für Zahlen > 0"); fromDouble(Math.log10(d)) }
            else -> throw CalcException("Unbekannte Funktion „$name“")
        }
    }
}
