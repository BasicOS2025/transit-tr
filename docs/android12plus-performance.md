# Android 12+ performance and feature contract

This branch targets Android 12+ (API 31 minimum). The legacy APK, existing modern APK, TV and Wear build variants remain available. Shared source and transit data are reused, not duplicated.

## Performance priorities

- Keep native Java Views and the existing map renderer unless benchmarks demonstrate a better alternative. Do not add a large runtime/UI framework merely for appearance.
- Render only the visible viewport. Bound decoded bitmap and in-memory route caches; release map and city-specific resources when leaving a screen.
- Load indexed, compressed city datasets on demand. Do not load all cities into RAM or package all optional city datasets in the base APK. Persist only selected offline data, with a clear size indicator and delete action. Preserve existing offline functionality during migration.
- Use a single active navigation session and stop location listeners, timers and network requests when no longer needed. Avoid continuous background polling without an active journey.
- Keep the existing 128 KiB shared transient cache policy until measured evidence supports a different limit. Offline city downloads are separate from disposable cache.
- Measure APK bytes, installed app/data/cache bytes, process PSS (idle, map, journey), startup time and battery consumption on a low-RAM device before and after each substantial change. Track regressions; do not claim results without measurements.

## Navigation

Use ordered stops and official route geometry with offline timetables, including bus, metro, tram and rail. Show remaining stops, next stop and ETA; distinguish confirmed realtime information from timetable/GPS estimates. In tunnels, do not invent position or present uncertain progress as live. Warn on approaching the selected stop and on arrival when evidence permits; provide vibration, notification permission handling and cancellation.

## UI

Map-first home screen with a native bottom sheet, search, nearby stops, lines and recent searches. True-black AMOLED palette, accessible contrast and restrained animations. Reuse existing data models, map assets and activities wherever feasible.

## Cities

Add city adapters and data packs incrementally from verified official sources (GTFS static/realtime or official APIs), sharing one compact schema. Track each city's stop, route, timetable and live-data coverage separately. A missing realtime source must not be advertised as live.

## Build

Set `ANDROID_VARIANT=android12plus` for `tools/build_android.py`. Initial target SDK is inherited from the existing modern variant (28); migration to a newer target SDK requires an explicit compatibility audit and device tests. No APK or performance result is implied by this document.
