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

Poses are in the vanilla player model's own terms (degrees): arm/leg x -90 is straight forward, a right arm's or leg's
z + is outward (a left one's z -), body y - brings the right shoulder forward, body x + leans forward, body z + leans the
top to the left; root y turns the whole body (- = the right side forward), lift raises it (pixels). GeckoLib flips x and
y when it reads a file, so they are written negated. Elbows and knees are a bend amount (0 straight, 150 folded).
"""
import copy
import json
import os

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


def pose(base=None, **changes):
    p = copy.deepcopy(base or GUARD)
    p.update(changes)
    return p


def blow(length, *keys, hold=0.08):
    """A blow: guard, the given (time, pose) keys; the last one is the hit, held for `hold`; then back to guard."""
    frames = [(0.0, pose())]
    frames += list(keys)
    t, hit = keys[-1]
    frames.append((round(t + hold, 3), hit))
    frames.append((length, pose()))
    return (length, frames)


# ------------------------------------------------------------------ 1 boxer: hands only, tight and fast-reading
BOXER = [
    blow(0.42, (0.06, pose(body=(4, 8, 0))), (0.14, pose(body=(10, 24, 0), arm_left=(-96, 0, -4), elbow_left=4))),          # jab
    blow(0.48, (0.07, pose(body=(4, 10, 0))), (0.17, pose(body=(14, -32, 0), arm_right=(-97, 0, 4), elbow_right=4,
                                                           leg_right=(26, 0, 2), knee_right=6, knee_left=30))),             # cross
    blow(0.52, (0.09, pose(body=(2, -14, 0), arm_left=(-70, -40, -34), elbow_left=95)),
         (0.2, pose(body=(10, 40, 0), arm_left=(-90, 22, -10), elbow_left=90, knee_left=28))),                              # left hook
    blow(0.58, (0.1, pose(body=(16, -10, 0), arm_right=(-20, 0, 10), elbow_right=118, knee_right=44, knee_left=48, lift=-1.6)),
         (0.22, pose(body=(-10, -26, 0), arm_right=(-162, 0, 6), elbow_right=40, knee_right=6, knee_left=6, lift=0.8))),   # uppercut
    blow(0.52, (0.09, pose(body=(10, 10, 0), knee_right=40, knee_left=44, lift=-1.4)),
         (0.2, pose(body=(22, 34, 0), arm_left=(-62, 30, -12), elbow_left=82, knee_right=46, knee_left=48, lift=-1.8))),   # body shot
    blow(0.7, (0.14, pose(body=(-8, 14, 0), arm_right=(-150, 20, 32), elbow_right=70)),
         (0.28, pose(body=(24, -40, 0), arm_right=(-78, 0, 6), elbow_right=8, leg_right=(32, 0, 2), knee_right=4, knee_left=34)),
         hold=0.12),                                                                                                       # overhand
]

# ------------------------------------------------------------------ 2 leaf whirlwind: kicks, chambered and held
LEAF = [
    blow(0.6, (0.13, pose(body=(-4, 0, 0), leg_right=(-84, 0, 4), knee_right=118)),
         (0.24, pose(body=(-14, 0, 0), leg_right=(-94, 0, 4), knee_right=2)), hold=0.1),                                    # front kick
    blow(0.68, (0.14, pose(root=(0, -50, 0), body=(0, 0, 12), leg_right=(-60, 0, 30), knee_right=120, arm_left=(-50, 0, -40))),
         (0.27, pose(root=(0, -82, 0), body=(0, 0, 26), leg_right=(-6, 0, 88), knee_right=0, arm_left=(-30, 0, -60), elbow_left=40)),
         hold=0.12),                                                                                                       # side kick
    blow(0.62, (0.12, pose(body=(22, 0, 0), knee_right=95, knee_left=10, lift=-3.0, arm_right=(-30, 0, 50), arm_left=(-30, 0, -50))),
         (0.26, pose(root=(0, 50, 0), body=(24, 0, 0), knee_right=100, leg_left=(-40, 0, -62), knee_left=0, lift=-3.4,
                     arm_right=(-20, 0, 60), arm_left=(-20, 0, -60), elbow_right=20, elbow_left=20))),                      # low sweep
    blow(0.6, (0.12, pose(arm_right=(-110, 0, 18), arm_left=(-110, 0, -18), elbow_right=80, elbow_left=80)),
         (0.24, pose(body=(18, 0, 0), arm_right=(-82, 0, 16), arm_left=(-82, 0, -16), elbow_right=96, elbow_left=96,
                     leg_left=(-112, 0, 0), knee_left=128, lift=1.4))),                                                     # rising knee
    blow(0.72, (0.18, pose(body=(-18, 0, 0), leg_right=(-150, 0, 8), knee_right=0, arm_right=(-30, 0, 40), arm_left=(-30, 0, -40))),
         (0.32, pose(body=(20, 0, 0), leg_right=(-42, 0, 6), knee_right=0, arm_right=(-40, 0, 30), arm_left=(-40, 0, -30))),
         hold=0.1),                                                                                                        # axe kick
    blow(0.8, (0.16, pose(root=(0, -30, 0), body=(0, 0, 14), leg_right=(-70, 0, 40), knee_right=118)),
         (0.32, pose(root=(0, -60, 0), body=(0, 0, 30), leg_right=(-82, 0, 82), knee_right=0, arm_right=(-20, 0, 60),
                     arm_left=(-70, 0, -20))), hold=0.14),                                                                 # roundhouse
]

# ------------------------------------------------------------------ 3 muay thai: elbows, knees and the push kick
THAI = [
    blow(0.44, (0.06, pose(body=(4, 8, 0))), (0.15, pose(body=(10, 24, 0), arm_left=(-96, 0, -4), elbow_left=4))),          # jab
    blow(0.56, (0.1, pose(body=(0, 20, 0), arm_right=(-60, 0, 60), elbow_right=150)),
         (0.21, pose(body=(10, -50, 0), arm_right=(-92, 34, 6), elbow_right=152, knee_left=30))),                           # rear elbow
    blow(0.6, (0.1, pose(arm_right=(-115, 0, 14), arm_left=(-115, 0, -14), elbow_right=110, elbow_left=110)),
         (0.24, pose(body=(22, 0, 0), arm_right=(-88, 0, 14), arm_left=(-88, 0, -14), elbow_right=120, elbow_left=120,
                     leg_left=(-104, 0, -4), knee_left=120, lift=0.8))),                                                    # clinch knee L
    blow(0.6, (0.1, pose(body=(10, 0, 0), arm_right=(-110, 0, 14), arm_left=(-110, 0, -14), elbow_right=115, elbow_left=115)),
         (0.24, pose(body=(24, 0, 0), arm_right=(-86, 0, 14), arm_left=(-86, 0, -14), elbow_right=120, elbow_left=120,
                     leg_right=(-108, 0, 4), knee_right=122, lift=1.0))),                                                  # clinch knee R
    blow(0.74, (0.16, pose(body=(-6, 0, 0), leg_left=(-86, 0, -4), knee_left=120, arm_right=(-40, 0, 30))),
         (0.3, pose(body=(-18, 0, 0), leg_left=(-90, 0, -4), knee_left=0, arm_right=(-30, 0, 40), arm_left=(-80, 0, -10))),
         hold=0.14),                                                                                                       # teep
]

# ------------------------------------------------------------------ 4 gentle fist: open palms from a wide stance
PALM_STANCE = pose(body=(10, 0, 0), arm_right=(-40, 0, 20), arm_left=(-80, 0, -6), elbow_right=60, elbow_left=30,
                   leg_right=(14, 0, 14), leg_left=(-16, 0, -14), knee_right=30, knee_left=34, lift=-1.0)
PALM = [
    blow(0.48, (0.07, PALM_STANCE), (0.16, pose(PALM_STANCE, body=(14, -30, 0), arm_right=(-92, 0, 4), elbow_right=0))),     # palm R
    blow(0.48, (0.07, PALM_STANCE), (0.16, pose(PALM_STANCE, body=(14, 28, 0), arm_left=(-92, 0, -4), elbow_left=0,
                                                 arm_right=(-50, 0, 24), elbow_right=80))),                                # palm L
    blow(0.6, (0.12, pose(PALM_STANCE, arm_right=(-40, 0, 30), arm_left=(-40, 0, -30), elbow_right=110, elbow_left=110)),
         (0.24, pose(PALM_STANCE, body=(20, 0, 0), arm_right=(-90, 0, 10), arm_left=(-90, 0, -10), elbow_right=0, elbow_left=0))),   # twin palms
    blow(0.56, (0.1, pose(PALM_STANCE, knee_right=50, knee_left=54, lift=-2.2, arm_right=(-30, 0, 16), elbow_right=90)),
         (0.22, pose(PALM_STANCE, body=(-6, -20, 0), arm_right=(-150, 0, 6), elbow_right=0, knee_right=10, knee_left=10, lift=0.4))),  # rising palm
    blow(0.56, (0.1, pose(PALM_STANCE, body=(4, 20, 0))),
         (0.22, pose(PALM_STANCE, body=(26, 24, 0), arm_left=(-58, 0, -4), elbow_left=0, knee_right=50, knee_left=54, lift=-2.4))),    # low palm
    blow(0.8, (0.16, pose(PALM_STANCE, body=(0, 0, 0), arm_right=(-20, 0, 40), arm_left=(-20, 0, -40), elbow_right=40, elbow_left=40)),
         (0.32, pose(PALM_STANCE, body=(26, 0, 0), arm_right=(-96, 0, 6), arm_left=(-96, 0, -6), elbow_right=0, elbow_left=0,
                     leg_right=(36, 0, 6), knee_right=4, leg_left=(-34, 0, -6), knee_left=50)), hold=0.14),                # sixty-four palms finish
]

# ------------------------------------------------------------------ 5 kickboxer: low, middle, high
KICK = [
    blow(0.56, (0.12, pose(root=(0, -10, 0), leg_right=(-20, 0, 20), knee_right=60)),
         (0.22, pose(root=(0, -30, 0), body=(0, 0, 10), leg_right=(-36, 0, 40), knee_right=6))),                           # low kick
    blow(0.66, (0.14, pose(root=(0, 26, 0), body=(0, 0, -12), leg_left=(-64, 0, -36), knee_left=116)),
         (0.27, pose(root=(0, 52, 0), body=(0, 0, -24), leg_left=(-74, 0, -70), knee_left=0, arm_left=(-20, 0, -60))),
         hold=0.12),                                                                                                       # middle kick L
    blow(0.5, (0.08, pose(body=(4, 14, 0))), (0.18, pose(body=(12, -30, 0), arm_right=(-96, 0, 4), elbow_right=4,
                                                          leg_right=(24, 0, 2), knee_left=30))),                           # cross
    blow(0.82, (0.18, pose(root=(0, -34, 0), body=(0, 0, 16), leg_right=(-76, 0, 50), knee_right=124)),
         (0.34, pose(root=(0, -64, 0), body=(-6, 0, 36), leg_right=(-100, 0, 84), knee_right=0, arm_right=(-10, 0, 66),
                     arm_left=(-80, 0, -20))), hold=0.14),                                                                 # high kick
    blow(0.7, (0.14, pose(leg_right=(-84, 0, 4), knee_right=124, body=(-2, 0, 0))),
         (0.28, pose(body=(-16, 0, 0), leg_right=(-90, 0, 4), knee_right=0, arm_right=(-30, 0, 30), arm_left=(-30, 0, -30))),
         hold=0.14),                                                                                                       # push kick
]

# ------------------------------------------------------------------ 6 brawler: heavy swings
BRAWL = [
    blow(0.62, (0.14, pose(body=(-4, 24, 0), arm_right=(-60, 50, 50), elbow_right=40)),
         (0.27, pose(body=(18, -44, 0), arm_right=(-92, -30, 10), elbow_right=24, knee_left=34))),                          # haymaker
    blow(0.62, (0.14, pose(body=(-10, 0, 0), arm_left=(-170, 0, -10), elbow_left=40)),
         (0.27, pose(body=(22, 10, 0), arm_left=(-46, 0, -8), elbow_left=10, knee_right=30, knee_left=34, lift=-1.0))),     # hammer fist
    blow(0.66, (0.14, pose(body=(10, 30, 0), arm_right=(-30, 0, 10), arm_left=(-50, 0, -20), elbow_right=130, elbow_left=130)),
         (0.27, pose(body=(28, -44, 0), arm_right=(-24, 0, 14), arm_left=(-60, 0, -20), elbow_right=130, elbow_left=130,
                     leg_right=(36, 0, 2), knee_right=4, leg_left=(-30, 0, -2), knee_left=40))),                           # shoulder charge
    blow(0.56, (0.12, pose(body=(-14, 0, 0), arm_right=(-100, 0, 30), arm_left=(-100, 0, -30), elbow_right=60, elbow_left=60)),
         (0.22, pose(body=(32, 0, 0), arm_right=(-80, 0, 26), arm_left=(-80, 0, -26), elbow_right=110, elbow_left=110))),   # headbutt
    blow(0.84, (0.2, pose(body=(-16, 0, 0), arm_right=(-176, 0, 6), arm_left=(-176, 0, -6), elbow_right=50, elbow_left=50, lift=0.6)),
         (0.36, pose(body=(32, 0, 0), arm_right=(-56, 0, 10), arm_left=(-56, 0, -10), elbow_right=6, elbow_left=6,
                     knee_right=40, knee_left=44, lift=-1.8)), hold=0.14),                                                 # double hammer
]

# ------------------------------------------------------------------ 7 whirlwind: two slow, readable spins
SPIN = [   # the turn goes left-about (root y +), so at three quarters the right side faces the foe for the blow
    blow(0.44, (0.06, pose(body=(4, 8, 0))), (0.15, pose(body=(10, 24, 0), arm_left=(-96, 0, -4), elbow_left=4))),          # jab
    (0.9, [(0.0, pose()),
           (0.22, pose(root=(0, 140, 0), arm_right=(-50, 0, 40), elbow_right=80)),
           (0.4, pose(root=(0, 262, 0), body=(4, 0, 8), arm_right=(-14, 0, 86), elbow_right=6)),                           # backfist lands
           (0.5, pose(root=(0, 272, 0), body=(4, 0, 8), arm_right=(-14, 0, 86), elbow_right=6)),
           (0.9, pose(root=(0, 360, 0)))]),                                                                                # spinning backfist
    blow(0.5, (0.08, pose(body=(4, 10, 0))), (0.18, pose(body=(14, -32, 0), arm_right=(-97, 0, 4), elbow_right=4, knee_left=30))),  # cross
    (1.0, [(0.0, pose()),
           (0.24, pose(root=(0, 140, 0), body=(10, 0, 0), leg_right=(-30, 0, 20), knee_right=110)),
           (0.44, pose(root=(0, 262, 0), body=(6, 0, 22), leg_right=(-8, 0, 84), knee_right=0, arm_right=(-30, 0, 50),
                       arm_left=(-30, 0, -50))),                                                                           # heel lands
           (0.58, pose(root=(0, 274, 0), body=(6, 0, 22), leg_right=(-8, 0, 84), knee_right=0, arm_right=(-30, 0, 50),
                       arm_left=(-30, 0, -50))),
           (1.0, pose(root=(0, 360, 0)))]),                                                                                # spinning heel kick
]

# ------------------------------------------------------------------ 8 sky: jumps, held in the air long enough to read
SKY = [
    blow(0.7, (0.14, pose(knee_right=60, knee_left=64, lift=-2.4, body=(14, 0, 0))),
         (0.32, pose(body=(16, 0, 0), leg_left=(-112, 0, 0), knee_left=130, leg_right=(20, 0, 2), knee_right=60,
                     arm_right=(-120, 0, 20), arm_left=(-30, 0, -40), lift=6.0)), hold=0.14),                              # flying knee
    blow(0.86, (0.16, pose(knee_right=60, knee_left=64, lift=-2.4)),
         (0.36, pose(root=(0, -80, 0), body=(0, 0, 24), leg_right=(-6, 0, 88), knee_right=0, leg_left=(-30, 0, -10),
                     knee_left=110, arm_left=(-40, 0, -60), lift=5.0)), hold=0.16),                                        # flying side kick
    blow(0.8, (0.2, pose(body=(-14, 0, 0), leg_right=(-160, 0, 8), knee_right=0, lift=4.0, arm_right=(-30, 0, 50), arm_left=(-30, 0, -50))),
         (0.38, pose(body=(24, 0, 0), leg_right=(-50, 0, 6), knee_right=0, knee_left=40, lift=0.5))),                      # falling axe kick
    blow(0.8, (0.16, pose(body=(-6, 20, 0), arm_right=(-150, 0, 20), elbow_right=80, lift=2.0)),
         (0.34, pose(body=(34, -20, 0), arm_right=(-50, 0, 8), elbow_right=4, knee_right=80, knee_left=90, lift=-3.6)),
         hold=0.16),                                                                                                       # landing punch
]

COMBOS = [("boxer", BOXER), ("leaf", LEAF), ("thai", THAI), ("palm", PALM), ("kick", KICK), ("brawl", BRAWL), ("spin", SPIN), ("sky", SKY)]


# ================================================================== specials (user, 3 Dec 2026: "10 more, with Shift, Ctrl
# and Alt: a dash forward, a jumping blow, an axe kick down from the air"). Picked by what the player is doing when the
# blow starts (client/ClientAnimeJump.special); the order here is MeleeCombo's sets 8..17.
ARMS_OUT = dict(arm_right=(-40, 0, 50), arm_left=(-40, 0, -50), elbow_right=20, elbow_left=20)

# 9 air, falling: axe kick down, then a stomp
DROP = [
    blow(0.62, (0.14, pose(body=(-16, 0, 0), leg_right=(-150, 0, 6), knee_right=0, knee_left=40, lift=3.0, **ARMS_OUT)),
         (0.3, pose(body=(26, 0, 0), leg_right=(-40, 0, 6), knee_right=0, knee_left=50, lift=-0.5, **ARMS_OUT)), hold=0.12),
    blow(0.7, (0.14, pose(leg_right=(-70, 0, 4), knee_right=110, knee_left=40, lift=2.5)),
         (0.3, pose(body=(20, 0, 0), leg_right=(10, 0, 2), knee_right=0, knee_left=70, arm_right=(-20, 0, 30),
                    arm_left=(-20, 0, -30), elbow_right=10, elbow_left=10, lift=-2.0)), hold=0.14),
]
# 10 air, rising: jumping knee, then a double hammer in the air
RISE = [
    blow(0.62, (0.12, pose(knee_right=70, knee_left=70, lift=1.5)),
         (0.28, pose(body=(12, 0, 0), leg_right=(-115, 0, 0), knee_right=130, leg_left=(25, 0, -2), knee_left=60,
                     arm_right=(-60, 0, 20), elbow_right=110, arm_left=(-100, 0, -10), elbow_left=90, lift=5.0)), hold=0.12),
    blow(0.72, (0.16, pose(body=(-12, 0, 0), arm_right=(-170, 0, 10), arm_left=(-170, 0, -10), elbow_right=30, elbow_left=30,
                           knee_right=50, knee_left=50, lift=4.0)),
         (0.32, pose(body=(30, 0, 0), arm_right=(-60, 0, 10), arm_left=(-60, 0, -10), elbow_right=6, elbow_left=6,
                     knee_right=60, knee_left=60, lift=1.0)), hold=0.14),
]
# 11 air + Shift: meteor heel, then both feet down
METEOR = [
    (0.9, [(0.0, pose()),
           (0.2, pose(root=(40, 0, 0), knee_right=120, knee_left=120, arm_right=(-120, 0, 20), arm_left=(-120, 0, -20),
                      elbow_right=120, elbow_left=120, lift=5.0)),
           (0.4, pose(body=(-10, 0, 0), leg_right=(-170, 0, 6), knee_right=0, leg_left=(20, 0, -2), knee_left=40, lift=6.0, **ARMS_OUT)),
           (0.56, pose(body=(30, 0, 0), leg_right=(-30, 0, 6), knee_right=0, leg_left=(20, 0, -2), knee_left=50, lift=1.0, **ARMS_OUT)),
           (0.7, pose(body=(30, 0, 0), leg_right=(-30, 0, 6), knee_right=0, leg_left=(20, 0, -2), knee_left=50, lift=1.0, **ARMS_OUT)),
           (0.9, pose())]),
    blow(0.8, (0.16, pose(leg_right=(-60, 0, 4), leg_left=(-60, 0, -4), knee_right=120, knee_left=120, lift=4.0)),
         (0.34, pose(body=(14, 0, 0), leg_right=(6, 0, 4), leg_left=(6, 0, -4), knee_right=0, knee_left=0,
                     arm_right=(-150, 0, 30), arm_left=(-150, 0, -30), elbow_right=10, elbow_left=10, lift=-1.6)), hold=0.14),
]
# 12 air + Ctrl: front kick, tornado kick, falling axe kick
TORNADO = [
    blow(0.52, (0.1, pose(leg_right=(-80, 0, 0), knee_right=110, lift=3.0)),
         (0.22, pose(body=(-8, 0, 0), leg_right=(-95, 0, 0), knee_right=0, knee_left=50, lift=3.5)), hold=0.1),
    (0.9, [(0.0, pose()),
           (0.24, pose(root=(0, 140, 0), knee_right=80, knee_left=80, lift=4.5)),
           (0.44, pose(root=(0, 262, 0), body=(6, 0, 22), leg_right=(-8, 0, 84), knee_right=0, knee_left=60, lift=5.0, **ARMS_OUT)),
           (0.56, pose(root=(0, 274, 0), body=(6, 0, 22), leg_right=(-8, 0, 84), knee_right=0, knee_left=60, lift=5.0, **ARMS_OUT)),
           (0.9, pose(root=(0, 360, 0), lift=2.0))]),
    SKY[2],
]
# 13 Ctrl: dash punch, shoulder ram, push kick
DASH = [
    blow(0.5, (0.08, pose(body=(20, 10, 0), knee_right=40, knee_left=50, lift=-1.2)),
         (0.18, pose(body=(30, -36, 0), arm_right=(-100, 0, 4), elbow_right=2, leg_right=(40, 0, 2), knee_right=0,
                     leg_left=(-40, 0, -2), knee_left=60, lift=-1.6)), hold=0.12),
    blow(0.56, (0.1, pose(body=(16, 30, 0), arm_left=(-80, 60, -20), elbow_left=140)),
         (0.22, pose(body=(24, 50, 0), arm_left=(-90, 30, -60), elbow_left=150, leg_left=(-30, 0, -2), knee_left=40,
                     knee_right=30, lift=-1.0)), hold=0.12),
    blow(0.75, (0.14, pose(body=(-6, 0, 0), leg_right=(-90, 0, 0), knee_right=120)),
         (0.28, pose(body=(-14, 0, 0), leg_right=(-100, 0, 2), knee_right=0, arm_right=(-40, 0, 30), arm_left=(-70, 0, -20))), hold=0.14),
]
# 14 Shift: low jab, crouching leg sweep, rising uppercut
SWEEP = [
    blow(0.55, (0.08, pose(knee_right=70, knee_left=70, lift=-3.0)),
         (0.2, pose(body=(24, 20, 0), arm_left=(-80, 0, -4), elbow_left=4, knee_right=80, knee_left=80, lift=-3.4)), hold=0.1),
    (0.95, [(0.0, pose()),
            (0.2, pose(root=(0, 140, 0), body=(30, 0, 0), leg_right=(-20, 0, 60), knee_right=20, knee_left=130, lift=-5.0)),
            (0.42, pose(root=(0, 262, 0), body=(40, 0, 0), leg_right=(-10, 0, 80), knee_right=0, knee_left=130,
                        arm_right=(-60, 0, 30), arm_left=(-20, 0, -40), lift=-6.0)),
            (0.54, pose(root=(0, 274, 0), body=(40, 0, 0), leg_right=(-10, 0, 80), knee_right=0, knee_left=130,
                        arm_right=(-60, 0, 30), arm_left=(-20, 0, -40), lift=-6.0)),
            (0.95, pose(root=(0, 360, 0)))]),
    blow(0.7, (0.1, pose(body=(20, -10, 0), arm_right=(-20, 0, 10), elbow_right=120, knee_right=80, knee_left=80, lift=-3.0)),
         (0.26, pose(body=(-16, -30, 0), arm_right=(-170, 0, 6), elbow_right=30, knee_right=0, knee_left=0, lift=2.5)), hold=0.14),
]
# 15 Alt: parry and palm, double palm burst
COUNTER = [
    blow(0.7, (0.14, pose(body=(-12, -20, 0), arm_left=(-100, 40, -10), elbow_left=60, leg_right=(30, 0, 2), knee_left=30)),
         (0.3, pose(body=(26, -30, 0), arm_right=(-95, 0, 4), elbow_right=0, arm_left=(-30, 0, -20), elbow_left=40,
                    leg_right=(30, 0, 2), knee_right=0, knee_left=40, lift=-1.2)), hold=0.14),
    blow(0.85, (0.18, pose(body=(-6, 0, 0), arm_right=(-40, 0, 30), arm_left=(-40, 0, -30), elbow_right=120, elbow_left=120,
                           knee_right=40, knee_left=40, lift=-1.6)),
         (0.34, pose(body=(20, 0, 0), arm_right=(-92, 0, 6), arm_left=(-92, 0, -6), elbow_right=0, elbow_left=0,
                     leg_right=(30, 0, 2), knee_left=50, lift=-1.4)), hold=0.16),
]
# 16 Ctrl + Shift: sliding kick, kip-up kick
SLIDE = [
    blow(0.8, (0.12, pose(root=(-30, 0, 0), body=(16, 0, 0), leg_left=(-50, 0, -4), knee_left=0, leg_right=(30, 0, 4),
                          knee_right=110, lift=-4.0)),
         (0.3, pose(root=(-45, 0, 0), body=(20, 0, 0), leg_left=(-50, 0, -4), knee_left=0, leg_right=(40, 0, 4), knee_right=120,
                    arm_right=(30, 0, 40), arm_left=(-40, 0, -30), lift=-7.0)), hold=0.2),
    blow(0.75, (0.14, pose(root=(-30, 0, 0), leg_right=(-120, 0, 4), knee_right=0, lift=-4.0)),
         (0.3, pose(body=(-10, 0, 0), leg_right=(-110, 0, 2), knee_right=0, knee_left=30, lift=1.0)), hold=0.14),
]
# 17 Ctrl + Alt: superman punch, flying knee
DASHKNEE = [
    blow(0.75, (0.16, pose(body=(-10, 20, 0), leg_right=(-60, 0, 2), knee_right=110, arm_right=(-30, 0, 20), elbow_right=100, lift=3.0)),
         (0.34, pose(body=(30, -40, 0), arm_right=(-100, 0, 4), elbow_right=0, leg_right=(40, 0, 2), knee_right=20,
                     leg_left=(-20, 0, -2), knee_left=40, lift=3.5)), hold=0.14),
    SKY[0],
]
# 18 Shift + Alt: chin palm, crescent kick, rising dragon uppercut
DRAGON = [
    blow(0.5, (0.08, pose(body=(10, 10, 0))),
         (0.18, pose(body=(6, -20, 0), arm_right=(-150, 0, 6), elbow_right=10, knee_left=30)), hold=0.1),
    blow(0.7, (0.14, pose(leg_right=(-40, 0, 30), knee_right=60)),
         (0.3, pose(body=(-14, 0, 0), leg_right=(-150, 0, -10), knee_right=0, knee_left=30, **ARMS_OUT)), hold=0.12),
    blow(0.95, (0.14, pose(body=(24, 0, 0), arm_right=(-10, 0, 10), elbow_right=120, knee_right=80, knee_left=80, lift=-3.0)),
         (0.36, pose(body=(-20, -10, 0), arm_right=(-178, 0, 4), elbow_right=0, arm_left=(-20, 0, -30), leg_left=(20, 0, -2),
                     knee_left=80, knee_right=10, lift=8.0)), hold=0.18),
]

COMBOS += [("drop", DROP), ("rise", RISE), ("meteor", METEOR), ("tornado", TORNADO), ("dash", DASH), ("sweep", SWEEP),
           ("counter", COUNTER), ("slide", SLIDE), ("dashknee", DASHKNEE), ("dragon", DRAGON)]


# ================================================================== taijutsu moves (user, 3 Dec 2026: "teleport, escape,
# anime-like; any number of blows"): MeleeCombo picks these itself, sets 18..21.
# 19 Shunshin: appears crouched behind the foe and drives one straight blow into its back
SHUNSHIN = [
    (0.62, [(0.0, pose(body=(30, 0, 0), knee_right=100, knee_left=100, arm_right=(-20, 0, 20), elbow_right=120, lift=-4.0)),
            (0.08, pose(body=(30, 10, 0), knee_right=90, knee_left=95, arm_right=(-10, 0, 14), elbow_right=130, lift=-3.6)),
            (0.22, pose(body=(32, -42, 0), arm_right=(-100, 0, 4), elbow_right=0, arm_left=(-30, 0, -30), elbow_left=60,
                        leg_right=(36, 0, 2), knee_right=0, leg_left=(-34, 0, -2), knee_left=50, lift=-1.6)),
            (0.36, pose(body=(32, -42, 0), arm_right=(-100, 0, 4), elbow_right=0, arm_left=(-30, 0, -30), elbow_left=60,
                        leg_right=(36, 0, 2), knee_right=0, leg_left=(-34, 0, -2), knee_left=50, lift=-1.6)),
            (0.62, pose())]),
]
# 20 Kawarimi: out of the smoke behind the attacker, a back elbow, then a spinning heel
KAWARIMI = [
    blow(0.5, (0.08, pose(body=(4, 40, 0), arm_right=(-80, 0, 40), elbow_right=140)),
         (0.18, pose(body=(10, -30, 0), arm_right=(-60, -60, 60), elbow_right=150, knee_left=30)), hold=0.1),
    SPIN[3],
]
# 21 escape: a crouch, then a hop two blocks back (ClientAnimeJump.lunge) with a push kick held out front to keep the
# foe off, landing back in guard. No somersault (user, 3 Dec: "the upside-down flip still looks silly and unreadable").
ESCAPE = [
    (0.72, [(0.0, pose()),
            (0.08, pose(body=(14, 0, 0), knee_right=70, knee_left=70, lift=-2.5)),
            (0.24, pose(body=(-12, 0, 0), leg_right=(-95, 0, 4), knee_right=0, leg_left=(20, 0, -2), knee_left=80, lift=4.0)),
            (0.38, pose(body=(-12, 0, 0), leg_right=(-95, 0, 4), knee_right=0, leg_left=(20, 0, -2), knee_left=80, lift=3.4)),
            (0.56, pose(body=(8, 0, 0), knee_right=50, knee_left=55, lift=-1.5)),
            (0.72, pose())]),
]
# 22 Lion Combo (Shishi Rendan): in the air under a foe already flying: knee, heel, then both fists down to slam it
LION = [
    blow(0.5, (0.08, pose(knee_right=60, knee_left=60, lift=3.0)),
         (0.2, pose(body=(10, 0, 0), leg_right=(-110, 0, 0), knee_right=130, leg_left=(20, 0, -2), knee_left=50,
                    arm_right=(-70, 0, 30), arm_left=(-70, 0, -30), lift=4.5)), hold=0.1),
    blow(0.55, (0.1, pose(body=(-14, 0, 0), leg_left=(-160, 0, -6), knee_left=0, lift=5.0, **ARMS_OUT)),
         (0.24, pose(body=(24, 0, 0), leg_left=(-50, 0, -6), knee_left=0, knee_right=50, lift=4.0, **ARMS_OUT)), hold=0.1),
    blow(0.9, (0.2, pose(root=(20, 0, 0), body=(-20, 0, 0), arm_right=(-175, 0, 10), arm_left=(-175, 0, -10),
                         elbow_right=10, elbow_left=10, knee_right=70, knee_left=70, lift=5.0)),
         (0.4, pose(root=(16, 0, 0), body=(22, 0, 0), arm_right=(-100, 0, 8), arm_left=(-100, 0, -8), elbow_right=0, elbow_left=0,
                    knee_right=40, knee_left=40, lift=1.0)), hold=0.2),
]

COMBOS += [("shunshin", SHUNSHIN), ("kawarimi", KAWARIMI), ("escape", ESCAPE), ("lion", LION)]


def key(v):
    return {"post": {"vector": [round(x, 3) for x in v]}, "lerp_mode": "catmullrom"}


def clip(length, frames, npc):
    bones = {}
    for b in BONES:
        bones[NPC_BONES[b] if npc else b] = {"rotation": {str(round(t, 4)): key([-p[b][0], -p[b][1], p[b][2]]) for t, p in frames}}
    if not npc:
        for b in BENDS:
            bones[b] = {"rotation": {str(round(t, 4)): key([-p[b], 0, 0]) for t, p in frames}}
    bones["root"]["position"] = {str(round(t, 4)): key([0, p["lift"], 0]) for t, p in frames}
    return {"animation_length": length, "bones": bones}


def main():
    player = {}
    with open(NPC_FILE, encoding="utf-8") as f:
        npc_file = json.load(f)
    npc_anims = {k: v for k, v in npc_file["animations"].items() if not k.startswith("animation.shinobi.combo_")}
    for c, (_, blows) in enumerate(COMBOS, 1):
        for h, (length, frames) in enumerate(blows, 1):
            assert all(frames[i][0] < frames[i + 1][0] for i in range(len(frames) - 1)), (c, h)
            assert frames[-1][0] == length, (c, h)
            player["animation.shinobi_combo.c%d_hit%d" % (c, h)] = clip(length, frames, False)
            npc_anims["animation.shinobi.combo_c%d_h%d" % (c, h)] = clip(length, frames, True)
    npc_file["animations"] = npc_anims
    with open(PLAYER_OUT, "w", encoding="utf-8") as f:
        json.dump({"format_version": "1.8.0", "animations": player}, f, indent=1)
    with open(NPC_FILE, "w", encoding="utf-8") as f:
        json.dump(npc_file, f, indent=1)
    print("wrote", len(player), "blows; lengths", [len(b) for _, b in COMBOS])
    write_limbs()


LIMB_CODE = {"arm_right": "R", "arm_left": "L", "leg_right": "r", "leg_left": "l"}
LIMB_NAME = {v: k for k, v in LIMB_CODE.items()}


def aim(hit, b):
    """How far the striking limb points above (+) or below (-) the horizontal at the hit, in degrees: a limb hangs down at
    x 0, points ahead at x -90; turning it out (z) brings it toward the horizontal."""
    import math
    x, z = math.radians(hit[b][0]), math.radians(hit[b][2])
    return round(math.degrees(math.asin(max(-1.0, min(1.0, -math.cos(x) * math.cos(z))))))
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


def write_limbs():
    """ShinobiComboPose.LIMBS: per set, per blow, R/L arm or r/l leg (the first-person leg and the wind wrap use it)."""
    table = ["".join(LIMB_CODE[limb(frames[-3][1])] for _, frames in blows) for _, blows in COMBOS]
    line = "    public static final String[] LIMBS = {" + ", ".join('"%s"' % t for t in table) + "};"
    aims = [[aim(frames[-3][1], LIMB_NAME[c]) for (_, frames), c in zip(blows, t)] for (_, blows), t in zip(COMBOS, table)]
    line += chr(10) + "    public static final int[][] AIMS = {" + ", ".join("{" + ", ".join(map(str, a)) + "}" for a in aims) + "};"
    with open(POSE_JAVA, encoding="utf-8") as f:
        java = f.read()
    a, b = java.index("    // LIMBS-BEGIN"), java.index("    // LIMBS-END")
    java = java[:a] + "    // LIMBS-BEGIN (written by assets-source/combo/make_combo.py)" + chr(10) + line + chr(10) + java[b:]
    with open(POSE_JAVA, "w", encoding="utf-8") as f:
        f.write(java)
    print("limbs", table)


if __name__ == "__main__":
    main()
