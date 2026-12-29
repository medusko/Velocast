# Velocast

![Velocast Feature Graphic](store_assets/feature_graphic_1024x500.png)

**Velocast** is a route-ahead cycling weather, wind-vector, elevation-profile, and live roadside camera app for **Android**, built with the Medusko **Dark Obsidian**, **OLED Pure Black**, **Warm Linen**, and **Feels Like** blurred-sky design system shared by [Keyboardy](https://github.com/medusko/Keyboardy), [Lagatron](https://github.com/medusko/Lagatron), [HotBoi](https://github.com/medusko/HotBoi), and [Hallstat](https://github.com/medusko/Hallstat). It calculates arrival-time wind, temperature, ascent/descent, rain probability, UV index, sunrise and sunset times, closest weather stations, and nearby `<5 mi` camera snapshots where you are riding to, rather than only where you start.

## Live Links

- **Releases:** [github.com/medusko/Velocast/releases](https://github.com/medusko/Velocast/releases)
- **Changelog:** [CHANGELOG.md](CHANGELOG.md)

## Screenshots

| Plan a Ride • Blank Start (Dark Obsidian) | Full Ride Summary • Blue Route (Dark Obsidian) | Temp, Wind, and Elevation Graph (OLED Pure Black) |
| :---: | :---: | :---: |
| <img src="store_assets/screenshots/plan_blank_dark.png" alt="Blank Plan a Ride map with bottom-right zoom controls and compact floating dock in Dark Obsidian mode" width="240" /> | <img src="store_assets/screenshots/ride_summary_map_dark.png" alt="Full Ride Summary for Woodside, Old La Honda, and Kings Mountain loop with blue route polyline" width="240" /> | <img src="store_assets/screenshots/ride_graph_oled.png" alt="Temperature over distance graph colored by wind impact with superimposed elevation profile in OLED Pure Black mode" width="240" /> |

| Plan a Ride • Sunny Sky (Feels Like Mode) | Compact Options • Night Sky (Feels Like Mode) | Compact Expandable Options (Dark Obsidian) |
| :---: | :---: | :---: |
| <img src="store_assets/screenshots/plan_feels_like_sunny.png" alt="Plan a Ride in Hallstat-style Feels Like warm sunny sky mode" width="240" /> | <img src="store_assets/screenshots/options_feels_like_night.png" alt="Compact expandable Options sections in Feels Like night sky mode" width="240" /> | <img src="store_assets/screenshots/options_compact_dark.png" alt="Compact expandable Options sections in Dark Obsidian mode" width="240" /> |

## Features (v1.0.2-Beta)

1. **Streamlined 3-Tab Layout & Compact Floating Dock:**
   - Opens directly on a clean, blank **Plan a Ride** map centered on your live first-boot GPS location, paired with **Saved Rides** and compact expandable **Options** inside a low-profile floating bottom capsule.
2. **Plan a Ride (Draggable Points, Loop Completion, and Route Cast):**
   - Tap to add up to **20 route waypoints**, **drag and drop** any marker on the map, use bottom-right **`+` / `-` zoom controls** and a clean **`(i)` tips button**, or import **GPX** and **Strava** routes.
   - Tap Point 1 to set it as your finish point, or drag a point onto Point 1 for a **Complete the Loop** (`Yes` / `No`) prompt that tracks overlapping return-pass wind and temperature shifts and asks before extending a completed loop.
   - Keeps map cameras off by default (`Cams: OFF`) while planning, disables camera buttons whenever no live camera exists within **5 miles**, and renders routes in high-contrast **cycling blue** so route lines never resemble amber crosswinds.
   - Tap **Add Midpoints / Find Points In Between** to sample intermediate road points and refresh arrival-time wind, temperature, and elevation telemetry.
3. **Full Ride Summary & Temperature / Wind / Elevation Graph (Saved Rides):**
   - Includes a default **Woodside Rd & Cañada Rd -> Old La Honda -> Kings Mountain Rd** demo loop.
   - Saving a ride (with an **Update Current** vs. **Create New Version** prompt when editing an existing route) opens the read-only **Full Ride Summary** with an **Edit Route** button, blue route map, ascent/descent summary directly beneath the distance/duration line, and an interactive **Temperature over Distance** graph colored by wind direction/impact with **superimposed terrain elevation** in the background.
4. **4 Display Modes (`Dark Obsidian`, `OLED Pure Black`, `Warm Linen`, `Feels Like`):**
   - Switch anytime from the top bar or Options between **Dark Obsidian**, true `#000000` **OLED Pure Black**, daylight **Warm Linen**, and **Feels Like** blurred live-weather sky atmospheres matching [Hallstat](https://github.com/medusko/Hallstat).
5. **Compact Expandable Options & Dual Measurement Units:**
   - All settings are organized into five collapsible accordion sections, including independent Imperial, Metric, or **Both** side-by-side units for Temperature (`°F` / `°C`), Wind & Speed (`mph` / `km/h`), Route Distance (`mi` / `km`), and Climb/Elevation (`ft` / `m`).

## Configurable Providers (Options)

- **Mapping:** **OpenFreeMap (MapLibre)** (default, `Regular` / `Street` / `Topograph` styles, zero API keys) and **OSMDroid (OpenStreetMap)** with local tile caching.
- **Weather & Microclimate APIs:** **Open-Meteo** (default, 1-3 km HRRR/ICON/ECMWF models), **NOAA / NWS Station API** (closest physical METAR/Mesonet station), **WeatherAPI.com**, and **OpenWeatherMap**.
- **Public Camera Feeds:** **Windy Webcams API** (default) and **State & Regional DOT 511 Feeds** (Caltrans, WSDOT, CDOT, NYSDOT, and 511).

## Build & Run

- **Compile SDK:** `35`
- **Target SDK:** `36`
- **Min SDK:** `26` (Android 8.0)

```bash
export JAVA_HOME="/opt/homebrew/opt/openjdk@21"
./gradlew testDebugUnitTest assembleDebug assembleRelease
```

## Contact

- **Website:** [medusko.com](https://medusko.com)
- **Support:** [support@medusko.com](mailto:support@medusko.com)
- **Privacy:** [privacy@medusko.com](mailto:privacy@medusko.com)
- **Social:** [@meduskodev](https://twitter.com/meduskodev)
