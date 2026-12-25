# Car Launcher

A home-screen replacement for Chinese Android head units, built for a unit with 1–2 GB of
RAM on an older Android build. Arabic and English are both first-class.

* minSdk 21 (Android 5.0), targetSdk 34, version 0.4.0
* Dependencies: osmdroid (Apache-2.0) for the map view, Lucide icons (ISC) as vector
  drawables. Everything else is the Android framework: no services of its own, no
  receivers, no analytics.
* Licence: MIT for this code; Apache-2.0 and ISC for the two dependencies (see Licence)

![Focus layout: one large clock and a dock of round buttons](docs/screens/08-home-focus-en.png)

## Design system

The screens are built from one token file (`Tokens.java`), not from ad-hoc numbers:

* **Type scale**: display 76, title 26, heading 19, body 15, caption 13, label 11 (sp).
  The clock is the only display-size text on the screen.
* **Spacing**: a 4dp sub-grid inside an 8dp rhythm — 4, 8, 12, 16, 24, 32. Every padding
  and margin comes from it.
* **Radii**: 4 (dots), 12 (controls and chips), 20 (cards). Nothing else.
* **Elevation**: one model — flat surfaces with a 1dp hairline edge at 12% contrast, no
  drop shadows anywhere. Shadows read as mud on a car screen.
* **Icons**: Lucide only, ISC licence, converted from the official SVGs to Android vector
  drawables at 24dp. No mixed styles and no hand-drawn shapes.
* **Palette**: one deep neutral background (#0B0F13) that stays readable in daylight, two
  surface steps, four accents, and a light theme built from the same tokens.
* **Arabic**: RTL gravity throughout, no letter-spacing (it breaks Arabic joining), no
  all-caps (Arabic has no case), one weight family for Arabic so nothing turns muddy at
  distance, and Latin digits everywhere — Android would otherwise format an Arabic locale
  with Arabic-Indic digits, giving a clock that does not match the speed readout.

## Screenshots

Real captures of the built APK on an Android 30 emulator at 1024x600, produced by
`.github/workflows/screens.yml` — not mockups. The three home layouts, then Arabic and the
other screens:

| Cards | Tiles | Focus |
| --- | --- | --- |
| ![Cards layout, English](docs/screens/01-home-en.png) | ![Tiles layout, English](docs/screens/07-home-tiles-en.png) | ![Focus layout, English](docs/screens/08-home-focus-en.png) |

| Cards, Arabic (RTL) | Apps grid | Map |
| --- | --- | --- |
| ![Cards layout, Arabic](docs/screens/05-home-ar.png) | ![Apps grid](docs/screens/02-apps-en.png) | ![Map screen](docs/screens/04-map-en.png) |

## What works

**Home screen**
* Answers the `HOME` intent, so HOME opens it instead of the stock launcher.
* Big clock and date in the device locale, 12/24-hour switch.
* Two pages you swipe between: a dashboard page and the full app grid. Page dots at the
  bottom also switch pages.
* Speed from GPS and heading from the compass in the header, both optional.
* Dark and light themes, four accent colours, all sized for glancing at while driving.

**Projection and navigation**
* One tap opens the app on the unit that runs CarPlay or Android Auto. It looks for
  `com.zjinnova.zlink`, `com.carletter.car`, `cn.manstep.phonemirrorBox`,
  `net.easyconn.carman`, `com.suding.speedplay`, Android Auto, Open Headunit and Headunit
  Reloaded, then falls back to matching the app name, and you can pin any app by hand.
* One tap opens the navigation app that is installed — Google Maps first, then Waze, then
  Yandex Maps — with a `geo:` intent carrying your current position when there is a fix.
  No Maps SDK, no API key, nothing to bill.
* The map screen uses OpenStreetMap tiles through osmdroid: pan, zoom, my-location, a night
  tint, and **Download this area**, which caches a chosen radius (about 5, 15 or 30 km,
  zoom 11–16) so that area keeps working without a connection.

**Music**
* A player for audio already on the unit: it lists every track the system indexes, plays
  them with one MediaPlayer, and advances through the queue on its own. Previous, play/pause
  and next also work as media keys for whatever other app is playing.
* It needs read access to audio (READ_MEDIA_AUDIO on Android 13+, READ_EXTERNAL_STORAGE
  below that) and asks for it the first time the player opens.

**Bluetooth**
* A panel listing the phones already paired with the unit, with a Connect button that asks
  the system for an A2DP connection, a Turn-on button when the radio is off, and a link to
  the system Bluetooth settings.
* The A2DP connect call is a hidden platform method, so it is made reflectively: when the
  unit refuses, the panel opens the system Bluetooth screen instead of pretending it worked.

**Home layouts**
* Three, switchable in Settings: **Cards** (stacked cards), **Tiles** (a dashboard of large
  tiles) and **Focus** (one huge clock with a dock of round buttons). All three use the same
  tokens, icons and Arabic rules.

**Media keys**
* With notification access granted, the card shows the track title, artist and album art.
  Without it, the card says so and offers the settings link; nothing else breaks.

**Controls**
* Brightness and volume sliders. Brightness changes the system setting when the app has
  `WRITE_SETTINGS`; otherwise it only dims the launcher window, which is the honest limit.
* One-tap shortcuts to Wi-Fi and Bluetooth settings, and to the camera app when the unit
  resolves a camera intent (some head units do not).

**Apps**
* Every installed app with a launcher icon, sorted by the device locale's collator, icons
  loaded once.
* Long-press an app to pin it. Pinned apps come first in the grid and appear in a strip on
  the dashboard page.

## What does not work

* **No Google Maps SDK.** It needs a billing-enabled API key, so navigation is a `geo:`
  intent into the installed app instead. The map screen is OpenStreetMap, not Google.
* **No offline map data in the APK.** Nothing ships; the download action fills a cache on
  the device. The OpenStreetMap tile servers are run by volunteers on a usage policy meant
  for ordinary browsing, not bulk copying, so the downloader is deliberately small-radius
  and should not be hammered. For serious offline coverage, point osmdroid at a commercial
  tile provider or a self-hosted server.
* **No reversing-camera feed.** A reversing camera on these units is wired to the unit's own
  hardware and appears when reverse gear is engaged; a launcher cannot capture it. The
  Camera button opens the camera app if one exists.
* **Brightness may be window-only** until the app is granted `WRITE_SETTINGS`.
* **No widgets, no swipe-up app drawer, no OBD/TPMS, no custom shortcut rows.**
* **No streaming.** The player only plays files on the unit; it is not Spotify or YouTube
  Music. Those still work through the media keys and the now-playing card.
* **Bluetooth pairing is the system's job.** The panel connects to phones that are already
  paired; new pairing goes through the unit's Bluetooth settings.
* **Not tested on a physical head unit.** The code compiles against API 34 and the APK
  builds and installs, but the layout has not been seen on real hardware. Sizes scale from
  the screen's dp, so anything that looks off is a small tweak, not a rewrite.

## Install on a Chinese head unit

1. Build or download the debug APK (see below).
2. Copy it to a USB stick, open it with the unit's file manager, allow installs from
   unknown sources.
3. Press HOME. Android asks which home app to use: pick **Car Launcher** and **Always**.
   * If it never asks, open Car Launcher from the app list, then Settings →
     **Set as default home**.
   * Some units keep a separate "default launcher" entry in factory settings (password is
     often 8888 or 1234); set it there too.
4. Optional: `adb install -r app-debug.apk`

Permissions the app may ask for, and why: location for the speed readout, the map's
my-location and the navigation intent; notification access, optional, for the track name;
`WRITE_SETTINGS`, optional, for system brightness.

## Build

There is no Gradle wrapper in this repo on purpose. GitHub Actions installs Gradle itself,
and every push to `main` builds the debug APK (JDK 17, Gradle 8.7, AGP 8.5.2, compileSdk
34). The APK appears on the run's page under **Artifacts** as `car-launcher-debug-apk`.
Locally, with Gradle 8.7 and an Android SDK installed: `gradle assembleDebug`.

## Licence

MIT for this code (see `LICENSE`). osmdroid is Apache-2.0 and is the only third-party
library in the APK; its notice is kept in the dependency, not copied into this repo.
Icons are from [Lucide](https://lucide.dev), ISC licence, converted from the official SVGs
into vector drawables under `app/src/main/res/drawable`.

Other open-source head-unit launchers were read for reference — LiteDash (GPL-3.0) and
openlauncher (claims MIT, ships no licence file). No code was copied from either, which is
why this repo can stay MIT. The package names of the projection and navigation apps are
facts about those apps, not code.

## Next

* Offline tile packs from a provider that allows redistribution, instead of a cache.
* A reversing-camera intent for units that expose one.
* Configurable grid and custom shortcut rows.
