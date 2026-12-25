"""The mission scroll of NpcInteractionScreen: paper with two wooden rollers and the ten seals (one per MissionTemplate.Kind, in its order).
python assets-source/gui/make_mission_scroll.py [preview.png]   writes textures/gui/mission_scroll.png (512x1024) and mission_seals.png (1280x512)"""
import sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

OUT = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/naruto_shinobi_nations/textures/gui'
rng = np.random.default_rng(155)
W, H, ROLL = 512, 1024, 96   # ROLL: height of a roller slice, top and bottom; the paper between stretches


def noise(w, h, *cells):
    out = np.zeros((h, w))
    for cw, ch, amp in cells:
        a = rng.random((max(2, h // ch), max(2, w // cw))) * 255
        out += (np.asarray(Image.fromarray(a.astype('uint8')).resize((w, h), Image.BICUBIC)) / 255 - .5) * amp
    return out


def paper():
    y, x = np.mgrid[0:H, 0:W]
    n = noise(W, H, (90, 90, 26), (24, 24, 12), (3, 40, 9), (40, 3, 7), (1, 1, 5))
    edge = np.minimum(x - 34, W - 35 - x) + noise(W, H, (12, 14, 9), (4, 5, 4))
    burn = np.clip(1 - edge / 46, 0, 1) ** 2 * 70
    fold = sum(np.exp(-((y - f) / 5) ** 2) * 9 for f in (300, 512, 724))
    # the shade the rollers throw on the paper
    burn = burn + np.clip(1 - (y - ROLL * .72) / 46, 0, 1) * 55 + np.clip(1 - (H - ROLL * .72 - y) / 46, 0, 1) * 40
    rgb = np.stack([238 + n - burn * .75 - fold, 217 + n - burn - fold, 172 + n * 1.1 - burn * 1.15 - fold], -1)
    a = np.clip(edge * 90, 0, 255)
    a[(y < ROLL // 2) | (y > H - ROLL // 2)] = 0
    # an ink frame, as brushed: thin, broken
    d = np.minimum(np.minimum(x - 58, W - 59 - x), np.minimum(y - ROLL - 14, H - ROLL - 15 - y)) + noise(W, H, (30, 30, 4))
    ink = np.exp(-(d / 1.9) ** 2) * (.55 + noise(W, H, (26, 26, .7)))
    rgb = rgb * (1 - np.clip(ink, 0, 1)[..., None] * .6)
    return Image.fromarray(np.dstack([np.clip(rgb, 0, 255), a]).astype('uint8'), 'RGBA')


def roller():
    im = np.zeros((ROLL, W, 4))
    y, x = np.mgrid[0:ROLL, 0:W]
    def rod(x0, x1, r, base, grain):
        t = (y - ROLL / 2) / r
        m = (np.abs(t) <= 1) & (x >= x0) & (x < x1)
        light = np.sqrt(np.clip(1 - t ** 2, 0, 1)) * .75 + np.exp(-((t + .42) / .2) ** 2) * .45 + .12
        for c in range(3): im[..., c][m] = np.clip(base[c] * light + grain, 0, 255)[m]
        im[..., 3][m] = 255
    rod(22, W - 22, 27, (122, 62, 34), noise(W, ROLL, (120, 3, 34), (50, 2, 18)))
    for s in (0, 1):
        def side(a, b): return (a, b) if s == 0 else (W - b, W - a)
        rod(*side(4, 40), 36, (64, 28, 22), noise(W, ROLL, (60, 3, 16)))
        rod(*side(36, 48), 39, (226, 172, 74), noise(W, ROLL, (6, 6, 14)))
        rod(*side(0, 8), 26, (226, 172, 74), noise(W, ROLL, (6, 6, 14)))
    return Image.fromarray(im.astype('uint8'), 'RGBA')


def scroll():
    im = paper()
    r = roller()
    im.alpha_composite(r, (0, 0))
    im.alpha_composite(r, (0, H - ROLL))
    return im


def seals():
    """White-on-red stamps, worn like real ink."""
    s = 256
    sheet = Image.new('RGBA', (s * 5, s * 2))
    font = ImageFont.truetype('C:/Windows/Fonts/YuGothB.ttc', 176)
    for i, k in enumerate('届討忍巡走捕鈴救護守'):
        m = Image.new('L', (s, s), 0)
        d = ImageDraw.Draw(m)
        d.rounded_rectangle((14, 14, s - 15, s - 15), 26, fill=255)
        d.rounded_rectangle((25, 25, s - 26, s - 26), 18, outline=0, width=5)
        l, t, r, b = d.textbbox((0, 0), k, font=font, stroke_width=3)
        d.text(((s - l - r) / 2, (s - t - b) / 2), k, font=font, fill=0, stroke_width=3, stroke_fill=0)
        a = np.asarray(m.filter(ImageFilter.GaussianBlur(1.6))).astype(float) + noise(s, s, (9, 9, 120), (3, 3, 90))
        a = np.clip((a - 96) * 5, 0, 255) * np.clip(.93 + noise(s, s, (40, 40, .3)), 0, 1)
        n = noise(s, s, (30, 30, 26))
        sheet.alpha_composite(Image.fromarray(np.dstack([178 + n, 34 + n * .5, 28 + n * .5, a]).clip(0, 255).astype('uint8'), 'RGBA'), (i % 5 * s, i // 5 * s))
    return sheet


if __name__ == '__main__':
    a, b = scroll(), seals()
    OUT.mkdir(parents=True, exist_ok=True)
    for im, name in ((a, 'mission_scroll'), (b, 'mission_seals')):
        im.save(OUT / f'{name}.png', optimize=True)
        (OUT / f'{name}.png.mcmeta').write_text('{"texture": {"blur": true, "clamp": true}}\n')
    if len(sys.argv) > 1:
        f = lambda z, bold=False: ImageFont.truetype('C:/Windows/Fonts/' + ('verdanab.ttf' if bold else 'verdana.ttf'), z)
        p = Image.new('RGBA', (1420, 620), (32, 38, 48, 255))
        cards = [(5, 'Tora Yine Kaçtı', "Daimyō'nun karısı kedisi\nTora'yı kaybetti. Yine. Kediyi\nkimse suçlamıyor.", 'Parlayan kaçağı bul ve\n3 kez sağ tıkla.', '30        25        25'),
                 (6, 'Çan Sınavı', 'Çanlar bende. Süre bitmeden\nbana üç kez dokun, yoksa sana\nöğle yemeği yok.', 'Süre bitmeden görevi veren\nninjaya 3 kez vur.', '35        30        30'),
                 (8, 'Köprü Ustası', 'Peşimde sadece haydutlar var\ndiyor. Yalan söylüyor ama\nevine varması lazım.', 'Parlayan müşteriyi işaretli\nyere götür.', '35        30        30')]
        for i, (seal, title, brief, todo, pay) in enumerate(cards):
            x, w, h, r = 260 + i * 380, 350, 560, 44
            for box, y0, hh in (((0, ROLL, W, H - ROLL), 30 + r, h - 2 * r), ((0, 0, W, ROLL), 30, r), ((0, H - ROLL, W, H), 30 + h - r, r)):
                part = a.crop(box).resize((w, hh), Image.LANCZOS)
                p.alpha_composite(part, (x, y0))
            p.alpha_composite(b.crop((seal % 5 * 256, seal // 5 * 256, seal % 5 * 256 + 256, seal // 5 * 256 + 256)).resize((92, 92), Image.LANCZOS), (x + w // 2 - 46, 88))
            d = ImageDraw.Draw(p)
            d.text((x + w / 2, 206), title, font=f(20, True), fill=(58, 30, 18), anchor='mm')
            d.multiline_text((x + w / 2, 268), brief, font=f(14), fill=(104, 74, 50), anchor='mm', align='center', spacing=5)
            d.line((x + 70, 318, x + w - 70, 318), fill=(150, 110, 70), width=2)
            d.multiline_text((x + w / 2, 350), todo, font=f(14, True), fill=(58, 30, 18), anchor='mm', align='center', spacing=5)
            d.text((x + w / 2, 430), pay, font=f(17, True), fill=(130, 40, 20), anchor='mm')
            d.rounded_rectangle((x + 90, 468, x + w - 90, 504), 5, fill=(150, 34, 28))
            d.text((x + w / 2, 486), 'Görevi Al', font=f(16, True), fill=(255, 240, 214), anchor='mm')
        p.convert('RGB').save(sys.argv[1])
