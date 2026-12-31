package com.medusko.velocast.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medusko.velocast.model.*
import com.medusko.velocast.ui.theme.AccentBlue
import com.medusko.velocast.ui.theme.CrosswindAmber
import com.medusko.velocast.ui.theme.HeadwindRed
import com.medusko.velocast.ui.theme.RouteBlue
import com.medusko.velocast.ui.theme.TailwindGreen
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RideTelemetryGraph(
    waypoints: List<RouteWaypoint>,
    elevationProfile: List<ElevationSample>,
    totalDistanceMiles: Double,
    units: UnitPreferences,
    startTimeMillis: Long = System.currentTimeMillis(),
    renderKey: Long = 0L,
    modifier: Modifier = Modifier
) {
    if (waypoints.size < 2) return

    val maxDist = max(
        totalDistanceMiles,
        max(
            waypoints.maxOfOrNull { it.distanceFromStartMiles } ?: 1.0,
            elevationProfile.maxOfOrNull { it.distanceMiles } ?: 1.0
        )
    ).coerceAtLeast(0.5)

    val elevSamples = remember(waypoints, elevationProfile, renderKey) {
        val wpSamples = waypoints.map {
            ElevationSample(
                distanceMiles = it.distanceFromStartMiles,
                elevationFeet = if (it.elevationFeet > 0) it.elevationFeet else (it.weather?.elevationFeet ?: 0)
            )
        }
        val wpMin = wpSamples.filter { it.elevationFeet > 0 }.minOfOrNull { it.elevationFeet } ?: 0
        val profileHasCorruptZeros = elevationProfile.isNotEmpty() &&
            wpMin > 25 &&
            elevationProfile.count { it.elevationFeet <= 0 } >= max(2, elevationProfile.size / 4)

        if (elevationProfile.size >= 2 && !profileHasCorruptZeros && elevationProfile.any { it.elevationFeet > 0 }) {
            elevationProfile
        } else {
            wpSamples
        }
    }

    val gainLoss = remember(waypoints, elevSamples, renderKey) {
        CyclingMath.computeAscentDescent(waypoints, elevSamples)
    }

    val tempsF = waypoints.map { it.weather?.temperatureF ?: 62.0 }
    val rawMinTemp = tempsF.minOrNull() ?: 55.0
    val rawMaxTemp = tempsF.maxOrNull() ?: 70.0
    val minTempAxis = rawMinTemp - max(2.0, (rawMaxTemp - rawMinTemp) * 0.22)
    val maxTempAxis = rawMaxTemp + max(2.5, (rawMaxTemp - rawMinTemp) * 0.28)

    val elevsFt = elevSamples.map { it.elevationFeet }
    val rawMinElev = elevsFt.minOrNull() ?: 0
    val rawMaxElev = elevsFt.maxOrNull() ?: 1000
    val minElevAxis = (rawMinElev - max(60, ((rawMaxElev - rawMinElev) * 0.12).toInt())).coerceAtLeast(0)
    val maxElevAxis = rawMaxElev + max(150, ((rawMaxElev - rawMinElev) * 0.25).toInt())

    var selectedWaypointIdx by remember(waypoints, renderKey) { mutableIntStateOf(0) }
    val activeWp = waypoints.getOrNull(selectedWaypointIdx.coerceIn(waypoints.indices)) ?: waypoints.first()
    val activeWeather = activeWp.weather

    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val elevStrokeColor = RouteBlue.copy(alpha = 0.55f)
    val elevFillTop = RouteBlue.copy(alpha = 0.28f)
    val elevFillBottom = RouteBlue.copy(alpha = 0.04f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TEMPERATURE, WIND, AND ELEVATION PROFILE",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = "Tap graph to inspect",
                    fontSize = 10.sp,
                    color = onSurfaceVariantColor
                )
            }

            if (gainLoss.maxElevationFeet > 0) {
                Text(
                    text = "Gain +${CyclingMath.formatElevation(gainLoss.totalAscentFeet, units)} • Loss -${CyclingMath.formatElevation(gainLoss.totalDescentFeet, units)} • Peak ${CyclingMath.formatElevation(gainLoss.maxElevationFeet, units)}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = RouteBlue
                )
            }

            // Active Scrubber Telemetry Banner
            val activeImpactColor = impactToColor(activeWp.windImpact)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, activeImpactColor.copy(alpha = 0.65f))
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
                            text = "Pt ${activeWp.index + 1}: ${activeWp.label}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = onSurfaceColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val elevVal = if (activeWp.elevationFeet > 0) activeWp.elevationFeet else (activeWeather?.elevationFeet ?: 0)
                        val etaClock = CyclingMath.formatEtaClock(startTimeMillis, activeWp.arrivalMinutesFromStart)
                        val breakSuffix = if (activeWp.breakMinutes > 0) " • +${CyclingMath.formatDurationCompact(activeWp.breakMinutes)} rest" else ""
                        Text(
                            text = "ETA $etaClock (${activeWp.etaLabel})$breakSuffix • ${CyclingMath.formatDistance(activeWp.distanceFromStartMiles, units)} • Elev ${CyclingMath.formatElevation(elevVal, units)}",
                            fontSize = 10.5.sp,
                            color = onSurfaceVariantColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (activeWeather != null) CyclingMath.formatTemp(activeWeather.temperatureF, units) else "--",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = onSurfaceColor
                        )
                        Text(
                            text = if (activeWeather != null) {
                                "${CyclingMath.formatSpeed(activeWeather.windSpeedMph, units)} ${activeWeather.windCardinal} • ${activeWp.windImpact.label}"
                            } else {
                                activeWp.windImpact.label
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = activeImpactColor
                        )
                    }
                }
            }

            // Dual-Layer Canvas: Superimposed Background Elevation + Wind-Colored Temperature Line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
                    .pointerInput(waypoints, maxDist) {
                        detectTapGestures { offset ->
                            val leftPad = 42.dp.toPx()
                            val rightPad = 46.dp.toPx()
                            val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                            val frac = ((offset.x - leftPad) / plotW).coerceIn(0f, 1f)
                            val targetDist = frac * maxDist
                            val nearest = waypoints.indices.minByOrNull { idx ->
                                abs(waypoints[idx].distanceFromStartMiles - targetDist)
                            } ?: 0
                            selectedWaypointIdx = nearest
                        }
                    }
                    .pointerInput(waypoints, maxDist) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val leftPad = 42.dp.toPx()
                            val rightPad = 46.dp.toPx()
                            val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                            val frac = ((change.position.x - leftPad) / plotW).coerceIn(0f, 1f)
                            val targetDist = frac * maxDist
                            val nearest = waypoints.indices.minByOrNull { idx ->
                                abs(waypoints[idx].distanceFromStartMiles - targetDist)
                            } ?: 0
                            selectedWaypointIdx = nearest
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val leftPad = 42.dp.toPx()
                    val rightPad = 46.dp.toPx()
                    val topPad = 16.dp.toPx()
                    val bottomPad = 26.dp.toPx()

                    val plotW = (size.width - leftPad - rightPad).coerceAtLeast(10f)
                    val plotH = (size.height - topPad - bottomPad).coerceAtLeast(10f)

                    fun xForDist(miles: Double): Float {
                        val ratio = (miles / maxDist).toFloat().coerceIn(0f, 1f)
                        return leftPad + ratio * plotW
                    }

                    fun yForTemp(tempF: Double): Float {
                        val span = (maxTempAxis - minTempAxis).coerceAtLeast(1.0)
                        val ratio = ((tempF - minTempAxis) / span).toFloat().coerceIn(0f, 1f)
                        return topPad + plotH * (1f - ratio)
                    }

                    fun yForElev(elevFt: Int): Float {
                        val span = (maxElevAxis - minElevAxis).coerceAtLeast(50).toFloat()
                        val ratio = ((elevFt - minElevAxis) / span).coerceIn(0f, 1f)
                        // Confine elevation silhouette to bottom 78% of chart so temp curve stands clear
                        return topPad + plotH * (1f - ratio * 0.80f)
                    }

                    // Horizontal Grid Lines
                    for (g in 0..3) {
                        val gy = topPad + (plotH * g / 3f)
                        drawLine(
                            color = gridColor,
                            start = Offset(leftPad, gy),
                            end = Offset(leftPad + plotW, gy),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // 1. Superimposed Background Elevation Silhouette
                    if (elevSamples.size >= 2) {
                        val areaPath = Path().apply {
                            val firstX = xForDist(elevSamples.first().distanceMiles)
                            val firstY = yForElev(elevSamples.first().elevationFeet)
                            moveTo(firstX, topPad + plotH)
                            lineTo(firstX, firstY)
                            for (i in 1 until elevSamples.size) {
                                val sx = xForDist(elevSamples[i].distanceMiles)
                                val sy = yForElev(elevSamples[i].elevationFeet)
                                lineTo(sx, sy)
                            }
                            lineTo(xForDist(elevSamples.last().distanceMiles), topPad + plotH)
                            close()
                        }
                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(elevFillTop, elevFillBottom),
                                startY = topPad,
                                endY = topPad + plotH
                            )
                        )

                        val ridgePath = Path().apply {
                            moveTo(
                                xForDist(elevSamples.first().distanceMiles),
                                yForElev(elevSamples.first().elevationFeet)
                            )
                            for (i in 1 until elevSamples.size) {
                                lineTo(
                                    xForDist(elevSamples[i].distanceMiles),
                                    yForElev(elevSamples[i].elevationFeet)
                                )
                            }
                        }
                        drawPath(
                            path = ridgePath,
                            color = elevStrokeColor,
                            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    // Selected Waypoint Scrubber Line
                    val selWp = waypoints.getOrNull(selectedWaypointIdx.coerceIn(waypoints.indices))
                    if (selWp != null) {
                        val sx = xForDist(selWp.distanceFromStartMiles)
                        drawLine(
                            color = impactToColor(selWp.windImpact).copy(alpha = 0.65f),
                            start = Offset(sx, topPad),
                            end = Offset(sx, topPad + plotH),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }

                    // 2. Foreground Temperature Curve Colored by Wind Impact / Direction
                    for (i in 0 until waypoints.lastIndex) {
                        val a = waypoints[i]
                        val b = waypoints[i + 1]
                        val x1 = xForDist(a.distanceFromStartMiles)
                        val y1 = yForTemp(a.weather?.temperatureF ?: tempsF[i])
                        val x2 = xForDist(b.distanceFromStartMiles)
                        val y2 = yForTemp(b.weather?.temperatureF ?: tempsF[i + 1])

                        val segColorA = impactToColor(a.windImpact)
                        val segColorB = impactToColor(b.windImpact)

                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(segColorA, segColorB),
                                start = Offset(x1, y1),
                                end = Offset(x2, y2)
                            ),
                            start = Offset(x1, y1),
                            end = Offset(x2, y2),
                            strokeWidth = 3.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // 3. Waypoint Nodes & Wind Direction Vector Ticks
                    waypoints.forEachIndexed { idx, wp ->
                        val wx = xForDist(wp.distanceFromStartMiles)
                        val wy = yForTemp(wp.weather?.temperatureF ?: tempsF[idx])
                        val col = impactToColor(wp.windImpact)
                        val isSelected = idx == selectedWaypointIdx

                        // Wind direction arrow tick above node (points in direction wind is blowing toward)
                        wp.weather?.let { w ->
                            val blowTowardRad = Math.toRadians(((w.windDirectionDeg + 180) % 360 - 90).toDouble())
                            val arrowCenterY = (wy - 13.dp.toPx()).coerceAtLeast(topPad + 5.dp.toPx())
                            val len = 5.dp.toPx()
                            val dx = (cos(blowTowardRad) * len).toFloat()
                            val dy = (sin(blowTowardRad) * len).toFloat()
                            drawLine(
                                color = col,
                                start = Offset(wx - dx, arrowCenterY - dy),
                                end = Offset(wx + dx, arrowCenterY + dy),
                                strokeWidth = 1.8.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        drawCircle(
                            color = Color(0xFF0A1220),
                            radius = if (isSelected) 6.5.dp.toPx() else 4.8.dp.toPx(),
                            center = Offset(wx, wy)
                        )
                        drawCircle(
                            color = col,
                            radius = if (isSelected) 4.8.dp.toPx() else 3.3.dp.toPx(),
                            center = Offset(wx, wy)
                        )
                    }

                    // 4. Axis Labels (Left: Temp, Right: Elevation, Bottom: Distance)
                    val axisPaintLeft = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = onSurfaceColor.toArgb()
                        textSize = 9.5.sp.toPx()
                        typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
                        textAlign = android.graphics.Paint.Align.RIGHT
                    }
                    val axisPaintRight = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = RouteBlue.toArgb()
                        textSize = 9.sp.toPx()
                        typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
                        textAlign = android.graphics.Paint.Align.LEFT
                    }
                    val axisPaintBottom = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = onSurfaceVariantColor.toArgb()
                        textSize = 9.5.sp.toPx()
                        typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.NORMAL)
                        textAlign = android.graphics.Paint.Align.CENTER
                    }

                    val shortTempUnits = units.copy(
                        tempUnit = if (units.tempUnit == TempUnit.BOTH) TempUnit.FAHRENHEIT else units.tempUnit
                    )
                    val shortElevUnits = units.copy(
                        elevationUnit = if (units.elevationUnit == ElevationUnit.BOTH) ElevationUnit.FEET else units.elevationUnit
                    )
                    val shortDistUnits = units.copy(
                        distanceUnit = if (units.distanceUnit == DistanceUnit.BOTH) DistanceUnit.MILES else units.distanceUnit
                    )

                    drawContext.canvas.nativeCanvas.apply {
                        // Left Temp labels (avoid overlapping when flat)
                        if (abs(rawMaxTemp - rawMinTemp) >= 1.5) {
                            drawText(
                                CyclingMath.formatTemp(rawMaxTemp, shortTempUnits),
                                leftPad - 8.dp.toPx(),
                                yForTemp(rawMaxTemp) + 3.dp.toPx(),
                                axisPaintLeft
                            )
                            drawText(
                                CyclingMath.formatTemp(rawMinTemp, shortTempUnits),
                                leftPad - 8.dp.toPx(),
                                min(topPad + plotH, yForTemp(rawMinTemp) + 3.dp.toPx()),
                                axisPaintLeft
                            )
                        } else {
                            val midTemp = (rawMaxTemp + rawMinTemp) * 0.5
                            drawText(
                                CyclingMath.formatTemp(midTemp, shortTempUnits),
                                leftPad - 8.dp.toPx(),
                                yForTemp(midTemp) + 3.dp.toPx(),
                                axisPaintLeft
                            )
                        }

                        // Right Elevation labels (avoid overlapping when flat)
                        if (rawMaxElev - rawMinElev >= 40) {
                            drawText(
                                CyclingMath.formatElevation(rawMaxElev, shortElevUnits),
                                leftPad + plotW + 5.dp.toPx(),
                                yForElev(rawMaxElev) + 3.dp.toPx(),
                                axisPaintRight
                            )
                            drawText(
                                CyclingMath.formatElevation(rawMinElev, shortElevUnits),
                                leftPad + plotW + 5.dp.toPx(),
                                topPad + plotH,
                                axisPaintRight
                            )
                        } else {
                            drawText(
                                CyclingMath.formatElevation(rawMaxElev, shortElevUnits),
                                leftPad + plotW + 5.dp.toPx(),
                                yForElev(rawMaxElev) + 3.dp.toPx(),
                                axisPaintRight
                            )
                        }

                        // Bottom Distance X-Axis ticks (0, 50%, 100%)
                        val yBot = topPad + plotH + 16.dp.toPx()
                        drawText("0", leftPad + 4.dp.toPx(), yBot, axisPaintBottom)
                        drawText(
                            CyclingMath.formatDistance(maxDist * 0.5, shortDistUnits),
                            leftPad + plotW * 0.5f,
                            yBot,
                            axisPaintBottom
                        )
                        drawText(
                            CyclingMath.formatDistance(maxDist, shortDistUnits),
                            leftPad + plotW - 10.dp.toPx(),
                            yBot,
                            axisPaintBottom
                        )
                    }
                }
            }

            // Legend Row
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LegendChip(color = TailwindGreen, label = "Tailwind")
                LegendChip(color = HeadwindRed, label = "Headwind")
                LegendChip(color = CrosswindAmber, label = "Crosswind")
                LegendChip(color = AccentBlue, label = "Calm")
                LegendChip(color = RouteBlue.copy(alpha = 0.55f), label = "Elevation Profile", isArea = true)
            }
        }
    }
}

private fun impactToColor(impact: WindImpact): Color = when (impact) {
    WindImpact.TAILWIND -> TailwindGreen
    WindImpact.HEADWIND -> HeadwindRed
    WindImpact.CROSSWIND -> CrosswindAmber
    WindImpact.CALM -> AccentBlue
}

@Composable
private fun LegendChip(
    color: Color,
    label: String,
    isArea: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (isArea) 11.dp else 8.dp, 8.dp)
                .clip(if (isArea) RoundedCornerShape(2.dp) else CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
