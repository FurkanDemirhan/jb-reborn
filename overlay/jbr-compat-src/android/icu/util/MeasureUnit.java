/*
 * jbr [compat API 24], hand-written: unit identifiers + English names (no CLDR unit data on this platform).
 */
package android.icu.util;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;

public class MeasureUnit implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private static final Map<String, MeasureUnit> sAll = new LinkedHashMap<String, MeasureUnit>();

    private final String mType, mSubtype;
    /** @hide */ public final String shortName, narrowName, wideOne, wideOther;

    private MeasureUnit(String type, String subtype, String s, String n, String one, String other) {
        mType = type; mSubtype = subtype; shortName = s; narrowName = n; wideOne = one; wideOther = other;
        sAll.put(type + "/" + subtype, this);
    }
    /** @hide jbr: the TimeUnit view of a unit above; not listed again by getAvailable(). */
    MeasureUnit(MeasureUnit u) {
        mType = u.mType; mSubtype = u.mSubtype; shortName = u.shortName; narrowName = u.narrowName; wideOne = u.wideOne; wideOther = u.wideOther;
    }
    /** @hide subclass identity only (Currency); not listed by getAvailable(). */
    MeasureUnit(String type, String subtype) {
        mType = type; mSubtype = subtype; shortName = narrowName = wideOne = wideOther = " " + subtype;
    }
    public String getType() { return mType; }
    public String getSubtype() { return mSubtype; }
    public static MeasureUnit forIdentifier(String id) { for (MeasureUnit u : sAll.values()) if (u.mSubtype.equals(id)) return u; return null; }
    public static Set<String> getAvailableTypes() { Set<String> s = new LinkedHashSet<String>(); for (MeasureUnit u : sAll.values()) s.add(u.mType); return s; }
    public static Set<MeasureUnit> getAvailable(String type) { Set<MeasureUnit> s = new LinkedHashSet<MeasureUnit>(); for (MeasureUnit u : sAll.values()) if (u.mType.equals(type)) s.add(u); return s; }
    public static Set<MeasureUnit> getAvailable() { return new LinkedHashSet<MeasureUnit>(sAll.values()); }
    @Override public String toString() { return mType + "-" + mSubtype; }
    @Override public boolean equals(Object o) { return o instanceof MeasureUnit && ((MeasureUnit) o).mType.equals(mType) && ((MeasureUnit) o).mSubtype.equals(mSubtype); }
    @Override public int hashCode() { return mType.hashCode() * 31 + mSubtype.hashCode(); }

    public static final MeasureUnit ACRE = new MeasureUnit("area", "acre", " ac", " ac", " acre", " acres");
    public static final MeasureUnit HECTARE = new MeasureUnit("area", "hectare", " ha", " ha", " hectare", " hectares");
    public static final MeasureUnit SQUARE_METER = new MeasureUnit("area", "square-meter", " m²", "m²", " square meter", " square meters");
    public static final MeasureUnit SQUARE_KILOMETER = new MeasureUnit("area", "square-kilometer", " km²", "km²", " square kilometer", " square kilometers");
    public static final MeasureUnit SQUARE_FOOT = new MeasureUnit("area", "square-foot", " sq ft", "′²", " square foot", " square feet");
    public static final MeasureUnit SQUARE_MILE = new MeasureUnit("area", "square-mile", " sq mi", " mi²", " square mile", " square miles");
    public static final MeasureUnit MILLIMETER = new MeasureUnit("length", "millimeter", " mm", "mm", " millimeter", " millimeters");
    public static final MeasureUnit CENTIMETER = new MeasureUnit("length", "centimeter", " cm", "cm", " centimeter", " centimeters");
    public static final MeasureUnit METER = new MeasureUnit("length", "meter", " m", "m", " meter", " meters");
    public static final MeasureUnit KILOMETER = new MeasureUnit("length", "kilometer", " km", "km", " kilometer", " kilometers");
    public static final MeasureUnit INCH = new MeasureUnit("length", "inch", " in", "″", " inch", " inches");
    public static final MeasureUnit FOOT = new MeasureUnit("length", "foot", " ft", "′", " foot", " feet");
    public static final MeasureUnit YARD = new MeasureUnit("length", "yard", " yd", " yd", " yard", " yards");
    public static final MeasureUnit MILE = new MeasureUnit("length", "mile", " mi", " mi", " mile", " miles");
    public static final MeasureUnit NAUTICAL_MILE = new MeasureUnit("length", "nautical-mile", " nmi", " nmi", " nautical mile", " nautical miles");
    public static final MeasureUnit MILLIGRAM = new MeasureUnit("mass", "milligram", " mg", "mg", " milligram", " milligrams");
    public static final MeasureUnit GRAM = new MeasureUnit("mass", "gram", " g", "g", " gram", " grams");
    public static final MeasureUnit KILOGRAM = new MeasureUnit("mass", "kilogram", " kg", "kg", " kilogram", " kilograms");
    public static final MeasureUnit OUNCE = new MeasureUnit("mass", "ounce", " oz", " oz", " ounce", " ounces");
    public static final MeasureUnit POUND = new MeasureUnit("mass", "pound", " lb", "#", " pound", " pounds");
    public static final MeasureUnit TONNE = new MeasureUnit("mass", "metric-ton", " t", " t", " metric ton", " metric tons");
    public static final MeasureUnit STONE = new MeasureUnit("mass", "stone", " st", " st", " stone", " stones");
    public static final MeasureUnit MILLILITER = new MeasureUnit("volume", "milliliter", " mL", "mL", " milliliter", " milliliters");
    public static final MeasureUnit LITER = new MeasureUnit("volume", "liter", " L", "L", " liter", " liters");
    public static final MeasureUnit GALLON = new MeasureUnit("volume", "gallon", " gal", " gal", " gallon", " gallons");
    public static final MeasureUnit FLUID_OUNCE = new MeasureUnit("volume", "fluid-ounce", " fl oz", " fl oz", " fluid ounce", " fluid ounces");
    public static final MeasureUnit CUP = new MeasureUnit("volume", "cup", " c", " c", " cup", " cups");
    public static final MeasureUnit TEASPOON = new MeasureUnit("volume", "teaspoon", " tsp", " tsp", " teaspoon", " teaspoons");
    public static final MeasureUnit TABLESPOON = new MeasureUnit("volume", "tablespoon", " tbsp", " tbsp", " tablespoon", " tablespoons");
    public static final MeasureUnit NANOSECOND = new MeasureUnit("duration", "nanosecond", " ns", "ns", " nanosecond", " nanoseconds");
    public static final MeasureUnit MICROSECOND = new MeasureUnit("duration", "microsecond", " μs", "μs", " microsecond", " microseconds");
    public static final MeasureUnit MILLISECOND = new MeasureUnit("duration", "millisecond", " ms", "ms", " millisecond", " milliseconds");
    public static final MeasureUnit SECOND = new MeasureUnit("duration", "second", " sec", "s", " second", " seconds");
    public static final MeasureUnit MINUTE = new MeasureUnit("duration", "minute", " min", "m", " minute", " minutes");
    public static final MeasureUnit HOUR = new MeasureUnit("duration", "hour", " hr", "h", " hour", " hours");
    public static final MeasureUnit DAY = new MeasureUnit("duration", "day", " day", "d", " day", " days");
    public static final MeasureUnit WEEK = new MeasureUnit("duration", "week", " wk", "w", " week", " weeks");
    public static final MeasureUnit MONTH = new MeasureUnit("duration", "month", " mth", "m", " month", " months");
    public static final MeasureUnit YEAR = new MeasureUnit("duration", "year", " yr", "y", " year", " years");
    public static final MeasureUnit BIT = new MeasureUnit("digital", "bit", " bit", " bit", " bit", " bits");
    public static final MeasureUnit BYTE = new MeasureUnit("digital", "byte", " byte", " B", " byte", " bytes");
    public static final MeasureUnit KILOBIT = new MeasureUnit("digital", "kilobit", " kb", " kb", " kilobit", " kilobits");
    public static final MeasureUnit KILOBYTE = new MeasureUnit("digital", "kilobyte", " kB", " kB", " kilobyte", " kilobytes");
    public static final MeasureUnit MEGABIT = new MeasureUnit("digital", "megabit", " Mb", " Mb", " megabit", " megabits");
    public static final MeasureUnit MEGABYTE = new MeasureUnit("digital", "megabyte", " MB", " MB", " megabyte", " megabytes");
    public static final MeasureUnit GIGABIT = new MeasureUnit("digital", "gigabit", " Gb", " Gb", " gigabit", " gigabits");
    public static final MeasureUnit GIGABYTE = new MeasureUnit("digital", "gigabyte", " GB", " GB", " gigabyte", " gigabytes");
    public static final MeasureUnit TERABYTE = new MeasureUnit("digital", "terabyte", " TB", " TB", " terabyte", " terabytes");
    public static final MeasureUnit PETABYTE = new MeasureUnit("digital", "petabyte", " PB", " PB", " petabyte", " petabytes");
    public static final MeasureUnit CELSIUS = new MeasureUnit("temperature", "celsius", "°C", "°C", " degree Celsius", " degrees Celsius");
    public static final MeasureUnit FAHRENHEIT = new MeasureUnit("temperature", "fahrenheit", "°F", "°F", " degree Fahrenheit", " degrees Fahrenheit");
    public static final MeasureUnit KELVIN = new MeasureUnit("temperature", "kelvin", " K", " K", " kelvin", " kelvins");
    public static final MeasureUnit GENERIC_TEMPERATURE = new MeasureUnit("temperature", "generic", "°", "°", " degree", " degrees");
    public static final MeasureUnit METER_PER_SECOND = new MeasureUnit("speed", "meter-per-second", " m/s", " m/s", " meter per second", " meters per second");
    public static final MeasureUnit KILOMETER_PER_HOUR = new MeasureUnit("speed", "kilometer-per-hour", " km/h", " km/h", " kilometer per hour", " kilometers per hour");
    public static final MeasureUnit MILE_PER_HOUR = new MeasureUnit("speed", "mile-per-hour", " mph", " mph", " mile per hour", " miles per hour");
    public static final MeasureUnit KNOT = new MeasureUnit("speed", "knot", " kn", " kn", " knot", " knots");
    public static final MeasureUnit DEGREE = new MeasureUnit("angle", "degree", " deg", "°", " degree", " degrees");
    public static final MeasureUnit ARC_MINUTE = new MeasureUnit("angle", "arc-minute", " arcmin", "′", " arc minute", " arc minutes");
    public static final MeasureUnit ARC_SECOND = new MeasureUnit("angle", "arc-second", " arcsec", "″", " arc second", " arc seconds");
    public static final MeasureUnit RADIAN = new MeasureUnit("angle", "radian", " rad", " rad", " radian", " radians");
    public static final MeasureUnit REVOLUTION_ANGLE = new MeasureUnit("angle", "revolution", " rev", " rev", " revolution", " revolutions");
    public static final MeasureUnit PERCENT = new MeasureUnit("concentr", "percent", "%", "%", " percent", " percent");
    public static final MeasureUnit PERMILLE = new MeasureUnit("concentr", "permille", "‰", "‰", " permille", " permille");
    public static final MeasureUnit HERTZ = new MeasureUnit("frequency", "hertz", " Hz", " Hz", " hertz", " hertz");
    public static final MeasureUnit KILOHERTZ = new MeasureUnit("frequency", "kilohertz", " kHz", " kHz", " kilohertz", " kilohertz");
    public static final MeasureUnit MEGAHERTZ = new MeasureUnit("frequency", "megahertz", " MHz", " MHz", " megahertz", " megahertz");
    public static final MeasureUnit GIGAHERTZ = new MeasureUnit("frequency", "gigahertz", " GHz", " GHz", " gigahertz", " gigahertz");
    public static final MeasureUnit WATT = new MeasureUnit("power", "watt", " W", " W", " watt", " watts");
    public static final MeasureUnit KILOWATT = new MeasureUnit("power", "kilowatt", " kW", " kW", " kilowatt", " kilowatts");
    public static final MeasureUnit HORSEPOWER = new MeasureUnit("power", "horsepower", " hp", " hp", " horsepower", " horsepower");
    public static final MeasureUnit JOULE = new MeasureUnit("energy", "joule", " J", " J", " joule", " joules");
    public static final MeasureUnit KILOJOULE = new MeasureUnit("energy", "kilojoule", " kJ", " kJ", " kilojoule", " kilojoules");
    public static final MeasureUnit CALORIE = new MeasureUnit("energy", "calorie", " cal", " cal", " calorie", " calories");
    public static final MeasureUnit KILOCALORIE = new MeasureUnit("energy", "kilocalorie", " kcal", " kcal", " kilocalorie", " kilocalories");
    public static final MeasureUnit KILOWATT_HOUR = new MeasureUnit("energy", "kilowatt-hour", " kWh", " kWh", " kilowatt-hour", " kilowatt-hours");
    public static final MeasureUnit VOLT = new MeasureUnit("electric", "volt", " V", " V", " volt", " volts");
    public static final MeasureUnit AMPERE = new MeasureUnit("electric", "ampere", " A", " A", " ampere", " amperes");
    public static final MeasureUnit OHM = new MeasureUnit("electric", "ohm", " Ω", " Ω", " ohm", " ohms");
    public static final MeasureUnit MILLIAMPERE = new MeasureUnit("electric", "milliampere", " mA", " mA", " milliampere", " milliamperes");
    public static final MeasureUnit HECTOPASCAL = new MeasureUnit("pressure", "hectopascal", " hPa", " hPa", " hectopascal", " hectopascals");
    public static final MeasureUnit INCH_HG = new MeasureUnit("pressure", "inch-hg", " inHg", " inHg", " inch of mercury", " inches of mercury");
    public static final MeasureUnit MILLIBAR = new MeasureUnit("pressure", "millibar", " mbar", " mbar", " millibar", " millibars");
    public static final MeasureUnit MILLIMETER_OF_MERCURY = new MeasureUnit("pressure", "millimeter-of-mercury", " mmHg", " mmHg", " millimeter of mercury", " millimeters of mercury");
    public static final MeasureUnit POUND_PER_SQUARE_INCH = new MeasureUnit("pressure", "pound-per-square-inch", " psi", " psi", " pound per square inch", " pounds per square inch");
    public static final MeasureUnit LITER_PER_KILOMETER = new MeasureUnit("consumption", "liter-per-kilometer", " L/km", " L/km", " liter per kilometer", " liters per kilometer");
    public static final MeasureUnit MILE_PER_GALLON = new MeasureUnit("consumption", "mile-per-gallon", " mpg", " mpg", " mile per gallon", " miles per gallon");
    public static final MeasureUnit LUX = new MeasureUnit("light", "lux", " lx", " lx", " lux", " lux");
    public static final MeasureUnit NEWTON = new MeasureUnit("force", "newton", " N", " N", " newton", " newtons");
    public static final MeasureUnit CARAT = new MeasureUnit("mass", "carat", " CD", " CD", " carat", " carats");
    public static final MeasureUnit CUBIC_METER = new MeasureUnit("volume", "cubic-meter", " m³", " m³", " cubic meter", " cubic meters");
    public static final MeasureUnit MICROGRAM = new MeasureUnit("mass", "microgram", " µg", " µg", " microgram", " micrograms");
    public static final MeasureUnit MICROMETER = new MeasureUnit("length", "micrometer", " µm", " µm", " micrometer", " micrometers");
    public static final MeasureUnit ACRE_FOOT = new MeasureUnit("volume", "acre-foot", " ac ft", " ac ft", " acre-foot", " acre-feet");
    public static final MeasureUnit ASTRONOMICAL_UNIT = new MeasureUnit("length", "astronomical-unit", " au", " au", " astronomical unit", " astronomical units");
    public static final MeasureUnit BUSHEL = new MeasureUnit("volume", "bushel", " bu", " bu", " bushel", " bushels");
    public static final MeasureUnit CENTILITER = new MeasureUnit("volume", "centiliter", " cL", " cL", " centiliter", " centiliters");
    public static final MeasureUnit CENTURY = new MeasureUnit("duration", "century", " c", " c", " century", " centuries");
    public static final MeasureUnit CUBIC_CENTIMETER = new MeasureUnit("volume", "cubic-centimeter", " cm³", " cm³", " cubic centimeter", " cubic centimeters");
    public static final MeasureUnit CUBIC_FOOT = new MeasureUnit("volume", "cubic-foot", " ft³", " ft³", " cubic foot", " cubic feet");
    public static final MeasureUnit CUBIC_INCH = new MeasureUnit("volume", "cubic-inch", " in³", " in³", " cubic inch", " cubic inches");
    public static final MeasureUnit CUBIC_KILOMETER = new MeasureUnit("volume", "cubic-kilometer", " km³", " km³", " cubic kilometer", " cubic kilometers");
    public static final MeasureUnit CUBIC_MILE = new MeasureUnit("volume", "cubic-mile", " mi³", " mi³", " cubic mile", " cubic miles");
    public static final MeasureUnit CUBIC_YARD = new MeasureUnit("volume", "cubic-yard", " yd³", " yd³", " cubic yard", " cubic yards");
    public static final MeasureUnit CUP_METRIC = new MeasureUnit("volume", "cup-metric", " mc", " mc", " metric cup", " metric cups");
    public static final MeasureUnit DECILITER = new MeasureUnit("volume", "deciliter", " dL", " dL", " deciliter", " deciliters");
    public static final MeasureUnit DECIMETER = new MeasureUnit("length", "decimeter", " dm", " dm", " decimeter", " decimeters");
    public static final MeasureUnit FATHOM = new MeasureUnit("length", "fathom", " fth", " fth", " fathom", " fathoms");
    public static final MeasureUnit FOODCALORIE = new MeasureUnit("energy", "foodcalorie", " Cal", " Cal", " Calorie", " Calories");
    public static final MeasureUnit FURLONG = new MeasureUnit("length", "furlong", " fur", " fur", " furlong", " furlongs");
    public static final MeasureUnit GALLON_IMPERIAL = new MeasureUnit("volume", "gallon-imperial", " gal Imp.", " gal Imp.", " Imp. gallon", " Imp. gallons");
    public static final MeasureUnit GIGAWATT = new MeasureUnit("power", "gigawatt", " GW", " GW", " gigawatt", " gigawatts");
    public static final MeasureUnit G_FORCE = new MeasureUnit("acceleration", "g-force", " G", " G", " g-force", " g-force");
    public static final MeasureUnit HECTOLITER = new MeasureUnit("volume", "hectoliter", " hL", " hL", " hectoliter", " hectoliters");
    public static final MeasureUnit KARAT = new MeasureUnit("proportion", "karat", " kt", " kt", " karat", " karats");
    public static final MeasureUnit LIGHT_YEAR = new MeasureUnit("length", "light-year", " ly", " ly", " light year", " light years");
    public static final MeasureUnit LITER_PER_100KILOMETERS = new MeasureUnit("consumption", "liter-per-100kilometers", " L/100km", " L/100km", " liter per 100 kilometers", " liters per 100 kilometers");
    public static final MeasureUnit MEGALITER = new MeasureUnit("volume", "megaliter", " ML", " ML", " megaliter", " megaliters");
    public static final MeasureUnit MEGAWATT = new MeasureUnit("power", "megawatt", " MW", " MW", " megawatt", " megawatts");
    public static final MeasureUnit METER_PER_SECOND_SQUARED = new MeasureUnit("acceleration", "meter-per-second-squared", " m/s²", " m/s²", " meter per second squared", " meters per second squared");
    public static final MeasureUnit METRIC_TON = TONNE;
    public static final MeasureUnit MILE_PER_GALLON_IMPERIAL = new MeasureUnit("consumption", "mile-per-gallon-imperial", " mpg Imp.", " mpg Imp.", " mile per Imp. gallon", " miles per Imp. gallon");
    public static final MeasureUnit MILE_SCANDINAVIAN = new MeasureUnit("length", "mile-scandinavian", " smi", " smi", " mile-scandinavian", " miles-scandinavian");
    public static final MeasureUnit MILLIGRAM_PER_DECILITER = new MeasureUnit("concentr", "milligram-per-deciliter", " mg/dL", " mg/dL", " milligram per deciliter", " milligrams per deciliter");
    public static final MeasureUnit MILLIMOLE_PER_LITER = new MeasureUnit("concentr", "millimole-per-liter", " mmol/L", " mmol/L", " millimole per liter", " millimoles per liter");
    public static final MeasureUnit MILLIWATT = new MeasureUnit("power", "milliwatt", " mW", " mW", " milliwatt", " milliwatts");
    public static final MeasureUnit NANOMETER = new MeasureUnit("length", "nanometer", " nm", " nm", " nanometer", " nanometers");
    public static final MeasureUnit OUNCE_TROY = new MeasureUnit("mass", "ounce-troy", " oz t", " oz t", " troy ounce", " troy ounces");
    public static final MeasureUnit PARSEC = new MeasureUnit("length", "parsec", " pc", " pc", " parsec", " parsecs");
    public static final MeasureUnit PART_PER_MILLION = new MeasureUnit("concentr", "part-per-million", " ppm", " ppm", " part per million", " parts per million");
    public static final MeasureUnit PICOMETER = new MeasureUnit("length", "picometer", " pm", " pm", " picometer", " picometers");
    public static final MeasureUnit PINT = new MeasureUnit("volume", "pint", " pt", " pt", " pint", " pints");
    public static final MeasureUnit PINT_METRIC = new MeasureUnit("volume", "pint-metric", " mpt", " mpt", " metric pint", " metric pints");
    public static final MeasureUnit POINT = new MeasureUnit("length", "point", " pt", " pt", " point", " points");
    public static final MeasureUnit QUART = new MeasureUnit("volume", "quart", " qt", " qt", " quart", " quarts");
    public static final MeasureUnit SQUARE_CENTIMETER = new MeasureUnit("area", "square-centimeter", " cm²", " cm²", " square centimeter", " square centimeters");
    public static final MeasureUnit SQUARE_INCH = new MeasureUnit("area", "square-inch", " in²", " in²", " square inch", " square inches");
    public static final MeasureUnit SQUARE_YARD = new MeasureUnit("area", "square-yard", " yd²", " yd²", " square yard", " square yards");
    public static final MeasureUnit TERABIT = new MeasureUnit("digital", "terabit", " Tb", " Tb", " terabit", " terabits");
    public static final MeasureUnit TON = new MeasureUnit("mass", "ton", " tn", " tn", " ton", " tons");
}
