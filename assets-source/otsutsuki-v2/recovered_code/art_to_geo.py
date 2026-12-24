"""Turn a side-on weapon picture into a 3D GeckoLib model (9 Dec 2026, Kinshiki third try: the user wants far more
detail than hand-placed cubes give). The picture's outline is cut into a grid of rows; every row run becomes a slab,
and thicker slabs are stacked on both sides where the shape is far from its edge (or as wide as the front view says), so
the weapon is rounded instead of flat. The picture itself is the texture: the side faces show it unchanged, the edges
take the colour of the pixels at that edge. The halo is a see-through shell around the outline.

build(name, side_png, height_units, rows, max_thick, front_png=None, tex=1024, halo=0.6) -> (geo json, texture Image, boxes)
Boxes are kept for the Blender preview (blender_preview_tex.py)."""
import math

import numpy as np
from PIL import Image, ImageFilter


def _load(path):
    img = Image.open(path).convert("RGBA")
    a = np.array(img.getchannel("A"))
    ys, xs = np.nonzero(a > 40)
    return img.crop((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1))


def _dist(mask):
    """City-block distance of each inside cell to the outline (cells)."""
    h, w = mask.shape
    d = np.where(mask, 10 ** 6, 0).astype(np.int64)
    for y in range(h):
        for x in range(w):
            if d[y, x]:
                d[y, x] = min(d[y, x], (d[y - 1, x] + 1) if y else 1, (d[y, x - 1] + 1) if x else 1)
    for y in range(h - 1, -1, -1):
        for x in range(w - 1, -1, -1):
            if d[y, x]:
                d[y, x] = min(d[y, x], (d[y + 1, x] + 1) if y < h - 1 else 1, (d[y, x + 1] + 1) if x < w - 1 else 1)
    return d


def build(name, side_png, height_units, rows, max_thick, front_png=None, tex=1024, halo=0.6, levels=4):
    art = _load(side_png)
    aw, ah = art.size
    cols = max(1, round(rows * aw / ah))
    cell = height_units / rows                       # model units per grid cell
    # texture: the art, fit into tex x tex; the grid maps onto it
    k = min(tex / aw, tex / ah)
    tw, th = max(1, int(aw * k)), max(1, int(ah * k))
    texture = Image.new("RGBA", (tex, tex))
    texture.paste(art.resize((tw, th), Image.LANCZOS), (0, 0))
    # the halo's colour: a soft pink swatch in the bottom-right corner
    sw = 8
    for x in range(tex - sw, tex):
        for y in range(tex - sw, tex):
            texture.putpixel((x, y), (255, 80, 150, 90))
    mask = np.array(art.resize((cols, rows), Image.BOX).getchannel("A")) > 110
    dist = _dist(mask)
    # thickness per cell: rounded from the outline, capped by the front view's width at that height (if given)
    cap = np.full(rows, max_thick, np.float64)
    if front_png:
        fr = _load(front_png)
        fm = np.array(fr.resize((max(1, round(rows * fr.width / fr.height)), rows), Image.BOX).getchannel("A")) > 110
        cap = np.clip(fm.sum(axis=1) * cell, cell, max_thick)
    thick = np.minimum(dist * cell * 1.6, cap[:, None]) * mask
    thick = np.maximum(thick, cell * 0.6) * mask
    steps = [max_thick * (i + 1) / levels for i in range(levels)]
    u_per_cell, v_per_cell = tw / cols, th / rows

    boxes = []   # (x0, x1, y0, y1, z0, z1, faces{dir: (u, v, w, h)})
    for li, t in enumerate(steps):
        inner = 0 if li == 0 else steps[li - 1] / 2
        outer = t / 2
        need = thick >= (t if li else 0.0001) - 1e-9 if li else mask
        # runs per row, merged down while identical
        open_runs = {}
        for r in range(rows + 1):
            runs = set()
            if r < rows:
                x = 0
                while x < cols:
                    if need[r, x]:
                        x0 = x
                        while x < cols and need[r, x]:
                            x += 1
                        runs.add((x0, x))
                    else:
                        x += 1
            for run in list(open_runs):
                if run not in runs:
                    boxes.extend(_slabs(run, open_runs.pop(run), r, li, inner, outer, rows, cell, u_per_cell, v_per_cell, tex))
            for run in runs:
                open_runs.setdefault(run, r)
    # halo: one see-through slab per merged run of the dilated outline, a little thicker than the core
    if halo:
        dil = np.array(Image.fromarray(mask.astype(np.uint8) * 255).filter(ImageFilter.MaxFilter(3))) > 0
        hz = max_thick / 2 + halo
        hu = (tex - sw + 2, tex - sw + 2, 4, 4)
        for r0, r1, x0, x1 in _rects(dil):
            boxes.append(((x0 * cell - halo * 0.5, x1 * cell + halo * 0.5, (rows - r1) * cell, (rows - r0) * cell, -hz, hz),
                          {f: hu for f in ("north", "south", "east", "west", "up", "down")}, "halo"))
    return _geo(name, boxes, tex, cols * cell, height_units), texture, boxes


def _rects(m):
    rows, cols = m.shape
    out, open_runs = [], {}
    for r in range(rows + 1):
        runs = set()
        if r < rows:
            x = 0
            while x < cols:
                if m[r, x]:
                    x0 = x
                    while x < cols and m[r, x]:
                        x += 1
                    runs.add((x0, x))
                else:
                    x += 1
        for run in list(open_runs):
            if run not in runs:
                out.append((open_runs.pop(run), r, run[0], run[1]))
        for run in runs:
            open_runs.setdefault(run, r)
    return out


def _slabs(run, r0, r1, li, inner, outer, rows, cell, uc, vc, tex):
    """Rows r0..r1 (top-down in the picture) of run x0..x1 at stack level li: the middle slab, or a front and back slab."""
    x0, x1 = run
    X0, X1 = x0 * cell, x1 * cell
    Y0, Y1 = (rows - r1) * cell, (rows - r0) * cell
    side = (x0 * uc, r0 * vc, (x1 - x0) * uc, (r1 - r0) * vc)
    faces = {"north": side, "south": (side[0] + side[2], side[1], -side[2], side[3]),   # back face mirrored
             "west": (x0 * uc, r0 * vc, max(1.0, uc * 0.5), side[3]),                     # edge colours: the run's ends
             "east": ((x1 - 0.5) * uc, r0 * vc, max(1.0, uc * 0.5), side[3]),
             "up": (x0 * uc, r0 * vc, side[2], max(1.0, vc * 0.5)), "down": (x0 * uc, (r1 - 0.5) * vc, side[2], max(1.0, vc * 0.5))}
    if li == 0:
        return [((X0, X1, Y0, Y1, -outer, outer), faces, "core")]
    return [((X0, X1, Y0, Y1, -outer, -inner), faces, "core"), ((X0, X1, Y0, Y1, inner, outer), faces, "core")]


def _geo(name, boxes, tex, width, height):
    """Bedrock geometry, the weapon centred on x with its foot at y 0; per-face UVs."""
    cx = width / 2
    cubes = []
    for (x0, x1, y0, y1, z0, z1), faces, _ in boxes:
        uv = {f: {"uv": [round(u, 3), round(v, 3)], "uv_size": [round(w, 3), round(h, 3)]} for f, (u, v, w, h) in faces.items()}
        cubes.append({"origin": [round(-(x1 - cx), 4), round(y0, 4), round(z0, 4)],
                      "size": [round(x1 - x0, 4), round(y1 - y0, 4), round(z1 - z0, 4)], "uv": uv})
    bounds = max(1, math.ceil(max(width, height) / 16))
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry." + name, "texture_width": tex, "texture_height": tex,
                        "visible_bounds_width": bounds + 1, "visible_bounds_height": bounds + 1, "visible_bounds_offset": [0, height / 32, 0]},
        "bones": [{"name": "root", "pivot": [0, 0, 0], "cubes": cubes}]}]}
