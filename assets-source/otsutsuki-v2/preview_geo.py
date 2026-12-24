"""Orthographic preview of a GeckoLib .geo.json with its texture (per-face UVs, cube rotations; bone rotations at rest
ignored). python preview_geo.py <geo> <png> <out.png> [scale]  -> front, right, back, three-quarter side by side."""
import json, math, sys
import numpy as np
from PIL import Image, ImageDraw, ImageEnhance

SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6}

def drawn(rx, ry, rz):
    """What this file took a cube's rotation for until 22 Dec 2026. The game turns y and z the other way (GeckoLib mirrors x) and
    in the order Z Y X; models drawn to the old preview go through game() before they are written."""
    rx, ry, rz = map(math.radians, (-rx, -ry, rz))
    X = np.array([[1,0,0],[0,math.cos(rx),-math.sin(rx)],[0,math.sin(rx),math.cos(rx)]])
    Y = np.array([[math.cos(ry),0,math.sin(ry)],[0,1,0],[-math.sin(ry),0,math.cos(ry)]])
    Z = np.array([[math.cos(rz),-math.sin(rz),0],[math.sin(rz),math.cos(rz),0],[0,0,1]])
    return X @ Y @ Z

def rotm(rx, ry, rz):
    """A cube's rotation as the game draws it (checked against nsn_130_indra_form.png and nsn_130_urashiki_form.png)."""
    rx, ry, rz = map(math.radians, (-rx, ry, -rz))
    X = np.array([[1,0,0],[0,math.cos(rx),-math.sin(rx)],[0,math.sin(rx),math.cos(rx)]])
    Y = np.array([[math.cos(ry),0,math.sin(ry)],[0,1,0],[-math.sin(ry),0,math.cos(ry)]])
    Z = np.array([[math.cos(rz),-math.sin(rz),0],[math.sin(rz),math.cos(rz),0],[0,0,1]])
    return Z @ Y @ X

def angles(M):
    """The rotation to write for a cube whose own axes are the columns of M."""
    b = math.asin(max(-1, min(1, -M[2][0])))
    return [round(math.degrees(v), 3) for v in (-math.atan2(M[2][1], M[2][2]), b, -math.atan2(M[1][0], M[0][0]))]

def game(bones):
    for b in bones:
        for c in b.get("cubes", []):
            if c.get("rotation"): c["rotation"] = angles(drawn(*c["rotation"]))
    return bones

def faces(geo):
    out = []
    for b in geo["bones"]:
        for c in b.get("cubes", []):
            (ox,oy,oz),(sx,sy,sz) = c["origin"], c["size"]; i = c.get("inflate",0)
            x0,y0,z0,x1,y1,z1 = ox-i,oy-i,oz-i,ox+sx+i,oy+sy+i,oz+sz+i
            R = rotm(*c["rotation"]) if c.get("rotation") else None; p = np.array(c.get("pivot",[0,0,0]),float)
            F = {"north": [(x1,y1,z0),(x0,y1,z0),(x0,y0,z0),(x1,y0,z0)], "south": [(x0,y1,z1),(x1,y1,z1),(x1,y0,z1),(x0,y0,z1)],
                 "east": [(x1,y1,z1),(x1,y1,z0),(x1,y0,z0),(x1,y0,z1)], "west": [(x0,y1,z0),(x0,y1,z1),(x0,y0,z1),(x0,y0,z0)],
                 "up": [(x1,y1,z1),(x0,y1,z1),(x0,y1,z0),(x1,y1,z0)], "down": [(x1,y0,z0),(x0,y0,z0),(x0,y0,z1),(x1,y0,z1)]}
            for f, pts in F.items():
                if f not in c["uv"]: continue
                pts = np.array(pts, float)
                if R is not None: pts = (pts - p) @ R.T + p
                out.append((pts, c["uv"][f], f))
    return out

def render(geo, tex, yaw, scale, size):
    a = math.radians(yaw)
    V = np.array([[math.cos(a),0,math.sin(a)],[0,1,0],[-math.sin(a),0,math.cos(a)]])   # turn the model
    img = Image.new("RGBA", size, (46, 48, 58, 255))
    cx, base = size[0] / 2, size[1] - 20
    items = []
    for pts, uv, f in faces(geo):
        q = pts @ V.T
        items.append((q[:, 2].mean(), q, uv, f))
    items.sort(key=lambda t: -t[0])          # far first (the viewer is at -z)
    for _, q, uv, f in items:
        S = np.stack([cx + q[:, 0] * scale, base - q[:, 1] * scale], 1)   # model -x (its right) drawn on the viewer's left
        e1, e2 = S[1] - S[0], S[3] - S[0]
        if abs(e1[0]*e2[1]-e1[1]*e2[0]) < 0.5: continue
        pass
        (u, v), (w, h) = uv["uv"], uv["uv_size"]
        M = np.linalg.inv(np.array([[e1[0], e2[0]], [e1[1], e2[1]]]))
        # screen -> (s,t) in 0..1 -> texture
        A = np.array([[w, 0], [0, h]]) @ M
        off = np.array([u, v]) - A @ S[0]
        warped = tex.transform(size, Image.AFFINE, (A[0,0], A[0,1], off[0], A[1,0], A[1,1], off[1]), resample=Image.NEAREST)
        warped = ImageEnhance.Brightness(warped).enhance(SHADE[f])   # Minecraft's fixed face light
        mask = Image.new("L", size, 0)
        ImageDraw.Draw(mask).polygon([tuple(p) for p in S], fill=255)
        mask = Image.fromarray((np.array(mask) * (np.array(warped.getchannel("A")) > 20)).astype(np.uint8))
        img.paste(warped, (0, 0), mask)
    return img

if __name__ == "__main__":
    geo = json.load(open(sys.argv[1]))["minecraft:geometry"][0]
    tex = Image.open(sys.argv[2]).convert("RGBA")
    scale = float(sys.argv[4]) if len(sys.argv) > 4 else 9
    size = (int(scale * 40), int(scale * 64))
    sheet = Image.new("RGBA", (size[0] * 4, size[1]))
    for i, yaw in enumerate((0, 90, 180, 35)):
        sheet.paste(render(geo, tex, yaw, scale, size), (i * size[0], 0))
    sheet.save(sys.argv[3])
