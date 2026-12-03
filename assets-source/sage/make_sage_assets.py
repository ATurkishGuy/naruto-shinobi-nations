"""The Sage Realm (PLAN_SENJUTSU.md part 9, phase S2): every block texture (16 x 16, drawn here), block and item models,
blockstates, loot tables, tags, the dimension, its three biomes and their features, and the language lines.

    python assets-source/sage/make_sage_assets.py        (from the project root)

Preview sheet: assets-source/sage/previews/blocks.png.
"""
import json
import math
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "alchemy"))
from make_pill_assets import set_lang, write  # noqa: E402

RES = "src/main/resources/assets/naruto_shinobi_nations"
DATA = "src/main/resources/data/naruto_shinobi_nations"
NS = "naruto_shinobi_nations"
TEX = f"{RES}/textures/block"


def img(w=16, h=16):
    return Image.new("RGBA", (w, h), (0, 0, 0, 0))


def clamp(v):
    return max(0, min(255, int(v)))


def shade(c, k):
    return (clamp(c[0] * k), clamp(c[1] * k), clamp(c[2] * k), c[3] if len(c) > 3 else 255)


def noise_fill(im, base, spread, seed, alpha=255):
    rnd = random.Random(seed)
    for y in range(im.height):
        for x in range(im.width):
            k = 1 + (rnd.random() - 0.5) * spread
            c = shade(base, k)
            im.putpixel((x, y), (c[0], c[1], c[2], alpha))
    return im


def save(im, name):
    os.makedirs(TEX, exist_ok=True)
    im.save(f"{TEX}/{name}.png")
    return im


# ---------------------------------------------------------------------------- textures

def stone(base, spots, seed):
    im = noise_fill(img(), base, 0.18, seed)
    rnd = random.Random(seed + 1)
    for _ in range(spots):   # round darker / lighter speckles (toad skin, worn bone)
        cx, cy, r = rnd.randrange(16), rnd.randrange(16), rnd.choice((1, 1, 2))
        k = rnd.choice((0.78, 1.18))
        for y in range(cy - r, cy + r + 1):
            for x in range(cx - r, cx + r + 1):
                if (x - cx) ** 2 + (y - cy) ** 2 <= r * r + 0.5:
                    im.putpixel((x % 16, y % 16), shade(im.getpixel((x % 16, y % 16)), k))
    return im


def bricks(base, seed):
    im = noise_fill(img(), base, 0.14, seed)
    mortar = shade(base, 0.55)
    for y in range(16):
        for x in range(16):
            row = y // 4
            if y % 4 == 3 or (x + (row % 2) * 4) % 8 == 7:
                im.putpixel((x, y), mortar)
            elif y % 4 == 0:
                im.putpixel((x, y), shade(im.getpixel((x, y)), 1.12))
    return im


def scales(base, seed, light=1.25):
    im = noise_fill(img(), base, 0.1, seed)
    for y in range(16):
        for x in range(16):
            row = y // 3
            sx = (x + (row % 2) * 2) % 4
            d = abs(sx - 1.5) + (y % 3) * 0.6
            k = light if d < 0.8 else (0.7 if y % 3 == 2 else 1.0)
            im.putpixel((x, y), shade(im.getpixel((x, y)), k))
    return im


def planks(base, seed):
    im = noise_fill(img(), base, 0.1, seed)
    for y in range(16):
        for x in range(16):
            if y % 4 == 3:
                im.putpixel((x, y), shade(base, 0.62))
            elif (x * 7 + y * 3 + seed) % 11 == 0:
                im.putpixel((x, y), shade(im.getpixel((x, y)), 0.85))
        if y % 4 == 3:
            continue
    for y in range(0, 16, 4):
        im.putpixel(((y * 5 + seed) % 16, y + 1), shade(base, 0.55))
    return im


def bark(base, seed, moss=None):
    im = noise_fill(img(), base, 0.12, seed)
    rnd = random.Random(seed)
    for x in range(16):
        if x % 4 == rnd.randrange(4):
            for y in range(16):
                if rnd.random() < 0.8:
                    im.putpixel((x, y), shade(base, 0.7))
    if moss:
        for _ in range(18):
            im.putpixel((rnd.randrange(16), rnd.randrange(16)), moss)
    return im


def rings(outer, inner, seed):
    im = noise_fill(img(), inner, 0.08, seed)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d > 7:
                im.putpixel((x, y), outer)
            elif int(d) % 2 == 0:
                im.putpixel((x, y), shade(inner, 0.85))
    return im


def leaf(base, vein, seed, holes=True):
    im = img()
    rnd = random.Random(seed)
    for y in range(16):
        for x in range(16):
            if holes and rnd.random() < 0.12:
                continue
            c = shade(base, 1 + (rnd.random() - 0.5) * 0.25)
            if x == 8 or (abs(x - 8) == abs(y - 8) and y < 8 + 0):
                c = vein
            im.putpixel((x, y), c)
    return im


def animated(frames_fn, n):
    sheet = img(16, 16 * n)
    for i in range(n):
        sheet.paste(frames_fn(i), (0, 16 * i))
    return sheet


def liquid_frame(base, glint, i, seed):
    im = img()
    for y in range(16):
        for x in range(16):
            w = math.sin((x + i * 2) * 0.6 + y * 0.35) + math.sin((y - i) * 0.5 + x * 0.2)
            k = 1 + w * 0.08
            c = shade(base, k)
            if w > 1.55:
                c = glint
            im.putpixel((x, y), (c[0], c[1], c[2], 225))
    return im


def statue_tex():
    im = stone((112, 118, 104), 14, 41)
    for (x, y) in ((4, 4), (5, 4), (10, 4), (11, 4)):   # eye bumps
        im.putpixel((x, y), (150, 156, 140, 255))
    return im


def lantern_tex():
    im = img()
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            band = y in (4, 11)
            c = (120, 40, 30, 255) if edge else ((200, 70, 40, 255) if band else (250, 200, 90, 255))
            im.putpixel((x, y), c)
    for (x, y) in ((5, 7), (10, 7)):   # a toad face on the paper
        im.putpixel((x, y), (60, 30, 20, 255))
    for x in range(6, 10):
        im.putpixel((x, 9), (60, 30, 20, 255))
    return im


def moss_tex():
    im = img()
    rnd = random.Random(7)
    for x in range(1, 15, 2):
        length = 9 + rnd.randrange(7)
        for y in range(length):
            im.putpixel((x + (y // 5) % 2 - 0, y), shade((70, 150, 60), 0.85 + rnd.random() * 0.3))
    return im


def rib_tex():
    im = noise_fill(img(), (226, 218, 196), 0.08, 51)
    for y in range(16):
        im.putpixel((0, y), (190, 180, 156, 255))
        im.putpixel((15, y), (190, 180, 156, 255))
    return im


def vertebra_side():
    im = noise_fill(img(), (232, 224, 204), 0.08, 52)
    for y in (0, 1, 14, 15):
        for x in range(16):
            im.putpixel((x, y), (200, 190, 166, 255))
    for x in (3, 12):
        for y in range(2, 14):
            im.putpixel((x, y), (205, 194, 170, 255))
    return im


def vertebra_top():
    im = noise_fill(img(), (220, 210, 188), 0.08, 53)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d < 3:
                im.putpixel((x, y), (120, 70, 70, 255))   # the marrow channel
            elif d > 7.2:
                im.putpixel((x, y), (190, 180, 156, 255))
    return im


def shed_skin_tex():
    im = scales((214, 206, 182), 61, light=1.15)
    for y in range(16):
        for x in range(16):
            r, g, b, _ = im.getpixel((x, y))
            im.putpixel((x, y), (r, g, b, 170))
    return im


def glow_moss_tex():
    im = img()
    rnd = random.Random(71)
    for y in range(16):
        for x in range(16):
            if rnd.random() < 0.75:
                c = shade((150, 80, 200), 0.8 + rnd.random() * 0.5)
                if rnd.random() < 0.08:
                    c = (230, 190, 255, 255)
                im.putpixel((x, y), c)
    return im


def crystal_tex(front):
    im = img()
    for y in range(16):
        for x in range(16):
            k = 0.8 + 0.4 * ((x + y) % 5) / 5
            im.putpixel((x, y), shade((230, 196, 70), k))
    if front:   # a vertical slit pupil in a golden iris
        for y in range(3, 13):
            for x in range(4, 12):
                if ((x - 7.5) / 3.6) ** 2 + ((y - 7.5) / 5) ** 2 <= 1:
                    im.putpixel((x, y), (250, 220, 90, 255))
        for y in range(4, 12):
            im.putpixel((7, y), (20, 10, 10, 255))
            im.putpixel((8, y), (20, 10, 10, 255))
    return im


def trail_tex():
    im = img()
    rnd = random.Random(81)
    for y in range(16):
        for x in range(16):
            if rnd.random() < 0.6:
                im.putpixel((x, y), (200, 235, 240, 110 + rnd.randrange(60)))
    return im


def mushroom_cap():
    im = noise_fill(img(), (60, 200, 210), 0.12, 91)
    rnd = random.Random(92)
    for _ in range(6):
        cx, cy = rnd.randrange(16), rnd.randrange(16)
        for y in range(cy - 1, cy + 2):
            for x in range(cx - 1, cx + 2):
                im.putpixel((x % 16, y % 16), (220, 255, 255, 255))
    return im


def flower_tex():
    im = img()
    for y in range(8, 16):
        im.putpixel((8, y), (70, 140, 110, 255))
    for (x, y) in ((6, 12), (10, 11)):
        im.putpixel((x, y), (80, 160, 120, 255))
    for y in range(2, 9):   # a white bell
        for x in range(4, 13):
            w = 1.6 + (y - 2) * 0.55
            if abs(x - 8) <= w and not (y == 8 and (x + 1) % 2):
                im.putpixel((x, y), (236, 244, 250, 255) if abs(x - 8) < w - 1 else (190, 214, 232, 255))
    return im


def pearl_root():
    im = bark((120, 96, 70), 101)
    for (x, y) in ((4, 5), (11, 10), (7, 13)):
        for (dx, dy) in ((0, 0), (1, 0), (0, 1), (1, 1)):
            im.putpixel((x + dx, y + dy), (246, 240, 232, 255))
        im.putpixel((x, y), (255, 255, 255, 255))
    return im


def nature_stone():
    im = stone((96, 104, 92), 10, 111)
    for y in range(16):
        for x in range(16):
            if abs((x - y) % 8 - 4) < 1 or abs((x + y) % 11 - 5) < 1:
                im.putpixel((x, y), (190, 220, 120, 255))
    return im


def seal_parts():
    big = img(48, 48)
    for y in range(48):
        for x in range(48):
            d = math.hypot(x - 23.5, y - 23.5)
            a = math.atan2(y - 23.5, x - 23.5)
            ink = abs(d - 21) < 1.2 or abs(d - 15) < 0.8 or (d < 15 and abs(math.sin(a * 4)) < 0.08 and d > 4) or d < 2.5
            if 15 < d < 21 and abs(math.sin(a * 12)) < 0.25:
                ink = True   # the ring of script
            if ink:
                big.putpixel((x, y), (30, 22, 40, 235))
    parts = []
    for p in range(9):
        parts.append(big.crop(((p % 3) * 16, (p // 3) * 16, (p % 3) * 16 + 16, (p // 3) * 16 + 16)))
    return parts


def lectern_top():
    im = noise_fill(img(), (232, 220, 186), 0.06, 121)
    for y in range(3, 14, 2):
        for x in range(3, 13):
            if (x * 3 + y) % 7:
                im.putpixel((x, y), (80, 60, 50, 255))
    for x in range(16):
        im.putpixel((x, 0), (150, 40, 30, 255))
        im.putpixel((x, 15), (150, 40, 30, 255))
    return im


def item_textures():
    os.makedirs(f"{RES}/textures/item", exist_ok=True)
    skin = img()
    sc = scales((214, 206, 182), 131, light=1.15)
    for y in range(2, 14):
        for x in range(3 + (y % 3 == 0), 13 - (y % 4 == 0)):
            skin.putpixel((x, y), sc.getpixel((x, y)))
    skin.save(f"{RES}/textures/item/snake_skin.png")
    pearl = img()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 8)
            if d < 5:
                pearl.putpixel((x, y), shade((236, 238, 246), 1.1 - d * 0.05))
    pearl.putpixel((6, 6), (255, 255, 255, 255))
    pearl.save(f"{RES}/textures/item/slug_pearl.png")
    oil = img()
    for y in range(16):
        for x in range(16):
            if 6 <= x <= 9 and 1 <= y <= 4:
                oil.putpixel((x, y), (200, 210, 220, 200))   # the neck
            elif math.hypot(x - 7.5, y - 10) < 5:
                oil.putpixel((x, y), (200, 150, 50, 235) if y > 7 else (210, 220, 230, 160))
    oil.save(f"{RES}/textures/item/toad_oil.png")
    scroll = img()   # the Toad Contract: a red-ended scroll with a green toad mark
    for y in range(3, 13):
        for x in range(2, 14):
            scroll.putpixel((x, y), (236, 222, 184, 255) if 4 <= x <= 11 else (170, 40, 34, 255))
    for (x, y) in ((6, 6), (9, 6), (7, 8), (8, 8), (6, 9), (9, 9)):
        scroll.putpixel((x, y), (70, 140, 60, 255))
    scroll.save(f"{RES}/textures/item/toad_contract.png")
    snake = img()   # the Snake Contract: a dark violet scroll with a white serpent
    for y in range(3, 13):
        for x in range(2, 14):
            snake.putpixel((x, y), (60, 40, 80, 255) if 4 <= x <= 11 else (30, 20, 40, 255))
    for x in range(4, 12):
        snake.putpixel((x, 8 + int(round(math.sin(x * 1.2) * 1.5))), (236, 232, 220, 255))
    snake.save(f"{RES}/textures/item/snake_contract.png")
    rip = img()   # Earth Ripping: a torn clod of earth and stone with a purple sage swirl
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 8.5)
            if d < 6 - (x * 7 + y * 3) % 3 * 0.6:
                rip.putpixel((x, y), (120, 90, 60, 255) if (x + y) % 3 else (130, 130, 136, 255))
    for a in range(0, 360, 30):
        r = 2 + a / 120
        rip.putpixel((int(7.5 + math.cos(math.radians(a)) * r), int(8.5 + math.sin(math.radians(a)) * r)), (180, 110, 230, 255))
    rip.save(f"{RES}/textures/item/earth_rip.png")
    slug = img()   # the Slug Contract: a pale blue scroll with a white slug
    for y in range(3, 13):
        for x in range(2, 14):
            slug.putpixel((x, y), (214, 236, 242, 255) if 4 <= x <= 11 else (60, 140, 170, 255))
    for x in range(5, 11):
        slug.putpixel((x, 9), (250, 250, 250, 255))
        slug.putpixel((x, 8), (250, 250, 250, 255) if 6 <= x <= 9 else (214, 236, 242, 255))
    slug.putpixel((10, 7), (60, 140, 170, 255))
    slug.save(f"{RES}/textures/item/slug_contract.png")
    split = img()   # Thousand Pieces: many small white slugs in a ring
    for k in range(8):
        a = math.radians(k * 45)
        cx, cy = 7.5 + math.cos(a) * 5, 7.5 + math.sin(a) * 5
        for (dx, dy) in ((0, 0), (1, 0), (-1, 0), (0, -1)):
            split.putpixel((int(cx + dx), int(cy + dy)), (240, 248, 250, 255) if dy == 0 else (95, 200, 216, 255))
    split.save(f"{RES}/textures/item/katsuyu_split.png")


# ---------------------------------------------------------------------------- models

CUBES = {
    "toad_stone": lambda: stone((104, 128, 96), 16, 1),
    "toad_stone_bricks": lambda: bricks((110, 134, 100), 2),
    "myoboku_planks": lambda: planks((196, 170, 92), 3),
    "snake_scale_stone": lambda: scales((104, 88, 120), 4),
    "snake_scale_bricks": lambda: bricks((96, 82, 110), 5),
    "bone_stone": lambda: stone((222, 214, 192), 8, 6),
    "shikkotsu_planks": lambda: planks((190, 206, 214), 7),
    "glow_mushroom_cap": mushroom_cap,
    "pearl_root": pearl_root,
    "nature_stone": nature_stone,
    "shikkotsu_leaves": lambda: leaf((96, 176, 160), (120, 200, 186, 255), 8),
}
PILLARS = {
    "myoboku_stem": (lambda: bark((150, 176, 70), 11), lambda: rings((130, 150, 60, 255), (200, 210, 120), 12)),
    "snake_vertebra": (vertebra_side, vertebra_top),
    "shikkotsu_log": (lambda: bark((206, 220, 228), 13, moss=(110, 160, 120, 255)), lambda: rings((180, 196, 204, 255), (226, 232, 222), 14)),
    "glow_mushroom_stem": (lambda: noise_fill(img(), (220, 240, 236), 0.08, 15), lambda: noise_fill(img(), (200, 230, 226), 0.08, 16)),
}


def block_model(key, model):
    write(f"{RES}/models/block/{key}.json", model)


def simple_state(key, model=None):
    write(f"{RES}/blockstates/{key}.json", {"variants": {"": {"model": model or f"{NS}:block/{key}"}}})


def facing_state(key, model_for=lambda facing: None, extra=None):
    variants = {}
    for facing, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for e in (extra or [""]):
            k = f"facing={facing}" + (f",{e}" if e else "")
            variants[k] = {"model": model_for(e) or "", "y": y}
    write(f"{RES}/blockstates/{key}.json", {"variants": variants})


def elem(frm, to, tex, faces=("north", "south", "east", "west", "up", "down"), rot=None, uvs=None):
    e = {"from": frm, "to": to, "faces": {f: {"texture": tex} for f in faces}}
    if uvs:
        for f in e["faces"]:
            e["faces"][f]["uv"] = uvs
    if rot:
        e["rotation"] = rot
    return e


def main():
    sheet = []
    # cube blocks
    for key, fn in CUBES.items():
        sheet.append(save(fn(), key))
        model = {"parent": "minecraft:block/cube_all", "textures": {"all": f"{NS}:block/{key}"}}
        if key == "shikkotsu_leaves":
            model = {"parent": "minecraft:block/leaves", "render_type": "minecraft:cutout_mipped", "textures": {"all": f"{NS}:block/{key}"}}
        block_model(key, model)
        simple_state(key)
    # pillars
    for key, (side, top) in PILLARS.items():
        sheet.append(save(side(), key))
        save(top(), key + "_top")
        block_model(key, {"parent": "minecraft:block/cube_column", "textures": {"side": f"{NS}:block/{key}", "end": f"{NS}:block/{key}_top"}})
        block_model(key + "_horizontal", {"parent": "minecraft:block/cube_column_horizontal", "textures": {"side": f"{NS}:block/{key}", "end": f"{NS}:block/{key}_top"}})
        m = f"{NS}:block/{key}"
        write(f"{RES}/blockstates/{key}.json", {"variants": {"axis=y": {"model": m}, "axis=z": {"model": m + "_horizontal", "x": 90},
                                                             "axis=x": {"model": m + "_horizontal", "x": 90, "y": 90}}})
    # the Myoboku leaf platform
    save(leaf((112, 190, 70), (160, 220, 110, 255), 21, holes=False), "myoboku_leaf")
    sheet.append(Image.open(f"{TEX}/myoboku_leaf.png"))
    block_model("myoboku_leaf", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"particle": f"{NS}:block/myoboku_leaf", "leaf": f"{NS}:block/myoboku_leaf"},
                                 "elements": [elem([0, 0, 0], [16, 2, 16], "#leaf")]})
    simple_state("myoboku_leaf")
    # pools (animated)
    for key, base, glint, seed in (("sacred_oil", (200, 150, 50), (255, 226, 140, 230), 31), ("healing_spring", (70, 214, 200), (220, 255, 250, 230), 32),
                                   ("poison_mire", (70, 90, 60), (140, 100, 160, 230), 33)):
        save(animated(lambda i, b=base, g=glint, s=seed: liquid_frame(b, g, i, s), 8), key)
        with open(f"{TEX}/{key}.png.mcmeta", "w", encoding="utf-8") as f:
            json.dump({"animation": {"frametime": 4, "interpolate": True}}, f)
        sheet.append(Image.open(f"{TEX}/{key}.png").crop((0, 0, 16, 16)))
        rt = "minecraft:translucent" if key != "poison_mire" else "minecraft:solid"
        block_model(key, {"parent": "minecraft:block/block", "render_type": rt, "textures": {"particle": f"{NS}:block/{key}", "t": f"{NS}:block/{key}"},
                          "elements": [elem([0, 0, 0], [16, 14, 16], "#t")]})
        simple_state(key)
    # toad statue: three poses
    sheet.append(save(statue_tex(), "toad_statue"))
    body = [elem([3, 0, 3], [13, 7, 13], "#s"), elem([4, 7, 4], [12, 12, 11], "#s"), elem([4, 12, 4], [6, 14, 6], "#s"), elem([10, 12, 4], [12, 14, 6], "#s")]
    poses = [body + [elem([2, 0, 2], [5, 3, 6], "#s"), elem([11, 0, 2], [14, 3, 6], "#s")],
             body + [elem([12, 7, 6], [14, 15, 8], "#s")],
             body + [elem([1, 7, 6], [3, 13, 8], "#s"), elem([13, 7, 6], [15, 13, 8], "#s")]]
    for i, elements in enumerate(poses):
        block_model(f"toad_statue_{i}", {"parent": "minecraft:block/block", "textures": {"particle": f"{NS}:block/toad_statue", "s": f"{NS}:block/toad_statue"}, "elements": elements})
    facing_state("toad_statue", lambda e: f"{NS}:block/toad_statue_{e[-1]}", [f"pose={i}" for i in range(3)])
    # lantern
    sheet.append(save(lantern_tex(), "toad_lantern"))
    block_model("toad_lantern", {"parent": "minecraft:block/block", "textures": {"particle": f"{NS}:block/toad_lantern", "l": f"{NS}:block/toad_lantern"},
                                 "elements": [elem([4, 1, 4], [12, 10, 12], "#l"), elem([6, 10, 6], [10, 11, 10], "#l")]})
    simple_state("toad_lantern")
    # cross blocks
    for key, fn in (("fall_moss", moss_tex), ("mist_flower", flower_tex)):
        sheet.append(save(fn(), key))
        block_model(key, {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": f"{NS}:block/{key}"}})
        simple_state(key)
    # snake rib: a curved bone
    sheet.append(save(rib_tex(), "snake_rib"))
    block_model("snake_rib", {"parent": "minecraft:block/block", "textures": {"particle": f"{NS}:block/snake_rib", "r": f"{NS}:block/snake_rib"},
                              "elements": [elem([6, 8, 0], [10, 12, 8], "#r"), elem([6, 2, 6], [10, 10, 10], "#r", rot={"angle": 22.5, "axis": "x", "origin": [8, 8, 8]}),
                                           elem([6, 0, 9], [10, 4, 14], "#r")]})
    facing_state("snake_rib", lambda e: f"{NS}:block/snake_rib")
    # carpets
    for key, fn, rt in (("shed_skin", shed_skin_tex, "minecraft:translucent"), ("ryuchi_moss", glow_moss_tex, "minecraft:cutout"), ("slug_trail", trail_tex, "minecraft:translucent")):
        sheet.append(save(fn(), key))
        block_model(key, {"parent": "minecraft:block/carpet", "render_type": rt, "textures": {"wool": f"{NS}:block/{key}"}})
        simple_state(key)
    # the eye crystal
    sheet.append(save(crystal_tex(True), "sage_eye_crystal_front"))
    save(crystal_tex(False), "sage_eye_crystal")
    f = {"north": "#front", "south": "#c", "east": "#c", "west": "#c", "up": "#c", "down": "#c"}
    block_model("sage_eye_crystal", {"parent": "minecraft:block/block", "textures": {"particle": f"{NS}:block/sage_eye_crystal", "c": f"{NS}:block/sage_eye_crystal",
                                                                                     "front": f"{NS}:block/sage_eye_crystal_front"},
                                     "elements": [{"from": [3, 0, 3], "to": [13, 14, 13], "faces": {k: {"texture": v} for k, v in f.items()}}]})
    facing_state("sage_eye_crystal", lambda e: f"{NS}:block/sage_eye_crystal")
    # the return seal, 3 x 3 pieces of one circle
    variants = {}
    for p, part in enumerate(seal_parts()):
        save(part, f"return_seal_{p}")
        block_model(f"return_seal_{p}", {"parent": "minecraft:block/block", "render_type": "minecraft:translucent",
                                          "textures": {"particle": f"{NS}:block/return_seal_{p}", "s": f"{NS}:block/return_seal_{p}"},
                                          "elements": [elem([0, 0, 0], [16, 1, 16], "#s", faces=("up",))]})
        variants[f"part={p}"] = {"model": f"{NS}:block/return_seal_{p}"}
    write(f"{RES}/blockstates/return_seal.json", {"variants": variants})
    sheet.append(Image.open(f"{TEX}/return_seal_4.png"))
    # the contract lectern
    sheet.append(save(lectern_top(), "contract_lectern_top"))
    block_model("contract_lectern", {"parent": "minecraft:block/block", "textures": {"particle": f"{NS}:block/myoboku_planks", "w": f"{NS}:block/myoboku_planks",
                                                                                     "p": f"{NS}:block/contract_lectern_top"},
                                     "elements": [elem([4, 0, 4], [12, 2, 12], "#w"), elem([6, 2, 6], [10, 12, 10], "#w"),
                                                  {"from": [2, 12, 3], "to": [14, 14, 13], "rotation": {"angle": -22.5, "axis": "x", "origin": [8, 13, 8]},
                                                   "faces": {"up": {"texture": "#p"}, "down": {"texture": "#w"}, "north": {"texture": "#w"}, "south": {"texture": "#w"},
                                                             "east": {"texture": "#w"}, "west": {"texture": "#w"}}}]})
    facing_state("contract_lectern", lambda e: f"{NS}:block/contract_lectern")
    item_textures()

    # item models
    flat = {"fall_moss", "mist_flower"}
    for key in KEYS:
        if key in flat:
            write(f"{RES}/models/item/{key}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:block/{key}"}})
        elif key == "return_seal":
            write(f"{RES}/models/item/{key}.json", {"parent": f"{NS}:block/return_seal_4"})
        elif key == "toad_statue":
            write(f"{RES}/models/item/{key}.json", {"parent": f"{NS}:block/toad_statue_0"})
        else:
            write(f"{RES}/models/item/{key}.json", {"parent": f"{NS}:block/{key}"})
    for key in ("snake_skin", "slug_pearl", "toad_oil", "toad_contract", "snake_contract", "earth_rip", "slug_contract", "katsuyu_split"):
        write(f"{RES}/models/item/{key}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{key}"}})

    # loot tables
    special = {"shed_skin": f"{NS}:snake_skin", "pearl_root": f"{NS}:slug_pearl"}
    nothing = {"sacred_oil", "healing_spring", "poison_mire", "nature_stone", "return_seal", "shikkotsu_leaves"}
    for key in KEYS:
        if key in nothing:
            write(f"{DATA}/loot_tables/blocks/{key}.json", {"type": "minecraft:block", "pools": []})
            continue
        write(f"{DATA}/loot_tables/blocks/{key}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
            {"type": "minecraft:item", "name": special.get(key, f"{NS}:{key}")}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

    # tags
    def tag(path, values):
        write(f"src/main/resources/data/{path}.json", {"replace": False, "values": [f"{NS}:{v}" for v in values]})
    pick = ["toad_stone", "toad_stone_bricks", "snake_scale_stone", "snake_scale_bricks", "bone_stone", "snake_vertebra", "snake_rib", "sage_eye_crystal",
            "toad_statue", "toad_lantern"]
    axe = ["myoboku_stem", "myoboku_planks", "shikkotsu_log", "shikkotsu_planks", "contract_lectern", "glow_mushroom_cap", "glow_mushroom_stem", "pearl_root"]
    tag("minecraft/tags/blocks/mineable/pickaxe", pick)
    tag("minecraft/tags/blocks/mineable/axe", axe)
    tag("minecraft/tags/blocks/mineable/shovel", ["poison_mire"])
    tag("minecraft/tags/blocks/mineable/hoe", ["shikkotsu_leaves", "myoboku_leaf", "fall_moss", "ryuchi_moss"])
    tag("minecraft/tags/blocks/climbable", ["fall_moss"])
    tag("minecraft/tags/blocks/logs", ["shikkotsu_log", "myoboku_stem"])
    tag("minecraft/tags/blocks/leaves", ["shikkotsu_leaves"])

    worldgen()
    lang()
    os.makedirs("assets-source/sage/previews", exist_ok=True)
    prev = Image.new("RGBA", (16 * 8 * 4, 16 * ((len(sheet) + 7) // 8) * 4), (40, 40, 40, 255))
    for i, t in enumerate(sheet):
        prev.paste(t.convert("RGBA").resize((64, 64), Image.NEAREST), ((i % 8) * 64, (i // 8) * 64))
    prev.save("assets-source/sage/previews/blocks.png")
    print(f"{len(KEYS)} blocks written")


KEYS = ["toad_stone", "toad_stone_bricks", "myoboku_stem", "myoboku_planks", "myoboku_leaf", "sacred_oil", "toad_statue", "toad_lantern", "fall_moss",
        "snake_scale_stone", "snake_scale_bricks", "bone_stone", "snake_vertebra", "snake_rib", "shed_skin", "ryuchi_moss", "sage_eye_crystal", "poison_mire",
        "shikkotsu_log", "shikkotsu_planks", "shikkotsu_leaves", "slug_trail", "glow_mushroom_cap", "glow_mushroom_stem", "healing_spring", "mist_flower",
        "pearl_root", "return_seal", "contract_lectern", "nature_stone"]


# ---------------------------------------------------------------------------- the world

def state(key, **props):
    s = {"Name": f"{NS}:{key}"}
    if props:
        s["Properties"] = {k: str(v).lower() for k, v in props.items()}
    return s


def simple(key, **props):
    return {"type": "minecraft:simple_state_provider", "state": state(key, **props)}


def feature(name, ftype, config, placement):
    write(f"{DATA}/worldgen/configured_feature/{name}.json", {"type": ftype, "config": config})
    write(f"{DATA}/worldgen/placed_feature/{name}.json", {"feature": f"{NS}:{name}", "placement": placement})
    return f"{NS}:{name}"


def rare(n, surface=True):
    p = [{"type": "minecraft:rarity_filter", "chance": n}, {"type": "minecraft:in_square"}]
    if surface:
        p.append({"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"})
    return p + [{"type": "minecraft:biome"}]


def patch(name, provider, tries, chance, solid_below=False):
    preds = [{"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}]
    if solid_below:
        preds.append({"type": "minecraft:solid", "offset": [0, -1, 0]})
    else:
        preds.append({"type": "minecraft:would_survive", "state": provider["state"] if "state" in provider else provider["entries"][0]["data"]})
    return feature(name, "minecraft:random_patch", {"tries": tries, "xz_spread": 7, "y_spread": 3, "feature": {
        "feature": {"type": "minecraft:simple_block", "config": {"to_place": provider}},
        "placement": [{"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": preds}}]}},
        rare(chance) if chance > 1 else [{"type": "minecraft:in_square"}, {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"}, {"type": "minecraft:biome"}])


def biome(key, effects, features, creatures, carvers, temperature, downfall):
    steps = [[] for _ in range(11)]
    for step, f in features:
        steps[step].append(f)
    write(f"{DATA}/worldgen/biome/{key}.json", {
        "has_precipitation": True, "temperature": temperature, "downfall": downfall, "effects": effects,
        "spawners": {"monster": [], "creature": creatures, "ambient": [], "axolotls": [], "underground_water_creature": [], "water_creature": [],
                     "water_ambient": [], "misc": []},
        "spawn_costs": {}, "carvers": {"air": carvers}, "features": steps})


def worldgen():
    LOCAL, VEG = 2, 9
    stone_paint = lambda name, key: feature(name, f"{NS}:stone_paint", {"state": state(key)}, [])
    toad = [(LOCAL, stone_paint("myoboku_stone", "toad_stone")),
            (LOCAL, feature("myoboku_oil_pool", f"{NS}:sage_pool", {"state": state("sacred_oil")}, rare(6))),
            (VEG, feature("myoboku_pillar", f"{NS}:toad_pillar", {}, rare(3))),
            (VEG, patch("myoboku_statues", {"type": "minecraft:weighted_state_provider", "entries": [
                {"weight": 1, "data": state("toad_statue", facing=f, pose=p)} for f in ("north", "south", "east", "west") for p in range(3)]}, 3, 12, solid_below=True)),
            (VEG, "minecraft:patch_grass_forest"), (VEG, "minecraft:flower_default")]
    snake = [(LOCAL, feature("ryuchi_top", f"{NS}:top_paint", {"state": state("bone_stone")}, [])),
             (LOCAL, stone_paint("ryuchi_stone", "snake_scale_stone")),
             (LOCAL, feature("ryuchi_mire_pool", f"{NS}:sage_pool", {"state": state("poison_mire")}, rare(5))),
             (VEG, feature("ryuchi_skeleton", f"{NS}:snake_skeleton", {}, rare(9))),
             (VEG, patch("ryuchi_shed_skin", simple("shed_skin"), 12, 3)),
             (VEG, patch("ryuchi_moss_patch", simple("ryuchi_moss"), 24, 2)),
             (VEG, patch("ryuchi_eyes", simple("sage_eye_crystal"), 2, 10, solid_below=True))]
    tree = feature("shikkotsu_tree", "minecraft:tree", {
        "trunk_provider": simple("shikkotsu_log", axis="y"),
        "trunk_placer": {"type": "minecraft:mega_jungle_trunk_placer", "base_height": 24, "height_rand_a": 8, "height_rand_b": 8},
        "foliage_provider": simple("shikkotsu_leaves", distance=7, persistent="false", waterlogged="false"),
        "foliage_placer": {"type": "minecraft:jungle_foliage_placer", "radius": 3, "offset": 0, "height": 3},
        "minimum_size": {"type": "minecraft:two_layers_feature_size", "limit": 1, "lower_size": 1, "upper_size": 2},
        "decorators": [], "ignore_vines": True, "force_dirt": False,
        "dirt_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:dirt"}}},
        [{"type": "minecraft:count", "count": 2}, {"type": "minecraft:in_square"}, {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0},
         {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"}, {"type": "minecraft:biome"},
         {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:would_survive", "state": {"Name": "minecraft:oak_sapling", "Properties": {"stage": "0"}}}}])
    slug = [(LOCAL, feature("shikkotsu_spring", f"{NS}:sage_pool", {"state": state("healing_spring")}, rare(7))),
            (VEG, tree),
            (VEG, feature("shikkotsu_mushroom", "minecraft:huge_red_mushroom", {"cap_provider": simple("glow_mushroom_cap"), "stem_provider": simple("glow_mushroom_stem", axis="y"),
                                                                                "foliage_radius": 3}, rare(4))),
            (VEG, patch("shikkotsu_flowers", simple("mist_flower"), 24, 2)),
            (VEG, patch("shikkotsu_trails", simple("slug_trail"), 16, 3)),
            (6, feature("shikkotsu_pearls", "minecraft:ore", {"size": 4, "discard_chance_on_air_exposure": 0, "targets": [
                {"target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:dirt"}, "state": state("pearl_root")}]},
                [{"type": "minecraft:count", "count": 6}, {"type": "minecraft:in_square"},
                 {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": 50}, "max_inclusive": {"absolute": 110}}},
                 {"type": "minecraft:biome"}])),
            (VEG, "minecraft:patch_grass_forest")]
    # the Nature Stone, rare in all three lands
    nature = feature("nature_stone", "minecraft:simple_block", {"to_place": simple("nature_stone")}, rare(40))
    toad.append((VEG, nature))
    snake.append((VEG, nature))
    slug.append((VEG, nature))
    music = lambda land: {"sound": f"{NS}:music.sage_{land}", "min_delay": 1200, "max_delay": 3600, "replace_current_music": True}
    mood = {"sound": "minecraft:ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0}
    biome("myoboku", {"music": music("toad"), "sky_color": 0xB8E6C9, "fog_color": 0xD8E8A0, "water_color": 0xC89A3A, "water_fog_color": 0x8A6420, "grass_color": 0x7FCB3A,
                      "foliage_color": 0x7FCB3A, "mood_sound": mood}, toad,
          [{"type": "minecraft:frog", "weight": 12, "minCount": 2, "maxCount": 5}], ["minecraft:cave"], 0.8, 0.8)
    biome("ryuchi", {"music": music("snake"), "sky_color": 0x2A1E3A, "fog_color": 0x4B3F5C, "water_color": 0x5E8A3A, "water_fog_color": 0x2E4A1A, "grass_color": 0x6A6A58,
                     "foliage_color": 0x5A5A4A, "mood_sound": mood, "ambient_sound": "minecraft:ambient.basalt_deltas.loop"}, snake,
          [], ["minecraft:cave", "minecraft:canyon", "minecraft:cave_extra_underground"], 0.6, 0.2)
    biome("shikkotsu", {"music": music("slug"), "sky_color": 0xBFE8E4, "fog_color": 0xD6EEF0, "water_color": 0x4FD6C8, "water_fog_color": 0x2A8A80, "grass_color": 0x5FB8A0,
                        "foliage_color": 0x5FB8A0, "mood_sound": mood}, slug,
          [{"type": f"{NS}:katsuyu_small", "weight": 6, "minCount": 1, "maxCount": 2}], ["minecraft:cave"], 0.7, 0.95)
    write(f"{DATA}/dimension_type/sage_realm.json", {
        "ultrawarm": False, "natural": True, "piglin_safe": False, "respawn_anchor_works": False, "bed_works": True, "has_raids": False,
        "has_skylight": True, "has_ceiling": False, "coordinate_scale": 1.0, "ambient_light": 0.0, "logical_height": 384, "min_y": -64, "height": 384,
        "infiniburn": "#minecraft:infiniburn_overworld", "effects": "minecraft:overworld", "monster_spawn_block_light_limit": 0,
        "monster_spawn_light_level": {"type": "minecraft:uniform", "value": {"min_inclusive": 0, "max_inclusive": 7}}})
    write(f"{DATA}/dimension/sage_realm.json", {"type": f"{NS}:sage_realm", "generator": {
        "type": "minecraft:noise", "settings": "minecraft:overworld",
        "biome_source": {"type": f"{NS}:sage_lands", "toad": f"{NS}:myoboku", "snake": f"{NS}:ryuchi", "slug": f"{NS}:shikkotsu"}}})


def lang():
    tr, en = {}, {}
    names = {
        "toad_stone": ("Kurbağa Taşı", "Toad Stone"), "toad_stone_bricks": ("Kurbağa Taşı Tuğlası", "Toad Stone Bricks"),
        "myoboku_stem": ("Myōboku Sapı", "Myoboku Stem"), "myoboku_planks": ("Myōboku Tahtası", "Myoboku Planks"),
        "myoboku_leaf": ("Myōboku Yaprağı", "Myoboku Leaf"), "sacred_oil": ("Kutsal Yağ", "Sacred Oil"),
        "toad_statue": ("Taş Kurbağa Heykeli", "Stone Toad Statue"), "toad_lantern": ("Kurbağa Feneri", "Toad Lantern"),
        "fall_moss": ("Şelale Yosunu", "Waterfall Moss"), "snake_scale_stone": ("Yılan Pulu Taşı", "Snake Scale Stone"),
        "snake_scale_bricks": ("Yılan Pulu Tuğlası", "Snake Scale Bricks"), "bone_stone": ("Kemik Taşı", "Bone Stone"),
        "snake_vertebra": ("Yılan Omuru", "Snake Vertebra"), "snake_rib": ("Yılan Kaburgası", "Snake Rib"),
        "shed_skin": ("Yılan Derisi Kabuğu", "Shed Snake Skin"), "ryuchi_moss": ("Ryūchi Yosunu", "Ryuchi Moss"),
        "sage_eye_crystal": ("Bilge Gözü Kristali", "Sage Eye Crystal"), "poison_mire": ("Zehir Balçığı", "Poison Mire"),
        "shikkotsu_log": ("Shikkotsu Kütüğü", "Shikkotsu Log"), "shikkotsu_planks": ("Shikkotsu Tahtası", "Shikkotsu Planks"),
        "shikkotsu_leaves": ("Shikkotsu Yaprakları", "Shikkotsu Leaves"), "slug_trail": ("Sümüklü İzi", "Slug Trail"),
        "glow_mushroom_cap": ("Işıldayan Mantar Şapkası", "Glowing Mushroom Cap"), "glow_mushroom_stem": ("Işıldayan Mantar Sapı", "Glowing Mushroom Stem"),
        "healing_spring": ("Şifa Kaynağı", "Healing Spring"), "mist_flower": ("Sis Çiçeği", "Mist Flower"),
        "pearl_root": ("Sümüklü İncisi Yuvası", "Slug Pearl Root"), "return_seal": ("Dönüş Mührü", "Return Seal"),
        "contract_lectern": ("Kontrat Kürsüsü", "Contract Lectern"), "nature_stone": ("Doğa Taşı", "Nature Stone"),
    }
    for key, (t, e) in names.items():
        tr[f"block.{NS}.{key}"], en[f"block.{NS}.{key}"] = t, e
    for key, t, e in (("snake_skin", "Yılan Derisi", "Snake Skin"), ("slug_pearl", "Sümüklü İncisi", "Slug Pearl"), ("toad_oil", "Kurbağa Yağı", "Toad Oil")):
        tr[f"item.{NS}.{key}"], en[f"item.{NS}.{key}"] = t, e
    for key, t, e in (("myoboku", "Myōboku Dağı", "Mount Myoboku"), ("ryuchi", "Ryūchi Mağarası", "Ryuchi Cave"), ("shikkotsu", "Shikkotsu Ormanı", "Shikkotsu Forest")):
        tr[f"biome.{NS}.{key}"], en[f"biome.{NS}.{key}"] = t, e
    P = "text.naruto_shinobi_nations.message.sage."
    stories = [
        ("Sabırsızdı; üçüncü gün kımıldadı.", "Impatient; on the third day he moved."),
        ("Shima'nın yemeğini geri çevirdi. Belki ondandır.", "He refused Shima's cooking. Maybe that was it."),
        ("Doğayı çok sevdi; doğa da onu bırakmadı.", "He loved nature too much; it never let him go."),
        ("Adını kimse hatırlamıyor. Yüzü hâlâ şaşkın.", "No one remembers his name. His face is still surprised."),
        ("Fukasaku'nun sopası bir saniye geç kaldı.", "Fukasaku's stick came one second too late."),
        ("Kendini Jiraiya'dan üstün sanıyordu.", "He thought he was better than Jiraiya."),
        ("Bir kelebeği izlerken taşa döndü. Gülümsüyor.", "He turned to stone watching a butterfly. He is smiling."),
        ("Elini kaldırmış: 'Bir dakika daha!' demiş olmalı.", "His hand is raised: 'One more minute!' he must have said."),
    ]
    for i, (t, e) in enumerate(stories):
        tr[P + f"statue.{i}"], en[P + f"statue.{i}"] = t, e
    for key, t, e in (("lectern.toad", "Kurbağa Kontratı'nı imzalayanlar:", "Those who signed the Toad Contract:"),
                      ("lectern.snake", "Yılan Kontratı'nı imzalayanlar:", "Those who signed the Snake Contract:"),
                      ("lectern.slug", "Sümüklüböcek Kontratı'nı imzalayanlar:", "Those who signed the Slug Contract:"),
                      ("lectern.empty", "Henüz kimse imzalamadı.", "No one has signed yet."),
                      ("shrine_protected", "Tapınağın taşlarına dokunulmaz.", "The shrine's stones are not to be touched."),
                      ("arrived.toad", "Myōboku Dağı: kurbağaların yeşil dağı.", "Mount Myoboku: the green mountain of the toads."),
                      ("arrived.snake", "Ryūchi Mağarası: yılanların karanlık kanyonu.", "Ryuchi Cave: the dark canyon of the snakes."),
                      ("arrived.slug", "Shikkotsu Ormanı: sümüklüböceklerin sisli ormanı.", "Shikkotsu Forest: the misty forest of the slugs."),
                      ("returned", "Mühür seni geldiğin yere götürdü.", "The seal took you back where you came from.")):
        tr[P + key], en[P + key] = t, e
    from sage_training_lang import training_lang   # the Toad Path's words, kept in their own file
    training_lang(tr, en)
    set_lang(f"{RES}/lang/tr_tr.json", tr)
    set_lang(f"{RES}/lang/en_us.json", en)


if __name__ == "__main__":
    main()
