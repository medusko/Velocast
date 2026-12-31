package com.medusko.velocast.model

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

enum class DisplayMode(
    val id: String,
    val label: String,
    val shortLabel: String,
    val description: String
) {
    DARK_OBSIDIAN(
        id = "dark",
        label = "Dark Obsidian",
        shortLabel = "Dark",
        description = "Midnight slate surfaces with high-contrast cycling telemetry."
    ),
    OLED_BLACK(
        id = "oled",
        label = "OLED Pure Black",
        shortLabel = "OLED",
        description = "True #000000 black background for maximum OLED contrast and battery life."
    ),
    WARM_LINEN(
        id = "light",
        label = "Warm Linen",
        shortLabel = "Light",
        description = "Daylight-legible warm ivory surfaces for bright outdoor rides."
    ),
    FEELS_LIKE(
        id = "feels_like",
        label = "Feels Like",
        shortLabel = "Feels Like",
        description = "Dynamic blurred sky mood adapting to live temperature, clouds, rain, and daylight."
    );

    fun next(): DisplayMode = when (this) {
        DARK_OBSIDIAN -> OLED_BLACK
        OLED_BLACK -> WARM_LINEN
        WARM_LINEN -> FEELS_LIKE
        FEELS_LIKE -> DARK_OBSIDIAN
    }

    companion object {
        fun fromId(id: String?): DisplayMode =
            entries.firstOrNull { it.id == id } ?: DARK_OBSIDIAN
    }
}

enum class MappingOption(
    val id: String,
    val title: String,
    val badge: String,
    val description: String
) {
    OPEN_FREE_MAP(
        id = "openfreemap",
        title = "OpenFreeMap",
        badge = "Default • Vector",
        description = "High-contrast cartographic basemaps with Street, Topograph, and Regular layer styles."
    ),
    OSMDROID(
        id = "osmdroid",
        title = "OSMDroid (OpenStreetMap)",
        badge = "Standard • Cycling",
        description = "Native OpenStreetMap, CyclOSM, and OpenTopoMap tile renderer with device caching."
    );

    companion object {
        fun fromId(id: String?): MappingOption =
            entries.firstOrNull { it.id == id } ?: OPEN_FREE_MAP
    }
}

enum class MapStyleOption(
    val id: String,
    val label: String
) {
    REGULAR("regular", "Regular"),
    STREET("street", "Street"),
    TOPOGRAPHIC("topograph", "Topograph");

    companion object {
        fun fromId(id: String?): MapStyleOption =
            entries.firstOrNull { it.id == id } ?: REGULAR
    }
}

enum class WeatherApiOption(
    val id: String,
    val title: String,
    val badge: String,
    val description: String,
    val requiresOptionalKey: Boolean
) {
    OPEN_METEO(
        id = "open_meteo",
        title = "Open-Meteo Microclimate",
        badge = "Default • Best",
        description = "Combines NOAA HRRR, DWD ICON, and ECMWF models for high-resolution microclimate accuracy, hourly wind vectors, UV, and sun times.",
        requiresOptionalKey = false
    ),
    NOAA_NWS(
        id = "noaa_nws",
        title = "NOAA / NWS Station API",
        badge = "Physical Station",
        description = "Pinpoints the exact closest physical observation station (METAR/Mesonet) & official NWS gridpoint forecasts across the US.",
        requiresOptionalKey = false
    ),
    WEATHER_API(
        id = "weather_api",
        title = "WeatherAPI.com",
        badge = "Astronomy & UV",
        description = "Includes astronomy (sunrise/sunset), UV index, and hourly wind telemetry.",
        requiresOptionalKey = true
    ),
    OPEN_WEATHER_MAP(
        id = "open_weather_map",
        title = "OpenWeatherMap",
        badge = "One Call 3.0 / 2.5",
        description = "Global weather, wind vectors, and UV index forecast engine.",
        requiresOptionalKey = true
    );

    fun localizedTitle(distUnit: DistanceUnit): String {
        return if (this == OPEN_METEO) {
            val res = CyclingMath.formatResolutionSpan(distUnit)
            "Open-Meteo ($res Microclimate)"
        } else {
            title
        }
    }

    fun localizedDescription(distUnit: DistanceUnit): String {
        return if (this == OPEN_METEO) {
            val hrrr = when (distUnit) {
                DistanceUnit.MILES -> "1.9 mi"
                DistanceUnit.KILOMETERS -> "3 km"
                DistanceUnit.BOTH -> "1.9 mi / 3 km"
            }
            val icon = when (distUnit) {
                DistanceUnit.MILES -> "1.2 mi"
                DistanceUnit.KILOMETERS -> "2 km"
                DistanceUnit.BOTH -> "1.2 mi / 2 km"
            }
            "Combines NOAA HRRR $hrrr, DWD ICON $icon, and ECMWF models for high-resolution microclimate accuracy."
        } else {
            description
        }
    }

    companion object {
        fun fromId(id: String?): WeatherApiOption =
            entries.firstOrNull { it.id == id } ?: OPEN_METEO
    }
}

enum class CameraFeedOption(
    val id: String,
    val title: String,
    val badge: String,
    val description: String
) {
    WINDY_WEBCAMS(
        id = "windy_webcams",
        title = "Windy Webcams API",
        badge = "Default • Global",
        description = "Global scenic, coastal, and mountain pass cycling webcams with live daylight/weather snapshots."
    ),
    STATE_DOT_511(
        id = "state_dot_511",
        title = "State & Regional DOT 511 Feeds",
        badge = "Highway & Pass Cams",
        description = "Live Caltrans, WSDOT, CDOT, NYSDOT, and 511 roadside traffic and mountain pass camera snapshots."
    );

    companion object {
        fun fromId(id: String?): CameraFeedOption =
            entries.firstOrNull { it.id == id } ?: WINDY_WEBCAMS
    }
}

enum class SavedRidePointLayout(val id: String, val label: String) {
    VERTICAL_LIST("vertical", "Stacked List"),
    HORIZONTAL_CARDS("horizontal", "Side-Scrolling Cards");

    companion object {
        fun fromId(id: String?): SavedRidePointLayout =
            entries.firstOrNull { it.id == id } ?: VERTICAL_LIST
    }
}

enum class TempUnit(val id: String, val label: String, val shortLabel: String) {
    FAHRENHEIT("f", "Fahrenheit (°F)", "°F"),
    CELSIUS("c", "Celsius (°C)", "°C"),
    BOTH("both", "Both (°F + °C)", "°F/°C");

    companion object {
        fun fromId(id: String?): TempUnit = entries.firstOrNull { it.id == id } ?: FAHRENHEIT
    }
}

enum class SpeedUnit(val id: String, val label: String, val shortLabel: String) {
    MPH("mph", "Miles/hr (mph)", "mph"),
    KMH("kmh", "Kilometers/hr (km/h)", "km/h"),
    BOTH("both", "Both (mph + km/h)", "mph/km/h");

    companion object {
        fun fromId(id: String?): SpeedUnit = entries.firstOrNull { it.id == id } ?: MPH
    }
}

enum class DistanceUnit(val id: String, val label: String, val shortLabel: String) {
    MILES("mi", "Miles (mi)", "mi"),
    KILOMETERS("km", "Kilometers (km)", "km"),
    BOTH("both", "Both (mi + km)", "mi/km");

    companion object {
        fun fromId(id: String?): DistanceUnit = entries.firstOrNull { it.id == id } ?: MILES
    }
}

enum class ElevationUnit(val id: String, val label: String, val shortLabel: String) {
    FEET("ft", "Feet (ft)", "ft"),
    METERS("m", "Meters (m)", "m"),
    BOTH("both", "Both (ft + m)", "ft/m");

    companion object {
        fun fromId(id: String?): ElevationUnit = entries.firstOrNull { it.id == id } ?: FEET
    }
}

data class UnitPreferences(
    val tempUnit: TempUnit = TempUnit.FAHRENHEIT,
    val speedUnit: SpeedUnit = SpeedUnit.MPH,
    val distanceUnit: DistanceUnit = DistanceUnit.MILES,
    val elevationUnit: ElevationUnit = ElevationUnit.FEET
) {
    fun shortSummary(): String = "${tempUnit.shortLabel} • ${speedUnit.shortLabel} • ${distanceUnit.shortLabel} • ${elevationUnit.shortLabel}"
}

enum class WindImpact(val label: String) {
    TAILWIND("Tailwind"),
    HEADWIND("Headwind"),
    CROSSWIND("Crosswind"),
    CALM("Calm Wind")
}

data class HourlyForecastPoint(
    val timeLabel: String,
    val hourOfDay: Int,
    val tempF: Double,
    val windSpeedMph: Double,
    val windGustMph: Double,
    val windDirectionDeg: Int,
    val precipProbPercent: Int,
    val uvIndex: Double
)

data class WeatherSnapshot(
    val temperatureF: Double,
    val feelsLikeF: Double,
    val tempHighF: Double,
    val tempLowF: Double,
    val windSpeedMph: Double,
    val windGustMph: Double,
    val windDirectionDeg: Int,
    val windCardinal: String,
    val rainChancePercent: Int,
    val uvIndex: Double,
    val sunriseTime: String,
    val sunsetTime: String,
    val conditionLabel: String,
    val closestStationId: String,
    val closestStationName: String,
    val stationDistanceMiles: Double,
    val elevationFeet: Int,
    val providerUsed: String,
    val weatherCode: Int = 1,
    val isDaytime: Boolean = true,
    val hourly: List<HourlyForecastPoint> = emptyList(),
    val fetchedAtMillis: Long = System.currentTimeMillis()
)

data class ElevationSample(
    val distanceMiles: Double,
    val elevationFeet: Int
)

data class AscentDescentSummary(
    val totalAscentFeet: Int,
    val totalDescentFeet: Int,
    val minElevationFeet: Int,
    val maxElevationFeet: Int
)

data class RouteWaypoint(
    val index: Int,
    val label: String,
    val latitude: Double,
    val longitude: Double,
    val distanceFromStartMiles: Double = 0.0,
    val arrivalMinutesFromStart: Int = 0,
    val breakMinutes: Int = 0,
    val etaLabel: String = "Start",
    val bearingDeg: Int = 0,
    val elevationFeet: Int = 0,
    val windImpact: WindImpact = WindImpact.CALM,
    val headwindComponentMph: Double = 0.0,
    val crosswindComponentMph: Double = 0.0,
    val hasNearbyCamera: Boolean = false,
    val overlapsStart: Boolean = false,
    val overlapShiftSummary: String? = null,
    val weather: WeatherSnapshot? = null
)

data class SavedRide(
    val id: String,
    val name: String,
    val closestPlaceName: String,
    val region: String,
    val totalDistanceMiles: Double,
    val estimatedMinutes: Int,
    val averageSpeedMph: Double,
    val waypoints: List<RouteWaypoint>,
    val routeGeometry: List<Pair<Double, Double>> = emptyList(),
    val elevationProfile: List<ElevationSample> = emptyList(),
    val plannedDepartureMillis: Long? = null,
    val importedRoute: Boolean = false,
    val isDemo: Boolean = false,
    val isLoopCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun effectiveStartMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val planned = plannedDepartureMillis
        return if (planned != null && planned >= nowMillis - 10 * 60_000L) planned else nowMillis
    }
}

data class PublicCameraFeed(
    val id: String,
    val title: String,
    val locationSubtitle: String,
    val sourceProvider: CameraFeedOption,
    val latitude: Double,
    val longitude: Double,
    val distanceMiles: Double,
    val elevationFeet: Int,
    val imageUrl: String,
    val streamPageUrl: String,
    val hlsStreamUrl: String = "",
    val directionLabel: String,
    val refreshIntervalSec: Int = 30,
    val roadConditionNote: String = "Live Road Surface & Wind Feed"
)

object CyclingMath {

    const val MAX_WAYPOINTS = 40
    const val CAMERA_PROXIMITY_LIMIT_MILES = 5.0

    fun cardinalFromDegrees(deg: Int): String {
        val dirs = arrayOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
        val normalized = ((deg % 360) + 360) % 360
        val idx = ((normalized + 11.25) / 22.5).toInt() % 16
        return dirs[idx]
    }

    fun haversineMiles(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val rMiles = 3958.8
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2.0) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt(1.0 - a))
        return rMiles * c
    }

    fun calculateBearing(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLambda = Math.toRadians(lon2 - lon1)
        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        val theta = Math.toDegrees(atan2(y, x))
        return (((theta + 360.0) % 360.0).roundToInt()) % 360
    }

    fun analyzeWindOnSegment(
        riderBearingDeg: Int,
        windFromDeg: Int,
        windSpeedMph: Double
    ): Triple<WindImpact, Double, Double> {
        if (windSpeedMph < 3.5) {
            return Triple(WindImpact.CALM, 0.0, 0.0)
        }
        val angleDiffRad = Math.toRadians((windFromDeg - riderBearingDeg).toDouble())
        val headwind = windSpeedMph * cos(angleDiffRad)
        val crosswind = abs(windSpeedMph * sin(angleDiffRad))

        val impact = when {
            headwind >= 4.0 && headwind >= crosswind * 0.65 -> WindImpact.HEADWIND
            headwind <= -4.0 && abs(headwind) >= crosswind * 0.65 -> WindImpact.TAILWIND
            crosswind >= 4.5 -> WindImpact.CROSSWIND
            headwind > 0 -> WindImpact.HEADWIND
            else -> WindImpact.TAILWIND
        }
        return Triple(impact, headwind, crosswind)
    }

    fun computeAscentDescent(
        waypoints: List<RouteWaypoint>,
        elevationProfile: List<ElevationSample> = emptyList()
    ): AscentDescentSummary {
        val wpElevs = waypoints.map {
            if (it.elevationFeet > 0) it.elevationFeet else (it.weather?.elevationFeet ?: 0)
        }.filter { it > 0 }
        val profileHasCorruptZeros = elevationProfile.isNotEmpty() &&
            wpElevs.isNotEmpty() &&
            elevationProfile.count { it.elevationFeet <= 0 } >= max(2, elevationProfile.size / 4) &&
            (wpElevs.minOrNull() ?: 0) > 25

        val samples = if (elevationProfile.size >= 2 && !profileHasCorruptZeros && elevationProfile.any { it.elevationFeet > 0 }) {
            elevationProfile.map { it.elevationFeet }
        } else {
            wpElevs
        }
        if (samples.isEmpty()) {
            return AscentDescentSummary(0, 0, 0, 0)
        }
        var ascent = 0
        var descent = 0
        for (i in 1 until samples.size) {
            val delta = samples[i] - samples[i - 1]
            if (delta > 8) ascent += delta
            else if (delta < -8) descent += abs(delta)
        }
        return AscentDescentSummary(
            totalAscentFeet = ascent,
            totalDescentFeet = descent,
            minElevationFeet = samples.minOrNull() ?: 0,
            maxElevationFeet = samples.maxOrNull() ?: 0
        )
    }

    fun formatAscentDescentLine(
        summary: AscentDescentSummary,
        units: UnitPreferences
    ): String {
        val up = formatElevation(summary.totalAscentFeet, units)
        val down = formatElevation(summary.totalDescentFeet, units)
        val peak = formatElevation(summary.maxElevationFeet, units)
        val terrainProfile = when {
            summary.totalAscentFeet >= 1500 && summary.totalDescentFeet >= 1200 -> "Major climb & descent"
            summary.totalAscentFeet >= 1200 -> "Sustained climb"
            summary.totalDescentFeet >= 1200 -> "Extended descent"
            summary.totalAscentFeet >= 450 -> "Rolling hills"
            else -> "Flat / gentle"
        }
        return "Elevation Gain +$up • Loss -$down • Peak $peak ($terrainProfile)"
    }

    fun describeOverlapShift(
        startWp: RouteWaypoint,
        returnWp: RouteWaypoint,
        units: UnitPreferences
    ): String? {
        val w0 = startWp.weather ?: return null
        val w1 = returnWp.weather ?: return null

        val tempDeltaF = w1.temperatureF - w0.temperatureF
        val windDeltaMph = w1.windSpeedMph - w0.windSpeedMph
        val dirShifted = abs(((w1.windDirectionDeg - w0.windDirectionDeg + 540) % 360) - 180) >= 22

        val tempPart = when {
            abs(tempDeltaF) < 1.0 -> "Temp steady (${formatTemp(w1.temperatureF, units)})"
            tempDeltaF > 0 -> "Temp +${formatTempDelta(tempDeltaF, units)} (${formatTemp(w0.temperatureF, units)} -> ${formatTemp(w1.temperatureF, units)})"
            else -> "Temp -${formatTempDelta(abs(tempDeltaF), units)} (${formatTemp(w0.temperatureF, units)} -> ${formatTemp(w1.temperatureF, units)})"
        }

        val windPart = if (abs(windDeltaMph) < 1.5 && !dirShifted && startWp.windImpact == returnWp.windImpact) {
            "Wind steady (${formatSpeed(w1.windSpeedMph, units)} ${w1.windCardinal})"
        } else {
            "Wind ${formatSpeed(w0.windSpeedMph, units)} ${w0.windCardinal} -> ${formatSpeed(w1.windSpeedMph, units)} ${w1.windCardinal} (${returnWp.windImpact.label})"
        }

        return "Return / Overlap (${returnWp.etaLabel}): $tempPart • $windPart"
    }

    private fun formatTempDelta(deltaF: Double, units: UnitPreferences): String {
        val df = deltaF.roundToInt().coerceAtLeast(1)
        val dc = (deltaF * 5.0 / 9.0).roundToInt().coerceAtLeast(1)
        return when (units.tempUnit) {
            TempUnit.FAHRENHEIT -> "${df}°F"
            TempUnit.CELSIUS -> "${dc}°C"
            TempUnit.BOTH -> "${df}°F / ${dc}°C"
        }
    }

    fun formatTemp(tempF: Double, units: UnitPreferences): String {
        val f = tempF.roundToInt()
        val c = ((tempF - 32.0) * 5.0 / 9.0).roundToInt()
        return when (units.tempUnit) {
            TempUnit.FAHRENHEIT -> "${f}°F"
            TempUnit.CELSIUS -> "${c}°C"
            TempUnit.BOTH -> "${f}°F / ${c}°C"
        }
    }

    fun formatSpeed(mph: Double, units: UnitPreferences): String {
        val mphVal = mph.roundToInt()
        val kmhVal = (mph * 1.60934).roundToInt()
        return when (units.speedUnit) {
            SpeedUnit.MPH -> "$mphVal mph"
            SpeedUnit.KMH -> "$kmhVal km/h"
            SpeedUnit.BOTH -> "$mphVal mph / $kmhVal km/h"
        }
    }

    fun formatDistance(miles: Double, units: UnitPreferences): String {
        val miStr = String.format(Locale.US, "%.1f mi", miles)
        val kmStr = String.format(Locale.US, "%.1f km", miles * 1.60934)
        return when (units.distanceUnit) {
            DistanceUnit.MILES -> miStr
            DistanceUnit.KILOMETERS -> kmStr
            DistanceUnit.BOTH -> "$miStr / $kmStr"
        }
    }

    fun formatElevation(feet: Int, units: UnitPreferences): String {
        val m = (feet * 0.3048).roundToInt()
        return when (units.elevationUnit) {
            ElevationUnit.FEET -> "$feet ft"
            ElevationUnit.METERS -> "$m m"
            ElevationUnit.BOTH -> "$feet ft / $m m"
        }
    }

    fun formatResolutionSpan(distUnit: DistanceUnit): String {
        return when (distUnit) {
            DistanceUnit.MILES -> "0.6-1.9 mi"
            DistanceUnit.KILOMETERS -> "1-3 km"
            DistanceUnit.BOTH -> "0.6-1.9 mi / 1-3 km"
        }
    }

    fun ensureCountryInRegion(region: String): String {
        val trimmed = region.trim()
        if (trimmed.isEmpty()) return "USA"
        if (trimmed.endsWith("USA", ignoreCase = true) ||
            trimmed.endsWith("United States", ignoreCase = true) ||
            trimmed.contains(", ") && trimmed.substringAfterLast(", ").length > 3
        ) {
            return trimmed.replace("United States", "USA")
        }
        return "$trimmed, USA"
    }

    fun uvSeverityLabel(uv: Double): String = when {
        uv < 3.0 -> "Low"
        uv < 6.0 -> "Moderate"
        uv < 8.0 -> "High"
        uv < 11.0 -> "Very High"
        else -> "Extreme"
    }

    fun formatDurationCompact(totalMinutes: Int): String {
        val mins = totalMinutes.coerceAtLeast(0)
        return when {
            mins < 60 -> "${mins}m"
            mins % 60 == 0 -> "${mins / 60}h"
            else -> "${mins / 60}h ${mins % 60}m"
        }
    }

    fun formatRestParenthetical(restMinutes: Int): String =
        "(${formatDurationCompact(restMinutes.coerceAtLeast(0))} resting)"

    fun totalRestMinutes(waypoints: List<RouteWaypoint>): Int =
        waypoints.sumOf { it.breakMinutes.coerceAtLeast(0) }

    fun totalElapsedMinutes(
        estimatedRidingMinutes: Int,
        waypoints: List<RouteWaypoint>
    ): Int {
        val rest = totalRestMinutes(waypoints)
        val lastWpTotal = waypoints.lastOrNull()?.let {
            it.arrivalMinutesFromStart + it.breakMinutes.coerceAtLeast(0)
        } ?: 0
        return max(estimatedRidingMinutes.coerceAtLeast(0) + rest, lastWpTotal)
    }

    fun applyWaypointTiming(
        waypoints: List<RouteWaypoint>,
        avgSpeedMph: Double,
        totalDistanceMiles: Double = 0.0
    ): List<RouteWaypoint> {
        if (waypoints.isEmpty()) return emptyList()
        val safeSpeed = avgSpeedMph.coerceAtLeast(5.0)
        val totalRideMin = if (totalDistanceMiles > 0.05) {
            ((totalDistanceMiles / safeSpeed) * 60.0).roundToInt()
        } else {
            -1
        }
        var cumulativeBreakMinutes = 0
        return waypoints.mapIndexed { idx, wp ->
            val rawRidingMinutes = if (idx == 0) {
                0
            } else {
                ((wp.distanceFromStartMiles / safeSpeed) * 60.0).roundToInt()
            }
            val ridingMinutes = if (idx == waypoints.lastIndex && idx > 0 && totalRideMin >= 0) {
                max(rawRidingMinutes, totalRideMin)
            } else {
                rawRidingMinutes
            }
            val arrivalMinutes = ridingMinutes + cumulativeBreakMinutes
            val eta = if (idx == 0 && arrivalMinutes == 0) {
                "Start"
            } else {
                "+${formatDurationCompact(arrivalMinutes)}"
            }
            val cleanBreak = wp.breakMinutes.coerceAtLeast(0)
            cumulativeBreakMinutes += cleanBreak
            wp.copy(
                index = idx,
                arrivalMinutesFromStart = arrivalMinutes,
                breakMinutes = cleanBreak,
                etaLabel = eta
            )
        }
    }

    fun formatEtaClock(
        startTimeMillis: Long,
        offsetMinutes: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val zdt = Instant.ofEpochMilli(startTimeMillis + offsetMinutes.toLong() * 60_000L).atZone(zoneId)
        return DateTimeFormatter.ofPattern("h:mm a", Locale.US).format(zdt)
    }

    fun formatEtaBadgeText(
        startTimeMillis: Long,
        offsetMinutes: Int,
        breakMinutes: Int = 0,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val clock = formatEtaClock(startTimeMillis, offsetMinutes, zoneId)
        return if (breakMinutes > 0) {
            "$clock +${formatDurationCompact(breakMinutes)}"
        } else {
            clock
        }
    }

    fun formatRideScheduleSummary(
        startTimeMillis: Long,
        estimatedRidingMinutes: Int,
        waypoints: List<RouteWaypoint>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val restMinutes = totalRestMinutes(waypoints)
        val elapsedMinutes = totalElapsedMinutes(estimatedRidingMinutes, waypoints)
        val startZdt = Instant.ofEpochMilli(startTimeMillis).atZone(zoneId)
        val endZdt = Instant.ofEpochMilli(startTimeMillis + elapsedMinutes.toLong() * 60_000L).atZone(zoneId)
        val nowDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val clockFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
        val dayClockFmt = DateTimeFormatter.ofPattern("EEE h:mm a", Locale.US)
        val startStr = if (startZdt.toLocalDate() == nowDate) {
            clockFmt.format(startZdt)
        } else {
            dayClockFmt.format(startZdt)
        }
        val endStr = if (endZdt.toLocalDate() == startZdt.toLocalDate()) {
            clockFmt.format(endZdt)
        } else {
            dayClockFmt.format(endZdt)
        }
        return "Starts $startStr • Ends ~$endStr ${formatRestParenthetical(restMinutes)}"
    }
}
