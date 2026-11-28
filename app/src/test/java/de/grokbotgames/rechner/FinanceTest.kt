package de.grokbotgames.rechner

import de.grokbotgames.rechner.engine.CalcException
import de.grokbotgames.rechner.engine.Finance
import de.grokbotgames.rechner.engine.Finance.Interval
import de.grokbotgames.rechner.engine.Finance.LoanGiven
import de.grokbotgames.rechner.engine.Finance.TimeUnit
import de.grokbotgames.rechner.engine.Finance.Unknown
import de.grokbotgames.rechner.engine.Fmt
import de.grokbotgames.rechner.engine.cents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

private fun d(s: String) = BigDecimal(s)

class FinanceTest {

    // ── Annuität: Referenzwerte aus gängigen Darlehensrechnern ──
    @Test fun annuityReferenceValues() {
        assertEquals(d("1060.66"), Finance.annuityPayment(d("100000"), d("5"), 120).cents())
        assertEquals(d("954.83"), Finance.annuityPayment(d("200000"), d("4"), 360).cents())
        assertEquals(d("1501.87"), Finance.annuityPayment(d("300000"), d("3.5"), 300).cents())
        assertEquals(d("833.33"), Finance.annuityPayment(d("10000"), d("0"), 12).cents())
    }

    @Test fun loanByDuration() {
        val l = Finance.loan(d("100000"), d("5"), LoanGiven.LAUFZEIT, d("10"), null, null)
        assertEquals(d("1060.66"), l.rate)
        assertEquals(120, l.monate)
        assertEquals(d("27278.47"), l.gesamtzinsen)
        assertEquals(10, l.rows.size)
        assertEquals(BigDecimal.ZERO.setScale(2), l.rows.last().restschuld.setScale(2))
        // Summe Tilgung = Darlehensbetrag
        assertEquals(d("100000.00"), l.rows.fold(BigDecimal.ZERO) { a, r -> a + r.tilgung }.setScale(2))
    }

    @Test fun loanByInitialRepayment() {
        // 200.000 €, 3,5 % Soll, 2 % Anfangstilgung → Rate 5,5 % · 200.000 / 12 = 916,67
        val l = Finance.loan(d("200000"), d("3.5"), LoanGiven.TILGUNG, d("2"), null, 10)
        assertEquals(d("916.67"), l.rate)
        assertEquals(d("152188.73"), l.restschuldNachBindung)
        assertEquals(348, l.monate)
        assertEquals(d("2.00"), l.anfangstilgungProzent.setScale(2, java.math.RoundingMode.HALF_UP))
        // Restschuld erste Jahresreihe: nach 12 Monaten ca. 195.9xx
        assertTrue(l.rows[0].restschuld > d("195000") && l.rows[0].restschuld < d("196500"))
    }

    @Test fun loanByRateAndSpecialRepayment() {
        val plain = Finance.loan(d("200000"), d("3.5"), LoanGiven.RATE, d("916.67"), null, null)
        val sonder = Finance.loan(d("200000"), d("3.5"), LoanGiven.RATE, d("916.67"), d("5000"), null)
        assertTrue(sonder.monate < plain.monate)
        assertTrue(sonder.gesamtzinsen < plain.gesamtzinsen)
        assertEquals(d("118394.80"), plain.gesamtzinsen)
        assertEquals(203, sonder.monate)
        assertTrue(sonder.sondertilgungGesamt > BigDecimal.ZERO)
    }

    @Test fun loanErrors() {
        // Rate unter Zinsen: 200.000 · 3,5 %/12 = 583,33
        assertThrows(CalcException::class.java) { Finance.loan(d("200000"), d("3.5"), LoanGiven.RATE, d("500"), null, null) }
        assertThrows(CalcException::class.java) { Finance.loan(d("0"), d("3.5"), LoanGiven.RATE, d("500"), null, null) }
        assertThrows(CalcException::class.java) { Finance.loan(d("1000"), d("3"), LoanGiven.LAUFZEIT, d("0"), null, null) }
    }

    @Test fun zeroInterestLoan() {
        val l = Finance.loan(d("12000"), d("0"), LoanGiven.LAUFZEIT, d("1"), null, null)
        assertEquals(d("1000.00"), l.rate)
        assertEquals(d("0.00"), l.gesamtzinsen.setScale(2))
    }

    // ── Sparplan / Zinseszins ──
    @Test fun compoundInterest() {
        val s = Finance.savings(d("10000"), BigDecimal.ZERO, d("5"), d("10"), Interval.JAEHRLICH, false)
        assertEquals(d("16288.95"), s.endkapital)       // 10.000 · 1,05^10
        assertEquals(d("10000.00"), s.eingezahlt)
        assertEquals(10, s.rows.size)
        assertEquals(d("10500.00"), s.rows[0].c)
    }

    @Test fun savingsPlan() {
        assertEquals(d("14724.98"), Finance.savings(BigDecimal.ZERO, d("100"), d("4"), d("10"), Interval.MONATLICH, false).endkapital)
        assertEquals(d("14774.06"), Finance.savings(BigDecimal.ZERO, d("100"), d("4"), d("10"), Interval.MONATLICH, true).endkapital)
        assertEquals(d("12000.00"), Finance.savings(BigDecimal.ZERO, d("100"), d("0"), d("10"), Interval.JAEHRLICH, false).endkapital)
        assertEquals(d("74406.18"), Finance.savings(d("5000"), d("200"), d("3"), d("20"), Interval.JAEHRLICH, false).endkapital)
    }

    @Test fun savingsIntervalsOrdered() {
        val y = Finance.savings(d("10000"), BigDecimal.ZERO, d("6"), d("5"), Interval.JAEHRLICH, false).endkapital
        val m = Finance.savings(d("10000"), BigDecimal.ZERO, d("6"), d("5"), Interval.MONATLICH, false).endkapital
        assertTrue(m > y)
        assertEquals(d("13488.50"), m) // 10.000 · (1+0,06/12)^60
    }

    // ── Einfache Zinsen ──
    @Test fun simpleInterest() {
        val z = Finance.simpleInterest(Unknown.ZINSEN, d("10000"), d("3"), d("2"), TimeUnit.JAHRE, null)
        assertEquals(d("600.00"), z.zinsen.cents())
        assertEquals(d("10600.00"), z.endkapital.cents())
        assertEquals(d("10000.00"), Finance.simpleInterest(Unknown.KAPITAL, null, d("3"), d("2"), TimeUnit.JAHRE, d("600")).kapital.cents())
        assertEquals(d("3.00"), Finance.simpleInterest(Unknown.ZINSSATZ, d("10000"), null, d("2"), TimeUnit.JAHRE, d("600")).zinssatz.setScale(2))
        assertEquals(d("2.00"), Finance.simpleInterest(Unknown.LAUFZEIT, d("10000"), d("3"), null, TimeUnit.JAHRE, d("600")).laufzeit.setScale(2))
        // 90 Tage (deutsche Zinsmethode, 360 Tage): 10.000 · 4 % · 90/360 = 100
        assertEquals(d("100.00"), Finance.simpleInterest(Unknown.ZINSEN, d("10000"), d("4"), d("90"), TimeUnit.TAGE, null).zinsen.cents())
        assertEquals(d("12.00"), Finance.simpleInterest(Unknown.LAUFZEIT, d("10000"), d("3"), null, TimeUnit.MONATE, d("300")).laufzeit.setScale(2))
        assertThrows(CalcException::class.java) { Finance.simpleInterest(Unknown.ZINSSATZ, d("0"), null, d("2"), TimeUnit.JAHRE, d("600")) }
    }

    // ── Prozent, MwSt, Rabatt ──
    @Test fun percent() {
        assertEquals(d("30"), Finance.Percent.ofBase(d("15"), d("200")).stripTrailingZeros().setScale(0))
        assertEquals(d("25"), Finance.Percent.share(d("50"), d("200")).stripTrailingZeros().setScale(0))
        assertEquals(d("200"), Finance.Percent.baseFromPart(d("30"), d("15")).stripTrailingZeros().setScale(0))
        assertEquals(d("119"), Finance.Percent.markup(d("100"), d("19")).stripTrailingZeros().setScale(0))
        assertEquals(d("80"), Finance.Percent.discount(d("100"), d("20")).stripTrailingZeros().setScale(0))
        assertEquals(d("50"), Finance.Percent.change(d("80"), d("120")).stripTrailingZeros().setScale(0))
        assertEquals(d("-25"), Finance.Percent.change(d("80"), d("60")).stripTrailingZeros().setScale(0))
        assertThrows(CalcException::class.java) { Finance.Percent.change(d("0"), d("5")) }
    }

    @Test fun vat() {
        val a = Finance.vatFromNet(d("100"), d("19"))
        assertEquals(d("19.00"), a.mwst); assertEquals(d("119.00"), a.brutto)
        val b = Finance.vatFromGross(d("119"), d("19"))
        assertEquals(d("100.00"), b.netto); assertEquals(d("19.00"), b.mwst)
        val c = Finance.vatFromGross(d("10.70"), d("7"))
        assertEquals(d("10.00"), c.netto); assertEquals(d("0.70"), c.mwst)
    }

    @Test fun discountAndSkonto() {
        val r = Finance.discount(d("1000"), d("10"), d("2"), d("30"), d("10"))
        assertEquals(d("100.00"), r.rabattBetrag)
        assertEquals(d("900.00"), r.nachRabatt)
        assertEquals(d("18.00"), r.skontoBetrag)
        assertEquals(d("882.00"), r.zahlbetrag)
        assertEquals(d("11.80"), r.ersparnisProzent.setScale(2, java.math.RoundingMode.HALF_UP))
        // 2/98 · 360/20 = 36,73 % p. a.
        assertEquals(d("36.73"), r.skontoJahreszins!!.setScale(2, java.math.RoundingMode.HALF_UP))
        assertThrows(CalcException::class.java) { Finance.discount(d("100"), d("120"), d("0"), null, null) }
    }

    @Test fun formatMoneyUsesGermanStyle() {
        assertEquals("1.060,66 €", Fmt.money(d("1060.66")))
    }
}
