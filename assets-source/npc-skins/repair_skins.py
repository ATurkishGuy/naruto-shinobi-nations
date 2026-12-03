"""Repairs NPC skins for the 64x32 legacy humanoid model used by NarutoNpcRenderer.

Run: python repair_skins.py [--dry]. Originals were backed up in backups/npc-2026-11-01 before the first run;
the untouched copies are also kept next to this script in originals/ so a run can always start clean.

1. Slim (3-pixel, "Alex") arms are widened to the classic 4 pixels the model expects.
2. Holes in the base layer are filled: first from the opposite face of the same box (front<->back,
   right<->left side, top<->bottom), then from the nearest painted pixel on the same face.
Skins whose layout is not the legacy layout at all are rebuilt separately by rebuild_skins.py.
"""
import os
import shutil
import sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
SKINS = os.path.normpath(os.path.join(HERE, "..", "..", "src", "main", "resources", "assets",
                                      "naruto_shinobi_nations", "textures", "entity", "naruto_npc"))
ORIGINALS = os.path.join(HERE, "originals")


def faces(u, v, w, h, d):
    """Cube UV faces as name -> (x, y, w, h)."""
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + d + w + d, v + d, w, h)}


BOXES = {"head": faces(0, 0, 8, 8, 8), "body": faces(16, 16, 8, 12, 4),
         "arm": faces(40, 16, 4, 12, 4), "leg": faces(0, 16, 4, 12, 4)}
OPPOSITE = {"front": "back", "back": "front", "right": "left", "left": "right", "top": "bottom", "bottom": "top"}


def solid(px):
    return px[3] >= 128


def is_slim(im):
    """Slim arms leave the fourth column of the front and the last of the back empty."""
    front_last = sum(solid(im.getpixel((47, y))) for y in range(20, 32))
    front_rest = sum(solid(im.getpixel((x, y))) for x in range(44, 47) for y in range(20, 32))
    back_last = sum(solid(im.getpixel((55, y))) for y in range(20, 32))
    return front_rest >= 30 and front_last <= 2 and back_last <= 2


def widen_arms(im):
    """Moves a 3-wide arm (Alex layout) onto the 4-wide classic layout, doubling its middle column."""
    src = im.copy()
    for x in range(40, 56):
        for y in range(16, 32):
            im.putpixel((x, y), (0, 0, 0, 0))

    def stretch(sx, sy, dx, dy, h):
        cols = [0, 1, 1, 2]
        for i, c in enumerate(cols):
            for j in range(h):
                im.putpixel((dx + i, dy + j), src.getpixel((sx + c, sy + j)))

    def copy(sx, sy, dx, dy, w, h):
        for i in range(w):
            for j in range(h):
                im.putpixel((dx + i, dy + j), src.getpixel((sx + i, sy + j)))

    stretch(44, 16, 44, 16, 4)       # top
    stretch(47, 16, 48, 16, 4)       # bottom
    copy(40, 20, 40, 20, 4, 12)      # right side
    stretch(44, 20, 44, 20, 12)      # front
    copy(47, 20, 48, 20, 4, 12)      # left side
    stretch(51, 20, 52, 20, 12)      # back


def fill_holes(im):
    filled = 0
    for box in BOXES.values():
        # pass 1: the opposite face, mirrored left-right (the far side of the same box)
        for name, (x, y, w, h) in box.items():
            ox, oy, ow, oh = box[OPPOSITE[name]]
            if (ow, oh) != (w, h):
                continue
            for i in range(w):
                for j in range(h):
                    if not solid(im.getpixel((x + i, y + j))):
                        px = im.getpixel((ox + w - 1 - i, oy + j))
                        if solid(px):
                            im.putpixel((x + i, y + j), px)
                            filled += 1
        # pass 2: the nearest painted pixel on the same face
        for name, (x, y, w, h) in box.items():
            painted = [(i, j) for i in range(w) for j in range(h) if solid(im.getpixel((x + i, y + j)))]
            if not painted:
                continue
            for i in range(w):
                for j in range(h):
                    if not solid(im.getpixel((x + i, y + j))):
                        ni, nj = min(painted, key=lambda p: (p[0] - i) ** 2 + (p[1] - j) ** 2)
                        im.putpixel((x + i, y + j), im.getpixel((x + ni, y + nj))[:3] + (255,))
                        filled += 1
        # pass 3: a face blank on both sides (a limb's end cap) takes the front face's mean colour
        fx, fy, fw, fh = box["front"]
        front = [im.getpixel((fx + i, fy + j)) for i in range(fw) for j in range(fh)]
        mean = tuple(sum(p[k] for p in front) // len(front) for k in range(3)) + (255,)
        for name, (x, y, w, h) in box.items():
            for i in range(w):
                for j in range(h):
                    if not solid(im.getpixel((x + i, y + j))):
                        im.putpixel((x + i, y + j), mean)
                        filled += 1
    return filled


def holes(im):
    total = empty = 0
    for box in BOXES.values():
        for x, y, w, h in box.values():
            for i in range(w):
                for j in range(h):
                    total += 1
                    empty += not solid(im.getpixel((x + i, y + j)))
    return empty / total


def main(dry):
    os.makedirs(ORIGINALS, exist_ok=True)
    skip = set(open(os.path.join(HERE, "rebuild_list.txt"), encoding="utf-8").read().split()) \
        if os.path.exists(os.path.join(HERE, "rebuild_list.txt")) else set()
    for f in sorted(os.listdir(SKINS)):
        if not f.endswith(".png"):
            continue
        original = os.path.join(ORIGINALS, f)
        if not os.path.exists(original):
            shutil.copy2(os.path.join(SKINS, f), original)
        im = Image.open(original).convert("RGBA")
        if im.size != (64, 32) or f[:-4] in skip:
            continue
        before = holes(im)
        slim = is_slim(im)
        if slim:
            widen_arms(im)
        filled = fill_holes(im)
        if slim or filled:
            print("%-24s slim=%s holes %3d%% -> %3d%%" % (f[:-4], slim, round(before * 100), round(holes(im) * 100)))
            if not dry:
                im.save(os.path.join(SKINS, f))


if __name__ == "__main__":
    main("--dry" in sys.argv)
