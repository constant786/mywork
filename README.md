# A4 Photo Sheet

An offline, native Android app for neighbourhood photo and print shops. Pick a portrait, remove its background on-device, choose a solid background colour, and save a print-ready A4 PDF sheet of 30 identical photos.

## Features

- **On-device background removal** using Google ML Kit Selfie Segmentation (no internet required)
- **Three background colours**: Light blue (#BFDFFF), White (#FFFFFF), Light grey (#E6E6E6)
- **Print-ready PDF** with exact 35×45 mm, 25×35 mm, or 2×2 in photos at 300 PPI
- **Layout options**: margins, gaps, paper orientation, cut marks, custom quantities
- **Edge refinement** with erase/restore brushes, undo, and reset
- **Saved presets** for repeat jobs
- **Works offline** - test in airplane mode

## Building from Source

### Prerequisites
- GitHub account
- Android phone (API 26+ / Android 8.0+) for testing

### Step 1: Upload to GitHub

1. Create a new repository on GitHub (e.g., `a4photosheet`)
2. Clone it locally:
   ```bash
   git clone https://github.com/YOUR_USERNAME/a4photosheet.git
   cd a4photosheet
   ```
3. Copy all files from this project into the repository
4. Commit and push:
   ```bash
   git add .
   git commit -m "Initial commit"
   git push origin main
   ```

### Step 2: Watch the Build

1. Go to your repository on GitHub
2. Click the **Actions** tab
3. The "Build debug APK" workflow runs automatically on push
4. Wait for the green checkmark (typically 3-5 minutes)

### Step 3: Download the APK

1. Click on the completed workflow run
2. Under **Artifacts**, download `A4PhotoSheet-debug`
3. Extract the ZIP to get `app-debug.apk`

### Step 4: Install on Android

**Option A: Direct install (recommended)**
1. Transfer `app-debug.apk` to your phone (USB, email, cloud, etc.)
2. Open the file on your phone
3. Allow "Install unknown apps" if prompted
4. Tap Install

**Option B: ADB install**
```bash
adb install app-debug.apk
```

### Step 5: Test Physical Print Size

1. Open the app, choose a portrait photo
2. Wait for background removal (happens automatically)
3. Tap "Preview sheet" → "Save PDF"
4. Open the PDF in a viewer (Google PDF Viewer, Adobe Reader, etc.)
5. Print at **100% / Actual size** on A4 paper
6. Measure a photo with a ruler - it should be exactly 35×45 mm

## CI/CD Details

The GitHub Actions workflow (`.github/workflows/build_debug_apk.yml`):
- Runs on `ubuntu-24.04` with JDK 17 (Temurin)
- Installs Android SDK 35 and build tools 35.0.0
- Runs unit tests (`testDebugUnitTest`)
- Builds debug APK (`assembleDebug`)
- Uploads APK as artifact (retained 14 days)

**Note on debug signing**: Each CI run generates a new debug signing certificate. If you install an APK from one run, then install from another run, Android will treat it as a different app and require uninstall first. This is normal for debug builds.

## Troubleshooting

### Build fails in GitHub Actions
- Check the Actions log for the exact error
- Common issues: dependency resolution, SDK licenses, Kotlin version mismatches

### App crashes on phone
- Enable USB debugging on your phone
- Connect via USB and run: `adb logcat | grep A4PhotoSheet`
- Or use standalone [Android Platform Tools](https://developer.android.com/tools/releases/platform-tools) to capture logs

### PDF prints at wrong size
- Ensure printer settings: **Paper size = A4**, **Scale = 100% / Actual size**
- Disable "Fit to page" or "Scale to fit"
- Some printers have a "Borderless" option that can affect margins

## Project Structure

```
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/in/murad/a4photosheet/
│   │   │   │   ├── portrait/       # Image decode, segmentation, compositing
│   │   │   │   ├── presets/        # Photo sizes, colours, layout presets
│   │   │   │   ├── sheet/          # Pure Kotlin geometry engine
│   │   │   │   ├── export/         # PDF rendering
│   │   │   │   ├── ui/editor/      # Portrait selection, crop, background, refine
│   │   │   │   ├── ui/sheet/       # A4 preview, page selector, export
│   │   │   │   ├── A4PhotoSheetApplication.kt
│   │   │   │   └── MainActivity.kt
│   │   │   ├── res/                # Strings, colors, themes, XML configs
│   │   │   └── AndroidManifest.xml
│   │   └── test/                   # JVM unit tests
│   ├── build.gradle.kts
│   └── ...
├── gradle/
│   ├── libs.versions.toml          # Central dependency versions
│   └── wrapper/                    # Gradle wrapper
├── .github/workflows/              # CI workflow
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradlew / gradlew.bat
└── README.md
```

## Adding a Fourth Background Colour

Edit these files:
1. `app/src/main/java/in/murad/a4photosheet/presets/BackgroundColor.kt` - add to `BUILT_IN_COLORS`
2. `app/src/main/res/values/colors.xml` - add color resource
3. `app/src/main/res/values/strings.xml` - add label string
4. `app/src/test/java/in/murad/a4photosheet/presets/PresetsTest.kt` - add test

## Adding a New Photo Size

Edit these files:
1. `app/src/main/java/in/murad/a4photosheet/presets/PhotoSize.kt` - add to `BUILT_IN_PRESETS`
2. `app/src/main/res/values/strings.xml` - add label string
3. `app/src/test/java/in/murad/a4photosheet/sheet/SheetGeometryTest.kt` - add capacity test
4. `app/src/test/java/in/murad/a4photosheet/presets/PresetsTest.kt` - add preset test

## Versioning

In `app/build.gradle.kts`:
- `versionCode` - integer, increment for each release (1, 2, 3...)
- `versionName` - string, semantic version (1.0.0, 1.1.0, 2.0.0...)

## License

This project is for educational/demo purposes.
