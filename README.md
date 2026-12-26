# Neon Drive — Bangladesh Survival (Android APK)

[![Android Release APK](https://github.com/abdullahalhadi325-svg/neon-drive/actions/workflows/android-release.yml/badge.svg)](https://github.com/abdullahalhadi325-svg/neon-drive/actions/workflows/android-release.yml)

Open-world Old Dhaka driving/survival game — walk, drive, steal rickshaws and
cars, enter shops, Bangla NPC voice lines — packaged as an installable
Android APK with Capacitor. Fully offline, landscape, fullscreen.

**Concept / beta build** by [Abdullah Al Hadi](https://abdullahalhadi.vercel.app).
This is a work-in-progress game demo, not a finished commercial release.
Performance is tuned for mid-range phones (developed against a Huawei P30).

## Download the APK

Grab the latest `.apk` from
[GitHub Releases](https://github.com/abdullahalhadi325-svg/neon-drive/releases),
allow "Install unknown apps" for your browser/file manager, and tap Install.
Debug-signed build for testing; if Android refuses to install over an older
copy with a different signature, uninstall the old one first.

## How it is built

- `www/` — the real game (single-file Three.js build + pedestrian GLB models)
- `capacitor.config.ts` — app id `com.futurebuilders.neondrive`, offline config
- `assets/` — generated icon + splash
- `scripts/` — icon generation, web-build sync, Android overrides
  (landscape, immersive fullscreen, icon, splash)
- `.github/workflows/android-release.yml` — GitHub Actions builds the debug
  APK (Node 20, JDK 21, Android SDK, Gradle `assembleDebug`) and publishes it
  to GitHub Releases on a `v*` tag or manual dispatch
- `.github/workflows/build-apk.yml` — CI build on push, APK as artifact

## Build locally

```bash
npm ci
npx cap add android   # first time only
node scripts/apply-android-overrides.mjs
npx cap sync android
cd android && ./gradlew assembleDebug
```

Requires Node 20, JDK 21 and the Android SDK.

## Signing

Debug APK = testing/sharing. A Play Store release needs a signed build with
the author's own keystore kept outside git, added via GitHub Secrets.
Never commit `*.keystore`/`*.jks`.

## Author

Designed & Developed by **Abdullah Al Hadi** —
[portfolio](https://abdullahalhadi.vercel.app) ·
[GitHub](https://github.com/abdullahalhadi325-svg)
