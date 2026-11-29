<div align="center">
  <img src="./docs/icon-512.png" style="width: 128px; height: 128px;">
</div>

<h1 align="center">
  Pixel Watermarker
</h1>

<p align="center">
  <a href="https://kotlinlang.org/" target="_blank"><img src="https://img.shields.io/badge/Kotlin-7f52ff.svg?logo=kotlin&logoColor=white&style=for-the-badge" alt="Kotlin"/></a>
  <a href="https://developer.android.com/" target="_blank"><img src="https://img.shields.io/badge/Android-34a853?logo=android&logoColor=white&style=for-the-badge" alt="Android"/></a>
  <img src="https://img.shields.io/badge/minSdk-30-blue.svg?style=for-the-badge" alt="minSdk 30"/>
  <a href="./LICENSE" target="_blank"><img src="https://img.shields.io/badge/License-MIT-green.svg?style=for-the-badge" alt="MIT License"/></a>
  <a href="https://github.com/mikotossd/pixel-watermarker/actions/workflows/android.yml" target="_blank"><img src="https://github.com/mikotossd/pixel-watermarker/actions/workflows/android.yml/badge.svg" alt="Android CI"/></a>
</p>

<p align="center">
  English | <a href="./README.md">简体中文</a>
</p>

> Native-looking watermarks for Pixel photos — one job, done smoothly.

Pixel Watermarker is a small Android tool: pick a photo and the model, lens, exposure, capture time and GPS are filled in from EXIF automatically. Edit anything or nothing, then save. Everything runs on the device — no network, no account, no ads.

## Features

- **Two styles**: **Floating** (four-colour or mono G mark, model name and signature stacked at the bottom centre) and **Footer bar** (white strip with lens/time on the left, G mark and a hairline divider in the centre, camera parameters and coordinates on the right)
- **EXIF autofill**: model, 35 mm equivalent, aperture/shutter/ISO, capture time and GPS; the time honours `OffsetTimeOriginal` so it matches the system gallery
- **Editable text**: model and signature are plain text fields, plus a hex colour (`#FFD540`) that the mono G follows
- **Google Sans**: UI and watermark both use it; Material 3 with Material You dynamic colour
- **WYSIWYG**: the preview and the export run through the same renderer, pixel for pixel
- **Metadata preserved**: capture time, model, parameters and GPS are written back into the exported JPEG, orientation normalised to 1
- **Visible in Google Photos**: exports land in the camera roll (`DCIM/Camera`) with `DATE_TAKEN`, so they appear on the Photos home screen without enabling extra folder backups
- **Share target**: share a photo from Gallery/Camera straight into the editor
- **No network**: no networking code at all; the only permission is `ACCESS_MEDIA_LOCATION`, used to read the GPS block of photos

## Getting started

### Requirements
* Android Studio Ladybug (2024.2.1) or newer
* JDK 17
* Android SDK 35 + Build-Tools 36.1.0

### Build and run
1. Clone the repository:
   ```bash
   git clone https://github.com/mikotossd/pixel-watermarker.git
   ```
2. Open the project in Android Studio and let Gradle sync.
3. The first build downloads Google Sans (needs Python 3 with `fonttools` and `brotli`); the font is not redistributed — see [NOTICE.md](./NOTICE.md).
4. Run on a device or emulator.

Command line:

```bash
./gradlew assembleDebug            # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest   # render + EXIF tests, output in app/build/preview/
```

## Project layout

| Path | What it is |
| --- | --- |
| `ui/` | Compose screens and `EditorViewModel` (MVVM, single StateFlow) |
| `watermark/` | `WatermarkRenderer` (pure rendering), `GoogleLogo` (official G paths) |
| `data/` | EXIF read/write, decoding, MediaStore export, preferences |
| `tools/` | Asset generators: fonts and SVG → VectorDrawable |

## Tests

`./gradlew :app:testDebugUnitTest` renders real bitmaps on the JVM through Robolectric's native graphics: both styles × mono/colour, wrapped titles, portrait margins, white-on-white legibility, plus EXIF timezone conversion and metadata write-back.

## License

[MIT](./LICENSE).

## Fonts and trademarks

Google Sans is a proprietary Google font and is **not** distributed with this repository — it is fetched at build time. Google, Google Photos, Pixel and the Google "G" mark are trademarks of Google LLC; this project is not affiliated with Google. See [NOTICE.md](./NOTICE.md) for asset licences.

## Support

Maintained by [mikotossd](https://github.com/mikotossd). Suggestions and bug reports are welcome — feel free to open an issue.

---

<div align="center">

| Floating | Footer bar |
| --- | --- |
| ![](./docs/preview-floating.png) | ![](./docs/preview-footer.png) |

</div>
