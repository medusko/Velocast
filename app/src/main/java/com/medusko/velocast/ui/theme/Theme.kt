package com.medusko.velocast.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.medusko.velocast.model.DisplayMode
import com.medusko.velocast.model.WeatherSnapshot

private val DarkColorScheme = darkColorScheme(
    primary = AccentBlue,
    secondary = MeduskoGold,
    tertiary = TailwindGreen,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    outline = DarkBorder,
    onPrimary = Color(0xFF061220),
    onSecondary = Color(0xFF0E131D),
    onBackground = DarkTextPrimary,
    onSurface = DarkTextPrimary,
    onSurfaceVariant = DarkTextSecondary
)

private val OledBlackColorScheme = darkColorScheme(
    primary = AccentBlue,
    secondary = MeduskoGold,
    tertiary = TailwindGreen,
    background = OledBackground,
    surface = OledSurface,
    surfaceVariant = OledSurfaceVariant,
    outline = OledBorder,
    onPrimary = Color(0xFF040B14),
    onSecondary = Color(0xFF000000),
    onBackground = DarkTextPrimary,
    onSurface = DarkTextPrimary,
    onSurfaceVariant = DarkTextSecondary
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1967D2),
    secondary = Color(0xFFC87D0E),
    tertiary = Color(0xFF008E3B),
    background = LightBackground,
    surface = LightSurface,
    surfaceVariant = LightSurfaceVariant,
    outline = LightBorder,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = LightTextPrimary,
    onSurface = LightTextPrimary,
    onSurfaceVariant = LightTextSecondary
)

enum class FeelsLikeMood {
    SUNNY_WARM,
    PARTLY_SUNNY,
    CLOUDY_GRAY,
    RAINY_SLATE,
    SNOWY_FROST,
    STORMY_DUSK,
    NIGHT_CLEAR,
    NIGHT_CLOUDY
}

data class FeelsLikePalette(
    val mood: FeelsLikeMood,
    val isDark: Boolean,
    val skyTop: Color,
    val skyMid: Color,
    val skyBottom: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val colorScheme: ColorScheme
)

object FeelsLikeTheme {

    fun resolveMood(weather: WeatherSnapshot?): FeelsLikeMood {
        if (weather == null) return FeelsLikeMood.PARTLY_SUNNY
        val code = weather.weatherCode
        val isDay = weather.isDaytime
        return when {
            code in 95..99 -> FeelsLikeMood.STORMY_DUSK
            code in 71..77 || code in 85..86 -> FeelsLikeMood.SNOWY_FROST
            code in 51..67 || code in 80..82 || weather.rainChancePercent >= 55 -> FeelsLikeMood.RAINY_SLATE
            !isDay -> if (code in listOf(3, 45, 48)) FeelsLikeMood.NIGHT_CLOUDY else FeelsLikeMood.NIGHT_CLEAR
            code in listOf(3, 45, 48) -> FeelsLikeMood.CLOUDY_GRAY
            code == 2 -> FeelsLikeMood.PARTLY_SUNNY
            else -> FeelsLikeMood.SUNNY_WARM
        }
    }

    fun paletteForWeather(weather: WeatherSnapshot?): FeelsLikePalette =
        paletteFor(resolveMood(weather), weather?.feelsLikeF)

    fun paletteFor(mood: FeelsLikeMood, feelsLikeF: Double? = null): FeelsLikePalette = when (mood) {
        FeelsLikeMood.SUNNY_WARM -> {
            val isHot = (feelsLikeF ?: 72.0) >= 82.0
            val skyTop = if (isHot) Color(0xFFF4BC3C) else Color(0xFFF6CB52)
            val skyMid = if (isHot) Color(0xFFFAD974) else Color(0xFFFCE38A)
            val skyBottom = Color(0xFFFFF2BE)
            FeelsLikePalette(
                mood = mood,
                isDark = false,
                skyTop = skyTop,
                skyMid = skyMid,
                skyBottom = skyBottom,
                orbPrimary = Color(0xFFFFAE00).copy(alpha = 0.56f),
                orbSecondary = Color(0xFFFFFBEB).copy(alpha = 0.72f),
                orbTertiary = Color(0xFFF59E0B).copy(alpha = 0.36f),
                colorScheme = lightColorScheme(
                    primary = Color(0xFF1D4ED8),
                    secondary = Color(0xFFB45309),
                    tertiary = Color(0xFF047857),
                    background = skyMid,
                    surface = Color(0xFFFFFDF4).copy(alpha = 0.80f),
                    surfaceVariant = Color(0xFFF5E5B3).copy(alpha = 0.82f),
                    outline = Color(0xFFD2B870),
                    onPrimary = Color.White,
                    onSecondary = Color.White,
                    onBackground = Color(0xFF1E170B),
                    onSurface = Color(0xFF1E170B),
                    onSurfaceVariant = Color(0xFF4E3D20)
                )
            )
        }

        FeelsLikeMood.PARTLY_SUNNY -> FeelsLikePalette(
            mood = mood,
            isDark = false,
            skyTop = Color(0xFFF2D680),
            skyMid = Color(0xFFE5E3DA),
            skyBottom = Color(0xFFD1DAE4),
            orbPrimary = Color(0xFFFBBF24).copy(alpha = 0.50f),
            orbSecondary = Color(0xFFAAB7C6).copy(alpha = 0.55f),
            orbTertiary = Color(0xFFF8FAFC).copy(alpha = 0.68f),
            colorScheme = lightColorScheme(
                primary = Color(0xFF1D4ED8),
                secondary = Color(0xFFB45309),
                tertiary = Color(0xFF047857),
                background = Color(0xFFE2E1DA),
                surface = Color(0xFFFCFBF8).copy(alpha = 0.80f),
                surfaceVariant = Color(0xFFE3E7ED).copy(alpha = 0.84f),
                outline = Color(0xFFB5C0CD),
                onPrimary = Color.White,
                onSecondary = Color.White,
                onBackground = Color(0xFF151C24),
                onSurface = Color(0xFF151C24),
                onSurfaceVariant = Color(0xFF3A4656)
            )
        )

        FeelsLikeMood.CLOUDY_GRAY -> FeelsLikePalette(
            mood = mood,
            isDark = false,
            skyTop = Color(0xFFA6B1BE),
            skyMid = Color(0xFFBAC4CF),
            skyBottom = Color(0xFFCDD5DE),
            orbPrimary = Color(0xFF8A97A6).copy(alpha = 0.58f),
            orbSecondary = Color(0xFFDFE5EC).copy(alpha = 0.66f),
            orbTertiary = Color(0xFF97A4B3).copy(alpha = 0.52f),
            colorScheme = lightColorScheme(
                primary = Color(0xFF1D4ED8),
                secondary = Color(0xFFB45309),
                tertiary = Color(0xFF047857),
                background = Color(0xFFBAC4CF),
                surface = Color(0xFFF1F4F8).copy(alpha = 0.80f),
                surfaceVariant = Color(0xFFD6DDE6).copy(alpha = 0.84f),
                outline = Color(0xFF9CA8B7),
                onPrimary = Color.White,
                onSecondary = Color.White,
                onBackground = Color(0xFF111822),
                onSurface = Color(0xFF111822),
                onSurfaceVariant = Color(0xFF2D3846)
            )
        )

        FeelsLikeMood.RAINY_SLATE -> FeelsLikePalette(
            mood = mood,
            isDark = true,
            skyTop = Color(0xFF1C2C3E),
            skyMid = Color(0xFF283E54),
            skyBottom = Color(0xFF192737),
            orbPrimary = Color(0xFF3B5A7A).copy(alpha = 0.52f),
            orbSecondary = Color(0xFF4B6D8E).copy(alpha = 0.42f),
            orbTertiary = Color(0xFF121D2A).copy(alpha = 0.58f),
            colorScheme = darkColorScheme(
                primary = Color(0xFF7DD3FC),
                secondary = MeduskoGold,
                tertiary = TailwindGreen,
                background = Color(0xFF233649),
                surface = Color(0xFF111D2A).copy(alpha = 0.78f),
                surfaceVariant = Color(0xFF1B2D41).copy(alpha = 0.82f),
                outline = Color(0xFF3D5673),
                onPrimary = Color(0xFF08131F),
                onSecondary = Color(0xFF0E131D),
                onBackground = Color(0xFFF3F7FC),
                onSurface = Color(0xFFF3F7FC),
                onSurfaceVariant = Color(0xFFBBD0E4)
            )
        )

        FeelsLikeMood.SNOWY_FROST -> FeelsLikePalette(
            mood = mood,
            isDark = false,
            skyTop = Color(0xFFC4DDF2),
            skyMid = Color(0xFFDCEBF8),
            skyBottom = Color(0xFFEEF6FC),
            orbPrimary = Color(0xFF9AC2E6).copy(alpha = 0.52f),
            orbSecondary = Color(0xFFFFFFFF).copy(alpha = 0.74f),
            orbTertiary = Color(0xFFB4D3EE).copy(alpha = 0.50f),
            colorScheme = lightColorScheme(
                primary = Color(0xFF1D4ED8),
                secondary = Color(0xFFB45309),
                tertiary = Color(0xFF047857),
                background = Color(0xFFD8E9F7),
                surface = Color(0xFFF7FBFF).copy(alpha = 0.82f),
                surfaceVariant = Color(0xFFDCEAF7).copy(alpha = 0.85f),
                outline = Color(0xFFA2C0DC),
                onPrimary = Color.White,
                onSecondary = Color.White,
                onBackground = Color(0xFF0F1D2E),
                onSurface = Color(0xFF0F1D2E),
                onSurfaceVariant = Color(0xFF334B63)
            )
        )

        FeelsLikeMood.STORMY_DUSK -> FeelsLikePalette(
            mood = mood,
            isDark = true,
            skyTop = Color(0xFF161A28),
            skyMid = Color(0xFF24233A),
            skyBottom = Color(0xFF192131),
            orbPrimary = Color(0xFF3E335E).copy(alpha = 0.52f),
            orbSecondary = Color(0xFF28384F).copy(alpha = 0.48f),
            orbTertiary = Color(0xFFD97706).copy(alpha = 0.18f),
            colorScheme = darkColorScheme(
                primary = Color(0xFF93C5FD),
                secondary = MeduskoGold,
                tertiary = TailwindGreen,
                background = Color(0xFF1D2032),
                surface = Color(0xFF131724).copy(alpha = 0.80f),
                surfaceVariant = Color(0xFF1F2538).copy(alpha = 0.84f),
                outline = Color(0xFF434C6B),
                onPrimary = Color(0xFF0B0D14),
                onSecondary = Color(0xFF0E131D),
                onBackground = Color(0xFFF5F7FC),
                onSurface = Color(0xFFF5F7FC),
                onSurfaceVariant = Color(0xFFBDC5DC)
            )
        )

        FeelsLikeMood.NIGHT_CLEAR -> FeelsLikePalette(
            mood = mood,
            isDark = true,
            skyTop = Color(0xFF0E1628),
            skyMid = Color(0xFF18253E),
            skyBottom = Color(0xFF111B2E),
            orbPrimary = Color(0xFF324D7A).copy(alpha = 0.46f),
            orbSecondary = Color(0xFF1E3252).copy(alpha = 0.44f),
            orbTertiary = Color(0xFF475569).copy(alpha = 0.30f),
            colorScheme = darkColorScheme(
                primary = Color(0xFF7DD3FC),
                secondary = MeduskoGold,
                tertiary = TailwindGreen,
                background = Color(0xFF141F35),
                surface = Color(0xFF0F1728).copy(alpha = 0.78f),
                surfaceVariant = Color(0xFF1A2740).copy(alpha = 0.82f),
                outline = Color(0xFF35496B),
                onPrimary = Color(0xFF09111E),
                onSecondary = Color(0xFF0E131D),
                onBackground = Color(0xFFF1F5F9),
                onSurface = Color(0xFFF1F5F9),
                onSurfaceVariant = Color(0xFFB6C5DA)
            )
        )

        FeelsLikeMood.NIGHT_CLOUDY -> FeelsLikePalette(
            mood = mood,
            isDark = true,
            skyTop = Color(0xFF232931),
            skyMid = Color(0xFF303843),
            skyBottom = Color(0xFF20262E),
            orbPrimary = Color(0xFF4B5666).copy(alpha = 0.50f),
            orbSecondary = Color(0xFF3B4553).copy(alpha = 0.46f),
            orbTertiary = Color(0xFF181D24).copy(alpha = 0.50f),
            colorScheme = darkColorScheme(
                primary = Color(0xFF93C5FD),
                secondary = MeduskoGold,
                tertiary = TailwindGreen,
                background = Color(0xFF29303A),
                surface = Color(0xFF171C23).copy(alpha = 0.78f),
                surfaceVariant = Color(0xFF232A34).copy(alpha = 0.82f),
                outline = Color(0xFF434E5E),
                onPrimary = Color(0xFF0B0E13),
                onSecondary = Color(0xFF0E131D),
                onBackground = Color(0xFFF3F6FA),
                onSurface = Color(0xFFF3F6FA),
                onSurfaceVariant = Color(0xFFBCC5D1)
            )
        )
    }
}

@Composable
fun rememberAnimatedFeelsLikePalette(target: FeelsLikePalette): FeelsLikePalette {
    val spec = tween<Color>(durationMillis = 500)
    val skyTop by animateColorAsState(target.skyTop, spec, label = "flSkyTop")
    val skyMid by animateColorAsState(target.skyMid, spec, label = "flSkyMid")
    val skyBottom by animateColorAsState(target.skyBottom, spec, label = "flSkyBot")
    val orb1 by animateColorAsState(target.orbPrimary, spec, label = "flOrb1")
    val orb2 by animateColorAsState(target.orbSecondary, spec, label = "flOrb2")
    val orb3 by animateColorAsState(target.orbTertiary, spec, label = "flOrb3")

    val cs = target.colorScheme
    val primary by animateColorAsState(cs.primary, spec, label = "flPrimary")
    val secondary by animateColorAsState(cs.secondary, spec, label = "flSecondary")
    val tertiary by animateColorAsState(cs.tertiary, spec, label = "flTertiary")
    val background by animateColorAsState(cs.background, spec, label = "flBg")
    val surface by animateColorAsState(cs.surface, spec, label = "flSurface")
    val surfaceVariant by animateColorAsState(cs.surfaceVariant, spec, label = "flSurfaceVar")
    val outline by animateColorAsState(cs.outline, spec, label = "flOutline")
    val onBackground by animateColorAsState(cs.onBackground, spec, label = "flOnBg")
    val onSurface by animateColorAsState(cs.onSurface, spec, label = "flOnSurface")
    val onSurfaceVariant by animateColorAsState(cs.onSurfaceVariant, spec, label = "flOnSurfaceVar")

    val animatedScheme = cs.copy(
        primary = primary,
        secondary = secondary,
        tertiary = tertiary,
        background = background,
        surface = surface,
        surfaceVariant = surfaceVariant,
        outline = outline,
        onBackground = onBackground,
        onSurface = onSurface,
        onSurfaceVariant = onSurfaceVariant
    )
    return FeelsLikePalette(
        mood = target.mood,
        isDark = target.isDark,
        skyTop = skyTop,
        skyMid = skyMid,
        skyBottom = skyBottom,
        orbPrimary = orb1,
        orbSecondary = orb2,
        orbTertiary = orb3,
        colorScheme = animatedScheme
    )
}

@Composable
fun FeelsLikeBlurredBackdrop(
    palette: FeelsLikePalette,
    modifier: Modifier = Modifier
) {
    val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(radius = 54.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.skyTop, palette.skyMid, palette.skyBottom)
                )
            )
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(blurMod)
        ) {
            val w = size.width
            val h = size.height
            if (w <= 10f || h <= 10f) return@Canvas
            val maxDim = maxOf(w, h)

            val c1 = Offset(w * 0.80f, h * 0.16f)
            val r1 = maxDim * 0.56f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orbPrimary, Color.Transparent),
                    center = c1,
                    radius = r1
                ),
                radius = r1,
                center = c1
            )

            val c2 = Offset(w * 0.18f, h * 0.24f)
            val r2 = maxDim * 0.62f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orbTertiary, Color.Transparent),
                    center = c2,
                    radius = r2
                ),
                radius = r2,
                center = c2
            )

            val c3 = Offset(w * 0.50f, h * 0.62f)
            val r3 = maxDim * 0.68f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orbSecondary, Color.Transparent),
                    center = c3,
                    radius = r3
                ),
                radius = r3,
                center = c3
            )
        }
    }
}

fun isDisplayModeDark(displayMode: DisplayMode, activeWeather: WeatherSnapshot?): Boolean {
    return when (displayMode) {
        DisplayMode.DARK_OBSIDIAN -> true
        DisplayMode.OLED_BLACK -> true
        DisplayMode.WARM_LINEN -> false
        DisplayMode.FEELS_LIKE -> FeelsLikeTheme.paletteForWeather(activeWeather).isDark
    }
}

@Composable
fun VelocastTheme(
    displayMode: DisplayMode = DisplayMode.DARK_OBSIDIAN,
    feelsLikePalette: FeelsLikePalette? = null,
    content: @Composable () -> Unit
) {
    val colorScheme = when (displayMode) {
        DisplayMode.FEELS_LIKE -> feelsLikePalette?.colorScheme ?: LightColorScheme
        DisplayMode.OLED_BLACK -> OledBlackColorScheme
        DisplayMode.DARK_OBSIDIAN -> DarkColorScheme
        DisplayMode.WARM_LINEN -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
