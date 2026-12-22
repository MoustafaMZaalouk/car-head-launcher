# Car Launcher

A small home-screen replacement for Chinese Android head units. It was written for a
unit with 1–2 GB of RAM on an older Android build, and Arabic and English are both
first-class languages.

* APK size: about 34 KB
* minSdk 21 (Android 5.0), targetSdk 34
* No libraries beyond the Android framework. No services, no receivers, no background
  work except a clock tick while the screen is in front.
* Licence: MIT (see below)

## What works

* **Replaces the home screen.** The app answers the `HOME` intent, so pressing HOME
  opens it instead of the stock launcher.
* **Big clock and date** in the device locale, with a 12/24-hour switch.
* **One-tap projection button.** It finds the app on the unit that runs CarPlay or
  Android Auto and opens it. Detection is by package name first
  (`com.zjinnova.zlink`, `com.carletter.car`, `cn.manstep.phonemirrorBox`,
  `net.easyconn.carman`, `com.suding.speedplay`, Android Auto, Open Headunit,
  Headunit Reloaded), then by matching the app name. You can also pick any installed
  app by hand in Settings, which covers a unit whose projection app has an odd name.
* **Media keys.** Previous, play/pause, next and volume up/down are sent to whatever
  app currently holds the media session.
* **App grid.** Every installed app with a launcher icon, sorted with the device
  locale's collator, icons loaded once so scrolling does not hit the disk.
* **Arabic and English.** Arabic lives in `values-ar`; the layout uses start/end
  gravity and flips to RTL. The in-app language switch (System / العربية / English)
  only changes this launcher, not the rest of the unit.
* **Settings**: language, 12/24-hour clock, projection app, set as default home.

## What does not work

* **Offline maps: not in v1.** There is no map screen and no tile data in this app.
  A legally usable offline tile pack for Egypt cannot be produced here, and shipping a
  placeholder map would be worse than shipping none. See v2 below.
* **No now-playing title or artwork.** Media keys control playback, but the launcher
  does not read the current track; that needs notification-listener access.
* **No widgets, no swipe pages, no OBD/TPMS, no brightness control, no custom
  shortcuts.**
* **Not tested on a physical head unit.** The code compiles against API 34 and the APK
  builds, installs and is signed with a debug key, but the layout has not been seen on
  real hardware. Treat v0.1.0 as a first install you may need to tweak.
* The launcher does not provide CarPlay or Android Auto itself. It only opens the app
  on the unit that does. If the unit has no such app, the button tells you so and opens
  the picker.

## Install on a Chinese head unit

1. Build or download the debug APK (see below).
2. Copy it to a USB stick, open it with the unit's file manager, and allow installs
   from unknown sources when asked.
3. Press HOME. Android asks which home app to use: pick **Car Launcher** and
   **Always**.
   * If the unit never asks, open Car Launcher from the app list, then
     Settings → **Set as default home**.
   * Some units keep a separate "default launcher" entry in factory settings
     (password is often 8888 or 1234); set it there too.
4. Optional: `adb install -r app-debug.apk`

## Build

There is no Gradle wrapper in this repo on purpose. GitHub Actions installs Gradle
itself, and every push to `main` builds the debug APK:

```yaml
JDK 17, Gradle 8.7, Android Gradle Plugin 8.5.2, compileSdk 34
```

The APK appears on the run's page under **Artifacts** as `car-launcher-debug-apk`.
Locally, with Gradle 8.7 and an Android SDK installed:

```
gradle assembleDebug
```

## Licence

MIT. No third-party code is included: the launcher is written from scratch against the
Android framework, so there is no GPL or LGPL code in the repo. Other open-source head
unit launchers were read for reference (LiteDash is GPL-3.0, openlauncher claims MIT but
ships no licence file); nothing was copied from them, which is why this repo can stay
MIT. The package names of the projection apps are facts about those apps, not code.

## v2

* **Offline maps.** The plan is osmdroid (Apache-2.0) reading a user-supplied
  MBTiles/SQLite pack, or Mapsforge (LGPL-3.0) with a `.map` file. Both need map data
  whose licence allows redistribution, which is the real blocker, not the code.
* **Now playing** via `MediaSessionManager` plus notification access.
* Configurable grid, custom shortcuts, screen brightness, day/night colours.
