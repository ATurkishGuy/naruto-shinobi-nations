package org.narutoshinobinations.mod.client;

import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;
import org.narutoshinobinations.mod.MeleeCombo;
import org.narutoshinobinations.mod.ModClientConfig;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The combo's effects (user, 3 Dec 2026: "wind, hit effects"; "small white bits now and then, and use GeckoLib"; later
 * "the little flash is not nice, the wind should wrap the arm and leg"): wind wound round the striking arm or leg with a
 * wide crescent of air in front of it, a shock ring where a finisher lands; a few tiny white motes on about a third of
 * the hits. The swoosh and the flash are GeckoLib models (geo/effect/combo_*, made by
 * assets-source/combo/make_fx.py) drawn additively, without an entity. Client only, off with the Animations settings.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT)
public final class ComboFx {
    private static final List<Fx> LIVE = new ArrayList<>();
    private static final Map<Entity, Blow> BLOWS = new WeakHashMap<>();   // who threw a blow just now, for the hit flash
    private static final Map<Entity, Long> HIT = new WeakHashMap<>();
    private static final int SWOOSH_LIFE = 8, HIT_LIFE = 7, FINISH_LIFE = 10;
    private static ClientLevel world;

    private record Blow(long at, boolean finisher, long lands) {}

    private ComboFx() {}

    /** A blow starts (a player's combo packet or an NPC's swing): the swoosh, and wait for it to land. */
    public static void blow(Entity attacker, int set, int step) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !ModClientConfig.COMBO_FX.get()) return;
        sync(minecraft.level);
        long now = world.getGameTime();
        boolean finisher = step == MeleeCombo.LENGTHS[Math.floorMod(set, MeleeCombo.SETS)] - 1;
        long lands = ShinobiComboPose.landsAt(attacker, set, step, now);   // the wind comes with the fist, not with the click
        BLOWS.put(attacker, new Blow(now, finisher, lands));
        // the falling and rising specials and the dragon swing up and down; the rest sweep across, tilted by turns
        boolean vertical = set == 8 || set == 9 || set == 10 || set == 17 || set == MeleeCombo.ESCAPE || set == MeleeCombo.LION;
        if (set == MeleeCombo.SHUNSHIN || set == MeleeCombo.KAWARIMI || set == MeleeCombo.ESCAPE) poof(attacker, now);
        float roll = vertical ? 90 : (step % 2 == 0 ? 1 : -1) * (8 + step * 6 % 18);
        LIVE.add(new Fx(true, "animation.combo_swoosh.slash", attacker, attacker.position(), attacker.getYRot(), roll,
                step % 2 == 1, finisher ? 1.25F : 1, Math.max(now, lands - 2), SWOOSH_LIFE, ShinobiComboPose.limb(set, step), ShinobiComboPose.aim(set, step)));
    }

    /**
     * Kinshiki's weapon blow (user, 18 Dec 2026: "not the thin wind of the normal taijutsu, it bothers the eye; half-domes
     * or V shapes"): one clean crescent of light along the weapon's path at chest height, thick in the middle and thin at
     * the tips (geo/effect/kinshiki_slash, assets-source/otsutsuki-v2/make_kinshiki_fx.py). No motes, no hit flash.
     */
    public static void kinshiki(Entity attacker, boolean vertical, boolean flip, float scale) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !ModClientConfig.COMBO_FX.get()) return;
        sync(minecraft.level);
        long now = world.getGameTime();
        LIVE.add(new Fx("kinshiki_slash", "animation.kinshiki_slash.cut", attacker, attacker.position(), attacker.getYRot(),
                vertical ? 90 : flip ? -10 : 10, flip, scale, now, 9, 'C', vertical ? -15 : 0));
    }

    /**
     * The trail of one of his weapon clips (user, 19 Dec 2026: "the pink wave and the swings don't match"): baked from the
     * same pose keyframes (assets-source/otsutsuki-v2/make_kinshiki_trails.py), so it starts with the pose and lights
     * where the blade's tip is. Turned with the body, as the pose is.
     */
    public static void kinshikiClip(Entity attacker, String clip, float scale) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !ModClientConfig.COMBO_FX.get()) return;
        sync(minecraft.level);
        float yaw = attacker instanceof LivingEntity living ? living.yBodyRot : attacker.getYRot();
        LIVE.add(new Fx("kinshiki_slash", "animation.kinshiki_slash." + clip, attacker, attacker.position(), yaw,
                0, false, scale, world.getGameTime(), 36, 'C', 0));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        sync(minecraft.level);
        long now = world.getGameTime();
        LIVE.removeIf(fx -> now - fx.start > fx.life);
        BLOWS.entrySet().removeIf(entry -> now - entry.getValue().at() > 8 || entry.getKey().isRemoved());
        for (var entry : BLOWS.entrySet()) {   // a hurt flash on someone right by a fresh blow is that blow landing
            Entity attacker = entry.getKey();
            for (LivingEntity target : world.getEntitiesOfClass(LivingEntity.class, attacker.getBoundingBox().inflate(4),
                    e -> e != attacker && e.hurtTime > 0 && e.hurtTime >= e.hurtDuration - 2)) {
                Long last = HIT.get(target);
                if (last != null && now - last < 6) continue;
                HIT.put(target, now);
                landed(attacker, target, entry.getValue().finisher(), now, entry.getValue().lands());
            }
        }
    }

    /** Where Shunshin and Kawarimi leave from (the packet comes before the teleport) and where the escape jumps off: a flash and white motes. */
    private static void poof(Entity who, long now) {
        Vec3 at = who.position().add(0, who.getBbHeight() * 0.5, 0);
        LIVE.add(new Fx(false, "animation.combo_hit.burst", null, at, 0, world.random.nextFloat() * 360, false, 1.6F, now, HIT_LIFE, 'R', 0));
        var white = new DustParticleOptions(new Vector3f(1, 1, 1), 0.9F);
        for (int i = 0; i < 10; i++) {
            world.addParticle(white, at.x + (world.random.nextDouble() - 0.5) * 0.8, at.y + (world.random.nextDouble() - 0.5) * 1.4,
                    at.z + (world.random.nextDouble() - 0.5) * 0.8, 0, 0, 0);
        }
    }

    // shortcut: any fresh hurt next to a fresh blow counts as that blow landing (no extra packet); send the hit from
    // MeleeCombo.hit if other damage nearby ever shows false flashes
    private static void landed(Entity attacker, LivingEntity target, boolean finisher, long now, long lands) {
        Vec3 toward = attacker.position().subtract(target.position()).multiply(1, 0, 1);
        toward = toward.lengthSqr() < 1.0E-4 ? Vec3.ZERO : toward.normalize().scale(target.getBbWidth() * 0.55);
        Vec3 at = target.position().add(toward).add(0, target.getBbHeight() * 0.62, 0);
        if (finisher) LIVE.add(new Fx(false, "animation.combo_hit.ring", null, at, 0, world.random.nextFloat() * 360, false,
                1.5F, Math.max(now, lands), FINISH_LIFE, 'R', 0));   // the ordinary blow shows no flash, only the finisher's shock ring
        if (finisher || world.random.nextFloat() < 0.35F) {   // the white motes: now and then, not every time
            var white = new DustParticleOptions(new Vector3f(1, 1, 1), 0.45F);
            for (int i = 0; i < (finisher ? 7 : 4); i++) {
                world.addParticle(white, at.x + (world.random.nextDouble() - 0.5) * 0.5, at.y + (world.random.nextDouble() - 0.5) * 0.5,
                        at.z + (world.random.nextDouble() - 0.5) * 0.5, 0, 0, 0);
            }
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || LIVE.isEmpty() || world == null) return;
        Minecraft minecraft = Minecraft.getInstance();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        var stack = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        float partial = event.getPartialTick();
        for (Fx fx : LIVE) {
            if (world.getGameTime() < fx.start) continue;   // its blow has not landed yet
            Vec3 at = fx.follow != null && !fx.follow.isRemoved() ? fx.follow.getPosition(partial) : fx.at;
            stack.pushPose();
            stack.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            if (fx.swoosh) {   // at the striking limb: shoulder height and to its side for an arm, hip height for a leg
                boolean centre = fx.limb == 'C', leg = Character.isLowerCase(fx.limb), right = Character.toLowerCase(fx.limb) == 'r';
                float height = fx.follow != null ? fx.follow.getBbHeight() : 1.8F;
                stack.translate(0, height * (centre ? 0.68 : leg ? 0.42 : 0.72), 0);   // centre: chest height (Gemini review 18 Dec: it read as ankle level)
                stack.mulPose(Axis.YP.rotationDegrees(-fx.yaw));
                if (!centre) stack.translate((right ? -1 : 1) * height * (leg ? 0.07 : 0.18), 0, height * 0.1);   // +x is the left side
                stack.mulPose(Axis.XP.rotationDegrees(-fx.aim));   // along the limb: up for a high kick, down for a sweep
                stack.mulPose(Axis.ZP.rotationDegrees(fx.roll));
                if (fx.mirror) stack.scale(-1, 1, 1);   // every other blow sweeps the other way
            } else {
                stack.mulPose(event.getCamera().rotation());
                stack.mulPose(Axis.ZP.rotationDegrees(fx.roll));
            }
            stack.scale(fx.scale, fx.scale, fx.scale);
            stack.translate(-0.5, -0.51, -0.5);   // GeoObjectRenderer centres a block; these models sit on their origin
            fx.renderer.render(stack, fx, buffers, null, null, 0xF000F0);
            stack.popPose();
        }
        buffers.endBatch();
    }

    private static void sync(ClientLevel level) {
        if (world == level) return;
        world = level;
        LIVE.clear();
        BLOWS.clear();
        HIT.clear();
    }

    private static GeoObjectRenderer<Fx> renderer(String name) {
        ResourceLocation geo = new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "geo/effect/" + name + ".geo.json");
        ResourceLocation texture = new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "textures/effect/" + name + ".png");
        ResourceLocation animation = new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "animations/effect/" + name + ".animation.json");
        return new GeoObjectRenderer<>(new GeoModel<Fx>() {
            @Override public ResourceLocation getModelResource(Fx fx) { return geo; }
            @Override public ResourceLocation getTextureResource(Fx fx) { return texture; }
            @Override public ResourceLocation getAnimationResource(Fx fx) { return animation; }
        }) {
            private final boolean tinted = name.startsWith("kinshiki");   // keeps its pink over a bright sky: alpha, not additive

            @Override
            public RenderType getRenderType(Fx fx, ResourceLocation tex, MultiBufferSource source, float partial) {
                return tinted ? RenderType.entityTranslucentEmissive(tex)
                        : RenderType.eyes(tex);   // additive and full bright: black is see-through, the streaks glow
            }

            @Override
            public Color getRenderColor(Fx fx, float partial, int light) {
                float age = (float) (world.getGameTime() - fx.start) + partial;
                float fade = Mth.clamp(1 - (age - fx.life * 0.4F) / (fx.life * 0.6F), 0, 1);
                Minecraft minecraft = Minecraft.getInstance();
                if (!tinted && fx.follow == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson())
                    fade *= 0.4F;   // seen from inside, one's own wind filled half the screen
                return tinted ? Color.ofRGBA(1, 1, 1, fade) : Color.ofRGBA(fade, fade, fade, 1);
            }
        };
    }

    /** One effect in the world: its own GeckoLib animation state, so every swoosh plays from its own start. */
    private static final class Fx implements GeoAnimatable {
        final boolean swoosh;
        final GeoObjectRenderer<Fx> renderer;   // its own: a GeckoLib model keeps one animation clock, effects overlap
        final String clip;
        final Entity follow;
        final Vec3 at;
        final float yaw, roll, scale;
        final boolean mirror;
        final long start;
        final int life;
        final char limb;
        final int aim;
        final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

        Fx(boolean swoosh, String clip, Entity follow, Vec3 at, float yaw, float roll, boolean mirror,
           float scale, long start, int life, char limb, int aim) {
            this(swoosh ? "combo_swoosh" : "combo_hit", swoosh, clip, follow, at, yaw, roll, mirror, scale, start, life, limb, aim);
        }

        /** A swoosh-placed effect of another model (Kinshiki's slash). */
        Fx(String model, String clip, Entity follow, Vec3 at, float yaw, float roll, boolean mirror,
           float scale, long start, int life, char limb, int aim) {
            this(model, true, clip, follow, at, yaw, roll, mirror, scale, start, life, limb, aim);
        }

        private Fx(String model, boolean swoosh, String clip, Entity follow, Vec3 at, float yaw, float roll, boolean mirror,
                   float scale, long start, int life, char limb, int aim) {
            this.swoosh = swoosh;
            this.renderer = renderer(model);
            this.clip = clip;
            this.follow = follow;
            this.at = at;
            this.yaw = yaw;
            this.roll = roll;
            this.mirror = mirror;
            this.scale = scale;
            this.start = start;
            this.life = life;
            this.limb = limb;
            this.aim = aim;
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new AnimationController<>(this, "fx", 0, state -> state.setAndContinue(RawAnimation.begin().thenPlayAndHold(clip))));   // held: past its end a model would snap back to its full ring
        }

        @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

        @Override public double getTick(Object object) { return world == null ? 0 : world.getGameTime() - start; }
    }
}
