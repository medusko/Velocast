package com.medusko.velocast.ui

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.medusko.velocast.data.*
import com.medusko.velocast.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

data class PendingLoopMergePrompt(
    val waypointIndex: Int,
    val droppedLat: Double,
    val droppedLon: Double
)

data class PendingPostLoopPointPrompt(
    val label: String?,
    val latitude: Double,
    val longitude: Double
)

data class PendingSaveConflictPrompt(
    val existingRide: SavedRide,
    val proposedName: String
)

class VelocastViewModel(application: Application) : AndroidViewModel(application) {

    val prefs = AppPreferences(application)
    private val repository = VelocastRepository(prefs)

    // Display & Provider Settings
    private val _displayMode = MutableStateFlow(prefs.displayMode)
    val displayMode: StateFlow<DisplayMode> = _displayMode.asStateFlow()

    private val _mappingOption = MutableStateFlow(prefs.mappingOption)
    val mappingOption: StateFlow<MappingOption> = _mappingOption.asStateFlow()

    private val _mapStyleOption = MutableStateFlow(prefs.mapStyleOption)
    val mapStyleOption: StateFlow<MapStyleOption> = _mapStyleOption.asStateFlow()

    private val _weatherApiOption = MutableStateFlow(prefs.weatherApiOption)
    val weatherApiOption: StateFlow<WeatherApiOption> = _weatherApiOption.asStateFlow()

    private val _cameraFeedOption = MutableStateFlow(prefs.cameraFeedOption)
    val cameraFeedOption: StateFlow<CameraFeedOption> = _cameraFeedOption.asStateFlow()

    private val _unitPreferences = MutableStateFlow(prefs.unitPreferences)
    val unitPreferences: StateFlow<UnitPreferences> = _unitPreferences.asStateFlow()

    private val _confirmWaypointDelete = MutableStateFlow(prefs.confirmRouteDeletes)
    val confirmWaypointDelete: StateFlow<Boolean> = _confirmWaypointDelete.asStateFlow()

    private val _savedRidePointLayout = MutableStateFlow(prefs.savedRidePointLayout)
    val savedRidePointLayout: StateFlow<SavedRidePointLayout> = _savedRidePointLayout.asStateFlow()

    private val _weatherApiKey = MutableStateFlow(prefs.weatherApiKey)
    val weatherApiKey: StateFlow<String> = _weatherApiKey.asStateFlow()

    private val _openWeatherMapKey = MutableStateFlow(prefs.openWeatherMapKey)
    val openWeatherMapKey: StateFlow<String> = _openWeatherMapKey.asStateFlow()

    private val _windyApiKey = MutableStateFlow(prefs.windyApiKey)
    val windyApiKey: StateFlow<String> = _windyApiKey.asStateFlow()

    // First-boot GPS location & ambient sky weather (for blank Plan a Ride & Feels Like mode)
    private val _userGpsLatLon = MutableStateFlow<Pair<Double, Double>?>(null)
    val userGpsLatLon: StateFlow<Pair<Double, Double>?> = _userGpsLatLon.asStateFlow()

    private val _ambientWeather = MutableStateFlow<WeatherSnapshot?>(null)

    // Tab 0: Plan a Ride (Blank by default!)
    private val _plannedWaypoints = MutableStateFlow<List<RouteWaypoint>>(emptyList())
    val plannedWaypoints: StateFlow<List<RouteWaypoint>> = _plannedWaypoints.asStateFlow()

    private val _routeGeometry = MutableStateFlow<List<Pair<Double, Double>>>(emptyList())
    val routeGeometry: StateFlow<List<Pair<Double, Double>>> = _routeGeometry.asStateFlow()

    private val _plannedElevationProfile = MutableStateFlow<List<ElevationSample>>(emptyList())
    val plannedElevationProfile: StateFlow<List<ElevationSample>> = _plannedElevationProfile.asStateFlow()

    private val _plannedDistanceMiles = MutableStateFlow(0.0)
    val plannedDistanceMiles: StateFlow<Double> = _plannedDistanceMiles.asStateFlow()

    private val _plannedDurationMinutes = MutableStateFlow(0)
    val plannedDurationMinutes: StateFlow<Int> = _plannedDurationMinutes.asStateFlow()

    private val _riderSpeedMph = MutableStateFlow(15.0)
    val riderSpeedMph: StateFlow<Double> = _riderSpeedMph.asStateFlow()

    private val _startHourOffset = MutableStateFlow(0)
    val startHourOffset: StateFlow<Int> = _startHourOffset.asStateFlow()

    private val _customDateLabel = MutableStateFlow<String?>(null)
    val customDateLabel: StateFlow<String?> = _customDateLabel.asStateFlow()

    private val _departureMillis = MutableStateFlow(System.currentTimeMillis())
    val departureMillis: StateFlow<Long> = _departureMillis.asStateFlow()

    // Cameras off by default on Plan a Ride until toggled or saved!
    private val _showCamerasOnMap = MutableStateFlow(false)
    val showCamerasOnMap: StateFlow<Boolean> = _showCamerasOnMap.asStateFlow()

    private val _isCalculatingRoute = MutableStateFlow(false)
    val isCalculatingRoute: StateFlow<Boolean> = _isCalculatingRoute.asStateFlow()

    private val _isDensifying = MutableStateFlow(false)
    val isDensifying: StateFlow<Boolean> = _isDensifying.asStateFlow()

    private val _waypointSearchResults = MutableStateFlow<List<GeocodedLocation>>(emptyList())
    val waypointSearchResults: StateFlow<List<GeocodedLocation>> = _waypointSearchResults.asStateFlow()

    private val _isLoopCompleted = MutableStateFlow(false)
    val isLoopCompleted: StateFlow<Boolean> = _isLoopCompleted.asStateFlow()

    private val _editingSavedRideId = MutableStateFlow<String?>(null)
    val editingSavedRideId: StateFlow<String?> = _editingSavedRideId.asStateFlow()

    // Loop / Merge / Save interactive prompts
    private val _pendingLoopMerge = MutableStateFlow<PendingLoopMergePrompt?>(null)
    val pendingLoopMerge: StateFlow<PendingLoopMergePrompt?> = _pendingLoopMerge.asStateFlow()

    private val _pendingPostLoopAdd = MutableStateFlow<PendingPostLoopPointPrompt?>(null)
    val pendingPostLoopAdd: StateFlow<PendingPostLoopPointPrompt?> = _pendingPostLoopAdd.asStateFlow()

    private val _pendingSaveConflict = MutableStateFlow<PendingSaveConflictPrompt?>(null)
    val pendingSaveConflict: StateFlow<PendingSaveConflictPrompt?> = _pendingSaveConflict.asStateFlow()

    // Tab 1: Saved Rides & Full Ride Summary
    private val _savedRides = MutableStateFlow(prefs.loadSavedRides())
    val savedRides: StateFlow<List<SavedRide>> = _savedRides.asStateFlow()

    private val _activeSummaryRideId = MutableStateFlow<String?>(null)
    val activeSummaryRideId: StateFlow<String?> = _activeSummaryRideId.asStateFlow()

    private val _isRefreshingRides = MutableStateFlow(false)
    val isRefreshingRides: StateFlow<Boolean> = _isRefreshingRides.asStateFlow()

    // Camera Feeds State (strictly <= 5 miles)
    private val _routeCameras = MutableStateFlow<List<PublicCameraFeed>>(emptyList())
    val routeCameras: StateFlow<List<PublicCameraFeed>> = _routeCameras.asStateFlow()

    private val _summaryRouteCameras = MutableStateFlow<List<PublicCameraFeed>>(emptyList())
    val summaryRouteCameras: StateFlow<List<PublicCameraFeed>> = _summaryRouteCameras.asStateFlow()

    private val _modalCameras = MutableStateFlow<List<PublicCameraFeed>>(emptyList())
    val modalCameras: StateFlow<List<PublicCameraFeed>> = _modalCameras.asStateFlow()

    // Route Import & Strava State
    private var importedGeometry: List<Pair<Double, Double>>? = null
    private var importedRouteName: String? = null

    private val _importMessage = MutableStateFlow<String?>(null)
    val importMessage: StateFlow<String?> = _importMessage.asStateFlow()

    private val _requestedTab = MutableStateFlow<Int?>(null)
    val requestedTab: StateFlow<Int?> = _requestedTab.asStateFlow()

    private val _stravaClientId = MutableStateFlow(prefs.stravaClientId)
    val stravaClientId: StateFlow<String> = _stravaClientId.asStateFlow()

    private val _stravaClientSecret = MutableStateFlow(prefs.stravaClientSecret)
    val stravaClientSecret: StateFlow<String> = _stravaClientSecret.asStateFlow()

    private val _stravaConnected = MutableStateFlow(prefs.stravaAccessToken.isNotBlank() && prefs.stravaAthleteId > 0L)
    val stravaConnected: StateFlow<Boolean> = _stravaConnected.asStateFlow()

    private val _stravaAthleteName = MutableStateFlow(prefs.stravaAthleteName)
    val stravaAthleteName: StateFlow<String> = _stravaAthleteName.asStateFlow()

    private val _stravaRoutes = MutableStateFlow<List<StravaRouteSummary>>(emptyList())
    val stravaRoutes: StateFlow<List<StravaRouteSummary>> = _stravaRoutes.asStateFlow()

    private val _isLoadingStravaRoutes = MutableStateFlow(false)
    val isLoadingStravaRoutes: StateFlow<Boolean> = _isLoadingStravaRoutes.asStateFlow()

    // Reference weather for Hallstat-style "Feels Like" theme mood
    val themeReferenceWeather: StateFlow<WeatherSnapshot?> = combine(
        _plannedWaypoints,
        _savedRides,
        _activeSummaryRideId,
        _ambientWeather
    ) { planned, rides, activeRideId, ambient ->
        planned.firstOrNull()?.weather
            ?: activeRideId?.let { id -> rides.firstOrNull { it.id == id }?.waypoints?.firstOrNull()?.weather }
            ?: ambient
            ?: rides.firstOrNull()?.waypoints?.firstOrNull()?.weather
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        refreshSavedRidesWeather()
    }

    @SuppressLint("MissingPermission")
    private fun getDeviceLastKnownLocation(): Location? {
        val app = getApplication<Application>()
        val fineGranted = ContextCompat.checkSelfPermission(
            app,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            app,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted && !coarseGranted) return null

        return try {
            val lm = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            val best = providers.mapNotNull { provider ->
                if (lm.isProviderEnabled(provider)) lm.getLastKnownLocation(provider) else null
            }.maxByOrNull { it.time }

            if (best == null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                val activeProvider = providers.firstOrNull { lm.isProviderEnabled(it) }
                if (activeProvider != null) {
                    lm.getCurrentLocation(
                        activeProvider,
                        CancellationSignal(),
                        app.mainExecutor
                    ) { freshLoc ->
                        if (freshLoc != null) {
                            applyResolvedUserLocation(freshLoc.latitude, freshLoc.longitude)
                        }
                    }
                }
            }
            best
        } catch (_: Exception) {
            null
        }
    }

    private fun applyResolvedUserLocation(lat: Double, lon: Double) {
        _userGpsLatLon.value = Pair(lat, lon)
        viewModelScope.launch {
            _ambientWeather.value = repository.fetchWeatherForLocation(lat, lon, 0)
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) {
            val loc = getDeviceLastKnownLocation()
            if (loc != null) {
                applyResolvedUserLocation(loc.latitude, loc.longitude)
            } else {
                // Default Peninsula center while GPS hardware warms up
                applyResolvedUserLocation(37.42907, -122.25494)
            }
        } else if (_ambientWeather.value == null) {
            viewModelScope.launch {
                _ambientWeather.value = repository.fetchWeatherForLocation(37.42907, -122.25494, 0)
            }
        }
    }

    fun openSavedRideSummary(rideId: String?) {
        _activeSummaryRideId.value = rideId
        if (rideId != null) {
            val ride = _savedRides.value.firstOrNull { it.id == rideId }
            if (ride != null) {
                viewModelScope.launch {
                    _summaryRouteCameras.value = repository.fetchPublicCamerasAlongRoute(ride.waypoints)
                }
            }
        } else {
            _summaryRouteCameras.value = emptyList()
        }
    }

    // ========================================================================
    // ROUTE PLANNING (UP TO 20 POINTS, DRAG & DROP, LOOP & OVERLAP DETECTION)
    // ========================================================================
    fun recalculateActiveRoute() {
        val pts = _plannedWaypoints.value
        if (pts.isEmpty()) {
            _routeGeometry.value = emptyList()
            _plannedElevationProfile.value = emptyList()
            _plannedDistanceMiles.value = 0.0
            _plannedDurationMinutes.value = 0
            _routeCameras.value = emptyList()
            return
        }
        viewModelScope.launch {
            _isCalculatingRoute.value = true
            val result = repository.calculateRouteForecast(
                rawPoints = pts,
                avgSpeedMph = _riderSpeedMph.value,
                startHourOffset = _startHourOffset.value,
                fixedGeometry = importedGeometry
            )
            _plannedWaypoints.value = result.waypoints
            _routeGeometry.value = result.geometry
            _plannedElevationProfile.value = result.elevationProfile
            _plannedDistanceMiles.value = result.totalDistanceMiles
            _plannedDurationMinutes.value = result.estimatedMinutes
            _routeCameras.value = repository.fetchPublicCamerasAlongRoute(result.waypoints)
            _isCalculatingRoute.value = false
        }
    }

    fun addWaypointFromMapTap(lat: Double, lon: Double) {
        val current = _plannedWaypoints.value
        if (current.size >= CyclingMath.MAX_WAYPOINTS) return
        if (_isLoopCompleted.value) {
            _pendingPostLoopAdd.value = PendingPostLoopPointPrompt(null, lat, lon)
            return
        }
        appendWaypointInternal(label = null, lat = lat, lon = lon)
    }

    fun addWaypointFromGeocoded(loc: GeocodedLocation) {
        val current = _plannedWaypoints.value
        if (current.size >= CyclingMath.MAX_WAYPOINTS) return
        val fullLabel = "${loc.name} (${loc.region})"
        _waypointSearchResults.value = emptyList()
        if (_isLoopCompleted.value) {
            _pendingPostLoopAdd.value = PendingPostLoopPointPrompt(fullLabel, loc.latitude, loc.longitude)
            return
        }
        appendWaypointInternal(label = fullLabel, lat = loc.latitude, lon = loc.longitude, knownElevFt = loc.elevationFeet)
    }

    fun pickLocalDestinationForRouteFromGps() {
        val current = _plannedWaypoints.value
        if (current.size >= CyclingMath.MAX_WAYPOINTS) return
        val loc = getDeviceLastKnownLocation()
        val lat = loc?.latitude ?: _userGpsLatLon.value?.first ?: 37.42907
        val lon = loc?.longitude ?: _userGpsLatLon.value?.second ?: -122.25494
        _userGpsLatLon.value = Pair(lat, lon)
        if (_isLoopCompleted.value) {
            _pendingPostLoopAdd.value = PendingPostLoopPointPrompt("Current GPS Location", lat, lon)
            return
        }
        appendWaypointInternal(label = "Current GPS Location", lat = lat, lon = lon)
    }

    fun resolvePostLoopAddPrompt(continueBuilding: Boolean) {
        val pending = _pendingPostLoopAdd.value
        _pendingPostLoopAdd.value = null
        if (continueBuilding && pending != null) {
            _isLoopCompleted.value = false
            appendWaypointInternal(label = pending.label, lat = pending.latitude, lon = pending.longitude)
        }
    }

    private fun appendWaypointInternal(
        label: String?,
        lat: Double,
        lon: Double,
        knownElevFt: Int = 0
    ) {
        val current = _plannedWaypoints.value
        if (current.size >= CyclingMath.MAX_WAYPOINTS) return
        importedGeometry = null
        importedRouteName = null
        val idx = current.size
        val fallbackLabel = label ?: String.format(Locale.US, "Point %d (%.3f, %.3f)", idx + 1, lat, lon)
        val newWp = RouteWaypoint(
            index = idx,
            label = fallbackLabel,
            latitude = lat,
            longitude = lon,
            elevationFeet = knownElevFt,
            hasNearbyCamera = repository.hasCameraWithin5Miles(lat, lon)
        )
        _plannedWaypoints.value = current + newWp
        recalculateActiveRoute()

        if (label == null) {
            viewModelScope.launch {
                val resolved = repository.reverseGeocodeShortLabel(lat, lon, fallbackLabel)
                if (resolved != fallbackLabel) {
                    _plannedWaypoints.value = _plannedWaypoints.value.map { wp ->
                        if (wp.index == idx && abs(wp.latitude - lat) < 1e-5 && abs(wp.longitude - lon) < 1e-5) {
                            wp.copy(label = resolved)
                        } else {
                            wp
                        }
                    }
                }
            }
        }
    }

    fun completeLoopWithFirstPointAsLast() {
        val current = _plannedWaypoints.value
        if (current.size < 2 || current.size >= CyclingMath.MAX_WAYPOINTS) return
        val first = current.first()
        importedGeometry = null
        val finishWp = RouteWaypoint(
            index = current.size,
            label = "${first.label.substringBefore(" (")} (Loop Finish)",
            latitude = first.latitude,
            longitude = first.longitude,
            elevationFeet = first.elevationFeet,
            hasNearbyCamera = first.hasNearbyCamera,
            overlapsStart = true
        )
        _plannedWaypoints.value = current + finishWp
        _isLoopCompleted.value = true
        recalculateActiveRoute()
    }

    fun onWaypointDragged(index: Int, newLat: Double, newLon: Double, mergedOntoFirst: Boolean) {
        val current = _plannedWaypoints.value.toMutableList()
        if (index !in current.indices) return
        importedGeometry = null

        if (mergedOntoFirst && index > 0) {
            current[index] = current[index].copy(
                latitude = newLat,
                longitude = newLon,
                overlapsStart = true
            )
            _plannedWaypoints.value = current
            _pendingLoopMerge.value = PendingLoopMergePrompt(
                waypointIndex = index,
                droppedLat = newLat,
                droppedLon = newLon
            )
            return
        }

        val fallback = String.format(Locale.US, "Point %d (%.3f, %.3f)", index + 1, newLat, newLon)
        current[index] = current[index].copy(
            latitude = newLat,
            longitude = newLon,
            label = fallback,
            elevationFeet = 0,
            overlapsStart = false,
            overlapShiftSummary = null,
            hasNearbyCamera = repository.hasCameraWithin5Miles(newLat, newLon)
        )
        if (index == 0 || index == current.lastIndex) {
            _isLoopCompleted.value = false
        }
        _plannedWaypoints.value = current
        recalculateActiveRoute()

        viewModelScope.launch {
            val resolved = repository.reverseGeocodeShortLabel(newLat, newLon, fallback)
            if (resolved != fallback) {
                _plannedWaypoints.value = _plannedWaypoints.value.map { wp ->
                    if (wp.index == index && abs(wp.latitude - newLat) < 1e-5 && abs(wp.longitude - newLon) < 1e-5) {
                        wp.copy(label = resolved)
                    } else {
                        wp
                    }
                }
            }
        }
    }

    fun resolveLoopMergePrompt(completeLoop: Boolean) {
        val prompt = _pendingLoopMerge.value
        _pendingLoopMerge.value = null
        if (prompt == null) return
        val current = _plannedWaypoints.value.toMutableList()
        val idx = prompt.waypointIndex
        if (idx !in current.indices || current.isEmpty()) return
        val first = current.first()

        if (completeLoop) {
            current[idx] = current[idx].copy(
                label = "${first.label.substringBefore(" (")} (Loop Finish)",
                latitude = first.latitude,
                longitude = first.longitude,
                elevationFeet = first.elevationFeet,
                hasNearbyCamera = first.hasNearbyCamera,
                overlapsStart = true
            )
            _isLoopCompleted.value = true
            _plannedWaypoints.value = current
            recalculateActiveRoute()
        } else {
            val fallback = "${first.label.substringBefore(" (")} (Overlap Pass)"
            current[idx] = current[idx].copy(
                label = fallback,
                latitude = prompt.droppedLat,
                longitude = prompt.droppedLon,
                overlapsStart = true,
                hasNearbyCamera = repository.hasCameraWithin5Miles(prompt.droppedLat, prompt.droppedLon)
            )
            _isLoopCompleted.value = false
            _plannedWaypoints.value = current
            recalculateActiveRoute()
        }
    }

    fun densifyPlannedRouteMidpoints() {
        val pts = _plannedWaypoints.value
        if (pts.size !in 2 until CyclingMath.MAX_WAYPOINTS || _isDensifying.value) return
        viewModelScope.launch {
            _isDensifying.value = true
            val expanded = repository.densifyMidpoints(pts, _routeGeometry.value)
            val addedCount = expanded.size - pts.size
            _plannedWaypoints.value = expanded
            val result = repository.calculateRouteForecast(
                rawPoints = expanded,
                avgSpeedMph = _riderSpeedMph.value,
                startHourOffset = _startHourOffset.value,
                fixedGeometry = importedGeometry
            )
            _plannedWaypoints.value = result.waypoints
            _routeGeometry.value = result.geometry
            _plannedElevationProfile.value = result.elevationProfile
            _plannedDistanceMiles.value = result.totalDistanceMiles
            _plannedDurationMinutes.value = result.estimatedMinutes
            _routeCameras.value = repository.fetchPublicCamerasAlongRoute(result.waypoints)
            _isDensifying.value = false
            if (addedCount > 0) {
                _importMessage.value = "Added $addedCount intermediate forecast points"
            }
        }
    }

    fun densifySavedRideMidpoints(rideId: String) {
        val target = _savedRides.value.firstOrNull { it.id == rideId } ?: return
        if (target.waypoints.size !in 2..19 || _isDensifying.value) return
        viewModelScope.launch {
            _isDensifying.value = true
            val expanded = repository.densifyMidpoints(target.waypoints, target.routeGeometry)
            val addedCount = expanded.size - target.waypoints.size
            val calc = repository.calculateRouteForecast(
                rawPoints = expanded,
                avgSpeedMph = target.averageSpeedMph,
                startHourOffset = hourOffsetForRide(target),
                fixedGeometry = if (target.importedRoute && target.routeGeometry.size >= 2) target.routeGeometry else null
            )
            val updatedRide = target.copy(
                waypoints = calc.waypoints,
                routeGeometry = calc.geometry,
                elevationProfile = calc.elevationProfile,
                totalDistanceMiles = if (calc.totalDistanceMiles > 0.05) calc.totalDistanceMiles else target.totalDistanceMiles,
                estimatedMinutes = if (calc.estimatedMinutes > 0) calc.estimatedMinutes else target.estimatedMinutes
            )
            val updatedList = _savedRides.value.map { if (it.id == rideId) updatedRide else it }
            _savedRides.value = updatedList
            prefs.saveRides(updatedList)
            if (_activeSummaryRideId.value == rideId) {
                _summaryRouteCameras.value = repository.fetchPublicCamerasAlongRoute(updatedRide.waypoints)
            }
            _isDensifying.value = false
            if (addedCount > 0) {
                _importMessage.value = "Added $addedCount intermediate points and updated forecast"
            }
        }
    }

    fun searchWaypointAddress(query: String) {
        viewModelScope.launch {
            if (query.trim().length < 2) {
                _waypointSearchResults.value = emptyList()
                return@launch
            }
            _waypointSearchResults.value = repository.searchLocations(query)
        }
    }

    fun removeWaypointAt(index: Int) {
        val current = _plannedWaypoints.value.toMutableList()
        if (index !in current.indices) return
        importedGeometry = null
        importedRouteName = null
        current.removeAt(index)
        _isLoopCompleted.value = false
        _plannedWaypoints.value = current.mapIndexed { idx, wp -> wp.copy(index = idx) }
        recalculateActiveRoute()
    }

    fun clearAllWaypoints() {
        importedGeometry = null
        importedRouteName = null
        _editingSavedRideId.value = null
        _isLoopCompleted.value = false
        _showCamerasOnMap.value = false
        _startHourOffset.value = 0
        _customDateLabel.value = null
        _departureMillis.value = System.currentTimeMillis()
        _plannedWaypoints.value = emptyList()
        _routeGeometry.value = emptyList()
        _plannedElevationProfile.value = emptyList()
        _plannedDistanceMiles.value = 0.0
        _plannedDurationMinutes.value = 0
        _routeCameras.value = emptyList()
    }

    fun reverseWaypoints() {
        importedGeometry = importedGeometry?.reversed()
        val src = _plannedWaypoints.value.reversed()
        val reversed = src.mapIndexed { idx, wp ->
            wp.copy(
                index = idx,
                breakMinutes = if (idx == src.lastIndex) 0 else wp.breakMinutes
            )
        }
        _plannedWaypoints.value = reversed
        recalculateActiveRoute()
    }

    fun setPlannedWaypointBreak(waypointIndex: Int, breakMinutes: Int) {
        val current = _plannedWaypoints.value
        if (waypointIndex !in current.indices) return
        val cleanBreak = breakMinutes.coerceIn(0, 8 * 60)
        val updated = current.mapIndexed { idx, wp ->
            if (idx == waypointIndex) wp.copy(breakMinutes = cleanBreak) else wp
        }
        _plannedWaypoints.value = CyclingMath.applyWaypointTiming(
            waypoints = updated,
            avgSpeedMph = _riderSpeedMph.value,
            totalDistanceMiles = _plannedDistanceMiles.value
        )
        recalculateActiveRoute()
    }

    fun clearPlannedBreaks() {
        val current = _plannedWaypoints.value
        if (current.none { it.breakMinutes > 0 }) return
        val cleared = current.map { it.copy(breakMinutes = 0) }
        _plannedWaypoints.value = CyclingMath.applyWaypointTiming(
            waypoints = cleared,
            avgSpeedMph = _riderSpeedMph.value,
            totalDistanceMiles = _plannedDistanceMiles.value
        )
        recalculateActiveRoute()
    }

    fun setSavedRideWaypointBreak(rideId: String, waypointIndex: Int, breakMinutes: Int) {
        val target = _savedRides.value.firstOrNull { it.id == rideId } ?: return
        if (waypointIndex !in target.waypoints.indices) return
        val cleanBreak = breakMinutes.coerceIn(0, 8 * 60)
        val rawUpdated = target.waypoints.mapIndexed { idx, wp ->
            if (idx == waypointIndex) wp.copy(breakMinutes = cleanBreak) else wp
        }
        val timedWaypoints = CyclingMath.applyWaypointTiming(
            waypoints = rawUpdated,
            avgSpeedMph = target.averageSpeedMph,
            totalDistanceMiles = target.totalDistanceMiles
        )
        val immediateRide = target.copy(
            waypoints = timedWaypoints,
            updatedAtMillis = System.currentTimeMillis()
        )
        val immediateList = _savedRides.value.map { if (it.id == rideId) immediateRide else it }
        _savedRides.value = immediateList
        prefs.saveRides(immediateList)

        refreshSingleSavedRideForecast(rideId)
    }

    fun clearSavedRideBreaks(rideId: String) {
        val target = _savedRides.value.firstOrNull { it.id == rideId } ?: return
        if (target.waypoints.none { it.breakMinutes > 0 }) return
        val rawCleared = target.waypoints.map { it.copy(breakMinutes = 0) }
        val timedWaypoints = CyclingMath.applyWaypointTiming(
            waypoints = rawCleared,
            avgSpeedMph = target.averageSpeedMph,
            totalDistanceMiles = target.totalDistanceMiles
        )
        val immediateRide = target.copy(
            waypoints = timedWaypoints,
            updatedAtMillis = System.currentTimeMillis()
        )
        val immediateList = _savedRides.value.map { if (it.id == rideId) immediateRide else it }
        _savedRides.value = immediateList
        prefs.saveRides(immediateList)

        refreshSingleSavedRideForecast(rideId)
    }

    fun setSavedRideDepartureOffset(rideId: String, offsetHours: Int) {
        val target = _savedRides.value.firstOrNull { it.id == rideId } ?: return
        val plannedMillis = if (offsetHours <= 0) {
            null
        } else {
            System.currentTimeMillis() + offsetHours * 3_600_000L
        }
        val updatedRide = target.copy(
            plannedDepartureMillis = plannedMillis,
            updatedAtMillis = System.currentTimeMillis()
        )
        val updatedList = _savedRides.value.map { if (it.id == rideId) updatedRide else it }
        _savedRides.value = updatedList
        prefs.saveRides(updatedList)
        refreshSingleSavedRideForecast(rideId)
    }

    fun setSavedRideCustomDeparture(rideId: String, epochDay: Long, hour: Int, minute: Int) {
        val target = _savedRides.value.firstOrNull { it.id == rideId } ?: return
        val targetZdt = LocalDate.ofEpochDay(epochDay).atTime(hour, minute).atZone(ZoneId.systemDefault())
        val minutes = Duration.between(ZonedDateTime.now(), targetZdt).toMinutes()
        if (minutes < 0) return
        val updatedRide = target.copy(
            plannedDepartureMillis = targetZdt.toInstant().toEpochMilli(),
            updatedAtMillis = System.currentTimeMillis()
        )
        val updatedList = _savedRides.value.map { if (it.id == rideId) updatedRide else it }
        _savedRides.value = updatedList
        prefs.saveRides(updatedList)
        refreshSingleSavedRideForecast(rideId)
    }

    private fun hourOffsetForRide(ride: SavedRide, nowMillis: Long = System.currentTimeMillis()): Int {
        val start = ride.effectiveStartMillis(nowMillis)
        val diffMin = ((start - nowMillis) / 60_000L).coerceAtLeast(0L)
        return ((diffMin + 30L) / 60L).toInt().coerceIn(0, 16 * 24 - 1)
    }

    private fun refreshSingleSavedRideForecast(rideId: String) {
        val rideSnapshot = _savedRides.value.firstOrNull { it.id == rideId } ?: return
        viewModelScope.launch {
            _isRefreshingRides.value = true
            val calc = repository.calculateRouteForecast(
                rawPoints = rideSnapshot.waypoints,
                avgSpeedMph = rideSnapshot.averageSpeedMph,
                startHourOffset = hourOffsetForRide(rideSnapshot),
                fixedGeometry = if (rideSnapshot.importedRoute && rideSnapshot.routeGeometry.size >= 2) {
                    rideSnapshot.routeGeometry
                } else {
                    null
                }
            )
            val refreshedList = _savedRides.value.map { current ->
                if (current.id == rideId) {
                    current.copy(
                        waypoints = calc.waypoints,
                        routeGeometry = calc.geometry,
                        elevationProfile = calc.elevationProfile,
                        totalDistanceMiles = if (calc.totalDistanceMiles > 0.05) calc.totalDistanceMiles else current.totalDistanceMiles,
                        estimatedMinutes = if (calc.estimatedMinutes > 0) calc.estimatedMinutes else current.estimatedMinutes,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else {
                    current
                }
            }
            _savedRides.value = refreshedList
            prefs.saveRides(refreshedList)
            _isRefreshingRides.value = false
        }
    }

    fun setRiderSpeed(mph: Double) {
        _riderSpeedMph.value = mph
        recalculateActiveRoute()
    }

    fun setStartHourOffset(offsetHours: Int) {
        _customDateLabel.value = null
        _startHourOffset.value = offsetHours
        _departureMillis.value = System.currentTimeMillis() + offsetHours * 3_600_000L
        recalculateActiveRoute()
    }

    fun setCustomDeparture(epochDay: Long, hour: Int, minute: Int) {
        val target = LocalDate.ofEpochDay(epochDay).atTime(hour, minute).atZone(ZoneId.systemDefault())
        val minutes = Duration.between(ZonedDateTime.now(), target).toMinutes()
        if (minutes < 0) return
        val offset = ((minutes + 30) / 60).toInt().coerceIn(0, 16 * 24 - 1)
        _startHourOffset.value = offset
        _departureMillis.value = target.toInstant().toEpochMilli()
        _customDateLabel.value = DateTimeFormatter.ofPattern("EEE MMM d, h:mm a", Locale.US).format(target)
        recalculateActiveRoute()
    }

    fun toggleShowCamerasOnMap() {
        _showCamerasOnMap.value = !_showCamerasOnMap.value
    }

    fun suggestedRideName(): String {
        importedRouteName?.takeIf { it.isNotBlank() }?.let { return it }
        val editing = _editingSavedRideId.value?.let { id -> _savedRides.value.firstOrNull { it.id == id } }
        if (editing != null) return editing.name
        val pts = _plannedWaypoints.value
        if (pts.isEmpty()) return ""
        val startShort = pts.first().label.substringBefore(" (").substringBefore(" •")
        val endShort = pts.last().label.substringBefore(" (").substringBefore(" •")
        return if (pts.size == 1 || _isLoopCompleted.value || startShort.equals(endShort, ignoreCase = true)) {
            "$startShort Loop"
        } else {
            "$startShort to $endShort"
        }
    }

    fun requestSavePlannedRide(customName: String) {
        val pts = _plannedWaypoints.value
        if (pts.size < 2) return
        val rideName = customName.trim().ifBlank { suggestedRideName().ifBlank { "Planned Cycling Ride" } }

        val editingMatch = _editingSavedRideId.value?.let { id ->
            _savedRides.value.firstOrNull { it.id == id }
        } ?: _savedRides.value.firstOrNull { it.name.equals(rideName, ignoreCase = true) }

        if (editingMatch != null) {
            _pendingSaveConflict.value = PendingSaveConflictPrompt(
                existingRide = editingMatch,
                proposedName = rideName
            )
        } else {
            commitSavedRide(
                targetIdToUpdate = null,
                rideName = rideName
            )
        }
    }

    fun resolveSaveConflict(updateExisting: Boolean) {
        val conflict = _pendingSaveConflict.value ?: return
        _pendingSaveConflict.value = null
        if (updateExisting) {
            commitSavedRide(
                targetIdToUpdate = conflict.existingRide.id,
                rideName = conflict.proposedName
            )
        } else {
            val baseName = conflict.proposedName
            val existingNames = _savedRides.value.map { it.name.lowercase(Locale.US) }.toSet()
            var versionNum = 2
            var candidate = if (baseName.lowercase(Locale.US) in existingNames) {
                "$baseName (v2)"
            } else {
                baseName
            }
            while (candidate.lowercase(Locale.US) in existingNames) {
                versionNum++
                candidate = "$baseName (v$versionNum)"
            }
            commitSavedRide(
                targetIdToUpdate = null,
                rideName = candidate
            )
        }
    }

    fun dismissSaveConflict() {
        _pendingSaveConflict.value = null
    }

    fun startNewBlankRide() {
        clearAllWaypoints()
        _requestedTab.value = 0
    }

    private fun commitSavedRide(
        targetIdToUpdate: String?,
        rideName: String
    ) {
        val pts = _plannedWaypoints.value
        if (pts.size < 2) return
        val geomSnapshot = _routeGeometry.value
        val elevProfileSnapshot = _plannedElevationProfile.value
        val distSnapshot = _plannedDistanceMiles.value
        val durSnapshot = _plannedDurationMinutes.value
        val speedSnapshot = _riderSpeedMph.value
        val startOffsetSnapshot = _startHourOffset.value
        val plannedDepartureSnapshot = if (_startHourOffset.value > 0 || _customDateLabel.value != null) {
            _departureMillis.value
        } else {
            null
        }
        val fixedGeometrySnapshot = importedGeometry
        val isImportedSnapshot = importedGeometry != null
        val isLoopSnapshot = _isLoopCompleted.value

        val startLabel = pts.first().label.substringBefore(" (")
        val finishLabel = pts.last().label.substringBefore(" (")
        val subtitle = if (isLoopSnapshot || startLabel.equals(finishLabel, ignoreCase = true)) {
            "$startLabel Loop (${pts.size} points)"
        } else {
            "$startLabel -> $finishLabel (${pts.size} points)"
        }

        val savedId = targetIdToUpdate ?: "ride_${UUID.randomUUID().toString().take(8)}"
        val existing = _savedRides.value.firstOrNull { it.id == targetIdToUpdate }
        val saveTimestamp = System.currentTimeMillis()

        val rideToSave = SavedRide(
            id = savedId,
            name = rideName,
            closestPlaceName = subtitle,
            region = subtitle,
            totalDistanceMiles = distSnapshot,
            estimatedMinutes = durSnapshot,
            averageSpeedMph = speedSnapshot,
            waypoints = pts,
            routeGeometry = geomSnapshot,
            elevationProfile = elevProfileSnapshot,
            plannedDepartureMillis = plannedDepartureSnapshot,
            importedRoute = isImportedSnapshot,
            isDemo = existing?.isDemo ?: false,
            isLoopCompleted = isLoopSnapshot,
            createdAtMillis = existing?.createdAtMillis ?: saveTimestamp,
            updatedAtMillis = saveTimestamp
        )

        val updatedList = if (targetIdToUpdate != null && existing != null) {
            _savedRides.value.map { if (it.id == targetIdToUpdate) rideToSave else it }
        } else {
            listOf(rideToSave) + _savedRides.value
        }

        _savedRides.value = updatedList
        prefs.saveRides(updatedList)

        // Reset Plan a Ride to blank and transition straight into Full Ride Summary
        clearAllWaypoints()
        openSavedRideSummary(savedId)
        _requestedTab.value = 1

        // Always recalculate fresh geometry, terrain elevation samples, and arrival weather on save/edit
        // so the elevation graph re-renders cleanly with up-to-date elevation and forecast data
        viewModelScope.launch {
            _isRefreshingRides.value = true
            val freshCalc = repository.calculateRouteForecast(
                rawPoints = pts,
                avgSpeedMph = speedSnapshot,
                startHourOffset = startOffsetSnapshot,
                fixedGeometry = fixedGeometrySnapshot
            )
            val refreshedTimestamp = System.currentTimeMillis()
            val refreshedList = _savedRides.value.map { current ->
                if (current.id == savedId) {
                    current.copy(
                        waypoints = freshCalc.waypoints,
                        routeGeometry = freshCalc.geometry,
                        elevationProfile = freshCalc.elevationProfile,
                        totalDistanceMiles = if (freshCalc.totalDistanceMiles > 0.05) freshCalc.totalDistanceMiles else current.totalDistanceMiles,
                        estimatedMinutes = if (freshCalc.estimatedMinutes > 0) freshCalc.estimatedMinutes else current.estimatedMinutes,
                        updatedAtMillis = refreshedTimestamp
                    )
                } else {
                    current
                }
            }
            _savedRides.value = refreshedList
            prefs.saveRides(refreshedList)
            if (_activeSummaryRideId.value == savedId) {
                _summaryRouteCameras.value = repository.fetchPublicCamerasAlongRoute(freshCalc.waypoints)
            }
            _isRefreshingRides.value = false
        }
    }

    fun loadSavedRideIntoPlanner(ride: SavedRide) {
        importedGeometry = if (ride.importedRoute && ride.routeGeometry.size >= 2) ride.routeGeometry else null
        importedRouteName = if (ride.importedRoute) ride.name else null
        _editingSavedRideId.value = ride.id
        _isLoopCompleted.value = ride.isLoopCompleted
        _showCamerasOnMap.value = false
        _plannedWaypoints.value = ride.waypoints
        _routeGeometry.value = ride.routeGeometry
        _plannedElevationProfile.value = ride.elevationProfile
        _plannedDistanceMiles.value = ride.totalDistanceMiles
        _plannedDurationMinutes.value = ride.estimatedMinutes
        _riderSpeedMph.value = ride.averageSpeedMph
        val now = System.currentTimeMillis()
        val plannedDep = ride.plannedDepartureMillis
        if (plannedDep != null && plannedDep > now) {
            val diffMin = ((plannedDep - now) / 60_000L).coerceAtLeast(0L)
            _startHourOffset.value = ((diffMin + 30L) / 60L).toInt().coerceIn(0, 16 * 24 - 1)
            _departureMillis.value = plannedDep
            val zdt = Instant.ofEpochMilli(plannedDep).atZone(ZoneId.systemDefault())
            _customDateLabel.value = DateTimeFormatter.ofPattern("EEE MMM d, h:mm a", Locale.US).format(zdt)
        } else {
            _startHourOffset.value = 0
            _customDateLabel.value = null
            _departureMillis.value = now
        }
        _requestedTab.value = 0
        recalculateActiveRoute()
    }

    fun cancelEditingRide() {
        val returnToRideId = _editingSavedRideId.value
        clearAllWaypoints()
        _activeSummaryRideId.value = returnToRideId
        _requestedTab.value = 1
    }

    fun deleteSavedRide(rideId: String) {
        val current = _savedRides.value
        val updated = current.filterNot { it.id == rideId }
        _savedRides.value = updated
        prefs.saveRides(updated)
        if (_activeSummaryRideId.value == rideId) {
            _activeSummaryRideId.value = null
        }
        if (_editingSavedRideId.value == rideId) {
            _editingSavedRideId.value = null
        }
    }

    fun refreshSavedRidesWeather() {
        viewModelScope.launch {
            _isRefreshingRides.value = true
            val currentRides = _savedRides.value
            val nowMillis = System.currentTimeMillis()
            val updatedRides = currentRides.map { ride ->
                val calc = repository.calculateRouteForecast(
                    rawPoints = ride.waypoints,
                    avgSpeedMph = ride.averageSpeedMph,
                    startHourOffset = hourOffsetForRide(ride, nowMillis),
                    fixedGeometry = if (ride.importedRoute && ride.routeGeometry.size >= 2) ride.routeGeometry else null
                )
                ride.copy(
                    waypoints = calc.waypoints,
                    routeGeometry = calc.geometry,
                    elevationProfile = calc.elevationProfile,
                    totalDistanceMiles = if (calc.totalDistanceMiles > 0.1) calc.totalDistanceMiles else ride.totalDistanceMiles,
                    estimatedMinutes = if (calc.estimatedMinutes > 0) calc.estimatedMinutes else ride.estimatedMinutes,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            _savedRides.value = updatedRides
            prefs.saveRides(updatedRides)
            _activeSummaryRideId.value?.let { activeId ->
                updatedRides.firstOrNull { it.id == activeId }?.let { activeRide ->
                    _summaryRouteCameras.value = repository.fetchPublicCamerasAlongRoute(activeRide.waypoints)
                }
            }
            _isRefreshingRides.value = false
        }
    }

    fun loadModalCamerasNear(lat: Double, lon: Double) {
        viewModelScope.launch {
            _modalCameras.value = repository.fetchPublicCamerasNear(
                lat = lat,
                lon = lon,
                maxDistanceMiles = CyclingMath.CAMERA_PROXIMITY_LIMIT_MILES
            )
        }
    }

    fun loadModalCamerasForRoute(waypoints: List<RouteWaypoint>) {
        viewModelScope.launch {
            _modalCameras.value = repository.fetchPublicCamerasAlongRoute(
                waypoints = waypoints,
                maxDistanceMiles = CyclingMath.CAMERA_PROXIMITY_LIMIT_MILES
            )
        }
    }

    // ========================================================================
    // SETTINGS MUTATORS
    // ========================================================================
    fun updateDisplayMode(mode: DisplayMode) {
        prefs.displayMode = mode
        _displayMode.value = mode
    }

    fun cycleDisplayMode() {
        updateDisplayMode(_displayMode.value.next())
    }

    fun updateMappingOption(option: MappingOption) {
        prefs.mappingOption = option
        _mappingOption.value = option
    }

    fun updateMapStyleOption(style: MapStyleOption) {
        prefs.mapStyleOption = style
        _mapStyleOption.value = style
    }

    fun updateWeatherApiOption(option: WeatherApiOption) {
        prefs.weatherApiOption = option
        _weatherApiOption.value = option
        recalculateActiveRoute()
        refreshSavedRidesWeather()
    }

    fun updateCameraFeedOption(option: CameraFeedOption) {
        prefs.cameraFeedOption = option
        _cameraFeedOption.value = option
    }

    fun updateTempUnit(unit: TempUnit) {
        val next = _unitPreferences.value.copy(tempUnit = unit)
        prefs.unitPreferences = next
        _unitPreferences.value = next
    }

    fun updateSpeedUnit(unit: SpeedUnit) {
        val next = _unitPreferences.value.copy(speedUnit = unit)
        prefs.unitPreferences = next
        _unitPreferences.value = next
    }

    fun updateDistanceUnit(unit: DistanceUnit) {
        val next = _unitPreferences.value.copy(distanceUnit = unit)
        prefs.unitPreferences = next
        _unitPreferences.value = next
    }

    fun updateElevationUnit(unit: ElevationUnit) {
        val next = _unitPreferences.value.copy(elevationUnit = unit)
        prefs.unitPreferences = next
        _unitPreferences.value = next
    }

    fun updateConfirmWaypointDelete(confirm: Boolean) {
        prefs.confirmRouteDeletes = confirm
        _confirmWaypointDelete.value = confirm
    }

    fun updateSavedRidePointLayout(layout: SavedRidePointLayout) {
        prefs.savedRidePointLayout = layout
        _savedRidePointLayout.value = layout
    }

    fun updateApiKeys(weatherKey: String, owmKey: String, windyKey: String) {
        prefs.weatherApiKey = weatherKey
        prefs.openWeatherMapKey = owmKey
        prefs.windyApiKey = windyKey
        _weatherApiKey.value = weatherKey
        _openWeatherMapKey.value = owmKey
        _windyApiKey.value = windyKey
        recalculateActiveRoute()
        refreshSavedRidesWeather()
    }

    fun clearImportMessage() {
        _importMessage.value = null
    }

    fun clearRequestedTab() {
        _requestedTab.value = null
    }

    fun importRoute(route: ImportedRoute) {
        importedGeometry = route.geometry
        importedRouteName = route.name
        _editingSavedRideId.value = null
        _isLoopCompleted.value = false
        _showCamerasOnMap.value = false
        _plannedWaypoints.value = route.waypoints
        _importMessage.value = "Imported \"${route.name}\" (${route.waypoints.size} points)"
        _requestedTab.value = 0
        recalculateActiveRoute()
    }

    fun importGpx(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val stream = getApplication<Application>().contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("Unable to open GPX file")
                val parsed = stream.use { GpxParser.parse(it) }
                val fallbackName = uri.lastPathSegment
                    ?.substringAfterLast('/')
                    ?.substringBeforeLast('.')
                val route = TrackToRoute.build(parsed.points, parsed.name ?: fallbackName)
                withContext(Dispatchers.Main) {
                    importRoute(route)
                }
            } catch (_: Exception) {
                _importMessage.value = "Could not read that GPX file"
            }
        }
    }

    fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                val data = intent.data ?: return
                if (data.scheme == "velocast" && data.host == "localhost") {
                    val error = data.getQueryParameter("error")
                    if (!error.isNullOrBlank()) {
                        _importMessage.value = "Strava authorization cancelled"
                        return
                    }
                    val code = data.getQueryParameter("code")
                    if (!code.isNullOrBlank()) {
                        exchangeStravaCode(code)
                    }
                } else {
                    importGpx(data)
                }
            }

            Intent.ACTION_SEND -> {
                val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                if (uri != null) {
                    importGpx(uri)
                }
            }
        }
    }

    fun startStravaConnect(context: Context, clientId: String, clientSecret: String) {
        val cleanId = clientId.trim()
        val cleanSecret = clientSecret.trim()
        prefs.stravaClientId = cleanId
        prefs.stravaClientSecret = cleanSecret
        _stravaClientId.value = cleanId
        _stravaClientSecret.value = cleanSecret

        if (cleanId.isEmpty() || cleanSecret.isEmpty()) {
            _importMessage.value = "Enter your Strava Client ID and Client Secret first"
            return
        }
        try {
            val authIntent = Intent(Intent.ACTION_VIEW, Uri.parse(StravaClient.authorizeUrl(cleanId))).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(authIntent)
        } catch (_: Exception) {
            _importMessage.value = "Could not open browser for Strava sign-in"
        }
    }

    fun disconnectStrava() {
        prefs.clearStravaAuth()
        _stravaConnected.value = false
        _stravaAthleteName.value = ""
        _stravaRoutes.value = emptyList()
        _importMessage.value = "Disconnected from Strava"
    }

    private fun exchangeStravaCode(code: String) {
        val clientId = prefs.stravaClientId
        val clientSecret = prefs.stravaClientSecret
        if (clientId.isBlank() || clientSecret.isBlank()) {
            _importMessage.value = "Save your Strava Client ID and Secret in Options first"
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val tokens = StravaClient.exchangeCode(clientId, clientSecret, code)
                saveStravaTokens(tokens)
                _importMessage.value = "Connected to Strava as ${tokens.athleteName}"
            } catch (_: Exception) {
                _importMessage.value = "Strava connection failed"
            }
        }
    }

    private fun saveStravaTokens(tokens: StravaAuthTokens) {
        prefs.stravaAccessToken = tokens.accessToken
        prefs.stravaRefreshToken = tokens.refreshToken
        prefs.stravaExpiresAt = tokens.expiresAt
        prefs.stravaAthleteId = tokens.athleteId
        prefs.stravaAthleteName = tokens.athleteName
        _stravaConnected.value = true
        _stravaAthleteName.value = tokens.athleteName
    }

    private fun ensureValidStravaToken(): String {
        val nowSeconds = System.currentTimeMillis() / 1000L
        val currentToken = prefs.stravaAccessToken
        val refresh = prefs.stravaRefreshToken
        if (currentToken.isNotBlank() && prefs.stravaExpiresAt - nowSeconds >= 300L) {
            return currentToken
        }
        val refreshed = StravaClient.refreshToken(
            clientId = prefs.stravaClientId,
            clientSecret = prefs.stravaClientSecret,
            refreshToken = refresh,
            fallbackAthleteId = prefs.stravaAthleteId,
            fallbackAthleteName = prefs.stravaAthleteName
        )
        saveStravaTokens(refreshed)
        return refreshed.accessToken
    }

    fun loadStravaRoutes() {
        if (!_stravaConnected.value) return
        viewModelScope.launch(Dispatchers.IO) {
            _isLoadingStravaRoutes.value = true
            try {
                val token = ensureValidStravaToken()
                val routes = StravaClient.listRoutes(prefs.stravaAthleteId, token)
                _stravaRoutes.value = routes
            } catch (_: Exception) {
                _importMessage.value = "Could not load Strava routes"
            } finally {
                _isLoadingStravaRoutes.value = false
            }
        }
    }

    fun importStravaRoute(route: StravaRouteSummary) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val token = ensureValidStravaToken()
                val polyline = StravaClient.routePolyline(route.id, token)
                    .ifBlank { route.summaryPolyline }
                val points = PolylineCodec.decode(polyline)
                val imported = TrackToRoute.build(points, route.name)
                withContext(Dispatchers.Main) {
                    importRoute(imported)
                }
            } catch (_: Exception) {
                _importMessage.value = "Could not import Strava route"
            }
        }
    }
}
