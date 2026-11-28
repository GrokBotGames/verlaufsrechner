package de.grokbotgames.rechner.engine

import java.math.BigDecimal

/** Zustand und Tastenlogik des Standardrechners (reine Kotlin-Klasse, gut testbar). */
data class CalcState(
    val expr: String = "",
    /** true, wenn expr ein frisches Ergebnis ist (nächste Ziffer startet neu). */
    val fresh: Boolean = false,
    val error: String? = null,
    /** Ausdruck der letzten Berechnung (für die kleine Zeile oben). */
    val lastExpr: String = "",
)

/** Ein zu speichernder Verlaufseintrag, den eine Berechnung erzeugt. */
data class CalcOutcome(val expr: String, val result: BigDecimal)

object CalcModel {
    private val ops = "+−×÷^"
    private val funcOpens = listOf("sin(", "cos(", "tan(", "ln(", "log(", "√(")

    private fun lastIsDigit(s: String) = s.isNotEmpty() && s.last() in '0'..'9'
    private fun endsWithValue(s: String) = s.isNotEmpty() && (s.last() in '0'..'9' || s.last() in ")%!π,")
    private fun openCount(s: String) = s.count { it == '(' } - s.count { it == ')' }

    private fun trailingNumber(s: String): String {
        var i = s.length
        while (i > 0 && (s[i - 1] in '0'..'9' || s[i - 1] == ',')) i--
        return s.substring(i)
    }

    fun press(st: CalcState, key: String): CalcState {
        val s0 = st.copy(error = null)
        return when (key) {
            "AC" -> CalcState()
            "⌫" -> backspace(s0)
            "," -> comma(s0)
            "±" -> sign(s0)
            "(" -> openParen(s0)
            ")" -> {
                val e = s0.expr
                if (openCount(e) > 0 && endsWithValue(e)) s0.copy(expr = e + ")", fresh = false) else s0
            }
            "%" -> if (lastIsDigit(s0.expr) || s0.expr.endsWith(")")) s0.copy(expr = s0.expr + "%", fresh = false) else s0
            "!" -> if (lastIsDigit(s0.expr) || s0.expr.endsWith(")")) s0.copy(expr = s0.expr + "!", fresh = false) else s0
            "x²" -> if (endsWithValue(s0.expr)) s0.copy(expr = s0.expr + "^2", fresh = false) else s0
            "π" -> {
                if (s0.fresh || s0.expr.isEmpty()) s0.copy(expr = "π", fresh = false) else s0.copy(expr = s0.expr + "π")
            }
            "sin(", "cos(", "tan(", "ln(", "log(", "√(" -> func(s0, key)
            "+", "−", "×", "÷", "^" -> operator(s0, key)
            in "0".."9" -> digit(s0, key)
            else -> s0
        }
    }

    private fun digit(st: CalcState, d: String): CalcState {
        if (st.fresh || st.expr.isEmpty()) return st.copy(expr = d, fresh = false)
        val e = st.expr
        if (e.endsWith(")") || e.endsWith("%") || e.endsWith("!") || e.endsWith("π")) return st.copy(expr = "$e×$d")
        val tn = trailingNumber(e)
        if (tn == "0") return st.copy(expr = e.dropLast(1) + d)
        if (tn.length >= 30) return st
        return st.copy(expr = e + d)
    }

    private fun comma(st: CalcState): CalcState {
        if (st.fresh || st.expr.isEmpty()) return st.copy(expr = "0,", fresh = false)
        val e = st.expr
        if (!lastIsDigit(e)) {
            return if (e.endsWith(",")) st else st.copy(expr = if (e.endsWith(")") || e.endsWith("%")) "$e×0," else e + "0,")
        }
        return if (trailingNumber(e).contains(',')) st else st.copy(expr = "$e,")
    }

    private fun operator(st: CalcState, op: String): CalcState {
        val e = st.expr
        if (e.isEmpty()) return if (op == "−") st.copy(expr = "−") else st
        if (e == "−") return st
        val last = e.last()
        if (last == '(') return if (op == "−") st.copy(expr = e + "−", fresh = false) else st
        if (last in ops) {
            if (op == "−" && last in "×÷^") return st.copy(expr = e + "−", fresh = false)
            if (op == "−" && last == '−' && e.length >= 2 && e[e.length - 2] in "×÷^") return st
            val base = e.trimEnd('+', '−', '×', '÷', '^')
            val keep = base.isEmpty() || base.endsWith("(")
            return st.copy(expr = if (keep) base + (if (op == "−") "−" else "") else base + op, fresh = false)
        }
        return st.copy(expr = e + op, fresh = false)
    }

    private fun openParen(st: CalcState): CalcState {
        if (st.fresh || st.expr.isEmpty()) return st.copy(expr = "(", fresh = false)
        val e = st.expr
        return if (endsWithValue(e) && !e.endsWith(",")) st.copy(expr = "$e×(") else st.copy(expr = "$e(")
    }

    private fun func(st: CalcState, f: String): CalcState {
        if (st.fresh && st.expr.isNotEmpty()) return st.copy(expr = f + st.expr + ")", fresh = false)
        val e = st.expr
        if (endsWithValue(e) && !e.endsWith(",")) return st.copy(expr = "$e×$f")
        return st.copy(expr = e + f)
    }

    private fun backspace(st: CalcState): CalcState {
        val e = st.expr
        if (e.isEmpty()) return st
        for (f in funcOpens) if (e.endsWith(f)) return st.copy(expr = e.dropLast(f.length), fresh = false)
        return st.copy(expr = e.dropLast(1), fresh = false)
    }

    private val plainNumber = Regex("^−?[0-9]+(,[0-9]*)?(E[+−]?[0-9]+)?$")

    private fun sign(st: CalcState): CalcState {
        val e = st.expr
        if (e.isEmpty()) return st.copy(expr = "−")
        if (plainNumber.matches(e)) {
            return st.copy(expr = if (e.startsWith("−")) e.drop(1) else "−$e", fresh = st.fresh)
        }
        // (−123) → 123
        val unwrap = Regex("^(.*)\\(−([0-9]+(,[0-9]*)?)\\)$").find(e)
        if (unwrap != null) return st.copy(expr = unwrap.groupValues[1] + unwrap.groupValues[2], fresh = false)
        val tn = trailingNumber(e)
        if (tn.isNotEmpty() && lastIsDigit(e)) {
            val head = e.dropLast(tn.length)
            if (head.endsWith("−") && (head.length == 1 || head.dropLast(1).last() in "(+−×÷^")) {
                // …×−5 → …×5
                return st.copy(expr = head.dropLast(1) + tn, fresh = false)
            }
            return st.copy(expr = "$head(−$tn)", fresh = false)
        }
        val last = e.last()
        if (last in "+−×÷^(") return st.copy(expr = e + "−", fresh = false)
        return st
    }

    /** Führt „=“ aus. Gibt neuen Zustand und ggf. den zu speichernden Eintrag zurück. */
    fun equals(st: CalcState): Pair<CalcState, CalcOutcome?> {
        val e = st.expr
        if (e.isEmpty()) return st to null
        if (e.last() in ops) return st.copy(error = "Ausdruck unvollständig") to null
        return try {
            val closed = ExprParser.autoClose(e, dropTrailingOperator = false)
            val r = ExprParser.evaluate(closed)
            val trivial = plainNumber.matches(e)
            val ns = CalcState(expr = Fmt.input(r), fresh = true, lastExpr = if (trivial) st.lastExpr else closed)
            ns to (if (trivial) null else CalcOutcome(closed, Fmt.clean(r)))
        } catch (ex: CalcException) {
            st.copy(error = ex.message) to null
        } catch (ex: ArithmeticException) {
            st.copy(error = "Rechenfehler") to null
        }
    }

    /** Live-Vorschau des Ergebnisses; null wenn (noch) nicht berechenbar oder trivial. */
    fun preview(st: CalcState): BigDecimal? {
        val e = st.expr
        if (e.isEmpty() || st.fresh || plainNumber.matches(e)) return null
        return try {
            ExprParser.evaluate(ExprParser.autoClose(e, dropTrailingOperator = true))
        } catch (_: Exception) { null }
    }

    /** Wert aus dem Verlauf übernehmen (Antippen eines Eintrags). */
    fun insertValue(st: CalcState, value: BigDecimal): CalcState {
        val txt = Fmt.input(value)
        val neg = txt.startsWith("−")
        val e = st.expr
        if (st.fresh || e.isEmpty()) return CalcState(expr = txt, fresh = false, lastExpr = st.lastExpr)
        val needsOp = endsWithValue(e) && !e.endsWith(",")
        val lit = if (neg) "(" + txt + ")" else txt
        return st.copy(expr = if (needsOp) "$e×$lit" else e + lit, error = null, fresh = false)
    }
}
