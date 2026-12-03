"""The Avalon (mistwood) longbow as a real 3D item model, built from its own 256 px drawings.

    python assets-source/items/make_longbow_3d.py        (from the project root)

Each drawing (the bow at rest and its three pulling stages) is read at 64 x 64: stray scraps not joined to the
bow are dropped, and every row of the bow becomes boxes, the limbs and grip thick, the one-cell-wide string and
fine edges thin, each face showing the drawing itself. The drawing stands upright, so in the hand the model is
turned 45 degrees further than vanilla's diagonal bow (the z rotations below), which aims it where the player
looks. In the inventory it lies face-on and diagonal like vanilla's bow icon, centred on the drawn bow (turned
sideways it showed as an off-centre sliver, 11-20).
"""
import json
import os

import numpy as np
from PIL import Image
from scipy import ndimage

RES = "src/main/resources/assets/naruto_shinobi_nations"
NS = "naruto_shinobi_nations"
N = 64                       # cells across the drawing
CELL = 16.0 / N              # model units per cell
THICK, THIN = 1.6, 0.45      # how deep the limbs and the string are


def cells(path):
    img = np.array(Image.open(path).convert("RGBA"))
    k = img.shape[0] // N
    alpha = img[..., 3].reshape(N, k, N, k).max(axis=(1, 3)) > 90
    lab, n = ndimage.label(alpha, structure=np.ones((3, 3)))
    if n > 1:   # keep the bow, drop scraps that do not touch it
        sizes = ndimage.sum(alpha, lab, range(1, n + 1))
        alpha = lab == (1 + int(np.argmax(sizes)))
    return alpha


def elements(alpha):
    out = []
    for row in range(N):
        c = 0
        while c < N:
            if not alpha[row, c]:
                c += 1
                continue
            c1 = c
            while c1 + 1 < N and alpha[row, c1 + 1]:
                c1 += 1
            width = c1 - c + 1
            depth = THIN if width <= 1 else THICK
            x0, x1 = c * CELL, (c1 + 1) * CELL
            y1 = 16 - row * CELL
            y0 = y1 - CELL
            u0, u1, v0, v1 = x0, x1, 16 - y1, 16 - y0
            side = lambda uc: [uc, v0, uc + CELL * 0.5, v1]   # a sliver of the drawing's edge colour
            out.append({
                "from": [round(x0, 4), round(y0, 4), round(8 - depth / 2, 4)],
                "to": [round(x1, 4), round(y1, 4), round(8 + depth / 2, 4)],
                "faces": {
                    "north": {"uv": [u1, v0, u0, v1], "texture": "#layer0"},
                    "south": {"uv": [u0, v0, u1, v1], "texture": "#layer0"},
                    "west": {"uv": side(u0), "texture": "#layer0"},
                    "east": {"uv": side(u1 - CELL * 0.5), "texture": "#layer0"},
                    "up": {"uv": [u0, v0, u1, v0 + CELL * 0.5], "texture": "#layer0"},
                    "down": {"uv": [u0, v1 - CELL * 0.5, u1, v1], "texture": "#layer0"},
                },
            })
            c = c1 + 1
    return out


# vanilla bow's transforms, each turned a further -45 degrees about z (the drawing is upright, vanilla's is diagonal)
DISPLAY = {
    "thirdperson_righthand": {"rotation": [-80, 260, -85], "translation": [-1, -2, 2.5], "scale": [1.7, 1.7, 1.7]},
    "thirdperson_lefthand": {"rotation": [-80, -280, -5], "translation": [-1, -2, 2.5], "scale": [1.7, 1.7, 1.7]},
    "firstperson_righthand": {"rotation": [0, -90, -20], "translation": [1.13, 3.2, 1.13], "scale": [1.15, 1.15, 1.15]},
    "firstperson_lefthand": {"rotation": [0, 90, -70], "translation": [1.13, 3.2, 1.13], "scale": [1.15, 1.15, 1.15]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.6, 0.6, 0.6]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
}


GUI_TURN, GUI_SCALE = -45.0, 1.0


def gui(elems):
    """Face-on, turned to vanilla's diagonal, with the bow's own centre moved to the slot's centre."""
    xs = [v for e in elems for v in (e["from"][0], e["to"][0])]
    ys = [v for e in elems for v in (e["from"][1], e["to"][1])]
    dx, dy = (min(xs) + max(xs)) / 2 - 8, (min(ys) + max(ys)) / 2 - 8
    a = np.radians(GUI_TURN)
    rx, ry = dx * np.cos(a) - dy * np.sin(a), dx * np.sin(a) + dy * np.cos(a)
    return {"rotation": [0, 0, GUI_TURN], "translation": [round(-rx * GUI_SCALE, 2), round(-ry * GUI_SCALE, 2), 0],
            "scale": [GUI_SCALE] * 3}


def main():
    for name in ("mistwood_longbow", "mistwood_longbow_pulling_0", "mistwood_longbow_pulling_1", "mistwood_longbow_pulling_2"):
        alpha = cells(f"{RES}/textures/item/{name}.png")
        model = {"ambientocclusion": False, "gui_light": "front",
                 "textures": {"layer0": f"{NS}:item/{name}", "particle": f"{NS}:item/{name}"},
                 "elements": elements(alpha)}
        model["display"] = {**DISPLAY, "gui": gui(model["elements"])}
        if name == "mistwood_longbow":
            model["overrides"] = [
                {"predicate": {"pulling": 1}, "model": f"{NS}:item/mistwood_longbow_pulling_0"},
                {"predicate": {"pulling": 1, "pull": 0.65}, "model": f"{NS}:item/mistwood_longbow_pulling_1"},
                {"predicate": {"pulling": 1, "pull": 0.9}, "model": f"{NS}:item/mistwood_longbow_pulling_2"},
            ]
        with open(f"{RES}/models/item/{name}.json", "w", encoding="utf-8") as f:
            json.dump(model, f, indent=1)
        print(name, len(model["elements"]), "boxes")


if __name__ == "__main__":
    main()
