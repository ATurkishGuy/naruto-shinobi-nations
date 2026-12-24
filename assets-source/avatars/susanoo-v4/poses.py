"""python poses.py <stage> <variant> clip@tick ...  -> preview/poses_<stage>.png"""
import sys
from look import *
from moves import clips
st, v = int(sys.argv[1]), sys.argv[2]; m = build(st); bones, tex = finish(m, st, 1.0); T = colour(tex, v); bones = held(bones, v); A = clips(st, HOLD[v][2]); im = []
yaws = [float(x) for x in os.environ.get("YAW", "35").split(",")]
for y in yaws:
    for a in sys.argv[3:]:
        n, t = a.split("@"); im.append(beastkit.shot(bones, T, y, float(os.environ.get("PITCH", "8")), (330, 330), anim=A["animation.avatar." + n]["bones"], t=float(t) / 20, frame=((0, float(os.environ.get("MID", "74")), -20), float(os.environ.get("SPAN", "230")))))
n = len(sys.argv) - 3; o = Image.new("RGB", (330 * n, 330 * len(yaws)))
C = int(os.environ.get("COLS", n)); o = Image.new("RGB", (330 * C, 330 * -(-len(im) // C)))
for i, p in enumerate(im): o.paste(p, (i % C * 330, i // C * 330))
o.save(os.path.join(HERE, "preview", os.environ.get("OUT", "poses_%d.png" % st))); print(o.size)
