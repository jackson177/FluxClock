# Flux Clock 1.7

Android 8.1 and newer. The application ID is `com.flux.clock`. Build with JDK 17, Android SDK 35 and the included Gradle wrapper.

## What changed in 1.7

Swipe between Clock, Alarms, Timer and Menu, or tap a tab. The pill follows the page, and icons fill as it reaches them. Scroll down to shrink **Add city** or **New alarm** to a square. Scroll back to expand the label.

The alarm list now appears without staggered delays. Enabled alarms change shape and tint, and the bell moves when the next alarm changes. The countdown ring moves smoothly. Switching to the stopwatch and back preserves your timer selection.

## Run

Use `./gradlew testDebugUnitTest assembleDebug` or the included **Build Flux Clock** workflow for local development. For distribution, run `./gradlew assembleRelease`, then align and sign the unsigned APK under `app/build/outputs/apk/release/` with Android build tools. Keep the release keystore and password private. The debug build uses a different certificate.

## On the phone

- Open Menu to review permissions, choose appearance, and enable bedtime, next alarm, keep-screen-on and dark-room options. Test the five-second alarm once with the app visible and once with the screen locked. Check the system alarm volume before relying on it.
- In Alarms, add or edit a clock. Choose Dial, Type or Wheels. Alarms start at the selected volume unless Gentle wake-up is enabled. Sound volume is relative to the Android alarm stream. Use the system tone picker or grant access to a local audio file. The app tries the default tone if the file becomes unavailable. Snooze and vibrate inherit Menu defaults until overridden.
- Set a wake-up check for three or five minutes. Open the main app after dismissing to cancel the follow-up. The five-minute automatic stop still applies. For Scan, register a physical barcode or QR code first. Scanning is local and the saved comparison value is a digest. Math is available as a fallback for shake or scan.
- Skip next omits one date. A one-time alarm moves to the following day. Undo skip from the alarm row.
- In Clock use the opposing arrows to compare up to 12 hours in either direction, in 15-minute steps. Tap Reorder, drag or use the arrows and tap Save. Pinned and World clock have independent orders. City sun and moon symbols use local time from 6 AM to 6 PM. Barcelona follows Europe/Madrid, Mosul follows Asia/Baghdad.
- In Timer enter a name and press Play. Tap New to add a concurrent timer. Tap its chip to pause, extend or reset. Timer notifications use the system countdown.
- Add the clock widget from the launcher's widget picker. Add the Flux Clock tile using the Quick Settings editor. The tile shows the next alarm and opens Alarms. Live launcher hands require a launcher that recognizes this clock package. Themed icons require launcher support.
- Settings backups contain preferences, alarms and cities. Keep the JSON private. Restoring replaces these entries. Local audio permissions do not transfer to another device. Choose songs again after restoring. Active timers, pending snoozes and stopwatch laps are not exported.

## Credits

Figtree is distributed under the SIL Open Font License in app/src/main/assets/Figtree-OFL.txt. Barcode decoding uses ZXing core and JourneyApps ZXing Android Embedded (Apache License 2.0).
