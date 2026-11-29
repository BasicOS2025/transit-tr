# Experimental MapLibre memory lab (not Transit TR release)
Target: **total PSS < 30 MiB (30720 KiB)** for the final application, including native allocations. This isolated lab only measures the renderer process; a passing lab is necessary, not sufficient for the final application. Existing production APKs and build scripts remain untouched. No integration into the bus/navigation screens yet.

Pinned OpenGL-only MapLibre 13.5.4, minSdk 23; ABI-specific APKs, R8 and resource shrinking, SurfaceView, 20 FPS, no tile prefetch or zoom tile retention, no terrain/buildings/pitch/rotation, no location component, one map instance at a time. In-memory measurement every 3 s; unload on three consecutive samples >= budget or system memory pressure. Unloading may not release all native allocations immediately; it is not a guaranteed memory ceiling.

Offline test: background plus synthetic vector route and point, no tile provider. OSM test: one raster tile layer, manual opt-in, no bulk downloads or prefetch. OSM standard tile terms and MapLibre default networking/cache behavior need verification before app integration; not a public release. Actual vector basemap, bus/traffic updates and all app overhead are not covered by these initial tests.

## Build (JDK 17, Gradle 8.11.1, SDK 35)
`gradle -p android-maplibre-lab :app:assembleRelease`

CI produces debug-key signed lab APKs only, no release/tag. Install the appropriate ABI APK; for memory lab:
```sh
adb shell am force-stop org.transittr.maplab
adb shell am start -n org.transittr.maplab/.LabActivity
adb logcat -s TransitMapLab:I
# in separate shell:
adb shell dumpsys meminfo org.transittr.maplab
```
Measure cold start, 60s baseline, offline map, pan/zoom for 60s, online raster map (manual), unload and reopen, background/foreground on Android 6 and 12+. Collect peak PSS as well as Graphics, native heap and Java heap; GPU allocations may not be fully included in PSS. Final gate requires the integrated app with realistic transit overlays, data and navigation. Do not infer 30 MiB compliance from this lab or a successful compile. Physical device results pending.

References: https://maplibre.org/maplibre-native/android/examples/data/rendering-engine/ ; https://maplibre.org/maplibre-native/android/api/ ; https://operations.osmfoundation.org/policies/tiles/
