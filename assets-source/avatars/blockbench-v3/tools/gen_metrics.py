"""Regenerate avatar_data/metrics.json (server punch origin/reach) from the exported geo files.
Values are in blocks: model units / 128 * entity height (SusanooEntity/WoodHumanEntity dimensions)."""
import json, math, os, sys
R = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "../../../../src/main/resources/assets/naruto_shinobi_nations")
HEIGHT = {"susanoo_2": 7.5, "susanoo_3": 9.5, "susanoo_4": 11.0, "susanoo_5": 13.0, "susanoo_6": 29.0, "wood_human": 29.0}
out = {}
for name, h in HEIGHT.items():
    bones = {b["name"]: b for b in json.load(open(f"{R}/geo/avatars/{name}.geo.json"))["minecraft:geometry"][0]["bones"]}
    sh = bones["arm_left"]["pivot"]
    c = bones["hand_left"]["cubes"][0]
    fist = [c["origin"][i] + c["size"][i] / 2 for i in range(3)]
    k = h / 128
    out[name] = {"shoulderHeight": sh[1] * k, "shoulderWidth": abs(sh[0]) * k, "armLength": math.dist(sh, fist) * k}
json.dump(out, open(f"{R}/avatar_data/metrics.json", "w"), indent=2)
print(json.dumps(out, indent=1))
