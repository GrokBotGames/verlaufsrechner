package de.grokbotgames.rechner

import de.grokbotgames.rechner.engine.CalcModel
import de.grokbotgames.rechner.engine.CalcState
import de.grokbotgames.rechner.engine.Fmt
import de.grokbotgames.rechner.engine.Units
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class UnitsCalcTest {
    private fun conv(cat: String, v: String, from: String, to: String): String {
        val c = Units.categories.first { it.id == cat }
        val r = Units.convert(BigDecimal(v), c.units.first { it.symbol == from }, c.units.first { it.symbol == to })
        return Fmt.plain(r)
    }

    @Test fun units() {
        assertEquals("1.609344", conv("laenge", "1", "mi", "km"))
        assertEquals("2.54", conv("laenge", "1", "in", "cm"))
        assertEquals("100", conv("temperatur", "212", "°F", "°C"))
        assertEquals("-40", conv("temperatur", "-40", "°C", "°F"))
        assertEquals("273.15", conv("temperatur", "0", "°C", "K"))
        assertEquals("3.6", conv("geschwindigkeit", "1", "m/s", "km/h"))
        assertEquals("1", conv("flaeche", "10000", "m²", "ha"))
        assertEquals("1000", conv("volumen", "1", "m³", "l"))
        assertEquals("0.45359237", conv("gewicht", "1", "lb", "kg"))
        assertEquals("20", conv("verbrauch", "5", "l/100 km", "km/l"))
        assertEquals("5", conv("verbrauch", "20", "km/l", "l/100 km"))
        assertEquals("47.04291666", conv("verbrauch", "5", "l/100 km", "mpg US"))
    }

    private fun keys(vararg k: String): CalcState = k.fold(CalcState()) { s, key -> CalcModel.press(s, key) }

    @Test fun keypadBasics() {
        assertEquals("12+3", keys("1", "2", "+", "3").expr)
        assertEquals("5", keys("0", "5").expr)
        assertEquals("0,5", keys(",", "5").expr)
        assertEquals("1,5", keys("1", ",", "5", ",").expr)
        assertEquals("5×3", keys("5", "+", "×", "3").expr)
        assertEquals("5×−3", keys("5", "×", "−", "3").expr)
        assertEquals("−5", keys("5", "±").expr)
        assertEquals("5", keys("5", "±", "±").expr)
        assertEquals("2+(−3)", keys("2", "+", "3", "±").expr)
        assertEquals("2+3", keys("2", "+", "3", "±", "±").expr)
        assertEquals("12", keys("1", "2", "3", "⌫").expr)
        assertEquals("2×(3", keys("2", "(", "3").expr)
        assertEquals("2×(3)", keys("2", "(", "3", ")").expr)
        assertEquals("", keys("2", "AC").expr)
    }

    @Test fun equalsAndHistoryOutcome() {
        val (st, out) = CalcModel.equals(keys("1", "+", "2", "×", "3"))
        assertEquals("7", st.expr); assertEquals(true, st.fresh)
        assertEquals("1+2×3", out!!.expr); assertEquals(BigDecimal("7"), out.result)
        val (_, none) = CalcModel.equals(keys("5"))
        assertNull(none)
        val err = CalcModel.equals(keys("5", "÷", "0")).first
        assertNotNull(err.error)
        assertNotNull(CalcModel.equals(keys("5", "+")).first.error)
        // nach „=“ mit Operator weiterrechnen, mit Ziffer neu beginnen
        assertEquals("7×2", CalcModel.press(st, "×").let { CalcModel.press(it, "2") }.expr)
        assertEquals("4", CalcModel.press(st, "4").expr)
    }

    @Test fun previewAndInsert() {
        assertEquals(BigDecimal("7"), CalcModel.preview(keys("1", "+", "2", "×", "3", "+")))
        assertNull(CalcModel.preview(keys("1", "2")))
        val s = CalcModel.insertValue(keys("2", "+"), BigDecimal("-1.5"))
        assertEquals("2+(−1,5)", s.expr)
        assertEquals("1.060,66", Fmt.fixed(BigDecimal("1060.66")))
        assertEquals("916,67", CalcModel.insertValue(CalcState(), BigDecimal("916.67")).expr)
    }
}
