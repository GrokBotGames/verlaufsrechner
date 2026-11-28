package de.grokbotgames.rechner.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

object Units {
    private val MC = MathContext(34, RoundingMode.HALF_UP)

    class Unit(
        val symbol: String,
        val name: String,
        val toBase: (BigDecimal) -> BigDecimal,
        val fromBase: (BigDecimal) -> BigDecimal,
    )

    class Category(val id: String, val title: String, val units: List<Unit>)

    private fun lin(symbol: String, name: String, factor: String): Unit {
        val f = BigDecimal(factor)
        return Unit(symbol, name, { it.multiply(f, MC) }, { it.divide(f, MC) })
    }

    /** Kehrwert-Einheit (Verbrauch): Basis l/100 km = konstante / Wert. */
    private fun inv(symbol: String, name: String, constant: String): Unit {
        val c = BigDecimal(constant)
        fun f(x: BigDecimal): BigDecimal {
            if (x.signum() == 0) throw CalcException("Wert darf nicht 0 sein")
            return c.divide(x, MC)
        }
        return Unit(symbol, name, ::f, ::f)
    }

    private val temp = listOf(
        Unit("°C", "Celsius", { it }, { it }),
        Unit("°F", "Fahrenheit",
            { it.subtract(BigDecimal(32), MC).multiply(BigDecimal(5), MC).divide(BigDecimal(9), MC) },
            { it.multiply(BigDecimal(9), MC).divide(BigDecimal(5), MC).add(BigDecimal(32), MC) }),
        Unit("K", "Kelvin", { it.subtract(BigDecimal("273.15"), MC) }, { it.add(BigDecimal("273.15"), MC) }),
    )

    val categories: List<Category> = listOf(
        Category("laenge", "Länge", listOf(
            lin("mm", "Millimeter", "0.001"), lin("cm", "Zentimeter", "0.01"), lin("m", "Meter", "1"),
            lin("km", "Kilometer", "1000"), lin("in", "Zoll", "0.0254"), lin("ft", "Fuß", "0.3048"),
            lin("yd", "Yard", "0.9144"), lin("mi", "Meile", "1609.344"), lin("sm", "Seemeile", "1852"),
        )),
        Category("gewicht", "Gewicht", listOf(
            lin("mg", "Milligramm", "0.000001"), lin("g", "Gramm", "0.001"), lin("kg", "Kilogramm", "1"),
            lin("t", "Tonne", "1000"), lin("oz", "Unze", "0.028349523125"), lin("lb", "Pfund (engl.)", "0.45359237"),
            lin("Pfd", "Pfund (dt.)", "0.5"), lin("st", "Stone", "6.35029318"),
        )),
        Category("flaeche", "Fläche", listOf(
            lin("mm²", "Quadratmillimeter", "0.000001"), lin("cm²", "Quadratzentimeter", "0.0001"),
            lin("m²", "Quadratmeter", "1"), lin("a", "Ar", "100"), lin("ha", "Hektar", "10000"),
            lin("km²", "Quadratkilometer", "1000000"), lin("in²", "Quadratzoll", "0.00064516"),
            lin("ft²", "Quadratfuß", "0.09290304"), lin("yd²", "Quadratyard", "0.83612736"),
            lin("ac", "Acre", "4046.8564224"),
        )),
        Category("volumen", "Volumen", listOf(
            lin("ml", "Milliliter", "0.001"), lin("cl", "Zentiliter", "0.01"), lin("l", "Liter", "1"),
            lin("m³", "Kubikmeter", "1000"), lin("fl oz", "Fl. Unze (US)", "0.0295735295625"),
            lin("pt", "Pint (US)", "0.473176473"), lin("gal", "Gallone (US)", "3.785411784"),
            lin("gal UK", "Gallone (UK)", "4.54609"), lin("in³", "Kubikzoll", "0.016387064"),
        )),
        Category("temperatur", "Temperatur", temp),
        Category("geschwindigkeit", "Geschwindigkeit", listOf(
            lin("m/s", "Meter/Sekunde", "1"), lin("km/h", "Kilometer/Stunde", "0.2777777777777777777777777777777778"),
            lin("mph", "Meilen/Stunde", "0.44704"), lin("kn", "Knoten", "0.5144444444444444444444444444444444"),
            lin("ft/s", "Fuß/Sekunde", "0.3048"),
        )),
        Category("verbrauch", "Kraftstoffverbrauch", listOf(
            lin("l/100 km", "Liter pro 100 km", "1"),
            inv("km/l", "Kilometer pro Liter", "100"),
            inv("mpg US", "Meilen pro US-Gallone", "235.2145833"),
            inv("mpg UK", "Meilen pro UK-Gallone", "282.4809363"),
        )),
    )

    fun convert(value: BigDecimal, from: Unit, to: Unit): BigDecimal =
        to.fromBase(from.toBase(value)).round(MathContext(15, RoundingMode.HALF_UP))
}
