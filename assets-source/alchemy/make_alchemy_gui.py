"""The Alchemy Table screen's texture (a cauldron over a fire on parchment, the slots around it) and the alchemy scroll.

    python assets-source/alchemy/make_alchemy_gui.py        (from the project root)

Drawn here shape by shape so it can be tuned; the screen (client/AlchemyScreen) draws the cauldron's liquid and its
bubbles over it at run time, in the colour of the blood put in. Slot places must match AlchemyTableBlock.Menu.
"""
import json
import os
import random

from PIL import Image, ImageDraw

RES = "src/main/resources/assets/naruto_shinobi_nations"
NS = "naruto_shinobi_nations"
W, H = 176, 202
INPUTS = [(20, 44), (38, 22), (80, 12), (122, 22), (140, 44)]   # where the items sit (Menu); frames are 1 px out
OUTPUT = (144, 88)
BUTTON = (176, 0, 48, 18)   # u, v, w, h of the Mix button (hover below it)


def parchment(img, box):
    rnd = random.Random(7)
    x0, y0, x1, y1 = box
    for y in range(y0, y1):
        for x in range(x0, x1):
            edge = min(x - x0, x1 - 1 - x, y - y0, y1 - 1 - y)
            base = 232 - max(0, 6 - edge) * 9 + rnd.randint(-5, 5)
            img.putpixel((x, y), (base, int(base * 0.89), int(base * 0.70), 255))


def frame(d, x, y, size=18, gold=False):
    dark, light, inner = ((120, 84, 20), (240, 200, 90), (70, 52, 28)) if gold else ((60, 44, 30), (250, 238, 210), (92, 76, 58))
    d.rectangle([x, y, x + size - 1, y + size - 1], fill=inner)
    d.line([x, y, x + size - 1, y], fill=dark)
    d.line([x, y, x, y + size - 1], fill=dark)
    d.line([x + size - 1, y, x + size - 1, y + size - 1], fill=light)
    d.line([x, y + size - 1, x + size - 1, y + size - 1], fill=light)


def cauldron(d):
    for x, y in INPUTS:   # thin chains from each slot down into the brew, behind the pot
        d.line([x + 8, y + 18, 88, 54], fill=(170, 140, 100))
    # flames under it
    for i, x in enumerate(range(70, 108, 4)):
        h = 6 + (i * 5) % 7
        d.polygon([(x, 106), (x + 2, 106 - h), (x + 4, 106)], fill=(230, 120, 30))
        d.polygon([(x + 1, 106), (x + 2, 106 - h + 3), (x + 3, 106)], fill=(255, 210, 80))
    d.rectangle([66, 106, 110, 108], fill=(70, 50, 36))   # logs
    # legs, body, rim
    d.rectangle([66, 92, 69, 103], fill=(40, 40, 44))
    d.rectangle([107, 92, 110, 103], fill=(40, 40, 44))
    d.ellipse([58, 50, 118, 100], fill=(46, 46, 52), outline=(20, 20, 24))
    d.ellipse([64, 56, 90, 80], fill=(70, 70, 78))   # sheen
    d.ellipse([60, 46, 116, 60], fill=(30, 30, 34), outline=(90, 90, 98))   # rim: the liquid is drawn inside it


def main():
    img = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, W - 1, H - 1], fill=(74, 48, 30))   # wooden frame
    d.rectangle([1, 1, W - 2, H - 2], outline=(120, 82, 50))
    parchment(img, (4, 4, W - 4, 112))
    parchment(img, (4, 116, W - 4, H - 4))
    d = ImageDraw.Draw(img)
    d.arc([14, 6, 162, 110], 200, 340, fill=(160, 120, 80))   # the arc the slots sit on
    cauldron(d)
    for x, y in INPUTS:
        frame(d, x - 1, y - 1)
    frame(d, OUTPUT[0] - 3, OUTPUT[1] - 3, 22, gold=True)   # the flask's golden frame
    d.polygon([(124, 96), (136, 96), (136, 92), (141, 97), (136, 102), (136, 98), (124, 98)], fill=(150, 90, 40))   # arrow to it
    for row in range(3):
        for col in range(9):
            frame(d, 7 + col * 18, 119 + row * 18)
    for col in range(9):
        frame(d, 7 + col * 18, 177)
    # the Mix button, plain and lit
    u, v, bw, bh = BUTTON
    for k, (top, bottom) in enumerate([((140, 96, 60), (96, 62, 36)), ((176, 124, 76), (122, 82, 46))]):
        y = v + k * bh
        d.rectangle([u, y, u + bw - 1, y + bh - 1], fill=bottom)
        d.rectangle([u + 1, y + 1, u + bw - 2, y + bh // 2], fill=top)
        d.rectangle([u, y, u + bw - 1, y + bh - 1], outline=(50, 32, 20))
    path = f"{RES}/textures/gui/alchemy_table.png"
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)

    # the alchemy scroll item: a rolled scroll with a red seal
    s = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    sd = ImageDraw.Draw(s)
    sd.rectangle([3, 4, 12, 11], fill=(228, 210, 170))
    sd.line([3, 4, 12, 4], fill=(180, 160, 120))
    sd.rectangle([1, 3, 3, 12], fill=(120, 80, 45))
    sd.rectangle([12, 3, 14, 12], fill=(120, 80, 45))
    sd.ellipse([6, 6, 9, 9], fill=(170, 20, 30))
    sd.point((7, 7), fill=(230, 80, 80))
    for x in range(5, 11, 2):
        sd.point((x, 10), fill=(140, 120, 90))
    s.save(f"{RES}/textures/item/alchemy_scroll.png")
    with open(f"{RES}/models/item/alchemy_scroll.json", "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/alchemy_scroll"}}, f, indent=2)

    # a wanderer's notes: a worn leather booklet tied with string, a page edge showing
    n = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    nd = ImageDraw.Draw(n)
    nd.rectangle([3, 2, 12, 13], fill=(112, 74, 42))
    nd.rectangle([4, 3, 12, 12], fill=(140, 96, 56))
    nd.rectangle([12, 3, 13, 12], fill=(232, 220, 190))
    nd.line([3, 2, 3, 13], fill=(78, 50, 28))
    nd.line([3, 8, 13, 8], fill=(200, 180, 140))
    nd.point((8, 9), fill=(200, 180, 140))
    nd.point((8, 10), fill=(200, 180, 140))
    nd.rectangle([6, 4, 9, 6], fill=(214, 190, 120))
    nd.point((7, 5), fill=(120, 30, 40))
    n.save(f"{RES}/textures/item/wanderer_notes.png")
    # the forbidden scroll: dark paper, bone rods, a violet snake seal
    k = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    kd = ImageDraw.Draw(k)
    kd.rectangle([3, 4, 12, 11], fill=(58, 40, 66))
    kd.line([3, 4, 12, 4], fill=(40, 26, 46))
    kd.rectangle([1, 3, 3, 12], fill=(214, 206, 180))
    kd.rectangle([12, 3, 14, 12], fill=(214, 206, 180))
    kd.point((2, 3), fill=(150, 140, 120))
    kd.point((13, 12), fill=(150, 140, 120))
    for px, py in ((6, 9), (7, 8), (8, 7), (9, 6), (8, 6), (6, 8)):
        kd.point((px, py), fill=(170, 90, 220))
    kd.point((9, 5), fill=(230, 200, 60))
    for x in range(5, 11, 2):
        kd.point((x, 10), fill=(110, 80, 120))
    k.save(f"{RES}/textures/item/forbidden_scroll.png")
    for name in ("wanderer_notes", "forbidden_scroll"):
        with open(f"{RES}/models/item/{name}.json", "w", encoding="utf-8") as f:
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{name}"}}, f, indent=2)
    print("alchemy gui written")


if __name__ == "__main__":
    main()
