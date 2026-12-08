package io.github.hiraa001.weather.domain

import kotlin.math.roundToInt

/** How temperatures (and, with them, wind speed) are shown. Data is stored metric. */
enum class TemperatureUnit(val symbol: String, val windUnit: String) {
    CELSIUS("°C", "km/h"),
    FAHRENHEIT("°F", "mph");

    fun fromCelsius(celsius: Double): Double = when (this) {
        CELSIUS -> celsius
        FAHRENHEIT -> celsius * 9.0 / 5.0 + 32.0
    }

    fun fromKmh(kmh: Double): Double = when (this) {
        CELSIUS -> kmh
        FAHRENHEIT -> kmh * 0.621371
    }

    /** "12°" - the unit itself is shown once, in the toggle. */
    fun formatTemperature(celsius: Double): String = "${fromCelsius(celsius).roundToInt()}°"

    fun formatWind(kmh: Double): String = "${fromKmh(kmh).roundToInt()} $windUnit"

    fun toggled(): TemperatureUnit = if (this == CELSIUS) FAHRENHEIT else CELSIUS
}
