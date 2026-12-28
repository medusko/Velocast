package com.medusko.velocast

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.medusko.velocast.model.DisplayMode
import com.medusko.velocast.ui.MainScreen
import com.medusko.velocast.ui.VelocastViewModel
import com.medusko.velocast.ui.theme.FeelsLikeTheme
import com.medusko.velocast.ui.theme.VelocastTheme
import com.medusko.velocast.ui.theme.isDisplayModeDark
import com.medusko.velocast.ui.theme.rememberAnimatedFeelsLikePalette

class MainActivity : ComponentActivity() {

    private val viewModel: VelocastViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            viewModel.handleIncomingIntent(intent)
        }
        setContent {
            val displayMode by viewModel.displayMode.collectAsState()
            val ambientWeather by viewModel.themeReferenceWeather.collectAsState()

            val feelsLikePalette = if (displayMode == DisplayMode.FEELS_LIKE) {
                rememberAnimatedFeelsLikePalette(FeelsLikeTheme.paletteForWeather(ambientWeather))
            } else {
                null
            }
            val isDark = isDisplayModeDark(displayMode, ambientWeather)

            LaunchedEffect(isDark) {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            VelocastTheme(
                displayMode = displayMode,
                feelsLikePalette = feelsLikePalette
            ) {
                MainScreen(
                    viewModel = viewModel,
                    feelsLikePalette = feelsLikePalette
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleIncomingIntent(intent)
    }
}
