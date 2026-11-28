# Third-party notices

Pixel Watermarker is not affiliated with, endorsed by, or sponsored by Google LLC.
"Google", "Google Photos", "Pixel" and the Google "G" mark are trademarks of Google LLC.

## Assets that are **not** part of this repository

| Asset | Owner | Handling |
| --- | --- | --- |
| Google Sans (Regular / Medium / Bold) | Google LLC, proprietary | Not redistributed. `tools/fetch_font.py` downloads the public web font and instantiates static weights into `app/src/main/res/font/` at build time; that folder is git-ignored. Replace the font if you redistribute this app. |
| Google "G" mark, Google Photos pinwheel | Google LLC, trademark | The vector paths in `tools/assets/` are used to draw watermarks and the launcher icon for personal use. Treat as trademark, not as licensed artwork. |

## Bundled assets and their licences

| Asset | Licence | Source |
| --- | --- | --- |
| Material Symbols Rounded icons (`app/src/main/res/drawable/ic_*.xml`) | Apache-2.0 | google/material-design-icons (fonts.google.com/icons) |
| Simple Icons "Google" path (`tools/assets/g_solid.svg`) | CC0-1.0 | simpleicons.org |
| Sample photos (`app/src/test/resources/photos/*.jpg`, `tools/assets/photos/*.jpg`) | Unsplash License | picsum.photos |
| GPS/camera EXIF fixtures (`app/src/test/resources/photos/gps-sample.jpg`) | MIT (sample data) | github.com/ianare/exif-samples |

Generated Android vector drawables under `app/src/main/res/drawable/` are produced by the
scripts in `tools/` from the sources listed above; the same licences apply.
