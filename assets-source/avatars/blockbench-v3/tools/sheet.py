"""python sheet.py <out.png> <img>... : side-by-side preview sheet"""
import sys
from PIL import Image
ims = [Image.open(p).convert("RGB") for p in sys.argv[2:]]
sheet = Image.new("RGB", (sum(i.width for i in ims), max(i.height for i in ims)), (42, 45, 51))
x = 0
for i in ims:
    sheet.paste(i, (x, 0)); x += i.width
sheet.save(sys.argv[1])
