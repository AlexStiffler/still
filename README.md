# Still — Minimalist Dark Android Theme

A calm, distraction-free dark theme and native minimalist launcher for Android. Designed for AMOLED displays, fast readability, and only the essential details on screen.

## What is included

| Path | Description |
| --- | --- |
| [Build guide](BUILD.md) | [Download the signed APK](https://github.com/AlexStiffler/still/releases/download/v1.0.0/StillMinimalistDark-v1.0.0.apk) for Android 8.0 or later. Local builds use a separate debug key. |
| `android-launcher/` | Full native Android source (`MainActivity.java`, `ThemePrefs.java`, `AndroidManifest.xml`, `res/values/`, `res/values-night/`) |
| `compose-theme/` | Drop-in Jetpack Compose Material 3 theme (`Color.kt`, `Type.kt`, `Shape.kt`, `Theme.kt`) |
| `wallpapers/` | Three `1440×3200` dark wallpapers (`still-oled-pure.png`, `still-horizon-dark.png`, `still-dotgrid-dark.png`) |
| `tokens.json` | Canonical color, typography, and spacing design tokens |

## Essential Details Shown in Dark Theme

- **Clock** (12h or 24h, optional seconds, tabular numerals so digits never jitter)
- **Date** (Day of week, day, month)
- **Battery** (Live percentage and charging state; shifts subtly to muted sage when charging or muted rose below 15%)
- **Connectivity** (Wi-Fi / Mobile / Offline)
- **Do Not Disturb** indicator (shown only when DND is active)
- **Next Alarm** (pulled live from Android `AlarmManager`)
- **Focus Note** (single quiet editable line on the home screen)
- **Text-Only Favorites** (up to 8 pinned apps, no colorful badges or notification dots)
- **Searchable App Drawer** (instant filtering, long-press to pin/unpin apps)

## Dark Surface & Accent Presets

- **Surfaces**: OLED Black (`#000000`), Matte Graphite (`#0B0B0C`), Warm Obsidian (`#0D0C0A`)
- **Text Hierarchy**: Primary `#F4F4F0` (~19.1:1 on `#000000`), Secondary `#A8A8A2` (~8.8:1), Muted `#767672` (~4.7:1, WCAG AA)
- **Accents**: Bone White (`#F4F4F0`), Sage Mist (`#A7B8A8`), Warm Amber (`#D4A574`), Cool Slate (`#9BB0C1`)

## Installing the Launcher APK on an Android Phone

```bash
adb install -r StillMinimalistDark-v1.0.0.apk
```

After installation:
1. Press the Home button (or open **Settings → Apps → Default apps → Home app**).
2. Choose **Still Minimalist**.
3. Open **Apps**, then long-press any app to pin or unpin it to your home screen.
4. Tap **Theme** in the bottom-right corner to switch dark surface shade, accent tone, 12h/24h clock, alignment, and visible details.

## Rebuilding the APK

Follow [BUILD.md](BUILD.md) to create the script first. Requires Android SDK build-tools `35.0.0`, platform `android-35`, and Java 11+:

```bash
./android-launcher/build.sh
```

## Using the Theme in Your Own Android App

- **XML Views**: Copy `android-launcher/res/values/colors.xml`, `dimens.xml`, `themes.xml`, and `res/values-night/` into your project's `res/` directory.
- **Jetpack Compose (Material 3)**: Copy `compose-theme/*.kt` into your theme package and wrap your root UI with `StillMinimalistDarkTheme { ... }`.

