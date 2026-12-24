"""Textures, item icons and the two recoloured beasts of the blended natures (ReleaseManager). python make_release_fx.py"""
import json, math, os, random, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [HERE, os.path.join(HERE, "..", "otsutsuki-v3")]
from make_fx import Icon, S, RES, bolt, hand, noise  # noqa: E402
from data import R  # noqa: E402
ENT, ITEM, MODEL = (os.path.join(RES, "textures", "entity"), os.path.join(RES, "textures", "item"), os.path.join(RES, "models", "item"))
FONT = "C:/Windows/Fonts/YuGothB.ttc"


def textures():
    n = 256; full = np.full((n, n), 255.); y, x = np.mgrid[0:n, 0:n]
    save = lambda name, r, g, b, a: Image.fromarray(np.clip(np.dstack([r, g, b, a]), 0, 255).astype("uint8"), "RGBA").save(os.path.join(ENT, name + ".png"))
    # lava: black crust plates, bright seams between them
    v, w = np.abs(noise(n, 4, 31) - .5) * 2, noise(n, 8, 32)
    hot = np.clip(1 - v * 3.4, 0, 1) ** 1.3; crust = 34 + 40 * w
    save("rel_lava", crust * (1 - hot) + 255 * hot + 60 * (1 - hot) * w, crust * .62 * (1 - hot) + (70 + 170 * hot ** 2) * hot, crust * .55 * (1 - hot) + 70 * hot ** 4, full)
    # sand: grain and ripples; white, tinted in code
    g = 176 + 50 * noise(n, 6, 33) + np.random.RandomState(34).randint(-22, 22, (n, n)) + 14 * np.sin((y + 30 * noise(n, 3, 35)) * 2 * math.pi / 21)
    save("rel_sand", g, g, g, full)
    # four soft clouds
    im = np.zeros((n, n))
    for k in range(4):
        cx, cy = 64 + 128 * (k & 1), 64 + 128 * (k >> 1); q = np.hypot(x - cx, y - cy) / 62
        im += np.clip(1 - q, 0, 1) ** .8 * (.45 + .85 * noise(n, 6, 40 + k)) * (q < 1)
    s = 214 + 40 * noise(n, 8, 45); save("rel_mist", s, s, s, im * 235)
    # crystal: facets with bright edges, see-through
    rnd = np.random.RandomState(50); P = rnd.rand(26, 2) * n; d1, d2, own = np.full((n, n), 1e9), np.full((n, n), 1e9), np.zeros((n, n), int)
    for i, (px, py) in enumerate(P):
        dx, dy = np.abs(x - px), np.abs(y - py); d = np.hypot(np.minimum(dx, n - dx), np.minimum(dy, n - dy)); m = d < d1
        d2 = np.where(m, d1, np.minimum(d2, d)); own = np.where(m, i, own); d1 = np.minimum(d1, d)
    f, e = (150 + 90 * rnd.rand(26))[own], np.clip(1 - (d2 - d1) / 3.5, 0, 1)
    c = f + (255 - f) * e; save("rel_crystal", c, c, c, 172 + 80 * e)


def tint(im, dark, mid, light):
    """By brightness, from dark over mid to light."""
    a = np.asarray(im.convert("RGBA")).astype(float); on = a[..., 3] > 0
    l = a[..., :3].mean(-1); l = np.clip((l - l[on].min()) / max(1, np.ptp(l[on])), 0, 1)[..., None]
    D, M, L = map(np.array, (dark, mid, light))
    c = np.where(l < .5, D + (M - D) * l * 2, M + (L - M) * (l * 2 - 1))
    return Image.fromarray(np.dstack([c, a[..., 3]]).clip(0, 255).astype("uint8"), "RGBA")


def recolour(src, dst, *colours):
    """The same beast in another colour."""
    tint(Image.open(os.path.join(ENT, src + ".png")), *colours).save(os.path.join(ENT, dst + ".png"))
    for folder, end in (("geo", ".geo.json"), ("animations", ".animation.json")):
        t = open(os.path.join(RES, folder, "entity", src + end), encoding="utf8").read().replace(src, dst)
        open(os.path.join(RES, folder, "entity", dst + end), "w", encoding="utf8").write(t)


W = (255, 255, 255, 255)
COL = dict(yoton=((255, 214, 110), (240, 84, 14)), futton=((255, 244, 236), (226, 120, 110)), ranton=((226, 252, 255), (40, 150, 240)), bakuton=((255, 236, 150), (240, 130, 20)),
           shakuton=((255, 226, 160), (238, 50, 14)), jiton=((222, 186, 128), (138, 104, 60)), shoton=((255, 220, 248), (214, 70, 190)), jinton=((255, 255, 255), (150, 186, 255)), swift=((230, 255, 246), (40, 196, 156)), koton=((255, 240, 255), (196, 60, 232)))
KANJI = dict(yoton="熔", futton="沸", ranton="嵐", bakuton="爆", shakuton="灼", jiton="磁", shoton="晶", jinton="塵", swift="迅", koton="煌")


def spike(d, x, y, t, l, w, c, hi, line):
    ca, sa = math.cos(t), math.sin(t); P = lambda u, v: (x + ca * u - sa * v, y + sa * u + ca * v)
    d.polygon([P(0, -w), P(l * .7, -w * .7), P(l, 0), P(0, 0)], fill=hi); d.polygon([P(0, w), P(l * .7, w * .7), P(l, 0), P(0, 0)], fill=c)
    d.line([P(0, -w), P(l * .7, -w * .7), P(l, 0), P(l * .7, w * .7), P(0, w)], fill=line, width=4, joint="curve")


def body(d, cx, cy, k, c, edge):
    """A figure standing, arms a little out."""
    for g, col in ((7, edge), (0, c)):
        d.ellipse([cx - 34 * k - g, cy - 150 * k - g, cx + 34 * k + g, cy - 82 * k + g], fill=col)
        for a, b, w in (((0, -70), (0, 40), 66), ((-30, -58), (-74, 34), 26), ((30, -58), (74, 34), 26), ((-18, 40), (-28, 150), 32), ((18, 40), (28, 150), 32)):
            p, q = (cx + a[0] * k, cy + a[1] * k), (cx + b[0] * k, cy + b[1] * k); r = w * k / 2 + g
            d.line([p, q], fill=col, width=int(r * 2))
            for z in (p, q): d.ellipse([z[0] - r, z[1] - r, z[0] + r, z[1] + r], fill=col)


def rock(d, x, y, r, R_, c, line):
    d.polygon([(x + r * (.8 + .25 * R_.random()) * math.cos(t), y + r * (.8 + .25 * R_.random()) * math.sin(t)) for t in [k * math.pi / 4 for k in range(8)]], fill=c, outline=line, width=6)


def puffs(i, pts, c, a=210, blur=9):
    l = Image.new("RGBA", (S, S), c[:3] + (0,)); d = ImageDraw.Draw(l)
    for x, y, r in pts: d.ellipse([x - r, y - r, x + r, y + r], fill=c[:3] + (a,))
    i.im = Image.alpha_composite(i.im, l.filter(ImageFilter.GaussianBlur(blur)))


def star(d, cx, cy, n, r1, r0, c, line, turn=0.):
    d.polygon([(cx + (r1 if k % 2 == 0 else r0) * math.cos(turn + k * math.pi / n), cy + (r1 if k % 2 == 0 else r0) * math.sin(turn + k * math.pi / n)) for k in range(2 * n)], fill=c, outline=line, width=5)


def icons():
    r = random.Random(8); out = {}; ring = lambda k, n, rad: (256 + rad * math.cos(k * 2 * math.pi / n - 1.57), 256 + rad * math.sin(k * 2 * math.pi / n - 1.57))
    lava, dk = (255, 120, 20), (64, 34, 28, 255)
    def art(n): out[n] = i = Icon(); return i
    # Lava
    i = art("yoton_melting_apparition")
    i.lay(lambda d: [d.polygon([(60, 96), (200, 60), (470, 250), (492, 420), (430, 470), (380, 380), (330, 460), (280, 350), (210, 400), (190, 260)], fill=(236, 70, 10, 255)), d.polygon([(70, 100), (190, 82), (430, 268), (440, 380), (366, 300), (322, 372), (270, 282), (206, 316), (180, 210)], fill=(255, 176, 40, 255)), d.polygon([(76, 104), (180, 100), (350, 250), (250, 226), (170, 170)], fill=(255, 244, 170, 255))], lava)
    i.lay(lambda d: [d.ellipse([x - q, y - q, x + q, y + q], fill=(255, 140, 24, 255)) for x, y, q in ((300, 482, 14), (440, 494, 12), (214, 440, 18))], lava, 10)
    i = art("yoton_quicklime"); i.lay(lambda d: body(d, 256, 276, 1.35, (96, 84, 80, 255), (40, 34, 34, 255)))
    i.lay(lambda d: [rock(d, 256 + (r.random() - .5) * (240 if y > 330 else 170), y, 44 + r.random() * 18, r, (226 + r.randint(-14, 14), 222, 208, 255), (140, 134, 120, 255)) for y in range(210, 480, 17)], (240, 236, 220), 12, 1)
    i = art("yoton_scorching_rocks")
    for x, y, q in ((150, 330, 92), (350, 380, 74), (330, 160, 112)):
        i.lay(lambda d: d.polygon([(x - q * .8, y - q * .3), (x + q * .3, y - q * .9), (x + q * 1.6, y - q * 2.2)][::1], fill=(255, 140, 30, 220)), lava, 18); i.lay(lambda d: [rock(d, x, y, q, r, dk, (255, 150, 40, 255)), bolt(d, [(x - q * .6, y - q * .2), (x + q * .1, y + q * .1), (x + q * .55, y + q * .5)], 11, (255, 190, 60, 255), r, 9), bolt(d, [(x + q * .1, y + q * .1), (x + q * .2, y - q * .6)], 9, (255, 150, 30, 255), r, 8)], lava, 14)
    i = art("yoton_rasenshuriken"); i.lay(lambda d: [d.polygon([ring(k, 4, 60), (256 + 245 * math.cos(k * 1.571 - 1.2), 256 + 245 * math.sin(k * 1.571 - 1.2)), ring(k + .9, 4, 96)], fill=(255, 128, 24, 255), outline=(255, 226, 130, 255), width=6) for k in range(4)], lava, 24, 2); i.orb(256, 256, 98, (255, 246, 190), (226, 60, 4), 3)
    # Boil
    i = art("futton_corrosive_mist"); puffs(i, [(256 + (r.random() - .5) * 330, 330 + (r.random() - .5) * 170, 50 + 40 * r.random()) for _ in range(26)], (196, 214, 176), 170); puffs(i, [(256 + (r.random() - .5) * 280, 270 + (r.random() - .5) * 170, 36 + 34 * r.random()) for _ in range(20)], (240, 248, 226), 190)
    i.lay(lambda d: [d.ellipse([176, 96, 336, 256], fill=(54, 66, 48, 255)), d.rectangle([206, 230, 306, 296], fill=(54, 66, 48, 255)), d.ellipse([196, 150, 246, 206], fill=(226, 255, 170, 255)), d.ellipse([266, 150, 316, 206], fill=(226, 255, 170, 255)), d.polygon([(256, 206), (244, 232), (268, 232)], fill=(226, 255, 170, 255))] + [d.line([(x, 254), (x, 296)], fill=(226, 255, 170, 255), width=8) for x in (232, 256, 280)], (190, 230, 130), 16)
    i = art("futton_steam_armor"); puffs(i, [(256 + 150 * math.cos(k * .6) + r.randint(-20, 20), 240 + 170 * math.sin(k * .6), 46 + 30 * r.random()) for k in range(11)], (255, 240, 232), 220, 12); i.lay(lambda d: body(d, 256, 280, 1.3, (196, 52, 44, 255), (92, 14, 16, 255)), (255, 170, 150), 26, 1.8); puffs(i, [(150, 420, 50), (360, 430, 56), (256, 456, 48), (200, 90, 34), (322, 84, 36)], (255, 250, 246), 200)
    i = art("futton_geysers"); i.lay(lambda d: [d.polygon([(x - w, 470), (x - w * .55, y + 60), (x - w * 1.3, y), (x, y - 46), (x + w * 1.3, y), (x + w * .55, y + 60), (x + w, 470)], fill=(130, 204, 244, 255), outline=(226, 248, 255, 255), width=6) for x, y, w in ((130, 230, 40), (386, 210, 42), (256, 110, 56))] + [d.line([(x, 460), (x, y)], fill=W, width=12) for x, y in ((130, 270), (386, 250), (256, 150))], (150, 214, 255)); puffs(i, [(130, 214, 44), (386, 190, 46), (256, 84, 58), (220, 110, 36), (300, 112, 36), (90, 470, 34), (200, 478, 40), (310, 480, 40), (420, 472, 36)], (250, 252, 255), 215)
    # Storm
    i = art("ranton_laser_circus"); i.lay(lambda d: [d.line([(70 + 372 * t / 24 + 0, 400 - 60 * math.sin(t / 24 * 3.1 + k * .8) * (k - 2.5) * .9 - 250 * t / 24) for t in range(25)], fill=(190, 240, 255, 255), width=13, joint="curve") for k in range(6)], (30, 150, 255), 16, 2.2); i.orb(74, 400, 46, W[:3], (40, 170, 250), 2, False)
    i = art("ranton_thunder_cloud"); i.lay(lambda d: [bolt(d, [(x, 230), (x + 30 * (-1) ** x, 340), (x - 10, 480)], 13, (236, 250, 255, 255), r, 16) for x in (150, 256, 365)], (60, 160, 255), 14, 2.2); puffs(i, [(110 + k * 36, 190 + r.randint(-22, 22), 58 + 16 * r.random()) for k in range(9)], (62, 72, 100), 255, 6); puffs(i, [(160 + k * 34, 134 + r.randint(-20, 14), 48) for k in range(7)], (112, 126, 160), 240, 8)
    from make_fx import _beast  # noqa
    # Explosion
    boom = lambda i, x, y, q: i.lay(lambda d: [star(d, x, y, 11, q, q * .62, (232, 74, 10, 255), (120, 24, 4, 255), .2), star(d, x, y, 10, q * .74, q * .46, (255, 172, 36, 255), (255, 172, 36, 255), .5), star(d, x, y, 9, q * .46, q * .28, (255, 250, 200, 255), W)], (255, 120, 10), 22)
    i = art("bakuton_landmine_fist"); boom(i, 256, 220, 236)
    i.lay(lambda d: [d.rounded_rectangle([172, 210, 340, 350], 38, fill=(236, 194, 164, 255), outline=(92, 48, 36, 255), width=9), d.rectangle([196, 344, 316, 500], fill=(60, 66, 92, 255), outline=(24, 26, 42, 255), width=9), d.line([(176, 316), (300, 316)], fill=(92, 48, 36, 255), width=7)] + [d.rounded_rectangle([174 + k * 42, 186, 214 + k * 42, 268], 16, fill=(246, 208, 180, 255), outline=(92, 48, 36, 255), width=7) for k in range(4)])
    i = art("bakuton_ground_blast"); [boom(i, x, y, q) for x, y, q in ((400, 130, 84), (292, 236, 112), (150, 360, 146))]
    i = art("bakuton_explosion_wave"); [boom(i, *ring(k, 8, 176), 78) for k in range(8)]; i.lay(lambda d: body(d, 256, 262, .62, (40, 40, 56, 255), (255, 236, 170, 255)), (255, 200, 80), 14)
    # Scorch
    i = art("shakuton_scorch_orbs"); i.lay(lambda d: [d.arc([76, 86, 436, 446], k * 120 - 60, k * 120 + 24, fill=(255, 150, 60, 255), width=14) for k in range(3)], (255, 80, 10)); [i.orb(256 + 172 * math.cos(k * 2.094 - 1.57), 266 + 172 * math.sin(k * 2.094 - 1.57), 82, (255, 240, 170), (232, 44, 8), k) for k in range(3)]
    i = art("shakuton_steaming_murder"); i.lay(lambda d: body(d, 256, 276, 1.25, (72, 42, 34, 255), (255, 130, 50, 255)), (255, 90, 20)); [i.orb(x, y, 58, (255, 240, 170), (232, 44, 8), x) for x, y in ((96, 150), (416, 150), (96, 380), (416, 380))]; puffs(i, [(220, 70, 30), (290, 60, 34), (256, 34, 28)], (255, 236, 220), 200)
    i = art("shakuton_scorching_sun"); i.lay(lambda d: star(d, 256, 256, 16, 250, 178, (255, 120, 24, 255), (255, 210, 110, 255)), (255, 70, 0), 20); i.orb(256, 256, 176, (255, 246, 190), (240, 76, 6), 6)
    # Magnet
    ir, irh, irl = (44, 42, 52, 255), (96, 94, 112, 255), (16, 14, 20, 255); sd, sdl = (206, 166, 104, 255), (120, 86, 44, 255)
    i = art("jiton_iron_drizzle"); i.lay(lambda d: [spike(d, x, y, 1.95, 170, 17, ir, irh, irl) for x, y in ((180, 30), (300, 20), (430, 60), (120, 170), (250, 190), (376, 200), (470, 260), (200, 330), (330, 326))], (150, 140, 190), 8, 1)
    i = art("jiton_sand_shield"); i.lay(lambda d: body(d, 330, 300, 1.05, (110, 40, 40, 255), (50, 16, 16, 255))); i.lay(lambda d: [d.polygon([(70, 60), (190, 24), (262, 120), (280, 256), (262, 392), (190, 488), (70, 452), (112, 256)], fill=sd, outline=sdl, width=9)] + [d.arc([k, 40, k + 190, 472], -70, 70, fill=(236, 204, 146, 255) if k % 60 else sdl, width=8) for k in (-30, 0, 30, 60)], (226, 186, 120), 16, 1)
    i = art("jiton_sand_coffin"); i.lay(lambda d: [d.polygon([(256, 40), (356, 110), (392, 280), (356, 480), (156, 480), (120, 280), (156, 110)], fill=sd, outline=sdl, width=10)] + [d.arc([120 - 16, y - 40, 392 + 16, y + 60], 10, 170, fill=sdl if y % 100 else (240, 210, 156, 255), width=12) for y in range(130, 460, 50)] + [d.ellipse([206, 150, 306, 214], fill=(40, 26, 20, 255)), d.ellipse([224, 168, 246, 192], fill=W), d.ellipse([266, 168, 288, 192], fill=W)], (226, 186, 120), 16, 1)
    i = art("jiton_iron_world"); i.lay(lambda d: [spike(d, 256, 200, t, 296 - 60 * (k % 2), 28, ir, irh, irl) for k, t in enumerate([j * math.pi / 7 for j in range(14)])], (150, 130, 200), 12, 1); i.orb(256, 200, 100, (112, 108, 130), (18, 16, 24), 1, False)
    # Crystal
    cr, crh, crl = (222, 96, 200, 235), (255, 206, 246, 245), (255, 240, 252, 255); pk = (255, 90, 220)
    i = art("shoton_hexagonal_shuriken"); i.lay(lambda d: [spike(d, 256, 256, k * math.pi / 3 - 1.57, 240, 62, cr, crh, crl) for k in range(6)], pk); i.lay(lambda d: d.regular_polygon((256, 256, 54), 6, fill=(255, 236, 252, 255), outline=(190, 60, 170, 255), width=6))
    i = art("shoton_crystal_prison"); i.lay(lambda d: body(d, 256, 300, 1.05, (70, 40, 80, 255), (40, 20, 50, 255))); i.lay(lambda d: [spike(d, x, 486, t, l, w, c, h_, crl) for x, t, l, w, c, h_ in ((90, -1.85, 300, 44, cr, crh), (420, -1.3, 310, 46, cr, crh), (160, -1.65, 380, 52, (222, 96, 200, 150), (255, 206, 246, 150)), (350, -1.48, 390, 54, (222, 96, 200, 150), (255, 206, 246, 150)), (256, -1.57, 470, 70, (222, 96, 200, 120), (255, 206, 246, 130)))], pk, 16)
    i = art("shoton_crystal_field"); i.lay(lambda d: [spike(d, x, 480, t, l, 34, cr, crh, crl) for x, t, l in ((70, -2.0, 220), (450, -1.15, 230), (150, -1.8, 330), (370, -1.35, 340), (256, -1.57, 430), (110, -1.6, 170), (410, -1.6, 180), (206, -1.75, 220), (312, -1.42, 220))], pk)
    # Dust
    def cube(d, x, y, q, a=90):
        h_ = q * .5; A, B, C, D = (x, y - q), (x + q * .87, y - q + h_), (x, y - q + 2 * h_), (x - q * .87, y - q + h_); dn = lambda p: (p[0], p[1] + q)
        for f in ([A, B, C, D], [D, C, dn(C), dn(D)], [C, B, dn(B), dn(C)]): d.polygon(f, fill=(214, 230, 255, a))
        for l in ((A, B), (B, C), (C, D), (D, A), (D, dn(D)), (C, dn(C)), (B, dn(B)), (dn(D), dn(C)), (dn(C), dn(B))): d.line(l, fill=W, width=max(5, int(q / 17)))
    bl = (130, 176, 255)
    i = art("jinton_detachment_cube"); i.lay(lambda d: cube(d, 256, 256, 210), bl, 20, 1.6); i.orb(256, 256, 60, W[:3], (120, 170, 255), 1, False)
    i = art("jinton_detachment_beam"); i.lay(lambda d: [d.polygon([(50, 400), (110, 462), (492, 130), (386, 20)], fill=(214, 230, 255, 150)), d.line([(80, 430), (440, 76)], fill=W, width=52), d.line([(50, 400), (386, 20)], fill=W, width=9), d.line([(110, 462), (492, 130)], fill=W, width=9), d.ellipse([366, 8, 506, 146], outline=W, width=9)], bl, 22, 2); i.orb(80, 430, 56, W[:3], (120, 170, 255), 1, False)
    i = art("jinton_great_cube"); i.lay(lambda d: [d.polygon([(20, 480), (130, 380), (200, 430), (300, 370), (390, 430), (492, 380), (500, 490)], fill=(92, 82, 78, 255), outline=(50, 42, 42, 255), width=6)]); i.lay(lambda d: cube(d, 256, 250, 236, 120), bl, 30, 2.2); i.orb(256, 250, 92, W[:3], (120, 170, 255), 1, False)
    # Swift
    sw, swl = (50, 214, 170), (232, 255, 246, 255)
    i = art("swift_shadowless_flight"); i.lay(lambda d: [d.polygon([(x, y), (x + 300, y - 150 + 0), (x + 40, y + 16)], fill=c) for x, y, c in ((60, 190, (50, 214, 170, 255)), (130, 330, (150, 250, 220, 255)), (40, 450, swl))] + [d.line([(470, 60 + k), (330, 250 + k), (440, 300 + k), (270, 480 + k)], fill=c, width=w, joint="curve") for k, c, w in ((0, (50, 214, 170, 255), 26), (0, swl, 11))], sw, 18, 2)
    i = art("swift_sonic_step"); i.lay(lambda d: [d.ellipse([256 + k * 74 - 24 - k * 9, 256 - 60 - k * 42, 256 + k * 74 + 24 + k * 9, 256 + 60 + k * 42], outline=(150, 250, 220, 255 - k * 40), width=11) for k in (-1, 0, 1, 2)] + [d.line([(20, y), (470 - abs(y - 256) * 2, y)], fill=swl, width=10) for y in (206, 256, 306)] + [d.polygon([(40, 256), (200, 170), (150, 256), (200, 342)], fill=(50, 214, 170, 255), outline=swl, width=6)], sw, 16, 1.8)
    i = art("swift_hundred_afterimages")
    for k, x in enumerate((84, 170, 256)):
        i.lay(lambda d: body(d, x, 280, 1.2, (60, 200, 168, 90 + k * 40), (190, 255, 236, 110 + k * 40)), sw, 10, .8)
    i.lay(lambda d: body(d, 358, 280, 1.25, (24, 48, 52, 255), swl), sw, 16, 1.4)
    # Plasma
    pl, plc = (214, 60, 255), (255, 238, 255, 255)
    i = art("koton_plasma_lances"); i.lay(lambda d: [z for x, y in ((40, 330), (110, 420), (200, 480)) for z in (d.polygon([(x, y), (x + 200, y - 260), (x + 270, y - 320), (x + 230, y - 240)], fill=(214, 60, 255, 255)), d.line([(x + 8, y - 12), (x + 246, y - 292)], fill=plc, width=14))], pl, 20, 2)
    i = art("koton_closing_halo"); i.lay(lambda d: [d.ellipse([26, 130, 486, 382], outline=(214, 60, 255, 255), width=34), d.ellipse([38, 140, 474, 372], outline=plc, width=13), d.ellipse([150, 206, 362, 306], outline=(236, 150, 255, 255), width=12)] + [bolt(d, [ring_, (256 + (ring_[0] - 256) * .5, 256 + (ring_[1] - 256) * .5)], 7, plc, r, 14) for ring_ in ((60, 220), (450, 220), (120, 350), (400, 350), (256, 134))], pl, 20, 2)
    i = art("koton_sky_pillar"); i.lay(lambda d: [d.polygon([(176, 0), (336, 0), (366, 420), (146, 420)], fill=(196, 50, 244, 200)), d.rectangle([206, 0, 306, 420], fill=(240, 160, 255, 255)), d.rectangle([232, 0, 280, 424], fill=plc), d.ellipse([60, 370, 452, 480], outline=(236, 150, 255, 255), width=16), d.ellipse([140, 390, 372, 456], fill=plc)] + [bolt(d, [(256, 400), (256 + 220 * math.cos(t), 420 - 200 * math.sin(t))], 8, plc, r, 18) for t in (.4, .9, 2.2, 2.7)], pl, 26, 2)
    i = art("ranton_black_panther"); i.orb(256, 256, 190, (70, 120, 200), (10, 14, 40), 6); i.im = Image.alpha_composite(i.im, tint(_beast("hound", 28, 4, (80, 170, 255), ((0, 11, -1), 27)), *PANTHER))
    i = art("shoton_crystal_dragon"); i.orb(256, 256, 190, (190, 90, 190), (50, 10, 60), 6); i.im = Image.alpha_composite(i.im, tint(_beast("serpent", 30, 6, (255, 130, 230), ((0, 9, -4), 44)), *DRAGON))
    for k, (c, e) in COL.items():   # the scrolls: the kanji of the nature on open parchment, rolls in its colour
        from PIL import ImageFont
        i = Icon(); f = ImageFont.truetype(FONT, 210); par, pe = (236, 216, 170, 255), (128, 92, 48, 255); e4 = e + (255,); d2 = tuple(int(v * .45) for v in e) + (255,)
        i.lay(lambda d: [d.rectangle([112, 90, 400, 422], fill=par, outline=pe, width=8), d.rectangle([134, 112, 378, 400], outline=e4, width=6), d.text((256, 256), KANJI[k], font=f, fill=d2, anchor="mm")] + [q for y in (70, 442) for q in (d.rounded_rectangle([70, y - 36, 442, y + 36], 20, fill=e4, outline=d2, width=8), d.line([(96, y - 14), (416, y - 14)], fill=c + (255,), width=10), d.rounded_rectangle([42, y - 22, 78, y + 22], 9, fill=(92, 60, 34, 255), outline=(44, 26, 14, 255), width=6), d.rounded_rectangle([434, y - 22, 470, y + 22], 9, fill=(92, 60, 34, 255), outline=(44, 26, 14, 255), width=6))], e, 18, 1.2)
        out[k + "_scroll"] = i
    want = [f"{k}_{j[0]}" for k, *_, js in R for j in js] + [k + "_scroll" for k in COL]; assert sorted(want) == sorted(out), set(want) ^ set(out)
    sheet = Image.new("RGB", (9 * 150, 5 * 150), (58, 58, 66))
    for k, n in enumerate(want):
        im = out[n].im.resize((256, 256), Image.LANCZOS); f = n if n.endswith("_scroll") else n + "_jutsu"; im.save(os.path.join(ITEM, f + ".png"))
        json.dump({"parent": "item/generated", "textures": {"layer0": "naruto_shinobi_nations:item/" + f}}, open(os.path.join(MODEL, f + ".json"), "w"), indent=1)
        s = im.resize((140, 140), Image.LANCZOS); sheet.paste(s, ((k % 9) * 150 + 5, (k // 9) * 150 + 5), s)
    sheet.save(os.path.join(HERE, "icons_sheet.png"))


PANTHER, DRAGON = ((2, 2, 6), (9, 11, 24), (46, 96, 190)), ((96, 24, 100), (232, 116, 214), (255, 236, 252))


if __name__ == "__main__":
    textures()
    recolour("ots_hound", "ots_panther", *PANTHER)
    recolour("ots_serpent", "ots_crystaldragon", *DRAGON)
    icons()
