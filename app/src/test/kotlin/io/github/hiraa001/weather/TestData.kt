package io.github.hiraa001.weather

import io.github.hiraa001.weather.data.remote.CurrentDto
import io.github.hiraa001.weather.data.remote.DailyDto
import io.github.hiraa001.weather.data.remote.ForecastResponse
import io.github.hiraa001.weather.data.remote.HourlyDto
import io.github.hiraa001.weather.domain.CurrentWeather
import io.github.hiraa001.weather.domain.Forecast
import io.github.hiraa001.weather.domain.ForecastSnapshot
import io.github.hiraa001.weather.domain.Place

object TestData {
    val leeds = Place(id = 2644688, name = "Leeds", region = "England", country = "United Kingdom", latitude = 53.79, longitude = -1.55)
    val paris = Place(id = 2988507, name = "Paris", region = "Ile-de-France", country = "France", latitude = 48.85, longitude = 2.35)

    /** Two days of hourly data starting at midnight, current time 14:15 on day one. */
    fun forecastResponse(currentTime: String = "2026-12-08T14:15"): ForecastResponse {
        val hours = (0 until 48).map { i ->
            val day = if (i < 24) "08" else "09"
            "2026-12-${day}T${(i % 24).toString().padStart(2, '0')}:00"
        }
        return ForecastResponse(
            current = CurrentDto(
                time = currentTime,
                temperature = 8.4,
                apparentTemperature = 5.9,
                humidity = 81,
                windSpeed = 18.0,
                weatherCode = 2,
                isDay = 1,
            ),
            hourly = HourlyDto(
                time = hours,
                temperature = hours.indices.map { it.toDouble() },
                weatherCode = hours.map { 61 },
                precipitationProbability = hours.indices.map { it % 100 },
            ),
            daily = DailyDto(
                time = (8..14).map { "2026-12-${it.toString().padStart(2, '0')}" },
                weatherCode = listOf(3, 61, 80, 2, 0, 71, 45),
                temperatureMax = List(7) { 10.0 + it },
                temperatureMin = List(7) { 2.0 + it },
                precipitationProbabilityMax = List(7) { it * 10 },
            ),
        )
    }

    fun snapshot(place: Place = leeds, temperature: Double = 8.4, fetchedAt: Long = 1_000L, fromCache: Boolean = false) =
        ForecastSnapshot(
            place = place,
            forecast = Forecast(
                current = CurrentWeather("2026-12-08T14:15", temperature, temperature - 2, 80, 10.0, 0, isDay = true),
                hourly = emptyList(),
                daily = emptyList(),
            ),
            fetchedAtEpochMillis = fetchedAt,
            fromCache = fromCache,
        )
}
