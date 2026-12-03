"""Shared cuboid-sculpting helpers for the v3 Blockbench avatars.

Coordinates are Blockbench model units: 128 = full avatar height, front faces -Z.
Every cube name starts with a material tag (bone_, flesh_, armor_, trim_, flame_,
blade_, hilt_, eye_, gem_, wood_, bark_, leaf_) that paint_textures.py reads.
"""
import json, math


class Model:
    def __init__(self, name):
        self.name = name
        self.groups = []
        self.cubes = []
        self._names = set()
        self.ys = 1.0  # vertical stretch applied to everything built while it is set (heads use 1.0)

    def group(self, name, parent=None, origin=(0, 0, 0), rotation=None):
        origin = (origin[0], origin[1] * self.ys, origin[2])
        g = {"name": name, "origin": [round(v, 3) for v in origin]}
        if parent:
            g["parent"] = parent
        if rotation:
            g["rotation"] = list(rotation)
        self.groups.append(g)
        return name

    def _unique(self, name):
        base, i = name, 1
        while name in self._names:
            i += 1
            name = f"{base}_{i}"
        self._names.add(name)
        return name

    def box(self, name, parent, center, size, rotation=(0, 0, 0), origin=None, inflate=0, _raw=False):
        """Axis box centered on `center`, rotated around `origin` (defaults to its center)."""
        if not _raw and self.ys != 1.0:
            center = (center[0], center[1] * self.ys, center[2])
            size = (size[0], size[1] * self.ys, size[2])
            origin = origin and (origin[0], origin[1] * self.ys, origin[2])
        sx, sy, sz = (max(1, round(v)) for v in size)  # integer sizes keep box-UV texels square
        cx, cy, cz = center
        c = {"name": self._unique(name), "parent": parent,
             "from": [round(cx - sx / 2, 3), round(cy - sy / 2, 3), round(cz - sz / 2, 3)],
             "to": [round(cx + sx / 2, 3), round(cy + sy / 2, 3), round(cz + sz / 2, 3)],
             "origin": [round(v, 3) for v in (origin or center)]}
        if any(abs(r) > 1e-6 for r in rotation):
            c["rotation"] = [round(r, 2) for r in rotation]
        if inflate:
            c["inflate"] = inflate
        self.cubes.append(c)
        return c

    def beam(self, name, parent, a, b, thick, height=None, roll=0.0, overlap=0.6):
        """Cube stretched from point a to b (any 3D direction). Order ZYX: pitch about Z, yaw about Y."""
        a = (a[0], a[1] * self.ys, a[2])
        b = (b[0], b[1] * self.ys, b[2])
        dx, dy, dz = (b[i] - a[i] for i in range(3))
        if dx < 0:  # a box is symmetric under half turns; keep angles inside +-90
            dx, dy, dz = -dx, -dy, -dz
        length = math.sqrt(dx * dx + dy * dy + dz * dz) + thick * overlap
        yaw = math.degrees(math.atan2(-dz, math.hypot(dx, dy)))
        pitch = math.degrees(math.atan2(dy, dx))
        mid = [(a[i] + b[i]) / 2 for i in range(3)]
        return self.box(name, parent, mid, (length, height or thick, thick), (roll, yaw, pitch), _raw=True)

    def tube(self, name, parent, points, thick, height=None, steps=None):
        """Smooth Catmull-Rom chain through points; thick/height may be (start, end) for taper."""
        pts = catmull(points, steps or max(2, len(points) * 2))
        t0, t1 = thick if isinstance(thick, tuple) else (thick, thick)
        h = height if height is not None else thick
        h0, h1 = h if isinstance(h, tuple) else (h, h)
        n = len(pts) - 1
        out = []
        for i in range(n):
            f = i / max(1, n - 1)
            out.append(self.beam(f"{name}_{i}", parent, pts[i], pts[i + 1],
                                 t0 + (t1 - t0) * f, h0 + (h1 - h0) * f))
        return out

    def mirror_x(self, side_from="left", side_to="right"):
        """Duplicate every *_left group/cube onto the right side (x negated, Y/Z rotations negated)."""
        new_groups, new_cubes = [], []
        for g in self.groups:
            if side_from in g["name"]:
                m = dict(g, name=g["name"].replace(side_from, side_to),
                         origin=[-g["origin"][0], g["origin"][1], g["origin"][2]])
                if "parent" in g:
                    m["parent"] = g["parent"].replace(side_from, side_to)
                if "rotation" in g:
                    r = g["rotation"]; m["rotation"] = [r[0], -r[1], -r[2]]
                new_groups.append(m)
        for c in self.cubes:
            if side_from in c["name"] or side_from in c["parent"]:
                m = dict(c, name=c["name"].replace(side_from, side_to),
                         parent=c["parent"].replace(side_from, side_to),
                         **{"from": [-c["to"][0], c["from"][1], c["from"][2]],
                            "to": [-c["from"][0], c["to"][1], c["to"][2]],
                            "origin": [-c["origin"][0], c["origin"][1], c["origin"][2]]})
                if "rotation" in c:
                    r = c["rotation"]; m["rotation"] = [r[0], -r[1], -r[2]]
                m["name"] = self._unique(m["name"])
                new_cubes.append(m)
        self.groups += new_groups
        self.cubes += new_cubes

    def scale_group(self, group, pivot, k):
        """Uniformly scale every cube/sub-group under `group` about `pivot` (sizes stay integer)."""
        names = {group}
        for g in self.groups:
            if g.get("parent") in names:
                names.add(g["name"])
        S = lambda p: [pivot[i] + (p[i] - pivot[i]) * k for i in range(3)]
        for g in self.groups:
            if g["name"] in names and g["name"] != group:
                g["origin"] = [round(v, 3) for v in S(g["origin"])]
        for c in self.cubes:
            if c["parent"] in names:
                ctr = S([(c["from"][i] + c["to"][i]) / 2 for i in range(3)])
                size = [max(1, round((c["to"][i] - c["from"][i]) * k)) for i in range(3)]
                c["from"] = [round(ctr[i] - size[i] / 2, 3) for i in range(3)]
                c["to"] = [round(ctr[i] + size[i] / 2, 3) for i in range(3)]
                c["origin"] = [round(v, 3) for v in S(c["origin"])]

    def batch(self):
        return {"create_groups": self.groups, "create_cubes": self.cubes, "undo_label": self.name}

    def save(self, path):
        with open(path, "w", encoding="utf-8") as f:
            json.dump(self.batch(), f)
        return len(self.groups), len(self.cubes)


def catmull(points, steps):
    """Resample a Catmull-Rom spline through `points` into `steps` segments."""
    if len(points) == 2:
        return [tuple(points[0][i] + (points[1][i] - points[0][i]) * k / steps for i in range(3)) for k in range(steps + 1)]
    p = [points[0]] + list(points) + [points[-1]]
    out = []
    for k in range(steps + 1):
        t = k / steps * (len(points) - 1)
        i = min(int(t), len(points) - 2)
        u = t - i
        p0, p1, p2, p3 = p[i], p[i + 1], p[i + 2], p[i + 3]
        out.append(tuple(0.5 * ((2 * p1[j]) + (-p0[j] + p2[j]) * u + (2 * p0[j] - 5 * p1[j] + 4 * p2[j] - p3[j]) * u * u
                                + (-p0[j] + 3 * p1[j] - 3 * p2[j] + p3[j]) * u ** 3) for j in range(3)))
    return out
