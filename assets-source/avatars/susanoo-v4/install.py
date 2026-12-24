"""Builds the six stages into the mod: geometry, uncoloured picture, clips, measures for the server; and blockbench/susanoo_N.bbmodel."""
import io, json, sys
from look import *
from moves import clips, GRIPS
import to_bbmodel
HEIGHT = {1: 4, 2: 8, 3: 10.5, 4: 12.5, 5: 20, 6: 84}          # blocks; SusanooEntity.HEIGHT says the same
only = [int(a) for a in sys.argv[1:]] or range(1, 7); R = beastkit.RES; path = os.path.join(R, "avatar_data", "metrics.json"); M = json.load(open(path))
os.makedirs(os.path.join(HERE, "blockbench"), exist_ok=True)
for st in only:
    m = build(st); bones, tex = finish(m, st, {3: 1.95, 4: 1.85}.get(st, 2.6 if st > 4 else 2.2)); n = "susanoo_%d" % st
    for b in bones:
        for c in b["cubes"]: c["uv"] = {{"east": "west", "west": "east"}.get(f, f): u for f, u in c["uv"].items()}   # the game mirrors x: its east is our west (seen where one of the two is left out as buried)
        if not b["cubes"]: del b["cubes"]
    beastkit.write(bones, tex, "geo/avatars/%s.geo.json" % n, "textures/entity/avatars/%s.png" % n, (64, 64))
    for g in GRIPS[:1] if st < 3 else GRIPS: json.dump({"format_version": "1.8.0", "animations": clips(st, g)}, open(os.path.join(R, "animations", "avatars", n + ("" if g == "item" else "_" + g) + ".animation.json"), "w"), separators=(",", ":"))   # SusanooLook.Grip
    s = HEIGHT[st] / 128; at = lambda p: [round(p[0] * m.k, 3), round((p[1] - m.y0) * m.k, 3), round(p[2] * m.k, 3)]
    M[n] = {"shoulderHeight": (SHO - m.y0) * m.k * s, "shoulderWidth": SX * m.k * s, "armLength": (L1 + L2) * m.k * s, "blades": {} if st < 3 else {w: {"grip": at((SX, 50, -8)), "tip": at((SX, 50 + RISE.get(w, 0), -l))} for w, l in LONG.items()}}
    b = io.BytesIO(); colour(tex, "madara").save(b, "PNG"); to_bbmodel.convert(n, "avatars", os.path.join(HERE, "blockbench"), b.getvalue()); print(n, tex.size, m.rows, "D", m.D)
json.dump(M, open(path, "w"), indent=2)
