# OriginOS Icon

A personal customization app for vivo / iQOO phones running **OriginOS 6 / 7** (Android 12+).
The UI is in **English and Hungarian** and follows the phone's language.

## Features

### Icons
- Six styles: **Material You** (Monet-tinted, uses Android 13 themed icons when available), **Dot Matrix** (Nothing-style 28×28 LEDs with a red dot), **Full colour 1:1**, **OriginOS Glass**, **AMOLED Gloss**, **Colour + cushion**.
- Icon size slider (85–130 %).
- Any installed ADW / Nova-compatible **icon pack** can be used as the source.
- Per-app replacement: choose any icon from a pack, or your own image.
- Ways to get the icons on the home screen:
  - **Pinned shortcuts**, one by one or as a batch.
  - **1×1 icon widget**, which has no shortcut badge.
  - **Apply with Themes** (OriginOS 7): the icon set is placed as an unpacked theme in the Themes app's folder, and the Themes preview opens. Tap *Apply* there to change the icons everywhere. Needs "All files access".
  - **Export as an icon theme (.itz)** file.

### Themes (.itz)
- Open any `.itz` file and see its title, author, preview and contents, then pass it to the Themes app.
- **Theme builder**: bundles the current icon style, home and lock wallpapers and a font into one `.itz`.

### Fonts
- Import `.ttf` / `.otf` files, preview them with Hungarian sample text, and package them as a font `.itz`. You then apply the font in the Themes app the normal way.

### Widgets
- Clock & date 4×2, Calendar 2×2, Analog clock 2×2, Digital clock 2×2, App icon 1×1.
- Three looks: Material You, Glass, AMOLED.

> The `.itz` layout follows what OriginOS 6/7 theme files contain, but vivo doesn't document the format. Whether the Themes app accepts a locally made file can depend on the firmware. All `.itz` code lives in `themes/Itz.kt`, so it's easy to adjust.

## Build

Every push to `main` runs GitHub Actions. The workflow builds a signed release APK, uploads it as an artifact and publishes it as a GitHub release named after `versionName`.

Locally: open the project in Android Studio (JDK 17), or run `./gradlew assembleRelease`.

`keystore/originos-icon.jks` is a personal sideload key. It's committed on purpose so that each build can be installed over the previous one.

## Versioning

`MAJOR.FEATURE.FIX`, starting at 1.0.0. The first number is the major version, the second goes up for any change or feature, and the third is for bug fixes only. Bumping a number resets the ones after it to 0.
