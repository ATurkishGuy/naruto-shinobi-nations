"""Redraws the NPC skins that were flat, unshaded blocks (Kushina, Danzo, ...) as shaded pixel art on the 64x32
legacy layout NarutoNpcRenderer uses. Each character is a short description (hair, eyes, headband, outfit) that
shared painters turn into a skin with light from above, cloth noise, seams, pockets and wraps.

Run: python redraw_skins.py [name ...]   (no names: all of them). The skins it replaced are kept in
redrawn_originals/ beside this script (written once, never overwritten).
"""
import os
import shutil
import sys
from PIL import Image

from repair_skins import BOXES, SKINS, faces

HERE = os.path.dirname(os.path.abspath(__file__))
KEEP = os.path.join(HERE, "redrawn_originals")
HAT = faces(32, 0, 8, 8, 8)


# ---- colour helpers ----

def tone(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3])


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def grain(c, x, y, amount=7):
    """A fixed per-pixel wobble, so cloth and hair read as material rather than flat paint."""
    h = (x * 73856093 ^ y * 19349663) & 0xFFFF
    d = (h % (2 * amount + 1)) - amount
    return tuple(max(0, min(255, v + d)) for v in c[:3])


def put(im, x, y, c):
    if c is None:
        return
    im.putpixel((x, y), (c[0], c[1], c[2], c[3] if len(c) > 3 else 255))


def paint(im, box, fn):
    """fn(face, i, j, w, h) -> colour or None for every pixel of every face of a box."""
    for face, (x, y, w, h) in box.items():
        for i in range(w):
            for j in range(h):
                put(im, x + i, y + j, fn(face, i, j, w, h))


def lit(c, face, j, h, x, y, amount=6):
    """Light from above: tops bright, bottoms dark, sides a little darker than the front."""
    f = {"top": 1.12, "bottom": 0.7, "front": 1.0, "back": 0.86, "right": 0.9, "left": 0.9}[face]
    if face not in ("top", "bottom") and h > 1:
        f *= 1.06 - 0.16 * j / (h - 1)
    return grain(tone(c, f), x, y, amount)


# ---- the head ----

def head(im, s):
    skin, hair, eyes = s["skin"], s["hair"], s.get("eyes", (40, 32, 28))
    long_hair = s.get("long", False)
    dark_hair = tone(hair, 0.72)
    hb = s.get("headband")            # (cloth, plate) or None
    box = BOXES["head"]
    fx, fy = box["front"][0], box["front"][1]

    def fn(face, i, j, w, h):
        x, y = box[face][0] + i, box[face][1] + j
        hair_px = lit(hair if (i + 2 * j) % 5 else dark_hair, face, j, h, x, y, 9)
        if face == "top":
            return hair_px
        if face == "bottom":
            return tone(skin, 0.8) if not long_hair or j < 5 else hair_px
        if face == "back":
            return hair_px if long_hair or j < 7 else lit(skin, face, j, h, x, y, 3)
        if face in ("right", "left"):
            toward_front = i if face == "right" else 7 - i
            fringe = 3 if s.get("short_sides") else 4
            if j < fringe or toward_front < 4 or long_hair and toward_front < 6:
                return hair_px
            if j in (4, 5) and toward_front == 5:
                return tone(skin, 0.82)              # ear
            return lit(skin, face, j, h, x, y, 3)
        # front: forehead hair, the face below
        fringe = s.get("fringe", [2, 2, 1, 1, 1, 1, 2, 2])
        if j < fringe[i]:
            return hair_px
        if (i in (0, 7)) and (long_hair or s.get("sideburns")) and j < 7:
            return hair_px
        return lit(skin, face, j, h, x, y, 3)

    paint(im, box, fn)
    # face details
    brow = s.get("brow", tone(hair, 0.6))
    for i in (1, 2, 5, 6):
        put(im, fx + i, fy + 3, brow if i in (2, 5) or s.get("thick_brows") else tone(skin, 0.86))
    white = s.get("eye_white", (238, 236, 232))
    if s.get("byakugan"):
        for i in (1, 2, 5, 6):
            put(im, fx + i, fy + 4, (226, 222, 240))
        put(im, fx + 2, fy + 4, (200, 194, 222))
        put(im, fx + 5, fy + 4, (200, 194, 222))
    elif s.get("sleepy"):
        for i in (1, 2, 5, 6):
            put(im, fx + i, fy + 4, tone(skin, 0.7))
        put(im, fx + 2, fy + 4, eyes)
        put(im, fx + 5, fy + 4, eyes)
    else:
        put(im, fx + 1, fy + 4, white)
        put(im, fx + 2, fy + 4, eyes)
        put(im, fx + 5, fy + 4, eyes)
        put(im, fx + 6, fy + 4, white)
    if s.get("lashes"):
        put(im, fx + 1, fy + 3, tone(hair, 0.5))
        put(im, fx + 6, fy + 3, tone(hair, 0.5))
    put(im, fx + 3, fy + 5, tone(skin, 0.9))     # nose shade
    put(im, fx + 4, fy + 5, tone(skin, 0.84))
    mouth = s.get("mouth", tone(skin, 0.68))
    put(im, fx + 3, fy + 6, mouth)
    put(im, fx + 4, fy + 6, mouth)
    for i in range(8):                           # jaw shade
        if not ((i in (0, 7)) and long_hair):
            px = im.getpixel((fx + i, fy + 7))
            put(im, fx + i, fy + 7, tone(px, 0.9))
    if s.get("blush"):
        put(im, fx + 1, fy + 5, mix(skin, (230, 120, 120), 0.35))
        put(im, fx + 6, fy + 5, mix(skin, (230, 120, 120), 0.35))
    if hb:
        cloth, plate = hb
        for i in range(8):
            put(im, fx + i, fy + 1, tone(cloth, 0.95))
            put(im, fx + i, fy + 2, tone(cloth, 0.8))
        for i in range(2, 6):
            put(im, fx + i, fy + 1, tone(plate, 1.1 if i < 4 else 1.0))
            put(im, fx + i, fy + 2, tone(plate, 0.82))
        put(im, fx + 3, fy + 1, tone(plate, 0.6))   # the engraved leaf
        put(im, fx + 4, fy + 2, tone(plate, 0.6))
        for face in ("right", "left", "back"):
            x0, y0, w0, _ = box[face]
            for i in range(w0):
                put(im, x0 + i, y0 + 1, tone(cloth, 0.9))
                put(im, x0 + i, y0 + 2, tone(cloth, 0.72))
    for (i, j), c in s.get("face_marks", {}).items():
        put(im, fx + i, fy + j, c)
    # the hat layer is cleared, then given only what the character needs
    for x in range(32, 64):
        for y in range(0, 16):
            im.putpixel((x, y), (0, 0, 0, 0))
    for (face, i, j), c in s.get("hat", {}).items():
        put(im, HAT[face][0] + i, HAT[face][1] + j, c)


# ---- clothes ----

def clothes(im, s):
    shirt, pants = s["shirt"], s["pants"]
    skin = s["skin"]
    sleeve = s.get("sleeve", shirt)
    vest = s.get("vest")              # flak vest colour or None
    robe = s.get("robe")              # long robe colour (covers the legs to the knee) or None
    belt = s.get("belt")
    body, arm, leg = BOXES["body"], BOXES["arm"], BOXES["leg"]

    def body_fn(face, i, j, w, h):
        x, y = body[face][0] + i, body[face][1] + j
        c = robe or shirt
        if vest and face != "bottom":
            neck = face == "front" and j < 3 and i in (3, 4) and j < 3 - abs(i - 3.5)
            if not neck and (face == "top" or j < 10):
                c = vest
                if face == "front":
                    if j == 0 or j == 1 and i in (2, 5):
                        c = tone(vest, 1.18)                 # the thick collar
                    if 4 <= j <= 7 and i in (0, 1, 2, 5, 6, 7):
                        c = tone(vest, 1.1) if j == 4 else tone(vest, 0.94)   # scroll pockets
                        if i in (0, 7) or i in (2, 5) and j > 4:
                            c = tone(vest, 0.8)
                    if i in (3, 4) and j >= 3:
                        c = tone(vest, 0.78)                 # zip
                if s.get("swirl_back", True) and face == "back" and 2 <= j <= 4 and 2 <= i <= 5 and (i, j) not in ((2, 2), (5, 2), (2, 4), (5, 4)):
                    c = (176, 46, 40) if (i + j) % 3 else (140, 30, 28)   # red swirl
        if belt and face in ("front", "back", "right", "left") and j == s.get("belt_row", 9):
            c = belt
        if s.get("body_fn"):
            c = s["body_fn"](face, i, j, c) or c
        return lit(c, face, j, h, x, y)

    def arm_fn(face, i, j, w, h):
        x, y = arm[face][0] + i, arm[face][1] + j
        hands = s.get("hands", skin)
        if face == "bottom" or face != "top" and j >= 10:
            c = hands
        else:
            c = sleeve
            if s.get("short_sleeve") and j >= s["short_sleeve"] and face != "top":
                c = skin
            if s.get("arm_guard") and 5 <= j <= 9 and face != "top":
                c = s["arm_guard"] if j > 5 else tone(s["arm_guard"], 0.8)
            if s.get("cuff") and j == 9 and face != "top":
                c = s["cuff"]
            if s.get("arm_fn"):
                c = s["arm_fn"](face, i, j, c) or c
        return lit(c, face, j, h, x, y)

    def leg_fn(face, i, j, w, h):
        x, y = leg[face][0] + i, leg[face][1] + j
        c = pants
        if robe and (face == "top" or j < s.get("robe_len", 6)):
            c = robe
        if s.get("wraps") and 6 <= j <= 9 and face != "top":
            c = (226, 222, 210) if j % 2 == 0 else (196, 190, 176)
        shoe = s.get("shoes", (44, 52, 78))
        if face == "bottom" or face != "top" and j >= 10:
            c = shoe
            if face == "front" and j == 11 and i in (1, 2) and s.get("sandals", True):
                c = skin                                     # toes in sandals
        return lit(c, face, j, h, x, y)

    paint(im, body, body_fn)
    paint(im, arm, arm_fn)
    paint(im, leg, leg_fn)
    if s.get("hair_down_back"):
        x0, y0, w0, _ = body["back"]
        for i in range(w0):
            for j in range(s["hair_down_back"] - (1 if i in (0, w0 - 1) else 0)):
                put(im, x0 + i, y0 + j, lit(s["hair"] if (i + j) % 4 else tone(s["hair"], 0.75), "back", j, 12, x0 + i, y0 + j, 9))
    if s.get("swirl_shoulder"):
        ax, ay = arm["right"][0], arm["right"][1]
        put(im, ax + 1, ay + 1, (184, 48, 42))
        put(im, ax + 2, ay + 1, (150, 34, 30))
    for (box, face, i, j), c in s.get("marks", {}).items():
        b = BOXES[box]
        put(im, b[face][0] + i, b[face][1] + j, c)


# ---- the characters ----

LEAF_PLATE = ((44, 58, 104), (200, 204, 212))
VEST = (92, 112, 70)
NAVY = (44, 52, 78)
SKIN = (236, 192, 158)

CHARACTERS = {
    # Konoha's generic jonin: spiky dark hair, flak vest, navy uniform, wrapped shins
    "leaf_jonin": dict(skin=SKIN, hair=(64, 46, 34), headband=LEAF_PLATE, shirt=NAVY, pants=NAVY, vest=VEST,
                       wraps=True, swirl_shoulder=True, fringe=[2, 3, 2, 1, 2, 1, 3, 2]),
    # Kushina: long red hair over her back with a clip, violet-grey eyes, cream blouse under a green dress
    "kushina_uzumaki": dict(skin=(244, 206, 176), hair=(184, 30, 36), eyes=(92, 80, 120), long=True, lashes=True,
                            blush=True, fringe=[2, 2, 3, 1, 1, 3, 2, 2], hair_down_back=9,
                            shirt=(232, 224, 206), robe=(84, 112, 74), pants=(52, 56, 70), robe_len=8,
                            shoes=(60, 60, 72), belt=(64, 86, 56), belt_row=6,
                            hat={("front", 6, 1): (230, 230, 236), ("front", 6, 2): (200, 200, 210),
                                 **{("back", i, j): (184, 30, 36) for i in range(8) for j in (6, 7)},
                                 **{("left", 7, j): (164, 26, 32) for j in range(4, 8)},
                                 **{("right", 0, j): (164, 26, 32) for j in range(4, 8)}}),
    # Danzo: bandages over his right eye and right arm, X scar on the chin, black robe with a white overlay
    "danzo_shimura": dict(skin=(226, 186, 150), hair=(34, 32, 36), short_sides=True, eyes=(30, 26, 26),
                          fringe=[2, 2, 2, 1, 1, 2, 2, 2], shirt=(46, 46, 52), pants=(40, 40, 46), robe=(46, 46, 52),
                          robe_len=7, belt=(30, 30, 34), belt_row=8,
                          face_marks={(1, 3): (226, 218, 198), (2, 3): (210, 202, 182), (1, 4): (226, 218, 198),
                                      (2, 4): (210, 202, 182), (0, 3): (226, 218, 198), (0, 4): (210, 202, 182),
                                      (3, 7): (170, 120, 104), (4, 6): (170, 120, 104)},
                          body_fn=lambda f, i, j, c: (222, 216, 200) if f == "front" and i <= 2 + j // 4 and i < 5 or
                          f == "right" else None,
                          arm_fn=lambda f, i, j, c: ((226, 218, 198) if (i + j) % 2 else (200, 192, 172)) if f == "right" and j < 10 else None),
    # Ebisu: dark round glasses, a bandana under his forehead protector, jonin uniform
    "ebisu": dict(skin=SKIN, hair=(44, 60, 120), fringe=[3, 3, 3, 3, 3, 3, 3, 3], short_sides=True,
                  headband=((44, 58, 104), (200, 204, 212)), shirt=NAVY, pants=NAVY, vest=VEST, wraps=True,
                  swirl_shoulder=True,
                  face_marks={**{(i, 4): (16, 16, 20) for i in (1, 2, 5, 6)}, (3, 4): (60, 60, 64), (4, 4): (60, 60, 64),
                              (2, 4): (60, 64, 80), (5, 4): (60, 64, 80)}),
    # Hiashi: long dark hair, Byakugan, Hyuga robes: cream kimono, dark sash, brown haori
    "hiashi_hyuga": dict(skin=(238, 204, 176), hair=(52, 40, 34), long=True, byakugan=True, hair_down_back=8,
                         fringe=[2, 2, 2, 1, 1, 2, 2, 2], shirt=(222, 212, 188), robe=(222, 212, 188), robe_len=8,
                         pants=(70, 58, 50), belt=(70, 52, 40), belt_row=7, shoes=(52, 46, 44),
                         sleeve=(118, 90, 66),
                         body_fn=lambda f, i, j, c: (118, 90, 66) if f == "front" and (i in (0, 7) or i in (1, 6) and j > 1) else
                         (118, 90, 66) if f in ("right", "left", "back") and j < 9 else None),
    # Reina Nara: dark hair in the Nara clan's high spiky tail, earrings, jonin uniform
    "reina_nara": dict(skin=(240, 200, 170), hair=(34, 30, 34), lashes=True, eyes=(34, 30, 30), sleepy=False,
                       fringe=[2, 1, 1, 1, 1, 1, 1, 2], headband=LEAF_PLATE, shirt=NAVY, pants=NAVY, vest=VEST,
                       wraps=True, swirl_shoulder=True,
                       face_marks={(0, 5): (220, 196, 90)},
                       hat={**{("top", i, j): (34, 30, 34) for i in (2, 3, 4, 5) for j in (4, 5, 6, 7)},
                            **{("back", i, j): (28, 24, 28) for i in (3, 4) for j in (0, 1, 2)},
                            ("top", 3, 7): (24, 22, 26), ("top", 4, 6): (44, 40, 44)}),
    # Shikamaru: sleepy eyes, spiky tail, earrings, flak vest; forehead protector on his left sleeve
    "shikamaru": dict(skin=(236, 196, 160), hair=(36, 32, 36), sleepy=True, eyes=(40, 34, 30),
                      fringe=[2, 1, 1, 1, 1, 1, 1, 2], shirt=(70, 74, 84), pants=(70, 74, 84), vest=VEST, wraps=True,
                      face_marks={(0, 5): (222, 196, 90), (7, 5): (222, 196, 90)},
                      marks={**{("arm", "left", i, j): c for i in range(4) for j, c in ((2, (44, 58, 104)), (3, (200, 204, 212)))}},
                      hat={**{("top", i, j): (36, 32, 36) for i in (2, 3, 4, 5) for j in (4, 5, 6, 7)},
                           **{("back", i, j): (28, 26, 30) for i in (3, 4) for j in (0, 1)},
                           ("top", 2, 7): (26, 24, 28), ("top", 5, 7): (26, 24, 28)}),
    # Tetsuma Sarutobi: Sarutobi short hair and beard, jonin uniform with a sash
    "tetsuma_sarutobi": dict(skin=(226, 182, 146), hair=(44, 38, 34), headband=LEAF_PLATE, shirt=NAVY, pants=NAVY,
                             vest=VEST, wraps=True, swirl_shoulder=True, short_sides=True, thick_brows=True,
                             fringe=[2, 2, 2, 2, 2, 2, 2, 2],
                             face_marks={(1, 6): (44, 38, 34), (2, 6): (54, 46, 40), (5, 6): (54, 46, 40), (6, 6): (44, 38, 34),
                                         **{(i, 7): (44, 38, 34) for i in range(1, 7)}, (3, 6): (150, 96, 84), (4, 6): (150, 96, 84)}),
    # Yamato: the forehead protector with cheek guards framing his face, big dark eyes, jonin uniform
    "yamato": dict(skin=SKIN, hair=(78, 54, 38), eyes=(20, 18, 18), shirt=NAVY, pants=NAVY, vest=VEST, wraps=True,
                   swirl_shoulder=True, eye_white=(244, 242, 238), fringe=[3, 3, 3, 3, 3, 3, 3, 3],
                   face_marks={**{(i, 0): (200, 204, 212) for i in range(1, 7)}, **{(i, 1): (176, 180, 190) for i in range(1, 7)},
                               (3, 0): (130, 134, 146), (4, 1): (130, 134, 146),
                               **{(i, j): (190, 194, 204) for i in (0, 7) for j in range(0, 7)},
                               (0, 7): (150, 154, 164), (7, 7): (150, 154, 164)}),
    # Shinobi worker: dark bandana, rolled sleeves, brown work apron, sturdy boots
    "shinobi_worker": dict(skin=(230, 186, 150), hair=(78, 56, 40), headband=((60, 78, 52), (60, 78, 52)),
                           shirt=(198, 184, 150), sleeve=(198, 184, 150), short_sleeve=6, pants=(92, 84, 70),
                           vest=(120, 82, 52), belt=(70, 50, 34), belt_row=9, shoes=(70, 52, 38), sandals=False,
                           fringe=[2, 2, 2, 1, 1, 2, 2, 2], swirl_back=False),
    # Yugao: long violet hair, ANBU armour over a black suit, white arm guards and the red ANBU mark
    "yugao_uzuki": dict(skin=(242, 206, 180), hair=(112, 84, 138), long=True, lashes=True, eyes=(84, 52, 44),
                        hair_down_back=7, fringe=[2, 2, 3, 1, 1, 3, 2, 2], shirt=(40, 40, 46), pants=(40, 40, 46),
                        shoes=(36, 36, 40), arm_guard=(210, 212, 214), short_sleeve=3, hands=(54, 54, 60),
                        body_fn=lambda f, i, j, c: (186, 190, 196) if j < 7 and f in ("front", "back", "right", "left") and not (f == "front" and j < 2 and i in (3, 4)) else None,
                        marks={("arm", "right", 1, 4): (190, 44, 40), ("arm", "right", 2, 5): (190, 44, 40),
                               ("arm", "right", 1, 5): (150, 34, 30)}),
}


def redraw(names):
    os.makedirs(KEEP, exist_ok=True)
    for name in names:
        s = CHARACTERS[name]
        path = os.path.join(SKINS, name + ".png")
        if os.path.exists(path) and not os.path.exists(os.path.join(KEEP, name + ".png")):
            shutil.copy2(path, os.path.join(KEEP, name + ".png"))
        im = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
        head(im, s)
        clothes(im, s)
        im.save(path)
        print("redrawn", name)


if __name__ == "__main__":
    redraw(sys.argv[1:] or list(CHARACTERS))
