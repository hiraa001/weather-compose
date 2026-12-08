package io.github.hiraa001.weather.domain

/**
 * WMO weather interpretation codes used by Open-Meteo, grouped into the conditions a
 * person cares about. The icon is an emoji so the app needs no icon pack; the label
 * doubles as the content description for screen readers.
 */
enum class WeatherCondition(val label: String, private val dayIcon: String, private val nightIcon: String = dayIcon) {
    CLEAR("Clear sky", "☀️", "🌙"),
    MAINLY_CLEAR("Mainly clear", "🌤️", "🌙"),
    PARTLY_CLOUDY("Partly cloudy", "⛅", "☁️"),
    OVERCAST("Overcast", "☁️"),
    FOG("Fog", "🌫️"),
    DRIZZLE("Drizzle", "🌦️", "🌧️"),
    FREEZING_DRIZZLE("Freezing drizzle", "🌧️"),
    RAIN("Rain", "🌧️"),
    FREEZING_RAIN("Freezing rain", "🌧️"),
    SNOW("Snow", "🌨️"),
    SNOW_GRAINS("Snow grains", "🌨️"),
    RAIN_SHOWERS("Rain showers", "🌦️", "🌧️"),
    SNOW_SHOWERS("Snow showers", "🌨️"),
    THUNDERSTORM("Thunderstorm", "⛈️"),
    THUNDERSTORM_HAIL("Thunderstorm with hail", "⛈️"),
    UNKNOWN("Unknown", "❔");

    fun icon(isDay: Boolean = true): String = if (isDay) dayIcon else nightIcon

    companion object {
        fun fromCode(code: Int): WeatherCondition = when (code) {
            0 -> CLEAR
            1 -> MAINLY_CLEAR
            2 -> PARTLY_CLOUDY
            3 -> OVERCAST
            45, 48 -> FOG
            51, 53, 55 -> DRIZZLE
            56, 57 -> FREEZING_DRIZZLE
            61, 63, 65 -> RAIN
            66, 67 -> FREEZING_RAIN
            71, 73, 75 -> SNOW
            77 -> SNOW_GRAINS
            80, 81, 82 -> RAIN_SHOWERS
            85, 86 -> SNOW_SHOWERS
            95 -> THUNDERSTORM
            96, 99 -> THUNDERSTORM_HAIL
            else -> UNKNOWN
        }
    }
}
