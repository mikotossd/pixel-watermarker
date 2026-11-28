"""Four visually distinct probe photos, one per candidate save folder."""
import datetime
import os

import piexif
from PIL import Image, ImageDraw, ImageFont

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "assets", "probe")
CASES = [
    ("camera", (220, 60, 60), "DCIM/Camera"),
    ("dcimsub", (60, 140, 220), "DCIM/PixelWatermarker"),
    ("pictures", (40, 160, 90), "Pictures root"),
    ("album", (150, 90, 200), "Pictures/PixelWatermarker"),
]


def main():
    os.makedirs(OUT, exist_ok=True)
    now = datetime.datetime.now().strftime("%Y:%m:%d %H:%M:%S").encode()
    for key, color, label in CASES:
        image = Image.new("RGB", (1200, 900), color)
        draw = ImageDraw.Draw(image)
        try:
            font = ImageFont.truetype("arial.ttf", 96)
        except Exception:
            font = ImageFont.load_default()
        draw.text((60, 380), label, fill=(255, 255, 255), font=font)
        path = os.path.join(OUT, "probe_" + key + ".jpg")
        exif = {"0th": {}, "Exif": {piexif.ExifIFD.DateTimeOriginal: now}, "GPS": {}, "1st": {}, "thumbnail": None}
        image.save(path, "JPEG", quality=85, exif=piexif.dump(exif))
        print("wrote", path)


if __name__ == "__main__":
    main()
