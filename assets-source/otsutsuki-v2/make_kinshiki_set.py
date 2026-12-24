"""Kinshiki's weapon set (OTSUTSUKI_TASARIM_V2.md 7.1): four chakra weapons and the halo ring on his back, as GeckoLib
models made from the pictures by art_to_geo; each weapon's own swing animations; the player's whole-body poses for every
move (read by client/ShinobiComboPose, same format as the bare-hand combo); and the effect models (wind ring, ground
crack, flying crescent). User, 13 Dec 2026: "add attack animations and combos to all of them, like the normal combos,
with Shift/Alt/Ctrl while holding them, and make it look good".

Run from the project root: python assets-source/otsutsuki-v2/make_kinshiki_set.py
Moves per weapon (KinshikiCombo.MOVES order): hit1..hit4 (the chain), dash (Ctrl), low (Shift), art (Alt), slam (in the
air or looking down). Pose clip names: animation.kinshiki_combo.<weapon>_<move>."""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
PROJECT = os.path.abspath(os.path.join(HERE, "..", ".."))
sys.path.insert(0, os.path.join(PROJECT, "assets-source", "summons"))
sys.path.insert(0, os.path.join(PROJECT, "assets-source", "combo"))
import art_to_geo  # noqa: E402
import make_combo as mc  # noqa: E402

ASSETS = os.path.join(PROJECT, "src", "main", "resources", "assets", "naruto_shinobi_nations")
ART = os.path.join(HERE, "art")
MOVES = ["hit1", "hit2", "hit3", "hit4", "dash", "low", "art", "slam"]
# name, picture, height (px), grid rows, max thickness, levels, grip height (px from the foot)
WEAPONS = (("kinshiki_axe", "ref_axe_v2.png", 36, 150, 2.6, 4, 6.0),
           ("kinshiki_kanabo", "ref_kanabo_v2.png", 30, 130, 7.0, 6, 4.0),
           ("kinshiki_trident", "kinshiki_trident_v2.png", 46, 170, 2.4, 3, 13.0),
           ("kinshiki_odachi", "kinshiki_odachi_v2.png", 40, 170, 1.8, 3, 5.0))


def write(rel, data):
    path = os.path.join(ASSETS, *rel.split("/"))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, separators=(",", ":"))


def cutout(name):
    """The picture with a see-through background: the Codex ones already have one; the drawn ones are on black, so their
    alpha is their brightness (the glow shell fades out)."""
    img = Image.open(os.path.join(HERE, name))
    if img.mode == "RGBA" and img.getpixel((2, 2))[3] == 0:
        out = img
    else:
        rgb = np.asarray(img.convert("RGB")).astype(np.float32)
        a = np.clip(rgb.max(axis=2) * 1.6 - 30, 0, 255).astype(np.uint8)
        out = Image.fromarray(np.dstack([rgb.astype(np.uint8), a]), "RGBA")
    os.makedirs(ART, exist_ok=True)
    path = os.path.join(ART, name)
    out.save(path)
    return path


def keys(frames, easing="easeInOutSine"):
    return {"%.4g" % t: {"vector": v, "easing": easing} for t, v in frames}


# ------------------------------------------------------------------ the weapon's own bone: a whip on top of the arm
def weapon_anims(name):
    w = "weapon"
    a = {
        "idle": {"loop": True, "animation_length": 2.4,
                 "bones": {w: {"scale": keys([(0, [1, 1, 1]), (1.2, [1.03, 1.03, 1.03]), (2.4, [1, 1, 1])])}}},
        # out of the ring: poured in from the grip outward, overshoots, settles
        "summon": {"loop": False, "animation_length": 0.5,
                   "bones": {w: {"scale": keys([(0, [0.05, 0.05, 0.05]), (0.28, [1.15, 1.2, 1.15]), (0.5, [1, 1, 1])], "easeOutBack"),
                                 "rotation": keys([(0, [0, 180, 0]), (0.35, [0, 0, 0])])}}},
    }

    def swing(length, rot, scale=None):
        bones = {w: {"rotation": keys(rot)}}
        if scale:
            bones[w]["scale"] = keys(scale)
        return {"loop": False, "animation_length": length, "bones": bones}

    # every blow: a lag back on the wind-up, a snap through at the hit, a little recoil
    # hit1 sweeps his left to right like its slash (ComboFx unflipped), hit2 back. In the game body y + turns him to HIS
    # RIGHT (slowed top-down self-test 19 Dec; posepreview draws it mirrored)
    a["hit1"] = swing(0.42, [(0, [0, 0, 0]), (0.1, [0, 0, -18]), (0.18, [0, 0, 30]), (0.42, [0, 0, 0])])
    a["hit2"] = swing(0.42, [(0, [0, 0, 0]), (0.1, [0, 0, 18]), (0.18, [0, 0, -30]), (0.42, [0, 0, 0])])   # z ±80 tipped the blade at the camera (self-test 19 Dec)
    a["hit3"] = swing(0.5, [(0, [0, 0, 0]), (0.15, [0, 0, 25]), (0.25, [0, 0, -40]), (0.5, [0, 0, 0])],
                      [(0.22, [1, 1, 1]), (0.26, [1.08, 1.08, 1.08]), (0.34, [1, 1, 1])])
    a["hit4"] = swing(0.7, [(0, [0, 0, 0]), (0.2, [0, 0, 30]), (0.38, [0, 360, -35]), (0.7, [0, 360, 0])],
                      [(0.34, [1, 1, 1]), (0.4, [1.12, 1.12, 1.12]), (0.55, [1, 1, 1])])
    a["dash"] = swing(0.55, [(0, [0, 0, 0]), (0.12, [0, 0, 35]), (0.3, [0, 0, -45]), (0.55, [0, 0, 0])])
    a["low"] = swing(0.7, [(0, [0, 0, 0]), (0.25, [0, 0, 40]), (0.42, [0, 0, -55]), (0.7, [0, 0, 0])],
                     [(0.4, [1, 1, 1]), (0.45, [1.1, 0.92, 1.1]), (0.55, [1, 1, 1])])
    a["art"] = swing(0.9, [(0, [0, 0, 0]), (0.4, [0, 0, 45]), (0.52, [0, 0, -50]), (0.9, [0, 0, 0])],
                     [(0, [1, 1, 1]), (0.38, [1.15, 1.15, 1.15]), (0.5, [1.25, 1.25, 1.25]), (0.9, [1, 1, 1])])
    a["slam"] = swing(0.6, [(0, [0, 0, 0]), (0.15, [0, 0, 40]), (0.3, [0, 0, -60]), (0.6, [0, 0, 0])],
                      [(0.28, [1, 1, 1]), (0.32, [1.12, 0.9, 1.12]), (0.42, [1, 1, 1])])
    if name == "kinshiki_trident":   # the spear art is a throw: gone from the hand until it flies back
        a["art"] = swing(1.6, [(0, [0, 0, 0]), (0.3, [0, 0, 30]), (0.42, [0, 0, -20]), (1.6, [0, 0, 0])],
                         [(0.4, [1, 1, 1]), (0.44, [0, 0, 0]), (1.35, [0, 0, 0]), (1.5, [1.15, 1.15, 1.15]), (1.6, [1, 1, 1])])
    return {"format_version": "1.8.0", "animations": {"animation.%s.%s" % (name, k): v for k, v in a.items()}}


def fatten_kanabo(cubes, top=26.0):
    """User, 18 Dec 2026: "the club looks like a thin short stick: bigger, wider toward the tip, a bit longer".
    The handle (below the grip) stays; above it the club grows 18% longer, widens from x1.15 at the grip to x1.85 at
    the tip, and gets 60% thicker."""
    for c in cubes:
        (x, y, z), (w, h, d) = c["origin"], c["size"]
        cy = y + h / 2
        t = max(0.0, min(1.0, cy / top))
        f = 1.15 + 0.7 * t
        if cy > 0:
            y, h = y * 1.18, h * 1.18
        cx, cz = (x + w / 2) * f, z + d / 2
        w *= f
        d *= 1.6 if cy > 3 else 1.2
        c["origin"] = [round(cx - w / 2, 4), round(y, 4), round(cz - d / 2, 4)]
        c["size"] = [round(w, 4), round(h, 4), round(d, 4)]


def weapons():
    for name, pic, height, rows, thick, levels, grip in WEAPONS:
        geo, texture, _ = art_to_geo.build(name, cutout(pic), height, rows, thick, tex=1024, levels=levels, halo=0)
        g = geo["minecraft:geometry"][0]
        cubes = g["bones"][0]["cubes"]
        for c in cubes:
            c["origin"][1] = round(c["origin"][1] - grip, 4)   # the grip at the origin
        if name == "kinshiki_kanabo":
            fatten_kanabo(cubes)
        g["bones"] = [{"name": "tilt", "pivot": [0, 0, 0], "rotation": [0, 0, -45]},
                      {"name": "weapon", "parent": "tilt", "pivot": [0, 0, 0], "cubes": cubes}]
        if name == "kinshiki_axe":   # user, 13 Dec 2026: "the axe is held backwards": turn only the axe, the blade to the front
            g["bones"][1]["rotation"] = [0, 180, 0]
        g["description"]["visible_bounds_width"] = 7
        g["description"]["visible_bounds_height"] = 7
        write("geo/item/%s.geo.json" % name, geo)
        write("animations/item/%s.animation.json" % name, weapon_anims(name))
        texture.save(os.path.join(ASSETS, "textures", "item", name + ".png"))
        display = {
            "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4.0, 0.5], "scale": [1, 1, 1]},
            "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4.0, 0.5], "scale": [1, 1, 1]},
            "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 2.0, 1.13], "scale": [0.6, 0.6, 0.6]},
            "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 2.0, 1.13], "scale": [0.6, 0.6, 0.6]},
            "gui": {"rotation": [0, 0, 0], "translation": [-2, -2, 0], "scale": [0.42, 0.42, 0.42]},
            "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
            "fixed": {"rotation": [0, 0, 0], "translation": [-2, -2, 0], "scale": [0.55, 0.55, 0.55]},
        }
        with open(os.path.join(ASSETS, "models", "item", name + ".json"), "w", encoding="utf-8") as f:
            json.dump({"parent": "builtin/entity", "gui_light": "front", "display": display}, f, indent=1)
        print(name, len(cubes), "cubes")


# ------------------------------------------------------------------ the ring (worn) and the effect models
def ring():
    """The halo behind Kinshiki's head (JutsuModelEntity "kinshiki_ring", facing with the body): flat, centred 27 px up
    and 6 px behind; turns slowly, pulses when a weapon comes out of it."""
    geo, texture, _ = art_to_geo.build("kinshiki_ring", cutout("kinshiki_ring_v2.png"), 22, 110, 1.2, tex=1024, levels=2, halo=0)
    g = geo["minecraft:geometry"][0]
    cubes = g["bones"][0]["cubes"]
    for c in cubes:   # centred on its middle
        c["origin"][1] = round(c["origin"][1] - 11, 4)
    g["bones"] = [{"name": "root", "pivot": [0, 0, 0]},
                  {"name": "ring", "parent": "root", "pivot": [0, 27, 6], "cubes": [dict(c, origin=[c["origin"][0], c["origin"][1] + 27, c["origin"][2] + 6]) for c in cubes]}]
    g["description"]["visible_bounds_width"] = 3
    g["description"]["visible_bounds_height"] = 4
    write("geo/entity/kinshiki_ring.geo.json", geo)
    texture.save(os.path.join(ASSETS, "textures", "entity", "kinshiki_ring.png"))
    write("animations/entity/kinshiki_ring.animation.json", {"format_version": "1.8.0", "animations": {
        "animation.kinshiki_ring.active": {"loop": True, "animation_length": 8.0,
                                           "bones": {"ring": {"rotation": {"0": [0, 0, 0], "8": [0, 0, 360]}}}}}})


def plane_texture(name, draw, size=256):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw(ImageDraw.Draw(img), size)
    img = img.filter(ImageFilter.GaussianBlur(1.2))
    img.save(os.path.join(ASSETS, "textures", "entity", name + ".png"))


def effects():
    s = 256
    # wind ring: a flat ring of pink-white streaks, laid on the ground, swelling and thinning out
    def wind(d, n):
        for r, w, a in ((118, 10, 150), (100, 5, 200), (84, 3, 120)):
            d.ellipse([n / 2 - r, n / 2 - r, n / 2 + r, n / 2 + r], outline=(255, 215, 236, a), width=w)
        for i in range(24):
            ang = i * math.tau / 24
            d.arc([8, 8, n - 8, n - 8], math.degrees(ang), math.degrees(ang) + 9, fill=(255, 255, 255, 230), width=6)
    # kinshiki_wind is now the half-dome of make_kinshiki_fx.py (user, 18 Dec 2026)
    flat = lambda size: {"origin": [-size / 2, 0.05, -size / 2], "size": [size, 0, size],
                         "uv": {"up": {"uv": [0, 0], "uv_size": [s, s]}, "down": {"uv": [0, 0], "uv_size": [s, s]}}}
    for name, size in (("kinshiki_crack", 40),):
        write("geo/entity/%s.geo.json" % name, {"format_version": "1.12.0", "minecraft:geometry": [{
            "description": {"identifier": "geometry." + name, "texture_width": s, "texture_height": s,
                            "visible_bounds_width": 6, "visible_bounds_height": 2, "visible_bounds_offset": [0, 0, 0]},
            "bones": [{"name": "root", "pivot": [0, 0, 0]}, {"name": "fx", "parent": "root", "pivot": [0, 0, 0], "cubes": [flat(size)]}]}]})
    # ground crack: dark jagged lines from the middle with a pink glow inside
    def crack(d, n):
        import random
        rnd = random.Random(3)
        for i in range(9):
            x, y = n / 2, n / 2
            ang = i * math.tau / 9 + rnd.uniform(-0.2, 0.2)
            pts = [(x, y)]
            for _ in range(7):
                ang += rnd.uniform(-0.5, 0.5)
                x += math.cos(ang) * n / 16
                y += math.sin(ang) * n / 16
                pts.append((x, y))
            d.line(pts, fill=(40, 18, 30, 235), width=9)
            d.line(pts, fill=(255, 90, 170, 200), width=3)
        d.ellipse([n / 2 - 26, n / 2 - 26, n / 2 + 26, n / 2 + 26], fill=(30, 14, 22, 220))
    plane_texture("kinshiki_crack", crack, s)
    write("animations/entity/kinshiki_crack.animation.json", {"format_version": "1.8.0", "animations": {
        "animation.kinshiki_crack.active": {"loop": False, "animation_length": 3.0,
                                            "bones": {"fx": {"scale": keys([(0, [0.3, 1, 0.3]), (0.12, [1, 1, 1]), (2.4, [1, 1, 1]), (3.0, [0.9, 1, 0.9])], "easeOutCubic"),
                                                             "position": keys([(0, [0, 0, 0]), (2.5, [0, 0, 0]), (3.0, [0, -0.4, 0])])}}}}})

    # flying crescent (the odachi's): a curved pink blade of light, upright, flying along its facing
    def crescent(d, n):
        d.pieslice([10, 40, n - 10, n + 120], 200, 340, fill=(255, 60, 160, 210))
        d.pieslice([30, 70, n - 30, n + 120], 200, 340, fill=(0, 0, 0, 0))
        d.arc([12, 42, n - 12, n + 118], 205, 335, fill=(255, 245, 250, 255), width=5)
    plane_texture("kinshiki_crescent", crescent, s)
    write("geo/entity/kinshiki_crescent.geo.json", {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.kinshiki_crescent", "texture_width": s, "texture_height": s,
                        "visible_bounds_width": 5, "visible_bounds_height": 4, "visible_bounds_offset": [0, 1, 0]},
        "bones": [{"name": "root", "pivot": [0, 0, 0]}, {"name": "fx", "parent": "root", "pivot": [0, 12, 0], "cubes": [
            {"origin": [-24, 0, 0], "size": [48, 24, 0], "uv": {"north": {"uv": [0, 0], "uv_size": [s, s / 2]}, "south": {"uv": [0, 0], "uv_size": [s, s / 2]}}}]}]}]})
    write("animations/entity/kinshiki_crescent.animation.json", {"format_version": "1.8.0", "animations": {
        "animation.kinshiki_crescent.active": {"loop": True, "animation_length": 0.3,
                                               "bones": {"fx": {"scale": keys([(0, [1, 1, 1]), (0.15, [1.08, 0.95, 1]), (0.3, [1, 1, 1])])}}}}})

    # the thrown trident: the weapon's own model, flying point first
    with open(os.path.join(ASSETS, "geo", "item", "kinshiki_trident.geo.json"), encoding="utf-8") as f:
        geo = json.load(f)
    g = geo["minecraft:geometry"][0]
    g["description"]["identifier"] = "geometry.kinshiki_trident_thrown"
    g["bones"] = [{"name": "root", "pivot": [0, 0, 0]},
                  {"name": "fx", "parent": "root", "pivot": [0, 0, 0], "rotation": [90, 0, 0], "cubes": g["bones"][1]["cubes"]}]
    write("geo/entity/kinshiki_trident_thrown.geo.json", geo)
    Image.open(os.path.join(ASSETS, "textures", "item", "kinshiki_trident.png")).save(
        os.path.join(ASSETS, "textures", "entity", "kinshiki_trident_thrown.png"))
    write("animations/entity/kinshiki_trident_thrown.animation.json", {"format_version": "1.8.0", "animations": {
        "animation.kinshiki_trident_thrown.active": {"loop": True, "animation_length": 0.4,
                                                     "bones": {"fx": {"rotation": {"0": [90, 0, 0], "0.4": [90, 360, 0]}}}}}})


# ------------------------------------------------------------------ the poses (make_combo's terms)
# User, 13 Dec 2026: "the weapon plays, the hands follow; the kanabō and the axe held in both hands". So every pose is a
# grip: both arms reach the same way (the hands meet on the shaft), the swing comes from the body and hips turning
# round; only the trident's art and the odachi's draw let go with the left hand.
P = mc.pose


def g(x, elbow=12, ly=0, left=True, **kw):
    """Both hands on the shaft: arms at x (−90 straight ahead, −170 overhead, −20 low), turned in so the hands meet."""
    arms = dict(arm_right=(x, ly, -16), elbow_right=elbow)
    # the left hand further up the haft than the right (it held air below the pommel at x + 6: Gemini review 19 Dec)
    arms.update(dict(arm_left=(x - 10, -ly, 18), elbow_left=elbow + 8) if left else {})
    arms.update(kw)
    base = P(body=(8, 0, 0), leg_right=(12, 0, 4), leg_left=(-14, 0, -4), knee_right=18, knee_left=22)
    return P(base, **arms)


WG = g(-42, 40)


def wp(**changes):
    return P(WG, **changes)


def blow(length, *keyframes, hold=0.08):
    frames = [(0.0, WG)] + list(keyframes)
    t, hit = keyframes[-1]
    frames.append((round(t + hold, 3), hit))
    frames.append((length, WG))
    return length, frames


def slash_right(length=0.44):   # in the game: wound up at his right, carried level through to his left
    return blow(length, (0.12, g(-92, 20, ly=30, body=(4, 60, 0), root=(0, 22, 0))),
                (0.2, g(-88, 6, ly=-30, body=(14, -55, 0), root=(0, -25, 0), leg_right=(28, 0, 4), knee_left=36)))


def slash_back(length=0.44):    # in the game: level, from his left to his right
    return blow(length, (0.12, g(-92, 20, ly=-30, body=(6, -60, 0), root=(0, -22, 0))),
                (0.2, g(-88, 6, ly=30, body=(14, 55, 0), root=(0, 25, 0), leg_left=(-28, 0, -4), knee_right=36)))


def chop(length=0.52):          # both hands over the head, straight down
    return blow(length, (0.15, g(-172, 18, body=(-12, 0, 0), lift=1)),
                (0.26, g(-45, 4, body=(28, 0, 0), knee_right=42, knee_left=46, lift=-1.5)), hold=0.1)


def rising(length=0.5):         # from low behind, up past the face
    return blow(length, (0.14, g(-15, 10, body=(24, 30, 0), knee_right=48, knee_left=52, lift=-2)),
                (0.24, g(-165, 6, body=(-12, -25, 0), lift=1.5)))


def thrust(length=0.42):        # the point driven straight ahead (the hands slide along the shaft)
    return blow(length, (0.1, g(-70, 95, body=(4, 35, 0))),
                (0.17, g(-92, 0, body=(18, -25, 0), leg_right=(30, 0, 3), knee_left=42)))


def spin_finish(length=0.72):   # a full turn with the weapon out, landing low
    out = g(-88, 4)
    return length, [(0.0, WG), (0.16, P(out, root=(0, 40, 0), body=(4, 40, 0))),
                    (0.32, P(out, root=(0, -170, 0), lift=2)),
                    (0.44, P(g(-70, 4, body=(20, -40, 0), knee_left=52, knee_right=32), root=(0, -360, 0), lift=-1)),
                    (0.54, P(g(-70, 4, body=(20, -40, 0), knee_left=52, knee_right=32), root=(0, -360, 0), lift=-1)),
                    (length, P(WG, root=(0, -360, 0)))]


def ground_smash(length=0.62):  # over the head, down into the ground
    return blow(length, (0.18, g(-178, 10, body=(-16, 0, 0), lift=1)),
                (0.3, g(-22, 0, body=(42, 0, 0), knee_right=72, knee_left=76, lift=-4)), hold=0.14)


def dash(length=0.55, finish=None):   # low and forward, the weapon held back, then the cut
    lean = g(-10, 20, body=(34, 30, 0), leg_right=(40, 0, 2), leg_left=(-35, 0, -2), knee_right=20, knee_left=55)
    hit = (finish or slash_back())[1][-3][1]   # his left to right, as its slash
    return length, [(0.0, WG), (0.1, lean), (0.22, lean), (0.32, hit), (0.42, hit), (length, WG)]


def low_sweep(length=0.7):      # crouched, the weapon sweeps along the ground in a half turn
    crouch = g(-35, 8, body=(30, 45, 0), knee_right=80, knee_left=62, lift=-5)
    swept = P(g(-40, 4, body=(32, -35, 0), knee_right=80, knee_left=62, lift=-5), root=(0, -120, 0))
    return length, [(0.0, WG), (0.2, crouch), (0.42, swept), (0.52, swept), (length, WG)]


def art_thrust(length=0.9):     # drawn far back, the shout, then a full-body lunge
    back = g(-80, 100, body=(-6, 55, 0), leg_right=(-10, 0, 4), leg_left=(-20, 0, -4), knee_right=40, knee_left=40, lift=-2)
    hit = g(-92, 0, body=(24, -35, 0), leg_right=(-40, 0, 3), leg_left=(35, 0, -3), knee_right=5, knee_left=60, lift=-3)
    return length, [(0.0, WG), (0.35, back), (0.48, hit), (0.66, hit), (length, WG)]


def art_smash(length=0.9):      # the kanabō's bone breaker: lifted behind, round over the shoulder
    up = g(-170, 40, body=(-18, 45, 0), lift=2)
    hit = g(-30, 0, body=(44, -25, 0), knee_right=72, knee_left=80, lift=-5)
    return length, [(0.0, WG), (0.38, up), (0.5, hit), (0.7, hit), (length, WG)]


def art_throw(length=1.0):      # the spear thrown overarm, the left hand points the way
    up = g(-160, 30, left=False, body=(-10, 50, 0), arm_left=(-90, 0, -30), elbow_left=0, leg_left=(-30, 0, -4))
    rel = g(-110, 0, left=False, body=(25, -35, 0), arm_left=(-30, 0, -30), leg_right=(30, 0, 4), knee_left=40)
    return length, [(0.0, WG), (0.3, up), (0.42, rel), (0.6, rel), (length, WG)]


def art_draw(length=0.9):       # the odachi's iaido: low and still, then one wide cut that throws the crescent
    still = g(-25, 40, body=(20, -50, 0), knee_right=55, knee_left=55, lift=-3)   # his left to right, as its slash
    cut = g(-95, 0, left=False, body=(10, 60, 0), arm_left=(-30, 0, -40), knee_right=30, knee_left=50, lift=-1)
    return length, [(0.0, WG), (0.35, still), (0.46, cut), (0.66, cut), (length, WG)]


def slam(length=0.6):           # out of the air, everything into the ground
    up = g(-180, 5, body=(-20, 0, 0), leg_right=(-30, 0, 4), leg_left=(-40, 0, -4), knee_right=70, knee_left=80, lift=3)
    down = g(-20, 0, body=(50, 0, 0), knee_right=95, knee_left=100, lift=-6)
    return length, [(0.0, up), (0.15, up), (0.28, down), (0.45, down), (length, WG)]


# ------------------------------------------------------------------ the odachi as a pair: one blade in each hand (user, 19 Dec)
def d(xr, xl, zr=6, zl=-6, er=10, el=10, **kw):
    """Each hand its own blade: right arm (xr, 0, zr), left arm (xl, 0, zl); z out from the body is + on the right, - on the left."""
    base = P(body=(8, 0, 0), leg_right=(12, 0, 4), leg_left=(-14, 0, -4), knee_right=18, knee_left=22)
    return P(base, arm_right=(xr, 0, zr), elbow_right=er, arm_left=(xl, 0, zl), elbow_left=el, **kw)


DW = d(-40, -40, er=35, el=35)


def dual_blow(length, wind, hit, hold=0.08):
    return length, [(0.0, DW), wind, (hit[0], hit[1]), (round(hit[0] + hold, 3), hit[1]), (length, DW)]


def dual_left(length=0.4):      # the left blade, forehand: from out at his left, level across to his right
    return dual_blow(length, (0.12, d(-30, -70, zl=-75, el=10, body=(4, -55, 0), root=(0, -20, 0))),
                     (0.2, d(-30, -88, zl=35, el=4, body=(14, 50, 0), root=(0, 25, 0), knee_left=36)))


def dual_right(length=0.4):     # the right blade, forehand: from out at his right, level across to his left
    return dual_blow(length, (0.12, d(-70, -30, zr=75, er=10, body=(4, 55, 0), root=(0, 20, 0))),
                     (0.2, d(-88, -30, zr=-35, er=4, body=(14, -50, 0), root=(0, -25, 0), knee_right=36)))


def dual_chop(length=0.5):      # both blades over the head, down together
    return dual_blow(length, (0.15, d(-170, -170, zr=12, zl=-12, er=18, el=18, body=(-12, 0, 0), lift=1)),
                     (0.26, d(-45, -45, zr=10, zl=-10, er=4, el=4, body=(28, 0, 0), knee_right=42, knee_left=46, lift=-1.5)), hold=0.1)


def dual_spin(length=0.66):     # a full turn, both blades straight out like a wheel
    out = d(-80, -80, zr=80, zl=-80, er=0, el=0)
    low = d(-70, -70, zr=60, zl=-60, er=4, el=4, body=(20, -40, 0), knee_left=52, knee_right=32)
    return length, [(0.0, DW), (0.16, P(out, root=(0, 40, 0))), (0.32, P(out, root=(0, -170, 0), lift=2)),
                    (0.44, P(low, root=(0, -360, 0), lift=-1)), (0.54, P(low, root=(0, -360, 0), lift=-1)), (length, P(DW, root=(0, -360, 0)))]


def dual_dash(length=0.5):      # low and forward, both blades trailing, then the left one across
    lean = d(-10, -10, zr=30, zl=-30, er=20, el=20, body=(34, 0, 0), leg_right=(40, 0, 2), leg_left=(-35, 0, -2), knee_right=20, knee_left=55)
    hit = dual_left()[1][2][1]
    return length, [(0.0, DW), (0.1, lean), (0.22, lean), (0.32, hit), (0.42, hit), (length, DW)]


def dual_low(length=0.6):       # crouched, the right blade sweeps along the ground from his right to his left
    crouch = d(-30, -30, zr=70, zl=-20, body=(30, 45, 0), knee_right=80, knee_left=62, lift=-5)
    swept = d(-40, -30, zr=-30, zl=-20, body=(32, -40, 0), knee_right=80, knee_left=62, lift=-5)
    return length, [(0.0, DW), (0.2, crouch), (0.42, swept), (0.52, swept), (length, DW)]


def dual_slam(length=0.6):      # out of the air, both blades driven down
    up = d(-180, -180, zr=10, zl=-10, body=(-20, 0, 0), leg_right=(-30, 0, 4), leg_left=(-40, 0, -4), knee_right=70, knee_left=80, lift=3)
    down = d(-20, -20, zr=10, zl=-10, body=(50, 0, 0), knee_right=95, knee_left=100, lift=-6)
    return length, [(0.0, up), (0.15, up), (0.28, down), (0.45, down), (length, DW)]


def shielded(move):            # the spear one-handed: the shield held up in front through every blow (user, 19 Dec)
    length, frames = move
    return length, [(t, P(f, arm_left=(-62, 0, 14), elbow_left=58)) for t, f in frames]


def toss(length=0.5):           # the shield thrown backhand, the left arm sweeping out from across the chest
    wind = g(-42, 40, left=False, body=(6, -40, 0), arm_left=(-80, 0, 75), elbow_left=70)
    rel = g(-42, 40, left=False, body=(12, 45, 0), arm_left=(-95, 0, -55), elbow_left=0, leg_left=(-26, 0, -4))
    rest = P(WG, arm_left=(-62, 0, 14), elbow_left=58)
    return length, [(0.0, rest), (0.16, wind), (0.28, rel), (0.36, rel), (length, rest)]


def whirl(length=0.24):         # Alt + attack held: both blades straight out, turning round and round
    out = d(-80, -80, zr=80, zl=-80, er=0, el=0, lift=0.5)
    return length, [(0.0, P(out, root=(0, 0, 0))), (0.08, P(out, root=(0, -120, 0))),
                    (0.16, P(out, root=(0, -240, 0))), (length, P(out, root=(0, -360, 0)))]


def catch(length=0.45):          # the shield flies home: the left arm out to meet it, the knock of the catch, back up in guard
    rest = P(WG, arm_left=(-62, 0, 14), elbow_left=58)
    reach = P(WG, arm_left=(-88, 0, -24), elbow_left=6, body=(4, -18, 0))
    knock = P(WG, arm_left=(-50, 0, 22), elbow_left=86, body=(14, 12, 0), knee_right=30, knee_left=34)
    return length, [(0.0, reach), (0.07, knock), (0.18, P(knock, body=(10, 6, 0))), (length, rest)]


EXTRA = {"kinshiki_odachi_whirl": whirl(), "kinshiki_trident_toss": toss(), "kinshiki_trident_catch": catch()}

POSES = {
    "kinshiki_axe": [slash_back(), slash_right(), chop(), spin_finish(), dash(), low_sweep(), art_thrust(), slam()],
    "kinshiki_kanabo": [slash_back(0.52), slash_right(0.52), chop(0.6), ground_smash(), dash(0.6, chop()), ground_smash(0.7), art_smash(), slam(0.7)],
    "kinshiki_trident": [shielded(m) for m in (thrust(), thrust(0.4), chop(0.48), spin_finish(), dash(0.5, thrust()), low_sweep())]
                        + [art_throw(), shielded(slam())],
    "kinshiki_odachi": [dual_left(), dual_right(), dual_chop(), dual_spin(), dual_dash(), dual_low(), art_draw(), dual_slam()],
}


def poses():
    out = {}
    for weapon, moves in POSES.items():
        assert len(moves) == len(MOVES), weapon
        for move, (length, frames) in zip(MOVES, moves):
            assert all(frames[i][0] < frames[i + 1][0] for i in range(len(frames) - 1)), (weapon, move)
            assert abs(frames[-1][0] - length) < 1e-6, (weapon, move)
            out["animation.kinshiki_combo.%s_%s" % (weapon, move)] = mc.clip(length, frames, False)
    for name, (length, frames) in EXTRA.items():
        out["animation.kinshiki_combo." + name] = mc.clip(length, frames, False)
    write("animations/kinshiki_combo.animation.json", {"format_version": "1.8.0", "animations": out})
    print("poses", len(out))


if __name__ == "__main__":
    for d in ("geo/item", "animations/item", "textures/item", "models/item", "geo/entity", "animations/entity", "textures/entity"):
        os.makedirs(os.path.join(ASSETS, *d.split("/")), exist_ok=True)
    weapons()
    ring()
    effects()
    poses()
