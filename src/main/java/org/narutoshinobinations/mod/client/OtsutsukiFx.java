package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.narutoshinobinations.mod.JutsuModelEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/**
 * The drawn effects of the later Ōtsutsuki lines (OtsutsukiTechniques): every "ots_<shape>[_<colour>]" kind of
 * JutsuModelEntity without a model file. Spheres, discs, ribbons and tubes in our own textures (assets-source/
 * otsutsuki-v3/make_fx.py); no particles. Scale is the radius, the edge or the length in blocks.
 */
final class OtsutsukiFx {
    /** Drawn by GeckoLib from their own files instead. */
    static final java.util.Set<String> MODELS = java.util.Set.of("ots_hound", "ots_pheasant", "ots_serpent", "ots_avatar", "ots_fist", "ots_vacuumfist", "ots_panther", "ots_crystaldragon");
    static final RenderType FLOW = glow("ots_flow"), GLOW = glow("ots_glow"), CORE = glow("ots_core"), SEAL = glow("ots_seal"),
            CUBE = solid("ots_cube"), STONE = solid("ots_stone"), DARK = solid("ots_core");
    /** Bright middle, rim. */
    private static final Map<String, int[]> COLOURS = new HashMap<>();
    static {
        COLOURS.put("crimson", new int[] {0xFFC8BE, 0xE0102C});
        COLOURS.put("fire", new int[] {0xFFF0B0, 0xFF6410});
        COLOURS.put("purple", new int[] {0xF6DCFF, 0x8A20E8});
        COLOURS.put("green", new int[] {0xE6FFE0, 0x26C860});
        COLOURS.put("violet", new int[] {0xF0EEFF, 0x6A54FF});
        COLOURS.put("wind", new int[] {0xFFFFFF, 0x8AD6E8});
        COLOURS.put("gold", new int[] {0xFFF4C0, 0xE8A020});
        COLOURS.put("blue", new int[] {0xD8F2FF, 0x2A7CF0});
        COLOURS.put("ice", new int[] {0xFFFFFF, 0x8CC4F8});
        COLOURS.put("cyan", new int[] {0xEAFFFF, 0x20C8EE});
        COLOURS.put("orange", new int[] {0xFFF0C0, 0xF08A1E});
        COLOURS.put("dust", new int[] {0xE8DCD0, 0x8C7C6E});
        COLOURS.put("void", new int[] {0x18141E, 0x8E9CC8});
        COLOURS.put("swift", new int[] {0xF0FFF8, 0x30D8A8});
        COLOURS.put("plasma", new int[] {0xFFF6FF, 0xE048FF});
        COLOURS.put("scorch", new int[] {0xFFE4A8, 0xF23A10});
        COLOURS.put("lime", new int[] {0xEDEAE0, 0xBDB8A8});
        COLOURS.put("sand", new int[] {0xD9B47C, 0xA9824C});
        COLOURS.put("iron", new int[] {0x4A4852, 0x24222A});
        COLOURS.put("crystal", new int[] {0xFFC8F2, 0xE060C8});
        COLOURS.put("acid", new int[] {0xF4F6E8, 0xC8D8B8});
        COLOURS.put("storm", new int[] {0xF2FBFF, 0x4AA0F8});
        COLOURS.put("white", new int[] {0xFFFFFF, 0xDCE8FF});
        COLOURS.put("black", new int[] {0x3A1658, 0x120818});
    }

    private OtsutsukiFx() {}

    static ResourceLocation texture(String name) {
        return new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "textures/entity/" + name + ".png");
    }

    private static RenderType glow(String name) {
        return RenderType.entityTranslucentEmissive(texture(name));
    }

    static RenderType solid(String name) {
        return RenderType.entityCutoutNoCull(texture(name));
    }

    static boolean draws(String kind) {
        return kind.startsWith("ots_") && !MODELS.contains(kind);
    }

    /** What is worn is not drawn over the wearer's own eyes. */
    static boolean hidden(JutsuModelEntity e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.followed() == null || e.followed() != mc.getCameraEntity() || !mc.options.getCameraType().isFirstPerson()) return false;
        return switch (e.kind()) {
            case "ots_palm_crimson", "ots_bow", "ots_charge_crimson" -> false;
            default -> true;
        };
    }

    /** One frame's drawing place: where to, the time, the colours. */
    record Pen(PoseStack.Pose at, MultiBufferSource buffers, float time, int core, int rim, int light) {
        void v(VertexConsumer vc, Vec3 p, float u, float v, int rgb, float alpha) {
            vc.vertex(at.pose(), (float) p.x, (float) p.y, (float) p.z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (255 * Mth.clamp(alpha, 0, 1)))
                    .uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(at.normal(), 0, 1, 0).endVertex();
        }

        void quad(VertexConsumer vc, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float v0, float u1, float v1, int rgb, float a0, float a1) {
            v(vc, a, u0, v0, rgb, a0);
            v(vc, b, u1, v0, rgb, a0);
            v(vc, c, u1, v1, rgb, a1);
            v(vc, d, u0, v1, rgb, a1);
        }

        /** A ball whose streaks run round it; squash flattens it, open leaves out the lower part. */
        void ball(RenderType type, Vec3 mid, float r, float spin, float tilt, float tile, int rgb, float alpha, boolean dome) {
            VertexConsumer vc = buffers.getBuffer(type);
            int rows = r > 5 ? 16 : 10, cols = r > 5 ? 28 : 18, from = 0, to = dome ? rows / 2 : rows;
            for (int i = from; i < to; i++) for (int j = 0; j < cols; j++) {
                float t0 = Mth.PI * i / rows, t1 = Mth.PI * (i + 1) / rows, p0 = Mth.TWO_PI * j / cols, p1 = Mth.TWO_PI * (j + 1) / cols;
                float u0 = tile * j / cols + spin, u1 = tile * (j + 1) / cols + spin, v0 = tile * i / rows / 2, v1 = tile * (i + 1) / rows / 2;
                quad(vc, on(mid, r, t0, p0, tilt), on(mid, r, t0, p1, tilt), on(mid, r, t1, p1, tilt), on(mid, r, t1, p0, tilt), u0, v0, u1, v1, rgb, alpha, alpha);
            }
        }

        private static Vec3 on(Vec3 mid, float r, float theta, float phi, float tilt) {
            float s = Mth.sin(theta);
            return mid.add(new Vec3(s * Mth.cos(phi), Mth.cos(theta), s * Mth.sin(phi)).xRot(tilt).scale(r));
        }

        /** A soft light always facing the camera. */
        void light(Vec3 mid, float r, int rgb, float alpha) {
            var cam = Minecraft.getInstance().gameRenderer.getMainCamera();
            Vec3 x = new Vec3(cam.getLeftVector()).scale(r), y = new Vec3(cam.getUpVector()).scale(r);
            quad(buffers.getBuffer(GLOW), mid.subtract(x).subtract(y), mid.add(x).subtract(y), mid.add(x).add(y), mid.subtract(x).add(y), 0, 0, 1, 1, rgb, alpha, alpha);
        }

        /** A flat picture round mid, spanned by two directions, turned by spin. */
        void disc(RenderType type, Vec3 mid, Vec3 a, Vec3 b, float r, float spin, int rgb, float alpha) {
            Vec3 x = a.scale(Mth.cos(spin) * r).add(b.scale(Mth.sin(spin) * r)), y = b.scale(Mth.cos(spin) * r).subtract(a.scale(Mth.sin(spin) * r));
            quad(buffers.getBuffer(type), mid.subtract(x).subtract(y), mid.add(x).subtract(y), mid.add(x).add(y), mid.subtract(x).add(y), 0, 0, 1, 1, rgb, alpha, alpha);
        }

        /** A band between two rings round an axis (a tube, a cone, a shock wave), its streaks running round and along it. */
        void band(RenderType type, Vec3 m0, float r0, Vec3 m1, float r1, Vec3 a, Vec3 b, float turn, float run, float tile, int rgb, float a0, float a1) {
            VertexConsumer vc = buffers.getBuffer(type);
            int n = 20;
            for (int j = 0; j < n; j++) {
                float p0 = Mth.TWO_PI * j / n, p1 = Mth.TWO_PI * (j + 1) / n;
                Vec3 d0 = a.scale(Mth.cos(p0)).add(b.scale(Mth.sin(p0))), d1 = a.scale(Mth.cos(p1)).add(b.scale(Mth.sin(p1)));
                float u0 = tile * j / n + turn, u1 = tile * (j + 1) / n + turn;
                quad(vc, m0.add(d0.scale(r0)), m0.add(d1.scale(r0)), m1.add(d1.scale(r1)), m1.add(d0.scale(r1)), u0, run, u1, run + 1, rgb, a0, a1);
            }
        }

        /** A four-sided bar from p to q, its thickness easing from r0 to r1. */
        void bar(RenderType type, Vec3 p, Vec3 q, float r0, float r1, float run, float tile, int rgb, float alpha) {
            Vec3 t = q.subtract(p);
            if (t.lengthSqr() < 1.0E-8) return;
            Vec3 a = side(t), b = t.normalize().cross(a);
            Vec3[] c = {a.add(b), b.subtract(a), a.add(b).reverse(), a.subtract(b)};
            VertexConsumer vc = buffers.getBuffer(type);
            for (int k = 0; k < 4; k++) length(vc, p.add(c[k].scale(r0)), p.add(c[(k + 1) % 4].scale(r0)), q.add(c[(k + 1) % 4].scale(r1)), q.add(c[k].scale(r1)),
                    run, k * 0.25F, run + tile, k * 0.25F + 0.25F, rgb, alpha);
        }

        private void length(VertexConsumer vc, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u, float v0, float u1, float v1, int rgb, float alpha) {
            v(vc, a, u, v0, rgb, alpha);
            v(vc, b, u, v1, rgb, alpha);
            v(vc, c, u1, v1, rgb, alpha);
            v(vc, d, u1, v0, rgb, alpha);
        }

        /** A box with the whole picture on each face; shade darkens the sides so its shape reads. */
        void box(RenderType type, Vec3 mid, Vec3 x, Vec3 y, Vec3 z, int rgb) {
            VertexConsumer vc = buffers.getBuffer(type);
            face(vc, mid.add(y), x, z, rgb, 1);
            face(vc, mid.subtract(y), x, z, rgb, 0.5F);
            face(vc, mid.add(z), x, y, rgb, 0.82F);
            face(vc, mid.subtract(z), x, y, rgb, 0.82F);
            face(vc, mid.add(x), z, y, rgb, 0.66F);
            face(vc, mid.subtract(x), z, y, rgb, 0.66F);
        }

        private void face(VertexConsumer vc, Vec3 m, Vec3 a, Vec3 b, int rgb, float shade) {
            int c = (int) ((rgb >> 16 & 255) * shade) << 16 | (int) ((rgb >> 8 & 255) * shade) << 8 | (int) ((rgb & 255) * shade);
            quad(vc, m.subtract(a).add(b), m.add(a).add(b), m.add(a).subtract(b), m.subtract(a).subtract(b), 0, 0, 1, 1, c, 1, 1);
        }

        /** Forked lightning, new every other tick. */
        void bolt(Vec3 from, Vec3 to, float width, int seed) {
            int beat = (int) (time / 2) * 31 + seed * 101;
            double length = to.distanceTo(from);
            int n = Math.max(4, (int) (length * 1.6));
            Vec3 prev = from;
            for (int i = 1; i <= n; i++) {
                double wild = i == n ? 0 : Math.min(0.5, 0.12 * length);
                Vec3 at = from.lerp(to, i / (double) n).add((h(beat + i * 7) - 0.5) * wild, (h(beat + i * 7 + 1) - 0.5) * wild, (h(beat + i * 7 + 2) - 0.5) * wild);
                bar(CORE, prev, at, width, width, 0, 1, core, 0.95F);
                bar(FLOW, prev, at, width * 2.6F, width * 2.6F, time * 0.1F, 1, rim, 0.55F);
                prev = at;
            }
        }
    }

    static float h(int n) {
        return AburameSwarmDraw.hash(n);
    }

    static final Vec3 X = new Vec3(1, 0, 0), Y = new Vec3(0, 1, 0), Z = new Vec3(0, 0, 1);

    static Vec3 side(Vec3 dir) {
        Vec3 s = dir.cross(Y);
        return s.lengthSqr() < 1.0E-6 ? X : s.normalize();
    }

    static float out(float t) {   // quick, then settling
        t = 1 - Mth.clamp(t, 0, 1);
        return 1 - t * t * t;
    }

    private static final int WHITE = 0xFFFFFF;

    static void render(JutsuModelEntity e, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        if (hidden(e)) return;
        String name = e.kind().substring(4);
        int cut = name.indexOf('_');
        String shape = cut < 0 ? name : name.substring(0, cut), colour = cut < 0 ? "" : name.substring(cut + 1);
        int[] c = COLOURS.getOrDefault(colour, COLOURS.get("gold"));
        if (!COLOURS.containsKey(colour) && org.narutoshinobinations.mod.SusanooLook.known(colour)) {   // whose Susanoo did it
            int[] ramp = org.narutoshinobinations.mod.SusanooLook.of(colour).ramp();
            c = new int[] {ramp[4], ramp[2], ramp[1]};
        }
        float t = e.tickCount + partial, s = e.scale();
        Entity on = e.followed();
        stack.pushPose();
        if (on != null) {   // where the wearer is drawn this frame
            Vec3 off = on.getPosition(partial).subtract(e.getPosition(partial));
            stack.translate(off.x, off.y, off.z);
        }
        Pen pen = new Pen(stack.last(), buffers, t, c[0], c[1], LightTexture.FULL_BRIGHT), lit = new Pen(stack.last(), buffers, t, c[0], c[1], light);
        Vec3 look = on == null ? Vec3.directionFromRotation(e.getViewXRot(partial), e.getViewYRot(partial)) : on.getViewVector(partial);
        Vec3 a = side(look), b = look.cross(a).normalize();
        Vec3 middle = on == null ? Vec3.ZERO : new Vec3(0, on.getBbHeight() * 0.5, 0);
        if (colour.equals("black") && (shape.equals("blast") || shape.equals("laser"))) {
            Vec3 eye = BlackFlames.eye(pen.at);
            boolean blast = shape.equals("blast");
            float k = Mth.clamp(t / 16, 0, 1);
            for (int i = 0; i < 12; i++) {
                double turn = i * 2.4;
                if (blast) BlackFlames.flame(pen, eye, new Vec3(Math.cos(turn), -0.3 + 0.5 * h(i), Math.sin(turn)).scale(s * out(k) * (0.35 + 0.55 * h(i + 40))), new Vec3(0, s * (0.35 + 0.5 * h(i + 80)) * (1 - k * k), 0), s * 0.6 * (1 - k * k), i);
                else BlackFlames.flame(pen, eye, look.scale(-s * i / 9.0), look.scale(-s * 0.55).add(a.scale(Math.cos(turn) * 0.3)).add(b.scale(Math.sin(turn) * 0.3)), 0.7, i);
            }
        }
        switch (shape) {
            case "blackfire" -> {
                if (on != null && on.isOnFire()) BlackFlames.burning(pen, on, e.getId() % 97);
            }
            case "blackfield" -> {   // the ground itself burning
                Vec3 eye = BlackFlames.eye(pen.at);
                float in = out(t / 5);
                for (int i = 0; i < 26; i++) {
                    double r = s * Math.sqrt(i / 26.0), turn = i * 2.4;
                    BlackFlames.flame(pen, eye, new Vec3(Math.cos(turn) * r, -0.05, Math.sin(turn) * r), new Vec3(0, (0.9 + 0.8 * h(i + 7)) * in, 0), 1.15, i);
                }
            }
            case "orb" -> orb(pen, Vec3.ZERO, s * out(t / 5), colour);
            case "charge" -> {
                float r = s * Mth.clamp(t / 28, 0.05F, 1);
                Vec3 at = new Vec3(0, on == null ? 0 : on.getBbHeight() + 0.6 + s, 0);
                orb(pen, at, r, colour);
                for (int i = 0; i < 5; i++) {   // chakra drawn into it
                    float in = (t * 0.06F + i * 0.2F) % 1;
                    pen.band(FLOW, at, s * 2.2F * (1 - in), at, s * 2.2F * (1 - in) + 0.25F, new Vec3(Mth.cos(i * 1.3F), Mth.sin(i * 1.3F), 0), Z, t * 0.03F, 0, 2, c[1], 0.6F * in, 0);
                }
            }
            case "blast" -> {
                float k = Mth.clamp(t / (s > 8 ? 20 : 14), 0, 1), r = s * out(k), fade = 1 - k * k;
                pen.light(Vec3.ZERO, r * 2, c[1], fade * 0.8F);
                pen.ball(CORE, Vec3.ZERO, r * 0.55F, 0, 0, 1, c[0], fade * fade, false);
                pen.ball(FLOW, Vec3.ZERO, r * 0.8F, t * 0.05F, 0.4F, 3, c[0], fade * 0.9F, false);
                pen.ball(FLOW, Vec3.ZERO, r, -t * 0.04F, -0.6F, 2, c[1], fade * 0.85F, false);
                pen.band(FLOW, Vec3.ZERO, r * 1.1F, Vec3.ZERO, r * 1.5F, X, Z, t * 0.03F, 0, 4, c[1], fade, 0);
            }
            case "ring" -> {
                float k = Mth.clamp(t / 14, 0, 1), r = s * out(k), fade = 1 - k * k;
                pen.band(FLOW, Vec3.ZERO, r * 0.75F, Y.scale(0.1), r, X, Z, t * 0.03F, 0, 4, c[1], 0, fade);
                pen.band(FLOW, Vec3.ZERO, r, Y.scale(s * 0.22 * out(k)), r * 1.08F, X, Z, -t * 0.03F, 0, 4, c[0], fade, 0);
            }
            case "shrink" -> {   // everything folds into one point: rings of eight sides closing
                for (int i = 0; i < 4; i++) {
                    float k = Mth.clamp((t - i * 1.6F) / 7, 0, 1);
                    if (k <= 0 || k >= 1) continue;
                    pen.disc(SEAL, Vec3.ZERO, a, b, s * (1 - k), t * 0.2F * (i % 2 == 0 ? 1 : -1), i % 2 == 0 ? c[0] : c[1], 1 - k * 0.4F);
                }
                pen.light(Vec3.ZERO, s * 0.8F * Mth.clamp(1 - t / 12, 0, 1), c[1], 0.9F);
            }
            case "seal", "sigil" -> {
                float in = out(t / 6);
                pen.disc(SEAL, Vec3.ZERO, X, Z, s * in, t * 0.05F, c[1], 0.95F);
                pen.disc(SEAL, Y.scale(0.04), X, Z, s * 0.62F * in, -t * 0.08F, c[0], 0.9F);
                float high = shape.equals("seal") ? 1.2F : 0.5F;
                pen.band(FLOW, Vec3.ZERO, s * in, Y.scale(high * in), s * in, X, Z, t * 0.02F, 0, 6, c[1], 0.6F, 0);
            }
            case "palm" -> {   // the open hand's seal, before the eyes
                Vec3 at = on == null ? Vec3.ZERO : new Vec3(0, on.getEyeHeight() - 0.25, 0).add(look.scale(1.2));
                float in = out(t / 5) * s * (hiddenEyes(on) ? 0.55F : 1);
                pen.disc(SEAL, at, a, b, in, t * 0.12F, c[1], 0.9F);
                pen.disc(SEAL, at.add(look.scale(0.08)), a, b, in * 0.55F, -t * 0.2F, c[0], 0.9F);
                for (int i = 0; i < 3; i++) {
                    float k = (t * 0.05F + i / 3F) % 1;
                    pen.band(FLOW, at.add(look.scale(1.8 * (1 - k))), in * 1.6F * (1 - k), at.add(look.scale(1.8 * (1 - k) + 0.25)), in * 1.8F * (1 - k), a, b, t * 0.04F, 0, 2, c[1], 0.7F * k, 0);
                }
            }
            case "cone" -> {
                float k = Mth.clamp(t / 11, 0, 1), fade = 1 - k * k;
                for (int i = 0; i < 5; i++) {
                    float d = Mth.clamp(k * 1.5F - i * 0.12F, 0, 1) * s;
                    pen.band(FLOW, look.scale(Math.max(0, d - 1.4)), d * 0.42F, look.scale(d), d * 0.52F, a, b, t * 0.06F, 0, 3, i % 2 == 0 ? c[1] : c[0], 0, fade);
                    pen.disc(GLOW, look.scale(d), a, b, d * 0.6F, 0, c[1], fade * 0.5F);
                }
            }
            case "arrow" -> {
                float k = Mth.clamp(t / 16, 0, 1), fade = 1 - k * k, w = 1.3F * fade;
                Vec3 to = look.scale(s * Math.min(1, t / 3));
                for (int i = 0; i < 12; i++) {   // in lengths, so the streaks stay small
                    Vec3 p = to.scale(i / 12.0), q = to.scale((i + 1) / 12.0);
                    pen.band(CORE, p, w * 0.35F, q, w * 0.35F, a, b, 0, 0, 1, c[0], fade, fade);
                    pen.band(FLOW, p, w * 0.8F, q, w * 0.8F, a, b, t * 0.1F, -t * 0.4F, 2, c[1], fade * 0.9F, fade * 0.9F);
                    pen.band(FLOW, p, w * 1.5F, q, w * 1.5F, a, b, -t * 0.07F, -t * 0.3F, 3, c[1], fade * 0.4F, fade * 0.4F);
                }
                for (int i = 0; i < 4; i++) pen.bolt(to.scale(i / 4.0), to.scale((i + 1) / 4.0), 0.12F * fade, i);
                for (int i = 1; i < 6; i++) pen.band(FLOW, look.scale(i * s / 6), w * 2 + k * 5, look.scale(i * s / 6 + 0.6), w * 2 + k * 6, a, b, t * 0.05F, 0, 4, c[0], fade * 0.8F, 0);
            }
            case "sword" -> {   // the Golden Wheel's blade: raised, then down in one stroke
                float drop = Mth.clamp((t - 4) / 8, 0, 1);
                drop = drop * drop;
                float fade = Mth.clamp((26 - t) / 9, 0, 1), length = s * out(t / 6);
                Vec3 up = b.y < 0 ? b.reverse() : b;
                Vec3 dir = look.scale(Mth.sin(drop * Mth.HALF_PI)).add(up.scale(Mth.cos(drop * Mth.HALF_PI))).normalize();
                Vec3 edge = dir.cross(a).normalize();
                blade(pen, dir, edge, a, length, 1.5F, 0.35F, c[0], fade, CORE);
                blade(pen, dir, edge, a, length * 1.01F, 2.5F, 0.7F, c[1], fade * 0.75F, FLOW);
                pen.light(Vec3.ZERO, 5, c[1], fade * 0.8F);
                if (drop > 0 && drop < 1) for (int i = 1; i <= 6; i++) {   // the arc it leaves
                    float back = Math.max(0, drop - i * 0.07F);
                    Vec3 was = look.scale(Mth.sin(back * Mth.HALF_PI)).add(up.scale(Mth.cos(back * Mth.HALF_PI))).normalize();
                    blade(pen, was, was.cross(a).normalize(), a, length, 1.2F, 0.1F, c[1], 0.35F - i * 0.05F, FLOW);
                }
            }
            case "tornado" -> {
                float in = out(t / 10);
                for (int i = 0; i < 14; i++) {
                    float k = i / 13F, y = k * s, r = (0.8F + k * k * s * 0.42F) * in;
                    Vec3 lean = new Vec3(Mth.sin(t * 0.18F + k * 3) * 0.5 * k, y, Mth.cos(t * 0.15F + k * 3) * 0.5 * k);
                    float tip = 0.12F * Mth.sin(t * 0.3F + i);
                    Vec3 xa = new Vec3(1, tip, 0).normalize(), za = new Vec3(0, -tip, 1).normalize();
                    int rgb = i % 3 == 0 ? WHITE : i % 3 == 1 ? 0xB8C6DC : 0x8E9CB8;
                    pen.band(FLOW, lean, r, lean.add(0, s / 9, 0), r * 1.12F, xa, za, -t * (0.11F - k * 0.05F), 0, 2, rgb, 0.85F, 0.35F);
                    pen.band(FLOW, lean, r * 0.6F, lean.add(0, s / 10, 0), r * 0.7F, xa, za, -t * 0.14F, 0, 2, WHITE, 0.6F, 0.2F);
                }
                pen.band(FLOW, Vec3.ZERO, s * 0.1F, Y.scale(0.3), s * 0.6F * in, X, Z, -t * 0.08F, 0, 3, 0xC8D2E4, 0.9F, 0);
            }
            case "cut" -> {   // the mountain cut: a standing bow as tall as the giant, a wedge so it shows from behind too
                float in = out(t / 3), fade = Mth.clamp((31 - t) / 6, 0, 1);
                Vec3 level = new Vec3(look.x, 0, look.z).normalize(), wide = side(level);
                int n = 30;
                for (int layer = 0; layer < 3; layer++) {
                    float back = s * (layer == 0 ? 0.62F : layer == 1 ? 0.34F : 0.1F), w = s * (layer == 0 ? 0.05F : layer == 1 ? 0.03F : 0.012F);
                    int rgb = layer == 0 ? c[2] : layer == 1 ? c[1] : c[0];
                    VertexConsumer vc = buffers.getBuffer(layer == 2 ? CORE : FLOW);
                    for (int i = 0; i < n; i++) for (int q = -1; q <= 1; q++) {
                        float g0 = i / (float) n * 2 - 1, g1 = (i + 1) / (float) n * 2 - 1;
                        Vec3 p0 = bow(level, s * in, g0), p1 = bow(level, s * in, g1);
                        Vec3 r0 = p0.add(level.scale(-back * (1 - g0 * g0))).add(wide.scale(q * w * (1 - g0 * g0))), r1 = p1.add(level.scale(-back * (1 - g1 * g1))).add(wide.scale(q * w * (1 - g1 * g1)));
                        pen.quad(vc, p0, p1, r1, r0, g0 * 3, t * 0.2F, g1 * 3, t * 0.2F + 1, rgb, fade, layer == 2 ? fade * 0.7F : 0.05F);
                    }
                }
            }
            case "crescent" -> {   // Hinokagutsuchi: black flame, violet at its heart
                float in = out(t / 4) * s;
                for (int layer = 0; layer < 3; layer++) {
                    float w = in * (layer == 0 ? 0.62F : layer == 1 ? 0.42F : 0.16F);
                    int rgb = layer == 0 ? 0x1A0A24 : layer == 1 ? 0x08040C : 0xB060FF;
                    VertexConsumer vc = buffers.getBuffer(layer == 1 ? CORE : FLOW);
                    int n = 26;
                    for (int i = 0; i < n; i++) {
                        float g0 = i / (float) n * 2 - 1, g1 = (i + 1) / (float) n * 2 - 1;
                        pen.quad(vc, crescent(a, b, look, in, g0, 0), crescent(a, b, look, in, g1, 0),
                                crescent(a, b, look, in, g1, -w * (1 - g1 * g1) * (0.8F + 0.6F * h(i + 1 + (int) t * 3))),
                                crescent(a, b, look, in, g0, -w * (1 - g0 * g0) * (0.8F + 0.6F * h(i + (int) t * 3))), g0 * 2, t * 0.2F, g1 * 2, t * 0.2F + 1, rgb, 1, layer == 1 ? 0.9F : 0.1F);
                    }
                }
                for (int i = 0; i < 12; i++) {   // tongues licking back
                    float g = i / 11F * 1.8F - 0.9F, l = in * (0.5F + 0.5F * h(i + (int) t * 5)) * (1 - g * g * 0.6F);
                    Vec3 root = crescent(a, b, look, in, g, -0.1F * in);
                    pen.bar(CORE, root, root.subtract(look.scale(l)), 0.11F * in, 0.004F, 0, 1, 0x0A050E, 0.85F);
                }
            }
            case "cube" -> {
                Vec3 x = X.scale(s / 2), y = Y.scale(s / 2), z = Z.scale(s / 2);
                lit.box(CUBE, Vec3.ZERO, x, y, z, WHITE);
            }
            case "rod" -> rod(lit, look.scale(-s / 2), look.scale(s / 2), 0.075F);
            case "spike" -> rod(lit, Vec3.ZERO, look.scale(s * out(t / 4)), 0.13F);
            case "cage" -> {   // rubble comes flying, closes round them, heats, glows
                float in = out(t / 10), heat = Mth.clamp((t - 12) / 70, 0, 1), shake = heat * 0.05F;
                int hot = 0xFF << 16 | (int) (255 - 90 * heat) << 8 | (int) (255 - 170 * heat);
                for (int i = 0; i < 26; i++) {
                    float y = 1 - 2 * (i + 0.5F) / 26, p = i * 2.399F + t * 0.01F, q = Mth.sqrt(1 - y * y);
                    Vec3 d = new Vec3(q * Mth.cos(p), y * 1.15, q * Mth.sin(p));
                    Vec3 at = middle.add(d.scale(s * (1.05 + 5 * (1 - in)))).add((h(i + (int) t * 3) - 0.5) * shake, (h(i + (int) t * 5) - 0.5) * shake, 0);
                    float size = s * (0.26F + 0.14F * h(i * 3));
                    Vec3 bx = side(d).scale(size), by = d.normalize().cross(bx.normalize()).scale(size * (0.8 + 0.4 * h(i))), bz = d.normalize().scale(size * 0.55);
                    (heat > 0.4F ? pen : lit).box(STONE, at, bx, by, bz, hot);
                }
                pen.light(middle, s * 3.2F, 0xFF6A10, heat * 0.8F);
                pen.ball(FLOW, middle, s * 1.45F, t * 0.04F, 0.3F, 3, 0xFF7A18, heat * 0.6F, false);
            }
            case "hook" -> {   // the chakra rod's line and its barbed hook
                Vec3 from = hands(e, on, partial), to = on == null ? Vec3.ZERO : middle;
                Vec3 end = from.lerp(to, Math.min(1, t / 5)), dir = to.subtract(from), prev = from;
                for (int i = 1; i <= 14; i++) {
                    double k = i / 14.0;
                    Vec3 p = from.lerp(end, k).add(0, -Math.sin(Math.PI * k) * dir.length() * 0.05 * Math.max(0, 1 - t / 6), 0);
                    pen.bar(CORE, prev, p, 0.022F, 0.022F, 0, 1, 0xFFB0C0, 1);
                    pen.bar(FLOW, prev, p, 0.06F, 0.06F, -t * 0.2F, 1, 0xF02850, 0.8F);
                    prev = p;
                }
                Vec3 u = dir.normalize(), w = side(dir);
                prev = end;
                for (int i = 1; i <= 7; i++) {
                    double p = i * 0.55;
                    Vec3 q = end.add(u.scale(Math.sin(p) * 0.3)).add(w.scale((1 - Math.cos(p)) * 0.3));
                    pen.bar(CORE, prev, q, 0.06F - i * 0.006F, 0.055F - i * 0.006F, 0, 1, 0xFF6880, 1);
                    prev = q;
                }
                pen.light(end, 0.8F, 0xF02850, 0.7F);
            }
            case "magatama" -> {   // Yasaka: a great comma of light, turning over itself, its tail behind
                float p = t * 0.35F + e.getId();
                Vec3 u = look.scale(Mth.cos(p)).add(b.scale(Mth.sin(p))), w = look.scale(-Mth.sin(p)).add(b.scale(Mth.cos(p)));
                for (int i = 0; i < 9; i++) {
                    float g = i / 8F, r = s * (0.42F - 0.35F * g), at = g * 3.3F;
                    Vec3 m = u.scale(s * (0.55 * Mth.cos(at) - 0.1)).add(w.scale(s * 0.62 * Mth.sin(at)));
                    pen.ball(CORE, m, r * 0.86F, 0, 0, 1, c[0], 1, false);
                    pen.ball(FLOW, m, r, t * 0.1F, 0, 1, c[1], 0.85F, false);
                }
                pen.ball(DARK, u.scale(s * 0.45), s * 0.17F, 0, 0, 1, 0x08142C, 1, false);
                pen.light(Vec3.ZERO, s * 1.5F, c[1], 0.7F);
                pen.band(FLOW, Vec3.ZERO, s * 0.5F, look.scale(-s * 3.4), 0.04F, a, b, t * 0.06F, -t * 0.16F, 2, c[1], 0.6F, 0);
            }
            case "mark" -> {   // Shin's blade: steel, the three-bladed sign burning on both faces
                float in = out(t / 6);
                Vec3 flat = b.scale(0.13 * s * in), thin = a.scale(0.03 * s), root = look.scale(-0.2 * s), neck = look.scale(0.55 * s), tip = look.scale(0.95 * s);
                VertexConsumer steel = buffers.getBuffer(DARK);
                for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) {
                    Vec3 edge = flat.scale(j), ridge = thin.scale(i);
                    int rgb = j > 0 ? 0xE8EEF4 : 0x9AA4B0;
                    lit.quad(steel, root.add(edge), root.add(ridge), neck.add(ridge), neck.add(edge), 0, 0, 0.3F, 1, rgb, 1, 1);
                    lit.quad(steel, neck.add(edge), neck.add(ridge), tip, tip, 0, 0, 0.3F, 1, rgb, 1, 1);
                }
                lit.box(DARK, root, b.scale(0.2 * s), a.scale(0.05 * s), look.scale(0.03 * s), 0x4A4E58);
                lit.box(DARK, look.scale(-0.45 * s), b.scale(0.035 * s), a.scale(0.035 * s), look.scale(0.24 * s), 0x5A1820);
                for (int i = -1; i <= 1; i += 2) for (int k = 0; k < 3; k++) {
                    float p = k * Mth.TWO_PI / 3;
                    Vec3 mid = look.scale(0.12 * s).add(thin.scale(i * 1.15)), d = look.scale(Mth.cos(p)).add(b.scale(Mth.sin(p)));
                    pen.bar(CORE, mid, mid.add(d.scale(0.1 * s)), 0.02F * s, 0.004F * s, 0, 1, 0xFF2030, 1);
                }
                pen.light(look.scale(0.1 * s), 0.35F * s, 0xE0102C, 0.55F);
                pen.bar(FLOW, look.scale(-0.7 * s), look.scale(-2.2 * s), 0.05F * s, 0.005F, -t * 0.2F, 2, 0xE0102C, 0.5F);
            }
            case "bolt" -> {   // Rai's glance: from the eye to where it falls, thick and forked
                float fade = Mth.clamp((6 - t) / 4, 0, 1);
                Vec3 to = look.scale(s);
                pen.bolt(Vec3.ZERO, to, 0.13F * fade, e.getId());
                pen.bolt(Vec3.ZERO, to, 0.07F * fade, e.getId() + 3);
                for (int i = 1; i < 5; i++) {
                    Vec3 from = look.scale(s * i * 0.2), off = a.scale(h(e.getId() + i) * 5 - 2.5).add(b.scale(h(e.getId() + i + 40) * 5 - 2.5));
                    pen.bolt(from, look.scale(s * Math.min(1, i * 0.2 + 0.2)).add(off), 0.045F * fade, e.getId() + i * 7);
                }
                pen.light(to, 3.2F * fade, c[1], 0.95F);
            }
            case "gravity" -> {   // Sarada's sphere: black heart, leaning rings, everything drawn along lines into it
                float in = out(t / 6) * (1 + 0.05F * Mth.sin(t * 0.6F)), r = s * in;
                pen.ball(DARK, Vec3.ZERO, r * 0.62F, t * 0.05F, 0, 1, 0x0A0410, 1, false);
                pen.ball(FLOW, Vec3.ZERO, r * 0.7F, -t * 0.12F, 0.4F, 2, c[1], 0.7F, false);
                for (int i = 0; i < 3; i++) {
                    float p = t * (0.12F + i * 0.05F) + i * 2, lean = 0.5F + i * 0.55F;
                    Vec3 x = X.scale(Mth.cos(p)).add(Z.scale(Mth.sin(p))), z = Z.scale(Mth.cos(p)).subtract(X.scale(Mth.sin(p))).scale(Mth.cos(lean)).add(Y.scale(Mth.sin(lean)));
                    pen.band(FLOW, Vec3.ZERO, r * (0.95F + i * 0.28F), Vec3.ZERO, r * (1.12F + i * 0.28F), x, z, 0, t * 0.12F, 4, i == 1 ? c[0] : c[1], 0.9F, 0.2F);
                }
                for (int i = 0; i < 16; i++) {
                    float k = 1 - (t * 0.045F + h(e.getId() + i)) % 1, p = i * 2.4F + (1 - k) * 2.5F, tilt = h(e.getId() + i * 3) * 2.4F - 1.2F;
                    Vec3 d = new Vec3(Mth.cos(p) * Mth.cos(tilt), Mth.sin(tilt), Mth.sin(p) * Mth.cos(tilt));
                    pen.bar(FLOW, d.scale(r * (0.7 + 4.6 * k)), d.scale(r * (0.7 + 4.6 * k + 0.9)), 0.05F, 0.005F, t * 0.1F, 1, c[1], 0.8F * (1 - k * 0.6F) * in);
                }
                pen.light(Vec3.ZERO, r * 2.4F, c[1], 0.75F);
            }
            case "bow" -> {
                Vec3 at = on == null ? Vec3.ZERO : new Vec3(0, on.getEyeHeight() - 0.1, 0).add(look.scale(1.5));
                float k = out(t / 8), draw = Mth.clamp((t - 6) / 14, 0, 1);
                Vec3 up = b.y < 0 ? b.reverse() : b, prev = null, top = null, low = null;
                for (int i = -10; i <= 10; i++) {
                    float g = i / 10F;
                    Vec3 p = at.add(up.scale(g * s * k)).subtract(look.scale((0.25 + 0.35 * draw) * g * g * s));
                    if (prev != null) {
                        float w = 0.09F * (1.15F - Math.abs(g));
                        pen.bar(CORE, prev, p, w, w, 0, 1, c0("violet"), 1);
                        pen.bar(FLOW, prev, p, w * 2.4F, w * 2.4F, t * 0.06F, 0.5F, 0x6A54FF, 0.75F);
                    } else low = p;
                    prev = p;
                    top = p;
                }
                Vec3 nock = at.subtract(look.scale(0.5 + 0.9 * draw));
                Pen v = new Pen(stack.last(), buffers, t, 0xF0EEFF, 0x6A54FF, LightTexture.FULL_BRIGHT);
                v.bar(CORE, low, nock, 0.012F, 0.012F, 0, 1, WHITE, 0.9F);
                v.bar(CORE, top, nock, 0.012F, 0.012F, 0, 1, WHITE, 0.9F);
                v.bolt(nock, at.add(look.scale(1.4 * draw + 0.2)), 0.05F * draw + 0.01F, 3);
                v.bolt(nock, at.add(look.scale(1.4 * draw + 0.2)), 0.03F * draw + 0.01F, 4);
                v.light(at.add(look.scale(1.4 * draw)), 0.9F * draw, 0x8A70FF, 0.9F);
            }
            case "tenseigan" -> {   // the chakra mode: a cloak of light, nine Truth-Seeking orbs in a ring at the back
                float beat = 0.9F + 0.1F * Mth.sin(t * 0.25F), tall = on == null ? 1.9F : on.getBbHeight();
                int cy = 0x20C8EE, br = 0xD8FFFF;
                for (int i = 0; i < 4; i++) {
                    float y0 = i * tall / 4, y1 = (i + 1) * tall / 4, r0 = (0.62F - i * 0.05F) * beat, r1 = (0.58F - i * 0.07F) * beat;
                    pen.band(FLOW, Y.scale(y0), r0, Y.scale(y1), r1, X, Z, t * 0.015F * (i % 2 == 0 ? 1 : -1), -t * 0.07F, 2, i % 2 == 0 ? cy : br, 0.42F, i == 3 ? 0 : 0.42F);
                }
                for (int i = 0; i < 8; i++) {   // flames standing off the shoulders
                    float p = i * Mth.TWO_PI / 8 + t * 0.02F, l = 0.5F + 0.4F * h(i * 7 + (int) (t / 3));
                    Vec3 q = new Vec3(Mth.cos(p) * 0.45, tall * 0.72, Mth.sin(p) * 0.45);
                    pen.bar(FLOW, q, q.add(Mth.cos(p) * 0.15, l, Mth.sin(p) * 0.15), 0.12F, 0.005F, -t * 0.1F, 0.6F, br, 0.7F);
                }
                pen.light(middle, 1.6F, cy, 0.45F);
                float yaw = on instanceof LivingEntity l ? Mth.rotLerp(partial, l.yBodyRotO, l.yBodyRot) : 0;
                Vec3 back = Vec3.directionFromRotation(0, yaw).scale(-0.75), right = new Vec3(back.z, 0, -back.x).normalize();
                for (int i = 0; i < 9; i++) {
                    float p = i * Mth.TWO_PI / 9 + t * 0.04F;
                    Vec3 q = back.add(0, tall * 0.72, 0).add(right.scale(Mth.cos(p) * 0.95)).add(0, Mth.sin(p) * 0.95, 0);
                    pen.ball(DARK, q, 0.12F, 0, 0, 1, 0x0E1A20, 1, false);
                    pen.ball(FLOW, q, 0.17F, t * 0.05F, i, 1, cy, 0.75F, false);
                }
            }
            default -> ReleaseFx.draw(shape, colour, pen, lit, t, s, look, a, b, middle, on, e.getId());
        }
        stack.popPose();
    }

    private static boolean hiddenEyes(Entity on) {
        Minecraft mc = Minecraft.getInstance();
        return on == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
    }

    private static int c0(String colour) {
        return COLOURS.get(colour)[0];
    }

    /** A ball of chakra: a white-hot heart, two shells turning against each other, light round it. The void one is black. */
    static void orb(Pen pen, Vec3 at, float r, String colour) {
        boolean dark = colour.equals("void");
        if (dark) pen.ball(DARK, at, r * 0.92F, 0, 0, 1, pen.core, 1, false);
        else pen.ball(CORE, at, r * 0.55F, 0, 0, 1, pen.core, 1, false);
        if (!dark) pen.ball(FLOW, at, r * 0.78F, pen.time * 0.06F, 0.5F + pen.time * 0.03F, 2, pen.core, 0.85F, false);
        pen.ball(FLOW, at, r, -pen.time * 0.05F, -0.7F + pen.time * 0.02F, 2, pen.rim, dark ? 0.45F : 0.85F, false);
        pen.light(at, r * 1.9F, pen.rim, dark ? 0.35F : 0.7F);
    }

    /** A black receiver: a dark square bar with a pale edge line, pointed. */
    private static void rod(Pen lit, Vec3 from, Vec3 to, float w) {
        Vec3 neck = from.lerp(to, 0.86);
        lit.bar(DARK, from, neck, w, w, 0, 1, 0x1C1822, 1);
        lit.bar(DARK, neck, to, w, 0.004F, 0, 1, 0x2C2634, 1);
        lit.bar(DARK, from.lerp(to, 0.02), from.lerp(to, 0.06), w * 1.35F, w * 1.35F, 0, 1, 0xA88848, 1);
        Vec3 off = side(to.subtract(from)).scale(w * 0.98);
        lit.bar(DARK, from.add(off), neck.add(off), w * 0.12F, w * 0.12F, 0, 1, 0x7A7088, 1);
    }

    private static Vec3 crescent(Vec3 a, Vec3 b, Vec3 look, float r, float g, float back) {
        double p = g * 1.35;   // an upright-leaning bow, its belly forward
        Vec3 across = a.scale(0.86).add(b.scale(-0.5)).normalize();
        return across.scale(Math.sin(p) * r).add(look.scale((Math.cos(p) - 0.6) * r + back));
    }

    private static Vec3 bow(Vec3 level, float r, float g) {
        double p = g * 1.45;
        return Y.scale(Math.sin(p) * r).add(level.scale((Math.cos(p) - 0.7) * r * 0.8));
    }

    /** A long blade as a flat diamond, narrowing to the point. */
    private static void blade(Pen pen, Vec3 dir, Vec3 edge, Vec3 flat, float length, float w, float d, int rgb, float alpha, RenderType type) {
        VertexConsumer vc = pen.buffers.getBuffer(type);
        int n = 8;
        for (int i = 0; i < n; i++) {
            float k0 = i / (float) n, k1 = (i + 1) / (float) n;
            float w0 = w * width(k0), w1 = w * width(k1), d0 = d * width(k0), d1 = d * width(k1);
            Vec3 p = dir.scale(k0 * length), q = dir.scale(k1 * length);
            Vec3[] r0 = {edge.scale(w0), flat.scale(d0), edge.scale(-w0), flat.scale(-d0)}, r1 = {edge.scale(w1), flat.scale(d1), edge.scale(-w1), flat.scale(-d1)};
            for (int j = 0; j < 4; j++) pen.quad(vc, p.add(r0[j]), p.add(r0[(j + 1) % 4]), q.add(r1[(j + 1) % 4]), q.add(r1[j]),
                    j * 0.25F, k0 * 6 - pen.time * 0.1F, j * 0.25F + 0.25F, k1 * 6 - pen.time * 0.1F, rgb, alpha, alpha);
        }
    }

    private static float width(float k) {
        return k < 0.06F ? 0.35F + k * 10 : k < 0.8F ? 0.95F : 0.95F * (1 - k) / 0.2F;
    }

    /** Where a line from the tethered one starts, from the middle of this drawing. */
    private static Vec3 hands(JutsuModelEntity e, Entity on, float partial) {
        Entity from = e.tethered();
        Vec3 here = on == null ? e.getPosition(partial) : on.getPosition(partial);
        if (from == null) return Y;
        float yaw = from instanceof LivingEntity l ? Mth.rotLerp(partial, l.yBodyRotO, l.yBodyRot) : from.getYRot();
        Vec3 ahead = Vec3.directionFromRotation(0, yaw), right = new Vec3(-ahead.z, 0, ahead.x);
        double way = e.kind().equals("ots_hook") ? 0.5 : -0.35;   // the rod in the hand; the arms from the back
        return from.getPosition(partial).add(0, from.getBbHeight() * 0.68, 0).add(ahead.scale(way)).add(right.scale(0.35)).subtract(here);
    }
}
