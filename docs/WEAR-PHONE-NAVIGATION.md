# Transit TR v2.5.0 — Phone navigation on Wear OS

## Transport and consent
This implementation intentionally reuses the operating system's **paired-phone notification bridge**. It does **not** claim to implement Google Play Services Wearable Data Layer or a guaranteed always-on socket. The phone must mirror the Transit TR notification to the watch, and the user must grant the watch application **Notification access**.

The phone enables sharing with **Journey experience → Wear OS journey summary**. When enabled, an ongoing Android navigation notification publishes status, line, remaining stops, next stop, exit stop, remaining transfers and ETA, updated on the existing journey refresh cycle (normally around 30 seconds while navigation is running). The ordinary phone notification bridge delivers that information where the paired watch/companion permits it.

On the watch, open **Transit TR → Phone navigation** and grant notification listener access in watch settings. The watch-side listener accepts only `org.transittr` notifications beginning with the expected title and structured navigation body; it stores a minimal local snapshot with age and displays a native AMOLED-friendly read-only journey screen. When the watch app is already in the foreground, a new update can switch it to the phone navigation screen. When backgrounded, Android/Wear OS controls whether notification tapping can reopen the app; **the implementation cannot force-launch or unlock the watch display**.

The phone's Wear notification also offers a **Stop journey** action; the watch application exposes a confirmation before attempting to forward this action through the bridged notification PendingIntent. This is best-effort and will not be available on every watch/companion. If missing, stop navigation on the phone.

## Privacy and resilience
No third-party synchronization service or credentials are introduced. The shared trip summary is visible to the operating system notification bridge and to the explicitly authorized watch notification listener. Phone location coordinates are not included in the summary. If no update arrives for two minutes, the watch labels the information stale rather than treating it as live. Removing the mirrored notification clears the stored trip. The watch vibrates when the observed remaining-stop count decreases to two or fewer, or when transfers decrease.

For updates while the phone screen is off, also enable the phone's background-journey mode where supported. Notification delivery, notification-listener visibility, bidirectional stop forwarding and background activity launches depend on the specific Wear OS device and companion software.

## Device tests still required
- Pair phone and Wear OS watch, install both v2.5.0 APKs, enable notification mirroring and notification access.
- Start bus, rail and walking navigation; verify line, next stop, remaining stop count, transfers and ETA.
- Verify updates and staleness with phone locked, screen off, connection lost and restored.
- Test watch vibration near destination and at transfer; verify no repeated vibration on unchanged ETA updates.
- Confirm watch remote-stop action operates and cannot terminate an unrelated session.
- Revoke watch notification access and ensure no travel data is displayed as live.
- Verify watch app remains usable standalone without phone pairing.

No physical-watch or signed-APK validation is implied by source commits.
