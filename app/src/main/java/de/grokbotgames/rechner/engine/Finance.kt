package de.grokbotgames.rechner.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

private val MC = MathContext(34, RoundingMode.HALF_UP)
private val HUNDRED = BigDecimal(100)
private val TWELVE = BigDecimal(12)

fun BigDecimal.cents(): BigDecimal = setScale(2, RoundingMode.HALF_UP)

object Finance {

    // ───────────── Einfache Zinsen ─────────────

    enum class TimeUnit(val label: String, val perYear: Int) { JAHRE("Jahre", 1), MONATE("Monate", 12), TAGE("Tage", 360) }
    enum class Unknown { ZINSEN, KAPITAL, ZINSSATZ, LAUFZEIT }

    data class SimpleInterest(val kapital: BigDecimal, val zinssatz: BigDecimal, val laufzeit: BigDecimal,
                              val unit: TimeUnit, val zinsen: BigDecimal) {
        val endkapital: BigDecimal get() = kapital.add(zinsen)
    }

    /**
     * Z = K · p/100 · t (Zinstage nach deutscher Methode: 30 Tage/Monat, 360 Tage/Jahr).
     * Genau eine Größe ([unknown]) wird berechnet, die übrigen drei müssen gegeben sein.
     */
    fun simpleInterest(unknown: Unknown, kapital: BigDecimal?, zinssatz: BigDecimal?, laufzeit: BigDecimal?,
                       unit: TimeUnit, zinsen: BigDecimal?): SimpleInterest {
        val py = BigDecimal(unit.perYear)
        fun need(v: BigDecimal?, name: String) = v ?: throw CalcException("Bitte $name eingeben")
        fun nonZero(v: BigDecimal, name: String) { if (v.signum() == 0) throw CalcException("$name darf nicht 0 sein") }
        return when (unknown) {
            Unknown.ZINSEN -> {
                val k = need(kapital, "Kapital"); val p = need(zinssatz, "Zinssatz"); val t = need(laufzeit, "Laufzeit")
                val z = k.multiply(p, MC).divide(HUNDRED, MC).multiply(t.divide(py, MC), MC)
                SimpleInterest(k, p, t, unit, z)
            }
            Unknown.KAPITAL -> {
                val z = need(zinsen, "Zinsen"); val p = need(zinssatz, "Zinssatz"); val t = need(laufzeit, "Laufzeit")
                nonZero(p, "Zinssatz"); nonZero(t, "Laufzeit")
                val k = z.multiply(HUNDRED, MC).divide(p.multiply(t.divide(py, MC), MC), MC)
                SimpleInterest(k, p, t, unit, z)
            }
            Unknown.ZINSSATZ -> {
                val z = need(zinsen, "Zinsen"); val k = need(kapital, "Kapital"); val t = need(laufzeit, "Laufzeit")
                nonZero(k, "Kapital"); nonZero(t, "Laufzeit")
                val p = z.multiply(HUNDRED, MC).divide(k.multiply(t.divide(py, MC), MC), MC)
                SimpleInterest(k, p, t, unit, z)
            }
            Unknown.LAUFZEIT -> {
                val z = need(zinsen, "Zinsen"); val k = need(kapital, "Kapital"); val p = need(zinssatz, "Zinssatz")
                nonZero(k, "Kapital"); nonZero(p, "Zinssatz")
                val years = z.multiply(HUNDRED, MC).divide(k.multiply(p, MC), MC)
                SimpleInterest(k, p, years.multiply(py, MC), unit, z)
            }
        }
    }

    // ───────────── Zinseszins / Sparplan ─────────────

    enum class Interval(val label: String, val months: Int) {
        JAEHRLICH("jährlich", 12), HALBJAEHRLICH("halbjährlich", 6), VIERTELJAEHRLICH("vierteljährlich", 3), MONATLICH("monatlich", 1)
    }

    data class YearRow(val year: Int, val a: BigDecimal, val b: BigDecimal, val c: BigDecimal)

    data class Savings(val endkapital: BigDecimal, val eingezahlt: BigDecimal, val zinsen: BigDecimal,
                       /** a = eingezahlt (kumuliert), b = Zinsen (kumuliert), c = Kontostand */
                       val rows: List<YearRow>)

    /**
     * Monatliche Simulation: Rate am Monatsende (oder -anfang); Zinsen laufen monatlich mit p/12 auf
     * und werden zum Ende jedes Zinsintervalls dem Kapital zugeschlagen (Zinseszins).
     */
    fun savings(start: BigDecimal, monthly: BigDecimal, zinssatz: BigDecimal, jahre: BigDecimal,
                interval: Interval, depositAtStart: Boolean): Savings {
        if (start.signum() < 0 || monthly.signum() < 0) throw CalcException("Beträge dürfen nicht negativ sein")
        if (zinssatz.signum() < 0) throw CalcException("Zinssatz darf nicht negativ sein")
        val months = jahre.multiply(TWELVE).setScale(0, RoundingMode.HALF_UP).toInt()
        if (months <= 0) throw CalcException("Laufzeit muss mindestens 1 Monat sein")
        if (months > 1200) throw CalcException("Laufzeit höchstens 100 Jahre")
        val i = zinssatz.divide(HUNDRED, MC).divide(TWELVE, MC)
        var balance = start
        var accrued = BigDecimal.ZERO
        var paid = start
        val rows = ArrayList<YearRow>()
        for (m in 1..months) {
            if (depositAtStart) { balance = balance.add(monthly); paid = paid.add(monthly) }
            accrued = accrued.add(balance.multiply(i, MC), MC)
            if (!depositAtStart) { balance = balance.add(monthly); paid = paid.add(monthly) }
            if (m % interval.months == 0 || m == months) { balance = balance.add(accrued, MC); accrued = BigDecimal.ZERO }
            if (m % 12 == 0 || m == months) {
                rows.add(YearRow((m + 11) / 12, paid.cents(), balance.subtract(paid).cents(), balance.cents()))
            }
        }
        return Savings(balance.cents(), paid.cents(), balance.subtract(paid).cents(), rows)
    }

    // ───────────── Darlehen / Annuität ─────────────

    enum class LoanGiven(val label: String) { TILGUNG("Anfangstilgung"), RATE("Monatsrate"), LAUFZEIT("Laufzeit") }

    data class LoanYear(val year: Int, val zinsen: BigDecimal, val tilgung: BigDecimal, val restschuld: BigDecimal)

    data class Loan(
        val betrag: BigDecimal,
        val rate: BigDecimal,
        val monate: Int,
        val gesamtzinsen: BigDecimal,
        val gesamtkosten: BigDecimal,
        val sondertilgungGesamt: BigDecimal,
        val letzteRate: BigDecimal,
        val restschuldNachBindung: BigDecimal?,
        val bindungJahre: Int?,
        val zinsenBisBindung: BigDecimal?,
        val anfangstilgungProzent: BigDecimal,
        val rows: List<LoanYear>,
    )

    /** Regelrate (Annuität) für n Monate bei Monatszins i = Sollzins/12. */
    fun annuityPayment(betrag: BigDecimal, sollzins: BigDecimal, monate: Int): BigDecimal {
        if (monate <= 0) throw CalcException("Laufzeit muss größer als 0 sein")
        if (sollzins.signum() == 0) return betrag.divide(BigDecimal(monate), MC)
        val i = sollzins.divide(HUNDRED, MC).divide(TWELVE, MC)
        val pow = BigDecimal.ONE.add(i).pow(monate, MC)
        // K · i · (1+i)^n / ((1+i)^n − 1)
        return betrag.multiply(i, MC).multiply(pow, MC).divide(pow.subtract(BigDecimal.ONE), MC)
    }

    /**
     * Tilgungsplan mit monatlichen Raten. Zinsen und Rate werden wie bei Banken auf Cent gerundet.
     * [sondertilgungJahr] wird jeweils am Jahresende zusätzlich gezahlt (höchstens die Restschuld).
     * Bei [LoanGiven.LAUFZEIT] wird nach genau [wert] Jahren vollständig getilgt.
     */
    fun loan(betrag: BigDecimal, sollzins: BigDecimal, given: LoanGiven, wert: BigDecimal,
             sondertilgungJahr: BigDecimal?, bindungJahre: Int?): Loan {
        if (betrag.signum() <= 0) throw CalcException("Darlehensbetrag muss größer als 0 sein")
        if (sollzins.signum() < 0) throw CalcException("Sollzins darf nicht negativ sein")
        val sonder = sondertilgungJahr ?: BigDecimal.ZERO
        if (sonder.signum() < 0) throw CalcException("Sondertilgung darf nicht negativ sein")
        val zinsMonat = sollzins.divide(HUNDRED, MC).divide(TWELVE, MC)

        var fixedMonths: Int? = null
        val rate: BigDecimal = when (given) {
            LoanGiven.TILGUNG -> {
                if (wert.signum() <= 0 && sollzins.signum() == 0) throw CalcException("Tilgung muss größer als 0 sein")
                betrag.multiply(sollzins.add(wert), MC).divide(HUNDRED.multiply(TWELVE), MC).cents()
            }
            LoanGiven.RATE -> {
                if (wert.signum() <= 0) throw CalcException("Rate muss größer als 0 sein")
                wert.cents()
            }
            LoanGiven.LAUFZEIT -> {
                val m = wert.multiply(TWELVE).setScale(0, RoundingMode.HALF_UP).toInt()
                if (m <= 0) throw CalcException("Laufzeit muss mindestens 1 Monat sein")
                if (m > 1200) throw CalcException("Laufzeit höchstens 100 Jahre")
                fixedMonths = m
                annuityPayment(betrag, sollzins, m).cents()
            }
        }
        if (rate.signum() <= 0) throw CalcException("Rate muss größer als 0 sein")
        if (betrag.multiply(zinsMonat, MC).cents() >= rate && fixedMonths == null && sonder.signum() == 0) {
            throw CalcException("Die Rate deckt nicht einmal die Zinsen (mindestens ${Fmt.money(betrag.multiply(zinsMonat, MC).cents().add(BigDecimal("0.01")))})")
        }

        var rest = betrag
        var totalInterest = BigDecimal.ZERO
        var totalSonder = BigDecimal.ZERO
        var lastRate = rate
        var month = 0
        val maxMonths = 1200
        var yInt = BigDecimal.ZERO
        var yRep = BigDecimal.ZERO
        val rows = ArrayList<LoanYear>()
        var restAtBinding: BigDecimal? = null
        var interestAtBinding: BigDecimal? = null
        val bMonths = bindungJahre?.times(12)
        while (rest.signum() > 0 && month < maxMonths) {
            month++
            val interest = rest.multiply(zinsMonat, MC).cents()
            var pay = rate
            val isLastPlanned = fixedMonths != null && month == fixedMonths
            if (isLastPlanned || pay >= rest.add(interest)) pay = rest.add(interest)
            var repay = pay.subtract(interest)
            if (repay.signum() < 0) {
                if (fixedMonths != null) repay = BigDecimal.ZERO else throw CalcException("Die Rate deckt die Zinsen nicht")
            }
            rest = rest.subtract(repay)
            totalInterest = totalInterest.add(interest)
            yInt = yInt.add(interest); yRep = yRep.add(repay)
            lastRate = pay
            if (rest.signum() > 0 && sonder.signum() > 0 && month % 12 == 0) {
                val s = sonder.min(rest)
                rest = rest.subtract(s); totalSonder = totalSonder.add(s); yRep = yRep.add(s)
            }
            if (bMonths != null && month == bMonths) { restAtBinding = rest; interestAtBinding = totalInterest }
            if (month % 12 == 0 || rest.signum() <= 0) {
                rows.add(LoanYear((month + 11) / 12, yInt, yRep, rest.max(BigDecimal.ZERO)))
                yInt = BigDecimal.ZERO; yRep = BigDecimal.ZERO
            }
        }
        if (rest.signum() > 0) throw CalcException("Das Darlehen wird innerhalb von 100 Jahren nicht getilgt")
        if (bMonths != null && restAtBinding == null) { restAtBinding = BigDecimal.ZERO; interestAtBinding = totalInterest }
        val tilgungPct = rate.multiply(TWELVE).divide(betrag, MC).multiply(HUNDRED).subtract(sollzins)
        return Loan(
            betrag = betrag, rate = rate, monate = month,
            gesamtzinsen = totalInterest, gesamtkosten = betrag.add(totalInterest),
            sondertilgungGesamt = totalSonder, letzteRate = lastRate,
            restschuldNachBindung = restAtBinding, bindungJahre = bindungJahre, zinsenBisBindung = interestAtBinding,
            anfangstilgungProzent = tilgungPct, rows = rows,
        )
    }

    // ───────────── Prozent, MwSt, Rabatt ─────────────

    object Percent {
        fun ofBase(percent: BigDecimal, base: BigDecimal): BigDecimal = base.multiply(percent, MC).divide(HUNDRED, MC)
        fun share(part: BigDecimal, base: BigDecimal): BigDecimal {
            if (base.signum() == 0) throw CalcException("Grundwert darf nicht 0 sein")
            return part.multiply(HUNDRED, MC).divide(base, MC)
        }
        fun baseFromPart(part: BigDecimal, percent: BigDecimal): BigDecimal {
            if (percent.signum() == 0) throw CalcException("Prozentsatz darf nicht 0 sein")
            return part.multiply(HUNDRED, MC).divide(percent, MC)
        }
        fun markup(base: BigDecimal, percent: BigDecimal): BigDecimal = base.add(ofBase(percent, base))
        fun discount(base: BigDecimal, percent: BigDecimal): BigDecimal = base.subtract(ofBase(percent, base))
        fun change(from: BigDecimal, to: BigDecimal): BigDecimal {
            if (from.signum() == 0) throw CalcException("Ausgangswert darf nicht 0 sein")
            return to.subtract(from).multiply(HUNDRED, MC).divide(from.abs(), MC)
        }
    }

    data class Vat(val netto: BigDecimal, val mwst: BigDecimal, val brutto: BigDecimal)

    fun vatFromNet(netto: BigDecimal, satz: BigDecimal): Vat {
        val n = netto.cents()
        val v = n.multiply(satz, MC).divide(HUNDRED, MC).cents()
        return Vat(n, v, n.add(v))
    }

    fun vatFromGross(brutto: BigDecimal, satz: BigDecimal): Vat {
        val b = brutto.cents()
        val n = b.multiply(HUNDRED, MC).divide(HUNDRED.add(satz), MC).cents()
        return Vat(n, b.subtract(n), b)
    }

    data class Discount(
        val rabattBetrag: BigDecimal, val nachRabatt: BigDecimal,
        val skontoBetrag: BigDecimal, val zahlbetrag: BigDecimal,
        val ersparnis: BigDecimal, val ersparnisProzent: BigDecimal,
        /** Effektiver Jahreszins des Skontos (nur wenn Zahlungsziel und Skontofrist gegeben). */
        val skontoJahreszins: BigDecimal?,
    )

    fun discount(preis: BigDecimal, rabatt: BigDecimal, skonto: BigDecimal,
                 zielTage: BigDecimal?, skontoFrist: BigDecimal?): Discount {
        if (preis.signum() < 0) throw CalcException("Preis darf nicht negativ sein")
        if (rabatt < BigDecimal.ZERO || rabatt > HUNDRED || skonto < BigDecimal.ZERO || skonto > HUNDRED)
            throw CalcException("Prozentwerte müssen zwischen 0 und 100 liegen")
        val rBetrag = preis.multiply(rabatt, MC).divide(HUNDRED, MC).cents()
        val nach = preis.cents().subtract(rBetrag)
        val sBetrag = nach.multiply(skonto, MC).divide(HUNDRED, MC).cents()
        val zahl = nach.subtract(sBetrag)
        val spar = preis.cents().subtract(zahl)
        val sparPct = if (preis.signum() == 0) BigDecimal.ZERO else spar.multiply(HUNDRED, MC).divide(preis, MC)
        var eff: BigDecimal? = null
        if (zielTage != null && skontoFrist != null && skonto.signum() > 0 && skonto < HUNDRED) {
            val days = zielTage.subtract(skontoFrist)
            if (days.signum() <= 0) throw CalcException("Zahlungsziel muss länger als die Skontofrist sein")
            eff = skonto.divide(HUNDRED.subtract(skonto), MC).multiply(BigDecimal(360), MC).divide(days, MC).multiply(HUNDRED)
        }
        return Discount(rBetrag, nach, sBetrag, zahl, spar, sparPct, eff)
    }
}
