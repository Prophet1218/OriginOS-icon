# OriginOS Icon

A personal customization app for vivo / iQOO phones running **OriginOS 6 / 7** (Android 12+).
The UI is in **English and Hungarian** and follows the phone's language.

## Features

### Icons
- **12 ready-made looks**: Liquid Glass, Glass icons, Clear glass, Material You, Icon only, White glyph, Glass glyph only, Dot Matrix, Full colour 1:1, AMOLED, Pastel, Dark frost.
- **Look editor** (save as many of your own looks as you like):
  - Shape: squircle, circle, rounded with adjustable corners, square, pebble, teardrop, hexagon; size on the home screen.
  - Background: none, the app's own, solid, gradient, **liquid glass**. The colour can be custom, taken from the icon, or from the wallpaper (Monet). Opacity is adjustable, so the wallpaper shows through.
  - Icon: original, single colour, **glass**, dot matrix. Size can be adjusted, and the app's own coloured plate can be cut away so only the symbol is left.
  - Effects: glass rim, highlight, shadow.
- Works with every launcher entry, system apps included (e.g. Phone and Contacts separately). vivo system apps are also written under their alternative package names, so OriginOS picks them up.
- Any installed ADW / Nova-compatible icon pack can be used as the source. Icons can also be replaced one by one, from a pack or from your own image.
- **Apply with Themes** (OriginOS 7): the icon set is placed as an unpacked theme in the Themes app's folder, and the Themes preview opens. Tap *Apply* there. Needs "All files access".
- Other ways to use the icons: pinned shortcuts, the 1×1 icon widget, or an `.itz` export.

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
