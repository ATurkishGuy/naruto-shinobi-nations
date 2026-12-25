"""Puts the Turk clan's models into the game: python turk_game.py   (geometry, textures, movements, icons), --look draws the movements only."""
import json, math, os, sys
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, os.path.join(HERE, "..", "beasts"))
import beastkit as B, bijuu_anim as A  # noqa: E402
RES = os.path.join(HERE, "../../src/main/resources/assets/naruto_shinobi_nations/")
GAME = dict(tulpar="tulpar", bozkurt="turk_kurt", asena="turk_asena", ok="turk_ok", nazar="turk_nazar", nazar_catlak="turk_nazar_catlak", tug="turk_tug", demir_dag="turk_demir_dag", demir_dag_erimis="turk_demir_dag_erimis")
wave, smooth = A.wave, A.smooth


def load(n):
    return json.load(open(os.path.join(HERE, "models", n + ".geo.json")))["minecraft:geometry"][0], Image.open(os.path.join(HERE, "models", n + ".png"))


def tail(L, amp, lift, cyc=1):
    return {"tl%d" % i: {"rotation": wave(L, 12, lambda t, i=i: [lift / 3 + .5 * amp * math.sin(cyc * t - i * .9), amp * (1 + .5 * i) * math.sin(cyc * t - i * .9 + 1), 0])} for i in range(3)}


def wings(L, f):
    """f(t, s) -> (root turn, tip turn) for the left (s = 1) or right wing."""
    out = {}
    for s, n in ((1, "left"), (-1, "right")):
        for k, b in enumerate(("_wing", "_wing_tip")): out[n + b] = {"rotation": wave(L, 12, lambda t, k=k, s=s: (np.array(f(t)[k]) * [1, s, s]).tolist())}
    return out


def beast(name, src, stand):
    names = [b["name"] for b in load(name)[0]["bones"]]; c = A.clips(src, names); g = GAME[name]; out = {}
    def put(to, frm, **more): k = c["animation.bijuu." + frm]; out["animation.%s.%s" % (g, to)] = dict(k, bones={**k["bones"], **more})
    fold = lambda t: ((0, -58 + 1.5 * math.sin(t), -26), (0, -34, -14)); W = "left_wing" in names and name == "tulpar"
    put("idle", "idle", **tail(2.4, 5, stand), **(wings(2.4, fold) if W else {}))
    put("run", "run", **tail(c["animation.bijuu.run"]["animation_length"], 7, -34), **(wings(.56, fold) if W else {}))
    if W:                                                                                                    # flying: legs gathered, the wings beat, the tips a moment later
        L = 1.1; fly = {"root": {"position": wave(L, 12, lambda t: [0, -5 * math.sin(t - .6), 0])}, "body": {"rotation": wave(L, 12, lambda t: [2 * math.cos(t), 0, 0])}, "neck": {"rotation": wave(L, 12, lambda t: [8 - 3 * math.cos(t), 0, 0])}, "head": {"rotation": wave(L, 12, lambda t: [-4 + 2 * math.cos(t), 0, 0])}}
        for s, p in (("left", 0), ("right", 1.4)):
            for q, u, l in (("front", -46, 82), ("rear", 34, 34)): fly["%s_%s_leg" % (s, q)] = {"rotation": wave(L, 12, lambda t, u=u, p=p: [u + 7 * math.sin(t + p), 0, 0])}; fly["%s_%s_low" % (s, q)] = {"rotation": wave(L, 12, lambda t, l=l, p=p: [l + 8 * math.sin(t + p + .8), 0, 0])}
        out["animation.%s.fly" % g] = {"loop": True, "animation_length": L, "bones": {**fly, **tail(L, 6, -40), **wings(L, lambda t: ((0, 0, 6 + 34 * math.sin(t)), (0, 0, 4 + 26 * math.sin(t - .9))))}}
    else:
        put("bite", "attack_bite", **tail(.66, 5, -10)); out["animation.%s.active" % g] = out["animation.%s.run" % g]
    return out


def movements(name):
    g = GAME[name]; key = "animation.%s.active" % g
    if name == "tulpar": return beast(name, "kokuo", 6)
    if name in ("bozkurt", "asena"): return beast(name, "matatabi", 4)
    one = lambda L, bones, loop=True: {key: {"loop": loop, "animation_length": L, "bones": bones}}
    if name == "ok": return one(.5, {"arrow": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 0, 360]}}})
    if name == "nazar": return one(4.0, {"bead": {"rotation": wave(4, 24, lambda t: [0, math.degrees(t), 5 * math.sin(2 * t)]), "position": wave(4, 24, lambda t: [0, 4 * math.sin(2 * t), 0])}, "root": {"scale": {"0.0": [1, 1, 1]}}})
    if name == "nazar_catlak": return one(.7, {"bead": {"rotation": smooth([(0, [0, 0, 0]), (.08, [0, 14, 16]), (.18, [0, -12, -12]), (.3, [0, 6, 6]), (.7, [20, 0, 0])], .7), "position": smooth([(0, [0, 0, 0]), (.3, [0, 3, 0]), (.7, [0, -26, 0])], .7), "scale": smooth([(0, [1.25, 1.25, 1.25]), (.4, [1, 1, 1]), (.7, [.05, .05, .05])], .7)}}, False)
    if name == "tug": return one(3.0, {**{"hair%d" % i: {"rotation": wave(3, 16, lambda t, i=i: [5 * math.sin(2 * t - i * .8), 0, 6 * math.sin(t - i * .7)])} for i in range(3)}, "pole": {"rotation": wave(3, 16, lambda t: [.8 * math.sin(t), 0, 1.2 * math.cos(t)])}})
    rocks = [b["name"] for b in load(name)[0]["bones"] if b["name"].startswith("rock")]; bones = {}
    piv = {b["name"]: b["pivot"] for b in load(name)[0]["bones"]}
    for i, b in enumerate(rocks):
        ring = int(b[4]); d = .10 * (2 - ring) + .02 * (i * 7 % 9); x, _, z = piv[b]; r = math.hypot(x, z)
        if name == "demir_dag": bones[b] = {"position": smooth([(0, [0, -170, 0]), (d, [0, -170, 0]), (d + .42, [0, 7, 0]), (d + .55, [0, 0, 0]), (1.0, [0, 0, 0])], 1.0, 20)}
        else: bones[b] = {"position": smooth([(0, [0, 0, 0]), (1.45, [0, -4, 0]), (1.55, [0, 3, 0]), (1.95, [x / r * 70, 34 - 14 * ring, z / r * 70]), (2.2, [x / r * 105, -60, z / r * 105])], 2.2, 26), "rotation": smooth([(0, [0, 0, 0]), (1.5, [0, 0, 0]), (2.2, [70 * z / r, 0, -70 * x / r])], 2.2, 26), "scale": smooth([(0, [1, 1, 1]), (1.55, [1.04, 1.02, 1.04]), (2.2, [.35, .35, .35])], 2.2, 26)}
    return {key: {"loop": "hold_on_last_frame", "animation_length": 1.0 if name == "demir_dag" else 2.2, "bones": bones}}


def cut(bones, tex, yaw, pitch, frame=None, anim=None, t=0, n=512):
    """A picture without a background: drawn on black and on white, what differs is empty."""
    a, b = (np.asarray(B.shot(bones, tex, yaw, pitch, (n, n), bg=(q,) * 3, frame=frame, anim=anim, t=t), float) for q in (0, 255)); empty = (b - a).mean(2) > 128
    im = Image.fromarray(np.dstack([np.minimum(255, a * 1.18), np.where(empty, 0, 255)]).astype(np.uint8), "RGBA"); return im


def icon(out, layers, back):
    """256 px: a glowing roundel in the jutsu's colours with the model over it."""
    n = 512; y, x = np.mgrid[0:n, 0:n] / n * 2 - 1; r = np.hypot(x, y); c0, c1 = (np.array(B.rgb(h)) for h in back); k = np.clip(1.05 - r + .06 * np.sin(np.arctan2(y, x) * 9), 0, 1)[..., None]
    col = c0 + (c1 - c0) * k ** .8; edge = (r > .90) & (r < .97); col[edge] = B.rgb("#E0B040"); col[(r >= .97)] = 0; im = Image.fromarray(np.dstack([col, np.where(r < .97, 255, 0)]).clip(0, 255).astype(np.uint8), "RGBA")
    for lay, box in layers:
        w = int(box[2] * n); lay = lay.crop(lay.getbbox()); s = w / max(lay.size); lay = lay.resize((max(1, int(lay.width * s)), max(1, int(lay.height * s))), Image.LANCZOS); im.alpha_composite(lay, (max(0, int(box[0] * n - lay.width / 2)), max(0, int(box[1] * n - lay.height / 2))))
    im.resize((256, 256), Image.LANCZOS).save(out, optimize=True)


def icons():
    m = {n: load(n) for n in GAME}; b = lambda n: (m[n][0]["bones"], m[n][1]); P = lambda s: os.path.join(RES, "textures/item/heritage_jutsu", s + ".png")
    fly, run = movements("tulpar")["animation.tulpar.fly"]["bones"], movements("bozkurt")["animation.turk_kurt.run"]["bones"]
    C = (.5, .5)
    icon(P("turk_steppe_wind_fang"), [(cut(*b("ok"), 118, 34), (*C, 1.02))], ("#082C3A", "#2FA9B8"))
    icon(P("turk_nazar_seal"), [(cut(*b("nazar"), 14, 4), (.5, .49, .86))], ("#1A2C5A", "#A9D8F5"))
    icon(P("turk_tulpar_step"), [(cut(*b("tulpar"), 42, 6, anim=fly, t=.3), (.5, .47, 1.0))], ("#1E4E86", "#BFE6FF"))
    w = cut(*b("bozkurt"), 60, 6, anim=run, t=.2); icon(P("turk_spirit_wolves_hunting_pack"), [(w, (.32, .34, .52)), (w.transpose(Image.FLIP_LEFT_RIGHT), (.68, .34, .52)), (cut(*b("bozkurt"), 8, 4), (.5, .62, .66))], ("#0A1E2C", "#3DB4D2"))
    icon(P("turk_ergenekon_ironbreaking_charge"), [(cut(*b("demir_dag_erimis"), 20, 12), (.5, .5, .98)), (cut(*b("bozkurt"), 14, 4), (.5, .66, .56))], ("#2A0A06", "#F0842A"))
    t = cut(*b("tug"), 20, 6); icon(P("turk_heaven_thunder_standard"), [(t, (.27, .55, .70)), (t, (.73, .55, .70)), (t, (.5, .5, .92))], ("#10183A", "#6E8CF0"))
    B2 = [dict(q, cubes=q["cubes"] if q["name"] in ("head", "jaw") else []) for q in m["asena"][0]["bones"]]; icon(P("turk_asena_celestial_wolf"), [(cut(B2, m["asena"][1], 26, 6), (.5, .5, .84))], ("#0B1238", "#5FA8F0"))


def look_():
    rows = [("tulpar", "idle", 0), ("tulpar", "run", .1), ("tulpar", "run", .35), ("tulpar", "fly", .1), ("tulpar", "fly", .4), ("tulpar", "fly", .8), ("bozkurt", "run", .1), ("bozkurt", "run", .35), ("bozkurt", "bite", .35), ("demir_dag", "active", .4), ("demir_dag_erimis", "active", 1.75), ("nazar_catlak", "active", .1)]
    im = Image.new("RGB", (4 * 460, 3 * 400))
    for i, (n, a, t) in enumerate(rows): g, tex = load(n); im.paste(B.shot(g["bones"], tex, 55, 10, (460, 400), anim=movements(n)["animation.%s.%s" % (GAME[n], a)]["bones"], t=t), (i % 4 * 460, i // 4 * 400))
    im.save(os.path.join(HERE, "previews", "_moves.jpg"))


if __name__ == "__main__":
    if "--look" in sys.argv: look_(); sys.exit()
    if "--icons" in sys.argv: icons(); sys.exit()
    for n, g in GAME.items():
        geo, tex = load(n); lo, hi = B.bounds(geo["bones"]); geo["description"].update(identifier="geometry." + g, visible_bounds_width=20, visible_bounds_height=16, visible_bounds_offset=[0, 5, 0])
        json.dump({"format_version": "1.12.0", "minecraft:geometry": [geo]}, open(os.path.join(RES, "geo/entity", g + ".geo.json"), "w"), separators=(",", ":")); tex.save(os.path.join(RES, "textures/entity", g + ".png"), optimize=True)
        json.dump({"format_version": "1.8.0", "animations": movements(n)}, open(os.path.join(RES, "animations/entity", g + ".animation.json"), "w"), separators=(",", ":"))
    icons(); print("installed", len(GAME))
