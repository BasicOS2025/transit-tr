# Transit TR — Developer handbook

**Source:** `f315bb7c030df28d02d3bba704c4ae32b3b8349f` · **Android:** 2.3.0 (28) at reference revision / referans sürümde; 2.4.0 (29) current / güncel · **Document date:** 12 December 2026

[Türkçe](DEVELOPER-TR.md) · [Source index](DEVELOPER-SOURCE-INDEX.md) · [Documentation](DEVELOPER.md)

This handbook describes the implementation at the specified source revision. The public release, main branch, CI artifact and device-verified binary are distinct. Operator availability, source permissions and runtime performance require separate evidence.

## 1. Repository and runtime architecture

| Directory | Responsibility |
|---|---|
| `android-legacy/` | Shared Java 6 Android source, API 8 manifest, bundled assets and legacy TLS library |
| `android-modern/` | API 23+ notifications, jobs and active-journey service |
| `android-wear/`, `android-tv/` | Platform entry points, separate manifests and application identities |
| `android-tests/` | Device/emulator test application |
| `android-maplibre-lab/` | Standalone experimental Gradle project; not the production APK map engine |
| `web/` | HTML/CSS/JS, Canvas map, PWA/service worker |
| `web-service/` | Node.js HTTP server, provider adapters and catalogue/journey APIs |
| `api/v2/[route].js` | Server-side Vercel forwarding layer |
| `backend/` | Separate Go v1 HTTP service, Ankara and nearby-place endpoints |
| `browser-worker/` | Separate Playwright EGO worker |
| `ios/` | Swift/UIKit, SQLite catalogue and widget targets |
| `windows/` | C# WinForms/.NET Framework 4.8 client |
| `tools/`, `data/` | Build, normalization, validation, source data and manifests |
| `tests/`, `.github/workflows/` | Unit/contract tests and CI |
| `legal/` | Source permission and public distribution evidence |

Android, iOS, web and Windows share transport concepts, not a single runtime. Android OCR, personal timing, fare and foreground-service changes do not automatically exist in other clients. The main Android client has no Google Play Services or separate AI runtime.

```text
User -> TransitActivity / RouteJourneyScreen
        | -> TrackingClient -> operator adapter -> Snapshot / Vehicle
        | -> CatalogStore / StreamCatalog / CityCatalogOTA -> Network
        | -> JourneyPlanner -> Plan -> Leg -> ordered stops
        | -> OsmMapView / WalkGuide -> geometry and progress
        | -> notifications / preferences / local learning aggregates
Other clients -> their own UI -> supported HTTP API / local catalogue
```

Network/disk work is generally moved off the Android UI thread. UI updates return to the main thread. Generation counters, query tokens and city/route/lifecycle checks protect against obsolete asynchronous results. Completion of a request does not imply its result still belongs to the current screen.

## 2. Build and toolchain

| Variant | Minimum API | Source | Application ID |
|---|---:|---|---|
| legacy | 8 | shared Java | org.transittr |
| modern | 23 | shared + modern | org.transittr |
| android12plus | 31 | shared + modern, separate metadata | org.transittr |
| wear | 23 | shared + modern + wear | org.transittr.wear |
| tv | TV manifest | shared + modern + tv | see TV manifest |

The three phone variants share a package identity. `tools/build_android.py` transforms the manifest; phone targetSdk is 8 for legacy and 28 for modern variants. This is not evidence of current Play Store target API compliance. Wear and TV have their own manifests. ECJ compiles with Java 1.6 source compatibility. Avoid introducing Java 8 syntax or APIs into the shared tree; guarded reflection is used for newer Android APIs.

Current signing CI uses Python 3, JDK 17, ECJ 3.33.0, API 8 and API 34 android.jar files and build-tools 35.0.0. [TOOLCHAIN.md](TOOLCHAIN.md) records older historical inputs. Run from the repository root:

```sh
# Disposable local test key, NOT the production signing key.
keytool -genkeypair -keystore /tmp/transit-test.jks -storepass android \
  -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 \
  -validity 30 -dname "CN=Transit TR local test"
export ANDROID_JAR=/path/to/android-8/android.jar
export ANDROID_MODERN_JAR=/path/to/android-34/android.jar
export ECJ_JAR=/path/to/ecj-3.33.0.jar
export BUILD_TOOLS=/path/to/build-tools/35.0.0
export KEYSTORE=/tmp/transit-test.jks KEY_ALIAS=androiddebugkey KS_PASS=android
ANDROID_VARIANT=modern python3 tools/build_android.py
```

Set ANDROID_VARIANT to legacy, android12plus, wear or tv for other targets. The script compiles shared and platform-specific code, assembles program.jar, runs R8 to produce DEX, packages resources/assets with aapt, aligns, signs and verifies. Work directories are `build/android-*`; packages are under `dist/`. ANDROID_TESTS=1 selects the test application. Review `tools/android-r8.pro` when introducing reflected classes or manifest components.

```sh
"$BUILD_TOOLS/aapt" dump badging dist/transit-tr-v2.4.0-modern.apk
"$BUILD_TOOLS/apksigner" verify --verbose --print-certs dist/transit-tr-v2.4.0-modern.apk
adb install -r dist/transit-tr-v2.4.0-modern.apk
adb shell dumpsys package org.transittr
adb logcat -d -s AndroidRuntime
adb shell dumpsys meminfo org.transittr
```

A local test key cannot update an installation signed by a different certificate. Uninstallation may destroy local data; back up supported records first. An unchanged version code does not create a new OTA upgrade. Measure actual artifact bytes and PSS; source inspection is not a performance result.

## 3. Persistent signing and update paths

The private `BasicOS2025/transit-tr-signing` workflow `android-signing.yml` pins a reviewed 40-character source SHA and checks main ancestry. Four variants are built with disposable test keys. A separate signing job checks candidate package, minimum API, versionName and versionCode, signs with the existing persistent key, verifies certificate SHA-256 and a single signer. Production key material is not made available to the build job. Never put secret values into documentation, commits, issues or logs. A signed artifact is not a public GitHub Release. The separate no-OTA store APK/AAB workflow has its own pinned revision and validation.

Public distribution evidence lives in `legal/public-release.json`; `tools/legal_release_check.py` is invoked when TRANSIT_DISTRIBUTION=public. A pending entry records missing review evidence, not a finding of illegality.

`ReleaseUpdater` queries GitHub Releases on phone variants, selects an SDK-compatible asset, checks declared size, SHA-256, package and signer, and uses allowlisted HTTPS GitHub download hosts. Maximum APK 32 MiB, list response 768 KiB. Private final file `files/ota/verified.apk`, temporary `download.part`. Installation is user-confirmed through the system installer. A no-OTA store build is separate. Catalogue/data update is independent of APK update.

## 4. Normalized transport contracts and adapters

`JourneyData.Vehicle` holds id, line, routeCode, direction, arrivalStop, etaSeconds, etaIsStopArrival, observedAt (Unix milliseconds), signalAgeSeconds, estimated, passed, lat/lon and optional source fleet/model fields. Coordinates are degrees; unknown numbers use NaN or -1 where appropriate. Do not interpret a missing value as zero.
`Snapshot` contains rows (stop arrivals), optional separate mapRows (fleet positions), busStops, separateMapRows, sourceAgeSeconds, receivedAt, suggestedRefreshMillis, stopServed and source/message. mapVehicles() chooses the proper collection; receipt time is not the source GPS observation time.
`Station` carries string code (leading zeros matter), name, coordinates, elevatorCount, accessibilitySource. `Route` contains ordered stops, geometry parts, schematic/stale flags, source, time, code/name. A schematic stop connection is not road geometry. `RailLine` carries city, id/name/color, stations; the train model is not GPS.

`CityRegistry` maps stable IDs to provider, center and metadata: Ankara 0, Istanbul 1, Izmir 2, Kocaeli 3, Konya 6, Aydın 7, Antalya 8, Bursa 9, Kayseri 10. Most ASIS IDs are 1000+ operator code; extra Kentkart entries 2001–2019. Some old IDs remain for saved-record compatibility and are hidden from the picker. Use valid() before get(); unknown get() can fall back to Ankara. A picker entry alone is not confirmed live coverage.

| Source | Android entry point | Notes |
|---|---|---|
| EGO | EgoMobile, EgoRealtime, TrackingClient | Separate GPS and stop arrival; fallback must retain evidence label |
| IETT | IettClient | Stop/line/direction |
| Izmir | EshotClient | Minute service and public fallback; no invented ETA |
| Konya | KonyaClient | ATUS and timetable where available |
| Kentkart | KentClient | City-specific contract |
| ASIS | AsisCityClient, AsisAuth | Operator-specific access and availability |
| Bursa | BursaClient | Stop and fleet coverage are separate |
| GTFS-RT | GtfsRealtime | Configured real feed, experimental coverage including Kayseri |

`TrackingClient.query(city,stop,line,direction)` checks 1–8 digit stop IDs and up to 16 permitted line characters. Adapters normalize JSON/XML/HTML responses; malformed or changed contracts should return explicit unavailable data/errors. Do not replicate provider secrets into documents or new code. MapHttp, ApiHttp, LegacyTls and TlsSecurity handle networking; preserve certificate and hostname verification. Test 401/403/429/503, timeout, malformed records, missing direction and missing timestamps.

## 5. Real-time evidence, identity and polling

`JourneyWarnings.freshArrival` requires a non-estimated, non-passed, matching stop/line/direction arrival with 0–86399 seconds ETA and at most 180 seconds age. Unknown source age is not evidence of freshness; an appropriate signal age or source timestamp is required. `stableVehicleId` accepts known provider prefixes and stable values, not row indices. LiveTrackingAssistant decreases countdowns only with valid evidence; a stale countdown must not remain live.

BusBunching compares close arrivals of distinct vehicles on the same line/direction/stop. It does not measure passenger crowding or exact physical spacing. LineReliability compares fresh arrival target times for the same vehicle, observations 60 seconds to five minutes apart, within 120-second tolerance; requires at least five comparisons, bounded memory and 24-hour expiry. This is ETA consistency, not measured operator on-time performance. The stop screen may count approaching verified vehicles; passenger count is unknown.

TrackingInterval combines provider refresh guidance, preferences and failure backoff. BatteryThrottle lengthens polling to at least 60 seconds when unplugged at 15% battery or below. This is not a citywide fleet scanning service.

## 6. Catalogue, maps, rail and traffic

Bundled catalogues support offline stop/line search, stop order and routing. CatalogStore, StreamCatalog, RouteRepository, StopResolver, ScheduleCache and EgoSchedule handle local lookup/network/geometry/timetable responsibilities. Data preparation uses tools/import_gtfs.py, build_catalog.py, build_stream_catalog.py, build_route_data.py, build_rail.py, compact_android_data.py and export_web_data.py. Check IDs, stop order, direction, coordinates, dates and redistribution rights before changing data.

CityCatalogOTA fetches the selected-city catalogue from the repository, validates content/city and limits compressed size to 1 MiB and expanded size to 4 MiB. The private file is catalog-ota-<city>.gz; failures preserve available local fallback. OsmMapView draws OSM tiles, stop/vehicle markers and routes with native Canvas. Offline catalogues do not guarantee offline map imagery. StorageBudget governs a 131072-byte cache target using 4 KiB allocation accounting; it is not a limit on all app data, temporary camera images or APKs.

MetroData loads bundled rail networks; RailEstimator supplies time-based train models. Schedule and tunnel predictions are not live vehicle positions. Station accessibility and exits depend on OSM/local records, not current elevator outage verification.

Traffic layers:
1. BusMotion uses vehicle samples already received: maximum 256 vehicles, 180-second expiry, 10–120-second observation interval, 60–2500 m displacement, 5–100 km/h, excluding observations within 50 m of known stops. At least two matching directed segment probes may adjust modeled costs. No claim of road sensor congestion.
2. TrafficFeed is an optional authorized HTTPS source. GET ?city=0 expects this structure (synthetic example):
```json
{"city":0,"observedAt":1797076800000,"source":"authorized-example","segments":[{"lat1":39.9,"lon1":32.8,"lat2":39.91,"lon2":32.81,"durationFactor":1.6,"line":"481_G","fromStop":"12345","toStop":"12346"}]}
```
Timestamp in milliseconds; at most three minutes age, 2000 segments, factors 1–8, distance <=5 km. Apply only matching directed bus segments; rail is excluded.
3. HistoricalTraffic accepts a 24-hour × seven-day CSV of minutes per 10 km. This is a future estimate, not live traffic.
4. WeeklyTraffic consumes approved Ankara aggregated directional speed cells: local periods 06–12, 12–18, 18–24; no midnight–06 observations. Up to 4096 cells at approximately 0.0025-degree resolution. Check hash, date and validity; SHA-256 is not an independent publisher signature. [Weekly research](ANKARA-WEEKLY-TRAFFIC.md) explains permission gates, sampling and aggregation. Green synthetic tests do not establish fleet-wide collection or road matching.

## 7. Routing algorithm and timing

JourneyPlanner.Network is limited to 30,000 stops, 4,000 lines and 200,000 edges. Line.ids represents directed stop order. Network.rails adds both rail directions. Valid coordinates are currently bounded to latitude 35–43 and longitude 25–45; distance uses a local planar approximation in metres, not road length.

find seeds boarding labels from stops near the origin, scans each line accumulating wait and ride costs, evaluates destination access, and explores transfers via nearby grid cells. Only strict cost improvements are retained, preventing positive-cost transfer loops. There is no fixed transfer-count cutoff, but access, transfer, network and convergence bounds remain. Defaults: 1000 m access, 300 m transfer, 1.2 m/s walk, 60-second transfer allowance, model rail 8 m/s and bus 4 m/s plus 20 seconds per segment. Costs.wait/ride separates provider/model weights. At most three improving plans are returned; not an exhaustive Pareto search.

Plan fields include seconds, walkMeters, rideMeters, walkSeconds, waitSeconds, rideSeconds, transferSeconds, transfers and legs. Each leg has line code, rail flag, ordered stops, ride/wait and length. Duration fields are seconds; absolute timestamps are milliseconds, elapsedRealtime measures monotonic intervals. Immediate trip planning can reject candidates without verified live bus boarding evidence. A future timetable plan is not a live guarantee.

Preferences rank discovered alternatives by speed, transfers, walking, comfort, weather, effort, wait, accessibility record or fare. Cheapest globally possible route is not guaranteed. ArrivalPlan supports today through seven days ahead and a 10-minute departure buffer; DepartureReminder schedules a local inexact alarm. Historical profiles can modify future estimates.

## 8. Active navigation state machine

RouteJourneyScreen progresses through endpoint selection → plan → walk to boarding stop → wait → boarding confirmation → on vehicle → transfer/final walk → complete. A leg has board, destination, current and step indexes. GPS accuracy, freshness and proximity constrain progression; manual advancement and opted-in tunnel timetable advancement are separate. Two-stop, one-stop and arrival alerts use vibration, optional speech and notifications.

A confirmed stable vehicle ID allows a same-vehicle exit-stop arrival lookup. Otherwise exit/arrival timing relies on the model. Last-service and transfer risk are timetable based. Automatic alternatives require fresh boarding evidence, meaningful saving, walking reachability and current request/state; no automatic change of vehicle while riding.

RouteDeviation compares repeated moving fixes to local stop geometry. Accuracy <=35 m, speed 2–45 m/s, samples at least five seconds apart, three reverse/off-route indications and 180-second alert cooldown. Advisory only: it cannot identify the boarded vehicle with certainty.

PedestrianClient obtains pedestrian routes with consent and mapped crossing/sidewalk/elevation evidence. Coordinates may be sent to the relevant map/routing services. WalkGuide projects location onto geometry and computes remaining distance/turns. Direct-line fallback is not a real walking path. Automatic queries are limited to about once per 60 seconds, up to 5 km; a 70 m deviation with adequate accuracy can trigger another request. Comfort and accessibility tags do not certify a safe path.

JourneyForeground is an optional API 23+ phone foreground service for an active journey; generated manifests include foreground service/location permissions. It helps the existing in-process navigation controller continue when the screen is off; it does not restore navigation after process death (START_NOT_STICKY). Ongoing service notification ID 17306; approach/arrival ID 17303. ModernApproach supports API 24+ countdown and API 26+ timeout. Hidden-screen dialogs and automatic alternatives are restricted. Device battery management and permissions must be tested.

## 9. Opt-in local navigation learning

NavigationLearningModel contains pure Java math; NavigationLearning stores aggregates in private SharedPreferences `navigation-learning-v1`; RouteJourneyScreen owns sample collection. Default enabled=false. The gate is enabled AND visible AND navigating. Only active walking, waiting or riding on the visible navigation screen can contribute samples. Pause/screen lock/stop/close interrupt measurement chains. With learning disabled, learned values are ignored and manual/default values are used. Reset clears learned aggregates while preserving the enabled setting. No location or frequent-route history is recorded by this feature.

- Walking: routed geometry, off-route distance <=25 m, accuracy <=20 m, GPS speed 0.5–2.2 m/s, progress speed 0.4–2.4 m/s, difference <=0.65. Sample interval 10–30 seconds, result clamped 0.6–1.8 m/s.
- Transfer: time to verified next boarding stop, distance and speed estimate, producing an extra allowance of 60–300 seconds. Interrupted or incomplete chains are discarded.
- Line ride: completed observed leg duration versus default model, durations 90–14400 seconds, valid ratio 0.5–3, used penalty 1–1.5. Timetable-only advancement or route-deviation warning invalidates a ride measurement.
- At least five observations required before applying a value; bounded 40-sample averaging and up to 64 line entries with eviction. Records contain averages, counts, line/city key and last-record time, not GPS trails.
- Planner overloads accept personal walkMps and transferBufferSeconds; learned Costs can increase modeled line duration. This does not manufacture live ETA or imply every alternative/platform is personalized.

## 10. Fare and pass calculation

FareSettings persists general transfer fallback, student transfer, student, full and full-transfer fares in minor currency units in journey-experience, per city; student mode, transfer window and maximum transfer count are separate. Unknown = -1. Ankara defaults in source are labeled the 23 August 2026 tariff: student 20/12 TL, full 40/20 TL; recheck official tariff before use. FareEstimate.charges adds prior ride, walking, transfer allowance and wait time; first boarding or a new window/transfer limit resets the base fare. The Ankara first-transfer free rule uses the embedded EGO ring list and Metro M1–M4/Ankaray in either direction. Other exceptional or distance-based fares are not modeled comprehensively. These are estimates, not charged card balances. PassBudget uses manually entered price/total/remaining boardings as a scenario, not card integration. Optional monthly statistics record totals, elapsed time, distance and estimated fares.

## 11. Camera capture and OCR pipeline

TransitActivity.openStopCamera invokes the system camera with a temporary content URI and read/write grants. ShareProvider allows only specific filenames and camera writes only to stop-camera.jpg. stopImage reads bounds, downsamples the longer edge to approximately 1200 px, uses RGB_565 and EXIF orientation; a returned thumbnail is fallback only. Recognition runs on a worker thread; confirmation dialog is posted on the UI thread. The user must confirm the detected number before initiating tracking. Temporary file is deleted after processing; test cancel/crash cleanup separately.

StopNumberOcr performs weighted RGB grayscale, Otsu thresholding, both polarities, eight-neighbour connected components, shape filtering, 5×7 digit templates and row/spacing checks, rejecting ambiguous candidates. Camera regions are resampled to at most 480×480 and overlapping crop votes compared. Ankara expects five digits; other cities can attempt one to six within the current fallback constraints.

RedStopDigits (same Java file) is the added red-print path: chroma 255*(R-G)/max(1,R+G), integral-image local means, three neighbourhood radii, connected components, 12×16 binary shapes, four printed shape families, Hamming error and runner-up margin. Row construction rejects truncation and ambiguity; at least two local-threshold votes and no contradictory crop result. This is a compact digit recognizer, not general-purpose OCR. Synthetic test images do not prove physical sign performance. Test oblique shots, shadows, glare, distance, multiple rows, wrong city, large JPEG, cancellation, EXIF and low memory.

## 12. Local data, diagnostics and security boundaries

RecentQueries/QueryBackup and favourite/widget helpers preserve selected queries; routines store selected targets locally. Learning, optional monthly statistics, routines and live tracking are separate mechanisms. Do not assume every preference is included in backup. LocalStopReports holds short-lived local notes, not verified public closure reports. LocalVehicleObservation, CrowdingEstimate, VehicleModelCatalog distinguish available source or local evidence from unknown occupancy, vehicle model, AC and accessibility.

When diagnosing a live discrepancy, compare city, stop, line, direction, source vs receipt time, ETA semantics and catalogue version. Distinguish zero, -1 and NaN. Do not log raw personal coordinates, provider payloads with credentials, tokens or signing materials. Prefer synthetic fixtures, status code, counts, sizes and timing. Privacy: web/privacy.txt and docs/PRIVACY-TR.md; terms: web/terms.txt; code license Apache-2.0; THIRD-PARTY-NOTICES.md documents separately licensed components/data. Code licensing does not transfer upstream data rights.

## 13. Web/PWA and service interfaces

Node.js 22+ for web-service: node web-service/server.mjs or npm run web:start. Default loopback port 8080; HOST/PORT configurable. Remote PWA installation/geolocation generally requires HTTPS. The shell, service worker, catalogue and live data are separate. offline-bootstrap.js verifies selected-city manifest, origin, size and SHA-256. Verified offline catalogue CacheStorage budget is 1 MiB; other caches are separate. Oversized packs are not truncated. No bulk offline tile downloader.

| API v2 route | Parameters |
|---|---|
| cities, health | — |
| live | city, stop, optional line/direction |
| route | city, line, optional direction/variant |
| catalog | city, kind=routes/stops, q, offset |
| nearby | city, lat, lon |
| rail | city, line |
| schedule | line, optional refresh |
| stop-times | city, stop (schedule) |
| sync | GET status; POST start or cancel=1 |
| statuses | service notices |
| offline, offline-manifest | city |

```sh
curl -f 'http://127.0.0.1:8080/api/v2/health'
curl -f 'http://127.0.0.1:8080/api/v2/catalog?city=0&kind=stops&q=Kizilay&offset=0'
```

Vercel api/v2/[route].js accepts GET/POST and constrained route names, forwards query/body to its configured upstream and returns selected response headers. Server-side VERCEL_AUTOMATION_BYPASS_SECRET missing => 404, fetch failure => 502. Never expose the value to a client. The separate Go v1 backend includes /api/v1/nearby, coordinate validation, 1200 m Overpass query, ten-minute memory cache and concurrency gate. Test with cd backend && go test ./.... The browser-worker is a separate Playwright component, not embedded in Android; use only authorized sources.

## 14. Other clients

- [iOS](../ios/README.md): Swift/UIKit, iOS 11+ target, local SQLite, historical Xcode 14.3.1 toolchain and Python. ios/build_ipa.sh --unsigned output.ipa produces unsigned IPA; valid Apple signing/provisioning required for a device. TodayWidget for iOS 11–13 and WidgetKit iOS 14+, matching App Group. TRANSIT_API_URL configurable. Android learning/OCR needs separate work.
- [Windows](../windows/README.md): WinForms/.NET Framework 4.8, Windows 7 SP1+ target. python windows/build_catalog.py windows/data; dotnet build windows/TransitTR.Windows.csproj -c Release; output bin/Release/net48, NSIS installer. Verify actual Win7/TLS separately.
- Wear: WearActivity and shared source, watch-specific identity/manifest. Test real watch separately.
- TV: TvActivity, TvBoard, TvDream, TvSettingsActivity and TV manifest. Test remote focus and screen saver.
- MapLibre lab: standalone experiment, not the production native Canvas APK engine.

## 15. Tests, troubleshooting and extension

.github/workflows/android-build.yml runs pure Java/source safety checks. A successful source check is not a device, live service or signed-binary test. The signing repository additionally runs ECJ/R8/aapt/apksigner. Example commands:

```sh
mkdir -p /tmp/transit-test
javac -d /tmp/transit-test android-legacy/src/org/transittr/StopNumberOcr.java tests/java/StopNumberOcrTest.java
java -cp /tmp/transit-test org.transittr.StopNumberOcrTest
javac -d /tmp/transit-test android-legacy/src/org/transittr/JourneyData.java android-legacy/src/org/transittr/JourneyPlanner.java android-legacy/src/org/transittr/NavigationLearningModel.java tests/java/NavigationLearningModelTest.java
java -cp /tmp/transit-test org.transittr.NavigationLearningModelTest
npm ci
npm test
npm run test:web
npm run test:service
python3 tests/weekly_traffic_test.py
```

The workflow's javac source list is authoritative for dependencies. Update both test pipelines when introducing a dependency. Python data checks require their corresponding fixtures. Android device test sources are under android-tests; match the manifest before invoking instrumentation. Test matrix: API 8, 23, 31 and current Android, separate Wear/TV; denied permission, airplane mode, stale ETA, direction/city changes, multiple transfers, background/lock screen, process death, low memory, same-certificate update, cancellation and malformed responses. Measure PSS, APK bytes, CPU and query count independently.

New operator/city workflow: documented permission and license → stable city ID → normalization adapter → catalogue generation → directed stop order/source time → fixtures → bounded live check → device validation → documentation and release evidence. Adding a city entry is not sufficient. New runtime capabilities should have a pure testable model where practical, platform lifecycle integration and updated technical contracts.

### Open validation areas for this source revision

Physical red-stop-sign recognition, screen-off journey behavior across devices, accuracy of transfer/ride learning, actual live coverage across all cities, approved Ankara full-fleet/weekly traffic collection and publication, current exceptional fares, current app store eligibility, non-Android feature parity and physical-device performance. These distinguish implemented source behavior from verified runtime outcomes.

[Source index](DEVELOPER-SOURCE-INDEX.md) · [Historical engineering notes](V2.2.0-ENGINEERING-STATUS.md) · [Third-party notices](../THIRD-PARTY-NOTICES.md) · [Security](../SECURITY.md)


[Complete city/operator API endpoint inventory](CITY-API-EN.md)
