"""The Flower Bouquet's icon (128x128): eight different flowers in a paper cone tied with a red ribbon.
Run: python assets-source/romance/make_bouquet.py <project root>"""
import math
import os
import random
import sys

from PIL import Image, ImageDraw, ImageFilter

ROOT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "..", "..")
N = 128
rnd = random.Random(8)
img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
d = ImageDraw.Draw(img)

# leaves behind the flowers
for ang in (-70, -40, -10, 20, 50, 80, 110, 140):
    a = math.radians(ang - 90)
    x, y = 64 + math.cos(a) * 38, 50 + math.sin(a) * 30
    d.polygon([(64, 64), (x - 6, y), (x, y - 8), (x + 6, y)], fill=(58, 128, 64, 255), outline=(34, 82, 40, 255))

# eight flowers: poppy, moonflower, sand rose, wind grass, pink tulip, cornflower, allium, lily of the valley
FLOWERS = [((214, 44, 44), (40, 30)), ((236, 236, 252), (64, 22)), ((222, 168, 120), (88, 30)), ((150, 210, 110), (30, 52)),
           ((242, 150, 186), (98, 52)), ((70, 110, 220), (50, 46)), ((168, 96, 214), (78, 46)), ((250, 250, 240), (64, 58))]
for (col, (cx, cy)) in FLOWERS:
    r = 11
    for i in range(6):   # petals
        a = math.radians(i * 60 + rnd.uniform(-10, 10))
        px, py = cx + math.cos(a) * r * 0.6, cy + math.sin(a) * r * 0.6
        d.ellipse([px - r * 0.55, py - r * 0.55, px + r * 0.55, py + r * 0.55], fill=col + (255,),
                  outline=tuple(int(c * 0.7) for c in col) + (255,))
    d.ellipse([cx - 3.5, cy - 3.5, cx + 3.5, cy + 3.5], fill=(250, 214, 80, 255), outline=(190, 140, 40, 255))

# the paper cone
cone = [(30, 62), (98, 62), (70, 122), (58, 122)]
d.polygon(cone, fill=(240, 226, 196, 255), outline=(150, 122, 86, 255))
for i in range(5):   # folds
    x = 38 + i * 13
    d.line([(x, 63), (60 + i * 2, 120)], fill=(214, 196, 160, 255), width=2)
d.polygon([(30, 62), (98, 62), (92, 70), (36, 70)], fill=(252, 244, 222, 255), outline=(150, 122, 86, 255))
# ribbon
d.rectangle([52, 92, 76, 99], fill=(196, 34, 52, 255), outline=(120, 18, 30, 255))
d.polygon([(64, 96), (50, 112), (56, 114), (64, 100)], fill=(196, 34, 52, 255), outline=(120, 18, 30, 255))
d.polygon([(64, 96), (78, 112), (72, 114), (64, 100)], fill=(196, 34, 52, 255), outline=(120, 18, 30, 255))
d.ellipse([59, 91, 69, 100], fill=(220, 54, 72, 255), outline=(120, 18, 30, 255))

out = os.path.join(ROOT, "story-addon", "src", "main", "resources", "assets", "naruto_shinobi_nations_story", "textures", "item", "flower_bouquet.png")
img.save(out)
print("wrote", out, img.size)
