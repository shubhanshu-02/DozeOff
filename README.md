# DozeOff

Sleep timer for Android 8+. When it ends it can pause all media,
force-close one app, close recent apps, or power off the phone.

## Build
    ./gradlew testDebugUnitTest assembleDebug
APK: `app/build/outputs/apk/debug/app-debug.apk` (needs the Android SDK and JDK 17+).

## Phone setup
- **Pause all:** nothing needed.
- **Force-close, close recents, power off** (Android 11+): tap "Set up" in the app and pair
  once through Developer options > Wireless debugging. No other app is needed.

## Keep these permissions out
Google Play Protect blocks installing a downloaded APK that declares notification access,
accessibility, or SMS reading/receiving. DozeOff declares none of them.

## Limits of the wireless debugging method
- The phone must be on Wi-Fi when the timer ends. Without it, playback is only paused.
- Android may drop a pairing that goes unused for 7 days. Run setup again, or enable
  "Disable adb authorization timeout" in developer options.
- `WRITE_SECURE_SETTINGS`, granted during setup, lets the app switch wireless debugging on.

## Third-party code
[libadb-android](https://github.com/MuntashirAkon/libadb-android) (used under Apache-2.0),
which depends on an LGPL library, plus sun-security-android and Conscrypt. Check their
licences before publishing the app.

## Not yet verified on a device
Everything except the build and the unit tests. Pairing and the `dumpsys activity recents`
format can differ between phone makers.
