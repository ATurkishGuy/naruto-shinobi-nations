"""The tailed beasts as solid Blockbench cubes. The parts keep the calls of beastkit (loft, cone, ball ...), but each one becomes a few
chunky boxes: a round part is a stepped stack of three, a taper is a row of ever smaller ones. `push` in bb_push.py puts the result
into the open Blockbench project, box for box."""
import math
import numpy as np
from PIL import Image
from beastkit import Beast as _Woven, Ctx, spline, unit, angles

SIDES = {"north": ((1, 1, 0), (0, 1, 0), (1, 0, 0)), "south": ((0, 1, 1), (1, 1, 1), (0, 0, 1)), "east": ((1, 1, 1), (1, 1, 0), (1, 0, 1)),
         "west": ((0, 1, 0), (0, 1, 1), (0, 0, 0)), "up": ((1, 1, 1), (0, 1, 1), (1, 1, 0)), "down": ((1, 0, 0), (0, 0, 0), (1, 0, 1))}
NORMAL = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}


def widths_at(widths, t):
    W = np.array([(w, w) if not isinstance(w, (tuple, list)) else w for w in widths], float)
    i = np.minimum(int(t), len(W) - 2); return W[i] + (W[i + 1] - W[i]) * (t - i)


class Beast(_Woven):
    def __init__(s, density=1.5, seed=1):
        super().__init__(1.5, seed); s.solids = []

    # ---- one box: its middle, its axes (columns: across, up, along) and sizes; line = the piece of the part it stands for (for c.u and c.v)
    def solid(s, bone, c, M, size, paint, line=None, only=None):
        size = np.maximum(np.asarray(size, float), .3)
        s.solids.append(dict(bone=bone, c=np.asarray(c, float), M=np.asarray(M, float), size=size, paint=paint, line=line, only=only))
        return s.solids[-1]

    def box(s, bone, c, size, paint, rot=(0, 0, 0), **k):
        from beastkit import rotm
        return s.solid(bone, c, rotm(*rot), size, paint, **k)

    def loft(s, bone, pts, widths, paint, n=10, steps=4, up=(0, 1, 0), shape=None, caps=(False, True), d=None, seg=None, fine=None):
        fineL = spline(pts, 12); acc = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(fineL, axis=0), axis=1))]); total = acc[-1]
        if total < 1e-6: return
        T = np.linspace(0, len(pts) - 1, len(fineL)); at = lambda q: np.array([np.interp(q * total, acc, fineL[:, i]) for i in range(3)])
        W = lambda q: widths_at(widths, float(np.interp(q * total, acc, T)))
        mean = np.mean([W(q).mean() for q in (.1, .3, .5, .7, .9)])
        m = seg or int(np.clip(round(total / max(1.2, mean * (.42 if mean > 62 else .80))), 2 if len(pts) > 2 else 1, 12))
        Y = None; joints = [at(k / m) for k in range(m + 1)]
        if seg is None and callable(bone):                                               # a chain bends at its bones, so boxes end there
            m = max(4, round(m / 4) * 4); joints = [at(k / m) for k in range(m + 1)]
        dirs = [unit(joints[k + 1] - joints[k]) for k in range(m)]
        for k in range(m):
            T_ = dirs[k]
            if Y is None:
                Y = np.asarray(up, float)
                if abs(unit(Y).dot(T_)) > .98: Y = np.array([0, 0, 1.])
            Y = unit(Y - T_ * Y.dot(T_)); X = np.cross(Y, T_)
            q = (k + .5) / m; w, h = W(q)
            if shape: w *= (shape(0, q) + shape(math.pi, q)) / 2; h *= (shape(math.pi / 2, q) + shape(-math.pi / 2, q)) / 2
            bend = max([math.acos(np.clip(T_.dot(dirs[j]), -1, 1)) for j in (k - 1, k + 1) if 0 <= j < m] or [0])
            a, b = joints[k], joints[k + 1]; L = np.linalg.norm(b - a); over = max(w, h) / 2 * math.tan(bend / 2) * 1.5 + .25
            lo = over if k else 0; hi = over if k < m - 1 else 0
            c = (a - T_ * lo + b + T_ * hi) / 2; L = L + lo + hi
            bn = bone(q) if callable(bone) else bone; M = np.stack([X, Y, T_], 1); line = (a, b, k / m, (k + 1) / m, X, Y)
            e = 1 + .012 * (k % 2)                                                          # neighbours never share a plane
            r = fine if fine is not None else 5 if min(w, h) >= 62 else 3 if min(w, h) >= 13 else 2 if min(w, h) >= 5.5 else 1
            for fw, fh, dl in {5: ((1, .44, -.16), (.95, .62, -.05), (.82, .82, 0), (.62, .95, -.07), (.44, 1, -.18)), 3: ((1, .58, -.10), (.80, .82, 0), (.58, 1, -.12)), 2: ((1, .66, 0), (.66, 1, -.08)), 1: ((.92, .92, 0),)}[r]:
                s.solid(bn, c, M, (w * fw * e, h * fh * e, L + dl * min(w, h) * (.5 if 0 < k < m - 1 else 1)), paint, line)
        for end, p, dr, q, D in ((0, joints[0], -1, .02, dirs[0]), (1, joints[-1], 1, .98, dirs[-1])):    # blunt ends get a smaller box on top
            w, h = W(q)
            if caps[end] and min(w, h) > 6:
                Y2 = np.asarray(up, float) if abs(unit(up).dot(D)) < .98 else np.array([0, 0, 1.]); Y2 = unit(Y2 - D * Y2.dot(D)); X = np.cross(Y2, D); t = min(w, h) * .16
                s.solid(bone(float(end)) if callable(bone) else bone, p + D * dr * t * .5, np.stack([X, Y2, D], 1), (w * .74, h * .74, t * 1.6), paint, (p, p + D, end, end, X, Y2))

    def ball(s, bone, c, size, paint, n=10, rings=6, d=None, shape=None, tilt=(0, 0, 1)):
        w, h, l = np.broadcast_to(np.asarray(size, float), 3); T = unit(tilt); Y = np.array([0, 1., 0]) if abs(T[1]) < .98 else np.array([0, 0, 1.]); Y = unit(Y - T * Y.dot(T))
        X = np.cross(Y, T); c = np.asarray(c, float); M = np.stack([X, Y, T], 1); ln = (c - T * l / 2, c + T * l / 2, 0, 1, X, Y)
        for f in (((.96, .62, .62), (.62, .96, .62), (.62, .62, .96), (.82, .82, .82)) if min(w, h, l) > 7 else ((.92, .7, .7), (.7, .92, .92))): s.solid(bone, c, M, (w * f[0], h * f[1], l * f[2]), paint, ln)

    def cone(s, bone, pts, w0, paint, n=5, steps=2, w1=.05, d=None, mid=.62):
        w0 = np.asarray(w0 if isinstance(w0, tuple) else (w0, w0), float); L = sum(np.linalg.norm(np.subtract(b, a)) for a, b in zip(pts, pts[1:]))
        k = int(np.clip(round(L / max(1.5, w0.max() * .8)), 2, 5)); P = spline(pts, 8); f = np.linspace(0, len(P) - 1, k + 1); Q = [P[int(round(q))] for q in f]; Y = None
        for i in range(k):
            T = unit(Q[i + 1] - Q[i]); Y = np.array([0, 1., 0]) if Y is None else Y
            if abs(Y.dot(T)) > .98: Y = np.array([0, 0, 1.])
            Y = unit(Y - T * Y.dot(T)); X = np.cross(Y, T); g = (i + .25) / k; w = np.maximum(w0 * (1 - g ** (1 / mid)) + .5, .7); ln = np.linalg.norm(Q[i + 1] - Q[i])
            s.solid(bone, (Q[i] + Q[i + 1]) / 2 - T * ln * .06, np.stack([X, Y, T], 1), (w[0], w[1], ln * 1.12), paint, (Q[i], Q[i + 1], i / k, (i + 1) / k, X, Y))

    def blade(s, bone, pts, w, side, paint, steps=3, tip=.12, d=None):
        k = max(4, min(8, (len(pts) - 1) * 2)); P = spline(pts, 8); Q = [P[int(round(q))] for q in np.linspace(0, len(P) - 1, k + 1)]; side = unit(side)
        for i in range(k):
            f = (i + .5) / k; b = bone(f) if callable(bone) else bone; T = unit(Q[i + 1] - Q[i]); X = unit(side - T * side.dot(T)); Y = np.cross(T, X)
            hw = w * (math.sin(math.pi * (.22 + .5 * min(1, f * 1.6))) if f < .55 else 1 - (1 - tip) * ((f - .55) / .45) ** 1.5); ln = np.linalg.norm(Q[i + 1] - Q[i])
            s.solid(b, (Q[i] + Q[i + 1]) / 2, np.stack([X, Y, T], 1), (hw, 1.6, ln * 1.06), paint, (Q[i], Q[i + 1], i / k, (i + 1) / k, X, Y))

    def on(s, bone, inside, d):
        o, d = np.asarray(inside, float), unit(d); best = None
        for p in s.solids:
            if p["bone"] != bone: continue
            q, v = (o - p["c"]) @ p["M"], d @ p["M"]; v = np.where(np.abs(v) < 1e-9, 1e-9, v); a, b = (-p["size"] / 2 - q) / v, (p["size"] / 2 - q) / v
            t0, t1 = np.minimum(a, b).max(), np.maximum(a, b); i = t1.argmin()
            if t0 < t1[i] and t1[i] > 0 and (best is None or t1[i] > best[0]): best = (t1[i], p["M"][:, i] * np.sign(v[i]))
        assert best, "nothing there"
        return o + d * best[0], best[1]

    def decal(s, bone, c, right, up, w, h, paint, d=None):
        """A picture (eye, seal) as a thin plate standing off the skin."""
        x, y = unit(right), np.asarray(up, float); y = unit(y - x * y.dot(x)); z = np.cross(x, y)
        s.solid(bone, np.asarray(c, float), np.stack([x, y, z], 1), (w, h, .5), paint, "picture", ("south",))

    def grow(s, bones, c, k):
        c = np.array(c, float)
        for p in s.solids:
            if p["bone"] in bones:
                p["c"] = c + (p["c"] - c) * k; p["size"] = p["size"] * k
                if isinstance(p["line"], tuple): a, b, *r = p["line"]; p["line"] = (c + (a - c) * k, c + (b - c) * k, *r)

    # ---- painting and packing
    def finish(s, atlas=2048, light=.35):
        for s.D in (1.5, 1.25, 1., .8, .65):                                                        # the giants get a coarser grain
            try: return s._finish(atlas, light)
            except OverflowError: pass
        raise OverflowError("atlas full ")

    def _finish(s, atlas, light):
        by = {}
        for p in s.solids: by.setdefault(p["bone"], []).append(p)
        F = []
        for p in s.solids:
            near = [q for q in by[p["bone"]] if q is not p and q["only"] is None and np.linalg.norm(q["c"] - p["c"]) < (np.linalg.norm(q["size"]) + np.linalg.norm(p["size"])) / 2]
            for f, (c0, c1, c3) in SIDES.items():
                if p["only"] and f not in p["only"]: continue
                K = [p["c"] + p["M"] @ ((np.array(q) - .5) * p["size"]) for q in (c0, c1, c3)]
                w, h = np.linalg.norm(K[1] - K[0]), np.linalg.norm(K[2] - K[0]); D = 4 if p["line"] == "picture" else s.D
                pw, ph = max(1, round(w * D)), max(1, round(h * D)); x, y = (np.arange(pw) + .5) / pw, (np.arange(ph) + .5) / ph
                P = K[0] + x[None, :, None] * (K[1] - K[0]) + y[:, None, None] * (K[2] - K[0]); hid = np.zeros((ph, pw), bool)
                for q in near: hid |= (np.abs((P - q["c"]) @ q["M"]) < q["size"] / 2 - .02).all(-1)
                if hid.all(): continue                                                      # buried in the next box: nobody sees it
                r, c = np.where(~hid); o = (r.min(), r.max() + 1, c.min(), c.max() + 1)
                U, V = np.zeros((ph, pw)), np.zeros((ph, pw))
                if p["line"] == "picture": U[:], V[:] = x[None], 1 - y[:, None]
                elif p["line"]:
                    a, b, v0, v1, X, Y = p["line"]; g = P - a; ax = b - a; U = (np.arctan2(g @ Y, g @ X) / (2 * np.pi)) % 1; V = np.clip(v0 + (v1 - v0) * (g @ ax) / max(1e-9, ax.dot(ax)), 0, 1)
                F.append(dict(p=p, f=f, px=(pw, ph), P=P, U=U, V=V, n=p["M"] @ np.array(NORMAL[f], float)))
        F.sort(key=lambda q: -q["px"][1]); img = np.zeros((atlas, atlas, 4), np.uint8); x = y = row = 0
        for q in F:
            w, h = q["px"]
            if x + w > atlas: x, y, row = 0, y + row, 0
            if y + h > atlas: raise OverflowError
            q["at"] = (x, y); x += w; row = max(row, h)
        groups = {}
        for q in F: groups.setdefault(id(q["p"]["paint"]), []).append(q)
        for g in groups.values():
            N = np.concatenate([np.broadcast_to(q["n"], (q["px"][0] * q["px"][1], 3)) for q in g])
            col = np.asarray(g[0]["p"]["paint"](Ctx(np.concatenate([q["P"].reshape(-1, 3) for q in g]), N, np.concatenate([q["U"].ravel() for q in g]), np.concatenate([q["V"].ravel() for q in g]))), float)
            al = col[:, 3:4] if col.shape[1] == 4 else np.full((len(col), 1), 255.); col = np.concatenate([np.clip(col[:, :3] * (1 - light * .5 + light * .5 * N[:, 1:2]), 0, 255), al], 1).astype(np.uint8); o = 0
            for q in g:
                w, h = q["px"]; u, v = q["at"]; T = col[o:o + w * h].reshape(h, w, 4).copy(); o += w * h
                if min(w, h) >= 7 and q["p"]["line"] != "picture" and (T[..., 3] > 250).all():      # a hand-painted edge: light above, dark below
                    k = np.ones((h, w)); k[0] = 1.12; k[:, 0] *= 1.05; k[-1] = .84; k[:, -1] *= .92; T[..., :3] = np.clip(T[..., :3] * k[..., None], 0, 255).astype(np.uint8)
                img[v:v + h, u:u + w] = T
        done = {}
        for q in F:
            p = q["p"]; i = id(p)
            if i not in done:
                done[i] = {"origin": [round(float(v), 3) for v in p["c"] - p["size"] / 2], "size": [round(float(v), 3) for v in p["size"]], "pivot": [round(float(v), 3) for v in p["c"]],
                           "rotation": [round(a, 2) for a in angles(p["M"])], "uv": {}}
                if not any(done[i]["rotation"]): del done[i]["rotation"], done[i]["pivot"]
                s.by[p["bone"]]["cubes"].append(done[i])
            (u, v), (w, h) = q["at"], q["px"]; done[i]["uv"][q["f"]] = {"uv": [u + .02, v + .02], "uv_size": [w - .04, h - .04]}
        s.rows = y + row; s.plates = F
        return s.bones, Image.fromarray(img, "RGBA")
