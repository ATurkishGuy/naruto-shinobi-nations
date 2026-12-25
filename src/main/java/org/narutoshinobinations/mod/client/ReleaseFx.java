package org.narutoshinobinations.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.narutoshinobinations.mod.client.OtsutsukiFx.Pen;

import static org.narutoshinobinations.mod.client.OtsutsukiFx.CORE;
import static org.narutoshinobinations.mod.client.OtsutsukiFx.DARK;
import static org.narutoshinobinations.mod.client.OtsutsukiFx.FLOW;
import static org.narutoshinobinations.mod.client.OtsutsukiFx.X;
import static org.narutoshinobinations.mod.client.OtsutsukiFx.Y;
import static org.narutoshinobinations.mod.client.OtsutsukiFx.Z;
import static org.narutoshinobinations.mod.client.OtsutsukiFx.h;
import static org.narutoshinobinations.mod.client.OtsutsukiFx.orb;
import static org.narutoshinobinations.mod.client.OtsutsukiFx.out;
import static org.narutoshinobinations.mod.client.OtsutsukiFx.side;

/** The shapes of the blended natures (ReleaseManager): lava, mist, sand, crystal, dust. Textures: assets-source/releases/make_fx.py. */
final class ReleaseFx {
    private static final int WHITE = 0xFFFFFF;
    private static final RenderType LAVA = OtsutsukiFx.solid("rel_lava"), SAND = OtsutsukiFx.solid("rel_sand"),
            MIST = RenderType.entityTranslucentEmissive(OtsutsukiFx.texture("rel_mist"))   /* writes no depth: clouds do not cut each other */, CRYSTAL = RenderType.entityTranslucent(OtsutsukiFx.texture("rel_crystal"));

    private ReleaseFx() {}

    /** pen draws at full brightness, lit in the world's light; a and b span the plane across the look. */
    static void draw(String shape, String colour, Pen pen, Pen lit, float t, float s, Vec3 look, Vec3 a, Vec3 b, Vec3 middle, Entity on, int seed) {
        boolean lava = colour.equals("lava");
        RenderType skin = lava ? LAVA : colour.equals("crystal") ? CRYSTAL : SAND;
        Pen body = lava ? pen : lit;
        int tint = lava ? WHITE : pen.core();
        switch (shape) {
            case "glob" -> {   // a lump in flight, its tail breaking into drops
                if (lava) body.ball(skin, Vec3.ZERO, s, t * 0.05F, t * 0.2F, 2, tint, 1, false);
                else for (int i = 0; i < 9; i++) lump(lit, SAND, new Vec3(h(i) - 0.5, h(i + 20) - 0.5, h(i + 40) - 0.5).scale(s * 1.3), s * (0.35F + 0.3F * h(i + 3)), i + (int) (t * 0.5F), tint);
                for (int i = 1; lava && i < 5; i++) body.ball(skin, look.scale(-s * i * 0.75).add(a.scale(Math.sin(t + i * 2) * s * 0.25)), s * (0.75F - i * 0.14F), t * 0.05F, i, 1, tint, 1, false);
                if (lava) pen.light(Vec3.ZERO, s * 3, 0xFF6A10, 0.8F);
            }
            case "pool" -> pool(pen, lit, colour, skin, body, tint, t, s, seed);
            case "shell" -> {   // set in quicklime: lumps climbing from the feet to the chest
                float in = out(t / 8), tall = on == null ? 1.8F : on.getBbHeight();
                for (int i = 0; i < 26; i++) {
                    float y = h(i * 7) * h(i * 7) * tall * 0.8F * in, p = i * 2.4F, r = s * (0.62F - y / tall * 0.25F);
                    lump(lit, SAND, new Vec3(Mth.cos(p) * r, y, Mth.sin(p) * r), s * (0.3F + 0.2F * h(i)) * in, i, tint);
                }
            }
            case "rock" -> {
                for (int i = 0; i < 6; i++) {
                    float p = i * 2.1F + t * 0.12F;
                    lump(pen, LAVA, a.scale(Mth.cos(p) * s * 0.42).add(b.scale(Mth.sin(p) * s * 0.42)).add(look.scale((h(i) - 0.5) * s)), s * 0.72F, i + (int) (t * 0.5F), WHITE);
                }
                pen.light(Vec3.ZERO, s * 3.4F, 0xFF6A10, 0.8F);
                for (int i = 0; i < 3; i++) pen.band(FLOW, look.scale(-s), s * (0.9F - i * 0.2F), look.scale(-s * (3.5 + i)), 0.05F, a, b, t * 0.05F, -t * 0.2F, 2, i == 0 ? 0xFF6410 : 0xFFD070, 0.7F, 0);
            }
            case "shuriken" -> {   // four long blades round a ball
                Vec3 u = X.scale(Mth.cos(t * 0.9F)).add(Z.scale(Mth.sin(t * 0.9F))), w = u.cross(Y);
                orb(pen, Vec3.ZERO, s * 0.3F, "fire");
                pen.ball(LAVA, Vec3.ZERO, s * 0.24F, t * 0.1F, 0, 2, WHITE, 1, false);
                for (int i = 0; i < 4; i++) {
                    Vec3 d = i == 0 ? u : i == 1 ? w : i == 2 ? u.reverse() : w.reverse(), e = d.cross(Y);
                    for (int k = 0; k < 3; k++) {
                        float r = s * (1 - k * 0.12F), wide = s * (0.34F - k * 0.08F);
                        pen.quad(pen.buffers().getBuffer(k == 2 ? LAVA : FLOW), d.scale(s * 0.2).add(e.scale(wide)).add(0, 0.02 * k, 0), d.scale(s * 0.2).subtract(e.scale(wide * 0.4)).add(0, 0.02 * k, 0),
                                d.scale(r).subtract(e.scale(s * 0.3)), d.scale(r * 0.97).subtract(e.scale(s * 0.24)), 0, 0, 1, 1, k == 0 ? 0xFF6410 : WHITE, 0.95F, k == 2 ? 1 : 0.5F);
                    }
                }
                pen.disc(OtsutsukiFx.GLOW, Vec3.ZERO, X, Z, s * 1.5F, 0, 0xFF7A18, 0.6F);
                pen.band(FLOW, Vec3.ZERO, s, Y.scale(0.05), s * 1.12F, X, Z, -t * 0.2F, 0, 5, 0xFFD070, 0.7F, 0);
            }
            case "mist" -> {
                float in = out(t / 25) * Mth.clamp((180 - t) / 25, 0, 1);
                for (int i = 0; i < 46; i++) {
                    float p = i * 2.4F + t * 0.006F * (i % 2 == 0 ? 1 : -1), r = s * Mth.sqrt(i / 46F) * in;
                    puff(lit, new Vec3(Mth.cos(p) * r, s * (0.24 + 0.1 * h(i)) + h(i * 3) * 2.4 + Mth.sin(t * 0.04F + i) * 0.3, Mth.sin(p) * r), s * (0.26F + 0.1F * h(i)), i, i % 3 == 0 ? pen.core() : pen.rim(), 0.5F * in);
                }
            }
            case "steam" -> {   // steam off the shoulders, two jets at the back
                float tall = on == null ? 1.8F : on.getBbHeight(), in = Mth.clamp(t / 10, 0, 1);
                for (int i = 0; i < 14; i++) {
                    float k = (t * 0.035F + h(i * 5)) % 1, p = i * 2.4F + k;
                    puff(lit, new Vec3(Mth.cos(p) * (0.35 + k * 0.5), tall * (0.35 + 0.95 * k), Mth.sin(p) * (0.35 + k * 0.5)), 0.28F + 0.45F * k, i, WHITE, 0.55F * (1 - k) * in * Math.min(1, k * 6));
                }
                pen.band(FLOW, Y.scale(0.1), 0.55F, Y.scale(tall), 0.35F, X, Z, t * 0.02F, -t * 0.06F, 2, 0xFFC8B0, 0.3F * in, 0);
            }
            case "geyser" -> {
                float up = out(t / 7) * s, fade = Mth.clamp((26 - t) / 10, 0, 1);
                for (int i = 0; i < 6; i++) {
                    Vec3 lo = Y.scale(up * i / 6), hi = Y.scale(up * (i + 1) / 6);
                    pen.band(FLOW, lo, 0.75F + i * 0.05F, hi, 0.8F + i * 0.05F, X, Z, t * 0.05F, t * 0.35F, 2, 0xD8F0FF, 0.9F * fade, 0.9F * fade);
                    pen.band(CORE, lo, 0.4F, hi, 0.4F, X, Z, 0, 0, 1, WHITE, 0.55F * fade, 0.55F * fade);
                }
                for (int i = 0; i < 18; i++) {
                    float p = i * 2.4F, k = (t * 0.05F + h(i)) % 1;
                    puff(lit, new Vec3(Mth.cos(p) * (0.6 + 1.7 * k), up * (i % 3 == 0 ? k * 0.3 : 0.75 + 0.35 * k), Mth.sin(p) * (0.6 + 1.7 * k)), 0.9F + k, i, WHITE, 0.6F * fade * (1 - k * 0.6F));
                }
            }
            case "laser" -> {   // a bolt of light with its bent wake
                pen.bar(CORE, look.scale(-s), look.scale(s * 0.15), 0.02F, 0.09F, 0, 1, pen.core(), 1);
                pen.bar(FLOW, look.scale(-s * 1.3), look.scale(s * 0.2), 0.05F, 0.24F, -t * 0.3F, 2, pen.rim(), 0.85F);
                pen.bolt(look.scale(-s), Vec3.ZERO, 0.02F, seed);
                pen.light(Vec3.ZERO, 0.9F, pen.rim(), 0.9F);
            }
            case "cloud" -> {
                float in = out(t / 16) * Mth.clamp((130 - t) / 15, 0, 1);
                for (int i = 0; i < 44; i++) {
                    float p = i * 2.4F + t * 0.004F, r = s * Mth.sqrt(i / 44F) * in;
                    puff(lit, new Vec3(Mth.cos(p) * r, h(i * 3) * 2.6 - 1 + (1 - r / s) * 1.4, Mth.sin(p) * r), s * (0.26F + 0.08F * h(i)), i, i % 3 == 0 ? 0x5C6684 : 0x343A52, 0.92F * in);
                }
                for (int i = 0; i < 3; i++) {   // lightning within
                    int beat = (int) (t / 5) * 13 + i * 31;
                    if (h(beat) < 0.45F) continue;
                    double p = h(beat + 1) * 6.28, q = p + 1 + h(beat + 2) * 2;
                    pen.bolt(new Vec3(Math.cos(p) * s * 0.7, -1, Math.sin(p) * s * 0.7), new Vec3(Math.cos(q) * s * 0.6, -1.4, Math.sin(q) * s * 0.6), 0.09F, beat);
                }
            }
            case "strike" -> {
                float fade = Mth.clamp((9 - t) / 5, 0, 1);
                pen.bolt(Y.scale(s), Vec3.ZERO, 0.2F * fade, seed);
                pen.bolt(Y.scale(s), new Vec3(0.3, 0, -0.2), 0.1F * fade, seed + 5);
                for (int i = 0; i < 4; i++) pen.bolt(Y.scale(s * (0.3 + i * 0.15)), new Vec3(Math.cos(i * 1.7) * 2.6, s * i * 0.08, Math.sin(i * 1.7) * 2.6), 0.05F * fade, seed + i + 9);
                pen.light(Y.scale(0.4), 3.4F * fade, pen.rim(), 0.9F * fade);
            }
            case "orbs" -> {
                for (int i = 0; i < 3; i++) {
                    float p = t * 0.13F + i * Mth.TWO_PI / 3;
                    orb(pen, middle.add(Mth.cos(p) * 1.5, 0.35 + 0.25 * Mth.sin(t * 0.1F + i * 2), Mth.sin(p) * 1.5), 0.34F, colour);
                }
            }
            case "needle" -> {
                thorn(lit, SAND, look.scale(-s), look, s * 1.8F, 0.075F, tint, 4);
                thorn(lit, SAND, look.scale(-s), look.reverse(), s * 0.4F, 0.075F, tint, 4);
            }
            case "thorn" -> {   // one spike growing out, a few branches on it
                float length = s * out(t / 5), root = Math.min(0.55F, 0.1F + s * 0.06F);
                thorn(body, skin, Vec3.ZERO, look, length, root, tint, 6);
                for (int i = 0; i < 3; i++) {
                    float k = 0.3F + i * 0.2F;
                    Vec3 d = look.add(a.scale(Mth.cos(i * 2.1F + seed) * 0.9)).add(b.scale(Mth.sin(i * 2.1F + seed) * 0.9)).normalize();
                    thorn(body, skin, look.scale(length * k), d, length * 0.25F, root * 0.5F, tint, 5);
                }
            }
            case "burr" -> {   // iron sand drawn together, then all spikes
                float in = out(t / 18);
                lit.ball(SAND, Vec3.ZERO, s * in, t * 0.03F, t * 0.02F, 3, tint, 1, false);
                for (int i = 0; i < 22; i++) {
                    float y = 1 - 2 * (i + 0.5F) / 22, q = Mth.sqrt(1 - y * y), p = i * 2.4F;
                    Vec3 d = new Vec3(q * Mth.cos(p), y, q * Mth.sin(p));
                    thorn(lit, SAND, d.scale(s * 0.8 * in), d, (t > 24 ? 2.2F : 0.7F) * s * 0.6F * in, 0.4F, tint, 5);
                }
                for (int i = 0; i < 3; i++) lit.band(MIST, Y.scale((i - 1) * s * 0.5), s * (2.6F - 1.4F * in), Y.scale((i - 1) * s * 0.5 + 0.7), s * (2.7F - 1.4F * in), X, Z, t * 0.03F, 0, 4, tint, 0.9F * (1 - in * 0.6F), 0);
            }
            case "sandring" -> {
                for (int i = 0; i < 3; i++) {   // streams of sand winding round him
                    Vec3 prev = null;
                    for (int k = 0; k <= 12; k++) {
                        float p = t * 0.07F + i * 2.1F + k * 0.16F;
                        Vec3 at = middle.add(Mth.cos(p) * 1.05, Mth.sin(p * 1.5F + i) * 0.45, Mth.sin(p) * 1.05);
                        if (prev != null) lit.bar(SAND, prev, at, 0.02F + 0.11F * Mth.sin(Mth.PI * (k - 1) / 12), 0.02F + 0.11F * Mth.sin(Mth.PI * k / 12), k * 0.1F, 0.1F, tint, 1);
                        prev = at;
                    }
                }
            }
            case "wall" -> {   // the sand that threw itself in the way
                float in = out(t / 3), fall = Mth.clamp((t - 9) / 5, 0, 1);
                Vec3 u = side(look);
                for (int i = 0; i < 34; i++) {
                    float x = (i % 7 - 3) / 3F + (h(i) - 0.5F) * 0.25F, y = (i / 7 - 2) / 2F + (h(i + 40) - 0.5F) * 0.3F;
                    if (x * x + y * y > 1.35F) continue;
                    Vec3 at = look.scale(s * (0.85 - 0.3 * (x * x + y * y))).add(u.scale(x * s)).add(0, y * s * in - fall * fall * 1.6, 0);
                    lump(lit, SAND, at, s * 0.24F * in * (1 - fall * 0.5F), i, tint);
                }
            }
            case "coffin" -> {   // closes from the feet up, shudders, is drawn tight
                float in = out(t / 14), squeeze = t > 44 ? 0.78F : 1 + 0.03F * Mth.sin(t * 1.3F);
                for (int row = 0; row < 7; row++) {
                    float y = row * 0.31F * s, r = s * (0.55F + 0.22F * Mth.sin(row * 0.55F)) * squeeze;
                    if (row / 7F > in) break;
                    for (int i = 0; i < 9; i++) {
                        float p = i * 0.698F + row * 0.35F + t * 0.02F;
                        lump(lit, SAND, new Vec3(Mth.cos(p) * r, y, Mth.sin(p) * r), s * 0.3F * squeeze, row * 9 + i, tint);
                    }
                }
                for (int i = 0; i < 4; i++) {   // sand still running up to it
                    float p = i * 1.57F;
                    lit.bar(SAND, new Vec3(Mth.cos(p) * s * 2.4, 0.03, Mth.sin(p) * s * 2.4), new Vec3(Mth.cos(p) * s * 0.6, 0.35 * s, Mth.sin(p) * s * 0.6), 0.05F, 0.26F * s, -t * 0.06F, 1, tint, 1);
                }
            }
            case "hex" -> {   // a six-pointed star of crystal, spinning
                for (int i = 0; i < 6; i++) {
                    float p = i * Mth.PI / 3 + t * 0.8F;
                    thorn(pen, CRYSTAL, Vec3.ZERO, X.scale(Mth.cos(p)).add(Z.scale(Mth.sin(p))), s, s * 0.26F, tint, 4);
                }
                pen.light(Vec3.ZERO, s * 1.4F, pen.rim(), 0.45F);
            }
            case "prison" -> {   // a stand of crystal round the body
                float in = out(t / 7);
                for (int i = 0; i < 9; i++) {
                    float p = i * 2.4F, r = i == 0 ? 0 : 0.42F * s;
                    Vec3 d = new Vec3(Mth.cos(p) * (i == 0 ? 0 : 0.22), 1, Mth.sin(p) * (i == 0 ? 0 : 0.22)).normalize();
                    thorn(pen, CRYSTAL, new Vec3(Mth.cos(p) * r, -0.1, Mth.sin(p) * r), d, s * (i == 0 ? 2.7F : 1.3F + h(i) * 0.9F) * in, s * (i == 0 ? 0.62F : 0.34F), tint, 6);
                }
                pen.light(middle, s * 1.9F, pen.rim(), 0.35F);
            }
            case "shards" -> {
                float k = Mth.clamp(t / 14, 0, 1);
                for (int i = 0; i < 26; i++) {
                    float y = 1 - 2 * (i + 0.5F) / 26, q = Mth.sqrt(1 - y * y), p = i * 2.4F;
                    Vec3 d = new Vec3(q * Mth.cos(p), y, q * Mth.sin(p));
                    thorn(pen, CRYSTAL, d.scale(s * out(k)).add(0, -k * k * 1.5, 0), new Vec3(h(i) - 0.5, h(i + 9) - 0.5, h(i + 19) - 0.5).normalize(), s * 0.16F * (1 - k), s * 0.05F * (1 - k), tint, 4);
                }
            }
            case "afterimage" -> {   // a standing figure of light that thins out
                float fade = Mth.clamp((16 - t) / 14, 0, 1) * 0.6F;
                Vec3 ahead = new Vec3(look.x, 0, look.z).normalize(), wide = side(ahead);
                double[][] parts = {{0, 1.62, .25, .25, .25}, {0, 1.05, .25, .36, .13}, {-.37, 1.05, .12, .36, .13}, {.37, 1.05, .12, .36, .13}, {-.13, .35, .12, .35, .13}, {.13, .35, .12, .35, .13}};
                for (double[] q : parts) {
                    Vec3 m = wide.scale(q[0]).add(0, q[1], 0), dx = wide.scale(q[2]), dy = Y.scale(q[3]), dz = ahead.scale(q[4]);
                    for (int i = 0; i < 6; i++) {
                        Vec3 n = i < 2 ? dz : i < 4 ? dx : dy, u = i < 2 ? dx : i < 4 ? dz : dx, v = i < 4 ? dy : dz, c = m.add(n.scale(i % 2 == 0 ? 1 : -1));
                        pen.quad(pen.buffers().getBuffer(CORE), c.subtract(u).subtract(v), c.add(u).subtract(v), c.add(u).add(v), c.subtract(u).add(v), 0, 0, 1, 1, i % 2 == 0 ? pen.core() : pen.rim(), fade * 0.7F, fade);
                    }
                }
            }
            case "trail" -> {
                float fade = Mth.clamp((13 - t) / 11, 0, 1);
                for (int i = 0; i < 5; i++) {
                    Vec3 off = a.scale(Math.cos(i * 1.26 + seed) * 0.35).add(b.scale(Math.sin(i * 1.26 + seed) * 0.7));
                    pen.bar(i == 0 ? CORE : FLOW, off, look.scale(s).add(off.scale(0.4)), 0.02F * fade, (0.05F + 0.03F * i) * fade, -t * 0.2F, 3, i % 2 == 0 ? pen.core() : pen.rim(), fade);
                }
            }
            case "halo" -> {   // ReleaseManager.halo burns along the same circle
                float r = s * (1 - 0.8F * Math.min(t, 80) / 80), in = out(t / 7);
                for (int i = 0; i < 3; i++) {
                    float w = 0.16F + i * 0.17F, beat = 0.06F * Mth.sin(t * 0.7F + i);
                    pen.band(i == 0 ? CORE : FLOW, Y.scale(-w * in), r + beat, Y.scale(w * in), r + beat, X, Z, t * 0.05F * (i % 2 == 0 ? 1 : -1), 0, 6, i == 2 ? pen.rim() : pen.core(), 0.95F - i * 0.2F, 0.95F - i * 0.2F);
                    pen.band(FLOW, Y.scale(beat), r - w * 1.4F, Y.scale(beat), r + w * 1.4F, X, Z, -t * 0.04F, 0, 6, pen.rim(), 0.6F, 0.6F);
                }
                for (int i = 0; i < 7; i++) {   // arcs jumping along it
                    float p = i * 0.9F + (int) (t / 3) * 1.7F;
                    pen.bolt(new Vec3(Mth.cos(p) * r, 0, Mth.sin(p) * r), new Vec3(Mth.cos(p + 0.5F) * r, 0.5 + h(i + (int) t), Mth.sin(p + 0.5F) * r), 0.03F, i);
                }
            }
            case "pillar" -> {
                float in = out(t / 9) * Mth.clamp((132 - t) / 10, 0, 1), top = 70 * (1 - Mth.clamp(t / 6, 0, 1));
                for (int i = 0; i < 14; i++) {   // from the sky down
                    Vec3 lo = Y.scale(Math.max(top, i * 5)), hi = Y.scale((i + 1) * 5);
                    if (hi.y <= top) continue;
                    pen.band(CORE, lo, s * 0.3F * in, hi, s * 0.3F * in, X, Z, 0, 0, 1, pen.core(), 1, 1);
                    pen.band(FLOW, lo, s * 0.62F * in, hi, s * 0.62F * in, X, Z, t * 0.05F, t * 0.4F, 2, pen.core(), 0.9F, 0.9F);
                    pen.band(FLOW, lo, s * in, hi, s * in, X, Z, -t * 0.04F, t * 0.3F, 3, pen.rim(), 0.75F, 0.75F);
                }
                for (int i = 0; i < 3; i++) {
                    float k = (t * 0.07F + i / 3F) % 1;
                    pen.band(FLOW, Y.scale(0.1), s * (0.8F + k * 1.6F) * in, Y.scale(0.5), s * (1 + k * 1.8F) * in, X, Z, t * 0.03F, 0, 5, pen.rim(), 0.9F * (1 - k), 0);
                }
                for (int i = 0; i < 4; i++) pen.bolt(Y.scale(6 + i * 2), new Vec3(Math.cos(i * 1.6 + (int) (t / 4)) * s * 1.6, 0, Math.sin(i * 1.6 + (int) (t / 4)) * s * 1.6), 0.06F * in, i);
                pen.light(Y, s * 2.4F * in, pen.rim(), 0.9F);
            }
            case "dustcube" -> {   // clear walls, bright edges, the ball in the middle that goes off
                float in = out(t / Math.max(7, s * 0.8F)), r = s / 2 * in;   // a great cube grows for over a second
                Vec3[] c = new Vec3[8];
                for (int i = 0; i < 8; i++) c[i] = new Vec3((i & 1) == 0 ? -r : r, (i & 2) == 0 ? -r : r, (i & 4) == 0 ? -r : r);
                int[][] walls = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};
                for (int[] w : walls) {
                    pen.quad(pen.buffers().getBuffer(CORE), c[w[0]], c[w[1]], c[w[2]], c[w[3]], 0, 0, 1, 1, 0xF4F8FF, 0.2F, 0.2F);
                    pen.quad(pen.buffers().getBuffer(FLOW), c[w[0]], c[w[1]], c[w[2]], c[w[3]], t * 0.02F, 0, t * 0.02F + 2, 2, WHITE, 0.28F, 0.28F);
                }
                float w = Math.max(0.02F, s * 0.012F);
                for (int i = 0; i < 8; i++) for (int bit = 1; bit < 8; bit <<= 1) if ((i & bit) == 0) {
                    pen.bar(CORE, c[i], c[i | bit], w, w, 0, 1, WHITE, 1);
                    pen.bar(FLOW, c[i], c[i | bit], w * 3, w * 3, t * 0.05F, 2, 0xD8E6FF, 0.5F);
                }
                orb(pen, Vec3.ZERO, s * 0.14F * in * (1 + 0.1F * Mth.sin(t)), "white");
            }
            case "dustbeam" -> {
                float in = out(t / 4), fade = Mth.clamp((18 - t) / 7, 0, 1), r = 1.7F * in;
                for (int i = 0; i < 15; i++) {
                    Vec3 p = look.scale(s * i / 15 * in), q = look.scale(s * (i + 1) / 15 * in);
                    pen.band(CORE, p, r * 0.3F, q, r * 0.3F, a, b, 0, 0, 1, WHITE, fade, fade);
                    pen.band(FLOW, p, r * 0.65F, q, r * 0.65F, a, b, t * 0.08F, -t * 0.4F, 2, WHITE, fade * 0.9F, fade * 0.9F);
                    pen.band(CORE, p, r, q, r, a, b, 0, 0, 1, 0xE8F0FF, fade * 0.22F, fade * 0.22F);
                    pen.band(FLOW, q, r * 0.98F, q.add(look.scale(0.25)), r * 1.05F, a, b, t * 0.05F, 0, 3, WHITE, fade, 0);
                }
            }
            default -> { }
        }
    }

    private static void pool(Pen pen, Pen lit, String colour, RenderType skin, Pen body, int tint, float t, float s, int seed) {
        boolean steam = colour.equals("steam");
        float in = out(t / 8), beat = t * 0.004F;
        int n = 28;
        var vc = body.buffers().getBuffer(steam ? FLOW : skin);
        for (int layer = 0; layer < 2; layer++) for (int i = 0; i < n; i++) {   // a rim that is no circle, a second lower lip under it
            float p0 = Mth.TWO_PI * i / n, p1 = Mth.TWO_PI * (i + 1) / n, r0 = edge(p0, seed) * s * in * (1 + layer * 0.1F), r1 = edge(p1, seed) * s * in * (1 + layer * 0.1F);
            Vec3 at = new Vec3(0, 0.03 - layer * 0.02, 0), q0 = at.add(Mth.cos(p0) * r0, 0, Mth.sin(p0) * r0), q1 = at.add(Mth.cos(p1) * r1, 0, Mth.sin(p1) * r1);
            int rgb = layer == 1 && colour.equals("lava") ? 0x8A4030 : tint;
            float k = 0.35F;   // the picture lies on the world, it does not turn with the wedge
            body.v(vc, at, beat, beat, rgb, 1);
            body.v(vc, q0, beat + (float) q0.x * k, beat + (float) q0.z * k, rgb, 1);
            body.v(vc, q1, beat + (float) q1.x * k, beat + (float) q1.z * k, rgb, 1);
            body.v(vc, at, beat, beat, rgb, 1);
        }
        if (colour.equals("lime")) return;
        for (int i = 0; i < 6; i++) {   // bubbles
            float k = (t * 0.03F + h(i + seed)) % 1, p = i * 2.4F, r = s * 0.6F * h(i * 3 + 1) * in;
            body.ball(steam ? FLOW : skin, new Vec3(Mth.cos(p) * r, 0.02, Mth.sin(p) * r), s * 0.13F * Mth.sin(k * Mth.PI), 0, 0, 1, tint, 0.95F, true);
        }
        if (steam) for (int i = 0; i < 5; i++) puff(lit, new Vec3(Mth.cos(i * 1.3F) * s * 0.4, 0.4 + (t * 0.04 + i * 0.2) % 1, Mth.sin(i * 1.3F) * s * 0.4), 0.7F, i, WHITE, 0.45F);
        else pen.light(Y.scale(0.5), s * 1.3F, 0xFF6A10, 0.4F * in);
    }

    private static float edge(float p, int seed) {
        return 0.84F + 0.1F * Mth.sin(p * 3 + seed) + 0.08F * Mth.sin(p * 5 + seed * 1.7F);
    }

    /** A soft cloud facing the camera, one of the four on the sheet. */
    private static void puff(Pen pen, Vec3 at, float r, int seed, int rgb, float alpha) {
        var cam = Minecraft.getInstance().gameRenderer.getMainCamera();
        var level = Minecraft.getInstance().level;   // that picture shines by itself, so the world's light goes into the colour
        float day = Math.max(LightTexture.block(pen.light()), LightTexture.sky(pen.light()) * (level == null ? 1 : level.getSkyDarken(1))) / 15 * 0.85F + 0.15F;
        rgb = (int) ((rgb >> 16 & 255) * day) << 16 | (int) ((rgb >> 8 & 255) * day) << 8 | (int) ((rgb & 255) * day);
        double turn = seed * 1.3 + pen.time() * 0.006;
        Vec3 l = new Vec3(cam.getLeftVector()), up = new Vec3(cam.getUpVector());
        Vec3 x = l.scale(Math.cos(turn) * r).add(up.scale(Math.sin(turn) * r)), y = up.scale(Math.cos(turn) * r).subtract(l.scale(Math.sin(turn) * r));
        float u = (seed & 1) * 0.5F, v = (seed >> 1 & 1) * 0.5F;
        pen.quad(pen.buffers().getBuffer(MIST), at.subtract(x).subtract(y), at.add(x).subtract(y), at.add(x).add(y), at.subtract(x).add(y), u, v, u + 0.5F, v + 0.5F, rgb, alpha, alpha);
    }

    /** A rough block, turned its own way. */
    private static void lump(Pen pen, RenderType type, Vec3 at, float r, int seed, int rgb) {
        Vec3 x = new Vec3(h(seed) - 0.5, h(seed + 11) - 0.5, h(seed + 23) - 0.5).normalize(), y = side(x), z = x.cross(y);
        pen.box(type, at, x.scale(r), y.scale(r * (0.7 + 0.4 * h(seed + 5))), z.scale(r * (0.7 + 0.4 * h(seed + 7))), rgb);
    }

    /** A spike of n sides from its root to its point: straight for the most part, then cut to the tip; each side its own shade. */
    private static void thorn(Pen pen, RenderType type, Vec3 root, Vec3 dir, float length, float r, int rgb, int n) {
        Vec3 a = side(dir), b = dir.cross(a).normalize(), neck = root.add(dir.scale(length * 0.7)), tip = root.add(dir.scale(length));
        var vc = pen.buffers().getBuffer(type);
        for (int i = 0; i < n; i++) {
            float p0 = Mth.TWO_PI * i / n, p1 = Mth.TWO_PI * (i + 1) / n, shade = 0.62F + 0.38F * Mth.abs(Mth.cos(p0 + 0.6F));
            int c = (int) ((rgb >> 16 & 255) * shade) << 16 | (int) ((rgb >> 8 & 255) * shade) << 8 | (int) ((rgb & 255) * shade);
            Vec3 d0 = a.scale(Mth.cos(p0)).add(b.scale(Mth.sin(p0))), d1 = a.scale(Mth.cos(p1)).add(b.scale(Mth.sin(p1)));
            float u0 = i / (float) n, u1 = (i + 1F) / n, v = Math.max(0.3F, length * 0.25F);
            pen.quad(vc, root.add(d0.scale(r)), root.add(d1.scale(r)), neck.add(d1.scale(r * 0.72)), neck.add(d0.scale(r * 0.72)), u0, 0, u1, v, c, 0.94F, 0.94F);
            pen.quad(vc, neck.add(d0.scale(r * 0.72)), neck.add(d1.scale(r * 0.72)), tip, tip, u0, v, u1, v * 1.4F, c, 0.94F, 0.94F);
        }
    }
}
