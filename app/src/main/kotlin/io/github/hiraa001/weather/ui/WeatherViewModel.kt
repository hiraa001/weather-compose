package io.github.hiraa001.weather.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.hiraa001.weather.AppContainer
import io.github.hiraa001.weather.data.WeatherRepository
import io.github.hiraa001.weather.data.local.UnitPreferences
import io.github.hiraa001.weather.domain.Place
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Holds the screen state and survives rotation. The UI only reads [state] and calls
 * the `on...` functions; it never talks to the repository itself.
 */
@OptIn(FlowPreview::class)
class WeatherViewModel(
    private val repository: WeatherRepository,
    private val unitPreferences: UnitPreferences,
) : ViewModel() {

    private val _state = MutableStateFlow(WeatherScreenState())
    val state: StateFlow<WeatherScreenState> = _state.asStateFlow()

    private val queries = MutableStateFlow("")
    private var forecastJob: Job? = null
    private var lastRequested: Place? = null

    init {
        viewModelScope.launch {
            unitPreferences.unit.collect { unit -> _state.update { it.copy(unit = unit) } }
        }
        viewModelScope.launch {
            // Wait until typing pauses, and drop a search that is still running when a
            // newer query arrives (collectLatest cancels it).
            queries.debounce(SEARCH_DEBOUNCE_MS)
                .map { it.trim() }
                .distinctUntilChanged()
                .collectLatest(::search)
        }
        viewModelScope.launch { showCachedThenRefresh() }
    }

    fun onQueryChange(query: String) {
        _state.update { it.copy(query = query) }
        queries.value = query
    }

    fun onPlaceSelected(place: Place) {
        queries.value = ""
        _state.update { it.copy(query = "", searchResults = null) }
        loadForecast(place, keepCurrent = false)
    }

    /** Pull-to-refresh: keep showing the current forecast while the new one loads. */
    fun onRefresh() {
        val place = (state.value.weather as? UiState.Success)?.data?.place ?: return
        loadForecast(place, keepCurrent = true)
    }

    fun onRetry() {
        lastRequested?.let { loadForecast(it, keepCurrent = false) }
    }

    fun onToggleUnit() {
        val next = state.value.unit.toggled()
        _state.update { it.copy(unit = next) } // show it at once; the store confirms it
        viewModelScope.launch { unitPreferences.setUnit(next) }
    }

    private suspend fun showCachedThenRefresh() {
        val cached = runCatching { repository.lastForecast() }.getOrNull()
        if (cached == null) {
            _state.update { it.copy(weather = UiState.Empty) }
        } else {
            _state.update { it.copy(weather = UiState.Success(cached)) }
            loadForecast(cached.place, keepCurrent = true)
        }
    }

    private suspend fun search(query: String) {
        if (query.length < MIN_QUERY_LENGTH) {
            _state.update { it.copy(searchResults = null) }
            return
        }
        _state.update { it.copy(searchResults = UiState.Loading) }
        val result = try {
            val places = repository.searchPlaces(query)
            if (places.isEmpty()) UiState.Empty else UiState.Success(places)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UiState.Error(e.toErrorReason())
        }
        _state.update { it.copy(searchResults = result) }
    }

    private fun loadForecast(place: Place, keepCurrent: Boolean) {
        lastRequested = place
        forecastJob?.cancel() // a newer request always wins
        forecastJob = viewModelScope.launch {
            if (keepCurrent) {
                _state.update { it.copy(isRefreshing = true) }
            } else {
                _state.update { it.copy(weather = UiState.Loading) }
            }
            try {
                val snapshot = repository.getForecast(place)
                _state.update { it.copy(weather = UiState.Success(snapshot), isRefreshing = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { current ->
                    val shown = (current.weather as? UiState.Success)?.data
                    if (keepCurrent && shown != null && shown.place.id == place.id) {
                        // Keep what is on screen, but say it is no longer live.
                        current.copy(weather = UiState.Success(shown.copy(fromCache = true)), isRefreshing = false)
                    } else {
                        current.copy(weather = UiState.Error(e.toErrorReason()), isRefreshing = false)
                    }
                }
            }
        }
    }

    companion object {
        const val SEARCH_DEBOUNCE_MS = 400L
        const val MIN_QUERY_LENGTH = 2

        fun factory(container: AppContainer) = viewModelFactory {
            initializer { WeatherViewModel(container.weatherRepository, container.unitPreferences) }
        }
    }
}
