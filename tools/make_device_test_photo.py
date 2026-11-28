"""Make a GPS-tagged test photo dated 'now' so it lands first in the photo picker."""
import datetime
import os

import piexif
from PIL import Image

SRC = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "test",
                   "resources", "photos", "gps-sample.jpg")
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "assets", "photos", "device-test.jpg")


def main():
    image = Image.open(SRC).convert("RGB").resize((1600, 1200), Image.LANCZOS)
    now = datetime.datetime.now().strftime("%Y:%m:%d %H:%M:%S").encode()
    exif = piexif.load(SRC)
    exif["Exif"][piexif.ExifIFD.DateTimeOriginal] = now
    exif["Exif"][piexif.ExifIFD.DateTimeDigitized] = now
    exif["0th"][piexif.ImageIFD.DateTime] = now
    exif["0th"][piexif.ImageIFD.Model] = b"Pixel 9 Pro XL"
    exif["0th"][piexif.ImageIFD.Make] = b"Google"
    image.save(OUT, "JPEG", quality=90, exif=piexif.dump(exif))
    print("wrote", OUT)


if __name__ == "__main__":
    main()
