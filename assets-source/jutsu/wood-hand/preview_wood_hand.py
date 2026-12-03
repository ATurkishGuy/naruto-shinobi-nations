"""Offline preview of WoodHandModel (same numbers as the Java layer) -> previews/wood_hand.png.

Applies ModelPart semantics (translate pivot/16, rotate Z*Y*X) and the renderer flips (x,y,z)->(-x,-y,z),
so +Y is up and +Z is the flight direction. Views: side (flight to the right), front (looking at the palm), 3/4.
"""
import math, os
from PIL import Image, ImageDraw

def rot(v, rx, ry, rz):
    x, y, z = v
    y, z = y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx)
    x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
    x, y = x * math.cos(rz) - y * math.sin(rz), x * math.sin(rz) + y * math.cos(rz)
    return (x, y, z)

boxes = []
def part(parent, box, pivot, rotation):
    """parent: function local->model. Returns this part's transform."""
    def tf(v, parent=parent, pivot=pivot, rotation=rotation):
        r = rot(v, *rotation)
        return parent((r[0] + pivot[0], r[1] + pivot[1], r[2] + pivot[2]))
    x, y, z, w, h, d = box
    boxes.append([tf((x + i * w, y + j * h, z + k * d)) for i in (0, 1) for j in (0, 1) for k in (0, 1)])
    return tf

root = lambda v: v
part(root, (-5, -4, -52, 10, 11, 44), (0, 1, 0), (0.08, 0, 0))
part(root, (-6, -5, -58, 12, 12, 8), (0, 4, 0), (0.08, 0, 0))
part(root, (-4.5, -4, -106, 9, 10, 50), (0, 8, 0), (0.16, 0, 0))
part(root, (-7, -5, -9, 14, 12, 6), (0, 2, 0), (0, 0, 0))
part(root, (-9, -11, -4, 18, 20, 7), (0, 0, 0), (0, 0, 0))
part(root, (-8, 5, 2, 16, 4, 3), (0, 0, 0), (0, 0, 0))
part(root, (-9, -12, -4, 18, 3, 6), (0, 0, 0), (0, 0, 0))
for x, length, splay in [(-6.75, 13, -0.10), (-2.25, 15, -0.03), (2.25, 14, 0.04), (6.75, 11, 0.12)]:
    p, d = length * 0.55, length * 0.45
    f = part(root, (-2, -p, -2, 4, p, 4), (x, -11, -0.5), (-0.08, 0, splay))
    part(f, (-1.75, -d, -1.75, 3.5, d, 3.5), (0, -p, 0), (-0.22, 0, 0))
t = part(root, (-2.5, -9, -2.5, 5, 9, 5), (9, -1, 0.5), (-0.15, 0, 0.75))
part(t, (-2, -6, -2, 4, 6, 4), (0, -9, 0), (-0.25, 0, -0.25))

FACES = [(0, 1, 3, 2), (4, 6, 7, 5), (0, 4, 5, 1), (2, 3, 7, 6), (0, 2, 6, 4), (1, 5, 7, 3)]
def view(yaw, pitch, size=360):
    img = Image.new("RGB", (size, size), (42, 45, 51)); dr = ImageDraw.Draw(img)
    polys = []
    for b in boxes:
        w = [(-x, -y, z) for x, y, z in b]  # renderer flips: model -> world
        c = [rot(rot(p, 0, yaw, 0), pitch, 0, 0) for p in w]
        for f in FACES:
            pts = [c[i] for i in f]
            a, b2, c2 = pts[0], pts[1], pts[2]
            n = ((b2[1]-a[1])*(c2[2]-a[2])-(b2[2]-a[2])*(c2[1]-a[1]), (b2[2]-a[2])*(c2[0]-a[0])-(b2[0]-a[0])*(c2[2]-a[2]), (b2[0]-a[0])*(c2[1]-a[1])-(b2[1]-a[1])*(c2[0]-a[0]))
            ln = math.sqrt(sum(v * v for v in n)) or 1
            light = 0.55 + 0.45 * abs(n[1] * 0.6 + n[2] * 0.5 + n[0] * 0.3) / ln
            polys.append((sum(p[2] for p in pts) / 4, pts, light))
    for depth, pts, light in sorted(polys, key=lambda q: q[0]):
        dr.polygon([(size / 2 + p[0] * 2.6, size * 0.5 - p[1] * 2.6) for p in pts], fill=tuple(int(c * light) for c in (176, 132, 80)), outline=(70, 50, 30))
    return img
here = os.path.dirname(os.path.abspath(__file__)); os.makedirs(os.path.join(here, "previews"), exist_ok=True)
views = [view(math.pi / 2, 0), view(math.pi, 0), view(math.pi * 0.75, -0.35)]
sheet = Image.new("RGB", (3 * 370, 360), (42, 45, 51))
for i, v in enumerate(views): sheet.paste(v, (i * 370, 0))
sheet.save(os.path.join(here, "previews", "wood_hand.png")); print("ok", len(boxes), "boxes")
