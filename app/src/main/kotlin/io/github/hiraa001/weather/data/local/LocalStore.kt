package io.github.hiraa001.weather.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.hiraa001.weather.domain.ForecastSnapshot
import io.github.hiraa001.weather.domain.TemperatureUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.io.IOException

/** Keeps the last forecast so the app has something to show offline. */
interface ForecastCache {
    suspend fun load(): ForecastSnapshot?
    suspend fun save(snapshot: ForecastSnapshot)
}

/** The user's °C / °F choice, remembered across launches. */
interface UnitPreferences {
    val unit: Flow<TemperatureUnit>
    suspend fun setUnit(unit: TemperatureUnit)
}

val Context.weatherDataStore: DataStore<Preferences> by preferencesDataStore(name = "weather")

/**
 * Both small pieces of local state live in one Preferences DataStore. The forecast is
 * one JSON string: the app only ever needs "the last result", so a database (Room)
 * would be more machinery than the job needs.
 */
class DataStoreLocalStore(
    private val dataStore: DataStore<Preferences>,
    private val json: Json,
) : ForecastCache, UnitPreferences {

    private val data: Flow<Preferences> = dataStore.data.catch { error ->
        // A corrupt or unreadable file should not crash the app: start empty instead.
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    override suspend fun load(): ForecastSnapshot? {
        val raw = data.first()[KEY_FORECAST] ?: return null
        return runCatching { json.decodeFromString<ForecastSnapshot>(raw) }.getOrNull()
    }

    override suspend fun save(snapshot: ForecastSnapshot) {
        dataStore.edit { it[KEY_FORECAST] = json.encodeToString(ForecastSnapshot.serializer(), snapshot) }
    }

    override val unit: Flow<TemperatureUnit> = data.map { prefs ->
        prefs[KEY_UNIT]?.let { name -> TemperatureUnit.entries.firstOrNull { it.name == name } }
            ?: TemperatureUnit.CELSIUS
    }

    override suspend fun setUnit(unit: TemperatureUnit) {
        dataStore.edit { it[KEY_UNIT] = unit.name }
    }

    private companion object {
        val KEY_FORECAST = stringPreferencesKey("last_forecast")
        val KEY_UNIT = stringPreferencesKey("temperature_unit")
    }
}
