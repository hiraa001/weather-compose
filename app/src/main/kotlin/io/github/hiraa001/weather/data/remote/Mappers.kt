package io.github.hiraa001.weather.data.remote

import io.github.hiraa001.weather.domain.CurrentWeather
import io.github.hiraa001.weather.domain.DailyWeather
import io.github.hiraa001.weather.domain.Forecast
import io.github.hiraa001.weather.domain.HourlyWeather
import io.github.hiraa001.weather.domain.Place

const val HOURS_SHOWN = 24
const val DAYS_SHOWN = 7

fun GeocodingResult.toPlace(): Place = Place(
    id = id,
    name = name,
    region = region,
    country = country,
    latitude = latitude,
    longitude = longitude,
)

fun ForecastResponse.toForecast(): Forecast = Forecast(
    current = CurrentWeather(
        time = current.time,
        temperatureC = current.temperature,
        feelsLikeC = current.apparentTemperature,
        humidityPercent = current.humidity,
        windKmh = current.windSpeed,
        weatherCode = current.weatherCode,
        isDay = current.isDay == 1,
    ),
    hourly = hourly.nextHours(from = current.time),
    daily = daily.toDays(),
)

/**
 * Open-Meteo returns every hour from midnight. Keep the 24 hours that start with the
 * current hour. The times are local ISO strings of the same length, so plain string
 * comparison sorts them correctly.
 */
private fun HourlyDto.nextHours(from: String): List<HourlyWeather> {
    val currentHour = from.take(13) + ":00" // "2026-12-08T14:15" -> "2026-12-08T14:00"
    val start = time.indexOfFirst { it >= currentHour }.takeIf { it >= 0 } ?: return emptyList()
    return (start until time.size).mapNotNull { i ->
        val temperature = temperature.getOrNull(i) ?: return@mapNotNull null
        HourlyWeather(
            time = time[i],
            temperatureC = temperature,
            weatherCode = weatherCode.getOrNull(i) ?: -1,
            precipitationChance = precipitationProbability.getOrNull(i) ?: 0,
        )
    }.take(HOURS_SHOWN)
}

private fun DailyDto.toDays(): List<DailyWeather> = time.indices.mapNotNull { i ->
    val max = temperatureMax.getOrNull(i) ?: return@mapNotNull null
    val min = temperatureMin.getOrNull(i) ?: return@mapNotNull null
    DailyWeather(
        date = time[i],
        maxC = max,
        minC = min,
        weatherCode = weatherCode.getOrNull(i) ?: -1,
        precipitationChance = precipitationProbabilityMax.getOrNull(i) ?: 0,
    )
}.take(DAYS_SHOWN)
