"""Wood Human v3: broad carved-wood giant (~2:1 height:width) with the pilot seat on its nose.
The seat bone marks the rider position; WoodHumanEntity.seatPosition() must use the same point.
Usage: python wood_human.py 0 <out.json>
"""
import math, sys
from avatar_lib import Model

SEAT = (0, 103.3, -21)


def leg(m):
    hip = (14, 50, 2)
    knee = (16, 26, -1)
    lg = m.group("leg_left", "root", hip)
    m.tube("wood_thigh", lg, [hip, (16, 38, 0), knee], (17, 14), steps=3)
    m.box("bark_thigh_plate", lg, (15, 40, -7.5), (15, 14, 3), rotation=(-6, 0, 0))
    sh = m.group("shin_left", lg, knee)
    m.box("wood_knee", sh, (16, 26, -4), (14, 10, 12))
    m.tube("wood_shin", sh, [knee, (16, 15, 0), (16, 6, 1)], (14, 15), steps=3)
    m.box("bark_shin_guard", sh, (16, 15, -7), (13, 16, 3))
    m.box("wood_foot", sh, (16, 3, -4), (17, 6, 24))
    for i, x in enumerate((-5, 0, 5)):  # root-like toes
        m.beam("bark_toe", sh, (16 + x, 3, -14), (16 + x * 1.3, 1, -20), 5, 4)


def torso(m, chest):
    m.box("wood_belly", chest, (0, 56, 2), (40, 16, 30))
    m.box("wood_chest", chest, (0, 76, 2), (54, 24, 32))
    m.box("wood_upper_chest", chest, (0, 90, 4), (50, 8, 28))
    m.box("bark_pelvis", chest, (0, 48, 2), (36, 8, 28))
    for x in (-1, 1):
        m.box("bark_pec", chest, (x * 12, 80, -14.5), (22, 14, 4), rotation=(0, x * 6, -x * 4))
        m.box("wood_flank", chest, (x * 25, 66, 2), (8, 24, 26), rotation=(0, 0, x * 8))
    for r in range(3):  # carved abdomen rings
        m.box("bark_ring", chest, (0, 52 + r * 6, -13.5), (34 - r * 2, 2, 3))
    m.box("wood_back", chest, (0, 74, 18.5), (46, 32, 4))
    for i in range(4):  # spine knots
        m.box("bark_knot", chest, (0, 62 + i * 9, 21), (6, 5, 4))


def arm(m, chest):
    sh = (34, 88, 3)
    elbow = (40, 62, 2)
    wrist = (40, 40, -10)
    a = m.group("arm_left", chest, sh)
    m.box("wood_shoulder", a, (36, 90, 3), (18, 16, 20))
    m.box("bark_shoulder_cap", a, (37, 98, 3), (16, 4, 18), rotation=(0, 0, -15))
    m.tube("wood_upper_arm", a, [sh, (38, 75, 2), elbow], (15, 12), steps=3)
    f = m.group("forearm_left", a, elbow)
    m.box("wood_elbow", f, elbow, (13, 10, 13))
    m.tube("wood_forearm", f, [elbow, (41, 52, -3), wrist], (14, 15), steps=3)
    m.box("bark_bracer", f, (40.5, 46, -6), (16, 8, 16), rotation=(-25, 0, 0))
    h = m.group("hand_left", f, wrist)
    m.box("wood_fist", h, (40, 33, -13), (16, 14, 15))
    for i, x in enumerate((-5.4, -1.8, 1.8, 5.4)):
        m.box("bark_knuckle", h, (40 + x, 28, -20), (3.2, 5, 5))
    m.box("wood_thumb", h, (32.5, 34, -17), (5, 10, 6), rotation=(0, 0, 20))


def head(m, chest):
    hd = m.group("head", chest, (0, 96, 0))
    m.box("wood_skull", hd, (0, 109, 2), (26, 22, 24))
    m.box("wood_crown", hd, (0, 121, 3), (20, 4, 20))
    m.box("bark_brow", hd, (0, 111, -10.5), (24, 5, 4))
    for x in (-1, 1):
        m.box("void_eye", hd, (x * 6, 106.5, -10.2), (6, 4, 1))
        m.box("leaf_eye_glint", hd, (x * 6, 106.5, -10.8), (2, 2, 1))
        m.box("wood_cheek", hd, (x * 9, 102, -8), (8, 8, 8))
        m.tube("bark_horn", hd, [(x * 10, 118, 0), (x * 14, 124, 2), (x * 15, 130, 6)], (5, 2.5), steps=3)
        m.box("bark_temple_plate", hd, (x * 13.5, 108, 2), (3, 14, 18))
    # nose: a moderate wedge whose flat top is the pilot's platform
    m.box("wood_nose_bridge", hd, (0, 103, -12), (8, 10, 4))
    m.box("wood_nose", hd, (0, 99.5, -17), (10, 5, 10))
    m.box("bark_nose_tip", hd, (0, 98.5, -22.5), (9, 5, 3))
    m.box("wood_jaw", hd, (0, 92.5, -4), (22, 7, 18))
    m.box("void_mouth", hd, (0, 94, -13.2), (14, 2, 1))
    for i in range(6):
        m.box("bark_tooth", hd, (-5 + i * 2, 93, -13.6), (1.4, 2, 1))
    m.box("bark_beard", hd, (0, 88, -9), (16, 6, 6))
    m.group("pilot_seat", hd, SEAT)


def dragon(m, chest):
    """Wood dragon coiled over the left shoulder and around the chest, head resting forward."""
    d = m.group("shoulder_dragon", chest, (30, 96, 4))
    path = [(-24, 64, 20), (-30, 76, 14), (-20, 92, 18), (0, 98, 18), (22, 100, 12), (34, 104, 2),
            (36, 100, -10), (28, 92, -18), (18, 90, -22)]
    m.tube("scale_dragon_body", d, path, (10, 6), (9, 6), steps=16)
    for i in range(1, 8):  # dorsal spines
        x, y, z = path[i]
        m.box("bark_dragon_spine", d, (x, y + 5, z), (2, 5, 3), rotation=(0, 0, 15))
    hx, hy, hz = 16, 90, -24
    # head and jaw are their own bones so the dragon can look around and snap while coiled
    hd = m.group("dragon_head", d, (18, 90, -20))
    m.box("scale_dragon_head", hd, (hx, hy, hz), (11, 9, 12))
    m.box("scale_dragon_snout", hd, (hx - 1, hy - 1, hz - 9), (8, 6, 8))
    m.box("void_dragon_eye", hd, (hx + 4.6, hy + 1.5, hz - 2), (1, 2, 2))
    m.box("void_dragon_eye", hd, (hx - 4.6, hy + 1.5, hz - 2), (1, 2, 2))
    for x in (-1, 1):
        m.beam("bark_dragon_horn", hd, (hx + x * 3, hy + 4, hz + 3), (hx + x * 5, hy + 8, hz + 10), 2, 2)
    jw = m.group("dragon_jaw", hd, (hx - 1, hy - 3.5, hz - 2))
    m.box("bark_dragon_jaw", jw, (hx - 1, hy - 5, hz - 7), (7, 2, 9))
    for i, (x, y, z) in enumerate(path[2:6]):  # moss tufts on the coils
        m.box("leaf_moss", d, (x, y + 4, z + 3), (6, 2, 5))


def build():
    m = Model("wood_human")
    m.group("root")
    chest = m.group("chest", "root", (0, 72, 2))
    torso(m, chest)
    arm(m, chest)
    leg(m)
    m.mirror_x()
    head(m, chest)
    m.scale_group("head", (0, 96, 0), 1.22)
    # rider sits on the middle of the scaled nose's flat top
    next(g for g in m.groups if g["name"] == "pilot_seat")["origin"] = list(SEAT)
    dragon(m, chest)
    return m


if __name__ == "__main__":
    print(build().save(sys.argv[2]))
