# Changelog

All notable changes to **Velocast** are documented in this file.

## [android-v1.0.2-RC3] - 2026-12-30

### Added & Improved
- **Full-Screen Saved Route Map Mode with Tappable Conditions:** Added a **Full Screen** map mode when viewing any saved route (accessible from the map's expand button or the **Full Map** action button). Every point along the route is tappable to inspect arrival temperature, feels-like temperature, wind speed, gusts, wind impact, rain chance, UV index, elevation, and co-located loop points, with `<` and `>` point-stepping controls.
- **Estimated Time of Arrival (ETA) on Every Map Point:** Added live clock ETA pills beneath every route waypoint marker on the map, alongside detailed arrival clock times in map point popups, the telemetry graph scrubber, and the point-by-point arrival breakdown.
- **Take a Break Duration Picker & Remaining-Spot ETA Shifts:** Added a **Take a Break** option (from the ride summary, full-screen map header, map point popups, point breakdown items, and route planner) allowing cyclists to pick a stop and break duration (`10m` to `2h`, plus `-5m` / `+5m` custom steps) that shifts estimated arrival times and hourly weather forecasts for all remaining spots along the route.
- **Ride Start, Rough End, and Resting Duration Summary:** Added a ride schedule banner displaying when the ride starts, roughly when it ends, and total time spent resting in parentheses (for example, `Starts 9:00 AM • Ends ~10:44 AM (30m resting)`), with a quick **Start Time** selector on saved routes.
- **Eliminated Bottom Screen Wasted Space:** Fixed double navigation-bar window-inset padding inside the root `Scaffold` so viewing a saved ride (as well as Saved Routes, Plan a Ride, and Options) scrolls edge-to-edge cleanly to the bottom of the screen without a clipped dead zone.

## [android-v1.0.2-RC2] - 2026-12-29

### Added & Improved
- **Saved Routes Startup & Simplified Top-Bar Navigation:** Removed the bottom navigation bar. Velocast now opens directly to **Saved Routes** with a pinned bottom **Plan a Ride** button, a single icon-only **Display Mode** switcher in the top bar, and a **Gear** icon right beside it to open **Options**.
- **40-Waypoint Route Limit & Map Recenter Control:** Doubled maximum route capacity from 20 to **40 waypoints** across manual planning, midpoints, GPX imports, and Strava imports, and added a **Recenter Route** crosshair button above `+` / `-` on the map to snap back to route bounds when zoomed or panned away.
- **Edit Mode Controls, Summary Delete, and Tile Actions:** Updated Saved Route cards to display **View Summary**, **Edit**, and **Delete** buttons (allowing deletion of any route, including the demo loop), added a **Delete** button inside **View Summary**, added a **Cancel** button when editing an existing route, restricted GPX/Strava import to new routes, and moved **Add Midpoints** exclusively into planning and editing modes.
- **Batched Forecast & Loop-Safe Elevation Graph Re-rendering:** Batched Open-Meteo elevation (`chunkSize = 100`) and multi-point forecast requests to eliminate HTTP 429 rate-limit drops, added loop-safe local distance-window matching for overlapping GPX routes, highlighted **Elevation Gain** and **Loss** in both **Route Forecast Summary** and the chart header, and forced fresh recalculation and elevation graph re-rendering whenever a route is saved fresh or updated from an edit.
- **Refreshed App Icons & Typography Polish:** Updated adaptive and legacy launcher icons (`ic_app_gold` without the Beta overlay) and standardized Oxford commas across UI copy, demo titles, chart headers, and documentation.

## [android-v1.0.2-Beta] - 2026-12-28

### Added & Improved
- **Streamlined 3-Tab Layout & Floating Bottom Dock:** Removed the `Places` tab and predefined 150-place database. Opens directly on a clean, blank **Plan a Ride** map centered on your live first-boot GPS location, alongside **Saved Rides** and compact expandable **Options** in a low-profile floating capsule navigation bar.
- **Draggable Map Waypoints, Loop Completion, and Overlap Detection:** Added drag-and-drop marker repositioning, bottom-right `+` / `-` zoom controls, a compact bottom-left `(i)` tips button, and a **"Set as Last Point (Complete Loop)"** action when tapping Point 1. Dragging a point onto Point 1 prompts **Complete the loop?** (`Yes` / `No`), notes wind and temperature shifts on overlapping return passes, and prompts before extending a completed loop.
- **Blue Route Polyline & Save-to-Summary Flow:** Changed route polylines from orange to cycling blue (`#2979FF`) so routes never resemble amber crosswinds. Saving a ride opens a read-only **Full Ride Summary** with an **Edit Route** button, and prompts to **Update Current** or **Create New Version** when saving edits to an existing route.
- **Temperature, Wind, and Elevation Graph + Midpoint Finder:** Added an interactive **Temperature over Distance** chart colored by wind direction/impact with a superimposed elevation silhouette, an ascent/descent summary line directly below distance/duration, and a **Find Points In Between** (`Add Midpoints`) action to sample intermediate road points and refresh arrival forecasts.
- **Default Demo Loop & 5-Mile Camera Proximity:** Replaced default saved rides with the **Woodside, Old La Honda, and Kings Mtn Loop** demo ride. Map cameras default to `OFF` while planning, appear once saved when within 5 miles, and disable camera buttons whenever no live camera exists within 5 miles.
- **4 Display Modes (`Dark Obsidian`, `OLED Pure Black`, `Warm Linen`, and `Feels Like`):** Added true `#000000` **OLED Pure Black** and dynamic blurred-sky **Feels Like** weather moods matching Hallstat, switchable from the top bar and Options.
- **Compact Expandable Options & Dual Measurement Units:** Consolidated Options into five collapsible accordion sections, keeping **Strava & GPX Route Import**, **Pick Day & Time** departure picker, delete/clear confirmation toggles (default on), **Stacked List / Side-Scrolling Cards** toggle, and independent Imperial/Metric/**Both** units for Temperature, Speed, Distance, and Elevation.
- **Map Tile & Status Bar Fixes:** Replaced the broken Carto `Regular` tile endpoint with a live zero-key street basemap, synced system bar icon contrast dynamically with light/dark display modes, fixed camera distance badge wrapping, and updated README screenshots across modes.

## [android-v1.0.1-Beta] - 2026-11-08

### Added & Improved
- **Live Camera Snapshots & Direct Unique Stream Links:** Verified working Caltrans D4 CCTV snapshot feeds (`cwwp2.dot.ca.gov`) and Wikimedia Geosearch coordinate-matched camera feeds; added inline Live Stream Player toggle and ensured "Open Direct Stream" opens the unique camera stream URL directly.
- **Top 50 US Suburbs Cycling Database (150 Places) & Startup GPS Resolution:** Requests location permission on launch to automatically populate the 3 most popular cycling places for the user's nearest US suburb, or defaults to **Skyline Blvd • Old La Honda** and **Marin Headlands • Hawk Hill** when outside those 50 metro suburbs.
- **Country Labels on All Places:** All cycling places and geocoded results now include the country (e.g., `Sausalito, CA, USA`).
- **Native OpenFreeMap & Map Style Selector (`Regular`, `Street`, `Topograph`):** Replaced WebView MapLibre with native high-FPS tile rendering for both `OpenFreeMap` and `OSMDroid`, expanded the map vertically by 25%, added `Regular` / `Street` / `Topograph` style switching, replaced legacy pins with custom vector **Bike** and **Camera** icons, and upgraded the map tap popup to a modern solid-color card.
- **20-Point Route Cast + Reordering + Swipe-to-Delete:** Expanded Plan a Ride from 5 to 20 points, added Up/Down reordering buttons, added swipe-to-delete on route waypoints, and added an optional confirmation toggle in Options (default: off).
- **Custom Date Picker & Two-Row Controls:** Added a `Custom Date` picker button next to `Tomorrow`, moved the speed selector to the next row with an arrival-time weather calculation note, and placed the `Save Ride` button inline beside a 1-line ride name input with a default name suggestion.
- **Independent Granular Units & Dynamic Info Resolution:** Independent Imperial/Metric selectors for Temperature (`°F`/`°C`), Speed (`mph`/`km/h`), Distance (`mi`/`km`), and Climb/Elevation (`ft`/`m`), with dynamic `mi`/`km` model resolution formatting in Info and Options.
- **24-Hour Weather Timeline & Custom Sunrise/Sunset Vectors:** Expanded the hourly cycling forecast timeline from 12 to 24 hours, removed all emojis across the UI, and rendered custom adaptive `Canvas` vector graphics for Sunrise and Sunset.
- **Saved Rides Enhancements:** Kept the 2 Bay Area default rides (removed PCH/Latigo Canyon), added a closest-place subtext below each saved ride title, added a delete confirmation dialog, and trimmed top header spacing.
- **BETA Launcher Icon Overlay:** Added an orange `BETA` badge overlay to the launcher icon and removed the icon picker option.

## [android-v1.0.0-Beta] - 2026-11-08

### Added
- **Saved Cycling Places Tab:** View temperature, wind speed/gusts/direction, chance of rain, UV index, sunrise/sunset, closest weather station, and 12-hour timeline for favorite cycling locations.
- **Plan a Ride Tab (5-Point Route Cast):** Interactive map with tap-to-add waypoints (up to 5 points) and geocoded address search, route geometry, and headwind/tailwind/crosswind vector math.
- **Saved Rides Tab:** Persistent catalog of multi-point rides displaying live forecasted temperature range per ride, wind summary, rain probability, and UV exposure.
- **Public Camera Feeds:** Integrated live roadside and mountain pass camera viewer supporting **Windy Webcams API** (default) and **State & Regional DOT 511 Feeds**.
- **Configurable Providers (Options Tab):**
  - Mapping: **OpenFreeMap (MapLibre Vector)** (default) & **OSMDroid (OpenStreetMap)**.
  - Weather & Microclimates: **Open-Meteo** (default), **NOAA / NWS Station API**, **WeatherAPI.com**, and **OpenWeatherMap**.
  - Selectable Launcher Icons: **Medusko Gold Contour** (default) & **Classic Neon Cyan** matching Keyboardy and Lagatron.
