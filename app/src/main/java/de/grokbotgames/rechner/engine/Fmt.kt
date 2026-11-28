package de.grokbotgames.rechner.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Deutsches Zahlenformat (1.234,56) und sicheres Einlesen von Eingaben. */
object Fmt {
    private val symbols = DecimalFormatSymbols(Locale.GERMANY)

    private fun df(pattern: String) = DecimalFormat(pattern, symbols).apply { roundingMode = RoundingMode.HALF_UP }

    /** Zahl auf 15 gültige Stellen runden und überflüssige Nullen entfernen. */
    fun clean(x: BigDecimal): BigDecimal {
        if (x.signum() == 0) return BigDecimal.ZERO
        val r = x.round(MathContext(15, RoundingMode.HALF_UP)).stripTrailingZeros()
        return if (r.scale() < 0) r.setScale(0) else r
    }

    /** Maschinenlesbar (Punkt als Dezimaltrenner, ohne Tausender), für Verlauf-Wert. */
    fun plain(x: BigDecimal): String {
        val c = clean(x)
        return c.toPlainString()
    }

    /** Zeichenkette im Rechner-Eingabeformat (Komma, ohne Tausender, ggf. E-Schreibweise). */
    fun input(x: BigDecimal): String {
        val c = clean(x)
        if (c.signum() == 0) return "0"
        val abs = c.abs()
        val s = if (abs >= BigDecimal("1E15") || abs < BigDecimal("1E-9")) {
            val st = c.stripTrailingZeros()
            val unscaled = st.unscaledValue().abs().toString()
            val exp = unscaled.length - 1 - st.scale()
            val mant = if (unscaled.length > 1) unscaled[0] + "," + unscaled.substring(1) else unscaled
            (if (c.signum() < 0) "-" else "") + mant + "E" + (if (exp >= 0) "+" else "") + exp
        } else c.toPlainString()
        return s.replace('.', ',').replace('-', '−')
    }

    /** Anzeige mit Tausenderpunkt und höchstens [maxDec] Nachkommastellen. */
    fun num(x: BigDecimal, maxDec: Int = 10, thousands: Boolean = true): String {
        val c = clean(x)
        if (c.signum() != 0 && (c.abs() >= BigDecimal("1E15") || c.abs() < BigDecimal("1E-9"))) return input(c)
        val pattern = (if (thousands) "#,##0" else "0") + if (maxDec > 0) "." + "#".repeat(maxDec) else ""
        val out = df(pattern).format(c.setScale(maxDec.coerceAtMost(15), RoundingMode.HALF_UP))
        return fixMinus(out)
    }

    /** Immer genau [dec] Nachkommastellen. */
    fun fixed(x: BigDecimal, dec: Int = 2, thousands: Boolean = true): String {
        val pattern = (if (thousands) "#,##0" else "0") + if (dec > 0) "." + "0".repeat(dec) else ""
        val out = df(pattern).format(x.setScale(dec, RoundingMode.HALF_UP))
        return fixMinus(out)
    }

    fun money(x: BigDecimal): String = fixed(x, 2) + " €"

    fun percent(x: BigDecimal, dec: Int = 4): String = num(x, dec) + " %"

    private fun fixMinus(s: String): String = if (s.startsWith("-") ) "−" + s.substring(1) else s

    /** Eingabefeld-Text („1234,5“ / „1.234,5“ / „-3“) → BigDecimal oder null. */
    fun parse(text: String): BigDecimal? {
        var t = text.trim().replace(" ", "").replace('−', '-')
        if (t.isEmpty() || t == "-" || t == "," || t == ".") return null
        t = if (t.contains(',')) t.replace(".", "").replace(',', '.') else t
        if (t.count { it == '.' } > 1) return null
        if (t.length > 40) return null
        return try { BigDecimal(t) } catch (_: NumberFormatException) { null }
    }

    /** Filter für Zahlenfelder: nur Ziffern, höchstens ein Komma, optional führendes Minus. */
    fun filterInput(raw: String, signed: Boolean): String {
        val sb = StringBuilder()
        var comma = false
        for ((i, ch) in raw.withIndex()) {
            when {
                ch.isDigit() && ch in '0'..'9' -> sb.append(ch)
                (ch == ',' || ch == '.') && !comma -> { sb.append(','); comma = true }
                (ch == '-' || ch == '−') && signed && sb.isEmpty() && i == 0 -> sb.append('-')
            }
        }
        return sb.toString().take(24)
    }
}
