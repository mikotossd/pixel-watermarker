from PIL import Image

src = r"D:\pixelWatermarker\docs\shots\editor-color.png"
im = Image.open(src)
crop = im.crop((420, 990, 800, 1110)).resize((760, 240), Image.LANCZOS)
crop.save(r"D:\pixelWatermarker\docs\shots\crop-watermark.png")

# sample the brightest pixels around the signature line
px = im.convert("RGB").load()
best = []
for y in range(1055, 1090):
    for x in range(430, 590):
        r, g, b = px[x, y]
        if r + g + b > 380:
            best.append((r, g, b))
print("signature samples:", best[:12])
print("saved", crop.size)
