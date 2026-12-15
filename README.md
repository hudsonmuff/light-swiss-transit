# Swiss Transit for the Light Phone III

Swiss public transport timetables for the Light Phone III: SBB trains and every other operator, including trams, buses, boats and cable cars.

## Features

- **Departures**: search a station to see the next departures. Each one shows the line, destination, platform, delay (`+3'`) and a countdown. Platform changes and cancellations are flagged, and the board refreshes every minute while it's open.
- **Trip**: choose From and To to see the connections, with duration, number of changes and the first platform. Tap a connection to see each leg, including walks between platforms. **LATER** loads more.
- **Leave at**: search from now, or pick a day and time (in 15-minute steps).
- **Saved stations**: tap the star on a station's departures to put it on the home screen. The last trip you searched is remembered.

## Data and privacy

- Timetables come from [transport.opendata.ch](https://transport.opendata.ch), a free community API built on the official Swiss open data ([opentransportdata.swiss](https://opentransportdata.swiss)). It needs no account or API key.
- Only the station names you search for, the stations you look up, and the time of a trip search are sent to it.
- Saved stations and your last trip are stored only on the phone.
- There are no analytics, no tracking and no ads.

Not affiliated with SBB CFF FFS.

## Development

This repository (`light-swiss-transit`) is a fork of [lightphone/light-sdk](https://github.com/lightphone/light-sdk). The tool lives in `tool/`; the rest is Light's SDK.

**Requirements:** Android Studio, Java 17 (set under *Settings → Build Tools → Gradle → Gradle JDK*), and the Gradle wrapper included in the repo. Don't accept Gradle or Android Gradle Plugin upgrade prompts, because Light builds tools with these exact versions.

**Run on the emulator:** create a virtual device with a 3.92" 1080 × 1240 screen on API 34 (Google APIs, no Play Store), then run the `tool` configuration.

**Tests:**
```
./gradlew :tool:testDebugUnitTest
```

**Install on a Light Phone:** turn on developer mode on the [dashboard](https://dashboard.thelightphone.com) and set up the Tool Manager keys as described in [`docs/sideloading`](docs/sideloading/README.md). Then, with the Tool Manager open on the phone, run:
```
./gradlew :tool:uploadTool -Pdevice.ip=<phone>.local -Pdevice.port=54448 -Pdevice.token=$(cat ~/tm-key.txt)
```
`device.ip` accepts the phone's `.local` name or IPv6 address, as shown in the Tool Manager link. This repo's `tool/build.gradle.kts` adds that support to the SDK's upload task.

## Code layout

Everything is in `tool/src/main/kotlin/com/hudsonmuff/light/swisstransit/`:

| File | What it does |
| --- | --- |
| `HomeScreen.kt` | Start screen: Departures, Trip, saved stations, About |
| `StationResultsScreen.kt` | Station search results; returns the station you pick |
| `DeparturesScreen.kt` | Live departure board, save/unsave, refresh |
| `TripScreen.kt` | From, To and When fields |
| `DateTimePickerScreen.kt` | Day, hour and minute picker for "leave at" |
| `ConnectionsScreen.kt` | Connection list with LATER paging |
| `ConnectionDetailScreen.kt` | The legs of one connection |
| `AboutScreen.kt` | Data source and privacy notice |
| `TransitApi.kt` / `TransitModels.kt` | transport.opendata.ch client and JSON models |
| `TransitRows.kt` / `TransitFormatting.kt` | Turning API data into on-screen text (unit-tested) |
| `TransitStore.kt` | Saved stations and last trip (on-device DataStore) |
| `TransitUi.kt` | Shared layout: scaffold, rows, status text, station picker |

## License

MIT, like the Light SDK it's built on. See [LICENSE](LICENSE).