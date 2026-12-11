# Maintenance Guide

This document helps the next maintainer ship updates to A4 Photo Sheet.

## Folder Map

| Package | Responsibility |
|---|---|
| `portrait/` | Decode, orient, segment, refine mask, composite |
| `presets/` | Built-in colours, dimensions, saved layouts (Room) |
| `sheet/` | Pure Kotlin geometry, placement, pagination |
| `export/` | PDF rendering, document creation, sharing |
| `ui/editor/` | Portrait selection, crop, background swatches, brush tools |
| `ui/sheet/` | A4 preview, page selector, export controls |
| `app/src/test/` | Geometry, compositing, preset, state regression tests |

## Feature Recipes

### Add a Fourth Background Colour

1. **BackgroundColor.kt** - Add to `BUILT_IN_COLORS`:
   ```kotlin
   val LIGHT_PINK = BackgroundColor(Color.parseColor("#FFB6C1"), "Light pink", "light_pink")
   val BUILT_IN_COLORS = listOf(LIGHT_BLUE, WHITE, LIGHT_GREY, LIGHT_PINK)
   ```
2. **colors.xml** - Add `<color name="bg_light_pink">#FFB6C1</color>`
3. **strings.xml** - Add `<string name="light_pink">Light pink</string>`
4. **PresetsTest.kt** - Add assertion for new colour
5. Run tests: `./gradlew :app:testDebugUnitTest`

### Add a New Photo Size

1. **PhotoSize.kt** - Add to `BUILT_IN_PRESETS`:
   ```kotlin
   val SIZE_40x50 = PhotoSize(40.0, 50.0, "40 × 50 mm")
   val BUILT_IN_PRESETS = listOf(SIZE_35x45, SIZE_25x35, SIZE_2x2_IN, SIZE_40x50)
   ```
2. **strings.xml** - Add label string
3. **SheetGeometryTest.kt** - Add capacity test for the new size
4. **PresetsTest.kt** - Add preset test
5. Run tests

### Upgrade ML Kit Segmentation

1. **gradle/libs.versions.toml** - Update `mlkitSegmentation` version
2. **PortraitSegmenter.kt** - Check for API changes in `SelfieSegmenterOptions`
3. Test on real device with busy backgrounds and fine hair
4. Verify mask quality in `RefineEdgesDialog`

## Preset Schema Changes

When `LayoutPreset` entity changes:

1. Increment Room database version in `PresetDatabase.kt`
2. Add `.fallbackToDestructiveMigration()` for debug builds (already present)
3. For production: write a `Migration` object
4. Old presets will be recreated with defaults on first launch

## Phone Acceptance Test

Run this test on a physical device before each release:

1. **Import sideways portrait**: Pick a photo with EXIF rotation 90°
2. **Correct crop**: Use crop dialog to fix orientation and framing
3. **Order 31 copies**: Set quantity to 31 (specific quantity mode)
4. **Inspect both PDF pages**: Page 1 has 30, page 2 has 1
5. **Print at 100%**: Select A4, Actual size, measure one 35×45 mm photo
6. **Airplane mode**: Enable airplane mode, repeat steps 1-5
7. **Cancel save dialog**: Tap Save PDF → Cancel → Save PDF again

Record which checks passed/failed.

## Real-Phone Segmentation Test

1. Take a portrait with busy background and fine hair
2. Process in app, zoom to check ears, glasses, hair edges
3. Use Refine Edges to correct any issues
4. Export PDF, open in second app (e.g., Google Drive PDF viewer)
5. Zoom into a tile and compare against on-screen preview
6. Verify no colour fringing, clean edges

## GitHub-Only Maintenance Walkthrough

### Create a Branch
```bash
git checkout -b add-light-pink-background
```

### Change One Preset and Its Test

Edit `BackgroundColor.kt` and `PresetsTest.kt` as shown above.

### Push and Inspect Actions
```bash
git add .
git commit -m "Add light pink background colour"
git push origin add-light-pink-background
```

Go to GitHub → Actions → watch the workflow run.

### Install the Branch APK

1. Download the artifact from the Actions run
2. Install on phone (see README)
3. Verify the new colour appears and works

### Merge

If tests pass and manual test succeeds:
```bash
git checkout main
git merge add-light-pink-background
git push origin main
```

## Version Code and Version Name

In `app/build.gradle.kts`:

```kotlin
defaultConfig {
    versionCode = 1        // Increment for each Play Store upload
    versionName = "1.0.0"  // Semantic version for users
}
```

- `versionCode`: Integer, must increase monotonically. Android uses this to determine updates.
- `versionName`: String, shown to users. Follow semver: MAJOR.MINOR.PATCH

## What NOT to Commit

- `*.keystore` / `*.jks` - signing keys
- `local.properties` - SDK paths
- `.idea/` / `*.iml` - IDE settings
- `app/build/` - build outputs
- `*.apk` - built APKs (except in CI artifacts)
- `gradle.properties` with secrets

The `.gitignore` covers these.

## Generated Gradle Wrapper

The wrapper files (`gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`) are committed. They were generated with:

```bash
gradle wrapper --gradle-version 8.11.1 --distribution-type bin
```

The checksum in `gradle-wrapper.properties` matches the official Gradle distribution.

## Updating the Wrapper

```bash
./gradlew wrapper --gradle-version 8.12 --distribution-type bin
git add gradle/wrapper/gradle-wrapper.jar gradle/wrapper/gradle-wrapper.properties gradlew gradlew.bat
git commit -m "Upgrade Gradle wrapper to 8.12"
```

## Dependencies to Watch

- **AGP**: `com.android.application` - sync with Android Studio releases
- **Kotlin**: `org.jetbrains.kotlin.android` - keep in sync with Compose Compiler
- **Compose BOM**: `androidx.compose:compose-bom` - drives all Compose library versions
- **ML Kit**: `com.google.mlkit:segmentation-selfie` - beta, check release notes
- **Room**: `androidx.room:room-*` - database schema changes need migrations

## Testing Checklist Before Release

- [ ] All unit tests pass (`./gradlew :app:testDebugUnitTest`)
- [ ] Debug APK builds (`./gradlew :app:assembleDebug`)
- [ ] Phone test: import, segment, refine, preview, export, print
- [ ] Airplane mode test
- [ ] Cancel/retry save dialog
- [ ] Preset save/load
- [ ] Landscape + custom margins + zero gaps

## Support Channels

- GitHub Issues for bugs
- ML Kit documentation: https://developers.google.com/ml-kit/vision/selfie-segmentation/android
- AndroidX release notes: https://developer.android.com/jetpack/androidx/releases
