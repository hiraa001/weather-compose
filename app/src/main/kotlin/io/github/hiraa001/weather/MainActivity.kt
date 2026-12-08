package io.github.hiraa001.weather

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.hiraa001.weather.ui.WeatherRoute
import io.github.hiraa001.weather.ui.WeatherViewModel
import io.github.hiraa001.weather.ui.theme.WeatherTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as WeatherApp).container
        setContent {
            WeatherTheme {
                val viewModel: WeatherViewModel = viewModel(factory = WeatherViewModel.factory(container))
                WeatherRoute(viewModel)
            }
        }
    }
}
