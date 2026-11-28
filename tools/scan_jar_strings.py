import re
import sys
import zipfile

path = sys.argv[1]
needles = [n.lower() for n in sys.argv[2:]] or ["extra", "location"]

with zipfile.ZipFile(path) as jar:
    for name in jar.namelist():
        if not name.endswith(".class"):
            continue
        data = jar.read(name)
        for match in re.finditer(rb"[ -~]{6,}", data):
            text = match.group().decode("ascii", "ignore")
            if any(n in text.lower() for n in needles):
                print(name.split("/")[-1], "->", text[:120])
