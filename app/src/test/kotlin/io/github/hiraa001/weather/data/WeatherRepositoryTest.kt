package io.github.hiraa001.weather.data

import io.github.hiraa001.weather.FakeOpenMeteoApi
import io.github.hiraa001.weather.InMemoryForecastCache
import io.github.hiraa001.weather.TestData
import io.github.hiraa001.weather.data.remote.GeocodingResponse
import io.github.hiraa001.weather.data.remote.GeocodingResult
import io.github.hiraa001.weather.domain.WeatherCondition
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class WeatherRepositoryTest {

    private val api = FakeOpenMeteoApi()
    private val cache = InMemoryForecastCache()
    private val repository = DefaultWeatherRepository(api, cache, clock = { 42L })

    @Test
    fun `search maps results to places`() = runTest {
        api.geocoding = GeocodingResponse(
            listOf(GeocodingResult(2644688, "Leeds", 53.79, -1.55, country = "United Kingdom", region = "England")),
        )

        val places = repository.searchPlaces("  Leeds ")

        assertEquals(listOf("Leeds"), api.searchedNames) // trimmed before the call
        assertEquals("Leeds, England, United Kingdom", places.single().displayName)
        assertEquals(53.79, places.single().latitude, 0.0)
    }

    @Test
    fun `search with no results field returns an empty list`() = runTest {
        api.geocoding = GeocodingResponse(results = null)
        assertTrue(repository.searchPlaces("Xyzzy").isEmpty())
    }

    @Test
    fun `one letter query does not call the API`() = runTest {
        assertTrue(repository.searchPlaces("L").isEmpty())
        assertTrue(api.searchedNames.isEmpty())
    }

    @Test
    fun `forecast keeps the 24 hours from the current hour`() = runTest {
        val forecast = repository.getForecast(TestData.leeds).forecast

        assertEquals(24, forecast.hourly.size)
        assertEquals("2026-12-08T14:00", forecast.hourly.first().time)
        assertEquals("2026-12-09T13:00", forecast.hourly.last().time)
    }

    @Test
    fun `forecast maps current conditions and seven days`() = runTest {
        val forecast = repository.getForecast(TestData.leeds).forecast

        assertEquals(8.4, forecast.current.temperatureC, 0.0)
        assertEquals(81, forecast.current.humidityPercent)
        assertTrue(forecast.current.isDay)
        assertEquals(WeatherCondition.PARTLY_CLOUDY, forecast.current.condition)
        assertEquals(7, forecast.daily.size)
        assertEquals(WeatherCondition.RAIN, forecast.daily[1].condition)
        assertEquals(16.0, forecast.daily.last().maxC, 0.0)
    }

    @Test
    fun `successful forecast is cached with its fetch time`() = runTest {
        val result = repository.getForecast(TestData.leeds)

        assertFalse(result.fromCache)
        assertEquals(42L, result.fetchedAtEpochMillis)
        assertEquals(result, cache.stored)
    }

    @Test
    fun `network failure falls back to the cached forecast of the same place`() = runTest {
        cache.stored = TestData.snapshot(TestData.leeds, fetchedAt = 7L)
        api.error = IOException("offline")

        val result = repository.getForecast(TestData.leeds)

        assertTrue(result.fromCache)
        assertEquals(7L, result.fetchedAtEpochMillis)
    }

    @Test(expected = IOException::class)
    fun `network failure for a different place throws`() = runTest {
        cache.stored = TestData.snapshot(TestData.paris)
        api.error = IOException("offline")
        repository.getForecast(TestData.leeds)
    }

    @Test(expected = SerializationException::class)
    fun `a bad response is not hidden behind the cache`() = runTest {
        cache.stored = TestData.snapshot(TestData.leeds)
        api.error = SerializationException("bad json")
        repository.getForecast(TestData.leeds)
    }

    @Test
    fun `last forecast is marked as cached`() = runTest {
        assertNull(repository.lastForecast())
        cache.stored = TestData.snapshot()
        assertTrue(repository.lastForecast()!!.fromCache)
    }
}
