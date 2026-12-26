#!/usr/bin/env node
/**
 * sync-web-build.mjs — put the real Neon Drive web build into www/.
 *
 * Where do the game files come from?
 * The game is built as the "neon-drive" web artifact. Its exported/static
 * files (index.html + JS + GLB models + voice clips + textures) must land
 * in this project's www/ folder, replacing the placeholder index.html.
 *
 * Usage:
 *   node scripts/sync-web-build.mjs <path-to-exported-web-build-folder>
 *
 * Example:
 *   node scripts/sync-web-build.mjs ~/workspace/neon-drive-export
 *
 * What it does:
 *   1. Checks the source folder contains index.html (fails loudly if not).
 *   2. Refuses to copy if the source is the placeholder itself.
 *   3. Clears www/ and copies everything from source into www/.
 *   4. Prints file count + total size so a too-small copy is obvious.
 *
 * After this: commit www/ and push — GitHub Actions builds the APK.
 * Locally (with Java/Android SDK): npx cap sync android && build in Android Studio.
 */
import { cpSync, existsSync, readFileSync, readdirSync, rmSync, statSync, mkdirSync } from 'node:fs';
import { join, resolve, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const wwwDir = join(root, 'www');
const src = process.argv[2] ? resolve(process.argv[2]) : null;

if (!src) {
  console.error('Usage: node scripts/sync-web-build.mjs <path-to-exported-web-build-folder>');
  console.error('The folder must contain the game index.html and its assets (JS/GLB/audio).');
  process.exit(1);
}
if (!existsSync(join(src, 'index.html'))) {
  console.error(`ERROR: no index.html in ${src} — is that really the exported web build?`);
  process.exit(1);
}
const html = readFileSync(join(src, 'index.html'), 'utf8');
if (html.includes('PLACEHOLDER — এইটা আসল game না')) {
  console.error('ERROR: source is the placeholder, not the real game. Export the web build first.');
  process.exit(1);
}

rmSync(wwwDir, { recursive: true, force: true });
mkdirSync(wwwDir, { recursive: true });
cpSync(src, wwwDir, { recursive: true });

let files = 0, bytes = 0;
const walk = (d) => {
  for (const name of readdirSync(d)) {
    const p = join(d, name);
    const st = statSync(p);
    if (st.isDirectory()) walk(p);
    else { files++; bytes += st.size; }
  }
};
walk(wwwDir);
console.log(`www/ updated: ${files} files, ${(bytes / 1024 / 1024).toFixed(2)} MB total.`);
if (bytes < 500 * 1024) {
  console.warn('WARNING: total under 500KB — a real Neon Drive build with models+voice should be much bigger. Check the export.');
}
console.log('Next: git add www && git commit && git push  (GitHub Actions builds the APK)');
