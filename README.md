# weather-compose

A small, native Android weather app in **Kotlin + Jetpack Compose (Material 3)**. Search any city, see the weather now, the next 24 hours and the next 7 days, and keep the last forecast on screen when you go offline. It uses the free [Open-Meteo](https://open-meteo.com/) APIs, so you need no API key.

![Weather app, light mode with the forecast and dark mode with city search](docs/demo.png)

*Mockup: an HTML copy of the main screen, drawn from the real layout and rendered with headless Chrome. It is not a device screenshot.*

## Features

- **City search** as you type (waits 400 ms after typing stops), with a results list showing region and country
- **Current conditions**: temperature, condition, feels like, humidity and wind
- **Next 24 hours** in a scrolling row, starting from the current hour, with the chance of rain
- **7-day forecast** with highs and lows
- Weather-code **icons and labels** for every WMO code Open-Meteo returns (day and night icons)
- **Pull to refresh**
- **Offline**: the last forecast is cached and shown at launch, with an "Updated 14:05" or "Offline. Showing the forecast from 14:05" note
- **°C / °F toggle**, remembered between launches (wind switches between km/h and mph too)
- **Dark mode** that follows the system, with Material You colours on Android 12+
- **Accessible**: each hour, day and the current card reads as one sentence to TalkBack ("15:00: 8°, Partly cloudy, 15 percent chance of rain"), section titles are headings, and decorative emoji are hidden from screen readers

## Stack

| Area | Choice |
|---|---|
| Language | Kotlin 2.0 |
| UI | Jetpack Compose, Material 3 (`PullToRefreshBox`, `CenterAlignedTopAppBar`) |
| Architecture | MVVM: `ViewModel` + `StateFlow`, one immutable screen state, sealed `UiState` |
| Networking | Retrofit 2.11 + OkHttp, kotlinx.serialization converter |
| Local storage | Jetpack DataStore (Preferences) |
| Async | Kotlin coroutines and Flow |
| DI | Manual (`AppContainer`), no framework |
| Tests | JUnit 4, kotlinx-coroutines-test, Turbine |
| Build | Gradle 8.14 (Kotlin DSL, version catalog), AGP 8.11, compileSdk 36, minSdk 26 |

## Architecture

```mermaid
flowchart TD
    UI["WeatherScreen (Compose)<br/>stateless, gets state + callbacks"]
    Route["WeatherRoute<br/>collectAsStateWithLifecycle"]
    VM["WeatherViewModel<br/>StateFlow&lt;WeatherScreenState&gt;"]
    Repo["WeatherRepository<br/>network first, cache fallback"]
    Api["OpenMeteoApi (Retrofit)<br/>geocoding + forecast"]
    Store["DataStoreLocalStore<br/>last forecast + °C/°F"]
    Net[(Open-Meteo)]

    UI -- "onQueryChange / onPlaceSelected<br/>onRefresh / onToggleUnit" --> Route --> VM
    VM -- "state" --> Route -- "state" --> UI
    VM --> Repo
    VM -- "unit Flow" --> Store
    Repo --> Api --> Net
    Repo --> Store
```

- **One direction of data.** The screen sends events up, the ViewModel sends one state object down. The screen never calls the repository.
- **`UiState` is a sealed interface** (`Loading`, `Empty`, `Success`, `Error`) used for both the forecast and the search results, so every `when` is exhaustive.
- **Data is stored metric.** The unit toggle only changes how numbers are shown, so switching units never needs a network call and the cache stays valid.
- **Network first, cache fallback.** A good response is saved; if the network fails, the cached forecast for the same place comes back marked `fromCache`. A broken response (bad JSON) is not hidden behind the cache.
- **The newest request wins.** Search uses `debounce` + `collectLatest`; loading a forecast cancels the one still running.

## Project structure

```
app/src/main/kotlin/io/github/hiraa001/weather/
├── MainActivity.kt            # sets the Compose content
├── WeatherApp.kt              # Application, holds the AppContainer
├── AppContainer.kt            # manual DI: Retrofit, OkHttp, DataStore, repository
├── domain/
│   ├── Models.kt              # Place, Forecast, CurrentWeather, HourlyWeather, DailyWeather, ForecastSnapshot
│   ├── WeatherCondition.kt    # WMO code -> label + icon
│   └── TemperatureUnit.kt     # °C/°F and km/h/mph conversion
├── data/
│   ├── WeatherRepository.kt   # interface + DefaultWeatherRepository
│   ├── remote/                # OpenMeteoApi, DTOs, DTO -> domain mappers
│   └── local/LocalStore.kt    # ForecastCache + UnitPreferences on DataStore
└── ui/
    ├── UiState.kt             # UiState, ErrorReason, WeatherScreenState
    ├── WeatherViewModel.kt
    ├── WeatherScreen.kt       # all composables + previews
    ├── Formatters.kt          # time and weekday formatting
    └── theme/Theme.kt         # light/dark + dynamic colour
app/src/test/kotlin/...        # unit tests, fakes, MainDispatcherRule
```

## Run it in Android Studio

1. Install Android Studio (Ladybug or newer) with an Android SDK that has API 36.
2. **File > Open** and pick this folder. Android Studio downloads Gradle and the libraries on the first sync.
3. Pick an emulator or a phone with USB debugging and press **Run**.

From a terminal (JDK 17):

```bash
./gradlew assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug           # onto a connected device
```

## Tests

```bash
./gradlew testDebugUnitTest
```

They run on the JVM with no device or emulator:

- **`WeatherViewModelTest`**: state changes. Empty at first start; cached forecast shown at once and then refreshed; Loading then Success when a place is picked (checked with Turbine); network error and retry; a failed pull-to-refresh keeps the forecast but marks it offline; search waits for typing to pause and makes one call; empty and failed search; clearing the query closes the list; unit toggle is saved.
- **`WeatherRepositoryTest`**: mapping and caching with a fake API. Hourly data starts at the current hour and keeps 24 hours; current and daily fields map correctly; a good result is cached with its time; offline returns the cached copy for the same place only; bad JSON is not hidden; short queries never call the API.
- **`DomainTest`**: weather codes, unit conversion, place names and formatters.

The ViewModel tests swap `Dispatchers.Main` for a test dispatcher (`MainDispatcherRule`), so `debounce` runs on a virtual clock and the tests take milliseconds.

CI (`.github/workflows/ci.yml`) runs the unit tests and builds the debug APK on every push and pull request.

## What I'd add next

- Use the phone's location for "weather here" (with a clear permission prompt)
- Save several favourite cities (Room would fit once there is more than one cached forecast)
- Compose UI tests and screenshot tests (Roborazzi) for each `UiState`
- A home-screen widget with Glance
- Hilt once the app has more than one screen
- Weather alerts and an hourly rain chart
