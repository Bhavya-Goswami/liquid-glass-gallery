# Liquid Gallery

A photo gallery app built with [Liquid Glass for Android](https://github.com/QWEA0/Liquid-Glass-Android)
(`com.github.QWEA0:liquidglass:v2.0.11` via JitPack) — iOS 26-style SDF refraction,
chromatic dispersion and sensor-driven specular highlights in plain Android Views.
**No Jetpack Compose**: the UI is built in Kotlin code over a `RecyclerView`, because
every glass widget needs to float over that scrolling grid and sample it as its backdrop.

![app icon](app/src/main/res/drawable/ic_launcher_foreground.xml)

## What it does

- **Photo grid** — 16 bundled sample photos (procedurally generated; see below) in a
  2-column grid, tap a photo to open it full-screen.
- **Glass search pill** — a `LiquidGlassView` wrapping an `EditText`; live-filters by
  title, location, category and tags.
- **Glass filter chips** — `LiquidGlassChipGroup` (single selection) + `LiquidGlassChip`:
  All / Nature / City / Ocean / Abstract.
- **Floating glass tab bar** — `LiquidGlassTabBar` with a refracting glass droplet
  (draggable!): Library, Favorites, About.
- **Favorites** — heart any photo (grid badge, detail FAB or detail panel button);
  persisted in `SharedPreferences`.
- **Detail screen** — full-screen photo with glass back/favorite FABs
  (`LiquidGlassFab`), a glass info panel (`LiquidGlassView`) and
  `LiquidGlassButton`s for Favorite / Share (real share sheet).
- **Glass dialog + toast** — About opens a `LiquidGlassDialogBuilder`; favorite
  actions confirm with a `LiquidGlassToast`.

## The integration rules that matter

Copied from the library's docs after getting bitten the obvious way:

1. `enableDynamicBackground = true` on every glass view — otherwise the backdrop is
   captured once and the refraction freezes while scrolling.
2. `backdropSource = recyclerView` on every glass widget. The glass samples its
   *direct parent* by default, but the parent here also contains other glass views,
   so sampling it would nest glass-in-glass. Pointing at the grid directly is exact.
3. `LiquidGlassChipGroup` is transparent, so set `backdropSource` **after** adding
   the chips — the group pushes it to each chip.
4. Refraction needs high-frequency detail behind the glass (photos, text, icons).
   Over a flat gradient it is invisible — which is why the sample photos have grain,
   windows, ridgelines and foam rather than being smooth colour fields.
5. `LiquidGlassDialogBuilder` extends `MaterialAlertDialogBuilder`, so the app theme
   must descend from `Theme.MaterialComponents.*` — under an AppCompat theme it
   throws and crashes (this took out the About tab in v1).
6. A dimmed photo backs the whole screen so glass over the header refracts an image
   instead of the black window background, and the grid padding is inset-aware so
   rows never slide under the chips/dock. Roboto is bundled (`res/font/`) and applied
   to every label, since some devices remap "sans-serif" to a serif system font.

## Build & run

Requirements: JDK 17, Android SDK Platform 36.

```bash
# On this machine JAVA_HOME is not set by default:
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
export ANDROID_HOME=/opt/homebrew/share/android-commandlinetools

./gradlew assembleDebug
# -> app/build/outputs/apk/debug/app-debug.apk

adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.example.liquidglassgallery/.MainActivity
```

Or open the folder in Android Studio and hit Run. `local.properties` (SDK path) is
git-ignored; Android Studio recreates it.

## Regenerating the photos

The 16 sample images are flat-illustration wallpapers drawn by a script:

```bash
pip install Pillow
python3 tools/generate_photos.py   # writes app/src/main/res/drawable-nodpi/photo_*.jpg
```

## Layout of the code

| File | What |
| --- | --- |
| `MainActivity.kt` | Grid + search pill + chip filters + tab bar + about dialog |
| `DetailActivity.kt` | Full-screen photo, glass FABs/panel/buttons, share |
| `PhotoAdapter.kt` | Grid items (photo, title, favorite heart badge) |
| `Photo.kt` | Catalogue (16 photos) + favorites persistence |
| `tools/generate_photos.py` | Generates the bundled sample photos |

Min SDK 24. On API 24–32 the library falls back to its classic blur pipeline;
the full AGSL lens (refraction ring, dispersion, tilt highlight) needs API 33+.
