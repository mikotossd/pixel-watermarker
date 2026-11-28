"""Copy the Robolectric render output into docs/ for the README."""
import os

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
PREVIEW = os.path.join(ROOT, "app", "build", "preview")
DOCS = os.path.join(ROOT, "docs")

PAIRS = [
    ("portrait-floating-color.png", "preview-floating.png"),
    ("portrait-footer-color.png", "preview-footer.png"),
    ("landscape-footer-color.png", "preview-footer-landscape.png"),
    ("white-floating-solid.png", "preview-white-limit.png"),
]


def main():
    os.makedirs(DOCS, exist_ok=True)
    for src, dst in PAIRS:
        path = os.path.join(PREVIEW, src)
        if not os.path.exists(path):
            print("skip", src)
            continue
        image = Image.open(path).convert("RGB")
        width = 900
        height = round(image.height * width / image.width)
        image.resize((width, height), Image.LANCZOS).save(
            os.path.join(DOCS, dst), optimize=True, quality=88
        )
        print("docs/" + dst)


if __name__ == "__main__":
    main()
