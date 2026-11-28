package de.grokbotgames.rechner.data

import kotlinx.serialization.Serializable

@Serializable
data class HistoryEntry(
    val id: Long,
    /** Ausdruck bzw. Beschreibung der Rechnung. */
    val expr: String,
    /** Ergebnis als Anzeigetext (deutsches Format). */
    val result: String,
    /** Haupt-Zahlenwert (Punkt als Dezimaltrenner) zum Weiterrechnen; null, wenn nicht sinnvoll. */
    val value: String? = null,
    val kind: String = "standard",
    val time: Long,
    val pinned: Boolean = false,
    val name: String? = null,
)

enum class Mode(val id: String, val title: String, val glyph: String, val description: String) {
    STANDARD("standard", "Standardrechner", "÷×", "Grundrechenarten, Klammern, Prozent"),
    ZINS("zins", "Zinsrechner", "Z", "Einfache Zinsen: Kapital, Zinssatz, Laufzeit"),
    SPAR("spar", "Zinseszins & Sparplan", "S", "Startkapital, Sparrate, Zinseszins"),
    DARLEHEN("darlehen", "Darlehen & Tilgungsplan", "D", "Annuität, Tilgung, Sondertilgung"),
    PROZENT("prozent", "Prozentrechner", "%", "Anteil, Aufschlag, Abschlag, Veränderung"),
    MWST("mwst", "Brutto / Netto (MwSt)", "€", "19 %, 7 % oder freier Satz"),
    RABATT("rabatt", "Rabatt & Skonto", "R", "Preis nach Rabatt und Skonto"),
    EINHEITEN("einheiten", "Einheiten umrechnen", "⇄", "Länge, Gewicht, Fläche, Volumen …"),
}

enum class ThemeChoice(val id: String, val label: String) { SYSTEM("system", "System"), LIGHT("light", "Hell"), DARK("dark", "Dunkel") }

data class AppSettings(
    val enabledModes: Set<String> = Mode.entries.map { it.id }.toSet(),
    val scientific: Boolean = false,
    val livePreview: Boolean = true,
    val thousands: Boolean = true,
    val haptic: Boolean = true,
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
) {
    fun isOn(m: Mode) = m.id in enabledModes
    val modes: List<Mode> get() = Mode.entries.filter { isOn(it) }
}
