"""Kinshiki's chakra shield (user, 19 Dec 2026: "the spear is shield and spear; Alt + right click throws it, pressed again
it flies back to the hand cutting everyone on the way"). Remade the same day ("the shield looks silly; make the throw and
return look good"): a domed disc in his weapons' style, raised in five terraces so it reads round from every side; six
chakra veins curling out from a glowing boss; a dark rim lip; six hooked thorns curving round the edge like his trident's
prongs. Both faces the same, so it looks right whichever way the hand turns it. Models only, no particles.

  geo/item/kinshiki_shield          held in the left hand with the trident (client/KinshikiFormRenderer, first person too)
  geo/entity/kinshiki_shield_thrown the same disc lying flat, spinning fast and wobbling like a thrown discus

python make_kinshiki_shield.py   (writes into src/main/resources; a preview sheet into preview/kinshiki_shield.png)"""
import json, math, os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "naruto_shinobi_nations")
T = 512          # texture size
FACE = 384       # the painted face, top left
R = 10.0         # disc radius in model pixels
ROW = 0.8        # slab height: the round outline in steps this fine
BASE = 0.7       # half the thickness of the disc at its rim
TERRACES = [(R * f, 0.55) for f in (0.84, 0.68, 0.52, 0.36, 0.2)]   # (radius, extra thickness per side)
EDGE, DARK, THORN, BOSS = (FACE, 0), (FACE + 64, 0), (FACE, 64), (FACE + 64, 64)   # flat-colour swatches, 64 px each

PINK, HOT, DEEP, PALE, CORE = (255, 96, 178), (255, 60, 150), (128, 14, 78), (255, 214, 236), (255, 248, 252)


def write(rel, data):
    path = os.path.join(RES, *rel.split("/"))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(data, open(path, "w", encoding="utf-8"), separators=(",", ":"))


def swatch(at):
    f = {"uv": [at[0] + 8, at[1] + 8], "uv_size": [48, 48]}
    return {k: dict(f) for k in ("north", "south", "east", "west", "up", "down")}


def texture():
    im = Image.new("RGBA", (T, T), (0, 0, 0, 0))
    y, x = np.mgrid[0:FACE, 0:FACE]
    dx, dy = (x - FACE / 2 + 0.5) / (FACE / 2), (y - FACE / 2 + 0.5) / (FACE / 2)
    r, th = np.hypot(dx, dy), np.arctan2(dy, dx)
    # the body: pale at the boss, hot pink through the middle, deep magenta at the rim
    t = np.clip(r, 0, 1)
    col = np.zeros((FACE, FACE, 3))
    for i in range(3):
        mid = np.interp(t, [0, 0.18, 0.55, 0.86, 1.0], [CORE[i], PALE[i], PINK[i], HOT[i], DEEP[i]])
        col[..., i] = mid
    # six veins curling outward (a chakra swirl): dark magenta cores with a pale glow along their leading side
    vein = np.zeros_like(r)
    glow = np.zeros_like(r)
    for k in range(6):
        phase = th - (k * math.tau / 6 + 2.1 * r)
        d = np.abs(np.angle(np.exp(1j * phase))) * np.maximum(r, 0.05)   # distance across the vein, in disc radii
        width = 0.05 * (1 - 0.55 * r)
        on = (r > 0.2) & (r < 0.9)
        vein = np.maximum(vein, np.where(on, np.clip(1 - d / width, 0, 1), 0))
        lead = np.angle(np.exp(1j * phase)) > 0
        glow = np.maximum(glow, np.where(on & lead, np.clip(1 - d / (width * 2.6), 0, 1) * 0.7, 0))
    for i in range(3):
        col[..., i] = col[..., i] * (1 - glow) + PALE[i] * glow
        col[..., i] = col[..., i] * (1 - vein) + DEEP[i] * 0.8 * vein
    # ripples between the veins and a bright ring just inside the rim
    ripple = (0.5 + 0.5 * np.cos(r * math.pi * 16)) * np.clip((r - 0.25) * 3, 0, 1) * 0.12
    ring = np.clip(1 - np.abs(r - 0.9) / 0.018, 0, 1)
    for i in range(3):
        col[..., i] = col[..., i] * (1 - ripple) + CORE[i] * ripple
        col[..., i] = col[..., i] * (1 - ring) + CORE[i] * ring
    alpha = np.where(r <= 1.03, 255, 0)
    face = np.dstack([col, alpha]).clip(0, 255).astype(np.uint8)
    im.paste(Image.fromarray(face, "RGBA").filter(ImageFilter.SMOOTH), (0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle([EDGE[0], EDGE[1], EDGE[0] + 63, EDGE[1] + 63], fill=(232, 82, 160, 255))   # terrace edges: the relief lines
    d.rectangle([DARK[0], DARK[1], DARK[0] + 63, DARK[1] + 63], fill=DEEP + (255,))       # the rim lip
    for yy in range(64):   # thorns: deep at the root, pale at the point
        k = yy / 63
        c = tuple(int(PALE[i] * (1 - k) + HOT[i] * k) for i in range(3))
        d.line([(THORN[0], THORN[1] + yy), (THORN[0] + 63, THORN[1] + yy)], fill=c + (255,))
    d.rectangle([BOSS[0], BOSS[1], BOSS[0] + 63, BOSS[1] + 63], fill=(255, 196, 228, 255))
    return im


def face_uv(x0, x1, y0, y1):
    """The painted face mapped flat across the disc: the same picture on every terrace, so the relief shows on it."""
    s = FACE / (2 * R)
    return {"uv": [round(FACE / 2 + x0 * s, 3), round(FACE / 2 - y1 * s, 3)], "uv_size": [round((x1 - x0) * s, 3), round((y1 - y0) * s, 3)]}


def slabs(radius, z0, z1, side):
    """A round plate from z0 to z1, as horizontal slabs: the painted face on north/south, the side swatch round it."""
    out = []
    n = max(2, int(round(2 * radius / ROW)))
    h = 2 * radius / n
    for i in range(n):
        y0 = -radius + i * h
        mid = y0 + h / 2
        hw = math.sqrt(max(radius * radius - mid * mid, (0.35 * radius) ** 2 * 0.1))
        uv = swatch(side)
        uv["north"] = face_uv(-hw, hw, y0, y0 + h)
        uv["south"] = face_uv(-hw, hw, y0, y0 + h)
        out.append({"origin": [round(-hw, 3), round(y0, 3), round(z0, 3)], "size": [round(2 * hw, 3), round(h, 3), round(z1 - z0, 3)], "uv": uv})
    return out


def hook(angle, start):
    """One thorn curving round the rim: three tapering segments, each turned 22 degrees further along the edge."""
    out = []
    p = np.array([math.cos(math.radians(angle)), math.sin(math.radians(angle))]) * start
    phi = angle
    for w, length, depth in ((2.2, 2.0, 1.5), (1.5, 1.8, 1.1), (0.8, 1.6, 0.7)):
        u = np.array([math.cos(math.radians(phi)), math.sin(math.radians(phi))])
        c = p + u * length / 2
        out.append({"origin": [round(c[0] - w / 2, 3), round(c[1] - length / 2, 3), round(-depth / 2, 3)],
                    "size": [w, length, depth], "pivot": [round(c[0], 3), round(c[1], 3), 0],
                    "rotation": [0, 0, round(phi - 90, 3)], "uv": swatch(THORN)})
        p = p + u * length * 0.92
        phi += 22
    return out


def cubes():
    out = slabs(R, -BASE, BASE, DARK)                                   # the disc, its rim lip dark
    z = BASE
    for radius, extra in TERRACES:                                      # the dome, the same on both faces
        out += slabs(radius, z, z + extra, EDGE)
        out += slabs(radius, -z - extra, -z, EDGE)
        z += extra
    for k, size in enumerate((2.6, 1.9)):                               # the boss: two turned squares, an eight-point star
        for rot in (0, 45):
            for sgn in (1, -1):
                z0 = z if sgn > 0 else -z - 0.8
                out.append({"origin": [-size / 2, -size / 2, round(z0 + (0.8 * k if sgn > 0 else -0.8 * k), 3)], "size": [size, size, 0.8],
                            "pivot": [0, 0, 0], "rotation": [0, 0, rot], "uv": swatch(BOSS)})
    for j in range(6):
        out += hook(j * 60 + 15, R - 0.9)
    return out


def geo(name, bones):
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry." + name, "texture_width": T, "texture_height": T,
                        "visible_bounds_width": 4, "visible_bounds_height": 4, "visible_bounds_offset": [0, 0.5, 0]},
        "bones": bones}]}


def main():
    tex = texture()
    tex.save(os.path.join(RES, "textures", "item", "kinshiki_shield.png"))
    tex.save(os.path.join(RES, "textures", "entity", "kinshiki_shield_thrown.png"))
    cs = cubes()
    write("geo/item/kinshiki_shield.geo.json", geo("kinshiki_shield", [{"name": "shield", "pivot": [0, 0, 0], "cubes": cs}]))
    write("animations/item/kinshiki_shield.animation.json", {"format_version": "1.8.0", "animations": {
        "animation.kinshiki_shield.idle": {"loop": True, "animation_length": 3.0, "bones": {
            "shield": {"rotation": {"0": [0, 0, 0], "3.0": [0, 0, -30]},
                       "scale": {"0": [1, 1, 1], "1.5": [1.03, 1.03, 1.03], "3.0": [1, 1, 1]}}}}}})
    display = {   # the grip at the centre of the back; held face out on the forearm
        "thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [0, 2.0, 1.0], "scale": [0.9, 0.9, 0.9]},
        "thirdperson_lefthand": {"rotation": [0, 90, 0], "translation": [0, 2.0, 1.0], "scale": [0.9, 0.9, 0.9]},
        "firstperson_righthand": {"rotation": [0, 100, 0], "translation": [-2, 1.0, 0], "scale": [0.55, 0.55, 0.55]},
        "firstperson_lefthand": {"rotation": [0, 80, 0], "translation": [-2, 1.0, 0], "scale": [0.55, 0.55, 0.55]},
        "gui": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.7, 0.7, 0.7]},
        "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
        "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.7, 0.7, 0.7]},
    }
    with open(os.path.join(RES, "models", "item", "kinshiki_shield.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "builtin/entity", "gui_light": "front", "display": display}, f, indent=1)

    # thrown: flat, spinning a turn every 0.2 s, the spin axis wobbling round like a discus in the air
    write("geo/entity/kinshiki_shield_thrown.geo.json", geo("kinshiki_shield_thrown", [
        {"name": "root", "pivot": [0, 0, 0]},
        {"name": "wobble", "parent": "root", "pivot": [0, 0, 0]},
        {"name": "spin", "parent": "wobble", "pivot": [0, 0, 0]},
        {"name": "flat", "parent": "spin", "pivot": [0, 0, 0], "rotation": [90, 0, 0], "cubes": cs}]))
    wob = {"%.2f" % (i * 0.1): [round(9 * math.cos(i * math.tau / 8), 2), 0, round(9 * math.sin(i * math.tau / 8), 2)] for i in range(9)}
    write("animations/entity/kinshiki_shield_thrown.animation.json", {"format_version": "1.8.0", "animations": {
        "animation.kinshiki_shield_thrown.active": {"loop": True, "animation_length": 0.8, "bones": {
            "wobble": {"rotation": wob},
            "spin": {"rotation": {"%.2f" % (i * 0.05): [0, -90 * i, 0] for i in range(17)}}}}}})
    print("shield", len(cs), "cubes")
    return cs, tex


if __name__ == "__main__":
    import sys
    sys.path.insert(0, HERE)
    cs, tex = main()
    import zpreview
    g = json.load(open(os.path.join(RES, "geo", "item", "kinshiki_shield.geo.json")))["minecraft:geometry"][0]
    os.makedirs(os.path.join(HERE, "preview"), exist_ok=True)
    zpreview.sheet(g, tex, 9, (0, 90, 35, 180)).save(os.path.join(HERE, "preview", "kinshiki_shield.png"))
