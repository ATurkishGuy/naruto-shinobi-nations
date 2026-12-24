"""Kinshiki Ōtsutsuki as a hand-designed block model (user, 18 Dec 2026, after the voxel try was "too many squares").
The Ninshu Origins lesson (REFERANS_INCELEME.md): a clean blocky base, ~150 deliberate cubes, small rotated cubes for
hair / beard / horn, separate cloth panels, and the face painted in the texture instead of modelled.
Bone names and pivots match geo/entity/kinshiki_form.geo.json, so the weapon clips play on it unchanged.

python make_kinshiki_cubes.py [outdir]   -> kinshiki_cubes.geo.json, kinshiki_cubes.png, sheet.png, face.png
Nothing here is written into the game resources yet: that waits for the user's approval."""
import json, math, os, random, sys
import numpy as np
from PIL import Image, ImageDraw

from preview_geo import rotm
import zpreview

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = sys.argv[1] if len(sys.argv) > 1 and not sys.argv[1].startswith("--") else os.path.join(HERE, "cubes")
ATLAS = 512
D = 2          # texels per model pixel
FACE_D = 4     # on the face and the brow
RND = random.Random(7)

PAL = {
    "skin": (234, 234, 238), "hair": (196, 205, 220), "beard": (184, 194, 210), "horn": (236, 230, 214),
    "tunic": (226, 232, 242), "collar": (232, 237, 245), "vest": (104, 108, 94), "sash": (158, 146, 124),
    "pants": (204, 202, 192), "wrap": (178, 176, 166), "cuff": (80, 82, 76), "shoe": (66, 66, 62),
}

bones, paint = [], []
cur = [0, 0, 0]


def bone(name, parent, pivot):
    b = {"name": name, "pivot": list(pivot), "cubes": []}
    if parent:
        b["parent"] = parent
    bones.append(b)
    return b


def alloc(w, h):
    if cur[0] + w > ATLAS:
        cur[0], cur[1], cur[2] = 0, cur[1] + cur[2], 0
    x, y = cur[0], cur[1]
    cur[0] += w
    cur[2] = max(cur[2], h)
    assert cur[1] + h <= ATLAS, "atlas full"
    return x, y


def cube(b, lo, hi, mat, rot=None, pivot=None, tag=None):
    """A box from corner lo to corner hi (model pixels); every face gets its own texels, `tag` paints the north face."""
    lo, hi = [min(a, c) for a, c in zip(lo, hi)], [max(a, c) for a, c in zip(lo, hi)]
    sx, sy, sz = (hi[i] - lo[i] for i in range(3))
    dims = {"north": (sx, sy), "south": (sx, sy), "east": (sz, sy), "west": (sz, sy), "up": (sx, sz), "down": (sx, sz)}
    uv = {}
    for f, (w, h) in dims.items():
        d = FACE_D if (tag and f == "north") else D
        tw, th = max(1, round(w * d)), max(1, round(h * d))
        u, v = alloc(tw, th)
        uv[f] = {"uv": [u, v], "uv_size": [tw, th]}
        paint.append((mat, f, (u, v, tw, th), tag if f == "north" else None))
    c = {"origin": [round(x, 3) for x in lo], "size": [round(sx, 3), round(sy, 3), round(sz, 3)], "uv": uv}
    if rot:
        c["rotation"] = list(rot)
        c["pivot"] = [round(x, 3) for x in (pivot or [(lo[i] + hi[i]) / 2 for i in range(3)])]
    b["cubes"].append(c)


def mx(lo, hi, side):
    """Mirror a right-side (-x) box to the given side (-1 right, +1 left)."""
    if side < 0:
        return lo, hi
    return [-hi[0], lo[1], lo[2]], [-lo[0], hi[1], hi[2]]


# ------------------------------------------------------------------ shape (front is -z; +x is HIS left)
root = bone("root", None, (0, 0, 0))
body = bone("body", "root", (0, 18, 0))
cube(body, (-9.5, 19, -6), (9.5, 38, 6), "tunic")                         # the barrel
cube(body, (-10.5, 33, -6.3), (10.5, 39, 6.3), "tunic")                  # round shoulders
cube(body, (-8, 27, -6.9), (8, 37, -5.9), "tunic")                        # chest swell under the open vest
# the olive vest: a full lower band, two upper panels leaning out into a V, a back and two sides
cube(body, (-9.9, 19, -7.2), (9.9, 28, -6.2), "vest")
for s in (-1, 1):
    lo, hi = mx((-8.6, 27.5, -7.25), (-2.2, 36.5, -6.25), s)
    cube(body, lo, hi, "vest", rot=(0, 0, 14 * s), pivot=(s * 2.2, 27.5, -6.7))
    lo, hi = mx((-10.3, 19, -6.6), (-9.4, 36, 6.6), s)
    cube(body, lo, hi, "vest")
cube(body, (-9.9, 19, 6.2), (9.9, 37, 7.2), "vest")
cube(body, (-8.6, 12.5, -7.6), (8.6, 19.5, -6.6), "vest")                # the flap hanging below the sash, front
cube(body, (-8.6, 12.5, 6.6), (8.6, 19.5, 7.6), "vest")                  # and back
# the rope sash: three turns, the middle one fatter, and a knot with two hanging ends
for y0, g in ((18, 0.6), (20.1, 0.95), (22.2, 0.55)):
    cube(body, (-10 - g, y0, -7.2 - g), (10 + g, y0 + 2.2, 7.2 + g), "sash")
cube(body, (-3, 18.6, -9.2), (1, 23, -7.9), "sash")
cube(body, (-2.6, 13, -9), (-0.8, 19, -8.1), "sash", rot=(0, 0, -10), pivot=(-1.7, 19, -8.5))
cube(body, (-0.6, 14, -8.9), (1.1, 19, -8), "sash", rot=(0, 0, 14), pivot=(0.2, 19, -8.4))
# the tall collar, up over the chin, open a little at the front
cube(body, (-6, 37, -7.7), (6, 43, -5.7), "collar")
for s in (-1, 1):
    lo, hi = mx((-7.1, 37, -6.8), (-5.7, 42.4, 3.4), s)
    cube(body, lo, hi, "collar")
cube(body, (-6, 37, 2.2), (6, 44, 3.8), "collar")

head = bone("head", "body", (0, 40, -1))
cube(head, (-5, 41, -6), (5, 52, 3.5), "skin", tag="face")               # the long face
cube(head, (-5.3, 49.0, -7.1), (5.3, 50.5, -5.6), "skin", tag="brow")   # the jutting brow ridge
cube(head, (-1.1, 45, -7.3), (1.1, 48.6, -5.8), "skin", tag="nose")     # the big nose
cube(head, (-1.6, 45, -7.0), (1.6, 46.2, -5.9), "skin")                 # its nostrils
for s in (-1, 1):
    lo, hi = mx((-5.8, 45.5, -2.4), (-4.8, 48.5, -0.4), s)
    cube(head, lo, hi, "skin")                                           # ears
    lo, hi = mx((-4.7, 45.3, -6.5), (-2.6, 46.2, -5.7), s)
    cube(head, lo, hi, "skin")                                           # cheekbones under the eyes
# the beard: sideburns, cheek masses, jagged tufts at the jaw, a drooping moustache
for s in (-1, 1):
    lo, hi = mx((-5.7, 42.5, -5.2), (-4.6, 49, -2.6), s)
    cube(head, lo, hi, "beard")
    lo, hi = mx((-5.5, 41.4, -6.7), (-2.6, 46.3, -5.4), s)
    cube(head, lo, hi, "beard", rot=(0, 0, -8 * s))
    for i, (y, z, a) in enumerate(((41.6, -4.8, 22), (41.2, -2.2, 30), (42.4, 0.4, 18))):
        lo, hi = mx((-6.6, y, z), (-4.9, y + 2.6, z + 1.8), s)
        cube(head, lo, hi, "beard", rot=(0, 0, -a * s), pivot=(s * 5.2, y + 2.4, z + 0.9))
    lo, hi = mx((-3.4, 44.2, -7.15), (-0.2, 45.3, -6.1), s)
    cube(head, lo, hi, "beard", rot=(0, 0, 24 * s), pivot=(s * 0.2, 45.2, -6.6))
    lo, hi = mx((-3.9, 42.0, -7.0), (-2.8, 44.6, -6.0), s)
    cube(head, lo, hi, "beard", rot=(0, 0, 8 * s), pivot=(s * 3.3, 44.6, -6.5))
# short spiky hair: a cap, the back of the head, and a ring of spikes leaning out
cube(head, (-5.5, 51.2, -5.9), (5.5, 53, 4.3), "hair")
for s in (-1, 1):
    cube(head, *mx((-5.8, 48.6, -4.2), (-4.9, 52.2, 3.6), s), "hair")
for x in (-4.2, -2.1, 0, 2.1, 4.2):                                 # the fringe, flicking forward
    cube(head, (x - 0.9, 50.4, -6.4), (x + 0.9, 53.2, -5.2), "hair", rot=(22, 0, -x * 3), pivot=(x, 50.6, -5.8))
cube(head, (-5.6, 43.5, 2.4), (5.6, 52, 4.6), "hair")
spikes = [(-4, -5), (-1.5, -5.5), (1.5, -5.5), (-4.4, -2), (-4.4, 1.5), (4.4, 1.5), (-2.5, 3.5), (0.5, 3.8), (3, 3.5),
          (-1.5, -1.5), (1.2, 0.8), (-1.8, 1.4), (2.5, -2)]
for (x, z) in spikes:
    h = 3.2 + RND.random() * 1.6
    lean_x = max(-28, min(28, -x * 6)) + RND.uniform(-6, 6)
    lean_z = max(-26, min(26, z * 5)) + RND.uniform(-5, 5)
    cube(head, (x - 0.9, 52.4, z - 0.9), (x + 0.9, 52.4 + h, z + 0.9), "hair",
         rot=(round(lean_z, 1), 0, round(lean_x, 1)), pivot=(x, 52.4, z))
# the single flat horn above his left eye, curving up and back in five tapering segments
P = np.array([2.6, 50.0, -5.0])
for i, (ln, w, t, rx) in enumerate(((3.2, 2.8, 1.2, -6), (3.0, 2.4, 1.05, -20), (2.8, 2.0, 0.9, -36),
                                    (2.6, 1.5, 0.75, -54), (2.4, 1.0, 0.6, -72))):
    rz = -10
    cube(head, (P[0] - w / 2, P[1], P[2] - t / 2), (P[0] + w / 2, P[1] + ln + 0.3, P[2] + t / 2), "horn",
         rot=(rx, 0, rz), pivot=tuple(P))
    P = P + rotm(rx, 0, rz) @ np.array([0, ln, 0])

for s, name in ((-1, "right"), (1, "left")):
    arm = bone(name + "_arm", "body", (s * 12, 37, 0))
    for lo, hi in (((-16, 27, -4), (-8.5, 39, 4)), ((-16.6, 29, -4.5), (-7.9, 35, 4.5)), ((-15.5, 38.5, -3.5), (-9, 40, 3.5))):
        cube(arm, *mx(lo, hi, s), "tunic")
    fore = bone(name + "_forearm", name + "_arm", (s * 12, 26, 0))
    cube(fore, *mx((-15.5, 19.5, -3.6), (-8.9, 27.5, 3.6), s), "tunic")
    cube(fore, *mx((-16.1, 17.4, -4.2), (-8.3, 20.2, 4.2), s), "cuff")
    cube(fore, *mx((-15.1, 12.6, -3), (-9.3, 17.6, 3), s), "skin")          # the big fist
    cube(fore, *mx((-15.3, 12.2, -3.5), (-9.1, 14.8, -1.2), s), "skin")     # knuckles
    cube(fore, *mx((-9.6, 14, -2.6), (-8.7, 16.6, -0.6), s), "skin")        # thumb on the inner side
    if s < 0:
        bone("right_item", "right_forearm", (-12, 14.5, -1))
        bone("left_item", "left_forearm", (12, 14.5, -1))   # the second odachi (user, 19 Dec)
    leg = bone(name + "_leg", "root", (s * 5, 18, 0))
    cube(leg, *mx((-9, 9, -4.5), (-1, 18, 4.5), s), "pants")
    cube(leg, *mx((-9.4, 10, -5), (-0.6, 15, 5), s), "pants")                # baggy thigh
    cube(leg, *mx((-9.2, 6.5, -4.8), (-0.8, 10, 4.8), s), "pants")           # bloused over the knee
    shin = bone(name + "_shin", name + "_leg", (s * 5, 7.5, 0))
    cube(shin, *mx((-8.2, 2.5, -3.5), (-1.8, 7, 3.5), s), "wrap")
    cube(shin, *mx((-8.5, 0, -6.5), (-1.5, 2.8, 3.5), s), "shoe")
    cube(shin, *mx((-7.5, 1.0, -8.2), (-2.5, 2.5, -6.4), s), "shoe", rot=(-25, 0, 0), pivot=(s * 5, 1.0, -6.4))


# ------------------------------------------------------------------ paint
def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


def base_fill(px, box, mat, f):
    u, v, w, h = box
    c = PAL[mat]
    for y in range(h):
        for x in range(w):
            k = 1 + RND.uniform(-0.035, 0.035)
            if f not in ("up", "down"):
                if y == h - 1 and h > 2:
                    k *= 0.82                       # a dark bottom edge, the Minecraft way
                elif y == 0 and h > 2:
                    k *= 1.05
            if mat in ("hair", "beard") and (x * 7 + (y // 3) * 3) % 5 == 0:
                k *= 0.88                           # strands
            if mat == "sash" and (x + y) % 4 == 0:
                k *= 0.8                            # the rope twist
            if mat == "pants" and f not in ("up", "down") and (x * 5) % 9 == 0:
                k *= 0.93                           # long folds
            if mat == "wrap" and y % 3 == 0:
                k *= 0.86                           # bandage turns
            if mat == "vest" and (x + 2 * y) % 7 == 0:
                k *= 0.93
            if mat == "horn" and f not in ("up", "down"):
                k *= 0.9 + 0.12 * (1 - y / max(1, h - 1)) + (0.0 if y % 4 else -0.05)
            px[u + x, v + y] = shade(c, k) + (255,)


def paint_face(d, box):
    """The north face of the head, 4 texels per pixel: 40 x 44. Row 0 is y=52, column 0 is x=+5 (his left)."""
    u, v, w, h = box
    R = lambda x0, y0, x1, y1, c: d.rectangle([u + x0, v + y0, u + x1, v + y1], fill=c)
    P = lambda x, y, c: d.point((u + x, v + y), fill=c)
    lid, white, iris, vein, line = (92, 96, 108), (250, 250, 252), (222, 220, 236), (178, 182, 198), (150, 150, 162)
    for cx, inward in ((10, 1), (29, -1)):     # the two Byakugan, big, pupil-less, glaring
        R(cx - 5, 13, cx + 5, 17, white)
        R(cx - 2, 14, cx + 2, 16, iris)
        for x in range(cx - 6, cx + 7):            # heavy lid, dropping toward the nose: the angry look
            drop = max(0, (x - cx) * inward) // 2
            R(x, 11 + drop, x, 12 + drop, lid)
        R(cx - 4, 18, cx + 4, 18, line)
    vein = (140, 146, 170)
    for side in (1, -1):                           # Byakugan veins: thick roots at the eye, branching to the temples
        ex = 4 if side > 0 else 35
        for (dy, ln) in ((-3, 5), (0, 6), (3, 5), (5, 3)):
            for k in range(ln):
                x = ex - side * k
                if 0 <= x < w:
                    P(x, 15 + dy * k // 4 + (dy > 0) * 1 - (dy < 0) * 1, vein)
        R(ex - side * 1 if side > 0 else ex, 10, ex if side > 0 else ex + 1, 12, vein)
    for x in range(17, 23):                       # the frown crease between the brows
        pass
    R(19, 10, 19, 14, line); R(20, 11, 20, 14, line)
    for sx, dx in ((14, -1), (25, 1)):            # nasolabial folds down to the moustache
        for k in range(8):
            P(sx + dx * (k // 3), 24 + k, line)
    R(15, 34, 24, 34, (120, 96, 100))             # the grim mouth, corners down
    P(14, 35, (120, 96, 100)); P(25, 35, (120, 96, 100))
    R(13, 36, 26, 36, shade(PAL["skin"], 0.9))


def paint_brow(d, box):
    u, v, w, h = box                              # 42 x 6 texels: thick angry brows, inner ends dropped
    br = (130, 138, 156)
    for x in range(w):
        mid = w / 2
        dist = abs(x - mid)
        if dist < 2:
            continue
        top = int(1 + (mid - dist) / mid * 3)      # inner end lower
        d.line([(u + x, v + max(0, top - 1)), (u + x, v + min(h - 1, top + 2))], fill=br)


def paint_nose(d, box):
    u, v, w, h = box
    d.line([(u + w - 2, v + 2), (u + w - 2, v + h - 3)], fill=shade(PAL["skin"], 0.86))
    d.line([(u + 1, v + h - 2), (u + w - 2, v + h - 2)], fill=shade(PAL["skin"], 0.8))


def build():
    img = Image.new("RGBA", (ATLAS, ATLAS), (0, 0, 0, 0))
    px = img.load()
    for mat, f, box, tag in paint:
        base_fill(px, box, mat, f)
    d = ImageDraw.Draw(img)
    for mat, f, box, tag in paint:
        if tag == "face":
            paint_face(d, box)
        elif tag == "brow":
            paint_brow(d, box)
        elif tag == "nose":
            paint_nose(d, box)
    return img


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    tex = build()
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.kinshiki_cubes", "texture_width": ATLAS, "texture_height": ATLAS,
                        "visible_bounds_width": 5, "visible_bounds_height": 5, "visible_bounds_offset": [0, 1.5, 0]},
        "bones": bones}]}
    json.dump(geo, open(os.path.join(OUT, "kinshiki_cubes.geo.json"), "w"), indent=1)
    tex.save(os.path.join(OUT, "kinshiki_cubes.png"))
    g = geo["minecraft:geometry"][0]
    zpreview.sheet(g, tex, 9).save(os.path.join(OUT, "sheet.png"))
    sc = 26
    faces = []
    for yaw in (0, 30, 90):
        im = zpreview.render(g, tex, yaw, sc, (int(sc * 22), int(sc * 64)))
        base = im.height - 20
        faces.append(im.crop((0, int(base - 59 * sc), im.width, int(base - 36 * sc))))
    fw = Image.new("RGB", (sum(f.width for f in faces), faces[0].height))
    x = 0
    for f in faces:
        fw.paste(f, (x, 0)); x += f.width
    fw.save(os.path.join(OUT, "face.png"))
    if "--install" in sys.argv:   # into the game (approved by the user, 18 Dec 2026): the Kinshiki form's model
        res = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "naruto_shinobi_nations")
        g["description"]["identifier"] = "geometry.kinshiki_form"
        json.dump(geo, open(os.path.join(res, "geo", "entity", "kinshiki_form.geo.json"), "w"), separators=(",", ":"))
        tex.save(os.path.join(res, "textures", "entity", "kinshiki_form.png"))
        print("installed")
    n = sum(len(b["cubes"]) for b in bones)
    print("cubes", n, "atlas rows used", cur[1] + cur[2])
