# Usage Tracker

Tiny Android app (plain Java, no dependencies, no INTERNET permission) that shows
exact internet data usage from `NetworkStatsManager`:

- Today, this month, previous month, last 7 days
- WiFi and Mobile separately, download / upload / total
- Top 15 apps this month
- Exports `usage-tracker.json` to
  `Android/data/com.hadi.usagetracker/files/` on open, daily via JobScheduler,
  and after boot, so Muse can read exact totals through Termux.

First open: tap the button and grant **Usage access** for Usage Tracker in
Settings, then go back. That is the only permission it needs.

Package `com.hadi.usagetracker`, minSdk 26, targetSdk 29 (built for Huawei P30,
Android 10). Build: GitHub Actions workflow `android.yml` produces
`usage-tracker.apk` as artifact + v1.0 release asset.
