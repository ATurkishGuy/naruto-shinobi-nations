"""Builds a beast in the open Blockbench through its MCP plugin (Tools > Start MCP Server): bones, cubes, face UVs, texture.
python bb_push.py <name>   reads blockbench/<name>.geo.json and .png. The plugin cannot hang a bone under "root": there "body" stands on top, the game file has it right."""
import json, os, re, sys, time, urllib.error, urllib.request
HERE = os.path.dirname(os.path.abspath(__file__))
TOKEN = re.search(r"Bearer ([\w-]+)", open(os.path.join(HERE, "../avatars/blockbench-v3/tools/bb_mcp.mjs"), encoding="utf8").read())[1]


def call(tool, **args):
    r = urllib.request.Request("http://127.0.0.1:39741/mcp", json.dumps({"jsonrpc": "2.0", "id": 1, "method": "tools/call", "params": {"name": tool, "arguments": args}}).encode(),
                               {"Authorization": "Bearer " + TOKEN, "Content-Type": "application/json", "Accept": "application/json, text/event-stream"})
    for k in range(40):
        try: j = json.loads(urllib.request.urlopen(r, timeout=300).read()); break
        except urllib.error.URLError as e:                                                 # Windows now and then refuses a new socket: nothing was sent yet
            if k == 39 or not isinstance(e.reason, (PermissionError, ConnectionRefusedError)): raise
            time.sleep(.5)
    o = json.loads(j["result"]["content"][0]["text"]) if "result" in j else j
    if not o.get("ok"): raise SystemExit("%s: %s" % (tool, json.dumps(o)[:900]))
    return o


def push(name, bones, w, h, k=1):
    if k != 1: bones = [dict(b, pivot=[v * k for v in b["pivot"]], cubes=[{q: [t * k for t in v] if q in ("origin", "size", "pivot") else v for q, v in c.items()} for c in b["cubes"]]) for b in bones]
    call("create_project", format="geckolib_model", name=name, texture_width=w, texture_height=h)
    X = lambda p: [-p[0] + 0., p[1], p[2]]; groups, cubes, uv = [], [], []
    for b in bones:
        g = {"name": b["name"], "origin": X(b["pivot"])}
        if b.get("parent"): g["parent"] = b["parent"]
        groups.append(g)
        for i, c in enumerate(b["cubes"]):
            o, s, n = c["origin"], c["size"], "%s_c%d" % (b["name"], i)
            q = {"name": n, "parent": b["name"], "from": [round(-(o[0] + s[0]), 3), o[1], o[2]], "to": [round(-o[0], 3), round(o[1] + s[1], 3), round(o[2] + s[2], 3)]}
            if "rotation" in c: q["origin"] = X(c["pivot"]); q["rotation"] = [-c["rotation"][0], -c["rotation"][1], c["rotation"][2]]
            cubes.append(q)
            for f in ("north", "south", "east", "west", "up", "down"):
                e = c["uv"].get(f)
                if not e: uv.append({"cube": n, "face": f, "uv": [0, 0, 0, 0]}); continue
                (u, v), (a, d) = e["uv"], e["uv_size"]; u, v, a, d = round(u), round(v), round(a + .04), round(d + .04); r = [u, v, u + a, v + d]; uv.append({"cube": n, "face": f, "uv": [round(t, 3) for t in (r[2:] + r[:2] if f in ("up", "down") else r)]})
    call("apply_geometry_batch", create_groups=groups, create_cubes=cubes[:200], undo_label=name)
    for i in range(200, len(cubes), 200): call("apply_geometry_batch", create_cubes=cubes[i:i + 200], undo_label=name)
    for i in range(0, len(uv), 1500): call("set_face_uv", entries=uv[i:i + 1500])
    print(name, len(groups), "bones", len(cubes), "cubes in Blockbench", flush=True)


def skin(name, bones, w, h):
    """The plugin may not read files here, so the picture is painted face by face, pixel for pixel."""
    from PIL import Image
    im = Image.open(os.path.join(HERE, "blockbench", name + ".png")).convert("RGBA"); px = im.load(); keys = {}
    call("ensure_texture", name=name, width=1024, height=1024, fill="#000000"); call("resize_texture", texture=name, width=w, height=h, rescale_uvs=False)
    faces = []
    for b in bones:
        for i, c in enumerate(b["cubes"]):
            for f, e in c["uv"].items():
                u, v, a, d = (round(t) for t in (*e["uv"], *(t + .04 for t in e["uv_size"]))); rows = []
                for y in range(d):
                    y = d - 1 - y if f in ("up", "down") else y
                    rows.append("".join(keys.setdefault(px[u + (a - 1 - x if f in ("up", "down") else x), v + y], chr(0x4E00 + len(keys))) for x in range(a)))
                faces.append({"cube": "%s_c%d" % (b["name"], i), "face": f, "rows": rows})
    pal = {k: None if c[3] == 0 else "#%02x%02x%02x" % c[:3] for c, k in keys.items()}; n = list(dict.fromkeys(q["cube"] for q in faces))
    for i in range(0, len(n), 250): call("assign_texture", texture=name, cubes=n[i:i + 250])
    for i in range(0, len(faces), 250): call("paint_face_grid", texture=name, palette=pal, faces=faces[i:i + 250])
    print(name, len(faces), "faces painted,", len(pal), "colours")


if __name__ == "__main__":
    for name in [a for a in sys.argv[1:] if a[0] != "-"]:
        g = json.load(open(os.path.join(HERE, "blockbench", name + ".geo.json"), encoding="utf8"))["minecraft:geometry"][0]; d = g["description"]
        if "--skin" not in sys.argv: push(name, g["bones"], d["texture_width"], d["texture_height"], .1 if "--small" in sys.argv else 1)      # --small: fits the plugin's fixed camera
        skin(name, g["bones"], d["texture_width"], d["texture_height"])
