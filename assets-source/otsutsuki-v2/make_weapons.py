"""Kinshiki's chakra weapons (OTSUTSUKI_TASARIM_V2.md 1): trident, odachi and the halo ring, drawn in the style of the
Codex originals (ref_axe.png): near-white core, neon pink body, soft pink glow shell, flat side view on black, 1024 px.
Run: python make_weapons.py  -> kinshiki_trident.png, kinshiki_odachi.png, kinshiki_ring.png, preview_set.png"""
import math
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageChops

HERE = Path(__file__).parent
S = 1024
K = 4                      # supersampling
PINK = (255, 46, 154)
DEEP = (190, 10, 100)
CORE = (255, 235, 245)


def canvas():
    return Image.new("L", (S * K, S * K), 0)


def P(pts):
    return [(x * K, y * K) for x, y in pts]


def render(mask, edge_teeth=None):
    """mask: supersampled L image of the weapon's silhouette -> RGB weapon picture."""
    m = mask.resize((S, S), Image.LANCZOS)
    out = Image.new("RGB", (S, S), (0, 0, 0))
    # glow shell: two soft pink halos
    for radius, strength in ((46, 0.55), (18, 0.85)):
        g = m.filter(ImageFilter.GaussianBlur(radius)).point(lambda v: int(min(255, v * strength * 1.6)))
        out = Image.composite(Image.new("RGB", (S, S), PINK), out, g)
    # body: deep pink edge to bright pink inside
    inner = m.filter(ImageFilter.MinFilter(9)).filter(ImageFilter.GaussianBlur(6))
    body = Image.composite(Image.new("RGB", (S, S), PINK), Image.new("RGB", (S, S), DEEP), inner)
    out = Image.composite(body, out, m)
    # energy veins: random bright streaks kept inside the body
    import random
    rnd = random.Random(7)
    veins = Image.new("L", (S, S), 0); vd = ImageDraw.Draw(veins)
    box = m.getbbox()
    for _ in range(46):
        x0, y0 = rnd.uniform(box[0], box[2]), rnd.uniform(box[1], box[3])
        pts = [(x0, y0)]
        for _ in range(5):
            x0 += rnd.uniform(-30, 30); y0 += rnd.uniform(-55, 55); pts.append((x0, y0))
        vd.line(pts, fill=rnd.randint(120, 230), width=rnd.choice((2, 3, 4)))
    veins = ImageChops.multiply(veins.filter(ImageFilter.GaussianBlur(1.6)), m.filter(ImageFilter.MinFilter(9)))
    out = Image.composite(Image.new("RGB", (S, S), (255, 205, 232)), out, veins)
    # hot core: the eroded middle, near white
    core = m.filter(ImageFilter.MinFilter(27)).filter(ImageFilter.GaussianBlur(10)).point(lambda v: int(v * 0.75))
    out = Image.composite(Image.new("RGB", (S, S), CORE), out, core)
    # thin bright rim light along the silhouette
    rim = ImageChops.subtract(m, m.filter(ImageFilter.MinFilter(5))).filter(ImageFilter.GaussianBlur(1))
    out = Image.composite(Image.new("RGB", (S, S), (255, 170, 215)), out, rim.point(lambda v: int(v * 0.7)))
    return out


def shaft(d, x, top, bottom, w):
    d.rectangle(P([(x - w, top), (x + w, bottom)]), fill=255)
    for y in range(int(bottom) - 170, int(bottom) - 20, 16):   # spiral wrap near the grip
        d.polygon(P([(x - w - 4, y), (x + w + 4, y + 7), (x + w + 4, y + 11), (x - w - 4, y + 4)]), fill=255)
    d.ellipse(P([(x - w - 12, bottom - 6), (x + w + 12, bottom + 22)]), fill=255)
    d.ellipse(P([(x - 7, bottom + 2), (x + 7, bottom + 14)]), fill=0)


def octagon(d, cx, cy, r):
    d.polygon(P([(cx + r * math.cos(math.pi / 8 + i * math.pi / 4), cy + r * 0.55 * math.sin(math.pi / 8 + i * math.pi / 4)) for i in range(8)]), fill=255)


def trident():
    m = canvas(); d = ImageDraw.Draw(m); x = 512
    shaft(d, x, 360, 960, 19)
    octagon(d, x, 360, 52)
    d.polygon(P([(x, 30), (x + 58, 190), (x + 34, 350), (x - 34, 350), (x - 58, 190)]), fill=255)   # central leaf blade
    for s in (-1, 1):   # curved side prongs
        pts = [(x + s * 30, 352), (x + s * 120, 335), (x + s * 180, 260), (x + s * 200, 110), (x + s * 160, 215),
               (x + s * 118, 285), (x + s * 40, 312)]
        d.polygon(P(pts), fill=255)
    return render(m)


def odachi():
    m = canvas(); d = ImageDraw.Draw(m); x = 512
    edge, back = [], []
    for i in range(0, 41):   # blade from guard (y 700) to tip (y 60), curving to the right
        t = i / 40; y = 700 - 640 * t; bend = 110 * t * t
        w = 92 * (1 - 0.3 * t)
        edge.append((x + bend + w * 0.55, y)); back.append((x + bend - w * 0.45, y))
    tip = (x + 140, 26)
    back_pts = list(reversed(back))
    teeth = []   # three notches on the back edge
    for bx, by in back_pts:
        for ty in (430, 480, 530):
            if abs(by - ty) < 8:
                teeth.append((bx - 30, by - 10))
        teeth.append((bx, by))
    d.polygon(P(edge + [tip] + teeth), fill=255)
    octagon(d, x, 712, 92)
    d.rectangle(P([(x - 26, 720), (x + 26, 950)]), fill=255)
    for y in range(735, 940, 20):
        d.polygon(P([(x - 32, y), (x + 32, y + 9), (x + 32, y + 14), (x - 32, y + 5)]), fill=255)
    d.ellipse(P([(x - 38, 940), (x + 38, 992)]), fill=255)
    img = render(m)
    # bright white cutting-edge line
    line = Image.new("L", (S, S), 0); ld = ImageDraw.Draw(line)
    ld.line([(px - 6, py) for px, py in edge] + [(tip[0] - 4, tip[1] + 6)], fill=255, width=4)
    return Image.composite(Image.new("RGB", (S, S), (255, 250, 252)), img, line.filter(ImageFilter.GaussianBlur(1.2)))


def ring():
    m = canvas(); d = ImageDraw.Draw(m); c = 512; ro, ri = 300, 200
    d.ellipse(P([(c - ro, c - ro), (c + ro, c + ro)]), fill=255)
    for i in range(8):   # spikes
        a = i * math.pi / 4 - math.pi / 2
        tipp = (c + 470 * math.cos(a), c + 470 * math.sin(a))
        l = (c + 280 * math.cos(a - 0.22), c + 280 * math.sin(a - 0.22))
        r = (c + 280 * math.cos(a + 0.22), c + 280 * math.sin(a + 0.22))
        d.polygon(P([l, tipp, r]), fill=255)
    d.ellipse(P([(c - ri, c - ri), (c + ri, c + ri)]), fill=0)   # the empty middle
    img = render(m)
    line = Image.new("L", (S, S), 0)
    ImageDraw.Draw(line).ellipse([(c - ri - 10, c - ri - 10), (c + ri + 10, c + ri + 10)], outline=255, width=4)
    return Image.composite(Image.new("RGB", (S, S), (255, 250, 252)), img, line.filter(ImageFilter.GaussianBlur(1.2)))


if __name__ == "__main__":
    made = {"kinshiki_trident": trident(), "kinshiki_odachi": odachi(), "kinshiki_ring": ring()}
    for name, im in made.items():
        im.save(HERE / f"{name}.png")
    order = [Image.open(HERE / "ref_axe.png").convert("RGB"), Image.open(HERE / "ref_kanabo.png").convert("RGB"),
             made["kinshiki_trident"], made["kinshiki_odachi"], made["kinshiki_ring"]]
    sheet = Image.new("RGB", (5 * 400, 400))
    for i, im in enumerate(order):
        sheet.paste(im.resize((400, 400), Image.LANCZOS), (i * 400, 0))
    sheet.save(HERE / "preview_set.png")
    assert all(im.size == (S, S) for im in made.values())
    print("ok")
