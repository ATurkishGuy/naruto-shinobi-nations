"""The installed tailed beasts (geometry, picture, animations) as Blockbench projects: blockbench/<beast>.bbmodel. python to_bbmodel.py"""
import base64, json, os, uuid
HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "naruto_shinobi_nations")
NAMES = "shukaku matatabi isobu son_goku kokuo saiken chomei gyuki kurama juubi".split()
FACES = "north east south west up down".split()


def uid(*k): return str(uuid.uuid5(uuid.NAMESPACE_URL, "/".join(map(str, k))))
def spot(p): return [-p[0], p[1], p[2]]            # Blockbench shows bedrock files with x turned round
def turn(r): return [-r[0], -r[1], r[2]]


def frames(name, anim, bone, channel, track):
    if not isinstance(track, dict): track = {"0.0": track}
    out = []
    for i, (t, v) in enumerate(track.items()):
        mode = v.get("lerp_mode", "linear") if isinstance(v, dict) else "linear"
        if isinstance(v, dict): v = v.get("post", v.get("vector", v.get("pre")))
        if isinstance(v, dict): v = v["vector"]
        if not isinstance(v, list): v = [v] * 3
        out.append(dict(channel=channel, data_points=[dict(zip("xyz", map(str, v)))], uuid=uid(name, anim, bone, channel, i), time=float(t), color=-1, uniform=False, interpolation=mode))
    return out


def convert(name, folder="bijuu", home=None, png=None):
    geo = json.load(open(os.path.join(RES, "geo", folder, name + ".geo.json"), encoding="utf8"))["minecraft:geometry"][0]
    d, bones = geo["description"], geo["bones"]
    elements, groups, roots = [], {}, []
    for b in bones:
        g = groups[b["name"]] = dict(name=b["name"], origin=spot(b.get("pivot", [0, 0, 0])), rotation=turn(b.get("rotation", [0, 0, 0])), uuid=uid(name, b["name"]), export=True, isOpen=False, visibility=True, autouv=0, children=[])
        for i, c in enumerate(b.get("cubes", [])):
            o, s = c["origin"], c["size"]; lo = [-(o[0] + s[0]), o[1], o[2]]; faces = {}
            assert isinstance(c["uv"], dict), "box uv"
            for f in FACES:
                q = c["uv"].get(f)
                if q is None: faces[f] = dict(uv=[0, 0, 0, 0], texture=None); continue
                (u, v), (w, h) = q["uv"], q["uv_size"]
                faces[f] = dict(uv=[u + w, v + h, u, v] if f in ("up", "down") else [u, v, u + w, v + h], texture=0)
            e = dict(name=b["name"], box_uv=False, rescale=False, locked=False, autouv=0, color=i % 8, type="cube", uuid=uid(name, b["name"], i), origin=spot(c.get("pivot", [0, 0, 0])), rotation=turn(c.get("rotation", [0, 0, 0])), faces=faces)
            e["from"], e["to"] = lo, [lo[k] + s[k] for k in range(3)]
            if c.get("inflate"): e["inflate"] = c["inflate"]
            elements.append(e); g["children"].append(e["uuid"])
    for b in bones: (groups[b["parent"]]["children"] if b.get("parent") else roots).append(groups[b["name"]])
    anims = []
    for a, x in json.load(open(os.path.join(RES, "animations", folder, name + ".animation.json"), encoding="utf8"))["animations"].items():
        loop = x.get("loop", False)
        anims.append(dict(uuid=uid(name, a), name=a, loop="loop" if loop is True else "hold" if loop == "hold_on_last_frame" else "once", override=False, length=x.get("animation_length", 1), snapping=24, selected=False, animators={
            groups[b]["uuid"]: dict(name=b, type="bone", keyframes=[k for ch, tr in t.items() if ch in ("rotation", "position", "scale") for k in frames(name, a, b, ch, tr)]) for b, t in x.get("bones", {}).items() if b in groups}))
    png = png or open(os.path.join(RES, "textures", "entity", folder, name + ".png"), "rb").read(); W, H = d["texture_width"], d["texture_height"]
    pw, ph = int.from_bytes(png[16:20], "big"), int.from_bytes(png[20:24], "big")
    tex = dict(name=name + ".png", id="0", folder="", namespace="", width=pw, height=ph, uv_width=W, uv_height=H, particle=False, visible=True, mode="bitmap", saved=False, uuid=uid(name, "png"), source="data:image/png;base64," + base64.b64encode(png).decode())
    out = dict(meta=dict(format_version="4.10", model_format="bedrock", box_uv=False), name=name, model_identifier=name, visible_box=[8, 8, 2], variable_placeholders="", timeline_setups=[], unhandled_root_fields={},
               resolution=dict(width=W, height=H), elements=elements, outliner=roots, textures=[tex], animations=anims)
    json.dump(out, open(os.path.join(home or os.path.join(HERE, "blockbench"), name + ".bbmodel"), "w", encoding="utf8"), separators=(",", ":"))
    print(name, len(elements), "cubes", len(bones), "bones", len(anims), "animations")


if __name__ == "__main__":
    for n in NAMES: convert(n)
