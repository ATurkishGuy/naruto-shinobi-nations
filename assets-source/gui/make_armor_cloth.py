"""The scrap of cloth (ArmorClothItem), 128x128: cloth_0 is tinted with the set's colour, cloth_1 with its trim, cloth_2 (stitches, loose threads) stays.
python assets-source/gui/make_armor_cloth.py [preview.png]"""
import re, sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / 'src/main/resources/assets/naruto_shinobi_nations/textures/item'
rng = np.random.default_rng(157)
S, K = 128, 4   # drawn four times as large


def torn(points, step=7, depth=6):
    """The outline with ragged edges."""
    out = []
    for (x0, y0), (x1, y1) in zip(points, points[1:] + points[:1]):
        n = max(1, int(np.hypot(x1 - x0, y1 - y0) / step))
        nx, ny = (y1 - y0), -(x1 - x0)
        l = np.hypot(nx, ny) or 1
        for i in range(n):
            t, d = i / n, rng.uniform(-depth, depth) * (.4 + i % 2)
            out.append(((x0 + (x1 - x0) * t + nx / l * d) * K, (y0 + (y1 - y0) * t + ny / l * d) * K))
    return out


def mask(points):
    im = Image.new('L', (S * K, S * K))
    ImageDraw.Draw(im).polygon(points, fill=255)
    return im


y, x = np.mgrid[0:S * K, 0:S * K] / K
weave = (np.sin(x * np.pi / 1.5) * np.sin(y * np.pi / 1.5)) * .045
folds = .13 * np.sin((x * .8 + y * .55) / 9.5) + .08 * np.sin((x - y * 1.6) / 15 + 1.3)
light = np.clip(.80 + folds + weave + (64 - y) / 420 + rng.normal(0, .012, x.shape), 0, 1)
cloth = mask(torn([(22, 30), (52, 17), (88, 22), (111, 40), (103, 72), (108, 100), (74, 112), (42, 104), (17, 88), (26, 60)]))
a = np.asarray(cloth) / 255
edge = np.asarray(cloth.filter(ImageFilter.GaussianBlur(3.2 * K))) / 255
shade = light * (.45 + .55 * np.clip((edge - .45) * 2.4, 0, 1))
# the trim: a band across the scrap, following its folds
line = (y - 78 - x * -.22) + 2.2 * np.sin((x * .8 + y * .55) / 9.5)
band = ((np.abs(line) < 9) & (a > .5)).astype(float)
band_shade = np.clip(light * 1.08, 0, 1) * (1 - .35 * np.exp(-((np.abs(line) - 9) / 1.6) ** 2)) * (.5 + .5 * np.clip((edge - .45) * 2.4, 0, 1))


def layer(v, alpha):
    g = np.clip(v * 255, 0, 255)
    return Image.fromarray(np.dstack([g, g, g, alpha * 255]).astype('uint8'), 'RGBA').resize((S, S), Image.LANCZOS)


top = Image.new('RGBA', (S * K, S * K))
d = ImageDraw.Draw(top)
for off in (-6.2, 6.2):   # stitches along the band
    for sx in np.arange(24, 106, 7.5):
        sy = 78 - sx * .22 + off - 2.2 * np.sin((sx * .8 + (78 - sx * .22) * .55) / 9.5)
        if a[int(sy * K), int(sx * K)] > .5 and edge[int(sy * K), int(sx * K)] > .8:
            d.line([(sx * K, sy * K), ((sx + 4) * K, (sy - .9) * K)], fill=(250, 240, 214, 235), width=int(1.5 * K))
for px, py, dx, dy in ((108, 42, 9, -7), (106, 98, 10, 6), (18, 86, -8, 7), (44, 103, -4, 12), (23, 31, -8, -8), (76, 111, 5, 9)):   # loose threads
    pts = [((px + dx * t + 2.5 * np.sin(t * 6 + px)) * K, (py + dy * t) * K) for t in np.linspace(0, 1, 14)]
    d.line(pts, fill=(214, 200, 172, 230), width=int(1.3 * K), joint='curve')
layers = [layer(shade, a), layer(band_shade, band), top.resize((S, S), Image.LANCZOS)]
for i, im in enumerate(layers):
    im.save(OUT / f'armor_cloth_{i}.png')

if len(sys.argv) > 1:
    src = (ROOT / 'src/main/java/org/narutoshinobinations/mod/ArmorClothItem.java').read_text(encoding='utf-8')
    sets = re.findall(r'case "(\w+)" -> new int\[\] \{0x(\w+), 0x(\w+)\}', src)
    sheet = Image.new('RGBA', (10 * 140, 2 * 140), (139, 139, 139, 255))
    for n, (_, c0, c1) in enumerate(sets):
        for im, c in zip(layers, (c0, c1, 'FFFFFF')):
            rgb = np.array([int(c[i:i + 2], 16) for i in (0, 2, 4)]) / 255
            t = np.asarray(im).astype(float); t[..., :3] *= rgb
            sheet.alpha_composite(Image.fromarray(t.astype('uint8'), 'RGBA'), (n % 10 * 140 + 6, n // 10 * 140 + 6))
    sheet.save(sys.argv[1])
