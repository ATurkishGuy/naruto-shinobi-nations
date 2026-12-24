"""The bare-hand combos: eight separate fighting styles, one picked at random each time a combo starts (user, 3 Dec
2026: "eight creative, separate combos, easy on the eye; the spin in the air was too fast and the foot did not read as
hitting"). Every blow winds up, lands, holds an instant at full reach (so a kick reads as a hit) and comes back.

Run: python assets-source/combo/make_combo.py
Writes
  src/main/resources/assets/naruto_shinobi_nations/animations/shinobi_combo.animation.json  (the player, read by
      client/ShinobiComboPose: animation.shinobi_combo.c<set>_hit<blow>, with elbows and knees)
  the "animation.shinobi.combo_c<set>_h<blow>" clips of animations/entity/npc/shinobi.animation.json (the NPCs'
      GeckoLib model: same poses, its own bone names, no elbow/knee bones)
Check by eye with preview_combo.py first. The blow counts must match MeleeCombo.LENGTHS.

The eight plain styles are authored for combo_engine.py (feet, fists and body turns; joints are solved and baked).
The specials (sets 9..22) keep their first-version joint angles, below, and go through the same baking.

Those older poses are in the vanilla player model's own terms (degrees): arm/leg x -90 is straight forward, a right arm's or leg's
z + is outward (a left one's z -), body y - brings the right shoulder forward, body x + leans forward, body z + leans the
top to the left; root y turns the whole body (- = the right side forward), lift raises it (pixels). GeckoLib flips x and
y when it reads a file, so they are written negated. Elbows and knees are a bend amount (0 straight, 150 folded).
"""
import copy
import json
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from combo_engine import C, G, H, K, SOUTH, STANCE, W, bake, foot_gap, legacy, pose, rot, solve  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ANIMS = os.path.join(ROOT, "src", "main", "resources", "assets", "naruto_shinobi_nations", "animations")
PLAYER_OUT = os.path.join(ANIMS, "shinobi_combo.animation.json")
NPC_FILE = os.path.join(ANIMS, "entity", "npc", "shinobi.animation.json")
BONES = ["root", "body", "arm_right", "arm_left", "leg_right", "leg_left"]
BENDS = ["elbow_right", "elbow_left", "knee_right", "knee_left"]
NPC_BONES = {"root": "root", "body": "body", "arm_right": "right_arm", "arm_left": "left_arm", "leg_right": "right_leg", "leg_left": "left_leg"}

GUARD = {   # fists up by the chin, knees soft, left foot forward, leaning in a little
    "root": (0, 0, 0), "body": (6, 0, 0),
    "arm_right": (-55, 0, 12), "arm_left": (-62, 0, -10),
    "leg_right": (10, 0, 2), "leg_left": (-12, 0, -2),
    "elbow_right": 100, "elbow_left": 105, "knee_right": 14, "knee_left": 18,
    "lift": 0.0,
}


def old(base=None, **changes):
    p = copy.deepcopy(base or GUARD)
    p.update(changes)
    return p


def blow(length, *keys, hold=0.08):
    """A blow: guard, the given (time, pose) keys; the last one is the hit, held for `hold`; then back to guard."""
    frames = [(0.0, old())]
    frames += list(keys)
    t, hit = keys[-1]
    frames.append((round(t + hold, 3), hit))
    frames.append((length, old()))
    return (length, frames)


# ================================================================== the eight plain combos (user, 22 Dec 2026: "make the
# plain hand combos nicer"). Authored for combo_engine: feet are planted, every blow starts where the last one ended, a hit
# lands within 3-4 ticks (quick clicking used to cut a kick before it arrived) and is held.
def hit(limb, length, *keys, end=STANCE, hold=0.1):
    """(limb R/L arm, r/l leg; length; (time, pose)... the last is the hit; the stance it closes in)"""
    return dict(limb=limb, length=length, keys=list(keys), end=end, hold=hold)


def jab(**more):
    return hit("L", 0.5, (0.05, pose(torso=(8, -4, 0), at=(0, 1.8, 0.6), L=C(-50, 12), eL=118)),
               (0.13, pose(hip=(0, 0, 38), torso=(12, 26, 0), at=(0, 2.0, -2.4), L=W(3, -2), eL=0, R=C(-60, 12), eR=130, fL=G(3, -7.5), **more)))


def cross(**more):
    return hit("R", 0.56, (0.05, pose(hip=(0, 0, 34), torso=(6, 18, 0), at=(0, 2.0, 0.4), R=C(-70, 20), eR=132)),
               (0.14, pose(hip=(0, 0, -28), torso=(17, -36, -4), at=(0, 2.8, -4.2), R=W(2, 1), eR=0, L=C(-64, 12), eL=128,
                           fL=G(3.2, -8), fR=G(-3.4, 4.5, 0.6))), hold=0.12)


BOXER = [
    jab(),
    cross(),
    hit("L", 0.58, (0.06, pose(hip=(0, 0, -20), torso=(10, -26, 4), at=(0, 2.6, -1), L=C(-20, 48, 90), eL=70, R=C(-60, 10), eR=130)),   # hook
        (0.15, pose(hip=(0, 0, 58), torso=(12, 44, -6), at=(0.6, 2.4, -2.2), L=W(2, 26, 90), eL=84, R=C(-58, 14), eR=130,
                    fL=G(3.4, -6), fR=G(-3.6, 5))), hold=0.12),
    hit("R", 0.66, (0.07, pose(hip=(0, 0, 40), torso=(26, 24, 8), at=(-0.6, 5.0, 0), R=C(-78, 14), eR=96, L=C(-52, 8), eL=120)),        # uppercut
        (0.16, pose(hip=(-6, 0, -32), torso=(-14, -30, -4), at=(0, 0.6, -2.4), R=W(62, 2), eR=34, L=C(-70, 16), eL=110,
                    fL=G(3, -5.5), fR=G(-3, 3, 1.5))), hold=0.16),
    hit("L", 0.6, (0.06, pose(hip=(0, 0, -10), torso=(20, -20, 0), at=(0.8, 4.0, 0), L=C(-52, 40, 40), eL=80, R=C(-54, 10), eR=132)),   # body shot
        (0.15, pose(hip=(0, 0, 52), torso=(28, 38, -10), at=(1, 5.0, -2.6), L=W(-16, 14, 60), eL=52, R=C(-54, 12), eR=132,
                    fL=G(4, -6.5), fR=G(-3.6, 5))), hold=0.12),
    hit("R", 0.85, (0.08, pose(hip=(0, 0, 44), torso=(-10, 34, 6), at=(0, 1.8, 1.6), R=C(22, 40), eR=96, L=W(0, -6), eL=30)),           # overhand
        (0.13, pose(hip=(0, 0, 4), torso=(6, 0, 0), at=(0, 2.2, -1.6), R=W(42, 20), eR=46, L=C(-30, 14), eL=80)),
        (0.18, pose(hip=(4, 0, -36), torso=(30, -44, -8), at=(0, 4.2, -5.6), R=W(-10, 0), eR=4, L=C(-80, 34), eL=70,
                    fL=G(3.4, -9.5), fR=G(-3, 5, 1))), hold=0.2),
]

ARMS_WIDE = dict(R=C(-34, 62), eR=34, L=C(-34, 62), eL=34)
LEAF = [
    hit("r", 0.62, (0.07, pose(hip=(0, 0, 6), torso=(4, 4, 0), at=(0.6, 1.2, -1), fR=H(0.2, 4.0, -4.4))),                               # snap kick
        (0.16, pose(hip=(-10, 0, -14), torso=(-10, -6, 0), at=(0.8, 0.9, -2.8), fR=K(14), R=C(-64, 34), eR=60, L=C(-46, 14), eL=110)),
        end=SOUTH, hold=0.13),
    hit("l", 0.68, (0.07, pose(SOUTH, hip=(0, 6, 10), torso=(6, -10, 0), at=(-0.6, 1.4, 0), fL=H(3.4, 5.5, 2.4))),                       # round kick, left
        (0.12, pose(SOUTH, hip=(0, 20, 50), torso=(0, -10, 10), at=(-1.2, 1.2, 0), fL=K(4, -52, 9), L=C(-60, 40), eL=50)),
        (0.18, pose(SOUTH, hip=(0, 32, 84), torso=(4, -22, 14), at=(-1.6, 1.0, -0.6), fL=K(10, 6), L=C(-74, 50), eL=26, R=C(-46, 10), eR=122)),
        hold=0.14),
    hit("r", 0.84, (0.08, pose(face=70, hip=(0, 0, 10), torso=(26, 10, 0), at=(0, 5.6, 0), fR=G(-6, 4), fL=G(1.6, 0), **ARMS_WIDE)),      # spinning sweep
        (0.16, pose(face=190, hip=(0, 0, 0), torso=(32, 0, 0), at=(0, 6.6, 0), fR=G(-9.4, 1), fL=G(1.2, 0), **ARMS_WIDE)),
        (0.23, pose(face=276, hip=(0, 0, 0), torso=(30, 0, 8), at=(0, 6.8, 0), fR=G(-11.4, 0), fL=G(1.2, 0), **ARMS_WIDE)),
        end=pose(face=360), hold=0.1),
    hit("r", 0.72, (0.08, pose(torso=(30, 0, 0), at=(0, 5.6, 0), R=C(-60, 34), eR=60, L=C(-60, 34), eL=60, fR=G(-2.6, 3))),               # rising kick
        (0.18, pose(hip=(-26, 0, 0), torso=(-16, 0, 0), at=(0, -1.2, -1.6), fR=K(64, 0), fL=G(1.6, -1, 1.2), R=C(-86, 46), eR=16, L=C(-86, 46), eL=16)),
        end=SOUTH, hold=0.16),
    hit("l", 0.78, (0.12, pose(SOUTH, hip=(-14, 0, 6), torso=(-12, 0, 0), at=(0, -2.6, -1.4), fL=K(82, 0), fR=H(0, 9, 3), **ARMS_WIDE)),   # axe kick
        (0.2, pose(SOUTH, hip=(8, 0, 10), torso=(26, 0, 0), at=(0, 0.6, -3.4), fL=K(-14, 0), fR=G(-2, 1), R=C(-60, 60), eR=20, L=C(-60, 60), eL=20)),
        hold=0.14),
    hit("r", 1.0, (0.1, pose(hip=(0, 0, 60), torso=(16, 22, 0), at=(0, 4.6, 0), R=C(-60, 50), eR=40, L=C(-20, 30), eL=60)),               # leaf hurricane
        (0.18, pose(face=-30, hip=(0, -18, -10), torso=(0, 10, -8), at=(0, -3.4, -1), fR=K(10, 58, 9), fL=H(0, 8, 3), **ARMS_WIDE)),
        (0.25, pose(face=-60, hip=(0, -34, -26), torso=(4, 24, -14), at=(0.6, -4.6, -2.4), fR=K(24, -4), fL=H(1, 6, 4), R=C(-70, 56), eR=14,
                    L=C(-40, 10), eL=110)), hold=0.2),
]

KNEE = H(0, 4.6, -2.6)
THAI = [
    jab(),
    hit("R", 0.6, (0.06, pose(hip=(0, 0, 36), torso=(4, 26, 4), at=(0, 1.8, 0.6), R=C(0, 60, 90), eR=140)),                              # elbow
        (0.15, pose(hip=(0, 0, -36), torso=(16, -46, -6), at=(0, 2.6, -4.4), R=W(6, 6, 90), eR=146, L=C(-56, 10), eL=126, fL=G(3.2, -8),
                    fR=G(-3, 3.4, 0.8))), hold=0.14),
    hit("r", 0.66, (0.07, pose(torso=(4, 0, 0), at=(0, 1.2, -0.6), R=W(16, 8), eR=40, L=W(16, 8), eL=40, fR=G(-2.8, 5, 1.5))),            # clinch knee
        (0.16, pose(hip=(-8, 0, -14), torso=(26, 0, 0), at=(0, 0.2, -3.6), R=W(-22, 6), eR=104, L=W(-22, 6), eL=104, fR=KNEE, fL=G(1.8, -2, 0.8))),
        end=SOUTH, hold=0.13),
    hit("l", 0.8, (0.08, pose(SOUTH, torso=(18, 0, 0), at=(0, 4.6, 0), R=C(-60, 30), eR=60, L=C(-60, 30), eL=60)),                        # flying knee
        (0.19, pose(SOUTH, hip=(-6, 0, 16), torso=(12, 0, 0), at=(0, -5.6, -4.4), fL=H(0, 3.6, -3), fR=H(0, 9, 5.6), R=W(20, 14), eR=70,
                    L=C(-86, 40), eL=30)), hold=0.16),
    hit("r", 0.8, (0.08, pose(hip=(0, 0, 0), torso=(12, 0, 0), at=(0, 1.0, 0), fR=H(0.2, 3.2, -3.8), R=C(-50, 10), eR=120)),              # push kick
        (0.18, pose(hip=(-20, 0, -20), torso=(-12, -8, 0), at=(0, 1.0, -4), fR=K(6), fL=G(2, -2.4), R=C(-70, 44), eR=30, L=C(-20, 8), eL=70)), hold=0.2),
]

# gentle fist: low and wide, open palms
PALM_STANCE = pose(hip=(0, 0, 30), at=(0, 3.6, 0), torso=(8, 6, 0), fL=G(4.2, -7), fR=G(-4.6, 6.4), L=C(4, 4), eL=34, R=C(-52, 6), eR=92)
PALM_SOUTH = pose(hip=(0, 0, -30), at=(0, 3.6, 0), torso=(8, -6, 0), fL=G(4.6, 6.4), fR=G(-4.2, -7), R=C(4, 4), eR=34, L=C(-52, 6), eL=92)
PALM = [
    hit("R", 0.56, (0.05, pose(PALM_STANCE, hip=(0, 0, 40), torso=(8, 18, 0), R=C(-60, 26), eR=110)),
        (0.14, pose(PALM_SOUTH, hip=(0, 0, -38), torso=(12, -32, 0), at=(0, 4.0, -2.6), R=W(4), eR=0, L=C(-70, 20), eL=100)), end=PALM_SOUTH, hold=0.13),
    hit("L", 0.56, (0.05, pose(PALM_SOUTH, hip=(0, 0, -40), torso=(8, -18, 0), L=C(-60, 26), eL=110)),
        (0.14, pose(PALM_STANCE, hip=(0, 0, 38), torso=(12, 32, 0), at=(0, 4.0, -2.6), L=W(4), eL=0, R=C(-70, 20), eR=100)), end=PALM_STANCE, hold=0.13),
    hit("R", 0.64, (0.07, pose(PALM_STANCE, hip=(0, 0, 50), torso=(24, 20, 6), at=(0, 5.4, 0), R=C(-84, 20), eR=40, L=C(-30, 30), eL=80)),    # rising palm
        (0.16, pose(PALM_SOUTH, hip=(-4, 0, -30), torso=(-12, -26, 0), at=(0, 2.4, -2.6), R=W(54), eR=6, L=C(-80, 40), eL=30)), end=PALM_SOUTH, hold=0.15),
    hit("L", 0.6, (0.06, pose(PALM_SOUTH, hip=(0, 0, -30), torso=(10, -22, 0), at=(0, 4.4, 0), L=C(10, 40), eL=100)),                         # low palm
        (0.15, pose(PALM_STANCE, hip=(0, 0, 42), torso=(32, 32, 0), at=(0, 6.0, -3), L=W(-26), eL=0, R=C(-30, 64), eR=20)), end=PALM_STANCE, hold=0.13),
    hit("R", 0.86, (0.09, pose(PALM_STANCE, face=110, hip=(0, 0, 0), torso=(8, 0, 0), at=(0, 4.0, 0), fL=G(3, -3), fR=G(-3, 3), R=W(0, 80), eR=10, L=C(-10, 70), eL=10)),   # the turning palm
        (0.16, pose(PALM_STANCE, face=230, hip=(0, 0, 0), torso=(8, 10, 0), at=(0, 4.2, 0), fL=G(3, -3), fR=G(-3, 3), R=C(0, 60), eR=10, L=C(-10, 70), eL=10)),
        (0.24, pose(PALM_SOUTH, face=360, hip=(0, 0, -40), torso=(12, -34, 0), at=(0, 4.4, -3), R=W(2), eR=0, L=C(-16, 70), eL=10)),
        end=pose(PALM_STANCE, face=360), hold=0.13),
    hit("R", 1.0, (0.1, pose(PALM_STANCE, hip=(0, 0, 0), torso=(-8, 0, 0), at=(0, 3.4, 2.4), R=C(-74, 24), eR=122, L=C(-74, 24), eL=122)),      # both palms
        (0.2, pose(PALM_STANCE, hip=(4, 0, 0), torso=(26, 0, 0), at=(0, 5.0, -5.6), fL=G(3.6, -10), fR=G(-4, 5.5), R=W(2, 3), eR=0, L=W(2, 3), eL=0)),
        end=PALM_STANCE, hold=0.24),
]

KICK = [
    hit("r", 0.62, (0.06, pose(hip=(0, -4, 20), torso=(6, 10, 0), at=(0.8, 1.8, 0), fR=H(-3, 7, 3))),                                          # low kick
        (0.15, pose(hip=(0, -14, -56), torso=(8, 26, -6), at=(1.4, 1.8, -1.6), fR=K(-30, -6), fL=G(2.4, -3.4), R=C(-78, 46), eR=26, L=C(-44, 10), eL=116)),
        end=SOUTH, hold=0.12),
    hit("l", 0.68, (0.06, pose(SOUTH, hip=(0, 8, 14), torso=(4, -10, 0), at=(-0.8, 1.4, 0), fL=H(4, 5, 2))),                                   # middle kick
        (0.12, pose(SOUTH, hip=(0, 24, 56), torso=(2, -20, 8), at=(-1.4, 1.2, 0), fL=K(8, -50, 9), L=C(-70, 40), eL=40)),
        (0.17, pose(SOUTH, hip=(0, 38, 88), torso=(4, -30, 16), at=(-1.8, 1.0, -0.8), fL=K(16, 6), L=C(-80, 50), eL=20, R=C(-44, 10), eR=122)), hold=0.14),
    cross(),
    hit("r", 0.92, (0.08, pose(face=90, hip=(0, 0, 10), torso=(12, 16, 0), at=(0, 2.6, 0), fL=G(1.8, 0), fR=G(-3, 1, 1))),                      # spinning back kick
        (0.16, pose(face=165, hip=(0, 0, 0), torso=(18, 10, 0), at=(0, 1.6, -0.6), fL=G(1.8, 0), fR=H(0, 5, -2.6), R=C(-50, 16), eR=110, L=C(-50, 16), eL=110)),
        (0.23, pose(face=214, hip=(24, 0, 0), torso=(16, 22, 0), at=(0, 1.0, -2.6), fL=G(1.8, 0), fR=K(8, 0), R=C(-70, 40), eR=50, L=C(-50, 16), eL=110)),
        end=pose(face=360), hold=0.15),
    hit("r", 0.95, (0.09, pose(torso=(20, 0, 0), at=(0, 5.0, 0), R=C(-70, 40), eR=30, L=C(-70, 40), eL=30)),                                  # jumping front kick
        (0.15, pose(hip=(-6, 0, 10), torso=(4, 0, 0), at=(0, -4.6, -2), fL=H(0, 3.8, -4), fR=H(0, 6, -1), **ARMS_WIDE)),
        (0.22, pose(hip=(-20, 0, -8), torso=(-4, 0, 0), at=(0, -5.4, -4.6), fR=K(22), fL=H(0, 6.5, 3), R=C(-80, 50), eR=20, L=C(-40, 20), eL=90)),
        end=SOUTH, hold=0.2),
]

BRAWL = [
    hit("R", 0.68, (0.08, pose(hip=(0, 0, 56), torso=(0, 38, 8), at=(0, 2.0, 1.8), R=C(6, 78, 90), eR=36, L=C(-30, 10), eL=90)),               # haymaker
        (0.17, pose(hip=(0, 0, -46), torso=(20, -44, -10), at=(0, 3.4, -4.6), R=W(2, 12, 90), eR=30, L=C(-80, 40), eL=50, fL=G(3.6, -8.6),
                    fR=G(-3, 4, 1))), hold=0.14),
    hit("L", 0.66, (0.07, pose(hip=(0, 0, -34), torso=(6, -36, 0), at=(0, 2.4, 0), L=C(10, -30, 90), eL=110, R=C(-60, 30), eR=80)),              # back fist
        (0.16, pose(hip=(0, 0, 46), torso=(8, 42, 6), at=(0, 2.4, -3.2), L=W(8, 2, 90), eL=6, R=C(-70, 40), eR=60, fL=G(3.4, -7.4))), hold=0.13),
    hit("R", 0.7, (0.08, pose(hip=(0, 0, 20), torso=(24, 10, 0), at=(0, 5.2, 1), R=C(-80, 20), eR=90, L=C(-80, 20), eL=90)),                    # two-fist lift
        (0.17, pose(hip=(-8, 0, -6), torso=(-18, 0, 0), at=(0, 0.4, -3), R=W(50, 5), eR=40, L=W(50, 5), eL=40, fL=G(2.8, -5.4), fR=G(-2.8, 2.6, 1.4))), hold=0.15),
    hit("R", 0.66, (0.06, pose(hip=(0, 0, -6), torso=(-16, 0, 0), at=(0, 1.8, 1.4), R=W(6, 20), eR=70, L=W(6, 20), eL=70)),                     # headbutt
        (0.15, pose(hip=(12, 0, 0), torso=(38, 0, 0), at=(0, 2.6, -4.4), R=C(-60, 24), eR=110, L=C(-60, 24), eL=110, fL=G(3, -8))), hold=0.14),
    hit("R", 1.05, (0.1, pose(torso=(16, 0, 0), at=(0, 4.8, 0), R=C(-70, 20), eR=70, L=C(-70, 20), eL=70)),                                    # both fists down
        (0.17, pose(hip=(-14, 0, 0), torso=(-20, 0, 0), at=(0, -5.4, -1.4), fR=H(0, 7, 4), fL=H(0, 7, 4), R=C(84, 6), eR=50, L=C(84, 6), eL=50)),
        (0.25, pose(hip=(10, 0, 0), torso=(42, 0, 0), at=(0, 6.2, -4), fL=G(4, -7), fR=G(-4, 2.4), R=W(-34, -4), eR=6, L=W(-34, -4), eL=6)), hold=0.24),
]

SPIN = [
    cross(),
    hit("R", 0.84, (0.08, pose(face=90, hip=(0, 0, 10), torso=(10, 20, 0), at=(0, 2.6, -0.6), fL=G(2, -1), fR=G(-2.6, 2, 1), R=C(-40, -10, 90), eR=110)),     # spinning back fist
        (0.15, pose(face=190, hip=(0, 0, 0), torso=(8, 14, 0), at=(0, 2.6, -1.4), fL=G(2.6, -1.6), fR=G(-2.8, 2), R=C(-10, 30, 90), eR=80)),
        (0.22, pose(face=262, hip=(0, 0, 0), torso=(6, 6, 6), at=(0, 2.6, -2.8), fL=G(3.4, 0), fR=G(-4.4, 0), R=W(4), eR=0, L=C(-60, 40), eL=70)),
        end=pose(face=360), hold=0.12),
    hit("r", 0.88, (0.08, pose(face=80, hip=(0, 0, 10), torso=(30, 8, 0), at=(0, 6.0, 0), fL=G(1.4, 0), fR=G(-6, 3), **ARMS_WIDE)),                            # low sweep
        (0.16, pose(face=195, hip=(0, 0, 0), torso=(34, 0, 0), at=(0, 6.8, 0), fL=G(1.2, 0), fR=G(-9.6, 1), **ARMS_WIDE)),
        (0.23, pose(face=276, hip=(0, 0, 0), torso=(30, 0, 8), at=(0, 6.8, 0), fL=G(1.2, 0), fR=G(-11.4, 0), **ARMS_WIDE)),
        end=pose(face=360, at=(0, 4, 0)), hold=0.1),
    hit("r", 1.1, (0.09, pose(face=80, hip=(0, 0, 10), torso=(14, 10, 0), at=(0, 3.0, 0), fL=G(1.6, 0), fR=H(-1, 9, 2), R=C(-40, 10), eR=110, L=C(-40, 10), eL=110)),   # tornado kick
        (0.18, pose(face=200, hip=(0, -10, 0), torso=(4, 0, 0), at=(0, -5.0, -1.4), fL=H(0, 7, 2), fR=H(-1, 6, 1), R=C(-50, 10), eR=110, L=C(-50, 10), eL=110)),
        (0.29, pose(face=290, hip=(0, -36, 0), torso=(4, 14, -14), at=(0, -6.4, -3), fL=H(0, 6, 4), fR=K(18, -4), R=C(-60, 60), eR=16, L=C(-40, 20), eL=90)),
        end=pose(face=360), hold=0.2),
]

SKY = [
    hit("r", 0.78, (0.08, pose(torso=(22, 0, 0), at=(0, 5.2, 0), R=C(-86, 30), eR=30, L=C(-86, 30), eL=30)),                                   # rising knee
        (0.19, pose(hip=(-8, 0, -12), torso=(10, 0, 0), at=(0, -6.4, -4.4), fR=H(0, 3.6, -3), fL=H(0, 9.4, 5.4), L=W(26, 16), eL=60, R=C(-84, 40), eR=30)),
        end=SOUTH, hold=0.16),
    hit("l", 0.92, (0.08, pose(SOUTH, hip=(0, 0, 30), torso=(16, 0, 0), at=(0, 5.0, 0))),                                                      # flying side kick
        (0.15, pose(SOUTH, hip=(0, 14, 66), torso=(0, -20, 6), at=(0, -5.0, -2), fL=H(0, 4, -3), fR=H(0, 7, 2))),
        (0.22, pose(SOUTH, hip=(0, 34, 86), torso=(4, -34, 14), at=(0, -6.0, -6), fL=K(4), fR=H(-1, 5, 2.4), L=C(-60, 40), eL=20, R=C(-40, 12), eR=120)),
        hold=0.2),
    hit("r", 0.86, (0.13, pose(hip=(-16, 0, 0), torso=(-14, 0, 0), at=(0, -5.8, -1), fR=K(80), fL=H(0, 9, 3.4), **ARMS_WIDE)),                    # falling axe
        (0.22, pose(hip=(8, 0, -8), torso=(26, 0, 0), at=(0, 1.0, -3.6), fR=K(-12), fL=G(2, 1), R=C(-60, 60), eR=20, L=C(-60, 60), eL=20)),
        end=SOUTH, hold=0.15),
    hit("R", 1.15, (0.14, pose(hip=(-6, 0, 40), torso=(-12, 30, 0), at=(0, -7.6, -1), fR=H(0, 6, 4), fL=H(0, 5, -2), R=C(60, 30), eR=90, L=W(-10, 0), eL=20)),   # ground punch
        (0.25, pose(hip=(12, 0, -16), torso=(46, -26, 0), at=(0, 6.8, -3), fL=G(3.6, -7), fR=G(-3.4, 5.4, 1), R=W(-58, 0), eR=0, L=C(-40, 74), eL=16)), hold=0.3),
]

COMBOS = [("boxer", BOXER), ("leaf", LEAF), ("thai", THAI), ("palm", PALM), ("kick", KICK), ("brawl", BRAWL), ("spin", SPIN), ("sky", SKY)]


# blows of the first version the specials below still use
OLD_SPIN_HEEL = (1.0, [(0.0, old()),
           (0.24, old(root=(0, 140, 0), body=(10, 0, 0), leg_right=(-30, 0, 20), knee_right=110)),
           (0.44, old(root=(0, 262, 0), body=(6, 0, 22), leg_right=(-8, 0, 84), knee_right=0, arm_right=(-30, 0, 50),
                       arm_left=(-30, 0, -50))),                                                                           # heel lands
           (0.58, old(root=(0, 274, 0), body=(6, 0, 22), leg_right=(-8, 0, 84), knee_right=0, arm_right=(-30, 0, 50),
                       arm_left=(-30, 0, -50))),
           (1.0, old(root=(0, 360, 0)))])
OLD_KNEE = blow(0.7, (0.14, old(knee_right=60, knee_left=64, lift=-2.4, body=(14, 0, 0))),
         (0.32, old(body=(16, 0, 0), leg_left=(-112, 0, 0), knee_left=130, leg_right=(20, 0, 2), knee_right=60,
                     arm_right=(-120, 0, 20), arm_left=(-30, 0, -40), lift=6.0)), hold=0.14)
OLD_AXE = blow(0.8, (0.2, old(body=(-14, 0, 0), leg_right=(-160, 0, 8), knee_right=0, lift=4.0, arm_right=(-30, 0, 50), arm_left=(-30, 0, -50))),
         (0.38, old(body=(24, 0, 0), leg_right=(-50, 0, 6), knee_right=0, knee_left=40, lift=0.5)))


# ================================================================== specials (user, 3 Dec 2026: "10 more, with Shift, Ctrl
# and Alt: a dash forward, a jumping blow, an axe kick down from the air"). Picked by what the player is doing when the
# blow starts (client/ClientAnimeJump.special); the order here is MeleeCombo's sets 8..17.
ARMS_OUT = dict(arm_right=(-40, 0, 50), arm_left=(-40, 0, -50), elbow_right=20, elbow_left=20)

# 9 air, falling: axe kick down, then a stomp
DROP = [
    blow(0.62, (0.14, old(body=(-16, 0, 0), leg_right=(-150, 0, 6), knee_right=0, knee_left=40, lift=3.0, **ARMS_OUT)),
         (0.3, old(body=(26, 0, 0), leg_right=(-40, 0, 6), knee_right=0, knee_left=50, lift=-0.5, **ARMS_OUT)), hold=0.12),
    blow(0.7, (0.14, old(leg_right=(-70, 0, 4), knee_right=110, knee_left=40, lift=2.5)),
         (0.3, old(body=(20, 0, 0), leg_right=(10, 0, 2), knee_right=0, knee_left=70, arm_right=(-20, 0, 30),
                    arm_left=(-20, 0, -30), elbow_right=10, elbow_left=10, lift=-2.0)), hold=0.14),
]
# 10 air, rising: jumping knee, then a double hammer in the air
RISE = [
    blow(0.62, (0.12, old(knee_right=70, knee_left=70, lift=1.5)),
         (0.28, old(body=(12, 0, 0), leg_right=(-115, 0, 0), knee_right=130, leg_left=(25, 0, -2), knee_left=60,
                     arm_right=(-60, 0, 20), elbow_right=110, arm_left=(-100, 0, -10), elbow_left=90, lift=5.0)), hold=0.12),
    blow(0.72, (0.16, old(body=(-12, 0, 0), arm_right=(-170, 0, 10), arm_left=(-170, 0, -10), elbow_right=30, elbow_left=30,
                           knee_right=50, knee_left=50, lift=4.0)),
         (0.32, old(body=(30, 0, 0), arm_right=(-60, 0, 10), arm_left=(-60, 0, -10), elbow_right=6, elbow_left=6,
                     knee_right=60, knee_left=60, lift=1.0)), hold=0.14),
]
# 11 air + Shift: meteor heel, then both feet down
METEOR = [
    (0.9, [(0.0, old()),
           (0.2, old(root=(40, 0, 0), knee_right=120, knee_left=120, arm_right=(-120, 0, 20), arm_left=(-120, 0, -20),
                      elbow_right=120, elbow_left=120, lift=5.0)),
           (0.4, old(body=(-10, 0, 0), leg_right=(-170, 0, 6), knee_right=0, leg_left=(20, 0, -2), knee_left=40, lift=6.0, **ARMS_OUT)),
           (0.56, old(body=(30, 0, 0), leg_right=(-30, 0, 6), knee_right=0, leg_left=(20, 0, -2), knee_left=50, lift=1.0, **ARMS_OUT)),
           (0.7, old(body=(30, 0, 0), leg_right=(-30, 0, 6), knee_right=0, leg_left=(20, 0, -2), knee_left=50, lift=1.0, **ARMS_OUT)),
           (0.9, old())]),
    blow(0.8, (0.16, old(leg_right=(-60, 0, 4), leg_left=(-60, 0, -4), knee_right=120, knee_left=120, lift=4.0)),
         (0.34, old(body=(14, 0, 0), leg_right=(6, 0, 4), leg_left=(6, 0, -4), knee_right=0, knee_left=0,
                     arm_right=(-150, 0, 30), arm_left=(-150, 0, -30), elbow_right=10, elbow_left=10, lift=-1.6)), hold=0.14),
]
# 12 air + Ctrl: front kick, tornado kick, falling axe kick
TORNADO = [
    blow(0.52, (0.1, old(leg_right=(-80, 0, 0), knee_right=110, lift=3.0)),
         (0.22, old(body=(-8, 0, 0), leg_right=(-95, 0, 0), knee_right=0, knee_left=50, lift=3.5)), hold=0.1),
    (0.9, [(0.0, old()),
           (0.24, old(root=(0, 140, 0), knee_right=80, knee_left=80, lift=4.5)),
           (0.44, old(root=(0, 262, 0), body=(6, 0, 22), leg_right=(-8, 0, 84), knee_right=0, knee_left=60, lift=5.0, **ARMS_OUT)),
           (0.56, old(root=(0, 274, 0), body=(6, 0, 22), leg_right=(-8, 0, 84), knee_right=0, knee_left=60, lift=5.0, **ARMS_OUT)),
           (0.9, old(root=(0, 360, 0), lift=2.0))]),
    OLD_AXE,
]
# 13 Ctrl: dash punch, shoulder ram, push kick
DASH = [
    blow(0.5, (0.08, old(body=(20, 10, 0), knee_right=40, knee_left=50, lift=-1.2)),
         (0.18, old(body=(30, -36, 0), arm_right=(-100, 0, 4), elbow_right=2, leg_right=(40, 0, 2), knee_right=0,
                     leg_left=(-40, 0, -2), knee_left=60, lift=-1.6)), hold=0.12),
    blow(0.56, (0.1, old(body=(16, 30, 0), arm_left=(-80, 60, -20), elbow_left=140)),
         (0.22, old(body=(24, 50, 0), arm_left=(-90, 30, -60), elbow_left=150, leg_left=(-30, 0, -2), knee_left=40,
                     knee_right=30, lift=-1.0)), hold=0.12),
    blow(0.75, (0.14, old(body=(-6, 0, 0), leg_right=(-90, 0, 0), knee_right=120)),
         (0.28, old(body=(-14, 0, 0), leg_right=(-100, 0, 2), knee_right=0, arm_right=(-40, 0, 30), arm_left=(-70, 0, -20))), hold=0.14),
]
# 14 Shift: low jab, crouching leg sweep, rising uppercut
SWEEP = [
    blow(0.55, (0.08, old(knee_right=70, knee_left=70, lift=-3.0)),
         (0.2, old(body=(24, 20, 0), arm_left=(-80, 0, -4), elbow_left=4, knee_right=80, knee_left=80, lift=-3.4)), hold=0.1),
    (0.95, [(0.0, old()),
            (0.2, old(root=(0, 140, 0), body=(30, 0, 0), leg_right=(-20, 0, 60), knee_right=20, knee_left=130, lift=-5.0)),
            (0.42, old(root=(0, 262, 0), body=(40, 0, 0), leg_right=(-10, 0, 80), knee_right=0, knee_left=130,
                        arm_right=(-60, 0, 30), arm_left=(-20, 0, -40), lift=-6.0)),
            (0.54, old(root=(0, 274, 0), body=(40, 0, 0), leg_right=(-10, 0, 80), knee_right=0, knee_left=130,
                        arm_right=(-60, 0, 30), arm_left=(-20, 0, -40), lift=-6.0)),
            (0.95, old(root=(0, 360, 0)))]),
    blow(0.7, (0.1, old(body=(20, -10, 0), arm_right=(-20, 0, 10), elbow_right=120, knee_right=80, knee_left=80, lift=-3.0)),
         (0.26, old(body=(-16, -30, 0), arm_right=(-170, 0, 6), elbow_right=30, knee_right=0, knee_left=0, lift=2.5)), hold=0.14),
]
# 15 Alt: parry and palm, double palm burst
COUNTER = [
    blow(0.7, (0.14, old(body=(-12, -20, 0), arm_left=(-100, 40, -10), elbow_left=60, leg_right=(30, 0, 2), knee_left=30)),
         (0.3, old(body=(26, -30, 0), arm_right=(-95, 0, 4), elbow_right=0, arm_left=(-30, 0, -20), elbow_left=40,
                    leg_right=(30, 0, 2), knee_right=0, knee_left=40, lift=-1.2)), hold=0.14),
    blow(0.85, (0.18, old(body=(-6, 0, 0), arm_right=(-40, 0, 30), arm_left=(-40, 0, -30), elbow_right=120, elbow_left=120,
                           knee_right=40, knee_left=40, lift=-1.6)),
         (0.34, old(body=(20, 0, 0), arm_right=(-92, 0, 6), arm_left=(-92, 0, -6), elbow_right=0, elbow_left=0,
                     leg_right=(30, 0, 2), knee_left=50, lift=-1.4)), hold=0.16),
]
# 16 Ctrl + Shift: sliding kick, kip-up kick
SLIDE = [
    blow(0.8, (0.12, old(root=(-30, 0, 0), body=(16, 0, 0), leg_left=(-50, 0, -4), knee_left=0, leg_right=(30, 0, 4),
                          knee_right=110, lift=-4.0)),
         (0.3, old(root=(-45, 0, 0), body=(20, 0, 0), leg_left=(-50, 0, -4), knee_left=0, leg_right=(40, 0, 4), knee_right=120,
                    arm_right=(30, 0, 40), arm_left=(-40, 0, -30), lift=-7.0)), hold=0.2),
    blow(0.75, (0.14, old(root=(-30, 0, 0), leg_right=(-120, 0, 4), knee_right=0, lift=-4.0)),
         (0.3, old(body=(-10, 0, 0), leg_right=(-110, 0, 2), knee_right=0, knee_left=30, lift=1.0)), hold=0.14),
]
# 17 Ctrl + Alt: superman punch, flying knee
DASHKNEE = [
    blow(0.75, (0.16, old(body=(-10, 20, 0), leg_right=(-60, 0, 2), knee_right=110, arm_right=(-30, 0, 20), elbow_right=100, lift=3.0)),
         (0.34, old(body=(30, -40, 0), arm_right=(-100, 0, 4), elbow_right=0, leg_right=(40, 0, 2), knee_right=20,
                     leg_left=(-20, 0, -2), knee_left=40, lift=3.5)), hold=0.14),
    OLD_KNEE,
]
# 18 Shift + Alt: chin palm, crescent kick, rising dragon uppercut
DRAGON = [
    blow(0.5, (0.08, old(body=(10, 10, 0))),
         (0.18, old(body=(6, -20, 0), arm_right=(-150, 0, 6), elbow_right=10, knee_left=30)), hold=0.1),
    blow(0.7, (0.14, old(leg_right=(-40, 0, 30), knee_right=60)),
         (0.3, old(body=(-14, 0, 0), leg_right=(-150, 0, -10), knee_right=0, knee_left=30, **ARMS_OUT)), hold=0.12),
    blow(0.95, (0.14, old(body=(24, 0, 0), arm_right=(-10, 0, 10), elbow_right=120, knee_right=80, knee_left=80, lift=-3.0)),
         (0.36, old(body=(-20, -10, 0), arm_right=(-178, 0, 4), elbow_right=0, arm_left=(-20, 0, -30), leg_left=(20, 0, -2),
                     knee_left=80, knee_right=10, lift=8.0)), hold=0.18),
]

COMBOS += [("drop", DROP), ("rise", RISE), ("meteor", METEOR), ("tornado", TORNADO), ("dash", DASH), ("sweep", SWEEP),
           ("counter", COUNTER), ("slide", SLIDE), ("dashknee", DASHKNEE), ("dragon", DRAGON)]


# ================================================================== taijutsu moves (user, 3 Dec 2026: "teleport, escape,
# anime-like; any number of blows"): MeleeCombo picks these itself, sets 18..21.
# 19 Shunshin: appears crouched behind the foe and drives one straight blow into its back
SHUNSHIN = [
    (0.62, [(0.0, old(body=(30, 0, 0), knee_right=100, knee_left=100, arm_right=(-20, 0, 20), elbow_right=120, lift=-4.0)),
            (0.08, old(body=(30, 10, 0), knee_right=90, knee_left=95, arm_right=(-10, 0, 14), elbow_right=130, lift=-3.6)),
            (0.22, old(body=(32, -42, 0), arm_right=(-100, 0, 4), elbow_right=0, arm_left=(-30, 0, -30), elbow_left=60,
                        leg_right=(36, 0, 2), knee_right=0, leg_left=(-34, 0, -2), knee_left=50, lift=-1.6)),
            (0.36, old(body=(32, -42, 0), arm_right=(-100, 0, 4), elbow_right=0, arm_left=(-30, 0, -30), elbow_left=60,
                        leg_right=(36, 0, 2), knee_right=0, leg_left=(-34, 0, -2), knee_left=50, lift=-1.6)),
            (0.62, old())]),
]
# 20 Kawarimi: out of the smoke behind the attacker, a back elbow, then a spinning heel
KAWARIMI = [
    blow(0.5, (0.08, old(body=(4, 40, 0), arm_right=(-80, 0, 40), elbow_right=140)),
         (0.18, old(body=(10, -30, 0), arm_right=(-60, -60, 60), elbow_right=150, knee_left=30)), hold=0.1),
    OLD_SPIN_HEEL,
]
# 21 escape: a crouch, then a hop two blocks back (ClientAnimeJump.lunge) with a push kick held out front to keep the
# foe off, landing back in guard. No somersault (user, 3 Dec: "the upside-down flip still looks silly and unreadable").
ESCAPE = [
    (0.72, [(0.0, old()),
            (0.08, old(body=(14, 0, 0), knee_right=70, knee_left=70, lift=-2.5)),
            (0.24, old(body=(-12, 0, 0), leg_right=(-95, 0, 4), knee_right=0, leg_left=(20, 0, -2), knee_left=80, lift=4.0)),
            (0.38, old(body=(-12, 0, 0), leg_right=(-95, 0, 4), knee_right=0, leg_left=(20, 0, -2), knee_left=80, lift=3.4)),
            (0.56, old(body=(8, 0, 0), knee_right=50, knee_left=55, lift=-1.5)),
            (0.72, old())]),
]
# 22 Lion Combo (Shishi Rendan): in the air under a foe already flying: knee, heel, then both fists down to slam it
LION = [
    blow(0.5, (0.08, old(knee_right=60, knee_left=60, lift=3.0)),
         (0.2, old(body=(10, 0, 0), leg_right=(-110, 0, 0), knee_right=130, leg_left=(20, 0, -2), knee_left=50,
                    arm_right=(-70, 0, 30), arm_left=(-70, 0, -30), lift=4.5)), hold=0.1),
    blow(0.55, (0.1, old(body=(-14, 0, 0), leg_left=(-160, 0, -6), knee_left=0, lift=5.0, **ARMS_OUT)),
         (0.24, old(body=(24, 0, 0), leg_left=(-50, 0, -6), knee_left=0, knee_right=50, lift=4.0, **ARMS_OUT)), hold=0.1),
    blow(0.9, (0.2, old(root=(20, 0, 0), body=(-20, 0, 0), arm_right=(-175, 0, 10), arm_left=(-175, 0, -10),
                         elbow_right=10, elbow_left=10, knee_right=70, knee_left=70, lift=5.0)),
         (0.4, old(root=(16, 0, 0), body=(22, 0, 0), arm_right=(-100, 0, 8), arm_left=(-100, 0, -8), elbow_right=0, elbow_left=0,
                    knee_right=40, knee_left=40, lift=1.0)), hold=0.2),
]

COMBOS += [("shunshin", SHUNSHIN), ("kawarimi", KAWARIMI), ("escape", ESCAPE), ("lion", LION)]


AIR = {9, 10, 11, 12, 21, 22}   # specials thrown in the air
LIMB_CODE = {"arm_right": "R", "arm_left": "L", "leg_right": "r", "leg_left": "l"}
POSE_JAVA = os.path.join(ROOT, "src", "main", "java", "org", "narutoshinobinations", "mod", "client", "ShinobiComboPose.java")


def limb(hit):
    """The limb that strikes: a leg thrust out (forward or to the side, straight) or a knee driven high is a kick; else the
    arm moved furthest from the guard. Stance shifts and arms thrown out for balance do not count."""
    def kicks(b, bend):
        x, z = hit[b][0], abs(hit[b][2])
        return (x <= -30 and hit[bend] <= 30) or x <= -100 or (z >= 40 and hit[bend] <= 30)
    legs = [b for b, bend in (("leg_right", "knee_right"), ("leg_left", "knee_left")) if kicks(b, bend)]
    if legs:
        return max(legs, key=lambda b: abs(hit[b][0]) + abs(hit[b][2]))

    def score(b):
        bend = "elbow_right" if b == "arm_right" else "elbow_left"
        return abs(hit[b][0] - GUARD[b][0]) + abs(hit[b][2] - GUARD[b][2]) + 0.4 * abs(hit[bend] - GUARD[bend])
    return max(("arm_right", "arm_left"), key=score)


def ready(blows):
    """Every blow of a style as (limb, hit time, baked frames, length)."""
    out, before = [], solve(STANCE)
    for b in blows:
        if isinstance(b, dict):
            keys = [(0.0, before)] + [(t, solve(p)) for t, p in b["keys"]] + [(b["length"], solve(b["end"]))]
            at, hold, length, code = len(keys) - 2, b["hold"], b["length"], b["limb"]
            before = solve(dict(b["end"], face=0))
        else:   # a special: its windup quickened so the hit lands within 4-5 ticks
            length, frames = b
            t_hit = frames[-3][0]
            quick = min(1, 0.21 / t_hit)
            keys = [(t * quick if t <= t_hit else t - t_hit * (1 - quick), solve(STANCE) if p == GUARD else legacy(p)) for t, p in frames]
            hold, length = keys[-2][0] - keys[-3][0], round(length - t_hit * (1 - quick), 3)
            keys[-1] = (length, keys[-1][1])
            code = LIMB_CODE[limb(frames[-3][1])]
            del keys[-2]
            at = len(keys) - 2
        assert all(keys[i][0] < keys[i + 1][0] for i in range(len(keys) - 1)), keys
        out.append((code, keys[at][0], bake(keys, at, hold, length, code), length))
    return out


def aim(code, frames, t_hit):
    """How far the striking limb points above (+) or below (-) the horizontal at the hit, in degrees."""
    p = min(frames, key=lambda f: abs(f[0] - t_hit))[1]
    m = rot(p["root"])
    if code in "RL":
        m = m @ rot(p["body"])
    m = m @ rot(p[{"R": "npc_arm_right", "L": "npc_arm_left", "r": "npc_leg_right", "l": "npc_leg_left"}[code]])
    return round(float(np.degrees(np.arcsin(-m[1, 1]))))


def key(v):
    return {"vector": [round(float(x), 2) for x in v]}


def clip(length, frames, npc):
    bones = {}
    for b in BONES:
        source = "npc_" + b if npc and b not in ("root", "body") else b
        bones[NPC_BONES[b] if npc else b] = {"rotation": {str(t): key([-p[source][0], -p[source][1], p[source][2]]) for t, p in frames}}
    if not npc:
        for b in BENDS:
            bones[b] = {"rotation": {str(t): key([-p[b], 0, 0]) for t, p in frames}}
    bones["root"]["position"] = {str(t): key(p["pos"]) for t, p in frames}
    return {"animation_length": length, "bones": bones}


def main():
    player, table, aims, hits = {}, [], [], []
    with open(NPC_FILE, encoding="utf-8") as f:
        npc_file = json.load(f)
    npc_anims = {k: v for k, v in npc_file["animations"].items() if not k.startswith("animation.shinobi.combo_")}
    for c, (name, blows) in enumerate(COMBOS, 1):
        done = ready(blows)
        for h, (code, t_hit, frames, length) in enumerate(done, 1):
            gap = foot_gap(frames)
            if c <= 8 and min(gap) < -0.8:
                print("a foot goes %.1f px into the ground: %s %d" % (-min(gap), name, h))
            player["animation.shinobi_combo.c%d_hit%d" % (c, h)] = clip(length, frames, False)
            npc_anims["animation.shinobi.combo_c%d_h%d" % (c, h)] = clip(length, frames, True)
        table.append("".join(d[0] for d in done))
        aims.append([aim(d[0], d[2], d[1]) for d in done])
        hits.append([round(d[1] * 20) for d in done])
    npc_file["animations"] = npc_anims
    with open(PLAYER_OUT, "w", encoding="utf-8") as f:
        json.dump({"format_version": "1.8.0", "animations": player}, f, separators=(",", ":"))
    with open(NPC_FILE, "w", encoding="utf-8") as f:
        json.dump(npc_file, f, indent=1)
    print("wrote", len(player), "blows; lengths", [len(b) for _, b in COMBOS])
    write_limbs(table, aims, hits)


def write_limbs(table, aims, hits):
    """ShinobiComboPose.LIMBS: per set, per blow, R/L arm or r/l leg; AIMS its slope; HITS the tick the blow lands."""
    def rows(name, data):
        return "    public static final int[][] " + name + " = {" + ", ".join("{" + ", ".join(map(str, a)) + "}" for a in data) + "};" + chr(10)
    line = "    public static final String[] LIMBS = {" + ", ".join('"%s"' % t for t in table) + "};" + chr(10) + rows("AIMS", aims) + rows("HITS", hits)
    with open(POSE_JAVA, encoding="utf-8") as f:
        java = f.read()
    a, b = java.index("    // LIMBS-BEGIN"), java.index("    // LIMBS-END")
    java = java[:a] + "    // LIMBS-BEGIN (written by assets-source/combo/make_combo.py)" + chr(10) + line + java[b:]
    with open(POSE_JAVA, "w", encoding="utf-8") as f:
        f.write(java)
    print("limbs", table, hits[:8])


if __name__ == "__main__":
    main()
