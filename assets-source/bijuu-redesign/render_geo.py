"""Renders any Bedrock/GeckoLib .geo.json with its texture (bone rotations included) to a PNG, for review.

    python assets-source/bijuu-redesign/render_geo.py out.png model.geo.json texture.png [yaw ...]

Box UV and per-face UV are both read. Bone and cube rotations are applied in Blockbench's order (Z, Y, X) about
their pivots. Not exact to the pixel (no face mirroring), but enough to judge shape, proportion and colour."""
import json
import math
import sys

import numpy as np
from PIL import Image


def rx(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])


def ry(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])


def rz(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def euler(r):
    # Blockbench writes Bedrock rotations as (-x, -y, z) of its own; this puts them back
    x, y, z = (math.radians(v) for v in r)
    return rz(z) @ ry(-y) @ rx(-x)


def box_faces(o, s, uv):
    """Face -> (u, v, w, h) for Bedrock box UV."""
    w, h, d = s
    u, v = uv
    return {"up": (u + d, v, w, d), "down": (u + d + w, v, w, d), "east": (u, v + d, d, h),
            "north": (u + d, v + d, w, h), "west": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h)}


def corners(o, s, face):
    """(origin corner, u-edge end, v-edge end) of a face, as the texture lies on it (v downwards)."""
    x0, y0, z0 = o
    x1, y1, z1 = o[0] + s[0], o[1] + s[1], o[2] + s[2]
    # the same corners armor_engine paints its faces for (origin, u-edge end, v-edge end)
    return {
        "north": ((x0, y1, z0), (x1, y1, z0), (x0, y0, z0)), "south": ((x1, y1, z1), (x0, y1, z1), (x1, y0, z1)),
        "west": ((x0, y1, z1), (x0, y1, z0), (x0, y0, z1)), "east": ((x1, y1, z0), (x1, y1, z1), (x1, y0, z0)),
        "up": ((x0, y1, z1), (x1, y1, z1), (x0, y1, z0)), "down": ((x0, y0, z0), (x1, y0, z0), (x0, y0, z1)),
    }[face]


def quads(geo, tex):
    g = geo["minecraft:geometry"][0]
    tw, th = g["description"]["texture_width"], g["description"]["texture_height"]
    sx, sy = tex.shape[1] / tw, tex.shape[0] / th
    bones = {b["name"]: b for b in g["bones"]}
    cache = {}

    def world(name):
        if name in cache:
            return cache[name]
        b = bones[name]
        piv = np.array(b.get("pivot", [0, 0, 0]), float)
        R = euler(b.get("rotation", [0, 0, 0]))
        M = (np.eye(3), np.zeros(3)) if "parent" not in b or b["parent"] not in bones else world(b["parent"])
        # p -> parent(R (p - piv) + piv)
        A = M[0] @ R
        t = M[0] @ (piv - R @ piv) + M[1]
        cache[name] = (A, t)
        return cache[name]

    out = []
    for b in g["bones"]:
        A, t = world(b["name"])
        for c in b.get("cubes", []):
            o = np.array(c["origin"], float)
            s = np.array(c["size"], float)
            inf = c.get("inflate", 0)
            o2, s2 = o - inf, s + 2 * inf
            Rc = euler(c.get("rotation", [0, 0, 0]))
            cp = np.array(c.get("pivot", [0, 0, 0]), float)
            uv = c.get("uv", [0, 0])
            faces = box_faces(o, s, uv) if isinstance(uv, list) else {
                f: (*v["uv"], *v["uv_size"]) for f, v in uv.items() if "uv" in v}
            for f, (u, v, w, h) in faces.items():
                x0, x1 = sorted((u * sx, (u + w) * sx))
                y0, y1 = sorted((v * sy, (v + h) * sy))
                img = tex[int(y0):max(int(y0) + 1, int(math.ceil(y1))), int(x0):max(int(x0) + 1, int(math.ceil(x1)))]
                if w < 0: img = img[:, ::-1]
                if h < 0: img = img[::-1]
                if img.size == 0:
                    continue
                pts = [A @ (Rc @ (np.array(p) - cp) + cp) + t for p in corners(o2, s2, f)]
                out.append((pts, img))
    return out


def render(qs, yaw, pitch=18, W=420, H=420, fit=None):
    allp = np.array([p for q, _ in qs for p in q])
    lo, hi = allp.min(0), allp.max(0)
    centre = (lo + hi) / 2
    a, p = math.radians(yaw), math.radians(pitch)
    scale = fit or 0.8 * min(W, H) / max(1e-6, np.linalg.norm(hi - lo))
    img = np.zeros((H, W, 3), np.uint8)
    img[...] = (58, 64, 74)
    zb = np.full((H, W), 1e9)

    def proj(q):
        x, y, z = q - centre
        xr = x * math.cos(a) + z * math.sin(a)
        zr = -x * math.sin(a) + z * math.cos(a)
        yv = y * math.cos(p) + zr * math.sin(p)
        dep = zr * math.cos(p) - y * math.sin(p)
        return W / 2 + xr * scale, H / 2 - yv * scale, dep

    for pts, tex in qs:
        a0, a1, a2 = proj(pts[0]), proj(pts[1]), proj(pts[2])
        ux, uy, uz = a1[0] - a0[0], a1[1] - a0[1], a1[2] - a0[2]
        vx, vy, vz = a2[0] - a0[0], a2[1] - a0[1], a2[2] - a0[2]
        det = ux * vy - uy * vx
        if abs(det) < 1e-9:
            continue
        xs = [a0[0], a1[0], a2[0], a1[0] + vx]
        ys = [a0[1], a1[1], a2[1], a1[1] + vy]
        bx0, bx1 = max(0, int(min(xs))), min(W, int(max(xs)) + 2)
        by0, by1 = max(0, int(min(ys))), min(H, int(max(ys)) + 2)
        if bx1 <= bx0 or by1 <= by0:
            continue
        gx, gy = np.meshgrid(np.arange(bx0, bx1) + 0.5, np.arange(by0, by1) + 0.5)
        dx, dy = gx - a0[0], gy - a0[1]
        s = (dx * vy - dy * vx) / det
        t = (ux * dy - uy * dx) / det
        ok = (s >= 0) & (s < 1) & (t >= 0) & (t < 1)
        dep = a0[2] + s * uz + t * vz
        th, tw = tex.shape[:2]
        texel = tex[np.clip((t * th).astype(int), 0, th - 1), np.clip((s * tw).astype(int), 0, tw - 1)]
        ok &= (texel[..., 3] > 127) & (dep < zb[by0:by1, bx0:bx1])
        # a little light: faces turned toward the viewer and up are brighter
        n = np.cross(np.subtract(pts[1], pts[0]), np.subtract(pts[2], pts[0]))
        n = n / (np.linalg.norm(n) + 1e-9)
        light = 0.72 + 0.28 * abs(n[1])
        sub = img[by0:by1, bx0:bx1]
        sub[ok] = (texel[ok][:, :3] * light).astype(np.uint8)
        zb[by0:by1, bx0:bx1][ok] = dep[ok]
    return img


def sheet(geo_path, tex_path, yaws=(35, 215), size=420, label=None):
    geo = json.load(open(geo_path, encoding="utf-8"))
    tex = np.array(Image.open(tex_path).convert("RGBA"))
    qs = quads(geo, tex)
    return np.concatenate([render(qs, y, W=size, H=size) for y in yaws], axis=1)


if __name__ == "__main__":
    out, geo, tex = sys.argv[1:4]
    yaws = [float(v) for v in sys.argv[4:]] or [35, 215]
    Image.fromarray(sheet(geo, tex, yaws)).save(out)
