package de.grokbotgames.rechner

import de.grokbotgames.rechner.engine.CalcException
import de.grokbotgames.rechner.engine.ExprParser
import de.grokbotgames.rechner.engine.Fmt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.math.BigDecimal

class ParserTest {
    private fun ev(s: String) = Fmt.plain(ExprParser.evaluate(s))

    @Test fun basics() {
        assertEquals("7", ev("1+2×3"))
        assertEquals("9", ev("(1+2)×3"))
        assertEquals("2,5".replace(',', '.'), ev("5÷2"))
        assertEquals("-3", ev("−3"))
        assertEquals("-6", ev("2×−3"))
        assertEquals("5", ev("2−−3"))
    }

    @Test fun bigDecimalExact() {
        assertEquals("0.3", ev("0,1+0,2"))
        assertEquals("1.1", ev("0,7+0,4"))
        assertEquals("0.333333333333333", ev("1÷3"))
        assertEquals("4.35", ev("1,45×3"))
        assertEquals("1000000000000000000000", ev("10^21"))
    }

    @Test fun percent() {
        assertEquals("110", ev("100+10%"))
        assertEquals("90", ev("100−10%"))
        assertEquals("20", ev("200×10%"))
        assertEquals("0.5", ev("50%"))
        assertEquals("19", ev("(100+19%)−100"))
        assertEquals("119", ev("100+19%"))
        assertEquals("15", ev("10%×150"))
    }

    @Test fun powerAndRoots() {
        assertEquals("1024", ev("2^10"))
        assertEquals("-4", ev("−2^2"))
        assertEquals("0.25", ev("2^−2"))
        assertEquals("512", ev("2^3^2"))
        assertEquals("3", ev("√9"))
        assertEquals("3", ev("√(4+5)"))
        assertEquals("1.4142135623731", Fmt.plain(ExprParser.evaluate("√2")))
        assertEquals("120", ev("5!"))
        assertEquals("0.5", ev("sin(30)"))
        assertEquals("1", ev("log(10)"))
        assertEquals("6", ev("2(1+2)"))
        assertEquals("6.28318530717959", ev("2π"))
    }

    @Test fun errors() {
        assertThrows(CalcException::class.java) { ExprParser.evaluate("1÷0") }
        assertThrows(CalcException::class.java) { ExprParser.evaluate("√(−1)") }
        assertThrows(CalcException::class.java) { ExprParser.evaluate("2+") }
        assertThrows(CalcException::class.java) { ExprParser.evaluate("(2+3") }
        assertThrows(CalcException::class.java) { ExprParser.evaluate("2^99999") }
        assertThrows(CalcException::class.java) { ExprParser.evaluate("system(1)") }
        assertThrows(CalcException::class.java) { ExprParser.evaluate("1+abc") }
        assertThrows(CalcException::class.java) { ExprParser.evaluate("(".repeat(200) + "1" + ")".repeat(200)) }
        assertThrows(CalcException::class.java) { ExprParser.evaluate("1".repeat(600)) }
    }

    @Test fun injectionLooksHarmless() {
        for (bad in listOf("Runtime.getRuntime()", "1;2", "\"x\"", "\${1}", "1+1//2", "<script>")) {
            assertThrows(CalcException::class.java) { ExprParser.evaluate(bad) }
        }
    }

    @Test fun autoClose() {
        assertEquals("(2+3)", ExprParser.autoClose("(2+3", false))
        assertEquals("2", ExprParser.autoClose("2+", true))
        assertEquals("(2)", ExprParser.autoClose("(2×", true))
    }

    @Test fun formatting() {
        assertEquals("1.234,56", Fmt.fixed(BigDecimal("1234.56")))
        assertEquals("1.234.567,5", Fmt.num(BigDecimal("1234567.5")))
        assertEquals("−12,5", Fmt.num(BigDecimal("-12.5")))
        assertEquals("1.000,00 €", Fmt.money(BigDecimal("1000")))
        assertEquals(BigDecimal("1234.5"), Fmt.parse("1.234,5"))
        assertEquals(BigDecimal("1234.5"), Fmt.parse("1234,5"))
        assertEquals(null, Fmt.parse("abc"))
        assertEquals("1,5E+20", Fmt.input(BigDecimal("1.5E20")))
        assertEquals("1,5E+20", Fmt.input(ExprParser.evaluate("1,5E+20")))
    }
}
