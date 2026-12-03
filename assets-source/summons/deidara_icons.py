"""Icons (32 px) for the Deidara Clan's jutsu and scroll, drawn from the clay models' colours.
Run from the project root:  python assets-source/summons/deidara_icons.py"""
import os

from PIL import Image, ImageDraw

ROOT = os.path.join("src", "main", "resources", "assets", "naruto_shinobi_nations", "textures", "item")
CLAY, SHADE, DARK, FIRE, HOT, MOUTH = (236, 230, 216), (190, 180, 160), (44, 40, 36), (240, 122, 36), (255, 210, 122), (150, 40, 50)


def canvas():
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    return img, ImageDraw.Draw(img)


def bird(d, x, y, s=1.0):
    d.polygon([(x - 7 * s, y), (x, y - 3 * s), (x + 7 * s, y), (x, y + 2 * s)], fill=CLAY, outline=SHADE)
    d.rectangle([x - 2 * s, y - 2 * s, x + 2 * s, y + 3 * s], fill=CLAY, outline=SHADE)
    d.polygon([(x, y - 5 * s), (x - 1.5 * s, y - 2 * s), (x + 1.5 * s, y - 2 * s)], fill=SHADE)


def blast(d, x, y, r):
    for k, c in ((r, FIRE), (r * 0.65, HOT), (r * 0.3, (255, 250, 230))):
        d.regular_polygon((x, y, k), 8, rotation=22.5, fill=c)


def knead():
    img, d = canvas()
    d.ellipse([4, 8, 28, 30], fill=(214, 170, 140), outline=(150, 110, 90))      # palm
    d.ellipse([10, 14, 22, 22], fill=MOUTH)                                        # the mouth
    d.line([11, 18, 21, 18], fill=(250, 245, 240), width=1)                        # teeth
    d.ellipse([12, 2, 20, 10], fill=CLAY, outline=SHADE)                           # clay going in
    return img


def c1():
    img, d = canvas()
    bird(d, 10, 10, 1.0); bird(d, 22, 15, 1.0); bird(d, 12, 24, 1.0)
    return img


def katsu():
    img, d = canvas()
    blast(d, 16, 16, 13)
    d.rectangle([13, 4, 19, 28], fill=(214, 170, 140), outline=(150, 110, 90))     # two fingers raised: the seal
    d.line([16, 4, 16, 28], fill=(150, 110, 90))
    return img


def mines():
    img, d = canvas()
    d.rectangle([0, 22, 31, 31], fill=(110, 84, 60))
    for x in (6, 16, 26):
        d.ellipse([x - 4, 16, x + 4, 25], fill=CLAY, outline=SHADE)
        d.point([(x - 1, 19), (x + 1, 19)], fill=DARK)
    return img


def owl():
    img, d = canvas()
    d.polygon([(2, 14), (16, 10), (30, 14), (16, 18)], fill=CLAY, outline=SHADE)    # wings
    d.rectangle([11, 9, 21, 24], fill=CLAY, outline=SHADE)
    d.rectangle([12, 3, 20, 10], fill=CLAY, outline=SHADE)
    d.point([(14, 6), (18, 6)], fill=DARK)
    d.line([12, 3, 11, 0], fill=SHADE); d.line([20, 3, 21, 0], fill=SHADE)          # ear tufts
    return img


def c3():
    img, d = canvas()
    d.rectangle([9, 13, 23, 28], fill=CLAY, outline=SHADE)
    d.rectangle([10, 3, 22, 13], fill=CLAY, outline=SHADE)
    d.point([(13, 7), (19, 7)], fill=DARK); d.line([14, 10, 18, 10], fill=DARK)
    d.ellipse([13, 16, 19, 22], fill=DARK)
    d.rectangle([5, 14, 9, 22], fill=CLAY, outline=SHADE); d.rectangle([23, 14, 27, 22], fill=CLAY, outline=SHADE)
    return img


def c0():
    img, d = canvas()
    blast(d, 16, 16, 15)
    d.ellipse([10, 10, 22, 22], fill=MOUTH)
    d.line([11, 16, 21, 16], fill=(250, 245, 240))
    return img


def bomb_rain():
    """The dragon flying over, small clay bombs falling from it, one bursting on the ground (23 Nov, in place of the scope)."""
    img, d = canvas()
    dragon(d, 15, 9, 0.8)
    for (x, y) in ((8, 16), (14, 20), (20, 15), (25, 21)):
        d.ellipse([x - 1, y - 1, x + 1, y + 1], fill=CLAY, outline=SHADE)
    d.line([1, 29, 30, 29], fill=SHADE)
    blast(d, 11, 28, 3)
    return img


def scroll():
    img, d = canvas()
    d.rectangle([6, 4, 26, 28], fill=(238, 226, 196), outline=(150, 120, 80))
    d.rectangle([4, 2, 28, 5], fill=(120, 70, 40)); d.rectangle([4, 27, 28, 30], fill=(120, 70, 40))
    bird(d, 16, 13, 0.9)
    blast(d, 16, 22, 4)
    return img


def person(d, x, y, s=1.0, fill=CLAY):
    d.rectangle([x - 3 * s, y - 12 * s, x + 3 * s, y - 6 * s], fill=fill, outline=SHADE)        # head
    d.polygon([(x - 3 * s, y - 12 * s), (x + 4 * s, y - 13 * s), (x + 1 * s, y - 15 * s)], fill=(230, 200, 120))   # hair knot
    d.rectangle([x - 4 * s, y - 6 * s, x + 4 * s, y + 2 * s], fill=fill, outline=SHADE)          # body
    d.line([x - 2 * s, y + 2 * s, x - 4 * s, y + 9 * s], fill=SHADE, width=max(1, int(2 * s)))  # running legs
    d.line([x + 2 * s, y + 2 * s, x + 5 * s, y + 8 * s], fill=SHADE, width=max(1, int(2 * s)))


def clone():
    img, d = canvas()
    blast(d, 24, 22, 7)
    person(d, 13, 20, 1.2)
    d.point([(12, 11), (15, 11)], fill=DARK)
    return img


def dragon(d, x, y, s=1.0):
    d.polygon([(x - 13 * s, y + 2 * s), (x - 4 * s, y - 2 * s), (x + 6 * s, y - 3 * s), (x + 13 * s, y - 6 * s),
               (x + 9 * s, y + 1 * s), (x - 2 * s, y + 4 * s)], fill=CLAY, outline=SHADE)          # long body
    d.polygon([(x - 4 * s, y - 2 * s), (x - 1 * s, y - 13 * s), (x + 5 * s, y - 3 * s)], fill=CLAY, outline=SHADE)   # wing
    d.polygon([(x + 13 * s, y - 6 * s), (x + 16 * s, y - 4 * s), (x + 12 * s, y - 2 * s)], fill=SHADE)               # snout
    d.point([(x + 12 * s, y - 5 * s)], fill=DARK)


def c2():
    img, d = canvas()
    dragon(d, 14, 18, 1.0)
    dragon(d, 25, 27, 0.35)
    return img


def c4():
    img, d = canvas()
    for (x, y) in ((5, 6), (26, 5), (4, 26), (27, 25), (16, 3), (2, 16), (29, 15)):
        d.point([(x, y), (x + 1, y)], fill=(200, 196, 190))                                         # the microscopic bombs
    person(d, 16, 22, 1.5)
    d.ellipse([12, 15, 20, 21], fill=MOUTH)
    return img


ICONS = {"deidara_knead_clay": knead, "deidara_c1": c1, "deidara_katsu": katsu, "deidara_landmines": mines,
         "deidara_clay_owl": owl, "deidara_c3": c3, "deidara_c0": c0, "deidara_bomb_rain": bomb_rain,
         "deidara_clay_clone": clone, "deidara_c2": c2, "deidara_c4": c4}

if __name__ == "__main__":
    for name, make in ICONS.items():
        make().save(os.path.join(ROOT, "heritage_jutsu", name + ".png"))
    scroll().save(os.path.join(ROOT, "clan", "deidara_clan.png"))
    print("icons written")
