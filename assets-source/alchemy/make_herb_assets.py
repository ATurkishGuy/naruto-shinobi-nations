"""The Herb Way's plants (PLAN_SIMYA_FAZ4.md part 7): block textures (16 x 16, drawn here), cross models, blockstates,
item models, loot tables, where they grow (configured/placed features and Forge biome modifiers) and their language
lines. Alchemy Soil too.

    python assets-source/alchemy/make_herb_assets.py        (from the project root)

Preview: assets-source/alchemy/previews/herbs.png.
"""
import json
import math
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from make_pill_assets import set_lang, write  # noqa: E402

RES = "src/main/resources/assets/naruto_shinobi_nations"
DATA = "src/main/resources/data/naruto_shinobi_nations"
NS = "naruto_shinobi_nations"


def canvas():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def px(img, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16:
        img.putpixel((int(x), int(y)), c)


def stem(img, x, top, color=(58, 120, 52, 255)):
    for y in range(top, 16):
        px(img, x, y, color)


def moonflower(open_):
    img = canvas()
    stem(img, 8, 7)
    for (x, y) in ((6, 12), (5, 11), (10, 13), (11, 12)):   # two leaves
        px(img, x, y, (70, 140, 62, 255))
    if not open_:   # a closed pale bud
        for (x, y, c) in ((7, 4, 0), (8, 3, 0), (8, 4, 1), (9, 4, 0), (7, 5, 1), (8, 5, 1), (9, 5, 1), (8, 6, 2)):
            px(img, x, y, [(170, 190, 220, 255), (140, 160, 200, 255), (90, 120, 80, 255)][c])
        return img
    petal, edge, heart = (214, 232, 255, 255), (140, 182, 245, 255), (255, 236, 140, 255)
    for y in range(0, 10):   # five rounded petals: inside a disc, cut between the petals
        for x in range(3, 14):
            dx, dy = x + 0.5 - 8, y + 0.5 - 5
            d = math.hypot(dx, dy)
            if d > 4.4:
                continue
            a = math.atan2(dy, dx) + math.pi / 2
            if math.cos(5 * a) < -0.45 and d > 1.8:
                continue
            px(img, x, y, edge if d > 3.4 else petal)
    return img


def red_moss():
    img = canvas()
    rnd = random.Random(5)
    for x in range(1, 15):
        h = 3 + rnd.randrange(4)
        for y in range(16 - h, 16):
            dark = y > 13
            px(img, x, y, (118, 22, 30, 255) if dark else (168, 40, 46, 255))
        px(img, x, 16 - h, (214, 86, 82, 255))
        if rnd.random() < 0.3:
            px(img, x, 15 - h, (230, 120, 110, 255))
    return img


def crystal(base, light, dark, spikes):
    img = canvas()
    for (cx, h, w) in spikes:
        for y in range(16 - h, 16):
            k = (y - (16 - h)) / h
            half = max(0, round(w * min(1.0, k * 2.2)))
            for x in range(cx - half, cx + half + 1):
                c = light if x == cx - half else dark if x == cx + half else base
                px(img, x, y, c)
        px(img, cx, 16 - h, light)
    return img


def wind_grass():
    img = canvas()
    for (x0, h, bend, c) in ((4, 12, 3, 0), (7, 15, -2, 1), (9, 13, 3, 0), (12, 10, -3, 1), (6, 9, 2, 0)):
        for i in range(h):
            y = 15 - i
            x = x0 + bend * (i / h) ** 2
            px(img, x, y, [(150, 200, 120, 255), (190, 225, 160, 255)][c])
            if i == h - 1:
                px(img, x + (1 if bend > 0 else -1), y, (220, 240, 200, 255))
    return img


def sand_rose():
    img = canvas()
    stem(img, 8, 11, (150, 120, 70, 255))
    rows = [(6, 3, (232, 196, 140, 255)), (7, 5, (214, 172, 112, 255)), (8, 7, (196, 150, 92, 255)), (9, 7, (214, 172, 112, 255)),
            (10, 5, (176, 132, 80, 255))]
    for (y, w, c) in rows:
        for x in range(8 - w // 2, 8 + w // 2 + 1):
            px(img, x, y, c)
    for (x, y) in ((7, 7), (9, 8), (6, 9), (10, 9), (8, 9)):
        px(img, x, y, (150, 108, 64, 255))
    px(img, 8, 6, (250, 220, 170, 255))
    return img


def shadow_mushroom():
    img = canvas()
    for y in range(9, 16):
        px(img, 7, y, (210, 200, 215, 255))
        px(img, 8, y, (180, 170, 190, 255))
    cap = [(4, 5, 11), (5, 4, 12), (6, 3, 12), (7, 3, 12), (8, 4, 11)]
    for (y, a, b) in cap:
        for x in range(a, b + 1):
            px(img, x, y, (70, 34, 96, 255) if y < 7 else (46, 20, 66, 255))
    for (x, y) in ((6, 5), (10, 5), (8, 4), (5, 7), (11, 7)):
        px(img, x, y, (238, 232, 245, 255))
    return img


def soil(top):
    img = Image.new("RGBA", (16, 16))
    rnd = random.Random(11 if top else 12)
    for y in range(16):
        for x in range(16):
            base = (74, 52, 38) if top else (110, 78, 54)
            k = 0.85 + rnd.random() * 0.3
            img.putpixel((x, y), tuple(int(c * k) for c in base) + (255,))
    for _ in range(14 if top else 6):   # salt and chakra glints in the soil
        x, y = rnd.randrange(16), rnd.randrange(16 if top else 16)
        if not top and y < 4:
            continue
        img.putpixel((x, y), rnd.choice([(220, 230, 240, 255), (120, 170, 230, 255)]))
    if not top:   # a darker, richer band at the top of the side
        for y in range(3):
            for x in range(16):
                img.putpixel((x, y), (66 + (x * 7) % 12, 46, 34, 255))
    return img


HERBS = {
    "moonflower": None,
    "red_moss": red_moss,
    "chakra_crystal": lambda: crystal((86, 150, 230, 255), (190, 225, 255, 255), (40, 80, 160, 255), [(8, 12, 2), (4, 7, 1), (12, 8, 1)]),
    "wind_grass": wind_grass,
    "sand_rose": sand_rose,
    "shadow_mushroom": shadow_mushroom,
    "salt_crystal": lambda: crystal((236, 238, 240, 255), (255, 255, 255, 255), (180, 190, 200, 255), [(6, 6, 2), (10, 8, 2), (3, 4, 1), (13, 4, 1)]),
}

# where each grows: biomes (a tag "#..." or a list), surface or cave, how often
GROWS = {
    "moonflower": (["minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow", "minecraft:flower_forest"], "surface", 12),
    "wind_grass": ("#minecraft:is_mountain", "surface", 8),
    "sand_rose": (["minecraft:desert"], "surface", 16),
    "shadow_mushroom": (["minecraft:dark_forest"], "surface", 6),
    "salt_crystal": ("#minecraft:is_beach", "surface", 6),
    "red_moss": ("#minecraft:is_overworld", "cave", (-40, 50, 5)),
    "chakra_crystal": ("#minecraft:is_overworld", "cave", (-60, 0, 3)),
}

LANG = {
    "block.{ns}.moonflower": ("Ay Çiçeği", "Moonflower"),
    "block.{ns}.red_moss": ("Kızıl Yosun", "Red Moss"),
    "block.{ns}.chakra_crystal": ("Çakra Kristali", "Chakra Crystal"),
    "block.{ns}.wind_grass": ("Rüzgar Otu", "Wind Grass"),
    "block.{ns}.sand_rose": ("Kum Gülü", "Sand Rose"),
    "block.{ns}.shadow_mushroom": ("Gölge Mantarı", "Shadow Mushroom"),
    "block.{ns}.salt_crystal": ("Tuz Kristali", "Salt Crystal"),
    "block.{ns}.alchemy_soil": ("Simya Toprağı", "Alchemy Soil"),
    "item.{ns}.mystery_bottle": ("Bilinmeyen Şişe", "Mystery Bottle"),
    "text.{ns}.alchemy.recipe.alchemy_soil": ("Simya Toprağı", "Alchemy Soil"),
    "text.{ns}.alchemy.riddle.alchemy_soil": (
        "Bir avuç toprak, bir iskeletin tozu ve kanı ayıran tuz: simya bitkileri yalnız bunun üstünde çoğalır. Bitkiyi üstüne dik, yanına bir parça daha koy, bekle.",
        "A handful of dirt, a skeleton's dust and the salt that parts blood: alchemy herbs multiply only on this. Plant a herb on it, lay another piece beside it, wait."),
    "text.{ns}.tooltip.alchemy.mystery_bottle": (
        "Ne olduğu belli değil. İçersen görürsün... ya da Simya Masası'na tek başına koyup Karıştır'a bas.",
        "Nobody knows what it is. Drink it and see... or put it alone in an Alchemy Table and press Mix."),
    "text.{ns}.message.alchemy.identified": ("Şişedeki: %s. Tarifi defterine yazıldı.", "In the bottle: %s. Its recipe is in your notebook."),
    "text.{ns}.message.alchemy.mystery_was": ("Şişeden %s çıktı.", "The bottle held %s."),
    "text.{ns}.message.alchemy.mystery_bad": ("Şişeden %s çıktı... ama midene oturmadı.", "The bottle held %s... and it did not sit well."),
}


def main():
    tex = f"{RES}/textures/block"
    sheet = Image.new("RGBA", (18 * 10, 16), (0, 0, 0, 0))
    images = {"moonflower_closed": moonflower(False), "moonflower_open": moonflower(True)}
    for key, draw in HERBS.items():
        if draw:
            images[key] = draw()
    images["alchemy_soil_top"] = soil(True)
    images["alchemy_soil_side"] = soil(False)
    for i, (name, img) in enumerate(images.items()):
        img.save(f"{tex}/{name}.png")
        sheet.alpha_composite(img, (i * 18, 0))
    sheet.resize((sheet.width * 8, sheet.height * 8), Image.NEAREST).save("assets-source/alchemy/previews/herbs.png")

    for key in HERBS:
        textures = ["moonflower_closed", "moonflower_open"] if key == "moonflower" else [key]
        for t in textures:
            write(f"{RES}/models/block/{t}.json", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout",
                                                    "textures": {"cross": f"{NS}:block/{t}"}})
        if key == "moonflower":
            write(f"{RES}/blockstates/{key}.json", {"variants": {"open=false": {"model": f"{NS}:block/moonflower_closed"},
                                                                 "open=true": {"model": f"{NS}:block/moonflower_open"}}})
        else:
            write(f"{RES}/blockstates/{key}.json", {"variants": {"": {"model": f"{NS}:block/{key}"}}})
        write(f"{RES}/models/item/{key}.json", {"parent": "minecraft:item/generated",
                                                "textures": {"layer0": f"{NS}:block/{textures[-1]}"}})
        write(f"{DATA}/loot_tables/blocks/{key}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
            {"type": "minecraft:item", "name": f"{NS}:{key}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
        biomes, where, often = GROWS[key]
        state = {"Name": f"{NS}:{key}"}
        if key == "moonflower":
            state["Properties"] = {"open": "false"}
        write(f"{DATA}/worldgen/configured_feature/{key}.json", {"type": "minecraft:random_patch", "config": {
            "tries": 20 if where == "surface" else 14, "xz_spread": 5 if where == "surface" else 4, "y_spread": 2,
            "feature": {"feature": {"type": "minecraft:simple_block", "config": {"to_place": {"type": "minecraft:simple_state_provider", "state": state}}},
                        "placement": [{"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}}]}}})
        if where == "surface":
            placement = [{"type": "minecraft:rarity_filter", "chance": often}, {"type": "minecraft:in_square"},
                         {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"}, {"type": "minecraft:biome"}]
        else:
            low, high, count = often
            placement = [{"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"},
                         {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": low},
                                                                        "max_inclusive": {"absolute": high}}},
                         {"type": "minecraft:environment_scan", "direction_of_search": "down", "max_steps": 12,
                          "target_condition": {"type": "minecraft:solid"},
                          "allowed_search_condition": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}},
                         {"type": "minecraft:random_offset", "xz_spread": 0, "y_spread": 1}, {"type": "minecraft:biome"}]
        write(f"{DATA}/worldgen/placed_feature/{key}.json", {"feature": f"{NS}:{key}", "placement": placement})
        write(f"{DATA}/forge/biome_modifier/{key}.json", {"type": "forge:add_features", "biomes": biomes,
                                                          "features": f"{NS}:{key}", "step": "vegetal_decoration"})

    write(f"{RES}/models/block/alchemy_soil.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
        "top": f"{NS}:block/alchemy_soil_top", "side": f"{NS}:block/alchemy_soil_side", "bottom": "minecraft:block/dirt"}})
    write(f"{RES}/blockstates/alchemy_soil.json", {"variants": {"": {"model": f"{NS}:block/alchemy_soil"}}})
    write(f"{RES}/models/item/alchemy_soil.json", {"parent": f"{NS}:block/alchemy_soil"})
    write(f"{DATA}/loot_tables/blocks/alchemy_soil.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:item", "name": f"{NS}:alchemy_soil"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    # the Mystery Bottle: a dark, swirling flask
    bottle = canvas()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x + 0.5 - 8, y + 0.5 - 10.5)
            if d <= 4.6:
                swirl = math.sin((x - y) * 0.9) * 0.5 + 0.5
                bottle.putpixel((x, y), (int(70 + 80 * swirl), int(30 + 30 * swirl), int(110 + 90 * swirl), 255))
            elif d <= 5.5:
                bottle.putpixel((x, y), (40, 28, 30, 255))
    for y in range(2, 7):
        for x in (7, 8):
            bottle.putpixel((x, y), (190, 215, 230, 150))
        bottle.putpixel((6, y), (40, 28, 30, 255))
        bottle.putpixel((9, y), (40, 28, 30, 255))
    for x in range(6, 10):
        bottle.putpixel((x, 1), (140, 95, 55, 255))
    for (x, y) in ((6, 9), (7, 8)):
        bottle.putpixel((x, y), (230, 200, 255, 255))
    for (x, y) in ((8, 10), (8, 11), (9, 11)):   # a question mark's dot and hook, faint
        bottle.putpixel((x, y), (235, 220, 120, 255))
    bottle.save(f"{RES}/textures/item/mystery_bottle.png")
    write(f"{RES}/models/item/mystery_bottle.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/mystery_bottle"}})

    tr, en = {}, {}
    for key, (t, e) in LANG.items():
        tr[key.format(ns=NS)] = t
        en[key.format(ns=NS)] = e
    set_lang(f"{RES}/lang/tr_tr.json", tr)
    set_lang(f"{RES}/lang/en_us.json", en)
    print("herbs", len(HERBS), "textures", len(images), "lang", len(tr))


if __name__ == "__main__":
    main()
