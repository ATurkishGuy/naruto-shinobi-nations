package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Character-specific combat for Neji through Tenten in the NPC roster. */
public final class NarutoNpcSecondWaveCombat {
    private static final DustParticleOptions CHAKRA_BLUE = dust(0.12F, 0.62F, 1.0F, 1.2F);
    private static final DustParticleOptions PALE_BLUE = dust(0.55F, 0.9F, 1.0F, 1.12F);
    private static final DustParticleOptions GATE_GREEN = dust(0.18F, 1.0F, 0.28F, 1.28F);
    private static final DustParticleOptions SHADOW = dust(0.035F, 0.025F, 0.055F, 1.2F);
    private static final DustParticleOptions SHADOW_PURPLE = dust(0.24F, 0.06F, 0.34F, 1.05F);
    private static final DustParticleOptions MIND_PINK = dust(1.0F, 0.28F, 0.72F, 1.1F);
    private static final DustParticleOptions MIND_PURPLE = dust(0.62F, 0.18F, 0.86F, 1.12F);
    private static final DustParticleOptions BUG_BLACK = dust(0.025F, 0.025F, 0.035F, 0.9F);
    private static final DustParticleOptions BUG_PURPLE = dust(0.28F, 0.08F, 0.38F, 0.82F);
    private static final DustParticleOptions FANG_WHITE = dust(0.82F, 0.9F, 0.96F, 1.08F);
    private static final DustParticleOptions STEEL = dust(0.42F, 0.46F, 0.52F, 1.05F);
    private static final DustParticleOptions EXPLOSIVE = dust(1.0F, 0.34F, 0.04F, 1.15F);
    private static final Map<ResourceKey<Level>, List<ActiveTechnique>> ACTIVE = new HashMap<>();
    private static final int MAX_ACTIVE_TECHNIQUES_PER_DIMENSION = 40;
    private static final Map<UUID, Long> SHADOW_BOUND_UNTIL = new HashMap<>();

    private NarutoNpcSecondWaveCombat() {
    }

    public static boolean handles(NarutoNpcVariant variant) {
        return switch (variant) {
            case NEJI, ROCK_LEE, SHIKAMARU, CHOJI, INO, SHINO, KIBA, TENTEN -> true;
            default -> false;
        };
    }

    private static int technique(NarutoNpcVariant variant, int cycle) {
        return Math.floorMod(cycle, variant == NarutoNpcVariant.INO ? 2 : 3);
    }

    public static int windupTicks(NarutoNpcVariant variant, int cycle) {
        int technique = technique(variant, cycle);
        return switch (variant) {
            case NEJI -> switch (technique) { case 0 -> 10; case 1 -> 12; default -> 8; };
            case ROCK_LEE -> switch (technique) { case 0 -> 8; case 1 -> 14; default -> 30; };
            case SHIKAMARU -> technique == 0 ? 12 : 10;
            case CHOJI -> switch (technique) { case 0 -> 10; case 1 -> 25; default -> 16; };
            case INO -> technique == 0 ? 18 : 14;
            case SHINO -> switch (technique) { case 0 -> 12; case 1 -> 14; default -> 10; };
            case KIBA -> switch (technique) { case 0 -> 8; case 1 -> 10; default -> 18; };
            case TENTEN -> switch (technique) { case 0 -> 14; case 1 -> 16; default -> 10; };
            default -> 12;
        };
    }

    public static int castPose(NarutoNpcVariant variant, int cycle) {
        int technique = technique(variant, cycle);
        return switch (variant) {
            case NEJI -> technique == 1 ? 3 : 2;
            case ROCK_LEE, KIBA -> 4;
            case SHIKAMARU -> 1;
            case CHOJI -> technique == 2 ? 4 : 3;
            case INO -> technique == 0 ? 1 : 3;
            case SHINO -> technique == 1 ? 3 : 1;
            case TENTEN -> technique == 1 ? 4 : 3;
            default -> 1;
        };
    }

    public static int cooldownTicks(NarutoNpcVariant variant, int cycle) {
        int technique = technique(variant, cycle);
        return switch (variant) {
            case NEJI -> switch (technique) { case 0 -> 86; case 1 -> 76; default -> 54; };
            case ROCK_LEE -> switch (technique) { case 0 -> 72; case 1 -> 94; default -> 130; };
            case SHIKAMARU -> switch (technique) { case 0 -> 64; case 1 -> 70; default -> 82; };
            case CHOJI -> switch (technique) { case 0 -> 66; case 1 -> 96; default -> 112; };
            case INO -> technique == 0 ? 88 : 70;
            case SHINO -> switch (technique) { case 0 -> 64; case 1 -> 86; default -> 78; };
            case KIBA -> switch (technique) { case 0 -> 54; case 1 -> 68; default -> 98; };
            case TENTEN -> switch (technique) { case 0 -> 72; case 1 -> 82; default -> 88; };
            default -> 60;
        };
    }

    public static void cast(NarutoNpcEntity caster, LivingEntity target, int cycle) {
        if (!(caster.level() instanceof ServerLevel level) || !target.isAlive()) {
            return;
        }
        float power = (float) caster.getVariant().attackDamage();
        int technique = technique(caster.getVariant(), cycle);
        switch (caster.getVariant()) {
            case NEJI -> castNeji(level, caster, target, power, technique);
            case ROCK_LEE -> castRockLee(level, caster, target, power, technique);
            case SHIKAMARU -> castShikamaru(level, caster, target, power, technique);
            case CHOJI -> castChoji(level, caster, target, power, technique);
            case INO -> castIno(level, caster, target, power, technique);
            case SHINO -> castShino(level, caster, target, power, technique);
            case KIBA -> castKiba(level, caster, target, power, technique);
            case TENTEN -> castTenten(level, caster, target, power, technique);
            default -> { }
        }
    }

    public static void emitCastingAura(NarutoNpcEntity caster) {
        if (!(caster.level() instanceof ServerLevel level) || caster.tickCount % 3 != 0 || !handles(caster.getVariant())) {
            return;
        }
        int technique = technique(caster.getVariant(), caster.getCastingTechniqueCycle());
        Vec3 center = caster.position();
        Vec3 hand = caster.getEyePosition().add(horizontal(caster.getLookAngle()).scale(0.55D));
        switch (caster.getVariant()) {
            case NEJI -> {
                ring(level, center.add(0, 0.08D, 0), PALE_BLUE, 1.35D, 28);
                if (technique == 2) sphere(level, hand, PALE_BLUE, 0.32D, 18);
            }
            case ROCK_LEE -> {
                if (technique == 2) gateAura(level, caster, 18);
                else burst(level, center.add(0, 0.9D, 0), ParticleTypes.CLOUD, 10, 0.45D);
            }
            case SHIKAMARU -> {
                ring(level, center.add(0, 0.04D, 0), SHADOW, 1.1D, 22);
                burst(level, center.add(0, 0.05D, 0), ParticleTypes.SMOKE, 7, 0.35D);
            }
            case CHOJI -> {
                burst(level, center.add(0, 1.0D, 0), ParticleTypes.POOF, 12, 0.55D);
                if (technique == 2) butterflyWings(level, caster);
            }
            case INO -> mindRings(level, caster.getEyePosition(), technique == 0 ? 0.45D : 0.72D);
            case SHINO -> bugCloud(level, center.add(0, 1.0D, 0), technique == 1 ? 1.25D : 0.65D, 18);
            case KIBA -> fangVortex(level, center.add(0, 0.9D, 0), 0.9D, caster.tickCount * 0.5D);
            case TENTEN -> {
                ring(level, center.add(0, 1.1D, 0), STEEL, 0.75D, 18);
                burst(level, hand, ParticleTypes.CRIT, 7, 0.24D);
            }
            default -> { }
        }
    }

    public static void tick(ServerLevel level) {
        List<ActiveTechnique> effects = ACTIVE.get(level.dimension());
        if (effects != null) {
            Iterator<ActiveTechnique> iterator = effects.iterator();
            while (iterator.hasNext()) {
                if (!iterator.next().tick(level)) {
                    iterator.remove();
                }
            }
            if (effects.isEmpty()) {
                ACTIVE.remove(level.dimension());
            }
        }
        if (level.getGameTime() % 100L == 0L) {
            SHADOW_BOUND_UNTIL.entrySet().removeIf(entry -> entry.getValue() < level.getGameTime());
        }
    }

    public static void clear(ServerLevel level) {
        ACTIVE.remove(level.dimension());
        SHADOW_BOUND_UNTIL.keySet().removeIf(uuid -> level.getEntity(uuid) != null);
    }

    private static void castNeji(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            teleportToward(caster, target, 1.1D);
            schedule(level, new NejiPalms(caster.getUUID(), target.getUUID(), power));
        } else if (technique == 1) {
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 38, 4));
            schedule(level, new RotationDefense(caster.getUUID(), power));
        } else {
            launch(level, caster, target, "air_palm", 1.45D, power * 1.12F, 2.4D);
        }
    }

    private static void castRockLee(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            teleportToward(caster, target, 1.0D);
            schedule(level, new FrontLotus(caster.getUUID(), target.getUUID(), power));
        } else if (technique == 1) {
            schedule(level, new ReverseLotus(caster.getUUID(), target.getUUID(), power));
        } else {
            caster.setTechniqueVisual(5, 20 * 14);
            caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 14, 4));
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 14, 3));
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 14, 1));
            schedule(level, new FifthGateAura(caster.getUUID(), 20 * 14));
            burst(level, caster.position().add(0, 1, 0), GATE_GREEN, 65, 1.0D);
            level.playSound(null, caster.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.HOSTILE, 1.0F, 1.55F);
        }
    }

    private static void castShikamaru(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            SHADOW_BOUND_UNTIL.put(target.getUUID(), level.getGameTime() + 180L);
            schedule(level, new ShadowBind(caster.getUUID(), target.getUUID(), 180));
        } else if (technique == 1) {
            if (!isShadowBound(level, target)) {
                SHADOW_BOUND_UNTIL.put(target.getUUID(), level.getGameTime() + 130L);
                schedule(level, new ShadowBind(caster.getUUID(), target.getUUID(), 130));
            }
            schedule(level, new ShadowStrangle(caster.getUUID(), target.getUUID(), power));
        } else {
            schedule(level, new ShadowStitches(caster.getUUID(), target.getUUID(), power));
        }
    }

    private static void castChoji(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            caster.setTechniqueVisual(1, 38);
            schedule(level, new RollingTank(caster.getUUID(), target.getUUID(), power));
        } else if (technique == 1) {
            caster.setTechniqueVisual(2, 34);
            schedule(level, new GiantSlam(caster.getUUID(), target.getUUID(), power));
        } else {
            caster.setTechniqueVisual(3, 28);
            schedule(level, new ButterflyStrike(caster.getUUID(), target.getUUID(), power));
        }
    }

    private static void castIno(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            schedule(level, new MindTransfer(caster.getUUID(), target.getUUID(), power));
        } else {
            schedule(level, new MindConfusion(caster.getUUID(), target.getUUID(), power));
        }
    }

    private static void castShino(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            schedule(level, new ParasiticSwarm(caster.getUUID(), target.getUUID(), caster.position().add(0, 1, 0), power));
        } else if (technique == 1) {
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 3));
            schedule(level, new BugDome(caster.getUUID(), power));
        } else {
            schedule(level, new BugExplosion(caster.getUUID(), target.getUUID(), power));
        }
    }

    private static void castKiba(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            schedule(level, new FangRush(caster.getUUID(), target.getUUID(), power, false));
        } else if (technique == 1) {
            schedule(level, new FangRush(caster.getUUID(), target.getUUID(), power, true));
        } else {
            caster.setTechniqueVisual(4, 34);
            schedule(level, new ThreeHeadedWolf(caster.getUUID(), target.getUUID(), power));
        }
    }

    private static void castTenten(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            schedule(level, new WeaponRain(caster.getUUID(), target.getUUID(), power));
        } else if (technique == 1) {
            schedule(level, new IronBallSwing(caster.getUUID(), target.getUUID(), power));
        } else {
            schedule(level, new ExplosiveSealSequence(caster.getUUID(), target.getUUID(), power));
        }
    }

    private static boolean isShadowBound(ServerLevel level, LivingEntity target) {
        return SHADOW_BOUND_UNTIL.getOrDefault(target.getUUID(), -1L) >= level.getGameTime();
    }

    private static void schedule(ServerLevel level, ActiveTechnique technique) {
        List<ActiveTechnique> active = ACTIVE.computeIfAbsent(level.dimension(), ignored -> new ArrayList<>());
        if (active.size() >= MAX_ACTIVE_TECHNIQUES_PER_DIMENSION) active.remove(0);
        active.add(technique);
    }

    private static NinjaTechniqueProjectileEntity launch(ServerLevel level, NarutoNpcEntity caster, LivingEntity target,
                                                          String style, double speed, float damage, double knockback) {
        NinjaTechniqueProjectileEntity projectile = new NinjaTechniqueProjectileEntity(level, caster, target, style, speed, damage, knockback);
        level.addFreshEntity(projectile);
        return projectile;
    }

    private static void damage(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float amount) {
        if (validEnemy(caster, target)) {
            target.hurt(level.damageSources().mobAttack(caster), Math.max(1.0F, amount));
        }
    }

    private static void areaDamage(ServerLevel level, NarutoNpcEntity caster, Vec3 center, double radius,
                                   float amount, double push) {
        AABB area = new AABB(center, center).inflate(radius, Math.max(2.5D, radius * 0.6D), radius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, living -> validEnemy(caster, living))) {
            double distance = Math.sqrt(target.distanceToSqr(center));
            float scale = (float) Math.max(0.3D, 1.0D - distance / (radius * 1.2D));
            damage(level, caster, target, amount * scale);
            pushFrom(center, target, push * scale, 0.38D + push * 0.08D);
        }
    }

    private static boolean validEnemy(NarutoNpcEntity caster, LivingEntity target) {
        return target != caster && target.isAlive() && !caster.isAlliedTo(target);
    }

    private static void immobilize(LivingEntity target, int ticks) {
        target.setDeltaMovement(Vec3.ZERO);
        target.hasImpulse = true;
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 10, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 2, false, false));
    }

    private static void pushFrom(Vec3 center, LivingEntity target, double horizontal, double vertical) {
        Vec3 away = target.position().subtract(center);
        if (away.lengthSqr() < 0.01D) away = new Vec3(1, 0, 0);
        away = away.normalize();
        target.setDeltaMovement(away.x * horizontal, vertical, away.z * horizontal);
        target.hasImpulse = true;
    }

    private static void teleportToward(NarutoNpcEntity caster, LivingEntity target, double stopDistance) {
        Vec3 direction = target.position().subtract(caster.position());
        if (direction.lengthSqr() < 0.01D) return;
        Vec3 destination = target.position().subtract(direction.normalize().scale(stopDistance));
        caster.teleportTo(destination.x, target.getY(), destination.z);
    }

    private static Vec3 horizontal(Vec3 vector) {
        Vec3 result = new Vec3(vector.x, 0.0D, vector.z);
        return result.lengthSqr() < 0.001D ? new Vec3(0, 0, 1) : result.normalize();
    }

    private static void groundImpact(ServerLevel level, NarutoNpcEntity caster, Vec3 center, double radius,
                                     float amount, ParticleOptions color) {
        areaDamage(level, caster, center, radius, amount, 1.65D);
        BlockPos floor = BlockPos.containing(center).below();
        ParticleOptions debris = new BlockParticleOption(ParticleTypes.BLOCK,
                level.getBlockState(floor).isAir() ? Blocks.STONE.defaultBlockState() : level.getBlockState(floor));
        ring(level, center.add(0, 0.12D, 0), debris, radius, 72);
        ring(level, center.add(0, 0.17D, 0), color, radius * 0.72D, 58);
        burst(level, center.add(0, 0.25D, 0), ParticleTypes.POOF, 85, radius * 0.48D);
        level.playSound(null, floor, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.35F, 0.7F);
    }

    private static void gateAura(ServerLevel level, NarutoNpcEntity caster, int count) {
        burst(level, caster.position().add(0, 1.0D, 0), GATE_GREEN, count, 0.62D);
        ring(level, caster.position().add(0, 0.08D, 0), ParticleTypes.CLOUD, 1.15D, 22);
    }

    private static void butterflyWings(ServerLevel level, NarutoNpcEntity caster) {
        Vec3 forward = horizontal(caster.getLookAngle());
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        Vec3 base = caster.position().add(0, 1.25D, 0).subtract(forward.scale(0.25D));
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 12; i++) {
                double progress = i / 11.0D;
                Vec3 point = base.add(right.scale(side * (0.35D + progress * 1.15D)))
                        .add(0, Math.sin(progress * Math.PI) * 1.05D - 0.2D, 0);
                level.sendParticles(CHAKRA_BLUE, point.x, point.y, point.z, 2, 0.04D, 0.04D, 0.04D, 0.0D);
            }
        }
    }

    private static void mindRings(ServerLevel level, Vec3 center, double radius) {
        ring(level, center, MIND_PINK, radius, 22);
        ringVertical(level, center, MIND_PURPLE, radius * 0.82D, 18, 0.0D);
    }

    private static void bugCloud(ServerLevel level, Vec3 center, double radius, int count) {
        burst(level, center, BUG_BLACK, count, radius);
        burst(level, center, BUG_PURPLE, Math.max(4, count / 3), radius * 0.85D);
        burst(level, center, ParticleTypes.MYCELIUM, Math.max(4, count / 4), radius * 0.7D);
    }

    private static void fangVortex(ServerLevel level, Vec3 center, double radius, double phase) {
        for (int i = 0; i < 18; i++) {
            double angle = phase + Math.PI * 2.0D * i / 18.0D;
            Vec3 point = center.add(Math.cos(angle) * radius, (i % 6 - 2.5D) * 0.16D,
                    Math.sin(angle) * radius);
            level.sendParticles(i % 2 == 0 ? FANG_WHITE : ParticleTypes.CLOUD,
                    point.x, point.y, point.z, 2, 0.04D, 0.04D, 0.04D, 0.02D);
        }
    }

    private static void shadowLine(ServerLevel level, Vec3 start, Vec3 end, int points) {
        Vec3 delta = end.subtract(start);
        for (int i = 0; i <= points; i++) {
            double progress = i / (double) points;
            Vec3 point = start.add(delta.scale(progress));
            double wave = Math.sin(progress * Math.PI * 5.0D) * 0.18D;
            level.sendParticles(i % 3 == 0 ? SHADOW_PURPLE : SHADOW,
                    point.x + wave, point.y, point.z - wave, 2, 0.04D, 0.015D, 0.04D, 0.0D);
        }
    }

    private static void particleLine(ServerLevel level, Vec3 start, Vec3 end, ParticleOptions particle, int points) {
        Vec3 delta = end.subtract(start);
        for (int i = 0; i <= points; i++) {
            Vec3 point = start.add(delta.scale(i / (double) points));
            level.sendParticles(particle, point.x, point.y, point.z, 1, 0.035D, 0.035D, 0.035D, 0.0D);
        }
    }

    private static void ring(ServerLevel level, Vec3 center, ParticleOptions particle, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0D * i / points;
            level.sendParticles(particle, center.x + Math.cos(angle) * radius, center.y,
                    center.z + Math.sin(angle) * radius, 1, 0.025D, 0.025D, 0.025D, 0.0D);
        }
    }

    private static void ringVertical(ServerLevel level, Vec3 center, ParticleOptions particle,
                                     double radius, int points, double phase) {
        for (int i = 0; i < points; i++) {
            double angle = phase + Math.PI * 2.0D * i / points;
            level.sendParticles(particle, center.x + Math.cos(angle) * radius,
                    center.y + Math.sin(angle) * radius, center.z, 1, 0.025D, 0.025D, 0.025D, 0.0D);
        }
    }

    private static void sphere(ServerLevel level, Vec3 center, ParticleOptions particle, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double y = 1.0D - 2.0D * (i + 0.5D) / points;
            double horizontal = Math.sqrt(Math.max(0.0D, 1.0D - y * y));
            double angle = Math.PI * (3.0D - Math.sqrt(5.0D)) * i;
            Vec3 point = center.add(Math.cos(angle) * horizontal * radius, y * radius,
                    Math.sin(angle) * horizontal * radius);
            level.sendParticles(particle, point.x, point.y, point.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
        }
    }

    private static void burst(ServerLevel level, Vec3 center, ParticleOptions particle, int count, double spread) {
        level.sendParticles(particle, center.x, center.y, center.z, count, spread, spread, spread, 0.07D);
    }

    private static DustParticleOptions dust(float red, float green, float blue, float size) {
        return new DustParticleOptions(new Vector3f(red, green, blue), size);
    }

    private interface ActiveTechnique {
        boolean tick(ServerLevel level);
    }

    private static final class NejiPalms implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private int step;
        private int delay;

        private NejiPalms(UUID casterUuid, UUID targetUuid, float power) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive() || caster.distanceToSqr(target) > 48.0D) return false;
            immobilize(target, 6);
            if (delay-- > 0) return true;
            double angle = step * Math.PI * 0.72D + (step % 2 == 0 ? 0.35D : -0.35D);
            Vec3 destination = target.position().add(Math.cos(angle) * 1.05D, 0, Math.sin(angle) * 1.05D);
            Vec3 old = caster.position();
            caster.teleportTo(destination.x, target.getY(), destination.z);
            particleLine(level, old.add(0, 1, 0), destination.add(0, 1, 0), PALE_BLUE, 10);
            for (int palm = 0; palm < 3; palm++) {
                Vec3 hit = target.position().add((caster.getRandom().nextDouble() - 0.5D) * 0.65D,
                        0.35D + caster.getRandom().nextDouble() * 1.3D,
                        (caster.getRandom().nextDouble() - 0.5D) * 0.65D);
                burst(level, hit, ModParticles.BLUE_TENKETSU_DOT.get(), 4, 0.08D);
            }
            damage(level, caster, target, power * 0.16F);
            if (target instanceof ServerPlayer player) PlayerSkillData.consumeChakra(player, 14);
            level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG,
                    SoundSource.HOSTILE, 0.65F, 1.4F + step * 0.035F);
            step++;
            delay = 2;
            if (step < 8) return true;
            damage(level, caster, target, power * 0.38F);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 150, 4));
            sphere(level, target.position().add(0, 1, 0), CHAKRA_BLUE, 1.25D, 48);
            ring(level, target.position().add(0, 1, 0), PALE_BLUE, 1.8D, 42);
            pushFrom(caster.position(), target, 1.2D, 0.35D);
            return false;
        }
    }

    private static final class RotationDefense implements ActiveTechnique {
        private final UUID casterUuid;
        private final float power;
        private int life = 30;

        private RotationDefense(UUID casterUuid, float power) {
            this.casterUuid = casterUuid;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity entity = level.getEntity(casterUuid);
            if (!(entity instanceof NarutoNpcEntity caster) || !caster.isAlive() || life-- <= 0) return false;
            caster.getNavigation().stop();
            if (life % 2 == 0) {
                Vec3 center = caster.position().add(0, 0.95D, 0);
                sphere(level, center, PALE_BLUE, 2.45D, 40);
                ring(level, center.add(0, -0.65D, 0), CHAKRA_BLUE, 2.35D, 32);
                ring(level, center.add(0, 0.05D, 0), PALE_BLUE, 2.1D, 28);
            }
            if (life % 5 == 0) {
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                        caster.getBoundingBox().inflate(2.7D), living -> validEnemy(caster, living))) {
                    damage(level, caster, target, power * 0.16F);
                    pushFrom(caster.position(), target, 2.2D, 0.45D);
                    burst(level, target.position().add(0, 1, 0), ParticleTypes.ELECTRIC_SPARK, 12, 0.35D);
                }
            }
            return true;
        }
    }

    private static final class FrontLotus implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private int age;

        private FrontLotus(UUID casterUuid, UUID targetUuid, float power) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive()) return false;
            if (age == 0) {
                damage(level, caster, target, power * 0.42F);
                target.setDeltaMovement(0, 1.15D, 0);
                caster.setDeltaMovement(0, 1.05D, 0);
                burst(level, target.position().add(0, 0.6D, 0), ParticleTypes.SWEEP_ATTACK, 10, 0.35D);
            } else if (age < 16) {
                double angle = age * 0.78D;
                Vec3 around = target.position().add(Math.cos(angle) * 0.85D, 0.25D,
                        Math.sin(angle) * 0.85D);
                caster.teleportTo(around.x, around.y, around.z);
                ringVertical(level, target.position().add(0, 0.9D, 0), ParticleTypes.CLOUD,
                        0.85D, 14, angle);
                immobilize(target, 3);
            } else if (age == 16) {
                target.setDeltaMovement(0, -2.4D, 0);
                caster.setDeltaMovement(0, -2.2D, 0);
            } else if (age == 22) {
                int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        target.getBlockX(), target.getBlockZ());
                target.teleportTo(target.getX(), groundY, target.getZ());
                caster.teleportTo(target.getX() + 0.8D, groundY, target.getZ());
                damage(level, caster, target, power * 1.35F);
                groundImpact(level, caster, target.position(), 5.0D, power * 0.42F, FANG_WHITE);
                return false;
            }
            age++;
            return true;
        }
    }

    private static final class ReverseLotus implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private int step;
        private int delay;

        private ReverseLotus(UUID casterUuid, UUID targetUuid, float power) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            if (delay-- > 0) return true;
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive()) return false;
            Vec3 old = caster.position();
            double angle = step * Math.PI * 0.67D;
            Vec3 destination = target.position().add(Math.cos(angle) * 1.15D,
                    step % 2 == 0 ? 0.25D : 1.0D, Math.sin(angle) * 1.15D);
            caster.teleportTo(destination.x, destination.y, destination.z);
            particleLine(level, old.add(0, 1, 0), destination.add(0, 1, 0), GATE_GREEN, 18);
            damage(level, caster, target, power * 0.32F);
            immobilize(target, 5);
            burst(level, target.position().add(0, 1, 0), ParticleTypes.SWEEP_ATTACK, 8, 0.42D);
            step++;
            delay = 2;
            if (step < 6) return true;
            damage(level, caster, target, power * 1.25F);
            target.setDeltaMovement(0, -1.8D, 0);
            groundImpact(level, caster, target.position(), 6.5D, power * 0.5F, GATE_GREEN);
            return false;
        }
    }

    private static final class FifthGateAura implements ActiveTechnique {
        private final UUID casterUuid;
        private int life;

        private FifthGateAura(UUID casterUuid, int life) {
            this.casterUuid = casterUuid;
            this.life = life;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity entity = level.getEntity(casterUuid);
            if (!(entity instanceof NarutoNpcEntity caster) || !caster.isAlive() || life-- <= 0) return false;
            if (life % 3 == 0) gateAura(level, caster, 13);
            if (life % 8 == 0 && caster.getDeltaMovement().horizontalDistanceSqr() > 0.02D) {
                burst(level, caster.position().add(0, 0.9D, 0), GATE_GREEN, 16, 0.38D);
            }
            return true;
        }
    }

    private static final class ShadowBind implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private int life;

        private ShadowBind(UUID casterUuid, UUID targetUuid, int life) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.life = life;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive() || life-- <= 0 || caster.distanceToSqr(target) > 34.0D * 34.0D) {
                SHADOW_BOUND_UNTIL.remove(targetUuid);
                return false;
            }
            immobilize(target, 4);
            if (life % 3 == 0) {
                shadowLine(level, caster.position().add(0, 0.05D, 0), target.position().add(0, 0.05D, 0), 34);
                ring(level, target.position().add(0, 0.06D, 0), SHADOW, 0.72D, 20);
            }
            return true;
        }
    }

    private static final class ShadowStrangle implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private int life = 36;

        private ShadowStrangle(UUID casterUuid, UUID targetUuid, float power) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive() || !isShadowBound(level, target)) return false;
            immobilize(target, 5);
            if (life % 3 == 0) {
                Vec3 base = target.position().add(0, 0.05D, 0);
                double height = 0.35D + (36 - life) / 36.0D * target.getBbHeight();
                particleLine(level, base.add(-0.42D, 0, 0), base.add(-0.18D, height, 0), SHADOW, 10);
                particleLine(level, base.add(0.42D, 0, 0), base.add(0.18D, height, 0), SHADOW_PURPLE, 10);
            }
            if (life % 12 == 0) {
                damage(level, caster, target, power * 0.35F);
                ring(level, target.getEyePosition(), SHADOW_PURPLE, 0.7D, 22);
            }
            return --life > 0;
        }
    }

    private static final class ShadowStitches implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private int spike;
        private int delay;

        private ShadowStitches(UUID casterUuid, UUID targetUuid, float power) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            if (delay-- > 0) return true;
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive()) return false;
            double angle = Math.PI * 2.0D * spike / 8.0D;
            Vec3 base = target.position().add(Math.cos(angle) * (0.5D + spike * 0.16D), 0.05D,
                    Math.sin(angle) * (0.5D + spike * 0.16D));
            particleLine(level, base, base.add(-Math.cos(angle) * 0.7D, 2.5D, -Math.sin(angle) * 0.7D),
                    spike % 2 == 0 ? SHADOW : SHADOW_PURPLE, 15);
            damage(level, caster, target, power * 0.2F);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 5));
            spike++;
            delay = 1;
            if (spike < 8) return true;
            burst(level, target.position().add(0, 1, 0), ParticleTypes.SMOKE, 42, 0.9D);
            damage(level, caster, target, power * 0.4F);
            return false;
        }
    }

    private static final class RollingTank implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private final Set<UUID> hit = new HashSet<>();
        private int life = 34;

        private RollingTank(UUID casterUuid, UUID targetUuid, float power) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || life-- <= 0) return false;
            Vec3 direction = horizontal(target.position().subtract(caster.position()));
            caster.setDeltaMovement(direction.scale(1.05D).add(0, caster.onGround() ? 0.08D : caster.getDeltaMovement().y, 0));
            caster.hasImpulse = true;
            fangVortex(level, caster.position().add(0, 0.75D, 0), 1.25D, life * 0.65D);
            burst(level, caster.position().add(direction.scale(-0.8D)).add(0, 0.25D, 0), ParticleTypes.POOF, 8, 0.45D);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    caster.getBoundingBox().inflate(1.35D), living -> validEnemy(caster, living) && hit.add(living.getUUID()))) {
                damage(level, caster, victim, power * 1.15F);
                pushFrom(caster.position(), victim, 2.1D, 0.55D);
                burst(level, victim.position().add(0, 1, 0), ParticleTypes.CRIT, 20, 0.55D);
            }
            return true;
        }
    }

    private static final class GiantSlam implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private int age;

        private GiantSlam(UUID casterUuid, UUID targetUuid, float power) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive()) return false;
            caster.getNavigation().stop();
            if (age % 3 == 0) {
                burst(level, caster.position().add(0, caster.getBbHeight(), 0), ParticleTypes.POOF, 12, 1.4D);
                ring(level, caster.position().add(0, 0.12D, 0), ParticleTypes.CLOUD, 2.2D + age * 0.04D, 28);
            }
            if (age++ < 18) return true;
            teleportToward(caster, target, 2.0D);
            groundImpact(level, caster, target.position(), 8.5D, power * 1.55F, STEEL);
            return false;
        }
    }

    private static final class ButterflyStrike implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private int age;

        private ButterflyStrike(UUID casterUuid, UUID targetUuid, float power) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive()) return false;
            butterflyWings(level, caster);
            if (age++ < 12) {
                burst(level, caster.getEyePosition(), CHAKRA_BLUE, 8, 0.35D);
                return true;
            }
            Vec3 old = caster.position();
            teleportToward(caster, target, 1.0D);
            particleLine(level, old.add(0, 1, 0), caster.position().add(0, 1, 0), CHAKRA_BLUE, 30);
            damage(level, caster, target, power * 1.95F);
            areaDamage(level, caster, target.position(), 4.4D, power * 0.45F, 1.8D);
            butterflyWings(level, caster);
            sphere(level, target.position().add(0, 1, 0), CHAKRA_BLUE, 2.2D, 58);
            return false;
        }
    }

    private static final class MindTransfer implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private int life = 80;

        private MindTransfer(UUID casterUuid, UUID targetUuid, float power) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive() || caster.distanceToSqr(target) > 30.0D * 30.0D) return false;
            caster.getNavigation().stop();
            caster.setDeltaMovement(Vec3.ZERO);
            immobilize(target, 5);
            if (life % 3 == 0) {
                Vec3 start = caster.getEyePosition();
                Vec3 end = target.getEyePosition();
                Vec3 delta = end.subtract(start);
                for (int i = 0; i <= 26; i++) {
                    double progress = i / 26.0D;
                    Vec3 point = start.add(delta.scale(progress)).add(0,
                            Math.sin(progress * Math.PI * 6.0D + life * 0.25D) * 0.12D, 0);
                    level.sendParticles(i % 2 == 0 ? MIND_PINK : MIND_PURPLE,
                            point.x, point.y, point.z, 1, 0.03D, 0.03D, 0.03D, 0.0D);
                }
                mindRings(level, target.getEyePosition(), 0.62D);
            }
            if (life % 16 == 0) damage(level, caster, target, power * 0.13F);
            if (--life > 0) return true;
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 55, 0));
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 1));
            damage(level, caster, target, power * 0.45F);
            burst(level, target.getEyePosition(), MIND_PINK, 38, 0.7D);
            return false;
        }
    }

    private static final class MindConfusion implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private int life = 60;

        private MindConfusion(UUID casterUuid, UUID targetUuid, float power) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive()) return false;
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 8, 2, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 8, 2, false, false));
            if (life % 3 == 0) {
                Vec3 head = target.getEyePosition();
                ring(level, head.add(0, -0.3D, 0), MIND_PURPLE, 0.85D, 22);
                ringVertical(level, head, MIND_PINK, 0.72D, 20, life * 0.2D);
                ringVertical(level, head, MIND_PURPLE, 0.58D, 18, -life * 0.24D);
            }
            if (life % 9 == 0) {
                target.setDeltaMovement((target.getRandom().nextDouble() - 0.5D) * 0.38D,
                        target.getDeltaMovement().y, (target.getRandom().nextDouble() - 0.5D) * 0.38D);
                target.hasImpulse = true;
            }
            if (--life > 0) return true;
            damage(level, caster, target, power * 0.72F);
            burst(level, target.getEyePosition(), MIND_PURPLE, 44, 0.8D);
            return false;
        }
    }

    private static final class ParasiticSwarm implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final Vec3 origin;
        private final float power;
        private int age;

        private ParasiticSwarm(UUID casterUuid, UUID targetUuid, Vec3 origin, float power) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.origin = origin;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive()) return false;
            if (age < 14) {
                double progress = (age + 1) / 14.0D;
                Vec3 center = origin.lerp(target.getEyePosition(), progress);
                for (int swarm = 0; swarm < 3; swarm++) {
                    double angle = age * 0.55D + swarm * Math.PI * 2.0D / 3.0D;
                    bugCloud(level, center.add(Math.cos(angle) * 0.45D, Math.sin(angle * 1.4D) * 0.25D,
                            Math.sin(angle) * 0.45D), 0.28D, 7);
                }
            } else {
                Vec3 center = target.position().add(0, target.getBbHeight() * 0.55D, 0);
                bugCloud(level, center, 1.15D, 28);
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 8, 2, false, false));
                if (age % 10 == 0) {
                    damage(level, caster, target, power * 0.19F);
                    if (target instanceof ServerPlayer player) PlayerSkillData.consumeChakra(player, 16);
                }
            }
            return age++ < 92;
        }
    }

    private static final class BugDome implements ActiveTechnique {
        private final UUID casterUuid;
        private final float power;
        private int life = 90;

        private BugDome(UUID casterUuid, float power) {
            this.casterUuid = casterUuid;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity entity = level.getEntity(casterUuid);
            if (!(entity instanceof NarutoNpcEntity caster) || !caster.isAlive() || life-- <= 0) return false;
            if (life % 3 == 0) {
                Vec3 center = caster.position().add(0, 1, 0);
                sphere(level, center, BUG_BLACK, 2.35D, 42);
                sphere(level, center, BUG_PURPLE, 2.1D, 26);
            }
            if (life % 10 == 0) {
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                        caster.getBoundingBox().inflate(2.55D), living -> validEnemy(caster, living))) {
                    damage(level, caster, target, power * 0.14F);
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 35, 2));
                    pushFrom(caster.position(), target, 0.8D, 0.25D);
                    if (target instanceof ServerPlayer player) PlayerSkillData.consumeChakra(player, 10);
                }
            }
            return true;
        }
    }

    private static final class BugExplosion implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private int life = 20;

        private BugExplosion(UUID casterUuid, UUID targetUuid, float power) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive()) return false;
            bugCloud(level, target.position().add(0, target.getBbHeight() * 0.55D, 0),
                    0.35D + (20 - life) * 0.055D, 10 + (20 - life));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4, 3, false, false));
            if (--life > 0) return true;
            damage(level, caster, target, power * 1.48F);
            areaDamage(level, caster, target.position(), 3.2D, power * 0.38F, 1.15D);
            burst(level, target.position().add(0, 1, 0), ParticleTypes.SQUID_INK, 55, 1.25D);
            burst(level, target.position().add(0, 1, 0), BUG_PURPLE, 45, 1.0D);
            return false;
        }
    }

    private static final class FangRush implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private final boolean dual;
        private int age;
        private int hits;

        private FangRush(UUID casterUuid, UUID targetUuid, float power, boolean dual) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.power = power;
            this.dual = dual;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive() || age > (dual ? 26 : 20)) return false;
            Vec3 direction = horizontal(target.position().subtract(caster.position()));
            caster.setDeltaMovement(direction.scale(dual ? 1.28D : 1.18D).add(0, 0.12D, 0));
            caster.hasImpulse = true;
            fangVortex(level, caster.position().add(0, 0.95D, 0), dual ? 1.18D : 1.0D, age * 0.72D);
            if (dual) {
                Vec3 right = new Vec3(-direction.z, 0, direction.x);
                Vec3 phantom = caster.position().add(right.scale(Math.sin(age * 0.42D) * 1.6D)).add(0, 0.85D, 0);
                fangVortex(level, phantom, 0.72D, -age * 0.8D);
            }
            double contact = dual ? 5.0D : 4.0D;
            if (caster.distanceToSqr(target) < contact && hits < (dual ? 2 : 1)
                    && (!dual || age >= hits * 4)) {
                damage(level, caster, target, power * (dual ? 0.78F : 1.25F));
                pushFrom(caster.position(), target, dual ? 1.25D : 1.8D, 0.45D);
                burst(level, target.position().add(0, 1, 0), FANG_WHITE, 28, 0.75D);
                hits++;
                if (dual && hits == 2) {
                    particleLine(level, target.position().add(-1.5D, 0.2D, -1.5D),
                            target.position().add(1.5D, 2.1D, 1.5D), FANG_WHITE, 24);
                    particleLine(level, target.position().add(1.5D, 0.2D, -1.5D),
                            target.position().add(-1.5D, 2.1D, 1.5D), FANG_WHITE, 24);
                }
            }
            age++;
            return true;
        }
    }

    private static final class ThreeHeadedWolf implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private int age;
        private boolean hit;

        private ThreeHeadedWolf(UUID casterUuid, UUID targetUuid, float power) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive()) return false;
            if (age == 0) burst(level, caster.position().add(0, 1, 0), ParticleTypes.POOF, 75, 1.45D);
            Vec3 direction = horizontal(target.position().subtract(caster.position()));
            caster.setDeltaMovement(direction.scale(1.42D).add(0, 0.14D, 0));
            caster.hasImpulse = true;
            Vec3 center = caster.position().add(0, 1.1D, 0);
            fangVortex(level, center, 1.75D, age * 0.85D);
            for (int head = -1; head <= 1; head++) {
                Vec3 right = new Vec3(-direction.z, 0, direction.x);
                Vec3 headPos = center.add(direction.scale(1.1D)).add(right.scale(head * 0.68D)).add(0, 0.3D, 0);
                sphere(level, headPos, head == 0 ? FANG_WHITE : ParticleTypes.CLOUD, 0.38D, 10);
            }
            if (!hit && caster.distanceToSqr(target) < 8.0D) {
                hit = true;
                damage(level, caster, target, power * 2.05F);
                areaDamage(level, caster, target.position(), 5.0D, power * 0.55F, 2.3D);
                burst(level, target.position().add(0, 1, 0), ParticleTypes.EXPLOSION, 6, 0.9D);
                ring(level, target.position().add(0, 1, 0), FANG_WHITE, 3.2D, 54);
            }
            return age++ < 30;
        }
    }

    private static final class WeaponRain implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private int weapon;
        private int delay;

        private WeaponRain(UUID casterUuid, UUID targetUuid, float power) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            if (delay-- > 0) return true;
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive()) return false;
            double angle = weapon * 2.399D;
            Vec3 start = target.position().add(Math.cos(angle) * (3.0D + weapon % 3), 5.0D + weapon % 4,
                    Math.sin(angle) * (3.0D + weapon % 3));
            NinjaTechniqueProjectileEntity projectile = launch(level, caster, target, "weapon", 1.0D,
                    power * 0.22F, 0.18D);
            projectile.setPos(start.x, start.y, start.z);
            projectile.setDeltaMovement(target.getEyePosition().subtract(start).normalize().scale(1.55D));
            burst(level, start, ParticleTypes.POOF, 8, 0.25D);
            weapon++;
            delay = 1;
            if (weapon < 12) return true;
            level.playSound(null, target.blockPosition(), SoundEvents.CROSSBOW_SHOOT,
                    SoundSource.HOSTILE, 1.1F, 1.2F);
            return false;
        }
    }

    private static final class IronBallSwing implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private int age;

        private IronBallSwing(UUID casterUuid, UUID targetUuid, float power) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive()) return false;
            Vec3 start = caster.getEyePosition().add(0, -0.45D, 0);
            Vec3 toTarget = target.position().add(0, 0.7D, 0).subtract(start);
            Vec3 forward = horizontal(toTarget);
            Vec3 right = new Vec3(-forward.z, 0, forward.x);
            double progress = Math.min(1.0D, age / 18.0D);
            Vec3 ball = start.add(toTarget.scale(progress)).add(right.scale(Math.sin(progress * Math.PI * 2.0D) * 2.1D))
                    .add(0, Math.sin(progress * Math.PI) * 1.6D, 0);
            particleLine(level, start, ball, STEEL, 16);
            sphere(level, ball, STEEL, 0.85D, 28);
            if (age++ < 18) return true;
            damage(level, caster, target, power * 1.65F);
            groundImpact(level, caster, target.position(), 4.8D, power * 0.45F, STEEL);
            return false;
        }
    }

    private static final class ExplosiveSealSequence implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private int blast;
        private int delay;

        private ExplosiveSealSequence(UUID casterUuid, UUID targetUuid, float power) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            if (delay-- > 0) return true;
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive()) return false;
            double angle = Math.PI * 2.0D * blast / 6.0D;
            double radius = 0.8D + blast * 0.55D;
            Vec3 center = target.position().add(Math.cos(angle) * radius, 0.45D, Math.sin(angle) * radius);
            burst(level, center, ParticleTypes.FLAME, 22, 0.55D);
            burst(level, center, ParticleTypes.CAMPFIRE_COSY_SMOKE, 14, 0.62D);
            ring(level, center, EXPLOSIVE, 0.95D, 22);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center, center).inflate(2.0D), living -> validEnemy(caster, living))) {
                damage(level, caster, victim, power * 0.34F);
                pushFrom(center, victim, 0.9D, 0.32D);
            }
            level.playSound(null, BlockPos.containing(center), SoundEvents.GENERIC_EXPLODE,
                    SoundSource.HOSTILE, 0.8F, 1.1F + blast * 0.04F);
            blast++;
            delay = 2;
            return blast < 6;
        }
    }
}
