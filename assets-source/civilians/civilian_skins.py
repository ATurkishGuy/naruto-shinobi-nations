"""Civilian skins (HIKAYE_BOLUM5_6_PLAN.md 2.3): 5 villages x man/woman/child x 3 faces = 45 player-layout 64x64 skins.

Run:  python civilian_skins.py [project root]
Writes src/main/resources/assets/naruto_shinobi_nations/textures/entity/civilian/<village>_<kind>_<n>.png
and a preview sheet assets-source/civilians/preview.png (front and back of every skin, 8x).
Women use the slim (3 px) arm layout, men and children the wide one. Everything is drawn from code so it can be redone.
"""
import os
import random
import sys

from PIL import Image

ROOT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "..", "..")
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "naruto_shinobi_nations", "textures", "entity", "civilian")
PREVIEW = os.path.join(os.path.dirname(os.path.abspath(__file__)), "preview.png")

# clothes: main, second (trim / pants / under-robe), sash, extra accent
VILLAGES = {
    "leaf": dict(main=(78, 112, 62), second=(196, 178, 136), sash=(120, 82, 46), accent=(170, 96, 64), wrap=None),
    "sand": dict(main=(204, 172, 120), second=(150, 112, 70), sash=(122, 60, 40), accent=(186, 140, 60), wrap=(226, 208, 170)),
    "mist": dict(main=(84, 104, 128), second=(170, 182, 194), sash=(232, 232, 236), accent=(60, 120, 140), wrap=None),
    "cloud": dict(main=(232, 230, 222), second=(110, 116, 128), sash=(214, 176, 56), accent=(70, 90, 150), wrap=None),
    "stone": dict(main=(124, 82, 56), second=(76, 66, 60), sash=(168, 52, 40), accent=(196, 150, 90), wrap=None),
}
SKIN_TONES = [(236, 196, 164), (214, 168, 128), (176, 124, 88), (244, 210, 182), (196, 146, 106)]
HAIR = [(40, 30, 26), (82, 52, 30), (18, 18, 22), (130, 90, 50), (150, 150, 156), (60, 40, 70), (176, 120, 70)]
EYES = [(40, 30, 26), (60, 90, 130), (70, 100, 60), (90, 60, 40)]


def box(u, v, w, h, d):
    """The six faces of a cube in the skin: name -> (x, y, width, height)."""
    return {
        "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h), "back": (u + d + w + d, v + d, w, h),
    }


def parts(slim):
    a = 3 if slim else 4
    return {
        "head": box(0, 0, 8, 8, 8), "hat": box(32, 0, 8, 8, 8),
        "body": box(16, 16, 8, 12, 4), "jacket": box(16, 32, 8, 12, 4),
        "rarm": box(40, 16, a, 12, 4), "rsleeve": box(40, 32, a, 12, 4),
        "larm": box(32, 48, a, 12, 4), "lsleeve": box(48, 48, a, 12, 4),
        "rleg": box(0, 16, 4, 12, 4), "rpants": box(0, 32, 4, 12, 4),
        "lleg": box(16, 48, 4, 12, 4), "lpants": box(0, 48, 4, 12, 4),
    }


class Skin:
    def __init__(self, rng, slim):
        self.img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        self.px = self.img.load()
        self.rng = rng
        self.p = parts(slim)

    def put(self, x, y, color, noise=2):
        if color is None:
            return
        n = self.rng.randint(-noise, noise) if noise else 0
        r, g, b = color[:3]
        a = color[3] if len(color) > 3 else 255
        self.px[x, y] = (max(0, min(255, r + n)), max(0, min(255, g + n)), max(0, min(255, b + n)), a)

    def face(self, part, face, painter):
        """painter(col, row, width, height) -> color or None, over one face of one part."""
        x0, y0, w, h = self.p[part][face]
        for row in range(h):
            for col in range(w):
                self.put(x0 + col, y0 + row, painter(col, row, w, h))

    def all_faces(self, part, painter, faces=("top", "bottom", "right", "front", "left", "back")):
        for f in faces:
            self.face(part, f, lambda c, r, w, h, f=f: painter(f, c, r, w, h))


def shade(color, k):
    return tuple(max(0, min(255, int(ch * k))) for ch in color[:3])


def make(village, kind, n):
    rng = random.Random(f"{village}-{kind}-{n}")
    cloth = VILLAGES[village]
    slim = kind == "woman"
    s = Skin(rng, slim)
    tone = SKIN_TONES[(n * 2 + "lsmcw".index(village[0]) + len(kind)) % len(SKIN_TONES)]
    hair = HAIR[(n * 3 + len(village) + len(kind) * 2) % len(HAIR)]
    if kind == "child":
        hair = HAIR[(n + len(village)) % 4]
    eye = EYES[(n + len(village)) % len(EYES)]
    main, second, sash, accent = cloth["main"], cloth["second"], cloth["sash"], cloth["accent"]
    if kind == "woman":   # women wear the village colours on a longer robe; one in three in the accent colour
        main = accent if n == 2 else main
    if kind == "child":
        main = shade(main, 1.12)

    # ---- head: skin everywhere, then hair, then the face
    s.all_faces("head", lambda f, c, r, w, h: tone, )
    long_hair = kind == "woman"
    style = n % 3

    def hair_paint(f, c, r, w, h):
        if f == "top":
            return hair
        if f == "bottom":
            return None
        if f == "back":
            return hair if (long_hair or r < 6 or (style == 1 and r < 7)) else None
        if f in ("right", "left"):
            edge = c <= 2 if f == "right" else c >= 5   # towards the back of the head (right face: back is its left edge)
            if long_hair:
                return hair if (r < 3 or edge or r < 8 and (c <= 4 if f == "right" else c >= 3)) else None
            return hair if (r < 2 or (edge and r < 5) or (style == 2 and r < 3)) else None
        if f == "front":
            if style == 0:
                return hair if r < 2 or (r == 2 and c in (0, 1, 6, 7)) else None
            if style == 1:
                return hair if r < 2 or (r == 2 and c < 4) else None
            return hair if r < 1 or (r == 1 and c not in (3, 4)) else None
        return None

    s.all_faces("head", lambda f, c, r, w, h: hair_paint(f, c, r, w, h) or tone)
    if long_hair:   # front locks framing the face
        s.face("head", "front", lambda c, r, w, h: hair if (c in (0, 7) and r < 7) or r < 2 else None)

    def face_paint(c, r, w, h):
        if r == 4 and c in (2, 5):
            return eye
        if r == 4 and c in (1, 6):
            return (240, 240, 240)
        if r == 3 and c in (1, 2, 5, 6) and kind != "child":
            return shade(hair, 0.9)   # brows
        if r == 6 and c in (3, 4):
            return (150, 84, 74) if kind == "woman" else shade(tone, 0.72)
        if r == 5 and c in (3, 4):
            return shade(tone, 0.9)   # nose shadow
        return None

    s.face("head", "front", face_paint)
    # hat layer: the sand headwrap for men, a hair bun for women of style 1
    if cloth["wrap"] and kind == "man":
        s.all_faces("hat", lambda f, c, r, w, h: (cloth["wrap"] if f != "bottom" and (f == "top" or r < 3) else None))
    if kind == "woman" and style == 1:
        s.face("hat", "back", lambda c, r, w, h: hair if 2 <= c <= 5 and r < 3 else None)

    # ---- body: robe (yukata style) with a V of skin at the neck and a sash
    robe_long = kind == "woman"

    def body_paint(f, c, r, w, h):
        if f in ("top", "bottom"):
            return main
        edge = 0.86 if f in ("right", "left") else 1.0
        if f == "front" and r < 3 and abs(c - 3.5) < 2.5 - r:
            return tone   # the V neck
        if f == "front" and r < 4 and (c == int(3.5 - (2.5 - r)) or c == int(3.5 + (2.5 - r)) + 1 - 1):
            return shade(second, 1.0)   # collar edge
        if 6 <= r <= 7 + (1 if robe_long else 0):
            return shade(sash, edge)
        if f == "front" and r >= 8 and c in (3, 4) and not robe_long:
            return shade(main, 0.84)   # robe overlap line
        return shade(main, edge)

    s.all_faces("body", body_paint)

    # ---- arms: sleeves of the robe, hands of skin
    sleeve_rows = 8 if kind != "child" else 6

    def arm_paint(f, c, r, w, h):
        if f == "top":
            return main
        if f == "bottom":
            return tone
        if r < sleeve_rows:
            return shade(main, 0.9 if f in ("right", "left", "back") else 1.0) if r != sleeve_rows - 1 else shade(second, 1.0)
        return tone

    s.all_faces("rarm", arm_paint)
    s.all_faces("larm", arm_paint)

    # ---- legs: men and children wear trousers and sandals; women the robe down to the ankles
    def leg_paint(f, c, r, w, h):
        if f == "top":
            return main if robe_long else second
        if f == "bottom":
            return (60, 44, 34)
        if r >= 10:
            if f == "front" and r == 10 and c in (1, 2):
                return (92, 64, 44)   # sandal straps
            return tone if r == 10 else (70, 50, 38)
        if robe_long:
            if r >= 9:
                return shade(second, 1.0)
            if f == "front" and c == (3 if w == 4 and r % 2 == 0 else -1):
                return shade(main, 0.86)   # the fold where the robe closes
            return shade(main, 0.9 if f in ("right", "left") else 0.96 if f == "back" else 1.0)
        return shade(second, 0.9 if f != "front" else 1.0)

    s.all_faces("rleg", leg_paint)
    s.all_faces("lleg", leg_paint)
    return s.img


def front_back(img, slim):
    """A 16x32 front view and its back view, side by side, for the preview."""
    p = parts(slim)
    view = Image.new("RGBA", (34, 32), (0, 0, 0, 0))

    def paste(part, face, dx, dy, flip=False):
        x, y, w, h = p[part][face]
        piece = img.crop((x, y, x + w, y + h))
        if flip:
            piece = piece.transpose(Image.FLIP_LEFT_RIGHT)
        view.alpha_composite(piece, (dx, dy))

    a = 3 if slim else 4
    for ox, face in ((0, "front"), (18, "back")):
        paste("head", face, ox + 4, 0)
        paste("hat", face, ox + 4, 0)
        paste("body", face, ox + 4, 8)
        paste("rarm" if face == "front" else "larm", face, ox + 4 - a, 8)
        paste("larm" if face == "front" else "rarm", face, ox + 12, 8)
        paste("rleg" if face == "front" else "lleg", face, ox + 4, 20)
        paste("lleg" if face == "front" else "rleg", face, ox + 8, 20)
    return view


def main():
    os.makedirs(OUT, exist_ok=True)
    kinds = ["man", "woman", "child"]
    sheet = Image.new("RGBA", (len(kinds) * 3 * 36 * 4, len(VILLAGES) * 34 * 4), (48, 48, 54, 255))
    for vi, village in enumerate(VILLAGES):
        for ki, kind in enumerate(kinds):
            for n in range(3):
                img = make(village, kind, n)
                img.save(os.path.join(OUT, f"{village}_{kind}_{n}.png"))
                view = front_back(img, kind == "woman")
                if kind == "child":   # drawn smaller in game
                    view = view.resize((int(34 * 0.6), int(32 * 0.6)), Image.NEAREST)
                view = view.resize((view.width * 4, view.height * 4), Image.NEAREST)
                sheet.alpha_composite(view, ((ki * 3 + n) * 36 * 4, vi * 34 * 4 + (32 * 4 - view.height)))
    sheet.save(PREVIEW)
    print("45 skins ->", OUT)
    print("preview  ->", PREVIEW)


if __name__ == "__main__":
    main()
