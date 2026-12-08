package io.github.hiraa001.weather.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hiraa001.weather.R
import io.github.hiraa001.weather.domain.CurrentWeather
import io.github.hiraa001.weather.domain.DailyWeather
import io.github.hiraa001.weather.domain.Forecast
import io.github.hiraa001.weather.domain.ForecastSnapshot
import io.github.hiraa001.weather.domain.HourlyWeather
import io.github.hiraa001.weather.domain.Place
import io.github.hiraa001.weather.domain.TemperatureUnit
import io.github.hiraa001.weather.ui.theme.WeatherTheme

/**
 * The only composable that knows about the ViewModel. It reads the state and hands
 * plain values and callbacks down (state hoisting), so [WeatherScreen] can be
 * previewed and tested with any state.
 */
@Composable
fun WeatherRoute(viewModel: WeatherViewModel) {
    // Stops collecting while the app is in the background.
    val state by viewModel.state.collectAsStateWithLifecycle()
    WeatherScreen(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onPlaceSelected = viewModel::onPlaceSelected,
        onRefresh = viewModel::onRefresh,
        onRetry = viewModel::onRetry,
        onToggleUnit = viewModel::onToggleUnit,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(
    state: WeatherScreenState,
    onQueryChange: (String) -> Unit,
    onPlaceSelected: (Place) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onToggleUnit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = { UnitToggle(state.unit, onToggleUnit) },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            SearchField(state.query, onQueryChange)
            Box(Modifier.weight(1f)) {
                WeatherContent(state.weather, state.unit, state.isRefreshing, onRefresh, onRetry)
                state.searchResults?.let { SearchResults(it, onPlaceSelected) }
            }
        }
    }
}

@Composable
private fun UnitToggle(unit: TemperatureUnit, onToggle: () -> Unit) {
    val other = stringResource(
        if (unit == TemperatureUnit.CELSIUS) R.string.unit_fahrenheit else R.string.unit_celsius,
    )
    val description = stringResource(R.string.cd_switch_unit, other)
    FilledTonalButton(
        onClick = onToggle,
        modifier = Modifier
            .padding(end = 8.dp)
            .semantics { contentDescription = description },
    ) { Text(unit.symbol) }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        placeholder = { Text(stringResource(R.string.search_hint)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.cd_clear_search))
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.extraLarge,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
    )
}

@Composable
private fun SearchResults(results: UiState<List<Place>>, onPlaceSelected: (Place) -> Unit) {
    Surface(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .heightIn(max = 360.dp),
        shape = MaterialTheme.shapes.large,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
    ) {
        when (results) {
            UiState.Loading -> {
                val label = stringResource(R.string.searching)
                LinearProgressIndicator(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .semantics { contentDescription = label },
                )
            }
            UiState.Empty -> PanelMessage(stringResource(R.string.no_places))
            is UiState.Error -> PanelMessage(stringResource(results.reason.messageRes()))
            is UiState.Success -> LazyColumn {
                items(results.data, key = { it.id }) { place ->
                    ListItem(
                        headlineContent = { Text(place.name) },
                        supportingContent = {
                            val rest = listOfNotNull(place.region, place.country).distinct().joinToString(", ")
                            if (rest.isNotEmpty()) Text(rest)
                        },
                        modifier = Modifier.clickable { onPlaceSelected(place) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PanelMessage(text: String) {
    Text(text, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeatherContent(
    weather: UiState<ForecastSnapshot>,
    unit: TemperatureUnit,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
) {
    when (weather) {
        UiState.Loading -> {
            val label = stringResource(R.string.loading_forecast)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.semantics { contentDescription = label })
            }
        }
        UiState.Empty -> CenteredMessage(
            icon = "🌤️",
            title = stringResource(R.string.empty_title),
            body = stringResource(R.string.empty_body),
        )
        is UiState.Error -> CenteredMessage(
            icon = "⚠️",
            title = stringResource(weather.reason.messageRes()),
            action = { Button(onClick = onRetry) { Text(stringResource(R.string.retry)) } },
        )
        is UiState.Success -> PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            ForecastList(weather.data, unit)
        }
    }
}

@Composable
private fun ForecastList(snapshot: ForecastSnapshot, unit: TemperatureUnit) {
    val forecast = snapshot.forecast
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { CurrentCard(snapshot.place, forecast.current, unit) }
        item { UpdatedNote(snapshot) }
        item { SectionHeader(stringResource(R.string.next_24_hours)) }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(forecast.hourly, key = { _, hour -> hour.time }) { index, hour ->
                    HourCell(hour, unit, isNow = index == 0)
                }
            }
        }
        item { SectionHeader(stringResource(R.string.seven_day_forecast)) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                forecast.daily.forEachIndexed { index, day ->
                    if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    DayRow(day, unit, isToday = index == 0)
                }
            }
        }
    }
}

@Composable
private fun CurrentCard(place: Place, current: CurrentWeather, unit: TemperatureUnit) {
    val condition = current.condition
    val temperature = unit.formatTemperature(current.temperatureC)
    val description = stringResource(R.string.cd_current, place.name, temperature, condition.label)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .semantics(mergeDescendants = true) { contentDescription = description },
        ) {
            Text(place.displayName, style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(temperature, fontSize = 72.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.width(12.dp))
                Text(condition.icon(current.isDay), fontSize = 48.sp, modifier = Modifier.clearAndSetSemantics { })
            }
            Text(condition.label, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Detail(stringResource(R.string.feels_like, unit.formatTemperature(current.feelsLikeC)))
                Detail(stringResource(R.string.humidity, current.humidityPercent))
                Detail(stringResource(R.string.wind, unit.formatWind(current.windKmh)))
            }
        }
    }
}

@Composable
private fun Detail(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
}

@Composable
private fun UpdatedNote(snapshot: ForecastSnapshot) {
    val time = formatFetchedAt(snapshot.fetchedAtEpochMillis)
    val text = if (snapshot.fromCache) {
        stringResource(R.string.offline_note, time)
    } else {
        stringResource(R.string.updated_at, time)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = if (snapshot.fromCache) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun HourCell(hour: HourlyWeather, unit: TemperatureUnit, isNow: Boolean) {
    val label = if (isNow) stringResource(R.string.now) else formatHour(hour.time)
    val temperature = unit.formatTemperature(hour.temperatureC)
    val description = stringResource(R.string.cd_hour, label, temperature, hour.condition.label, hour.precipitationChance)
    Card(
        modifier = Modifier
            .widthIn(min = 68.dp)
            .clearAndSetSemantics { contentDescription = description },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(hour.condition.icon(), fontSize = 24.sp)
            Text(temperature, style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.rain_chance, hour.precipitationChance),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun DayRow(day: DailyWeather, unit: TemperatureUnit, isToday: Boolean) {
    val name = if (isToday) stringResource(R.string.today) else formatWeekday(day.date)
    val high = unit.formatTemperature(day.maxC)
    val low = unit.formatTemperature(day.minC)
    val description = stringResource(R.string.cd_day, name, day.condition.label, high, low)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, modifier = Modifier.width(64.dp), style = MaterialTheme.typography.bodyLarge)
        Text(day.condition.icon(), fontSize = 22.sp)
        Text(
            day.condition.label,
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(high, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        Text(
            low,
            modifier = Modifier.padding(start = 12.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CenteredMessage(icon: String, title: String, body: String? = null, action: (@Composable () -> Unit)? = null) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(icon, fontSize = 56.sp, modifier = Modifier.clearAndSetSemantics { })
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        if (body != null) {
            Text(body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        }
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            action()
        }
    }
}

private fun ErrorReason.messageRes(): Int = when (this) {
    ErrorReason.NETWORK -> R.string.error_network
    ErrorReason.SERVER -> R.string.error_server
    ErrorReason.UNKNOWN -> R.string.error_unknown
}

// ---- Previews (Android Studio) ----

private val previewSnapshot = ForecastSnapshot(
    place = Place(1, "Leeds", "England", "United Kingdom", 53.8, -1.55),
    forecast = Forecast(
        current = CurrentWeather("2026-12-08T14:15", 8.4, 5.9, 81, 18.0, 2, isDay = true),
        hourly = (14..23).map { HourlyWeather("2026-12-08T$it:00", 8.0 - (it - 14) * 0.4, if (it < 18) 2 else 61, (it - 14) * 9) },
        daily = listOf(3, 61, 80, 2, 0, 71, 45).mapIndexed { i, code ->
            DailyWeather("2026-12-${(8 + i).toString().padStart(2, '0')}", 9.0 + i % 3, 3.0 - i % 2, code, (code % 7) * 10)
        },
    ),
    fetchedAtEpochMillis = System.currentTimeMillis(),
)

@Preview(showBackground = true)
@Composable
private fun WeatherScreenPreview() {
    WeatherTheme(dynamicColor = false) {
        WeatherScreen(WeatherScreenState(weather = UiState.Success(previewSnapshot)), {}, {}, {}, {}, {})
    }
}

@Preview(showBackground = true)
@Composable
private fun EmptyPreview() {
    WeatherTheme(dynamicColor = false, darkTheme = true) {
        WeatherScreen(WeatherScreenState(weather = UiState.Empty), {}, {}, {}, {}, {})
    }
}
