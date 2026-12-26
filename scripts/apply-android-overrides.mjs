#!/usr/bin/env node
/**
 * apply-android-overrides.mjs — patch the Capacitor-generated Android
 * project for a fullscreen landscape game. Run AFTER `npx cap add android`
 * and BEFORE `npx cap sync android` (the GitHub Actions workflow does this).
 *
 * It is idempotent: safe to run on every build, including when android/
 * was just generated fresh in CI and never committed to git.
 *
 * Changes:
 *  1. AndroidManifest.xml — MainActivity: landscape, configChanges so
 *     rotation/keyboard never restart the game, hardwareAccelerated.
 *     Application: largeHeap (big city + models), usesCleartextTraffic=false.
 *     Permissions: VIBRATE only (optional haptics). No INTERNET permission
 *     is added by us — the game is offline. (Capacitor's template may add
 *     INTERNET by default; we remove it so the APK truly needs no network.
 *     If a future feature needs online, re-add deliberately.)
 *  2. Launcher icons + splash copied from assets/ into res/.
 *  3. styles.xml — fullscreen immersive theme, near-black window background
 *     so there is no white flash before the game paints.
 */
import { existsSync, readFileSync, writeFileSync, cpSync, mkdirSync, readdirSync } from 'node:fs';
import { join, resolve, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const androidDir = join(root, 'android');
const mainDir = join(androidDir, 'app/src/main');
const manifestPath = join(mainDir, 'AndroidManifest.xml');

if (!existsSync(manifestPath)) {
  console.error('ERROR: android/ not found. Run `npx cap add android` first.');
  process.exit(1);
}

// ---- 1. AndroidManifest.xml ----
let manifest = readFileSync(manifestPath, 'utf8');

// Remove INTERNET permission if the template added it (offline game).
manifest = manifest.replace(
  /\s*<uses-permission android:name="android\.permission\.INTERNET"\s*\/>/g, '');

// Add VIBRATE (optional crash/hit haptics; harmless if unused).
if (!manifest.includes('android.permission.VIBRATE')) {
  manifest = manifest.replace(
    /(<manifest[^>]*>)/,
    '$1\n    <uses-permission android:name="android.permission.VIBRATE" />');
}

// Application-level: largeHeap for the big city/models, no cleartext.
manifest = manifest.replace(/<application\b([^>]*)>/, (m, attrs) => {
  let a = attrs;
  if (!a.includes('android:largeHeap')) a += ' android:largeHeap="true"';
  if (!a.includes('android:usesCleartextTraffic')) a += ' android:usesCleartextTraffic="false"';
  if (!a.includes('android:hardwareAccelerated')) a += ' android:hardwareAccelerated="true"';
  return `<application${a}>`;
});

// MainActivity: landscape + never restart on config change.
manifest = manifest.replace(
  /(<activity[^>]*android:name="[^"]*MainActivity"[^>]*?)(\/?>)/,
  (m, head, tail) => {
    let h = head;
    const setAttr = (name, value) => {
      const re = new RegExp(`${name}="[^"]*"`);
      if (re.test(h)) h = h.replace(re, `${name}="${value}"`);
      else h += ` ${name}="${value}"`;
    };
    setAttr('android:screenOrientation', 'landscape');
    setAttr('android:configChanges',
      'orientation|keyboardHidden|keyboard|screenSize|locale|smallestScreenSize|screenLayout|uiMode');
    setAttr('android:hardwareAccelerated', 'true');
    // Keep screen on while playing is handled in-game via Wake Lock API;
    // see docs/ANDROID-NOTES.md. No manifest flag needed.
    return h + tail;
  });

writeFileSync(manifestPath, manifest);
console.log('AndroidManifest.xml patched (landscape, largeHeap, offline, VIBRATE).');

// ---- 2. Icons + splash from assets/ ----
const assetsDir = join(root, 'assets');
const resDir = join(mainDir, 'res');
let copied = 0;
if (existsSync(assetsDir)) {
  for (const name of readdirSync(assetsDir)) {
    if (name.startsWith('mipmap-')) {
      cpSync(join(assetsDir, name), join(resDir, name), { recursive: true });
      copied++;
    }
  }
  // Adaptive icon layers (API 26+; P30 Android 10 uses these)
  const anydpi = join(resDir, 'mipmap-anydpi-v26');
  mkdirSync(anydpi, { recursive: true });
  const fgSrc = join(assetsDir, 'icon-foreground-432.png');
  const bgSrc = join(assetsDir, 'icon-background-432.png');
  if (existsSync(fgSrc) && existsSync(bgSrc)) {
    const xxx = join(resDir, 'mipmap-xxxhdpi');
    mkdirSync(xxx, { recursive: true });
    cpSync(fgSrc, join(xxx, 'ic_launcher_foreground.png'));
    cpSync(bgSrc, join(xxx, 'ic_launcher_background.png'));
    const adaptive = `<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@mipmap/ic_launcher_background" />
    <foreground android:drawable="@mipmap/ic_launcher_foreground" />
</adaptive-icon>
`;
    writeFileSync(join(anydpi, 'ic_launcher.xml'), adaptive);
    writeFileSync(join(anydpi, 'ic_launcher_round.xml'), adaptive);
    copied++;
  }
  // Splash drawable (referenced by capacitor.config.ts SplashScreen)
  const splashSrc = join(assetsDir, 'splash-2732x2732.png');
  if (existsSync(splashSrc)) {
    // drawable-nodpi: a 2732px splash in plain drawable/ (mdpi) would be
    // upscaled by density on the P30 and waste huge memory.
    const drawable = join(resDir, 'drawable-nodpi');
    mkdirSync(drawable, { recursive: true });
    cpSync(splashSrc, join(drawable, 'splash.png'));
    copied++;
  }
}
console.log(`Icons/splash copied (${copied} groups).`);

// ---- 3. Fullscreen theme, no white flash ----
const stylesPath = join(resDir, 'values/styles.xml');
if (existsSync(stylesPath)) {
  let styles = readFileSync(stylesPath, 'utf8');
  if (!styles.includes('NeonDriveFullscreen')) {
    styles = styles.replace('</resources>', `
    <style name="NeonDriveFullscreen" parent="@android:style/Theme.NoTitleBar.Fullscreen">
        <item name="android:windowBackground">#060806</item>
        <item name="android:windowFullscreen">true</item>
        <item name="android:windowContentOverlay">@null</item>
    </style>
</resources>`);
    writeFileSync(stylesPath, styles);
    console.log('styles.xml: NeonDriveFullscreen theme added.');
    console.log('NOTE: if the splash/status bar still shows, set MainActivity');
    console.log('android:theme="@style/NeonDriveFullscreen" in the manifest,');
    console.log('or hide bars at runtime — see docs/ANDROID-NOTES.md.');
  }
}
console.log('Android overrides done.');
