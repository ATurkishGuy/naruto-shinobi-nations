"""Kinshiki as GeckoLib cubes (user, 17 Dec 2026: "küplerle yap, Minecraft mantığı; çok küp ama oyunu kastırmasın").

Takes the smooth mesh parts (make_kinshiki_mesh.py -> models/kinshiki/<part>.nsmesh, mod model space: x = his left,
y up, -z his front; the same space as geo/entity/kinshiki_form.geo.json) and fills them with voxels: the head at half a
pixel, the rest at one pixel. A surface voxel takes the colour of the nearest triangle, so eyes, veins and lines come out
as pixel strokes. Boxes are merged greedily: surface voxels only join boxes of their own colour, hidden voxels join any.
The texture is a palette: one 8x8 cell per colour.

Run:  python voxel_kinshiki.py <assets dir> <out dir>
Writes <out>/kinshiki_voxel.geo.json, <out>/kinshiki_voxel.png and prints the cube count per part."""
import json
import os
import sys

import numpy as np
from PIL import Image
from scipy import ndimage
from scipy.spatial import cKDTree

ASSETS = sys.argv[1]
OUT = sys.argv[2]
RES = {"head": 0.5}
BONES = [   # name, parent, pivot (kinshiki_form.geo.json)
    ("root", None, [0, 0, 0]), ("body", "root", [0, 18, 0]), ("head", "body", [0, 40, -1]),
    ("right_arm", "body", [-12, 37, 0]), ("right_forearm", "right_arm", [-12, 26, 0]),
    ("right_item", "right_forearm", [-12, 14.5, -1]), ("right_leg", "root", [-5, 18, 0]),
    ("right_shin", "right_leg", [-5, 7.5, 0]), ("left_arm", "body", [12, 37, 0]),
    ("left_forearm", "left_arm", [12, 26, 0]), ("left_leg", "root", [5, 18, 0]), ("left_shin", "left_leg", [5, 7.5, 0]),
]
PARTS = ["body", "head", "right_arm", "right_forearm", "right_leg", "right_shin", "left_arm", "left_forearm",
         "left_leg", "left_shin"]


def load(part):
    colors, verts, faces = [], [], []
    for line in open(os.path.join(ASSETS, "models", "kinshiki", part + ".nsmesh")):
        t = line.split()
        if not t:
            continue
        if t[0] == "c":
            colors.append(tuple(int(x) for x in t[1:4]))
        elif t[0] == "v":
            verts.append([float(x) for x in t[1:4]])
        elif t[0] == "f":
            faces.append([int(x) for x in t[1:5]])
    v = np.array(verts)
    f = np.array(faces)
    return colors, v[f[:, :3]], f[:, 3]   # tris (n, 3, 3), colour index per tri


def solid(tris, lo, shape, r):
    """Inside test by z-ray parity per (x, y) column; voxel centres."""
    nx, ny, nz = shape
    inside = np.zeros(shape, bool)
    a, b, c = tris[:, 0], tris[:, 1], tris[:, 2]
    zs = lo[2] + (np.arange(nz) + 0.5) * r
    for i in range(nx):
        x = lo[0] + (i + 0.5) * r
        sel = (np.minimum(np.minimum(a[:, 0], b[:, 0]), c[:, 0]) <= x) & (np.maximum(np.maximum(a[:, 0], b[:, 0]), c[:, 0]) >= x)
        A, B, C = a[sel], b[sel], c[sel]
        for j in range(ny):
            y = lo[1] + (j + 0.5) * r
            d = (B[:, 1] - C[:, 1]) * (A[:, 0] - C[:, 0]) + (C[:, 0] - B[:, 0]) * (A[:, 1] - C[:, 1])
            ok = np.abs(d) > 1e-12
            w0 = ((B[:, 1] - C[:, 1]) * (x - C[:, 0]) + (C[:, 0] - B[:, 0]) * (y - C[:, 1])) / np.where(ok, d, 1)
            w1 = ((C[:, 1] - A[:, 1]) * (x - C[:, 0]) + (A[:, 0] - C[:, 0]) * (y - C[:, 1])) / np.where(ok, d, 1)
            w2 = 1 - w0 - w1
            hit = ok & (w0 >= 0) & (w1 >= 0) & (w2 >= 0)
            if not hit.any():
                continue
            z = np.sort(w0[hit] * A[hit, 2] + w1[hit] * B[hit, 2] + w2[hit] * C[hit, 2])
            keep = np.concatenate([[True], np.diff(z) > 1e-4])   # a ray through a shared edge counts once
            z = z[keep]
            for k in range(0, len(z) - 1, 2):
                inside[i, j] |= (zs > z[k]) & (zs < z[k + 1])
    return inside


FACES = {   # corner 0 = texel (0,0), corner 1 = +u, corner 3 = +v (same table as preview_geo.py)
    "north": ((1, 1, 0), (0, 1, 0), (0, 0, 0), (1, 0, 0)), "south": ((0, 1, 1), (1, 1, 1), (1, 0, 1), (0, 0, 1)),
    "east": ((1, 1, 1), (1, 1, 0), (1, 0, 0), (1, 0, 1)), "west": ((0, 1, 0), (0, 1, 1), (0, 0, 1), (0, 0, 0)),
    "up": ((1, 1, 1), (0, 1, 1), (0, 1, 0), (1, 1, 0)), "down": ((1, 0, 0), (0, 0, 0), (0, 0, 1), (1, 0, 1)),
}
NORMAL = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}
DENSITY = {"head": 8}   # texels per model pixel; 4 elsewhere


def samples(tris, tcol, colors, per_px2):
    """Random points over the mesh surface, each carrying its triangle's colour."""
    rng = np.random.default_rng(7)
    area = 0.5 * np.linalg.norm(np.cross(tris[:, 1] - tris[:, 0], tris[:, 2] - tris[:, 0]), axis=1)
    n = int(area.sum() * per_px2) + 1
    t = rng.choice(len(tris), n, p=area / area.sum())
    r1, r2 = rng.random(n), rng.random(n)
    flip = r1 + r2 > 1
    r1[flip], r2[flip] = 1 - r1[flip], 1 - r2[flip]
    pts = tris[t, 0] + r1[:, None] * (tris[t, 1] - tris[t, 0]) + r2[:, None] * (tris[t, 2] - tris[t, 0])
    rgb = np.array(colors)[tcol[t]]
    return pts, rgb


def greedy(inside):
    """Geometry-only boxes (i0, j0, k0, i1, j1, k1), half-open; colour lives in the texture."""
    nx, ny, nz = inside.shape
    free = inside.copy()
    boxes = []
    for i in range(nx):
        for j in range(ny):
            for k in range(nz):
                if not free[i, j, k]:
                    continue
                i1, j1, k1 = i + 1, j + 1, k + 1
                while i1 < nx and free[i1, j:j1, k:k1].all():
                    i1 += 1
                while j1 < ny and free[i:i1, j1, k:k1].all():
                    j1 += 1
                while k1 < nz and free[i:i1, j:j1, k1].all():
                    k1 += 1
                free[i:i1, j:j1, k:k1] = False
                boxes.append((i, j, k, i1, j1, k1))
    return boxes


def pack(rects, width):
    """Shelf packing; rects = [(w, h)], returns [(x, y)] and the used height."""
    order = sorted(range(len(rects)), key=lambda n: -rects[n][1])
    pos, x, y, row = [None] * len(rects), 0, 0, 0
    for n in order:
        w, h = rects[n]
        if x + w > width:
            x, y, row = 0, y + row, 0
        pos[n] = (x, y)
        x, row = x + w, max(row, h)
    return pos, y + row


def main():
    os.makedirs(OUT, exist_ok=True)
    faces_out, cubes_by_bone, total = [], {}, 0   # faces_out: (bone, cube index, face, texel image)
    for part in PARTS:
        colors, tris, tcol = load(part)
        r, dens = RES.get(part, 1.0), DENSITY.get(part, 4)
        lo = np.floor(tris.reshape(-1, 3).min(0) / r) * r - r
        hi = np.ceil(tris.reshape(-1, 3).max(0) / r) * r + r
        shape = tuple(int(round(x)) for x in (hi - lo) / r)
        inside = solid(tris, lo, shape, r)
        occ = ndimage.uniform_filter(inside.astype(float), size=max(3, int(round(2.5 / r))) | 1, mode="constant")
        pts, rgb = samples(tris, tcol, colors, (dens * 1.5) ** 2)
        tree = cKDTree(pts)
        cubes = []
        for box in greedy(inside):
            i0, j0, k0, i1, j1, k1 = box
            o = lo + np.array([i0, j0, k0]) * r
            size = np.array([i1 - i0, j1 - j0, k1 - k0]) * r
            cube = {"origin": [round(float(x), 3) for x in o], "size": [round(float(x), 3) for x in size], "uv": {}}
            for f, corners in FACES.items():
                nrm = np.array(NORMAL[f])
                ax = int(np.argmax(np.abs(nrm)))
                # visible if any voxel just outside this face is empty
                sl = [slice(i0, i1), slice(j0, j1), slice(k0, k1)]
                edge = (box[ax + 3] if nrm[ax] > 0 else box[ax] - 1)
                sl[ax] = slice(edge, edge + 1)
                outside = np.pad(inside, 1)[tuple(slice(s.start + 1, s.stop + 1) for s in sl)]
                if outside.all():
                    cube["uv"][f] = None
                    continue
                c = [o + np.array(k) * size for k in corners]
                du, dv = c[1] - c[0], c[3] - c[0]
                W = max(1, int(round(np.linalg.norm(du) * dens)))
                H = max(1, int(round(np.linalg.norm(dv) * dens)))
                gu, gv = np.meshgrid((np.arange(W) + 0.5) / W, (np.arange(H) + 0.5) / H)
                p = c[0] + gu[..., None] * du + gv[..., None] * dv
                _, near = tree.query(p.reshape(-1, 3))
                col = rgb[near].reshape(H, W, 3).astype(float)
                q = (p + nrm * 0.6 * r - lo) / r - 0.5   # ambient occlusion from the voxels in front of the texel
                ao = ndimage.map_coordinates(occ, q.reshape(-1, 3).T, order=1, mode="constant").reshape(H, W)
                col *= np.clip(1.0 - (ao - 0.3) * 1.1, 0.62, 1.06)[..., None]
                faces_out.append((part, len(cubes), f, np.clip(col, 0, 255).astype(np.uint8)))
                cube["uv"][f] = len(faces_out) - 1
            cubes.append(cube)
        cubes_by_bone[part] = cubes
        total += len(cubes)
        print(part, "res", r, "voxels", int(inside.sum()), "cubes", len(cubes))

    rects = [(img.shape[1], img.shape[0]) for *_, img in faces_out] + [(2, 2)]   # last: shared cell for hidden faces
    for width in (256, 512, 1024, 2048):
        pos, used = pack(rects, width)
        if used <= width:
            break
    atlas = np.zeros((width, width, 4), np.uint8)
    for (x, y), (*_, img) in zip(pos, faces_out):
        atlas[y:y + img.shape[0], x:x + img.shape[1], :3] = img
        atlas[y:y + img.shape[0], x:x + img.shape[1], 3] = 255
    hx, hy = pos[-1]
    atlas[hy:hy + 2, hx:hx + 2] = (60, 60, 66, 255)
    Image.fromarray(atlas).save(os.path.join(OUT, "kinshiki_voxel.png"))
    for part, cubes in cubes_by_bone.items():
        for cube in cubes:
            for f, n in cube["uv"].items():
                if n is None:
                    cube["uv"][f] = {"uv": [hx, hy], "uv_size": [2, 2]}
                else:
                    (x, y), (w, h) = pos[n], rects[n]
                    cube["uv"][f] = {"uv": [x, y], "uv_size": [w, h]}
    print("total cubes", total, "faces", len(faces_out), "atlas", width)

    bones = []
    for name, parent, pivot in BONES:
        b = {"name": name, "pivot": pivot}
        if parent:
            b["parent"] = parent
        if cubes_by_bone.get(name):
            b["cubes"] = cubes_by_bone[name]
        bones.append(b)
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.kinshiki_voxel", "texture_width": width, "texture_height": width,
                        "visible_bounds_width": 4, "visible_bounds_height": 4, "visible_bounds_offset": [0, 1.75, 0]},
        "bones": bones}]}
    with open(os.path.join(OUT, "kinshiki_voxel.geo.json"), "w") as f:
        json.dump(geo, f, separators=(",", ":"))


if __name__ == "__main__":
    main()
