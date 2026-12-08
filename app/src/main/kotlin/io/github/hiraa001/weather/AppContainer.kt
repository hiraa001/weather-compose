package io.github.hiraa001.weather

import android.content.Context
import io.github.hiraa001.weather.data.DefaultWeatherRepository
import io.github.hiraa001.weather.data.WeatherRepository
import io.github.hiraa001.weather.data.local.DataStoreLocalStore
import io.github.hiraa001.weather.data.local.UnitPreferences
import io.github.hiraa001.weather.data.local.weatherDataStore
import io.github.hiraa001.weather.data.remote.OpenMeteoApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import java.util.concurrent.TimeUnit

/**
 * Manual dependency injection: every long-lived object is built once, here.
 * For an app this size it is clearer than Hilt, and tests simply pass fakes
 * to the constructors instead.
 */
class AppContainer(context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true // the API may add fields at any time
    }

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val api: OpenMeteoApi = Retrofit.Builder()
        .baseUrl(OpenMeteoApi.BASE_URL)
        .client(okHttp)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create()

    private val localStore = DataStoreLocalStore(context.applicationContext.weatherDataStore, json)

    val weatherRepository: WeatherRepository = DefaultWeatherRepository(api, localStore)
    val unitPreferences: UnitPreferences = localStore
}
