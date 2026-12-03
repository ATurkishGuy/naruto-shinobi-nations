"""The Forgotten One's skin (HIKAYE_UNUTULAN_SHINOBI.md): the face they wear in the story is not their own. A plain,
forgettable face under a charcoal hood, a cloth mask over the mouth, a travelling cloak, bandaged forearms and shins;
the left sleeve torn off at the shoulder so the seal on the bare arm shows.

128x128: a standard 64x64 skin layout at twice the detail (each skin pixel is 2x2 here).
Run: python assets-source/story/make_story_skin.py <project root>
"""
import os
import random
import sys

from PIL import Image

K = 2   # texture pixels per skin pixel
rnd = random.Random(2077)
img = Image.new("RGBA", (64 * K, 64 * K), (0, 0, 0, 0))
px = img.load()


def jitter(c, amount=8):
    if c[3] == 0:
        return c
    j = rnd.randint(-amount, amount)
    return (max(0, min(255, c[0] + j)), max(0, min(255, c[1] + j)), max(0, min(255, c[2] + j)), c[3])


def face(u, v, w, h, paint):
    """Paints one face of a box: paint(x, y, w, h) gets the face's own HD coordinates and returns a colour or None."""
    for y in range(h * K):
        for x in range(w * K):
            c = paint(x, y, w * K, h * K)
            if c is not None:
                px[u * K + x, v * K + y] = jitter(c if len(c) == 4 else c + (255,))


def box(u, v, w, h, d, paints):
    """A model box at UV (u, v) of size w x h x d; paints: dict of top, bottom, right, front, left, back -> paint fn."""
    at = {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
          "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + d + w + d, v + d, w, h)}
    for name, (fu, fv, fw, fh) in at.items():
        if name in paints:
            face(fu, fv, fw, fh, paints[name])


SKIN, SKIN_DARK = (226, 196, 168), (196, 164, 138)
HAIR = (28, 26, 32)
HOOD, HOOD_DARK = (46, 49, 60), (32, 34, 42)
MASK = (38, 40, 48)
CLOAK, CLOAK_DARK = (54, 60, 76), (40, 44, 58)
SHIRT = (22, 22, 26)
BANDAGE, BANDAGE_LINE = (222, 214, 196), (176, 166, 148)
PANTS = (34, 36, 44)
BELT, BUCKLE = (92, 64, 40), (160, 150, 120)
SANDAL = (70, 50, 34)
CRIMSON = (118, 20, 28)


def solid(c):
    return lambda x, y, w, h: c


def cloth(c, dark, folds=4):
    """Cloth with soft vertical folds."""
    return lambda x, y, w, h: dark if (x * folds // w) % 2 and (x + y) % 3 == 0 else c


# ------------------------------------------------------------------ head: a forgettable face, grey eyes, a mask

def head_front(x, y, w, h):
    if y < 5:   # hair, falling in uneven strands
        return HAIR if y < 3 or (x * 7 + y * 3) % 5 != 0 else SKIN_DARK
    if y == 6 and 3 <= x <= 6 or y == 6 and 9 <= x <= 12:
        return (40, 34, 30)   # brows
    if y in (8, 9):
        if x in (3, 4, 11, 12):
            return (236, 236, 232)   # whites
        if x in (5, 10):
            return (96, 104, 112) if y == 8 else (60, 66, 74)   # grey irises
        if x in (6, 9) and y == 8:
            return (30, 28, 30)
    if y >= 11:   # the cloth mask over mouth and jaw, with a fold
        return MASK if (x + y) % 6 else (28, 30, 36)
    if y == 10 and x in (7, 8):
        return SKIN_DARK   # the bridge of the nose
    return SKIN


def head_side(x, y, w, h):
    if y < 6 or x >= w - 4 and y < 12:
        return HAIR
    if y >= 11:
        return MASK
    if 5 <= x <= 8 and 7 <= y <= 10:
        return SKIN_DARK   # the ear
    return SKIN


box(0, 0, 8, 8, 8, {"top": solid(HAIR), "bottom": solid(SKIN_DARK), "front": head_front,
                     "right": head_side, "left": lambda x, y, w, h: head_side(w - 1 - x, y, w, h), "back": solid(HAIR)})


def hood_front(x, y, w, h):   # only a frame round the face
    if y < 3 or x < 2 or x >= w - 2:
        return HOOD_DARK if (x + y) % 4 == 0 else HOOD
    return None


def hood_side(x, y, w, h):
    if y >= h - 3 and x < 4:
        return None   # the cheek shows under the hood's edge
    return HOOD_DARK if (y * 3 + x) % 7 == 0 else HOOD


box(32, 0, 8, 8, 8, {"top": cloth(HOOD, HOOD_DARK), "front": hood_front, "right": hood_side,
                      "left": lambda x, y, w, h: hood_side(w - 1 - x, y, w, h), "back": cloth(HOOD, HOOD_DARK, 3)})

# ------------------------------------------------------------------ body: an open cloak over a black shirt, a belt


def body_front(x, y, w, h):
    if 14 <= y <= 15:
        return BUCKLE if 7 <= x <= 8 else BELT
    if 16 <= y <= 19 and 2 <= x <= 4:
        return (84, 60, 40)   # a pouch on the belt
    if 6 <= x <= 9:
        return SHIRT
    return CLOAK_DARK if x in (5, 10) else CLOAK


def body_back(x, y, w, h):
    # a faded crimson ring stitched on the back, half torn away: whose sign was it?
    cx, cy, r = w / 2, 8, 4.5
    dist = ((x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2) ** 0.5
    if abs(dist - r) < 0.7 and not (x > cx and y < cy):
        return CRIMSON
    if 14 <= y <= 15:
        return BELT
    return CLOAK_DARK if (x + y) % 5 == 0 else CLOAK


box(16, 16, 8, 12, 4, {"top": solid(CLOAK), "bottom": solid(PANTS), "front": body_front, "back": body_back,
                        "right": cloth(CLOAK, CLOAK_DARK, 2), "left": cloth(CLOAK, CLOAK_DARK, 2)})


def collar(x, y, w, h):   # the cloak's collar and its open front, on the jacket layer
    if y < 3 and not 6 <= x <= 9:
        return HOOD
    if y >= 3 and x in (5, 10) and y < 14:
        return CLOAK_DARK
    return None


box(16, 32, 8, 12, 4, {"front": collar, "back": lambda x, y, w, h: HOOD if y < 3 else None})

# ------------------------------------------------------------------ arms: right sleeve with a bandaged forearm; left torn at the shoulder


def right_arm(x, y, w, h):
    if y < 10:
        return CLOAK_DARK if (x + y) % 6 == 0 else CLOAK
    if y < h - 3:
        return BANDAGE_LINE if (y + x // 2) % 4 == 0 else BANDAGE
    return SKIN


box(40, 16, 4, 12, 4, {"top": solid(CLOAK), "bottom": solid(SKIN), "right": right_arm, "front": right_arm,
                        "left": right_arm, "back": right_arm})


def left_arm(x, y, w, h):
    if y < 2 or (y < 4 and (x * 5) % 3 == 0):
        return CLOAK_DARK   # the ragged edge of the torn sleeve
    if 10 <= y < h - 3:
        return BANDAGE_LINE if (y + x // 2) % 4 == 0 else BANDAGE
    if y >= h - 3:
        return SKIN
    return SKIN if (x + y) % 7 else SKIN_DARK   # the bare upper arm, where the seal shows


box(32, 48, 4, 12, 4, {"top": solid(CLOAK), "bottom": solid(SKIN), "right": left_arm, "front": left_arm,
                        "left": left_arm, "back": left_arm})

# ------------------------------------------------------------------ legs: dark trousers, wrapped shins, sandals


def leg(x, y, w, h):
    if y >= h - 2:
        return SANDAL
    if 13 <= y < h - 2:
        return BANDAGE_LINE if (y + x) % 4 == 0 else BANDAGE
    return (28, 30, 38) if (x + y) % 5 == 0 else PANTS


for u, v in ((0, 16), (16, 48)):
    box(u, v, 4, 12, 4, {"top": solid(PANTS), "bottom": solid(SANDAL), "right": leg, "front": leg, "left": leg, "back": leg})


def main(root):
    out = os.path.join(root, "story-addon/src/main/resources/assets/naruto_shinobi_nations_story/textures/entity/story_skin.png")
    img.save(out)
    print("story skin written", img.size)


if __name__ == "__main__":
    main(sys.argv[1])
