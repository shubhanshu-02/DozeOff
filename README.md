# DozeOff

Sleep timer for Android 8+. When it ends it can pause all media, pause one app,
force-close one app, close recent apps, or power off the phone.

## Build
    ./gradlew testDebugUnitTest assembleDebug
APK: `app/build/outputs/apk/debug/app-debug.apk` (needs the Android SDK and JDK 17+).

## Phone setup
- **Pause all:** nothing needed. Notification access makes it more reliable.
- **Pause one app:** notification access. For a sideloaded APK on Android 13+, first use
  App info > menu > Allow restricted settings.
- **Force-close, close recents, power off** (Android 11+): choose one of these in the app, tap "Set up" and pair
  once through Developer options > Wireless debugging. No other app is needed.

## Installing the APK by hand
Google Play Protect in some countries (India included) blocks downloaded apps that ask for
notification access. To install anyway, turn scanning off briefly and then back on, or use
`adb install` from a computer.

## Limits of the wireless debugging method
- The phone must be on Wi-Fi when the timer ends. Without it, playback is only paused.
- Android may drop a pairing that goes unused for 7 days. Run setup again, or enable
  "Disable adb authorization timeout" in developer options.
- `WRITE_SECURE_SETTINGS`, granted during setup, lets the app switch wireless debugging on.

## Third-party code
The [Manrope](https://github.com/googlefonts/manrope) font, under the SIL Open Font License (`licenses/`).

[libadb-android](https://github.com/MuntashirAkon/libadb-android) (used under Apache-2.0),
which depends on an LGPL library, plus sun-security-android and Conscrypt. Check their
licences before publishing the app.

## Not yet verified on a device
Everything except the build and the unit tests. Pairing and the `dumpsys activity recents`
format can differ between phone makers.
