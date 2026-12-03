"""Armor generator engine: cubes on GeckoLib armor bones, per-face painted textures, atlas packing, previews, icons.

Editable source of every armor set: armor_sets.py (what each set is made of) + this file (how it is built).
Run:  python assets-source/armor/armor_sets.py     (from the project root)
The generated .geo.json files open in Blockbench (Bedrock entity) for hand edits.
"""
import json, math, os
import numpy as np
from PIL import Image

D = 2  # texture pixels per model unit

BONES = {
    'armorHead': (None, (0, 24, 0)), 'armorBody': (None, (0, 24, 0)),
    'armorRightArm': (None, (-5, 22, 0)), 'armorLeftArm': (None, (5, 22, 0)),
    'armorRightLeg': (None, (-1.9, 12, 0)), 'armorLeftLeg': (None, (1.9, 12, 0)),
    'armorRightBoot': (None, (-1.9, 12, 0)), 'armorLeftBoot': (None, (1.9, 12, 0)),
    # cloth: children of the body / head, moved by animations/armor.animation.json
    'clothFront': ('armorBody', (0, 12.5, -2.6)), 'clothBack': ('armorBody', (0, 12.5, 2.6)),
    'clothRight': ('armorBody', (-4.6, 12.5, 0)), 'clothLeft': ('armorBody', (4.6, 12.5, 0)),
    'bow': ('armorBody', (0, 12, 3)), 'tails': ('armorHead', (0, 29.5, 4.6)), 'veil': ('armorHead', (0, 30.6, 0)),
}
MIRROR = {'armorRightArm': 'armorLeftArm', 'armorRightLeg': 'armorLeftLeg', 'armorRightBoot': 'armorLeftBoot',
          'clothRight': 'clothLeft'}
FACES = ('north', 'south', 'east', 'west', 'up', 'down')
FACE_SHADE = {'up': 1.06, 'north': 1.0, 'south': 0.95, 'east': 0.91, 'west': 0.91, 'down': 0.74}


def col(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def shade(c, f):
    return tuple(max(0, min(255, int(round(v * f)))) for v in c[:3])


def mix(a, b, t):
    return tuple(int(round(a[i] * (1 - t) + b[i] * t)) for i in range(3))


def _noise(x, y, seed):
    n = (x * 374761393 + y * 668265263 + seed * 1442695041) & 0xFFFFFFFF
    n = (n ^ (n >> 13)) * 1274126177 & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


# ---------------------------------------------------------------- painting helpers (img: HxWx4 uint8)

def px(img, x, y, c, a=255):
    h, w = img.shape[:2]
    if 0 <= x < w and 0 <= y < h:
        img[y, x] = (c[0], c[1], c[2], a)


def rect(img, x0, y0, x1, y1, c, a=255):
    h, w = img.shape[:2]
    x0, y0, x1, y1 = max(0, x0), max(0, y0), min(w, x1), min(h, y1)
    if x1 > x0 and y1 > y0:
        img[y0:y1, x0:x1] = (c[0], c[1], c[2], a)


def hline(img, y, c, x0=0, x1=None):
    h, w = img.shape[:2]
    if y < 0: y += h
    rect(img, x0, y, w if x1 is None else x1, y + 1, c)


def vline(img, x, c, y0=0, y1=None):
    h, w = img.shape[:2]
    if x < 0: x += w
    rect(img, x, y0, x + 1, h if y1 is None else y1, c)


def border(img, c, sides='tblr'):
    if 't' in sides: hline(img, 0, c)
    if 'b' in sides: hline(img, -1, c)
    if 'l' in sides: vline(img, 0, c)
    if 'r' in sides: vline(img, -1, c)


def decal(img, rows, pal, cx=0.5, cy=0.5):
    """Pixel art: rows of chars, pal maps a char to a colour; '.' leaves the pixel, '_' makes it transparent."""
    h, w = img.shape[:2]
    dw, dh = max(len(r) for r in rows), len(rows)
    x0, y0 = int(round(cx * w - dw / 2.0)), int(round(cy * h - dh / 2.0))
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch == '.': continue
            if ch == '_': px(img, x0 + i, y0 + j, (0, 0, 0), 0)
            else: px(img, x0 + i, y0 + j, pal[ch])


def mat(base, grad=0.10, noise=0.035, post=None, faces=None):
    """A cloth/metal surface: base colour, face shading, a soft top-to-bottom gradient and a little grain.
    post(face, img) paints details on top. faces: dict face -> other base colour."""
    def paint(face, w, h, seed):
        b = (faces or {}).get(face, base)
        img = np.zeros((h, w, 4), np.uint8)
        fs = FACE_SHADE[face]
        for y in range(h):
            g = 1.0 + grad * (0.5 - (y + 0.5) / h) if face not in ('up', 'down') else 1.0
            for x in range(w):
                n = 1.0 + noise * (_noise(x, y, seed) - 0.5) * 2
                img[y, x, :3] = shade(b, fs * g * n)
                img[y, x, 3] = 255
        if post: post(face, img)
        return img
    return paint


def posts(*fns):
    def run(face, img):
        for fn in fns:
            if fn: fn(face, img)
    return run


# ---------------------------------------------------------------- model

class Model:
    def __init__(self, key):
        self.key = key
        self.cubes = []

    # armor: how far layers stand off the body. Below 1, a layer sits 0.27 + inf * scale off it (see slim)
    inflate_scale = 1.0

    def slim(self, bone, inf):
        if inf <= 0 or self.inflate_scale == 1.0: return inf
        # just outside the skin's own outer layer: 0.25 on the body, 0.5 on the head
        return max(0.52 if bone == 'armorHead' else 0.27, 0.27 + inf * self.inflate_scale)

    def cube(self, bone, o, s, m, inf=0.0, rot=None, piv=None):
        self.cubes.append(dict(bone=bone, o=tuple(o), s=tuple(s), m=m, inf=self.slim(bone, inf), rot=rot, piv=piv))

    def both(self, bone, o, s, m, inf=0.0, rot=None, piv=None):
        """The cube and its mirror image on the other side (right-side bone in, left-side bone added)."""
        self.cube(bone, o, s, m, inf, rot, piv)
        mo = (-(o[0] + s[0]), o[1], o[2])
        mrot = None if rot is None else (rot[0], -rot[1], -rot[2])
        mpiv = None if piv is None else (-piv[0], piv[1], piv[2])
        self.cube(MIRROR.get(bone, bone), mo, s, m, inf, mrot, mpiv)

    # -- build: paint every face, pack the atlas, write geo + texture
    def build(self):
        faces = []
        for ci, c in enumerate(self.cubes):
            w, h, d = c['s']
            dims = {'north': (w, h), 'south': (w, h), 'east': (d, h), 'west': (d, h), 'up': (w, d), 'down': (w, d)}
            c['img'] = {}
            for fi, f in enumerate(FACES):
                pw, ph = max(1, int(round(dims[f][0] * D))), max(1, int(round(dims[f][1] * D)))
                c['img'][f] = c['m'](f, pw, ph, ci * 7 + fi)
                faces.append((c, f))
        faces.sort(key=lambda cf: -cf[0]['img'][cf[1]].shape[0])
        for size in (64, 128, 256, 512, 1024):
            x = y = rowh = 0
            ok = True
            for c, f in faces:
                h, w = c['img'][f].shape[:2]
                if x + w > size: x, y, rowh = 0, y + rowh, 0
                if y + h > size: ok = False; break
                c.setdefault('uv', {})[f] = (x, y, w, h)
                x += w; rowh = max(rowh, h)
            if ok: break
        assert ok, self.key
        atlas = np.zeros((size, size, 4), np.uint8)
        for c, f in faces:
            x, y, w, h = c['uv'][f]
            atlas[y:y + h, x:x + w] = c['img'][f]
        self.size, self.atlas = size, atlas
        return self

    def geo(self):
        used = {c['bone'] for c in self.cubes} | {b for b in BONES if BONES[b][0] is None}
        bones = []
        for name, (parent, pivot) in BONES.items():
            if name not in used: continue
            b = {'name': name, 'pivot': list(pivot)}
            if parent: b['parent'] = parent
            cubes = []
            for c in self.cubes:
                if c['bone'] != name: continue
                q = {'origin': list(c['o']), 'size': list(c['s']),
                     'uv': {f: {'uv': [c['uv'][f][0], c['uv'][f][1]], 'uv_size': [c['uv'][f][2], c['uv'][f][3]]} for f in FACES}}
                if c['inf']: q['inflate'] = c['inf']
                if c['rot']:
                    q['rotation'] = list(c['rot'])
                    q['pivot'] = list(c['piv'] or [c['o'][i] + c['s'][i] / 2.0 for i in range(3)])
                cubes.append(q)
            if cubes: b['cubes'] = cubes
            bones.append(b)
        return {'format_version': '1.12.0', 'minecraft:geometry': [{
            'description': {'identifier': 'geometry.armor_' + self.key, 'texture_width': self.size, 'texture_height': self.size,
                            'visible_bounds_width': 4, 'visible_bounds_height': 4, 'visible_bounds_offset': [0, 1.5, 0]},
            'bones': bones}]}


# ---------------------------------------------------------------- preview renderer (orthographic, z-buffer)

def _corners(c):
    (x0, y0, z0), (w, h, d), i = c['o'], c['s'], c['inf']
    x0, y0, z0, x1, y1, z1 = x0 - i, y0 - i, z0 - i, x0 + w + i, y0 + h + i, z0 + d + i
    quads = {
        'north': ((x0, y1, z0), (x1, y1, z0), (x0, y0, z0)), 'south': ((x1, y1, z1), (x0, y1, z1), (x1, y0, z1)),
        'west': ((x0, y1, z1), (x0, y1, z0), (x0, y0, z1)), 'east': ((x1, y1, z0), (x1, y1, z1), (x1, y0, z0)),
        'up': ((x0, y1, z1), (x1, y1, z1), (x0, y1, z0)), 'down': ((x0, y0, z0), (x1, y0, z0), (x0, y0, z1)),
    }
    if c['rot']:
        piv = np.array(c['piv'] or [c['o'][k] + c['s'][k] / 2.0 for k in range(3)], float)
        rx, ry, rz = (math.radians(a) for a in c['rot'])
        Rx = np.array([[1, 0, 0], [0, math.cos(rx), -math.sin(rx)], [0, math.sin(rx), math.cos(rx)]])
        Ry = np.array([[math.cos(ry), 0, math.sin(ry)], [0, 1, 0], [-math.sin(ry), 0, math.cos(ry)]])
        Rz = np.array([[math.cos(rz), -math.sin(rz), 0], [math.sin(rz), math.cos(rz), 0], [0, 0, 1]])
        R = Rz @ Ry @ Rx
        quads = {f: tuple(tuple(R @ (np.array(p, float) - piv) + piv) for p in q) for f, q in quads.items()}
    return quads


def render(cubes, yaw, pitch=14, scale=7, W=190, H=270):
    img = np.zeros((H, W, 4), np.uint8)
    zb = np.full((H, W), 1e9)
    a, p = math.radians(yaw), math.radians(pitch)

    def proj(pt):
        x, y, z = pt
        xr = x * math.cos(a) + z * math.sin(a)
        zr = -x * math.sin(a) + z * math.cos(a)
        yv = (y - 16) * math.cos(p) + zr * math.sin(p)
        dep = zr * math.cos(p) - (y - 16) * math.sin(p)
        return W / 2 + xr * scale, H / 2 - yv * scale, dep

    for c in cubes:
        for f, (p00, p10, p01) in _corners(c).items():
            tex = c['img'][f]
            a0, a1, a2 = proj(p00), proj(p10), proj(p01)
            ux, uy, uz = a1[0] - a0[0], a1[1] - a0[1], a1[2] - a0[2]
            vx, vy, vz = a2[0] - a0[0], a2[1] - a0[1], a2[2] - a0[2]
            det = ux * vy - uy * vx
            if abs(det) < 1e-6: continue
            xs = [a0[0], a1[0], a2[0], a1[0] + vx]; ys = [a0[1], a1[1], a2[1], a1[1] + vy]
            bx0, bx1 = max(0, int(min(xs))), min(W, int(max(xs)) + 2)
            by0, by1 = max(0, int(min(ys))), min(H, int(max(ys)) + 2)
            if bx1 <= bx0 or by1 <= by0: continue
            gx, gy = np.meshgrid(np.arange(bx0, bx1) + 0.5, np.arange(by0, by1) + 0.5)
            dx, dy = gx - a0[0], gy - a0[1]
            s = (dx * vy - dy * vx) / det
            t = (ux * dy - uy * dx) / det
            ok = (s >= 0) & (s < 1) & (t >= 0) & (t < 1)
            dep = a0[2] + s * uz + t * vz
            th, tw = tex.shape[:2]
            tx = np.clip((s * tw).astype(int), 0, tw - 1); ty = np.clip((t * th).astype(int), 0, th - 1)
            texel = tex[ty, tx]
            ok &= (texel[..., 3] > 127) & (dep < zb[by0:by1, bx0:bx1])
            sub = img[by0:by1, bx0:bx1]; subz = zb[by0:by1, bx0:bx1]
            sub[ok] = texel[ok]; subz[ok] = dep[ok]
    return img


def mannequin():
    m = Model('mannequin')
    skin = mat(col('c9a184'), noise=0.0)
    for bone, o, s in (('armorHead', (-4, 24, -4), (8, 8, 8)), ('armorBody', (-4, 12, -2), (8, 12, 4)),
                       ('armorRightArm', (-8, 12, -2), (4, 12, 4)), ('armorLeftArm', (4, 12, -2), (4, 12, 4)),
                       ('armorRightLeg', (-3.9, 0, -2), (4, 12, 4)), ('armorLeftLeg', (-0.1, 0, -2), (4, 12, 4))):
        m.cube(bone, o, s, skin)
    m.build()
    return m.cubes


def preview(model, body):
    front = render(body + model.cubes, 28)
    back = render(body + model.cubes, 208)
    out = np.zeros((front.shape[0], front.shape[1] * 2, 4), np.uint8)
    out[:, :front.shape[1]] = front; out[:, front.shape[1]:] = back
    bg = np.zeros_like(out); bg[..., :3] = (58, 64, 74); bg[..., 3] = 255
    al = out[..., 3:4] / 255.0
    bg[..., :3] = (out[..., :3] * al + bg[..., :3] * (1 - al)).astype(np.uint8)
    return bg


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, indent=1)


def write_png(path, arr):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(arr, 'RGBA').save(path)
