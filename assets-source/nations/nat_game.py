"""Puts the nation clans' models into the game as nation_<name>: python nat_game.py   (--look: draws the movements, --icons: only the icons)."""
import json, math, os, sys
import numpy as np
from PIL import Image
import turk_game as G
from turk_game import A, B, RES, cut, icon, load, smooth, tail, wave
import nat_de_es, nat_cn_ps, nat_en_ru, nat_eg_ir_mx, nat_gr_kr, nat_iq_fi_gh
HERE = os.path.dirname(os.path.abspath(__file__)); ALL = [*nat_de_es.MODELS, *nat_cn_ps.MODELS, *nat_en_ru.MODELS, *nat_eg_ir_mx.MODELS, *nat_gr_kr.MODELS, *nat_iq_fi_gh.MODELS]; sin, cos, pi = math.sin, math.cos, math.pi


def beast(name, src, stand, active="run"):
    """The tailed beasts' own walk, run and bite on these four-legged ones."""
    names = [b["name"] for b in load(name)[0]["bones"]]; c = A.clips(src, names); out = {}
    for to, frm, lift in (("idle", "idle", stand), ("run", "run", -30), ("bite", "attack_bite", -10)): k = c["animation.bijuu." + frm]; out[to] = (k["animation_length"], {**k["bones"], **tail(k["animation_length"], 6, lift)}, k["loop"])
    out["active"] = out[active] if active != "roar" else (2.0, {**out["idle"][1], "head": {"rotation": smooth([(0, [0, 0, 0]), (.3, [14, 0, 0]), (.55, [-16, 0, 0]), (1.4, [-12, 0, 0]), (2, [0, 0, 0])], 2)}, "jaw": {"rotation": smooth([(0, [0, 0, 0]), (.35, [0, 0, 0]), (.55, [30, 0, 0]), (1.4, [26, 0, 0]), (2, [0, 0, 0])], 2)}, "body": {"position": smooth([(0, [0, 0, 0]), (.3, [0, -6, 8]), (.55, [0, 2, -12]), (1.4, [0, 0, -10]), (2, [0, 0, 0])], 2)}}, True)
    return out


def rot(L, f, n=16): return {"rotation": wave(L, n, f)}
def pos(L, f, n=16): return {"position": wave(L, n, f)}
def turn(L, y=360, axis=1): return {"rotation": {"0.0": [0, 0, 0], str(L): [y if i == axis else 0 for i in range(3)]}}
def pop(L, rows): return {"scale": smooth([(t, [s, s, s] if np.isscalar(s) else s) for t, s in rows], L, 20)}


def movements(name):
    """clip -> (length, bones, loop)"""
    geo = load(name)[0]["bones"]; piv = {b["name"]: np.array(b["pivot"], float) for b in geo}; many = lambda p: [b for b in piv if b.startswith(p)]
    def orbit(L, bones, c=(0, 0), n=24, up=3, k=1):
        out = {}
        for i, b in enumerate(bones): x, z = piv[b][0] - c[0], piv[b][2] - c[1]; out[b] = pos(L, lambda t, x=x, z=z, i=i: [x * cos(k * t) - z * sin(k * t) - x, up * sin(3 * t + i * 1.7), x * sin(k * t) + z * cos(k * t) - z], n)
        return out
    flap = lambda L: {**{s + "_wing": rot(L, lambda t, q=q: [0, 0, q * (8 + 34 * sin(t))]) for s, q in (("left", 1), ("right", -1))}, **{s + "_wing_tip": rot(L, lambda t, q=q: [0, 0, q * (4 + 26 * sin(t - .9))]) for s, q in (("left", 1), ("right", -1))}, "body": pos(L, lambda t: [0, -5 * sin(t - .6), 0]), **{"tl%d" % i: rot(L, lambda t, i=i: [6 * sin(t - 1 - i * .9), 0, 0]) for i in range(3)}}
    one = lambda L, bones, loop=True: {"active": (L, bones, loop)}
    if name == "de_dragon_blood": return one(2.4, {"scales": {"scale": wave(2.4, 12, lambda t: [1 + .025 * sin(t), 1, 1 + .03 * sin(t)])}, "leaf": rot(2.4, lambda t: [4 * sin(t), 0, 5 * sin(2 * t)])})
    if name == "de_amber": return one(5.0, {"stone": {**turn(5.0), **pos(5.0, lambda t: [0, 3 * sin(2 * t), 0])}})
    if name == "de_piper": return one(4.0, {**orbit(4.0, many("note")), "body": rot(4.0, lambda t: [2 * sin(4 * t), 7 * sin(2 * t), 4 * sin(2 * t)]), "head": rot(4.0, lambda t: [5 * sin(4 * t), 0, 5 * sin(2 * t + 1)]), "left_leg": rot(4.0, lambda t: [max(0, 16 * sin(4 * t)), 0, 0]), "right_leg": rot(4.0, lambda t: [max(0, -16 * sin(4 * t)), 0, 0])})
    if name == "de_lorelei": return one(4.0, {"body": rot(4.0, lambda t: [0, 4 * sin(t), 2.5 * sin(t)]), "head": rot(4.0, lambda t: [-6 + 4 * sin(2 * t), 10 * sin(t), 5 * sin(t + 1)]), "left_arm": rot(4.0, lambda t: [16 * sin(2 * t), 0, 0])})
    if name == "de_whirlpool": return one(6.0, {b: turn(6.0, -360 * (1 + i)) for i, b in enumerate(sorted(many("ring")))})
    if name == "de_bell": return one(1.0, {"bell": rot(1.0, lambda t: [17 * sin(t), 0, 0])})
    if name in ("de_sound", "cn_roar", "cn_slam"): L = .8; return one(L, {"root": pop(L, [(0, .08), (.35, .9), (.6, 1.05), (.8, .02 if name == "cn_slam" else 1.1)])}, False)
    if name == "de_forge": return one(1.0, {"right_arm": {"rotation": smooth([(0, [0, 0, 0]), (.3, [14, 0, 0]), (.48, [-78, 0, 12]), (.56, [-70, 0, 12]), (1, [0, 0, 0])], 1, 20)}, "body": {"rotation": smooth([(0, [0, 0, 0]), (.3, [6, 0, 0]), (.48, [-12, 0, 0]), (1, [0, 0, 0])], 1)}, "fire": {"scale": wave(1.0, 10, lambda t: [1 + .06 * sin(2 * t), 1 + .22 * sin(3 * t), 1])}})
    if name == "de_balmung": return one(3.0, {"sword": {**turn(3.0), **pos(3.0, lambda t: [0, 4 * sin(t), 0])}})
    if name == "de_tarnkappe": return one(.9, {"cloak": {"rotation": smooth([(0, [0, -200, 0]), (.6, [0, 0, 0]), (.9, [0, 90, 0])], .9), "scale": smooth([(0, [1.7, .05, 1.7]), (.45, [1.1, 1, 1.1]), (.62, [1, 1, 1]), (.9, [.05, 1.15, .05])], .9)}}, False)
    if name == "es_tiles": return one(1.1, {b: {"position": smooth([(0, [0, -14, 0]), (.35, [piv[b][0] * .8, 34 + 9 * (i % 4), piv[b][2] * .8]), (.8, [piv[b][0] * 1.5, 4, piv[b][2] * 1.5]), (1.1, [piv[b][0] * 1.6, -24, piv[b][2] * 1.6])], 1.1), "rotation": smooth([(0, [0, 0, 0]), (.8, [300 - 40 * i, 90, 200]), (1.1, [320 - 40 * i, 90, 200])], 1.1)} for i, b in enumerate(many("tile"))}, False)
    if name == "es_tarasca":
        L = 4.0; w = {"root": {"position": smooth([(0, [0, -190, 0]), (.55, [0, 16, 0]), (.75, [0, 0, 0]), (3.3, [0, 0, 0]), (4, [0, -200, 0])], L, 32)}, "head": {"rotation": smooth([(0, [30, 0, 0]), (.6, [30, 0, 0]), (.9, [-26, 0, 0]), (1.5, [-20, 0, 0]), (1.8, [6, 24, 0]), (2.2, [0, -28, 0]), (2.6, [0, 20, 0]), (3.2, [0, 0, 0]), (4, [20, 0, 0])], L, 32)}, "jaw": {"rotation": smooth([(0, [0, 0, 0]), (.7, [0, 0, 0]), (.95, [34, 0, 0]), (1.5, [30, 0, 0]), (1.75, [0, 0, 0]), (2.0, [28, 0, 0]), (2.2, [0, 0, 0]), (2.4, [28, 0, 0]), (2.6, [0, 0, 0]), (4, [0, 0, 0])], L, 40)}, "body": rot(L, lambda t: [0, 3 * sin(4 * t), 2 * sin(4 * t)], 32), **{"tl%d" % i: rot(L, lambda t, i=i: [8 * sin(4 * t - i), 13 * sin(4 * t - i), 0], 32) for i in range(3)}}
        for i, b in enumerate(q for q in piv if q.endswith("_leg")): w[b] = rot(L, lambda t, i=i: [15 * sin(8 * t + i * 2.1), 0, 5 * cos(8 * t + i * 2.1)], 48)
        return one(L, w, False)
    if name == "es_compas":
        L = 3.0; h = {str(round(i * .25 + d, 3)): [0, -30 * i, 0] for i in range(12) for d in (0, .18)}; h[str(L)] = [0, -360, 0]; w = {"hand": {"rotation": h}}
        for i in range(12): a = i * .25; ks = {0.0: 1.0, a: 1.25, min(L, a + .22): 1.0, L: 1.0} if i else {0.0: 1.25, .22: 1.0, L - .02: 1.0, L: 1.25}; a > .1 and ks.update({a - .06: 1.0}); w["beat%d" % i] = {"scale": {str(round(t, 3)): [v, 1 + (v - 1) * 5, v] for t, v in sorted(ks.items())}}
        return one(L, w)
    if name == "es_levante": return one(1.6, {b: pos(1.6, lambda t, i=i: [9 * sin(t + i), 4 * sin(2 * t + i * 1.4), 6 * cos(t + i * .8)]) for i, b in enumerate(many("band"))})
    if name == "es_rose": return one(6.0, {"glass": {"rotation": {"0.0": [0, 0, 0], "6.0": [0, 0, 360]}}})
    if name == "es_soul": return one(3.0, {"body": {**rot(3.0, lambda t: [3 + 2 * sin(t), 0, 2 * sin(t)]), **pos(3.0, lambda t: [0, 3 + 3 * sin(t), 0])}, "head": rot(3.0, lambda t: [6 + 3 * sin(t), 5 * sin(t + 1), 0]), "skirt": rot(3.0, lambda t: [4 * sin(2 * t), 0, 3 * sin(t)]), "flame": {"scale": wave(3.0, 24, lambda t: [1 + .1 * sin(9 * t), 1 + .28 * sin(7 * t), 1])}})
    if name == "es_cid": q = beast(name, "kokuo", 6); q["active"][1].update(sword_arm=rot(q["run"][0], lambda t: [-14 + 12 * sin(t), 0, 0]), rider=rot(q["run"][0], lambda t: [3 * sin(t), 0, 0])); return {"active": q["active"]}
    if name in ("cn_azure", "cn_celestial"):
        L = 2.0; w = {"sg%d" % i: rot(L, lambda t, i=i: [5 * sin(t - i * .55 + 1), 8 * sin(t - i * .62), 4 * sin(t - i * .6)]) for i in range(12)}; w.update(body=pos(L, lambda t: [6 * sin(t), 6 * sin(t + 1), 0]), head=rot(L, lambda t: [4 * sin(t), -8 * sin(t - .4), 0]), jaw=rot(L, lambda t: [9 + 7 * sin(t), 0, 0]), pearl={**turn(L), **pos(L, lambda t: [0, 4 * sin(2 * t), 0])})
        for s, q in (("left", 1), ("right", -1)): w[s + "_whisker"] = rot(L, lambda t, q=q: [0, q * 9 * sin(t + 1), 6 * sin(2 * t)]); w[s + "_front_leg"] = rot(L, lambda t, q=q: [16 * sin(t + q), 0, 0]); w[s + "_rear_leg"] = rot(L, lambda t, q=q: [16 * sin(t + 2 + q), 0, 0])
        return one(L, w)
    if name == "cn_staff": return one(1.0, {"root": {"rotation": {"0.0": [0, 0, 0]}}})
    if name == "cn_hair": return one(1.0, {b: {"position": smooth([(0, [-piv[b][0], 0, -piv[b][2]]), (1, [piv[b][0] * 4, 16 * sin(i * 2.4) + 9, piv[b][2] * 4])], 1), "rotation": smooth([(0, [0, 0, 0]), (1, [200 * sin(i), 260 * cos(i), 90])], 1), "scale": smooth([(0, [.4] * 3), (.3, [1] * 3), (.7, [1] * 3), (1, [.02] * 3)], 1)} for i, b in enumerate(b for b in piv if b[0] == "h")}, False)
    if name == "cn_cloud": q = (2.4, {"body": {**pos(2.4, lambda t: [0, 1.6 * sin(t), 0]), "scale": wave(2.4, 12, lambda t: [1 + .025 * sin(2 * t), 1 - .04 * sin(2 * t), 1 + .025 * sin(2 * t)])}}, True); return {"active": q, "fly": q, "idle": q, "run": q}
    if name == "cn_fly": return one(.5, {"left_wing": rot(.5, lambda t: [0, 0, 30 * sin(5 * t)], 40), "right_wing": rot(.5, lambda t: [0, 0, -30 * sin(5 * t)], 40), "body": pos(.5, lambda t: [0, 1.4 * sin(t), 0]), **{"tl%d" % i: rot(.5, lambda t, i=i: [4 * sin(t - i), 6 * sin(t - i), 0]) for i in range(3)}})
    if name == "cn_stone": return one(.5, {"root": {"scale": smooth([(0, [.3, 1.5, .3]), (.18, [1.18, .8, 1.18]), (.32, [.97, 1.04, .97]), (.5, [1, 1, 1])], .5)}}, "hold")
    if name == "cn_tiger": return beast(name, "matatabi", 4, "roar")
    if name in ("cn_bird", "ps_anka"): return one(1.0, flap(1.0))
    if name == "cn_tortoise": return one(3.0, {"snake": rot(3.0, lambda t: [2.4 * sin(t), 5 * sin(t), 0]), "head": rot(3.0, lambda t: [6 * sin(t), 10 * sin(t + 1), 0]), "jaw": rot(3.0, lambda t: [6 + 6 * sin(2 * t), 0, 0]), "body": pos(3.0, lambda t: [0, 1.5 * sin(2 * t), 0])})
    if name == "ps_leaf": return one(.5, {"leaf": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 0, 360]}}})
    if name == "ps_sapling": return one(1.2, {"top": {"scale": smooth([(0, [.05, .02, .05]), (.6, [.8, 1.15, .8]), (.85, [1.1, .95, 1.1]), (1.2, [1, 1, 1])], 1.2)}}, "hold")
    if name == "ps_tree": return one(4.0, {"crown": rot(4.0, lambda t: [1.4 * sin(t), 0, 1.8 * sin(t + 1)])})
    if name == "ps_roots": return one(.7, {b: {"position": smooth([(0, [0, -76, 0]), (.05 + .02 * (i * 4 % 9), [0, -76, 0]), (.42 + .02 * (i * 4 % 9), [0, 4, 0]), (.7, [0, 0, 0])], .7, 20)} for i, b in enumerate(many("root")) if b != "root"}, "hold")
    if name == "ps_arch": return one(4.0, {"key": rot(4.0, lambda t: [5 * sin(t), 12 * sin(t), 4 * sin(2 * t)])})
    if name == "ps_lotan":
        L = 2.0; bend = [(0, [0, 0, 0]), (.6, [-9, 0, 0]), (.8, [-10, 0, 0]), (1.0, [21, 0, 0]), (1.2, [17, 0, 0]), (2.0, [0, 0, 0])]; w = {"nk%d" % i: {"rotation": {k: [-v[0] * (.7 + .15 * i), 4 * sin(2 * pi * float(k) / L - i * .8), 0] for k, v in smooth(bend, L, 24).items()}} for i in range(5)}; w["head"] = {"rotation": {k: [v[0] * 2.2, 5 * sin(2 * pi * float(k) / L - 4), 0] for k, v in smooth(bend, L, 24).items()}}; w["jaw"] = {"rotation": smooth([(0, [6, 0, 0]), (.7, [10, 0, 0]), (.92, [42, 0, 0]), (1.06, [0, 0, 0]), (1.4, [4, 0, 0]), (2, [6, 0, 0])], L, 24)}; return one(L, w)
    if name == "en_excalibur": return one(3.0, {"sword": pos(3.0, lambda t: [0, 3 * sin(t), 0]), "halo": turn(3.0)})
    if name == "en_excalibur_stone": return one(1.4, {"sword": {"rotation": smooth([(0, [0, 0, 0]), (.12, [0, 0, 9]), (.24, [0, 0, -8]), (.36, [0, 0, 0]), (1.0, [84, 0, 0]), (1.4, [90, 0, 0])], 1.4), "position": smooth([(0, [0, 0, 0]), (.4, [0, 0, 0]), (1.0, [0, -56, 0]), (1.4, [0, -72, 0])], 1.4)}}, False)
    if name == "en_hart": return beast(name, "kokuo", 6)
    if name == "en_mist": return one(8.0, {b: pos(8.0, lambda t, i=i: [12 * sin(t + i * 1.6), 2 * sin(2 * t + i), 10 * cos(t + i)]) for i, b in enumerate(many("bank"))})
    if name == "en_morgan": return one(2.0, {"body": {**pos(2.0, lambda t: [0, 5 * sin(t), 0]), **rot(2.0, lambda t: [-3 + 2 * sin(t), 0, 0])}, "left_arm": rot(2.0, lambda t: [6 * sin(t), 0, 7 * sin(t)]), "right_arm": rot(2.0, lambda t: [6 * sin(t), 0, -7 * sin(t)]), "skirt": rot(2.0, lambda t: [4 * sin(t - 1), 0, 3 * sin(t)]), "orb0": turn(2.0, 360, 2), "orb1": turn(2.0, -360, 2)})
    if name == "en_arrow": return one(.6, {"root": {"rotation": {"0.0": [0, 0, 0]}}})
    if name == "en_green_knight": return one(3.0, {"body": rot(3.0, lambda t: [1.4 * sin(t), 3 * sin(t), 0]), "head": rot(3.0, lambda t: [3 * sin(t), 12 * sin(t), 0]), "right_arm": rot(3.0, lambda t: [2 * sin(t), 0, 0])})
    if name == "en_round_table": return one(8.0, {"table": turn(8.0), "light": turn(8.0, -360)})
    if name == "ru_snow_veil": return one(6.0, {"flakes": turn(6.0), **{b: {**turn(6.0, 720 if i % 2 else -720), **pos(6.0, lambda t, i=i: [0, 7 * sin(2 * t + i), 0])} for i, b in enumerate(many("fl")) if b != "flakes"}})
    if name == "ru_storm": return one(1.0, {"wave": {**rot(1.0, lambda t: [3 * sin(t), 0, 1.5 * sin(t)]), **pos(1.0, lambda t: [0, 4 * sin(t), 0])}, "wind": rot(1.0, lambda t: [4 * sin(t), 0, 5 * cos(t)]), **{b: turn(1.0, 360) for b in many("gy")}})
    if name == "ru_bear": return beast(name, "matatabi", 0)
    if name == "ru_frost": return one(.7, {"ice": {"scale": smooth([(0, [.3, .02, .3]), (.35, [1.05, 1.12, 1.05]), (.7, [1, 1, 1])], .7)}}, "hold")
    if name == "ru_shell": return one(.4, {"root": {"scale": smooth([(0, [1.3, .1, 1.3]), (.25, [.96, 1.05, .96]), (.4, [1, 1, 1])], .4)}}, "hold")
    if name == "ru_tsar": L = 2.6; return one(L, {"right_arm": {"rotation": smooth([(0, [0, 0, 0]), (1.1, [26, 0, -10]), (1.35, [26, 0, -10]), (1.5, [-24, 0, 0]), (1.9, [-20, 0, 0]), (2.6, [0, 0, 0])], L, 26), "position": smooth([(0, [0, 0, 0]), (1.1, [0, 20, 0]), (1.35, [0, 20, 0]), (1.5, [0, -4, 0]), (2.6, [0, 0, 0])], L, 26)}, "left_arm": {"rotation": smooth([(0, [0, 0, 0]), (1.3, [18, 0, 8]), (1.6, [-20, 0, 0]), (2.6, [0, 0, 0])], L)}, "orb": turn(L, 720, 2), "head": rot(L, lambda t: [4 * sin(t), 0, 0]), "body": {"rotation": smooth([(0, [0, 0, 0]), (1.2, [6, 0, 0]), (1.5, [-9, 0, 0]), (2.6, [0, 0, 0])], L)}})
    if name == "ru_egg": return one(4.0, {"egg": {**turn(4.0), **pos(4.0, lambda t: [0, 5 + 3 * sin(t), 0])}, "lid": rot(4.0, lambda t: [2 * sin(t), 0, 0])})
    if name == "ru_hut":
        L = 1.1; w = {"body": {**pos(L, lambda t: [0, 5 * abs(sin(t)), 0]), **rot(L, lambda t: [2 * sin(2 * t), 0, 5 * sin(t)])}, "lantern": rot(L, lambda t: [14 * sin(2 * t), 0, 12 * sin(t)])}
        for n, p in (("left_leg", 0), ("right_leg", pi)): w[n] = rot(L, lambda t, p=p: [4 - 30 * cos(t + p), 0, 0]); w[n + "_low"] = rot(L, lambda t, p=p: [max(0, 46 * sin(t + p)), 0, 0])
        i = {"body": {**pos(3.0, lambda t: [0, -1.5 + 1.5 * sin(t), 0]), **rot(3.0, lambda t: [0, 0, 1.2 * sin(t)])}, "lantern": rot(3.0, lambda t: [6 * sin(2 * t), 0, 5 * sin(t)])}; return {"run": (L, w, True), "idle": (3.0, i, True), "fly": (L, w, True), "active": (3.0, i, True)}
    if name == "eg_sarcophagus": return one(1.0, {"lid": {"rotation": smooth([(0, [0, -118, 0]), (.3, [0, -110, 0]), (.58, [0, 4, 0]), (.7, [0, 0, 0]), (1, [0, 0, 0])], 1.0, 24)}, "case": {"scale": smooth([(0, [1, .05, 1]), (.25, [1, 1.05, 1]), (.4, [1, 1, 1]), (1, [1, 1, 1])], 1.0, 24)}, "sand": {"scale": smooth([(0, [.2, 2.6, .2]), (.4, [1.15, 1.6, 1.15]), (1, [1, 1, 1])], 1.0, 24)}}, "hold")
    if name == "eg_flood": L = 1.2; return one(L, {**{b: {**pos(L, lambda t, i=i: [0, 5 * sin(t - i * .8), 5 * cos(t - i * .8)]), **rot(L, lambda t, i=i: [4 * sin(t - i * .8), 0, 0])} for i, b in enumerate(sorted((q for q in piv if q[0] == "w"), key=lambda q: int(q[1:])))}, **{"croc%d" % i: {**pos(L, lambda t, i=i: [0, 5 * sin(t + i * 2), -5 * cos(t + i * 2)]), **rot(L, lambda t, i=i: [6 * sin(t + i * 2), 8 * sin(t + i), 0])} for i in (0, 1)}, **{"croc%dj" % i: rot(L, lambda t, i=i: [-14 + 14 * cos(2 * t + i * 2), 0, 0]) for i in (0, 1)}})
    if name == "eg_sphinx": return one(2.0, {"riddle": {"scale": {"0.0": [.02] * 3, "0.9": [.02] * 3, "1.05": [1.7] * 3, "1.3": [1.45] * 3, "1.6": [1.65] * 3, "1.92": [1.5] * 3, "2.0": [.02] * 3}, "position": pos(2.0, lambda t: [0, 3 + 2 * sin(2 * t), 0])["position"]}, "head": rot(2.0, lambda t: [1.5 * sin(t), 0, 0])})
    if name == "eg_sunboat": q = (3.0, {"body": {**pos(3.0, lambda t: [0, 2.5 * sin(t), 0]), **rot(3.0, lambda t: [1.6 * sin(t + 1), 0, 2 * sin(t)])}, "sun": turn(3.0, 360, 2), **{"oar%d%d" % (s, i): rot(3.0, lambda t, s=s: [0, 20 * sin(2 * t) * (1 if s else -1), 12 * cos(2 * t) * (1 if s else -1)]) for s in (0, 1) for i in range(4)}}, True); return {"active": q, "fly": q, "idle": q, "run": q}
    if name == "eg_anubis": return one(3.4, {"beam": {"rotation": smooth([(0, [0, 0, 0]), (.5, [0, 0, 7]), (.9, [0, 0, -6]), (1.3, [0, 0, 5]), (1.8, [0, 0, -3]), (2.1, [0, 0, -2]), (2.25, [0, 0, 24]), (2.5, [0, 0, 19]), (3.4, [0, 0, 20])], 3.4, 48)}, "feather": {"rotation": smooth([(0, [0, 0, 0]), (2.1, [0, 0, 0]), (2.25, [0, 0, -24]), (3.4, [0, 0, -20])], 3.4, 48)}, "heart": {"rotation": smooth([(0, [0, 0, 0]), (2.1, [0, 0, 0]), (2.25, [0, 0, -24]), (3.4, [0, 0, -20])], 3.4, 48)}, "head": {"rotation": smooth([(0, [0, 0, 0]), (1.0, [4, 14, 0]), (2.0, [2, 8, 0]), (2.3, [-10, 0, 0]), (3.4, [0, 0, 0])], 3.4, 24)}}, "hold")
    if name == "eg_pyramid": return one(4.0, {"halo": {**turn(4.0), "scale": wave(4.0, 16, lambda t: [1 + .12 * sin(2 * t)] * 3)}})
    if name in ("eg_sunbolt", "ir_arash"): return one(.6, {"root": {"rotation": {"0.0": [0, 0, 0], "0.6": [0, 0, 360]}}}) if name == "eg_sunbolt" else one(1.0, {"root": {"rotation": {"0.0": [0, 0, 0]}}})
    if name == "ir_serpents":
        L = 2.0; w = {}
        for n, p in (("ls", 0), ("rs", 1.7)):
            for i in range(4): w[n + str(i)] = rot(L, lambda t, i=i, p=p: [5 * sin(t - i * .7 + p), 6 * sin(t - i * .7 + p + 1), 6 * sin(t - i * .8 + p)])
            w[n + "h"] = {"rotation": smooth([(0, [0, 0, 0]), (.9, [-14, 8, 0]), (1.05, [16, 0, 0]), (1.3, [4, -8, 0]), (2, [0, 0, 0])], L, 24)}; w[n + "j"] = {"rotation": smooth([(0, [4, 0, 0]), (.8, [30, 0, 0]), (1.02, [36, 0, 0]), (1.1, [0, 0, 0]), (2, [4, 0, 0])], L, 24)}
        return one(L, w)
    if name == "ir_cup": return one(8.0, {"world": turn(8.0), "cup": pos(8.0, lambda t: [0, 3 * sin(4 * t), 0]), })
    if name in ("ir_simurgh", "mx_eagle"): q = flap(1.4 if name == "ir_simurgh" else .8); name == "mx_eagle" and q.update(snake=rot(.8, lambda t: [0, 7 * sin(t), 9 * sin(2 * t)])); return one(1.4 if name == "ir_simurgh" else .8, q)
    if name == "ir_damavand": return one(8.4, {"root": {"position": smooth([(0, [0, -100, 0]), (.6, [0, 3, 0]), (.75, [0, 0, 0]), (8.4, [0, 0, 0])], 8.4, 84)}, "bind": rot(8.4, lambda t: [0, 5 * sin(16 * t), 4 * sin(12 * t)], 96), **{"chain%d" % i: rot(8.4, lambda t, i=i: [2.5 * sin(16 * t + i), 0, 2.5 * cos(16 * t + i)], 96) for i in range(4)}}, "hold")
    if name == "ir_rostam": return one(.7, {"right_arm": {"rotation": smooth([(0, [-84, 0, 0]), (.12, [-60, 0, 0]), (.35, [24, 0, -8]), (.5, [24, 0, -8]), (.66, [-88, 0, 6]), (.7, [-84, 0, 0])], .7, 24)}, "body": {"rotation": smooth([(0, [-14, 0, 0]), (.35, [10, -12, 0]), (.5, [10, -12, 0]), (.7, [-14, 0, 0])], .7, 20)}, "left_leg": rot(.7, lambda t: [16 * sin(t), 0, 0]), "right_leg": rot(.7, lambda t: [-16 * sin(t), 0, 0])})
    if name == "mx_macuahuitl": return one(1.0, {"arm": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 360, 0], "1.0": [0, 720, 0]}}, "wind": {"scale": smooth([(0, [.4] * 3), (.2, [1] * 3), (.85, [1] * 3), (1, [.05] * 3)], 1.0)}}, "hold")
    if name == "mx_mirror": return one(3.0, {"glass": pos(3.0, lambda t: [0, 2 * sin(t), 0]), **{b: {**rot(3.0, lambda t, i=i: [0, 10 * sin(t + i), 9 * sin(t + i * 1.3)]), "scale": wave(3.0, 16, lambda t, i=i: [1, 1 + .2 * sin(t + i * 1.1), 1])} for i, b in enumerate(many("sm"))}})
    if name == "mx_jaguar": return beast(name, "matatabi", 4)
    if name == "mx_cactus": return one(1.2, {"root": {"scale": smooth([(0, [.1, .02, .1]), (.55, [.85, 1.18, .85]), (.8, [1.08, .94, 1.08]), (1.2, [1, 1, 1])], 1.2, 20)}}, "hold")
    if name == "mx_quetzalcoatl": return one(4.0, {"body": {"rotation": {"0.0": [0, 0, 0], "4.0": [0, 360, 0]}, **pos(4.0, lambda t: [0, 6 * sin(2 * t), 0])}, "head": rot(4.0, lambda t: [-8 + 8 * sin(2 * t), 10 * sin(t), 0]), "jaw": rot(4.0, lambda t: [14 + 12 * sin(4 * t), 0, 0])})
    if name == "mx_sunstone": return one(9.0, {"rays": turn(9.0, 360, 2), "disc": pos(9.0, lambda t: [0, 2 * sin(3 * t), 0])})
    rise = lambda L, bone, deep, t=.6: {bone: {"position": smooth([(0, [0, -deep, 0]), (t, [0, 3, 0]), (t + .15, [0, 0, 0]), (L, [0, 0, 0])], L, int(L * 12))}}
    walk = lambda L, k=1, a=26: {"left_leg": rot(L, lambda t: [a * sin(k * t), 0, 0], 16 * k), "right_leg": rot(L, lambda t: [-a * sin(k * t), 0, 0], 16 * k)}
    fan = lambda L, k: {"q%d_%d" % (i, j): rot(L, lambda t, i=i, j=j: [5 * sin(t - j * .8 + i), 0, 6 * sin(t - j * .7 + i * .9)]) for i in range(9) for j in range(6) if "q%d_%d" % (i, j) in piv}
    if name == "gr_medusa": return one(2.0, {"head": {**rot(2.0, lambda t: [0, 6 * sin(t), 0]), **pos(2.0, lambda t: [0, 1.5 * sin(t), 0])}, **{b: rot(2.0, lambda t, i=i: [11 * sin(t + i * 1.9), 0, 13 * sin(2 * t + i * 1.3)]) for i, b in enumerate(many("sn"))}})
    if name == "gr_trojan":
        L = 7.0; w = {b: {"rotation": smooth([(0, [0, 0, 0]), (1.6, [420, 0, 0]), (2, [450, 0, 0]), (7, [450, 0, 0])], L, 70)} for b in many("wh")}; w["hatch"] = {"rotation": smooth([(0, [0, 0, 0]), (4.7, [0, 0, 0]), (4.95, [104, 0, 0]), (5.2, [88, 0, 0]), (7, [90, 0, 0])], L, 70)}; w["head"] = {"rotation": smooth([(0, [0, 0, 0]), (4, [0, 0, 0]), (4.6, [-16, 0, 0]), (5.2, [0, 0, 0]), (7, [0, 0, 0])], L, 40)}; return one(L, w, "hold")
    if name == "gr_hoplite": return one(1.0, {**walk(1.0), "body": rot(1.0, lambda t: [-3, 3 * sin(t), 0]), "right_arm": {"position": smooth([(0, [0, 0, 0]), (.3, [0, 0, 10]), (.5, [0, 0, -22]), (.62, [0, 0, -20]), (1, [0, 0, 0])], 1.0, 20)}})
    if name == "gr_wings": q = flap(1.0); q["body"] = pos(1.0, lambda t: [0, 0, 0]); return one(1.0, {b: q[b] for b in ("left_wing", "right_wing", "left_wing_tip", "right_wing_tip")})
    if name == "gr_labyrinth": return one(12.5, rise(12.5, "walls", 84, .9), "hold")
    if name == "gr_minotaur": return one(1.0, {**walk(1.0, 1, 20), "right_arm": {"rotation": smooth([(0, [0, 0, 0]), (.35, [-34, 0, 0]), (.55, [76, 0, 10]), (.7, [70, 0, 10]), (1, [0, 0, 0])], 1, 24)}, "body": {"rotation": smooth([(0, [0, 0, 0]), (.35, [-8, 0, 0]), (.55, [16, 0, 0]), (.7, [14, 0, 0]), (1, [0, 0, 0])], 1, 20)}, "head": rot(1.0, lambda t: [8 * sin(t), 0, 0])})
    if name == "gr_zeus": return one(1.0, {"all": pos(1.0, lambda t: [0, 3 * sin(t), 0]), "right_arm": {"rotation": smooth([(0, [0, 0, 0]), (.3, [-30, 0, 0]), (.5, [84, 0, 14]), (.65, [78, 0, 14]), (1, [0, 0, 0])], 1, 24)}, "body": {"rotation": smooth([(0, [0, 0, 0]), (.3, [-6, 10, 0]), (.5, [10, -12, 0]), (.65, [9, -11, 0]), (1, [0, 0, 0])], 1, 20)}})
    if name == "gr_stone": return one(.6, {"crust": {"scale": smooth([(0, [1.2, .02, 1.2]), (.45, [1, 1.08, 1]), (.6, [1, 1, 1])], .6, 24)}}, "hold")
    if name == "kr_club": return one(.8, {"arm": {"rotation": smooth([(0, [-20, 0, 0]), (.3, [-62, 0, 0]), (.48, [92, 0, 0]), (.56, [80, 0, 0]), (.64, [90, 0, 0]), (.8, [90, 0, 0])], .8, 24)}}, "hold")
    if name == "kr_goblin": return one(1.2, {"body": {**rot(1.2, lambda t: [6 + 3 * sin(2 * t), 9 * sin(t), 7 * sin(t)]), **pos(1.2, lambda t: [0, 2 * abs(sin(t)), 0])}, "left_leg": rot(1.2, lambda t: [0, 0, max(0, 26 * sin(t))]), "right_leg": rot(1.2, lambda t: [0, 0, min(0, 26 * sin(t))]), "left_arm": rot(1.2, lambda t: [10 * sin(2 * t), 12 * sin(2 * t), 0]), "right_arm": rot(1.2, lambda t: [10 * sin(2 * t + 1), -12 * sin(2 * t), 0]), "head": rot(1.2, lambda t: [0, 0, -9 * sin(t)])})
    if name == "kr_hat": return one(2.0, {"hat": rot(2.0, lambda t: [2 * sin(t), 0, 2 * sin(2 * t)])})
    if name == "kr_haetae": return beast(name, "matatabi", 4, "roar")
    if name in ("iq_bull", "gh_leopard"): return beast(name, "matatabi", 4)
    if name in ("kr_gumiho", "fi_firefox"):
        q = beast(name, "matatabi", 4, "idle" if name == "kr_gumiho" else "run")
        for L, bones, _ in q.values(): bones.update(fan(L, 1))
        return q
    if name == "kr_ship": return one(3.0, {"body": {**pos(3.0, lambda t: [0, 3 * sin(t), 0]), **rot(3.0, lambda t: [1.8 * sin(t + 1), 0, 2.4 * sin(t)])}, "head": rot(3.0, lambda t: [3 * sin(2 * t), 0, 0]), **{b: rot(3.0, lambda t, i=i: [0, 7 * sin(3 * t + i), 0]) for i, b in enumerate(many("flag"))}, **{b: rot(3.0, lambda t, q=(1 if b[3] == "1" else -1): [0, 22 * sin(3 * t) * q, 12 * cos(3 * t) * q], 36) for b in many("oar")}})
    if name.startswith("kr_yut"): return one(1.0, {b: {"position": smooth([(0, [0, 6, 0]), (.3, [6 * (i - 1.5), 70 + 8 * i, 0]), (.62, [0, 0, 0]), (.7, [0, 7, 0]), (.78, [0, 0, 0]), (1, [0, 0, 0])], 1.0, 24), "rotation": smooth([(0, [0, 0, 0]), (.62, [360 * (1 + i % 2), 0, 360 * (1 if i % 2 else -1)]), (1, [360 * (1 + i % 2), 0, 360 * (1 if i % 2 else -1)])], 1.0, 24)} for i, b in enumerate(many("st"))}, "hold")
    if name == "iq_enkidu":
        idle = (2.4, {"body": rot(2.4, lambda t: [1.5 * sin(t), 0, 0]), "head": rot(2.4, lambda t: [2 * sin(t + 1), 7 * sin(t), 0]), "left_arm": rot(2.4, lambda t: [4 * sin(t), 0, 0]), "right_arm": rot(2.4, lambda t: [-4 * sin(t), 0, 0])}, True); run = (.6, {**walk(.6, 1, 40), "body": {**rot(.6, lambda t: [8, 5 * sin(t), 0]), **pos(.6, lambda t: [0, 2 * abs(sin(t)), 0])}, "left_arm": rot(.6, lambda t: [-34 * sin(t), 0, 0]), "right_arm": rot(.6, lambda t: [16 * sin(t) - 20, 0, 0])}, True)
        return dict(idle=idle, run=run, active=idle, strike=(.6, {"right_arm": {"rotation": smooth([(0, [0, 0, 0]), (.2, [-120, 0, -10]), (.34, [40, 0, 12]), (.6, [0, 0, 0])], .6, 20)}, "body": {"rotation": smooth([(0, [0, 0, 0]), (.2, [-8, 14, 0]), (.34, [14, -14, 0]), (.6, [0, 0, 0])], .6, 16)}}, False))
    if name == "iq_lamassu": return one(12.0, {**rise(12.0, "root", 170, .8), "left_wing": rot(12.0, lambda t: [0, 5 * sin(4 * t), 0], 48), "right_wing": rot(12.0, lambda t: [0, -5 * sin(4 * t), 0], 48), "head": rot(12.0, lambda t: [0, 6 * sin(2 * t), 0], 32)}, "hold")
    if name == "iq_tiamat":
        L = 4.0; w = {"nk%d" % i: rot(L, lambda t, i=i: [4 * sin(t - i * .6), 5 * sin(t - i * .5 + 1), 5 * sin(t - i * .7)], 24) for i in range(5)}
        w.update(head={"rotation": smooth([(0, [0, 0, 0]), (1, [-18, 0, 0]), (1.4, [16, 0, 0]), (2.6, [14, 0, 0]), (4, [0, 0, 0])], L, 32)}, jaw={"rotation": smooth([(0, [4, 0, 0]), (.9, [8, 0, 0]), (1.4, [36, 0, 0]), (2.6, [34, 0, 0]), (3, [4, 0, 0]), (4, [4, 0, 0])], L, 32)}, sea=turn(L)); w.update({s + "_wing": rot(L, lambda t, q=q: [0, q * 9 * sin(2 * t), q * 14 * sin(2 * t)], 24) for s, q in (("left", 1), ("right", -1))}); return one(L, w)
    if name == "iq_ziggurat": return one(20.0, {**rise(20.0, "root", 180, 1.0), "star": {"rotation": {"0.0": [0, 0, 0], "20.0": [0, 1800, 0]}}}, "hold")
    if name == "iq_tablet": return one(3.0, {"slab": {**pos(3.0, lambda t: [0, 2 * sin(t), 0]), **rot(3.0, lambda t: [0, 10 * sin(t), 0])}})
    if name == "fi_kantele": return one(4.0, {"notes": {**turn(4.0), **pos(4.0, lambda t: [0, 5 * sin(2 * t), 0])}, "body": rot(4.0, lambda t: [2 * sin(4 * t), 0, 3 * sin(2 * t)], 32)})
    if name == "fi_note": L = .8; return one(L, {"root": pop(L, [(0, .2), (.35, .9), (.8, 1.15)])}, False)
    if name == "fi_swamp": return one(3.0, {b: {**rot(3.0, lambda t, i=i: [16 * sin(2 * t + i), 0, 16 * sin(t + i * 2)]), **pos(3.0, lambda t, i=i: [0, 5 * sin(t + i * 1.4) - 4, 0])} for i, b in enumerate(many("hand"))})
    if name == "fi_sauna": return one(3.0, {"steam": {**pos(3.0, lambda t: [0, 5 * sin(t), 0]), **rot(3.0, lambda t: [0, 14 * sin(t), 0]), "scale": wave(3.0, 16, lambda t: [1 + .08 * sin(t), 1 + .13 * sin(t + 1), 1 + .08 * sin(t)])}})
    if name == "fi_sampo": return one(2.0, {"lid": turn(2.0)})
    if name == "fi_singer": return one(4.0, {"runes": {**turn(4.0), **pos(4.0, lambda t: [0, 5 * sin(2 * t), 0])}, "head": rot(4.0, lambda t: [-8 + 4 * sin(2 * t), 6 * sin(t), 3 * sin(t)]), "left_arm": rot(4.0, lambda t: [5 * sin(8 * t), 6 * sin(4 * t), 0], 64), "right_arm": rot(4.0, lambda t: [5 * sin(8 * t + 2), -6 * sin(4 * t + 1), 0], 64), "body": rot(4.0, lambda t: [0, 0, 2 * sin(t)])})
    if name == "gh_arms": return one(1.0, {b: {"rotation": wave(1.0, 20, lambda t, i=i: ([18 * sin(t + i * 2.4), 0, 12 * sin(t + i * 2.4)] if b[-1] != "b" else [26 * sin(t + i * 2.4 - .8), 0, 0]))} for i, b in enumerate(sorted(many("limb")))})
    if name == "gh_drum": return one(.6, {"male_stick": rot(.6, lambda t: [16 * sin(t), 0, 0]), "female_stick": rot(.6, lambda t: [-16 * sin(t), 0, 0])})
    if name == "gh_sasabonsam": return one(2.4, {"all": {"position": smooth([(0, [0, 150, 0]), (.5, [0, -6, 0]), (.7, [0, 0, 0]), (2, [0, 0, 0]), (2.4, [0, 160, 0])], 2.4, 28)}, "body": rot(2.4, lambda t: [9 * sin(2 * t), 0, 5 * sin(2 * t)]), "head": {"rotation": smooth([(0, [0, 0, 0]), (.7, [0, 0, 0]), (.9, [24, 0, 0]), (1.2, [0, 0, 0]), (2.4, [0, 0, 0])], 2.4, 24)}, **{s + "_arm": {"rotation": smooth([(0, [0, 0, 0]), (.6, [40, 0, q * 34]), (.8, [-6, 0, -q * 10]), (2.4, [-6, 0, -q * 10])], 2.4, 24)} for s, q in (("left", 1), ("right", -1))}, **{s + "_wing": rot(2.4, lambda t, q=q: [0, q * 10 * sin(4 * t), q * 24 * sin(4 * t)], 32) for s, q in (("left", 1), ("right", -1))}}, "hold")
    if name == "gh_stool": return one(20.0, {"root": {"position": smooth([(0, [0, 420, 0]), (1.6, [0, 0, 0]), (20, [0, 0, 0])], 20.0, 80)}, "seat": pos(20.0, lambda t: [0, 3 + 2 * sin(8 * t), 0], 64), "rays": {"rotation": {"0.0": [0, 0, 0], "20.0": [0, 0, 720]}}}, "hold")
    if name == "gh_box": return one(4.0, {"lid": {"rotation": smooth([(0, [0, 0, 0]), (.5, [4, 0, 0]), (.8, [-118, 0, 0]), (1, [-106, 0, 0]), (4, [-108, 0, 0])], 4.0, 40)}, "tales": {"scale": smooth([(0, [.02] * 3), (.6, [.02] * 3), (1, [1.2] * 3), (1.3, [1] * 3), (3.5, [1.1] * 3), (4, [.02] * 3)], 4.0, 40), "rotation": {"0.0": [0, 0, 0], "4.0": [0, 360, 0]}}}, "hold")
    if name == "gh_python": return one(1.6, {"body": {"scale": wave(1.6, 16, lambda t: [1 + .07 * sin(t), 1, 1 + .07 * sin(t)])}, "head": rot(1.6, lambda t: [8 * sin(t), 14 * sin(t + 1), 0])})
    if name == "gh_hornets": return one(1.6, orbit(1.6, many("bee"), n=20, up=6))
    return one(1.0, {"root": {"rotation": {"0.0": [0, 0, 0]}}})


def look():
    rows = [("de_forge", "active", .48), ("de_piper", "active", .7), ("de_tarnkappe", "active", .45), ("es_tarasca", "active", 1.1), ("es_compas", "active", .8), ("es_cid", "active", .2), ("cn_azure", "active", .5), ("cn_tiger", "active", .8), ("cn_tiger", "run", .2), ("cn_bird", "active", .25), ("cn_cloud", "fly", .5), ("cn_fly", "active", .05), ("ps_lotan", "active", .8), ("ps_lotan", "active", 1.0), ("ps_roots", "active", .3), ("en_hart", "run", .2), ("en_excalibur_stone", "active", .9), ("en_morgan", "active", .5), ("ru_tsar", "active", 1.2), ("ru_tsar", "active", 1.6), ("ru_hut", "run", .27), ("ru_hut", "run", .8), ("ru_bear", "run", .2), ("ru_storm", "active", .3), ("de_whirlpool", "active", 1)]
    im = Image.new("RGB", (5 * 380, 5 * 330))
    for i, (n, a, t) in enumerate(rows): g, tex = load(n); im.paste(B.shot(g["bones"], tex, 50, 30 if n in ("es_compas", "de_whirlpool") else 10, (380, 330), anim=movements(n)[a][1], t=t), (i % 5 * 380, i // 5 * 330))
    im.save(os.path.join(HERE, "previews", "_moves.jpg"))


# what stands on each jutsu's icon: [(model, yaw, pitch, clip or None, time, (x, y, size))], colours
C = (.5, .5); one = lambda n, y=30, p=8, s=.84, a=None, t=0, at=C: (n, y, p, a, t, (*at, s))
ICONS = dict(
    germany_resonance_art_groundnote=([one("de_dragon_blood", 205, 8, .82)], "#2A0608", "#F0642E"), germany_amber_recall=([one("de_amber", 30, 14, .8)], "#3A1A04", "#FFC24A"), germany_harmonic_lattice=([one("de_piper", 24, 6, .9)], "#1E3A1A", "#E8D05A"), germany_phase_inversion=([one("de_tarnkappe", 24, 6, .84)], "#070A1E", "#6A78C8"), germany_clockheart_sequence=([one("de_whirlpool", 20, 40, .96, at=(.5, .72)), one("de_lorelei", 28, 6, .72, at=(.5, .44))], "#062A3A", "#58C8D8"), germany_black_forest_bell_array=([one("de_bell", 30, 8, .84)], "#0E1E14", "#C8B45A"), germany_grand_art_harmonic_foundry=([one("de_forge", 26, 10, .90, "active", .2)], "#2A0A04", "#F0842A"),
    spain_azulejo_art_fault_line=([one("es_tiles", 30, 40, .86)], "#4A2410", "#F0C46A"), spain_azulejo_art_fault_line_2=([one("es_tarasca", 38, 10, .98)], "#3A1206", "#E88A3A"), spain_compas_guard=([one("es_compas", 0, 82, .88)], "#4A0A14", "#F2A07A"), spain_levante_sidewind=([one("es_levante", 14, 6, .92)], "#0A3A4A", "#A8E4E0"), spain_rose_window_refraction=([one("es_rose", 0, 0, .84)], "#1A0E3A", "#8AA0F0"), spain_mirador_prism=([one("es_soul", 26, 6, .52, at=(.27, .47)), one("es_soul", -26, 6, .52, at=(.73, .47)), one("es_soul", 4, 4, .72, at=(.5, .54))], "#04140F", "#3E9A8A"), spain_duende_sequence=([one("es_cid", 46, 6, .96, "active", .2)], "#2A0A14", "#D86A5A"), spain_master_art_twelve_beat_court=([one("es_compas", 0, 60, .9, at=(.5, .66)), one("es_rose", 0, 0, .5, at=(.5, .34))], "#5A200E", "#F6C878"),
    china_qi_burst_palm=([one("cn_staff", 52, 30, .92)], "#3A0A04", "#F2B03A"), china_jade_meridian_needles=([one("cn_hair", 20, 10, .94)], "#0A2E26", "#8ADFBC"), china_eight_direction_step=([one("cn_cloud", 40, 14, .94)], "#1E5AA8", "#BFE8FF"), china_cloud_serpent_coil=([one("cn_stone", 24, 10, .56, at=(.64, .62)), one("cn_fly", 34, 14, .58, at=(.38, .38))], "#1E1A3A", "#C8A0E8"), china_white_tiger_roar=([one("cn_tiger", 34, 8, .94, "active", .8)], "#0E1E36", "#9EC8EE"), china_azure_dragon_descent=([("#head", "cn_azure", 32, 8, .92)], "#04183A", "#58BDF0"), china_four_symbols_formation=([one("cn_tiger", 40, 8, .46, at=(.27, .30)), one("cn_bird", 24, 14, .52, at=(.72, .29)), one("cn_tortoise", 34, 10, .46, at=(.29, .70)), ("#head", "cn_azure", 32, 8, .42, (.72, .70))], "#2A1E0A", "#EAD08A"), china_celestial_dragon_transformation=([("#head", "cn_celestial", 32, 8, .94)], "#4A0A08", "#FFC23A"),
    palestine_olive_leaf_cutting_wind=([one("ps_leaf", 44, 44, .9)], "#0E2E14", "#B4DE7A"), palestine_stone_terrace_formation=([one("ps_arch", 30, 10, .8)], "#3A2A18", "#E8D4AC"), palestine_olive_root_binding=([one("ps_roots", 24, 10, .88)], "#1A1A0A", "#A8B45A"), palestine_desert_mirage=([one("ps_tree", 10, 6, .46, at=(.26, .42)), one("ps_tree", 70, 6, .46, at=(.74, .42)), one("ps_tree", 30, 6, .62, at=(.5, .60))], "#6A3A0E", "#FFE0A0"), palestine_guardian_olive_grove=([one("ps_tree", 30, 8, .88)], "#0E2A1A", "#A8D49A"), palestine_seven_arched_sanctuary=([one("ps_arch", 0, 4, .84)], "#14321E", "#F0E2B0"), palestine_olive_covenant_healing_messengers=([one("ps_anka", 26, 14, .96, "active", .25)], "#0A3A2A", "#C2F0A8"), palestine_grand_seven_arched_sanctuary=([one("ps_lotan", 60, 6, .56, at=(.27, .46)), one("ps_lotan", -30, 6, .56, at=(.73, .46)), one("ps_lotan", 24, 6, .84, at=(.5, .53))], "#04222E", "#3EB8B0"), palestine_supreme_healing_sanctuary=([one("ps_arch", 40, 4, .46, at=(.25, .56)), one("ps_arch", -40, 4, .46, at=(.75, .56)), one("ps_tree", 30, 6, .66, at=(.5, .42)), one("ps_anka", 20, 16, .5, "active", .25, (.5, .76))], "#7A0E18", "#FFE9A8"),
    english_greywind_mist_needles=([one("en_excalibur", 24, 6, .90)], "#0E1E4A", "#A8D0FF"), english_oakguard_counter=([one("en_green_knight", 26, 6, .86)], "#0A2410", "#8ACB5A"), english_white_hart_step=([one("en_hart", 40, 6, .92)], "#0E2A1E", "#CFEADA"), english_avalon_mist_veil=([one("en_mist", 30, 18, .94)], "#2A3E4A", "#D8E8EC"), english_mistwood_longbow_piercing_gale=None, english_crownless_knight_formation=([one("en_round_table", 20, 62, .92)], "#3A0E12", "#E8C46A"), english_ancient_art_avalon_mist_citadel=([one("en_morgan", 20, 4, .88)], "#0E0620", "#8E62D0"),
    russia_rimeglass_shardfall=([one("ru_hut", 32, 8, .88)], "#0E1420", "#7A8E6A"), russia_birch_bark_second_skin=([one("ru_egg", 28, 14, .88)], "#06140E", "#3EB87A"), russia_moroz_needle=([one("ru_needle", 40, 34, .9)], "#0A2A5A", "#BFE8FF"), russia_snow_veil=([one("ru_snow_veil", 20, 30, .94)], "#123A6A", "#D8F0FF"), russia_siberian_storm=([one("ru_storm", 34, 12, .94)], "#0E2A4A", "#9ED0EE"), russia_siberian_beast=([one("ru_bear", 36, 8, .92)], "#0A1E3A", "#8EC4E8"), russia_eternal_winter=([one("ru_frost", 24, 14, .94)], "#16305E", "#C8EAFA"), russia_tsar_moroz=([one("ru_tsar", 22, 6, .88)], "#071A4A", "#6EB4F4"))


ICONS.update(
    egypt_nile_flood=([one("eg_flood", 26, 16, .96)], "#06303A", "#5EC8B8"), egypt_sand_sarcophagus=([one("eg_sarcophagus", 28, 8, .9)], "#3A2408", "#F0C46A"), egypt_sphinx_riddle=([one("eg_sphinx", 34, 10, .92)], "#1A2A5E", "#F0D08A"), egypt_heart_weighing=([one("eg_anubis", 22, 4, .9)], "#120A24", "#C89A3A"), egypt_sun_barque=([one("eg_sunboat", 56, 10, .92)], "#5A1E06", "#FFC24A"), egypt_great_pyramid=([one("eg_pyramid", 32, 12, .94)], "#0E2A5E", "#FFD88A"),
    iran_arash_arrow=([one("ir_arash", 50, 28, .98)], "#0A2A4A", "#7CE8E0"), iran_shoulder_snakes=([one("ir_serpents", 12, 4, .9)], "#1E0608", "#B83A2A"), iran_jamshid_cup=([one("ir_cup", 24, 14, .84)], "#1E0A3A", "#E8B84A"), iran_simurgh_feather=([one("ir_simurgh", 26, 14, .98, "active", .3)], "#4A1206", "#FFC86A"), iran_damavand_chains=([one("ir_damavand", 30, 12, .92)], "#1A1E2E", "#D86A3A"), iran_rostam_seven_labours=([one("ir_rostam", 24, 6, .94)], "#0E3A2A", "#E8C878"),
    mexico_obsidian_blade=([one("mx_macuahuitl", 40, 66, .96)], "#2A0408", "#E0503A"), mexico_nopal=([one("mx_cactus", 20, 8, .9)], "#0E3A3E", "#8AE0C8"), mexico_jaguar_skin=([one("mx_jaguar", 34, 8, .94)], "#0A2A1A", "#E8A83A"), mexico_eagle_and_serpent=([one("mx_eagle", 24, 14, .98, "active", .2)], "#1E5A8E", "#F2E2B0"), mexico_smoking_mirror=([one("mx_mirror", 16, 4, .9)], "#0A0612", "#7A5AA8"), mexico_quetzalcoatl=([one("mx_quetzalcoatl", 20, 26, .98)], "#0A3A5E", "#A8F0D0"), mexico_fifth_sun=([one("mx_sunstone", 0, 0, .96)], "#5A0E06", "#FFB03A"))
ICONS.update(
    greece_twelve_labours=([one("gr_lionskin", 28, 6, .9)], "#1A2E5A", "#E8C060"), greece_icarus_wings=([one("gr_wings", 200, 8, .98)], "#1E6AB8", "#FFE58A"), greece_medusa_gaze=([one("gr_medusa", 18, 4, .92)], "#0A1E14", "#8AE05A"), greece_three_hundred=([one("gr_hoplite", 30, 6, .56, at=(.27, .46)), one("gr_hoplite", 30, 6, .56, at=(.72, .42)), one("gr_hoplite", 30, 6, .74, at=(.5, .58))], "#3A0408", "#E86A4A"), greece_trojan_horse=([one("gr_trojan", 34, 8, .92)], "#2A1206", "#F0943A"), greece_labyrinth=([one("gr_labyrinth", 26, 44, .94)], "#123A6E", "#D8E8FF"), greece_zeus_bolt=([one("gr_zeus", 24, 4, .94)], "#0E1840", "#8AB4F8"),
    korea_goblin_club=([one("kr_club", 24, 10, .94)], "#2A0A2E", "#E87AC8"), korea_goblin_hat=([one("kr_hat", 26, 12, .88)], "#0A2E2A", "#7CF0C0"), korea_ssireum=([one("kr_goblin", 24, 6, .92)], "#3A1E08", "#F2B85A"), korea_haetae=([one("kr_haetae", 34, 8, .92)], "#5A1408", "#FFB04A"), korea_gumiho=([one("kr_gumiho", 24, 8, .96)], "#1A0A2E", "#F87AA0"), korea_turtle_ship=([one("kr_ship", 42, 14, .98)], "#0A2A4E", "#7AC8F0"),
    iraq_enkidu=([one("iq_enkidu", 24, 6, .92)], "#2E2A0A", "#C8D06A"), iraq_law_tablet=([one("iq_tablet", 18, 6, .9)], "#1E0E2A", "#E8A04A"), iraq_lamassu_gate=([one("iq_lamassu", 34, 6, .92)], "#0E2468", "#F0D8A0"), iraq_bull_of_heaven=([one("iq_bull", 34, 8, .92)], "#5A1A06", "#FFC85A"), iraq_tiamat=([one("iq_tiamat", 24, 8, .96)], "#041E2E", "#B87AE8"), iraq_ziggurat=([one("iq_ziggurat", 30, 20, .98)], "#4A2A0E", "#8AC8FF"),
    finland_kantele=([one("fi_kantele", 26, 30, .96)], "#0A2A5A", "#A8E0FF"), finland_swamp_song=([one("fi_swamp", 28, 32, .94)], "#0E1A10", "#8EB05A"), finland_sauna=([one("fi_sauna", 30, 10, .92)], "#4A1808", "#FFC890"), finland_sampo=([one("fi_sampo", 26, 10, .9)], "#1A1240", "#F0B84A"), finland_fire_fox=([one("fi_firefox", 50, 8, .98)], "#06122E", "#3AE8A8"), finland_vainamoinen=([one("fi_singer", 22, 6, .94)], "#12305E", "#E8F4FF"),
    ghana_anansi_web=([one("gh_web", 24, 50, .94)], "#2A0A1E", "#E8B83A"), ghana_eight_limbs=([one("gh_arms", 24, 8, .96)], "#4A2A06", "#FFD85A"), ghana_talking_drum=([one("gh_drum", 24, 10, .9)], "#0E3A1E", "#F0C84A"), ghana_sasabonsam=([one("gh_sasabonsam", 24, 4, .96)], "#0A1E10", "#E8603A"), ghana_golden_stool=([one("gh_stool", 16, 8, .96)], "#5A0E14", "#FFD85A"), ghana_box_of_stories=([one("gh_box", 26, 14, .92)], "#1A0A2E", "#FFC23A"))


def _greece(x, y): s = np.floor((y + .97) / 1.94 * 9) % 2 == 0; c = (x < -.05) & (y < .11); k = c & ((np.abs(x + .52) < .11) | (np.abs(y + .43) < .11)); return [("#F6F6F2", ~s), ("#1E5AB0", s | c), ("#F6F6F2", k)]
def _korea(x, y): r = np.hypot(x, y); up = (y < 0) & (np.hypot(x - .31, y) > .31) | (np.hypot(x + .31, y) < .31); a = np.degrees(np.arctan2(y, x)); return [("#F6F4EC", r < 9), ("#1E4AA0", r < .62), ("#D02A36", (r < .62) & up), ("#1A1A1E", (r > .70) & (r < .86) & (np.floor(r / .055) % 2 == 0) & (np.abs(np.abs(np.abs(a) - 90) - 45) < 13))]
def _finland(x, y): return [("#F6F8FA", x < 9), ("#1E4E9E", (np.abs(x + .28) < .19) | (np.abs(y) < .19))]


CLANS = dict(greece=("gr_hoplite", 34, 6, .92, None, _greece), korea=("kr_haetae", 32, 6, .82, None, _korea), iraq=("iq_lamassu", 32, 6, .86, None, ("#CE1126", "#F4F0E4", "#16161A")), finland=("fi_sampo", 26, 10, .8, None, _finland), ghana=("gh_stool", 14, 6, .9, None, ("#CE1126", "#FCD116", "#0A6B3F")), egypt=("eg_anubis", 22, 4, .84, None, ("#C8102E", "#F4F0E4", "#16161A")), iran=("ir_simurgh", 26, 14, .96, "active", ("#1E9A50", "#F4F0E4", "#D8282E")), mexico=("mx_eagle", 24, 14, .96, "active", ("#0A6A48", "#F4F0E4", "#CE1126")))


def crests():
    """The clans' scroll pictures: their emblem over their people's colours."""
    n = 512; y, x = np.mgrid[0:n, 0:n] / n * 2 - 1; r = np.hypot(x, y)
    for clan, (m, yaw, pitch, s, a, flag) in CLANS.items():
        if len(sys.argv) > 2 and clan not in sys.argv[2:]: continue
        k = (x if clan == "mexico" else y); col = np.zeros((n, n, 3))
        for c, w in (flag(x, y) if callable(flag) else ((flag[0], k < -1 / 3), (flag[1], np.abs(k) <= 1 / 3), (flag[2], k > 1 / 3))): col = np.where(w[..., None], B.rgb(c), col)
        col = col * (1.08 - .3 * r)[..., None]; col[(r > .90) & (r < .97)] = B.rgb("#E0B040"); im = Image.fromarray(np.dstack([col, np.where(r < .97, 255, 0)]).clip(0, 255).astype(np.uint8), "RGBA")
        g, tex = load(m); lay = cut(g["bones"], tex, yaw, pitch, anim=movements(m)[a][1] if a else None, t=.25); lay = lay.crop(lay.getbbox()); q = s * n / max(lay.size); lay = lay.resize((int(lay.width * q), int(lay.height * q)), Image.LANCZOS); im.alpha_composite(lay, ((n - lay.width) // 2, (n - lay.height) // 2)); im.resize((256, 256), Image.LANCZOS).save(os.path.join(RES, "textures/item/clan", clan + "_clan.png"), optimize=True)


def icons():
    for key, spec in ICONS.items():
        if len(sys.argv) > 2 and not key.startswith(tuple(sys.argv[2:])): continue
        if spec is None: continue
        layers = []
        for q in spec[0]:
            if q[0] == "#head":
                g, tex = load(q[1]); keep = {"head", "jaw", "left_whisker", "right_whisker"}; bones = [dict(b, cubes=b["cubes"] if b["name"] in keep else []) for b in g["bones"]]; layers.append((cut(bones, tex, q[2], q[3]), (*(q[5] if len(q) > 5 else C), q[4]))); continue
            n, y, p, a, t, box = q; g, tex = load(n); layers.append((cut(g["bones"], tex, y, p, anim=movements(n)[a][1] if a else None, t=t), box))
        icon(os.path.join(RES, "textures/item/heritage_jutsu", key + ".png"), layers, spec[1:])
        folder = os.path.join(RES, "models/item")
        for s in ("", "_jutsu"):                                                             # some keys drew an old picture elsewhere
            f = os.path.join(folder, key + s + ".json")
            if s or os.path.exists(f): json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "naruto_shinobi_nations:item/heritage_jutsu/" + key}}, open(f, "w"), indent=2)
    crests(); print("icons", len(ICONS))


def install():
    for n in ALL:
        if len(sys.argv) > 1 and not n.startswith(tuple(sys.argv[1:])): continue
        g = "nation_" + n; geo, tex = load(n); lo, hi = B.bounds(geo["bones"]); wide = float(np.abs([lo, hi]).max()) / 8 + 2; geo["description"].update(identifier="geometry." + g, visible_bounds_width=round(wide), visible_bounds_height=round(wide), visible_bounds_offset=[0, round(float(hi[1]) / 32, 1), 0])
        json.dump({"format_version": "1.12.0", "minecraft:geometry": [geo]}, open(os.path.join(RES, "geo/entity", g + ".geo.json"), "w"), separators=(",", ":")); tex.save(os.path.join(RES, "textures/entity", g + ".png"), optimize=True)
        json.dump({"format_version": "1.8.0", "animations": {"animation.%s.%s" % (g, a): {"loop": "hold_on_last_frame" if loop == "hold" else loop, "animation_length": L, "bones": bones} for a, (L, bones, loop) in movements(n).items()}}, open(os.path.join(RES, "animations/entity", g + ".animation.json"), "w"), separators=(",", ":"))
    print("installed")


if __name__ == "__main__":
    if "--look" in sys.argv: look()
    elif "--icons" in sys.argv: icons()
    else: install()
