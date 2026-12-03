"""The Sealed Armband's item texture and model (HIKAYE_UNUTULAN_SHINOBI.md): a dark cloth band with a red seal.

Run: python assets-source/story/make_story_assets.py <project root>
"""
import json
import math
import os
import random
import sys

from PIL import Image, ImageDraw


def arm_seal():
    """The seal on the player's left arm, in black ink only (everything else clear), 8x a skin's resolution: the
    texture is 512x512 laid out like a 64x64 skin, and only the left sleeve's part (u 48..64, v 48..64 -> 384..512) is
    drawn. A bandage-like band round the upper arm: double border lines, a row of seal script, the seal circle on the
    outer side of the arm (u 56..60), and lines of script running from it down the arm. Drawn 4x larger and
    shrunk, so the ink's edges are smooth."""
    S = 8 * 4                                   # pixels per skin pixel while drawing
    big = Image.new("L", (64 * S, 64 * S), 0)   # ink coverage; turned into black with that alpha at the end
    d = ImageDraw.Draw(big)
    rnd = random.Random(1987)
    u0, u1 = 48 * S, 64 * S                     # the sleeve's faces, side by side: side, front, outer side, back
    top, bottom = 52.6 * S, 57.4 * S            # the band on the upper arm (the arm runs v 52..64)

    def hline(y, w):
        d.line([(u0, y), (u1, y)], fill=255, width=int(w))

    hline(top, 0.55 * S)                        # double borders
    hline(top + 0.9 * S, 0.22 * S)
    hline(bottom, 0.55 * S)
    hline(bottom - 0.9 * S, 0.22 * S)
    # a row of seal script between the borders (skipping the outer side, where the circle sits)
    y0, y1 = top + 1.4 * S, bottom - 1.4 * S
    x = u0 + 0.4 * S
    while x < u1 - 0.8 * S:
        if 56 * S - 0.3 * S < x < 60 * S + 0.1 * S:
            x = 60 * S + 0.3 * S
            continue
        w = rnd.uniform(0.55, 0.85) * S
        strokes = rnd.randint(2, 4)
        d.line([(x + w / 2, y0), (x + w / 2, y1)], fill=255, width=int(0.16 * S))
        for _ in range(strokes):
            yy = rnd.uniform(y0, y1)
            d.line([(x, yy), (x + w, yy + rnd.uniform(-0.15, 0.15) * S)], fill=255, width=int(0.14 * S))
        if rnd.random() < 0.5:
            d.line([(x, y1), (x + w, y0 + 0.3 * S)], fill=255, width=int(0.12 * S))
        x += w + rnd.uniform(0.25, 0.45) * S
    # the seal circle on the outer side
    cx, cy, r = 58 * S, (top + bottom) / 2, 1.85 * S
    d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=255, width=int(0.28 * S))
    r2 = r * 0.72
    d.ellipse([cx - r2, cy - r2, cx + r2, cy + r2], outline=255, width=int(0.12 * S))
    for k in range(12):                         # ticks round the ring, like a seal formula
        a = math.tau * k / 12
        d.line([(cx + math.cos(a) * r2, cy + math.sin(a) * r2), (cx + math.cos(a) * r * 0.95, cy + math.sin(a) * r * 0.95)],
               fill=255, width=int(0.1 * S))
    pts = []                                    # a spiral into the heart
    for i in range(160):
        t = i / 159
        a = t * math.tau * 2.5
        rr = r2 * 0.9 * (1 - t)
        pts.append((cx + math.cos(a) * rr, cy + math.sin(a) * rr))
    d.line(pts, fill=255, width=int(0.11 * S))
    d.ellipse([cx - 0.18 * S, cy - 0.18 * S, cx + 0.18 * S, cy + 0.18 * S], fill=255)
    # script running down from the circle on the outer side, thinning out
    for col, length in ((56.7, 4.6), (58.0, 6.0), (59.3, 4.0)):
        xx = col * S
        y = bottom + 0.3 * S
        end = bottom + length * S
        while y < end:
            seg = rnd.uniform(0.4, 0.9) * S
            d.line([(xx, y), (xx, min(end, y + seg))], fill=255, width=int(0.14 * S))
            yy = y + seg * 0.5
            d.line([(xx - 0.3 * S, yy), (xx + 0.3 * S, yy)], fill=255, width=int(0.1 * S))
            y += seg + rnd.uniform(0.2, 0.45) * S
    alpha = big.resize((512, 512), Image.LANCZOS)
    out = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    out.putalpha(alpha)
    return out


def main(root):
    res = os.path.join(root, "story-addon/src/main/resources/assets/naruto_shinobi_nations_story")
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # the band: a slanted dark cloth strip with frayed ends
    for i in range(16):
        y = 10 - i // 3
        d.line([(i, y), (i, y + 4)], fill=(44, 36, 40))
        d.point((i, y), fill=(70, 58, 62))
        d.point((i, y + 4), fill=(28, 22, 26))
    d.point((0, 9), fill=(0, 0, 0, 0))
    d.point((15, 4), fill=(0, 0, 0, 0))
    # the seal: a red ring with a bright heart
    d.ellipse([5, 4, 11, 10], outline=(180, 20, 28))
    d.point((8, 7), fill=(255, 90, 80))
    d.point((7, 7), fill=(220, 40, 40))
    d.point((8, 6), fill=(220, 40, 40))
    d.point((9, 7), fill=(150, 10, 20))
    img.save(os.path.join(res, "textures/item/sealed_armband.png"))
    with open(os.path.join(res, "models/item/sealed_armband.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "naruto_shinobi_nations:item/sealed_armband"}}, f, indent=2)
    # Hana's map: a rolled sheet of old paper, a red mark on it, a cord round it
    m = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    md = ImageDraw.Draw(m)
    md.polygon([(2, 4), (13, 2), (14, 12), (3, 14)], fill=(214, 190, 140))
    md.line([(2, 4), (13, 2)], fill=(150, 120, 80))
    md.line([(3, 14), (14, 12)], fill=(130, 100, 64))
    md.line([(5, 7), (8, 10), (11, 6)], fill=(110, 84, 50))
    md.line([(9, 6), (11, 8)], fill=(170, 20, 24))
    md.line([(11, 6), (9, 8)], fill=(170, 20, 24))
    md.line([(2, 9), (14, 7)], fill=(120, 60, 30))
    m.save(os.path.join(res, "textures/item/story_map.png"))
    with open(os.path.join(res, "models/item/story_map.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "naruto_shinobi_nations:item/story_map"}}, f, indent=2)
    seal = arm_seal()
    os.makedirs(os.path.join(res, "textures/entity"), exist_ok=True)
    seal.save(os.path.join(res, "textures/entity/story_seal.png"))
    print("armband and arm seal written")


if __name__ == "__main__":
    main(sys.argv[1])
