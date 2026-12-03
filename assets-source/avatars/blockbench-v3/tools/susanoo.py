"""Susanoo v3 stages 1-6, built cumulatively in the style of the anime progression:
ribs -> skeleton -> muscle -> armored torso -> full armored warrior -> winged tengu.
Usage: python susanoo.py <stage> <out.json>
"""
import math, sys
from avatar_lib import Model

SPINE_Z = 20


def spine(m, parent, y0=6, y1=98):
    n = 13
    for i in range(n):
        y = y0 + (y1 - y0) * i / (n - 1)
        z = SPINE_Z - 2.5 * math.sin(i / (n - 1) * math.pi)  # gentle S-curve
        w = 8 if i % 2 == 0 else 7
        m.box("bone_vertebra", parent, (0, y, z), (w, 5, 7))
        m.box("bone_process", parent, (0, y - 1, z + 5), (3, 3, 5), rotation=(-25, 0, 0))


def ribs(m, parent, count=5, top=88, bottom=36, reach=36):
    for i in range(count):
        f = i / (count - 1)                      # 0 = lowest rib, 1 = highest
        y = bottom + (top - bottom) * f
        w = reach * (0.70 + 0.30 * f)            # wide at the shoulders, narrow at the waist
        drop = 16 + 8 * f                        # ribs sweep down toward the front
        g = m.group(f"rib_{i}_left", parent, (4, y, SPINE_Z))
        pts = [(4, y + 1, SPINE_Z - 1), (w * 0.6, y + 4, SPINE_Z - 2), (w * 0.95, y + 1, 9),
               (w, y - drop * 0.35, -5), (w * 0.8, y - drop * 0.75, -17), (w * 0.46, y - drop, -25)]
        m.tube(f"bone_rib_{i}", g, pts, (6, 2.5), (6.5, 3), steps=10)
        # claw tip hooking up and inward, like fingers closing around the user
        m.beam(f"bone_rib_{i}_claw", g, (w * 0.46, y - drop, -25), (w * 0.3, y - drop + 6, -28), 2.5, 2.5)


def shoulder_girdle(m, parent):
    g = m.group("shoulder_left", parent, (4, 94, SPINE_Z))
    m.tube("bone_clavicle", g, [(3, 95, SPINE_Z - 4), (16, 99, 10), (30, 98, 3), (37, 93, -3)], (5, 3.5), (4.5, 3), steps=5)
    m.box("bone_scapula", g, (17, 78, SPINE_Z + 4), (15, 26, 3), rotation=(0, -14, -8))
    m.box("bone_scapula_ridge", g, (18, 86, SPINE_Z + 6), (17, 3, 3), rotation=(0, -14, -14))
    m.box("bone_acromion", g, (32, 94, 4), (7, 6, 7))


def chakra_flames(m, parent, base_y=96):
    """Flickering chakra tongues rising off the shoulders (animated by group)."""
    for j, (x, z, h) in enumerate([(9, 16, 18), (20, 11, 28), (31, 4, 22), (38, -3, 12)]):
        g = m.group(f"flame_{j}_left", parent, (x, base_y, z))
        m.tube(f"flame_tongue_{j}", g, [(x, base_y - 2, z), (x + 3, base_y + h * 0.4, z - 1),
                                        (x - 2, base_y + h * 0.75, z + 1), (x + 2, base_y + h, z)], (8, 1.5), (5, 1.5), steps=5)


def stage1():
    m = Model("susanoo_1")
    m.group("root")
    chest = m.group("chest", "root", (0, 40, SPINE_Z))
    spine(m, chest, y0=34)  # no bare tailbone below the rib cage
    ribs(m, chest)
    shoulder_girdle(m, chest)
    chakra_flames(m, chest)
    m.mirror_x()
    m.box("bone_neck", chest, (0, 104, SPINE_Z - 1), (6, 12, 6))
    return m


def skull(m, parent, base=(0, 92, SPINE_Z - 10), s=1.0):
    """Skull with hinged jaw; `s` scales it, base is the neck joint."""
    bx, by, bz = base
    head = m.group("head", parent, base)
    P = lambda x, y, z: (bx + x * s, by + y * s, bz + z * s)
    S = lambda *v: tuple(c * s for c in v)
    # layered dome instead of one block: base, bulging parietals, crown, rounded back
    m.box("bone_cranium", head, P(0, 16, 3), S(20, 12, 20))
    m.box("bone_parietal", head, P(0, 19, 4), S(22, 6, 18))
    m.box("bone_cranium_top", head, P(0, 23.5, 4), S(16, 3, 16))
    m.box("bone_crown", head, P(0, 25.5, 5), S(10, 2, 10))
    m.box("bone_occiput", head, P(0, 15, 14), S(16, 10, 3))
    m.box("bone_face", head, P(0, 8, -5), S(16, 8, 6))
    for x in (-1, 1):
        # angry, angled brow ridge sloping down toward the nose
        m.box("bone_brow", head, P(x * 5.5, 12.5, -8.5), S(10, 3, 4), rotation=(0, 0, x * 14))
        m.box("void_socket", head, P(x * 5.5, 9, -8.6), S(7, 5, 1))
        m.box("eye_glow", head, P(x * 5.5, 9.3, -9.2), S(4, 2, 1), rotation=(0, 0, x * 12))
        m.box("bone_cheek", head, P(x * 9.5, 6, -4), S(5, 4, 9))
        m.box("bone_temple", head, P(x * 10.5, 13, 0), S(3, 9, 12))
    m.box("void_nose", head, P(0, 4.5, -9.2), S(3, 4, 1))
    m.box("bone_maxilla", head, P(0, 1.5, -5), S(15, 3, 8))
    for i in range(7):
        m.box("bone_tooth", head, P(-6 + i * 2, -0.5, -8.4), S(1.6, 2.5, 1.5))
    jaw = m.group("jaw", head, P(0, 3, 4))
    m.box("bone_chin", jaw, P(0, -3, -6.5), S(13, 4, 4))
    for x in (-1, 1):
        m.beam("bone_mandible", jaw, P(x * 6.5, -3, -6), P(x * 9, 3, 5), 3 * s, 4 * s)
    for i in range(6):
        m.box("bone_tooth", jaw, P(-5 + i * 2, -0.5, -7.4), S(1.6, 2.4, 1.5))
    return head


def skeletal_arm(m, parent, shoulder=(34, 90, 8), length=1.0):
    """Humerus -> radius/ulna -> clawed hand. Bones keep the runtime names arm/forearm/hand."""
    sx, sy, sz = shoulder
    L = length
    elbow = (sx + 6 * L, sy - 27 * L, sz - 2 * L)
    wrist = (elbow[0] - 2 * L, elbow[1] - 17 * L, elbow[2] - 20 * L)   # forearm reaches forward
    arm = m.group("arm_left", parent, shoulder)
    m.box("bone_humeral_head", arm, shoulder, (7, 7, 7))
    m.beam("bone_humerus", arm, shoulder, elbow, 4.5, 4.5)
    fore = m.group("forearm_left", arm, elbow)
    m.box("bone_elbow", fore, elbow, (7, 6, 6))
    m.beam("bone_ulna", fore, (elbow[0] + 1.6, elbow[1], elbow[2] + 1), (wrist[0] + 1.6, wrist[1], wrist[2]), 3, 3)
    m.beam("bone_radius", fore, (elbow[0] - 1.6, elbow[1], elbow[2] - 1), (wrist[0] - 1.6, wrist[1], wrist[2] - 1), 3, 3)
    hand = m.group("hand_left", fore, wrist)
    wx, wy, wz = wrist
    m.box("bone_carpal", hand, (wx, wy - 3, wz - 1), (9, 5, 7))
    for i, fx in enumerate((-3.2, -1.1, 1.1, 3.2)):
        k = 1 - abs(fx) * 0.04
        m.tube(f"bone_finger_{i}", hand, [(wx + fx, wy - 5, wz - 2), (wx + fx * 1.15, wy - 11 * k, wz - 4),
                                          (wx + fx * 1.2, wy - 16 * k, wz - 3), (wx + fx * 1.2, wy - 19 * k, wz + 0.5)], (2.2, 1.4), steps=3)
    m.tube("bone_thumb", hand, [(wx - 4.5, wy - 3, wz - 3), (wx - 7, wy - 8, wz - 6), (wx - 7, wy - 12, wz - 5)], (2.4, 1.6), steps=2)
    return arm, fore, hand


def stage2():
    m = Model("susanoo_2")
    m.group("root")
    chest = m.group("chest", "root", (0, 40, SPINE_Z))
    spine(m, chest, y0=8, y1=92)
    ribs(m, chest, top=80, bottom=34, reach=34)
    shoulder_girdle(m, chest)
    skeletal_arm(m, chest)
    chakra_flames(m, chest, base_y=97)
    m.mirror_x()
    m.box("bone_neck", chest, (0, 96, SPINE_Z - 3), (6, 10, 6))
    skull(m, chest, base=(0, 94, SPINE_Z - 9), s=1.3)
    return m


def flesh_torso(m, chest, waist_y=30, shoulder_y=92, half_w=32, z=0):
    """Overlapping muscle masses: rib-cage chest, abdomen, waist, plus pecs/abs/lats/serratus."""
    sh = shoulder_y
    m.box("flesh_chest", chest, (0, sh - 13, z + 2), (half_w * 1.9, 26, 26))
    m.box("flesh_upper_abdomen", chest, (0, sh - 33, z + 1), (half_w * 1.45, 18, 23))
    m.box("flesh_waist", chest, (0, waist_y + 9, z + 1), (half_w * 1.15, 20, 20))
    m.box("flesh_back", chest, (0, sh - 20, z + 12), (half_w * 1.6, 34, 8))
    for x in (-1, 1):
        m.box("flesh_pec", chest, (x * 11, sh - 15, z - 11), (21, 14, 6), rotation=(0, 0, -x * 7))
        m.box("flesh_lat", chest, (x * half_w * 0.8, sh - 30, z + 3), (8, 26, 20), rotation=(0, 0, x * 12))
        for r in range(4):
            m.box("flesh_serratus", chest, (x * half_w * 0.72, sh - 26 - r * 5, z - 7), (5, 3, 6), rotation=(0, 0, -x * 25))
        for r in range(3):
            m.box("flesh_abs", chest, (x * 4.5, waist_y + 13 + r * 8.5, z - 10), (8, 7, 4))
    m.box("flesh_trapezius", chest, (0, sh + 1, z + 5), (36, 6, 16))
    m.box("flesh_neck", chest, (0, sh + 5, z + 2), (13, 10, 13))


def demon_head(m, parent, base, s=1.0, horn=True):
    bx, by, bz = base
    head = m.group("head", parent, base)
    P = lambda x, y, z: (bx + x * s, by + y * s, bz + z * s)
    S = lambda *v: tuple(c * s for c in v)
    m.box("flesh_skull", head, P(0, 13, 1), S(18, 16, 18))
    m.box("flesh_skull_top", head, P(0, 21.5, 2), S(14, 3, 14))
    m.box("flesh_jaw", head, P(0, 4, -2), S(16, 7, 14))
    m.box("flesh_chin", head, P(0, 1.5, -7), S(9, 4, 4))
    m.box("flesh_nose", head, P(0, 9, -9.5), S(4, 6, 3))
    for x in (-1, 1):
        m.box("flesh_brow", head, P(x * 5, 14, -8.5), S(9, 3, 4), rotation=(0, 0, x * 16))
        m.box("void_eyesocket", head, P(x * 5, 11, -8.6), S(6, 3, 1))
        m.box("eye_glow", head, P(x * 5, 11.2, -9.2), S(4, 2, 1), rotation=(0, 0, x * 12))
        m.box("flesh_cheek", head, P(x * 7.5, 7, -6), S(5, 5, 6))
        m.beam("flesh_ear", head, P(x * 9, 12, 1), P(x * 14, 17, 4), 2 * s, 4 * s)
        m.box("bone_fang", head, P(x * 3.5, 2, -9.3), S(1.5, 3, 1.5))
    m.box("void_mouth", head, P(0, 3.6, -9.1), S(9, 1, 1))
    if horn:
        m.tube("bone_horn", head, [P(0, 19, -7), P(0, 27, -9), P(0, 34, -6), P(0, 38, 0)], (5 * s, 1.5 * s), steps=4)
    return head


def muscle_arm(m, chest, shoulder=(36, 88, 2), girth=1.0, hand_scale=1.0, fist=False):
    sx, sy, sz = shoulder
    g = girth
    elbow = (sx + 7, sy - 28, sz - 1)
    wrist = (elbow[0] - 2, elbow[1] - 15, elbow[2] - 20)
    arm = m.group("arm_left", chest, shoulder)
    m.box("flesh_deltoid", arm, (sx + 2, sy, sz), (14 * g, 13 * g, 15 * g))
    m.tube("flesh_bicep", arm, [shoulder, ((sx + elbow[0]) / 2 + 1, (sy + elbow[1]) / 2, sz - 1.5), elbow], (11 * g, 8 * g), steps=3)
    fore = m.group("forearm_left", arm, elbow)
    m.box("flesh_elbow", fore, elbow, (9 * g, 8 * g, 9 * g))
    m.tube("flesh_forearm", fore, [elbow, ((elbow[0] + wrist[0]) / 2 + 1, (elbow[1] + wrist[1]) / 2, (elbow[2] + wrist[2]) / 2), wrist], (10 * g, 7 * g), steps=3)
    hand = m.group("hand_left", fore, wrist)
    wx, wy, wz = wrist
    h = hand_scale
    m.box("flesh_palm", hand, (wx, wy - 4 * h, wz - 2 * h), (10 * h, 8 * h, 8 * h))
    for i, fx in enumerate((-3.4, -1.15, 1.15, 3.4)):
        if fist:
            m.box("flesh_knuckle", hand, (wx + fx * h, wy - 9 * h, wz - 5 * h), (2.4 * h, 5 * h, 5 * h))
        else:
            m.tube(f"flesh_finger_{i}", hand, [(wx + fx * h, wy - 7 * h, wz - 3 * h), (wx + fx * 1.1 * h, wy - 13 * h, wz - 5 * h),
                                               (wx + fx * 1.1 * h, wy - 17 * h, wz - 2 * h)], (2.6 * h, 1.8 * h), steps=2)
    m.tube("flesh_thumb", hand, [(wx - 5 * h, wy - 3 * h, wz - 4 * h), (wx - 8 * h, wy - 8 * h, wz - 7 * h), (wx - 7 * h, wy - 12 * h, wz - 7 * h)], (3 * h, 2 * h), steps=2)
    return arm, fore, hand


def flame_skirt(m, chest, y=30, radius=20, count=7):
    """Chakra pouring off the waist instead of legs."""
    for j in range(count):
        a = math.pi * (0.1 + 0.8 * j / (count - 1))
        x, z = radius * math.cos(a), -radius * math.sin(a) * 0.7 + 4
        g = m.group(f"flame_skirt_{j}", chest, (x, y, z))
        L = 18 + 6 * math.sin(j * 1.7)
        m.tube(f"flame_skirt_{j}", g, [(x, y + 2, z), (x * 1.15, y - L * 0.5, z * 1.1), (x * 1.25 + 2, y - L, z * 1.2)], (9, 2), steps=4)


def stage3():
    m = Model("susanoo_3")
    m.group("root")
    chest = m.group("chest", "root", (0, 40, 4))
    flesh_torso(m, chest)
    muscle_arm(m, chest)
    m.mirror_x()
    flame_skirt(m, chest)
    for i in range(5):  # dorsal ridge of the spine still shows through
        m.box("bone_ridge", chest, (0, 44 + i * 10, 18), (4, 6, 4), rotation=(-30, 0, 0))
    demon_head(m, chest, (0, 96, 0), s=1.55)
    return m


def chest_armor(m, chest, sh=92, half_w=32, waist_y=30, z=0):
    """Do (cuirass) of overlapping horizontal lames plus a raised breastplate and collar."""
    m.box("armor_breastplate", chest, (0, sh - 14, z - 12), (half_w * 1.7, 24, 5))
    m.box("trim_breast_ridge", chest, (0, sh - 14, z - 15), (3, 22, 2))
    for i in range(4):
        y = sh - 30 - i * 9
        w = half_w * (1.55 - i * 0.12)
        m.box("armor_lame", chest, (0, y, z - 10.5 + i * 0.4), (w, 8, 5))
        m.box("trim_lame_edge", chest, (0, y - 4, z - 13 + i * 0.4), (w - 2, 1, 1))
    m.box("armor_backplate", chest, (0, sh - 18, z + 16), (half_w * 1.6, 32, 4))
    m.box("armor_collar", chest, (0, sh + 4, z + 9), (34, 10, 6), rotation=(-15, 0, 0))
    for x in (-1, 1):
        m.box("armor_collar_wing", chest, (x * 15, sh + 6, z + 2), (6, 12, 14), rotation=(0, 0, -x * 18))
        m.box("armor_side_plate", chest, (x * half_w * 0.86, sh - 22, z + 1), (4, 30, 22))
    m.box("gem_obi_knot", chest, (0, waist_y + 2, z - 12), (6, 5, 3))
    m.box("trim_obi", chest, (0, waist_y + 2, z - 1), (half_w * 1.25, 5, 23))


def pauldron(m, arm, shoulder, layers=4, size=1.0):
    """Sode: stacked curved plates hanging off the shoulder, each lower one wider."""
    sx, sy, sz = shoulder
    k = size
    m.box("armor_pauldron_cap", arm, (sx + 5 * k, sy + 5 * k, sz), (22 * k, 7 * k, 19 * k), rotation=(0, 0, -22))
    m.box("trim_pauldron_rim", arm, (sx + 14 * k, sy + 1.5 * k, sz), (2, 2, 19 * k), rotation=(0, 0, -22))
    for i in range(layers):
        y = sy - 1 * k - i * 7 * k
        x = sx + (11 + i * 2.4) * k
        m.box("armor_sode", arm, (x, y, sz), (5 * k, 8 * k, (17 + i * 1.5) * k), rotation=(0, 0, -(14 + i * 5)))
        m.box("trim_sode", arm, (x + 2.8 * k, y - 3.5 * k, sz), (1, 1, (16 + i * 1.5) * k), rotation=(0, 0, -(14 + i * 5)))


def bracer(m, fore, elbow, wrist, k=1.0):
    pts = [elbow, wrist]
    m.beam("armor_kote", fore, ((elbow[0] * 0.4 + wrist[0] * 0.6), (elbow[1] * 0.4 + wrist[1] * 0.6), (elbow[2] * 0.4 + wrist[2] * 0.6)),
           wrist, 12 * k, 11 * k)
    m.box("trim_kote_band", fore, wrist, (12 * k, 3 * k, 12 * k))


def helmet(m, head, base, s=1.0, crest="crescent"):
    bx, by, bz = base
    P = lambda x, y, z: (bx + x * s, by + y * s, bz + z * s)
    S = lambda *v: tuple(c * s for c in v)
    m.box("armor_kabuto", head, P(0, 20, 2), S(21, 8, 21))
    m.box("armor_kabuto_top", head, P(0, 25, 3), S(16, 3, 17))
    m.box("trim_visor", head, P(0, 16.5, -9.5), S(22, 2, 3))
    for x in (-1, 1):
        # fukigaeshi: flared side guards
        m.box("armor_fukigaeshi", head, P(x * 12, 15, -5), S(3, 8, 9), rotation=(0, x * 30, -x * 20))
        for i in range(3):  # shikoro neck guard lames
            m.box("armor_shikoro", head, P(x * (9 + i * 1.5), 12 - i * 3.5, 5), S(4, 4, 16 + i * 2), rotation=(0, 0, x * (20 + i * 8)))
    m.box("armor_shikoro_back", head, P(0, 10, 12), S(20, 10, 4), rotation=(20, 0, 0))
    if crest == "crescent":
        for x in (-1, 1):
            m.tube("trim_crescent", head, [P(0, 22, -11), P(x * 8, 27, -12), P(x * 14, 34, -11), P(x * 16, 41, -9)], (4.5 * s, 2 * s), (3.5 * s, 1.5 * s), steps=5)
        m.box("gem_crest", head, P(0, 21.5, -11.5), S(4, 4, 2))


def kusazuri(m, chest, waist_y=30, half_w=20, plates=7, length=22):
    """Armored tassets replacing the flame skirt; each plate is its own bone for sway."""
    for j in range(plates):
        a = math.pi * (0.08 + 0.84 * j / (plates - 1))
        x, z = half_w * math.cos(a), -half_w * math.sin(a) * 0.75 + 3
        g = m.group(f"skirt_{j}", chest, (x, waist_y, z))
        yaw = math.degrees(math.atan2(x, -z))
        for i in range(3):
            m.box("armor_tasset", g, (x * (1 + i * 0.06), waist_y - 4 - i * (length / 3), z * (1 + i * 0.06)),
                  (10, length / 3 + 1, 3), rotation=(8 + i * 3, yaw, 0))
        m.box("trim_tasset_hem", g, (x * 1.2, waist_y - length - 1, z * 1.2), (10, 1, 3), rotation=(14, yaw, 0))


def stage4():
    m = Model("susanoo_4")
    m.group("root")
    chest = m.group("chest", "root", (0, 40, 4))
    flesh_torso(m, chest)
    arm, fore, hand = muscle_arm(m, chest, girth=1.05)
    pauldron(m, arm, (36, 88, 2))
    bracer(m, fore, (43, 60, 1), (41, 45, -19))
    m.mirror_x()
    chest_armor(m, chest)
    kusazuri(m, chest)
    flame_skirt(m, chest, y=14, radius=18, count=5)
    head = demon_head(m, chest, (0, 96, 0), s=1.5, horn=False)
    helmet(m, head, (0, 96, 0), s=1.5)
    return m


def armored_leg(m, root, hip=(12, 58, 4), k=1.0):
    hx, hy, hz = hip
    knee = (hx + 2, hy - 28 * k, hz - 3)
    ankle = (hx + 2, 6, hz + 1)
    leg = m.group("leg_left", root, hip)
    m.tube("flesh_thigh", leg, [hip, ((hx + knee[0]) / 2, (hy + knee[1]) / 2, hz - 2), knee], (15 * k, 11 * k), steps=3)
    for i in range(3):  # haidate: thigh apron plates
        m.box("armor_haidate", leg, (hx + 1, hy - 8 - i * 7 * k, hz - 8.5 * k), (15 * k, 7 * k, 3), rotation=(-6, 0, 0))
    shin = m.group("shin_left", leg, knee)
    m.box("armor_knee", shin, (knee[0], knee[1], knee[2] - 6 * k), (11 * k, 9 * k, 4))
    m.tube("flesh_calf", shin, [knee, (knee[0], (knee[1] + ankle[1]) / 2, knee[2] + 2), ankle], (11 * k, 8 * k), steps=3)
    m.box("armor_suneate", shin, (knee[0], (knee[1] + ankle[1]) / 2 + 1, knee[2] - 5 * k), (12 * k, 20 * k, 3), rotation=(-4, 0, 0))
    for i in range(3):
        m.box("trim_suneate_band", shin, (knee[0], knee[1] - 7 - i * 7 * k, knee[2] - 6.8 * k), (12 * k, 1, 1))
    m.box("armor_foot", shin, (ankle[0], 3, ankle[2] - 5), (12 * k, 6, 20 * k))
    m.box("armor_toe", shin, (ankle[0], 2, ankle[2] - 16 * k), (10 * k, 4, 6))
    return leg, shin


def sword(m, hand, grip, length=62, k=1.0, tilt=28, name="left", splay=10):
    """Katana gripped through the fist: hilt in the palm, edge forward, point up and forward."""
    g = m.group(f"sword_{name}", hand, grip)
    gx, gy, gz = grip
    a, b = math.radians(tilt), math.radians(splay)
    up = (math.sin(b) * math.cos(a), math.cos(b) * math.cos(a), -math.sin(a))
    P = lambda d: (gx + up[0] * d, gy + up[1] * d, gz + up[2] * d)
    m.beam("hilt_tsuka", g, P(-9 * k), P(6 * k), 3.2 * k, 3.2 * k)
    m.box("trim_kashira", g, P(-9.5 * k), (4 * k, 4 * k, 4 * k), rotation=(-tilt, 0, -splay))
    m.box("trim_tsuba", g, P(6.5 * k), (9 * k, 1.5 * k, 9 * k), rotation=(-tilt, 0, -splay))
    segs = 2
    for i in range(segs):
        f0, f1 = (0, 0.78) if i == 0 else (0.78, 1.0)
        w = (8 - 2.5 * f1) * k
        m.box("blade_katana", g, P(7 * k + length * (f0 + f1) / 2), (2.6 * k, length * (f1 - f0) + 0.6, w),
              rotation=(-tilt, 0, -splay))
    m.box("blade_kissaki", g, P(7 * k + length + 3 * k), (2.4 * k, 6 * k, 4 * k), rotation=(-tilt - 12, 0, -splay))
    return g


TALL = 1.3  # stages 5-6: taller limbs/torso, same width (user request 2026-10-26)


def stage5():
    m = Model("susanoo_5")
    m.group("root")
    m.ys = TALL
    chest = m.group("chest", "root", (0, 64, 4))
    flesh_torso(m, chest, waist_y=58, shoulder_y=94, half_w=30)
    arm, fore, hand = muscle_arm(m, chest, shoulder=(34, 90, 2), girth=1.0, fist=True)
    pauldron(m, arm, (34, 90, 2), layers=4, size=1.05)
    elbow = (41, 62, 1); wrist = (39, 47, -19)
    bracer(m, fore, elbow, wrist)
    sword(m, hand, (wrist[0], wrist[1] - 5, wrist[2] - 3), length=78)
    armored_leg(m, "root", hip=(15, 60, 4), k=1.3)
    m.mirror_x()
    chest_armor(m, chest, sh=94, half_w=30, waist_y=58)
    kusazuri(m, chest, waist_y=58, half_w=19, plates=7, length=24)
    neck = 98 * TALL
    m.ys = 1.0
    head = demon_head(m, chest, (0, neck, 0), s=1.3, horn=False)
    helmet(m, head, (0, neck, 0), s=1.3)
    return m


def tengu_mask(m, head, base, s=1.0):
    """Perfect Susanoo face: long tengu nose, fanged mouth guard, glaring eyes, forehead jewel."""
    bx, by, bz = base
    P = lambda x, y, z: (bx + x * s, by + y * s, bz + z * s)
    S = lambda *v: tuple(c * s for c in v)
    m.box("armor_mask", head, P(0, 8, -9.6), S(17, 12, 2))
    m.tube("armor_tengu_nose", head, [P(0, 10, -10), P(0, 8, -16), P(0, 6.5, -22), P(0, 6, -27)], (5 * s, 2 * s), (5 * s, 2 * s), steps=4)
    m.box("trim_nose_ridge", head, P(0, 9.6, -16), S(1.5, 1, 10), rotation=(-8, 0, 0))
    m.box("armor_mouth_guard", head, P(0, 2, -9.8), S(12, 4, 2))
    for i in range(5):
        m.box("bone_mask_fang", head, P(-4 + i * 2, 0, -10.6), S(1.2, 2.5, 1))
    m.box("gem_forehead", head, P(0, 15.5, -10.8), S(4, 4, 1.5), rotation=(0, 0, 45))


def wing(m, chest, root=(10, 92, 14), span=60, feathers=11):
    """Folded-fan wing: arm bone, tip bone, and long feather blades fanning down."""
    rx, ry, rz = root
    w = m.group("wing_left", chest, root)
    elbow = (rx + span * 0.5, ry + 18, rz + 14)
    m.tube("armor_wing_arm", w, [root, (rx + span * 0.25, ry + 14, rz + 10), elbow], (7, 5), steps=3)
    tip = m.group("wing_tip_left", w, elbow)
    end = (rx + span, ry + 8, rz + 18)
    m.tube("armor_wing_tip", tip, [elbow, (rx + span * 0.78, ry + 16, rz + 17), end], (5, 3), steps=3)
    for i in range(feathers):
        f = i / (feathers - 1)
        if f < 0.45:
            g, ax, ay, az = w, rx + span * (0.12 + f * 0.85), ry + 6 + f * 22, rz + 6 + f * 14
        else:
            g, ax, ay, az = tip, rx + span * (0.5 + (f - 0.45) * 0.9), ry + 18 - (f - 0.45) * 18, rz + 14 + (f - 0.45) * 8
        L = 34 + 26 * math.sin(f * math.pi * 0.85 + 0.2)
        a = math.radians(-12 - 55 * f)
        bx, by = ax + math.sin(-a) * L * 0.5, ay - math.cos(a) * L
        # flat feather blade: wide face toward the back, thin edge toward the sides
        m.tube(f"blade_feather_{i}", g, [(ax, ay, az), ((ax + bx) / 2, (ay + by) / 2 + 2, az + 1.5), (bx, by, az + 2.5)],
               (2.5, 1.5), (10, 4), steps=3)
    for i in range(6):  # coverts: short overlapping plates along the wing arm
        f = i / 5
        cx, cy, cz = rx + span * (0.1 + 0.8 * f), ry + 10 + 14 * math.sin(f * math.pi * 0.8), rz + 8 + 9 * f
        m.box("armor_covert", w if f < 0.5 else tip, (cx, cy - 5, cz + 1), (9, 12, 2), rotation=(0, 0, 10 - 30 * f))


def stage6():
    m = Model("susanoo_6")
    m.group("root")
    m.ys = TALL
    chest = m.group("chest", "root", (0, 64, 4))
    flesh_torso(m, chest, waist_y=58, shoulder_y=94, half_w=31)
    arm, fore, hand = muscle_arm(m, chest, shoulder=(35, 90, 2), girth=1.05, fist=True)
    pauldron(m, arm, (35, 90, 2), layers=5, size=1.15)
    elbow = (42, 62, 1); wrist = (40, 47, -19)
    bracer(m, fore, elbow, wrist, k=1.1)
    m.box("trim_bracer_spike", fore, (elbow[0] + 6, elbow[1] - 2, elbow[2] + 2), (4, 4, 8), rotation=(0, 0, -40))
    sword(m, hand, (wrist[0], wrist[1] - 5, wrist[2] - 3), length=88, k=1.1, splay=12)
    armored_leg(m, "root", hip=(15, 60, 4), k=1.35)
    wing(m, chest)
    m.mirror_x()
    chest_armor(m, chest, sh=94, half_w=31, waist_y=58)
    m.box("gem_heart", chest, (0, 82, -15.5), (6, 6, 2), rotation=(0, 0, 45))
    kusazuri(m, chest, waist_y=58, half_w=20, plates=9, length=28)
    # cape of chakra trailing behind
    for j in range(5):
        x = -20 + j * 10
        g = m.group(f"flame_cape_{j}", chest, (x, 94, 20))
        m.tube(f"flame_cape_{j}", g, [(x, 94, 20), (x * 1.1, 70, 26), (x * 1.2, 44, 30), (x * 1.25, 22, 31)], (11, 5), (3, 2), steps=5)
    neck = 98 * TALL
    m.ys = 1.0
    head = demon_head(m, chest, (0, neck, 0), s=1.3, horn=False)
    helmet(m, head, (0, neck, 0), s=1.3)
    tengu_mask(m, head, (0, neck, 0), s=1.3)
    return m


STAGES = {1: stage1, 2: stage2, 3: stage3, 4: stage4, 5: stage5, 6: stage6}

if __name__ == "__main__":
    stage, out = int(sys.argv[1]), sys.argv[2]
    print(STAGES[stage]().save(out))
