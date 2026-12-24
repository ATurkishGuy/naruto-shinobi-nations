"""Kinshiki's swing trails baked from his own pose clips (user, 19 Dec 2026: "do these animations with Blockbench GeckoLib,
the pink wave and the sword swings don't match"). The old crescent played one fixed sweep from the moment of the click,
so it was over before the arm came round, and swept the same way for every blow. Now each clip of
make_kinshiki_set.POSES gets its own GeckoLib animation of one ring of 36 segments: a segment lights at the very moment
the blade's tip passes over its angle (worked out from the same root/body/arm keyframes the pose plays, catmull-rom like
GeckoLib) and thins away 0.18 s later, so the light trails the blade exactly. Level sweeps lie flat at the tip's mean
height; chops and rises stand upright, turned to where the blow falls.

  geo/effect/kinshiki_slash                         root > turn > tilt > s0..s35 (each at its angle) > c0..c35 (the cube)
  animations/effect/kinshiki_slash.animation.json   animation.kinshiki_slash.<weapon>_<move>, plus .cut (the old sweep)

client/ComboFx.kinshikiClip plays them from the Visual packet, with the pose. Run after make_kinshiki_set.py's poses:
python make_kinshiki_trails.py"""
import json, math, os, sys
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import make_kinshiki_set as ks  # noqa: E402

RES = ks.ASSETS
N, RADIUS, WIDTH = 36, 18.0, 6.0
STEP = 360.0 / N
FADE = 0.18           # how long a segment shows after the tip passed
FAST = 260.0          # degrees a second: the tip moving faster than this is a cut, slower is the wind-up or the hold
VSIGN = -1            # an upright ring's angle against the tip's height (checked in game: self-test kinshiki_swing)
# the trident's throw draws its own spear trail
SKIP = {"kinshiki_trident_art", "kinshiki_trident_toss"}   # the shield is its own flying model
# both odachi blades out like a wheel: a second trail half a turn round
TWIN = {"kinshiki_odachi_hit4", "kinshiki_odachi_whirl"}


def catmull(frames, t, f):
    """A value of the clip at t, catmull-rom through the keyframes (GeckoLib's lerp_mode catmullrom)."""
    ts = [k[0] for k in frames]
    vs = [f(k[1]) for k in frames]
    if t <= ts[0]:
        return vs[0]
    if t >= ts[-1]:
        return vs[-1]
    i = max(j for j in range(len(ts) - 1) if ts[j] <= t)
    u = (t - ts[i]) / (ts[i + 1] - ts[i])
    p0, p1, p2, p3 = vs[max(i - 1, 0)], vs[i], vs[i + 1], vs[min(i + 2, len(vs) - 1)]
    return 0.5 * (2 * p1 + (-p0 + p2) * u + (2 * p0 - 5 * p1 + 4 * p2 - p3) * u * u + (-p0 + 3 * p1 - 3 * p2 + p3) * u ** 3)


def azimuth(p):     # the tip's bearing, + to his right (body y + turns him to his right: make_kinshiki_set)
    return p["root"][1] + p["body"][1] + p["arm_right"][1]


def elevation(p):   # above (+) or below the level: the arm points ahead at x -90, overhead at -180; leaning in lowers it
    arm = min(p["arm_right"][0], p["arm_left"][0])   # the higher arm: with the odachi pair the left blade cuts as often
    return -arm - 90 - p["body"][0] * 0.6


def direction(az, el):
    a, e = math.radians(az), math.radians(el)
    return np.array([math.sin(a) * math.cos(e), math.sin(e), math.cos(a) * math.cos(e)])


def window(frames):
    """The cut's keyframes: from where the blade starts its run to the hit (the first pose held twice in a row), walking
    back while the motion keeps the same way; a clip with no held pose (the whirl) is all cut."""
    held = [i for i in range(1, len(frames) - 1) if frames[i][1] == frames[i + 1][1] and frames[i - 1][1] != frames[i][1]]
    hit = held[-1] if held else None   # the last held pose: the dash holds its lean before the cut
    if hit is None:
        return 0.0, frames[-1][0]

    def way(i):   # the main axis and sense of the interval i -> i+1
        a, b = frames[i][1], frames[i + 1][1]
        da, de = azimuth(b) - azimuth(a), elevation(b) - elevation(a)
        if abs(da) < 1 and abs(de) < 1:
            return None
        return ("az", da > 0) if abs(da) >= abs(de) else ("el", de > 0)
    start = hit - 1
    while start > 0 and way(start - 1) is not None and way(start - 1) == way(hit - 1):
        start -= 1
    return frames[start][0], frames[hit][0]


def bake(length, frames, twin):
    dt = 1 / 240
    ts = np.arange(0, length + dt / 2, dt)
    az = np.array([catmull(frames, t, azimuth) for t in ts])
    el = np.array([catmull(frames, t, elevation) for t in ts])
    dirs = np.array([direction(a, e) for a, e in zip(az, el)])
    speed = np.hypot(np.diff(az), np.diff(el)) / dt   # in pose degrees: a low sweep is as fast as a level one
    w0, w1 = window(frames)
    fast = (speed > FAST) & (ts[:-1] >= w0 - 1e-6) & (ts[1:] <= w1 + 1e-6)
    if not fast.any():
        return None
    i0, i1 = int(np.argmax(fast)), len(fast) - int(np.argmax(fast[::-1]))   # the fast part of the cut
    win_az, win_el = az[i0:i1 + 1], el[i0:i1 + 1]
    upright = np.abs(np.diff(win_el)).sum() > np.abs(np.diff(win_az) * np.cos(np.radians(win_el[:-1]))).sum()
    if upright:   # angle round the upright ring: the height; the ring turned to the mean bearing
        theta, turn, lift = VSIGN * win_el, -float(np.mean(win_az)), 0.0
    else:         # angle round the level ring: the bearing (+ is his left on the ring, so negated); lifted to the tip's height
        theta, turn, lift = -win_az, 0.0, RADIUS * math.sin(math.radians(float(np.clip(np.mean(win_el), -50, 50))))
    passes = {i: [] for i in range(N)}
    for k in range(len(theta) - 1):
        lo, hi = sorted((theta[k], theta[k + 1]))
        t = ts[i0 + k]
        for extra in ((0, 180) if twin else (0,)):
            for i in range(N):
                a = i * STEP + extra
                n0, n1 = math.ceil((lo - a) / 360), math.floor((hi - a) / 360)
                if n0 <= n1:
                    passes[i].append(round(t, 4))
    bones = {"c%d" % i: {"scale": {"0": [0, 0, 0]}} for i in range(N)}   # every segment dark unless the tip passes it
    for i, ps in passes.items():
        if not ps:
            continue
        times = sorted({0.0} | {max(0.0, p - 0.005) for p in ps} | set(ps) | {p + 0.06 for p in ps} | {p + FADE for p in ps})

        def scale(t):
            s = 0.0
            for p in ps:
                age = t - p
                if 0 <= age <= FADE:
                    s = max(s, 1.0 - (age / FADE) ** 1.5)
            return s
        bones["c%d" % i] = {"scale": {"%.4g" % t: [1, 1, round(scale(t), 3)] if scale(t) > 0 else [0, 0, 0] for t in times}}
    bones["turn"] = {"rotation": {"0": [0, round(turn, 2), 0]}}
    bones["tilt"] = {"rotation": {"0": [0, 0, 90 if upright else 0]}, "position": {"0": [0, round(lift, 2), 0]}}
    end = max(p for ps in passes.values() for p in ps) + FADE + 0.05
    return {"animation_length": round(end, 3), "bones": bones}, ("upright" if upright else "level"), float(ts[i0]), float(ts[i1])


def texture():
    """One strip, the same on every segment: a bright edge on the outside of the ring, a pink glow fading inward."""
    W, H = 32, 64
    im = np.zeros((H, W, 4), np.uint8)
    for y in range(H):
        off = abs(y - H * 0.22) / (H * 0.78)
        core = max(0.0, 1 - off * 6)
        glow = max(0.0, 1 - off) ** 2.0
        c = [min(255, ks_pink[i] * glow * 0.9 + 255 * core) for i in range(3)]
        a = min(255, 255 * (glow * 0.85 + core))
        im[y, :, :3] = c
        im[y, :, 3] = a
    return Image.fromarray(im, "RGBA")


ks_pink = (255, 80, 175)


def geo():
    half = RADIUS * math.sin(math.radians(STEP / 2)) * 1.06
    bones = [{"name": "root", "pivot": [0, 0, 0]}, {"name": "turn", "parent": "root", "pivot": [0, 0, 0]},
             {"name": "tilt", "parent": "turn", "pivot": [0, 0, 0]}]
    for i in range(N):
        bones.append({"name": "s%d" % i, "parent": "tilt", "pivot": [0, 0, 0], "rotation": [0, round(i * STEP, 3), 0]})
        bones.append({"name": "c%d" % i, "parent": "s%d" % i, "pivot": [0, 0, RADIUS], "cubes": [
            {"origin": [round(-half, 3), 0, round(RADIUS - WIDTH * 0.25, 3)], "size": [round(2 * half, 3), 0, WIDTH],
             "uv": {"up": {"uv": [0, 0], "uv_size": [32, 64]}, "down": {"uv": [0, 64], "uv_size": [32, -64]}}},
            # a fin across it: seen edge-on (an upright cut from behind) the ring still shows as a band of light
            {"origin": [round(-half, 3), round(-WIDTH * 0.4, 3), RADIUS], "size": [round(2 * half, 3), round(WIDTH * 0.8, 3), 0],
             "uv": {"north": {"uv": [0, 0], "uv_size": [32, 64]}, "south": {"uv": [0, 0], "uv_size": [32, 64]}}}]})
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.kinshiki_slash", "texture_width": 32, "texture_height": 64,
                        "visible_bounds_width": 6, "visible_bounds_height": 6, "visible_bounds_offset": [0, 0, 0]},
        "bones": bones}]}


def main():
    clips = {}
    for weapon, moves in ks.POSES.items():
        for move, clip in zip(ks.MOVES, moves):
            clips["%s_%s" % (weapon, move)] = clip
    clips.update(ks.EXTRA)
    anims, report = {}, []
    for name, (length, frames) in clips.items():
        baked = None if name in SKIP else bake(length, frames, name in TWIN)
        if baked is None:
            anims["animation.kinshiki_slash." + name] = {"animation_length": 0.05, "bones": {"c%d" % i: {"scale": {"0": [0, 0, 0]}} for i in range(N)}}
            report.append("%-28s none" % name)
            continue
        anim, kind, t0, t1 = baked
        anims["animation.kinshiki_slash." + name] = anim
        report.append("%-28s %-7s cut %.3f-%.3f s" % (name, kind, t0, t1))
    # the old fixed sweep, still used where no clip plays (left to right across the front)
    cut = {"animation_length": 0.4, "bones": {"c%d" % i: {"scale": {"0": [0, 0, 0]}} for i in range(N)}}
    for i in range(N):
        a = (i * STEP + 180) % 360 - 180
        if abs(a) <= 75:
            p = round(0.02 + (75 - a) / 150 * 0.12, 3)
            cut["bones"]["c%d" % i] = {"scale": {"0": [0, 0, 0], "%.3f" % max(0, p - 0.005): [0, 0, 0], "%.3f" % p: [1, 1, 1],
                                                  "%.3f" % (p + FADE): [0, 0, 0]}}
    anims["animation.kinshiki_slash.cut"] = cut
    ks.write("geo/effect/kinshiki_slash.geo.json", geo())
    ks.write("animations/effect/kinshiki_slash.animation.json", {"format_version": "1.8.0", "animations": anims})
    texture().save(os.path.join(RES, "textures", "effect", "kinshiki_slash.png"))
    print("\n".join(report))


if __name__ == "__main__":
    main()
