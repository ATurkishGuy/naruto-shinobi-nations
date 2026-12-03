"""Rebuilds the NPC skins whose original texture was not in the 64x32 legacy layout at all.

Each rebuilt skin keeps whatever boxes of its own texture were usable, takes the rest from a village uniform
(leaf_jonin / cloud_jonin, optionally tinted) and, where the head was unusable, paints a new head: face, eyes,
hair and the character's marks. Run after repair_skins.py: python rebuild_skins.py
"""
import os
from PIL import Image

from repair_skins import BOXES, ORIGINALS, SKINS, fill_holes

HERE = os.path.dirname(os.path.abspath(__file__))


def template(name):
    return Image.open(os.path.join(ORIGINALS, name + ".png")).convert("RGBA")


def copy_box(dst, src, box, tint=None):
    for x, y, w, h in BOXES[box].values():
        for i in range(w):
            for j in range(h):
                px = src.getpixel((x + i, y + j))
                if tint:
                    lum = (px[0] * 0.3 + px[1] * 0.59 + px[2] * 0.11) / 110.0
                    px = tuple(min(255, int(c * lum)) for c in tint) + (255,)
                dst.putpixel((x + i, y + j), px)


def paint_head(im, skin, hair, eyes=(30, 30, 30), hood=False, marks=None):
    """A plain anime-style head on the legacy layout; hood=True covers all but the face."""
    head = BOXES["head"]
    dark = tuple(max(0, c - 35) for c in hair)
    for name, (x, y, w, h) in head.items():
        for i in range(w):
            for j in range(h):
                if name in ("top", "back"):
                    c = hair if (i + j) % 3 else dark
                elif name == "bottom":
                    c = skin
                elif name in ("right", "left"):
                    c = hair if hood or j < 4 or (name == "right" and i < 3) or (name == "left" and i > 4) else skin
                else:  # front
                    c = hair if j < 2 or (hood and (i in (0, 7) or j < 3)) else skin
                im.putpixel((x + i, y + j), c + (255,))
    fx, fy = head["front"][0], head["front"][1]
    for i in (1, 2, 5, 6):                       # eyes: white with a pupil
        im.putpixel((fx + i, fy + 4), (240, 240, 240, 255))
    for i in (2, 5):
        im.putpixel((fx + i, fy + 4), eyes + (255,))
    for i in (3, 4):                             # mouth
        im.putpixel((fx + i, fy + 6), tuple(max(0, c - 60) for c in skin) + (255,))
    for (i, j), c in (marks or {}).items():
        im.putpixel((fx + i, fy + j), c + (255,))
    for x in range(32, 64):                      # the old hat layer belonged to the broken head
        for y in range(0, 16):
            im.putpixel((x, y), (0, 0, 0, 0))


def rebuild():
    leaf, cloud = template("leaf_jonin"), template("cloud_jonin")
    done = []

    # Choza Akimichi: his own head, armour and arms are fine; the legs were never painted
    im = template("choza_akimichi")
    copy_box(im, leaf, "leg")
    fill_holes(im)
    done.append(("choza_akimichi", im))

    # Ebisu: Leaf jonin uniform, dark hair, round black sunglasses, forehead protector
    im = template("leaf_jonin")
    paint_head(im, (232, 186, 150), (38, 32, 30), marks={
        **{(i, 4): (10, 10, 12) for i in range(1, 7)},
        **{(i, 2): (60, 70, 120) for i in range(0, 8)}, **{(i, 2): (190, 195, 205) for i in (3, 4)}})
    done.append(("ebisu", im))

    # Karui and Motoi: Cloud jonin uniform, dark skin; Karui red hair, Motoi blond with a cloud headband
    for name, hair in (("karui", (196, 40, 40)), ("motoi", (232, 206, 96))):
        im = template("cloud_jonin")
        paint_head(im, (122, 82, 56), hair, marks={**{(i, 2): (60, 60, 70) for i in range(0, 8)},
                                                   **{(i, 2): (190, 195, 205) for i in (3, 4)}})
        done.append((name, im))

    # Kankuro: black hooded suit, purple face paint; his own black body stays, legs follow the suit
    im = template("kankuro")
    copy_box(im, leaf, "leg", tint=(46, 44, 52))
    copy_box(im, leaf, "arm", tint=(46, 44, 52))
    copy_box(im, leaf, "body", tint=(46, 44, 52))
    purple = (120, 40, 150)
    paint_head(im, (226, 180, 144), (24, 22, 28), hood=True, marks={
        (3, 2): purple, (4, 2): purple, (3, 3): purple, (4, 3): purple, (1, 5): purple, (6, 5): purple,
        (2, 6): purple, (5, 6): purple, (3, 7): purple, (4, 7): purple})
    fill_holes(im)
    done.append(("kankuro", im))

    for name, im in done:
        im.save(os.path.join(SKINS, name + ".png"))
        print("rebuilt", name)
    with open(os.path.join(HERE, "rebuild_list.txt"), "w", encoding="utf-8") as f:
        f.write("\n".join(n for n, _ in done) + "\n")


if __name__ == "__main__":
    rebuild()
