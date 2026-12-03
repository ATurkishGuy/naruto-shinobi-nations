"""Draws the Nara clan scroll badge and its nine jutsu icons (64x64, like the other heritage icons).

Forest-green round badges (the Nara deer forest) with a sunset-orange centre and one shadow motif each.
Drawn at 4x and downsampled for clean edges. Run: python make_nara_icons.py
"""
import math
import os
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.normpath(os.path.join(HERE, "..", "..", "..", "src", "main", "resources", "assets", "naruto_shinobi_nations", "textures", "item"))
S = 256
GREEN = (46, 104, 64, 255)
GOLD = (214, 182, 98, 255)
DARK = (222, 156, 92, 255)  # sunset ground: Nara shadows grow longest at dusk
SHADOW = (6, 6, 10, 255)
LIGHT = (232, 226, 206, 255)
ANTLER = (70, 44, 28, 255)


def badge():
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.ellipse((6, 6, S - 6, S - 6), fill=GREEN)
    d.ellipse((30, 30, S - 30, S - 30), fill=GOLD)
    d.ellipse((40, 40, S - 40, S - 40), fill=DARK)
    return im, d


def save(im, name, folder):
    os.makedirs(os.path.join(OUT, folder), exist_ok=True)
    im.resize((64, 64), Image.LANCZOS).save(os.path.join(OUT, folder, name + ".png"))


def antler(d, x, y, side, colour, scale=1.0):
    """One branching antler rising from (x, y), curving to the given side."""
    beam = [(x, y), (x + side * 18 * scale, y - 40 * scale), (x + side * 30 * scale, y - 82 * scale)]
    d.line(beam, fill=colour, width=int(12 * scale), joint="curve")
    for t, length in ((0.35, 30), (0.7, 26)):
        bx = x + side * 30 * scale * t
        by = y - 82 * scale * t
        d.line((bx, by, bx - side * length * 0.4 * scale, by - length * scale), fill=colour, width=int(9 * scale))


def clan():
    im, d = badge()
    antler(d, 112, 176, -1, ANTLER)
    antler(d, 144, 176, 1, ANTLER)
    d.ellipse((104, 160, 152, 196), fill=ANTLER)
    save(im, "nara_clan", "clan")


def kage_mane():
    im, d = badge()
    d.ellipse((70, 70, 98, 98), fill=LIGHT)                                 # the caster
    d.rectangle((76, 98, 92, 150), fill=LIGHT)
    d.polygon([(84, 150), (200, 180), (192, 196), (84, 166)], fill=SHADOW)  # shadow along the ground
    d.ellipse((168, 104, 192, 128), fill=(120, 120, 130, 255))              # the caught one
    d.rectangle((172, 128, 188, 172), fill=(120, 120, 130, 255))
    d.line((90, 158, 196, 186), fill=(80, 60, 110, 255), width=3)
    save(im, "nara_kage_mane", "heritage_jutsu")


def kage_nui():
    im, d = badge()
    d.ellipse((84, 182, 172, 204), fill=SHADOW)                             # the shadow pool
    for tip in ((76, 66), (128, 52), (180, 66)):
        mid = ((128 + tip[0]) / 2 + (tip[0] - 128) * 0.25, 128)
        d.line([(128, 190), mid, tip], fill=SHADOW, width=10, joint="curve")
        d.ellipse((tip[0] - 6, tip[1] - 6, tip[0] + 6, tip[1] + 6), fill=SHADOW)
    save(im, "nara_kage_nui", "heritage_jutsu")


def kubi_shibari():
    im, d = badge()
    d.ellipse((100, 58, 156, 114), fill=(120, 120, 130, 255))              # head
    d.rectangle((116, 112, 140, 196), fill=(120, 120, 130, 255))           # neck and body
    d.line((80, 196, 92, 140, 112, 118, 144, 116, 160, 124), fill=SHADOW, width=12, joint="curve")
    for k in range(4):                                                      # fingers round the throat
        d.line((150 - k * 12, 112, 156 - k * 12, 132), fill=SHADOW, width=7)
    save(im, "nara_kage_kubi_shibari", "heritage_jutsu")


def shadow_realm():
    im, d = badge()
    d.ellipse((52, 52, 204, 204), fill=SHADOW)
    for k in range(12):
        a = math.tau * k / 12
        d.line((128 + 40 * math.cos(a), 128 + 40 * math.sin(a), 128 + 78 * math.cos(a + 0.4), 128 + 78 * math.sin(a + 0.4)),
               fill=(70, 50, 100, 255), width=6)
    d.ellipse((104, 104, 152, 152), fill=GOLD)
    d.ellipse((116, 116, 140, 140), fill=SHADOW)
    save(im, "nara_shadow_realm", "heritage_jutsu")


def threads(count, lines):
    """The thread techniques: the caster at the centre, a shadow thread running out to each caught one."""
    def draw():
        im, d = badge()
        for k in range(lines):
            a = math.pi * (0.1 + 0.8 * k / (lines - 1)) + math.pi  # fanned over the upper half
            x, y = 128 + 82 * math.cos(a), 150 + 82 * math.sin(a)
            d.line((128, 160, x, y), fill=SHADOW, width=7 if lines < 10 else 5)
            d.ellipse((x - 7, y - 7, x + 7, y + 7), fill=(120, 120, 130, 255))
        d.ellipse((96, 150, 160, 176), fill=SHADOW)                             # the caster's shadow pool
        d.ellipse((116, 120, 140, 144), fill=LIGHT)                             # the caster
        d.rectangle((120, 144, 136, 164), fill=LIGHT)
        save(im, "nara_shadow_threads_%d" % count, "heritage_jutsu")
    return draw


if __name__ == "__main__":
    # the clan emblem now comes from ../clan-emblems/make_clan_emblems.py
    for draw in (kage_mane, kage_nui, kubi_shibari, shadow_realm,
                 threads(10, 5), threads(15, 7), threads(20, 9), threads(50, 13)):
        draw()
    print("written to", OUT)
