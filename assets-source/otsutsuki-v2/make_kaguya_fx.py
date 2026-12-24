"""Kaguya's effect models (OTSUTSUKI_TASARIM_V2.md 2.1), JutsuModelEntity kinds:
- kaguya_bone: one thin bone-white spike of the All-Killing Ash Bones, 1 block long, point along +y (the "active"
  animation lays it along the flight, as kinshiki_trident_thrown does).
- kaguya_dust: only the flake texture; the ash itself is drawn in code (JutsuModelRenderer.ash).
Also kaguya_portal, kaguya_hair(+_wrap) and the 128 px item icons.

python make_kaguya_fx.py  -> writes into src/main/resources (geo/entity, textures/entity, animations/entity, textures/item)."""
import json, math, os, random
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "naruto_shinobi_nations")
T = 128   # texture size of both models
R = random.Random(7)


def geo(name, bones):
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry." + name, "texture_width": T, "texture_height": T,
                        "visible_bounds_width": 4, "visible_bounds_height": 4, "visible_bounds_offset": [0, 1, 0]},
        "bones": bones}]}


def cube(lo, hi, u, v):
    s = [round(hi[i] - lo[i], 3) for i in range(3)]
    return {"origin": [round(x, 3) for x in lo], "size": s, "uv": [u, v]}


def norm(o):
    """Keyframe times as one spelling each ("0" and "0.0" are the same key to GeckoLib, which refuses the pair)."""
    if isinstance(o, dict):
        out = {}
        for k, v in o.items():
            try:
                k = format(float(k), "g")
            except ValueError:
                pass
            out[k] = norm(v)
        return out
    return o


def write(name, g, tex, anim):
    anim = norm(anim)
    json.dump(g, open(os.path.join(RES, "geo", "entity", name + ".geo.json"), "w"), indent=1)
    tex.save(os.path.join(RES, "textures", "entity", name + ".png"))
    json.dump({"format_version": "1.8.0", "animations": anim}, open(os.path.join(RES, "animations", "entity", name + ".animation.json"), "w"), indent=1)


def bone_model():
    # box UV: every cube reads the same 16x16 bone-white patch at (0,0); the patch carries the grain
    tex = Image.new("RGBA", (T, T), (0, 0, 0, 0))
    px = tex.load()
    for y in range(32):
        for x in range(32):
            g = 1.0 - 0.05 * (math.sin(y * 1.3 + x * 0.2) > 0.6) - R.uniform(0, 0.03)
            px[x, y] = tuple(int(c * g) for c in (237, 230, 214)) + (255,)
    # a slightly irregular shaft, knuckles, a sharp point (px, along +y)
    segs = [(-8.0, -6.5, 0.85), (-6.5, -2.0, 0.6), (-2.0, -1.2, 0.8), (-1.2, 3.5, 0.55), (3.5, 4.2, 0.7), (4.2, 6.0, 0.45),
            (6.0, 7.2, 0.3), (7.2, 8.2, 0.14)]
    cubes = [cube((-w / 2, a, -w / 2), (w / 2, b, w / 2), 0, 0) for a, b, w in segs]
    g = geo("kaguya_bone", [{"name": "root", "pivot": [0, 0, 0]}, {"name": "fx", "parent": "root", "pivot": [0, 0, 0], "cubes": cubes}])
    anim = {"animation.kaguya_bone.active": {"loop": True, "animation_length": 1.0,
                                             "bones": {"fx": {"rotation": {"0": [90, 0, 0], "1.0": [90, 0, 0]}}}}}
    write("kaguya_bone", g, tex, anim)


def ash_texture():
    """16 ragged ash flakes (4 x 4, white: tinted black, grey or white when drawn). JutsuModelRenderer.ash draws hundreds of
    them (kaguya_dust): the shape of the one struck, in ash, coming apart from the top and rising (user, 20 Dec 2026)."""
    im = Image.new("RGBA", (T, T), (255, 255, 255, 0))
    px = im.load()
    for cell in range(16):
        cx, cy = cell % 4 * 32 + 16, cell // 4 * 32 + 16
        ph = [R.uniform(0, 6.28) for _ in range(3)]
        for y in range(32):
            for x in range(32):
                dx, dy = x - 15.5, y - 15.5
                a = math.atan2(dy, dx)
                r = 10.5 + 2.4 * math.sin(2 * a + ph[0]) + 1.8 * math.sin(5 * a + ph[1]) + 1.0 * math.sin(9 * a + ph[2])
                if math.hypot(dx, dy) < r:
                    k = int(255 * (0.78 + 0.22 * R.random()))
                    px[cx - 16 + x, cy - 16 + y] = (k, k, k, 255)
    im.save(os.path.join(RES, "textures", "entity", "kaguya_dust.png"))


def icons():
    S = 128
    # the form: the Rinne-Sharingan on pale lavender
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.ellipse([6, 22, 122, 106], fill=(236, 232, 244, 255), outline=(94, 75, 126, 255), width=5)
    d.ellipse([34, 34, 94, 94], fill=(206, 40, 56, 255), outline=(70, 20, 34, 255), width=3)
    for r in (22, 14):
        d.ellipse([64 - r, 64 - r, 64 + r, 64 + r], outline=(110, 16, 32, 255), width=2)
    d.ellipse([58, 58, 70, 70], fill=(24, 6, 12, 255))
    for k in range(9):
        a = k * 2 * math.pi / 9
        for rr in (18, 26):
            x, y = 64 + rr * math.cos(a), 64 + rr * math.sin(a)
            d.ellipse([x - 2.5, y - 2.5, x + 2.5, y + 2.5], fill=(24, 6, 12, 255))
    # kaguya_form.png is now the user's own Rinne-Sharingan picture (rinne_sharingan_user.png, 19 Dec), not drawn here
    # the ash bones: three thin spikes in a fan
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    for ang in (-28, 0, 28):
        a = math.radians(ang - 45)
        bx, by = 26, 102
        tx, ty = bx + 96 * math.cos(a) * 0.95, by + 96 * math.sin(a) * 0.95
        d.line([bx, by, tx, ty], fill=(70, 60, 48, 255), width=9)
        d.line([bx, by, tx, ty], fill=(237, 230, 214, 255), width=5)
        d.polygon([(tx, ty), (tx - 10 * math.cos(a) - 4 * math.sin(a), ty - 10 * math.sin(a) + 4 * math.cos(a)),
                   (tx - 10 * math.cos(a) + 4 * math.sin(a), ty - 10 * math.sin(a) - 4 * math.cos(a))], fill=(250, 246, 236, 255))
    im.save(os.path.join(RES, "textures", "item", "kaguya_ash_bones.png"))


def portal_model():
    """Dimension Gate (user, 19 Dec: "an oval mirror, not a full circle"): one upright oval plane 1.6 x 2.75 blocks, its
    face painted in a 256 px texture (dark space, star specks, a bright lavender rim fading into a soft glow), and in
    front of it a round swirl layer that turns slowly; its bone is stretched into the oval's shape. Bottom edge at y 0."""
    import numpy as np
    S = 256
    W, H = 26.0, 44.0                       # the oval in model px (16 = 1 block)
    yy, xx = np.mgrid[0:220, 0:128].astype(float)
    a, b = 58.0, 99.0                       # half axes in texture px, room left for the glow
    dx, dy = (xx - 63.5) / a, (yy - 109.5) / b
    r = np.sqrt(dx * dx + dy * dy)
    th = np.arctan2(dy, dx)
    rng = np.random.default_rng(3)
    face = np.zeros((220, 128, 4))
    arms = 0.5 + 0.5 * np.sin(5 * th + 11 * r)
    deep = np.stack([10 + 60 * r ** 2 + 34 * arms * r, 4 + 24 * r ** 2 + 14 * arms * r, 24 + 110 * r ** 2 + 60 * arms * r], -1)
    stars = (rng.random((220, 128)) > 0.992) & (r < 0.8)
    deep[stars] = [235, 225, 255]
    inner = r < 0.86
    face[inner, :3] = deep[inner]
    face[inner, 3] = 225 + 30 * r[inner]
    rim = (r >= 0.86) & (r < 1.0)
    k = 1 - np.abs(r[rim] - 0.93) / 0.07          # brightest on the rim line
    face[rim, :3] = np.stack([150 + 95 * k, 110 + 115 * k, 220 + 35 * k], -1)
    face[rim, 3] = 255
    glow = (r >= 1.0) & (r < 1.1)
    f = 1 - (r[glow] - 1.0) / 0.1
    face[glow, :3] = [175, 125, 245]
    face[glow, 3] = 170 * f ** 2
    yy, xx = np.mgrid[0:128, 0:128].astype(float)
    dx, dy = (xx - 63.5) / 62, (yy - 63.5) / 62
    r2 = np.sqrt(dx * dx + dy * dy)
    t2 = np.arctan2(dy, dx)
    sw = np.zeros((128, 128, 4))
    m = r2 < 1
    sw[m, :3] = [200, 165, 255]
    sw[m, 3] = 150 * np.maximum(0, np.sin(3 * t2[m] + 9 * r2[m])) ** 3 * (1 - r2[m]) * np.minimum(1, r2[m] * 4)
    tex = np.zeros((S, S, 4))
    tex[0:220, 0:128] = face
    tex[0:128, 128:256] = sw
    img = Image.fromarray(np.clip(tex, 0, 255).astype("uint8"), "RGBA")
    none = {"uv": [250, 250], "uv_size": [1, 1]}             # a clear pixel for the paper-thin sides

    def plane(lo, hi, u, v, w, h):
        face_uv = {"uv": [u, v], "uv_size": [w, h]}
        return {"origin": lo, "size": [hi[i] - lo[i] for i in range(3)],
                "uv": {"north": face_uv, "south": face_uv, "east": none, "west": none, "up": none, "down": none}}
    gw, gh = W * 128 / 116, H * 220 / 198               # the plane is the texture's box, glow included
    bones = [{"name": "root", "pivot": [0, 0, 0]},
             {"name": "fx", "parent": "root", "pivot": [0, H / 2, 0],
              "cubes": [plane([-gw / 2, H / 2 - gh / 2, -0.05], [gw / 2, H / 2 + gh / 2, 0.05], 0, 0, 128, 220)]},
             {"name": "oval", "parent": "fx", "pivot": [0, H / 2, 0]},
             {"name": "swirl", "parent": "oval", "pivot": [0, H / 2, 0],
              "cubes": [plane([-11, H / 2 - 11, -0.35], [11, H / 2 + 11, -0.25], 128, 0, 128, 128)]}]
    g = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.kaguya_portal", "texture_width": S, "texture_height": S,
                        "visible_bounds_width": 4, "visible_bounds_height": 4, "visible_bounds_offset": [0, 1.5, 0]},
        "bones": bones}]}
    anim = {"animation.kaguya_portal.active": {"loop": True, "animation_length": 4.0, "bones": {
        "fx": {"scale": {"0": [1, 1, 1], "4.0": [1, 1, 1]}},
        "oval": {"scale": {"0": [1, 1.7, 1], "4.0": [1, 1.7, 1]}},
        "swirl": {"rotation": {"0": [0, 0, 0], "2.0": [0, 0, -180], "4.0": [0, 0, -360]}}}}}
    write("kaguya_portal", g, img, anim)
    img.resize((512, 512), Image.NEAREST).save(os.path.join(HERE, "preview", "portal_texture_preview.png"))


def hair_models():
    """Saç Bağı: kaguya_hair, one block of a living white lock (laid along the flight like the bone, swaying);
    kaguya_hair_wrap, coils of the same hair round one the size of a player, tightening on."""
    tex = Image.new("RGBA", (T, T), (0, 0, 0, 0))
    px = tex.load()
    for y in range(T):
        for x in range(T):
            k = 0.86 + 0.1 * math.sin(x * 1.7) + R.uniform(-0.03, 0.03)
            px[x, y] = tuple(int(min(255, c * k)) for c in (241, 237, 245)) + (255,)
    lock = []
    for i in range(8):                  # a lock of three strands, twisting a little along its length
        y0 = -8 + i * 2
        for s_ in range(3):
            a = i * 0.5 + s_ * 2.1
            x, z = 0.45 * math.cos(a), 0.45 * math.sin(a)
            lock.append(cube((x - 0.4, y0, z - 0.4), (x + 0.4, y0 + 2.1, z + 0.4), 0, 0))
    g = geo("kaguya_hair", [{"name": "root", "pivot": [0, 0, 0]}, {"name": "fx", "parent": "root", "pivot": [0, 0, 0], "cubes": lock}])
    anim = {"animation.kaguya_hair.active": {"loop": True, "animation_length": 0.8, "bones": {"fx": {
        "rotation": {"0": [90, 0, -6], "0.4": [90, 0, 6], "0.8": [90, 0, -6]},
        "scale": {"0": [0.2, 0.2, 0.2], "0.1": [1, 1, 1]}}}}}
    write("kaguya_hair", g, tex, anim)
    bones = [{"name": "root", "pivot": [0, 0, 0]}]
    coils = {}
    for c_ in range(5):                 # five coils, from the knees to the chest
        y = 6 + c_ * 4.6
        cubes = []
        for k in range(16):
            a = k * 2 * math.pi / 16 + c_ * 0.4
            x, z = 6.2 * math.cos(a), 6.2 * math.sin(a)
            cubes.append(cube((x - 1.3, y - 0.8 + 0.35 * math.sin(a * 2), z - 1.3), (x + 1.3, y + 0.8 + 0.35 * math.sin(a * 2), z + 1.3), 0, 0))
        name = "coil%d" % c_
        bones.append({"name": name, "parent": "root", "pivot": [0, y, 0], "cubes": cubes})
        ph = round(c_ * 0.12, 2)        # wound tight and breathing a little while it holds (the lock reaches them first)
        coils[name] = {"scale": {"0": [0.84, 1, 0.84], str(round(0.3 + ph, 2)): [0.92, 1, 0.92], "1.2": [0.84, 1, 0.84]},
                       "rotation": {"0": [0, c_ * 22, 0], "0.6": [0, c_ * 22 + 12, 0], "1.2": [0, c_ * 22, 0]}}
    write("kaguya_hair_wrap", geo("kaguya_hair_wrap", bones), tex, {"animation.kaguya_hair_wrap.active": {"loop": True, "animation_length": 1.2, "bones": coils}})


def more_icons():
    S = 128
    user = Image.open(os.path.join(HERE, "rinne_sharingan_user.png")).convert("RGBA")
    # the seal: a pale stone disc with small horns, the eye carved in the middle
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    for hx in (34, 94):
        d.polygon([(hx - 7, 30), (hx + 7, 30), (hx + (6 if hx > 64 else -6), 4)], fill=(222, 214, 200, 255), outline=(120, 110, 96, 255))
    d.ellipse([6, 14, 122, 124], fill=(214, 206, 222, 255), outline=(90, 78, 110, 255), width=4)
    d.ellipse([16, 24, 112, 114], outline=(160, 150, 176, 255), width=3)
    im.alpha_composite(user.resize((74, 74), Image.LANCZOS), (27, 32))
    im.save(os.path.join(RES, "textures", "item", "kaguya_dimension_seal.png"))
    # the portal: a dark swirl in a lavender ring
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.ellipse([8, 8, 120, 120], fill=(26, 12, 40, 255), outline=(196, 170, 232, 255), width=8)
    for k in range(120):
        a = k * 0.16
        r = 4 + k * 0.42
        x, y = 64 + r * math.cos(a), 64 + r * math.sin(a)
        d.ellipse([x - 2.5, y - 2.5, x + 2.5, y + 2.5], fill=(140, 96, 196, 255))
    im.save(os.path.join(RES, "textures", "item", "otsutsuki_portal.png"))
    # the hair: three white locks curling to the right
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    for j, off in enumerate((-18, 0, 18)):
        pts = [(16 + t * 1.5, 64 + off + 16 * math.sin(t * 0.09 + j)) for t in range(0, 72)]
        d.line(pts, fill=(110, 100, 130, 255), width=11, joint="curve")
        d.line(pts, fill=(244, 240, 248, 255), width=7, joint="curve")
    im.save(os.path.join(RES, "textures", "item", "kaguya_hair_bind.png"))


if __name__ == "__main__":
    bone_model()
    ash_texture()
    portal_model()
    hair_models()
    more_icons()
    print("kaguya fx written")
