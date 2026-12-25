"""The ten Karma marks (24 Dec 2026), one per Otsutsuki line, in four steps: 0 seal, 1 arm, 2 shoulder and chest, 3 neck,
face, eye and horn. Drawn straight onto the player's skin layout (1024 px), so a drawing is the game texture too.
  python make_karma.py game                -> the mod's own files: marks (wide and slim arms), horns.json, icons, models
  python make_karma.py sheet               -> previews/karma_*.png
Horns follow the curves of the full forms (otsutsuki-v3/make_forms.py), so a Karma grows into the form."""
import math, os, random, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont
HERE = os.path.dirname(os.path.abspath(__file__))
S, SS = 16, 3                       # texture pixels per skin pixel, supersampling
INK = (14, 14, 22)

# ------------------------------------------------------------------ drawing on one unrolled limb (units: skin pixels)
def spline(pts, n=14):
    p = [pts[0]] + list(pts) + [pts[-1]]; out = []
    for i in range(1, len(p) - 2):
        for k in range(n):
            t = k / n
            out.append(tuple(.5 * (2*p[i][a] + (p[i+1][a]-p[i-1][a])*t + (2*p[i-1][a]-5*p[i][a]+4*p[i+1][a]-p[i+2][a])*t*t
                                   + (3*p[i][a]-p[i-1][a]-3*p[i+1][a]+p[i+2][a])*t**3) for a in range(len(pts[0]))))
    return out + [tuple(pts[-1])]

class Limb:
    """a strip that closes on itself: right, front, left, back"""
    def __init__(self, w, h, wrap=True):
        self.w, self.h, self.wrap, self.k = w, h, wrap, S * SS
        self.im = Image.new("L", (w * self.k, h * self.k)); self.d = ImageDraw.Draw(self.im)
    def poly(self, pts, on=255):
        for o in ((-self.w, 0, self.w) if self.wrap else (0,)):
            self.d.polygon([((x + o) * self.k, y * self.k) for x, y in pts], fill=on)
    def disc(self, x, y, r, on=255): self.poly([(x + r*math.cos(a*math.pi/16), y + r*math.sin(a*math.pi/16)) for a in range(32)], on)
    def ring(self, x, y, r, w):
        self.band([(x + r*math.cos(a*math.pi/20), y + r*math.sin(a*math.pi/20)) for a in range(41)], w, w, w, False)
    def band(self, pts, a, b, c, smooth=True):
        """width a at the start, b in the middle, c at the end"""
        p = spline(pts) if smooth else pts; L, R = [], []; n = len(p) - 1
        for i, (x, y) in enumerate(p):
            q, r = p[max(0, i-1)], p[min(n, i+1)]; m = math.hypot(r[0]-q[0], r[1]-q[1]) or 1; t = i / n
            w = (a + (b-a)*min(1, t*2.5) if t < .4 else b + (c-b)*(t-.4)/.6) / 2
            L.append((x - (r[1]-q[1])/m*w, y + (r[0]-q[0])/m*w)); R.append((x + (r[1]-q[1])/m*w, y - (r[0]-q[0])/m*w))
        self.poly(L + R[::-1])
    def shape(self, pts, x, y, s, turn=0, on=255):
        c, q = math.cos(math.radians(turn)), math.sin(math.radians(turn))
        self.poly([(x + (a*c - b*q)*s, y + (a*q + b*c)*s) for a, b in pts], on)
    def tama(self, x, y, s, turn=0):
        """a magatama: a head and a curling tail"""
        t = math.radians(turn); at = lambda a, b: (x + (a*math.cos(t)-b*math.sin(t))*s, y + (a*math.sin(t)+b*math.cos(t))*s)
        self.disc(*at(0, 0), .5*s); self.band([at(.25, -.3), at(.55, .3), at(.2, .9), at(-.35, 1.1)], .55*s, .45*s, .04*s)
    def crescent(self, x, y, s, turn=0):
        o = [(math.cos(a), math.sin(a)) for a in np.linspace(-2.1, 2.1, 24)]; i = [(.42 + .8*math.cos(a)*-1 + .38, .8*math.sin(a)) for a in np.linspace(1.75, -1.75, 24)]
        inner = [(-.38 + .86*math.cos(a), .86*math.sin(a)) for a in np.linspace(1.9, -1.9, 24)]
        self.shape(o + inner, x, y, s, turn)
    def leaf(self, x, y, s, turn=0):
        self.shape([(0,0),(.34,.3),(.38,.75),(0,1.5),(-.38,.75),(-.34,.3)], x, y, s, turn)
        self.shape([(-.045,.3),(.045,.3),(0,1.2)], x, y, s, turn, 0)

class Skin:
    def __init__(self):
        self.arm, self.body, self.head = Limb(16, 12), Limb(24, 12), Limb(32, 8)
        self.palm, self.armtop, self.bodytop = Limb(4, 4, False), Limb(4, 4, False), Limb(8, 4, False)
    def texture(self, glow):
        m = Image.new("L", (64 * S, 64 * S))
        for limb, at in ((self.arm, (40, 20)), (self.body, (16, 20)), (self.head, (0, 8)), (self.palm, (48, 16)), (self.armtop, (44, 16)), (self.bodytop, (20, 16))):
            sharp = limb.im.resize((limb.w * S, limb.h * S), Image.LANCZOS); m.paste(sharp, (at[0] * S, at[1] * S))
        a = np.asarray(m, float) / 255
        halo = np.zeros_like(a)                                  # each limb's halo stays on that limb
        for limb, at in ((self.arm, (40, 20)), (self.body, (16, 20)), (self.head, (0, 8)), (self.palm, (48, 16)), (self.armtop, (44, 16)), (self.bodytop, (20, 16))):
            x, y, w, h = at[0]*S, at[1]*S, limb.w*S, limb.h*S; one = Image.fromarray((a[y:y+h, x:x+w]*255).astype("uint8"))
            wide = Image.new("L", (3*w, 3*h)); [wide.paste(one, (k*w, h)) for k in ((0, 1, 2) if limb.wrap else (1,))]
            b = np.asarray(wide.filter(ImageFilter.GaussianBlur(S*.42)), float) + .6*np.asarray(wide.filter(ImageFilter.GaussianBlur(S*.16)), float)
            halo[y:y+h, x:x+w] = np.clip(b[h:2*h, w:2*w] / 255 * 1.5, 0, .92)
        out = np.zeros((64*S, 64*S, 4)); al = a + halo*(1-a)
        for c in range(3): out[..., c] = np.where(al > 0, (INK[c]*a + glow[c]*halo*(1-a)) / np.maximum(al, 1e-6), 0)
        out[..., 3] = al * 255
        return Image.fromarray(out.astype("uint8"))

# ------------------------------------------------------------------ the ten
def octagon(l, x, y, s):
    l.ring(x, y, .55*s, .3*s)
    for i in range(8): l.shape([(-.24, -.62), (.24, -.62), (0, -1.25)], x, y, s, i*45)
def kinshiki(k, n):
    """axe blades threaded on a straight shaft"""
    axe = [(0,-.35),(.5,-.25),(1.35,-1.0),(1.75,-.1),(1.45,.85),(.5,.25),(0,.35),(-.5,.25),(-1.45,.85),(-1.75,-.1),(-1.35,-1.0),(-.5,-.25)]
    octagon(k.arm, 6, 10.3, 1.0); octagon(k.palm, 2, 2, 1.2)
    if n >= 1:
        for u in (6, 2, 10, 14): k.arm.band([(u, 9.0), (u, 4.6)], .38, .38, .05, False)
        for u, v, s in ((6, 7.9, 1.0), (6, 5.9, .8), (2, 7.0, 1.0), (10, 7.0, .9), (14, 7.6, .9)): k.arm.shape(axe, u, v, s)
    if n >= 2:
        for u in (6, 2, 14): k.arm.band([(u, 5), (u, 0)], .38, .38, .3, False)
        for u, v, s in ((6, 3.6, 1.0), (6, 1.5, 1.1), (2, 4.6, .9), (2, 2.3, 1.1), (14, 3, 1.0)): k.arm.shape(axe, u, v, s)
        k.armtop.shape(axe, 2, 2, 1)
        k.body.band([(3.6, 1.2), (10.4, 5.6)], .4, .4, .05, False); k.body.shape(axe, 5.8, 2.7, 1.15, 33); k.body.shape(axe, 8.6, 4.5, .85, 33)
        k.body.band([(24.4, 1.2), (18, 5.4)], .4, .4, .05, False); k.body.shape(axe, 22, 2.8, 1.15, -33); k.body.shape(axe, 19.6, 4.3, .85, -33)
    if n >= 3:
        for i in range(5): k.body.shape([(-.42,-.6),(.42,-.6),(0,1.0)], 5.6 + i*1.2, .6, 1.0)
        k.bodytop.band([(0, 3), (8, 3)], .5, .5, .5, False)
        k.head.band([(8.9, 8.2), (8.9, 1.4)], .4, .4, .05, False); k.head.shape(axe, 8.7, 6.7, .8); k.head.shape(axe, 4.6, 6.2, 1.0); k.head.band([(4.6, 8.2), (4.6, 3.2)], .4, .4, .05, False)
        k.head.shape([(-.3,0),(.3,0),(0,2)], 10.2, 1.2, .8, 180)

def quad(l, x, y, s):
    for a, b in ((0,-1),(1,0),(0,1),(-1,0)): l.shape([(0,-.52),(.52,0),(0,.52),(-.52,0)], x + a*s*.62, y + b*s*.62, s)
def momoshiki(k, n):
    """Boruto's own: four diamonds, flames that curl up the arm"""
    quad(k.arm, 6, 10.3, 1.05); quad(k.palm, 2, 2, 1.1)
    if n >= 1:
        for u in (6, 14):
            k.arm.band([(u, 9.5),(u-2.3, 8),(u-1.9, 6),(u+.9, 4.8),(u+.4, 3.2)], .3, 1.0, .05); k.arm.band([(u+.3, 9.4),(u+2.2, 8),(u+1.6, 6.4),(u-1, 5.2),(u-1.7, 3.7)], .3, .9, .05)
            k.arm.band([(u, 8.7),(u+.2, 7.5),(u-.1, 6.4)], .1, .6, .05)
        k.arm.band([(2.4, 9.4),(1.2, 7.6),(2.8, 6),(2, 4)], .1, .7, .05); k.arm.band([(10, 9.4),(11, 7.6),(9.6, 6),(10.6, 4.4)], .1, .7, .05)
    if n >= 2:
        for u in (6, 14):
            k.arm.band([(u+.5, 4.8),(u-1.6, 3.2),(u-1.2, 1.2),(u+.4, -.3)], .2, 1.0, .3); k.arm.band([(u-1.3, 5),(u+1.4, 3.4),(u+1.5, 1.5),(u+.9, 0)], .2, .8, .05)
        k.arm.band([(2.2, 5),(3.2, 3),(1.6, 1.4),(2.4, -.3)], .1, .9, .3); quad(k.armtop, 2, 2, 1)
        for m, u in ((1, 0), (-1, 28)):
            f = lambda *p: [(u + m*a, b) for a, b in p]
            k.body.band(f((3.8,1.6),(6,.9),(8.6,2.2),(8.4,4.6),(6.6,5.6)), .5, 1.1, .05); k.body.band(f((3.8,3.4),(5.8,3.2),(6.6,4.4),(5.4,7.2)), .4, .9, .05); k.body.band(f((6.8,1.3),(9.6,1.5),(10.6,3.4)), .1, .6, .05)
    if n >= 3:
        k.body.band([(4.4, 1.4),(6.2, .3),(8, 1.1),(9.8, .2),(11.4, .9)], .2, .7, .05); k.bodytop.band([(0, 2.4),(3, 3.2),(7.5, 3.3)], .8, .7, .1)
        k.head.band([(9, 8.3),(8.2, 6.8),(9.4, 5.9),(8.7, 4.3),(9.3, 2.4)], .5, .85, .05); k.head.band([(9.4, 8.2),(10.8, 7),(10.4, 5.7)], .4, .7, .05); k.head.band([(8.7, 4.8),(7, 3.8),(6.4, 1.8)], .1, .5, .05)
        k.head.band([(5, 8.3),(6.2, 6.6),(4.2, 5.4),(4.9, 3)], .5, .9, .05); k.head.band([(3, 8.3),(2.4, 6.8),(3.4, 5.6)], .4, .7, .05)

def eye(l, x, y, s):
    o = [(math.cos(a)*1.15, math.sin(a)*.62*(1 if abs(math.cos(a)) < .9 else .9)) for a in np.linspace(0, 2*math.pi, 33)[:-1]]
    l.shape(o, x, y, s); l.shape([(a*.76, b*.72) for a, b in o], x, y, s, 0, 0); l.disc(x, y, .34*s); l.disc(x, y, .15*s, 0)
    l.band([(x-1.1*s, y), (x-1.7*s, y-.25*s)], .22*s, .14*s, .02, False); l.band([(x+1.1*s, y), (x+1.7*s, y+.25*s)], .22*s, .14*s, .02, False)
def kaguya(k, n):
    """her endless hair: long fine strands from a third eye"""
    r = random.Random(7); eye(k.arm, 6, 10.4, 1.05); eye(k.palm, 2, 2, 1.0)
    def strands(l, us, v0, v1, sway, w=.3):
        for i, u in enumerate(us):
            q = r.uniform(0, 6.28); m = 6
            l.band([(u + sway*math.sin(q + j*1.25)*(j/m*.6+.4), v0 + (v1-v0 + r.uniform(-.8, .8))*j/m) for j in range(m+1)], w*.4, w*(1.7 if i % 3 == 0 else 1), .03)
    if n >= 1: strands(k.arm, [i*1.24 + .2 for i in range(13)], 9.5, 4.4, .7)
    if n >= 2:
        strands(k.arm, [i*1.05 for i in range(15)], 6, -.6, .7, .32); strands(k.armtop, [.4, 1.2, 2, 2.8, 3.6], 0, 4, .2)
        for m, u in ((1, 0), (-1, 28)):
            for i in range(7): k.body.band([(u + m*3.6, .5 + i*.38), (u + m*(5.4 + i*.15), .9 + i*.62), (u + m*(7.6 - i*.25), 2.0 + i*.95), (u + m*(8.6 - i*.55), 4.4 + i*1.05)], .2, .5 if i % 3 == 0 else .3, .03)
        eye(k.body, 8, 2.9, .85)
    if n >= 3:
        for i in range(4): k.body.band([(4, .3 + i*.4),(6.5, .8 + i*.32),(9.5, .7 + i*.3),(12, .1 + i*.35)], .2, .3, .05)
        strands(k.bodytop, [i*.9 for i in range(9)], 0, 4, .2)
        strands(k.head, [.8, 1.9, 3, 4, 5, 6, 7, 7.9, 8.8, 9.7], 8.3, 3.2, .45, .32); k.head.band([(9, 6),(8.3, 3.4),(9.2, 1.2)], .1, .35, .03)
        e = [(math.cos(a)*.55, math.sin(a)*1.0) for a in np.linspace(0, 6.283, 25)[:-1]]; k.head.shape(e, 12, 2.1, 1.0); k.head.shape([(a*.6, b*.7) for a, b in e], 12, 2.1, 1.0, 0, 0); k.head.disc(12, 2.1, .2)

def dice(l, x, y, s):
    l.shape([(-1,-1),(1,-1),(1,1),(-1,1)], x, y, s*.72, 45); l.shape([(-1,-1),(1,-1),(1,1),(-1,1)], x, y, s*.44, 45, 0); l.shape([(-1,-1),(1,-1),(1,1),(-1,1)], x, y, s*.24, 45)
def isshiki(k, n):
    """Sukunahikona and Daikokuten: hard square steps and black cubes, no curve anywhere"""
    def path(l, pts, w=.42): 
        for a, b in zip(pts, pts[1:]): l.poly([(min(a[0], b[0])-w/2, min(a[1], b[1])-w/2), (max(a[0], b[0])+w/2, min(a[1], b[1])-w/2), (max(a[0], b[0])+w/2, max(a[1], b[1])+w/2), (min(a[0], b[0])-w/2, max(a[1], b[1])+w/2)])
    def cube(l, x, y, s): l.poly([(x-s, y-s), (x+s, y-s), (x+s, y+s), (x-s, y+s)]); l.poly([(x-s*.62, y-s*.62), (x+s*.62, y-s*.62), (x+s*.62, y-s*.4), (x-s*.4, y-s*.4), (x-s*.4, y+s*.62), (x-s*.62, y+s*.62)], 0)
    dice(k.arm, 6, 10.3, 1.25); dice(k.palm, 2, 2, 1.4)
    if n >= 1:
        for u in (6, 14): path(k.arm, [(u, 9.2),(u, 8),(u-1.4, 8),(u-1.4, 6.2),(u+.4, 6.2),(u+.4, 4.6)], .55); path(k.arm, [(u+1.4, 9),(u+1.4, 7.2),(u+.3, 7.2)]); cube(k.arm, u+1.3, 5.3, .5)
        for u in (2, 10): path(k.arm, [(u, 9.4),(u, 7.4),(u+1, 7.4),(u+1, 5.4),(u-.6, 5.4)], .5); cube(k.arm, u-.8, 6.6, .6)
    if n >= 2:
        for u in (6, 14): path(k.arm, [(u+.4, 4.8),(u+.4, 3.4),(u-1.3, 3.4),(u-1.3, 1.6),(u+1.2, 1.6),(u+1.2, 0)], .55); cube(k.arm, u+.1, 2.5, .5); cube(k.arm, u-.7, .5, .45)
        for u in (2, 10): path(k.arm, [(u-.6, 5.4),(u-.6, 3.2),(u+.9, 3.2),(u+.9, 0)], .5); cube(k.arm, u-.7, 1.4, .65)
        dice(k.armtop, 2, 2, 1.6)
        for m, u in ((1, 0), (-1, 28)):
            path(k.body, [(u+m*3.8, 1.6),(u+m*6.4, 1.6),(u+m*6.4, 3.4),(u+m*9, 3.4),(u+m*9, 5.2)], .55); path(k.body, [(u+m*3.8, 3.4),(u+m*5.1, 3.4),(u+m*5.1, 5.6),(u+m*6.8, 5.6),(u+m*6.8, 7.4)]); cube(k.body, u+m*7.9, 2.0, .65); cube(k.body, u+m*7.9, 4.8, .55); cube(k.body, u+m*5.1, 7, .45)
    if n >= 3:
        path(k.body, [(4, .4),(6, .4),(6, .9),(8, .9),(8, .4),(10.2, .4),(10.2, .9),(11.6, .9)], .4); path(k.bodytop, [(0, 2.6),(3, 2.6),(3, 3.4),(8, 3.4)], .5)
        path(k.head, [(8.8, 8),(8.8, 6.6),(9.9, 6.6),(9.9, 5.7)], .45); path(k.head, [(8.8, 6.6),(8.4, 6.6),(8.4, 3),(9.4, 3),(9.4, 1.6)], .4); cube(k.head, 10.6, 7.2, .4); cube(k.head, 10.4, 2.0, .38)
        path(k.head, [(5.6, 8),(5.6, 6),(3.8, 6),(3.8, 3.6)], .5); path(k.head, [(2.4, 8),(2.4, 6.8)]); cube(k.head, 6.6, 5, .5); cube(k.head, 2.6, 5, .5)

HOOK = [(0,-2.0),(0,.1),(-.12,.75),(-.75,1.05),(-1.3,.6),(-1.35,-.1)]
def hook(l, x, y, s, m=1):
    l.band([(x + m*a*s, y + b*s) for a, b in HOOK], .12*s, .5*s, .1*s); l.poly([(x - m*1.35*s, y - .6*s), (x - m*.8*s, y + .3*s), (x - m*1.5*s, y + .2*s)]); l.ring(x, y - 2.1*s, .24*s, .17*s)
def urashiki(k, n):
    """the fishing rod: one line wound about the limb, hooks hanging from it"""
    hook(k.arm, 6.5, 10.5, .85); k.arm.ring(6.1, 10.2, 1.35, .2); hook(k.palm, 2.4, 2.2, .85); k.palm.ring(2, 2, 1.5, .2)
    def coil(v0, v1, turns):
        for t in range(-1, 6): 
            k.arm.band([(6 + 16*t - 0 + 16*turns*q - 16*2, v0 + (v1-v0)*q) for q in np.linspace(0, 1, 50)], .2, .32, .12, False)
    if n >= 1:
        coil(9, 4.4, 1.7)
        for u, v, m in ((3, 7.4, 1), (9.4, 6.9, -1), (6.7, 6.6, 1), (13.5, 7.6, 1)): hook(k.arm, u, v, .85, m)
    if n >= 2:
        coil(5, -.2, 1.6)
        for u, v, m in ((2, 4.4, 1), (6.4, 3.6, -1), (10.6, 4, 1), (14.4, 3.4, -1), (3.4, 2, 1)): hook(k.arm, u, v, .85, m)
        k.armtop.ring(2, 2, 1.2, .3)
        for m, u in ((1, 0), (-1, 28)):
            k.body.band([(u+m*3.8, 1.0),(u+m*6, 2.3),(u+m*9, 2.4),(u+m*12, 1.0)], .3, .3, .2); k.body.band([(u+m*3.8, 2.8),(u+m*6, 4.8),(u+m*9, 5.6),(u+m*10.4, 5)], .3, .3, .05)
            for a, b, z in ((5.9, 4.0, .95), (8.4, 4.5, 1.05), (7.3, 7.1, 1.0)): hook(k.body, u+m*a, b, z, m)
    if n >= 3:
        k.body.band([(4, .4),(8, .95),(12, .4)], .3, .3, .3); k.body.band([(4, .9),(8, 1.55),(12, .9)], .25, .25, .25); k.bodytop.band([(0, 3.2),(8, 3.2)], .4, .4, .4, False)
        k.head.band([(9.4, 8.2),(8.6, 6.4),(8.7, 4.2),(9.8, 2.6)], .3, .34, .05); hook(k.head, 10.4, 6.9, .62, 1); hook(k.head, 6, 6.2, .95, 1); hook(k.head, 3, 5.6, .9, -1); k.head.band([(8.6, 4.6),(5, 3.2),(1.5, 3.6)], .3, .3, .05)

def toneri(k, n):
    """the Moon: its phases climbing the arm, thin orbits round them"""
    k.arm.crescent(6, 10.3, 1.0, -30); k.arm.disc(6.35, 10.2, .28); k.palm.crescent(2, 2, 1.2, -30); k.palm.disc(2.4, 1.9, .32)
    if n >= 1:
        for u in (2, 6, 10, 14): k.arm.band([(u, 9.2),(u+.5, 7.5),(u, 5.8),(u+.4, 4.2)], .05, .16, .05)
        k.arm.crescent(6.2, 7.6, .95, 150); k.arm.crescent(5.8, 5.4, .8, -30); k.arm.disc(6.2, 5.3, .2)
        for u, v in ((2, 8.2), (10, 7.7), (14, 7)): k.arm.crescent(u, v, .95, -30 if u != 10 else 150)
        for u, v in ((2.3, 6), (4, 6.9), (8.1, 6.2), (12, 5.6), (8, 8.8), (4, 9)): k.arm.disc(u, v, .26)
    if n >= 2:
        for u in (2, 6, 10, 14): k.arm.band([(u+.4, 4.6),(u-.3, 2.6),(u+.2, 0)], .05, .16, .05)
        k.arm.crescent(6, 2.9, 1.25, 150); k.arm.crescent(2.2, 3.8, 1.0, -30); k.arm.crescent(2, 1.2, .9, 150); k.arm.crescent(14, 3.6, 1.1, -30); k.arm.crescent(10, 3, .9, 150)
        for u, v in ((4, 4.6), (8, 1.4), (4, 1.6), (6, .5), (12, 1.6)): k.arm.disc(u, v, .28)
        k.armtop.crescent(2, 2, 1.3, 0)
        for m, u in ((1, 0), (-1, 28)):
            k.body.crescent(u+m*7.0, 3.9, 2.1, -40 if m > 0 else 220); k.body.disc(u+m*7.7, 3.4, .55)
            k.body.band([(u+m*3.8, 2),(u+m*6.4, 1),(u+m*9.4, 2),(u+m*10.6, 5),(u+m*9, 7.4)], .1, .2, .05); k.body.band([(u+m*3.8, 4.6),(u+m*5, 6.8),(u+m*7.4, 7.6)], .1, .2, .05)
            for a, b in ((9.4, 2), (10.6, 5), (5, 6.8)): k.body.disc(u+m*a, b, .32)
    if n >= 3:
        for i in range(8): k.body.disc(4.6 + i*.97, .75 + .3*math.sin(i*math.pi/7), .33)
        for i in range(8): k.bodytop.disc(.6 + i*.97, 3.2, .3)
        k.head.crescent(9.0, 6.7, .95, 150); k.head.band([(9, 8.2),(8.3, 6),(8.4, 3.6),(9.7, 1.8)], .1, .22, .05); k.head.disc(9.8, 1.7, .26); k.head.disc(10.4, 5.7, .2)
        k.head.crescent(5, 5.8, 1.5, -30); k.head.disc(5.6, 5.5, .35); k.head.crescent(2, 6.4, .8, 150); k.head.disc(7, 3.6, .25); k.head.disc(3, 3.9, .25)

def hagoromo(k, n):
    """the Six Paths: ripples of the Rinnegan, magatama, his necklace of six at the throat"""
    def ripple(l, x, y, s): l.disc(x, y, .22*s); [l.ring(x, y, r*s, .15*s) for r in (.52, .86, 1.2)]
    ripple(k.arm, 6, 10.2, 1.1); ripple(k.palm, 2, 2, 1.25)
    if n >= 1:
        for v in (8.4, 5.0): k.arm.band([(0, v), (16, v)], .34, .34, .34, False); k.arm.band([(0, v-.5), (16, v-.5)], .14, .14, .14, False)
        for i in range(8): k.arm.tama(1 + i*2, 6.1, .95, 0)
    if n >= 2:
        k.arm.band([(0, 1.2), (16, 1.2)], .34, .34, .34, False); k.arm.band([(0, .7), (16, .7)], .14, .14, .14, False)
        for i in range(8): k.arm.tama(1 + i*2, 2.4, .95, 0)
        ripple(k.armtop, 2, 2, 1.4)
        for m, u in ((1, 0), (-1, 28)):
            ripple(k.body, u+m*7.2, 4.5, 1.7)
            for i in range(6): a = i*60 + 30; k.body.tama(u+m*7.2 + 2.75*math.cos(math.radians(a)), 4.5 + 2.75*math.sin(math.radians(a)), .62, a - 90)
    if n >= 3:
        for i in range(6): k.body.tama(4.9 + i*1.25, .55 + .45*math.sin(i*math.pi/5), .85, 0)
        k.body.band([(4, .1),(8, .55),(12, .1)], .2, .2, .2); k.bodytop.band([(0, 3.4),(8, 3.4)], .4, .4, .4, False)
        ripple(k.head, 12, 1.7, .72); ripple(k.head, 4.4, 5, 1.7)
        for i in range(3): k.head.band([(8.4, 5.9 + i*.6),(10.1 - i*.2, 6.0 + i*.62)], .1, .22, .05, False)
        k.head.tama(8.9, 2.6, .7); k.head.tama(7, 2.2, .7); k.head.tama(1.6, 2.6, .7)

def hamura(k, n):
    """the Byakugan: veins that branch from the mark, a chakra point at every fork"""
    r = random.Random(11)
    def vein(l, x, y, a, ln, w, deep, lo=-1, hi=99):
        pts = [(x, y)]
        for _ in range(4): a2 = a + r.uniform(-28, 28); x += math.cos(math.radians(a2))*ln/4; y += math.sin(math.radians(a2))*ln/4; pts.append((x, max(lo, min(hi, y))))
        l.band(pts, w, w*.85, w*.5 if deep else .03)
        if deep: 
            l.disc(x, pts[-1][1], w*.85); [vein(l, x, pts[-1][1], a + s*r.uniform(24, 44), ln*.74, w*.7, deep-1, lo, hi) for s in (-1, 1)]
    def seal(l, x, y, s): l.ring(x, y, .95*s, .2*s); l.disc(x, y, .4*s); [l.band([(x+.95*s*math.cos(t), y+.95*s*math.sin(t)), (x+1.45*s*math.cos(t), y+1.45*s*math.sin(t))], .24*s, .15*s, .03, False) for t in (i*math.pi/4 for i in range(8))]
    seal(k.arm, 6, 10.4, .9); seal(k.palm, 2, 2, 1.1)
    if n >= 1: [vein(k.arm, u, 9.4, -90, 2.3, .42, 2, 4) for u in (2, 6, 10, 14)]
    if n >= 2:
        [vein(k.arm, u, 5.2, -90, 2.4, .42, 2, -.4) for u in (0, 2.7, 5.4, 8, 11, 13.6)]; seal(k.armtop, 2, 2, 1)
        for m, u in ((1, 0), (-1, 28)):
            vein(k.body, u+m*3.8, 1.8, 20 if m > 0 else 160, 3.2, .5, 3, .2); vein(k.body, u+m*3.8, 3.6, 48 if m > 0 else 132, 2.6, .42, 2)
    if n >= 3:
        [vein(k.body, 5.2 + i*1.9, 2.3, -90, 1.5, .3, 1, -.2) for i in range(4)]; [vein(k.bodytop, 1 + i*2, 4, -90, 1.8, .3, 1) for i in range(4)]
        for a in (150, 175, 200, 225): vein(k.head, 8.9, 4.4, a, 2.0, .34, 2)
        for x in (8.8, 6, 3.4): vein(k.head, x, 8.2, -90, 1.7, .36, 1)
        k.head.band([(9, 4.9),(10, 5.4),(11.4, 5.2)], .1, .22, .03)

def indra(k, n):
    """lightning: hard forks, three tomoe turning in the seal"""
    r = random.Random(5)
    def seal(l, x, y, s): l.ring(x, y, 1.3*s, .18*s); [l.tama(x + .62*s*math.cos(math.radians(a)), y + .62*s*math.sin(math.radians(a)), .62*s, a) for a in (-90, 30, 150)]
    def bolt(l, x, y, x2, y2, w, forks=2, jag=.75):
        m = 6; pts = [(x + (x2-x)*i/m + (0 if i in (0, m) else jag*(1 if i % 2 else -1)*r.uniform(.6, 1.1)*abs(y2-y)/max(1, math.hypot(x2-x, y2-y))),
                       y + (y2-y)*i/m + (0 if i in (0, m) else jag*(1 if i % 2 else -1)*r.uniform(.6, 1.1)*abs(x2-x)/max(1, math.hypot(x2-x, y2-y)))) for i in range(m+1)]
        l.band(pts, w, w*.9, .03, False)
        for i in range(forks): p = pts[1 + 2*i]; s = 1 if i % 2 == 0 else -1; bolt(l, p[0], p[1], p[0] + s*1.5 + (x2-x)*.22, p[1] + (y2-y)*.3, w*.55, 0, .35)
    seal(k.arm, 6, 10.3, .95); seal(k.palm, 2, 2, 1.15)
    if n >= 1: [bolt(k.arm, u, 9.0, u + d, 4.0, .7) for u, d in ((6, .4), (2, -.3), (10, .3), (14, 0))]
    if n >= 2:
        [bolt(k.arm, u, 5.4, u + d, -.3, .75) for u, d in ((4.6, 1.2), (.8, .8), (8.6, .5), (12.6, 1))]; k.arm.tama(6.9, 3.0, .8, 20); k.arm.tama(2.8, 3.4, .8, 200); seal(k.armtop, 2, 2, 1)
        for m, u in ((1, 0), (-1, 28)):
            bolt(k.body, u+m*3.8, 1.2, u+m*11, 4.6, .85, 3); bolt(k.body, u+m*3.8, 2.8, u+m*7.8, 8.6, .75, 2)
            for a, b in ((8.4, 1.4), (9.4, 6), (5, 6.6)): k.body.tama(u+m*a, b, .75, a*40)
    if n >= 3:
        bolt(k.body, 4, .8, 12, .5, .5, 0, .5); bolt(k.bodytop, 0, 3, 8, 3, .5, 0, .5)
        bolt(k.head, 9.3, 8.3, 8.5, 1.0, .6, 2, .5); bolt(k.head, 5.4, 8.3, 4.4, 2, .75, 2); bolt(k.head, 2.4, 8.3, 1.4, 3.6, .55, 1); k.head.tama(10.5, 6.5, .55, 0); k.head.tama(6.6, 5, .75, 90)

def asura(k, n):
    """the living tree: a trunk up the arm, boughs, leaves"""
    r = random.Random(3)
    def seal(l, x, y, s): l.ring(x, y, .62*s, .22*s); [l.leaf(x + .6*s*math.cos(math.radians(a+90)), y + .6*s*math.sin(math.radians(a+90)), .6*s, a) for a in range(0, 360, 60)]
    def bough(l, pts, w, leaves, s=.8):
        l.band(pts, w, w*.8, .05); p = spline(pts)
        for i in range(leaves): j = int((i + .8)/(leaves + .4)*(len(p)-2)); q, e = p[j], p[j+1]; a = math.degrees(math.atan2(e[1]-q[1], e[0]-q[0])); l.leaf(q[0], q[1], s*r.uniform(.85, 1.15), a - 90 + (48 if i % 2 else -48))
    seal(k.arm, 6, 10.3, 1.0); seal(k.palm, 2, 2, 1.1)
    if n >= 1:
        bough(k.arm, [(6, 9),(6.8, 7.6),(5.4, 6),(6.2, 4)], .7, 4); bough(k.arm, [(2, 9.4),(1.4, 7.6),(2.8, 6),(2, 4.4)], .55, 4)
        bough(k.arm, [(10, 9.4),(10.6, 7.4),(9.4, 5.8),(10, 4.6)], .5, 3); bough(k.arm, [(14, 9.4),(13.4, 7.4),(14.6, 5.8),(14, 4.4)], .55, 4)
    if n >= 2:
        bough(k.arm, [(6.1, 4.6),(5.2, 3),(6.6, 1.6),(6, -.3)], .7, 4, .9); bough(k.arm, [(2, 4.8),(3, 3),(1.4, 1.4),(2.2, -.3)], .7, 4, .9); bough(k.arm, [(14, 4.8),(13, 3),(14.6, 1.4),(14, -.3)], .6, 4); bough(k.arm, [(10, 5),(10.8, 3),(9.6, 1)], .5, 3)
        seal(k.armtop, 2, 2, 1)
        for m, u in ((1, 0), (-1, 28)):
            f = lambda *p: [(u + m*a, b) for a, b in p]
            bough(k.body, f((3.8,1.8),(6,1.7),(8,3),(10.8,2.6)), .85, 5, .95); bough(k.body, f((5.2,1.7),(6,4),(7.8,5.4),(8,7.8)), .65, 5, .95); bough(k.body, f((3.8,4),(4.8,5.6),(4.6,7.6)), .45, 3, .8)
    if n >= 3:
        bough(k.body, [(4, 1.0),(6.6, .5),(9.4, 1.0),(12, .5)], .4, 6, .7); bough(k.bodytop, [(0, 3),(4, 3.3),(8, 3)], .4, 6, .7)
        bough(k.head, [(9, 8.3),(8.4, 6.6),(9.1, 5.2),(8.6, 3),(9.6, 1.5)], .5, 4, .6); bough(k.head, [(5, 8.3),(5.9, 6.4),(4.2, 4.8),(4.8, 2.6)], .65, 5, .9); bough(k.head, [(2.2, 8.3),(1.6, 6.6),(2.6, 5)], .45, 3, .8)

# line: draw, glow, horn curves (player's right side only; x negative), widths, horn colour, eye white, iris, Turkish note
B, W = (244, 240, 250), (206, 198, 230)
LINES = {
 "kinshiki": (kinshiki, (255, 84, 170), [([(-2.3,30.2,-3.9),(-2.8,33.0,-4.3),(-3.3,35.4,-3.4),(-3.8,37.2,-1.4),(-4.1,37.9,1.0)], (2.1,1.9,1.5,1.0,.25))], (214,204,184), B, W, "balta ağızları"),
 "momoshiki": (momoshiki, (56, 140, 255), [([(-2.6,31.9,-.4),(-4.6,34.0,-.8),(-6.7,34.2,-1.7),(-7.5,32.4,-2.5),(-7.1,30.6,-3.1)], (2.0,2.1,1.7,.3))], (156,142,150), B, W, "Boruto'nunki: kıvrılan alev"),
 "kaguya": (kaguya, (214, 190, 255), [([(-2.6,31.8,-.8),(-3.0,34.6,-.8),(-3.3,36.8,-.6),(-3.5,39.0,.2)], (2.0,1.6,1.1,.25))], (236,228,220), B, W, "uzayan saç, üçüncü göz"),
 "isshiki": (isshiki, (255, 176, 40), [([(-3.6,31.0,-2.4),(-6.0,31.8,-3.0),(-8.4,33.0,-3.8),(-10.2,35.4,-3.6)], (2.4,2.0,1.4,.25))], (228,218,203), (24,20,16), (240,190,50), "keskin köşe, kara küp"),
 "urashiki": (urashiki, (152, 74, 255), [([(-3.4,31.4,3.6),(-5.0,31.6,1.6),(-5.2,31.4,-1.6),(-4.2,31.4,-4.4),(-1.2,31.5,-5.0)], (1.6,2.0,2.1,1.9))], (139,116,102), B, W, "misina ve olta kancası"),
 "toneri": (toneri, (50, 226, 226), [([(-3.2,31.4,-2.6),(-5.4,33.2,-2.8),(-5.9,36.0,-2.6),(-4.4,38.4,-2.2),(-2.2,39.2,-2.0)], (1.4,1.9,1.7,1.1,.2))], (205,240,240), (200, 250, 250), (40, 170, 220), "Ay'ın evreleri"),
 "hagoromo": (hagoromo, (168, 138, 255), [([(-2.3,31.6,-3.0),(-2.7,34.4,-3.2),(-3.0,37.0,-2.8)], (1.7,1.2,.3))], (217,204,198), (190, 172, 226), (112, 92, 160), "Rinnegan halkası, altı magatama"),
 "hamura": (hamura, (150, 206, 255), [([(-2.6,31.8,-2.4),(-3.3,34.2,-2.6),(-3.7,37.0,-2.2)], (1.5,1.0,.25))], (221,226,236), B, W, "Byakugan damarları"),
 "indra": (indra, (255, 44, 66), [([(-2.8,31.6,-2.8),(-4.4,33.2,-3.2),(-3.9,35.2,-3.2),(-5.4,37.0,-2.8),(-5.2,39.4,-2.0)], (1.9,1.8,1.4,1.0,.2))], (150,34,56), (196, 20, 34), (20, 8, 12), "şimşek ve üç tomoe"),
 "asura": (asura, (255, 150, 44), [([(-2.8,31.6,-1.8),(-4.0,33.6,-2.2),(-3.8,35.8,-1.8),(-5.0,38.4,-1.2)], (1.9,1.5,1.1,.25)), ([(-3.9,34.4,-2.1),(-5.6,35.2,-2.4),(-6.8,36.8,-2.4)], (1.1,.75,.2))], (122,84,56), (236, 228, 214), (150, 92, 30), "büyüyen ağaç ve yaprak"),
}

def texture(line, step):
    k = Skin(); LINES[line][0](k, step); return k.texture(LINES[line][1])

# ------------------------------------------------------------------ a small renderer, for the previews
def base_skin():
    im = Image.new("RGB", (64, 64), (54, 56, 68)); d = ImageDraw.Draw(im); sk, sh = (232, 186, 150), (212, 160, 124)
    r = lambda x, y, w, h, c: d.rectangle([x, y, x+w-1, y+h-1], fill=c)
    r(0,0,32,16,sk); r(8,0,8,8,(66,48,38)); r(24,8,8,8,(66,48,38)); r(0,8,24,2,(66,48,38)); r(0,10,3,3,(66,48,38)); r(21,10,3,3,(66,48,38)); r(9,10,1,1,(66,48,38)); r(13,10,2,1,(66,48,38))
    r(9,12,1,1,(248,)*3); r(10,12,1,1,(70,110,160)); r(14,12,1,1,(248,)*3); r(13,12,1,1,(70,110,160)); r(11,14,2,1,sh); r(16,0,8,8,sh)
    r(16,16,24,16,(58,60,74)); r(22,16,4,4,sk); r(22,20,4,1,sk); r(23,21,2,1,sk); r(16,30,24,1,(120,30,36))
    r(40,16,16,16,sk); r(32,48,16,16,(58,60,74)); r(32,62,16,2,sk); r(40,48,4,4,sk)
    r(0,16,16,16,(72,74,90)); r(0,28,16,4,(30,30,36)); r(16,48,16,16,(72,74,90)); r(16,60,16,4,(30,30,36))
    n = np.asarray(im.resize((64*S, 64*S), Image.NEAREST), float); g = np.random.RandomState(2).uniform(.965, 1.035, (256, 256, 1)).repeat(4, 0).repeat(4, 1)
    return np.clip(n*g, 0, 255)
BASE = base_skin()
def rot(ax, deg):
    c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg))
    return np.array({"x": [[1,0,0],[0,c,-s],[0,s,c]], "y": [[c,0,s],[0,1,0],[-s,0,c]], "z": [[c,-s,0],[s,c,0],[0,0,1]]}[ax], float)

def render(line, step, yaw=-30, pitch=8, px=20, box=(-13, 13, -1, 42)):
    w, h = int((box[1]-box[0])*px), int((box[3]-box[2])*px); col, zb = np.zeros((h, w, 4)), np.full((h, w), 1e9); V = rot("x", -pitch) @ rot("y", yaw)
    mark = np.asarray(texture(line, step), float) if line else None; skin = BASE.copy()
    if line and step >= 3:
        for (x, y, c) in ((9, 12, LINES[line][4]), (10, 12, LINES[line][5])): skin[y*S:(y+1)*S, x*S:(x+1)*S] = c
        ir = np.array(LINES[line][5], float); skin[12*S:13*S, 10*S:10*S+2] = ir*.55; skin[12*S:13*S, 11*S-2:11*S] = ir*.55; skin[12*S+6:12*S+10, 10*S+6:10*S+10] = ir*.45; skin[12*S-3:12*S+1, 9*S:11*S+2] = (24, 20, 28)
    def face(o, a, b, uv, flat=None):
        """parallelogram o + s*a + t*b, textured from uv = (x, y, w, h) in skin pixels"""
        O, A, Bv = V @ np.array(o, float), V @ np.array(a, float), V @ np.array(b, float); nrm = np.cross(np.array(a, float), np.array(b, float)); nrm /= np.linalg.norm(nrm) or 1
        P = lambda p: ((p[0]-box[0])*px, (box[3]-p[1])*px); o2, a2, b2 = P(O), (A[0]*px, -A[1]*px), (Bv[0]*px, -Bv[1]*px); det = a2[0]*b2[1] - a2[1]*b2[0]
        if abs(det) < 1e-6: return
        xs = [o2[0], o2[0]+a2[0], o2[0]+b2[0], o2[0]+a2[0]+b2[0]]; ys = [o2[1], o2[1]+a2[1], o2[1]+b2[1], o2[1]+a2[1]+b2[1]]
        x0, x1, y0, y1 = max(0, int(min(xs))), min(w, int(max(xs))+2), max(0, int(min(ys))), min(h, int(max(ys))+2)
        if x0 >= x1 or y0 >= y1: return
        X, Y = np.meshgrid(np.arange(x0, x1)+.5-o2[0], np.arange(y0, y1)+.5-o2[1]); s = (X*b2[1]-Y*b2[0])/det; t = (Y*a2[0]-X*a2[1])/det
        z = O[2] + s*A[2] + t*Bv[2]; ok = (s >= -1e-3) & (s <= 1.001) & (t >= -1e-3) & (t <= 1.001) & (z < zb[y0:y1, x0:x1])
        light = .74 + .26*abs(nrm @ np.array([-.35, .55, -.76]))**1.2
        if flat is not None: c = np.broadcast_to(np.array(flat, float)*light, X.shape + (3,))
        else:
            tx = np.clip(((uv[0] + np.clip(s, 0, .9999)*uv[2])*S).astype(int), 0, 64*S-1); ty = np.clip(((uv[1] + np.clip(t, 0, .9999)*uv[3])*S).astype(int), 0, 64*S-1); c = skin[ty, tx]*light
            if mark is not None: m = mark[ty, tx]; al = m[..., 3:]/255; c = c*(1-al) + m[..., :3]*al
        col[y0:y1, x0:x1][ok] = np.concatenate([c, np.full(X.shape + (1,), 255.)], -1)[ok]; zb[y0:y1, x0:x1][ok] = z[ok]
    def cuboid(c0, c1, uv, M=np.eye(3), piv=(0, 0, 0)):
        (x0, y0, z0), (x1, y1, z1) = c0, c1; T = lambda p: M @ (np.array(p, float) - piv) + piv; D = lambda p: M @ np.array(p, float); dx, dy, dz = x1-x0, y1-y0, z1-z0
        u, v, a, b, c = uv or (0, 0, 1, 1, 1)
        for o, e, f, q in (((x0,y1,z1),(0,0,-dz),(0,-dy,0),(u, v+c, c, b)), ((x0,y1,z0),(dx,0,0),(0,-dy,0),(u+c, v+c, a, b)), ((x1,y1,z0),(0,0,dz),(0,-dy,0),(u+c+a, v+c, c, b)),
                           ((x1,y1,z1),(-dx,0,0),(0,-dy,0),(u+2*c+a, v+c, a, b)), ((x0,y1,z1),(dx,0,0),(0,0,-dz),(u+c, v, a, c)), ((x0,y0,z1),(dx,0,0),(0,0,-dz),(u+c+a, v, a, c))): face(T(o), D(e), D(f), q)
    cuboid((-4,24,-4), (4,32,4), (0,0,8,8,8)); cuboid((-4,12,-2), (4,24,2), (16,16,8,12,4)); cuboid((-4,0,-2), (0,12,2), (0,16,4,12,4)); cuboid((0,0,-2), (4,12,2), (16,48,4,12,4))
    cuboid((-8,12,-2), (-4,24,2), (40,16,4,12,4), rot("z", -9) @ rot("x", 14), (-5, 22, 0)); cuboid((4,12,-2), (8,24,2), (32,48,4,12,4), rot("z", 6), (5, 22, 0))
    if line and step >= 3:
        for pts, ws in LINES[line][2]:
            p = spline([tuple(q) for q in pts], 9); n = len(p) - 1
            for i in range(n):
                f = i/n*(len(ws)-1); j = min(int(f), len(ws)-2); wd = ws[j] + (ws[j+1]-ws[j])*(f-j); mid = (np.array(p[i]) + p[i+1])/2; dr = np.array(p[i+1]) - p[i]; ln = np.linalg.norm(dr); up = dr/ln
                side = np.cross(up, [0, 1., 0] if n and line in ('urashiki', 'isshiki') else [0, 0, 1.]); side = side/np.linalg.norm(side) if np.linalg.norm(side) > .05 else np.array([1., 0, 0]); fr = np.cross(side, up); M = np.stack([side, up, fr], 1)
                g = .9 if i % 3 == 0 else 1
                T = lambda q: mid + M @ np.array(q, float); hw, hl = wd/2, ln*.62; c = [v*g for v in LINES[line][3]]
                for o, e, q in (((-hw,-hl,-hw),(wd,0,0),(0,2*hl,0)), ((-hw,-hl,hw),(wd,0,0),(0,2*hl,0)), ((-hw,-hl,-hw),(0,0,wd),(0,2*hl,0)), ((hw,-hl,-hw),(0,0,wd),(0,2*hl,0)), ((-hw,hl,-hw),(wd,0,0),(0,0,wd)), ((-hw,-hl,-hw),(wd,0,0),(0,0,wd))): face(T(o), M @ np.array(e, float), M @ np.array(q, float), None, c)
    return Image.fromarray(col.astype("uint8"))

def font(s, bold=True): return ImageFont.truetype("C:/Windows/Fonts/segoeui%s.ttf" % ("b" if bold else ""), s)
STEPS = ["%0  avuçta mühür", "%1+  kol", "%30  omuz, göğüs", "%60  boyun, yüz, göz, boynuz", "%60 yakından"]
def sheet(names, out):
    cw, ch, left = 380, 620, 30; im = Image.new("RGB", (left*2 + cw*4 + 640, 90 + (ch+64)*len(names)), (30, 33, 42)); d = ImageDraw.Draw(im)
    for i, t in enumerate(STEPS): d.text((left + cw*i + (cw/2 if i < 4 else 320), 44), t, font=font(25), fill=(200, 204, 216), anchor="mm")
    for r, n in enumerate(names):
        y = 90 + r*(ch+64); d.rectangle([0, y, im.width, y+44], fill=(42, 46, 58)); d.text((left, y+22), n.capitalize(), font=font(30), fill=LINES[n][1], anchor="lm"); d.text((left+210, y+22), LINES[n][6], font=font(24, False), fill=(214, 216, 226), anchor="lm")
        for i in range(4): f = render(n, i, px=14.2, box=(-13.2, 13.2, -1, 42)); im.paste(f, (left + cw*i, y+52), f)
        f = render(n, 3, yaw=-34, px=31, box=(-12.6, 7.6, 19.6, 40.6)); f = f.crop((0, max(0, f.height - ch), 626, f.height)); im.paste(f, (left + cw*4 + 8, y+48), f)
    im.save(out, quality=92)

# ------------------------------------------------------------------ the game's files
def game_mark(line, step, slim):
    """the marks and, at step 3, the eye; once on the skin and once on its outer layer; slim: the arm's front and back are 3 wide"""
    im = texture(line, step); a = np.asarray(im).copy()
    if step >= 3:
        eye, iris = LINES[line][4], np.array(LINES[line][5], float)
        def px(x0, y0, x1, y1, c): a[y0:y1, x0:x1] = tuple(int(v) for v in c) + (255,)
        px(9*S, 12*S, 10*S, 13*S, eye); px(10*S, 12*S, 11*S, 13*S, iris); px(10*S, 12*S, 10*S+2, 13*S, iris*.55); px(11*S-2, 12*S, 11*S, 13*S, iris*.55)
        px(10*S+6, 12*S+6, 10*S+10, 12*S+10, iris*.45); px(9*S, 12*S-3, 11*S+2, 12*S+1, (24, 20, 28))
    im = Image.fromarray(a)
    cut = lambda x, y, w, h: im.crop((x*S, y*S, (x+w)*S, (y+h)*S))
    if slim:
        arm = [cut(40, 20, 4, 12), cut(44, 20, 4, 12).resize((3*S, 12*S), Image.LANCZOS), cut(48, 20, 4, 12), cut(52, 20, 4, 12).resize((3*S, 12*S), Image.LANCZOS)]
        ends = [cut(44, 16, 4, 4).resize((3*S, 4*S), Image.LANCZOS), cut(48, 16, 4, 4).resize((3*S, 4*S), Image.LANCZOS)]
        im.paste((0, 0, 0, 0), (40*S, 16*S, 56*S, 32*S)); x = 40
        for f in arm: im.paste(f, (x*S, 20*S)); x += f.width // S
        im.paste(ends[0], (44*S, 16*S)); im.paste(ends[1], (47*S, 16*S))
    for x, y, w, h, to in ((0, 0, 32, 16, (32, 0)), (16, 16, 24, 16, (16, 32)), (40, 16, 16, 16, (40, 32))): im.paste(cut(x, y, w, h), (to[0]*S, to[1]*S))
    return im

def horns(line):
    """one box a step of the curve, in the head's own space (pixels, y down): centre, half side, half length, half depth, shade"""
    out = []
    for pts, ws in LINES[line][2]:
        p = spline([tuple(q) for q in pts], 9); n = len(p) - 1
        for i in range(n):
            f = i/n*(len(ws)-1); j = min(int(f), len(ws)-2); wd = ws[j] + (ws[j+1]-ws[j])*(f-j); mid = (np.array(p[i]) + p[i+1])/2; dr = np.array(p[i+1]) - p[i]; ln = np.linalg.norm(dr); up = dr/ln
            side = np.cross(up, [0, 1., 0] if line in ("urashiki", "isshiki") else [0, 0, 1.]); side = side/np.linalg.norm(side) if np.linalg.norm(side) > .05 else np.array([1., 0, 0]); fr = np.cross(side, up)
            flip = lambda v: [round(float(v[0]), 3), round(float(-v[1]), 3), round(float(v[2]), 3)]
            out.append(flip(mid - np.array([0, 24, 0])) + flip(side*wd/2) + flip(up*ln*.62) + flip(fr*wd/2) + [.88 if i % 3 == 0 else 1])
    return out

def icon(line):
    """the open palm's mark on its glow, 256 px"""
    m = texture(line, 0).crop((48*S, 16*S, 52*S, 20*S)); box = m.getbbox() or (0, 0, m.width, m.height)
    m = m.crop(box); side = max(m.size); sq = Image.new("RGBA", (side, side)); sq.paste(m, ((side-m.width)//2, (side-m.height)//2)); sq = sq.resize((208, 208), Image.LANCZOS)
    g = LINES[line][1]; ys, xs = np.mgrid[0:256, 0:256]; r = np.hypot(xs-127.5, ys-127.5)/124
    disc = np.zeros((256, 256, 4)); disc[..., :3] = np.array(g)*(1.05 - .45*r[..., None]).clip(0, 1); disc[..., 3] = 255*np.clip((1-r)*30, 0, 1)
    rim = (r > .9) & (r <= 1); disc[rim, :3] = INK
    im = Image.fromarray(disc.clip(0, 255).astype("uint8")); im.alpha_composite(sq, (24, 24)); return im

def game():
    import json
    R = HERE + "/../../src/main/resources/assets/naruto_shinobi_nations/"; T = R + "textures/entity/karma/"; I = R + "textures/item/karma/"
    [os.makedirs(d, exist_ok=True) for d in (T, I)]
    for n in LINES:
        for i in range(4):
            for slim in (0, 1): game_mark(n, i, slim).quantize(255, method=Image.Quantize.FASTOCTREE).save(f"{T}{n}_{i}{'_slim' if slim else ''}.png", optimize=True)
        icon(n).save(I + n + ".png", optimize=True)
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "naruto_shinobi_nations:item/karma/" + n}}, open(R + f"models/item/karma_{n}.json", "w"), indent=2)
    json.dump({n: {"glow": LINES[n][1], "color": LINES[n][3], "boxes": horns(n)} for n in LINES}, open(R + "karma/horns.json", "w") if os.makedirs(R + "karma", exist_ok=True) is None else None, separators=(",", ":"))
    grain = np.random.RandomState(5).normal(236, 7, (128, 1)).repeat(128, 1) + np.random.RandomState(6).normal(0, 4, (128, 128)); g = np.zeros((128, 128, 4), "uint8"); g[..., :3] = grain.clip(190, 255)[..., None]; g[..., 3] = 255
    Image.fromarray(g).save(T + "horn.png", optimize=True)
    scroll = json.load(open(R + "models/item/otsutsuki_clan_scroll.json")); order = [o["model"].rsplit("_", 1)[1] for o in scroll["overrides"]]
    json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "naruto_shinobi_nations:item/karma/momoshiki"},
               "overrides": [{"predicate": o["predicate"], "model": "naruto_shinobi_nations:item/karma_" + n} for o, n in zip(scroll["overrides"], order)]}, open(R + "models/item/karma.json", "w"), indent=2)

if __name__ == "__main__":
    if sys.argv[1] == "game": game()
    else:
        names = list(LINES); pick = sys.argv[2:]
        if pick: sheet(pick, HERE + "/previews/karma_deneme.jpg")
        else: sheet(names[:5], HERE + "/previews/karma_1.jpg"); sheet(names[5:], HERE + "/previews/karma_2.jpg")
