# DozeOff

Sleep timer for Android 8+. When it ends it can pause all media, pause one app,
force-close one app, close recent apps, or power off the phone.

## Build
    ./gradlew testDebugUnitTest assembleRelease
APK: `app/build/outputs/apk/release/app-release.apk` (needs the Android SDK and JDK 17+). It is
signed with the debug key; use your own key for a store upload.

## Phone setup
- **Pause all:** nothing needed. Notification access makes it more reliable.
- **Pause one app:** notification access. For a sideloaded APK on Android 13+, first use
  App info > menu > Allow restricted settings.
- **Close one app, close recent apps, turn off phone:** choose one, tap "Set up", agree,
  and switch DozeOff on under Accessibility. No developer options, pairing or Wi-Fi.

## Limits
- Android does not let an app open settings or recent apps over a lock screen. If the phone
  is locked when the timer ends, the two "close" actions only pause.
- The buttons are found by their wording on screen, which differs between phone makers.
- Some phones ask for the PIN before turning off.

## Installing the APK by hand
Google Play Protect in some countries (India included) blocks downloaded apps that ask for
notification or accessibility access. To install anyway, turn scanning off briefly and then
back on, or use `adb install` from a computer.

## Publishing on Google Play
The Accessibility service needs a declaration in Play Console, a demo video, a mention in
the store listing and the in-app consent screen (already built). See the
[policy](https://support.google.com/googleplay/android-developer/answer/10964491).

## Third-party code
The [Manrope](https://github.com/googlefonts/manrope) font, under the SIL Open Font License (`licenses/`).

## Not yet verified on a device
Everything except the build and the tests. The button pressing in particular needs trying on
each make of phone.
