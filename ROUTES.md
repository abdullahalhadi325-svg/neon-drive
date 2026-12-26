# Neon Drive APK — Route Comparison (honest)

Date: 2026-12-25. Device target: Huawei P30, 8GB RAM, Android 10.
Existing game: Three.js web build (open-world Old Dhaka, on-foot, steal/shoot,
NPC voice clips, vehicles, flight, FBVS HQ being added).

Hadi asked for a "direct APK, not webview". There are two real routes.
They are NOT equal in cost, and pretending otherwise would waste days.

---

## Route A — Capacitor APK (recommended now)

The existing Three.js game is packaged inside a real, installable Android
APK using Capacitor (the same approach many shipped indie/HTML5 games use).

What Hadi/player actually gets:
- A real `.apk` file. Install on P30, icon on home screen, tap to play.
- Fullscreen, landscape, immersive (no address bar, no browser UI, no tabs).
- Fully offline: all HTML/JS/GLB/voice clips inside the APK.
- Splash screen + FBVS icon, app name "Neon Drive — Future Builders".
- Every existing system preserved as-is: city, NPCs, walking, stealing,
  shooting, voice gali lines, shops/interiors, friends/phone, airport,
  plane/helicopter, FBVS HQ + founder dialogue. Nothing rewritten.
- Updates: replace `www/` with new web build → rebuild APK in GitHub Actions.
- Build time in GitHub Actions: roughly 5–10 minutes per APK.

The honest technical truth:
- Rendering runs inside Android's WebView component (Chromium engine)
  embedded in the app. It is NOT a browser page and does not look or feel
  like one, but the rendering engine underneath is WebView/Chromium.
- Performance = same Three.js performance as the web build, minus browser
  chrome, plus fullscreen. On P30 the GPU is Mali-G76; the game's LOW tier
  (pixelRatio cap, draw-call budget) is what decides smoothness, same as web.
- APK size: game assets + ~ a few MB Capacitor shell. Voice clips and GLBs
  dominate. Expect tens of MB, fine for P30 storage if space allows.
- Android 10 is fully supported by Capacitor 6/7 (minSdk 22/23+).

Risks:
- WebView version on the P30 (Huawei, Android 10, possibly old WebView if
  not updated via Play Store / AppGallery) can affect WebGL features.
  Mitigation: game already targets older Three.js (pre-r155 style), avoids
  exotic APIs, has procedural fallbacks and error UI. Test on device early.
- Audio autoplay policies: first tap unlocks audio (already handled).

## Route B — Godot 4 native rewrite (true native, days of work)

Rebuild the game in Godot 4 (GDScript/C#), export Android APK via
GitHub Actions (Godot headless export templates).

What it gives:
- True native rendering (Vulkan/GLES3), no WebView anywhere.
- Better raw performance headroom and native input/audio/physics.
- Proper native feel, smaller runtime overhead per draw call.

What it costs — this is the part that must be said plainly:
- EVERY system must be rewritten from scratch in a different engine/language:
  procedural Old Dhaka city generation, 628 enterable buildings + interiors,
  NPC walking/dodge/flee AI, stealing, shooting, wanted/police, robbery/
  income economy, friend bots, phone UI, Bangla voice line system, rickshaw/
  CNG/car/bus handling, plane/helicopter flight, FBVS HQ floors + founder
  dialogue tree, minimap, survival (hunger/fuel/health), save state.
- Realistic estimate for parity with current web build: many days of focused
  work (not hours), with high risk of looking worse during the transition
  (materials, lighting, shaders all re-tuned in Godot).
- Blender GLBs can be reused (Godot imports glTF), voice clips reused,
  textures reused. Code cannot.
- Godot is not installed in this VM; GitHub Actions can run it headless,
  but debugging export/signing issues without local Godot/adb is slower.
- During those days, Hadi has no playable improved game — the exact
  "hoy nai" frustration repeats.

When Route B makes sense: if Neon Drive becomes a serious long-term product
(Play Store release, monetisation, large audience), a native rewrite is a
legitimate Phase 2 — AFTER the game proves fun and stable as an APK.

## Recommendation

**Route A (Capacitor) now, Route B only as a later deliberate decision.**

Reasoning:
1. Hadi's real need is: installable APK on his P30, fullscreen, offline,
   professional icon/splash, all current systems working, debug build via
   GitHub Actions. Route A delivers exactly that in one Actions run.
2. The game's bottleneck is content/detail/polish and P30 GPU budget,
   not the wrapper. Native rewrite does not magically add detail; the
   reference-game techniques (instancing, canvas textures, fog, ACES,
   LOD/culling) are engine-agnostic and already being applied in Three.js.
3. "No webview" as a player experience is satisfied: no browser, no URL,
   no tabs — an app. The engine detail underneath should be disclosed
   (this document) but does not change what Hadi installs and plays.
4. If WebView on the P30 proves too old/slow in real testing, that is
   concrete evidence to justify Route B — decide with data, not guesswork.

## What is NOT claimed

- No APK has been built yet. This VM has no Java/Android SDK/Gradle.
- The APK builds in GitHub Actions once this folder is pushed to a repo
  Hadi controls (GitHub connector here cannot create repos or push
  workflow files). See README.md step-by-step.
- Debug APK is installable directly. Play Store release needs a signed
  release build (keystore) later — never commit a keystore to git.
