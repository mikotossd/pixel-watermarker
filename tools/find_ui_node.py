import re
import sys
import xml.etree.ElementTree as ET

path = r"D:\pixelWatermarker\docs\shots\ui.xml"
tree = ET.parse(path)
needles = [n.lower() for n in sys.argv[1:]] or ["done"]
for node in tree.iter("node"):
    text = (node.get("text") or "") + " " + (node.get("content-desc") or "")
    if any(n in text.lower() for n in needles):
        print(repr(text.strip()[:60]), node.get("clickable"), node.get("enabled"), node.get("bounds"))
