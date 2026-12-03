"""Bark texture for the True Several Thousand Hands volley hands (wood_hand.png, 128x128).

python make_wood_hand_texture.py [out.png]
Every model cube samples this sheet with box UVs, so it is a seamless, uniform bark: light
Hashirama-style wood with vertical grain, darker fissures and a few knots. Deterministic (seed 7).
"""
import math, os, random, sys
from PIL import Image

W = H = 128
random.seed(7)
base = (156, 118, 72)
img = Image.new("RGBA", (W, H))
px = img.load()
phase = [random.random() * 6.28 for _ in range(6)]
fissures = [random.randrange(W) for _ in range(14)]
knots = [(random.randrange(W), random.randrange(H), random.uniform(2.5, 4.5)) for _ in range(5)]
for y in range(H):
    for x in range(W):
        # wavy vertical grain, periodic in both axes so the sheet tiles
        g = sum(math.sin(2 * math.pi * (x * k / W + 0.6 * math.sin(2 * math.pi * y * (k % 3 + 1) / H + phase[k]))) / k for k in range(1, 6))
        shade = 1 + 0.09 * g + random.uniform(-0.05, 0.05)
        for f in fissures:
            d = abs(((x - f + W / 2) % W) - W / 2 + 0.8 * math.sin(2 * math.pi * y / H * 2 + f))
            if d < 0.9:
                shade *= 0.62
        for kx, ky, r in knots:
            dx, dy = ((x - kx + W / 2) % W) - W / 2, ((y - ky + H / 2) % H) - H / 2
            d = math.hypot(dx, dy * 0.7)
            if d < r:
                shade *= 0.72 + 0.18 * math.cos(d * 2.2)
        px[x, y] = tuple(max(0, min(255, int(c * shade))) for c in base) + (255,)
assert img.getpixel((0, 0))[3] == 255
here = os.path.dirname(os.path.abspath(__file__))
out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(here, "../../../src/main/resources/assets/naruto_shinobi_nations/textures/entity/wood_hand.png")
img.save(out)
print("wrote", os.path.normpath(out))
