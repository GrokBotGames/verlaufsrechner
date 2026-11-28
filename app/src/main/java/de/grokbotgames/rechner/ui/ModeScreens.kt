package de.grokbotgames.rechner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.grokbotgames.rechner.engine.Finance
import de.grokbotgames.rechner.engine.Finance.Interval
import de.grokbotgames.rechner.engine.Finance.LoanGiven
import de.grokbotgames.rechner.engine.Finance.TimeUnit
import de.grokbotgames.rechner.engine.Finance.Unknown
import de.grokbotgames.rechner.engine.Fmt
import de.grokbotgames.rechner.engine.Units
import java.math.BigDecimal
import java.math.RoundingMode

private val HUNDRED = BigDecimal(100)

// ───────────────────────── Zinsrechner ─────────────────────────
@Composable
fun InterestScreen(save: SaveFn) {
    var unk by rememberSaveable { mutableIntStateOf(0) }
    var kap by rememberSaveable { mutableStateOf("") }
    var zs by rememberSaveable { mutableStateOf("") }
    var lz by rememberSaveable { mutableStateOf("") }
    var zin by rememberSaveable { mutableStateOf("") }
    var unitIdx by rememberSaveable { mutableIntStateOf(0) }
    val unknown = Unknown.entries[unk]
    val unit = TimeUnit.entries[unitIdx]

    FormPage("Zinsrechner", "Einfache Zinsen (ohne Zinseszins). Wähle, was berechnet werden soll. Tage zählen nach der deutschen Zinsmethode (360 Tage/Jahr).") {
        Chips(listOf("Zinsen", "Kapital", "Zinssatz", "Laufzeit"), unk, { unk = it }, "Gesucht")
        if (unknown != Unknown.KAPITAL) NumField("Kapital", kap, { kap = it }, suffix = "€")
        if (unknown != Unknown.ZINSSATZ) NumField("Zinssatz pro Jahr", zs, { zs = it }, suffix = "%")
        if (unknown != Unknown.LAUFZEIT) {
            NumField("Laufzeit", lz, { lz = it }, suffix = unit.label)
        }
        Chips(TimeUnit.entries.map { it.label }, unitIdx, { unitIdx = it }, "Einheit der Laufzeit")
        if (unknown != Unknown.ZINSEN) NumField("Zinsen", zin, { zin = it }, suffix = "€")

        val r = calc { Finance.simpleInterest(unknown, bd(kap), bd(zs), bd(lz), unit, bd(zin)) }
        when (r) {
            is Calc.Msg -> MessageCard(r)
            is Calc.Ok -> {
                val s = r.value
                val (label, main, value) = when (unknown) {
                    Unknown.ZINSEN -> Triple("Zinsen", Fmt.money(s.zinsen), s.zinsen)
                    Unknown.KAPITAL -> Triple("Kapital", Fmt.money(s.kapital), s.kapital)
                    Unknown.ZINSSATZ -> Triple("Zinssatz pro Jahr", Fmt.percent(s.zinssatz, 4), s.zinssatz)
                    Unknown.LAUFZEIT -> Triple("Laufzeit", Fmt.num(s.laufzeit, 2) + " " + unit.label, s.laufzeit)
                }
                val years = s.laufzeit.divide(BigDecimal(unit.perYear), 6, RoundingMode.HALF_UP)
                val rows = listOf(
                    "Kapital" to Fmt.money(s.kapital),
                    "Zinssatz" to Fmt.percent(s.zinssatz, 4),
                    "Laufzeit" to Fmt.num(s.laufzeit, 2) + " " + unit.label + (if (unit != TimeUnit.JAHRE) " (≈ " + Fmt.num(years, 2) + " Jahre)" else ""),
                    "Zinsen" to Fmt.money(s.zinsen),
                    "Endkapital" to Fmt.money(s.endkapital),
                )
                val desc = "Zinsen: " + Fmt.money(s.kapital) + " · " + Fmt.percent(s.zinssatz, 2) + " · " + Fmt.num(s.laufzeit, 2) + " " + unit.label
                ResultCard(label, main, rows, { save("$desc → $label", main, Fmt.plain(value)) }, saveKey = desc + main)
            }
        }
    }
}

// ───────────────────────── Zinseszins / Sparplan ─────────────────────────
@Composable
fun SavingsScreen(save: SaveFn) {
    var start by rememberSaveable { mutableStateOf("") }
    var rate by rememberSaveable { mutableStateOf("") }
    var zs by rememberSaveable { mutableStateOf("") }
    var jahre by rememberSaveable { mutableStateOf("") }
    var iv by rememberSaveable { mutableIntStateOf(0) }
    var beg by rememberSaveable { mutableIntStateOf(0) }

    FormPage("Zinseszins & Sparplan", "Zinsen laufen monatlich auf und werden zum Ende jedes Zinsintervalls dem Kapital zugeschlagen.") {
        NumField("Startkapital", start, { start = it }, suffix = "€")
        NumField("Monatliche Sparrate", rate, { rate = it }, suffix = "€")
        NumField("Zinssatz pro Jahr", zs, { zs = it }, suffix = "%")
        NumField("Laufzeit", jahre, { jahre = it }, suffix = "Jahre")
        Chips(Interval.entries.map { it.label }, iv, { iv = it }, "Zinsintervall")
        Chips(listOf("am Monatsende", "am Monatsanfang"), beg, { beg = it }, "Einzahlung der Rate")

        val r = calc {
            val j = bd(jahre) ?: throw de.grokbotgames.rechner.engine.CalcException("Bitte Laufzeit eingeben")
            val z = bd(zs) ?: throw de.grokbotgames.rechner.engine.CalcException("Bitte Zinssatz eingeben")
            val s0 = bd(start) ?: BigDecimal.ZERO
            val m0 = bd(rate) ?: BigDecimal.ZERO
            if (s0.signum() == 0 && m0.signum() == 0) throw de.grokbotgames.rechner.engine.CalcException("Bitte Startkapital oder Sparrate eingeben")
            Finance.savings(s0, m0, z, j, Interval.entries[iv], beg == 1)
        }
        when (r) {
            is Calc.Msg -> MessageCard(r)
            is Calc.Ok -> {
                val s = r.value
                val desc = "Sparplan " + Fmt.money(bd(start) ?: BigDecimal.ZERO) + " + " + Fmt.money(bd(rate) ?: BigDecimal.ZERO) + "/Monat · " +
                    Fmt.percent(bd(zs)!!, 2) + " · " + Fmt.num(bd(jahre)!!, 2) + " Jahre · " + Interval.entries[iv].label
                ResultCard("Endkapital", Fmt.money(s.endkapital), listOf(
                    "Einzahlungen gesamt" to Fmt.money(s.eingezahlt),
                    "Zinsen gesamt" to Fmt.money(s.zinsen),
                ), { save("$desc → Endkapital", Fmt.money(s.endkapital), Fmt.plain(s.endkapital)) }, saveKey = desc + s.endkapital)
                YearTable(listOf("Jahr", "Einzahlung", "Zinsen", "Kontostand"),
                    s.rows.map { listOf(it.year.toString(), Fmt.fixed(it.a, 0), Fmt.fixed(it.b, 0), Fmt.fixed(it.c, 0)) })
            }
        }
    }
}

// ───────────────────────── Darlehen ─────────────────────────
@Composable
fun LoanScreen(save: SaveFn) {
    var betrag by rememberSaveable { mutableStateOf("") }
    var zs by rememberSaveable { mutableStateOf("") }
    var given by rememberSaveable { mutableIntStateOf(0) }
    var wert by rememberSaveable { mutableStateOf("") }
    var sonder by rememberSaveable { mutableStateOf("") }
    var bindung by rememberSaveable { mutableStateOf("") }
    val g = LoanGiven.entries[given]

    FormPage("Darlehen & Tilgungsplan", "Annuitätendarlehen mit monatlicher Rate. Zinsen werden monatlich (Sollzins/12) auf die Restschuld berechnet.") {
        NumField("Darlehensbetrag", betrag, { betrag = it }, suffix = "€")
        NumField("Sollzins pro Jahr", zs, { zs = it }, suffix = "%")
        Chips(listOf("Anfangstilgung", "Monatsrate", "Laufzeit"), given, { given = it }, "Vorgabe")
        when (g) {
            LoanGiven.TILGUNG -> NumField("Anfängliche Tilgung pro Jahr", wert, { wert = it }, suffix = "%")
            LoanGiven.RATE -> NumField("Monatliche Rate", wert, { wert = it }, suffix = "€")
            LoanGiven.LAUFZEIT -> NumField("Laufzeit bis zur Volltilgung", wert, { wert = it }, suffix = "Jahre")
        }
        NumField("Sondertilgung pro Jahr (optional)", sonder, { sonder = it }, suffix = "€")
        NumField("Zinsbindung (optional, für Restschuld)", bindung, { bindung = it }, suffix = "Jahre")

        val r = calc {
            val b = bd(betrag) ?: throw de.grokbotgames.rechner.engine.CalcException("Bitte Darlehensbetrag eingeben")
            val z = bd(zs) ?: throw de.grokbotgames.rechner.engine.CalcException("Bitte Sollzins eingeben")
            val w = bd(wert) ?: throw de.grokbotgames.rechner.engine.CalcException("Bitte ${g.label} eingeben")
            val bind = bd(bindung)?.toInt()?.takeIf { it > 0 }
            Finance.loan(b, z, g, w, bd(sonder), bind)
        }
        when (r) {
            is Calc.Msg -> MessageCard(r)
            is Calc.Ok -> {
                val l = r.value
                val y = l.monate / 12; val m = l.monate % 12
                val dauer = (if (y > 0) "$y Jahre" else "") + (if (y > 0 && m > 0) " " else "") + (if (m > 0) "$m Monate" else "")
                val rows = buildList {
                    add("Laufzeit" to dauer)
                    add("Anfangstilgung" to Fmt.percent(l.anfangstilgungProzent, 2))
                    add("Gesamtzinsen" to Fmt.money(l.gesamtzinsen))
                    add("Gesamtkosten (Betrag + Zinsen)" to Fmt.money(l.gesamtkosten))
                    if (l.sondertilgungGesamt.signum() > 0) add("Sondertilgungen gesamt" to Fmt.money(l.sondertilgungGesamt))
                    add("Letzte Rate" to Fmt.money(l.letzteRate))
                    if (l.bindungJahre != null) {
                        add("Restschuld nach ${l.bindungJahre} Jahren" to Fmt.money(l.restschuldNachBindung!!))
                        add("Zinsen in dieser Zeit" to Fmt.money(l.zinsenBisBindung!!))
                    }
                }
                val desc = "Darlehen " + Fmt.money(l.betrag) + " · " + Fmt.percent(bd(zs)!!, 2) + " Soll · " +
                    when (g) { LoanGiven.TILGUNG -> Fmt.percent(bd(wert)!!, 2) + " Tilgung"; LoanGiven.RATE -> "Rate " + Fmt.money(bd(wert)!!); LoanGiven.LAUFZEIT -> Fmt.num(bd(wert)!!, 2) + " Jahre" } +
                    (if (l.sondertilgungGesamt.signum() > 0) " · Sondertilg. " + Fmt.money(bd(sonder)!!) else "")
                ResultCard("Monatliche Rate", Fmt.money(l.rate), rows,
                    { save("$desc → Monatsrate, Laufzeit $dauer", Fmt.money(l.rate), Fmt.plain(l.rate)) }, saveKey = desc + l.rate)
                Text("Tilgungsplan pro Jahr", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
                YearTable(listOf("Jahr", "Zinsen", "Tilgung", "Restschuld"),
                    l.rows.map { listOf(it.year.toString(), Fmt.fixed(it.zinsen, 0), Fmt.fixed(it.tilgung, 0), Fmt.fixed(it.restschuld, 0)) })
            }
        }
    }
}

// ───────────────────────── Prozentrechner ─────────────────────────
@Composable
fun PercentScreen(save: SaveFn) {
    val kinds = listOf("x % von y", "Anteil in %", "Grundwert", "Aufschlag", "Abschlag", "Veränderung")
    var k by rememberSaveable { mutableIntStateOf(0) }
    var a by rememberSaveable { mutableStateOf("") }
    var b by rememberSaveable { mutableStateOf("") }
    val labels = when (k) {
        0 -> "Prozentsatz" to "Grundwert"
        1 -> "Teilwert" to "Grundwert"
        2 -> "Prozentwert" to "Prozentsatz"
        3 -> "Grundwert" to "Aufschlag"
        4 -> "Grundwert" to "Abschlag"
        else -> "Alter Wert" to "Neuer Wert"
    }
    val aPct = k == 0
    val bPct = k == 2 || k == 3 || k == 4

    FormPage("Prozentrechner") {
        Chips(kinds, k, { k = it; a = ""; b = "" }, "Was soll berechnet werden?")
        NumField(labels.first, a, { a = it }, suffix = if (aPct) "%" else null, signed = true)
        NumField(labels.second, b, { b = it }, suffix = if (bPct) "%" else null, signed = true)
        val r = calc {
            val x = bd(a) ?: throw de.grokbotgames.rechner.engine.CalcException("Bitte ${labels.first} eingeben")
            val y = bd(b) ?: throw de.grokbotgames.rechner.engine.CalcException("Bitte ${labels.second} eingeben")
            when (k) {
                0 -> Triple("Ergebnis", Fmt.num(Finance.Percent.ofBase(x, y), 6), Finance.Percent.ofBase(x, y)) to
                    (Fmt.num(x, 4) + " % von " + Fmt.num(y, 4))
                1 -> Triple("Anteil", Fmt.percent(Finance.Percent.share(x, y), 4), Finance.Percent.share(x, y)) to
                    (Fmt.num(x, 4) + " von " + Fmt.num(y, 4) + " in %")
                2 -> Triple("Grundwert", Fmt.num(Finance.Percent.baseFromPart(x, y), 6), Finance.Percent.baseFromPart(x, y)) to
                    (Fmt.num(x, 4) + " sind " + Fmt.num(y, 4) + " %")
                3 -> Triple("Neuer Wert", Fmt.num(Finance.Percent.markup(x, y), 6), Finance.Percent.markup(x, y)) to
                    (Fmt.num(x, 4) + " + " + Fmt.num(y, 4) + " %")
                4 -> Triple("Neuer Wert", Fmt.num(Finance.Percent.discount(x, y), 6), Finance.Percent.discount(x, y)) to
                    (Fmt.num(x, 4) + " − " + Fmt.num(y, 4) + " %")
                else -> Triple("Veränderung", Fmt.percent(Finance.Percent.change(x, y), 4), Finance.Percent.change(x, y)) to
                    ("von " + Fmt.num(x, 4) + " auf " + Fmt.num(y, 4))
            }.let { (t, d) -> Pair(t, d) }
        }
        when (r) {
            is Calc.Msg -> MessageCard(r)
            is Calc.Ok -> {
                val (t, desc) = r.value
                val rows = if (k == 3 || k == 4) listOf("Differenz" to Fmt.num((t.third - (bd(a) ?: BigDecimal.ZERO)), 6)) else emptyList()
                ResultCard(t.first, t.second, rows, { save(desc + " → " + t.first, t.second, Fmt.plain(t.third)) }, saveKey = desc + t.second)
            }
        }
    }
}

// ───────────────────────── Brutto / Netto ─────────────────────────
@Composable
fun VatScreen(save: SaveFn) {
    var dir by rememberSaveable { mutableIntStateOf(0) }
    var rate by rememberSaveable { mutableIntStateOf(0) }
    var amount by rememberSaveable { mutableStateOf("") }
    var free by rememberSaveable { mutableStateOf("") }

    FormPage("Brutto / Netto (MwSt)") {
        Chips(listOf("Netto → Brutto", "Brutto → Netto"), dir, { dir = it }, "Richtung")
        Chips(listOf("19 %", "7 %", "Frei"), rate, { rate = it }, "Mehrwertsteuersatz")
        if (rate == 2) NumField("Eigener Steuersatz", free, { free = it }, suffix = "%")
        NumField(if (dir == 0) "Nettobetrag" else "Bruttobetrag", amount, { amount = it }, suffix = "€")
        val r = calc {
            val satz = when (rate) { 0 -> BigDecimal(19); 1 -> BigDecimal(7); else -> bd(free) ?: throw de.grokbotgames.rechner.engine.CalcException("Bitte Steuersatz eingeben") }
            if (satz.signum() < 0) throw de.grokbotgames.rechner.engine.CalcException("Steuersatz darf nicht negativ sein")
            val x = bd(amount) ?: throw de.grokbotgames.rechner.engine.CalcException("Bitte Betrag eingeben")
            (if (dir == 0) Finance.vatFromNet(x, satz) else Finance.vatFromGross(x, satz)) to satz
        }
        when (r) {
            is Calc.Msg -> MessageCard(r)
            is Calc.Ok -> {
                val (v, satz) = r.value
                val main = if (dir == 0) v.brutto else v.netto
                val desc = (if (dir == 0) Fmt.money(v.netto) + " netto + " else Fmt.money(v.brutto) + " brutto − ") + Fmt.num(satz, 2) + " % MwSt"
                ResultCard(if (dir == 0) "Bruttobetrag" else "Nettobetrag", Fmt.money(main), listOf(
                    "Netto" to Fmt.money(v.netto), "MwSt (${Fmt.num(satz, 2)} %)" to Fmt.money(v.mwst), "Brutto" to Fmt.money(v.brutto),
                ), { save(desc + " → " + (if (dir == 0) "Brutto" else "Netto"), Fmt.money(main), Fmt.plain(main)) }, saveKey = desc + main)
            }
        }
    }
}

// ───────────────────────── Rabatt & Skonto ─────────────────────────
@Composable
fun DiscountScreen(save: SaveFn) {
    var preis by rememberSaveable { mutableStateOf("") }
    var rabatt by rememberSaveable { mutableStateOf("") }
    var skonto by rememberSaveable { mutableStateOf("") }
    var ziel by rememberSaveable { mutableStateOf("") }
    var frist by rememberSaveable { mutableStateOf("") }

    FormPage("Rabatt & Skonto", "Erst Rabatt, dann Skonto auf den rabattierten Preis. Mit Zahlungsziel und Skontofrist zeigt die App den effektiven Jahreszins des Skontos.") {
        NumField("Listenpreis", preis, { preis = it }, suffix = "€")
        NumField("Rabatt", rabatt, { rabatt = it }, suffix = "%")
        NumField("Skonto", skonto, { skonto = it }, suffix = "%")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            NumField("Zahlungsziel", ziel, { ziel = it }, Modifier.weight(1f), suffix = "Tage")
            NumField("Skontofrist", frist, { frist = it }, Modifier.weight(1f), suffix = "Tage")
        }
        val r = calc {
            val p = bd(preis) ?: throw de.grokbotgames.rechner.engine.CalcException("Bitte Listenpreis eingeben")
            Finance.discount(p, bd(rabatt) ?: BigDecimal.ZERO, bd(skonto) ?: BigDecimal.ZERO, bd(ziel), bd(frist)) to p
        }
        when (r) {
            is Calc.Msg -> MessageCard(r)
            is Calc.Ok -> {
                val (d, p) = r.value
                val rows = buildList {
                    add("Rabatt" to "− " + Fmt.money(d.rabattBetrag))
                    add("Preis nach Rabatt" to Fmt.money(d.nachRabatt))
                    add("Skonto" to "− " + Fmt.money(d.skontoBetrag))
                    add("Ersparnis gesamt" to Fmt.money(d.ersparnis) + " (" + Fmt.num(d.ersparnisProzent, 2) + " %)")
                    if (d.skontoJahreszins != null) add("Skonto entspricht" to Fmt.num(d.skontoJahreszins, 2) + " % Jahreszins")
                }
                val desc = Fmt.money(p) + " − " + Fmt.num(bd(rabatt) ?: BigDecimal.ZERO, 2) + " % Rabatt − " + Fmt.num(bd(skonto) ?: BigDecimal.ZERO, 2) + " % Skonto"
                ResultCard("Zu zahlen", Fmt.money(d.zahlbetrag), rows,
                    { save("$desc → zu zahlen", Fmt.money(d.zahlbetrag), Fmt.plain(d.zahlbetrag)) }, saveKey = desc + d.zahlbetrag)
            }
        }
    }
}

// ───────────────────────── Einheiten ─────────────────────────
@Composable
fun UnitsScreen(save: SaveFn) {
    var cat by rememberSaveable { mutableIntStateOf(0) }
    var from by rememberSaveable { mutableIntStateOf(0) }
    var to by rememberSaveable { mutableIntStateOf(1) }
    var value by rememberSaveable { mutableStateOf("") }
    val c = Units.categories[cat]
    val fu = c.units[from.coerceIn(0, c.units.lastIndex)]
    val tu = c.units[to.coerceIn(0, c.units.lastIndex)]

    FormPage("Einheiten umrechnen") {
        Chips(Units.categories.map { it.title }, cat, { cat = it; from = 0; to = 1.coerceAtMost(Units.categories[it].units.lastIndex) }, "Kategorie")
        NumField("Wert", value, { value = it }, signed = true, suffix = fu.symbol)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            UnitPicker("Von", c.units.map { it.symbol + " · " + it.name }, from, { from = it }, Modifier.weight(1f))
            OutlinedButton(onClick = { val t = from; from = to; to = t }) { Text("⇄") }
            UnitPicker("Nach", c.units.map { it.symbol + " · " + it.name }, to, { to = it }, Modifier.weight(1f))
        }
        val r = calc {
            val v = bd(value) ?: throw de.grokbotgames.rechner.engine.CalcException("Bitte Wert eingeben")
            Units.convert(v, fu, tu) to v
        }
        when (r) {
            is Calc.Msg -> MessageCard(r)
            is Calc.Ok -> {
                val (res, v) = r.value
                val main = Fmt.num(res, 8) + " " + tu.symbol
                val desc = Fmt.num(v, 8) + " " + fu.symbol + " → " + tu.symbol
                val others = c.units.filter { it !== fu }.mapNotNull { u ->
                    runCatching { u.name to (Fmt.num(Units.convert(v, fu, u), 8) + " " + u.symbol) }.getOrNull()
                }
                ResultCard(fu.name + " → " + tu.name, main, others, { save(desc, main, Fmt.plain(res)) }, saveKey = desc + main)
            }
        }
    }
}

@Composable
private fun UnitPicker(label: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier) {
    var open by remember { mutableStateOf(false) }
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedPick(options.getOrElse(selected) { "" }.substringBefore(" ·") + " ▾", { open = true }, Modifier.fillMaxWidth())
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEachIndexed { i, o -> DropdownMenuItem(text = { Text(o) }, onClick = { onSelect(i); open = false }) }
        }
    }
}
