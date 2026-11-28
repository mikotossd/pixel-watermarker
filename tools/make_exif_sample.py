"""Build a small JPEG that looks like a Pixel EXIF payload, for ExifReader tests.

piexif is used instead of Pillow's Exif writer because it emits proper
RATIONAL / SRATIONAL entries (FNumber, ExposureTime), which is what real camera
firmware produces.
"""
import os

import piexif
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
SRC = os.path.join(ROOT, "tools", "assets", "photos", "portrait.jpg")
OUT = os.path.join(ROOT, "app", "src", "test", "resources", "photos", "exif-sample.jpg")


def main():
    image = Image.open(SRC).convert("RGB").resize((800, 1067), Image.LANCZOS)
    plain = OUT + ".plain.jpg"
    image.save(plain, "JPEG", quality=88)

    exif_dict = {
        "0th": {
            piexif.ImageIFD.Make: b"Google",
            piexif.ImageIFD.Model: b"Pixel 9 Pro XL",
            piexif.ImageIFD.Orientation: 1,
        },
        "Exif": {
            piexif.ExifIFD.FNumber: (168, 100),
            piexif.ExifIFD.ExposureTime: (1, 120),
            piexif.ExifIFD.ISOSpeedRatings: 320,
            piexif.ExifIFD.DateTimeOriginal: b"2026:11:28 18:47:12",
            piexif.ExifIFD.FocalLengthIn35mmFilm: 24,
            piexif.ExifIFD.FocalLength: (6900, 1000),
            piexif.ExifIFD.LensModel: b"",
        },
        "GPS": {
            piexif.GPSIFD.GPSVersionID: (2, 3, 0, 0),
            piexif.GPSIFD.GPSLatitudeRef: b"N",
            piexif.GPSIFD.GPSLatitude: ((22, 1), (19, 1), (950, 100)),
            piexif.GPSIFD.GPSLongitudeRef: b"E",
            piexif.GPSIFD.GPSLongitude: ((114, 1), (10, 1), (1000, 100)),
        },
        "1st": {},
        "thumbnail": None,
    }
    piexif.insert(piexif.dump(exif_dict), plain)
    os.replace(plain, OUT)
    print("wrote", os.path.relpath(OUT, ROOT), os.path.getsize(OUT), "bytes")


if __name__ == "__main__":
    main()
