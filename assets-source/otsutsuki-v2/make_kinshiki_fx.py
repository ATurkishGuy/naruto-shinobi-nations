"""Kinshiki's refined weapon effects (user, 18 Dec 2026: "not the thin wind of the normal taijutsu, it bothers the eye;
half-domes or V shapes; logical effects when the spear is thrown"). Models and textures only, no particles.

  geo/effect/kinshiki_slash   a crescent blade of light along the weapon's path (client/ComboFx.weapon, additive)
  geo/entity/kinshiki_wind    now a half-dome shock wave rising from the ground (every KinshikiCombo.wind call)
  geo/entity/kinshiki_spear_trail  a tapering speed trail with a cone of torn air at the point (flies with the spear)
  geo/entity/kinshiki_impact  an upright ring where the spear strikes
  geo/entity/kinshiki_trident_stuck  the trident left quivering where it struck

python make_kinshiki_fx.py   (writes into src/main/resources; preview sheet into assets-source/otsutsuki-v2/fx/)"""
import json, math, os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "naruto_shinobi_nations")
PINK, CORE = (255, 80, 175), (255, 246, 252)


def write(rel, data):
    path = os.path.join(RES, *rel.split("/"))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(data, open(path, "w", encoding="utf-8"), separators=(",", ":"))


def keys(frames, easing="easeOutCubic"):
    return {"%.4g" % t: {"vector": v, "easing": easing} for t, v in frames}


def euler(R):
    """A rotation matrix as Bedrock cube angles (preview_geo.rotm: X(-rx) Y(-ry) Z(rz))."""
    b = math.asin(max(-1, min(1, R[0, 2])))
    a = math.atan2(-R[1, 2], R[2, 2])
    c = math.atan2(-R[0, 1], R[0, 0])
    return [round(-math.degrees(a), 3), round(-math.degrees(b), 3), round(math.degrees(c), 3)]


def Rx(t):
    t = math.radians(t); return np.array([[1, 0, 0], [0, math.cos(t), -math.sin(t)], [0, math.sin(t), math.cos(t)]])


def Ry(t):
    t = math.radians(t); return np.array([[math.cos(t), 0, math.sin(t)], [0, 1, 0], [-math.sin(t), 0, math.cos(t)]])


def Rz(t):
    t = math.radians(t); return np.array([[math.cos(t), -math.sin(t), 0], [math.sin(t), math.cos(t), 0], [0, 0, 1]])


def geo(name, w, h, bones, vb=6):
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry." + name, "texture_width": w, "texture_height": h,
                        "visible_bounds_width": vb, "visible_bounds_height": vb, "visible_bounds_offset": [0, 1, 0]},
        "bones": bones}]}


# ------------------------------------------------------------------ the slash: a crescent, thick in the middle
def slash():
    W, H, N = 256, 64, 21
    im = Image.new("RGB", (W, H))
    d = ImageDraw.Draw(im)
    for x in range(W):
        t = x / (W - 1)                       # tail (0) to head (1) of the swing: the head is brightest
        bright = 0.25 + 0.75 * t ** 1.3
        for y in range(H):
            off = abs(y - H * 0.35) / (H * 0.65)   # the bright edge sits on the outer side of the crescent
            core = max(0.0, 1 - off * 5.5)
            glow = max(0.0, 1 - off) ** 2.2
            c = [min(255, int((PINK[i] * glow * 0.85 + CORE[i] * core) * bright)) for i in range(3)]
            d.point((x, y), fill=tuple(c))
    im = im.filter(ImageFilter.GaussianBlur(0.8))
    # drawn with alpha (ComboFx: translucent, so it stays pink over the sky): brightness becomes coverage
    rgb = np.asarray(im).astype(np.float32)
    a = rgb.max(axis=2)
    col = np.where(a[..., None] > 0, rgb * 255.0 / np.maximum(a[..., None], 1), 0)
    im = Image.fromarray(np.dstack([col, a]).clip(0, 255).astype(np.uint8), "RGBA")
    cubes, du, span, radius = [], W / N, 150, 18
    for i in range(N):
        s = (i + 0.5) / N
        a = -span / 2 + span * s
        width = 0.8 + 7.0 * math.sin(math.pi * s) ** 1.6     # thin at the two tips, a moon's crescent
        half = radius * math.sin(math.radians(span / N / 2)) * 1.08
        cubes.append({"origin": [-half, 0, radius - width * 0.35], "size": [half * 2, 0, width], "pivot": [0, 0, 0],
                      "rotation": [0, a, 0],
                      "uv": {"up": {"uv": [i * du, 0], "uv_size": [du, H]}, "down": {"uv": [i * du, H], "uv_size": [du, -H]}}})
    write("geo/effect/kinshiki_slash.geo.json", geo("kinshiki_slash", W, H, [
        {"name": "root", "pivot": [0, 0, 0]}, {"name": "arc", "parent": "root", "pivot": [0, 0, 0], "cubes": cubes}], 5))
    write("animations/effect/kinshiki_slash.animation.json", {"format_version": "1.8.0", "animations": {
        "animation.kinshiki_slash.cut": {"animation_length": 0.4, "bones": {"arc": {
            "rotation": keys([(0.0, [0, 70, 0]), (0.1, [0, 0, 0]), (0.4, [0, -12, 0])]),
            "scale": keys([(0.0, [0.75, 1, 0.75]), (0.1, [1, 1, 1]), (0.4, [1.12, 1, 1.12])])}}}}})
    os.makedirs(os.path.join(RES, "textures", "effect"), exist_ok=True)
    im.save(os.path.join(RES, "textures", "effect", "kinshiki_slash.png"))


# ------------------------------------------------------------------ the half-dome shock wave
def dome():
    S = 256
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    px = im.load()
    for y in range(S):
        v = y / (S - 1)                        # 0 = top of the dome, 1 = the ground rim
        for x in range(S):
            streak = 0.75 + 0.25 * math.sin(x / S * math.tau * 6 + v * 3)
            a = (0.12 + 0.75 * v ** 2.5) * streak
            rim = max(0.0, 1 - abs(v - 0.93) * 18)
            c = [int(PINK[i] * (1 - rim) + CORE[i] * rim) for i in range(3)]
            px[x, y] = (c[0], c[1], c[2], int(255 * min(1, a + rim * 0.6)))
    im = im.filter(ImageFilter.GaussianBlur(0.7))
    R, SEG = 16.0, 16
    bands = [(0, 22), (22, 44), (44, 64), (64, 80)]
    cubes = []
    for bi, (e0, e1) in enumerate(bands):
        mid = (e0 + e1) / 2
        h = 2 * R * math.sin(math.radians((e1 - e0) / 2)) * 1.06
        for k in range(SEG):
            phi = k * 360 / SEG
            w = 2 * R * math.cos(math.radians(mid)) * math.sin(math.radians(180 / SEG)) * 1.12
            centre = Ry(phi) @ np.array([0, R * math.sin(math.radians(mid)), R * math.cos(math.radians(mid))])
            rot = euler(Ry(phi) @ Rx(-mid))       # tilted back to lie on the sphere, then turned round
            v0 = S * (1 - e1 / 90)
            cubes.append({"origin": [round(centre[0] - w / 2, 3), round(centre[1] - h / 2, 3), round(centre[2], 3)],
                          "size": [round(w, 3), round(h, 3), 0], "pivot": [round(c, 3) for c in centre], "rotation": rot,
                          "uv": {"north": {"uv": [k * S / SEG, v0], "uv_size": [S / SEG, S * (e1 - e0) / 90]},
                                 "south": {"uv": [k * S / SEG, v0], "uv_size": [S / SEG, S * (e1 - e0) / 90]}}})
    write("geo/entity/kinshiki_wind.geo.json", geo("kinshiki_wind", S, S, [
        {"name": "root", "pivot": [0, 0, 0]}, {"name": "fx", "parent": "root", "pivot": [0, 0, 0], "cubes": cubes}], 8))
    write("animations/entity/kinshiki_wind.animation.json", {"format_version": "1.8.0", "animations": {
        "animation.kinshiki_wind.active": {"loop": False, "animation_length": 0.6, "bones": {"fx": {
            "scale": keys([(0, [0.25, 0.15, 0.25]), (0.18, [1.0, 0.85, 1.0]), (0.6, [1.45, 0.7, 1.45])])}}}}})
    im.save(os.path.join(RES, "textures", "entity", "kinshiki_wind.png"))
    return cubes


# ------------------------------------------------------------------ the spear's trail, the impact ring, the stuck spear
def spear():
    S = 256
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    # top half: the trail, u along the flight (0 = at the point, 1 = far behind), v across
    for x in range(S):
        t = x / (S - 1)
        for y in range(S // 2):
            off = abs(y - S / 4) / (S / 4)
            width = 1 - t * 0.85                  # narrows away behind the spear
            core = max(0.0, 1 - off / (0.18 * width + 0.02))
            glow = max(0.0, 1 - off / width) ** 1.8
            fade = (1 - t) ** 1.4
            c = [int(PINK[i] * (1 - core) + CORE[i] * core) for i in range(3)]
            d.point((x, y), fill=(c[0], c[1], c[2], int(255 * min(1, (glow * 0.7 + core) * fade))))
    # bottom left: the cone of torn air (a pale streaked fan); bottom right: the impact ring
    for x in range(S // 2):
        for y in range(S // 2, S):
            v = (y - S / 2) / (S / 2)
            a = (1 - v) * (0.45 + 0.35 * math.sin(x / 9.0)) * 0.8
            d.point((x, y), fill=(250, 220, 240, int(255 * max(0, a))))
    cx, cy, r = S * 3 / 4, S * 3 / 4, S / 4 - 4
    for rr, wdt, col in ((r, 7, PINK + (190,)), (r - 3, 3, CORE + (255,)), (r * 0.72, 3, PINK + (120,))):
        d.ellipse([cx - rr, cy - rr, cx + rr, cy + rr], outline=col, width=wdt)
    im = im.filter(ImageFilter.GaussianBlur(0.6))
    im.save(os.path.join(RES, "textures", "entity", "kinshiki_spear_trail.png"))
    im.save(os.path.join(RES, "textures", "entity", "kinshiki_impact.png"))

    tip, tail = -34.0, 70.0               # the trident's point is ~33 px ahead (-z) of its grip once thrown
    L = tail - tip
    trail = [   # two crossed ribbons along the flight
        {"origin": [0, -4, tip + 4], "size": [0, 8, L], "uv": {"east": {"uv": [0, 0], "uv_size": [S, S / 2]}, "west": {"uv": [0, 0], "uv_size": [S, S / 2]}}},
        {"origin": [0, -4, tip + 4], "size": [0, 8, L], "pivot": [0, 0, 0], "rotation": [0, 0, 90],
         "uv": {"east": {"uv": [0, 0], "uv_size": [S, S / 2]}, "west": {"uv": [0, 0], "uv_size": [S, S / 2]}}},
    ]
    cone = []
    for k in range(6):                     # six panels round the point, opening backward
        rot = euler(Rz(k * 60) @ Rx(-14))
        centre = Rz(k * 60) @ np.array([0, 2.6, tip + 7])
        cone.append({"origin": [round(centre[0] - 1.8, 3), round(centre[1], 3), round(centre[2] - 6, 3)], "size": [3.6, 0, 12],
                     "pivot": [round(c, 3) for c in centre], "rotation": rot,
                     "uv": {"up": {"uv": [0, S / 2], "uv_size": [S / 2, S / 2]}, "down": {"uv": [0, S / 2], "uv_size": [S / 2, S / 2]}}})
    write("geo/entity/kinshiki_spear_trail.geo.json", geo("kinshiki_spear_trail", S, S, [
        {"name": "root", "pivot": [0, 0, 0]}, {"name": "fx", "parent": "root", "pivot": [0, 0, 0], "cubes": trail},
        {"name": "cone", "parent": "root", "pivot": [0, 0, tip], "cubes": cone}], 10))
    write("animations/entity/kinshiki_spear_trail.animation.json", {"format_version": "1.8.0", "animations": {
        "animation.kinshiki_spear_trail.active": {"loop": True, "animation_length": 0.2, "bones": {
            "cone": {"rotation": {"0": [0, 0, 0], "0.2": [0, 0, 120]}, "scale": keys([(0, [1, 1, 1]), (0.1, [1.15, 1.15, 1]), (0.2, [1, 1, 1])])},
            "fx": {"scale": keys([(0, [1, 1, 1]), (0.1, [0.85, 0.85, 1.05]), (0.2, [1, 1, 1])])}}}}})

    ring = {"origin": [-12, -12, 0], "size": [24, 24, 0],
            "uv": {"north": {"uv": [S / 2, S / 2], "uv_size": [S / 2, S / 2]}, "south": {"uv": [S / 2, S / 2], "uv_size": [S / 2, S / 2]}}}
    write("geo/entity/kinshiki_impact.geo.json", geo("kinshiki_impact", S, S, [
        {"name": "root", "pivot": [0, 0, 0]}, {"name": "fx", "parent": "root", "pivot": [0, 0, 0], "cubes": [ring]},
        {"name": "fx2", "parent": "root", "pivot": [0, 0, 0], "cubes": [dict(ring, origin=[-12, -12, 1.5])]}], 6))
    write("animations/entity/kinshiki_impact.animation.json", {"format_version": "1.8.0", "animations": {
        "animation.kinshiki_impact.active": {"loop": False, "animation_length": 0.5, "bones": {
            "fx": {"scale": keys([(0, [0.2, 0.2, 1]), (0.15, [1.1, 1.1, 1]), (0.5, [1.6, 1.6, 1])])},
            "fx2": {"scale": keys([(0, [0.1, 0.1, 1]), (0.25, [0.7, 0.7, 1]), (0.5, [1.0, 1.0, 1])])}}}}})

    thrown = json.load(open(os.path.join(RES, "geo", "entity", "kinshiki_trident_thrown.geo.json"), encoding="utf-8"))
    thrown["minecraft:geometry"][0]["description"]["identifier"] = "geometry.kinshiki_trident_stuck"
    write("geo/entity/kinshiki_trident_stuck.geo.json", thrown)
    Image.open(os.path.join(RES, "textures", "entity", "kinshiki_trident_thrown.png")).save(
        os.path.join(RES, "textures", "entity", "kinshiki_trident_stuck.png"))
    write("animations/entity/kinshiki_trident_stuck.animation.json", {"format_version": "1.8.0", "animations": {
        "animation.kinshiki_trident_stuck.active": {"loop": False, "animation_length": 0.8, "bones": {
            "fx": {"rotation": keys([(0, [90, 0, 0]), (0.06, [96, 0, 3]), (0.14, [85, 0, -2.5]), (0.24, [94, 0, 1.6]),
                                     (0.36, [87.5, 0, -1]), (0.5, [91.5, 0, 0.5]), (0.8, [90, 0, 0])], "easeInOutSine")}}}}})


if __name__ == "__main__":
    import sys
    sys.path.insert(0, HERE)
    slash()
    dome_cubes = dome()
    spear()
    # a quick look at the dome (zpreview ignores bone rotations; these are cube rotations, so it shows them)
    import zpreview
    out = os.path.join(HERE, "fx"); os.makedirs(out, exist_ok=True)
    for name in ("kinshiki_wind", "kinshiki_spear_trail", "kinshiki_impact"):
        g = json.load(open(os.path.join(RES, "geo", "entity", name + ".geo.json")))["minecraft:geometry"][0]
        tex = Image.open(os.path.join(RES, "textures", "entity", name + ".png"))
        zpreview.sheet(g, tex, 6, (0, 90, 30)).save(os.path.join(out, name + ".png"))
    print("ok")
