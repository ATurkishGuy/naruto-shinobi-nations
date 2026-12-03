"""Draws the Nara, Aburame and Yamanaka clan emblems: the clan scroll icon (item/clan, 64x64) and the H screen badge
(gui/clan, 256x256, drawn scaled by SkillScreen). Original designs, not copies of any official crest.

Nara: a black stag's head with branching antlers over a dusk-amber disc, its shadow pooling and reaching out
below it. Aburame: a kikaichu beetle seen from above, bronze-green sheen on black, over a slate disc with a
faint hive pattern, small beetles circling the rim.

Everything is drawn at 1024 px and downsampled for clean edges.
Run: python make_clan_emblems.py
"""
import math
import os
from PIL import Image, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
TEX = os.path.normpath(os.path.join(HERE, "..", "..", "..", "src", "main", "resources", "assets", "naruto_shinobi_nations", "textures"))
S = 1024
C = S / 2


def radial(inner, outer, radius):
    """A disc of the given radius shading from inner (centre) to outer (edge)."""
    mask = Image.radial_gradient("L").resize((int(radius * 2), int(radius * 2)), Image.BICUBIC)
    disc = Image.composite(Image.new("RGBA", mask.size, outer), Image.new("RGBA", mask.size, inner), mask)
    circle = Image.new("L", mask.size, 0)
    ImageDraw.Draw(circle).ellipse((0, 0, mask.size[0] - 1, mask.size[1] - 1), fill=255)
    disc.putalpha(circle)
    return disc


def badge(ring, rim, inner, outer):
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    shadow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).ellipse((40, 52, S - 40, S - 28), fill=(0, 0, 0, 120))
    im.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(14)))
    d = ImageDraw.Draw(im)
    d.ellipse((24, 24, S - 24, S - 24), fill=ring)
    d.ellipse((24, 24, S - 24, S - 24), outline=rim, width=14)
    d.ellipse((104, 104, S - 104, S - 104), outline=rim, width=12)
    disc = radial(inner, outer, C - 116)
    im.alpha_composite(disc, (116, 116))
    return im


def gloss(im):
    """A soft highlight over the upper left of the disc."""
    layer = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(layer).ellipse((170, 140, 640, 470), fill=(255, 255, 255, 46))
    mask = Image.new("L", (S, S), 0)
    ImageDraw.Draw(mask).ellipse((116, 116, S - 116, S - 116), fill=255)
    layer.putalpha(Image.composite(layer.getchannel("A"), Image.new("L", (S, S), 0), mask))
    im.alpha_composite(layer.filter(ImageFilter.GaussianBlur(30)))


def stroke(d, points, width, fill):
    d.line(points, fill=fill, width=int(width), joint="curve")
    for x, y in (points[0], points[-1]):
        d.ellipse((x - width / 2, y - width / 2, x + width / 2, y + width / 2), fill=fill)


def oval(d, cx, cy, rx, ry, angle, fill, steps=72):
    ca, sa = math.cos(angle), math.sin(angle)
    pts = []
    for k in range(steps):
        t = 2 * math.pi * k / steps
        x, y = rx * math.cos(t), ry * math.sin(t)
        pts.append((cx + x * ca - y * sa, cy + x * sa + y * ca))
    d.polygon(pts, fill=fill)


def save(im, name):
    for folder, size in (("item/clan", 64), ("gui/clan", 256)):
        os.makedirs(os.path.join(TEX, folder), exist_ok=True)
        im.resize((size, size), Image.LANCZOS).save(os.path.join(TEX, folder, name + ".png"))


# ---- Nara ----

def antler(d, x, y, side, ink, k=0.68):
    """One antler from the skull at (x, y), sweeping out and up with three tines."""
    def p(dx, dy):
        return (x + side * dx * k, y - dy * k)
    stroke(d, [p(0, 0), p(60, 70), p(120, 150), p(150, 250), p(140, 330)], 30, ink)
    stroke(d, [p(62, 72), p(10, 150), p(-2, 200)], 22, ink)
    stroke(d, [p(122, 152), p(205, 205), p(230, 255)], 22, ink)
    stroke(d, [p(148, 248), p(95, 300), p(88, 340)], 19, ink)


def nara():
    im = badge((30, 58, 40, 255), (200, 164, 86, 255), (240, 176, 96, 255), (150, 72, 38, 255))
    gloss(im)
    d = ImageDraw.Draw(im)
    ink = (24, 18, 16, 255)
    # the shadow: a pool under the head reaching out in tendrils, as a Nara shadow does
    oval(d, C, 790, 250, 48, 0, (16, 12, 12, 230))
    for side in (-1, 1):
        stroke(d, [(C + side * 200, 800), (C + side * 290, 830), (C + side * 330, 800)], 18, (16, 12, 12, 230))
    # the head: skull, long face down to the muzzle, ears
    for side in (-1, 1):  # ears, tipped up and out
        oval(d, C + side * 128, 468, 74, 26, -side * 0.55, ink)
    d.polygon([(C - 96, 460), (C + 96, 460), (C + 80, 540), (C + 46, 680), (C, 728), (C - 46, 680), (C - 80, 540)], fill=ink)
    oval(d, C, 470, 98, 64, 0, ink)
    oval(d, C, 700, 44, 36, 0, ink)
    for side in (-1, 1):
        antler(d, C + side * 52, 432, side, ink)
    # eyes catch the dusk light
    for side in (-1, 1):
        oval(d, C + side * 50, 540, 14, 6, side * 0.4, (232, 170, 92, 255))
    save(im, "nara_clan")


# ---- Aburame ----

def hive(im):
    layer = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    r = 46
    for row in range(-12, 13):
        for col in range(-12, 13):
            x = C + col * r * 1.5
            y = C + row * r * math.sqrt(3) + (col % 2) * r * math.sqrt(3) / 2
            pts = [(x + r * math.cos(math.pi / 3 * k), y + r * math.sin(math.pi / 3 * k)) for k in range(7)]
            d.line(pts, fill=(200, 214, 170, 34), width=4)
    mask = Image.new("L", (S, S), 0)
    ImageDraw.Draw(mask).ellipse((116, 116, S - 116, S - 116), fill=255)
    layer.putalpha(Image.composite(layer.getchannel("A"), Image.new("L", (S, S), 0), mask))
    im.alpha_composite(layer)


def beetle(d, x, y, size, angle, body=(22, 24, 18, 255), sheen=(50, 72, 40, 255), shine=(132, 164, 96, 255), legs=True):
    """A beetle from above, head toward the angle: legs, abdomen under split wing cases, pronotum, head."""
    fx, fy = math.cos(angle), math.sin(angle)
    sx, sy = -fy, fx

    def at(f, s):
        return (x + fx * f * size + sx * s * size, y + fy * f * size + sy * s * size)

    w = max(2, int(size * 0.07))
    if legs:
        for side in (-1, 1):
            for f, out, back in ((0.35, 0.95, 0.55), (0.05, 1.05, 0.0), (-0.3, 0.95, -0.6)):
                knee = at(f + 0.05, side * out * 0.75)
                stroke(d, [at(f, side * 0.25), knee, at(f + back * 0.4, side * out)], w, body)
        for side in (-1, 1):  # antennae
            stroke(d, [at(0.85, side * 0.1), at(1.15, side * 0.3), at(1.3, side * 0.5)], max(2, w - 1), body)
    oval(d, *at(-0.2, 0), size * 0.78, size * 0.55, angle, body)              # wing cases
    oval(d, *at(0.5, 0), size * 0.3, size * 0.4, angle, body)                 # pronotum
    oval(d, *at(0.82, 0), size * 0.16, size * 0.2, angle, body)               # head
    for side in (-1, 1):                                                      # bronze-green sheen on each case
        oval(d, *at(-0.1, side * 0.26), size * 0.5, size * 0.17, angle + side * 0.1, sheen)
        oval(d, *at(0.05, side * 0.3), size * 0.26, size * 0.045, angle + side * 0.14, shine)
    d.line([at(0.3, 0), at(-0.95, 0)], fill=(8, 8, 6, 255), width=max(2, w // 2))  # the split down the back


def aburame():
    im = badge((40, 54, 28, 255), (176, 186, 112, 255), (112, 120, 126, 255), (36, 40, 44, 255))
    hive(im)
    gloss(im)
    d = ImageDraw.Draw(im)
    beetle(d, C, C + 20, 250, -math.pi / 2)
    for k in range(10):  # kikaichu circling the rim
        a = 2 * math.pi * k / 10 + 0.3
        beetle(d, C + 330 * math.cos(a), C + 330 * math.sin(a), 30, a + math.pi / 2, legs=False)
    save(im, "aburame_clan")


# ---- Yamanaka ----

def yamanaka():
    """A pale cosmos flower (the family's flower shop) over a violet disc, the Mind Transfer diamond at its heart."""
    im = badge((52, 30, 74, 255), (214, 186, 120, 255), (168, 120, 210, 255), (54, 30, 86, 255))
    gloss(im)
    d = ImageDraw.Draw(im)
    for k in range(8):  # petals
        a = 2 * math.pi * k / 8 - math.pi / 2
        oval(d, C + 150 * math.cos(a), C + 150 * math.sin(a), 150, 64, a, (246, 226, 240, 255))
        oval(d, C + 150 * math.cos(a), C + 150 * math.sin(a), 120, 22, a, (226, 186, 222, 255))
    d.ellipse((C - 108, C - 108, C + 108, C + 108), fill=(232, 196, 92, 255))
    # the hand sign: thumbs and index fingers meeting in a diamond
    d.polygon([(C, C - 92), (C + 70, C), (C, C + 92), (C - 70, C)], fill=(54, 30, 86, 255))
    d.polygon([(C, C - 52), (C + 38, C), (C, C + 52), (C - 38, C)], fill=(232, 196, 92, 255))
    save(im, "yamanaka_clan")


if __name__ == "__main__":
    nara()
    aburame()
    yamanaka()
    print("written to", TEX)
