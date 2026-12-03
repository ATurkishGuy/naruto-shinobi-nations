"""A small textured 3D view of a heroine model, for checking by eye (front, three-quarter, side, back).

Every visible texel is drawn as a little projected quad, far ones first (painter's algorithm), faces turned away are
skipped. Used by make_heroines.py; the box-UV strips are read the way the vanilla skin layout wraps around a part:
first strip the part's -x side (back to front), then the front (-z, x rising), then +x (front to back), then the back.
"""
import math

from PIL import Image, ImageDraw


def _rot(p, pivot, rot):
    """Rotates p about pivot by rot (degrees x, y, z), applied z, y, x like GeckoLib."""
    x, y, z = (p[i] - pivot[i] for i in range(3))
    rx, ry, rz = (math.radians(a) for a in rot)
    x, y = x * math.cos(rz) - y * math.sin(rz), x * math.sin(rz) + y * math.cos(rz)
    x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
    y, z = y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx)
    return (x + pivot[0], y + pivot[1], z + pivot[2])


def _face_points(o, s, face, u, v, fw, fh):
    """The 3D point of texel coordinate (u, v) (fractions 0..1 across the face) on a box face."""
    x0, y0, z0 = o
    x1, y1, z1 = o[0] + s[0], o[1] + s[1], o[2] + s[2]
    if face == "north":
        return (x0 + u * (x1 - x0), y1 - v * (y1 - y0), z0)
    if face == "south":
        return (x1 - u * (x1 - x0), y1 - v * (y1 - y0), z1)
    if face == "east":    # the -x side, back to front
        return (x0, y1 - v * (y1 - y0), z1 - u * (z1 - z0))
    if face == "west":    # the +x side, front to back
        return (x1, y1 - v * (y1 - y0), z0 + u * (z1 - z0))
    if face == "up":      # v from the back to the front
        return (x0 + u * (x1 - x0), y1, z1 - v * (z1 - z0))
    return (x0 + u * (x1 - x0), y0, z0 + v * (z1 - z0))   # down


NORMALS = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (-1, 0, 0), "west": (1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}


def render(model, img, cube_faces, S, yaw=0.0, pitch=12.0, scale=11, size=(300, 420)):
    """yaw 0 looks at the front; positive turns the model to show its +x side (her left)."""
    tex = img.load()
    bones = {b["name"]: b for b in model.bones}
    ya, pa = math.radians(yaw), math.radians(pitch)

    def view(p):
        x, y, z = p
        x, z = x * math.cos(ya) - z * math.sin(ya), x * math.sin(ya) + z * math.cos(ya)
        y, z = y * math.cos(pa) + z * math.sin(pa), -y * math.sin(pa) + z * math.cos(pa)   # seen from a little above
        return (size[0] / 2 + x * scale, size[1] - 30 - y * scale, z)

    def place(bone, p):
        while bone is not None:   # up the chain: each bone's own rotation about its pivot
            if bone.get("rotation"):
                p = _rot(p, bone["pivot"], bone["rotation"])
            bone = bones.get(bone.get("parent"))
        return p

    quads = []
    for b in model.bones:
        for c in b["cubes"]:
            inf = c.get("inflate", 0)
            o = [c["origin"][i] - inf for i in range(3)]
            s = [c["size"][i] + 2 * inf for i in range(3)]
            fr = cube_faces(c)
            for face, (fx, fy, fw, fh) in fr.items():
                n = NORMALS[face]
                tip = place(b, _rot(tuple(o[i] + s[i] / 2 + n[i] for i in range(3)), c.get("pivot", (0, 0, 0)), c.get("rotation", (0, 0, 0))))
                mid = place(b, _rot(tuple(o[i] + s[i] / 2 for i in range(3)), c.get("pivot", (0, 0, 0)), c.get("rotation", (0, 0, 0))))
                if view(tip)[2] - view(mid)[2] > 0.0:
                    continue   # turned away from the eye
                W, H = max(1, int(round(fw * S))), max(1, int(round(fh * S)))
                for ty in range(H):
                    for tx in range(W):
                        col = tex[min(img.size[0] - 1, int(fx * S) + tx), min(img.size[1] - 1, int(fy * S) + ty)]
                        if col[3] < 128:
                            continue
                        pts = []
                        for du, dv in ((0, 0), (1, 0), (1, 1), (0, 1)):
                            p = _face_points(o, s, face, (tx + du) / W, (ty + dv) / H, fw, fh)
                            p = _rot(p, c.get("pivot", (0, 0, 0)), c.get("rotation", (0, 0, 0)))
                            pts.append(view(place(b, p)))
                        light = {"up": 1.0, "north": 0.97, "south": 0.8, "east": 0.85, "west": 0.85, "down": 0.6}[face]
                        quads.append((sum(q[2] for q in pts) / 4, [(q[0], q[1]) for q in pts],
                                      tuple(int(col[i] * light) for i in range(3)) + (255,)))
    quads.sort(key=lambda q: -q[0])
    out = Image.new("RGBA", size, (60, 66, 78, 255))
    d = ImageDraw.Draw(out)
    for _, pts, col in quads:
        d.polygon(pts, fill=col, outline=col)
    return out


def sheet(model, img, cube_faces, S):
    views = [render(model, img, cube_faces, S, yaw=a) for a in (0, 35, 90, 180)]
    out = Image.new("RGBA", (sum(v.size[0] for v in views), views[0].size[1]), (60, 66, 78, 255))
    x = 0
    for v in views:
        out.paste(v, (x, 0))
        x += v.size[0]
    return out
