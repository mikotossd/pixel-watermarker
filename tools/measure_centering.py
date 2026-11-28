from PIL import Image

PATH = r"D:\pixelWatermarker\app\build\preview\black-floating-solid.png"
im = Image.open(PATH).convert("RGB")
w, h = im.size
px = im.load()

bands = []
current = None
for y in range(h):
    xs = [x for x in range(w) if sum(px[x, y]) / 3 > 40]
    if len(xs) > 0:
        if current is None:
            current = [y, y, min(xs), max(xs)]
        else:
            current[1] = y
            current[2] = min(current[2], min(xs))
            current[3] = max(current[3], max(xs))
    elif current is not None:
        bands.append(current)
        current = None
if current is not None:
    bands.append(current)

print("width", w, "centre", w / 2)
for y0, y1, x0, x1 in bands:
    print("band y=%d..%d  x=%d..%d  centre=%.1f  (offset %+.1f)"
          % (y0, y1, x0, x1, (x0 + x1) / 2, (x0 + x1) / 2 - w / 2))
