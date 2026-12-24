"""Kinshiki's held axe and kanabō as 3D GeckoLib item models (9 Dec 2026; the user picked the first HD set:
kinshiki_art/hd/kin_axe.png + kin_axe_front.png and kin_kanabo.png). art_to_geo turns the Codex pictures into layered
geometry with the picture as a 2048 px texture. The grip sits at the model's origin; bone "tilt" leans the weapon 45°
like a vanilla handheld tool, bone "weapon" is what the swing animations turn (around the grip).
Run from the project root: python assets-source/summons/kinshiki_weapons_hd.py"""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import art_to_geo  # noqa: E402
from bb_geckolib import ROOT  # noqa: E402

ART = os.path.join(HERE, "kinshiki_art", "hd")
# name, side picture, front picture, height (px), grid rows, max thickness, levels, grip height (px from the foot)
WEAPONS = (("kinshiki_axe_hd", "kin_axe.png", "kin_axe_front.png", 36, 160, 2.6, 4, 6.0),
           ("kinshiki_kanabo_hd", "kin_kanabo.png", "kin_kanabo.png", 30, 140, 7.0, 6, 4.0))


def keys(frames, easing=None):
    out = {}
    for t, v in frames.items():
        out["%.4g" % t] = {"vector": v, "easing": easing} if easing else v
    return out


def animations(name):
    """Played on top of the arm's own swing: the weapon whips around the grip."""
    w = "weapon"
    return {
        "animation.%s.idle" % name: {"loop": True, "animation_length": 2.0,
                                     "bones": {w: {"scale": keys({0.0: [1, 1, 1], 1.0: [1.02, 1.02, 1.02], 2.0: [1, 1, 1]})}}},
        # a summon: the chakra pours in from the foot upward
        "animation.%s.summon" % name: {"loop": False, "animation_length": 0.4,
                                       "bones": {w: {"scale": keys({0.0: [0.2, 0.0, 0.2], 0.25: [1.1, 1.15, 1.1], 0.4: [1, 1, 1]})}}},
        # the axe's blow: drawn back, then a hard cut through and a recoil
        "animation.%s.swing" % name: {"loop": False, "animation_length": 0.45,
                                      "bones": {w: {"rotation": keys({0.0: [0, 0, 0], 0.1: [0, 0, 35], 0.22: [0, 0, -75], 0.32: [0, 0, -60], 0.45: [0, 0, 0]})}}},
        # the kanabō's blow: lifted high, brought down with all its weight, a bounce off the ground
        "animation.%s.smash" % name: {"loop": False, "animation_length": 0.55,
                                      "bones": {w: {"rotation": keys({0.0: [0, 0, 0], 0.15: [0, 0, 55], 0.3: [0, 0, -95], 0.38: [0, 0, -80], 0.55: [0, 0, 0]}),
                                                    "scale": keys({0.28: [1, 1, 1], 0.32: [1.08, 0.94, 1.08], 0.4: [1, 1, 1]})}}},
        # the whirl art: one full turn
        "animation.%s.spin" % name: {"loop": False, "animation_length": 0.5,
                                     "bones": {w: {"rotation": keys({0.0: [0, 0, 0], 0.5: [0, 360, 0]})}}},
    }


def main():
    for name, side, front, height, rows, thick, levels, grip in WEAPONS:
        geo, texture, _ = art_to_geo.build(name, os.path.join(ART, side), height, rows, thick,
                                           front_png=os.path.join(ART, front), tex=2048, levels=levels, halo=0)
        cubes = geo["minecraft:geometry"][0]["bones"][0]["cubes"]
        for c in cubes:
            c["origin"][1] = round(c["origin"][1] - grip, 4)   # the grip at the origin
        g = geo["minecraft:geometry"][0]
        g["bones"] = [{"name": "tilt", "pivot": [0, 0, 0], "rotation": [0, 0, -45]},
                      {"name": "weapon", "parent": "tilt", "pivot": [0, 0, 0], "cubes": cubes}]
        g["description"]["visible_bounds_width"] = 6
        g["description"]["visible_bounds_height"] = 6
        for folder, file, data in (("geo/item", name + ".geo.json", geo),
                                   ("animations/item", name + ".animation.json", {"format_version": "1.8.0", "animations": animations(name)})):
            path = os.path.join(ROOT, *folder.split("/"), file)
            os.makedirs(os.path.dirname(path), exist_ok=True)
            with open(path, "w", encoding="utf-8") as f:
                json.dump(data, f, separators=(",", ":"))
        texture.save(os.path.join(ROOT, "textures", "item", name + ".png"))
        print(name, len(cubes), "cubes")
    # the item models: drawn by the GeckoLib renderer, held like a heavy tool
    for item in ("kinshiki_axe", "kinshiki_kanabo"):
        display = {
            "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4.0, 0.5], "scale": [1.0, 1.0, 1.0]},
            "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4.0, 0.5], "scale": [1.0, 1.0, 1.0]},
            "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 2.0, 1.13], "scale": [0.6, 0.6, 0.6]},
            "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 2.0, 1.13], "scale": [0.6, 0.6, 0.6]},
            "gui": {"rotation": [0, 0, 0], "translation": [-3, -3, 0], "scale": [0.45, 0.45, 0.45]},
            "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
            "fixed": {"rotation": [0, 0, 0], "translation": [-3, -3, 0], "scale": [0.6, 0.6, 0.6]},
        }
        with open(os.path.join(ROOT, "models", "item", item + ".json"), "w", encoding="utf-8") as f:
            json.dump({"parent": "builtin/entity", "gui_light": "front", "display": display}, f, indent=1)


if __name__ == "__main__":
    main()
