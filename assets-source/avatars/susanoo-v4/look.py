"""python look.py <stage> [variant] -> preview/stage_N.png"""
import sys, os
import numpy as np
from PIL import Image
from body import *
RAMP = {"itachi": ("#2A0508", "#8E1810", "#E2491A", "#FF9A3C", "#FFE9B0", "#FFC24A"), "sasuke": ("#120624", "#43188C", "#7D3FE0", "#B98CFF", "#F1E6FF", "#E9D8FF"),
        "madara": ("#040B2A", "#123A9A", "#2F78EC", "#7FC0FF", "#E8F6FF", "#C9ECFF"), "shisui": ("#03200F", "#0C6A34", "#26B85A", "#7BEB96", "#E9FFE6", "#D8FFC0")}


def colour(img, name):
    r = np.array([[int(h[i:i + 2], 16) for i in (1, 3, 5)] for h in RAMP.get(name, RAMP["madara"])], float); a = np.asarray(img).astype(float); t = np.clip(a[..., 0] / 255, 0, .9999) * 4; i = t.astype(int); c = r[i] + (r[i + 1] - r[i]) * (t - i)[..., None]
    g = np.clip(a[..., 1:2] * 1.25 / 255, 0, 1); lum = np.clip(a[..., 0:1] / 165, .82, 1.12); c = c + (r[5] * lum - c) * g
    return Image.fromarray(np.concatenate([c.clip(0, 255), a[..., 3:4]], -1).astype(np.uint8), "RGBA")


HOLD = {"itachi": ("totsuka", "mirror", "item"), "sasuke": ("straight", "bow", "item"), "madara": ("wave", "wave", "two"), "madara6": ("katana", "katana", "two"), "shisui": ("lance", None, "both"), "obito": ("katana", "shuriken", "item"),
        "fugaku": ("katana", None, "one"), "baru": ("great", None, "both"), "izuna": ("long", None, "both"), "naori": ("glaive", None, "both"), "hagoromo": ("staff", None, "both"), "naka": ("short", "short", "two"), "shin": ("wave", "short", "two"), "rai": ("bolt", None, "one")}


def held(bones, name, arrow=False):
    r, l, _ = HOLD[name]; r = "arrow" if arrow else r; keep = lambda n: not n.startswith("w_") or n.startswith("w_%s_right" % r) or (l and n.startswith("w_%s_left" % l))
    return [dict(b, cubes=b["cubes"] if keep(b["name"]) else []) for b in bones]


if __name__ == "__main__":
    st = int(sys.argv[1]); v = sys.argv[2] if len(sys.argv) > 2 else "madara"
    m = build(st); bones, tex = finish(m, st, 2.2 if st > 4 else 1.7); print(st, "cubes", sum(len(b["cubes"]) for b in bones), "shown", sum(len(b["cubes"]) for b in held(bones, v)), "D", round(m.D, 2), tex.size, m.rows, *beastkit.bounds(held(bones, v)))
    beastkit.sheet(held(bones, v), colour(tex, v), ((25, 6), (0, 3), (90, 3), (205, 12)), (700, 760)).save(os.path.join(HERE, "preview", "stage_%d.png" % st))
