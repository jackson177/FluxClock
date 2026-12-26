<h1 align="center">Flux Clock</h1>
<p align="center">
  World clocks, alarms, timers and a stopwatch for Android 8.1+<br>
  Built with Jetpack Compose and Material 3 Expressive
</p>
<p align="center">
  <a href="https://github.com/jackson177/FluxClock/releases/download/v1.7.1/FluxClock.apk"><strong>Download Flux Clock 1.7.1 APK</strong></a> ·
  <a href="https://github.com/jackson177/FluxClock/releases/tag/v1.7.1">Changelog and checksum</a> ·
  <a href="https://github.com/jackson177/FluxClock/issues">Report an issue</a>
</p>

## Screenshots

<p align="center">
  <a href="docs/screenshots/clock.webp"><img src="docs/screenshots/clock.webp" width="31%" alt="World clock with Baghdad, Barcelona, London and New York"></a>
  <a href="docs/screenshots/alarms.webp"><img src="docs/screenshots/alarms.webp" width="31%" alt="Upcoming alarm and weekly schedules"></a>
  <a href="docs/screenshots/timer.webp"><img src="docs/screenshots/timer.webp" width="31%" alt="Five-minute countdown and timer presets"></a>
</p>

<p align="center">
  <a href="docs/screenshots/cities.webp"><img src="docs/screenshots/cities.webp" width="23%" alt="City search and region list"></a>
  <a href="docs/screenshots/new-alarm.webp"><img src="docs/screenshots/new-alarm.webp" width="23%" alt="Alarm dial with repeat days and sound controls"></a>
  <a href="docs/screenshots/stopwatch.webp"><img src="docs/screenshots/stopwatch.webp" width="23%" alt="Stopwatch ready to start"></a>
  <a href="docs/screenshots/menu.webp"><img src="docs/screenshots/menu.webp" width="23%" alt="Appearance and notification settings"></a>
</p>

Tap a screenshot to open it at full size.

## Try it out

- **Compare cities.** Pin the places you call most. Tap the opposing arrows and move the slider to find a time that works across time zones.
- **Take a morning off.** Tap **Skip next** on a repeating alarm to skip one occurrence without changing the rest of your week.
- **Run several timers.** Name a timer, press Play, then tap **New** to start another. Switch to the stopwatch to record laps.
- **Make it yours.** Choose system, dark or light mode. Match the clock icon to your wallpaper or keep the purple face.

## Install

Download the APK above and open it on Android. On first launch, review the permissions in **Menu**. Test the five-second alarm with the screen locked and check your alarm volume before relying on it.

<details>
<summary><strong>Alarm options, widgets and backups</strong></summary>

- In Alarms, add or edit a clock. Choose Dial, Type or Wheels. Alarms start at the selected volume unless Gentle wake-up is enabled. Sound volume is relative to the Android alarm stream. Use the system tone picker or grant access to a local audio file. The app tries the default tone if the file becomes unavailable. Snooze and vibrate inherit Menu defaults until overridden.
- Set a wake-up check for three or five minutes. Open the main app after dismissing to cancel the follow-up. The five-minute automatic stop still applies. For Scan, register a physical barcode or QR code first. Scanning is local and the saved comparison value is a digest. Math is available as a fallback for shake or scan.
- Skip next omits one date. A one-time alarm moves to the following day. Undo skip from the alarm row.
- In Clock use the opposing arrows to compare up to 12 hours in either direction, in 15-minute steps. Tap Reorder, drag or use the arrows and tap Save. Pinned and World clock have independent orders. City sun and moon symbols use local time from 6 AM to 6 PM. Barcelona follows Europe/Madrid, Mosul follows Asia/Baghdad.
- In Timer enter a name and press Play. Tap New to add a concurrent timer. Tap its chip to pause, extend or reset. Timer notifications use the system countdown.
- Add the clock widget from the launcher's widget picker. Add the Flux Clock tile using the Quick Settings editor. The tile shows the next alarm and opens Alarms. Live launcher hands require a launcher that recognizes this clock package. Themed icons require launcher support.
- Settings backups contain preferences, alarms and cities. Keep the JSON private. Restoring replaces these entries. Local audio permissions do not transfer to another device. Choose songs again after restoring. Active timers, pending snoozes and stopwatch laps are not exported.

</details>

## Build and test

Use JDK 17, Android SDK 35 and the included Gradle wrapper. The application ID is `com.flux.clock`.

```sh
./gradlew testDebugUnitTest assembleDebug
```

The [build workflow](https://github.com/jackson177/FluxClock/actions/workflows/build.yml) runs tests and builds the release APK. Local release builds require alignment and signing. Keep the keystore private and use the same signing key for updates.

## Credits

Figtree is distributed under the SIL Open Font License in app/src/main/assets/Figtree-OFL.txt. Barcode decoding uses ZXing core and JourneyApps ZXing Android Embedded (Apache License 2.0).
