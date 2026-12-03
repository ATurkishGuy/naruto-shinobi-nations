package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.narutoshinobinations.mod.NaraShadowEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/**
 * Nara shadows as in the anime, solid black and unlit (full-bright black stays black): Shadow Imitation is a
 * thin flat strip lying on the ground from the caster's feet along the path it crawled; Shadow Sewing is a
 * thin black spike flying tip first; the circle is a black disc around the caster. Everyone held stands in a
 * black pool with a band wrapped up their legs, up to the throat while Neck Binding is on.
 */
public final class NaraShadowRenderer extends EntityRenderer<NaraShadowEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            NarutoShinobiNationsMod.MOD_ID, "textures/entity/nara/shadow_strip.png");
    private static final float HALF_WIDTH = 0.28F;
    private static final float LIFT = 0.03F;
    private static final float SPIKE_RADIUS = 0.085F;

    public NaraShadowRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(NaraShadowEntity entity, Frustum frustum, double x, double y, double z) {
        return true; // long thin shapes: the entity's own small box says nothing about whether they are on screen
    }

    @Override
    public void render(NaraShadowEntity shadow, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        List<Vec3> points = new ArrayList<>(shadow.points());
        if (points.isEmpty()) return;
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        PoseStack.Pose last = pose.last();
        Vec3 origin = shadow.getPosition(partial);
        List<Entity> held = new ArrayList<>();
        for (int id : shadow.targetIds()) {
            Entity target = shadow.level().getEntity(id);
            if (target != null) held.add(target);
        }
        float ground;
        Entity owner = shadow.level().getEntity(shadow.ownerId());
        // the caster's own interpolated feet: server points arrive a tick or two late and would trail a running caster
        Vec3 feet = owner == null ? null : owner.getPosition(partial).subtract(origin);
        switch (shadow.mode()) {
            case NaraShadowEntity.NEEDLE -> {
                if (points.size() > 1) spike(consumer, last, points.get(0), points.get(1));
                return;
            }
            case NaraShadowEntity.CIRCLE -> {
                Vec3 center = feet == null ? points.get(0) : feet;
                // standing: the caster's own feet; the server's ground height is a tick or two old on a slope
                ground = (float)(owner != null && owner.onGround() ? center.y : points.get(0).y);
                disc(consumer, last, (float)center.x, ground, (float)center.z, shadow.radius());
            }
            default -> {
                if (feet != null) points.set(0, new Vec3(feet.x, owner.onGround() ? feet.y : points.get(0).y, feet.z));
                if (!held.isEmpty() && points.size() > 1) {
                    // holding: the strip is a straight line from caster to target, so lay it out between the two
                    // live positions and keep only the ground heights from the server
                    Vec3 from = points.get(0), to = held.get(0).getPosition(partial).subtract(origin);
                    int end = points.size() - 1;
                    for (int i = 1; i <= end; i++) {
                        Vec3 p = from.lerp(to, i / (double)end);
                        points.set(i, new Vec3(p.x, points.get(i).y, p.z));
                    }
                }
                ribbon(consumer, last, points);
                ground = (float)points.get(points.size() - 1).y;
            }
        }
        for (Entity target : held) {
            Vec3 at = target.getPosition(partial).subtract(origin);
            float y = target.onGround() ? (float)at.y : ground;
            pool(consumer, last, (float)at.x, y, (float)at.z, target.getBbWidth() * 0.9F);
            wrap(consumer, last, (float)at.x, y, (float)at.z, target.getBbWidth() * 0.55F + 0.06F,
                    target.getBbHeight() * (shadow.strangling() ? 0.9F : 0.55F), shadow.strangling() ? 3.0F : 2.0F,
                    shadow.tickCount + partial);
        }
        super.render(shadow, yaw, partial, pose, buffers, light);
    }

    /** The flat strip: a quad per segment, the texture running along it and fading at the edges. */
    private static void ribbon(VertexConsumer consumer, PoseStack.Pose pose, List<Vec3> points) {
        float along = 0.0F;
        for (int i = 0; i + 1 < points.size(); i++) {
            Vec3 a = points.get(i), b = points.get(i + 1);
            Vec3 dir = new Vec3(b.x - a.x, 0, b.z - a.z);
            double length = dir.length();
            if (length < 1.0E-4D) continue;
            Vec3 side = new Vec3(-dir.z / length, 0, dir.x / length).scale(HALF_WIDTH);
            float v0 = along, v1 = along + (float)length;
            along = v1;
            quad(consumer, pose,
                    (float)(a.x - side.x), (float)a.y + LIFT, (float)(a.z - side.z), 0, v0,
                    (float)(a.x + side.x), (float)a.y + LIFT, (float)(a.z + side.z), 1, v0,
                    (float)(b.x + side.x), (float)b.y + LIFT, (float)(b.z + side.z), 1, v1,
                    (float)(b.x - side.x), (float)b.y + LIFT, (float)(b.z - side.z), 0, v1);
        }
    }

    /** The black pool the caught one stands in. */
    private static void pool(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float radius) {
        fan(consumer, pose, x, y + 0.005F, z, radius, 16);
    }

    /** The shadow circle: solid black, its rim fading out like the strip's edges. */
    private static void disc(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float radius) {
        if (radius > 0.01F) fan(consumer, pose, x, y, z, radius, Math.max(24, (int)(radius * 8)));
    }

    /** A flat fan of triangles: the texture's solid middle at the centre, its soft edge on the rim. */
    private static void fan(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float radius, int sides) {
        float lift = y + LIFT;
        for (int i = 0; i < sides; i++) {
            float a0 = Mth.TWO_PI * i / sides, a1 = Mth.TWO_PI * (i + 1) / sides;
            quad(consumer, pose,
                    x, lift, z, 0.5F, 0.5F,
                    x, lift, z, 0.5F, 0.5F,
                    x + Mth.cos(a1) * radius, lift, z + Mth.sin(a1) * radius, 0, 1,
                    x + Mth.cos(a0) * radius, lift, z + Mth.sin(a0) * radius, 0, 1);
        }
    }

    /** A black band spiralling up from the pool around the legs, slowly tightening. */
    private static void wrap(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z,
                             float radius, float height, float turns, float time) {
        int segments = (int)(14 * turns);
        float band = 0.09F, spin = time * 0.04F;
        for (int i = 0; i < segments; i++) {
            float t0 = i / (float)segments, t1 = (i + 1) / (float)segments;
            float a0 = spin + t0 * turns * Mth.TWO_PI, a1 = spin + t1 * turns * Mth.TWO_PI;
            float y0 = y + t0 * height, y1 = y + t1 * height;
            float r0 = radius * (1.0F - 0.15F * t0), r1 = radius * (1.0F - 0.15F * t1);
            float x0 = x + Mth.cos(a0) * r0, z0 = z + Mth.sin(a0) * r0;
            float x1 = x + Mth.cos(a1) * r1, z1 = z + Mth.sin(a1) * r1;
            quad(consumer, pose,
                    x0, y0 - band, z0, 0, t0,
                    x1, y1 - band, z1, 0, t1,
                    x1, y1 + band, z1, 1, t1,
                    x0, y0 + band, z0, 1, t0);
        }
    }

    /** Shadow Sewing's needle: a thin black cone, widest at the tail and closing to a point at the head. */
    private static void spike(VertexConsumer consumer, PoseStack.Pose pose, Vec3 tail, Vec3 head) {
        Vec3 axis = head.subtract(tail);
        if (axis.lengthSqr() < 1.0E-6D) return;
        axis = axis.normalize();
        Vec3 up = Math.abs(axis.y) > 0.9D ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 u = axis.cross(up).normalize().scale(SPIKE_RADIUS), v = axis.cross(u).normalize().scale(SPIKE_RADIUS);
        int sides = 6;
        for (int i = 0; i < sides; i++) {
            double a0 = Math.PI * 2 * i / sides, a1 = Math.PI * 2 * (i + 1) / sides;
            Vec3 p0 = tail.add(u.scale(Math.cos(a0))).add(v.scale(Math.sin(a0)));
            Vec3 p1 = tail.add(u.scale(Math.cos(a1))).add(v.scale(Math.sin(a1)));
            quad(consumer, pose,
                    (float)p0.x, (float)p0.y, (float)p0.z, 0.5F, 0,
                    (float)p1.x, (float)p1.y, (float)p1.z, 0.5F, 0,
                    (float)head.x, (float)head.y, (float)head.z, 0.5F, 1,
                    (float)head.x, (float)head.y, (float)head.z, 0.5F, 1);
            quad(consumer, pose, // the flat back
                    (float)tail.x, (float)tail.y, (float)tail.z, 0.5F, 0,
                    (float)tail.x, (float)tail.y, (float)tail.z, 0.5F, 0,
                    (float)p1.x, (float)p1.y, (float)p1.z, 0.5F, 0,
                    (float)p0.x, (float)p0.y, (float)p0.z, 0.5F, 0);
        }
    }

    private static void quad(VertexConsumer consumer, PoseStack.Pose pose,
                             float x0, float y0, float z0, float u0, float v0,
                             float x1, float y1, float z1, float u1, float v1,
                             float x2, float y2, float z2, float u2, float v2,
                             float x3, float y3, float z3, float u3, float v3) {
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        vertex(consumer, matrix, normal, x0, y0, z0, u0, v0);
        vertex(consumer, matrix, normal, x1, y1, z1, u1, v1);
        vertex(consumer, matrix, normal, x2, y2, z2, u2, v2);
        vertex(consumer, matrix, normal, x3, y3, z3, u3, v3);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal,
                               float x, float y, float z, float u, float v) {
        consumer.vertex(matrix, x, y, z).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, 0, 1, 0).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(NaraShadowEntity entity) {
        return TEXTURE;
    }
}
