"""The Kaguya form icon: the Rinne-Sharingan filling the whole 256 px frame (user, 18 Dec: full size, good-looking).
Drawn 4x larger and reduced once, for clean curves. python make_rinne_icon.py -> textures/item/kaguya_form.png"""
import math, os
from PIL import Image, ImageDraw, ImageFilter

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets",
                   "naruto_shinobi_nations", "textures", "item", "kaguya_form.png")
S, K = 256, 4
W = S * K
c = W / 2
im = Image.new("RGBA", (W, W), (0, 0, 0, 0))
# the eye opening: an almond across the whole frame
mask = Image.new("L", (W, W), 0)
md = ImageDraw.Draw(mask)
pts = [(c + 0.49 * W * math.cos(t), c + 0.30 * W * math.sin(t) * (1 - 0.25 * math.cos(t) ** 2))
       for t in [i * 2 * math.pi / 400 for i in range(400)]]
md.polygon(pts, fill=255)
# the red sclera: dark at the rim, bright inside
eye = Image.new("RGBA", (W, W))
ed = ImageDraw.Draw(eye)
for r in range(int(0.5 * W), 0, -4):
    t = r / (0.5 * W)
    col = (int(120 + 110 * (1 - t) ** 0.7), int(10 + 30 * (1 - t)), int(24 + 30 * (1 - t)), 255)
    ed.ellipse([c - r, c - r * 0.7, c + r, c + r * 0.7], fill=col)
d = ImageDraw.Draw(eye)
iris = 0.27 * W
d.ellipse([c - iris, c - iris, c + iris, c + iris], fill=(214, 34, 48, 255), outline=(60, 6, 16, 255), width=10)
for r in (0.205, 0.135, 0.075):           # the ripples
    rr = r * W
    d.ellipse([c - rr, c - rr, c + rr, c + rr], outline=(70, 8, 18, 255), width=9)
d.ellipse([c - 0.035 * W, c - 0.035 * W, c + 0.035 * W, c + 0.035 * W], fill=(20, 2, 6, 255))


def tomoe(cx, cy, ang, size):
    d.ellipse([cx - size, cy - size, cx + size, cy + size], fill=(20, 2, 6, 255))
    tail = [(cx + size * 2.4 * math.cos(ang + a) * (1 - a / 2.2) + size * 0.0, cy + size * 2.4 * math.sin(ang + a) * (1 - a / 2.2))
            for a in [k * 0.12 for k in range(16)]]
    for i, (x, y) in enumerate(tail):
        w = size * (1 - i / 16)
        d.ellipse([x - w * 0.6, y - w * 0.6, x + w * 0.6, y + w * 0.6], fill=(20, 2, 6, 255))


for ring, n0 in ((0.17, 0), (0.105, 0.5), (0.24, 0.25)):   # nine tomoe on three rings
    for k in range(3):
        a = (k + n0) * 2 * math.pi / 3 - math.pi / 2
        tomoe(c + ring * W * math.cos(a), c + ring * W * math.sin(a), a + math.pi / 2, 0.022 * W)
# a soft shine, top left
sh = Image.new("RGBA", (W, W), (0, 0, 0, 0))
ImageDraw.Draw(sh).ellipse([c - 0.2 * W, c - 0.2 * W, c - 0.09 * W, c - 0.12 * W], fill=(255, 235, 235, 150))
eye.alpha_composite(sh.filter(ImageFilter.GaussianBlur(K * 3)))
im.paste(eye, (0, 0), mask)
# the lids: a dark rim around the opening
rim = Image.new("RGBA", (W, W), (0, 0, 0, 0))
ImageDraw.Draw(rim).line(pts + [pts[0]], fill=(36, 14, 28, 255), width=K * 7, joint="curve")
im.alpha_composite(rim)
im.resize((S, S), Image.LANCZOS).save(OUT)
print("icon", OUT)
