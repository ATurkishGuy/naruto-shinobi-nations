"""Round creatures out of GeckoLib cubes. A body part is a loft: rings along a spline, every facet one thin cube with a single
painted face, so curves stay curves and a facet costs one quad. Colours come from functions of the point in space, so a marking
runs on over every joint without a seam. Coordinates are those of the .geo.json: -z ahead, +x the creature's left, y up.
Rotations are the game's own (see preview_geo.rotm)."""
import json, math, os, sys
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "otsutsuki-v2"))
from preview_geo import rotm, angles  # noqa: E402
RES = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "naruto_shinobi_nations")

_rng = np.random.default_rng(7)
_LAT = _rng.random((48, 48, 48))


def noise(p, scale=1.0, seed=0):
    """Smooth 3D noise 0..1 at points p (.., 3)."""
    q = np.asarray(p, float) / scale + seed * 7.31 + 1000
    i = np.floor(q).astype(int); f = q - i; f = f * f * (3 - 2 * f); i %= 48; j = (i + 1) % 48
    g = lambda a, b, c: _LAT[a[..., 0], b[..., 1], c[..., 2]]
    x, y, z = f[..., 0], f[..., 1], f[..., 2]
    return ((g(i, i, i) * (1 - x) + g(j, i, i) * x) * (1 - y) + (g(i, j, i) * (1 - x) + g(j, j, i) * x) * y) * (1 - z) + \
           ((g(i, i, j) * (1 - x) + g(j, i, j) * x) * (1 - y) + (g(i, j, j) * (1 - x) + g(j, j, j) * x) * y) * z


def fbm(p, scale=1.0, seed=0, n=3):
    return sum(noise(p, scale / 2 ** k, seed + k) / 2 ** k for k in range(n)) / sum(1 / 2 ** k for k in range(n))


def rgb(h):
    return np.array([int(h[i:i + 2], 16) for i in (1, 3, 5)], float)


def ramp(cols, t):
    """Colours along a ramp of hex strings, t 0..1."""
    c = np.array([rgb(h) for h in cols]); t = np.clip(t, 0, .9999) * (len(c) - 1); i = t.astype(int)
    return c[i] + (c[i + 1] - c[i]) * (t - i)[..., None]


def over(a, b, k):
    """b laid over a where k (0..1) says."""
    return a + (np.asarray(b, float) - a) * np.clip(k, 0, 1)[..., None]


def flat(h):
    return lambda c: np.broadcast_to(rgb(h), c.p.shape) * (.9 + .16 * noise(c.p, 3)[..., None])


class Ctx:
    """What a painter gets, one row per texel: p the point, n the normal, u round the part (0 its left, .25 its top), v along it."""
    def __init__(s, p, n, u, v): s.p, s.n, s.u, s.v = p, n, u, v


def unit(v):
    v = np.asarray(v, float); return v / (np.linalg.norm(v) or 1)


def spline(pts, steps):
    P = np.array([pts[0]] + list(pts) + [pts[-1]], float); out = []
    for i in range(len(pts) - 1):
        a, b, c, d = P[i:i + 4]
        for k in range(steps):
            t = k / steps
            out.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    return np.array(out + [P[-1]])


class Beast:
    def __init__(s, density=2.0, seed=1):
        s.D, s.bones, s.by, s.plates = density, [], {}, []
        s.rnd = np.random.default_rng(seed)

    def bone(s, name, parent, pivot):
        b = {"name": name, "pivot": [round(float(x), 3) for x in pivot], "cubes": []}
        if parent: b["parent"] = parent
        s.bones.append(b); s.by[name] = b
        return name

    def chain(s, name, parent, pts):
        for i, p in enumerate(pts): s.bone("%s%d" % (name, i), "%s%d" % (name, i - 1) if i else parent, p)

    def quad(s, bone, a0, a1, b1, b0, ctr, paint, u=(0, 1), v=(0, 1), over_=.05, d=None, thick=.12):
        """One facet: edge a0-a1 to edge b0-b1, turned away from ctr."""
        c = (a0 + a1 + b0 + b1) / 4
        L, W = ((b0 + b1) - (a0 + a1)) / 2, ((a1 - a0) + (b1 - b0)) / 2
        ln = np.linalg.norm(L)
        if ln < 1e-6: return
        y = L / ln; x = W - y * W.dot(y); nx = np.linalg.norm(x)
        if nx < 1e-6: return
        x /= nx; z = np.cross(x, y); flip = z.dot(c - ctr) < 0
        if flip: x, z = -x, -z
        w = max(abs((a1 - a0).dot(x)), abs((b1 - b0).dot(x))) * 1.01 + .02
        ln *= 1 + over_
        D = d or s.D
        pw, ph = max(1, round(w * D)), max(1, round(ln * D))
        gx, gy = (np.arange(pw) + .5) / pw - .5, .5 - (np.arange(ph) + .5) / ph
        P = c + gx[None, :, None] * w * x + gy[:, None, None] * ln * y
        U = u[0] + (u[1] - u[0]) * ((-gx if flip else gx) + .5)
        s.plates.append(dict(bone=bone, c=c, M=np.stack([x, y, z], 1), w=w, h=ln, t=thick, px=(pw, ph), paint=paint, P=P,
                             U=np.broadcast_to(U[None], (ph, pw)), V=np.broadcast_to((v[0] + (v[1] - v[0]) * (gy + .5))[:, None], (ph, pw))))

    def loft(s, bone, pts, widths, paint, n=10, steps=4, up=(0, 1, 0), shape=None, caps=(False, True), d=None):
        """widths: w or (across, high) at every point. shape(angle, v) scales the radius (0 left, pi/2 top): muscles, ridges, jaws.
        bone may be a function of v: a tail over its chain of bones."""
        line = spline(pts, steps); m = len(line)
        W = np.array([(w, w) if not isinstance(w, (tuple, list)) else w for w in widths], float)
        t = np.linspace(0, len(pts) - 1, m); i = np.minimum(t.astype(int), len(pts) - 2); f = (t - i)[:, None]
        W = W[i] + (W[i + 1] - W[i]) * (f * f * (3 - 2 * f) * .5 + f * .5)
        rings, X0, Y = [], None, None
        for k in range(m):
            T = unit(line[min(k + 1, m - 1)] - line[max(k - 1, 0)])
            if Y is None:
                Y = np.asarray(up, float)
                if abs(unit(Y).dot(T)) > .98: Y = np.array([0, 0, 1.])
            Y = unit(Y - T * Y.dot(T)); X = np.cross(Y, T)                                 # carried along from ring to ring: no sudden twist
            if X0 is None: X0 = 1 if X[0] >= -1e-9 else -1
            X = X * X0
            a = 2 * np.pi * (np.arange(n) + .5) / n
            r = np.array([shape(q, k / (m - 1)) for q in a]) if shape else np.ones(n)
            rings.append(line[k] + (np.cos(a) * r)[:, None] * X * W[k, 0] / 2 + (np.sin(a) * r)[:, None] * Y * W[k, 1] / 2)
        for k in range(m - 1):
            b = bone((k + .5) / (m - 1)) if callable(bone) else bone
            for j in range(n):
                h = (j + 1) % n
                s.quad(b, rings[k][j], rings[k][h], rings[k + 1][h], rings[k + 1][j], (line[k] + line[k + 1]) / 2, paint, ((j + .5) / n, (j + 1.5) / n), (k / (m - 1), (k + 1) / (m - 1)), over_=.12 if callable(bone) else .05, d=d)
        for end, k, dr in ((0, 0, -1), (1, m - 1, 1)):                                    # a blunt end is closed with a small dome
            if not caps[end] or W[k].max() < 1.2: continue
            b = bone(float(end)) if callable(bone) else bone
            T = unit(line[min(k + 1, m - 1)] - line[max(k - 1, 0)]) * dr; R, C = rings[k], line[k]
            prev = R
            for q, out in ((.62, .19), (.04, .27)):
                nxt = C + (R - C) * q + T * W[k].min() * out
                for j in range(n):
                    h = (j + 1) % n
                    s.quad(b, prev[j], prev[h], nxt[h], nxt[j], C - T * W[k].max(), paint, ((j + .5) / n, (j + 1.5) / n), (end, end), d=d)
                prev = nxt

    def ball(s, bone, c, size, paint, n=10, rings=6, d=None, shape=None, tilt=(0, 0, 1)):
        c, T = np.asarray(c, float), unit(tilt); size = np.broadcast_to(np.asarray(size, float), 3)
        q = np.linspace(0, np.pi, rings + 1)
        s.loft(bone, [c - T * math.cos(a) * size[2] / 2 for a in q], [(max(.02, math.sin(a)) * size[0], max(.02, math.sin(a)) * size[1]) for a in q], paint, n, 1, caps=(False, False), d=d, shape=shape)

    def cone(s, bone, pts, w0, paint, n=5, steps=2, w1=.05, d=None, mid=.62):
        """Tooth, claw, horn, tuft: pts from root to tip."""
        k = len(pts) - 1
        wide = lambda f: tuple((a * (1 - f ** (1 / mid) * (1 - w1)) for a in (w0 if isinstance(w0, tuple) else (w0, w0))))
        s.loft(bone, pts, [wide(i / k) for i in range(k + 1)], paint, n, steps, caps=(False, False), d=d)

    def tuft(s, bone, p, d_, ln, w, paint, bend=(0, 0, 0), n=4, flat_=.5):
        p, d_ = np.asarray(p, float), unit(d_); b = np.asarray(bend, float)
        s.cone(bone, [p, p + (d_ * .5 + b * .25) * ln, p + (d_ + b) * ln], (w, w * flat_), paint, n, 2)

    def blade(s, bone, pts, w, side, paint, steps=3, tip=.12, d=None):
        """A feather or a fin: a flat strip along pts, side = across it. One quad a step, seen from both sides."""
        L = spline(pts, steps); m = len(L); side = unit(side)
        hw = [w / 2 * (math.sin(math.pi * (.22 + .5 * min(1, f * 1.6))) if f < .55 else 1 - (1 - tip) * ((f - .55) / .45) ** 1.5) for f in np.linspace(0, 1, m)]
        for k in range(m - 1):
            f = (k + .5) / (m - 1); b = bone(f) if callable(bone) else bone; T = L[k + 1] - L[k]; z = np.cross(side, unit(T)); z = z if z[1] >= 0 else -z
            s.quad(b, L[k] - side * hw[k], L[k] + side * hw[k], L[k + 1] + side * hw[k + 1], L[k + 1] - side * hw[k + 1], (L[k] + L[k + 1]) / 2 - z, paint, v=(k / (m - 1), (k + 1) / (m - 1)), d=d, thick=.06)

    def on(s, bone, inside, d):
        """Where a ray from a point inside leaves the part: (point, normal)."""
        o, d = np.asarray(inside, float), unit(d); best = None
        for p in s.plates:
            if p["bone"] != bone: continue
            z = p["M"][:, 2]; q = d.dot(z)
            if q < .05: continue
            t = (p["c"] - o).dot(z) / q; h = o + d * t - p["c"]
            if t > 0 and abs(h.dot(p["M"][:, 0])) <= p["w"] / 2 + .01 and abs(h.dot(p["M"][:, 1])) <= p["h"] / 2 + .01 and (best is None or t > best[0]): best = (t, z)
        assert best, "nothing there"
        return o + d * best[0], best[1]

    def stick(s, bone, inside, dir_, w, h, paint, up=(0, 1, 0), out=.5, d=None, face=None):
        """A picture laid on the skin where the ray comes out."""
        c, n = s.on(bone, inside, dir_); n = unit(n + (unit(face) if face is not None else unit(dir_)) * .8); x = unit(np.cross(up, n))
        s.decal(bone, c + n * out, x, np.cross(n, x), w, h, paint, d)
        return c

    def decal(s, bone, c, right, up, w, h, paint, d=None):
        """A flat picture (eye, seal): paint gets c.u 0..1 left to right and c.v 0..1 bottom to top, and may give 4 channels."""
        c, x, y = np.asarray(c, float), unit(right), np.asarray(up, float); y = unit(y - x * y.dot(x))
        a, b = c - y * h / 2, c + y * h / 2
        z = np.cross(x, y)
        s.quad(bone, a - x * w / 2, a + x * w / 2, b + x * w / 2, b - x * w / 2, c - z, paint, over_=0, d=d)

    def finish(s, atlas=2048, light=.35):
        order = sorted(range(len(s.plates)), key=lambda i: -s.plates[i]["px"][1])
        img = np.zeros((atlas, atlas, 4), np.uint8); x = y = row = 0
        for i in order:
            w, h = s.plates[i]["px"]
            if x + w > atlas: x, y, row = 0, y + row, 0
            assert y + h <= atlas, "atlas full"
            s.plates[i]["at"] = (x, y); x += w; row = max(row, h)
        groups = {}
        for p in s.plates: groups.setdefault(id(p["paint"]), []).append(p)
        for g in groups.values():
            N = np.concatenate([np.broadcast_to(p["M"][:, 2], (p["px"][0] * p["px"][1], 3)) for p in g])
            c = Ctx(np.concatenate([p["P"].reshape(-1, 3) for p in g]), N, np.concatenate([p["U"].ravel() for p in g]), np.concatenate([p["V"].ravel() for p in g]))
            col = np.asarray(g[0]["paint"](c), float)
            al = col[:, 3:4] if col.shape[1] == 4 else np.full((len(col), 1), 255.)
            col = np.clip(col[:, :3] * (1 - light * .5 + light * .5 * N[:, 1:2]), 0, 255)       # bellies darker, backs lighter, as painted
            col = np.concatenate([col, al], 1).astype(np.uint8); o = 0
            for p in g:
                w, h = p["px"]; u, v = p["at"]
                img[v:v + h, u:u + w] = col[o:o + w * h].reshape(h, w, 4); o += w * h
        for p in s.plates:
            w, h = p["px"]; u, v = p["at"]; c = p["c"] - p["M"][:, 2] * p["t"] / 2
            s.by[p["bone"]]["cubes"].append({"origin": [round(float(q), 3) for q in (c[0] - p["w"] / 2, c[1] - p["h"] / 2, c[2] - p["t"] / 2)],
                "size": [round(float(p["w"]), 3), round(float(p["h"]), 3), p["t"]], "pivot": [round(float(q), 3) for q in c], "rotation": [round(a, 2) for a in angles(p["M"])],
                "uv": {"south": {"uv": [u + .02, v + .02], "uv_size": [w - .04, h - .04]}}})
        s.rows = y + row
        return s.bones, Image.fromarray(img, "RGBA")


# ------------------------------------------------------------------ looking at it
def _w(a, t):
    """An animation channel at time t (dict of time -> vector)."""
    k = sorted(a, key=float); ts = [float(q) for q in k]
    val = lambda q: np.array(a[q]["post"] if isinstance(a[q], dict) else a[q], float)
    if t <= ts[0]: return val(k[0])
    for i in range(1, len(ts)):
        if t <= ts[i]: return val(k[i - 1]) + (val(k[i]) - val(k[i - 1])) * (t - ts[i - 1]) / ((ts[i] - ts[i - 1]) or 1)
    return val(k[-1])


def faces(bones, anim=None, t=0):
    par, M = {b["name"]: b for b in bones}, {}

    def world(n):
        if n in M: return M[n]
        b = par[n]; p = np.array(b["pivot"], float); r = np.array(b.get("rotation", [0, 0, 0]), float); mv = np.zeros(3); sc = np.ones(3)
        ch = (anim or {}).get(n, {})
        if "rotation" in ch: r = r + _w(ch["rotation"], t)
        if "position" in ch: mv = _w(ch["position"], t)
        if "scale" in ch: sc = _w(ch["scale"], t) if isinstance(ch["scale"], dict) else np.broadcast_to(np.array(ch["scale"], float), 3)
        A = rotm(*r) * sc[None]; o = p + mv - A @ p
        if b.get("parent"):
            PA, po = world(b["parent"]); A, o = PA @ A, PA @ o + po
        M[n] = (A, o); return M[n]
    out = []
    for b in bones:
        A, o = world(b["name"])
        for c in b.get("cubes", []):
            lo = np.array(c["origin"], float); hi = lo + np.array(c["size"], float); i = c.get("inflate", 0); lo, hi = lo - i, hi + i
            (x0, y0, z0), (x1, y1, z1) = lo, hi
            R = rotm(*c["rotation"]) if c.get("rotation") else np.eye(3); p = np.array(c.get("pivot", [0, 0, 0]), float)
            F = {"north": [(x1,y1,z0),(x0,y1,z0),(x0,y0,z0),(x1,y0,z0)], "south": [(x0,y1,z1),(x1,y1,z1),(x1,y0,z1),(x0,y0,z1)], "east": [(x1,y1,z1),(x1,y1,z0),(x1,y0,z0),(x1,y0,z1)],
                 "west": [(x0,y1,z0),(x0,y1,z1),(x0,y0,z1),(x0,y0,z0)], "up": [(x1,y1,z1),(x0,y1,z1),(x0,y1,z0),(x1,y1,z0)], "down": [(x1,y0,z0),(x0,y0,z0),(x0,y0,z1),(x1,y0,z1)]}
            for f, q in F.items():
                if f in c["uv"]: out.append((((np.array(q, float) - p) @ R.T + p) @ A.T + o, c["uv"][f]))
    return out


L0, L1 = unit((.2, 1, -.7)), unit((-.2, 1, .7))


def shot(bones, tex, yaw=30, pitch=12, size=(640, 640), anim=None, t=0, frame=None, bg=(120, 150, 190), lit=True):
    """The creature with Minecraft's entity light, fitted to the picture (or to frame = (middle, units per picture))."""
    a, b = math.radians(yaw), math.radians(pitch)
    V = np.array([[1, 0, 0], [0, math.cos(b), math.sin(b)], [0, -math.sin(b), math.cos(b)]]) @ np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]])
    FS = faces(bones, anim, t); A = np.array([q for q, _ in FS]); B = A @ V.T
    if frame: mid, span = V @ np.asarray(frame[0], float), frame[1]
    else:
        lo, hi = B.reshape(-1, 3).min(0), B.reshape(-1, 3).max(0); mid = (lo + hi) / 2; span = max((hi - lo)[0] / size[0], (hi - lo)[1] / size[1]) * max(size) * 1.04
    W, H = size; k = max(size) / span
    T = np.asarray(tex.convert("RGBA"), float); img = np.zeros((H, W, 3)); img[:] = bg; zb = np.full((H, W), 1e9)
    for (q, uv), g in zip(FS, B):
        S = np.stack([W / 2 + (g[:, 0] - mid[0]) * k, H / 2 - (g[:, 1] - mid[1]) * k], 1)
        e1, e2 = S[1] - S[0], S[3] - S[0]; det = e1[0] * e2[1] - e1[1] * e2[0]
        if abs(det) < 1e-9: continue
        x0, x1, y0, y1 = int(max(0, S[:, 0].min())), int(min(W, S[:, 0].max() + 1)), int(max(0, S[:, 1].min())), int(min(H, S[:, 1].max() + 1))
        if x1 <= x0 or y1 <= y0: continue
        ys, xs = np.mgrid[y0:y1, x0:x1] + .5
        dx, dy = xs - S[0, 0], ys - S[0, 1]; s = (dx * e2[1] - dy * e2[0]) / det; r = (e1[0] * dy - e1[1] * dx) / det
        ok = (s >= 0) & (s < 1) & (r >= 0) & (r < 1)
        if not ok.any(): continue
        z = g[0, 2] + s * (g[1, 2] - g[0, 2]) + r * (g[3, 2] - g[0, 2])
        (u, v), (w, h) = uv["uv"], uv["uv_size"]
        c = T[np.clip((v + r * h).astype(int), 0, T.shape[0] - 1), np.clip((u + s * w).astype(int), 0, T.shape[1] - 1)]
        m = ok & (c[..., 3] > 25) & (z < zb[y0:y1, x0:x1])
        N = unit(np.cross(q[1] - q[0], q[0] - q[3])); li = min(1, .4 + .6 * (max(0, N.dot(L0)) + max(0, N.dot(L1)))) if lit else 1
        zb[y0:y1, x0:x1][m] = z[m]; img[y0:y1, x0:x1][m] = c[..., :3][m] * li
    return Image.fromarray(img.clip(0, 255).astype(np.uint8))


def sheet(bones, tex, views=((30, 10), (90, 5), (200, 25), (0, 5)), size=(620, 560), **k):
    im = Image.new("RGB", (size[0] * 2, size[1] * ((len(views) + 1) // 2)))
    for i, (y, p) in enumerate(views): im.paste(shot(bones, tex, y, p, size, **k), (i % 2 * size[0], i // 2 * size[1]))
    return im


def bounds(bones):
    a = np.array([q for q, _ in faces(bones)]).reshape(-1, 3); return a.min(0).round(), a.max(0).round()


def wave(length, n, f):
    return {str(round(length * i / n, 3)): [round(float(q), 2) for q in f(2 * math.pi * i / n)] for i in range(n + 1)}


def write(bones, tex, geo, png, box=(48, 40)):
    g = {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": "geometry.unknown", "texture_width": tex.width, "texture_height": tex.height,
         "visible_bounds_width": box[0], "visible_bounds_height": box[1], "visible_bounds_offset": [0, box[1] / 4, 0]}, "bones": bones}]}
    json.dump(g, open(os.path.join(RES, geo), "w"), separators=(",", ":")); tex.save(os.path.join(RES, png), optimize=True)
