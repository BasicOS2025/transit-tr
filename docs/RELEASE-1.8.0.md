# Transit TR 1.8.0 release candidate

Unified Android sources from main and modern/android12plus. Builds: Legacy minSdk 8, Modern minSdk 23, Android 12+ minSdk 31. VersionCode 22. TV/Wear existing code remains separate in the build script.

- GPS origin, Photon place search (configurable Nominatim), offline route discovery with no fixed transfer count.
- Route alternatives, estimated travel times, walking distances and 2/1-stop alerts. Multi-leg tracking currently starts per leg; walking geometry is schematic.
- Android 12+ separate metro interface, AMOLED, native widgets and notification settings. Legacy retains API 8 notifications and native icons.
- Web navigation, route alternatives, Photon search and PWA modules from main are preserved.

CI builds are ephemeral test-signed, not production packages. Physical devices, resource measurements, and public Photon availability still require testing. Public release remains blocked by legal/README.md and tools/legal_release_check.py until actual permission and source/data review are completed. Do not bypass this check or publish test APKs as stable release assets.
