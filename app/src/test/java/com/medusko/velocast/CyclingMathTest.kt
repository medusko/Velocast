package com.medusko.velocast

import com.medusko.velocast.data.AppPreferences
import com.medusko.velocast.model.*
import org.junit.Assert.*
import org.junit.Test

class CyclingMathTest {

    @Test
    fun defaultOptionsAndDisplayModesMatchRequirements() {
        assertEquals(DisplayMode.DARK_OBSIDIAN, DisplayMode.fromId(null))
        assertEquals(4, DisplayMode.entries.size)
        assertEquals(DisplayMode.OLED_BLACK, DisplayMode.DARK_OBSIDIAN.next())
        assertEquals(DisplayMode.WARM_LINEN, DisplayMode.OLED_BLACK.next())
        assertEquals(DisplayMode.FEELS_LIKE, DisplayMode.WARM_LINEN.next())

        assertEquals(MappingOption.OPEN_FREE_MAP, MappingOption.fromId(null))
        assertEquals(MapStyleOption.REGULAR, MapStyleOption.fromId(null))
        assertEquals(WeatherApiOption.OPEN_METEO, WeatherApiOption.fromId(null))
        assertEquals(CameraFeedOption.WINDY_WEBCAMS, CameraFeedOption.fromId(null))
    }

    @Test
    fun defaultDemoRideCoversWoodsideOldLaHondaAndKingsMountain() {
        val demos = AppPreferences.defaultSavedRides()
        assertEquals(1, demos.size)
        val demo = demos.first()
        assertTrue(demo.isDemo)
        assertTrue(demo.isLoopCompleted)
        assertTrue(demo.waypoints.first().label.contains("Woodside"))
        assertTrue(demo.waypoints.any { it.label.contains("Old La Honda") })
        assertTrue(demo.waypoints.any { it.label.contains("Kings Mountain") })
    }

    @Test
    fun ascentDescentAndOverlapShiftCalculateAccurately() {
        val profile = listOf(
            ElevationSample(0.0, 371),
            ElevationSample(3.6, 425),
            ElevationSample(6.9, 1722),
            ElevationSample(12.9, 2018),
            ElevationSample(17.5, 540),
            ElevationSample(18.6, 371)
        )
        val summary = CyclingMath.computeAscentDescent(emptyList(), profile)
        assertTrue(summary.totalAscentFeet >= 1600)
        assertTrue(summary.totalDescentFeet >= 1600)
        assertEquals(2018, summary.maxElevationFeet)

        val line = CyclingMath.formatAscentDescentLine(summary, UnitPreferences())
        assertTrue(line.contains("Ascent +"))
        assertTrue(line.contains("Descent -"))
        assertTrue(line.contains("Peak 2018 ft"))
    }

    @Test
    fun granularAndDualUnitPreferencesFormatCorrectly() {
        val mixedUnits = UnitPreferences(
            tempUnit = TempUnit.FAHRENHEIT,
            speedUnit = SpeedUnit.KMH,
            distanceUnit = DistanceUnit.KILOMETERS,
            elevationUnit = ElevationUnit.METERS
        )
        assertEquals("72°F", CyclingMath.formatTemp(72.0, mixedUnits))
        assertEquals("24 km/h", CyclingMath.formatSpeed(15.0, mixedUnits))
        assertEquals("16.1 km", CyclingMath.formatDistance(10.0, mixedUnits))
        assertEquals("305 m", CyclingMath.formatElevation(1000, mixedUnits))

        val bothUnits = UnitPreferences(
            tempUnit = TempUnit.BOTH,
            speedUnit = SpeedUnit.BOTH,
            distanceUnit = DistanceUnit.BOTH,
            elevationUnit = ElevationUnit.BOTH
        )
        assertEquals("49°F / 9°C", CyclingMath.formatTemp(49.0, bothUnits))
        assertEquals("18 mph / 29 km/h", CyclingMath.formatSpeed(18.0, bothUnits))
        assertEquals("7.7 mi / 12.4 km", CyclingMath.formatDistance(7.7, bothUnits))
        assertEquals("450 ft / 137 m", CyclingMath.formatElevation(450, bothUnits))
    }

    @Test
    fun analyzeWindDetectsHeadwindTailwindAndCrosswind() {
        val (headImpact, headComp, _) = CyclingMath.analyzeWindOnSegment(0, 0, 15.0)
        assertEquals(WindImpact.HEADWIND, headImpact)
        assertTrue(headComp > 14.0)

        val (tailImpact, tailComp, _) = CyclingMath.analyzeWindOnSegment(0, 180, 15.0)
        assertEquals(WindImpact.TAILWIND, tailImpact)
        assertTrue(tailComp < -14.0)

        val (crossImpact, _, crossComp) = CyclingMath.analyzeWindOnSegment(0, 270, 15.0)
        assertEquals(WindImpact.CROSSWIND, crossImpact)
        assertTrue(crossComp > 14.0)
    }
}
