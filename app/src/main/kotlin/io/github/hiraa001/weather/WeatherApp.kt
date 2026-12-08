package io.github.hiraa001.weather

import android.app.Application

class WeatherApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
