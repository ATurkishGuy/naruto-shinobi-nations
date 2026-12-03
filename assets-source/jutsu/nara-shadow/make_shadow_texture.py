"""Texture for the Shadow Imitation strip: pitch black, solid in the middle, fading softly at both edges.

u runs across the strip (0 and 1 are the edges), v along it. 16x16, tiles along v.
Run: python make_shadow_texture.py
"""
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.normpath(os.path.join(HERE, "..", "..", "..", "src", "main", "resources", "assets",
                                    "naruto_shinobi_nations", "textures", "entity", "nara", "shadow_strip.png"))

size = 16
im = Image.new("RGBA", (size, size))
for x in range(size):
    edge = min(x + 0.5, size - x - 0.5) / (size / 2)        # 0 at the rim, 1 in the middle
    alpha = int(255 * min(1.0, edge / 0.35) ** 1.5)          # solid core, soft last third
    for y in range(size):
        im.putpixel((x, y), (4, 3, 6, alpha))
os.makedirs(os.path.dirname(OUT), exist_ok=True)
im.save(OUT)
print("written", OUT)
