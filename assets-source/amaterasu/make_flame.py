"""Amaterasu's black flame: two pictures of 16 frames (128 x 128 each) for the block, for whoever burns, for the blade and the arrow.
Black tongues, a violet and crimson edge, sparks tearing off. Loops without a seam: every noise runs round in whole turns.
python make_flame.py [--install]"""
import json, os, sys
import numpy as np
from PIL import Image
S, N, HERE = 128, 16, os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "naruto_shinobi_nations", "textures", "block")


def grid(rng, nx, ny):
    return rng.random((ny, nx))


def noise(g, u, v):
    """Smooth value noise; u, v in turns of the whole picture, both go round."""
    ny, nx = g.shape; x, y = (u % 1) * nx, (v % 1) * ny; i, j = np.floor(x).astype(int), np.floor(y).astype(int); a, b = x - i, y - j; a, b = a * a * (3 - 2 * a), b * b * (3 - 2 * b)
    at = lambda q, p: g[(j + q) % ny, (i + p) % nx]
    return (at(0, 0) * (1 - a) + at(0, 1) * a) * (1 - b) + (at(1, 0) * (1 - a) + at(1, 1) * a) * b


def frames(seed):
    rng = np.random.default_rng(seed); X, Y = np.meshgrid((np.arange(S) + .5) / S, 1 - (np.arange(S) + .5) / S)   # y up from the foot
    big, mid, fine, sway = grid(rng, 5, 3), grid(rng, 9, 6), grid(rng, 18, 12), grid(rng, 3, 3)
    tongues = [(.5 + (i - 2) * .185 + rng.uniform(-.03, .03), h, .135 + .03 * rng.random(), rng.random(), rng.integers(1, 3)) for i, h in enumerate((.52, .78, .93, .72, .48))]
    out = []
    for f in range(N):
        t = f / N
        x = X + (noise(sway, X * .5, Y * .7 - t) - .5) * .34 * Y ** .8 + (noise(mid, X, Y - t) - .5) * .13 * Y ** .5
        body = np.full((S, S), -9.)
        for cx, h, w, ph, k in tongues:
            tall = h * (.84 + .16 * np.sin(2 * np.pi * (k * t + ph))); u = np.clip(Y / tall, 0, 2)
            body = np.maximum(body, 1 - np.abs(x - cx) / (w * np.clip(1 - u ** 1.5, 0, 1) ** .75 + 1e-3) - np.clip(u - 1, 0, 1) * 9)
        body = np.maximum(body, (.19 * np.clip(1 - (np.abs(X - .5) / .47) ** 3, -.2, 1) - Y) / .10)                               # one bed at the foot
        n = noise(big, X, Y - t) * .4 + noise(mid, X + .3, Y - 2 * t) * .36 + noise(fine, X, Y - 2 * t) * .24
        v = np.clip(body, -1, 1) + (n - .5) * (.45 + 1.7 * Y) - .14 * Y
        spark = np.clip(noise(fine, X, Y - t) * .6 + noise(mid, X + .5, Y - t) * .4 - .70, 0, 1) * 3 * (Y > .35) * (body > -2) * (np.abs(X - .5) < .42)
        v = np.maximum(v, spark - .01) - (Y > .985) * 9 - np.clip(.03 - np.minimum(X, 1 - X), 0, 1) * 99
        on = v > .0; e = np.clip(v / .46, 0, 1); c = np.zeros((S, S, 4))                                         # e: 0 at the edge, 1 where it is black
        low, vio, cri, hot, ink = [np.array(p, float) for p in ((40, 8, 52), (104, 30, 168), (168, 14, 54), (190, 84, 226), (9, 5, 14))]
        side = np.clip(noise(big, X + .2, Y - t) * 1.9 - .45, 0, 1)[..., None]; rim = vio * (1 - side) + cri * side
        col = np.where(e[..., None] < .22, hot * .45 + rim * .55, np.where(e[..., None] < .5, rim, low)); k = np.clip((e - .5) / .3, 0, 1)[..., None]; col = col * (1 - k) + ink * k; col = col + (low * .5 + ink * .5 - col) * np.clip(1 - Y / .42, 0, 1)[..., None] * .8   # dim at the foot: many side by side stay one black mass
        vein = np.clip(1 - np.abs(noise(mid, X, Y - t) - .52) / .035, 0, 1)[..., None] * (e[..., None] >= .8); col = col * (1 - .6 * vein) + low * .6 * vein   # dark violet licks inside the black
        c[..., :3] = col; c[..., 3] = on * 255; out.append(c.clip(0, 255).astype(np.uint8))
    return out


if __name__ == "__main__":
    sheets = [frames(s) for s in (11, 29)]
    im = Image.new("RGB", (S * 8, S * 4))
    for r, bg in enumerate(((132, 170, 230), (118, 150, 84), (14, 16, 26), (70, 60, 52))):
        for i in range(8): im.paste(Image.new("RGB", (S, S), bg), (i * S, r * S)); a = Image.fromarray(sheets[r % 2][i * 2]); im.paste(a, (i * S, r * S), a)
    im.save(os.path.join(HERE, "preview.png"))
    if "--install" in sys.argv:
        for i, s in enumerate(sheets):
            if i == 0: Image.fromarray(np.concatenate(s)).save(os.path.join(OUT, "..", "entity", "amaterasu_flame.png"))   # by itself, without .mcmeta: GeckoLib would make one moving frame of it
            p = os.path.join(OUT, "amaterasu_fire_%d.png" % i); Image.fromarray(np.concatenate(s)).save(p); json.dump({"animation": {"frametime": 2}}, open(p + ".mcmeta", "w"))
