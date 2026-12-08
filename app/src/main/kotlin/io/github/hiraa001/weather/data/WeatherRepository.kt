package io.github.hiraa001.weather.data

import io.github.hiraa001.weather.data.local.ForecastCache
import io.github.hiraa001.weather.data.remote.OpenMeteoApi
import io.github.hiraa001.weather.data.remote.toForecast
import io.github.hiraa001.weather.data.remote.toPlace
import io.github.hiraa001.weather.domain.ForecastSnapshot
import io.github.hiraa001.weather.domain.Place
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

/** The only door the UI layer uses to reach weather data. */
interface WeatherRepository {
    /** Places whose name matches [query]. Queries shorter than 2 letters return nothing. */
    suspend fun searchPlaces(query: String): List<Place>

    /**
     * Network first. On success the result is cached. If the network fails and the cache
     * holds this same place, the cached copy comes back with `fromCache = true`;
     * otherwise the error is thrown.
     */
    suspend fun getForecast(place: Place): ForecastSnapshot

    /** The last cached forecast, used to show something straight away on launch. */
    suspend fun lastForecast(): ForecastSnapshot?
}

class DefaultWeatherRepository(
    private val api: OpenMeteoApi,
    private val cache: ForecastCache,
    private val clock: () -> Long = System::currentTimeMillis,
) : WeatherRepository {

    override suspend fun searchPlaces(query: String): List<Place> {
        val name = query.trim()
        if (name.length < MIN_QUERY_LENGTH) return emptyList()
        return api.searchPlaces(name).results.orEmpty().map { it.toPlace() }
    }

    override suspend fun getForecast(place: Place): ForecastSnapshot {
        return try {
            val fresh = ForecastSnapshot(
                place = place,
                forecast = api.forecast(place.latitude, place.longitude).toForecast(),
                fetchedAtEpochMillis = clock(),
            )
            cache.save(fresh)
            fresh
        } catch (e: CancellationException) {
            throw e // never swallow cancellation, or the coroutine can't stop
        } catch (e: Exception) {
            if (e !is IOException && e !is HttpException) throw e
            val cached = cache.load()
            if (cached != null && cached.place.id == place.id) cached.copy(fromCache = true) else throw e
        }
    }

    override suspend fun lastForecast(): ForecastSnapshot? = cache.load()?.copy(fromCache = true)

    companion object {
        const val MIN_QUERY_LENGTH = 2
    }
}
