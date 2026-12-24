"""Kinshiki Ōtsutsuki's own body (user, 13 Dec 2026: "make Kinshiki's model like the anime, lots of pixels, 3-3.5 blocks
tall, 2 wide; the player becomes Kinshiki with an on/off item"). A GeckoLib humanoid about 3.3 blocks tall: long white
spiky mane, two horns on the forehead, Byakugan with the red Ōtsutsuki marks, a high-collared white robe over a dark
inner kimono, wide sleeves, a robe skirt that moves with the legs. Bones are named like the NPC shinobi model (root,
body, head, right_arm, left_arm, right_leg, left_leg, right_item) plus right_forearm / left_forearm / right_shin /
left_shin, so the weapon poses of make_kinshiki_set.py play on it directly. The texture is painted here, 4 texels per
model pixel (a 1024 atlas, per-face UVs).

Run from the project root: python assets-source/otsutsuki-v2/make_kinshiki_body.py
Writes geo/entity/kinshiki_form.geo.json, textures/entity/kinshiki_form.png and the idle/walk/run clips of
animations/entity/kinshiki_form.animation.json (make_kinshiki_set.py adds the weapon moves to the same file)."""
import json
import math
import os
import random

from PIL import Image, ImageDraw, ImageFilter

import kinshiki_face_hd as hdface

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "naruto_shinobi_nations")
D = 4            # texels per model pixel
HD = 24          # on the face
ATLAS = 1024  # shortcut: atlas-full now; superseded by the mesh body
RND = random.Random(11)

SKIN = (232, 232, 236)      # the Ōtsutsuki pale, almost white skin
HAIR = (204, 210, 218)      # blue-grey white hair and beard
HORN = (238, 234, 226)
TUNIC = (228, 232, 238)     # the pale blue-white shirt
TABARD = (108, 110, 96)     # the dark olive-grey overlayer
SASH = (150, 140, 124)      # the thick rope sash
PANTS = (200, 198, 186)
DARK = (70, 72, 66)         # cuffs and shoes

bones = []
_cursor = [0, 0, 0]   # x, y, row height of the atlas packer
faces_to_paint = []


def bone(name, parent, pivot, rotation=None):
    b = {"name": name, "pivot": list(pivot), "cubes": []}
    if parent:
        b["parent"] = parent
    if rotation:
        b["rotation"] = list(rotation)
    bones.append(b)
    return b


def alloc(w, h):
    w, h = max(1, math.ceil(w)), max(1, math.ceil(h))
    if _cursor[0] + w > ATLAS:
        _cursor[0] = 0
        _cursor[1] += _cursor[2] + 1
        _cursor[2] = 0
    x, y = _cursor[0], _cursor[1]
    _cursor[0] += w + 1
    _cursor[2] = max(_cursor[2], h)
    assert _cursor[1] + h <= ATLAS, "atlas full"
    return x, y


def cube(b, origin, size, mat, rotation=None, pivot=None, inflate=0, tag="", hd=0):
    """A cube with its own texture area on every face; `mat` names the paint, `tag` marks special faces (the face)."""
    sx, sy, sz = size
    dims = {"north": (sx, sy), "south": (sx, sy), "east": (sz, sy), "west": (sz, sy), "up": (sx, sz), "down": (sx, sz)}
    uv = {}
    for f, (w, h) in dims.items():
        dens = hd if hd and f == "north" else D      # hd: the front at that many texels per pixel (the face)
        u, v = alloc(w * dens, h * dens)
        uv[f] = {"uv": [u, v], "uv_size": [max(1, math.ceil(w * dens)), max(1, math.ceil(h * dens))]}
        faces_to_paint.append((mat, f, (u, v, max(1, math.ceil(w * dens)), max(1, math.ceil(h * dens))),
                               "hd" if dens != D else tag, size))
    c = {"origin": list(origin), "size": list(size), "uv": uv}
    if inflate:
        c["inflate"] = inflate
    if rotation:
        c["rotation"] = list(rotation)
        c["pivot"] = list(pivot or [origin[0] + sx / 2, origin[1] + sy / 2, origin[2] + sz / 2])
    b["cubes"].append(c)


# ------------------------------------------------------------------ the shape (front is -z, right side is -x)
# From the anime sheet (Narutopedia, checked 13 Dec 2026): a huge barrel body on short wide legs, a small head pushed
# forward with short spiky blue-grey hair, a full beard and ONE long horn above his left eye; a pale high-collared
# shirt under a darker overlayer that hangs to mid-thigh front and back, a thick rope sash, dark cuffs, baggy grey
# trousers and flat dark shoes turned up at the toe.
root = bone("root", None, (0, 0, 0))
body = bone("body", "root", (0, 18, 0))
cube(body, (-10, 18, -7), (20, 22, 14), "tunic")                     # the barrel chest
cube(body, (-11, 34, -6.5), (22, 6, 13), "tunic")                    # round shoulders
cube(body, (-6.6, 35, -7.8), (13.2, 6.6, 12.6), "collar")            # the tall collar, up over the chin
cube(body, (-8, 11, -7.6), (16, 27, 0.8), "tabard")                  # the overlayer, front panel to mid-thigh
cube(body, (-8, 11, 6.8), (16, 27, 0.8), "tabard")                   # and the back panel
for i, (y, g) in enumerate(((17, 0.9), (19.3, 0.7), (21.5, 0.5))):  # the rope sash, three turns
    cube(body, (-10 - g, y, -7 - g), (20 + 2 * g, 2.5, 14 + 2 * g), "sash")
cube(body, (-3, 13.5, -8.4), (3, 4, 1), "sash", rotation=(0, 0, 12))   # the knot's hanging end

head = bone("head", "body", (0, 40, -1))
cube(head, (-4.5, 40, -6.5), (9, 12, 9), "face", tag="face", hd=HD)
cube(head, (-4.9, 38.4, -7), (9.8, 6, 6), "beard", hd=HD)                   # the full beard over the jaw
cube(head, (-4.8, 49.4, -7.3), (9.6, 1.8, 1.6), "brow", hd=HD)               # the jutting brow ridge
cube(head, (-2.6, 37, -7.2), (5.2, 2.4, 3), "chin", hd=HD)                 # the chin
cube(head, (-4.8, 51, -6.8), (9.6, 1.8, 9.6), "hair")                # short hair on the crown
for turn in (0, 90, 180, 270):                                       # its spikes: four plates round the crown
    cube(head, (-5.4, 50.2, -7.0), (10.8, 5.0, 0.3), "spikes", rotation=(-12, turn, 0), pivot=(0, 50.2, -2), hd=HD)
for side in (-1, 1):
    cube(head, (side * 4.5 - (1 if side < 0 else 0), 46, -3), (1, 2.5, 1.6), "face")   # ears
cube(head, (0.6, 49.6, -7.2), (4.6, 8.4, 0.35), "horn", rotation=(-8, -20, 0), pivot=(2.4, 49.6, -7.0), hd=HD)   # the flat horn above his left eye

for side, name in ((-1, "right"), (1, "left")):
    arm = bone(name + "_arm", "body", (side * 12, 37, 0))
    cube(arm, (side * 12 - 3.6, 26, -3.6), (7.2, 12, 7.2), "tunic")
    fore = bone(name + "_forearm", name + "_arm", (side * 12, 26, 0))
    cube(fore, (side * 12 - 3.3, 19.5, -3.3), (6.6, 6.5, 6.6), "tunic")
    cube(fore, (side * 12 - 3.7, 17, -3.7), (7.4, 3, 7.4), "cuff")
    cube(fore, (side * 12 - 3.1, 12, -3.1), (6.2, 5, 6.2), "skin_hand")   # the big fists
    if side < 0:
        bone("right_item", "right_forearm", (-12, 14.5, -1))
        bone("left_item", "left_forearm", (12, 14.5, -1))   # the second odachi (user, 19 Dec)
    leg = bone(name + "_leg", "root", (side * 5, 18, 0))
    cube(leg, (side * 5 - 4.6, 7.5, -4.6), (9.2, 10.5, 9.2), "pants")   # baggy trousers
    shin = bone(name + "_shin", name + "_leg", (side * 5, 7.5, 0))
    cube(shin, (side * 5 - 4.2, 2.5, -4.2), (8.4, 5, 8.4), "pants")
    cube(shin, (side * 5 - 3.4, 0, -5.4), (6.8, 2.6, 8.8), "shoe")
    cube(shin, (side * 5 - 2.4, 1.3, -6.6), (4.8, 1.4, 1.6), "shoe", rotation=(35, 0, 0), pivot=(side * 5, 1.3, -5.4))   # the turned-up toe


# ------------------------------------------------------------------ the paint
def noise_fill(d, box, base, amount=8, streak=None):
    x, y, w, h = box
    d.rectangle([x, y, x + w - 1, y + h - 1], fill=base)
    for _ in range(int(w * h / 18)):
        px, py = x + RND.randrange(w), y + RND.randrange(h)
        k = RND.randint(-amount, amount)
        c = tuple(max(0, min(255, v + k)) for v in base)
        if streak == "v":
            d.line([(px, py), (px, min(y + h - 1, py + RND.randint(2, 7)))], fill=c)
        else:
            d.point((px, py), fill=c)


def shade(d, box, dark=24):
    """Darker toward the bottom and the edges: soft cel shading."""
    x, y, w, h = box
    for i in range(h):
        a = int(dark * (i / max(1, h - 1)) ** 1.6)
        d.line([(x, y + i), (x + w - 1, y + i)], fill=(0, 0, 0, a))


def folds(o, box, color, n, vertical=True):
    x, y, w, h = box
    for _ in range(n):
        if vertical:
            fx = x + RND.randrange(w)
            o.line([(fx, y), (fx + RND.randint(-4, 4), y + h - 1)], fill=color, width=RND.choice((1, 2)))
        else:
            fy = y + RND.randrange(h)
            o.line([(x, fy), (x + w - 1, fy + RND.randint(-3, 3))], fill=color, width=RND.choice((1, 2)))


def paint():
    img = Image.new("RGBA", (ATLAS, ATLAS), (0, 0, 0, 0))
    over = Image.new("RGBA", (ATLAS, ATLAS), (0, 0, 0, 0))   # see-through strokes: shading, folds, strands
    d = ImageDraw.Draw(img)
    o = ImageDraw.Draw(over)
    side = ("north", "south", "east", "west")
    hd = []
    for mat, face, box, tag, size in faces_to_paint:
        x, y, w, h = box
        if tag == "hd" or mat in ("spikes", "horn"):
            if face in ("north", "south"):
                hd.append((mat, box))
            continue
        if mat == "chin":
            mat = "beard"
        if mat in ("tunic", "collar"):
            noise_fill(d, box, TUNIC, 5, "v")
            folds(o, box, (120, 136, 160, 70), max(1, w // 14))
            if face in side:
                shade(o, box, 40)
            if mat == "collar":
                d.rectangle([x, y, x + w - 1, y + 2], fill=(150, 164, 186))       # the collar's blue edge
        elif mat == "tabard":
            noise_fill(d, box, TABARD, 5, "v")
            folds(o, box, (90, 96, 110, 80), max(2, w // 10))
            if face in ("north", "south"):
                d.rectangle([x, y, x + 2, y + h - 1], fill=(80, 82, 70))
                d.rectangle([x + w - 3, y, x + w - 1, y + h - 1], fill=(80, 82, 70))
                d.rectangle([x, y + h - 3, x + w - 1, y + h - 1], fill=(80, 82, 70))
                d.polygon([(x + w // 2 - 14, y), (x + w // 2 + 14, y), (x + w // 2, y + 18)], fill=TUNIC)   # the V neck
            shade(o, box, 46)
        elif mat == "sash":
            noise_fill(d, box, SASH, 6)
            for i in range(-h, w, 5):                                       # the twist of the rope
                o.line([(x + i, y + h - 1), (x + i + h, y)], fill=(96, 88, 76, 140), width=2)
            shade(o, box, 50)
        elif mat == "pants":
            noise_fill(d, box, PANTS, 5, "v")
            folds(o, box, (120, 116, 100, 90), max(2, w // 8))
            folds(o, box, (120, 116, 100, 60), 2, vertical=False)
            shade(o, box, 50)
        elif mat in ("cuff", "shoe"):
            noise_fill(d, box, DARK, 4)
            shade(o, box, 40)
        elif mat in ("hair", "beard"):
            noise_fill(d, box, HAIR, 9, "v")
            for i in range(max(2, w // 2)):                                 # strands
                sx = x + RND.randrange(w)
                o.line([(sx, y), (sx + RND.randint(-1, 1), y + h - 1)], fill=(130, 140, 160, 120))
            shade(o, box, 44)
            if mat == "beard" and face == "north" and size[1] > 5:          # the mouth, half hidden in the beard
                cx = x + w // 2
                d.line([(cx - 6, y + 9), (cx, y + 8), (cx + 6, y + 9)], fill=(70, 66, 72), width=2)   # the frown
                d.polygon([(cx - 1, y), (cx - 10, y + 9), (cx - 7, y + 10), (cx - 1, y + 4)], fill=(150, 158, 174))   # the moustache, hanging
                d.polygon([(cx + 1, y), (cx + 10, y + 9), (cx + 7, y + 10), (cx + 1, y + 4)], fill=(150, 158, 174))
        elif mat == "brow":
            noise_fill(d, box, SKIN, 3)
            o.rectangle([x, y + h - 2, x + w - 1, y + h - 1], fill=(60, 60, 70, 150))   # its shadow line
        elif mat.startswith("horn"):
            noise_fill(d, box, HORN, 6)
            shade(o, box, 40 if mat == "horn" else 70)
        elif mat == "skin_hand":
            noise_fill(d, box, SKIN, 5)
            if face in side:
                for i in range(1, 4):                                       # knuckle lines
                    o.line([(x + i * w // 4, y + 2), (x + i * w // 4, y + h // 2)], fill=(150, 120, 110, 110))
            shade(o, box, 36)
        elif mat == "face":
            noise_fill(d, box, SKIN, 4)
            if tag == "face" and face == "north":
                face_paint(d, box)
            elif tag == "face" and face in ("up", "south"):
                noise_fill(d, box, HAIR, 9, "v")
            elif tag == "face":
                d.rectangle([x, y, x + w - 1, y + h // 3], fill=HAIR)     # hair over the temples
                d.rectangle([x, y + h // 2, x + w - 1, y + h - 1], fill=HAIR)   # sideburns into the beard
    solid = img.getchannel("A")
    img.alpha_composite(over)
    img.putalpha(solid)   # the strokes only tint; they never fill a cut-out
    draw = {"face": hdface.face, "brow": hdface.brow, "beard": hdface.beard, "chin": lambda w, h: hdface.beard(w, h, False), "spikes": hdface.spikes, "horn": hdface.horn}
    for mat, (x, y, w, h) in hd:
        img.paste(draw[mat](w, h), (x, y))
    return img


def face_paint(d, box):
    """Front of the head (36 x 48 texels; the brow ridge covers rows 3-10, the beard everything under row 30): Byakugan
    active - white eyes without pupils, angry and slanted, dark bags under them, the veins swelling out to the temples."""
    x, y, w, h = box
    d.rectangle([x, y, x + w - 1, y + 3], fill=HAIR)                       # hairline
    vein = (150, 150, 176)
    for side in (-1, 1):
        cx = x + w // 2 + side * 8
        ey = y + 15
        inner, outer = cx - side * 5, cx + side * 5
        d.polygon([(inner, ey + 2), (outer, ey - 1), (outer, ey + 4), (inner, ey + 5)], fill=(250, 250, 252))   # the white eye, inner corner low
        d.line([(inner, ey + 2), (outer, ey - 1)], fill=(54, 54, 62), width=2)        # the heavy upper lid
        d.line([(inner, ey + 5), (outer, ey + 4)], fill=(110, 110, 122), width=1)     # the lower lid
        d.line([(inner, ey + 7), (outer, ey + 6)], fill=(150, 150, 160), width=2)     # the dark bag under it
        for dy, reach in ((-1, 6), (2, 7), (5, 5)):                                 # Byakugan veins to the temple
            vx = outer + side * 1
            pts = [(vx, ey + dy), (vx + side * reach // 2, ey + dy - 2), (vx + side * reach, ey + dy - 1 + RND.randint(-2, 2))]
            d.line(pts, fill=vein, width=2)
        d.line([(inner, ey + 1), (inner + side * 1, ey - 4)], fill=vein, width=1)     # and up between the brows
    cx = x + w // 2
    d.polygon([(cx - 2, y + 13), (cx + 2, y + 13), (cx + 4, y + 27), (cx - 4, y + 27)], fill=(222, 222, 228))   # the broad nose
    d.line([(cx - 4, y + 27), (cx + 4, y + 27)], fill=(130, 130, 140), width=1)
    d.line([(cx - 6, y + 22), (cx - 9, y + 30)], fill=(170, 170, 180), width=1)   # the deep lines either side of the nose
    d.line([(cx + 6, y + 22), (cx + 9, y + 30)], fill=(170, 170, 180), width=1)


# ------------------------------------------------------------------ the body's own clips (npc terms: x and y negated)
def keys(frames):
    return {"%.4g" % t: {"vector": v, "easing": "easeInOutSine"} for t, v in frames}


def clips():
    swing = lambda deg: [(0, [deg, 0, 0]), (0.5, [-deg, 0, 0]), (1.0, [deg, 0, 0])]
    neg = lambda fr: [(t, [-v[0], v[1], v[2]]) for t, v in fr]
    return {
        "animation.kinshiki_form.idle": {"loop": True, "animation_length": 3.0, "bones": {
            "body": {"scale": keys([(0, [1, 1, 1]), (1.5, [1.01, 1.015, 1.01]), (3, [1, 1, 1])])},
            "right_arm": {"rotation": keys([(0, [0, 0, 6]), (1.5, [0, 0, 8]), (3, [0, 0, 6])])},
            "left_arm": {"rotation": keys([(0, [0, 0, -6]), (1.5, [0, 0, -8]), (3, [0, 0, -6])])},
            "right_forearm": {"rotation": keys([(0, [-10, 0, 0]), (3, [-10, 0, 0])])},
            "left_forearm": {"rotation": keys([(0, [-10, 0, 0]), (3, [-10, 0, 0])])}}},
        "animation.kinshiki_form.walk": {"loop": True, "animation_length": 1.2, "bones": {
            "right_leg": {"rotation": keys([(t * 1.2, v) for t, v in swing(24)])},
            "left_leg": {"rotation": keys([(t * 1.2, v) for t, v in neg(swing(24))])},
            "right_shin": {"rotation": keys([(0, [0, 0, 0]), (0.3, [18, 0, 0]), (0.6, [0, 0, 0]), (1.2, [0, 0, 0])])},
            "left_shin": {"rotation": keys([(0, [0, 0, 0]), (0.6, [0, 0, 0]), (0.9, [18, 0, 0]), (1.2, [0, 0, 0])])},
            "right_arm": {"rotation": keys([(t * 1.2, v) for t, v in neg(swing(16))])},
            "left_arm": {"rotation": keys([(t * 1.2, v) for t, v in swing(16)])},
            "body": {"rotation": keys([(0, [3, 2, 0]), (0.6, [3, -2, 0]), (1.2, [3, 2, 0])])}}},
        "animation.kinshiki_form.run": {"loop": True, "animation_length": 0.7, "bones": {
            "right_leg": {"rotation": keys([(t * 0.7, v) for t, v in swing(45)])},
            "left_leg": {"rotation": keys([(t * 0.7, v) for t, v in neg(swing(45))])},
            "right_shin": {"rotation": keys([(0, [10, 0, 0]), (0.18, [50, 0, 0]), (0.35, [10, 0, 0]), (0.7, [10, 0, 0])])},
            "left_shin": {"rotation": keys([(0, [10, 0, 0]), (0.35, [10, 0, 0]), (0.53, [50, 0, 0]), (0.7, [10, 0, 0])])},
            "right_arm": {"rotation": keys([(t * 0.7, v) for t, v in neg(swing(35))])},
            "left_arm": {"rotation": keys([(t * 0.7, v) for t, v in swing(35)])},
            "right_forearm": {"rotation": keys([(0, [-40, 0, 0]), (0.7, [-40, 0, 0])])},
            "left_forearm": {"rotation": keys([(0, [-40, 0, 0]), (0.7, [-40, 0, 0])])},
            "body": {"rotation": keys([(0, [12, 0, 0]), (0.7, [12, 0, 0])])}}},
    }


def main():
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.kinshiki_form", "texture_width": ATLAS, "texture_height": ATLAS,
                        "visible_bounds_width": 4, "visible_bounds_height": 4, "visible_bounds_offset": [0, 1.75, 0]},
        "bones": bones}]}
    for folder in ("geo/entity", "textures/entity", "animations/entity"):
        os.makedirs(os.path.join(ASSETS, *folder.split("/")), exist_ok=True)
    with open(os.path.join(ASSETS, "geo", "entity", "kinshiki_form.geo.json"), "w", encoding="utf-8") as f:
        json.dump(geo, f, separators=(",", ":"))
    paint().save(os.path.join(ASSETS, "textures", "entity", "kinshiki_form.png"))
    path = os.path.join(ASSETS, "animations", "entity", "kinshiki_form.animation.json")
    data = {"format_version": "1.8.0", "animations": {}}
    if os.path.exists(path):
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
    data["animations"].update(clips())
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, separators=(",", ":"))
    top = max(c["origin"][1] + c["size"][1] for b in bones for c in b["cubes"])
    print("bones", len(bones), "cubes", sum(len(b["cubes"]) for b in bones), "height px", round(top, 1), "atlas rows used", _cursor[1] + _cursor[2])


if __name__ == "__main__":
    main()
