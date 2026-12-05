# REAPER Build Alerts

An unofficial, open-source Android notifier for Cockos REAPER desktop releases. This is not a mobile DAW or a forum wrapper.

## What it does
- Separate switches and notification sounds for release candidates, other pre-releases (including dev builds), and official stable releases.
- Choose 15 minutes, 1/6/12/24 hours, or a custom check interval from 15 minutes to 7 days. Android schedules these checks and can delay them due to idle, battery, or connectivity restrictions. Open the app and tap **Check now** to check immediately.
- Open once, allow notifications, and use **Test notification sound** to try each channel. The initial successful checks record existing builds without sending a backlog. Identical Windows, macOS, and Linux variants are treated as one build.
- Android 8.0 (API 26) or newer; targets Android 15 (API 35). Android 13+ requires user approval to post notifications. Device sound, Do Not Disturb, channel settings, and background restrictions still apply.

## Review before installing
Only install a build you trust. Review the source and permissions first, or build and sign your own APK. Compare the downloaded release asset with its published SHA-256 checksum. The checksum identifies the exact APK, not proof of its behavior. Android may show a sideload warning.

The app makes HTTPS requests only to Cockos's official release page and pre-release listings. It reads version metadata only: it never downloads the desktop installers, executes website content, collects telemetry, uses accounts, or sends data to a project backend. Selected settings and observed build versions are stored locally. Cockos receives ordinary network request metadata such as IP address. There are no third-party runtime dependencies.

Requested permissions: Internet and network state for checks, boot completion for Android to persist scheduled jobs, and notifications for release alerts. No contacts, storage, microphone, or location access. The app has an original, three-color alert glyph. Android renders its small status-bar notification icon in one color.

## Source map
- `Catalog.java` classifies versions. `Watch.java` reads version listings and posts alerts.
- `WatchJob.java` schedules background work. `MainActivity.java` contains the settings screen.
- The XML and WAV files are the manifest, icons, and three original notification sounds.

## Build and test
Requires JDK 17, Android SDK platform 36, Android Build-Tools 35.0.0, Bash and zip. Set `JAVA_HOME` and `ANDROID_HOME`, then run `bash build.sh`. The unsigned APK is in `out/`. To sign, supply your own `ALERTS_KEYSTORE`, `ALERTS_KEY_ALIAS`, and `ALERTS_STOREPASS` environment variables. Never commit a signing key or password.

Run parser tests:
```sh
mkdir -p out/tests
javac -d out/tests Catalog.java CatalogTest.java
java -cp out/tests com.forsoundly.reaperalerts.CatalogTest
```

MIT licensed. REAPER is made by Cockos Incorporated; this project has no affiliation or endorsement.
