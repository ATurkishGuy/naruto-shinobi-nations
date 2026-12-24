"""Movements of the tailed beasts: same clip names, lengths and strike moments (0.35 s) as before, now over whole chains of bones."""
import math, re
SLOW = {"shukaku", "isobu", "son_goku", "gyuki", "juubi"}       # a 1.0 s stride, the others 0.72
LONG = {"saiken", "chomei"}                                     # their second blow takes 0.86 s


def wave(L, n, f): return {str(round(L * i / n, 3)): [round(float(q), 2) for q in f(2 * math.pi * i / n)] for i in range(n + 1)}


def keys(L, rows):
    """rows of (time, [x, y, z]) on a 0.62 s, 1.42 s... clip of its own."""
    return {str(round(t, 3)): [round(float(q), 2) for q in v] for t, v in rows}


def smooth(rows, L, n=14):
    """Pose rows eased into each other (GeckoLib's own keys are straight lines)."""
    out = {}
    for i in range(n + 1):
        t = L * i / n
        for (a, u), (b, v) in zip(rows, rows[1:]):
            if a <= t <= b + 1e-9:
                e = (t - a) / ((b - a) or 1); e = e * e * (3 - 2 * e); out[str(round(t, 3))] = [round(p + (q - p) * e, 2) for p, q in zip(u, v)]; break
    return out


def clips(name, bones):
    B = set(bones); W = 1.0 if name in SLOW else .72
    chains = {}
    for b in bones:
        m = re.match(r"(t|a|w[lr])(\d+)_(\d+)$", b)
        if m: chains.setdefault((m[1], int(m[2])), []).append(b)
    big = 1.25 if name in ("matatabi", "shukaku", "isobu") else 1.0

    def tails(L, amp, cyc=1, lift=0, n=12):
        """Every tail its own slow whip, the wave running to the tip."""
        out = {}
        for (kind, k), ch in chains.items():
            if kind != "t": continue
            for i, b in enumerate(ch):
                g = (1 + .5 * i) * amp * big
                out[b] = {"rotation": wave(L, n, lambda t, i=i, k=k, g=g: [lift / len(ch) + .55 * g * math.sin(cyc * t - i * .8 + k * 1.3), g * math.sin(cyc * t - i * .9 + k * 2.1), 0])}
        return out

    def wings(L, a, bias=0, cyc=1):
        out = {}
        for (kind, k), ch in chains.items():
            if kind in ("wl", "wr"):
                s = 1 if kind == "wl" else -1
                for i, b in enumerate(ch): out[b] = {"rotation": wave(L, 12, lambda t, i=i, k=k, s=s: [0, s * a * .6 * math.cos(cyc * t - k * .5 - i * .7) * (.3 if i else 1), -s * (bias + a * math.sin(cyc * t - k * .5 - i * .7)) * (.3 if i else 1)])}
        return out

    def small(L, a, cyc=1):
        out = {}
        for (kind, k), ch in chains.items():
            if kind == "a":
                for i, b in enumerate(ch): out[b] = {"rotation": wave(L, 8, lambda t, i=i, k=k: [a * math.sin(cyc * t + k * 1.1 - i), 0, a * .8 * math.cos(cyc * t + k * 1.7 - i)])}
        return out
    A = {}

    def clip(n, L, loop, parts):
        A["animation.bijuu." + n] = {"loop": loop, "animation_length": L, "bones": {b: c for b, c in parts.items() if b in B}}
    heavy = name in SLOW
    clip("idle", 2.4, True, {
        "body": {"position": wave(2.4, 10, lambda t: [0, 1.6 * math.sin(t), 0]), "rotation": wave(2.4, 10, lambda t: [.8 * math.sin(t + .6), 0, .5 * math.cos(t)])},
        "head": {"rotation": wave(2.4, 10, lambda t: [2.2 * math.sin(t + .9), 3.2 * math.sin(t + .2), 0])},
        "jaw": {"rotation": wave(2.4, 10, lambda t: [2.5 + 2.5 * math.sin(t + .5), 0, 0])},
        **{s + "_front_leg": {"rotation": wave(2.4, 10, lambda t: [-.8 * math.sin(t + .6), 0, 0])} for s in ("left", "right")}, **{s + "_rear_leg": {"rotation": wave(2.4, 10, lambda t: [-.8 * math.sin(t + .6), 0, 0])} for s in ("left", "right")},
        **tails(2.4, 4.6), **wings(2.4, 9, 2, 3), **small(2.4, 6, 2)})
    st = 24 if heavy else 30; walk = {}
    for leg, ph in (("left_front", 0), ("right_rear", .35), ("right_front", math.pi), ("left_rear", math.pi + .35)):
        walk[leg + "_leg"] = {"rotation": wave(W, 12, lambda t, ph=ph: [st * math.sin(t + ph), 0, 0])}
        fr = "front" in leg                                                               # the lower half folds while the foot swings ahead
        walk[leg + "_low"] = {"rotation": wave(W, 12, lambda t, ph=ph, fr=fr: [(1 if fr else 1) * (34 if heavy else 44) * max(0, -math.cos(t + ph)) ** 1.5 * (1 if fr else .8), 0, 0])}
    clip("walk", W, True, {
        "root": {"position": wave(W, 12, lambda t: [0, (2.4 if heavy else 3.2) * abs(math.sin(t)) + .8, 0])},
        "body": {"rotation": wave(W, 12, lambda t: [1.6 * math.sin(2 * t), 2 * math.sin(t), 2.2 * math.cos(t)])},
        "head": {"rotation": wave(W, 12, lambda t: [-2.4 * math.sin(2 * t + .4), -2 * math.sin(t), -1.6 * math.cos(t)])}, "jaw": {"rotation": wave(W, 8, lambda t: [4 + 2 * math.sin(2 * t), 0, 0])},
        **walk, **tails(W, 6, 1, 6), **wings(W, 26, 0, 3 if name == "chomei" else 1), **small(W, 16, 1)})
    for n, s, o, g in (("attack_primary", "right", "left", 1), ("attack_secondary", "left", "right", -1)):
        L = .86 if n == "attack_secondary" and name in LONG else .62; z = L / .62
        ks = lambda *r: {"rotation": smooth([(t * z, v) for t, v in r], L)}
        clip(n, L, False, {
            s + "_front_leg": ks((0, [0, 0, 0]), (.17, [-78, 0, -20 * g]), (.27, [-84, 0, -22 * g]), (.36, [14, 0, 12 * g]), (.45, [10, 0, 8 * g]), (.62, [0, 0, 0])),
            s + "_front_low": ks((0, [0, 0, 0]), (.17, [-34, 0, 0]), (.27, [-26, 0, 0]), (.36, [-4, 0, 0]), (.62, [0, 0, 0])),
            o + "_front_leg": ks((0, [0, 0, 0]), (.2, [9, 0, 0]), (.36, [-12, 0, 0]), (.62, [0, 0, 0])),
            "left_rear_leg": ks((0, [0, 0, 0]), (.2, [9, 0, 0]), (.36, [-13, 0, 0]), (.62, [0, 0, 0])), "right_rear_leg": ks((0, [0, 0, 0]), (.2, [9, 0, 0]), (.36, [-13, 0, 0]), (.62, [0, 0, 0])),
            "body": ks((0, [0, 0, 0]), (.22, [-9, 12 * g, 5 * g]), (.36, [3, -13 * g, -3 * g]), (.62, [0, 0, 0])),
            "head": ks((0, [0, 0, 0]), (.22, [-8, -10 * g, 0]), (.36, [10, 9 * g, 0]), (.62, [0, 0, 0])), "jaw": ks((0, [0, 0, 0]), (.2, [16, 0, 0]), (.34, [26, 0, 0]), (.62, [0, 0, 0])),
            "tails": ks((0, [0, 0, 0]), (.22, [9, -10 * g, 0]), (.36, [-9, 14 * g, 0]), (.62, [0, 0, 0])),
            **({"root": {"position": smooth([(0, [0, 0, 0]), (.2 * z, [0, 0, 5]), (.36 * z, [0, 3, -14]), (L, [0, 0, 0])], L)}}),
            **tails(L, 5), **wings(L, 30, 4, 2), **small(L, 26, 1)})
    # the tails come over the back and strike what is ahead
    sp = {}
    for (kind, k), ch in chains.items():
        if kind == "t":
            for i, b in enumerate(ch):
                e = (30, 34, 30, 22, 16)[min(4, i)] * (4 / len(ch)); dl = .05 * (k % 3)
                sp[b] = {"rotation": smooth([(0, [0, 0, 0]), (.36 + dl, [-e * .5, 0, 0]), (.62 + dl, [e * 1.25, 0, 0]), (.76 + dl, [e * 1.1, 0, 0]), (1.05, [0, 0, 0])], 1.05)}
    clip("special", 1.05, False, {"root": {"position": smooth([(0, [0, 0, 0]), (.36, [0, -1, 4]), (.62, [0, 6, -8]), (1.05, [0, 0, 0])], 1.05)}, "body": {"rotation": smooth([(0, [0, 0, 0]), (.36, [-5, 0, 0]), (.62, [4, 0, 0]), (1.05, [0, 0, 0])], 1.05)},
        "head": {"rotation": smooth([(0, [0, 0, 0]), (.36, [6, 0, 0]), (.62, [-5, 0, 0]), (1.05, [0, 0, 0])], 1.05)}, "jaw": {"rotation": smooth([(0, [0, 0, 0]), (.36, [6, 0, 0]), (.6, [28, 0, 0]), (1.05, [0, 0, 0])], 1.05)}, **sp, **wings(1.05, 34, 6, 3), **small(1.05, 24, 2)})
    bend = {}
    for (kind, k), ch in chains.items():
        if kind == "t":
            for i, b in enumerate(ch): bend[b] = {"rotation": smooth([(0, [0, 0, 0]), (.72, [15 * 4 / len(ch), 3 * math.sin(k * 2.1 + i), 0]), (.95, [17 * 4 / len(ch), 0, 0]), (1.05, [-9, 0, 0]), (1.42, [0, 0, 0])], 1.42, 20)}
    q = lambda *r: {"rotation": smooth([(t, v) for t, v in r], 1.42, 20)}
    clip("bijuu_bomb", 1.42, False, {"root": {"position": smooth([(0, [0, 0, 0]), (.72, [0, -1, 5]), (.95, [0, -1, 7]), (1.05, [0, 4, -9]), (1.42, [0, 0, 0])], 1.42, 20)},
        "body": q((0, [0, 0, 0]), (.72, [-10, 0, 0]), (.95, [-11, 0, 0]), (1.05, [3, 0, 0]), (1.42, [0, 0, 0])), "head": q((0, [0, 0, 0]), (.72, [12, 0, 0]), (.95, [12, 0, 0]), (1.05, [-10, 0, 0]), (1.42, [0, 0, 0])),
        "jaw": q((0, [0, 0, 0]), (.3, [32, 0, 0]), (.95, [36, 0, 0]), (1.05, [40, 0, 0]), (1.2, [30, 0, 0]), (1.42, [0, 0, 0])),
        **{s + "_front_leg": q((0, [0, 0, 0]), (.72, [9, 0, -s2 * 7]), (1.05, [-9, 0, -s2 * 4]), (1.42, [0, 0, 0])) for s, s2 in (("left", 1), ("right", -1))}, **bend, **wings(1.42, 28, 8, 4), **small(1.42, 14, 3)})
    r = lambda *x: {"rotation": smooth([(t, v) for t, v in x], 1.38, 20)}
    clip("roar", 1.38, False, {"root": {"position": smooth([(0, [0, 0, 0]), (.3, [0, 0, 3]), (.55, [0, 3, -3]), (1.1, [0, 3, -3]), (1.38, [0, 0, 0])], 1.38, 20)},
        "body": r((0, [0, 0, 0]), (.3, [2, 0, 0]), (.55, [-11, 0, 0]), (1.1, [-10, 0, 0]), (1.38, [0, 0, 0])),
        "head": r((0, [0, 0, 0]), (.3, [16, 0, 0]), (.55, [-20, 0, -3]), (.7, [-19, 4, 3]), (.85, [-20, -4, -3]), (1.1, [-18, 0, 0]), (1.38, [0, 0, 0])), "jaw": r((0, [0, 0, 0]), (.3, [4, 0, 0]), (.5, [42, 0, 0]), (.8, [36, 0, 0]), (1.1, [42, 0, 0]), (1.38, [0, 0, 0])),
        **{s + "_front_leg": r((0, [0, 0, 0]), (.55, [10, 0, -s2 * 6]), (1.1, [10, 0, -s2 * 6]), (1.38, [0, 0, 0])) for s, s2 in (("left", 1), ("right", -1))}, **{s + "_rear_leg": r((0, [0, 0, 0]), (.55, [10, 0, 0]), (1.1, [10, 0, 0]), (1.38, [0, 0, 0])) for s in ("left", "right")},
        **tails(1.38, 9, 2, 26), **wings(1.38, 34, 8, 4), **small(1.38, 26, 4)})
    clip("transform", 1.15, False, {"root": {"scale": {"0.0": [.05, .05, .05], "0.35": [.55, .5, .55], "0.75": [1.08, 1.1, 1.08], "1.15": [1, 1, 1]}}, "head": {"rotation": smooth([(0, [30, 0, 0]), (.75, [-18, 0, 0]), (1.15, [0, 0, 0])], 1.15)},
        "jaw": {"rotation": smooth([(0, [0, 0, 0]), (.7, [36, 0, 0]), (1.15, [0, 0, 0])], 1.15)}, **tails(1.15, 8, 1, 20), **wings(1.15, 30, 0, 2)})
    # ---- running: the four-legged ones bound, the apes and giants throw themselves ahead on their arms, the slug surges, the beetle flies flat out
    R = {"shukaku": .9, "isobu": .9, "son_goku": .74, "saiken": .86, "chomei": .5, "gyuki": .86, "juubi": .96}.get(name, .56)
    fast = lambda f, n=12: wave(R, n, f)
    legs, low = {}, {}
    if name in ("shukaku", "gyuki"):                                                        # upright: one arm after the other hauls the body
        for sd, ph in (("left", 0), ("right", math.pi)):
            legs[sd + "_front_leg"] = {"rotation": fast(lambda t, ph=ph: [-18 + 40 * math.sin(t + ph), 0, 0])}
            low[sd + "_front_low"] = {"rotation": fast(lambda t, ph=ph: [-26 * max(0, -math.cos(t + ph)), 0, 0])}
            legs[sd + "_rear_leg"] = {"rotation": fast(lambda t, ph=ph: [-24 * math.sin(t + ph), 0, 0])}
        body = lambda t: [9 + 2.5 * math.sin(2 * t), 9 * math.sin(t), 5 * math.cos(t)]; hop, ahead = 5, 0
    elif name == "saiken":                                                                  # a wave of slime: squeezed, then thrown ahead
        legs = {sd + "_front_leg": {"rotation": fast(lambda t: [-14 - 20 * math.sin(t), 0, 0])} for sd in ("left", "right")}
        body = lambda t: [8 + 8 * math.sin(t), 0, 0]; hop, ahead = 4, 12
    elif name == "chomei":
        body = lambda t: [30 + 2 * math.sin(t), 0, 2 * math.sin(t)]; hop, ahead = 14, 0
    else:
        a = {"isobu": 26, "juubi": 26, "son_goku": 34}.get(name, 42)
        for pair, ph in (("front", 0), ("rear", math.pi * .9)):
            for sd, lag in (("left", 0), ("right", .45)):                                   # both fore paws, then both hind paws, one a touch behind
                legs[sd + "_" + pair + "_leg"] = {"rotation": fast(lambda t, p=ph + lag: [a * math.sin(t + p) - (6 if a > 30 else 2), 0, 0])}
                low[sd + "_" + pair + "_low"] = {"rotation": fast(lambda t, p=ph + lag: [(.9 * a + 12) * max(0, -math.cos(t + p)) ** 1.4, 0, 0])}
        body = lambda t: [(5 if a < 30 else 8) * math.sin(t + .5), 0, 1.5 * math.cos(t)]; hop, ahead = (5 if a < 30 else 11), 4
    clip("run", R, True, {
        "root": {"position": fast(lambda t: [0, hop * (.55 + .45 * math.sin(t - .9)), -ahead * math.sin(t)]),
                 **({"scale": fast(lambda t: [1 - .06 * math.sin(t), 1 + .07 * math.sin(t), 1 - .08 * math.sin(t)])} if name == "saiken" else {})},
        "body": {"rotation": fast(body)}, "head": {"rotation": fast(lambda t: [-.8 * body(t)[0], -.6 * body(t)[1], 0])}, "jaw": {"rotation": fast(lambda t: [11 + 4 * math.sin(t), 0, 0])},
        **legs, **low, **tails(R, 7, 1, -30 if name in ("kurama", "matatabi", "kokuo") else 8), **wings(R, 34, 0, 3 if name == "chomei" else 1), **small(R, 20, 1)})
    # ---- the jaws (Kokuo its horns, Isobu its shell, Saiken and Chomei the whole body): struck at 0.35 s like the claws
    k = lambda *r: {"rotation": smooth([(t, v) for t, v in r], .66)}
    ram = name in ("kokuo", "isobu", "saiken", "chomei"); up = -26 if name == "kokuo" else 14
    clip("attack_bite", .66, False, {
        "root": {"position": smooth([(0, [0, 0, 0]), (.2, [0, -2, 12]), (.35, [0, 5, -34 if ram else -26]), (.45, [0, 4, -28 if ram else -20]), (.66, [0, 0, 0])], .66)},
        "body": k((0, [0, 0, 0]), (.2, [-7, 0, 0]), (.35, [9 if ram else 5, 0, 0]), (.66, [0, 0, 0])),
        "head": k((0, [0, 0, 0]), (.2, [26 if name == "kokuo" else -14, 0, 0]), (.35, [up, 0, 0]), (.44, [up, 0, 7 if not ram else 0]), (.52, [up * .6, 0, -7 if not ram else 0]), (.66, [0, 0, 0])),
        "jaw": k((0, [0, 0, 0]), (.22, [40, 0, 0]), (.31, [42, 0, 0]), (.36, [2, 0, 0]), (.66, [0, 0, 0])),
        **{s + "_front_leg": k((0, [0, 0, 0]), (.2, [14, 0, 0]), (.35, [-24, 0, 0]), (.66, [0, 0, 0])) for s in ("left", "right")},
        **{s + "_rear_leg": k((0, [0, 0, 0]), (.2, [-8, 0, 0]), (.35, [20, 0, 0]), (.66, [0, 0, 0])) for s in ("left", "right")},
        **tails(.66, 7, 1, 10), **wings(.66, 34, 6, 2), **small(.66, 26, 1)})
    # ---- up on the hind legs and down with both fore paws
    k = lambda *r: {"rotation": smooth([(t, v) for t, v in r], .8, 18)}; up = 10 if name in ("isobu", "saiken", "juubi", "chomei") else 17
    clip("attack_slam", .8, False, {
        "root": {"position": smooth([(0, [0, 0, 0]), (.24, [0, 6, 8]), (.38, [0, 0, -14]), (.46, [0, -2, -12]), (.8, [0, 0, 0])], .8, 18)},
        "body": k((0, [0, 0, 0]), (.24, [-up, 0, 0]), (.38, [6, 0, 0]), (.8, [0, 0, 0])),
        "head": k((0, [0, 0, 0]), (.24, [up * .5, 0, 0]), (.38, [8, 0, 0]), (.8, [0, 0, 0])), "jaw": k((0, [0, 0, 0]), (.24, [30, 0, 0]), (.5, [22, 0, 0]), (.8, [0, 0, 0])),
        **{s + "_front_leg": k((0, [0, 0, 0]), (.2, [-88, 0, -g * 10]), (.28, [-92, 0, -g * 10]), (.38, [8, 0, g * 6]), (.5, [6, 0, g * 6]), (.8, [0, 0, 0])) for s, g in (("left", 1), ("right", -1))},
        **{s + "_front_low": k((0, [0, 0, 0]), (.24, [-24, 0, 0]), (.38, [0, 0, 0]), (.8, [0, 0, 0])) for s in ("left", "right")},
        **{s + "_rear_leg": k((0, [0, 0, 0]), (.24, [up, 0, 0]), (.38, [-6, 0, 0]), (.8, [0, 0, 0])) for s in ("left", "right")},
        **tails(.8, 9, 1, -12), **wings(.8, 40, 8, 2), **small(.8, 30, 1)})
    # ---- the bomb: braced, jaws wide, every tail bent over the head and trembling for as long as it grows; then thrown
    C = {"body": [-8, 0, 0], "head": [4, 0, 0], "jaw": [40, 0, 0], **{s + "_front_leg": [8, 0, -g * 7] for s, g in (("left", 1), ("right", -1))}, **{s + "_rear_leg": [8, 0, 0] for s in ("left", "right")}}
    for (kind, n_), ch in chains.items():
        if kind == "t":
            for i, b in enumerate(ch): C[b] = [17 * 4 / len(ch), 3 * math.sin(n_ * 2.1 + i), 0]
    hold = {b: {"rotation": wave(.8, 16, lambda t, v=v, b=b: [v[0] + .7 * math.sin(4 * t + v[0]) + (.9 if b[0] == "t" else 0) * math.sin(t + v[1]), v[1] + .5 * math.cos(3 * t), v[2]])} for b, v in C.items()}
    clip("bomb_charge", .8, True, {**wings(.8, 26, 8, 3), **small(.8, 10, 2), "root": {"position": wave(.8, 16, lambda t: [.3 * math.sin(5 * t), -1 + .3 * math.sin(4 * t), 6])}, **hold})
    kick = {"body": 5, "head": -8, "jaw": 44, "left_front_leg": -10, "right_front_leg": -10, "left_rear_leg": -8, "right_rear_leg": -8}
    clip("bomb_fire", .7, False, {**wings(.7, 28, 8, 2), **small(.7, 14, 2),
        "root": {"position": smooth([(0, [0, -1, 6]), (.1, [0, 4, -12]), (.3, [0, 1, 9]), (.7, [0, 0, 0])], .7)},
        **{b: {"rotation": smooth([(0, v), (.1, [kick.get(b, -10), 0, v[2] * .5]), (.3, [kick.get(b, -10) * .5, 0, 0]), (.7, [0, 0, 0])], .7)} for b, v in C.items()}})
    return A


if __name__ == "__main__":                                  # python bijuu_anim.py: only the movements, onto the installed models
    import json, os
    R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../src/main/resources/assets/naruto_shinobi_nations/")
    for k in "shukaku matatabi isobu son_goku kokuo saiken chomei gyuki kurama juubi".split():
        names = [b["name"] for b in json.load(open(R + "geo/bijuu/%s.geo.json" % k))["minecraft:geometry"][0]["bones"]]
        json.dump({"format_version": "1.8.0", "animations": clips(k, names)}, open(R + "animations/bijuu/%s.animation.json" % k, "w"), separators=(",", ":"))
