package io.github.hiraa001.weather.ui

import app.cash.turbine.test
import io.github.hiraa001.weather.FakeUnitPreferences
import io.github.hiraa001.weather.FakeWeatherRepository
import io.github.hiraa001.weather.MainDispatcherRule
import io.github.hiraa001.weather.TestData
import io.github.hiraa001.weather.domain.ForecastSnapshot
import io.github.hiraa001.weather.domain.TemperatureUnit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = FakeWeatherRepository()
    private val unitPreferences = FakeUnitPreferences()

    private fun createViewModel() = WeatherViewModel(repository, unitPreferences)

    private fun WeatherScreenState.snapshot(): ForecastSnapshot = (weather as UiState.Success).data

    @Test
    fun `starts Empty when nothing is cached`() = runTest(mainRule.dispatcher) {
        val viewModel = createViewModel()
        assertEquals(UiState.Loading, viewModel.state.value.weather) // before the first load finishes
        advanceUntilIdle()
        assertEquals(UiState.Empty, viewModel.state.value.weather)
    }

    @Test
    fun `shows the cached forecast at once, then refreshes it`() = runTest(mainRule.dispatcher) {
        repository.cached = TestData.snapshot(temperature = 3.0, fromCache = true)
        repository.nextTemperature = 9.0
        repository.forecastGate = CompletableDeferred()
        val viewModel = createViewModel()

        runCurrent()
        val first = viewModel.state.value
        assertTrue(first.snapshot().fromCache)
        assertEquals(3.0, first.snapshot().forecast.current.temperatureC, 0.0)
        assertTrue(first.isRefreshing)

        repository.forecastGate!!.complete(Unit)
        advanceUntilIdle()
        val refreshed = viewModel.state.value
        assertFalse(refreshed.snapshot().fromCache)
        assertEquals(9.0, refreshed.snapshot().forecast.current.temperatureC, 0.0)
        assertFalse(refreshed.isRefreshing)
    }

    @Test
    fun `selecting a place goes Loading then Success`() = runTest(mainRule.dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        repository.forecastGate = CompletableDeferred()

        viewModel.state.test {
            assertEquals(UiState.Empty, awaitItem().weather)

            viewModel.onPlaceSelected(TestData.paris)
            assertEquals(UiState.Loading, awaitItem().weather)

            repository.forecastGate!!.complete(Unit)
            val success = awaitItem()
            assertEquals("Paris", success.snapshot().place.name)
            assertNull(success.searchResults)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `failed load with nothing on screen shows a network error, and retry recovers`() = runTest(mainRule.dispatcher) {
        repository.forecastError = IOException("offline")
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onPlaceSelected(TestData.leeds)
        advanceUntilIdle()
        assertEquals(UiState.Error(ErrorReason.NETWORK), viewModel.state.value.weather)

        repository.forecastError = null
        viewModel.onRetry()
        advanceUntilIdle()
        assertEquals("Leeds", viewModel.state.value.snapshot().place.name)
    }

    @Test
    fun `failed pull-to-refresh keeps the forecast and marks it offline`() = runTest(mainRule.dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onPlaceSelected(TestData.leeds)
        advanceUntilIdle()

        repository.forecastError = IOException("offline")
        viewModel.onRefresh()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.snapshot().fromCache)
        assertFalse(state.isRefreshing)
    }

    @Test
    fun `search waits for typing to pause`() = runTest(mainRule.dispatcher) {
        repository.places = listOf(TestData.leeds)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onQueryChange("Le")
        viewModel.onQueryChange("Lee")
        viewModel.onQueryChange("Leeds")
        advanceTimeBy(WeatherViewModel.SEARCH_DEBOUNCE_MS - 1)
        runCurrent()
        assertNull(viewModel.state.value.searchResults)

        advanceUntilIdle()
        assertEquals(listOf("Leeds"), repository.searchedQueries) // one call, not three
        assertEquals(UiState.Success(listOf(TestData.leeds)), viewModel.state.value.searchResults)
    }

    @Test
    fun `search with no matches is Empty and a failing search is Error`() = runTest(mainRule.dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onQueryChange("Xyzzy")
        advanceUntilIdle()
        assertEquals(UiState.Empty, viewModel.state.value.searchResults)

        repository.searchError = IOException("offline")
        viewModel.onQueryChange("Paris")
        advanceUntilIdle()
        assertEquals(UiState.Error(ErrorReason.NETWORK), viewModel.state.value.searchResults)
    }

    @Test
    fun `clearing the query closes the results panel`() = runTest(mainRule.dispatcher) {
        repository.places = listOf(TestData.leeds)
        val viewModel = createViewModel()
        viewModel.onQueryChange("Leeds")
        advanceUntilIdle()

        viewModel.onQueryChange("")
        advanceUntilIdle()
        assertNull(viewModel.state.value.searchResults)
    }

    @Test
    fun `unit toggle flips and is saved`() = runTest(mainRule.dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onToggleUnit()
        advanceUntilIdle()

        assertEquals(TemperatureUnit.FAHRENHEIT, viewModel.state.value.unit)
        assertEquals(TemperatureUnit.FAHRENHEIT, unitPreferences.unit.value)
    }
}
