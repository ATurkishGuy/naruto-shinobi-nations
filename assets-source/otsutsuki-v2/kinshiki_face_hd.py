"""Kinshiki's face at high resolution (24 texels per model pixel), drawn in the anime's style: dark line art, flat cel
shading, Byakugan active. Painted at 4x and scaled down so the lines are smooth. Proportions and expression follow the
anime sheet (Narutopedia, checked 13 Dec 2026); nothing is copied from it. Used by make_kinshiki_body.py.

Each function gets the face's texel size and returns an RGBA image of that size. The rows are counted from the top of
that cube face; the comments say which model heights they are."""
import random

from PIL import Image, ImageDraw, ImageFilter

S = 4                                   # supersampling
SKIN = (234, 234, 238)
SHADE = (204, 204, 214)
DEEP = (176, 176, 190)
LINE = (52, 50, 60)
HAIR = (200, 206, 218)
HAIR_SHADE = (150, 158, 176)
HAIR_LINE = (96, 102, 122)
VEIN = (166, 160, 194)
VEIN_LIGHT = (212, 208, 230)
EYE = (250, 250, 254)


class Canvas:
    def __init__(self, w, h, fill):
        self.w, self.h = w, h
        self.img = Image.new("RGBA", (w * S, h * S), fill + (255,))
        self.d = ImageDraw.Draw(self.img, "RGBA")

    def p(self, u, r):
        """u: 0..1 across the face (0 = the viewer's left), r: texel row."""
        return (u * self.w * S, r * S)

    def poly(self, pts, fill, outline=None, width=0):
        pts = [self.p(*q) for q in pts]
        self.d.polygon(pts, fill=fill)
        if outline:
            self.d.line(pts + [pts[0]], fill=outline, width=int(width * S), joint="curve")

    def line(self, pts, fill, width):
        self.d.line([self.p(*q) for q in pts], fill=fill, width=max(1, int(width * S)), joint="curve")

    def ellipse(self, u0, r0, u1, r1, fill):
        self.d.ellipse([self.p(u0, r0), self.p(u1, r1)], fill=fill)

    def soft(self, draw, blur):
        """Draws on a separate layer and blurs it: soft shading."""
        layer = Image.new("RGBA", self.img.size, (0, 0, 0, 0))
        draw(ImageDraw.Draw(layer, "RGBA"))
        self.img.alpha_composite(layer.filter(ImageFilter.GaussianBlur(blur * S)))

    def done(self):
        return self.img.resize((self.w, self.h), Image.LANCZOS)


def strands(c, rows, color, n, rnd, cols=((0, 1),)):
    r0, r1 = rows
    for _ in range(n):
        a, b = rnd.choice(cols)
        u = rnd.uniform(a, b)
        r = rnd.uniform(r0, r1 - 10)
        ln = rnd.uniform(10, 30)
        c.line([(u, r), (u + rnd.uniform(-0.02, 0.02), r + ln / 2), (u + rnd.uniform(-0.03, 0.03), r + ln)], color, rnd.choice((1, 1.5, 2)))


def face(w, h):
    """The head's front, 9 x 12 px. The hair cap hides rows above ~25, the brow ridge rows 19-62 (y 51.2-49.4), the
    beard everything under row 182 (y 44.4): the eyes, the nose and the cheeks live in rows 62-182."""
    rnd = random.Random(7)
    c = Canvas(w, h, SKIN)
    k = h / 288
    R = lambda r: r * k
    # hair over the top and the sideburns down both sides into the beard
    c.poly([(0, 0), (1, 0), (1, R(40)), (0, R(40))], HAIR)
    for side in (0, 1):
        e = 0 if side == 0 else 1
        s = 1 if side == 0 else -1
        c.poly([(e, R(30)), (e + s * 0.11, R(30)), (e + s * 0.09, R(130)), (e + s * 0.13, R(290)), (e, R(290))], HAIR, HAIR_LINE, 1)
    strands(c, (0, R(290)), HAIR_SHADE, 40, rnd, cols=((0, 0.09), (0.91, 1)))
    # the soft cel shading: the brow's shadow, the cheekbones, the hollow cheeks
    def shading(d):
        d.rectangle([0, R(58) * S, w * S, R(82) * S], fill=SHADE + (255,))
    c.soft(shading, 3)
    for side in (-1, 1):
        m = lambda u: 0.5 + side * u          # mirror: side -1 is the viewer's left
        # the dark bag under the eye, then the eye: angry, the inner corner pulled down to the nose
        c.poly([(m(0.38), R(96)), (m(0.27), R(106)), (m(0.12), R(100)), (m(0.14), R(96)), (m(0.27), R(101))], DEEP)
        eye = [(m(0.40), R(78)), (m(0.30), R(80)), (m(0.18), R(86)), (m(0.10), R(92)), (m(0.18), R(95)), (m(0.30), R(94))]
        c.poly(eye, EYE)
        c.ellipse(m(0.27) - 0.06, R(82), m(0.27) + 0.06, R(94), (232, 228, 244, 255))   # the faint Byakugan iris
        c.line([(m(0.42), R(76)), (m(0.30), R(78)), (m(0.18), R(84)), (m(0.08), R(92))], LINE, 3)   # the heavy upper lid
        c.line([(m(0.10), R(93)), (m(0.20), R(96)), (m(0.31), R(95))], LINE, 1.2)                     # the lower lid
        # Byakugan: veins swelling from the eye out over the temple, down the cheek, and up between the brows
        for pts in (((m(0.40), R(80)), (m(0.45), R(70)), (m(0.43), R(62))),
                    ((m(0.42), R(84)), (m(0.48), R(76))),
                    ((m(0.08), R(88)), (m(0.04), R(80)), (m(0.06), R(70)), (m(0.02), R(64))),
                    ((m(0.08), R(92)), (m(0.02), R(94))),
                    ((m(0.10), R(97)), (m(0.06), R(108)), (m(0.08), R(118))),
                    ((m(0.18), R(100)), (m(0.15), R(112)))):
            c.line(pts, LINE + (90,), 3.4)
            c.line(pts, VEIN, 2.6)
            c.line(pts, VEIN_LIGHT, 0.9)
        c.line([(m(0.30), R(118)), (m(0.36), R(128)), (m(0.38), R(142))], DEEP, 1.6)   # under the cheekbone
        # the deep line from the nose down into the beard
        c.line([(m(0.12), R(150)), (m(0.17), R(168)), (m(0.20), R(186))], LINE + (170,), 1.6)
    # the broad nose: the bridge, the shadow down its left, the wide tip with the nostrils
    c.line([(0.47, R(84)), (0.46, R(140))], SHADE, 3)
    c.poly([(0.455, R(86)), (0.475, R(86)), (0.47, R(150)), (0.43, R(158)), (0.44, R(140))], SHADE)
    c.line([(0.40, R(160)), (0.43, R(150)), (0.50, R(147)), (0.57, R(150)), (0.60, R(160))], LINE, 1.8)
    c.line([(0.40, R(160)), (0.44, R(168)), (0.56, R(168)), (0.60, R(160))], LINE, 1.4)
    c.ellipse(0.43, R(162), 0.47, R(167), LINE)
    c.ellipse(0.53, R(162), 0.57, R(167), LINE)
    return c.done()


def brow(w, h):
    """The jutting brow ridge's front, 9.6 x 1.8 px: lit from above, the frown creases in the middle."""
    c = Canvas(w, h, SKIN)
    c.poly([(0, h * 0.55), (1, h * 0.55), (1, h), (0, h)], SHADE)
    c.line([(0, h - 1.5), (1, h - 1.5)], LINE, 2)
    for u in (0.46, 0.54):
        c.line([(u, h * 0.2), (u + (0.01 if u > 0.5 else -0.01), h * 0.9)], DEEP, 1.6)
    c.poly([(0, 0), (0.05, 0), (0.05, h), (0, h)], HAIR)
    c.poly([(0.95, 0), (1, 0), (1, h), (0.95, h)], HAIR)
    return c.done()


def beard(w, h, mouth=True):
    """The beard's front, 9.8 x 6 px (the chin's, 5.2 x 2.4, with mouth=False): blue-grey hair in locks; the
    moustache hangs from under the nose to past the corners of a hard frown."""
    rnd = random.Random(19 if mouth else 23)
    c = Canvas(w, h, HAIR)
    def shading(d):
        d.rectangle([0, h * 0.7 * S, w * S, h * S], fill=HAIR_SHADE + (200,))
    c.soft(shading, 4)
    strands(c, (0, h), HAIR_SHADE, 70 if mouth else 30, rnd)
    for i in range(14 if mouth else 7):                       # the locks' ragged lower ends
        u = (i + 0.5) / (14 if mouth else 7)
        c.line([(u - 0.03, h - 9), (u, h - 1), (u + 0.03, h - 9)], HAIR_LINE, 1.2)
    if not mouth:
        return c.done()
    k = h / 144
    R = lambda r: r * k
    c.poly([(0.30, R(56)), (0.5, R(48)), (0.70, R(56)), (0.64, R(70)), (0.36, R(70))], (226, 222, 228))   # the lower lip and chin skin
    c.line([(0.32, R(60)), (0.40, R(52)), (0.5, R(49)), (0.60, R(52)), (0.68, R(60))], LINE, 2.4)        # the frown
    c.line([(0.42, R(66)), (0.58, R(66))], DEEP, 1.4)
    for side in (-1, 1):                                       # the moustache, two heavy locks
        m = lambda u: 0.5 + side * u
        lock = [(m(0.01), R(0)), (m(0.10), R(0)), (m(0.22), R(18)), (m(0.30), R(46)), (m(0.34), R(80)),
                (m(0.27), R(78)), (m(0.20), R(50)), (m(0.10), R(30)), (m(0.02), R(20))]
        c.poly(lock, (184, 192, 208), HAIR_LINE, 1.6)
        for j in range(4):
            c.line([(m(0.04 + j * 0.04), R(6 + j * 3)), (m(0.14 + j * 0.04), R(30 + j * 4)), (m(0.24 + j * 0.02), R(62 + j * 3))], HAIR_SHADE, 1)
    return c.done()


def spikes(w, h, seed=3):
    """A plate of short spiky hair standing up round the crown (a sunburst, like the anime's): transparent above the
    points, so its outline is the spikes."""
    rnd = random.Random(seed)
    c = Canvas(w, h, (0, 0, 0))
    c.img = Image.new("RGBA", c.img.size, (0, 0, 0, 0))
    c.d = ImageDraw.Draw(c.img, "RGBA")
    n = 9
    pts = [(0, h)]
    for i in range(n):
        u0, u1 = i / n, (i + 1) / n
        lean = (u0 + u1 - 1) * 0.06                             # the spikes fan out from the middle
        pts += [(u0, h * rnd.uniform(0.5, 0.62)), ((u0 + u1) / 2 + lean, h * rnd.uniform(0.0, 0.18))]
    pts += [(1, h * 0.55), (1, h)]
    c.poly(pts, HAIR, HAIR_LINE, 1.4 * h / 120)
    for i in range(n):                                          # a shade stroke up each spike
        u = (i + 0.5) / n
        c.line([(u - 0.015, h * 0.95), (u + (u - 0.5) * 0.06, h * 0.3)], HAIR_SHADE, 1.2 * h / 120)
    return c.done()


def horn(w, h):
    """The flat horn above his left eye, seen from the front: wide at the brow, curving up and out to a blunt point,
    ivory with ridge lines along the curve."""
    c = Canvas(w, h, (0, 0, 0))
    c.img = Image.new("RGBA", c.img.size, (0, 0, 0, 0))
    c.d = ImageDraw.Draw(c.img, "RGBA")
    out = [(0.05, h), (0.02, h * 0.7), (0.1, h * 0.4), (0.3, h * 0.17), (0.6, h * 0.03), (0.92, 0), (0.98, h * 0.06),
           (0.8, h * 0.2), (0.7, h * 0.45), (0.68, h * 0.75), (0.72, h)]
    c.poly(out, (240, 236, 226), LINE, 1.6 * h / 190)
    for k in (0.3, 0.5):                                        # ridges along the curve
        c.line([(0.05 + k * 0.6, h * 0.98), (0.1 + k * 0.5, h * 0.55), (0.3 + k * 0.45, h * 0.25), (0.62 + k * 0.3, h * 0.07)], (190, 184, 172), 1.4 * h / 190)
    c.poly([(0.72, h), (0.68, h * 0.75), (0.7, h * 0.45), (0.8, h * 0.2), (0.6, h * 0.5), (0.55, h)], (212, 206, 194))   # the shaded side
    return c.done()


if __name__ == "__main__":   # a quick look: the head front with the brow and the beard laid over it, enlarged
    f, b, br = face(216, 288), beard(235, 144), brow(230, 43)
    out = Image.new("RGBA", (235, 288), (40, 40, 50, 255))
    out.alpha_composite(f, (10, 0))
    out.alpha_composite(br, (3, 19))
    out.alpha_composite(b, (0, 182))
    out.resize((235 * 3, 288 * 3), Image.NEAREST).save("preview/kinshiki_face_hd.png")
