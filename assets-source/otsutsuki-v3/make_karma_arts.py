"""The Karma's own arts of Kinshiki and Kaguya: his weapons as fliers, the axe that reaps, breaking glass, her chakra fists, four icons.
python make_karma_arts.py   writes straight into the game's resources."""
import json, math, os, sys
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, os.path.join(HERE, "..", "nations"))
from turk_game import RES, cut, icon  # noqa: E402
P = lambda *a: os.path.join(RES, *a)
read = lambda *a: json.load(open(P(*a), encoding="utf-8"))
def write(o, *a): json.dump(o, open(P(*a), "w", encoding="utf-8"), separators=(",", ":"))


def put(kind, bones, size, tex, anim, length, loop=True, wide=8):
    write({"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": "geometry." + kind, "texture_width": size[0], "texture_height": size[1], "visible_bounds_width": wide, "visible_bounds_height": wide, "visible_bounds_offset": [0, 1, 0]}, "bones": bones}]}, "geo/entity", kind + ".geo.json")
    write({"format_version": "1.8.0", "animations": {"animation.%s.active" % kind: {"loop": loop, "animation_length": length, "bones": anim}}}, "animations/entity", kind + ".animation.json"); tex.save(P("textures/entity", kind + ".png"), optimize=True)


spin = lambda axis, L: {"rotation": {"0.0": [0, 0, 0], str(L): [360 if i == axis else 0 for i in range(3)]}}
# GeckoLib adds a clip's turn to the bone's own: the lying-down 90 degrees stand in the bone, the clip only rolls.
for w in ("axe", "odachi", "kanabo"):
    g = read("geo/item", "kinshiki_%s.geo.json" % w)["minecraft:geometry"][0]; d = g["description"]; tex = Image.open(P("textures/item", "kinshiki_%s.png" % w)); cubes = next(b for b in g["bones"] if b["name"] == "weapon")["cubes"]; size = (d["texture_width"], d["texture_height"])
    lay = [{"name": "root", "pivot": [0, 0, 0]}, {"name": "roll", "parent": "root", "pivot": [0, 0, 0]}, {"name": "fx", "parent": "roll", "pivot": [0, 0, 0], "rotation": [90, 0, 0], "cubes": cubes}]
    put("kinshiki_%s_thrown" % w, lay, size, tex, {"roll": spin(2, .5)}, .5)
    if w == "axe":   # flat, wheeling about its middle
        put("kinshiki_axe_reap", [{"name": "root", "pivot": [0, 0, 0]}, {"name": "roll", "parent": "root", "pivot": [0, 0, -12]}, lay[2] | {"rotation": [90, 0, 0]}], size, tex, {"roll": spin(1, .3)}, .3)
stuck = read("animations/entity", "kinshiki_trident_stuck.animation.json"); r = stuck["animations"]["animation.kinshiki_trident_stuck.active"]["bones"]["fx"]["rotation"]
for k, v in r.items():
    q = v["vector"] if isinstance(v, dict) else v
    if any(abs(x["vector"][0] if isinstance(x, dict) else x[0]) > 40 for x in r.values()): q[0] -= 90
write(stuck, "animations/entity", "kinshiki_trident_stuck.animation.json")
t = read("animations/entity", "kinshiki_trident_thrown.animation.json"); t["animations"]["animation.kinshiki_trident_thrown.active"]["bones"]["fx"]["rotation"] = {"0.0": [0, 0, 0], "0.4": [0, 0, 360]}; write(t, "animations/entity", "kinshiki_trident_thrown.animation.json")

# breaking glass: shards of his crimson chakra thrown outward, turning, gone
rg = np.random.default_rng(5); n = 128; y, x = np.mgrid[0:n, 0:n] / n; k = np.clip(np.exp(-((x + y - .8) / .16) ** 2) + .6 * np.exp(-((x + y - 1.25) / .05) ** 2), 0, 1)[..., None]; c = np.array([255, 30, 140]) * (1 - k) + np.array([255, 226, 242]) * k; edge = (x < .05) | (y < .05) | (x > .95) | (y > .95); c[edge] = (255, 244, 246); glass = Image.fromarray(np.dstack([c, np.where(edge, 255, 200)]).astype(np.uint8), "RGBA")
bones, anim = [{"name": "root", "pivot": [0, 0, 0]}], {}
for i in range(26):
    d = rg.normal(size=3); d /= np.linalg.norm(d); d[1] = abs(d[1]) * .9; s = rg.uniform(1.6, 5, 2); b = "s%d" % i; bones.append({"name": b, "parent": "root", "pivot": [0, 4, 0], "cubes": [{"origin": [-s[0] / 2, 4 - s[1] / 2, -.2], "size": [round(s[0], 2), round(s[1], 2), .4], "pivot": [0, 4, 0], "rotation": rg.uniform(-60, 60, 3).round(1).tolist(), "uv": {f: {"uv": [0, 0], "uv_size": [128, 128]} for f in ("north", "south", "east", "west", "up", "down")}}]})
    f = d * rg.uniform(12, 26); anim[b] = {"position": {"0.0": (d * 2).round(2).tolist(), "0.25": (f * .75).round(2).tolist(), "0.75": (f + [0, -7, 0]).round(2).tolist()}, "rotation": {"0.0": [0, 0, 0], "0.75": rg.uniform(-420, 420, 3).round().tolist()}, "scale": {"0.0": [1, 1, 1], "0.3": [1, 1, 1], "0.75": [.02, .02, .02]}}
put("kinshiki_shatter", bones, (n, n), glass, anim, .75, "hold_on_last_frame", 6)

# Kaguya's fists: the titan's fist in pale violet chakra
g = read("geo/entity", "ots_fist.geo.json")["minecraft:geometry"][0]; g["bones"][1]["cubes"] = [c for c in g["bones"][1]["cubes"] if c["size"][2] < 17]; a = np.asarray(Image.open(P("textures/entity", "ots_fist.png")).convert("RGBA"), float); L = a[..., :3] @ [.3, .59, .11]; lo, hi = np.percentile(L[a[..., 3] > 0], (2, 98)); k = np.clip((L - lo) / (hi - lo), 0, 1); stops = np.array([[70, 48, 128], [146, 118, 214], [216, 200, 250], [255, 252, 255]], float)
rgb = np.stack([np.interp(k, [0, .35, .7, 1], stops[:, i]) for i in range(3)], -1); put("ots_vacuumfist", g["bones"], (g["description"]["texture_width"], g["description"]["texture_height"]), Image.fromarray(np.dstack([rgb, np.where(a[..., 3] > 0, 235, 0)]).astype(np.uint8), "RGBA"), {}, 1.0)


def view(kind, yaw, pitch, turn=0):
    yaw, pitch = (0, 85) if kind.endswith("_thrown") else (yaw, pitch); q = read("geo/entity", kind + ".geo.json")["minecraft:geometry"][0]; im = cut(q["bones"], Image.open(P("textures/entity", kind + ".png")).convert("RGBA"), yaw, pitch); im = im.crop(im.getbbox()); return im.rotate(turn, expand=True)
s = view("kinshiki_trident_thrown", 0, 0, 135); w = [view("kinshiki_%s_thrown" % q, 90, 0, 0) for q in ("axe", "kanabo", "odachi")] + [view("kinshiki_trident_thrown", 90, 0)]; f = view("ots_vacuumfist", 30, 10)
def fan(angles, r, size): return [(w[i % 4].rotate(180 - an, expand=True), (.5 + r * math.sin(math.radians(an)), .72 - r * math.cos(math.radians(an)), size)) for i, an in enumerate(angles)]
for key, lay, back in (("kinshiki_spear", [(s, (.5, .5, .92))], ("#2A0410", "#F0405A")), ("kinshiki_armoury", fan((-72, 72, -44, 44, -15, 15), .34, .5), ("#1E0A2A", "#E87A9A")), ("kinshiki_reap", [(view("kinshiki_axe_thrown", 0, 0, 140), (.5, .5, .94))], ("#30060A", "#F29A6A")), ("kaguya_fists", [(f, p) for p in ((.27, .27, .36), (.74, .25, .32), (.24, .7, .34), (.77, .7, .38), (.5, .49, .56))], ("#160C34", "#C6B0F4"))):
    icon(P("textures/item", key + ".png"), lay, back); write({"parent": "minecraft:item/generated", "textures": {"layer0": "naruto_shinobi_nations:item/" + key}}, "models/item", key + ".json")
sheet = Image.new("RGB", (1024, 256), (120, 150, 190))
for i, key in enumerate(("kinshiki_spear", "kinshiki_armoury", "kinshiki_reap", "kaguya_fists")): im = Image.open(P("textures/item", key + ".png")); sheet.paste(im, (i * 256, 0), im)
sheet.save(os.path.join(HERE, "karma_icons.jpg"), quality=90)
