# Velocast

![Velocast Feature Graphic](store_assets/feature_graphic_1024x500.png)

**Velocast** is a route-ahead cycling weather, wind-vector, elevation-profile, and live roadside camera app for **Android**, built with the Medusko **Dark Obsidian**, **OLED Pure Black**, **Warm Linen**, and **Feels Like** blurred-sky design system shared by [Keyboardy](https://github.com/medusko/Keyboardy), [Lagatron](https://github.com/medusko/Lagatron), [HotBoi](https://github.com/medusko/HotBoi), and [Hallstat](https://github.com/medusko/Hallstat). It calculates arrival-time wind, temperature, ascent/descent, rain probability, UV index, sunrise and sunset times, closest weather stations, and nearby `<5 mi` camera snapshots where you are riding to, rather than only where you start.

## Live Links

- **Releases:** [github.com/medusko/Velocast/releases](https://github.com/medusko/Velocast/releases)
- **Changelog:** [CHANGELOG.md](CHANGELOG.md)

## Screenshots

| Saved Routes • Startup Home (Warm Linen) | Full Ride Summary • Blue Route (Warm Linen) | Edit Route • 40 Pts & Recenter (Warm Linen) |
| :---: | :---: | :---: |
| <img src="store_assets/screenshots/saved_routes_home.png" alt="Saved Routes startup screen with bottom Plan a Ride button, View Summary, Edit, and Delete actions, and top-bar Display and Options icons" width="240" /> | <img src="store_assets/screenshots/ride_summary_view.png" alt="Full Ride Summary with Edit Route and Delete buttons, Elevation Gain and Loss, and blue route map" width="240" /> | <img src="store_assets/screenshots/edit_route_recenter.png" alt="Edit Route mode with Cancel button, 40-waypoint capacity, and bottom-right Recenter crosshair above zoom buttons" width="240" /> |

| Temp, Wind, and Elevation Graph (OLED Pure Black) | Plan a Ride • Sunny Sky (Feels Like Mode) | Compact Expandable Options (Dark Obsidian) |
| :---: | :---: | :---: |
| <img src="store_assets/screenshots/ride_graph_oled.png" alt="Temperature over distance graph colored by wind impact with superimposed elevation profile in OLED Pure Black mode" width="240" /> | <img src="store_assets/screenshots/plan_feels_like_sunny.png" alt="Plan a Ride in Hallstat-style Feels Like warm sunny sky mode" width="240" /> | <img src="store_assets/screenshots/options_compact_dark.png" alt="Compact expandable Options sections in Dark Obsidian mode" width="240" /> |

## Features (v1.0.2-RC3)

1. **Saved Routes Home & Streamlined Top-Bar Navigation:**
   - Opens directly on **Saved Routes** (including the **Woodside, Old La Honda, and Kings Mtn Loop** demo ride) with **View Summary**, **Edit**, and **Delete** controls, start/end/resting schedule lines on every card, a pinned bottom **Plan a Ride** button, and no bottom tab bar.
   - Top bar features quick Refresh, Info, a single icon-only **Display Mode** switcher, and a **Gear** icon for **Options**.
2. **Full-Screen Map Mode, Per-Point Map ETAs, and Break Scheduling:**
   - View any saved route in an edge-to-edge **Full Screen Map Mode** where every waypoint renders its **Estimated Time of Arrival (ETA)** pill right on the map and can be tapped (or stepped through with `<` / `>`) to view arrival temperature, wind speed, gusts, wind impact, rain probability, UV index, and elevation.
   - Tap **Take a Break** on the ride summary, full-screen map, route planner, or any individual stop to choose a rest duration that automatically shifts arrival times and hourly weather forecasts for all remaining spots along the route.
   - Clearly displays when each ride is starting, roughly when it is ending, and how much time is spent resting in parentheses (such as `Starts 9:00 AM • Ends ~10:44 AM (30m resting)`).
3. **Plan & Edit a Ride (Up to 40 Waypoints, Loop Completion, and Recenter):**
   - Tap to add up to **40 route waypoints**, **drag and drop** any marker on the map, use bottom-right **Recenter**, **`+`**, and **`-`** map controls alongside a bottom-left **`(i)` tips button**, or import **GPX** and **Strava** routes when starting a new ride.
   - Tap Point 1 to set it as your finish point, or drag a point onto Point 1 for a **Complete the Loop** (`Yes` / `No`) prompt that tracks overlapping return-pass wind and temperature shifts and asks before extending a completed loop.
   - Keeps map cameras off by default (`Cams: OFF`) while planning, disables camera buttons whenever no live camera exists within **5 miles**, renders routes in high-contrast **cycling blue**, and offers **Midpoints** and **Take a Break** while planning or editing (plus a **Cancel** button to exit edits without saving).
4. **Full Ride Summary & Temperature, Wind, and Elevation Graph:**
   - Saving a ride (with an **Update Current** vs. **Create New Version** prompt when editing an existing route) recalculates and freshly re-renders the edge-to-edge **Full Ride Summary** with **Edit Route** and **Delete** buttons, **Elevation Gain** and **Loss** beneath the distance/duration and schedule lines, and an interactive **Temperature over Distance** graph colored by wind direction/impact with **superimposed terrain elevation** in the background.
5. **4 Display Modes (`Dark Obsidian`, `OLED Pure Black`, `Warm Linen`, and `Feels Like`) & Dual Units:**
   - Switch anytime from the top-bar icon or Options between **Dark Obsidian**, true `#000000` **OLED Pure Black**, daylight **Warm Linen**, and **Feels Like** blurred live-weather sky atmospheres matching [Hallstat](https://github.com/medusko/Hallstat), with independent Imperial, Metric, or **Both** side-by-side measurement units.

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
