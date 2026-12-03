"""Organic beasts for GeckoLib: soft shapes that melt into each other, turned into small cubes.

A beast is a list of shapes (capsules from one point to another, rotated ellipsoids), each with a bone, a colour
and a blend width; paint shapes only recolour. The shapes are sampled on a voxel grid as one smooth signed
distance field (polynomial smooth-min), every voxel takes the bone and colour of the shape nearest to it,
crevices are darkened (ambient occlusion), and each bone's voxels are merged into as few boxes as possible.
Each box face carries the colours of the voxels on that side (one texel per voxel); faces no one can see get a
single texel. Output: a Bedrock / GeckoLib .geo.json, its texture, and the beast's bones for the animations.

Units: one voxel = one design unit. The model faces -z, y up, the beast's right side is -x.
"""
import math

import numpy as np
from scipy import ndimage


def rot_matrix(deg):
    x, y, z = (math.radians(v) for v in deg)
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return rz @ ry @ rx


class Shape:
    def __init__(self, bone, colour, k=2.0, paint=False):
        self.bone, self.colour, self.k, self.paint = bone, colour, k, paint


class Capsule(Shape):
    """From a to b, radius ra at a narrowing (or widening) to rb at b."""
    def __init__(self, a, b, ra, rb=None, **kw):
        super().__init__(**kw)
        self.a, self.b = np.array(a, float), np.array(b, float)
        self.ra, self.rb = ra, ra if rb is None else rb

    def sdf(self, P):
        ba = self.b - self.a
        pa = P - self.a
        t = np.clip((pa @ ba) / (ba @ ba), 0, 1)
        d = np.linalg.norm(pa - t[..., None] * ba, axis=-1)
        return d - (self.ra + (self.rb - self.ra) * t), t

    def bounds(self):
        r = max(self.ra, self.rb) + 1
        return np.minimum(self.a, self.b) - r, np.maximum(self.a, self.b) + r


class Ellipsoid(Shape):
    """Centre c, radii r, turned by rot (degrees, applied z then y then x as in Blockbench)."""
    def __init__(self, c, r, rot=(0, 0, 0), **kw):
        super().__init__(**kw)
        self.c, self.r = np.array(c, float), np.array(r, float)
        self.R = rot_matrix(rot)

    def sdf(self, P):
        q = (P - self.c) @ self.R          # into the ellipsoid's own axes
        k = np.linalg.norm(q / self.r, axis=-1)
        return (k - 1) * self.r.min(), q / self.r

    def bounds(self):
        r = self.r.max() + 1
        return self.c - r, self.c + r


def smin(a, b, k):
    if k <= 0: return np.minimum(a, b)
    h = np.clip(k - np.abs(a - b), 0, None) / k
    return np.minimum(a, b) - h * h * k * 0.25


def hash3(x, y, z, seed=0):
    n = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (seed * 2654435761)
    n = (n ^ (n >> 13)) * 1274126177
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


class Beast:
    def __init__(self, key):
        self.key = key
        self.shapes = []
        self.bones = {'root': (None, (0, 0, 0), None)}
        self.tails = 0

    def bone(self, name, parent, pivot):
        self.bones[name] = (parent, tuple(float(v) for v in pivot), None)

    def add(self, shape):
        self.shapes.append(shape)
        return shape

    def cap(self, bone, a, b, ra, rb=None, colour=None, k=2.0, mirror=False, paint=False):
        self.add(Capsule(a, b, ra, rb, bone=bone, colour=colour, k=k, paint=paint))
        if mirror:
            mb = bone.replace('right_', 'left_') if 'right_' in bone else bone
            self.add(Capsule((-a[0], a[1], a[2]), (-b[0], b[1], b[2]), ra, rb, bone=mb, colour=colour, k=k, paint=paint))

    def ell(self, bone, c, r, colour=None, rot=(0, 0, 0), k=2.0, mirror=False, paint=False):
        self.add(Ellipsoid(c, r, rot, bone=bone, colour=colour, k=k, paint=paint))
        if mirror:
            mb = bone.replace('right_', 'left_') if 'right_' in bone else bone
            self.add(Ellipsoid((-c[0], c[1], c[2]), r, (rot[0], -rot[1], -rot[2]), bone=mb, colour=colour, k=k, paint=paint))

    def tail(self, joints, radii, colour, k=1.5, parent='tails'):
        """A tail through the joints, one bone per segment (pivot at its first joint)."""
        i = self.tails = self.tails + 1
        for s in range(len(joints) - 1):
            name = f'tail{i}_{s + 1}'
            self.bone(name, parent if s == 0 else f'tail{i}_{s}', joints[s])
            self.cap(name, joints[s], joints[s + 1], radii[s], radii[s + 1], colour, k=k)

    # ------------------------------------------------------------------ voxelise

    def voxelise(self, pad=2):
        solid = [s for s in self.shapes if not s.paint]
        lo = np.floor(np.min([s.bounds()[0] for s in solid], axis=0)) - pad
        hi = np.ceil(np.max([s.bounds()[1] for s in solid], axis=0)) + pad
        xs, ys, zs = (np.arange(lo[i], hi[i]) + 0.5 for i in range(3))
        P = np.stack(np.meshgrid(xs, ys, zs, indexing='ij'), -1)
        field = np.full(P.shape[:3], 1e9)
        nearest = np.full(P.shape[:3], 1e9)
        owner = np.full(P.shape[:3], -1)
        for i, s in enumerate(solid):
            d, _ = s.sdf(P)
            field = smin(field, d, s.k)
            closer = d < nearest
            nearest[closer] = d[closer]
            owner[closer] = i
        filled = field <= 0
        # colour every filled voxel from its owner
        colour = np.zeros(P.shape[:3] + (3,), float)
        for i, s in enumerate(solid):
            mask = filled & (owner == i)
            if mask.any():
                colour[mask] = s.colour(P[mask], s) if callable(s.colour) else np.array(s.colour, float)
        for s in self.shapes:
            if not s.paint: continue
            d, _ = s.sdf(P)
            mask = filled & (d <= 0)
            if mask.any():
                colour[mask] = s.colour(P[mask], s) if callable(s.colour) else np.array(s.colour, float)
        # ambient occlusion: the more of the neighbourhood is filled, the darker
        occ = ndimage.uniform_filter(filled.astype(float), size=7, mode='constant')
        shade = np.clip(1.25 - 0.75 * occ, 0.62, 1.08)
        colour = np.clip(colour * shade[..., None], 0, 255)
        self.lo, self.filled, self.owner, self.colour, self.solid = lo, filled, owner, colour.astype(np.uint8), solid
        return self

    # ------------------------------------------------------------------ boxes, texture, geo

    def boxes(self):
        """Greedy boxes per bone: grow along x, then y, then z while every voxel is filled, same bone, unused."""
        bone_of = np.array([s.bone for s in self.solid] + [''], dtype=object)
        names = sorted(set(bone_of[:-1]))
        label = np.full(self.filled.shape, -1)
        for li, n in enumerate(names):
            ids = [i for i, s in enumerate(self.solid) if s.bone == n]
            label[self.filled & np.isin(self.owner, ids)] = li
        used = np.zeros(self.filled.shape, bool)
        out = []
        X, Y, Z = self.filled.shape
        for x in range(X):
            for y in range(Y):
                for z in range(Z):
                    l = label[x, y, z]
                    if l < 0 or used[x, y, z]: continue
                    x1 = x + 1
                    while x1 < X and label[x1, y, z] == l and not used[x1, y, z]: x1 += 1
                    y1 = y + 1
                    while y1 < Y and np.all(label[x:x1, y1, z] == l) and not used[x:x1, y1, z].any(): y1 += 1
                    z1 = z + 1
                    while z1 < Z and np.all(label[x:x1, y:y1, z1] == l) and not used[x:x1, y:y1, z1].any(): z1 += 1
                    used[x:x1, y:y1, z:z1] = True
                    out.append((names[l], (x, y, z), (x1, y1, z1)))
        self.box_list = out
        return out

    def face_texels(self, a, b):
        """Per face: (texel image HxWx3 or None when nothing can see it)."""
        (x0, y0, z0), (x1, y1, z1) = a, b
        F, C = self.filled, self.colour
        X, Y, Z = F.shape

        def outside(sl):   # is the layer just outside this face filled everywhere?
            try:
                return F[sl].all()
            except IndexError:
                return False

        faces = {}
        def hidden(cond, sl):
            return cond and F[sl].all()
        # (texel grid as the face is painted: rows top to bottom, columns along u)
        faces['north'] = None if hidden(z0 > 0, np.s_[x0:x1, y0:y1, z0 - 1]) else C[x0:x1, y0:y1, z0][:, ::-1].transpose(1, 0, 2)
        faces['south'] = None if hidden(z1 < Z, np.s_[x0:x1, y0:y1, z1]) else C[x0:x1, y0:y1, z1 - 1][::-1, ::-1].transpose(1, 0, 2)
        faces['east'] = None if hidden(x1 < X, np.s_[x1, y0:y1, z0:z1]) else C[x1 - 1, y0:y1, z0:z1][::-1, :]
        faces['west'] = None if hidden(x0 > 0, np.s_[x0 - 1, y0:y1, z0:z1]) else C[x0, y0:y1, z0:z1][::-1, ::-1]
        faces['up'] = None if hidden(y1 < Y, np.s_[x0:x1, y1, z0:z1]) else C[x0:x1, y1 - 1, z0:z1][:, ::-1].transpose(1, 0, 2)
        faces['down'] = None if hidden(y0 > 0, np.s_[x0:x1, y0 - 1, z0:z1]) else C[x0:x1, y0, z0:z1].transpose(1, 0, 2)
        return faces

    def geo(self, height_blocks, render_scale):
        """Bedrock geometry scaled so the body (tails left out) is height_blocks tall in the world."""
        boxes = self.boxes()
        body_top = max(b[2][1] for b in boxes if not b[0].startswith('tail')) + self.lo[1]
        k = height_blocks * 16.0 / render_scale / body_top
        self.scale = k
        # texture: every visible face its texels, hidden faces one shared dark texel at (0, 0)
        faces = []
        for bi, (bone, a, b) in enumerate(boxes):
            for f, img in self.face_texels(a, b).items():
                faces.append((bi, f, img))
        vis = sorted([f for f in faces if f[2] is not None], key=lambda f: -f[2].shape[0])
        for size in (256, 512, 1024, 2048):
            x, y, rowh, ok, uv = 1, 0, 0, True, {}
            for bi, f, img in vis:
                h, w = img.shape[:2]
                if x + w > size: x, y, rowh = 0, y + rowh, 0
                if y + h > size: ok = False; break
                uv[(bi, f)] = (x, y, w, h)
                x += w; rowh = max(rowh, h)
            if ok: break
        assert ok, self.key
        atlas = np.zeros((size, size, 4), np.uint8)
        atlas[0, 0] = (40, 30, 26, 255)
        for bi, f, img in vis:
            x, y, w, h = uv[(bi, f)]
            atlas[y:y + h, x:x + w, :3] = img
            atlas[y:y + h, x:x + w, 3] = 255
        bones = {}
        for name, (parent, piv, rot) in self.bones.items():
            b = {'name': name, 'pivot': [round(v * k, 3) for v in piv]}
            if parent: b['parent'] = parent
            if rot: b['rotation'] = list(rot)
            bones[name] = b
        for bi, (bone, a, b) in enumerate(boxes):
            o = [(a[i] + self.lo[i]) * k for i in range(3)]
            s = [(b[i] - a[i]) * k for i in range(3)]
            fuv = {}
            for f in ('north', 'south', 'east', 'west', 'up', 'down'):
                u = uv.get((bi, f), (0, 0, 1, 1))
                fuv[f] = {'uv': [u[0], u[1]], 'uv_size': [u[2], u[3]]}
            bones[bone].setdefault('cubes', []).append({'origin': [round(v, 3) for v in o], 'size': [round(v, 3) for v in s], 'uv': fuv})
        self.atlas = atlas
        return {'format_version': '1.12.0', 'minecraft:geometry': [{
            'description': {'identifier': 'geometry.' + self.key, 'texture_width': size, 'texture_height': size,
                            'visible_bounds_width': 40, 'visible_bounds_height': 30, 'visible_bounds_offset': [0, 8, 0]},
            'bones': list(bones.values())}]}


# ------------------------------------------------------------------ colour helpers

def fur(base, belly=None, streak=0.16, seed=1, belly_below=None, dark=None):
    """Fur: base colour with fine streaks; optionally a paler belly under a height, darker toward the back."""
    base = np.array(base, float)
    belly = None if belly is None else np.array(belly, float)
    def colour(P, s):
        xi, yi, zi = (np.floor(P[:, i]).astype(np.int64) for i in range(3))
        n = hash3(xi, yi // 2, zi, seed)                    # streaks run a little along y
        c = base[None, :] * (1 + streak * (n[:, None] - 0.5) * 2)
        if belly is not None and belly_below is not None:
            m = P[:, 1] < belly_below
            c[m] = belly * (1 + streak * 0.5 * (n[m, None] - 0.5))
        return c
    return colour


def solid(c):
    c = np.array(c, float)
    return lambda P, s: np.repeat(c[None, :], len(P), 0)


def eye(iris, pupil=(10, 6, 6), slit=True, rim=(25, 12, 10)):
    """An eye: rim, iris and pupil, by position inside its ellipsoid."""
    iris, pupil, rim = (np.array(v, float) for v in (iris, pupil, rim))
    def colour(P, s):
        _, q = s.sdf(P)
        r = np.linalg.norm(q[:, :2], axis=-1)
        c = np.repeat(iris[None, :], len(P), 0)
        c[r > 0.8] = rim
        m = (np.abs(q[:, 0]) < 0.22) & (np.abs(q[:, 1]) < 0.75) if slit else r < 0.35
        c[m] = pupil
        return c
    return colour
