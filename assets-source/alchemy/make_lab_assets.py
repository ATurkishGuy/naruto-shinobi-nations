"""The alchemist's laboratory (PLAN_SIMYA_FAZ4.md part 8): five module blocks around the Alchemy Table. Block models
(elements, mostly vanilla textures so they sit well in the world), blockstates (facing; the Drying Rack shows how
many bundles hang and whether they are dry), a few drawn textures, item models, loot tables, crafting recipes and
language lines.

    python assets-source/alchemy/make_lab_assets.py        (from the project root)
"""
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from make_pill_assets import set_lang, write  # noqa: E402

RES = "src/main/resources/assets/naruto_shinobi_nations"
DATA = "src/main/resources/data/naruto_shinobi_nations"
NS = "naruto_shinobi_nations"
FACINGS = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def box(fr, to, tex, faces="nsewud", uv=None, light=False):
    names = {"n": "north", "s": "south", "e": "east", "w": "west", "u": "up", "d": "down"}
    el = {"from": fr, "to": to, "faces": {}}
    for c in faces:
        f = {"texture": tex}
        if uv and c in uv:
            f["uv"] = uv[c]
        el["faces"][names[c]] = f
    if light:
        el["forge_data"] = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}
    return el


def model(textures, elements, translucent=False):
    return {"parent": "minecraft:block/block", "render_type": "minecraft:translucent" if translucent else "minecraft:cutout",
            "textures": {"particle": next(iter(textures.values())), **textures}, "elements": elements}


# ---------------------------------------------------------------- drawn textures

def cabinet_front():
    """A frosted glass door in a steel frame, nine red tubes on three shelves behind it."""
    img = Image.new("RGBA", (16, 16), (200, 206, 212, 255))
    rnd = random.Random(4)
    for y in range(2, 14):
        for x in range(2, 14):
            frost = 200 + rnd.randrange(30)
            img.putpixel((x, y), (int(frost * 0.75), int(frost * 0.88), frost, 255))
    for row in range(3):
        y0 = 3 + row * 4
        for x in range(2, 14):
            img.putpixel((x, y0 + 3), (150, 160, 170, 255))   # a shelf
        for col in range(3):
            x = 4 + col * 4
            for y in range(y0, y0 + 3):
                img.putpixel((x, y), (150, 20, 34, 255) if y > y0 else (235, 240, 245, 255))
                img.putpixel((x + 1, y), (190, 40, 50, 255) if y > y0 else (235, 240, 245, 255))
    for i in range(16):   # the frame and a handle
        for (x, y) in ((i, 0), (i, 15), (0, i), (15, i), (i, 1), (1, i), (14, i), (i, 14)):
            img.putpixel((x, y), (120, 126, 134, 255) if x in (0, 15) or y in (0, 15) else (165, 172, 180, 255))
    for y in range(6, 10):
        img.putpixel((12, y), (60, 64, 70, 255))
    return img


def bundle(dry):
    """A bundle of herbs hanging head down from a string."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    leaf = [(176, 140, 80, 255), (140, 104, 58, 255), (200, 168, 104, 255)] if dry else [(86, 160, 70, 255), (58, 120, 50, 255), (130, 200, 100, 255)]
    for y in range(0, 4):
        img.putpixel((7, y), (220, 210, 190, 255))
        img.putpixel((8, y), (200, 190, 170, 255))
    for y in range(4, 6):
        for x in range(6, 10):
            img.putpixel((x, y), (120, 90, 60, 255))   # the tie
    for y in range(6, 16):
        half = 1 + (y - 6) // 3
        for x in range(8 - half - 1, 8 + half + 1):
            img.putpixel((x, y), leaf[(x + y) % 3])
    return img


def jars():
    """An atlas of jar contents: four colours in four 4x8 cells, glass lids on top."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    colors = [(90, 160, 220), (200, 60, 60), (230, 200, 90), (120, 70, 160)]
    for i, c in enumerate(colors):
        for y in range(2, 8):
            for x in range(i * 4, i * 4 + 4):
                k = 1.15 if x == i * 4 else 0.8 if x == i * 4 + 3 else 1.0
                img.putpixel((x, y), tuple(min(255, int(v * k)) for v in c) + (255,))
        for x in range(i * 4, i * 4 + 4):
            img.putpixel((x, 0), (150, 105, 60, 255))
            img.putpixel((x, 1), (205, 230, 238, 255))
    for x in range(16):   # the bottom half: labels on paper
        for y in range(8, 16):
            img.putpixel((x, y), (236, 226, 200, 255) if (x % 4) not in (0, 3) else (205, 230, 238, 255))
    return img


def pills_tray():
    img = Image.new("RGBA", (16, 16), (120, 84, 50, 255))
    rnd = random.Random(9)
    for _ in range(10):
        x, y = rnd.randrange(1, 15), rnd.randrange(1, 15)
        for (dx, dy) in ((0, 0), (1, 0), (0, 1), (1, 1)):
            if x + dx < 16 and y + dy < 16:
                img.putpixel((x + dx, y + dy), (200, 160, 90, 255) if (dx + dy) else (240, 210, 150, 255))
    return img


# ---------------------------------------------------------------- the models

WOOD, LOG, COPPER, GLASS, IRON = "minecraft:block/dark_oak_planks", "minecraft:block/stripped_dark_oak_log", \
    "minecraft:block/copper_block", "minecraft:block/glass", "minecraft:block/iron_block"


def distiller():
    t = {"copper": COPPER, "glass": GLASS, "brew": f"{NS}:block/alchemy_brew", "oak": WOOD}
    e = [box([2, 0, 2], [14, 2, 14], "#oak"),
         box([5, 2.5, 5], [9, 6.5, 9], "#brew", light=True),
         box([4, 2, 4], [10, 8, 10], "#glass"),
         box([6, 8, 6], [8, 12, 8], "#glass"),
         box([7.5, 11, 6.5], [13, 12, 7.5], "#copper"),
         box([11.5, 2, 5.5], [13.5, 12, 7.5], "#copper"),
         box([11, 2, 10], [13, 5, 12], "#glass"),
         box([11.5, 2, 10.5], [12.5, 4, 11.5], "#brew", light=True)]
    return model(t, e, translucent=True)


def cold_cabinet():
    t = {"iron": IRON, "front": f"{NS}:block/cold_cabinet_front"}
    e = [box([1, 0, 2], [15, 15, 15], "#iron", faces="sewud"),
         box([1, 0, 2], [15, 15, 15], "#front", faces="n")]
    return model(t, e)


def pill_press():
    t = {"oak": WOOD, "log": LOG, "iron": IRON, "tray": f"{NS}:block/pill_press_tray"}
    e = [box([2, 0, 2], [14, 3, 14], "#oak"),
         box([5, 3, 5], [11, 3.5, 11], "#tray", faces="u"),
         box([2, 3, 7], [4, 15, 9], "#log"), box([12, 3, 7], [14, 15, 9], "#log"),
         box([2, 13, 6.5], [14, 15, 9.5], "#oak"),
         box([7.5, 7, 7.5], [8.5, 13, 8.5], "#iron"),
         box([5, 6, 5], [11, 7, 11], "#iron"),
         box([6, 15, 7.5], [10, 16, 8.5], "#iron")]
    return model(t, e)


def drying_rack_base():
    t = {"log": LOG, "oak": WOOD}
    e = [box([1, 0, 7], [2.5, 16, 9], "#log"), box([13.5, 0, 7], [15, 16, 9], "#log"),
         box([1, 14, 7.5], [15, 15, 8.5], "#oak"), box([1, 0, 5], [2.5, 1, 11], "#oak"), box([13.5, 0, 5], [15, 1, 11], "#oak")]
    return model(t, e)


def drying_rack_bundle(i, dry):
    x = 3 + i * 3
    tex = f"{NS}:block/herb_bundle_{'dry' if dry else 'fresh'}"
    plane1 = {"from": [x, 5, 8], "to": [x + 2.5, 14, 8], "shade": False,
              "faces": {"north": {"texture": "#b", "uv": [5, 0, 11, 16]}, "south": {"texture": "#b", "uv": [5, 0, 11, 16]}}}
    plane2 = {"from": [x + 1.25, 5, 6.75], "to": [x + 1.25, 14, 9.25], "shade": False,
              "faces": {"east": {"texture": "#b", "uv": [5, 0, 11, 16]}, "west": {"texture": "#b", "uv": [5, 0, 11, 16]}}}
    return {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"particle": tex, "b": tex},
            "elements": [plane1, plane2]}


def jar_shelf():
    t = {"oak": WOOD, "jars": f"{NS}:block/lab_jars", "glass": GLASS}
    e = [box([1, 0, 13], [15, 16, 15], "#oak"), box([1, 0, 9], [2, 16, 13], "#oak"), box([14, 0, 9], [15, 16, 13], "#oak"),
         box([2, 0, 9], [14, 1, 13], "#oak"), box([2, 7, 9], [14, 8, 13], "#oak"), box([1, 15, 9], [15, 16, 15], "#oak")]
    for shelf_y in (1, 8):
        for i in range(3):
            x = 3 + i * 4
            c = (i + (shelf_y > 1) * 2) % 4
            e.append(box([x, shelf_y, 10], [x + 2.5, shelf_y + 4, 12.5], "#jars",
                         uv={k: [c * 4, 0, c * 4 + 4, 8] for k in "nsew"} | {"u": [c * 4, 0, c * 4 + 4, 1], "d": [c * 4, 7, c * 4 + 4, 8]}))
    return model(t, e)


MODULES = {"distiller": distiller, "cold_cabinet": cold_cabinet, "pill_press": pill_press, "jar_shelf": jar_shelf}

RECIPES = {
    "distiller": ([" G ", "GBG", "CCC"], {"G": {"item": "minecraft:glass"}, "B": {"item": "minecraft:brewing_stand"}, "C": {"item": "minecraft:copper_ingot"}}),
    "cold_cabinet": (["III", "GPI", "III"], {"I": {"item": "minecraft:iron_ingot"}, "G": {"item": "minecraft:glass"}, "P": {"item": "minecraft:packed_ice"}}),
    "pill_press": (["LIL", "L L", "PPP"], {"L": {"tag": "minecraft:logs"}, "I": {"item": "minecraft:iron_ingot"}, "P": {"tag": "minecraft:planks"}}),
    "drying_rack": (["SSS", "T T", "S S"], {"S": {"item": "minecraft:stick"}, "T": {"item": "minecraft:string"}}),
    "jar_shelf": (["PPP", "BBB", "PPP"], {"P": {"tag": "minecraft:planks"}, "B": {"item": "minecraft:glass_bottle"}}),
}

LANG = {
    "block.{ns}.distiller": ("Damıtıcı", "Distiller"),
    "block.{ns}.cold_cabinet": ("Soğuk Kasa", "Cold Cabinet"),
    "block.{ns}.pill_press": ("Hap Presi", "Pill Press"),
    "block.{ns}.drying_rack": ("Kurutma Askısı", "Drying Rack"),
    "block.{ns}.jar_shelf": ("Kavanoz Rafı", "Jar Shelf"),
    "text.{ns}.screen.alchemy.lab.distiller": ("Haplar ve özler 5 daha saf çıkar.", "Pills and essences come out 5 purer."),
    "text.{ns}.screen.alchemy.lab.cold_cabinet": ("İçindeki 9 kan tüpü bozulmaz.", "The 9 blood tubes inside never go off."),
    "text.{ns}.screen.alchemy.lab.pill_press": ("Bir karışımdan 2 hap çıkar (Usta: 3).", "One mix makes 2 pills (Master: 3)."),
    "text.{ns}.screen.alchemy.lab.drying_rack": ("Asılan bitki yarım günde kurur; özleri birer güçlenir.", "Herbs hung on it dry in half a day; each essence grows by one."),
    "text.{ns}.screen.alchemy.lab.jar_shelf": ("Gösteriş için. Bir simyacının dükkânı böyle görünür.", "For show. This is what an alchemist's shop looks like."),
    "text.{ns}.screen.alchemy.lab_here": ("Masanın yakınında (4 blok)", "Near the table (4 blocks)"),
    "text.{ns}.screen.alchemy.lab_missing": ("Yok: masanın 4 blok yakınına koy", "Missing: place it within 4 blocks of the table"),
    "text.{ns}.screen.alchemy.lab_full": ("Tam Laboratuvar: +3 saflık", "Full Laboratory: +3 purity"),
    "text.{ns}.tooltip.alchemy.dried": ("Kurutulmuş: her özü bir güçlü", "Dried: every essence one stronger"),
}


def main():
    tex = f"{RES}/textures/block"
    cabinet_front().save(f"{tex}/cold_cabinet_front.png")
    bundle(False).save(f"{tex}/herb_bundle_fresh.png")
    bundle(True).save(f"{tex}/herb_bundle_dry.png")
    jars().save(f"{tex}/lab_jars.png")
    pills_tray().save(f"{tex}/pill_press_tray.png")

    for key, make in MODULES.items():
        write(f"{RES}/models/block/{key}.json", make())
        write(f"{RES}/blockstates/{key}.json", {"variants": {f"facing={f}": ({"model": f"{NS}:block/{key}", "y": y} if y else {"model": f"{NS}:block/{key}"})
                                                             for f, y in FACINGS}})
    write(f"{RES}/models/block/drying_rack.json", drying_rack_base())
    for i in range(4):
        for dry in (False, True):
            write(f"{RES}/models/block/drying_rack_bundle_{i}_{'dry' if dry else 'fresh'}.json", drying_rack_bundle(i, dry))
    parts = []
    for f, y in FACINGS:
        rot = {"y": y} if y else {}
        parts.append({"when": {"facing": f}, "apply": {"model": f"{NS}:block/drying_rack", **rot}})
        for i in range(4):
            hanging = "|".join(str(n) for n in range(i + 1, 5))
            for dry in (False, True):
                parts.append({"when": {"facing": f, "hanging": hanging, "dry": str(dry).lower()},
                              "apply": {"model": f"{NS}:block/drying_rack_bundle_{i}_{'dry' if dry else 'fresh'}", **rot}})
    write(f"{RES}/blockstates/drying_rack.json", {"multipart": parts})

    for key in list(MODULES) + ["drying_rack"]:
        write(f"{RES}/models/item/{key}.json", {"parent": f"{NS}:block/{key}"})
        write(f"{DATA}/loot_tables/blocks/{key}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
            {"type": "minecraft:item", "name": f"{NS}:{key}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
        pattern, keys = RECIPES[key]
        write(f"{DATA}/recipes/{key}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern, "key": keys,
                                             "result": {"item": f"{NS}:{key}"}})

    tr, en = {}, {}
    for key, (t, e) in LANG.items():
        tr[key.format(ns=NS)] = t
        en[key.format(ns=NS)] = e
    set_lang(f"{RES}/lang/tr_tr.json", tr)
    set_lang(f"{RES}/lang/en_us.json", en)
    print("lab modules written:", len(MODULES) + 1)


if __name__ == "__main__":
    main()
