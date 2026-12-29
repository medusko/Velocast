package com.medusko.velocast

import com.medusko.velocast.data.GpxParser
import com.medusko.velocast.data.PolylineCodec
import com.medusko.velocast.data.TrackToRoute
import com.medusko.velocast.model.CyclingMath
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream

class RouteImportTest {

    @Test
    fun polylineDecodeAndEncodeRoundTrip() {
        val encoded = "_p~iF~ps|U_ulLnnqC_mqNvxq`@"
        val decoded = PolylineCodec.decode(encoded)
        assertEquals(3, decoded.size)
        assertEquals(38.5, decoded[0].first, 1e-5)
        assertEquals(-120.2, decoded[0].second, 1e-5)
        assertEquals(40.7, decoded[1].first, 1e-5)
        assertEquals(-120.95, decoded[1].second, 1e-5)
        assertEquals(43.252, decoded[2].first, 1e-5)
        assertEquals(-126.453, decoded[2].second, 1e-5)

        val reEncoded = PolylineCodec.encode(decoded)
        assertEquals(encoded, reEncoded)
    }

    @Test
    fun gpxParserReadsTrackNameAndPoints() {
        val gpx = """
            <?xml version="1.0" encoding="UTF-8"?>
            <gpx version="1.1" creator="StravaGPX">
              <trk>
                <name>Hawk Hill Morning Spin</name>
                <trkseg>
                  <trkpt lat="37.8039" lon="-122.4648"><ele>10</ele></trkpt>
                  <trkpt lat="37.8324" lon="-122.4795"><ele>50</ele></trkpt>
                  <trkpt lat="37.8267" lon="-122.4994"><ele>280</ele></trkpt>
                </trkseg>
              </trk>
            </gpx>
        """.trimIndent()

        val parsed = GpxParser.parse(ByteArrayInputStream(gpx.toByteArray(Charsets.UTF_8)))
        assertEquals("Hawk Hill Morning Spin", parsed.name)
        assertEquals(3, parsed.points.size)
        assertEquals(37.8039, parsed.points.first().first, 1e-5)
        assertEquals(-122.4994, parsed.points.last().second, 1e-5)
    }

    @Test
    fun trackToRouteBuildsWaypointsAndGeometryWithinLimit() {
        val track = (0..40).map { i ->
            Pair(37.80 + i * 0.005, -122.46 - i * 0.004)
        }
        val route = TrackToRoute.build(track, "Bay Loop")
        assertEquals("Bay Loop", route.name)
        assertTrue(route.waypoints.size in 2..CyclingMath.MAX_WAYPOINTS)
        assertEquals(track.first().first, route.waypoints.first().latitude, 1e-6)
        assertEquals(track.first().second, route.waypoints.first().longitude, 1e-6)
        assertEquals(track.last().first, route.waypoints.last().latitude, 1e-6)
        assertEquals(track.last().second, route.waypoints.last().longitude, 1e-6)
        assertEquals("Start", route.waypoints.first().label)
        assertEquals("Finish", route.waypoints.last().label)
        assertTrue(route.totalMiles > 10.0)
    }
}
