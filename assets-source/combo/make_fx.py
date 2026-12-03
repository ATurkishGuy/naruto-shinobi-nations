"""The combo's effect textures (user, 3 Dec 2026: "add effects to the combos, wind, hit"); no particles, these are drawn
as textured quads by client/ComboFx with additive blending (black = nothing, bright = glow).

Run: python assets-source/combo/make_fx.py
Writes textures/effect/combo_{swoosh,hit}.png (and copies beside the Blockbench models in assets-source/combo/blockbench)
"""
import math
import os
import random

from PIL import Image, ImageDraw, ImageFilter

OUT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets",
                                   "naruto_shinobi_nations", "textures", "effect"))


def swoosh():
    """256 x 64: u runs tail (0) to head (1) of the arc, v across the ribbon; wind streaks thickening toward the head."""
    w, h = 256, 64
    im = Image.new("RGB", (w, h))
    d = ImageDraw.Draw(im)
    rnd = random.Random(3)
    for _ in range(26):   # streaks of wind: thin, long, brighter at the head
        y = rnd.uniform(8, h - 8)
        start = rnd.uniform(0, w * 0.55)
        thick = rnd.uniform(1, 3.5)
        for x in range(int(start), w):
            t = max(0.0, (x - start) / (w - start))
            c = int(255 * t ** 1.6 * rnd.uniform(0.75, 1))
            yy = y + math.sin(x * 0.03 + y) * 1.5
            d.line((x, yy - thick * t, x, yy + thick * t), fill=(int(c * 0.78), int(c * 0.92), c))
    body = Image.new("L", (w, h))
    bd = ImageDraw.Draw(body)
    for x in range(w):   # the main crescent: widest near the head, a bright leading edge
        t = x / (w - 1)
        half = (h / 2 - 4) * math.sin(min(1, t * 1.1) * math.pi / 2) * (1 - max(0, t - 0.93) * 10)
        bd.line((x, h / 2 - half, x, h / 2 + half), fill=int(150 * t ** 2.2))
    body = body.filter(ImageFilter.GaussianBlur(4))
    glow = Image.merge("RGB", (body.point(lambda v: v * 0.8), body.point(lambda v: v * 0.95), body))
    im = Image.blend(im, glow, 0.5).point(lambda v: min(255, v * 2))
    edge = Image.new("L", (w, h))
    for y in range(h):   # fade at the long edges so the ribbon has no hard border
        f = math.sin(math.pi * y / (h - 1)) ** 0.7
        for x in range(w):
            edge.putpixel((x, y), int(255 * f * min(1, (x / w) * 4)))
    return Image.composite(im, Image.new("RGB", (w, h)), edge)


def impact():
    """256 x 256: a white-hot core and sharp yellow-white spikes."""
    s = 256
    c = s / 2
    im = Image.new("RGB", (s, s))
    d = ImageDraw.Draw(im)
    rnd = random.Random(5)
    for i in range(14):
        a = i / 14 * math.tau + rnd.uniform(-0.12, 0.12)
        length = rnd.uniform(0.62, 0.98) * c
        width = rnd.uniform(0.07, 0.12)
        pts = [(c + math.cos(a - width) * c * 0.18, c + math.sin(a - width) * c * 0.18),
               (c + math.cos(a) * length, c + math.sin(a) * length),
               (c + math.cos(a + width) * c * 0.18, c + math.sin(a + width) * c * 0.18)]
        d.polygon(pts, fill=(255, 226, 150))
    im = im.filter(ImageFilter.GaussianBlur(1.5))
    core = Image.new("L", (s, s))
    ImageDraw.Draw(core).ellipse((c - 34, c - 34, c + 34, c + 34), fill=255)
    core = core.filter(ImageFilter.GaussianBlur(14))
    im = Image.composite(Image.new("RGB", (s, s), (255, 255, 240)), im, core)
    halo = Image.new("L", (s, s))
    ImageDraw.Draw(halo).ellipse((c - 90, c - 90, c + 90, c + 90), fill=70)
    halo = halo.filter(ImageFilter.GaussianBlur(30))
    return Image.composite(im, Image.merge("RGB", (halo, halo.point(lambda v: v * 0.85), halo.point(lambda v: v * 0.55))),
                           im.convert("L").point(lambda v: 255 if v > 10 else 0))


def ring():
    """256 x 256: a thin shock ring, soft inside, sharp outside."""
    s = 256
    c = s / 2
    m = Image.new("L", (s, s))
    for y in range(s):
        for x in range(s):
            r = math.hypot(x - c + 0.5, y - c + 0.5) / c
            v = 0
            if 0.55 < r < 0.95:
                v = ((r - 0.55) / 0.4) ** 3 * 255
            if r >= 0.95:
                v = max(0, 255 * (1 - (r - 0.95) / 0.05))
            m.putpixel((x, y), int(v))
    m = m.filter(ImageFilter.GaussianBlur(1.2))
    return Image.merge("RGB", (m.point(lambda v: v * 0.85), m.point(lambda v: v * 0.95), m))


def main():
    os.makedirs(OUT, exist_ok=True)
    hit = Image.new("RGB", (512, 256))   # one texture for the hit model: the flash left, the shock ring right
    hit.paste(impact(), (0, 0))
    hit.paste(ring(), (256, 0))
    for name, image in (("combo_swoosh", swoosh()), ("combo_hit", hit)):
        image.save(os.path.join(OUT, name + ".png"))
        image.save(os.path.join(os.path.dirname(__file__), "blockbench", name + ".png"))   # what the Blockbench models use
        print("wrote", name, image.size)


if __name__ == "__main__":
    main()


# ------------------------------------------------------------------ GeckoLib models and clips drawn by client/ComboFx
RES = os.path.join(OUT, "..", "..")


def helix(segments=20, turns=1.7, r0=3.2, r1=6.5, z0=-2, z1=17, width=5):
    """A ribbon of wind wound round the striking arm or leg, which points along +z (user, 3 Dec: "the wind should wrap
    round the arm and leg, not be a thin line"): tiles tangent to a widening cylinder, each a little further out."""
    cubes, du = [], 256 / segments
    for i in range(segments):
        t = (i + 0.5) / segments
        r, z = r0 + (r1 - r0) * t, z0 + (z1 - z0) * t
        step = math.tau * turns / segments
        half = r * math.sin(step / 2) * 1.25   # overlap: a band, not dashes
        cubes.append({"origin": [-half, r, z - width / 2], "size": [half * 2, 0, width], "pivot": [0, 0, 0],
                      "rotation": [0, 0, math.degrees(step * i)],
                      "uv": {"up": {"uv": [i * du, 0], "uv_size": [du, 64]}, "down": {"uv": [i * du, 64], "uv_size": [du, -64]}}})
    return cubes


def swoosh_geo(segments=9, radius=14, span=150, width=11):
    """A wide crescent of air swept in front (+z) of the striking limb, plus the wind wound round the limb (helix);
    ComboFx puts it at the limb, tilts and mirrors it."""
    cubes, du = [], 256 / segments
    for i in range(segments):
        a = -span / 2 + span * (i + 0.5) / segments
        half = radius * math.sin(math.radians(span / segments / 2)) * 1.08   # a little overlap: no gaps between pieces
        cubes.append({"origin": [-half, 0, radius - width / 2], "size": [half * 2, 0, width], "pivot": [0, 0, 0], "rotation": [0, a, 0],
                      "uv": {"up": {"uv": [i * du, 0], "uv_size": [du, 64]}, "down": {"uv": [i * du, 64], "uv_size": [du, -64]}}})
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.combo_swoosh", "texture_width": 256, "texture_height": 64,
                        "visible_bounds_width": 4, "visible_bounds_height": 3, "visible_bounds_offset": [0, 0.5, 0]},
        "bones": [{"name": "root", "pivot": [0, 0, 0]}, {"name": "arc", "parent": "root", "pivot": [0, 0, 0], "cubes": cubes},
                  {"name": "wrap", "parent": "root", "pivot": [0, 0, 0], "cubes": helix()},
                  {"name": "wrap2", "parent": "root", "pivot": [0, 0, 0], "cubes": helix(16, 1.3, 4.5, 8.5, 1, 20, 3.5)}]}]}


def plane(u):
    return {"origin": [-8, -8, 0], "size": [16, 16, 0], "pivot": [0, 0, 0],
            "uv": {"north": {"uv": [u, 0], "uv_size": [256, 256]}, "south": {"uv": [u + 256, 0], "uv_size": [-256, 256]}}}


def hit_geo():
    """Two camera-facing planes (ComboFx turns them to the camera): the flash and the shock ring behind it."""
    ring = plane(256)
    ring["origin"] = [-8, -8, 0.05]
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.combo_hit", "texture_width": 512, "texture_height": 256,
                        "visible_bounds_width": 4, "visible_bounds_height": 4, "visible_bounds_offset": [0, 0, 0]},
        "bones": [{"name": "root", "pivot": [0, 0, 0]},
                  {"name": "flash", "parent": "root", "pivot": [0, 0, 0], "cubes": [plane(0)]},
                  {"name": "ring", "parent": "root", "pivot": [0, 0, 0], "cubes": [ring]}]}]}


def keys(table):
    return {str(t): {"vector": v} for t, v in table}


def anims():
    swoosh = {"animation.combo_swoosh.slash": {"animation_length": 0.35, "bones": {
        "arc": {"rotation": keys([(0.0, [0, 60, 0]), (0.12, [0, 0, 0]), (0.35, [0, -15, 0])]),
                "scale": keys([(0.0, [0.7, 0.7, 0.7]), (0.12, [1, 1, 1]), (0.35, [1.2, 1, 1.2])])},
        "wrap": {"rotation": keys([(0.0, [0, 0, 0]), (0.35, [0, 0, -260])]),   # spinning round the limb as it drives in
                 "scale": keys([(0.0, [0.5, 0.5, 0.3]), (0.1, [1, 1, 1]), (0.35, [1.35, 1.35, 1.15])])},
        "wrap2": {"rotation": keys([(0.0, [0, 0, 120]), (0.35, [0, 0, -200])]),
                  "scale": keys([(0.0, [0.4, 0.4, 0.2]), (0.14, [1, 1, 1]), (0.35, [1.5, 1.5, 1.3])])}}}}

    def burst(length, flash, ring):
        return {"animation_length": length, "bones": {
            "flash": {"scale": keys([(0.0, [0.3] * 3), (0.06, [flash] * 3), (length, [flash * 0.7] * 3)]),
                      "rotation": keys([(0.0, [0, 0, 0]), (length, [0, 0, 40])])},
            "ring": {"scale": keys([(0.0, [0.2, 0.2, 1]), (length, [ring, ring, 1])])}}}
    hit = {"animation.combo_hit.burst": burst(0.3, 1.3, 2.0), "animation.combo_hit.finisher": burst(0.45, 1.8, 3.6),
           "animation.combo_hit.ring": burst(0.45, 0.0, 3.6)}
    return swoosh, hit


def write_models():
    import json
    swoosh, hit = anims()
    for folder, name, data in (("geo", "combo_swoosh.geo.json", swoosh_geo()), ("geo", "combo_hit.geo.json", hit_geo()),
                               ("animations", "combo_swoosh.animation.json", {"format_version": "1.8.0", "animations": swoosh}),
                               ("animations", "combo_hit.animation.json", {"format_version": "1.8.0", "animations": hit})):
        path = os.path.join(RES, folder, "effect", name)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8") as f:
            json.dump(data, f, indent=1)
        print("wrote", os.path.relpath(path, RES))


if __name__ == "__main__":
    write_models()
