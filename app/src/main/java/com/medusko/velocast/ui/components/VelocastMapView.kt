package com.medusko.velocast.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Point
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.view.MotionEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.medusko.velocast.model.*
import com.medusko.velocast.ui.theme.AccentBlue
import com.medusko.velocast.ui.theme.CrosswindAmber
import com.medusko.velocast.ui.theme.HeadwindRed
import com.medusko.velocast.ui.theme.RouteBlue
import com.medusko.velocast.ui.theme.TailwindGreen
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.ITileSource
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

private class DragTouchTracker {
    var activeIndex: Int? = null
    var downX: Float = 0f
    var downY: Float = 0f
    var isDragging: Boolean = false
    val waypointMarkers: MutableList<Marker> = mutableListOf()
    var routeLine: Polyline? = null
    var casingLine: Polyline? = null
}

@SuppressLint("ClickableViewAccessibility")
@Composable
fun VelocastMapView(
    mappingOption: MappingOption,
    mapStyleOption: MapStyleOption,
    waypoints: List<RouteWaypoint>,
    routeGeometry: List<Pair<Double, Double>>,
    cameras: List<PublicCameraFeed>,
    showCamerasOnMap: Boolean,
    units: UnitPreferences,
    isEditable: Boolean = true,
    initialCenterLatLon: Pair<Double, Double>? = null,
    fitBoundsKey: String? = null,
    onMapStyleSelected: (MapStyleOption) -> Unit,
    onMapTapAddWaypoint: (Double, Double) -> Unit = { _, _ -> },
    onWaypointDragged: (index: Int, newLat: Double, newLon: Double, mergedOntoFirst: Boolean) -> Unit = { _, _, _, _ -> },
    onUseFirstPointAsLast: () -> Unit = {},
    onDeleteWaypointAt: ((Int) -> Unit)? = null,
    onCameraMarkerSelected: (PublicCameraFeed) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = context.resources.displayMetrics.density

    val currentWaypoints by rememberUpdatedState(waypoints)
    val currentEditable by rememberUpdatedState(isEditable)
    val currentOnTap by rememberUpdatedState(onMapTapAddWaypoint)
    val currentOnDragged by rememberUpdatedState(onWaypointDragged)
    val currentOnCam by rememberUpdatedState(onCameraMarkerSelected)

    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var selectedWaypointIndex by remember { mutableStateOf<Int?>(null) }
    var showInfoHint by remember { mutableStateOf(false) }
    var lastCenteredGps by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var lastFittedKey by remember { mutableStateOf<String?>(null) }
    val dragTracker = remember { DragTouchTracker() }

    val selectedWaypointPopup = selectedWaypointIndex?.let { idx -> waypoints.getOrNull(idx) }

    DisposableEffect(context) {
        Configuration.getInstance().userAgentValue = "VelocastCyclingWeather/1.0 (https://medusko.com)"
        onDispose { }
    }

    LaunchedEffect(initialCenterLatLon, waypoints.isEmpty()) {
        val mv = mapViewRef ?: return@LaunchedEffect
        if (waypoints.isEmpty() && initialCenterLatLon != null && initialCenterLatLon != lastCenteredGps) {
            lastCenteredGps = initialCenterLatLon
            mv.controller.setZoom(12.5)
            mv.controller.animateTo(GeoPoint(initialCenterLatLon.first, initialCenterLatLon.second))
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(if (isEditable) 380.dp else 300.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp)),
                factory = { ctx ->
                    MapView(ctx).apply {
                        mapViewRef = this
                        setTileSource(resolveTileSource(mappingOption, mapStyleOption))
                        setMultiTouchControls(true)
                        setBuiltInZoomControls(false)
                        controller.setZoom(12.2)
                        val startLat = waypoints.firstOrNull()?.latitude ?: initialCenterLatLon?.first ?: 37.42907
                        val startLon = waypoints.firstOrNull()?.longitude ?: initialCenterLatLon?.second ?: -122.25494
                        controller.setCenter(GeoPoint(startLat, startLon))

                        val tmpPt = Point()
                        val firstPt = Point()

                        setOnTouchListener { v, event ->
                            if (!currentEditable) {
                                // In read-only summary mode, allow single-finger vertical page scrolling to reach the graph
                                if (event.pointerCount > 1) {
                                    v.parent?.requestDisallowInterceptTouchEvent(true)
                                }
                                return@setOnTouchListener false
                            }

                            v.parent?.requestDisallowInterceptTouchEvent(true)

                            if (event.pointerCount > 1) {
                                dragTracker.activeIndex = null
                                dragTracker.isDragging = false
                                return@setOnTouchListener false
                            }

                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN -> {
                                    var hitIdx: Int? = null
                                    val hitRadiusPx = 28f * density
                                    for (i in dragTracker.waypointMarkers.indices.reversed()) {
                                        val m = dragTracker.waypointMarkers[i]
                                        projection.toPixels(m.position, tmpPt)
                                        val d = hypot(event.x - tmpPt.x, event.y - tmpPt.y)
                                        if (d <= hitRadiusPx) {
                                            hitIdx = i
                                            break
                                        }
                                    }
                                    if (hitIdx != null) {
                                        dragTracker.activeIndex = hitIdx
                                        dragTracker.downX = event.x
                                        dragTracker.downY = event.y
                                        dragTracker.isDragging = false
                                        return@setOnTouchListener true
                                    }
                                    false
                                }

                                MotionEvent.ACTION_MOVE -> {
                                    val idx = dragTracker.activeIndex ?: return@setOnTouchListener false
                                    val distMoved = hypot(event.x - dragTracker.downX, event.y - dragTracker.downY)
                                    if (!dragTracker.isDragging && distMoved >= 10f * density) {
                                        dragTracker.isDragging = true
                                        selectedWaypointIndex = null
                                        showInfoHint = false
                                    }
                                    if (dragTracker.isDragging) {
                                        val gp = projection.fromPixels(event.x.toInt(), event.y.toInt())
                                        val newPos = GeoPoint(gp.latitude, gp.longitude)
                                        dragTracker.waypointMarkers.getOrNull(idx)?.position = newPos
                                        val previewPts = dragTracker.waypointMarkers.map { it.position }
                                        if (previewPts.size >= 2) {
                                            dragTracker.casingLine?.setPoints(previewPts)
                                            dragTracker.routeLine?.setPoints(previewPts)
                                        }
                                        invalidate()
                                    }
                                    true
                                }

                                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                    val idx = dragTracker.activeIndex ?: return@setOnTouchListener false
                                    val wasDragging = dragTracker.isDragging
                                    dragTracker.activeIndex = null
                                    dragTracker.isDragging = false

                                    if (!wasDragging && event.actionMasked == MotionEvent.ACTION_UP) {
                                        showInfoHint = false
                                        selectedWaypointIndex = idx
                                    } else if (wasDragging && event.actionMasked == MotionEvent.ACTION_UP) {
                                        val gp = projection.fromPixels(event.x.toInt(), event.y.toInt())
                                        val wps = currentWaypoints
                                        var mergedOntoFirst = false
                                        if (idx > 0 && wps.isNotEmpty()) {
                                            val firstWp = wps[0]
                                            projection.toPixels(GeoPoint(firstWp.latitude, firstWp.longitude), firstPt)
                                            val pxDist = hypot(event.x - firstPt.x, event.y - firstPt.y)
                                            val miDist = CyclingMath.haversineMiles(
                                                firstWp.latitude,
                                                firstWp.longitude,
                                                gp.latitude,
                                                gp.longitude
                                            )
                                            mergedOntoFirst = pxDist <= 44f * density || miDist <= 0.16
                                        }
                                        currentOnDragged(idx, gp.latitude, gp.longitude, mergedOntoFirst)
                                    }
                                    true
                                }

                                else -> false
                            }
                        }
                    }
                },
                update = { mapView ->
                    mapViewRef = mapView
                    val desiredSource = resolveTileSource(mappingOption, mapStyleOption)
                    if (mapView.tileProvider.tileSource.name() != desiredSource.name()) {
                        mapView.setTileSource(desiredSource)
                    }

                    if (dragTracker.isDragging) {
                        return@AndroidView
                    }

                    mapView.overlays.clear()
                    dragTracker.waypointMarkers.clear()
                    dragTracker.routeLine = null
                    dragTracker.casingLine = null

                    // 1. Tap listener overlay (adds waypoint only when editable)
                    val eventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                            if (p != null) {
                                showInfoHint = false
                                if (selectedWaypointIndex != null) {
                                    selectedWaypointIndex = null
                                    return true
                                }
                                if (currentEditable) {
                                    currentOnTap(p.latitude, p.longitude)
                                    return true
                                }
                            }
                            return false
                        }

                        override fun longPressHelper(p: GeoPoint?): Boolean = false
                    })
                    mapView.overlays.add(eventsOverlay)

                    // 2. Blue Route Polyline (replaces orange so it never looks like crosswind)
                    val polyPoints = if (routeGeometry.size >= 2) {
                        routeGeometry.map { GeoPoint(it.first, it.second) }
                    } else {
                        waypoints.map { GeoPoint(it.latitude, it.longitude) }
                    }
                    if (polyPoints.size >= 2) {
                        val casing = Polyline(mapView).apply {
                            setPoints(polyPoints)
                            outlinePaint.color = AndroidColor.parseColor("#08142C")
                            outlinePaint.strokeWidth = 17f
                            outlinePaint.strokeCap = Paint.Cap.ROUND
                            outlinePaint.strokeJoin = Paint.Join.ROUND
                            outlinePaint.isAntiAlias = true
                        }
                        val line = Polyline(mapView).apply {
                            setPoints(polyPoints)
                            outlinePaint.color = AndroidColor.parseColor("#2979FF")
                            outlinePaint.strokeWidth = 10.5f
                            outlinePaint.strokeCap = Paint.Cap.ROUND
                            outlinePaint.strokeJoin = Paint.Join.ROUND
                            outlinePaint.isAntiAlias = true
                        }
                        dragTracker.casingLine = casing
                        dragTracker.routeLine = line
                        mapView.overlays.add(casing)
                        mapView.overlays.add(line)
                    }

                    // 3. Camera Markers (only within 5 miles when toggled ON)
                    if (showCamerasOnMap) {
                        val camIcon = createCameraMarkerDrawable(context)
                        cameras
                            .filter { it.distanceMiles <= CyclingMath.CAMERA_PROXIMITY_LIMIT_MILES }
                            .forEach { cam ->
                                val camMarker = Marker(mapView).apply {
                                    position = GeoPoint(cam.latitude, cam.longitude)
                                    icon = camIcon
                                    infoWindow = null
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                    setOnMarkerClickListener { _, _ ->
                                        currentOnCam(cam)
                                        true
                                    }
                                }
                                mapView.overlays.add(camMarker)
                            }
                    }

                    // 4. Waypoint Markers
                    waypoints.forEachIndexed { idx, wp ->
                        val bikeDrawable = createBikeWaypointMarkerDrawable(
                            context = context,
                            pointNumber = idx + 1,
                            impact = wp.windImpact
                        )
                        val marker = Marker(mapView).apply {
                            position = GeoPoint(wp.latitude, wp.longitude)
                            icon = bikeDrawable
                            infoWindow = null
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            setOnMarkerClickListener { _, _ ->
                                showInfoHint = false
                                selectedWaypointIndex = idx
                                true
                            }
                        }
                        dragTracker.waypointMarkers.add(marker)
                        mapView.overlays.add(marker)
                    }

                    if (!isEditable && fitBoundsKey != null && fitBoundsKey != lastFittedKey && polyPoints.size >= 2) {
                        lastFittedKey = fitBoundsKey
                        val minLat = polyPoints.minOf { it.latitude }
                        val maxLat = polyPoints.maxOf { it.latitude }
                        val minLon = polyPoints.minOf { it.longitude }
                        val maxLon = polyPoints.maxOf { it.longitude }
                        val latPad = max(0.008, (maxLat - minLat) * 0.22)
                        val lonPad = max(0.008, (maxLon - minLon) * 0.22)
                        val bbox = BoundingBox(
                            min(85.0, maxLat + latPad),
                            min(180.0, maxLon + lonPad),
                            max(-85.0, minLat - latPad),
                            max(-180.0, minLon - lonPad)
                        )
                        mapView.post {
                            try {
                                mapView.zoomToBoundingBox(bbox, true)
                            } catch (_: Exception) {
                            }
                        }
                    } else if (isEditable && waypoints.size == 1) {
                        val focus = waypoints.first()
                        mapView.controller.animateTo(GeoPoint(focus.latitude, focus.longitude))
                    }
                    mapView.invalidate()
                }
            )

            // Top-Left: Point Count HUD
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xEC0B1220),
                border = BorderStroke(1.dp, RouteBlue.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Map,
                        contentDescription = null,
                        tint = AccentBlue,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (isEditable) "${waypoints.size}/${CyclingMath.MAX_WAYPOINTS} pts" else "${waypoints.size} pts",
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Top-Right: Map Type Selector (Regular, Street, Topograph)
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xEC0B1220),
                border = BorderStroke(1.dp, Color(0xFF2D3952))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = "Map Type",
                        tint = AccentBlue,
                        modifier = Modifier
                            .padding(start = 4.dp, end = 2.dp)
                            .size(13.dp)
                    )
                    MapStyleOption.entries.forEach { style ->
                        val selected = mapStyleOption == style
                        Surface(
                            modifier = Modifier.clickable { onMapStyleSelected(style) },
                            shape = RoundedCornerShape(6.dp),
                            color = if (selected) RouteBlue else Color.Transparent
                        ) {
                            Text(
                                text = style.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else Color(0xFFD6DCE8),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Bottom-Left: (i) Information Button (replaces permanent bottom disclaimer bar)
            if (selectedWaypointPopup == null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .widthIn(max = 265.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AnimatedVisibility(visible = showInfoHint) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xF20E1626),
                            border = BorderStroke(1.dp, AccentBlue.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isEditable) {
                                        "Tap map to add up to ${CyclingMath.MAX_WAYPOINTS} bike points. Drag any point to move it, drop a point onto Point 1 to complete a loop, or tap the crosshair button to recenter on your route."
                                    } else {
                                        "Read-only ride map. Tap any point marker for arrival wind and temperature, use +/- or the crosshair button to zoom and recenter, or tap Edit Route to modify waypoints."
                                    },
                                    color = Color(0xFFE5ECF6),
                                    fontSize = 10.5.sp,
                                    lineHeight = 14.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Hide Map Tips",
                                    tint = Color(0xFF9CA6BA),
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable { showInfoHint = false }
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(34.dp)
                            .clickable { showInfoHint = !showInfoHint },
                        shape = CircleShape,
                        color = Color(0xEC0B1220),
                        border = BorderStroke(
                            1.dp,
                            if (showInfoHint) AccentBlue else Color(0xFF334360)
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Map Instructions",
                                tint = if (showInfoHint) AccentBlue else Color(0xFFD6DCE8),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            // Bottom-Right: Recenter Route Button + +/- Zoom Buttons
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xEC0B1220),
                    border = BorderStroke(1.dp, AccentBlue.copy(alpha = 0.65f))
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clickable {
                                recenterMapOnRoute(
                                    mapView = mapViewRef,
                                    waypoints = waypoints,
                                    routeGeometry = routeGeometry,
                                    fallbackLatLon = initialCenterLatLon
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CenterFocusStrong,
                            contentDescription = "Recenter Route",
                            tint = AccentBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xEC0B1220),
                    border = BorderStroke(1.dp, Color(0xFF334360))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clickable { mapViewRef?.controller?.zoomIn() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Zoom In",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.width(24.dp),
                            thickness = 0.8.dp,
                            color = Color(0xFF2D3952)
                        )
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clickable { mapViewRef?.controller?.zoomOut() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Zoom Out",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // Waypoint Popup Card (includes "Use as Last Point" when tapping Point 1!)
            AnimatedVisibility(
                visible = selectedWaypointPopup != null,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 10.dp, end = 56.dp)
            ) {
                selectedWaypointPopup?.let { wp ->
                    val w = wp.weather
                    val impactCol = when (wp.windImpact) {
                        WindImpact.TAILWIND -> TailwindGreen
                        WindImpact.HEADWIND -> HeadwindRed
                        WindImpact.CROSSWIND -> CrosswindAmber
                        WindImpact.CALM -> AccentBlue
                    }
                    val canCompleteLoopFromFirst = isEditable &&
                            wp.index == 0 &&
                            waypoints.size in 2 until CyclingMath.MAX_WAYPOINTS &&
                            CyclingMath.haversineMiles(
                                waypoints.first().latitude,
                                waypoints.first().longitude,
                                waypoints.last().latitude,
                                waypoints.last().longitude
                            ) > 0.08

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xF50E1626),
                        border = BorderStroke(1.5.dp, impactCol)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 11.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(shape = CircleShape, color = impactCol) {
                                        Box(
                                            modifier = Modifier.size(24.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.DirectionsBike,
                                                contentDescription = null,
                                                tint = Color(0xFF0B1220),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Pt ${wp.index + 1}: ${wp.label}",
                                            color = Color.White,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 12.5.sp,
                                            maxLines = 1
                                        )
                                        val weatherLine = if (w != null) {
                                            "${CyclingMath.formatTemp(w.temperatureF, units)} • ${CyclingMath.formatSpeed(w.windSpeedMph, units)} ${w.windCardinal} (${wp.windImpact.label})"
                                        } else {
                                            "ETA ${wp.etaLabel} • ${CyclingMath.formatDistance(wp.distanceFromStartMiles, units)}"
                                        }
                                        Text(
                                            text = weatherLine,
                                            color = impactCol,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isEditable && onDeleteWaypointAt != null) {
                                        IconButton(
                                            onClick = {
                                                val idxToRemove = wp.index
                                                selectedWaypointIndex = null
                                                onDeleteWaypointAt(idxToRemove)
                                            },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete Point",
                                                tint = HeadwindRed,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { selectedWaypointIndex = null },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Close Popup",
                                            tint = Color(0xFF9CA6BA),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            wp.overlapShiftSummary?.let { shiftNote ->
                                Text(
                                    text = shiftNote,
                                    color = Color(0xFF93C5FD),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 13.sp
                                )
                            }

                            if (canCompleteLoopFromFirst) {
                                Button(
                                    onClick = {
                                        selectedWaypointIndex = null
                                        onUseFirstPointAsLast()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(32.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RouteBlue,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Loop,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Set as Last Point (Complete Loop)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun recenterMapOnRoute(
    mapView: MapView?,
    waypoints: List<RouteWaypoint>,
    routeGeometry: List<Pair<Double, Double>>,
    fallbackLatLon: Pair<Double, Double>?
) {
    val mv = mapView ?: return
    val pts = when {
        routeGeometry.size >= 2 -> routeGeometry.map { GeoPoint(it.first, it.second) }
        waypoints.isNotEmpty() -> waypoints.map { GeoPoint(it.latitude, it.longitude) }
        else -> emptyList()
    }
    if (pts.size >= 2) {
        val minLat = pts.minOf { it.latitude }
        val maxLat = pts.maxOf { it.latitude }
        val minLon = pts.minOf { it.longitude }
        val maxLon = pts.maxOf { it.longitude }
        if ((maxLat - minLat) < 0.0005 && (maxLon - minLon) < 0.0005) {
            mv.controller.setZoom(14.5)
            mv.controller.animateTo(pts.first())
        } else {
            val latPad = max(0.008, (maxLat - minLat) * 0.22)
            val lonPad = max(0.008, (maxLon - minLon) * 0.22)
            val bbox = BoundingBox(
                min(85.0, maxLat + latPad),
                min(180.0, maxLon + lonPad),
                max(-85.0, minLat - latPad),
                max(-180.0, minLon - lonPad)
            )
            try {
                mv.zoomToBoundingBox(bbox, true)
            } catch (_: Exception) {
                mv.controller.animateTo(pts.first())
            }
        }
    } else if (pts.size == 1) {
        mv.controller.setZoom(13.8)
        mv.controller.animateTo(pts.first())
    } else {
        val target = fallbackLatLon ?: Pair(37.42907, -122.25494)
        mv.controller.setZoom(12.5)
        mv.controller.animateTo(GeoPoint(target.first, target.second))
    }
}

private fun resolveTileSource(
    mappingOption: MappingOption,
    styleOption: MapStyleOption
): ITileSource {
    return when (mappingOption) {
        MappingOption.OPEN_FREE_MAP -> {
            when (styleOption) {
                MapStyleOption.REGULAR -> object : OnlineTileSourceBase(
                    "OpenFreeMap_Regular_v2",
                    0, 18, 256, "",
                    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/")
                ) {
                    override fun getTileURLString(pMapTileIndex: Long): String {
                        val z = MapTileIndex.getZoom(pMapTileIndex)
                        val x = MapTileIndex.getX(pMapTileIndex)
                        val y = MapTileIndex.getY(pMapTileIndex)
                        return "$baseUrl$z/$y/$x"
                    }
                }
                MapStyleOption.STREET -> XYTileSource(
                    "OpenFreeMap_Street",
                    0, 19, 256, ".png",
                    arrayOf(
                        "https://a.tile.openstreetmap.fr/hot/",
                        "https://b.tile.openstreetmap.fr/hot/"
                    )
                )
                MapStyleOption.TOPOGRAPHIC -> object : OnlineTileSourceBase(
                    "OpenFreeMap_Topo",
                    0, 18, 256, "",
                    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Topo_Map/MapServer/tile/")
                ) {
                    override fun getTileURLString(pMapTileIndex: Long): String {
                        val z = MapTileIndex.getZoom(pMapTileIndex)
                        val x = MapTileIndex.getX(pMapTileIndex)
                        val y = MapTileIndex.getY(pMapTileIndex)
                        return "$baseUrl$z/$y/$x"
                    }
                }
            }
        }
        MappingOption.OSMDROID -> {
            when (styleOption) {
                MapStyleOption.REGULAR -> TileSourceFactory.MAPNIK
                MapStyleOption.STREET -> XYTileSource(
                    "CyclOSM_Street",
                    0, 19, 256, ".png",
                    arrayOf(
                        "https://a.tile-cyclosm.openstreetmap.fr/cyclosm/",
                        "https://b.tile-cyclosm.openstreetmap.fr/cyclosm/",
                        "https://c.tile-cyclosm.openstreetmap.fr/cyclosm/"
                    )
                )
                MapStyleOption.TOPOGRAPHIC -> TileSourceFactory.OpenTopo
            }
        }
    }
}

private fun createBikeWaypointMarkerDrawable(
    context: Context,
    pointNumber: Int,
    impact: WindImpact
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (38f * density).toInt().coerceAtLeast(48)
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    val strokeColor = when (impact) {
        WindImpact.TAILWIND -> AndroidColor.parseColor("#00C853")
        WindImpact.HEADWIND -> AndroidColor.parseColor("#FF3D57")
        WindImpact.CROSSWIND -> AndroidColor.parseColor("#FFAB00")
        WindImpact.CALM -> AndroidColor.parseColor("#38BDF8")
    }

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#0A1324")
        style = Paint.Style.FILL
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = strokeColor
        style = Paint.Style.STROKE
        strokeWidth = 2.6f * density
    }

    val cx = sizePx * 0.5f
    val cy = sizePx * 0.5f
    val r = sizePx * 0.42f
    canvas.drawCircle(cx, cy, r, bgPaint)
    canvas.drawCircle(cx, cy, r, borderPaint)

    val bikePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#F1F5F9")
        style = Paint.Style.STROKE
        strokeWidth = 1.8f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val wy = cy + sizePx * 0.08f
    val rwX = cx - sizePx * 0.14f
    val fwX = cx + sizePx * 0.14f
    val wr = sizePx * 0.09f
    canvas.drawCircle(rwX, wy, wr, bikePaint)
    canvas.drawCircle(fwX, wy, wr, bikePaint)

    val frame = Path().apply {
        moveTo(rwX, wy)
        lineTo(cx - sizePx * 0.02f, wy)
        lineTo(cx + sizePx * 0.08f, wy - sizePx * 0.13f)
        lineTo(cx - sizePx * 0.06f, wy - sizePx * 0.13f)
        close()
        moveTo(cx + sizePx * 0.08f, wy - sizePx * 0.15f)
        lineTo(fwX, wy)
    }
    canvas.drawPath(frame, bikePaint)

    val badgeR = sizePx * 0.20f
    val bx = sizePx - badgeR - 1f * density
    val by = badgeR + 1f * density
    val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = strokeColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(bx, by, badgeR, badgeFill)

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#08111E")
        textSize = 9.5f * density
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    val textY = by - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(pointNumber.toString(), bx, textY, textPaint)

    return BitmapDrawable(context.resources, bmp)
}

private fun createCameraMarkerDrawable(context: Context): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (32f * density).toInt().coerceAtLeast(40)
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    val rect = RectF(2f * density, 4f * density, sizePx - 2f * density, sizePx - 4f * density)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#122238")
        style = Paint.Style.FILL
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#38BDF8")
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
    }
    canvas.drawRoundRect(rect, 7f * density, 7f * density, bgPaint)
    canvas.drawRoundRect(rect, 7f * density, 7f * density, borderPaint)

    val camPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#38BDF8")
        style = Paint.Style.STROKE
        strokeWidth = 1.8f * density
    }
    val bodyRect = RectF(sizePx * 0.22f, sizePx * 0.34f, sizePx * 0.66f, sizePx * 0.66f)
    canvas.drawRoundRect(bodyRect, 2.5f * density, 2.5f * density, camPaint)
    val lensPath = Path().apply {
        moveTo(sizePx * 0.66f, sizePx * 0.43f)
        lineTo(sizePx * 0.80f, sizePx * 0.35f)
        lineTo(sizePx * 0.80f, sizePx * 0.65f)
        lineTo(sizePx * 0.66f, sizePx * 0.57f)
        close()
    }
    canvas.drawPath(lensPath, camPaint)

    return BitmapDrawable(context.resources, bmp)
}
