# Verified first-launch offline catalogue bootstrap

## Status
The Transit TR web/PWA client fetches **only the currently selected city** after the existing first-run legal notice. The Android native client triggers its existing selected-city signed/hash-checked catalogue OTA after the notice, on a background thread for eligible cities. Android's bundled gzip catalogues remain the fallback. No UI changes.

This is a snapshot delivery mechanism, not a new live-tracking integration, not a GTFS-RT feed, and not confirmation that any upstream data provider permits redistribution.

## Web/PWA endpoints (first-party only)
- `GET /api/v2/offline-manifest?city=<id>`: JSON containing a local package path, source label, bytes, SHA-256, and gzip metadata.
- `GET /api/v2/offline?city=<id>`: gzip-compressed JSON from Transit TR's **existing** local catalogue, using maximum gzip compression level 9. It does **not** proxy external API calls.
- `web/offline-bootstrap.js`: checks manifest version, city, URL origin, declared size and checksum before saving a response to the verified offline CacheStorage partition. Cache size is bounded to **1 MiB total for verified offline catalogue data**, with only the currently selected city's compressed package retained. Packages above 1 MiB are not cached or truncated; the existing live/bundled fallback remains. This does not cap the app's JavaScript, map tiles, or unrelated caches.
- The service worker prefers the verified single-city package for offline lookups and clears its prior duplicate legacy pack cache on upgrade. The app does not stall or lose existing bundled data if network/bootstrap is unavailable.

## Provider permissions and prohibited routes
Do **not** configure `app4.moovitapp.com`, `app5.moovitapp.com`, `static.moovitapp.com`, `anonymousstream.moovitapp.com`, `sdk.moovitapp.com`, or any other private Moovit app endpoint as a default feed, a GTFS source, or a configuration downloader. APK strings are **not** permission to access or redistribute a provider's datasets. No authentication replay, signature bypass, private token usage, endpoint enumeration, or mass queries are permitted.

The existing catalogue packs come from the repository. Their presence is **not** evidence of confirmed upstream distribution rights; manifest source permission is marked `not-independently-verified`. Review source-by-source licences and provenance before publishing a new data feed or public release.

## Adding a new licensed GTFS source
1. Obtain an operator-provided, documented GTFS/GTFS-RT public feed, direct distribution permission, or a contractual licence covering reuse, caching, and redistribution. Record URL, provider, licence, update policy and contact.
2. Implement a **server-side** supervised fetch on an approved schedule with ETag/If-Modified-Since, strict maximum compressed/uncompressed sizes, retries and rate limits, and a SHA-256-signed manifest. Never run bulk provider ingestion on users' phones.
3. Normalize GTFS into a verified, compact city-specific package before distribution. Keep GTFS-RT and schedule information distinctly labelled; do not claim synthetic results are live.
4. Run regression tests and prove provider permissions before enabling first-launch downloads; respect quota and offline storage constraints.

The first-launch bootstrap deliberately does not turn on new third-party connections. A separate source permission review is required for any Moovit or other proprietary endpoint.
