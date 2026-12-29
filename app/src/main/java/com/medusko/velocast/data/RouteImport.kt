package com.medusko.velocast.data

import com.medusko.velocast.model.CyclingMath
import com.medusko.velocast.model.RouteWaypoint
import org.xml.sax.Attributes
import org.xml.sax.helpers.DefaultHandler
import java.io.InputStream
import javax.xml.parsers.SAXParserFactory
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

data class ParsedTrack(
    val name: String?,
    val points: List<Pair<Double, Double>>
)

data class ImportedRoute(
    val name: String,
    val waypoints: List<RouteWaypoint>,
    val geometry: List<Pair<Double, Double>>,
    val totalMiles: Double
)

object PolylineCodec {

    fun decode(encoded: String): List<Pair<Double, Double>> {
        if (encoded.isEmpty()) return emptyList()
        val path = mutableListOf<Pair<Double, Double>>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0

        while (index < len) {
            var result = 0
            var shift = 0
            var b: Int
            do {
                if (index >= len) break
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dLat = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
            lat += dLat

            result = 0
            shift = 0
            do {
                if (index >= len) break
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dLng = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
            lng += dLng

            path.add(Pair(lat / 1e5, lng / 1e5))
        }
        return path
    }

    fun encode(points: List<Pair<Double, Double>>): String {
        if (points.isEmpty()) return ""
        val sb = StringBuilder()
        var prevLat = 0
        var prevLng = 0
        for ((latDeg, lngDeg) in points) {
            val lat = (latDeg * 1e5).roundToInt()
            val lng = (lngDeg * 1e5).roundToInt()
            encodeValue(lat - prevLat, sb)
            encodeValue(lng - prevLng, sb)
            prevLat = lat
            prevLng = lng
        }
        return sb.toString()
    }

    private fun encodeValue(value: Int, sb: StringBuilder) {
        var v = if (value < 0) (value shl 1).inv() else (value shl 1)
        while (v >= 0x20) {
            sb.append(((0x20 or (v and 0x1f)) + 63).toChar())
            v = v ushr 5
        }
        sb.append((v + 63).toChar())
    }
}

object GpxParser {

    fun parse(input: InputStream): ParsedTrack {
        val factory = SAXParserFactory.newInstance().apply {
            isNamespaceAware = true
            try {
                setFeature("http://xml.org/sax/features/external-general-entities", false)
            } catch (_: Exception) {
            }
            try {
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
            } catch (_: Exception) {
            }
            try {
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            } catch (_: Exception) {
            }
        }

        val trkPoints = mutableListOf<Pair<Double, Double>>()
        val rtePoints = mutableListOf<Pair<Double, Double>>()
        val wptPoints = mutableListOf<Pair<Double, Double>>()
        var trackName: String? = null

        val handler = object : DefaultHandler() {
            private val elementStack = ArrayDeque<String>()
            private val textBuffer = StringBuilder()
            private var capturingName = false

            override fun startElement(
                uri: String?,
                localName: String?,
                qName: String?,
                attributes: Attributes?
            ) {
                val tag = (localName?.takeIf { it.isNotEmpty() } ?: qName ?: "").lowercase()
                val parent = elementStack.lastOrNull()
                elementStack.addLast(tag)

                if (attributes != null) {
                    val lat = attributes.getValue("lat")?.toDoubleOrNull()
                    val lon = attributes.getValue("lon")?.toDoubleOrNull()
                    if (lat != null && lon != null) {
                        when (tag) {
                            "trkpt" -> trkPoints.add(Pair(lat, lon))
                            "rtept" -> rtePoints.add(Pair(lat, lon))
                            "wpt" -> wptPoints.add(Pair(lat, lon))
                        }
                    }
                }

                if (tag == "name" && trackName == null && (parent == "trk" || parent == "rte" || parent == "metadata")) {
                    textBuffer.clear()
                    capturingName = true
                }
            }

            override fun characters(ch: CharArray?, start: Int, length: Int) {
                if (capturingName && ch != null) {
                    textBuffer.append(ch, start, length)
                }
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                val tag = (localName?.takeIf { it.isNotEmpty() } ?: qName ?: "").lowercase()
                if (tag == "name" && capturingName) {
                    val trimmed = textBuffer.toString().trim()
                    if (trimmed.isNotEmpty() && trackName == null) {
                        trackName = trimmed
                    }
                    capturingName = false
                }
                if (elementStack.isNotEmpty()) {
                    elementStack.removeLast()
                }
            }
        }

        factory.newSAXParser().parse(input, handler)

        val chosen = when {
            trkPoints.size >= 2 -> trkPoints
            rtePoints.size >= 2 -> rtePoints
            wptPoints.size >= 2 -> wptPoints
            else -> throw IllegalArgumentException("GPX file must contain at least 2 points")
        }

        return ParsedTrack(name = trackName, points = chosen)
    }
}

object TrackToRoute {

    private const val MAX_GEOMETRY_POINTS = 1500

    fun build(track: List<Pair<Double, Double>>, name: String?): ImportedRoute {
        require(track.size >= 2) { "Track must contain at least 2 points" }

        val cumMiles = DoubleArray(track.size)
        for (i in 1 until track.size) {
            val prev = track[i - 1]
            val curr = track[i]
            cumMiles[i] = cumMiles[i - 1] + CyclingMath.haversineMiles(
                prev.first,
                prev.second,
                curr.first,
                curr.second
            )
        }
        val totalMiles = cumMiles.last()

        val geometry = downsample(track, MAX_GEOMETRY_POINTS)
        val waypointCount = (ceil(totalMiles / 4.0).toInt() + 1).coerceIn(2, CyclingMath.MAX_WAYPOINTS)

        val waypoints = mutableListOf<RouteWaypoint>()
        var lastIdx = 0
        for (i in 0 until waypointCount) {
            val idx = when (i) {
                0 -> 0
                waypointCount - 1 -> track.lastIndex
                else -> {
                    val targetDist = totalMiles * i.toDouble() / (waypointCount - 1).toDouble()
                    var best = lastIdx
                    var bestDiff = abs(cumMiles[best] - targetDist)
                    for (j in lastIdx until track.lastIndex) {
                        val diff = abs(cumMiles[j] - targetDist)
                        if (diff <= bestDiff) {
                            best = j
                            bestDiff = diff
                        } else if (cumMiles[j] > targetDist) {
                            break
                        }
                    }
                    lastIdx = best
                    best
                }
            }
            val pt = track[idx]
            val label = when (i) {
                0 -> "Start"
                waypointCount - 1 -> "Finish"
                else -> "Checkpoint ${i + 1}"
            }
            waypoints.add(
                RouteWaypoint(
                    index = i,
                    label = label,
                    latitude = pt.first,
                    longitude = pt.second,
                    distanceFromStartMiles = cumMiles[idx]
                )
            )
        }

        val cleanName = name?.trim()?.takeIf { it.isNotEmpty() } ?: "Imported Route"
        return ImportedRoute(
            name = cleanName,
            waypoints = waypoints,
            geometry = geometry,
            totalMiles = totalMiles
        )
    }

    private fun downsample(points: List<Pair<Double, Double>>, maxPoints: Int): List<Pair<Double, Double>> {
        if (points.size <= maxPoints) return points.toList()
        val step = ceil(points.size.toDouble() / (maxPoints - 1)).toInt().coerceAtLeast(1)
        val result = ArrayList<Pair<Double, Double>>(maxPoints)
        var i = 0
        while (i < points.lastIndex) {
            result.add(points[i])
            i += step
        }
        result.add(points.last())
        return result
    }
}
