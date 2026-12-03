"""Draws the Aburame jutsu icons (64x64 like the other heritage icons) and the plain white insect texture the
swarm renderers tint per vertex (textures/entity/aburame/insect.png).

Moss-green badges with a dusk-grey centre and kikaichu insects. Drawn at 4x and downsampled.
Run: python make_aburame_icons.py
"""
import math
import os
import sys
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "clan-emblems"))
from make_clan_emblems import beetle, oval  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
TEX = os.path.normpath(os.path.join(HERE, "..", "..", "..", "src", "main", "resources", "assets", "naruto_shinobi_nations", "textures"))
S = 256
MOSS = (64, 82, 40, 255)
RIM = (150, 160, 96, 255)
DUSK = (92, 96, 104, 255)
BODY = (26, 22, 18, 255)
WING = (205, 215, 225, 200)
SKIN = (196, 170, 140, 255)


def badge():
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.ellipse((6, 6, S - 6, S - 6), fill=MOSS)
    d.ellipse((30, 30, S - 30, S - 30), fill=RIM)
    d.ellipse((40, 40, S - 40, S - 40), fill=DUSK)
    return im, d


def save(im, folder, name):
    os.makedirs(os.path.join(TEX, folder), exist_ok=True)
    im.resize((64, 64), Image.LANCZOS).save(os.path.join(TEX, folder, name + ".png"))


def insect(d, x, y, size, angle):
    """A tiny winged beetle: two pale wings and a dark oval body, pointing along the angle."""
    fx, fy = math.cos(angle), math.sin(angle)
    sx, sy = -fy, fx
    for side in (-1, 1):
        wx, wy = x + sx * side * size * 0.9 - fx * size * 0.2, y + sy * side * size * 0.9 - fy * size * 0.2
        d.ellipse((wx - size * 0.6, wy - size * 0.6, wx + size * 0.6, wy + size * 0.6), fill=WING)
    d.polygon([(x + fx * size, y + fy * size), (x + sx * size * 0.45, y + sy * size * 0.45),
               (x - fx * size * 0.9, y - fy * size * 0.9), (x - sx * size * 0.45, y - sy * size * 0.45)], fill=BODY)


def insect_dome():
    im, d = badge()
    d.ellipse((112, 150, 144, 176), fill=SKIN)                               # the caster under the dome
    d.rectangle((118, 172, 138, 206), fill=SKIN)
    for k in range(46):                                                       # insects over the dome
        a = math.pi * (k % 23) / 22
        r = 86 if k < 23 else 70
        insect(d, 128 + r * math.cos(a), 206 - r * math.sin(a) * 1.0, 7, a + math.pi / 2)
    d.rectangle((40, 206, 216, 214), fill=(50, 44, 36, 255))                 # the ground
    save(im, "item/heritage_jutsu", "aburame_insect_dome")


def wave():
    im, d = badge()
    for k in range(70):  # a curling wave of insects rushing right
        t = k / 69
        x = 60 + t * 150
        crest = 70 + 90 * math.sin(t * math.pi * 0.9)
        y = 200 - crest * (0.3 + 0.7 * ((k * 37) % 11) / 10)
        beetle(d, x, y, 7, -0.3, legs=False)
    d.polygon([(200, 92), (228, 128), (200, 120)], fill=BODY)                 # a shot stopped in the swarm
    save(im, "item/heritage_jutsu", "aburame_insect_wave")


def ram():
    im, d = badge()
    for k in range(60):  # the shaft and heavy head of the ram
        x = 50 + (k % 15) * 9 + (12 if k >= 45 else 0)
        y = 118 + ((k * 7) % 4) * 9 - (8 if k >= 45 else 0)
        beetle(d, x, y, 9, 0.0, legs=False)
    for k in range(14):
        a = 2 * math.pi * k / 14
        beetle(d, 178 + 20 * math.cos(a), 130 + 24 * math.sin(a), 9, 0.0, legs=False)
    d.rectangle((206, 80, 222, 190), fill=(60, 50, 40, 255))                  # what it pounds
    save(im, "item/heritage_jutsu", "aburame_insect_ram")


def medic():
    im, d = badge()
    green = (96, 200, 120, 255)
    d.rectangle((108, 64, 148, 192), fill=green)                              # a healing cross
    d.rectangle((64, 108, 192, 148), fill=green)
    for k in range(16):
        a = 2 * math.pi * k / 16
        beetle(d, 128 + 92 * math.cos(a), 128 + 92 * math.sin(a), 10, a + math.pi / 2, legs=False)
    save(im, "item/heritage_jutsu", "aburame_medical_insects")


def insect_texture():
    # white: the renderers colour each vertex, so one texture serves bodies and wings
    os.makedirs(os.path.join(TEX, "entity", "aburame"), exist_ok=True)
    Image.new("RGBA", (4, 4), (255, 255, 255, 255)).save(os.path.join(TEX, "entity", "aburame", "insect.png"))


if __name__ == "__main__":
    # the clan emblem now comes from ../clan-emblems/make_clan_emblems.py
    insect_dome()
    wave()
    ram()
    medic()
    insect_texture()
    print("written to", TEX)
