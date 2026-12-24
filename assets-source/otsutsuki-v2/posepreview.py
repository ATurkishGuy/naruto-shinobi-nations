"""Kinshiki form posed by a kinshiki_combo clip, previewed offline (bone rotations as GeckoLib/Blockbench apply them).
python posepreview.py <clip-substring> [out.png]  -> one row per clip: frames over time, front three-quarter view."""
import json, math, sys, glob
import numpy as np
from PIL import Image
from preview_geo import rotm, faces
import zpreview

ROOT = "../../src/main/resources/assets/naruto_shinobi_nations/"
MAP = {"root": "root", "body": "body", "arm_right": "right_arm", "arm_left": "left_arm", "leg_right": "right_leg",
       "leg_left": "left_leg", "elbow_right": "right_forearm", "elbow_left": "left_forearm", "knee_right": "right_shin",
       "knee_left": "left_shin"}

def keys(ch):
    if ch is None: return []
    if isinstance(ch, list): return [(0.0, ch)]
    out = []
    for t, v in ch.items():
        if isinstance(v, dict): v = v.get("post", v.get("vector"))
        if isinstance(v, dict): v = v.get("vector")
        out.append((float(t), [float(x) for x in v]))
    return sorted(out)

def sample(ch, t):
    k = keys(ch)
    if not k: return [0, 0, 0]
    if t <= k[0][0]: return k[0][1]
    for (t0, a), (t1, b) in zip(k, k[1:]):
        if t <= t1:
            f = (t - t0) / (t1 - t0); return [x + (y - x) * f for x, y in zip(a, b)]
    return k[-1][1]

def posed(geo, clip, t):
    bones = {b["name"]: b for b in geo["bones"]}
    rot = {MAP[n]: sample(c.get("rotation"), t) for n, c in clip["bones"].items() if n in MAP}
    pos = {MAP[n]: sample(c.get("position"), t) for n, c in clip["bones"].items() if n in MAP}
    # elbows/knees: the clip keeps a fold amount in x; the Java side turns it into the forearm/shin rotation
    for n in ("right_forearm", "left_forearm"):
        if n in rot: rot[n] = [-rot[n][0], 0, 0]
    for n in ("right_shin", "left_shin"):
        if n in rot: rot[n] = [rot[n][0], 0, 0]
    world = {}
    def W(name):
        if name in world: return world[name]
        b = bones[name]; p = np.array(b.get("pivot", [0, 0, 0]), float)
        M = np.eye(4)
        r = rot.get(name)
        if r: R = np.eye(4); R[:3, :3] = rotm(*r); T1 = np.eye(4); T1[:3, 3] = p; T2 = np.eye(4); T2[:3, 3] = -p; M = T1 @ R @ T2
        if name in pos: P = np.eye(4); P[:3, 3] = pos[name]; M = P @ M
        if b.get("parent"): M = W(b["parent"]) @ M
        world[name] = M; return M
    out = json.loads(json.dumps(geo))
    for b in out["bones"]:
        M = W(b["name"]); b["_M"] = M
    return out, world

def render_posed(geo, tex, clip, t, yaw, scale, size):
    g, world = posed(geo, clip, t)
    allf = []
    for b in geo["bones"]:
        M = world[b["name"]]
        for pts, uv, f in faces({"bones": [b]}):
            q = np.c_[pts, np.ones(len(pts))] @ M.T
            allf.append((q[:, :3], uv, f))
    orig = zpreview.faces
    zpreview.faces = lambda _g: allf
    try: return zpreview.render(geo, tex, yaw, scale, size)
    finally: zpreview.faces = orig

if __name__ == "__main__":
    geo = json.load(open(ROOT + "geo/entity/kinshiki_form.geo.json"))["minecraft:geometry"][0]
    tex = Image.open(ROOT + "textures/entity/kinshiki_form.png")
    anims = json.load(open(glob.glob(ROOT + "animations/**/kinshiki_combo.animation.json", recursive=True)[0]))["animations"]
    names = [n for n in anims if sys.argv[1] in n]
    yaw = float(sys.argv[3]) if len(sys.argv) > 3 else 35
    N, scale, size = 6, 4, (190, 290)
    sheet = Image.new("RGB", (size[0] * N, size[1] * len(names)))
    for r, n in enumerate(names):
        L = anims[n].get("animation_length", 0.6)
        for i in range(N):
            sheet.paste(render_posed(geo, tex, anims[n], L * i / (N - 1), yaw, scale, size), (i * size[0], r * size[1]))
    sheet.save(sys.argv[2] if len(sys.argv) > 2 else "pose.png"); print(names)
