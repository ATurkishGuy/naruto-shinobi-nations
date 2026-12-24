"""The Ōtsutsuki line's inventory picture (user, 9 Dec 2026: no "X's line" text, the line just comes, shown in Japanese
like the Hyoton 氷 and Fire 火 octagons). The clan scroll shows the octagon of the player's own line (item property
"lineage", ClientModEvents). 128 px, hard pixel edges like the 64 px element octagons.
Run from the project root: python assets-source/jutsu/clan-emblems/make_otsutsuki_lines.py"""
import json
import math
import os

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.join("src", "main", "resources", "assets", "naruto_shinobi_nations")
FONT = "C:/Windows/Fonts/YuGothB.ttc"
# key, Japanese name, octagon light / dark colour, kanji colour (order = OtsutsukiLineage order)
LINES = [("kinshiki", "金式", (236, 70, 92), (150, 14, 38), (20, 8, 10)),
         ("urashiki", "浦式", (112, 214, 206), (28, 112, 120), (10, 20, 22)),
         ("toneri", "舎人", (176, 214, 255), (60, 104, 178), (12, 16, 30)),
         ("momoshiki", "桃式", (255, 236, 176), (196, 150, 56), (34, 22, 8)),
         ("asura", "阿修羅", (150, 222, 120), (52, 128, 50), (12, 24, 10)),
         ("indra", "因陀羅", (196, 140, 236), (92, 36, 150), (16, 8, 24)),
         ("hamura", "羽村", (214, 226, 240), (110, 128, 156), (16, 20, 28)),
         ("isshiki", "一式", (92, 82, 70), (22, 18, 16), (240, 196, 80)),
         ("hagoromo", "羽衣", (226, 206, 255), (128, 98, 190), (20, 12, 30)),
         ("kaguya", "輝夜", (255, 236, 244), (206, 150, 182), (34, 14, 24))]
S = 128


def octagon(r):
    return [(S / 2 + r * math.cos(math.radians(22.5 + 45 * k)), S / 2 + r * math.sin(math.radians(22.5 + 45 * k))) for k in range(8)]


def draw(name, light, dark, ink):
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon(octagon(63), fill=(12, 10, 14, 255))            # the black rim
    for i in range(56, 0, -1):                                 # light in the middle, darker toward the rim
        t = i / 56
        c = tuple(int(light[k] * (1 - t) ** 0.6 + dark[k] * (1 - (1 - t) ** 0.6)) for k in range(3))
        d.polygon(octagon(i), fill=c + (255,))
    # the kanji: drawn large, then thresholded so it has the same hard pixel edge as the element octagons
    mask = Image.new("L", (S, S), 0)
    md = ImageDraw.Draw(mask)
    size = 80
    while True:   # as large as fits inside the octagon (first try spilled over the rim)
        font = ImageFont.truetype(FONT, size)
        box = md.textbbox((0, 0), name, font=font)
        if box[2] - box[0] <= (84 if len(name) == 2 else 92) and box[3] - box[1] <= 60:
            break
        size -= 1
    md.text(((S - (box[2] - box[0])) / 2 - box[0], (S - (box[3] - box[1])) / 2 - box[1]), name, font=font, fill=255)
    mask = mask.point(lambda v: 255 if v > 110 else 0)
    img.paste(Image.new("RGBA", (S, S), ink + (255,)), (0, 0), mask)
    return img


def main():
    tex = os.path.join(ROOT, "textures", "item", "otsutsuki")
    os.makedirs(tex, exist_ok=True)
    overrides = []
    for i, (key, name, light, dark, ink) in enumerate(LINES):
        draw(name, light, dark, ink).save(os.path.join(tex, "line_" + key + ".png"))
        with open(os.path.join(ROOT, "models", "item", "otsutsuki_line_" + key + ".json"), "w", encoding="utf-8") as f:
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "naruto_shinobi_nations:item/otsutsuki/line_" + key}}, f, indent=2)
        overrides.append({"predicate": {"naruto_shinobi_nations:lineage": round((i + 1) / 10 - 0.05, 2)},
                          "model": "naruto_shinobi_nations:item/otsutsuki_line_" + key})
    with open(os.path.join(ROOT, "models", "item", "otsutsuki_clan_scroll.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "naruto_shinobi_nations:item/clan/outsusuki"},
                   "overrides": overrides}, f, indent=2)
    print("10 line octagons written")


if __name__ == "__main__":
    main()
