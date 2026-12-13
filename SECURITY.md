# Security Policy

Transit TR is committed to a secure, reliable, privacy-focused and open-source public transportation experience.

Last updated: 13 December 2026.

## Supported Versions

| Version | Security support |
| --- | --- |
| 2.4.x and newer | ✅ Current release series |
| Earlier 2.x releases | ✅ Reports accepted; upgrade to the latest release for fixes |
| 1.x and earlier | ❌ End of security maintenance |

The current Android and Wear OS release is [v2.4.0](https://github.com/BasicOS2025/transit-tr/releases/tag/v2.4.0). Security fixes are prioritized for the latest release; backports to earlier releases are not guaranteed. Platform-specific clients have independent release schedules.

Compatibility with Android 2.2 and other legacy operating systems does not imply that those operating systems still receive vendor security updates. Where possible, use a currently supported operating system with current security patches.

## Supported Platforms

This policy covers Transit TR components maintained in the project, including:

- Android (Legacy, Modern and Android 12+ variants).
- Wear OS and Android TV.
- Windows and iOS clients, including experimental or unsigned development builds where applicable.
- Web and PWA, including GitHub Pages, service workers, local caches and the optional server-side live-data architecture.
- The Node.js web service and Vercel deployment configuration.
- Application and catalogue update mechanisms, where enabled.
- Public transportation API integrations and data processing.
- Traffic data collection, aggregation and navigation features.
- Local navigation learning, camera-based stop-number recognition (OCR) and user-authorized location features.
- Build workflows, release signing and software supply chains.

This policy covers vulnerabilities in Transit TR, not authorization to test municipal systems, third-party services or hosting infrastructure.

## Reporting a Vulnerability

Report suspected vulnerabilities privately through [GitHub Security Advisories](https://github.com/BasicOS2025/transit-tr/security/advisories/new).

If the private reporting form is unavailable, contact the maintainer at atakose2012@gmail.com and request a secure reporting channel. Do not publish sensitive details in public issues, discussions or social media before coordinated disclosure.

Please include:

- A clear description of the vulnerability and its potential security or privacy impact.
- The affected version, platform, APK variant or commit, and operating system.
- Reproduction steps using the minimum necessary test data.
- Relevant sanitized screenshots, logs or a non-destructive proof of concept, where available.
- Any suggested mitigation and whether the issue has already been disclosed.

Remove personal coordinates, access tokens, credentials, private keys and other sensitive information from reports and attachments. Do not send signing secrets or other users' data.

## Response Timeline

Transit TR aims to follow these response targets:

| Stage | Target response time |
| --- | --- |
| Initial acknowledgment | Within 48 hours |
| Preliminary assessment | Within 7 days |
| Critical vulnerability mitigation | Within 72 hours, where feasible |
| High-severity vulnerability fix | Within 14 days |
| Other security fixes | Within 30 days |

These are best-effort targets, not guaranteed service-level commitments. Actual resolution times depend on severity, reproducibility, complexity, maintainer availability and third-party dependencies. Where possible, the maintainer will communicate progress and coordinate disclosure with the reporter.

## Security Scope

Reports are particularly welcome for vulnerabilities involving:

- Unauthorized access to personal information, location data or local application storage.
- Unintended GPS access, background location use, permission bypass or disclosure through notifications.
- Camera permissions, temporary image files, content URI grants and OCR input processing.
- Unauthorized access to or modification of navigation-learning aggregates, favourites, backups and preferences.
- Malicious application or catalogue updates, APK signature verification bypass and package substitution.
- Remote code execution, unsafe file handling, path traversal and untrusted input processing.
- API manipulation, forged or stale transportation data, unsafe parsing and cache poisoning.
- Insecure network communications, TLS certificate or hostname validation failures.
- Web vulnerabilities, including XSS, unsafe cross-origin requests, service-worker compromise and server-side request forgery.
- Exposed credentials, dependency vulnerabilities, compromised build workflows or release infrastructure.
- Unauthorized modification of transportation or traffic data and vulnerabilities in aggregation or anonymization.

Ordinary timetable inaccuracies, missing routes and upstream service outages are generally functional issues rather than security vulnerabilities unless they demonstrate a security impact. Never test such issues by disrupting transportation services.

## Privacy and Data Protection

Transit TR aims to minimize personal information collection and processing.

- Location access should be limited to user-authorized transportation, navigation, nearby-stop and related features. Optional background journey tracking must respect operating-system permissions and user controls.
- Navigation learning is disabled by default. On Android, it uses local timing aggregates while the navigation screen is visible and a journey is active. It can be disabled and reset. This feature does not record GPS trails or frequent-route history.
- Stop-number OCR is designed to process images on the device without an external AI or OCR service. Temporary image files and camera URI permissions must be handled securely; cancellation and abnormal termination are also relevant security cases.
- Traffic analytics should use anonymized or aggregated information wherever possible. Anonymization effectiveness and retention must be evaluated rather than assumed.
- Network-based transportation, mapping and routing features may communicate with external services. The optional live-data backend receives the query parameters needed for live arrivals; provider access and processing remain subject to the relevant service conditions.
- Sensitive credentials must not be included in public frontend assets, logs or documentation.

See [Privacy and Personal Data](docs/PRIVACY-TR.md) and [Web Privacy Notice](web/privacy.txt) for additional information. The [public-distribution review](legal/README.md) is a separate process and is not implied by this policy.

## Official Releases and Update Security

Download Transit TR only from official distribution channels:

- [Official GitHub Releases](https://github.com/BasicOS2025/transit-tr/releases)
- [Official Web/PWA](https://basicos2025.github.io/transit-tr/)

Where an in-app update feature is enabled, it must obtain releases through the official GitHub release channel, use HTTPS and validate the expected package, version, checksum and signing certificate before installation. Some builds may disable APK updates; use the official distribution channel for that build instead. Catalogue updates are separate from application updates.

Android production APKs are expected to use the project's persistent release signing certificate. Development or CI test APKs may use different keys and are not interchangeable with production updates.

Expected persistent signing certificate SHA-256 fingerprint:

```text
a19e82b641781d4a45d011a2b6661763f0d826c1699e0094aafb839370d97a19
```

For independent verification with Android SDK Build Tools:

```sh
apksigner verify --verbose --print-certs transit-tr-v2.4.0-modern.apk
sha256sum transit-tr-v2.4.0-modern.apk
```

Compare the certificate fingerprint with the expected production fingerprint and the file checksum with the digest published for the exact release asset, where available. The certificate fingerprint is not the same as the APK file checksum. A successful signing workflow alone does not establish that a separately uploaded release asset is identical to its output.

Do not install modified or untrusted APKs, bypass certificate or checksum verification, or uninstall an existing installation merely to bypass an unexpected signature mismatch. Investigate mismatches and back up supported local records before any necessary reinstall.

## Responsible Disclosure

Security researchers are encouraged to:

- Test only systems, accounts and devices they own or have explicit authorization to test.
- Avoid accessing, collecting, modifying or exposing other users' data.
- Avoid destructive testing, denial of service, excessive requests or disruption of public transportation services.
- Avoid testing municipal APIs, third-party services or hosting providers without their authorization.
- Stop testing if sensitive information is encountered and report the issue privately.
- Provide enough information to reproduce the vulnerability safely.
- Coordinate a reasonable remediation and disclosure period with the maintainer.

This policy is not permission to access third-party infrastructure or an exemption from applicable laws or service terms.

Valid vulnerability reports may receive public acknowledgment with the reporter's consent. If a report is declined, the maintainer will aim to explain the decision.

## Bug Bounty

Transit TR currently does not operate a paid bug bounty program. Responsible security research and community contributions are greatly appreciated.

## Security Commitment

Transit TR is an open-source project committed to continuous security improvements, transparency, user privacy and reliable public transportation services. No software can guarantee complete security.

**Open Source. Secure. Privacy-Focused. Community-Driven.**

© Transit TR — Ata KÖSE
