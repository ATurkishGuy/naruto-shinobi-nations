"""Writes a GeckoLib geometry from a model built in Blockbench (read with the MCP get_elements tool), in Blockbench's own
bedrock convention: x mirrored, cube and bone rotations x/y negated. Blockbench's file export needs Node modules this
install lacks, so models are written by small scripts that call this (itachi_crow.py, water_shark.py, ...)."""
import json
import os

ROOT = os.path.join("src", "main", "resources", "assets", "naruto_shinobi_nations")


def geo(identifier, tex_w, tex_h, bones, cubes, bounds=(3, 2)):
    """bones: [(name, parent or None, pivot[, rotation])], cubes: [(bone, from, to, uv, origin or None, rotation or None)]."""
    out = []
    for name, parent, (px, py, pz), *rest in bones:
        bone = {"name": name, "pivot": [-px, py, pz]}
        if parent:
            bone["parent"] = parent
        if rest and any(rest[0]):   # a bone turned in Blockbench
            bone["rotation"] = [-rest[0][0], -rest[0][1], rest[0][2]]
        mine = []
        for b, f, t, uv, origin, rot in cubes:
            if b != name:
                continue
            cube = {"origin": [-t[0], f[1], f[2]], "size": [round(t[i] - f[i], 4) for i in range(3)], "uv": list(uv)}
            if rot and any(rot):
                cube["pivot"] = [-origin[0], origin[1], origin[2]]
                cube["rotation"] = [-rot[0], -rot[1], rot[2]]
            mine.append(cube)
        if mine:
            bone["cubes"] = mine
        out.append(bone)
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry." + identifier, "texture_width": tex_w, "texture_height": tex_h,
                        "visible_bounds_width": bounds[0], "visible_bounds_height": bounds[1], "visible_bounds_offset": [0, 0.5, 0]},
        "bones": out}]}


def keys(frames, easing="easeInOutSine"):
    """{time: [x, y, z]} -> bedrock keyframes."""
    return {str(t): {"vector": list(v), "easing": easing} for t, v in frames.items()}


def turns(frames, easing="easeInOutSine"):
    """Rotation keyframes as typed in Blockbench -> as Blockbench exports them (x and y turned the other way, as its
    own GeckoLib export does: checked against its saved model.animation*.json, 18 Nov 2026)."""
    return keys({t: [-v[0], -v[1], v[2]] for t, v in frames.items()}, easing)


def write(name, geometry, animations):
    for folder, file, data in (("geo", name + ".geo.json", geometry),
                               ("animations", name + ".animation.json", {"format_version": "1.8.0", "animations": animations})):
        path = os.path.join(ROOT, folder, "entity", file)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8") as f:
            json.dump(data, f, indent=1)
