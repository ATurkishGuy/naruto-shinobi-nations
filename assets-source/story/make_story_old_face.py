"""The Forgotten One's old face (HIKAYE_TAM_METIN.md, Yankı): who they were twenty years ago, before they changed it.
Young, unmasked, sharp; dark hair tied back, tired dark eyes, a crimson-black vest with the whole crimson ring on the
back (the story's skin wears only half of it, torn), both sleeves whole, dark arm guards, no seal yet.

128x128: a standard 64x64 skin layout at twice the detail (each skin pixel is 2x2 here).
Run: python assets-source/story/make_story_old_face.py <project root>
"""
import os
import random
import sys

from PIL import Image

K = 2
rnd = random.Random(1907)
img = Image.new("RGBA", (64 * K, 64 * K), (0, 0, 0, 0))
px = img.load()

SKIN, SKIN_DARK = (232, 200, 170), (204, 168, 140)
HAIR, HAIR_LIGHT = (34, 24, 22), (58, 40, 34)
VEST, VEST_DARK = (92, 22, 28), (64, 14, 20)
SHIRT, SHIRT_DARK = (26, 24, 30), (16, 14, 20)
GUARD = (58, 58, 66)
PANTS, PANTS_DARK = (30, 30, 38), (22, 22, 28)
WRAP = (196, 188, 170)
SANDAL = (66, 46, 32)
CRIMSON = (170, 26, 36)
BELT, BUCKLE = (60, 42, 30), (170, 160, 130)


def jitter(c, amount=7):
    j = rnd.randint(-amount, amount)
    return (max(0, min(255, c[0] + j)), max(0, min(255, c[1] + j)), max(0, min(255, c[2] + j)), 255)


def face(u, v, w, h, paint):
    for y in range(h * K):
        for x in range(w * K):
            c = paint(x, y, w * K, h * K)
            if c is not None:
                px[u * K + x, v * K + y] = jitter(c)


def box(u, v, w, h, d, paints):
    at = {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
          "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + d + w + d, v + d, w, h)}
    for name, (fu, fv, fw, fh) in at.items():
        if name in paints:
            face(fu, fv, fw, fh, paints[name])


def solid(c):
    return lambda x, y, w, h: c


# ------------------------------------------------------------------ head: young, unmasked, a hard line of a mouth

def head_front(x, y, w, h):
    if y < 4 or (y < 6 and (x < 2 or x > 13)):   # hair swept back, two strands at the temples
        return HAIR if (x * 5 + y) % 6 else HAIR_LIGHT
    if y == 6 and (2 <= x <= 6 or 9 <= x <= 13):
        return (30, 22, 20)   # straight, heavy brows
    if y in (8, 9):
        if x in (3, 4, 11, 12):
            return (238, 236, 230)
        if x in (5, 10):
            return (54, 36, 30) if y == 8 else (36, 24, 20)   # dark eyes
        if x in (6, 9) and y == 8:
            return (20, 16, 16)
    if y == 10 and x in (4, 11):
        return SKIN_DARK   # tired shadows under the eyes
    if y == 11 and x in (7, 8):
        return SKIN_DARK
    if y == 13 and 5 <= x <= 10:
        return (150, 92, 84)   # the mouth: one hard line
    if y >= 14 and x in (2, 13):
        return SKIN_DARK   # the jaw
    return SKIN


def head_side(x, y, w, h):
    if y < 5 or (x >= w - 6 and y < 13):
        return HAIR if (x + y * 3) % 7 else HAIR_LIGHT
    if 5 <= x <= 8 and 7 <= y <= 10:
        return SKIN_DARK
    return SKIN


def head_back(x, y, w, h):
    if 9 <= y <= 11 and 6 <= x <= 9:
        return CRIMSON   # the cord that ties the hair
    return HAIR if (x * 3 + y) % 5 else HAIR_LIGHT


box(0, 0, 8, 8, 8, {"top": lambda x, y, w, h: HAIR if (x + y) % 4 else HAIR_LIGHT, "bottom": solid(SKIN_DARK), "front": head_front,
                     "right": head_side, "left": lambda x, y, w, h: head_side(w - 1 - x, y, w, h), "back": head_back})
# the hat layer: a tail of tied hair at the back only
box(32, 0, 8, 8, 8, {"back": lambda x, y, w, h: HAIR if y >= 10 and 6 <= x <= 9 else None})

# ------------------------------------------------------------------ body: a crimson-black vest, the whole ring on the back


def body_front(x, y, w, h):
    if 15 <= y <= 16:
        return BUCKLE if 7 <= x <= 8 else BELT
    if 6 <= x <= 9 and y < 15:
        return SHIRT if y > 2 else SHIRT_DARK   # the shirt under the open vest
    if y < 15 and x in (3, 12) and y % 4 == 2:
        return VEST_DARK   # pouches on the vest
    return VEST_DARK if x in (5, 10) or (x + y) % 7 == 0 else VEST


def body_back(x, y, w, h):
    cx, cy, r = w / 2, 9, 5.0
    dist = ((x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2) ** 0.5
    if abs(dist - r) < 0.8:
        return CRIMSON   # whole, not yet torn
    if 15 <= y <= 16:
        return BELT
    return VEST_DARK if (x + y) % 6 == 0 else VEST


box(16, 16, 8, 12, 4, {"top": solid(VEST), "bottom": solid(PANTS), "front": body_front, "back": body_back,
                        "right": solid(VEST_DARK), "left": solid(VEST_DARK)})

# ------------------------------------------------------------------ arms: dark sleeves, metal-plated guards


def arm(x, y, w, h):
    if y < 3:
        return VEST
    if 10 <= y < h - 3:
        return GUARD if (x + y) % 5 else (80, 80, 90)
    if y >= h - 3:
        return SKIN
    return SHIRT if (x + y) % 6 else SHIRT_DARK


for u, v in ((40, 16), (32, 48)):
    box(u, v, 4, 12, 4, {"top": solid(VEST), "bottom": solid(SKIN), "right": arm, "front": arm, "left": arm, "back": arm})

# ------------------------------------------------------------------ legs: dark trousers, wrapped shins, sandals


def leg(x, y, w, h):
    if y >= h - 2:
        return SANDAL
    if 14 <= y < h - 2:
        return WRAP
    return PANTS_DARK if (x + y) % 5 == 0 else PANTS


for u, v in ((0, 16), (16, 48)):
    box(u, v, 4, 12, 4, {"top": solid(PANTS), "bottom": solid(SANDAL), "right": leg, "front": leg, "left": leg, "back": leg})


def main(root):
    out = os.path.join(root, "story-addon/src/main/resources/assets/naruto_shinobi_nations_story/textures/entity/story_old_face.png")
    img.save(out)
    print("old face written", img.size)


if __name__ == "__main__":
    main(sys.argv[1])
