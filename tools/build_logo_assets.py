"""Turn the official Google G SVGs into Android vector drawables + Kotlin path data.

Sources (kept in tools/assets for traceability):
  g_color.svg - Google G, four colour, Wikimedia Commons
  g_solid.svg - Google G, single colour, Simple Icons

The app draws the mark on a Canvas for the watermark bitmap, and uses the same
path data for vector drawables (launcher icon, in-app logo previews), so both
renderings stay pixel-identical.
"""
import os
import re

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "assets")
RES = os.path.join(ROOT, "app", "src", "main", "res")
KT_DIR = os.path.join(ROOT, "app", "src", "main", "java", "com", "pixelwatermarker", "app", "watermark")


def read_svg(name):
    return open(os.path.join(ASSETS, name), encoding="utf-8").read()


def color_parts():
    svg = read_svg("g_color.svg")
    parts = []
    for fill, d in re.findall(r'<path[^>]*?d="([^"]+)"[^>]*?fill="([^"]+)"', svg):
        pass
    # attributes can appear in any order; parse each <path .../> tag properly
    for tag in re.findall(r"<path\b[^>]*/>", svg):
        d = re.search(r'd="([^"]+)"', tag)
        fill = re.search(r'fill="([^"]+)"', tag)
        if d and fill and fill.group(1) != "none":
            parts.append((fill.group(1).upper(), d.group(1)))
    return parts


def vector_body(parts, indent="    ", fill_override=None):
    out = []
    for fill, d in parts:
        color = fill_override or fill
        out.append('%s<path\n%s    android:fillColor="%s"\n%s    android:pathData="%s" />'
                   % (indent, indent, color, indent, d))
    return "\n".join(out)


def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, "w", encoding="utf-8").write(text)
    print("wrote", os.path.relpath(path, ROOT))


def main():
    parts = color_parts()
    assert len(parts) == 4, parts

    header = ('<?xml version="1.0" encoding="utf-8"?>\n'
              '<!-- Google G mark, four colour (Wikimedia Commons). -->\n'
              '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
              '    android:width="24dp"\n'
              '    android:height="24dp"\n'
              '    android:viewportWidth="24"\n'
              '    android:viewportHeight="24">\n')
    write(os.path.join(RES, "drawable", "ic_google_g_color.xml"),
          header + vector_body(parts) + "\n</vector>\n")

    mono = ('<?xml version="1.0" encoding="utf-8"?>\n'
            '<!-- Google G mark, monochrome silhouette (tintable). -->\n'
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            '    android:width="24dp"\n'
            '    android:height="24dp"\n'
            '    android:viewportWidth="24"\n'
            '    android:viewportHeight="24">\n')
    write(os.path.join(RES, "drawable", "ic_google_g_mono.xml"),
          mono + vector_body(parts, fill_override="#FF000000") + "\n</vector>\n")

    # Adaptive launcher icon: G scaled 2x inside the 108dp canvas (48dp safe).
    fg = ('<?xml version="1.0" encoding="utf-8"?>\n'
          '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
          '    android:width="108dp"\n'
          '    android:height="108dp"\n'
          '    android:viewportWidth="108"\n'
          '    android:viewportHeight="108">\n'
          '    <group android:translateX="30" android:translateY="30" android:scaleX="2" android:scaleY="2">\n'
          + vector_body(parts, indent="        ") +
          '\n    </group>\n</vector>\n')
    write(os.path.join(RES, "drawable", "ic_launcher_foreground.xml"), fg)

    mono_icon = ('<?xml version="1.0" encoding="utf-8"?>\n'
                 '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
                 '    android:width="108dp"\n'
                 '    android:height="108dp"\n'
                 '    android:viewportWidth="108"\n'
                 '    android:viewportHeight="108">\n'
                 '    <group android:translateX="30" android:translateY="30" android:scaleX="2" android:scaleY="2">\n'
                 + vector_body(parts, indent="        ", fill_override="#FF000000") +
                 '\n    </group>\n</vector>\n')
    write(os.path.join(RES, "drawable", "ic_launcher_monochrome.xml"), mono_icon)

    write(os.path.join(RES, "mipmap-anydpi-v26", "ic_launcher.xml"),
          '<?xml version="1.0" encoding="utf-8"?>\n'
          '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
          '    <background android:drawable="@color/ic_launcher_background" />\n'
          '    <foreground android:drawable="@drawable/ic_launcher_foreground" />\n'
          '    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />\n'
          '</adaptive-icon>\n')

    # Kotlin path data, generated so the Canvas drawing and the vectors agree.
    kotlin_lines = [
        "package com.pixelwatermarker.app.watermark",
        "",
        "// GENERATED by tools/build_logo_assets.py - do not edit by hand.",
        "// Official Google \"G\" mark, drawn on a 24x24 grid.",
        "internal val GOOGLE_G_LAYERS: List<Pair<Long, String>> = listOf(",
    ]
    for fill, d in parts:
        kotlin_lines.append('    0xFF%sL to "%s",' % (fill.replace("#", ""), d))
    kotlin_lines.append(")")
    kotlin_lines.append("")
    write(os.path.join(KT_DIR, "GoogleLogoPaths.kt"), "\n".join(kotlin_lines) + "\n")


if __name__ == "__main__":
    main()
