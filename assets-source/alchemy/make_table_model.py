"""The Alchemy Table as a real table (PLAN_SIMYA_FAZ4.md part 8): dark oak top and legs, an iron cauldron with a
bubbling brew (animated texture, lit), two flasks and a book; while brewing ("brewing=true") the brew boils brighter
and steam rises from it (animated, translucent planes). No particles (user rule).

    python assets-source/alchemy/make_table_model.py        (from the project root)

Writes the block models, the blockstate (four facings x brewing) and the animated textures with their .mcmeta.
The old cube textures (alchemy_table_top/side) are left where they are.
"""
import json
import math
import os
import random

from PIL import Image

RES = "src/main/resources/assets/naruto_shinobi_nations"
NS = "naruto_shinobi_nations"
FRAMES = 8


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


def brew_frames(base, light, boil):
    """Bubbles rising and bursting on a liquid surface; boil: more and brighter."""
    rnd = random.Random(7 if boil else 3)
    img = Image.new("RGBA", (16, 16 * FRAMES))
    bubbles = [(rnd.randrange(1, 15), rnd.randrange(1, 15), rnd.randrange(FRAMES)) for _ in range(9 if boil else 4)]
    for f in range(FRAMES):
        for y in range(16):
            for x in range(16):
                wave = math.sin((x + f * 2) * 0.8) * 0.5 + math.cos((y - f) * 0.7) * 0.5
                k = 0.85 + 0.12 * wave
                img.putpixel((x, f * 16 + y), tuple(min(255, int(c * k)) for c in base) + (255,))
        for (bx, by, start) in bubbles:
            age = (f - start) % FRAMES
            if age < 4:   # a growing ring
                r = 0.6 + age * 0.45
                for dy in range(-2, 3):
                    for dx in range(-2, 3):
                        d = math.hypot(dx, dy)
                        if abs(d - r) < 0.55 and 0 <= bx + dx < 16 and 0 <= by + dy < 16:
                            img.putpixel((bx + dx, f * 16 + by + dy), light + (255,))
            elif age == 4:   # it bursts: a bright dot
                img.putpixel((bx, f * 16 + by), (255, 255, 240, 255))
    return img


def steam_frames():
    """Soft white wisps drifting up and fading (the frames scroll up)."""
    img = Image.new("RGBA", (16, 16 * FRAMES), (0, 0, 0, 0))
    for f in range(FRAMES):
        for y in range(16):
            for x in range(16):
                yy = (y + f * 2) % 16
                cx = 8 + math.sin(yy * 0.55 + f * 0.3) * 3.0
                d = abs(x + 0.5 - cx)
                width = 1.0 + (16 - y) / 16 * 2.2
                if d < width:
                    a = int(215 * (1 - d / width) * (y / 16) ** 0.6)
                    if a > 6:
                        img.putpixel((x, f * 16 + y), (236, 240, 244, a))
    return img


def props():
    """A 16x16 sheet: flask glass and liquids, the book's cover and pages."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    def box(x0, y0, x1, y1, c):
        for y in range(y0, y1):
            for x in range(x0, x1):
                img.putpixel((x, y), c)
    box(0, 0, 4, 2, (205, 230, 238, 255))        # glass top (cork area drawn separately)
    box(0, 2, 4, 6, (120, 200, 120, 255))         # green liquid
    box(4, 2, 8, 6, (200, 60, 70, 255))           # red liquid
    box(4, 0, 8, 2, (205, 230, 238, 255))
    for x in (0, 4):
        img.putpixel((x, 3), (230, 255, 230, 255) if x == 0 else (255, 160, 160, 255))
    box(8, 0, 12, 2, (140, 95, 55, 255))          # cork
    box(0, 8, 8, 12, (110, 40, 34, 255))          # book cover
    box(1, 9, 7, 11, (138, 58, 46, 255))
    img.putpixel((4, 10), (220, 180, 80, 255))    # a gold clasp
    box(8, 8, 16, 12, (240, 230, 205, 255))       # pages
    for x in range(8, 16, 2):
        box(x, 9, x + 1, 11, (200, 188, 160, 255))
    return img


def face(tex, uv=None, cull=None, tint=False):
    f = {"texture": tex}
    if uv:
        f["uv"] = uv
    if cull:
        f["cullface"] = cull
    return f


def cube(fr, to, tex, faces="nsewud", uvs=None, light=False, shade=True):
    names = {"n": "north", "s": "south", "e": "east", "w": "west", "u": "up", "d": "down"}
    el = {"from": fr, "to": to, "faces": {names[c]: face(tex, (uvs or {}).get(c)) for c in faces}}
    if light:
        el["forge_data"] = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}
    if not shade:
        el["shade"] = False
    return el


def model(brewing):
    els = []
    els.append(cube([0, 11, 0], [16, 13, 16], "#wood"))                           # the top
    for (x, z) in ((1, 1), (13, 1), (1, 13), (13, 13)):                           # four legs
        els.append(cube([x, 0, z], [x + 2, 11, z + 2], "#leg", faces="nsew"))
    els.append(cube([2, 3, 2], [14, 4, 14], "#wood"))                             # a shelf below
    # the cauldron: a floor and four walls, the brew inside
    els.append(cube([4, 13, 4], [12, 14, 12], "#iron"))
    els.append(cube([4, 14, 4], [12, 19, 5], "#iron"))
    els.append(cube([4, 14, 11], [12, 19, 12], "#iron"))
    els.append(cube([4, 14, 5], [5, 19, 11], "#iron"))
    els.append(cube([11, 14, 5], [12, 19, 11], "#iron"))
    els.append(cube([5, 17.5 if brewing else 16.5, 5], [11, 17.5 if brewing else 16.5, 11], "#brew", faces="u", light=True))
    # two flasks and a book
    els.append(cube([12.5, 13, 1.5], [14.5, 17, 3.5], "#props", uvs={c: [0, 1, 4, 6] for c in "nsew"} | {"u": [8, 0, 10, 2], "d": [0, 0, 2, 2]}))
    els.append(cube([1.5, 13, 12.5], [3.5, 16, 14.5], "#props", uvs={c: [4, 1, 8, 6] for c in "nsew"} | {"u": [8, 0, 10, 2], "d": [4, 0, 6, 2]}))
    els.append(cube([1, 13, 1.5], [6, 14, 5.5], "#props", uvs={"u": [0, 8, 8, 12], "d": [0, 8, 8, 12], "n": [8, 8, 16, 9], "s": [8, 8, 16, 9],
                                                             "e": [8, 9, 16, 10], "w": [0, 8, 8, 9]}))
    if brewing:   # steam: two crossed planes above the brew
        steam = {"from": [3, 18, 8], "to": [13, 30, 8], "shade": False,
                 "faces": {"north": face("#steam"), "south": face("#steam")}}
        steam2 = {"from": [8, 18, 3], "to": [8, 30, 13], "shade": False,
                  "faces": {"east": face("#steam"), "west": face("#steam")}}
        els += [steam, steam2]
    return {
        "parent": "minecraft:block/block",
        "render_type": "minecraft:translucent",
        "textures": {
            "particle": "minecraft:block/dark_oak_planks",
            "wood": "minecraft:block/dark_oak_planks",
            "leg": "minecraft:block/stripped_dark_oak_log",
            "iron": "minecraft:block/cauldron_side",
            "brew": f"{NS}:block/alchemy_brew_boil" if brewing else f"{NS}:block/alchemy_brew",
            "steam": f"{NS}:block/alchemy_steam",
            "props": f"{NS}:block/alchemy_props",
        },
        "elements": els,
    }


def main():
    tex = f"{RES}/textures/block"
    brew_frames((70, 140, 90), (170, 230, 170), False).save(f"{tex}/alchemy_brew.png")
    brew_frames((110, 200, 130), (230, 255, 220), True).save(f"{tex}/alchemy_brew_boil.png")
    steam_frames().save(f"{tex}/alchemy_steam.png")
    props().save(f"{tex}/alchemy_props.png")
    write(f"{tex}/alchemy_brew.png.mcmeta", {"animation": {"frametime": 3, "interpolate": True}})
    write(f"{tex}/alchemy_brew_boil.png.mcmeta", {"animation": {"frametime": 2, "interpolate": True}})
    write(f"{tex}/alchemy_steam.png.mcmeta", {"animation": {"frametime": 2, "interpolate": True}})
    write(f"{RES}/models/block/alchemy_table.json", model(False))
    write(f"{RES}/models/block/alchemy_table_brewing.json", model(True))
    variants = {}
    for facing, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for brewing in ("false", "true"):
            v = {"model": f"{NS}:block/alchemy_table" + ("_brewing" if brewing == "true" else "")}
            if y:
                v["y"] = y
            variants[f"brewing={brewing},facing={facing}"] = v
    write(f"{RES}/blockstates/alchemy_table.json", {"variants": variants})
    # a preview of the textures, eight times larger
    sheet = Image.new("RGBA", (16 * 4 + 6, 16), (0, 0, 0, 0))
    for i, name in enumerate(["alchemy_brew", "alchemy_brew_boil", "alchemy_steam", "alchemy_props"]):
        sheet.alpha_composite(Image.open(f"{tex}/{name}.png").crop((0, 0, 16, 16)), (i * 18, 0))
    os.makedirs("assets-source/alchemy/previews", exist_ok=True)
    sheet.resize((sheet.width * 8, sheet.height * 8), Image.NEAREST).save("assets-source/alchemy/previews/table_textures.png")
    print("table model written")


if __name__ == "__main__":
    main()
