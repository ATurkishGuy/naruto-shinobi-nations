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
import org.narutoshinobinations.mod.AburameSwarmEntity;

/**
 * The swarms out of an Aburame body, in tiny winged insects ({@link AburameSwarmDraw}):
 * <ul>
 * <li>the wave, a half dome 9 blocks across bulging away from the caster toward where they look, rippling,
 * closing up as it comes home;</li>
 * <li>the ram, a thick column with a heavy head beside its target, drawing back slowly and slamming in;</li>
 * <li>the medical swarm, crawling round its patient's body.</li>
 * </ul>
 * Counts are at 100% of the Game Optimization insect setting. Rams and medical swarms ride on their target's
 * interpolated position; the wave is drawn at its own interpolated position, and flies home by the time.
 */
public final class AburameSwarmRenderer extends EntityRenderer<AburameSwarmEntity> {
    private static final int[] DRAWN = {3600, 1200, 300};
    /** The wave: a half dome 9 blocks across, its top 4.5 blocks out toward where the caster looks. */
    private static final double WAVE_RADIUS = 4.5D;
    private static final double GOLDEN_ANGLE = Math.PI * (3.0D - Math.sqrt(5.0D));
    private static final int[] GOAL = {3000, 2000, 500};
    private static final Vec3 UP = new Vec3(0, 1, 0);

    public AburameSwarmRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(AburameSwarmEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(AburameSwarmEntity swarm, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Entity owner = swarm.level().getEntity(swarm.ownerId());
        if (owner == null) return;
        Vec3 origin = swarm.getPosition(partial);
        Vec3 chest = owner.getPosition(partial).add(0, owner.getBbHeight() * 0.6D, 0).subtract(origin);
        float now = swarm.level().getGameTime() + partial;
        int mode = Mth.clamp(swarm.mode(), 0, 2);
        float scale = mode == AburameSwarmEntity.WAVE ? swarm.scale() : 1.0F;
        float shown = Mth.clamp(swarm.bugs() / (GOAL[mode] * scale * scale), 0.0F, 1.0F);
        // shortcut: a bigger wave holds scale^2 the insects but at most 2.5x are drawn, so the largest looks thinner
        int drawn = AburameSwarmDraw.drawn(Math.round(DRAWN[mode] * Math.min(scale * scale, 2.5F)), swarm.shownPercent());
        AburameSwarmDraw draw = new AburameSwarmDraw(pose, buffers, light, swarm.sizePercent());
        if (mode == AburameSwarmEntity.WAVE) {
            wave(draw, swarm, origin, chest.add(origin), drawn, shown, now);
            return;
        }
        Entity target = swarm.level().getEntity(swarm.targetId());
        if (target == null) return;
        Vec3 feet = target.getPosition(partial).subtract(origin);
        // out of the body to the target, and back once called off
        float out = Mth.clamp((now - swarm.startTime()) / AburameSwarmEntity.TRAVEL_TICKS, 0.0F, 1.0F);
        if (swarm.recalled()) out = Math.min(out, 1.0F - (float)swarm.homeward(now, Vec3.ZERO));
        if (mode == AburameSwarmEntity.RAM) ram(draw, swarm, chest, feet, target, owner.getPosition(partial).subtract(origin), drawn, out, shown, now);
        else medic(draw, chest, feet, target, drawn, out, shown, now);
    }

    private static float flap(float now, float seed) {
        return Mth.sin(now * 2.6F + seed * 97.0F) * 0.9F;
    }

    private static Vec3 buzz(float now, float seed, double size) {
        return new Vec3(Math.sin(now * 0.4D + seed * 50), Math.cos(now * 0.37D + seed * 70), Math.sin(now * 0.29D + seed * 90)).scale(size);
    }

    private static void wave(AburameSwarmDraw draw, AburameSwarmEntity swarm, Vec3 origin, Vec3 home, int drawn, float shown, float now) {
        Vec3 center = swarm.recalled() ? swarm.homePosition(now, home).subtract(origin) : Vec3.ZERO;
        Vec3 dir = swarm.direction();
        Vec3 across = new Vec3(-dir.z, 0, dir.x);
        across = across.lengthSqr() < 1.0E-4D ? new Vec3(1, 0, 0) : across.normalize();
        Vec3 up = across.cross(dir).normalize();
        float close = 1.0F - (float)swarm.homeward(now, home); // the wall shrinks back into a stream going home
        float spread = Mth.clamp((now - swarm.startTime()) / 6.0F, 0.15F, 1.0F) * close; // and opens up after the cast
        Vec3 heading = swarm.recalled() ? home.subtract(origin).subtract(center) : dir;
        for (int i = 0; i < drawn; i++) {
            float seed = AburameSwarmDraw.hash(i);
            if (seed >= shown) continue;
            // equal-area rings over a half dome whose top points away from the caster
            double h = 1.0D - (i + 0.5D) / drawn, ring = Math.sqrt(1.0D - h * h), angle = i * GOLDEN_ANGLE;
            Vec3 normal = dir.scale(h).add(across.scale(ring * Math.cos(angle))).add(up.scale(ring * Math.sin(angle)));
            double radius = WAVE_RADIUS * swarm.scale() * (1.0D + 0.05D * Math.sin(angle * 3.0D + now * 0.3D))
                    + (AburameSwarmDraw.hash(i + 300000) - 0.5D) * 0.6D;
            Vec3 at = center.add(normal.scale(radius * spread)).add(buzz(now, seed, 0.08D));
            draw.insect(at, heading, up, flap(now, seed));
        }
    }

    private static void ram(AburameSwarmDraw draw, AburameSwarmEntity swarm, Vec3 chest, Vec3 feet, Entity target, Vec3 ownerFeet,
                            int drawn, float out, float shown, float now) {
        Vec3 strike = feet.add(0, target.getBbHeight() * 0.55D, 0);
        Vec3 dir = new Vec3(strike.x - ownerFeet.x, 0, strike.z - ownerFeet.z);
        dir = dir.lengthSqr() < 1.0E-4D ? new Vec3(0, 0, 1) : dir.normalize();
        // the cycle ends on the blow the server deals: a slow pull back, then a fast slam
        float phase = ((now - swarm.startTime()) % AburameSwarmEntity.RAM_CYCLE) / AburameSwarmEntity.RAM_CYCLE;
        float gap = phase < 0.7F ? Mth.lerp(AburameSwarmDraw.ease(phase / 0.7F), 0.0F, 2.6F) : Mth.lerp((phase - 0.7F) / 0.3F, 2.6F, 0.0F);
        Vec3 head = strike.subtract(dir.scale(target.getBbWidth() * 0.5D + 0.7D + gap));
        Vec3 side = new Vec3(-dir.z, 0, dir.x);
        for (int i = 0; i < drawn; i++) {
            float seed = AburameSwarmDraw.hash(i + 500000);
            if (seed >= shown) continue;
            double a = AburameSwarmDraw.hash(i + 600000) * Mth.TWO_PI, r = Math.sqrt(AburameSwarmDraw.hash(i + 700000));
            Vec3 spot;
            if (i % 5 < 2) { // the heavy head, a ball wider than the shaft
                double h = AburameSwarmDraw.hash(i + 800000) * 2.0D - 1.0D;
                double ring = Math.sqrt(1.0D - h * h) * 0.85D;
                spot = head.add(side.scale(Math.cos(a) * ring)).add(0, Math.sin(a) * ring, 0).add(dir.scale(h * 0.6D));
            } else { // the shaft behind it
                double back = 0.6D + AburameSwarmDraw.hash(i + 800000) * 2.6D;
                spot = head.subtract(dir.scale(back)).add(side.scale(Math.cos(a) * r * 0.5D)).add(0, Math.sin(a) * r * 0.5D, 0);
            }
            float travel = AburameSwarmDraw.ease(Mth.clamp(out * 1.5F - seed * 0.5F, 0.0F, 1.0F));
            if (travel <= 0.0F) continue;
            draw.insect(chest.lerp(spot, travel).add(buzz(now, seed, 0.05D)), travel < 1.0F ? spot.subtract(chest) : dir, UP, flap(now, seed));
        }
    }

    private static void medic(AburameSwarmDraw draw, Vec3 chest, Vec3 feet, Entity target, int drawn, float out, float shown, float now) {
        double radius = target.getBbWidth() * 0.62D, height = target.getBbHeight();
        for (int i = 0; i < drawn; i++) {
            float seed = AburameSwarmDraw.hash(i + 900000);
            if (seed >= shown) continue;
            // crawling round the body, each insect at its own pace
            double speed = 0.06D * (seed - 0.5D);
            double a = AburameSwarmDraw.hash(i + 1000000) * Mth.TWO_PI + now * speed;
            double h = height * (0.1D + 0.85D * AburameSwarmDraw.hash(i + 1100000)) + Math.sin(now * 0.1D + seed * 40) * 0.08D;
            Vec3 normal = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 spot = feet.add(normal.scale(radius)).add(0, h, 0);
            float travel = AburameSwarmDraw.ease(Mth.clamp(out * 1.5F - seed * 0.5F, 0.0F, 1.0F));
            if (travel <= 0.0F) continue;
            Vec3 heading = travel < 1.0F ? spot.subtract(chest) : new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(Math.signum(speed));
            draw.insect(chest.lerp(spot, travel), heading, normal, flap(now, seed));
        }
    }

    @Override
    public ResourceLocation getTextureLocation(AburameSwarmEntity entity) {
        return AburameSwarmDraw.TEXTURE;
    }
}
