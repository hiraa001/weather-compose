package io.github.hiraa001.weather

import io.github.hiraa001.weather.data.WeatherRepository
import io.github.hiraa001.weather.data.local.ForecastCache
import io.github.hiraa001.weather.data.local.UnitPreferences
import io.github.hiraa001.weather.data.remote.ForecastResponse
import io.github.hiraa001.weather.data.remote.GeocodingResponse
import io.github.hiraa001.weather.data.remote.OpenMeteoApi
import io.github.hiraa001.weather.domain.ForecastSnapshot
import io.github.hiraa001.weather.domain.Place
import io.github.hiraa001.weather.domain.TemperatureUnit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Stands in for Retrofit: returns canned responses or throws a chosen error. */
class FakeOpenMeteoApi : OpenMeteoApi {
    var geocoding: GeocodingResponse = GeocodingResponse()
    var forecast: ForecastResponse = TestData.forecastResponse()
    var error: Throwable? = null
    val searchedNames = mutableListOf<String>()
    var forecastCalls = 0

    override suspend fun searchPlaces(name: String, count: Int, language: String, format: String): GeocodingResponse {
        searchedNames += name
        error?.let { throw it }
        return geocoding
    }

    override suspend fun forecast(
        latitude: Double,
        longitude: Double,
        current: String,
        hourly: String,
        daily: String,
        timezone: String,
        forecastDays: Int,
    ): ForecastResponse {
        forecastCalls++
        error?.let { throw it }
        return forecast
    }
}

class InMemoryForecastCache(var stored: ForecastSnapshot? = null) : ForecastCache {
    override suspend fun load(): ForecastSnapshot? = stored
    override suspend fun save(snapshot: ForecastSnapshot) {
        stored = snapshot
    }
}

class FakeUnitPreferences(initial: TemperatureUnit = TemperatureUnit.CELSIUS) : UnitPreferences {
    private val flow = MutableStateFlow(initial)
    override val unit: StateFlow<TemperatureUnit> = flow
    override suspend fun setUnit(unit: TemperatureUnit) {
        flow.value = unit
    }
}

/** Repository fake for ViewModel tests, with a gate to hold a request "in flight". */
class FakeWeatherRepository : WeatherRepository {
    var cached: ForecastSnapshot? = null
    var places: List<Place> = emptyList()
    var searchError: Throwable? = null
    var forecastError: Throwable? = null
    var forecastGate: CompletableDeferred<Unit>? = null
    var nextTemperature = 8.4
    val searchedQueries = mutableListOf<String>()

    override suspend fun searchPlaces(query: String): List<Place> {
        searchedQueries += query
        searchError?.let { throw it }
        return places
    }

    override suspend fun getForecast(place: Place): ForecastSnapshot {
        forecastGate?.await()
        forecastError?.let { throw it }
        return TestData.snapshot(place, temperature = nextTemperature, fetchedAt = 2_000L)
    }

    override suspend fun lastForecast(): ForecastSnapshot? = cached
}
