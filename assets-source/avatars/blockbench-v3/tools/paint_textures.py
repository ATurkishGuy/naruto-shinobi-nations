"""Paint box-UV atlases from cube material tags (the prefix of each cube name).

python paint_textures.py <uv.json> <out.png> <palette>
Palettes share every pixel decision (seeded per cube), so the Mangekyou variants are
the same design with only the colour ramp swapped.
"""
import json, math, random, sys
from PIL import Image

PALETTES = {
    # deep, dark, mid, light, glow
    "sasuke": [(40, 12, 84), (74, 30, 146), (122, 68, 212), (172, 128, 255), (236, 222, 255)],
    "itachi": [(86, 10, 8), (156, 28, 18), (222, 66, 38), (255, 138, 88), (255, 226, 196)],
    "madara": [(10, 20, 86), (22, 48, 158), (48, 98, 228), (118, 168, 255), (214, 232, 255)],
    "obito":  [(4, 56, 66), (10, 106, 122), (28, 170, 186), (108, 222, 232), (214, 252, 255)],
    "wood":   [(52, 30, 16), (92, 56, 30), (134, 88, 50), (176, 128, 78), (214, 178, 122)],
}
LEAF = [(30, 70, 26), (52, 110, 40), (90, 156, 62)]


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


def rect(face):
    u1, v1, u2, v2 = face
    return int(min(u1, u2)), int(min(v1, v2)), int(max(u1, u2)), int(max(v1, v2))


def paint_face(px, r, mat, pal, face_name, rnd, seed=0.0):
    x0, y0, x1, y1 = r
    w, h = x1 - x0, y1 - y0
    if w <= 0 or h <= 0:
        return
    deep, dark, mid, light, glow = pal
    light_k = {"up": 1.18, "down": 0.72, "north": 1.0, "south": 0.86, "east": 0.94, "west": 0.94}[face_name]
    for y in range(h):
        for x in range(w):
            edge = min(x, y, w - 1 - x, h - 1 - y)
            fy = y / max(1, h - 1)
            # cross-section coordinate: 0 on the centre line of a long face, 1 on its long edges;
            # segment ends stay unlined so consecutive beams read as one continuous limb
            tx = abs(x - (w - 1) / 2) / max(0.5, (w - 1) / 2)
            ty = abs(y - (h - 1) / 2) / max(0.5, (h - 1) / 2)
            if min(w, h) >= 8:
                t = max(tx, ty) ** 2.2   # broad surfaces: soft pillow shading, bright only near the rim
            else:
                t = ty if w >= h else tx
            n = rnd.uniform(-0.05, 0.05)
            if mat == "flame":
                # bright core rising into a transparent flickering tip
                col = lerp(lerp(glow, light, t), mid, fy * 0.7)
                a = int((90 + 140 * fy) * (1 - 0.35 * t))
            elif mat == "bone":
                col = lerp(mid, light, t ** 1.6)
                if t >= 0.99 and min(w, h) >= 3:
                    col = lerp(light, glow, 0.6)
                a = int(185 + 70 * t)
            elif mat == "flesh":
                # chakra muscle: luminous core fading to darker, denser edges; no outline so
                # overlapping masses blend into one body
                core = (1 - t) ** 1.5
                col = lerp(lerp(dark, mid, 0.55 + 0.45 * core), light, 0.45 * core * (1 - 0.5 * fy))
                a = int(232 - 30 * core)
            elif mat == "armor":
                col = light if edge == 0 else (dark if edge == 1 else lerp(mid, dark, 0.3 + 0.7 * fy))
                if edge > 1 and (y - 2) % 6 == 0 and h > 8:
                    col = deep  # lamellar plate seams
                a = 255 if edge <= 1 else 228
            elif mat == "trim":
                col = lerp(light, glow, 0.5 * t)
                a = 255
            elif mat == "void":
                col, a = deep, 255
            elif mat in ("eye", "gem"):
                col = (255, 255, 240) if edge > 0 or min(w, h) < 3 else glow
                a = 255
            elif mat == "blade":
                # chakra blade: white-hot cutting edge over a saturated glowing core
                col = lerp(lerp(light, mid, 0.35), glow, t ** 2)
                if t >= 0.99 and min(w, h) > 2:
                    col = (255, 252, 255)
                a = 242
            elif mat == "hilt":
                col = deep if (x + y) % 4 < 2 else dark
                a = 255
            elif mat in ("wood", "bark", "scale"):
                # flowing grain along the long axis: wavy dark lines, lighter heartwood between
                along, cross = (x, y) if w >= h else (y, x)
                wave = cross + 2.2 * math.sin(along * 0.18 + seed) + 1.2 * math.sin(along * 0.05 + seed * 2)
                g = 0.5 + 0.5 * math.sin(wave * (1.25 if mat == "bark" else 0.9))
                if mat == "wood":
                    col = lerp(mid, light, 0.15 + 0.35 * (1 - t))
                    col = lerp(col, dark, 0.75 * max(0, g - 0.72) / 0.28)
                elif mat == "bark":
                    col = lerp(dark, mid, 0.25 + 0.3 * (1 - t))
                    col = lerp(col, deep, 0.85 * max(0, g - 0.6) / 0.4)
                else:  # dragon scales: pale wood in staggered rows
                    sx, sy = along % 6, cross % 4
                    col = lerp(light, glow, 0.25) if (sx + (along // 6 % 2) * 3) % 6 < 5 and sy > 0 else mid
                if t >= 0.99 and min(w, h) >= 4:
                    col = shade(col, 0.8)
                a = 255
            elif mat == "leaf":
                col = LEAF[(x * 3 + y * 5 + int(rnd.random() * 2)) % 3]
                a = 255
            else:
                col, a = mid, 230
            col = shade(col, light_k * (1 + n))
            px[x0 + x, y0 + y] = col + (a,)


def main(uv_path, out, palette):
    data = json.load(open(uv_path, encoding="utf-8"))
    pal = PALETTES[palette]
    img = Image.new("RGBA", (data["w"], data["h"]), (0, 0, 0, 0))
    px = img.load()
    for cube in data["cubes"]:
        mat = cube["name"].split("_")[0]
        rnd = random.Random(cube["name"])  # same noise for every palette
        seed = rnd.random() * 6.28
        for face_name, uv in cube["faces"].items():
            paint_face(px, rect(uv), mat, pal, face_name, rnd, seed)
    img.save(out)


if __name__ == "__main__":
    main(*sys.argv[1:4])
