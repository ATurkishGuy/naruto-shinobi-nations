package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Character-specific combat for Naruto through Hinata in the NPC roster. */
public final class NarutoNpcFirstWaveCombat {
    private static final DustParticleOptions CHAKRA_BLUE = dust(0.08F, 0.55F, 1.0F, 1.25F);
    private static final DustParticleOptions CHAKRA_WHITE = dust(0.82F, 0.95F, 1.0F, 1.1F);
    private static final DustParticleOptions SUSANOO_PURPLE = dust(0.55F, 0.12F, 0.95F, 1.45F);
    private static final DustParticleOptions MEDICAL_GREEN = dust(0.15F, 1.0F, 0.48F, 1.15F);
    private static final DustParticleOptions SAKURA_PINK = dust(1.0F, 0.32F, 0.62F, 1.1F);
    private static final DustParticleOptions RAIJIN_GOLD = dust(1.0F, 0.78F, 0.08F, 1.15F);
    private static final Map<ResourceKey<Level>, List<ActiveTechnique>> ACTIVE = new HashMap<>();
    private static final int MAX_ACTIVE_TECHNIQUES_PER_DIMENSION = 32;

    private NarutoNpcFirstWaveCombat() {
    }

    public static boolean handles(NarutoNpcVariant variant) {
        return switch (variant) {
            case NARUTO, SASUKE, SAKURA, KAKASHI, MINATO, TSUNADE, JIRAIYA, HINATA -> true;
            default -> false;
        };
    }

    public static int windupTicks(NarutoNpcVariant variant, int cycle) {
        int technique = Math.floorMod(cycle, 3);
        return switch (variant) {
            case NARUTO -> technique == 2 ? 22 : technique == 0 ? 15 : 12;
            case SASUKE -> technique == 2 ? 20 : 12;
            case SAKURA -> technique == 2 ? 18 : 10;
            case KAKASHI -> technique == 2 ? 24 : technique == 1 ? 16 : 11;
            case MINATO -> technique == 2 ? 15 : 8;
            case TSUNADE -> technique == 2 ? 18 : 10;
            case JIRAIYA -> technique == 1 ? 18 : 14;
            case HINATA -> technique == 0 ? 13 : 11;
            default -> 12;
        };
    }

    public static int castPose(NarutoNpcVariant variant, int cycle) {
        int technique = Math.floorMod(cycle, 3);
        return switch (variant) {
            case NARUTO -> technique == 0 ? 1 : 2;
            case SASUKE -> technique == 1 ? 1 : technique == 2 ? 3 : 2;
            case SAKURA, TSUNADE -> technique == 2 ? 3 : 4;
            case KAKASHI -> technique == 1 ? 3 : technique == 2 ? 1 : 2;
            case MINATO -> 4;
            case JIRAIYA -> technique == 0 ? 1 : technique == 1 ? 2 : 3;
            case HINATA -> technique == 1 ? 3 : 2;
            default -> 1;
        };
    }

    public static int cooldownTicks(NarutoNpcVariant variant, int cycle) {
        int technique = Math.floorMod(cycle, 3);
        return switch (variant) {
            case NARUTO -> switch (technique) { case 0 -> 72; case 1 -> 48; default -> 92; };
            case SASUKE -> switch (technique) { case 0 -> 48; case 1 -> 64; default -> 94; };
            case SAKURA -> technique == 2 ? 120 : 54;
            case KAKASHI -> technique == 2 ? 110 : 58;
            case MINATO -> technique == 2 ? 82 : 44;
            case TSUNADE -> technique == 2 ? 130 : 58;
            case JIRAIYA -> technique == 1 ? 78 : 62;
            case HINATA -> technique == 0 ? 84 : 52;
            default -> 58;
        };
    }

    public static void cast(NarutoNpcEntity caster, LivingEntity target, int cycle) {
        if (!(caster.level() instanceof ServerLevel level) || !target.isAlive()) {
            return;
        }
        float power = (float) caster.getVariant().attackDamage();
        int technique = Math.floorMod(cycle, 3);
        switch (caster.getVariant()) {
            case NARUTO -> castNaruto(level, caster, target, power, technique);
            case SASUKE -> castSasuke(level, caster, target, power, technique);
            case SAKURA -> castSakura(level, caster, target, power, technique);
            case KAKASHI -> castKakashi(level, caster, target, power, technique);
            case MINATO -> castMinato(level, caster, target, power, technique);
            case TSUNADE -> castTsunade(level, caster, target, power, technique);
            case JIRAIYA -> castJiraiya(level, caster, target, power, technique);
            case HINATA -> castHinata(level, caster, target, power, technique);
            default -> { }
        }
    }

    public static void emitCastingAura(NarutoNpcEntity caster) {
        if (!(caster.level() instanceof ServerLevel level) || caster.tickCount % 3 != 0 || !handles(caster.getVariant())) {
            return;
        }
        int technique = Math.floorMod(caster.getCastingTechniqueCycle(), 3);
        Vec3 look = horizontal(caster.getLookAngle());
        Vec3 right = new Vec3(-look.z, 0.0D, look.x);
        Vec3 hand = caster.position().add(0.0D, 1.18D, 0.0D).add(look.scale(0.42D)).add(right.scale(0.38D));
        Vec3 leftHand = hand.subtract(right.scale(0.76D));

        switch (caster.getVariant()) {
            case NARUTO -> {
                if (technique == 0) burst(level, caster.position().add(0, 0.9D, 0), ParticleTypes.CLOUD, 5, 0.45D);
                else chakraOrb(level, hand, technique == 2 ? 0.72D : 0.42D, technique == 2 ? CHAKRA_WHITE : CHAKRA_BLUE);
            }
            case SASUKE -> {
                if (technique == 0) burst(level, hand, ParticleTypes.ELECTRIC_SPARK, 3, 0.16D);
                else if (technique == 1) burst(level, caster.getEyePosition().add(look.scale(0.45D)), ParticleTypes.FLAME, 4, 0.16D);
                else burst(level, caster.position().add(0, 1.05D, 0), SUSANOO_PURPLE, 3, 0.3D);
            }
            case SAKURA -> {
                if (technique == 2) healingRings(level, caster.position(), MEDICAL_GREEN);
                else burst(level, hand, technique == 1 ? SAKURA_PINK : ParticleTypes.CRIT, 8, 0.24D);
            }
            case KAKASHI -> {
                if (technique == 0) burst(level, hand, ParticleTypes.ELECTRIC_SPARK, 10, 0.25D);
                else if (technique == 1) burst(level, caster.position().add(0, 0.2D, 0), ParticleTypes.POOF, 5, 0.35D);
                else vortex(level, caster.getEyePosition().add(look.scale(1.6D)), 1.1D, 18);
            }
            case MINATO -> {
                burst(level, caster.position().add(0, 1.0D, 0), RAIJIN_GOLD, 9, 0.45D);
                if (technique == 1) chakraOrb(level, hand, 0.44D, CHAKRA_BLUE);
            }
            case TSUNADE -> {
                if (technique == 2) healingRings(level, caster.position(), CHAKRA_BLUE);
                else burst(level, hand, ParticleTypes.CRIT, 9, 0.25D);
            }
            case JIRAIYA -> {
                if (technique == 0) burst(level, caster.getEyePosition().add(look.scale(0.5D)), ParticleTypes.FLAME, 8, 0.24D);
                else if (technique == 1) chakraOrb(level, hand.add(leftHand).scale(0.5D), 0.78D, CHAKRA_BLUE);
                else burst(level, caster.position().add(0, 1.55D, 0), ParticleTypes.WHITE_ASH, 8, 0.4D);
            }
            case HINATA -> {
                if (technique == 1) {
                    chakraLion(level, hand);
                    chakraLion(level, leftHand);
                } else {
                    burst(level, hand, ModParticles.BLUE_TENKETSU_DOT.get(), 7, 0.2D);
                    burst(level, leftHand, ModParticles.BLUE_TENKETSU_DOT.get(), 7, 0.2D);
                }
            }
            default -> { }
        }
    }

    public static void tick(ServerLevel level) {
        List<ActiveTechnique> effects = ACTIVE.get(level.dimension());
        if (effects == null) {
            return;
        }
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

    public static void clear(ServerLevel level) {
        ACTIVE.remove(level.dimension());
    }

    static void beginCastingVisual(NarutoNpcEntity caster) {
        // Generated per-technique 3D profiles replace the old NPC-only
        // camera-facing hand and aura sprites. Player signature visuals are
        // separate and remain untouched.
    }

    static void startRasenshurikenZone(ServerLevel level, NarutoNpcEntity caster, Vec3 center, float pulseDamage) {
        schedule(level, new RasenshurikenZone(caster.getUUID(), center, pulseDamage));
    }

    private static void castNaruto(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            spawnShadowClones(level, caster, target, power * 0.38F);
        } else if (technique == 1) {
            teleportToward(caster, target, 1.3D);
            chakraOrb(level, caster.position().add(0, 1.05D, 0), 0.55D, CHAKRA_BLUE);
            damage(level, caster, target, power * 1.45F);
            pushFrom(caster.position(), target, 2.1D, 0.65D);
            spiralBurst(level, target.position().add(0, 1.0D, 0), CHAKRA_BLUE, 3.2D, 76);
            level.playSound(null, target.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.2F, 1.35F);
        } else {
            launch(level, caster, target, "rasenshuriken", 1.08D, power * 1.22F, 0.7D);
        }
    }

    private static void castSasuke(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            Vec3 old = caster.position();
            teleportToward(caster, target, 1.15D);
            particleLine(level, old.add(0, 1.0D, 0), caster.position().add(0, 1.0D, 0), ParticleTypes.ELECTRIC_SPARK, 34);
            damage(level, caster, target, power * 1.55F);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 55, 3));
            burst(level, target.position().add(0, 1, 0), ParticleTypes.ELECTRIC_SPARK, 48, 0.75D);
            level.playSound(null, target.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 1.0F, 1.35F);
        } else if (technique == 1) {
            launch(level, caster, target, "great_fireball", 0.76D, power * 1.3F, 0.7D);
        } else {
            susanooRibcage(level, caster.position());
            launch(level, caster, target, "susanoo_arrow", 1.75D, power * 1.65F, 1.1D);
        }
    }

    private static void castSakura(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            teleportToward(caster, target, 2.0D);
            groundImpact(level, caster, caster.position(), 5.5D, power * 1.35F, SAKURA_PINK);
        } else if (technique == 1) {
            teleportToward(caster, target, 1.1D);
            damage(level, caster, target, power * 1.55F);
            pushFrom(caster.position(), target, 2.4D, 1.05D);
            burst(level, target.position().add(0, 1, 0), ParticleTypes.CHERRY_LEAVES, 70, 1.1D);
            burst(level, target.position().add(0, 1, 0), SAKURA_PINK, 35, 0.85D);
        } else {
            caster.heal(caster.getMaxHealth() * 0.22F);
            caster.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 4));
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 1));
            healingRings(level, caster.position(), MEDICAL_GREEN);
        }
    }

    private static void castKakashi(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            Vec3 old = caster.position();
            teleportToward(caster, target, 1.05D);
            particleLine(level, old.add(0, 1, 0), caster.position().add(0, 1, 0), CHAKRA_WHITE, 32);
            particleLine(level, old.add(0, 1, 0), target.position().add(0, 1, 0), ParticleTypes.ELECTRIC_SPARK, 38);
            damage(level, caster, target, power * 1.62F);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 70, 2));
        } else if (technique == 1) {
            createEarthWall(level, caster, target);
        } else {
            schedule(level, new KamuiCollapse(caster.getUUID(), target.getUUID(), power * 1.7F));
            level.playSound(null, target.blockPosition(), SoundEvents.PORTAL_TRAVEL, SoundSource.HOSTILE, 1.0F, 0.65F);
        }
    }

    private static void castMinato(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            Vec3 old = caster.position();
            teleportBehind(caster, target, 1.6D);
            raijinTrail(level, old, caster.position());
            damage(level, caster, target, power * 1.05F);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 2));
        } else if (technique == 1) {
            Vec3 old = caster.position();
            teleportBehind(caster, target, 1.2D);
            raijinTrail(level, old, caster.position());
            damage(level, caster, target, power * 1.55F);
            pushFrom(caster.position(), target, 2.0D, 0.65D);
            spiralBurst(level, target.position().add(0, 1, 0), CHAKRA_BLUE, 3.0D, 72);
        } else {
            schedule(level, new FlyingRaijinCombo(caster.getUUID(), target.getUUID(), power));
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 45, 4));
        }
    }

    private static void castTsunade(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            teleportToward(caster, target, 2.2D);
            caster.setDeltaMovement(0.0D, 0.75D, 0.0D);
            groundImpact(level, caster, caster.position(), 8.0D, power * 1.55F, CHAKRA_BLUE);
        } else if (technique == 1) {
            teleportToward(caster, target, 1.05D);
            damage(level, caster, target, power * 1.72F);
            pushFrom(caster.position(), target, 3.1D, 1.0D);
            burst(level, target.position().add(0, 1, 0), ParticleTypes.EXPLOSION, 5, 0.75D);
            burst(level, target.position().add(0, 0.4D, 0), ParticleTypes.POOF, 80, 1.0D);
        } else {
            caster.heal(caster.getMaxHealth() * 0.3F);
            caster.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 240, 5));
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 2));
            healingRings(level, caster.position(), CHAKRA_BLUE);
        }
    }

    private static void castJiraiya(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            launch(level, caster, target, "toad_flame", 0.72D, power * 1.22F, 0.8D);
        } else if (technique == 1) {
            teleportToward(caster, target, 1.65D);
            damage(level, caster, target, power * 1.62F);
            areaDamage(level, caster, target.position(), 5.2D, power * 0.62F, 1.75D);
            spiralBurst(level, target.position().add(0, 1, 0), CHAKRA_BLUE, 5.2D, 105);
            level.playSound(null, target.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.4F, 0.85F);
        } else {
            for (int i = 0; i < 9; i++) {
                NinjaTechniqueProjectileEntity needle = launch(level, caster, target, "hair_needle",
                        1.5D + i * 0.025D, power * 0.24F, 0.12D);
                Vec3 spread = new Vec3((i % 3 - 1) * 0.045D, (i / 3 - 1) * 0.035D, (i % 2 == 0 ? 1 : -1) * 0.025D);
                needle.setDeltaMovement(needle.getDeltaMovement().add(spread));
            }
            level.playSound(null, caster.blockPosition(), SoundEvents.ARROW_SHOOT, SoundSource.HOSTILE, 1.15F, 1.45F);
        }
    }

    private static void castHinata(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            teleportToward(caster, target, 1.1D);
            schedule(level, new SixtyFourPalms(caster.getUUID(), target.getUUID(), power));
        } else if (technique == 1) {
            teleportToward(caster, target, 1.05D);
            twinLionBurst(level, caster, target, power);
        } else {
            launch(level, caster, target, "air_palm", 1.35D, power * 1.08F, 2.15D);
        }
    }

    private static void spawnShadowClones(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float damage) {
        for (int i = 0; i < 3; i++) {
            double angle = Math.PI * 2.0D * i / 3.0D;
            Vec3 position = caster.position().add(Math.cos(angle) * 1.65D, 0.0D, Math.sin(angle) * 1.65D);
            NarutoNpcEntity clone = ModEntities.NARUTO_NPC.get().create(level);
            if (clone == null) {
                continue;
            }
            clone.moveTo(position.x, position.y, position.z, caster.getYRot(), 0.0F);
            clone.setVariant(NarutoNpcVariant.NARUTO);
            clone.configureShadowClone(caster, target, damage, 20 * 8);
            if (level.addFreshEntity(clone)) {
                NarutoJutsuFxEntity.spawnSmoke(level, position);
                burst(level, position.add(0, 0.9D, 0), ParticleTypes.CLOUD, 7, 0.34D);
            }
        }
        level.playSound(null, caster.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.HOSTILE, 0.8F, 1.6F);
    }

    private static NinjaTechniqueProjectileEntity launch(ServerLevel level, NarutoNpcEntity caster, LivingEntity target,
                                                          String style, double speed, float damage, double knockback) {
        NinjaTechniqueProjectileEntity projectile = new NinjaTechniqueProjectileEntity(level, caster, target, style, speed, damage, knockback);
        level.addFreshEntity(projectile);
        return projectile;
    }

    private static void twinLionBurst(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        for (int hit = 0; hit < 2; hit++) {
            damage(level, caster, target, power * 0.72F);
            Vec3 side = new Vec3(hit == 0 ? 0.42D : -0.42D, 0.95D, 0.0D);
            chakraLion(level, target.position().add(side));
        }
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 110, 3));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 2));
        if (target instanceof net.minecraft.server.level.ServerPlayer player) {
            PlayerSkillData.consumeChakra(player, 120);
        }
        pushFrom(caster.position(), target, 1.35D, 0.42D);
    }

    private static void createEarthWall(ServerLevel level, NarutoNpcEntity caster, LivingEntity target) {
        Vec3 difference = target.position().subtract(caster.position());
        Direction facing = Direction.getNearest(difference.x, 0.0D, difference.z);
        if (facing.getAxis() == Direction.Axis.Y) {
            facing = Direction.NORTH;
        }
        Direction side = facing.getClockWise();
        BlockPos base = caster.blockPosition().relative(facing, 3);
        Map<BlockPos, BlockState> replaced = new HashMap<>();
        for (int x = -3; x <= 3; x++) {
            for (int y = 0; y < 5; y++) {
                BlockPos position = base.relative(side, x).above(y);
                BlockState state = level.getBlockState(position);
                if (!state.canBeReplaced() || !level.getFluidState(position).isEmpty()) {
                    continue;
                }
                replaced.put(position.immutable(), state);
                level.setBlock(position, Blocks.STONE.defaultBlockState(), 3);
            }
        }
        if (!replaced.isEmpty()) {
            schedule(level, new TemporaryEarthWall(replaced, 20 * 12));
            BlockParticleOption stone = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
            burst(level, Vec3.atCenterOf(base).add(0, 2, 0), stone, 95, 2.4D);
            level.playSound(null, base, SoundEvents.STONE_PLACE, SoundSource.HOSTILE, 1.4F, 0.65F);
        }
    }

    private static void groundImpact(ServerLevel level, NarutoNpcEntity caster, Vec3 center, double radius,
                                     float power, ParticleOptions chakra) {
        areaDamage(level, caster, center, radius, power, 1.75D);
        BlockPos floor = BlockPos.containing(center).below();
        BlockState floorState = level.getBlockState(floor);
        ParticleOptions debris = floorState.isAir()
                ? new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState())
                : new BlockParticleOption(ParticleTypes.BLOCK, floorState);
        ring(level, center.add(0, 0.12D, 0), debris, radius, 90);
        ring(level, center.add(0, 0.18D, 0), chakra, radius * 0.72D, 64);
        burst(level, center.add(0, 0.2D, 0), ParticleTypes.POOF, 120, radius * 0.55D);
        level.playSound(null, floor, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.45F, 0.6F);
    }

    private static void schedule(ServerLevel level, ActiveTechnique technique) {
        List<ActiveTechnique> active = ACTIVE.computeIfAbsent(level.dimension(), ignored -> new ArrayList<>());
        if (active.size() >= MAX_ACTIVE_TECHNIQUES_PER_DIMENSION) active.remove(0);
        active.add(technique);
    }

    private static void damage(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float amount) {
        if (validEnemy(caster, target)) {
            target.hurt(level.damageSources().mobAttack(caster), Math.max(1.0F, amount));
        }
    }

    private static void areaDamage(ServerLevel level, NarutoNpcEntity caster, Vec3 center, double radius,
                                   float damage, double push) {
        AABB area = new AABB(center, center).inflate(radius, Math.max(3.0D, radius * 0.55D), radius);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, area, entity -> validEnemy(caster, entity))) {
            double distance = Math.sqrt(living.distanceToSqr(center));
            float scale = (float) Math.max(0.3D, 1.0D - distance / (radius * 1.25D));
            damage(level, caster, living, damage * scale);
            pushFrom(center, living, push * scale, 0.45D * scale);
        }
    }

    private static boolean validEnemy(NarutoNpcEntity caster, LivingEntity target) {
        return target != caster && target.isAlive() && !caster.isAlliedTo(target);
    }

    private static void pushFrom(Vec3 center, LivingEntity target, double horizontal, double vertical) {
        Vec3 away = target.position().subtract(center);
        if (away.lengthSqr() < 0.01D) {
            away = new Vec3(1, 0, 0);
        }
        away = away.normalize();
        target.setDeltaMovement(away.x * horizontal, vertical, away.z * horizontal);
        target.hasImpulse = true;
    }

    private static void teleportToward(NarutoNpcEntity caster, LivingEntity target, double stopDistance) {
        Vec3 direction = target.position().subtract(caster.position());
        if (direction.lengthSqr() < 0.01D) {
            return;
        }
        Vec3 destination = target.position().subtract(direction.normalize().scale(stopDistance));
        caster.teleportTo(destination.x, target.getY(), destination.z);
    }

    private static void teleportBehind(NarutoNpcEntity caster, LivingEntity target, double distance) {
        Vec3 look = horizontal(target.getLookAngle());
        Vec3 destination = target.position().subtract(look.scale(distance));
        caster.teleportTo(destination.x, target.getY(), destination.z);
    }

    private static Vec3 horizontal(Vec3 vector) {
        Vec3 horizontal = new Vec3(vector.x, 0.0D, vector.z);
        return horizontal.lengthSqr() < 0.001D ? new Vec3(0, 0, 1) : horizontal.normalize();
    }

    private static void chakraOrb(ServerLevel level, Vec3 center, double radius, ParticleOptions particle) {
        sphere(level, center, particle, radius, 28);
        burst(level, center, ModParticles.CHAKRA_SPARK.get(), 7, radius * 0.35D);
    }

    private static void chakraLion(ServerLevel level, Vec3 center) {
        sphere(level, center, ModParticles.BLUE_TENKETSU_DOT.get(), 0.48D, 24);
        Vec3 muzzle = center.add(0, 0.0D, 0.38D);
        burst(level, muzzle, CHAKRA_BLUE, 8, 0.16D);
    }

    private static void healingRings(ServerLevel level, Vec3 center, ParticleOptions particle) {
        ring(level, center.add(0, 0.35D, 0), particle, 1.15D, 34);
        ring(level, center.add(0, 1.15D, 0), particle, 0.82D, 28);
        ring(level, center.add(0, 1.85D, 0), particle, 0.5D, 22);
        burst(level, center.add(0, 1.1D, 0), ParticleTypes.HAPPY_VILLAGER, 24, 0.7D);
    }

    private static void susanooRibcage(ServerLevel level, Vec3 center) {
        for (int rib = 0; rib < 4; rib++) {
            ring(level, center.add(0, 0.45D + rib * 0.42D, 0), SUSANOO_PURPLE, 1.25D - rib * 0.08D, 24);
        }
        for (int side = -1; side <= 1; side += 2) {
            particleLine(level, center.add(side * 1.05D, 0.2D, 0), center.add(side * 0.72D, 2.25D, 0), SUSANOO_PURPLE, 14);
        }
    }

    private static void vortex(ServerLevel level, Vec3 center, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double angle = i * 0.75D;
            double scale = radius * (1.0D - i / (double) points * 0.78D);
            Vec3 point = center.add(Math.cos(angle) * scale, (i / (double) points - 0.5D) * radius, Math.sin(angle) * scale);
            level.sendParticles(ModParticles.SPACE_RIFT_PARTICLE.get(), point.x, point.y, point.z, 2, 0.04D, 0.04D, 0.04D, 0.0D);
        }
    }

    private static void raijinTrail(ServerLevel level, Vec3 start, Vec3 end) {
        particleLine(level, start.add(0, 1, 0), end.add(0, 1, 0), RAIJIN_GOLD, 36);
        burst(level, start.add(0, 1, 0), ParticleTypes.FIREWORK, 24, 0.55D);
        burst(level, end.add(0, 1, 0), RAIJIN_GOLD, 34, 0.65D);
        level.playSound(null, BlockPos.containing(end), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.9F, 1.55F);
    }

    private static void twinImpact(ServerLevel level, Vec3 center) {
        sphere(level, center, ModParticles.BLUE_TENKETSU_DOT.get(), 1.25D, 42);
        burst(level, center, ModParticles.IMPACT_RING.get(), 28, 0.65D);
    }

    private static void spiralBurst(ServerLevel level, Vec3 center, ParticleOptions particle, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double progress = i / (double) points;
            double angle = progress * Math.PI * 8.0D;
            double currentRadius = radius * progress;
            Vec3 point = center.add(Math.cos(angle) * currentRadius, (0.5D - progress) * 0.8D,
                    Math.sin(angle) * currentRadius);
            level.sendParticles(particle, point.x, point.y, point.z, 2, 0.05D, 0.05D, 0.05D, 0.01D);
        }
    }

    private static void particleLine(ServerLevel level, Vec3 start, Vec3 end, ParticleOptions particle, int points) {
        Vec3 delta = end.subtract(start);
        for (int i = 0; i <= points; i++) {
            Vec3 point = start.add(delta.scale(i / (double) points));
            level.sendParticles(particle, point.x, point.y, point.z, 2, 0.045D, 0.045D, 0.045D, 0.005D);
        }
    }

    private static void ring(ServerLevel level, Vec3 center, ParticleOptions particle, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0D * i / points;
            level.sendParticles(particle, center.x + Math.cos(angle) * radius, center.y,
                    center.z + Math.sin(angle) * radius, 1, 0.03D, 0.03D, 0.03D, 0.0D);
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
        level.sendParticles(particle, center.x, center.y, center.z, count, spread, spread, spread, 0.08D);
    }

    private static DustParticleOptions dust(float red, float green, float blue, float size) {
        return new DustParticleOptions(new Vector3f(red, green, blue), size);
    }

    private interface ActiveTechnique {
        boolean tick(ServerLevel level);
    }

    private static final class RasenshurikenZone implements ActiveTechnique {
        private final UUID casterUuid;
        private final Vec3 center;
        private final float pulseDamage;
        private int life = 52;

        private RasenshurikenZone(UUID casterUuid, Vec3 center, float pulseDamage) {
            this.casterUuid = casterUuid;
            this.center = center;
            this.pulseDamage = pulseDamage;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity entity = level.getEntity(casterUuid);
            if (!(entity instanceof NarutoNpcEntity caster) || !caster.isAlive() || life-- <= 0) {
                burst(level, center.add(0, 0.8D, 0), ParticleTypes.CLOUD, 90, 3.2D);
                return false;
            }
            if (life % 4 == 0) {
                double radius = 4.5D + Math.sin(life * 0.35D) * 0.7D;
                ring(level, center.add(0, 0.65D, 0), CHAKRA_WHITE, radius, 24);
                ring(level, center.add(0, 1.15D, 0), CHAKRA_BLUE, radius * 0.78D, 18);
                burst(level, center.add(0, 0.9D, 0), ParticleTypes.CLOUD, 7, 2.2D);
            }
            if (life % 5 == 0) {
                AABB area = new AABB(center, center).inflate(6.0D, 4.0D, 6.0D);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                        living -> validEnemy(caster, living))) {
                    damage(level, caster, target, pulseDamage);
                    Vec3 pull = center.subtract(target.position());
                    if (pull.lengthSqr() > 0.05D) {
                        pull = pull.normalize().scale(0.18D);
                        target.setDeltaMovement(target.getDeltaMovement().add(pull.x, 0.05D, pull.z));
                    }
                }
            }
            return true;
        }
    }

    private static final class KamuiCollapse implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float damage;
        private int life = 30;

        private KamuiCollapse(UUID casterUuid, UUID targetUuid, float damage) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.damage = damage;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive()) {
                return false;
            }
            Vec3 center = target.position().add(0, target.getBbHeight() * 0.5D, 0);
            if (life % 2 == 0) {
                vortex(level, center, 2.8D * life / 30.0D + 0.35D, 26);
            }
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 6, 8, false, false));
            if (--life > 0) {
                return true;
            }
            damage(level, caster, target, damage);
            areaDamage(level, caster, center, 3.4D, damage * 0.32F, 0.45D);
            burst(level, center, ModParticles.SPACE_RIFT_PARTICLE.get(), 95, 1.6D);
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 45, 0));
            return false;
        }
    }

    private static final class FlyingRaijinCombo implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private int step;
        private int delay;

        private FlyingRaijinCombo(UUID casterUuid, UUID targetUuid, float power) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            if (delay-- > 0) {
                return true;
            }
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive()) {
                return false;
            }
            Vec3 old = caster.position();
            double angle = step * Math.PI * 0.72D;
            Vec3 destination = target.position().add(Math.cos(angle) * 1.45D, 0.0D, Math.sin(angle) * 1.45D);
            caster.teleportTo(destination.x, target.getY(), destination.z);
            raijinTrail(level, old, destination);
            damage(level, caster, target, power * 0.32F);
            burst(level, target.position().add(0, 1, 0), ParticleTypes.CRIT, 14, 0.45D);
            step++;
            delay = 3;
            if (step < 6) {
                return true;
            }
            areaDamage(level, caster, target.position(), 4.6D, power * 0.72F, 2.0D);
            spiralBurst(level, target.position().add(0, 1, 0), RAIJIN_GOLD, 4.6D, 92);
            burst(level, target.position().add(0, 1, 0), CHAKRA_BLUE, 55, 1.2D);
            return false;
        }
    }

    private static final class SixtyFourPalms implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private int strikes;

        private SixtyFourPalms(UUID casterUuid, UUID targetUuid, float power) {
            this.casterUuid = casterUuid;
            this.targetUuid = targetUuid;
            this.power = power;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive() || caster.distanceToSqr(target) > 30.0D) {
                return false;
            }
            if (strikes % 2 == 0) {
                teleportToward(caster, target, 1.05D);
            }
            damage(level, caster, target, power * 0.085F);
            for (int point = 0; point < 4; point++) {
                Vec3 hit = target.position().add((caster.getRandom().nextDouble() - 0.5D) * 0.7D,
                        0.35D + caster.getRandom().nextDouble() * 1.25D,
                        (caster.getRandom().nextDouble() - 0.5D) * 0.7D);
                burst(level, hit, ModParticles.BLUE_TENKETSU_DOT.get(), 3, 0.08D);
            }
            if (target instanceof net.minecraft.server.level.ServerPlayer player) {
                PlayerSkillData.consumeChakra(player, 8);
            }
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 8, 7, false, false));
            strikes++;
            if (strikes < 16) {
                return true;
            }
            damage(level, caster, target, power * 0.42F);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 4));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 90, 3));
            twinImpact(level, target.position().add(0, 1, 0));
            pushFrom(caster.position(), target, 1.45D, 0.4D);
            return false;
        }
    }

    private static final class TemporaryEarthWall implements ActiveTechnique {
        private final Map<BlockPos, BlockState> replaced;
        private int life;

        private TemporaryEarthWall(Map<BlockPos, BlockState> replaced, int life) {
            this.replaced = replaced;
            this.life = life;
        }

        @Override
        public boolean tick(ServerLevel level) {
            if (--life > 0) {
                return true;
            }
            for (Map.Entry<BlockPos, BlockState> entry : replaced.entrySet()) {
                if (level.getBlockState(entry.getKey()).is(Blocks.STONE)) {
                    level.setBlock(entry.getKey(), entry.getValue(), 3);
                }
            }
            return false;
        }
    }
}
