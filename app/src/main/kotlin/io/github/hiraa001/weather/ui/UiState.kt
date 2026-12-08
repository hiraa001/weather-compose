package io.github.hiraa001.weather.ui

import io.github.hiraa001.weather.domain.ForecastSnapshot
import io.github.hiraa001.weather.domain.Place
import io.github.hiraa001.weather.domain.TemperatureUnit
import retrofit2.HttpException
import java.io.IOException

/**
 * Every piece of loaded data is in exactly one of these states, so the screen can use
 * an exhaustive `when` and the compiler reminds us if a state is not drawn.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data object Empty : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val reason: ErrorReason) : UiState<Nothing>
}

/** Why something failed. The screen turns it into a translated message. */
enum class ErrorReason { NETWORK, SERVER, UNKNOWN }

fun Throwable.toErrorReason(): ErrorReason = when (this) {
    is IOException -> ErrorReason.NETWORK
    is HttpException -> ErrorReason.SERVER
    else -> ErrorReason.UNKNOWN
}

/** Everything the weather screen needs to draw itself, in one immutable object. */
data class WeatherScreenState(
    val query: String = "",
    /** `null` means the search panel is closed. */
    val searchResults: UiState<List<Place>>? = null,
    val weather: UiState<ForecastSnapshot> = UiState.Loading,
    val unit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val isRefreshing: Boolean = false,
)
