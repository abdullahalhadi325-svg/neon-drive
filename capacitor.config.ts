import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.futurebuilders.neondrive',
  appName: 'Neon Drive — Future Builders',
  webDir: 'www',
  backgroundColor: '#060806',
  android: {
    // Game is fully offline; no cleartext/network content needed.
    allowMixedContent: false,
    // Let Chrome DevTools inspect the WebView in debug builds
    // (chrome://inspect). Capacitor enables this automatically for
    // debug builds; kept explicit here for clarity.
    webContentsDebuggingEnabled: true,
  },
  server: {
    // Serve from local files inside the APK. No remote URL, ever:
    // the game must work offline on the P30.
    androidScheme: 'https',
  },
  plugins: {
    SplashScreen: {
      launchShowDuration: 1200,
      launchAutoHide: true,
      backgroundColor: '#060806',
      androidSplashResourceName: 'splash',
      androidScaleType: 'CENTER_CROP',
      showSpinner: false,
    },
    StatusBar: {
      // Immersive fullscreen is set natively (see docs/ANDROID-NOTES.md);
      // this keeps the bar dark if it ever shows.
      style: 'DARK',
      backgroundColor: '#060806',
    },
  },
};

export default config;
