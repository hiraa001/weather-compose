package io.github.hiraa001.weather.domain

import kotlinx.serialization.Serializable

/** A place returned by city search. */
@Serializable
data class Place(
    val id: Long,
    val name: String,
    val region: String? = null,
    val country: String? = null,
    val latitude: Double,
    val longitude: Double,
) {
    /** "Leeds, England, United Kingdom" without repeated parts. */
    val displayName: String
        get() = listOfNotNull(name, region, country).filter { it.isNotBlank() }.distinct().joinToString(", ")
}

/**
 * Temperatures are always stored in Celsius and wind in km/h. The unit toggle only
 * changes how they are shown, so switching units never needs a new network call
 * and the cache stays valid.
 */
@Serializable
data class Forecast(
    val current: CurrentWeather,
    val hourly: List<HourlyWeather>,
    val daily: List<DailyWeather>,
)

@Serializable
data class CurrentWeather(
    /** Local time at the place, ISO-8601 without zone, e.g. "2026-12-08T14:15". */
    val time: String,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val windKmh: Double,
    val weatherCode: Int,
    val isDay: Boolean,
) {
    val condition: WeatherCondition get() = WeatherCondition.fromCode(weatherCode)
}

@Serializable
data class HourlyWeather(
    val time: String,
    val temperatureC: Double,
    val weatherCode: Int,
    val precipitationChance: Int,
) {
    val condition: WeatherCondition get() = WeatherCondition.fromCode(weatherCode)
}

@Serializable
data class DailyWeather(
    /** Local date, e.g. "2026-12-08". */
    val date: String,
    val maxC: Double,
    val minC: Double,
    val weatherCode: Int,
    val precipitationChance: Int,
) {
    val condition: WeatherCondition get() = WeatherCondition.fromCode(weatherCode)
}

/** One forecast for one place, plus when it was fetched and whether it came from the cache. */
@Serializable
data class ForecastSnapshot(
    val place: Place,
    val forecast: Forecast,
    val fetchedAtEpochMillis: Long,
    val fromCache: Boolean = false,
)
