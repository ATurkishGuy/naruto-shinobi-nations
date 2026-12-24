"""Z-buffered orthographic preview of a .geo.json (per-face UVs, cube rotations; bone rotations at rest ignored), with
Minecraft's fixed face light. Faces of a cube are parallelograms on screen, so each is filled exactly with depth.
python zpreview.py <geo> <png> <out.png> [scale] [yaws...]   default yaws: 0 90 180 35 (front, side, back, 3/4)."""
import json, math, sys
import numpy as np
from PIL import Image

from preview_geo import rotm, faces, SHADE


def render(geo, tex, yaw, scale, size, bg=(46, 48, 58)):
    W, H = size
    a = math.radians(yaw)
    V = np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]])
    T = np.asarray(tex.convert("RGBA"), float)
    th, tw = T.shape[:2]
    img = np.zeros((H, W, 3)); img[:] = bg
    zb = np.full((H, W), np.inf)
    cx, base = W / 2, H - 20
    for pts, uv, f in faces(geo):
        q = pts @ V.T
        S = np.stack([cx + q[:, 0] * scale, base - q[:, 1] * scale], 1)
        e1, e2 = S[1] - S[0], S[3] - S[0]
        det = e1[0] * e2[1] - e1[1] * e2[0]
        if abs(det) < 1e-6:
            continue
        x0, x1 = int(max(0, S[:, 0].min())), int(min(W - 1, S[:, 0].max()) + 1)
        y0, y1 = int(max(0, S[:, 1].min())), int(min(H - 1, S[:, 1].max()) + 1)
        if x1 <= x0 or y1 <= y0:
            continue
        ys, xs = np.mgrid[y0:y1, x0:x1] + 0.5
        dx, dy = xs - S[0, 0], ys - S[0, 1]
        s = (dx * e2[1] - dy * e2[0]) / det
        t = (e1[0] * dy - e1[1] * dx) / det
        inside = (s >= 0) & (s < 1) & (t >= 0) & (t < 1)
        z = q[0, 2] + s * (q[1, 2] - q[0, 2]) + t * (q[3, 2] - q[0, 2])
        (u, v), (w, h) = uv["uv"], uv["uv_size"]
        tu = np.clip((u + s * w).astype(int), 0, tw - 1)
        tv = np.clip((v + t * h).astype(int), 0, th - 1)
        col = T[tv, tu]
        sub = zb[y0:y1, x0:x1]
        m = inside & (col[..., 3] > 20) & (z < sub)
        sub[m] = z[m]
        img[y0:y1, x0:x1][m] = col[..., :3][m] * SHADE[f]
    return Image.fromarray(img.clip(0, 255).astype(np.uint8))


def sheet(geo, tex, scale=9, yaws=(0, 90, 180, 35)):
    size = (int(scale * 44), int(scale * 64))
    out = Image.new("RGB", (size[0] * len(yaws), size[1]))
    for i, yaw in enumerate(yaws):
        out.paste(render(geo, tex, yaw, scale, size), (i * size[0], 0))
    return out


if __name__ == "__main__":
    geo = json.load(open(sys.argv[1]))["minecraft:geometry"][0]
    tex = Image.open(sys.argv[2])
    scale = float(sys.argv[4]) if len(sys.argv) > 4 else 9
    yaws = tuple(float(y) for y in sys.argv[5:]) or (0, 90, 180, 35)
    sheet(geo, tex, scale, yaws).save(sys.argv[3])
