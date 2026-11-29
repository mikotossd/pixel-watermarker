"""Fetch Google Sans (official webfont, variable) and build static TTFs for the app.

fonts.googleapis.com serves Google Sans v76 as a variable font, split per
unicode subset. This script instantiates the requested weights from the
latin + latin-ext subsets and merges them into one static TTF per weight.
"""
import io
import os
import re
import sys
import urllib.request

try:
    from fontTools.merge import Merger
    from fontTools.ttLib import TTFont
    from fontTools.varLib import instancer
except ImportError:  # pragma: no cover - setup guidance
    sys.exit(
        "Google Sans needs fontTools + brotli to build the static weights.\n"
        "Install them first:  python -m pip install fonttools brotli"
    )

UA = ("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
      "(KHTML, like Gecko) Chrome/124.0 Safari/537.36")
CSS_URL = "https://fonts.googleapis.com/css2?family=Google+Sans:wght@400;500;700"
OUT_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..",
                       "app", "src", "main", "res", "font")


def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=90) as resp:
        return resp.read()


WEIGHT_NAMES = {400: "Regular", 500: "Medium", 700: "Bold"}


def static_ttf(url, weight, path):
    font = TTFont(io.BytesIO(get(url)))
    font.flavor = None
    if "fvar" in font:
        font = instancer.instantiateVariableFont(font, {"wght": weight})
    label = WEIGHT_NAMES[weight]
    font["OS/2"].usWeightClass = weight
    ps_name = "GoogleSans-%s" % label
    name = font["name"]
    for name_id, value in ((1, "Google Sans"), (2, label), (4, "Google Sans " + label),
                           (6, ps_name), (16, "Google Sans"), (17, label)):
        name.setName(value, name_id, 3, 1, 0x409)
        name.setName(value, name_id, 1, 0, 0)
    font.save(path)
    return path


def main():
    css = get(CSS_URL).decode("utf-8")
    blocks = re.findall(r"/\* ([a-z0-9-]+) \*/\s*@font-face \{(.*?)\}", css, re.S)
    wanted = ("latin", "latin-ext")
    per_weight = {}
    for subset, block in blocks:
        if subset not in wanted:
            continue
        weight = int(re.search(r"font-weight: (\d+)", block).group(1))
        url = re.search(r"url\((https://[^)]+)\)", block).group(1)
        per_weight.setdefault(weight, {})[subset] = url

    os.makedirs(OUT_DIR, exist_ok=True)
    labels = {400: "Regular", 500: "Medium", 700: "Bold"}
    for weight, subsets in sorted(per_weight.items()):
        parts = []
        for subset in wanted:
            if subset not in subsets:
                continue
            parts.append(static_ttf(subsets[subset], weight,
                                    os.path.join(OUT_DIR, "part-%s-%s.ttf" % (labels[weight], subset))))
        merged = parts[0]
        if len(parts) > 1:
            merged = os.path.join(OUT_DIR, "part-%s-merged.ttf" % labels[weight])
            Merger().merge(parts).save(merged)
        target = os.path.join(OUT_DIR, "google_sans_%s.ttf" % labels[weight].lower())
        os.replace(merged, target)
        for leftover in parts:
            if os.path.exists(leftover) and leftover != target:
                os.remove(leftover)
        font = TTFont(target)
        print("wrote %s  (%s, %d glyphs)" % (
            os.path.basename(target), font["name"].getDebugName(4), len(font.getGlyphOrder())))


if __name__ == "__main__":
    sys.exit(main())
