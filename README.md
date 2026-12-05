# Minimal

A black-and-white Android launcher: fewer colours, fewer triggers, less mindless scrolling.

**[Website](https://drymek.github.io/minimal/) · [Download APK](https://github.com/drymek/minimal/releases/latest/download/minimal.apk)**

| Home | All apps | Music | Usage | Brake |
|---|---|---|---|---|
| ![](docs/screenshots/home.png) | ![](docs/screenshots/drawer.png) | ![](docs/screenshots/music.png) | ![](docs/screenshots/usage.png) | ![](docs/screenshots/brake.png) |

## Features

- **Monochrome icons.** A white glyph on a dark tile, taken from Android 13+ themed-icon layers; other icons are desaturated.
- **Free-form home screen.** Long-press and drag an icon to any cell of the grid, with drop targets shown while dragging.
- **All apps, A–Z.** Diacritic-insensitive search and a letter rail you can scrub with your finger.
- **Hide apps** from the list and from search.
- **Music controls.** A separate player for every music app you pick (Spotify, podcasts, audiobooks…), in your own order.
- **Usage.** Screen time and background time for each app — today or the last 7 days.
- **Brake.** Selected apps open only after a 5-second pause that shows how long you have already spent in them today.
- **Gestures.** Swipe down for notifications, double-tap to lock the screen.
- **Work profile** apps appear in the list like any other app.
- **No internet.** The app has no network permission and sends nothing anywhere.
- **English and Polish**, following the system language (or the per-app language on Android 13+).

## Install

1. Download the [latest APK](https://github.com/drymek/minimal/releases/latest) and install it (Android will ask to allow installs from your browser).
2. Open the **Minimal** icon and accept making it your home app.

Requires Android 10 or newer.

### Permissions it asks for

| Feature | Permission | Where to grant it |
|---|---|---|
| Music controls | Notification access | Music screen → “Grant access” |
| Usage screen, brake | Usage access | Usage screen → “Grant access” |
| Double-tap to lock | Accessibility (“Minimal – gestures”) | Prompted on the first double tap |

On Android 13+ the switches for sideloaded apps may be greyed out: *App info → ⋮ → “Allow restricted settings”*.

## Building

```sh
./gradlew testDebugUnitTest assembleDebug   # tests + debug APK
./gradlew recordRoborazziDebug              # refresh docs/screenshots
```

Requires JDK 17 and the Android SDK (platform 35). Screenshots render the real screens with fake data (`app/src/test/.../screenshots`).

To release, push a `vX.Y.Z` tag — GitHub Actions builds, signs and publishes the APK.

UI strings live in `app/src/main/res/values/strings.xml` (English) and `values-pl/strings.xml` (Polish); a unit test fails if a translation is missing.

Architecture and design decisions: [DESIGN.md](DESIGN.md).

## License

[MIT](LICENSE)
