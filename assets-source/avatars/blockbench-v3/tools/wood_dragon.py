"""Wood Human's dragon as a free entity: a detailed head and one body segment that the
renderer repeats along the flight path / coil (WoodHumanDragonRenderer). Same wood + scale
materials as the dragon coiled on the Wood Human's shoulder, so it reads as the same creature.

python wood_dragon.py 0 <out.json>
Units: 16 = one block at scale 1. Head faces -Z with its neck pivot at the origin; the segment
is centred on the origin, 16 long along Z, so consecutive copies butt together.
"""
import sys
from avatar_lib import Model


def segment(m):
    g = m.group("segment", None, (0, 0, 0))
    m.box("scale_seg_core", g, (0, 0, 0), (12, 11, 17))
    m.box("bark_seg_belly", g, (0, -5.6, 0), (9, 2, 15))
    for x in (-1, 1):
        m.box("scale_seg_flank", g, (x * 6.2, 0.5, 0), (2, 8, 14))
    m.box("bark_seg_fin", g, (0, 8, 2), (2, 6, 7), rotation=(-22, 0, 0))
    m.box("bark_seg_fin_low", g, (0, 6.4, -5), (2, 3, 4), rotation=(-22, 0, 0))
    m.box("leaf_seg_moss", g, (3, 5.8, -3), (5, 2, 6))


def head(m):
    h = m.group("head", None, (0, 0, 0))
    m.box("scale_head_neck", h, (0, 0, 3), (12, 11, 8))
    m.box("scale_head_skull", h, (0, 2, -7), (14, 12, 14))
    m.box("bark_head_brow", h, (0, 8.5, -11), (15, 3, 6))
    m.box("scale_head_snout", h, (0, 0.5, -19), (10, 8, 12))
    m.box("bark_head_nose", h, (0, 3.5, -25.5), (8, 4, 3))
    for x in (-1, 1):
        m.box("void_head_nostril", h, (x * 2.3, 4.2, -27.2), (2, 1, 1))
        m.box("eye_head", h, (x * 6.6, 5, -12), (1, 2, 3))
        m.box("void_head_socket", h, (x * 6.4, 5, -12), (1, 3, 4))
        m.beam("bark_head_horn", h, (x * 4, 9, -6), (x * 7, 15, 9), 2.5, 2.5)
        m.beam("bark_head_horn_low", h, (x * 6.5, 5, -4), (x * 10, 7, 5), 1.6, 1.6)
        m.beam("bark_head_whisker", h, (x * 4.6, 0, -24), (x * 10, -7, -31), 1, 1)
        m.box("scale_head_cheek", h, (x * 6.5, -1, -9), (3, 6, 9))
    m.box("leaf_head_mane", h, (0, 9.4, 1), (12, 3, 9))
    m.box("leaf_head_mane_back", h, (0, 6, 7), (13, 4, 4))
    jaw = m.group("jaw", h, (0, -3, -3))
    m.box("bark_jaw", jaw, (0, -6, -15), (9, 3, 18))
    m.box("scale_jaw_chin", jaw, (0, -8, -11), (7, 2, 9))
    for i in range(5):
        for x in (-1, 1):
            m.box("bark_jaw_tooth", jaw, (x * 3.6, -3.9, -22 + i * 3.2), (1, 2, 1))
    m.box("leaf_jaw_beard", jaw, (0, -10, -9), (6, 3, 5))


if __name__ == "__main__":
    m = Model("wood_human_dragon")
    head(m)
    segment(m)
    print(m.save(sys.argv[2]))
