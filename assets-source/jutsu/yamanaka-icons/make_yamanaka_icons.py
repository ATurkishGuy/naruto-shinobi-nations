"""Draws the Yamanaka jutsu icons (64x64 like the other heritage icons): Mind Body Switch, Telepathy and
Mind Disturbance. Violet badges, drawn at 1024 and downsampled. Run: python make_yamanaka_icons.py
"""
import math
import os
import sys
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "clan-emblems"))
from make_clan_emblems import badge, gloss, oval, stroke, S, C  # noqa: E402

TEX = os.path.normpath(os.path.join(HERE, "..", "..", "..", "src", "main", "resources", "assets", "naruto_shinobi_nations", "textures", "item", "heritage_jutsu"))
INK = (40, 22, 60, 255)
GLOW = (236, 214, 255, 255)


def violet():
    im = badge((52, 30, 74, 255), (214, 186, 120, 255), (150, 104, 196, 255), (48, 26, 76, 255))
    gloss(im)
    return im, ImageDraw.Draw(im)


def head(d, x, y, r, fill):
    d.ellipse((x - r, y - r * 1.1, x + r, y + r * 1.1), fill=fill)
    d.polygon([(x - r * 1.5, y + r * 2.6), (x - r * 0.9, y + r * 0.8), (x + r * 0.9, y + r * 0.8), (x + r * 1.5, y + r * 2.6)], fill=fill)


def save(im, name):
    im.resize((64, 64), Image.LANCZOS).save(os.path.join(TEX, name + ".png"))


def shintenshin():
    im, d = violet()
    # the diamond hand sign on the left, the spirit streaking out of it to a body on the right
    d.polygon([(330, 360), (430, 510), (330, 660), (230, 510)], outline=GLOW, width=28)
    for k in range(5):
        oval(d, 470 + k * 70, 510, 40 - k * 4, 18 - k * 2, 0, (236, 214, 255, 200 - k * 30))
    head(d, 760, 400, 70, INK)
    stroke(d, [(700, 330), (760, 300), (820, 330)], 14, GLOW)
    save(im, "yamanaka_shintenshin")


def telepathy():
    im, d = violet()
    head(d, 330, 420, 80, INK)
    head(d, 700, 420, 80, INK)
    for k in range(3):  # thought waves between two minds
        r = 60 + k * 50
        d.arc((515 - r, 400 - r, 515 + r, 400 + r), 200, 340, fill=GLOW, width=18)
    save(im, "yamanaka_telepathy")


def shinranshin():
    im, d = violet()
    head(d, C, 470, 110, INK)
    pts = []
    for k in range(220):  # a spiral over the head: a mind turned around
        t = k / 219 * 3.2 * math.pi
        r = 18 + t * 26
        pts.append((C + r * math.cos(t), 330 + r * math.sin(t) * 0.55))
    d.line(pts, fill=GLOW, width=20, joint="curve")
    for side in (-1, 1):  # crossed blades: it turns on its own
        stroke(d, [(C + side * 300, 760), (C - side * 120, 600)], 24, (210, 210, 220, 255))
    save(im, "yamanaka_shinranshin")


if __name__ == "__main__":
    shintenshin()
    telepathy()
    shinranshin()
    print("written to", TEX)
