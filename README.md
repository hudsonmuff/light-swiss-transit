# Transit: Swiss public transport for the Light Phone III

A LightOS tool for SBB trains and every other Swiss operator (trams, buses, boats, cable cars).

- **Departures:** search a station and see the next departures with line, destination, platform, delay and a countdown. Refreshes every minute while open. Platform changes and cancellations are flagged.
- **Trip:** pick From and To and see the next connections leaving now: times, duration, changes, first train and platform. Tap one for the step-by-step legs, including walks. **LATER** loads more. The last trip is remembered.
- **Saved stations:** tap the star on any departures screen. Saved stations appear on the home screen, one tap away.

Data comes from [transport.opendata.ch](https://transport.opendata.ch), a free community API over the official Swiss open timetable data. It needs no key or account. Only the station names you search for are sent to it; everything else stays on the phone.

## Setup (about 10 minutes)

1. Fork [lightphone/light-sdk](https://github.com/lightphone/light-sdk) on GitHub and clone your fork.
2. **Delete the repo's `tool/` folder and put this `tool/` folder in its place.** Replace it; don't merge. The sample tool's `@InitialScreen` would clash with this one.
3. In `tool/lighttool.toml`, change `id = "com.example.transit"` to a namespace you own, e.g. `io.github.<your-github-name>.transit`. Do this before registering the tool with Light, because the id can't change afterwards.
4. Open the repo in Android Studio. Let Gradle sync, then pick the `tool` run configuration.

## Running it

**Android emulator (no phone needed):** make a device with a 1080 × 1240 screen, API 34, and no Google Play. Then press Run. For the full LightOS behaviour, set up Light's emulator app as described in `docs/system_app` in the SDK.

**Your Light Phone III:**
1. Turn on developer mode for the phone on dashboard.thelightphone.com.
2. Follow `docs/sideloading` in the SDK: start the Tool Manager on the phone, then upload the debug key fingerprint from `docs/sideloading/light_debug_signing_key.txt` under *Developer Keys*, and a hex auth key under *Authentication*.
3. From your computer, on the same Wi-Fi:
   ```
   ./gradlew :tool:uploadTool -Pdevice.ip=<phone IP> -Pdevice.token=<your hex key>
   ```
Transit then shows up in the Toolbox.

## Tests

`tool/src/test` holds unit tests for the API parsing and all the display text: times, delays, platforms, durations and line names. Run them with:
```
./gradlew :tool:testDebugUnitTest
```

## Submitting to the Tool Library

Push to a public GitHub repo. Then go to dashboard → Settings → Account → Developer Account → Manage Custom Tools → Submit New Tool. Add at least one screenshot and press **Submit build**. Bump `versionCode` for every new build.

The tool is called "Transit" rather than "SBB" on purpose. SBB is a trademark, and Light says it may reject tools in legal gray areas. The About screen says the tool is not affiliated with SBB. To call it something else anyway, change `label` in `lighttool.toml`.

## Files

| File | What it does |
| --- | --- |
| `HomeScreen.kt` | Start screen: Departures, Trip, saved stations, About |
| `StationResultsScreen.kt` | Station search results; returns the picked station |
| `DeparturesScreen.kt` | Live departure board, save/unsave, refresh |
| `TripScreen.kt` | From / To picker |
| `ConnectionsScreen.kt` | Connection list with LATER paging |
| `ConnectionDetailScreen.kt` | Legs of one connection |
| `AboutScreen.kt` | Data source and privacy disclosure |
| `TransitApi.kt` / `TransitModels.kt` | transport.opendata.ch client and JSON models |
| `TransitRows.kt` / `TransitFormatting.kt` | Turning API data into on-screen text (unit-tested) |
| `TransitStore.kt` | Saved stations and last trip (on-device DataStore) |
| `TransitUi.kt` | Shared layout: scaffold, rows, status text, station picker flow |

## Ideas for v2

- **Nearby:** LightOS exposes the phone's location (`GetCurrentLocation`), and the API can search stations by coordinates.
- A "leave at / arrive by" time for trips.
- Filters on departures (trains only, a single line).
