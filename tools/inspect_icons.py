
import json, io, re
p = r"D:\pixelWatermarker\tools\assets\icons_metadata.json"
raw = open(p, "r", encoding="utf-8").read()
raw = raw.lstrip()
if raw.startswith(")]}'"):
    raw = raw[4:]
data = json.loads(raw)
icons = data["icons"]
print("icons:", len(icons))
names = [i["name"] for i in icons]
print("google-ish:", [n for n in names if "google" in n][:40])
for n in ["photo_library","add_photo_alternate","share","save_alt","check","close","arrow_back","tune","chevron_right","auto_awesome","image","palette","text_fields","my_location","location_on","photo_camera","expand_more","refresh","delete","undo","info","west","open_in_new","edit","file_download","download","image_search","add_photo_alternate","insert_photo","wallpaper","photo_size_select_large","brush","auto_fix_high","crop","view_compact"]:
    print(("OK      " if n in names else "MISSING ") + n)
