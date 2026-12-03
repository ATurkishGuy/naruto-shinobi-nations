package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/**
 * The tiny winged insects every Aburame swarm is drawn with, no particles: a dark beetle body (two crossed
 * quads) and two small pale wings beating about its back. How many a swarm draws is scaled by the operator's
 * Game Optimization setting, which the server writes into each swarm; it changes nothing but the look.
 */
final class AburameSwarmDraw {
    static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            NarutoShinobiNationsMod.MOD_ID, "textures/entity/aburame/insect.png");
    private static final int BODY = 0xFF1E1A16, WING = 0x78C8D2DC;
    private final VertexConsumer consumer;
    private final Matrix4f matrix;
    private final Matrix3f normal;
    private final int light;
    private final double size;

    /** {@code sizePercent}: the Game Optimization insect size, 100 for the original. */
    AburameSwarmDraw(PoseStack pose, MultiBufferSource buffers, int light, int sizePercent) {
        consumer = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        matrix = pose.last().pose();
        normal = pose.last().normal();
        this.light = light;
        this.size = sizePercent / 100.0D;
    }

    /** How many of {@code base} insects to draw at this percent of the original count. */
    static int drawn(int base, int percent) {
        return Math.max(1, base * percent / 100);
    }

    /** One insect at {@code at}, nose along {@code heading}, back toward {@code up}, wings at angle {@code flap}. */
    void insect(Vec3 at, Vec3 heading, Vec3 up, float flap) {
        Vec3 forward = heading.lengthSqr() < 1.0E-6D ? new Vec3(1, 0, 0) : heading.normalize();
        Vec3 side = forward.cross(up);
        if (side.lengthSqr() < 1.0E-6D) side = forward.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1.0E-6D) side = new Vec3(0, 0, 1);
        side = side.normalize();
        Vec3 top = side.cross(forward).normalize();
        forward = forward.scale(size);
        side = side.scale(size);
        top = top.scale(size);
        Vec3 nose = at.add(forward.scale(0.052D)), tail = at.subtract(forward.scale(0.046D));
        quad(nose, at.add(side.scale(0.02D)), tail, at.subtract(side.scale(0.02D)), BODY);
        quad(nose, at.add(top.scale(0.017D)), tail, at.subtract(top.scale(0.017D)), BODY);
        for (int s = -1; s <= 1; s += 2) {
            Vec3 span = side.scale(s * Math.cos(flap)).add(top.scale(Math.sin(flap))).scale(0.04D);
            Vec3 root = at.add(top.scale(0.012D));
            quad(root.add(forward.scale(0.01D)), root.add(span).add(forward.scale(0.005D)),
                    root.add(span.scale(0.8D)).subtract(forward.scale(0.028D)), root.subtract(forward.scale(0.015D)), WING);
        }
    }

    private void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int argb) {
        vertex(a, 0, 0, argb);
        vertex(b, 1, 0, argb);
        vertex(c, 1, 1, argb);
        vertex(d, 0, 1, argb);
    }

    private void vertex(Vec3 p, float u, float v, int argb) {
        consumer.vertex(matrix, (float)p.x, (float)p.y, (float)p.z)
                .color(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normal, 0, 1, 0).endVertex();
    }

    /** A steady pseudo-random number in [0, 1) per index. */
    static float hash(int i) {
        int x = i * 0x9E3779B1;
        x ^= x >>> 15;
        x *= 0x85EBCA77;
        x ^= x >>> 13;
        return (x >>> 8) / (float)(1 << 24);
    }

    /** Ease-out: fast away, settling in. */
    static float ease(float t) {
        return 1.0F - (1.0F - t) * (1.0F - t);
    }
}
