package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.narutoshinobinations.mod.AburameInsectDomeEntity;

/**
 * The Insect Dome drawn as thousands of tiny winged insects ({@link AburameSwarmDraw}), no particles, each
 * hovering about its own spot on a dome 8 blocks across and 4 high, a little in or out of it so it reads as a
 * thick swarm. {@link #MAX_DRAWN} are drawn for a full dome of 5,000 at 100% of the Game Optimization insect
 * setting. They pour out of the caster's chest when it goes up and back in when called off; a hit hides the
 * insects around the wound for a moment, then a swarm flies out of the body to fill it. The dome is anchored to
 * the caster's own interpolated position, so it never trails.
 */
public final class AburameInsectDomeRenderer extends EntityRenderer<AburameInsectDomeEntity> {
    static final int MAX_DRAWN = 6000;
    private static final float RADIUS = 4.0F;
    private static final double GOLDEN_ANGLE = Math.PI * (3.0D - Math.sqrt(5.0D));
    /** A wound stays open this long, then the insects flying out to it take {@link #REFILL_TICKS}. */
    private static final float GAP_TICKS = 5.0F, REFILL_TICKS = 12.0F;
    private static final double GAP_RADIUS = 0.32D; // radians: about 1.3 blocks on the dome

    public AburameInsectDomeRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(AburameInsectDomeEntity entity, Frustum frustum, double x, double y, double z) {
        return true; // the dome is far larger than the entity's box
    }

    @Override
    public void render(AburameInsectDomeEntity dome, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Entity owner = dome.level().getEntity(dome.ownerId());
        if (owner == null) return;
        Vec3 center = owner.getPosition(partial).subtract(dome.getPosition(partial));
        Vec3 chest = center.add(0, owner.getBbHeight() * 0.6D, 0);
        float now = dome.level().getGameTime() + partial;
        float out = Mth.clamp((now - dome.startTime()) / AburameInsectDomeEntity.TRAVEL_TICKS, 0.0F, 1.0F);
        if (dome.recalled()) out = Math.min(out, 1.0F - Mth.clamp((now - dome.recallTime()) / AburameInsectDomeEntity.TRAVEL_TICKS, 0.0F, 1.0F));
        int scale = dome.scale();
        float radius = RADIUS * scale;
        float shown = Mth.clamp(dome.bugs() / (5000.0F * scale * scale), 0.0F, 1.0F);
        // shortcut: a bigger dome holds scale^2 the insects but at most 3x are drawn (18,000 at 100%), so a 2x
        // dome already looks thinner; raise the Game Optimization insect setting to fill it back in
        int drawn = AburameSwarmDraw.drawn(MAX_DRAWN * Math.min(scale * scale, 3), dome.shownPercent());
        int[] wounds = dome.wounds();
        AburameSwarmDraw draw = new AburameSwarmDraw(pose, buffers, light, dome.sizePercent());
        for (int i = 0; i < drawn; i++) {
            float seed = AburameSwarmDraw.hash(i);
            if (seed >= shown) continue; // fewer insects left, fewer drawn, spread all over
            double h = 1.0D - (i + 0.5D) / drawn; // equal-area rings from the top down to the ground
            double ring = Math.sqrt(1.0D - h * h), angle = i * GOLDEN_ANGLE;
            Vec3 normal = new Vec3(ring * Math.cos(angle), h, ring * Math.sin(angle));
            Vec3 spot = center.add(normal.scale(radius + (AburameSwarmDraw.hash(i + 99991) - 0.5F) * 0.6F));
            // each insect leaves the body a little after the last, so they pour out as a stream
            float travel = Mth.clamp(out * 1.6F - seed * 0.6F, 0.0F, 1.0F);
            for (int w = 0; w + 3 < wounds.length; w += 4) {
                Vec3 hit = new Vec3(wounds[w] / 1000.0D, wounds[w + 1] / 1000.0D, wounds[w + 2] / 1000.0D).normalize();
                float age = now - wounds[w + 3];
                if (age < 0 || age >= GAP_TICKS + REFILL_TICKS || normal.dot(hit) < Math.cos(GAP_RADIUS)) continue;
                travel = Math.min(travel, age < GAP_TICKS ? 0.0F : Mth.clamp((age - GAP_TICKS) / REFILL_TICKS * 1.4F - seed * 0.4F, 0.0F, 1.0F));
            }
            if (travel <= 0.0F) continue; // still inside the body
            float eased = AburameSwarmDraw.ease(travel);
            float phase = seed * 97.0F;
            // a lazy hover around its spot, wide while flying out, tight once it holds its place
            Vec3 tangent = normal.cross(new Vec3(0, 1, 0));
            if (tangent.lengthSqr() < 1.0E-4D) tangent = new Vec3(1, 0, 0);
            tangent = tangent.normalize();
            Vec3 bitangent = normal.cross(tangent);
            double drift = 0.1D + (1.0F - eased) * 0.5D;
            Vec3 wobble = tangent.scale(Math.sin(now * 0.21D + phase) * drift)
                    .add(bitangent.scale(Math.cos(now * 0.17D + phase * 1.3D) * drift))
                    .add(normal.scale(Math.sin(now * 0.33D + phase * 0.7D) * 0.12D));
            Vec3 at = chest.lerp(spot, eased).add(wobble);
            Vec3 heading = tangent.scale(Math.cos(now * 0.21D + phase)).add(bitangent.scale(-Math.sin(now * 0.17D + phase * 1.3D)));
            if (travel < 1.0F) heading = spot.subtract(chest);
            draw.insect(at, heading, normal, Mth.sin(now * 2.6F + phase) * 0.9F);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(AburameInsectDomeEntity entity) {
        return AburameSwarmDraw.TEXTURE;
    }
}
