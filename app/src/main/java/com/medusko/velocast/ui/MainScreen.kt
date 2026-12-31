package com.medusko.velocast.ui

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.medusko.velocast.R
import com.medusko.velocast.data.GeocodedLocation
import com.medusko.velocast.data.StravaRouteSummary
import com.medusko.velocast.model.*
import com.medusko.velocast.model.DisplayMode
import com.medusko.velocast.ui.components.*
import com.medusko.velocast.ui.theme.*
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun MainScreen(
    viewModel: VelocastViewModel,
    feelsLikePalette: FeelsLikePalette? = null
) {
    val context = LocalContext.current

    val displayMode by viewModel.displayMode.collectAsState()
    val mappingOption by viewModel.mappingOption.collectAsState()
    val mapStyleOption by viewModel.mapStyleOption.collectAsState()
    val weatherApiOption by viewModel.weatherApiOption.collectAsState()
    val cameraFeedOption by viewModel.cameraFeedOption.collectAsState()
    val units by viewModel.unitPreferences.collectAsState()
    val confirmWaypointDelete by viewModel.confirmWaypointDelete.collectAsState()
    val savedRidePointLayout by viewModel.savedRidePointLayout.collectAsState()

    val userGpsLatLon by viewModel.userGpsLatLon.collectAsState()
    val plannedWaypoints by viewModel.plannedWaypoints.collectAsState()
    val routeGeometry by viewModel.routeGeometry.collectAsState()
    val plannedElevationProfile by viewModel.plannedElevationProfile.collectAsState()
    val plannedDistanceMiles by viewModel.plannedDistanceMiles.collectAsState()
    val plannedDurationMinutes by viewModel.plannedDurationMinutes.collectAsState()
    val riderSpeedMph by viewModel.riderSpeedMph.collectAsState()
    val startHourOffset by viewModel.startHourOffset.collectAsState()
    val customDateLabel by viewModel.customDateLabel.collectAsState()
    val departureMillis by viewModel.departureMillis.collectAsState()
    val showCamerasOnMap by viewModel.showCamerasOnMap.collectAsState()
    val isCalculatingRoute by viewModel.isCalculatingRoute.collectAsState()
    val isDensifying by viewModel.isDensifying.collectAsState()
    val waypointSearchResults by viewModel.waypointSearchResults.collectAsState()
    val isLoopCompleted by viewModel.isLoopCompleted.collectAsState()
    val editingSavedRideId by viewModel.editingSavedRideId.collectAsState()

    val pendingLoopMerge by viewModel.pendingLoopMerge.collectAsState()
    val pendingPostLoopAdd by viewModel.pendingPostLoopAdd.collectAsState()
    val pendingSaveConflict by viewModel.pendingSaveConflict.collectAsState()

    val routeCameras by viewModel.routeCameras.collectAsState()
    val summaryRouteCameras by viewModel.summaryRouteCameras.collectAsState()
    val modalCameras by viewModel.modalCameras.collectAsState()

    val savedRides by viewModel.savedRides.collectAsState()
    val activeSummaryRideId by viewModel.activeSummaryRideId.collectAsState()
    val isRefreshingRides by viewModel.isRefreshingRides.collectAsState()

    val weatherApiKey by viewModel.weatherApiKey.collectAsState()
    val openWeatherMapKey by viewModel.openWeatherMapKey.collectAsState()
    val windyApiKey by viewModel.windyApiKey.collectAsState()

    val importMessage by viewModel.importMessage.collectAsState()
    val requestedTab by viewModel.requestedTab.collectAsState()
    val stravaClientId by viewModel.stravaClientId.collectAsState()
    val stravaClientSecret by viewModel.stravaClientSecret.collectAsState()
    val stravaConnected by viewModel.stravaConnected.collectAsState()
    val stravaAthleteName by viewModel.stravaAthleteName.collectAsState()
    val stravaRoutes by viewModel.stravaRoutes.collectAsState()
    val isLoadingStravaRoutes by viewModel.isLoadingStravaRoutes.collectAsState()

    // Screen 0 = Plan a Ride, Screen 1 = Saved Routes (default on app open), Screen 2 = Options
    var selectedTab by remember { mutableIntStateOf(1) }
    var previousNonOptionsTab by remember { mutableIntStateOf(1) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showStravaRoutesDialog by remember { mutableStateOf(false) }
    var showDisplayModeMenu by remember { mutableStateOf(false) }
    var fullScreenMapRideId by remember { mutableStateOf<String?>(null) }
    var activeBreakRequest by remember { mutableStateOf<BreakModalRequest?>(null) }
    var startTimeModalRideId by remember { mutableStateOf<String?>(null) }

    val nowMillis by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(30_000L)
            value = System.currentTimeMillis()
        }
    }

    LaunchedEffect(selectedTab, activeSummaryRideId) {
        if (selectedTab != 1 || activeSummaryRideId == null) {
            fullScreenMapRideId = null
        }
    }

    val gpxPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importGpx(uri)
            selectedTab = 0
        }
    }

    LaunchedEffect(importMessage) {
        val msg = importMessage
        if (msg != null) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearImportMessage()
        }
    }

    LaunchedEffect(requestedTab) {
        val tab = requestedTab
        if (tab != null) {
            selectedTab = tab
            if (tab != 2) {
                previousNonOptionsTab = tab
            }
            viewModel.clearRequestedTab()
        }
    }

    // Camera dialog state
    var activeCameraDialogTitle by remember { mutableStateOf<String?>(null) }
    var activeCameraDialogWeather by remember { mutableStateOf<WeatherSnapshot?>(null) }
    var activeCameraInitialSelection by remember { mutableStateOf<PublicCameraFeed?>(null) }

    var pendingGpsAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(granted)
        if (granted) {
            pendingGpsAction?.invoke()
        }
        pendingGpsAction = null
    }

    // Ask user for location upon first boot so Plan a Ride centers on their area
    LaunchedEffect(Unit) {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            viewModel.onLocationPermissionResult(true)
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val editingRideName = remember(editingSavedRideId, savedRides) {
        editingSavedRideId?.let { id -> savedRides.firstOrNull { it.id == id }?.name }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (feelsLikePalette != null) {
            FeelsLikeBlurredBackdrop(palette = feelsLikePalette)
        }

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(
                        alpha = if (feelsLikePalette != null) 0.84f else 0.96f
                    ),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.statusBarsPadding()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_app_gold),
                                    contentDescription = "Velocast Icon",
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Text(
                                    text = "Velocast",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        viewModel.recalculateActiveRoute()
                                        viewModel.refreshSavedRidesWeather()
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Refresh Forecast",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { showAboutDialog = true },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = "About Velocast",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                // Display Mode Switcher (single icon-only button, no text label)
                                Box {
                                    IconButton(
                                        onClick = { showDisplayModeMenu = true },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = displayModeIcon(displayMode),
                                            contentDescription = "Display Mode (${displayMode.label})",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = showDisplayModeMenu,
                                        onDismissRequest = { showDisplayModeMenu = false }
                                    ) {
                                        DisplayMode.entries.forEach { mode ->
                                            val isSelected = mode == displayMode
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(
                                                            text = mode.label,
                                                            fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                                                            fontSize = 12.5.sp,
                                                            color = if (isSelected) MaterialTheme.colorScheme.primary
                                                            else MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Text(
                                                            text = mode.description,
                                                            fontSize = 10.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = displayModeIcon(mode),
                                                        contentDescription = null,
                                                        tint = if (isSelected) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                },
                                                trailingIcon = if (isSelected) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                } else null,
                                                onClick = {
                                                    viewModel.updateDisplayMode(mode)
                                                    showDisplayModeMenu = false
                                                }
                                            )
                                        }
                                    }
                                }

                                // Options Gear Button (after display modes)
                                IconButton(
                                    onClick = {
                                        if (selectedTab == 2) {
                                            selectedTab = previousNonOptionsTab
                                        } else {
                                            previousNonOptionsTab = selectedTab
                                            selectedTab = 2
                                        }
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Options",
                                        tint = if (selectedTab == 2) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            ) {
                when (selectedTab) {
                    0 -> PlanARideTab(
                        mappingOption = mappingOption,
                        mapStyleOption = mapStyleOption,
                        userGpsLatLon = userGpsLatLon,
                        waypoints = plannedWaypoints,
                        routeGeometry = routeGeometry,
                        elevationProfile = plannedElevationProfile,
                        totalDistanceMiles = plannedDistanceMiles,
                        estimatedMinutes = plannedDurationMinutes,
                        riderSpeedMph = riderSpeedMph,
                        startHourOffset = startHourOffset,
                        customDateLabel = customDateLabel,
                        departureMillis = departureMillis,
                        nowMillis = nowMillis,
                        showCamerasOnMap = showCamerasOnMap,
                        confirmWaypointDelete = confirmWaypointDelete,
                        isCalculating = isCalculatingRoute,
                        isDensifying = isDensifying,
                        isLoopCompleted = isLoopCompleted,
                        editingRideName = editingRideName,
                        waypointSearchResults = waypointSearchResults,
                        units = units,
                        camerasNearRoute = routeCameras,
                        suggestedRideName = viewModel.suggestedRideName(),
                        stravaConnected = stravaConnected,
                        pendingLoopMerge = pendingLoopMerge,
                        pendingPostLoopAdd = pendingPostLoopAdd,
                        pendingSaveConflict = pendingSaveConflict,
                        onPickGpxFile = {
                            gpxPickerLauncher.launch(
                                arrayOf(
                                    "application/gpx+xml",
                                    "application/xml",
                                    "text/xml",
                                    "application/octet-stream",
                                    "*/*"
                                )
                            )
                        },
                        onOpenStravaRoutes = {
                            viewModel.loadStravaRoutes()
                            showStravaRoutesDialog = true
                        },
                        onMapStyleSelected = viewModel::updateMapStyleOption,
                        onMapTapAddWaypoint = viewModel::addWaypointFromMapTap,
                        onWaypointDragged = viewModel::onWaypointDragged,
                        onUseFirstPointAsLast = viewModel::completeLoopWithFirstPointAsLast,
                        onResolveLoopMerge = viewModel::resolveLoopMergePrompt,
                        onResolvePostLoopAdd = viewModel::resolvePostLoopAddPrompt,
                        onResolveSaveConflict = viewModel::resolveSaveConflict,
                        onDismissSaveConflict = viewModel::dismissSaveConflict,
                        onSearchWaypoint = viewModel::searchWaypointAddress,
                        onSelectGeocodedWaypoint = viewModel::addWaypointFromGeocoded,
                        onPickGpsWaypoint = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                viewModel.pickLocalDestinationForRouteFromGps()
                            } else {
                                pendingGpsAction = { viewModel.pickLocalDestinationForRouteFromGps() }
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        onRemoveWaypointAt = viewModel::removeWaypointAt,
                        onClearWaypoints = viewModel::clearAllWaypoints,
                        onCancelEdit = viewModel::cancelEditingRide,
                        onBackToSavedRoutes = { selectedTab = 1 },
                        onReverseWaypoints = viewModel::reverseWaypoints,
                        onDensifyMidpoints = viewModel::densifyPlannedRouteMidpoints,
                        onToggleMapCameras = viewModel::toggleShowCamerasOnMap,
                        onSpeedSelected = viewModel::setRiderSpeed,
                        onHourOffsetSelected = viewModel::setStartHourOffset,
                        onCustomDepartureSelected = viewModel::setCustomDeparture,
                        onOpenBreakPicker = { initialWpIdx ->
                            activeBreakRequest = BreakModalRequest(
                                isSavedRide = false,
                                rideId = null,
                                initialWaypointIndex = initialWpIdx
                            )
                        },
                        onSaveRide = viewModel::requestSavePlannedRide,
                        onOpenCameraModal = { title, lat, lon, weather, initialCam ->
                            viewModel.loadModalCamerasNear(lat, lon)
                            activeCameraDialogTitle = title
                            activeCameraDialogWeather = weather
                            activeCameraInitialSelection = initialCam
                        }
                    )

                    1 -> SavedRidesTab(
                        savedRides = savedRides,
                        activeSummaryRideId = activeSummaryRideId,
                        mappingOption = mappingOption,
                        mapStyleOption = mapStyleOption,
                        summaryRouteCameras = summaryRouteCameras,
                        isRefreshing = isRefreshingRides,
                        isDensifying = isDensifying,
                        units = units,
                        pointLayout = savedRidePointLayout,
                        nowMillis = nowMillis,
                        onSelectRideSummary = viewModel::openSavedRideSummary,
                        onOpenFullScreenMap = { rideId -> fullScreenMapRideId = rideId },
                        onOpenBreakPickerForRide = { rideId, initialWpIdx ->
                            activeBreakRequest = BreakModalRequest(
                                isSavedRide = true,
                                rideId = rideId,
                                initialWaypointIndex = initialWpIdx
                            )
                        },
                        onOpenStartTimePickerForRide = { rideId ->
                            startTimeModalRideId = rideId
                        },
                        onStartPlanRide = {
                            viewModel.startNewBlankRide()
                            selectedTab = 0
                        },
                        onMapStyleSelected = viewModel::updateMapStyleOption,
                        onEditRideInPlanner = { ride ->
                            viewModel.loadSavedRideIntoPlanner(ride)
                            selectedTab = 0
                        },
                        onDensifySavedRide = viewModel::densifySavedRideMidpoints,
                        onOpenCamerasForRide = { ride ->
                            viewModel.loadModalCamerasForRoute(ride.waypoints)
                            activeCameraDialogTitle = ride.name
                            activeCameraDialogWeather = ride.waypoints.firstOrNull()?.weather
                            activeCameraInitialSelection = null
                        },
                        onOpenCameraForPoint = { title, lat, lon, weather, initialCam ->
                            viewModel.loadModalCamerasNear(lat, lon)
                            activeCameraDialogTitle = title
                            activeCameraDialogWeather = weather
                            activeCameraInitialSelection = initialCam
                        },
                        onDeleteRide = viewModel::deleteSavedRide
                    )

                    2 -> OptionsTab(
                        displayMode = displayMode,
                        mappingOption = mappingOption,
                        mapStyleOption = mapStyleOption,
                        weatherApiOption = weatherApiOption,
                        cameraFeedOption = cameraFeedOption,
                        units = units,
                        confirmWaypointDelete = confirmWaypointDelete,
                        savedRidePointLayout = savedRidePointLayout,
                        stravaClientId = stravaClientId,
                        stravaClientSecret = stravaClientSecret,
                        stravaConnected = stravaConnected,
                        stravaAthleteName = stravaAthleteName,
                        weatherApiKey = weatherApiKey,
                        openWeatherMapKey = openWeatherMapKey,
                        windyApiKey = windyApiKey,
                        onCloseOptions = { selectedTab = previousNonOptionsTab },
                        onDisplayModeSelected = viewModel::updateDisplayMode,
                        onMappingOptionSelected = viewModel::updateMappingOption,
                        onMapStyleSelected = viewModel::updateMapStyleOption,
                        onWeatherApiSelected = viewModel::updateWeatherApiOption,
                        onCameraFeedSelected = viewModel::updateCameraFeedOption,
                        onTempUnitSelected = viewModel::updateTempUnit,
                        onSpeedUnitSelected = viewModel::updateSpeedUnit,
                        onDistanceUnitSelected = viewModel::updateDistanceUnit,
                        onElevationUnitSelected = viewModel::updateElevationUnit,
                        onConfirmWaypointDeleteChanged = viewModel::updateConfirmWaypointDelete,
                        onSavedRidePointLayoutSelected = viewModel::updateSavedRidePointLayout,
                        onConnectStrava = { id, secret -> viewModel.startStravaConnect(context, id, secret) },
                        onDisconnectStrava = viewModel::disconnectStrava,
                        onSaveApiKeys = viewModel::updateApiKeys
                    )
                }
            }
        }

        val activeFullScreenRide = remember(fullScreenMapRideId, savedRides) {
            fullScreenMapRideId?.let { id -> savedRides.firstOrNull { it.id == id } }
        }
        if (activeFullScreenRide != null) {
            FullScreenSavedRideMapOverlay(
                ride = activeFullScreenRide,
                mappingOption = mappingOption,
                mapStyleOption = mapStyleOption,
                routeCameras = summaryRouteCameras,
                units = units,
                nowMillis = nowMillis,
                onExitFullScreen = { fullScreenMapRideId = null },
                onMapStyleSelected = viewModel::updateMapStyleOption,
                onOpenBreakPicker = { initialWpIdx ->
                    activeBreakRequest = BreakModalRequest(
                        isSavedRide = true,
                        rideId = activeFullScreenRide.id,
                        initialWaypointIndex = initialWpIdx
                    )
                },
                onOpenStartTimePicker = {
                    startTimeModalRideId = activeFullScreenRide.id
                },
                onOpenPointCamera = { title, lat, lon, weather, initialCam ->
                    viewModel.loadModalCamerasNear(lat, lon)
                    activeCameraDialogTitle = title
                    activeCameraDialogWeather = weather
                    activeCameraInitialSelection = initialCam
                }
            )
        }
    }

    activeBreakRequest?.let { req ->
        if (req.isSavedRide && req.rideId != null) {
            val targetRide = savedRides.firstOrNull { it.id == req.rideId }
            if (targetRide != null && targetRide.waypoints.isNotEmpty()) {
                TakeABreakDialog(
                    waypoints = targetRide.waypoints,
                    initialWaypointIndex = req.initialWaypointIndex,
                    startTimeMillis = targetRide.effectiveStartMillis(nowMillis),
                    estimatedRidingMinutes = targetRide.estimatedMinutes,
                    avgSpeedMph = targetRide.averageSpeedMph,
                    totalDistanceMiles = targetRide.totalDistanceMiles,
                    nowMillis = nowMillis,
                    units = units,
                    onApplyBreak = { wpIdx, mins ->
                        viewModel.setSavedRideWaypointBreak(targetRide.id, wpIdx, mins)
                        activeBreakRequest = null
                    },
                    onClearAllBreaks = if (targetRide.waypoints.any { it.breakMinutes > 0 }) {
                        {
                            viewModel.clearSavedRideBreaks(targetRide.id)
                            activeBreakRequest = null
                        }
                    } else null,
                    onDismiss = { activeBreakRequest = null }
                )
            } else {
                activeBreakRequest = null
            }
        } else if (plannedWaypoints.isNotEmpty()) {
            val effectivePlanStart = if (customDateLabel == null && startHourOffset == 0) {
                nowMillis
            } else {
                departureMillis
            }
            TakeABreakDialog(
                waypoints = plannedWaypoints,
                initialWaypointIndex = req.initialWaypointIndex,
                startTimeMillis = effectivePlanStart,
                estimatedRidingMinutes = plannedDurationMinutes,
                avgSpeedMph = riderSpeedMph,
                totalDistanceMiles = plannedDistanceMiles,
                nowMillis = nowMillis,
                units = units,
                onApplyBreak = { wpIdx, mins ->
                    viewModel.setPlannedWaypointBreak(wpIdx, mins)
                    activeBreakRequest = null
                },
                onClearAllBreaks = if (plannedWaypoints.any { it.breakMinutes > 0 }) {
                    {
                        viewModel.clearPlannedBreaks()
                        activeBreakRequest = null
                    }
                } else null,
                onDismiss = { activeBreakRequest = null }
            )
        } else {
            activeBreakRequest = null
        }
    }

    startTimeModalRideId?.let { rideId ->
        val targetRide = savedRides.firstOrNull { it.id == rideId }
        if (targetRide != null) {
            SavedRideStartTimeDialog(
                ride = targetRide,
                nowMillis = nowMillis,
                onSelectOffsetHours = { hr ->
                    viewModel.setSavedRideDepartureOffset(rideId, hr)
                    startTimeModalRideId = null
                },
                onSelectCustomDeparture = { epochDay, hour, minute ->
                    viewModel.setSavedRideCustomDeparture(rideId, epochDay, hour, minute)
                    startTimeModalRideId = null
                },
                onDismiss = { startTimeModalRideId = null }
            )
        } else {
            startTimeModalRideId = null
        }
    }

    if (showAboutDialog) {
        AboutVelocastDialog(
            mappingOption = mappingOption,
            weatherApiOption = weatherApiOption,
            cameraFeedOption = cameraFeedOption,
            distanceUnit = units.distanceUnit,
            onDismiss = { showAboutDialog = false }
        )
    }

    activeCameraDialogTitle?.let { title ->
        CameraFeedDialog(
            placeTitle = title,
            cameras = modalCameras,
            activeSourceOption = cameraFeedOption,
            weather = activeCameraDialogWeather,
            units = units,
            initialSelectedCamera = activeCameraInitialSelection,
            onDismiss = { activeCameraDialogTitle = null }
        )
    }

    if (showStravaRoutesDialog) {
        StravaRoutesPickerDialog(
            routes = stravaRoutes,
            isLoading = isLoadingStravaRoutes,
            units = units,
            onSelectRoute = { route ->
                viewModel.importStravaRoute(route)
                showStravaRoutesDialog = false
            },
            onDismiss = { showStravaRoutesDialog = false }
        )
    }
}

private fun displayModeIcon(mode: DisplayMode): ImageVector = when (mode) {
    DisplayMode.DARK_OBSIDIAN -> Icons.Default.DarkMode
    DisplayMode.OLED_BLACK -> Icons.Default.Contrast
    DisplayMode.WARM_LINEN -> Icons.Default.LightMode
    DisplayMode.FEELS_LIKE -> Icons.Default.WbCloudy
}

@Composable
private fun CompactSingleLineSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    enabled: Boolean = true,
    onClear: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (value.isNotEmpty() && onClear != null) {
                Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = "Clear",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onClear() }
                )
            }
        }
    }
}

// ============================================================================
// TAB 0: PLAN A RIDE (BLANK BY DEFAULT, +/- ZOOM, DRAG & LOOP, NO BOTTOM LIST)
// ============================================================================
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PlanARideTab(
    mappingOption: MappingOption,
    mapStyleOption: MapStyleOption,
    userGpsLatLon: Pair<Double, Double>?,
    waypoints: List<RouteWaypoint>,
    routeGeometry: List<Pair<Double, Double>>,
    elevationProfile: List<ElevationSample>,
    totalDistanceMiles: Double,
    estimatedMinutes: Int,
    riderSpeedMph: Double,
    startHourOffset: Int,
    customDateLabel: String?,
    departureMillis: Long,
    nowMillis: Long,
    showCamerasOnMap: Boolean,
    confirmWaypointDelete: Boolean,
    isCalculating: Boolean,
    isDensifying: Boolean,
    isLoopCompleted: Boolean,
    editingRideName: String?,
    waypointSearchResults: List<GeocodedLocation>,
    units: UnitPreferences,
    camerasNearRoute: List<PublicCameraFeed>,
    suggestedRideName: String,
    stravaConnected: Boolean,
    pendingLoopMerge: PendingLoopMergePrompt?,
    pendingPostLoopAdd: PendingPostLoopPointPrompt?,
    pendingSaveConflict: PendingSaveConflictPrompt?,
    onPickGpxFile: () -> Unit,
    onOpenStravaRoutes: () -> Unit,
    onMapStyleSelected: (MapStyleOption) -> Unit,
    onMapTapAddWaypoint: (Double, Double) -> Unit,
    onWaypointDragged: (Int, Double, Double, Boolean) -> Unit,
    onUseFirstPointAsLast: () -> Unit,
    onResolveLoopMerge: (Boolean) -> Unit,
    onResolvePostLoopAdd: (Boolean) -> Unit,
    onResolveSaveConflict: (Boolean) -> Unit,
    onDismissSaveConflict: () -> Unit,
    onSearchWaypoint: (String) -> Unit,
    onSelectGeocodedWaypoint: (GeocodedLocation) -> Unit,
    onPickGpsWaypoint: () -> Unit,
    onRemoveWaypointAt: (Int) -> Unit,
    onClearWaypoints: () -> Unit,
    onCancelEdit: () -> Unit,
    onBackToSavedRoutes: () -> Unit,
    onReverseWaypoints: () -> Unit,
    onDensifyMidpoints: () -> Unit,
    onToggleMapCameras: () -> Unit,
    onSpeedSelected: (Double) -> Unit,
    onHourOffsetSelected: (Int) -> Unit,
    onCustomDepartureSelected: (Long, Int, Int) -> Unit,
    onOpenBreakPicker: (Int?) -> Unit,
    onSaveRide: (String) -> Unit,
    onOpenCameraModal: (String, Double, Double, WeatherSnapshot?, PublicCameraFeed?) -> Unit
) {
    var addressQuery by remember { mutableStateOf("") }
    var rideNameInput by remember(suggestedRideName) { mutableStateOf(suggestedRideName) }
    var showDatePickerModal by remember { mutableStateOf(false) }
    var showTimePickerModal by remember { mutableStateOf(false) }
    var pendingPickedDateMillis by remember { mutableStateOf<Long?>(null) }
    var pendingDeleteWaypointIndex by remember { mutableStateOf<Int?>(null) }
    var showClearRouteConfirm by remember { mutableStateOf(false) }
    var showImportSourceDialog by remember { mutableStateOf(false) }
    var pendingReplaceAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val hasAnyCameraWithin5Mi = camerasNearRoute.isNotEmpty()
    val effectivePlanStartMillis = if (customDateLabel == null && startHourOffset == 0) {
        nowMillis
    } else {
        departureMillis
    }
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val requestDeleteWaypoint: (Int) -> Unit = { idx ->
        if (confirmWaypointDelete) {
            pendingDeleteWaypointIndex = idx
        } else {
            onRemoveWaypointAt(idx)
        }
    }

    BackHandler {
        if (editingRideName != null) {
            onCancelEdit()
        } else {
            onBackToSavedRoutes()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = navBarBottom + 8.dp)
    ) {
        // Top Navigation / Editing Banner
        item {
            if (editingRideName != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Editing: $editingRideName",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = onCancelEdit,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp),
                            border = BorderStroke(1.dp, HeadwindRed.copy(alpha = 0.7f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                tint = HeadwindRed,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Cancel",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = HeadwindRed
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = onBackToSavedRoutes,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Saved Routes",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Saved Routes", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }

                    Text(
                        text = "PLAN A RIDE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 0.7.sp
                    )
                }
            }
        }

        // 1. Interactive Blue-Route Map (+/- zoom at bottom-right, (i) info at bottom-left, drag & loop, ETA pills)
        item {
            VelocastMapView(
                mappingOption = mappingOption,
                mapStyleOption = mapStyleOption,
                waypoints = waypoints,
                routeGeometry = routeGeometry,
                cameras = camerasNearRoute,
                showCamerasOnMap = showCamerasOnMap && hasAnyCameraWithin5Mi,
                units = units,
                startTimeMillis = effectivePlanStartMillis,
                isEditable = true,
                initialCenterLatLon = userGpsLatLon,
                onMapStyleSelected = onMapStyleSelected,
                onMapTapAddWaypoint = onMapTapAddWaypoint,
                onWaypointDragged = onWaypointDragged,
                onUseFirstPointAsLast = onUseFirstPointAsLast,
                onDeleteWaypointAt = requestDeleteWaypoint,
                onTakeBreakAtWaypoint = if (waypoints.size >= 2) { idx -> onOpenBreakPicker(idx) } else null,
                onOpenPointCamera = { wp ->
                    onOpenCameraModal(wp.label, wp.latitude, wp.longitude, wp.weather, null)
                },
                onCameraMarkerSelected = { cam ->
                    onOpenCameraModal(
                        cam.title,
                        cam.latitude,
                        cam.longitude,
                        waypoints.firstOrNull()?.weather,
                        cam
                    )
                }
            )
        }

        // 2. Route Forecast Summary Card ONLY (point-to-point bottom cards removed per 1d!)
        if (waypoints.isNotEmpty()) {
            item {
                RouteForecastSummaryCard(
                    waypoints = waypoints,
                    elevationProfile = elevationProfile,
                    totalDistanceMiles = totalDistanceMiles,
                    estimatedMinutes = estimatedMinutes,
                    isLoopCompleted = isLoopCompleted,
                    units = units,
                    startTimeMillis = effectivePlanStartMillis,
                    nowMillis = nowMillis,
                    onOpenBreakDialog = if (waypoints.size >= 2) onOpenBreakPicker else null
                )
            }
        }

        // 3. Planning Controls Card
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isLoopCompleted) {
                                "ROUTE WAYPOINTS (${waypoints.size}/${CyclingMath.MAX_WAYPOINTS} • LOOP COMPLETE)"
                            } else {
                                "ROUTE WAYPOINTS (${waypoints.size}/${CyclingMath.MAX_WAYPOINTS} POINTS)"
                            },
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 0.6.sp
                        )
                        if (isCalculating || isDensifying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompactSingleLineSearchField(
                            value = addressQuery,
                            onValueChange = {
                                addressQuery = it
                                onSearchWaypoint(it)
                            },
                            enabled = waypoints.size < CyclingMath.MAX_WAYPOINTS,
                            placeholder = if (waypoints.isEmpty()) {
                                "Tap map or search start address..."
                            } else if (waypoints.size < CyclingMath.MAX_WAYPOINTS) {
                                "Add point ${waypoints.size + 1} by address or tap map..."
                            } else {
                                "Maximum ${CyclingMath.MAX_WAYPOINTS} route points reached"
                            },
                            onClear = {
                                addressQuery = ""
                                onSearchWaypoint("")
                            },
                            modifier = Modifier.weight(1f)
                        )

                        Surface(
                            modifier = Modifier
                                .size(38.dp)
                                .clickable(enabled = waypoints.size < CyclingMath.MAX_WAYPOINTS) { onPickGpsWaypoint() },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.MyLocation,
                                    contentDescription = "Add Current GPS Location",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (waypointSearchResults.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            waypointSearchResults.forEach { loc ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSelectGeocodedWaypoint(loc)
                                            addressQuery = ""
                                        },
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${loc.name} (${loc.region})",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "+ Pt ${waypoints.size + 1}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    ControlSubheader("DEPARTURE TIME")

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val offsets = listOf(0 to "Now", 1 to "+1h", 2 to "+2h", 4 to "+4h", 24 to "Tomorrow")
                        offsets.forEach { (hr, label) ->
                            FilterChip(
                                selected = customDateLabel == null && startHourOffset == hr,
                                onClick = { onHourOffsetSelected(hr) },
                                leadingIcon = {
                                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(14.dp))
                                },
                                label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            )
                        }

                        FilterChip(
                            selected = customDateLabel != null,
                            onClick = { showDatePickerModal = true },
                            leadingIcon = {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(14.dp))
                            },
                            label = {
                                Text(
                                    text = customDateLabel ?: "Pick Day & Time",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                    }

                    val departureSummaryText = remember(departureMillis) {
                        val zdt = Instant.ofEpochMilli(departureMillis).atZone(ZoneId.systemDefault())
                        "Departs ${DateTimeFormatter.ofPattern("EEE, MMM d • h:mm a", Locale.US).format(zdt)}"
                    }
                    Text(
                        text = departureSummaryText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                    )

                    ControlSubheader("AVERAGE SPEED")

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val speeds = listOf(12.0, 15.0, 18.0, 22.0)
                        speeds.forEach { spd ->
                            FilterChip(
                                selected = abs(riderSpeedMph - spd) < 0.5,
                                onClick = { onSpeedSelected(spd) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.DirectionsBike,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        CyclingMath.formatSpeed(spd, units),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Action Row: Reverse, Cams (OFF by default, disabled if no cams <5 mi), Clear
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = onReverseWaypoints,
                            enabled = waypoints.size >= 2,
                            modifier = Modifier.weight(0.95f),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(vertical = 6.dp, horizontal = 6.dp)
                        ) {
                            Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Reverse", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        val camBtnEnabled = waypoints.isNotEmpty() && hasAnyCameraWithin5Mi
                        OutlinedButton(
                            onClick = onToggleMapCameras,
                            enabled = camBtnEnabled,
                            modifier = Modifier.weight(1.2f),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(vertical = 6.dp, horizontal = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = null,
                                tint = when {
                                    !camBtnEnabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    showCamerasOnMap -> AccentBlue
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = when {
                                    waypoints.isNotEmpty() && !hasAnyCameraWithin5Mi -> "No Cams <5mi"
                                    showCamerasOnMap -> "Cams: ON"
                                    else -> "Cams: OFF"
                                },
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                if (confirmWaypointDelete) {
                                    showClearRouteConfirm = true
                                } else {
                                    onClearWaypoints()
                                }
                            },
                            enabled = waypoints.isNotEmpty(),
                            modifier = Modifier.weight(0.8f),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(vertical = 6.dp, horizontal = 6.dp)
                        ) {
                            Text("Clear", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Find Points In Between + Take a Break + Import Route (ONLY when starting a new ride)
                    val canImportRoute = editingRideName == null
                    val canAddMidpoints = waypoints.size in 2 until CyclingMath.MAX_WAYPOINTS
                    val canScheduleBreak = waypoints.size >= 2
                    val plannedRestMinutes = CyclingMath.totalRestMinutes(waypoints)
                    if (canAddMidpoints || canImportRoute || canScheduleBreak) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (canScheduleBreak) {
                                OutlinedButton(
                                    onClick = { onOpenBreakPicker(null) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(vertical = 6.dp, horizontal = 8.dp),
                                    border = if (plannedRestMinutes > 0) {
                                        BorderStroke(1.dp, MeduskoGold)
                                    } else {
                                        ButtonDefaults.outlinedButtonBorder(enabled = true)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FreeBreakfast,
                                        contentDescription = null,
                                        tint = if (plannedRestMinutes > 0) MeduskoGold else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (plannedRestMinutes > 0) {
                                            "Break (${CyclingMath.formatDurationCompact(plannedRestMinutes)})"
                                        } else {
                                            "Take a Break"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (canAddMidpoints) {
                                OutlinedButton(
                                    onClick = onDensifyMidpoints,
                                    enabled = !isDensifying && !isCalculating,
                                    modifier = Modifier.weight(1.05f),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(vertical = 6.dp, horizontal = 8.dp)
                                ) {
                                    if (isDensifying) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(13.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp))
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Midpoints", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }

                            if (canImportRoute) {
                                OutlinedButton(
                                    onClick = { showImportSourceDialog = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(vertical = 6.dp, horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        if (canAddMidpoints || canScheduleBreak) "Import" else "Import Route (GPX / Strava)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Ride Name + Save Ride (transitions directly into Full Ride Summary!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (rideNameInput.isEmpty()) {
                                    Text(
                                        text = suggestedRideName.ifBlank { "Name your ride (2+ points)..." },
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = rideNameInput,
                                    onValueChange = { rideNameInput = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Button(
                            onClick = { onSaveRide(rideNameInput.ifBlank { suggestedRideName }) },
                            enabled = waypoints.size >= 2,
                            modifier = Modifier.height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.BookmarkBorder,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Save Ride", fontSize = 12.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }

    // 1f.i: Drag-merge onto Point 1 -> "Complete the loop" Yes / No popup
    pendingLoopMerge?.let {
        AlertDialog(
            onDismissRequest = { onResolveLoopMerge(false) },
            title = { Text("Complete the loop?", fontWeight = FontWeight.Black) },
            text = {
                Text(
                    "Point ${it.waypointIndex + 1} overlaps your starting point. Would you like to snap it to Point 1 and complete the loop?"
                )
            },
            confirmButton = {
                Button(onClick = { onResolveLoopMerge(true) }) {
                    Text("Yes", fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { onResolveLoopMerge(false) }) {
                    Text("No", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // 1f.i.2: Adding another point after loop is complete -> ask to continue building
    pendingPostLoopAdd?.let {
        AlertDialog(
            onDismissRequest = { onResolvePostLoopAdd(false) },
            title = { Text("Build After Completing Loop?", fontWeight = FontWeight.Black) },
            text = {
                Text("This loop is already complete. Would you like to keep adding points after completing the loop?")
            },
            confirmButton = {
                Button(onClick = { onResolvePostLoopAdd(true) }) {
                    Text("Yes, Build On", fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { onResolvePostLoopAdd(false) }) {
                    Text("No, Keep Loop", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // 2d: Save button asks whether to update current saved route or create a new version
    pendingSaveConflict?.let { conflict ->
        AlertDialog(
            onDismissRequest = onDismissSaveConflict,
            title = { Text("Update Current Saved Route?", fontWeight = FontWeight.Black) },
            text = {
                Text(
                    "Would you like to update \"${conflict.existingRide.name}\" with these changes, or create a new saved version?"
                )
            },
            confirmButton = {
                Button(onClick = { onResolveSaveConflict(true) }) {
                    Text("Update Current", fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { onResolveSaveConflict(false) }) {
                    Text("Create New Version", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showDatePickerModal) {
        val today = remember { LocalDate.now() }
        val maxDate = remember { today.plusDays(15) }
        val todayUtcMillis = remember { today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = todayUtcMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val d = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    return !d.isBefore(today) && !d.isAfter(maxDate)
                }

                override fun isSelectableYear(year: Int): Boolean = year in today.year..maxDate.year
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePickerModal = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = datePickerState.selectedDateMillis
                        if (picked != null) {
                            pendingPickedDateMillis = picked
                            showDatePickerModal = false
                            showTimePickerModal = true
                        }
                    }
                ) {
                    Text("Next", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerModal = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePickerModal && pendingPickedDateMillis != null) {
        val pickedDate = Instant.ofEpochMilli(pendingPickedDateMillis!!).atZone(ZoneOffset.UTC).toLocalDate()
        val timePickerState = rememberTimePickerState(initialHour = 8, initialMinute = 0, is24Hour = false)
        val targetZdt = pickedDate.atTime(timePickerState.hour, timePickerState.minute).atZone(ZoneId.systemDefault())
        val minutesFromNow = Duration.between(ZonedDateTime.now(), targetZdt).toMinutes()
        val isPast = minutesFromNow < 0

        AlertDialog(
            onDismissRequest = {
                showTimePickerModal = false
                pendingPickedDateMillis = null
            },
            title = { Text("Departure Time", fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimePicker(state = timePickerState)
                    if (isPast) {
                        Text(
                            text = "That time has already passed.",
                            color = HeadwindRed,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCustomDepartureSelected(pickedDate.toEpochDay(), timePickerState.hour, timePickerState.minute)
                        showTimePickerModal = false
                        pendingPickedDateMillis = null
                    },
                    enabled = !isPast
                ) {
                    Text("Apply", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showTimePickerModal = false
                        pendingPickedDateMillis = null
                    }
                ) {
                    Text("Cancel", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showClearRouteConfirm) {
        AlertDialog(
            onDismissRequest = { showClearRouteConfirm = false },
            title = { Text("Clear Entire Route?", fontWeight = FontWeight.Black) },
            text = { Text("This removes all ${waypoints.size} points from the map. Saved rides are not affected.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearWaypoints()
                        showClearRouteConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HeadwindRed, contentColor = Color.White)
                ) {
                    Text("Yes, Clear", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showClearRouteConfirm = false }) {
                    Text("Cancel", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showImportSourceDialog) {
        val runImport: (() -> Unit) -> Unit = { action ->
            showImportSourceDialog = false
            if (waypoints.isNotEmpty() && confirmWaypointDelete) {
                pendingReplaceAction = action
            } else {
                action()
            }
        }
        AlertDialog(
            onDismissRequest = { showImportSourceDialog = false },
            title = { Text("Import Route", fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { runImport(onPickGpxFile) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "GPX File (Strava export)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Pick any .gpx file saved on your device",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = stravaConnected) { runImport(onOpenStravaRoutes) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (stravaConnected) 1f else 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "My Strava Routes",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (stravaConnected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (stravaConnected) "Browse and load routes from your Strava account"
                                else "Connect Strava in Options",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                OutlinedButton(onClick = { showImportSourceDialog = false }) {
                    Text("Cancel", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    pendingReplaceAction?.let { action ->
        AlertDialog(
            onDismissRequest = { pendingReplaceAction = null },
            title = { Text("Replace Current Route?", fontWeight = FontWeight.Black) },
            text = { Text("Importing a route replaces the ${waypoints.size} points currently on your map.") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingReplaceAction = null
                        action()
                    }
                ) {
                    Text("Replace Route", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingReplaceAction = null }) {
                    Text("Cancel", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    pendingDeleteWaypointIndex?.let { idxToDelete ->
        val wpName = waypoints.getOrNull(idxToDelete)?.label ?: "Point ${idxToDelete + 1}"
        AlertDialog(
            onDismissRequest = { pendingDeleteWaypointIndex = null },
            title = { Text("Delete Route Point?", fontWeight = FontWeight.Black) },
            text = { Text("Remove \"$wpName\" from your planned ride?") },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveWaypointAt(idxToDelete)
                        pendingDeleteWaypointIndex = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HeadwindRed, contentColor = Color.White)
                ) {
                    Text("Yes, Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingDeleteWaypointIndex = null }) {
                    Text("No, Keep", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RouteForecastSummaryCard(
    waypoints: List<RouteWaypoint>,
    elevationProfile: List<ElevationSample>,
    totalDistanceMiles: Double,
    estimatedMinutes: Int,
    isLoopCompleted: Boolean,
    units: UnitPreferences,
    startTimeMillis: Long = System.currentTimeMillis(),
    nowMillis: Long = System.currentTimeMillis(),
    onOpenBreakDialog: ((Int?) -> Unit)? = null,
    onOpenStartTimeDialog: (() -> Unit)? = null
) {
    val temps = waypoints.mapNotNull { it.weather?.temperatureF }
    val minTemp = temps.minOrNull() ?: 58.0
    val maxTemp = temps.maxOrNull() ?: 66.0
    val impactCounts = waypoints.groupingBy { it.windImpact }.eachCount()
    val ascentDescent = remember(waypoints, elevationProfile) {
        CyclingMath.computeAscentDescent(waypoints, elevationProfile)
    }
    val overlapShifts = waypoints.drop(1).mapNotNull { it.overlapShiftSummary }
    val breakStops = remember(waypoints) { waypoints.filter { it.breakMinutes > 0 } }
    val scheduleLine = remember(startTimeMillis, estimatedMinutes, waypoints, nowMillis) {
        CyclingMath.formatRideScheduleSummary(
            startTimeMillis = startTimeMillis,
            estimatedRidingMinutes = estimatedMinutes,
            waypoints = waypoints,
            nowMillis = nowMillis
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ROUTE FORECAST SUMMARY",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 0.6.sp
                )
                if (isLoopCompleted) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = RouteBlue.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "LOOP COMPLETE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${CyclingMath.formatDistance(totalDistanceMiles, units)} • ~${estimatedMinutes} min ride",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${CyclingMath.formatTemp(minTemp, units)} - ${CyclingMath.formatTemp(maxTemp, units)}",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    softWrap = false
                )
            }

            // Ride Start Time, Rough End Time, and Resting Duration in Parentheses
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                border = BorderStroke(
                    1.dp,
                    if (breakStops.isNotEmpty()) MeduskoGold.copy(alpha = 0.65f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = if (breakStops.isNotEmpty()) MeduskoGold else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = scheduleLine,
                            fontSize = 11.sp,
                            lineHeight = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (onOpenStartTimeDialog != null) {
                        Surface(
                            modifier = Modifier.clickable { onOpenStartTimeDialog() },
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "Start Time",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            if (breakStops.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    breakStops.forEach { stop ->
                        Surface(
                            modifier = Modifier.clickable(enabled = onOpenBreakDialog != null) {
                                onOpenBreakDialog?.invoke(stop.index)
                            },
                            shape = RoundedCornerShape(7.dp),
                            color = MeduskoGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, MeduskoGold.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FreeBreakfast,
                                    contentDescription = null,
                                    tint = MeduskoGold,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Pt ${stop.index + 1} Break: ${CyclingMath.formatDurationCompact(stop.breakMinutes)}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Elevation Gain & Loss interjected directly below the mile / minute line
            val elevLine = if (ascentDescent.maxElevationFeet > 0) {
                CyclingMath.formatAscentDescentLine(ascentDescent, units)
            } else {
                "Elevation Gain -- • Loss --"
            }
            Text(
                text = elevLine,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (ascentDescent.maxElevationFeet > 0) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 15.sp
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    WindImpact.TAILWIND to TailwindGreen,
                    WindImpact.HEADWIND to HeadwindRed,
                    WindImpact.CROSSWIND to CrosswindAmber,
                    WindImpact.CALM to AccentBlue
                ).forEach { (impact, color) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatusColorDot(color = color)
                        Text(
                            text = "${impactCounts[impact] ?: 0} ${impact.label}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 1f.i.1.a: Note wind/temperature shifts when an overlapping/return pass exists
            overlapShifts.forEach { note ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = note,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 14.sp,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

// ============================================================================
// TAB 1: SAVED RIDES & FULL RIDE SUMMARY VIEW (REQUIREMENTS 1e & 2a-2f)
// ============================================================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedRidesTab(
    savedRides: List<SavedRide>,
    activeSummaryRideId: String?,
    mappingOption: MappingOption,
    mapStyleOption: MapStyleOption,
    summaryRouteCameras: List<PublicCameraFeed>,
    isRefreshing: Boolean,
    isDensifying: Boolean,
    units: UnitPreferences,
    pointLayout: SavedRidePointLayout,
    nowMillis: Long,
    onSelectRideSummary: (String?) -> Unit,
    onOpenFullScreenMap: (String) -> Unit,
    onOpenBreakPickerForRide: (String, Int?) -> Unit,
    onOpenStartTimePickerForRide: (String) -> Unit,
    onStartPlanRide: () -> Unit,
    onMapStyleSelected: (MapStyleOption) -> Unit,
    onEditRideInPlanner: (SavedRide) -> Unit,
    onDensifySavedRide: (String) -> Unit,
    onOpenCamerasForRide: (SavedRide) -> Unit,
    onOpenCameraForPoint: (String, Double, Double, WeatherSnapshot?, PublicCameraFeed?) -> Unit,
    onDeleteRide: (String) -> Unit
) {
    val activeSummaryRide = remember(activeSummaryRideId, savedRides) {
        activeSummaryRideId?.let { id -> savedRides.firstOrNull { it.id == id } }
    }

    if (activeSummaryRide != null) {
        BackHandler {
            onSelectRideSummary(null)
        }
        FullSavedRideSummaryView(
            ride = activeSummaryRide,
            mappingOption = mappingOption,
            mapStyleOption = mapStyleOption,
            routeCameras = summaryRouteCameras,
            isRefreshing = isRefreshing,
            units = units,
            pointLayout = pointLayout,
            nowMillis = nowMillis,
            onBackToAllRides = { onSelectRideSummary(null) },
            onMapStyleSelected = onMapStyleSelected,
            onOpenFullScreenMap = { onOpenFullScreenMap(activeSummaryRide.id) },
            onOpenBreakPicker = { initialWpIdx -> onOpenBreakPickerForRide(activeSummaryRide.id, initialWpIdx) },
            onOpenStartTimePicker = { onOpenStartTimePickerForRide(activeSummaryRide.id) },
            onEditRoute = { onEditRideInPlanner(activeSummaryRide) },
            onDeleteRide = { onDeleteRide(activeSummaryRide.id) },
            onOpenRouteCameras = { onOpenCamerasForRide(activeSummaryRide) },
            onOpenPointCamera = onOpenCameraForPoint
        )
        return
    }

    var ridePendingDelete by remember { mutableStateOf<SavedRide?>(null) }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SAVED ROUTES",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "${savedRides.size} saved",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isRefreshing) {
                item {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

        if (savedRides.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Route,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No Saved Rides Yet",
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Build a route on Plan a Ride or import a GPX / Strava route to see it here.",
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(savedRides, key = { it.id }) { ride ->
            val temps = ride.waypoints.mapNotNull { it.weather?.temperatureF }
            val minTemp = temps.minOrNull() ?: 56.0
            val maxTemp = temps.maxOrNull() ?: 66.0
            val maxRain = ride.waypoints.mapNotNull { it.weather?.rainChancePercent }.maxOrNull() ?: 10
            val maxUv = ride.waypoints.mapNotNull { it.weather?.uvIndex }.maxOrNull() ?: 4.0
            val avgWind = ride.waypoints.mapNotNull { it.weather?.windSpeedMph }.average().takeIf { !it.isNaN() } ?: 9.0
            val sunset = ride.waypoints.firstOrNull()?.weather?.sunsetTime ?: "5:05 PM"
            val ascentDescent = remember(ride) {
                CyclingMath.computeAscentDescent(ride.waypoints, ride.elevationProfile)
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectRideSummary(ride.id) }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = ride.name,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 15.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (ride.isDemo) {
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "DEMO",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = ride.closestPlaceName,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            Text(
                                text = "${CyclingMath.formatDistance(ride.totalDistanceMiles, units)} • ~${ride.estimatedMinutes} min ride",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                            Text(
                                text = CyclingMath.formatRideScheduleSummary(
                                    startTimeMillis = ride.effectiveStartMillis(nowMillis),
                                    estimatedRidingMinutes = ride.estimatedMinutes,
                                    waypoints = ride.waypoints,
                                    nowMillis = nowMillis
                                ),
                                fontSize = 11.sp,
                                lineHeight = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (CyclingMath.totalRestMinutes(ride.waypoints) > 0) {
                                    MeduskoGold
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            // Ascent / Descent line interjected directly below mile / minute line!
                            if (ascentDescent.maxElevationFeet > 0) {
                                Text(
                                    text = CyclingMath.formatAscentDescentLine(ascentDescent, units),
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "${CyclingMath.formatTemp(minTemp, units)} - ${CyclingMath.formatTemp(maxTemp, units)}",
                                    fontWeight = FontWeight.Black,
                                    fontSize = if (units.tempUnit == TempUnit.BOTH) 11.sp else 13.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.End
                                )
                                Text(
                                    text = "Temp Range",
                                    fontSize = 9.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Default.Air, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(14.dp))
                            Text(
                                text = "Avg ${CyclingMath.formatSpeed(avgWind, units)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = AccentBlue
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(
                                imageVector = Icons.Default.WaterDrop,
                                contentDescription = null,
                                tint = if (maxRain >= 40) HeadwindRed else TailwindGreen,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Rain $maxRain%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (maxRain >= 40) HeadwindRed else TailwindGreen
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Default.WbSunny, contentDescription = null, tint = UvPurple, modifier = Modifier.size(13.dp))
                            Text(
                                text = "UV ${maxUv.roundToInt()}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = UvPurple
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            SunsetVectorIcon(size = 14.dp)
                            Text(
                                text = sunset,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MeduskoGold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onSelectRideSummary(ride.id) },
                            modifier = Modifier.weight(1.3f),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("View Summary", fontSize = 11.5.sp, fontWeight = FontWeight.Black, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = { onEditRideInPlanner(ride) },
                            modifier = Modifier.weight(0.95f),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { ridePendingDelete = ride },
                            modifier = Modifier.weight(0.95f),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            border = BorderStroke(1.dp, HeadwindRed.copy(alpha = 0.65f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = HeadwindRed,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Delete",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = HeadwindRed,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        }

        // Bottom CTA Button: Plan a Ride
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Button(
                    onClick = onStartPlanRide,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.DirectionsBike,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Plan a Ride",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }

    ridePendingDelete?.let { ride ->
        AlertDialog(
            onDismissRequest = { ridePendingDelete = null },
            title = { Text("Delete Saved Ride?", fontWeight = FontWeight.Black) },
            text = { Text("Delete \"${ride.name}\"?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRide(ride.id)
                        ridePendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HeadwindRed, contentColor = Color.White)
                ) {
                    Text("Yes, Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { ridePendingDelete = null }) {
                    Text("Cancel", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullSavedRideSummaryView(
    ride: SavedRide,
    mappingOption: MappingOption,
    mapStyleOption: MapStyleOption,
    routeCameras: List<PublicCameraFeed>,
    isRefreshing: Boolean,
    units: UnitPreferences,
    pointLayout: SavedRidePointLayout,
    nowMillis: Long,
    onBackToAllRides: () -> Unit,
    onMapStyleSelected: (MapStyleOption) -> Unit,
    onOpenFullScreenMap: () -> Unit,
    onOpenBreakPicker: (Int?) -> Unit,
    onOpenStartTimePicker: () -> Unit,
    onEditRoute: () -> Unit,
    onDeleteRide: () -> Unit,
    onOpenRouteCameras: () -> Unit,
    onOpenPointCamera: (String, Double, Double, WeatherSnapshot?, PublicCameraFeed?) -> Unit
) {
    var showMapCameras by remember(ride.id) { mutableStateOf(true) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val hasAnyCameraWithin5Mi = routeCameras.isNotEmpty() || ride.waypoints.any { it.hasNearbyCamera }
    val rideStartMillis = ride.effectiveStartMillis(nowMillis)
    val totalRestMinutes = CyclingMath.totalRestMinutes(ride.waypoints)
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = navBarBottom + 8.dp)
    ) {
        // Top Header Bar: Back to Saved Routes + Edit Route + Delete
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = onBackToAllRides,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Saved Routes",
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Saved Routes", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = onEditRoute,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Edit Route", fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                    }

                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, HeadwindRed.copy(alpha = 0.65f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete Ride",
                            tint = HeadwindRed,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Delete",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = HeadwindRed
                        )
                    }
                }
            }
        }

        if (isRefreshing) {
            item {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Ride Title + Forecast Summary Card (with Ascent/Descent below mile/minute line)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = ride.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (ride.isDemo) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "DEMO LOOP",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                RouteForecastSummaryCard(
                    waypoints = ride.waypoints,
                    elevationProfile = ride.elevationProfile,
                    totalDistanceMiles = ride.totalDistanceMiles,
                    estimatedMinutes = ride.estimatedMinutes,
                    isLoopCompleted = ride.isLoopCompleted,
                    units = units,
                    startTimeMillis = rideStartMillis,
                    nowMillis = nowMillis,
                    onOpenBreakDialog = if (ride.waypoints.size >= 2) onOpenBreakPicker else null,
                    onOpenStartTimeDialog = onOpenStartTimePicker
                )
            }
        }

        // Read-Only Blue-Route Map of the Saved Ride (with ETA pills, tappable points, and Full Screen expand button)
        item {
            VelocastMapView(
                mappingOption = mappingOption,
                mapStyleOption = mapStyleOption,
                waypoints = ride.waypoints,
                routeGeometry = ride.routeGeometry,
                cameras = routeCameras,
                showCamerasOnMap = showMapCameras && hasAnyCameraWithin5Mi,
                units = units,
                startTimeMillis = rideStartMillis,
                isEditable = false,
                fitBoundsKey = "${ride.id}_${ride.waypoints.size}",
                onMapStyleSelected = onMapStyleSelected,
                onTakeBreakAtWaypoint = if (ride.waypoints.size >= 2) { idx -> onOpenBreakPicker(idx) } else null,
                onOpenFullScreen = onOpenFullScreenMap,
                onOpenPointCamera = { wp ->
                    onOpenPointCamera(wp.label, wp.latitude, wp.longitude, wp.weather, null)
                },
                onCameraMarkerSelected = { cam ->
                    onOpenPointCamera(
                        cam.title,
                        cam.latitude,
                        cam.longitude,
                        ride.waypoints.firstOrNull()?.weather,
                        cam
                    )
                }
            )
        }

        // Ride Summary Actions: Full Screen Map + Take a Break + Route Cams (<5 mi)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onOpenFullScreenMap,
                    modifier = Modifier.weight(1.05f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Fullscreen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Full Map",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = { onOpenBreakPicker(null) },
                    enabled = ride.waypoints.size >= 2,
                    modifier = Modifier.weight(1.15f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    border = if (totalRestMinutes > 0) {
                        BorderStroke(1.dp, MeduskoGold)
                    } else {
                        ButtonDefaults.outlinedButtonBorder(enabled = ride.waypoints.size >= 2)
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.FreeBreakfast,
                        contentDescription = null,
                        tint = if (totalRestMinutes > 0) MeduskoGold else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (totalRestMinutes > 0) {
                            "Break (${CyclingMath.formatDurationCompact(totalRestMinutes)})"
                        } else {
                            "Take a Break"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = {
                        showMapCameras = true
                        onOpenRouteCameras()
                    },
                    enabled = hasAnyCameraWithin5Mi,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (hasAnyCameraWithin5Mi) "Cams <5mi" else "No Cams",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        // 2b: Temperature over Distance + Wind Direction Colors + Superimposed Elevation Graph (re-rendered on every save/edit!)
        item(key = "graph_${ride.id}_${ride.updatedAtMillis}") {
            key(ride.id, ride.updatedAtMillis, ride.elevationProfile.size, ride.waypoints.size) {
                RideTelemetryGraph(
                    waypoints = ride.waypoints,
                    elevationProfile = ride.elevationProfile,
                    totalDistanceMiles = ride.totalDistanceMiles,
                    units = units,
                    startTimeMillis = rideStartMillis,
                    renderKey = ride.updatedAtMillis
                )
            }
        }

        // Read-Only Point-by-Point Arrival Breakdown (with clock ETA & per-stop break trigger)
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "ARRIVAL FORECAST BY POINT (${ride.waypoints.size} POINTS)",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 0.6.sp
                    )

                    if (pointLayout == SavedRidePointLayout.VERTICAL_LIST) {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            ride.waypoints.forEachIndexed { idx, wp ->
                                ReadOnlyWaypointRow(
                                    index = idx,
                                    totalWaypoints = ride.waypoints.size,
                                    wp = wp,
                                    startTimeMillis = rideStartMillis,
                                    units = units,
                                    onTakeBreak = if (idx < ride.waypoints.lastIndex) {
                                        { onOpenBreakPicker(idx) }
                                    } else null,
                                    onOpenPointCamera = {
                                        onOpenPointCamera(wp.label, wp.latitude, wp.longitude, wp.weather, null)
                                    }
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ride.waypoints.forEachIndexed { idx, wp ->
                                ReadOnlyWaypointCard(
                                    index = idx,
                                    totalWaypoints = ride.waypoints.size,
                                    wp = wp,
                                    startTimeMillis = rideStartMillis,
                                    units = units,
                                    onTakeBreak = if (idx < ride.waypoints.lastIndex) {
                                        { onOpenBreakPicker(idx) }
                                    } else null,
                                    onOpenPointCamera = {
                                        onOpenPointCamera(wp.label, wp.latitude, wp.longitude, wp.weather, null)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Saved Ride?", fontWeight = FontWeight.Black) },
            text = { Text("Delete \"${ride.name}\"?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteRide()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HeadwindRed, contentColor = Color.White)
                ) {
                    Text("Yes, Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun ReadOnlyWaypointRow(
    index: Int,
    totalWaypoints: Int,
    wp: RouteWaypoint,
    startTimeMillis: Long,
    units: UnitPreferences,
    onTakeBreak: (() -> Unit)?,
    onOpenPointCamera: () -> Unit
) {
    val w = wp.weather
    val dotColor = when (wp.windImpact) {
        WindImpact.TAILWIND -> TailwindGreen
        WindImpact.HEADWIND -> HeadwindRed
        WindImpact.CROSSWIND -> CrosswindAmber
        WindImpact.CALM -> AccentBlue
    }
    val elev = if (wp.elevationFeet > 0) wp.elevationFeet else (w?.elevationFeet ?: 0)
    val etaClock = CyclingMath.formatEtaClock(startTimeMillis, wp.arrivalMinutesFromStart)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = CircleShape, color = dotColor) {
                    Box(
                        modifier = Modifier.size(22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${index + 1}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF08111E)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = wp.label,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "ETA $etaClock (${wp.etaLabel}) • ${CyclingMath.formatDistance(wp.distanceFromStartMiles, units)} • Elev ${CyclingMath.formatElevation(elev, units)}",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (onTakeBreak != null && index < totalWaypoints - 1) {
                    Surface(
                        modifier = Modifier.clickable { onTakeBreak() },
                        shape = RoundedCornerShape(7.dp),
                        color = if (wp.breakMinutes > 0) MeduskoGold.copy(alpha = 0.18f)
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        border = BorderStroke(
                            1.dp,
                            if (wp.breakMinutes > 0) MeduskoGold
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FreeBreakfast,
                                contentDescription = null,
                                tint = if (wp.breakMinutes > 0) MeduskoGold
                                else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = if (wp.breakMinutes > 0) {
                                    "+${CyclingMath.formatDurationCompact(wp.breakMinutes)}"
                                } else {
                                    "Break"
                                },
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (wp.breakMinutes > 0) MeduskoGold
                                else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // 2c: Disabled camera button when no cameras within 5 miles!
                Surface(
                    modifier = Modifier.clickable(enabled = wp.hasNearbyCamera) { onOpenPointCamera() },
                    shape = RoundedCornerShape(7.dp),
                    color = if (wp.hasNearbyCamera) AccentBlue.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                    border = BorderStroke(
                        1.dp,
                        if (wp.hasNearbyCamera) AccentBlue.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = null,
                            tint = if (wp.hasNearbyCamera) AccentBlue
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (wp.hasNearbyCamera) "Cam" else ">5mi",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (wp.hasNearbyCamera) AccentBlue
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        )
                    }
                }
            }

            if (wp.breakMinutes > 0) {
                val departClock = CyclingMath.formatEtaClock(
                    startTimeMillis,
                    wp.arrivalMinutesFromStart + wp.breakMinutes
                )
                Text(
                    text = "Resting ${CyclingMath.formatDurationCompact(wp.breakMinutes)} here • Departs $departClock",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MeduskoGold
                )
            }

            if (w != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${CyclingMath.formatTemp(w.temperatureF, units)} • ${CyclingMath.formatSpeed(w.windSpeedMph, units)} ${w.windCardinal} (${wp.windImpact.label})",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        color = dotColor
                    )
                    Text(
                        text = "Rain ${w.rainChancePercent}% • UV ${w.uvIndex.roundToInt()}",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            wp.overlapShiftSummary?.let { shiftNote ->
                Text(
                    text = shiftNote,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ReadOnlyWaypointCard(
    index: Int,
    totalWaypoints: Int,
    wp: RouteWaypoint,
    startTimeMillis: Long,
    units: UnitPreferences,
    onTakeBreak: (() -> Unit)?,
    onOpenPointCamera: () -> Unit
) {
    val w = wp.weather
    val dotColor = when (wp.windImpact) {
        WindImpact.TAILWIND -> TailwindGreen
        WindImpact.HEADWIND -> HeadwindRed
        WindImpact.CROSSWIND -> CrosswindAmber
        WindImpact.CALM -> AccentBlue
    }
    val elev = if (wp.elevationFeet > 0) wp.elevationFeet else (w?.elevationFeet ?: 0)
    val etaClock = CyclingMath.formatEtaClock(startTimeMillis, wp.arrivalMinutesFromStart)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .width(188.dp)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "${index + 1}. ${wp.label}",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "ETA $etaClock (${wp.etaLabel}) • ${CyclingMath.formatDistance(wp.distanceFromStartMiles, units)}",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = "Elev ${CyclingMath.formatElevation(elev, units)}" +
                    if (wp.breakMinutes > 0) " • Break +${CyclingMath.formatDurationCompact(wp.breakMinutes)}" else "",
                fontSize = 10.sp,
                color = if (wp.breakMinutes > 0) MeduskoGold else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            if (w != null) {
                Text(
                    text = "${CyclingMath.formatTemp(w.temperatureF, units)} • ${CyclingMath.formatSpeed(w.windSpeedMph, units)} ${w.windCardinal}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = wp.windImpact.label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = dotColor
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onTakeBreak != null && index < totalWaypoints - 1) {
                        Text(
                            text = if (wp.breakMinutes > 0) "Edit Break" else "+Break",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (wp.breakMinutes > 0) MeduskoGold else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { onTakeBreak() }
                        )
                    }
                    Text(
                        text = if (wp.hasNearbyCamera) "Cam" else "No Cam",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (wp.hasNearbyCamera) AccentBlue
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.clickable(enabled = wp.hasNearbyCamera) { onOpenPointCamera() }
                    )
                }
            }
        }
    }
}

private data class BreakModalRequest(
    val isSavedRide: Boolean,
    val rideId: String?,
    val initialWaypointIndex: Int?
)

@Composable
private fun FullScreenSavedRideMapOverlay(
    ride: SavedRide,
    mappingOption: MappingOption,
    mapStyleOption: MapStyleOption,
    routeCameras: List<PublicCameraFeed>,
    units: UnitPreferences,
    nowMillis: Long,
    onExitFullScreen: () -> Unit,
    onMapStyleSelected: (MapStyleOption) -> Unit,
    onOpenBreakPicker: (Int?) -> Unit,
    onOpenStartTimePicker: () -> Unit,
    onOpenPointCamera: (String, Double, Double, WeatherSnapshot?, PublicCameraFeed?) -> Unit
) {
    var showMapCameras by remember(ride.id) { mutableStateOf(true) }
    val hasAnyCameraWithin5Mi = routeCameras.isNotEmpty() || ride.waypoints.any { it.hasNearbyCamera }
    val rideStartMillis = ride.effectiveStartMillis(nowMillis)
    val totalRestMinutes = CyclingMath.totalRestMinutes(ride.waypoints)
    val scheduleSummary = remember(rideStartMillis, ride.estimatedMinutes, ride.waypoints, nowMillis) {
        CyclingMath.formatRideScheduleSummary(
            startTimeMillis = rideStartMillis,
            estimatedRidingMinutes = ride.estimatedMinutes,
            waypoints = ride.waypoints,
            nowMillis = nowMillis
        )
    }

    BackHandler {
        onExitFullScreen()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        VelocastMapView(
            mappingOption = mappingOption,
            mapStyleOption = mapStyleOption,
            waypoints = ride.waypoints,
            routeGeometry = ride.routeGeometry,
            cameras = routeCameras,
            showCamerasOnMap = showMapCameras && hasAnyCameraWithin5Mi,
            units = units,
            startTimeMillis = rideStartMillis,
            isEditable = false,
            isFullScreen = true,
            topHudExtraPadding = 72.dp,
            fitBoundsKey = "fullscreen_${ride.id}_${ride.waypoints.size}",
            onMapStyleSelected = onMapStyleSelected,
            onTakeBreakAtWaypoint = if (ride.waypoints.size >= 2) { idx -> onOpenBreakPicker(idx) } else null,
            onOpenPointCamera = { wp ->
                onOpenPointCamera(wp.label, wp.latitude, wp.longitude, wp.weather, null)
            },
            onCameraMarkerSelected = { cam ->
                onOpenPointCamera(
                    cam.title,
                    cam.latitude,
                    cam.longitude,
                    ride.waypoints.firstOrNull()?.weather,
                    cam
                )
            }
        )

        // Floating Full-Screen Top Header Bar
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(13.dp),
            color = Color(0xF00B1220),
            border = BorderStroke(1.dp, Color(0xFF2D3952))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.clickable { onExitFullScreen() },
                    shape = RoundedCornerShape(9.dp),
                    color = Color(0xFF17233A),
                    border = BorderStroke(1.dp, AccentBlue.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FullscreenExit,
                            contentDescription = "Exit Full Screen",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Exit",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenStartTimePicker() }
                ) {
                    Text(
                        text = ride.name,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = scheduleSummary,
                        fontSize = 10.sp,
                        lineHeight = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (totalRestMinutes > 0) Color(0xFFFDE68A) else Color(0xFF93C5FD),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (ride.waypoints.size >= 2) {
                    Surface(
                        modifier = Modifier.clickable { onOpenBreakPicker(null) },
                        shape = RoundedCornerShape(9.dp),
                        color = if (totalRestMinutes > 0) MeduskoGold.copy(alpha = 0.22f) else Color(0xFF17233A),
                        border = BorderStroke(
                            1.dp,
                            if (totalRestMinutes > 0) MeduskoGold else Color(0xFF334360)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FreeBreakfast,
                                contentDescription = "Take a Break",
                                tint = if (totalRestMinutes > 0) MeduskoGold else AccentBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (totalRestMinutes > 0) {
                                    "+${CyclingMath.formatDurationCompact(totalRestMinutes)}"
                                } else {
                                    "Break"
                                },
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (totalRestMinutes > 0) Color(0xFFFDE68A) else Color.White
                            )
                        }
                    }
                }

                if (hasAnyCameraWithin5Mi) {
                    Surface(
                        modifier = Modifier.clickable { showMapCameras = !showMapCameras },
                        shape = RoundedCornerShape(9.dp),
                        color = if (showMapCameras) AccentBlue.copy(alpha = 0.2f) else Color(0xFF17233A),
                        border = BorderStroke(
                            1.dp,
                            if (showMapCameras) AccentBlue else Color(0xFF334360)
                        )
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = "Toggle Cameras",
                                tint = if (showMapCameras) AccentBlue else Color(0xFF9CA6BA),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TakeABreakDialog(
    waypoints: List<RouteWaypoint>,
    initialWaypointIndex: Int?,
    startTimeMillis: Long,
    estimatedRidingMinutes: Int,
    avgSpeedMph: Double,
    totalDistanceMiles: Double,
    nowMillis: Long,
    units: UnitPreferences,
    onApplyBreak: (waypointIndex: Int, breakMinutes: Int) -> Unit,
    onClearAllBreaks: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val maxStopIdx = (waypoints.lastIndex - 1).coerceAtLeast(0)
    val defaultStopIdx = remember(waypoints, initialWaypointIndex) {
        when {
            initialWaypointIndex != null && initialWaypointIndex in 0..maxStopIdx -> initialWaypointIndex
            waypoints.any { it.index <= maxStopIdx && it.breakMinutes > 0 } -> {
                waypoints.first { it.index <= maxStopIdx && it.breakMinutes > 0 }.index
            }
            waypoints.size >= 3 -> (waypoints.size / 2).coerceIn(1, maxStopIdx)
            else -> 0
        }
    }

    var selectedStopIndex by remember(defaultStopIdx) { mutableIntStateOf(defaultStopIdx) }
    var selectedMinutes by remember(selectedStopIndex, waypoints) {
        val currentBreak = waypoints.getOrNull(selectedStopIndex)?.breakMinutes ?: 0
        mutableIntStateOf(if (currentBreak > 0) currentBreak else 15)
    }

    val previewWaypoints = remember(waypoints, selectedStopIndex, selectedMinutes, avgSpeedMph, totalDistanceMiles) {
        val draft = waypoints.mapIndexed { idx, wp ->
            if (idx == selectedStopIndex) wp.copy(breakMinutes = selectedMinutes.coerceAtLeast(0)) else wp
        }
        CyclingMath.applyWaypointTiming(
            waypoints = draft,
            avgSpeedMph = avgSpeedMph,
            totalDistanceMiles = totalDistanceMiles
        )
    }
    val selectedPreviewWp = previewWaypoints.getOrNull(selectedStopIndex)
    val previewSchedule = remember(startTimeMillis, estimatedRidingMinutes, previewWaypoints, nowMillis) {
        CyclingMath.formatRideScheduleSummary(
            startTimeMillis = startTimeMillis,
            estimatedRidingMinutes = estimatedRidingMinutes,
            waypoints = previewWaypoints,
            nowMillis = nowMillis
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Take a Break",
                fontWeight = FontWeight.Black,
                fontSize = 17.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Choose a stop and how long to rest. Your break duration is added to all remaining spots along the route.",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 15.sp
                )

                Text(
                    text = "BREAK STOP",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 0.6.sp
                )

                val stopListState = rememberLazyListState(
                    initialFirstVisibleItemIndex = (defaultStopIdx - 1).coerceAtLeast(0)
                )

                LazyColumn(
                    state = stopListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 150.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val eligibleStops = waypoints.filter { it.index <= maxStopIdx }
                    items(eligibleStops, key = { it.index }) { stop ->
                        val isSelected = stop.index == selectedStopIndex
                        val stopEta = CyclingMath.formatEtaClock(startTimeMillis, stop.arrivalMinutesFromStart)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedStopIndex = stop.index
                                    selectedMinutes = if (stop.breakMinutes > 0) stop.breakMinutes else 15
                                },
                            shape = RoundedCornerShape(9.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pt ${stop.index + 1}: ${stop.label}",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${CyclingMath.formatDistance(stop.distanceFromStartMiles, units)} • ETA $stopEta",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (stop.breakMinutes > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MeduskoGold.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = "+${CyclingMath.formatDurationCompact(stop.breakMinutes)}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            color = MeduskoGold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "BREAK DURATION",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 0.6.sp
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = listOf(0, 10, 15, 20, 30, 45, 60, 90, 120)
                    presets.forEach { mins ->
                        val chipSelected = selectedMinutes == mins
                        val label = if (mins == 0) "None" else CyclingMath.formatDurationCompact(mins)
                        Surface(
                            modifier = Modifier.clickable { selectedMinutes = mins },
                            shape = RoundedCornerShape(8.dp),
                            color = if (chipSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                if (chipSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (chipSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = { selectedMinutes = (selectedMinutes - 5).coerceAtLeast(0) },
                        enabled = selectedMinutes > 0,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("-5m", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Text(
                        text = if (selectedMinutes == 0) {
                            "No break at Pt ${selectedStopIndex + 1}"
                        } else {
                            "${CyclingMath.formatDurationCompact(selectedMinutes)} break at Pt ${selectedStopIndex + 1}"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    OutlinedButton(
                        onClick = { selectedMinutes = (selectedMinutes + 5).coerceAtMost(8 * 60) },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("+5m", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (selectedPreviewWp != null) {
                            val arriveStr = CyclingMath.formatEtaClock(
                                startTimeMillis,
                                selectedPreviewWp.arrivalMinutesFromStart
                            )
                            val departStr = CyclingMath.formatEtaClock(
                                startTimeMillis,
                                selectedPreviewWp.arrivalMinutesFromStart + selectedMinutes
                            )
                            val remainingCount = (waypoints.lastIndex - selectedStopIndex).coerceAtLeast(0)
                            Text(
                                text = if (selectedMinutes > 0) {
                                    "Arrive $arriveStr • Depart $departStr (+${CyclingMath.formatDurationCompact(selectedMinutes)} added to next $remainingCount ${if (remainingCount == 1) "spot" else "spots"})"
                                } else {
                                    "Arrive $arriveStr • No extra break delay added after Pt ${selectedStopIndex + 1}"
                                },
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = previewSchedule,
                            fontSize = 11.sp,
                            lineHeight = 14.5.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (onClearAllBreaks != null) {
                    TextButton(
                        onClick = onClearAllBreaks,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = "Clear All Breaks on This Ride",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = HeadwindRed
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onApplyBreak(selectedStopIndex, selectedMinutes) }) {
                Text(
                    text = if (selectedMinutes == 0) "Save (No Break)" else "Apply Break",
                    fontWeight = FontWeight.Black
                )
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SavedRideStartTimeDialog(
    ride: SavedRide,
    nowMillis: Long,
    onSelectOffsetHours: (Int) -> Unit,
    onSelectCustomDeparture: (Long, Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var pickedDateMillis by remember { mutableStateOf<Long?>(null) }

    if (!showDatePicker && !showTimePicker) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Ride Start Time", fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Select when this ride starts to update point arrival times, end time, and hourly weather:",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val presets = listOf(
                            0 to "Now",
                            1 to "+1h",
                            2 to "+2h",
                            4 to "+4h",
                            24 to "Tomorrow"
                        )
                        presets.forEach { (hr, label) ->
                            FilterChip(
                                selected = hr == 0 && ride.plannedDepartureMillis == null,
                                onClick = { onSelectOffsetHours(hr) },
                                leadingIcon = {
                                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(14.dp))
                                },
                                label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            )
                        }
                        FilterChip(
                            selected = ride.plannedDepartureMillis != null,
                            onClick = { showDatePicker = true },
                            leadingIcon = {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(14.dp))
                            },
                            label = { Text("Pick Day & Time", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        )
                    }
                    Text(
                        text = CyclingMath.formatRideScheduleSummary(
                            startTimeMillis = ride.effectiveStartMillis(nowMillis),
                            estimatedRidingMinutes = ride.estimatedMinutes,
                            waypoints = ride.waypoints,
                            nowMillis = nowMillis
                        ),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                OutlinedButton(onClick = onDismiss) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showDatePicker) {
        val today = remember { LocalDate.now() }
        val maxDate = remember { today.plusDays(15) }
        val todayUtcMillis = remember { today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = todayUtcMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val d = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    return !d.isBefore(today) && !d.isAfter(maxDate)
                }

                override fun isSelectableYear(year: Int): Boolean = year in today.year..maxDate.year
            }
        )
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = datePickerState.selectedDateMillis
                        if (picked != null) {
                            pickedDateMillis = picked
                            showDatePicker = false
                            showTimePicker = true
                        }
                    }
                ) {
                    Text("Next", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker && pickedDateMillis != null) {
        val pickedDate = Instant.ofEpochMilli(pickedDateMillis!!).atZone(ZoneOffset.UTC).toLocalDate()
        val timePickerState = rememberTimePickerState(initialHour = 8, initialMinute = 0, is24Hour = false)
        val targetZdt = pickedDate.atTime(timePickerState.hour, timePickerState.minute).atZone(ZoneId.systemDefault())
        val isPast = Duration.between(ZonedDateTime.now(), targetZdt).toMinutes() < 0

        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Ride Start Time", fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimePicker(state = timePickerState)
                    if (isPast) {
                        Text(
                            text = "That time has already passed.",
                            color = HeadwindRed,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSelectCustomDeparture(pickedDate.toEpochDay(), timePickerState.hour, timePickerState.minute)
                    },
                    enabled = !isPast
                ) {
                    Text("Apply", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = onDismiss) {
                    Text("Cancel", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

// ============================================================================
// TAB 2: COMPACT EXPANDABLE OPTIONS (REQUIREMENTS 3 & 5)
// ============================================================================
@Composable
private fun OptionsTab(
    displayMode: DisplayMode,
    mappingOption: MappingOption,
    mapStyleOption: MapStyleOption,
    weatherApiOption: WeatherApiOption,
    cameraFeedOption: CameraFeedOption,
    units: UnitPreferences,
    confirmWaypointDelete: Boolean,
    savedRidePointLayout: SavedRidePointLayout,
    stravaClientId: String,
    stravaClientSecret: String,
    stravaConnected: Boolean,
    stravaAthleteName: String,
    weatherApiKey: String,
    openWeatherMapKey: String,
    windyApiKey: String,
    onCloseOptions: () -> Unit,
    onDisplayModeSelected: (DisplayMode) -> Unit,
    onMappingOptionSelected: (MappingOption) -> Unit,
    onMapStyleSelected: (MapStyleOption) -> Unit,
    onWeatherApiSelected: (WeatherApiOption) -> Unit,
    onCameraFeedSelected: (CameraFeedOption) -> Unit,
    onTempUnitSelected: (TempUnit) -> Unit,
    onSpeedUnitSelected: (SpeedUnit) -> Unit,
    onDistanceUnitSelected: (DistanceUnit) -> Unit,
    onElevationUnitSelected: (ElevationUnit) -> Unit,
    onConfirmWaypointDeleteChanged: (Boolean) -> Unit,
    onSavedRidePointLayoutSelected: (SavedRidePointLayout) -> Unit,
    onConnectStrava: (String, String) -> Unit,
    onDisconnectStrava: () -> Unit,
    onSaveApiKeys: (String, String, String) -> Unit
) {
    var expandedSection by remember { mutableStateOf<String?>(null) }
    var showOptionalApiKeys by remember { mutableStateOf(false) }

    var localStravaClientId by remember(stravaClientId) { mutableStateOf(stravaClientId) }
    var localStravaClientSecret by remember(stravaClientSecret) { mutableStateOf(stravaClientSecret) }
    var localWeatherApiKey by remember(weatherApiKey) { mutableStateOf(weatherApiKey) }
    var localOwmKey by remember(openWeatherMapKey) { mutableStateOf(openWeatherMapKey) }
    var localWindyKey by remember(windyApiKey) { mutableStateOf(windyApiKey) }

    val toggleSection: (String) -> Unit = { id ->
        expandedSection = if (expandedSection == id) null else id
    }

    BackHandler {
        onCloseOptions()
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = navBarBottom + 10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = onCloseOptions,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Back", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }

                Text(
                    text = "OPTIONS",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 0.8.sp
                )
            }
        }

        // 1. Display Modes (Dark Obsidian, OLED Pure Black, Warm Linen, and Feels Like)
        item {
            ExpandableOptionSection(
                title = "Display & Theme",
                icon = displayModeIcon(displayMode),
                summaryBadge = displayMode.label,
                expanded = expandedSection == "display",
                onToggle = { toggleSection("display") }
            ) {
                DisplayMode.entries.forEach { mode ->
                    SelectableOptionRow(
                        title = mode.label,
                        badge = mode.shortLabel,
                        description = mode.description,
                        isSelected = displayMode == mode,
                        onClick = { onDisplayModeSelected(mode) }
                    )
                }
            }
        }

        // 2. Measurement Units
        item {
            ExpandableOptionSection(
                title = "Measurement Units",
                icon = Icons.Default.Straighten,
                summaryBadge = units.shortSummary(),
                expanded = expandedSection == "units",
                onToggle = { toggleSection("units") }
            ) {
                UnitChoiceRow(
                    categoryLabel = "Temperature",
                    options = listOf(
                        Triple("°F", units.tempUnit == TempUnit.FAHRENHEIT) { onTempUnitSelected(TempUnit.FAHRENHEIT) },
                        Triple("°C", units.tempUnit == TempUnit.CELSIUS) { onTempUnitSelected(TempUnit.CELSIUS) },
                        Triple("Both", units.tempUnit == TempUnit.BOTH) { onTempUnitSelected(TempUnit.BOTH) }
                    )
                )
                UnitChoiceRow(
                    categoryLabel = "Wind & Speed",
                    options = listOf(
                        Triple("mph", units.speedUnit == SpeedUnit.MPH) { onSpeedUnitSelected(SpeedUnit.MPH) },
                        Triple("km/h", units.speedUnit == SpeedUnit.KMH) { onSpeedUnitSelected(SpeedUnit.KMH) },
                        Triple("Both", units.speedUnit == SpeedUnit.BOTH) { onSpeedUnitSelected(SpeedUnit.BOTH) }
                    )
                )
                UnitChoiceRow(
                    categoryLabel = "Route Distance",
                    options = listOf(
                        Triple("Miles", units.distanceUnit == DistanceUnit.MILES) { onDistanceUnitSelected(DistanceUnit.MILES) },
                        Triple("Km", units.distanceUnit == DistanceUnit.KILOMETERS) { onDistanceUnitSelected(DistanceUnit.KILOMETERS) },
                        Triple("Both", units.distanceUnit == DistanceUnit.BOTH) { onDistanceUnitSelected(DistanceUnit.BOTH) }
                    )
                )
                UnitChoiceRow(
                    categoryLabel = "Climb / Elevation",
                    options = listOf(
                        Triple("Feet", units.elevationUnit == ElevationUnit.FEET) { onElevationUnitSelected(ElevationUnit.FEET) },
                        Triple("Meters", units.elevationUnit == ElevationUnit.METERS) { onElevationUnitSelected(ElevationUnit.METERS) },
                        Triple("Both", units.elevationUnit == ElevationUnit.BOTH) { onElevationUnitSelected(ElevationUnit.BOTH) }
                    )
                )
            }
        }

        // 3. Map Engine & Layer Style
        item {
            ExpandableOptionSection(
                title = "Map Engine & Default Layer",
                icon = Icons.Default.Map,
                summaryBadge = "${mappingOption.title.substringBefore(" (")} • ${mapStyleOption.label}",
                expanded = expandedSection == "map",
                onToggle = { toggleSection("map") }
            ) {
                MappingOption.entries.forEach { option ->
                    SelectableOptionRow(
                        title = option.title,
                        badge = option.badge,
                        description = option.description,
                        isSelected = mappingOption == option,
                        onClick = { onMappingOptionSelected(option) }
                    )
                }

                UnitChoiceRow(
                    categoryLabel = "Default Map Layer",
                    options = MapStyleOption.entries.map { style ->
                        Triple(style.label, mapStyleOption == style) { onMapStyleSelected(style) }
                    }
                )
            }
        }

        // 4. Weather & Camera Sources (+ Optional API Keys tucked cleanly inside)
        item {
            ExpandableOptionSection(
                title = "Weather & Camera Providers",
                icon = Icons.Default.Cloud,
                summaryBadge = "${weatherApiOption.title.substringBefore(" ")} • ${cameraFeedOption.title.substringBefore(" ")}",
                expanded = expandedSection == "providers",
                onToggle = { toggleSection("providers") }
            ) {
                Text(
                    text = "Weather Forecast Engine",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                WeatherApiOption.entries.forEach { option ->
                    SelectableOptionRow(
                        title = option.localizedTitle(units.distanceUnit),
                        badge = option.badge,
                        description = option.localizedDescription(units.distanceUnit),
                        isSelected = weatherApiOption == option,
                        onClick = { onWeatherApiSelected(option) }
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Text(
                    text = "Roadside Camera Source (<5 mi proximity)",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                CameraFeedOption.entries.forEach { option ->
                    SelectableOptionRow(
                        title = option.title,
                        badge = option.badge,
                        description = option.description,
                        isSelected = cameraFeedOption == option,
                        onClick = { onCameraFeedSelected(option) }
                    )
                }

                OutlinedButton(
                    onClick = { showOptionalApiKeys = !showOptionalApiKeys },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (showOptionalApiKeys) "Hide Optional API Keys" else "Configure Optional API Keys",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                AnimatedVisibility(visible = showOptionalApiKeys) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = localWeatherApiKey,
                            onValueChange = { localWeatherApiKey = it },
                            label = { Text("WeatherAPI.com Key (Optional)", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = localOwmKey,
                            onValueChange = { localOwmKey = it },
                            label = { Text("OpenWeatherMap Key (Optional)", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = localWindyKey,
                            onValueChange = { localWindyKey = it },
                            label = { Text("Windy Webcams v3 Key (Optional)", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Button(
                            onClick = { onSaveApiKeys(localWeatherApiKey, localOwmKey, localWindyKey) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Save Keys", fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }

        // 5. Route Planner & Strava Integration
        item {
            val stravaSummary = if (stravaConnected) "Strava Linked" else savedRidePointLayout.label
            ExpandableOptionSection(
                title = "Route Preferences & Strava",
                icon = Icons.Default.Route,
                summaryBadge = stravaSummary,
                expanded = expandedSection == "route_strava",
                onToggle = { toggleSection("route_strava") }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Confirm Point & Route Deletion",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Ask before removing points or clearing your map",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = confirmWaypointDelete,
                        onCheckedChange = onConfirmWaypointDeleteChanged
                    )
                }

                UnitChoiceRow(
                    categoryLabel = "Saved Ride Point Breakdown Layout",
                    options = listOf(
                        Triple("Stacked List", savedRidePointLayout == SavedRidePointLayout.VERTICAL_LIST) {
                            onSavedRidePointLayoutSelected(SavedRidePointLayout.VERTICAL_LIST)
                        },
                        Triple("Side-Scrolling Cards", savedRidePointLayout == SavedRidePointLayout.HORIZONTAL_CARDS) {
                            onSavedRidePointLayoutSelected(SavedRidePointLayout.HORIZONTAL_CARDS)
                        }
                    )
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Text(
                    text = "Strava Route Sync",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Create a free API app at strava.com/settings/api (Callback Domain: localhost).",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (stravaConnected) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TailwindGreen.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, TailwindGreen.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Connected as ${stravaAthleteName.ifBlank { "Strava Athlete" }}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TailwindGreen,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = onDisconnectStrava,
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Disconnect", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = localStravaClientId,
                    onValueChange = { localStravaClientId = it },
                    label = { Text("Strava Client ID", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                OutlinedTextField(
                    value = localStravaClientSecret,
                    onValueChange = { localStravaClientSecret = it },
                    label = { Text("Strava Client Secret", fontSize = 12.sp) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                Button(
                    onClick = { onConnectStrava(localStravaClientId, localStravaClientSecret) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        if (stravaConnected) "Reconnect Strava" else "Save & Connect Strava",
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandableOptionSection(
    title: String,
    icon: ImageVector,
    summaryBadge: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (expanded) 1.5.dp else 1.dp,
            color = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = title,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = summaryBadge,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .widthIn(max = 138.dp)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(2.dp))
                    content()
                }
            }
        }
    }
}

@Composable
private fun StravaRoutesPickerDialog(
    routes: List<StravaRouteSummary>,
    isLoading: Boolean,
    units: UnitPreferences,
    onSelectRoute: (StravaRouteSummary) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("My Strava Routes", fontWeight = FontWeight.Black) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(
                        text = "Loading your Strava routes...",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (routes.isEmpty()) {
                    Text(
                        text = "No saved Strava routes found on this account.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(routes, key = { it.id }) { route ->
                            val miles = route.distanceMeters * 0.000621371
                            val elevFeet = (route.elevationGainMeters * 3.28084).roundToInt()
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectRoute(route) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = route.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${CyclingMath.formatDistance(miles, units)} • Gain ${CyclingMath.formatElevation(elevFeet, units)}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun ControlSubheader(text: String) {
    Text(
        text = text,
        fontSize = 10.sp,
        fontWeight = FontWeight.Black,
        color = MaterialTheme.colorScheme.primary,
        letterSpacing = 0.6.sp,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}

@Composable
private fun UnitChoiceRow(
    categoryLabel: String,
    options: List<Triple<String, Boolean, () -> Unit>>
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = categoryLabel,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (label, selected, onClick) ->
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onClick() },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectableOptionRow(
    title: String,
    badge: String,
    description: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RadioButton(
                selected = isSelected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = badge,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = description,
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 14.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}
