package com.medusko.velocast.data

import android.content.Context
import android.content.SharedPreferences
import com.medusko.velocast.model.*
import org.json.JSONArray
import org.json.JSONObject

class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("velocast_prefs", Context.MODE_PRIVATE)

    var displayMode: DisplayMode
        get() = DisplayMode.fromId(prefs.getString("display_mode_v3", DisplayMode.DARK_OBSIDIAN.id))
        set(value) = prefs.edit().putString("display_mode_v3", value.id).apply()

    var mappingOption: MappingOption
        get() = MappingOption.fromId(prefs.getString("mapping_option", MappingOption.OPEN_FREE_MAP.id))
        set(value) = prefs.edit().putString("mapping_option", value.id).apply()

    var mapStyleOption: MapStyleOption
        get() = MapStyleOption.fromId(prefs.getString("map_style_option", MapStyleOption.REGULAR.id))
        set(value) = prefs.edit().putString("map_style_option", value.id).apply()

    var weatherApiOption: WeatherApiOption
        get() = WeatherApiOption.fromId(prefs.getString("weather_api_option", WeatherApiOption.OPEN_METEO.id))
        set(value) = prefs.edit().putString("weather_api_option", value.id).apply()

    var cameraFeedOption: CameraFeedOption
        get() = CameraFeedOption.fromId(prefs.getString("camera_feed_option", CameraFeedOption.WINDY_WEBCAMS.id))
        set(value) = prefs.edit().putString("camera_feed_option", value.id).apply()

    var tempUnit: TempUnit
        get() = TempUnit.fromId(prefs.getString("unit_temp", TempUnit.FAHRENHEIT.id))
        set(value) = prefs.edit().putString("unit_temp", value.id).apply()

    var speedUnit: SpeedUnit
        get() = SpeedUnit.fromId(prefs.getString("unit_speed", SpeedUnit.MPH.id))
        set(value) = prefs.edit().putString("unit_speed", value.id).apply()

    var distanceUnit: DistanceUnit
        get() = DistanceUnit.fromId(prefs.getString("unit_distance", DistanceUnit.MILES.id))
        set(value) = prefs.edit().putString("unit_distance", value.id).apply()

    var elevationUnit: ElevationUnit
        get() = ElevationUnit.fromId(prefs.getString("unit_elevation", ElevationUnit.FEET.id))
        set(value) = prefs.edit().putString("unit_elevation", value.id).apply()

    var unitPreferences: UnitPreferences
        get() = UnitPreferences(
            tempUnit = tempUnit,
            speedUnit = speedUnit,
            distanceUnit = distanceUnit,
            elevationUnit = elevationUnit
        )
        set(value) {
            tempUnit = value.tempUnit
            speedUnit = value.speedUnit
            distanceUnit = value.distanceUnit
            elevationUnit = value.elevationUnit
        }

    var confirmRouteDeletes: Boolean
        get() = prefs.getBoolean("confirm_route_deletes_v2", true)
        set(value) = prefs.edit().putBoolean("confirm_route_deletes_v2", value).apply()

    var savedRidePointLayout: SavedRidePointLayout
        get() = SavedRidePointLayout.fromId(
            prefs.getString("saved_ride_point_layout", SavedRidePointLayout.VERTICAL_LIST.id)
        )
        set(value) = prefs.edit().putString("saved_ride_point_layout", value.id).apply()

    var weatherApiKey: String
        get() = prefs.getString("weather_api_key", "") ?: ""
        set(value) = prefs.edit().putString("weather_api_key", value.trim()).apply()

    var openWeatherMapKey: String
        get() = prefs.getString("open_weather_map_key", "") ?: ""
        set(value) = prefs.edit().putString("open_weather_map_key", value.trim()).apply()

    var windyApiKey: String
        get() = prefs.getString("windy_api_key", "") ?: ""
        set(value) = prefs.edit().putString("windy_api_key", value.trim()).apply()

    var stravaClientId: String
        get() = prefs.getString("strava_client_id", "") ?: ""
        set(value) = prefs.edit().putString("strava_client_id", value.trim()).apply()

    var stravaClientSecret: String
        get() = prefs.getString("strava_client_secret", "") ?: ""
        set(value) = prefs.edit().putString("strava_client_secret", value.trim()).apply()

    var stravaAccessToken: String
        get() = prefs.getString("strava_access_token", "") ?: ""
        set(value) = prefs.edit().putString("strava_access_token", value).apply()

    var stravaRefreshToken: String
        get() = prefs.getString("strava_refresh_token", "") ?: ""
        set(value) = prefs.edit().putString("strava_refresh_token", value).apply()

    var stravaExpiresAt: Long
        get() = prefs.getLong("strava_expires_at", 0L)
        set(value) = prefs.edit().putLong("strava_expires_at", value).apply()

    var stravaAthleteId: Long
        get() = prefs.getLong("strava_athlete_id", 0L)
        set(value) = prefs.edit().putLong("strava_athlete_id", value).apply()

    var stravaAthleteName: String
        get() = prefs.getString("strava_athlete_name", "") ?: ""
        set(value) = prefs.edit().putString("strava_athlete_name", value).apply()

    fun clearStravaAuth() {
        prefs.edit()
            .remove("strava_access_token")
            .remove("strava_refresh_token")
            .remove("strava_expires_at")
            .remove("strava_athlete_id")
            .remove("strava_athlete_name")
            .apply()
    }

    fun loadSavedRides(): List<SavedRide> {
        val raw = prefs.getString("saved_rides_json_v3", null)
        val demoSeeded = prefs.getBoolean("demo_seeded_v3", false)
        if (raw == null && !demoSeeded) {
            val defaults = defaultSavedRides()
            saveRides(defaults)
            prefs.edit().putBoolean("demo_seeded_v3", true).apply()
            return defaults
        }
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<SavedRide>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.getString("id")
                val rawName = obj.getString("name")
                val name = if (id == "demo_woodside_olh_kings" && rawName == "Woodside, Old La Honda & Kings Mtn Loop") {
                    "Woodside, Old La Honda, and Kings Mtn Loop"
                } else {
                    rawName
                }
                val totalDist = obj.optDouble("totalDistanceMiles", 18.4)
                val estMinutes = obj.optInt("estimatedMinutes", 74)
                val avgSpeed = obj.optDouble("averageSpeedMph", 15.0)
                val plannedDep = if (obj.has("plannedDepartureMillis") && !obj.isNull("plannedDepartureMillis")) {
                    obj.optLong("plannedDepartureMillis")
                } else {
                    null
                }
                val wpArr = obj.getJSONArray("waypoints")
                val rawWaypoints = mutableListOf<RouteWaypoint>()
                for (w in 0 until wpArr.length()) {
                    val wObj = wpArr.getJSONObject(w)
                    rawWaypoints.add(
                        RouteWaypoint(
                            index = wObj.optInt("index", w),
                            label = wObj.getString("label"),
                            latitude = wObj.getDouble("latitude"),
                            longitude = wObj.getDouble("longitude"),
                            distanceFromStartMiles = wObj.optDouble("distanceFromStartMiles", 0.0),
                            arrivalMinutesFromStart = wObj.optInt("arrivalMinutesFromStart", 0),
                            breakMinutes = wObj.optInt("breakMinutes", 0),
                            etaLabel = wObj.optString("etaLabel", ""),
                            bearingDeg = wObj.optInt("bearingDeg", 0),
                            elevationFeet = wObj.optInt("elevationFeet", 0),
                            overlapsStart = wObj.optBoolean("overlapsStart", false)
                        )
                    )
                }
                val waypoints = CyclingMath.applyWaypointTiming(rawWaypoints, avgSpeed, totalDist)
                val polyStr = obj.optString("routePolyline", "")
                val routeGeom = if (polyStr.isNotBlank()) {
                    PolylineCodec.decode(polyStr)
                } else {
                    emptyList()
                }
                val elevArr = obj.optJSONArray("elevationProfile")
                val elevProfile = mutableListOf<ElevationSample>()
                if (elevArr != null) {
                    for (e in 0 until elevArr.length()) {
                        val eObj = elevArr.getJSONObject(e)
                        elevProfile.add(
                            ElevationSample(
                                distanceMiles = eObj.optDouble("d", 0.0),
                                elevationFeet = eObj.optInt("e", 0)
                            )
                        )
                    }
                }
                list.add(
                    SavedRide(
                        id = id,
                        name = name,
                        closestPlaceName = obj.optString("closestPlaceName", "Woodside, CA, USA"),
                        region = obj.optString("region", "Custom Cycling Route"),
                        totalDistanceMiles = totalDist,
                        estimatedMinutes = estMinutes,
                        averageSpeedMph = avgSpeed,
                        waypoints = waypoints,
                        routeGeometry = routeGeom,
                        elevationProfile = elevProfile,
                        plannedDepartureMillis = plannedDep,
                        importedRoute = obj.optBoolean("importedRoute", false),
                        isDemo = obj.optBoolean("isDemo", false),
                        isLoopCompleted = obj.optBoolean("isLoopCompleted", false),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                        updatedAtMillis = obj.optLong("updatedAtMillis", obj.optLong("createdAtMillis", System.currentTimeMillis()))
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveRides(rides: List<SavedRide>) {
        val arr = JSONArray()
        for (r in rides) {
            val obj = JSONObject().apply {
                put("id", r.id)
                put("name", r.name)
                put("closestPlaceName", r.closestPlaceName)
                put("region", r.region)
                put("totalDistanceMiles", r.totalDistanceMiles)
                put("estimatedMinutes", r.estimatedMinutes)
                put("averageSpeedMph", r.averageSpeedMph)
                if (r.plannedDepartureMillis != null) {
                    put("plannedDepartureMillis", r.plannedDepartureMillis)
                }
                put("importedRoute", r.importedRoute)
                put("isDemo", r.isDemo)
                put("isLoopCompleted", r.isLoopCompleted)
                if (r.routeGeometry.size >= 2) {
                    put("routePolyline", PolylineCodec.encode(r.routeGeometry))
                }
                if (r.elevationProfile.isNotEmpty()) {
                    val eArr = JSONArray()
                    r.elevationProfile.forEach { sample ->
                        eArr.put(
                            JSONObject().apply {
                                put("d", sample.distanceMiles)
                                put("e", sample.elevationFeet)
                            }
                        )
                    }
                    put("elevationProfile", eArr)
                }
                put("createdAtMillis", r.createdAtMillis)
                put("updatedAtMillis", r.updatedAtMillis)
                val wpArr = JSONArray()
                r.waypoints.forEach { wp ->
                    wpArr.put(
                        JSONObject().apply {
                            put("index", wp.index)
                            put("label", wp.label)
                            put("latitude", wp.latitude)
                            put("longitude", wp.longitude)
                            put("distanceFromStartMiles", wp.distanceFromStartMiles)
                            put("arrivalMinutesFromStart", wp.arrivalMinutesFromStart)
                            put("breakMinutes", wp.breakMinutes)
                            put("etaLabel", wp.etaLabel)
                            put("bearingDeg", wp.bearingDeg)
                            put("elevationFeet", wp.elevationFeet)
                            put("overlapsStart", wp.overlapsStart)
                        }
                    )
                }
                put("waypoints", wpArr)
            }
            arr.put(obj)
        }
        prefs.edit().putString("saved_rides_json_v3", arr.toString()).apply()
    }

    companion object {
        fun defaultSavedRides(): List<SavedRide> = listOf(
            SavedRide(
                id = "demo_woodside_olh_kings",
                name = "Woodside, Old La Honda, and Kings Mtn Loop",
                closestPlaceName = "Woodside Rd & Cañada Rd -> Old La Honda -> Kings Mountain Rd",
                region = "Woodside, CA, USA",
                totalDistanceMiles = 18.6,
                estimatedMinutes = 74,
                averageSpeedMph = 15.0,
                isDemo = true,
                isLoopCompleted = true,
                waypoints = listOf(
                    RouteWaypoint(
                        index = 0,
                        label = "Woodside Rd & Cañada Rd",
                        latitude = 37.42907,
                        longitude = -122.25494,
                        distanceFromStartMiles = 0.0,
                        arrivalMinutesFromStart = 0,
                        etaLabel = "Start",
                        bearingDeg = 158,
                        elevationFeet = 371
                    ),
                    RouteWaypoint(
                        index = 1,
                        label = "Old La Honda Rd Base",
                        latitude = 37.39593,
                        longitude = -122.24647,
                        distanceFromStartMiles = 3.6,
                        arrivalMinutesFromStart = 14,
                        etaLabel = "+14m",
                        bearingDeg = 195,
                        elevationFeet = 425
                    ),
                    RouteWaypoint(
                        index = 2,
                        label = "Top of Old La Honda & Skyline Blvd",
                        latitude = 37.37188,
                        longitude = -122.25255,
                        distanceFromStartMiles = 6.9,
                        arrivalMinutesFromStart = 28,
                        etaLabel = "+28m",
                        bearingDeg = 315,
                        elevationFeet = 1722
                    ),
                    RouteWaypoint(
                        index = 3,
                        label = "Skyline Blvd & Kings Mountain Summit",
                        latitude = 37.42495,
                        longitude = -122.31390,
                        distanceFromStartMiles = 12.9,
                        arrivalMinutesFromStart = 52,
                        etaLabel = "+52m",
                        bearingDeg = 82,
                        elevationFeet = 2018
                    ),
                    RouteWaypoint(
                        index = 4,
                        label = "Kings Mountain Rd Switchbacks",
                        latitude = 37.42899,
                        longitude = -122.27092,
                        distanceFromStartMiles = 17.5,
                        arrivalMinutesFromStart = 70,
                        etaLabel = "+1h 10m",
                        bearingDeg = 92,
                        elevationFeet = 540
                    ),
                    RouteWaypoint(
                        index = 5,
                        label = "Woodside Rd & Cañada Rd (Finish)",
                        latitude = 37.42907,
                        longitude = -122.25494,
                        distanceFromStartMiles = 18.6,
                        arrivalMinutesFromStart = 74,
                        etaLabel = "+1h 14m",
                        bearingDeg = 95,
                        elevationFeet = 371,
                        overlapsStart = true
                    )
                )
            )
        )
    }
}
