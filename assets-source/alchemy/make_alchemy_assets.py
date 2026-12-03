"""Alchemy (PLAN_SIMYA_DNA.md) item and block textures, item models, block model/state, loot and crafting recipes.

    python assets-source/alchemy/make_alchemy_assets.py        (from the project root)

16 x 16 pixel art drawn here cell by cell, so it can be redrawn and tuned. Writes only alchemy files.
"""
import json
import os

from PIL import Image

RES = "src/main/resources/assets/naruto_shinobi_nations"
DATA = "src/main/resources/data/naruto_shinobi_nations"
NS = "naruto_shinobi_nations"

GLASS, GLASS_D, STEEL, STEEL_D = (205, 228, 235, 200), (130, 165, 180, 255), (190, 194, 200, 255), (95, 100, 110, 255)
BLOOD, BLOOD_D, BLOOD_L = (150, 18, 30, 255), (90, 8, 18, 255), (210, 50, 60, 255)
OUT = (40, 30, 40, 255)


def canvas():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def px(img, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16:
        img.putpixel((x, y), c)


def syringe(fill, liquid=(BLOOD, BLOOD_D, BLOOD_L)):
    """A diagonal syringe: needle bottom-left, plunger top-right; the barrel fills from the needle end."""
    img = canvas()
    # needle
    for i in range(3):
        px(img, 1 + i, 14 - i, STEEL_D if i == 0 else STEEL)
    # barrel: 7 cells along the diagonal, 3 wide
    cells = [(4 + i, 11 - i) for i in range(7)]
    full = round(len(cells) * fill)
    for n, (x, y) in enumerate(cells):
        inside = n < full
        mid = liquid[0] if inside else GLASS
        px(img, x, y, mid)
        px(img, x - 1, y - 1, OUT)
        px(img, x + 1, y + 1, OUT)
        px(img, x, y - 1, liquid[2] if inside else GLASS)
        px(img, x + 1, y, liquid[1] if inside else GLASS_D)
    # finger flange and plunger
    for d in (-2, -1, 1, 2):
        px(img, 11 + d, 4 + d, STEEL_D)
    for i in range(3):
        px(img, 12 + i, 3 - i, STEEL)
    px(img, 15, 0, STEEL_D)
    px(img, 14, 0, STEEL_D)
    px(img, 15, 1, STEEL_D)
    return img


def vial(liquid, light, dark, cork=(140, 95, 55, 255), helix=None):
    img = canvas()
    for y in range(3, 15):
        for x in range(5, 11):
            edge = x in (5, 10) or y == 14
            if edge:
                px(img, x, y, OUT)
            elif y >= 6:
                px(img, x, y, light if x == 6 else (dark if x == 9 else liquid))
            else:
                px(img, x, y, GLASS)
    for x in range(5, 11):
        px(img, x, 2, cork)
        px(img, x, 1, cork if 6 <= x <= 9 else (0, 0, 0, 0))
    if helix:
        for y in range(7, 14):
            px(img, 7 + (y % 2), y, helix)
            px(img, 8 - (y % 2), y, (255, 255, 255, 180))
    return img


def pile(top, mid, low):
    img = canvas()
    rows = [(7, 9), (5, 11), (4, 12), (3, 13), (2, 14), (2, 14)]
    for i, (a, b) in enumerate(rows):
        y = 9 + i
        for x in range(a, b):
            c = top if i < 2 else (mid if i < 4 else low)
            if (x * 7 + y * 3) % 5 == 0:
                c = (255, 255, 255, 255)
            px(img, x, y, c)
    return img


def crystal():
    img = canvas()
    blue, light, dark = (60, 120, 230, 255), (150, 210, 255, 255), (25, 50, 140, 255)
    shape = {2: (7, 9), 3: (6, 10), 4: (5, 11), 5: (5, 11), 6: (4, 12), 7: (4, 12), 8: (4, 12),
             9: (5, 11), 10: (5, 11), 11: (6, 10), 12: (6, 10), 13: (7, 9)}
    for y, (a, b) in shape.items():
        for x in range(a, b):
            px(img, x, y, light if x < 7 else (dark if x > 9 else blue))
    px(img, 6, 5, (255, 255, 255, 255))
    return img


def book(cover, edge, mark):
    img = canvas()
    for y in range(2, 15):
        for x in range(3, 13):
            px(img, x, y, cover)
        px(img, 13, y, (235, 225, 200, 255))
        px(img, 2, y, edge)
    for y in range(5, 11):
        for x in range(6, 10):
            if abs(x - 7.5) + abs(y - 7.5) < 3:
                px(img, x, y, mark)
    return img


def wood_side():
    img = canvas()
    for y in range(16):
        for x in range(16):
            base = (96, 62, 38) if (y // 4) % 2 else (110, 72, 44)
            if x in (0, 15) or y in (0, 15):
                base = (60, 38, 24)
            px(img, x, y, base + (255,))
    for x in range(2, 14, 3):   # shelf of little bottles
        px(img, x, 6, (150, 18, 30, 255))
        px(img, x, 5, (205, 228, 235, 255))
        px(img, x + 1, 6, (60, 120, 230, 255))
    return img


def table_top():
    img = canvas()
    for y in range(16):
        for x in range(16):
            c = (124, 84, 52) if (x + y) % 7 else (104, 70, 44)
            if x in (0, 15) or y in (0, 15):
                c = (60, 38, 24)
            px(img, x, y, c + (255,))
    for (x, y) in [(4, 4), (5, 4), (4, 5), (11, 10), (10, 11), (11, 11), (12, 11)]:
        px(img, x, y, BLOOD)   # old stains
    for y in range(6, 10):     # a flask
        for x in range(7, 10):
            px(img, x, y, (60, 120, 230, 255) if y > 7 else (205, 228, 235, 255))
    return img


MASK = ((236, 236, 236, 255), (176, 176, 176, 255), (255, 255, 255, 255))   # mid, dark, light: tinted per clan in game


def liquid_mask(img):
    """Only the pixels drawn in the MASK colours: the liquid layer (layer1) the game tints with the clan's colour."""
    out = canvas()
    for y in range(16):
        for x in range(16):
            if img.getpixel((x, y)) in MASK:
                out.putpixel((x, y), img.getpixel((x, y)))
    return out


def save(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2)


def item_model(name, texture=None, extra=None):
    model = {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{texture or name}"}}
    if extra:
        model.update(extra)
    write(f"{RES}/models/item/{name}.json", model)


def main():
    tex = f"{RES}/textures/item"
    for stage in range(4):
        save(syringe(stage / 3), f"{tex}/empty_syringe{'' if stage == 0 else f'_fill_{stage}'}.png")
    save(syringe(1, ((70, 160, 90, 255), (30, 90, 50, 255), (140, 230, 160, 255))), f"{tex}/dna_serum.png")
    save(vial(BLOOD, BLOOD_L, BLOOD_D), f"{tex}/blood_sample.png")
    save(vial((60, 170, 160, 255), (150, 240, 220, 255), (20, 90, 90, 255), helix=(230, 60, 90, 255)), f"{tex}/dna_essence.png")
    save(pile((245, 245, 240, 255), (215, 215, 205, 255), (180, 180, 170, 255)), f"{tex}/separating_salt.png")
    save(crystal(), f"{tex}/chakra_catalyst.png")
    save(book((110, 60, 35, 255), (70, 35, 20, 255), BLOOD), f"{tex}/alchemy_notebook.png")
    save(book((30, 25, 35, 255), (200, 160, 60, 255), (220, 180, 70, 255)), f"{tex}/alchemy_codex.png")
    block = f"{RES}/textures/block"
    save(table_top(), f"{block}/alchemy_table_top.png")
    save(wood_side(), f"{block}/alchemy_table_side.png")

    item_model("empty_syringe", extra={"overrides": [
        {"predicate": {f"{NS}:fill": round(stage / 3, 2) - 0.01}, "model": f"{NS}:item/empty_syringe_fill_{stage}"}
        for stage in (1, 2, 3)]})
    for stage in (1, 2, 3):
        item_model(f"empty_syringe_fill_{stage}")
    # the clan-coloured liquid: a grey mask over the drawing, tinted in game (GeneticData.color)
    save(liquid_mask(syringe(1, MASK)), f"{tex}/dna_serum_liquid.png")
    save(liquid_mask(vial(MASK[0], MASK[2], MASK[1])), f"{tex}/blood_sample_liquid.png")
    save(liquid_mask(vial(MASK[0], MASK[2], MASK[1], helix=(230, 60, 90, 255))), f"{tex}/dna_essence_liquid.png")
    for name in ("dna_serum", "blood_sample", "dna_essence"):
        write(f"{RES}/models/item/{name}.json", {"parent": "minecraft:item/generated",
                                                  "textures": {"layer0": f"{NS}:item/{name}", "layer1": f"{NS}:item/{name}_liquid"}})
    for name in ("separating_salt", "chakra_catalyst", "alchemy_notebook", "alchemy_codex"):
        item_model(name)

    write(f"{RES}/models/block/alchemy_table.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
        "top": f"{NS}:block/alchemy_table_top", "side": f"{NS}:block/alchemy_table_side", "bottom": "minecraft:block/oak_planks"}})
    write(f"{RES}/models/item/alchemy_table.json", {"parent": f"{NS}:block/alchemy_table"})
    write(f"{RES}/blockstates/alchemy_table.json", {"variants": {"": {"model": f"{NS}:block/alchemy_table"}}})
    write(f"{DATA}/loot_tables/blocks/alchemy_table.json", {"type": "minecraft:block", "pools": [{"rolls": 1,
        "entries": [{"type": "minecraft:item", "name": f"{NS}:alchemy_table"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

    write(f"{DATA}/recipes/empty_syringe.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
        "ingredients": [{"item": "minecraft:glass_bottle"}, {"item": "minecraft:iron_ingot"}],
        "result": {"item": f"{NS}:empty_syringe", "count": 2}})
    write(f"{DATA}/recipes/alchemy_table.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
        "ingredients": [{"item": "minecraft:brewing_stand"}, {"item": "minecraft:crafting_table"}, {"item": "minecraft:glass_bottle"}],
        "result": {"item": f"{NS}:alchemy_table"}})
    write(f"{DATA}/recipes/alchemy_notebook.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
        "ingredients": [{"item": "minecraft:book"}, {"item": "minecraft:glass_bottle"}],
        "result": {"item": f"{NS}:alchemy_notebook"}})
    print("alchemy assets written")


if __name__ == "__main__":
    main()
