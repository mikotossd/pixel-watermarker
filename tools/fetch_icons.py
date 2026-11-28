"""Download Material Symbols (Rounded, 24px) from google/material-design-icons.

These are the exact SVG assets published on https://fonts.google.com/icons
(the icon browser renders this repository). Each SVG is converted into an
Android VectorDrawable with the same geometry, so the app ships pure vectors.
"""
import os
import re
import urllib.request

BASE = ("https://raw.githubusercontent.com/google/material-design-icons/master/"
        "symbols/web/{name}/materialsymbolsrounded/{name}_24px.svg")
OUT_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..",
                       "app", "src", "main", "res", "drawable")
SVG_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "assets", "icons")

# app icon name -> material symbol name (file name is the local resource name)
ICONS = {
    "ic_add_photo": "add_photo_alternate",
    "ic_photo_library": "photo_library",
    "ic_share": "share",
    "ic_save": "save",
    "ic_check": "check",
    "ic_close": "close",
    "ic_arrow_back": "arrow_back",
    "ic_tune": "tune",
    "ic_auto_awesome": "auto_awesome",
    "ic_text_fields": "text_fields",
    "ic_photo_camera": "photo_camera",
    "ic_location": "location_on",
    "ic_refresh": "refresh",
    "ic_info": "info",
    "ic_open_in_new": "open_in_new",
    "ic_edit": "edit",
    "ic_image": "image",
    "ic_chevron_right": "chevron_right",
    "ic_palette": "palette",
    "ic_view_app": "view_compact",
}

HEADER = ('<!-- Material Symbols Rounded (24px) - https://fonts.google.com/icons -->\n'
          '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
          '    android:width="24dp"\n'
          '    android:height="24dp"\n'
          '    android:viewportWidth="{w}"\n'
          '    android:viewportHeight="{h}">\n')
FOOTER = '</vector>\n'


def fetch(url):
    req = urllib.request.Request(url, headers={"User-Agent": "dsh"})
    with urllib.request.urlopen(req, timeout=60) as resp:
        return resp.read().decode("utf-8")


def convert(name, svg):
    box = re.search(r'viewBox="([^"]+)"', svg)
    if box:
        minx, miny, w, h = (float(v) for v in box.group(1).split())
    else:
        # Legacy 24px export: no viewBox, coordinates already in a 24x24 box.
        w = float(re.search(r'width="([\d.]+)"', svg).group(1))
        h = float(re.search(r'height="([\d.]+)"', svg).group(1))
        minx = miny = 0.0
    paths = re.findall(r'<path[^>]*?d="([^"]+)"', svg)
    body = []
    if minx or miny:
        body.append('    <group android:translateX="%s" android:translateY="%s">'
                    % (_fmt(-minx), _fmt(-miny)))
        indent = "        "
    else:
        indent = "    "
    for d in paths:
        body.append('%s<path\n%s    android:fillColor="#FF000000"\n%s    android:pathData="%s" />'
                    % (indent, indent, indent, d))
    if indent == "        ":
        body.append("    </group>")
    return (HEADER.format(w=_fmt(w), h=_fmt(h)) + "\n".join(body) + "\n" + FOOTER)


def _fmt(v):
    return ("%d" % v) if float(v).is_integer() else ("%s" % v)


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    os.makedirs(SVG_DIR, exist_ok=True)
    failed = []
    for local, symbol in ICONS.items():
        url = BASE.format(name=symbol)
        svg = None
        for attempt in range(4):
            try:
                svg = fetch(url)
                break
            except Exception as exc:  # noqa: BLE001 - retry transient TLS errors
                last = str(exc)
        if svg is None:
            failed.append((local, symbol, last))
            continue
        open(os.path.join(SVG_DIR, local + ".svg"), "w", encoding="utf-8").write(svg)
        xml = convert(local, svg)
        open(os.path.join(OUT_DIR, local + ".xml"), "w", encoding="utf-8").write(xml)
        print("ok", local, "<-", symbol)
    for local, symbol, err in failed:
        print("FAIL", local, "<-", symbol, err)


if __name__ == "__main__":
    main()
