package io.github.hiraa001.weather.domain

import io.github.hiraa001.weather.ui.formatFetchedAt
import io.github.hiraa001.weather.ui.formatHour
import io.github.hiraa001.weather.ui.formatWeekday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale

class DomainTest {

    @Test
    fun `weather codes map to conditions`() {
        assertEquals(WeatherCondition.CLEAR, WeatherCondition.fromCode(0))
        assertEquals(WeatherCondition.FOG, WeatherCondition.fromCode(48))
        assertEquals(WeatherCondition.RAIN_SHOWERS, WeatherCondition.fromCode(81))
        assertEquals(WeatherCondition.THUNDERSTORM_HAIL, WeatherCondition.fromCode(99))
        assertEquals(WeatherCondition.UNKNOWN, WeatherCondition.fromCode(42))
    }

    @Test
    fun `clear sky has a night icon`() {
        assertNotEquals(WeatherCondition.CLEAR.icon(isDay = true), WeatherCondition.CLEAR.icon(isDay = false))
    }

    @Test
    fun `temperature and wind convert to imperial`() {
        assertEquals("21°", TemperatureUnit.CELSIUS.formatTemperature(20.6))
        assertEquals("32°", TemperatureUnit.FAHRENHEIT.formatTemperature(0.0))
        assertEquals("212°", TemperatureUnit.FAHRENHEIT.formatTemperature(100.0))
        assertEquals("10 km/h", TemperatureUnit.CELSIUS.formatWind(10.0))
        assertEquals("6 mph", TemperatureUnit.FAHRENHEIT.formatWind(10.0))
        assertEquals(TemperatureUnit.CELSIUS, TemperatureUnit.FAHRENHEIT.toggled())
    }

    @Test
    fun `display name drops blank and repeated parts`() {
        val singapore = Place(1, "Singapore", region = "Singapore", country = "Singapore", latitude = 1.3, longitude = 103.8)
        assertEquals("Singapore", singapore.displayName)
        assertEquals("Leeds, United Kingdom", Place(2, "Leeds", "", "United Kingdom", 0.0, 0.0).displayName)
    }

    @Test
    fun `formatters`() {
        assertEquals("14:00", formatHour("2026-12-08T14:00"))
        assertEquals("Wed", formatWeekday("2026-12-09", Locale.UK))
        val now = Instant.parse("2026-12-08T18:00:00Z")
        assertEquals("14:05", formatFetchedAt(Instant.parse("2026-12-08T14:05:00Z").toEpochMilli(), ZoneOffset.UTC, now))
        assertEquals("7 Dec, 09:30", formatFetchedAt(Instant.parse("2026-12-07T09:30:00Z").toEpochMilli(), ZoneOffset.UTC, now))
    }
}
