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
- **Close one app, close recent apps, turn off phone:** Accessibility access, asked for
  on the first Start.

## Limits
- Behind a PIN, pattern or fingerprint lock, Android lets no app open settings or recent apps.
  The two "close" actions then stop the sound and leave the apps open.
- The buttons are found by their wording on screen, which differs between phone makers.
- Some phones ask for the PIN before turning off.

## Installing the APK by hand
Google Play Protect in some countries (India included) blocks downloaded apps that ask for
notification or accessibility access. To install anyway, turn scanning off briefly and then
back on, or use `adb install` from a computer.

## Publishing on Google Play
The Accessibility service needs a declaration in Play Console, a demo video, a mention in
the store listing and the in-app consent sheet (already built). See the
[policy](https://support.google.com/googleplay/android-developer/answer/10964491).

## Third-party code
The [Manrope](https://github.com/googlefonts/manrope) font, under the SIL Open Font License (`licenses/`).

## Tested on
An Android 11 emulator with the stock launcher. All five actions work with the screen off,
and allowing access from a fresh install returns to the app with the timer running. Behind a
lock screen:

| Screen off with | Close one app | Close recent apps | Turn off phone |
|---|---|---|---|
| Swipe lock | Closes it | Clears them | Not tried |
| PIN lock | Tells the app to stop playing | Pauses only | Turns off |

Other makes, Samsung included, word and arrange these menus differently and still need
trying. `adb logcat -s DozeOff` shows each button it pressed.
