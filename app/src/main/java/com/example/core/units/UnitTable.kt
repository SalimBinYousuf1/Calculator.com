package com.example.core.units

import com.example.core.math.BigDecimalMath
import com.example.core.math.stripTrailingZerosPreserveZero
import java.math.BigDecimal

enum class UnitCategory(val id: String) {
    LENGTH("length"),
    WEIGHT("weight"),
    TEMPERATURE("temperature"),
    AREA("area"),
    VOLUME("volume"),
    SPEED("speed"),
    TIME("time"),
    DATA("data"),
    ENERGY("energy"),
    POWER("power"),
    PRESSURE("pressure"),
    ANGLE("angle"),
    FREQUENCY("frequency"),
    FORCE("force")
}

data class UnitDef(
    val id: String,
    val category: UnitCategory,
    val symbol: String,
    val name: String,
    val pluralName: String,
    // Factor = numerator / denominator to convert 1 unit -> base unit.
    // Null only for Temperature where affine formulas apply.
    val numeratorToBase: BigDecimal? = null,
    val denominatorToBase: BigDecimal = BigDecimal.ONE
)

object UnitTable {
    val allUnits: List<UnitDef> = listOf(
        // Length (base: Meter)
        UnitDef("meter", UnitCategory.LENGTH, "m", "Meter", "Meters", BigDecimal("1")),
        UnitDef("foot", UnitCategory.LENGTH, "ft", "Feet", "Feet", BigDecimal("0.3048")),
        UnitDef("yard", UnitCategory.LENGTH, "yd", "Yard", "Yards", BigDecimal("0.9144")),
        UnitDef("kilometer", UnitCategory.LENGTH, "km", "Kilometer", "Kilometers", BigDecimal("1000")),
        UnitDef("centimeter", UnitCategory.LENGTH, "cm", "Centimeter", "Centimeters", BigDecimal("0.01")),
        UnitDef("millimeter", UnitCategory.LENGTH, "mm", "Millimeter", "Millimeters", BigDecimal("0.001")),
        UnitDef("micrometer", UnitCategory.LENGTH, "μm", "Micrometer", "Micrometers", BigDecimal("0.000001")),
        UnitDef("nanometer", UnitCategory.LENGTH, "nm", "Nanometer", "Nanometers", BigDecimal("0.000000001")),
        UnitDef("mile", UnitCategory.LENGTH, "mi", "Mile", "Miles", BigDecimal("1609.344")),
        UnitDef("inch", UnitCategory.LENGTH, "in", "Inch", "Inches", BigDecimal("0.0254")),
        UnitDef("nautical_mile", UnitCategory.LENGTH, "nmi", "Nautical mile", "Nautical miles", BigDecimal("1852")),

        // Weight (base: Kilogram)
        UnitDef("kilogram", UnitCategory.WEIGHT, "kg", "Kilogram", "Kilograms", BigDecimal("1")),
        UnitDef("gram", UnitCategory.WEIGHT, "g", "Gram", "Grams", BigDecimal("0.001")),
        UnitDef("milligram", UnitCategory.WEIGHT, "mg", "Milligram", "Milligrams", BigDecimal("0.000001")),
        UnitDef("microgram", UnitCategory.WEIGHT, "μg", "Microgram", "Micrograms", BigDecimal("0.000000001")),
        UnitDef("tonne", UnitCategory.WEIGHT, "t", "Tonne", "Tonnes", BigDecimal("1000")),
        UnitDef("pound", UnitCategory.WEIGHT, "lb", "Pound", "Pounds", BigDecimal("0.45359237")),
        UnitDef("ounce", UnitCategory.WEIGHT, "oz", "Ounce", "Ounces", BigDecimal("0.028349523125")),
        UnitDef("stone", UnitCategory.WEIGHT, "st", "Stone", "Stones", BigDecimal("6.35029318")),
        UnitDef("carat", UnitCategory.WEIGHT, "ct", "Carat", "Carats", BigDecimal("0.0002")),

        // Temperature (affine formulas)
        UnitDef("celsius", UnitCategory.TEMPERATURE, "°C", "Celsius", "Celsius"),
        UnitDef("fahrenheit", UnitCategory.TEMPERATURE, "°F", "Fahrenheit", "Fahrenheit"),
        UnitDef("kelvin", UnitCategory.TEMPERATURE, "K", "Kelvin", "Kelvin"),
        UnitDef("rankine", UnitCategory.TEMPERATURE, "°R", "Rankine", "Rankine"),

        // Area (base: Square meter)
        UnitDef("sq_meter", UnitCategory.AREA, "m²", "Square meter", "Square meters", BigDecimal("1")),
        UnitDef("sq_kilometer", UnitCategory.AREA, "km²", "Square kilometer", "Square kilometers", BigDecimal("1000000")),
        UnitDef("sq_centimeter", UnitCategory.AREA, "cm²", "Square centimeter", "Square centimeters", BigDecimal("0.0001")),
        UnitDef("sq_millimeter", UnitCategory.AREA, "mm²", "Square millimeter", "Square millimeters", BigDecimal("0.000001")),
        UnitDef("hectare", UnitCategory.AREA, "ha", "Hectare", "Hectares", BigDecimal("10000")),
        UnitDef("acre", UnitCategory.AREA, "ac", "Acre", "Acres", BigDecimal("4046.8564224")),
        UnitDef("sq_foot", UnitCategory.AREA, "ft²", "Square foot", "Square feet", BigDecimal("0.09290304")),
        UnitDef("sq_yard", UnitCategory.AREA, "yd²", "Square yard", "Square yards", BigDecimal("0.83612736")),
        UnitDef("sq_inch", UnitCategory.AREA, "in²", "Square inch", "Square inches", BigDecimal("0.00064516")),
        UnitDef("sq_mile", UnitCategory.AREA, "mi²", "Square mile", "Square miles", BigDecimal("2589988.110336")),

        // Volume (base: Cubic meter)
        UnitDef("cu_meter", UnitCategory.VOLUME, "m³", "Cubic meter", "Cubic meters", BigDecimal("1")),
        UnitDef("liter", UnitCategory.VOLUME, "L", "Liter", "Liters", BigDecimal("0.001")),
        UnitDef("milliliter", UnitCategory.VOLUME, "mL", "Milliliter", "Milliliters", BigDecimal("0.000001")),
        UnitDef("us_gallon", UnitCategory.VOLUME, "gal", "US gallon", "US gallons", BigDecimal("0.003785411784")),
        UnitDef("uk_gallon", UnitCategory.VOLUME, "UK gal", "Imperial gallon", "Imperial gallons", BigDecimal("0.00454609")),
        UnitDef("cup", UnitCategory.VOLUME, "cup", "US cup", "US cups", BigDecimal("0.0002365882365")),
        UnitDef("tablespoon", UnitCategory.VOLUME, "tbsp", "Tablespoon", "Tablespoons", BigDecimal("0.00001478676478125")),
        UnitDef("us_fl_oz", UnitCategory.VOLUME, "fl oz", "US fluid ounce", "US fluid ounces", BigDecimal("0.0000295735295625")),
        UnitDef("cu_foot", UnitCategory.VOLUME, "ft³", "Cubic foot", "Cubic feet", BigDecimal("0.028316846592")),
        UnitDef("cu_inch", UnitCategory.VOLUME, "in³", "Cubic inch", "Cubic inches", BigDecimal("0.000016387064")),

        // Speed (base: Meter per second)
        UnitDef("mps", UnitCategory.SPEED, "m/s", "Meter per second", "Meters per second", BigDecimal("1")),
        UnitDef("kph", UnitCategory.SPEED, "km/h", "Kilometer per hour", "Kilometers per hour", BigDecimal("1000"), BigDecimal("3600")),
        UnitDef("mph", UnitCategory.SPEED, "mph", "Mile per hour", "Miles per hour", BigDecimal("1609.344"), BigDecimal("3600")),
        UnitDef("knot", UnitCategory.SPEED, "kn", "Knot", "Knots", BigDecimal("1852"), BigDecimal("3600")),
        UnitDef("fps", UnitCategory.SPEED, "ft/s", "Foot per second", "Feet per second", BigDecimal("0.3048")),
        UnitDef("cmps", UnitCategory.SPEED, "cm/s", "Centimeter per second", "Centimeters per second", BigDecimal("0.01")),
        UnitDef("mach", UnitCategory.SPEED, "Ma", "Mach (sea level)", "Mach", BigDecimal("343")),

        // Time (base: Second)
        UnitDef("second", UnitCategory.TIME, "s", "Second", "Seconds", BigDecimal("1")),
        UnitDef("millisecond", UnitCategory.TIME, "ms", "Millisecond", "Milliseconds", BigDecimal("0.001")),
        UnitDef("microsecond", UnitCategory.TIME, "μs", "Microsecond", "Microseconds", BigDecimal("0.000001")),
        UnitDef("minute", UnitCategory.TIME, "min", "Minute", "Minutes", BigDecimal("60")),
        UnitDef("hour", UnitCategory.TIME, "h", "Hour", "Hours", BigDecimal("3600")),
        UnitDef("day", UnitCategory.TIME, "d", "Day", "Days", BigDecimal("86400")),
        UnitDef("week", UnitCategory.TIME, "wk", "Week", "Weeks", BigDecimal("604800")),
        UnitDef("month", UnitCategory.TIME, "mo", "Month (avg)", "Months", BigDecimal("2629746")),
        UnitDef("year", UnitCategory.TIME, "yr", "Year", "Years", BigDecimal("31536000")),

        // Data (base: Byte)
        UnitDef("byte", UnitCategory.DATA, "B", "Byte", "Bytes", BigDecimal("1")),
        UnitDef("bit", UnitCategory.DATA, "b", "Bit", "Bits", BigDecimal("1"), BigDecimal("8")),
        UnitDef("kilobit", UnitCategory.DATA, "Kb", "Kilobit", "Kilobits", BigDecimal("1000"), BigDecimal("8")),
        UnitDef("megabit", UnitCategory.DATA, "Mb", "Megabit", "Megabits", BigDecimal("1000000"), BigDecimal("8")),
        UnitDef("gigabit", UnitCategory.DATA, "Gb", "Gigabit", "Gigabits", BigDecimal("1000000000"), BigDecimal("8")),
        UnitDef("kilobyte", UnitCategory.DATA, "KB", "Kilobyte", "Kilobytes", BigDecimal("1000")),
        UnitDef("megabyte", UnitCategory.DATA, "MB", "Megabyte", "Megabytes", BigDecimal("1000000")),
        UnitDef("gigabyte", UnitCategory.DATA, "GB", "Gigabyte", "Gigabytes", BigDecimal("1000000000")),
        UnitDef("terabyte", UnitCategory.DATA, "TB", "Terabyte", "Terabytes", BigDecimal("1000000000000")),
        UnitDef("petabyte", UnitCategory.DATA, "PB", "Petabyte", "Petabytes", BigDecimal("1000000000000000")),
        UnitDef("kibibyte", UnitCategory.DATA, "KiB", "Kibibyte", "Kibibytes", BigDecimal("1024")),
        UnitDef("mebibyte", UnitCategory.DATA, "MiB", "Mebibyte", "Mebibytes", BigDecimal("1048576")),
        UnitDef("gibibyte", UnitCategory.DATA, "GiB", "Gibibyte", "Gibibytes", BigDecimal("1073741824")),

        // Energy (base: Joule)
        UnitDef("joule", UnitCategory.ENERGY, "J", "Joule", "Joules", BigDecimal("1")),
        UnitDef("kilojoule", UnitCategory.ENERGY, "kJ", "Kilojoule", "Kilojoules", BigDecimal("1000")),
        UnitDef("calorie", UnitCategory.ENERGY, "cal", "Calorie", "Calories", BigDecimal("4.184")),
        UnitDef("kilocalorie", UnitCategory.ENERGY, "kcal", "Kilocalorie", "Kilocalories", BigDecimal("4184")),
        UnitDef("watt_hour", UnitCategory.ENERGY, "Wh", "Watt-hour", "Watt-hours", BigDecimal("3600")),
        UnitDef("kilowatt_hour", UnitCategory.ENERGY, "kWh", "Kilowatt-hour", "Kilowatt-hours", BigDecimal("3600000")),
        UnitDef("btu", UnitCategory.ENERGY, "BTU", "BTU", "BTUs", BigDecimal("1055.05585262")),
        UnitDef("foot_pound", UnitCategory.ENERGY, "ft·lb", "Foot-pound", "Foot-pounds", BigDecimal("1.3558179483314004")),
        UnitDef("electronvolt", UnitCategory.ENERGY, "eV", "Electronvolt", "Electronvolts", BigDecimal("0.0000000000000000001602176634")),

        // Power (base: Watt)
        UnitDef("watt", UnitCategory.POWER, "W", "Watt", "Watts", BigDecimal("1")),
        UnitDef("kilowatt", UnitCategory.POWER, "kW", "Kilowatt", "Kilowatts", BigDecimal("1000")),
        UnitDef("megawatt", UnitCategory.POWER, "MW", "Megawatt", "Megawatts", BigDecimal("1000000")),
        UnitDef("horsepower", UnitCategory.POWER, "hp", "Horsepower", "Horsepower", BigDecimal("745.6998715822702")),
        UnitDef("btu_per_hour", UnitCategory.POWER, "BTU/h", "BTU per hour", "BTU per hour", BigDecimal("1055.05585262"), BigDecimal("3600")),
        UnitDef("foot_pound_sec", UnitCategory.POWER, "ft·lb/s", "Foot-pound/sec", "Foot-pounds/sec", BigDecimal("1.3558179483314004")),

        // Pressure (base: Pascal)
        UnitDef("pascal", UnitCategory.PRESSURE, "Pa", "Pascal", "Pascals", BigDecimal("1")),
        UnitDef("kilopascal", UnitCategory.PRESSURE, "kPa", "Kilopascal", "Kilopascals", BigDecimal("1000")),
        UnitDef("megapascal", UnitCategory.PRESSURE, "MPa", "Megapascal", "Megapascals", BigDecimal("1000000")),
        UnitDef("bar", UnitCategory.PRESSURE, "bar", "Bar", "Bars", BigDecimal("100000")),
        UnitDef("millibar", UnitCategory.PRESSURE, "mbar", "Millibar", "Millibars", BigDecimal("100")),
        UnitDef("atmosphere", UnitCategory.PRESSURE, "atm", "Atmosphere", "Atmospheres", BigDecimal("101325")),
        UnitDef("psi", UnitCategory.PRESSURE, "psi", "PSI", "PSI", BigDecimal("6894.757293168361")),
        UnitDef("torr", UnitCategory.PRESSURE, "Torr", "Torr", "Torr", BigDecimal("101325"), BigDecimal("760")),

        // Angle (base: Degree)
        UnitDef("degree", UnitCategory.ANGLE, "°", "Degree", "Degrees", BigDecimal("1")),
        UnitDef("radian", UnitCategory.ANGLE, "rad", "Radian", "Radians", BigDecimal("180"), BigDecimal("3.14159265358979323846264338327950288")),
        UnitDef("gradian", UnitCategory.ANGLE, "grad", "Gradian", "Gradians", BigDecimal("0.9")),
        UnitDef("arcminute", UnitCategory.ANGLE, "′", "Arcminute", "Arcminutes", BigDecimal("1"), BigDecimal("60")),
        UnitDef("arcsecond", UnitCategory.ANGLE, "″", "Arcsecond", "Arcseconds", BigDecimal("1"), BigDecimal("3600")),
        UnitDef("revolution", UnitCategory.ANGLE, "rev", "Revolution", "Revolutions", BigDecimal("360")),

        // Frequency (base: Hertz)
        UnitDef("hertz", UnitCategory.FREQUENCY, "Hz", "Hertz", "Hertz", BigDecimal("1")),
        UnitDef("kilohertz", UnitCategory.FREQUENCY, "kHz", "Kilohertz", "Kilohertz", BigDecimal("1000")),
        UnitDef("megahertz", UnitCategory.FREQUENCY, "MHz", "Megahertz", "Megahertz", BigDecimal("1000000")),
        UnitDef("gigahertz", UnitCategory.FREQUENCY, "GHz", "Gigahertz", "Gigahertz", BigDecimal("1000000000")),
        UnitDef("rpm", UnitCategory.FREQUENCY, "RPM", "RPM", "RPM", BigDecimal("1"), BigDecimal("60")),

        // Force (base: Newton)
        UnitDef("newton", UnitCategory.FORCE, "N", "Newton", "Newtons", BigDecimal("1")),
        UnitDef("kilonewton", UnitCategory.FORCE, "kN", "Kilonewton", "Kilonewtons", BigDecimal("1000")),
        UnitDef("pound_force", UnitCategory.FORCE, "lbf", "Pound-force", "Pounds-force", BigDecimal("4.4482216152605")),
        UnitDef("kilogram_force", UnitCategory.FORCE, "kgf", "Kilogram-force", "Kilograms-force", BigDecimal("9.80665")),
        UnitDef("dyne", UnitCategory.FORCE, "dyn", "Dyne", "Dynes", BigDecimal("0.00001"))
    )

    fun unitsFor(category: UnitCategory): List<UnitDef> =
        allUnits.filter { it.category == category }

    fun findById(id: String): UnitDef? =
        allUnits.firstOrNull { it.id == id }
}

object UnitConverter {
    private val NINE = BigDecimal("9")
    private val FIVE = BigDecimal("5")
    private val THIRTY_TWO = BigDecimal("32")
    private val KELVIN_OFFSET = BigDecimal("273.15")
    private val RANKINE_OFFSET = BigDecimal("491.67")

    fun convert(value: BigDecimal, from: UnitDef, to: UnitDef): BigDecimal {
        if (from.id == to.id) return value.stripTrailingZerosPreserveZero()
        require(from.category == to.category) { "Cannot convert between ${from.category} and ${to.category}" }

        if (from.category == UnitCategory.TEMPERATURE) {
            return convertTemperature(value, from.id, to.id).stripTrailingZerosPreserveZero()
        }

        val fromNum = from.numeratorToBase ?: BigDecimal.ONE
        val fromDen = from.denominatorToBase
        val toNum = to.numeratorToBase ?: BigDecimal.ONE
        val toDen = to.denominatorToBase

        // result = value * (fromNum / fromDen) / (toNum / toDen) = value * fromNum * toDen / (fromDen * toNum)
        val numerator = value.multiply(fromNum, BigDecimalMath.MC_40).multiply(toDen, BigDecimalMath.MC_40)
        val denominator = fromDen.multiply(toNum, BigDecimalMath.MC_40)
        return numerator.divide(denominator, BigDecimalMath.MC_34).stripTrailingZerosPreserveZero()
    }

    private fun convertTemperature(value: BigDecimal, fromId: String, toId: String): BigDecimal {
        val celsius = when (fromId) {
            "celsius" -> value
            "fahrenheit" -> value.subtract(THIRTY_TWO, BigDecimalMath.MC_40)
                .multiply(FIVE, BigDecimalMath.MC_40)
                .divide(NINE, BigDecimalMath.MC_40)
            "kelvin" -> value.subtract(KELVIN_OFFSET, BigDecimalMath.MC_40)
            "rankine" -> value.subtract(RANKINE_OFFSET, BigDecimalMath.MC_40)
                .multiply(FIVE, BigDecimalMath.MC_40)
                .divide(NINE, BigDecimalMath.MC_40)
            else -> throw IllegalArgumentException("Unknown temperature unit: $fromId")
        }
        return when (toId) {
            "celsius" -> celsius.round(BigDecimalMath.MC_34)
            "fahrenheit" -> celsius.multiply(NINE, BigDecimalMath.MC_40)
                .divide(FIVE, BigDecimalMath.MC_40)
                .add(THIRTY_TWO, BigDecimalMath.MC_34)
            "kelvin" -> celsius.add(KELVIN_OFFSET, BigDecimalMath.MC_34)
            "rankine" -> celsius.multiply(NINE, BigDecimalMath.MC_40)
                .divide(FIVE, BigDecimalMath.MC_40)
                .add(RANKINE_OFFSET, BigDecimalMath.MC_34)
            else -> throw IllegalArgumentException("Unknown temperature unit: $toId")
        }
    }
}
