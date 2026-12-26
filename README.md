<p align="center">
  <img src="docs/icon.svg" width="128" alt="Flux Clock app icon">
</p>

<h1 align="center">Flux Clock</h1>

<p align="center">World clocks, alarms, timers and a stopwatch.</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.1%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 8.1 or newer">
  <img src="https://img.shields.io/badge/Jetpack-Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Material%203-Expressive-6750A4?style=flat-square" alt="Material 3 Expressive">
</p>

<p align="center">
  <a href="https://github.com/jackson177/FluxClock/releases/download/v1.7.1/FluxClock.apk"><img src="https://img.shields.io/badge/Download-Flux%20Clock%201.7.1-6750A4?style=for-the-badge&logo=android&logoColor=white" alt="Download Flux Clock 1.7.1"></a>
</p>

<p align="center">
  <a href="https://github.com/jackson177/FluxClock/releases/tag/v1.7.1">Changelog and checksum</a> ·
  <a href="https://github.com/jackson177/FluxClock/issues">Report an issue</a>
</p>

<p align="center">
  <a href="#screenshots">Screenshots</a> ·
  <a href="#features">Features</a> ·
  <a href="#install">Install</a> ·
  <a href="#build-and-test">Build</a>
</p>

## Screenshots

<table>
  <tr>
    <td align="center" valign="top" width="33%">
      <a href="docs/screenshots/clock.webp"><img src="docs/screenshots/clock.webp" width="250" alt="World clock screen in Flux Clock"></a><br>
      <strong>World clock</strong><br>
      <sub>Compare the time in the cities you care about.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <a href="docs/screenshots/alarms.webp"><img src="docs/screenshots/alarms.webp" width="250" alt="Alarms screen in Flux Clock"></a><br>
      <strong>Alarms</strong><br>
      <sub>See the next alarm and weekly schedules.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <a href="docs/screenshots/timer.webp"><img src="docs/screenshots/timer.webp" width="250" alt="Timer screen in Flux Clock"></a><br>
      <strong>Timer</strong><br>
      <sub>Start a countdown or use a preset.</sub>
    </td>
  </tr>
</table>

<details>
<summary><strong>See 4 more screenshots</strong></summary>
<br>

<table>
  <tr>
    <td align="center" valign="top" width="33%">
      <a href="docs/screenshots/cities.webp"><img src="docs/screenshots/cities.webp" width="250" alt="City search screen in Flux Clock"></a><br>
      <strong>City search</strong><br>
      <sub>Find cities by name or region.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <a href="docs/screenshots/new-alarm.webp"><img src="docs/screenshots/new-alarm.webp" width="250" alt="New alarm screen in Flux Clock"></a><br>
      <strong>New alarm</strong><br>
      <sub>Set the time, repeat days and sound.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <a href="docs/screenshots/stopwatch.webp"><img src="docs/screenshots/stopwatch.webp" width="250" alt="Stopwatch screen in Flux Clock"></a><br>
      <strong>Stopwatch</strong><br>
      <sub>Time activities and record laps.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top" width="33%">
      <a href="docs/screenshots/menu.webp"><img src="docs/screenshots/menu.webp" width="250" alt="Menu screen in Flux Clock"></a><br>
      <strong>Menu</strong><br>
      <sub>Appearance and notification settings.</sub>
    </td>
  </tr>
</table>

</details>

Tap a screenshot to open it at full size.

## Features

<table>
  <tr>
    <td width="50%" valign="top"><strong>🌍 Compare cities</strong><br>Pin the places you call most, then use the slider to find a time that works across time zones.</td>
    <td width="50%" valign="top"><strong>⏰ Skip next</strong><br>Skip one occurrence of a repeating alarm without changing the rest of your week.</td>
  </tr>
  <tr>
    <td width="50%" valign="top"><strong>⏳ Several timers</strong><br>Name a timer, press Play, then tap <strong>New</strong> to start another.</td>
    <td width="50%" valign="top"><strong>🎨 Make it yours</strong><br>Choose system, dark or light mode, and match the clock icon to your wallpaper or keep it purple.</td>
  </tr>
</table>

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
