from PIL import Image

im = Image.open(r"D:\pixelWatermarker\docs\shots\home.png").convert("RGB")
w, h = im.size
px = im.load()

best = (0, 0, 0, 0)
for y in range(h):
    xs = [x for x in range(0, w, 2) if px[x, y][0] < 45 and px[x, y][1] < 65 and px[x, y][2] < 120]
    if len(xs) > 150:
        if best[1] == 0:
            best = (0, y, 0, y)
        best = (min(xs), best[1], max(xs), y)
print("button rows bbox x=%d..%d y=%d..%d" % best)
print("tap", (best[0] + best[2]) // 2, (best[1] + best[3]) // 2)
