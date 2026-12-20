# Velocast

![Velocast Feature Graphic](store_assets/feature_graphic_1024x500.png)

**Velocast** is a route-ahead cycling weather, wind-vector, and live roadside camera app for **Android**, built with the Medusko Warm Linen and Dark Obsidian design system shared by [Keyboardy](https://github.com/medusko/Keyboardy), [Lagatron](https://github.com/medusko/Lagatron), [HotBoi](https://github.com/medusko/HotBoi), and [Hallstat](https://github.com/medusko/Hallstat). It calculates arrival-time wind, temperature, rain probability, UV index, sunrise and sunset times, closest weather stations, and nearby camera snapshots where you are riding to, rather than only where you start.

## Live Links

- **Releases:** [github.com/medusko/Velocast/releases](https://github.com/medusko/Velocast/releases)
- **Changelog:** [CHANGELOG.md](CHANGELOG.md)

## Screenshots

| Plan a Ride (Controls) | Plan a Ride (Summary) | Saved Rides | Options (Units & Preferences) | Options (Weather & Cameras) |
| :---: | :---: | :---: | :---: | :---: |
| <img src="store_assets/screenshots/plan_a_ride_controls.png" alt="Plan a Ride Controls" width="200" /> | <img src="store_assets/screenshots/plan_a_ride_summary.png" alt="Plan a Ride Summary" width="200" /> | <img src="store_assets/screenshots/saved_rides.png" alt="Saved Rides" width="200" /> | <img src="store_assets/screenshots/options_units.png" alt="Options Measurement Units" width="200" /> | <img src="store_assets/screenshots/options_sources.png" alt="Options Weather and Camera Sources" width="200" /> |

## Features (v1.0.2-Beta)

1. **Saved Cycling Places (Places Tab):**
   - Save climbs, coastal loops, and mountain passes, or auto-populate popular cycling spots for the nearest of 50 US metro suburbs (150 curated places) via startup GPS.
   - Displays current and daily high/low temperature, wind speed, gusts, compass bearing, rain probability, UV index with severity badge, custom vector sunrise and sunset graphics, and the closest physical/grid weather station with distance and elevation.
   - Expandable **24-hour cycling wind and weather timeline** per spot.
2. **Plan a Ride (Up to 20 Waypoints & Route Cast):**
   - Add up to **20 route waypoints** by tapping the map, searching addresses/climbs, importing a **GPX** file, or browsing and importing saved **Strava** routes via optional OAuth in Options.
   - Select departure offsets (`Now`, `+1h`, `+2h`, `+4h`, `Tomorrow`, or a two-step **Pick Day & Time** picker) and average cycling speed (`12`, `15`, `18`, `22 mph`) to compute exact arrival-time forecasts at every point.
   - Computes rider travel bearing against forecasted wind direction to classify **Tailwind**, **Headwind**, **Crosswind**, or **Calm Wind**, with Up/Down reordering and swipe-to-delete.
3. **Saved Rides (Stacked & Card Layouts):**
   - Save planned cycling routes and inspect live forecasted **temperature range**, average wind speed, max rain probability, UV index, sunset time, and point-by-point breakdowns in a stacked list (default) or side-scrolling cards.
4. **Public Roadside & Mountain Pass Camera Feeds:**
   - Inspect live roadside snapshots and highway pass conditions near any saved place or route waypoint, with inline stream playback and direct stream links.
5. **Granular & Dual Measurement Units:**
   - Independently choose Imperial, Metric, or **Both** side by side for Temperature (`°F` / `°C`), Wind & Speed (`mph` / `km/h`), Route Distance (`mi` / `km`), and Climb/Elevation (`ft` / `m`).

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
