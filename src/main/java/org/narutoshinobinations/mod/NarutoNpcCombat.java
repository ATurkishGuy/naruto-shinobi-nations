package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class NarutoNpcCombat {
    private static final DustParticleOptions SAND = new DustParticleOptions(new Vector3f(0.76F, 0.56F, 0.25F), 1.3F);
    private static final DustParticleOptions SHADOW = new DustParticleOptions(new Vector3f(0.08F, 0.06F, 0.11F), 1.1F);
    private static final DustParticleOptions CHAKRA_BLUE = new DustParticleOptions(new Vector3f(0.1F, 0.55F, 1.0F), 1.2F);
    private static final DustParticleOptions LAVA = new DustParticleOptions(new Vector3f(1.0F, 0.18F, 0.02F), 1.4F);

    private NarutoNpcCombat() {
    }

    public static int windupTicks(NarutoNpcVariant.CombatStyle style) {
        return switch (style) {
            case FLYING_RAIJIN, BODY_FLICKER, EIGHT_GATES, FANG, LARIAT, LIGHTNING_ARMOR -> 7;
            case NONE -> 0;
            case MADARA, WOOD_SAGE, SIX_PATHS, PARTICLE_STYLE -> 18;
            default -> 12;
        };
    }

    public static int windupTicks(NarutoNpcVariant variant, int cycle) {
        if (NarutoNpcFirstWaveCombat.handles(variant)) {
            return NarutoNpcFirstWaveCombat.windupTicks(variant, cycle);
        }
        if (NarutoNpcSecondWaveCombat.handles(variant)) {
            return NarutoNpcSecondWaveCombat.windupTicks(variant, cycle);
        }
        if (NarutoNpcExpansionCombat.handles(variant)) {
            return NarutoNpcExpansionCombat.windupTicks(variant, cycle);
        }
        if (NarutoNpcRemainingCombat.handles(variant)) {
            return NarutoNpcRemainingCombat.windupTicks(variant, cycle);
        }
        if (NarutoNpcCatalogCombat.handles(variant)) {
            return NarutoNpcCatalogCombat.windupTicks(variant, cycle);
        }
        return windupTicks(variant.combatStyle());
    }

    public static int castPose(NarutoNpcVariant.CombatStyle style) {
        return switch (style) {
            case EIGHT_GATES, FANG, LARIAT, LIGHTNING_ARMOR, FLYING_RAIJIN, BODY_FLICKER -> 4;
            case GENTLE_FIST, CHAKRA_SCALPEL, NARUTO, SASUKE -> 2;
            case MEDICAL_POWER, EXPANSION, WOOD_SAGE, SIX_PATHS, MADARA, SAND, PARTICLE_STYLE -> 3;
            default -> 1;
        };
    }

    public static int castPose(NarutoNpcVariant variant, int cycle) {
        if (NarutoNpcFirstWaveCombat.handles(variant)) {
            return NarutoNpcFirstWaveCombat.castPose(variant, cycle);
        }
        if (NarutoNpcSecondWaveCombat.handles(variant)) {
            return NarutoNpcSecondWaveCombat.castPose(variant, cycle);
        }
        if (NarutoNpcExpansionCombat.handles(variant)) {
            return NarutoNpcExpansionCombat.castPose(variant, cycle);
        }
        if (NarutoNpcRemainingCombat.handles(variant)) {
            return NarutoNpcRemainingCombat.castPose(variant, cycle);
        }
        if (NarutoNpcCatalogCombat.handles(variant)) {
            return NarutoNpcCatalogCombat.castPose(variant, cycle);
        }
        return castPose(variant.combatStyle());
    }

    public static int cooldownTicks(NarutoNpcVariant.CombatStyle style) {
        return switch (style) {
            case NONE -> 100;
            case ROGUE, BASIC_FIRE, WEAPON_MASTER -> 48;
            case MADARA, WOOD_SAGE, SIX_PATHS -> 78;
            default -> 58;
        };
    }

    public static int cooldownTicks(NarutoNpcVariant variant, int cycle) {
        if (NarutoNpcFirstWaveCombat.handles(variant)) {
            return NarutoNpcFirstWaveCombat.cooldownTicks(variant, cycle);
        }
        if (NarutoNpcSecondWaveCombat.handles(variant)) {
            return NarutoNpcSecondWaveCombat.cooldownTicks(variant, cycle);
        }
        if (NarutoNpcExpansionCombat.handles(variant)) {
            return NarutoNpcExpansionCombat.cooldownTicks(variant, cycle);
        }
        if (NarutoNpcRemainingCombat.handles(variant)) {
            return NarutoNpcRemainingCombat.cooldownTicks(variant, cycle);
        }
        if (NarutoNpcCatalogCombat.handles(variant)) {
            return NarutoNpcCatalogCombat.cooldownTicks(variant, cycle);
        }
        return cooldownTicks(variant.combatStyle());
    }

    /**
     * Picks one of the NPC's three authored techniques from the current combat
     * situation.  The old implementation always walked 0-1-2 regardless of
     * range, health or enemy count, which made every character predictable and
     * frequently selected a melee animation from thirty blocks away.
     */
    public static int selectTechniqueCycle(NarutoNpcEntity caster, LivingEntity target, int nextCycle) {
        int techniqueCount = 3;
        int sequenceBase = Math.floorDiv(Math.max(0, nextCycle), techniqueCount) * techniqueCount;
        double distance = Math.sqrt(caster.distanceToSqr(target));
        float healthRatio = caster.getHealth() / Math.max(1.0F, caster.getMaxHealth());
        float targetHealthRatio = target.getHealth() / Math.max(1.0F, target.getMaxHealth());
        int nearbyEnemies = 1;
        if (caster.level() instanceof ServerLevel level) {
            nearbyEnemies = Math.max(1, level.getEntitiesOfClass(LivingEntity.class,
                    caster.getBoundingBox().inflate(7.0D), entity -> entity != caster && entity.isAlive()
                            && (entity == target || caster.canAttack(entity))).size());
        }

        int previous = Math.floorMod(nextCycle - 1, techniqueCount);
        int chosen = Math.floorMod(nextCycle, techniqueCount);
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int candidate = 0; candidate < techniqueCount; candidate++) {
            NpcJutsuVisualCatalog.Profile profile = NpcJutsuVisualCatalog.profile(
                    NpcJutsuVisualCatalog.effect(caster.getVariant(), candidate));
            double score = switch (profile.shape()) {
                case COMBO -> 15.0D - distance * 2.25D + (healthRatio < 0.35F ? 2.0D : 0.0D);
                case TELEPORT -> 5.0D + Math.min(12.0D, distance * 0.85D)
                        + (!caster.hasLineOfSight(target) ? 9.0D : 0.0D);
                case PROJECTILE -> 5.0D + Math.min(13.0D, distance * 0.65D)
                        - (distance < 2.5D ? 7.0D : 0.0D);
                case BEAM -> 4.0D + Math.min(12.0D, distance * 0.55D)
                        + (nearbyEnemies >= 2 ? 2.0D : 0.0D);
                case AREA -> 4.0D + nearbyEnemies * 3.4D
                        + (distance < 8.0D ? 3.0D : -2.0D);
                case TRAP -> 5.0D + nearbyEnemies * 2.2D
                        + (target.onGround() && distance < 10.0D ? 5.0D : -2.0D);
                case STATUS -> 7.0D + targetHealthRatio * 5.0D
                        + (distance >= 2.0D && distance <= 14.0D ? 4.0D : 0.0D);
                case BARRIER -> 4.0D + (1.0D - healthRatio) * 20.0D + nearbyEnemies * 1.7D;
                case FORM -> 3.0D + (1.0D - healthRatio) * 23.0D
                        + (caster.getVariant().unique() ? 2.5D : 0.0D);
                case SUMMON -> 6.0D + nearbyEnemies * 2.8D
                        + (distance > 5.0D ? 3.0D : 0.0D);
            };
            // Avoid visually repeating the same technique unless its tactical
            // score is clearly dominant.  A stable micro-jitter prevents large
            // groups of identical rank NPCs from casting on the same tick.
            if (candidate == previous) score -= 2.75D;
            int stableNoise = Math.floorMod(caster.getId() * 31 + caster.tickCount * 7
                    + caster.getVariant().ordinal() * 13 + candidate * 17, 19);
            score += stableNoise * 0.035D;
            if (score > bestScore) {
                bestScore = score;
                chosen = candidate;
            }
        }
        return sequenceBase + chosen;
    }

    /** One short, shape-specific audio cue makes an incoming cast readable in a crowded fight. */
    public static void playCastTelegraph(NarutoNpcEntity caster, int cycle) {
        if (!(caster.level() instanceof ServerLevel level)) return;
        NpcJutsuVisualCatalog.Profile profile = NpcJutsuVisualCatalog.profile(
                NpcJutsuVisualCatalog.effect(caster.getVariant(), cycle));
        var sound = switch (profile.shape()) {
            case COMBO -> SoundEvents.PLAYER_ATTACK_SWEEP;
            case TELEPORT -> SoundEvents.ENDERMAN_TELEPORT;
            case PROJECTILE -> SoundEvents.TRIDENT_THROW;
            case BEAM -> SoundEvents.BEACON_POWER_SELECT;
            case AREA -> SoundEvents.EVOKER_PREPARE_SUMMON;
            case TRAP -> SoundEvents.CHAIN_PLACE;
            case STATUS -> SoundEvents.ILLUSIONER_PREPARE_MIRROR;
            case BARRIER -> SoundEvents.IRON_GOLEM_REPAIR;
            case FORM -> SoundEvents.BEACON_ACTIVATE;
            case SUMMON -> SoundEvents.EVOKER_PREPARE_WOLOLO;
        };
        float pitch = 0.88F + Math.floorMod(caster.getVariant().ordinal() * 7 + cycle * 11, 19) * 0.012F;
        level.playSound(null, caster.blockPosition(), sound, SoundSource.HOSTILE, 0.72F, pitch);
    }

    public static void cast(NarutoNpcEntity caster, LivingEntity target, int cycle) {
        if (NpcMoveSetRegistry.get(caster.getVariant()) != null) return;
        if (!(caster.level() instanceof ServerLevel level) || !target.isAlive()) return;
        Senjutsu.jutsuUsed(caster);
        // Every current NPC technique owns a deterministic, fully volumetric
        // visual profile. Gameplay remains in the existing combat handlers;
        // this call replaces their former shared billboard presentation.
        NpcJutsuVisualCatalog.spawn(level, caster, target, cycle);
        if (NarutoNpcFirstWaveCombat.handles(caster.getVariant())) {
            NarutoNpcFirstWaveCombat.cast(caster, target, cycle);
            return;
        }
        if (NarutoNpcSecondWaveCombat.handles(caster.getVariant())) {
            NarutoNpcSecondWaveCombat.cast(caster, target, cycle);
            return;
        }
        if (NarutoNpcExpansionCombat.handles(caster.getVariant())) {
            NarutoNpcExpansionCombat.cast(caster, target, cycle);
            return;
        }
        if (NarutoNpcRemainingCombat.handles(caster.getVariant())) {
            NarutoNpcRemainingCombat.cast(caster, target, cycle);
            return;
        }
        if (NarutoNpcCatalogCombat.handles(caster.getVariant())) {
            NarutoNpcCatalogCombat.cast(caster, target, cycle);
            return;
        }
        float power = (float) caster.getVariant().attackDamage();

        switch (caster.getVariant().combatStyle()) {
            case NONE -> { }
            case ROGUE -> projectile(level, caster, target, cycle % 3 == 0 ? "fire" : "chakra", 1.25D, power * 0.72F, 0.35D);
            case BASIC_FIRE -> projectile(level, caster, target, "fire", 1.05D, power * 0.9F, 0.4D);
            case WEAPON_MASTER -> weaponBarrage(level, caster, target, power);
            case NARUTO -> {
                if (cycle % 3 == 0) rasengan(level, caster, target, power * 1.35F);
                else if (cycle % 3 == 1) projectile(level, caster, target, "wind", 1.15D, power * 1.15F, 1.1D);
                else cloneBarrage(level, caster, target, power);
            }
            case SASUKE -> {
                if (cycle % 3 == 0) lightningBlade(level, caster, target, power * 1.35F);
                else if (cycle % 3 == 1) projectile(level, caster, target, "fire", 1.12D, power * 1.1F, 0.55D);
                else genjutsu(level, caster, target, 75);
            }
            case MEDICAL_POWER -> {
                if (caster.getHealth() < caster.getMaxHealth() * 0.58F && cycle % 2 == 0) healingPulse(level, caster);
                else groundSmash(level, caster, target, power * 1.45F, 7.0D);
            }
            case COPY_NINJA -> {
                if (cycle % 3 == 0) lightningBlade(level, caster, target, power * 1.25F);
                else if (cycle % 3 == 1) projectile(level, caster, target, "water", 1.2D, power, 0.75D);
                else projectile(level, caster, target, "fire", 1.08D, power, 0.5D);
            }
            case FLYING_RAIJIN -> {
                teleportBehind(level, caster, target, ParticleTypes.ELECTRIC_SPARK);
                rasengan(level, caster, target, power * 1.45F);
            }
            case TOAD_SAGE -> {
                if (cycle % 2 == 0) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 65, 1));
                    projectile(level, caster, target, "fire", 0.95D, power * 1.3F, 0.8D);
                } else rasengan(level, caster, target, power * 1.25F);
            }
            case GENTLE_FIST -> gentleFist(level, caster, target, power, cycle);
            case EIGHT_GATES -> gateRush(level, caster, target, power);
            case SHADOW -> shadowBind(level, caster, target, power);
            case EXPANSION -> groundSmash(level, caster, target, power * 1.3F, 6.0D);
            case MIND -> mindTransfer(level, caster, target, power);
            case INSECT -> projectile(level, caster, target, "insect", 1.05D, power, 0.2D);
            case FANG -> fangRush(level, caster, target, power);
            case INK -> projectile(level, caster, target, "ink", 1.15D, power, 0.55D);
            case WOOD_SAGE -> {
                if (cycle % 3 == 0) woodForest(level, caster, target, power);
                else if (cycle % 3 == 1) projectile(level, caster, target, "wood", 1.0D, power * 1.35F, 1.0D);
                else healingPulse(level, caster);
            }
            case WATER_TELEPORT -> {
                if (cycle % 2 == 0) teleportBehind(level, caster, target, ParticleTypes.SPLASH);
                projectile(level, caster, target, "water", 1.28D, power * 1.2F, 0.8D);
            }
            case FIVE_NATURES -> fiveNatures(level, caster, target, power, cycle);
            case BODY_FLICKER -> {
                teleportBehind(level, caster, target, ModParticles.SHARINGAN_TRACE.get());
                if (cycle % 3 == 2) genjutsu(level, caster, target, 55);
                else damage(level, caster, target, power * 1.25F);
            }
            case SAND -> sandCoffin(level, caster, target, power, cycle);
            case GREAT_WIND -> {
                projectile(level, caster, target, "wind", 1.15D, power * 1.15F, 1.7D);
                pushFrom(caster.position(), target, 1.65D, 0.4D);
            }
            case HIDDEN_MIST -> hiddenMist(level, caster, target, power);
            case ICE_MIRRORS -> iceMirrors(level, caster, target, power);
            case LAVA_MIST -> {
                if (cycle % 2 == 0) projectile(level, caster, target, "fire", 0.92D, power * 1.2F, 0.45D);
                else {
                    particleLine(level, caster.getEyePosition(), target.getEyePosition(), LAVA, 34);
                    damage(level, caster, target, power);
                    target.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
                }
            }
            case LARIAT, LIGHTNING_ARMOR -> lightningLariat(level, caster, target, power);
            case PARTICLE_STYLE -> particleStyle(level, caster, target, power);
            case SNAKE_SAGE -> snakeAssault(level, caster, target, power);
            case CHAKRA_SCALPEL -> chakraScalpel(level, caster, target, power);
            case MADARA -> madara(level, caster, target, power, cycle);
            case ITACHI -> itachi(level, caster, target, power, cycle);
            case KISAME -> kisame(level, caster, target, power, cycle);
            case EXPLOSIVE_CLAY -> projectile(level, caster, target, "clay", 0.82D, power * 1.25F, 1.1D);
            case PUPPET_POISON -> puppetVolley(level, caster, target, power);
            case RITUAL -> ritual(level, caster, target, power);
            case MASKED_HEARTS -> fiveNatures(level, caster, target, power * 1.15F, cycle);
            case SIX_PATHS -> sixPaths(level, caster, target, power, cycle);
            case PAPER -> paperStorm(level, caster, target, power);
            case KAMUI -> kamui(level, caster, target, power, cycle);
            case ZETSU -> zetsu(level, caster, target, power);
            case CATALOG -> { }
        }
    }

    private static void projectile(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, String style,
                                   double speed, float damage, double knockback) {
        level.addFreshEntity(new NinjaTechniqueProjectileEntity(level, caster, target, style, speed, damage, knockback));
        level.playSound(null, caster.blockPosition(), style.equals("fire") ? SoundEvents.FIRECHARGE_USE : SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.HOSTILE, 1.0F, 0.85F + caster.getRandom().nextFloat() * 0.25F);
    }

    private static void rasengan(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        teleportToward(caster, target, 1.45D);
        particleLine(level, caster.getEyePosition(), target.getEyePosition(), CHAKRA_BLUE, 24);
        damage(level, caster, target, power);
        pushFrom(caster.position(), target, 1.9D, 0.65D);
        burst(level, target.position().add(0, 1, 0), ParticleTypes.CLOUD, 45, 0.85D);
        level.playSound(null, target.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.1F, 1.35F);
    }

    private static void cloneBarrage(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        for (int i = 0; i < 4; i++) {
            double angle = i * Math.PI * 0.5D + caster.getRandom().nextDouble() * 0.25D;
            Vec3 point = target.position().add(Math.cos(angle) * 2.0D, 0.0D, Math.sin(angle) * 2.0D);
            level.sendParticles(ParticleTypes.CLOUD, point.x, point.y + 1.0D, point.z, 18, 0.35D, 0.65D, 0.35D, 0.05D);
        }
        damage(level, caster, target, power * 1.25F);
        target.setDeltaMovement(target.getDeltaMovement().add(0.0D, 0.55D, 0.0D));
    }

    private static void lightningBlade(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        teleportToward(caster, target, 1.3D);
        particleLine(level, caster.getEyePosition(), target.getEyePosition(), ParticleTypes.ELECTRIC_SPARK, 30);
        damage(level, caster, target, power);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 3));
        level.playSound(null, target.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 0.9F, 1.3F);
    }

    private static void healingPulse(ServerLevel level, NarutoNpcEntity caster) {
        caster.heal(Math.max(28.0F, caster.getMaxHealth() * 0.16F));
        caster.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 2));
        burst(level, caster.position().add(0, 1, 0), ParticleTypes.HAPPY_VILLAGER, 55, 1.2D);
    }

    private static void groundSmash(ServerLevel level, NarutoNpcEntity caster, LivingEntity primary, float power, double radius) {
        areaDamage(level, caster, caster.position(), radius, power, 1.45D);
        level.sendParticles(ParticleTypes.POOF, caster.getX(), caster.getY(), caster.getZ(), 125,
                radius * 0.6D, 0.25D, radius * 0.6D, 0.22D);
        level.sendParticles(ParticleTypes.EXPLOSION, caster.getX(), caster.getY(), caster.getZ(), 10,
                radius * 0.35D, 0.2D, radius * 0.35D, 0.02D);
        level.playSound(null, caster.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.5F, 0.65F);
    }

    private static void gentleFist(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int cycle) {
        teleportToward(caster, target, 1.15D);
        int palms = cycle % 3 == 2 ? 8 : 4;
        for (int i = 0; i < palms; i++) {
            Vec3 point = target.position().add((caster.getRandom().nextDouble() - 0.5D) * 0.8D,
                    0.35D + caster.getRandom().nextDouble() * 1.2D, (caster.getRandom().nextDouble() - 0.5D) * 0.8D);
            level.sendParticles(CHAKRA_BLUE, point.x, point.y, point.z, 5, 0.08D, 0.08D, 0.08D, 0.01D);
        }
        damage(level, caster, target, power * (cycle % 3 == 2 ? 1.35F : 0.92F));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 90, cycle % 3 == 2 ? 3 : 1));
        if (target instanceof ServerPlayer player) PlayerSkillData.consumeChakra(player, cycle % 3 == 2 ? 140 : 65);
    }

    private static void gateRush(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 90, 3));
        caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 90, 2));
        for (int i = 0; i < 3; i++) {
            teleportToward(caster, target, 0.9D + i * 0.15D);
            damage(level, caster, target, power * 0.52F);
            burst(level, target.position().add(0, 1, 0), ParticleTypes.SWEEP_ATTACK, 5, 0.35D);
        }
        pushFrom(caster.position(), target, 1.25D, 0.8D);
    }

    private static void shadowBind(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        particleLine(level, caster.position().add(0, 0.08D, 0), target.position().add(0, 0.08D, 0), SHADOW, 42);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 9));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2));
        damage(level, caster, target, power * 0.7F);
    }

    private static void mindTransfer(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        particleLine(level, caster.getEyePosition(), target.getEyePosition(), ParticleTypes.ENCHANT, 30);
        damage(level, caster, target, power * 0.65F);
        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 1));
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 45, 0));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 5));
    }

    private static void fangRush(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        Vec3 direction = target.position().subtract(caster.position()).normalize();
        caster.setDeltaMovement(direction.scale(1.65D).add(0.0D, 0.25D, 0.0D));
        level.sendParticles(ParticleTypes.CLOUD, caster.getX(), caster.getY() + 0.9D, caster.getZ(), 65, 0.8D, 0.8D, 0.8D, 0.18D);
        damage(level, caster, target, power * 1.25F);
        pushFrom(caster.position(), target, 1.5D, 0.45D);
    }

    private static void woodForest(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                target.getBoundingBox().inflate(6.0D), living -> validEnemy(caster, living));
        for (LivingEntity living : targets) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 110, 5));
            damage(level, caster, living, power * 0.82F);
            level.sendParticles(ParticleTypes.COMPOSTER, living.getX(), living.getY() + 0.8D, living.getZ(), 38, 0.7D, 1.1D, 0.7D, 0.08D);
        }
        ring(level, target.position(), ParticleTypes.COMPOSTER, 6.0D, 70);
    }

    private static void fiveNatures(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int cycle) {
        String style = switch (Math.floorMod(cycle, 3)) {
            case 0 -> "fire";
            case 1 -> "water";
            default -> "sand";
        };
        projectile(level, caster, target, style, 1.08D, power, style.equals("wind") ? 1.2D : 0.55D);
    }

    private static void sandCoffin(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int cycle) {
        if (cycle % 2 == 0) projectile(level, caster, target, "sand", 0.95D, power, 0.35D);
        else {
            ring(level, target.position(), SAND, 2.1D, 55);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 105, 10));
            damage(level, caster, target, power * 1.35F);
        }
    }

    private static void hiddenMist(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        level.sendParticles(ParticleTypes.CLOUD, target.getX(), target.getY() + 1, target.getZ(), 120, 5.5D, 2.0D, 5.5D, 0.03D);
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 70, 0));
        if (caster.getRandom().nextBoolean()) projectile(level, caster, target, "water", 1.15D, power, 0.7D);
        else {
            teleportBehind(level, caster, target, ParticleTypes.CLOUD);
            damage(level, caster, target, power * 1.2F);
        }
    }

    private static void iceMirrors(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI * 2.0D * i / 8.0D;
            Vec3 point = target.position().add(Math.cos(angle) * 3.2D, 1.0D, Math.sin(angle) * 3.2D);
            level.sendParticles(ParticleTypes.SNOWFLAKE, point.x, point.y, point.z, 16, 0.25D, 0.9D, 0.25D, 0.03D);
        }
        teleportBehind(level, caster, target, ParticleTypes.SNOWFLAKE);
        projectile(level, caster, target, "ice", 1.5D, power * 1.15F, 0.35D);
    }

    private static void lightningLariat(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 70, 2));
        caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 70, 3));
        teleportToward(caster, target, 1.0D);
        particleLine(level, caster.position().add(0, 1, 0), target.position().add(0, 1, 0), ParticleTypes.ELECTRIC_SPARK, 38);
        damage(level, caster, target, power * 1.45F);
        pushFrom(caster.position(), target, 2.0D, 0.65D);
    }

    private static void particleStyle(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        particleLine(level, caster.getEyePosition(), target.getEyePosition(), ParticleTypes.END_ROD, 40);
        burst(level, target.position().add(0, 1, 0), ParticleTypes.FLASH, 8, 1.0D);
        damage(level, caster, target, power * 1.65F);
        target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 35, 1));
    }

    private static void snakeAssault(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        projectile(level, caster, target, "poison", 1.1D, power, 0.35D);
        caster.heal(10.0F);
        target.addEffect(new MobEffectInstance(MobEffects.POISON, 150, 2));
    }

    private static void chakraScalpel(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        teleportToward(caster, target, 1.1D);
        particleLine(level, caster.getEyePosition(), target.getEyePosition(), ParticleTypes.END_ROD, 22);
        damage(level, caster, target, power * 1.2F);
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 110, 3));
        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 110, 2));
    }

    private static void madara(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int cycle) {
        if (cycle % 3 == 0) {
            projectile(level, caster, target, "fire", 0.88D, power * 1.55F, 1.2D);
            ring(level, caster.position(), ParticleTypes.FLAME, 4.0D, 80);
        } else if (cycle % 3 == 1) {
            areaDamage(level, caster, target.position(), 8.0D, power, 2.0D);
            ring(level, target.position(), ModParticles.SPACE_RIFT_PARTICLE.get(), 8.0D, 90);
        } else genjutsu(level, caster, target, 110);
    }

    private static void itachi(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int cycle) {
        if (cycle % 3 == 0) genjutsu(level, caster, target, 110);
        else if (cycle % 3 == 1) {
            particleLine(level, caster.getEyePosition(), target.getEyePosition(), ModParticles.SHARINGAN_TRACE.get(), 30);
            damage(level, caster, target, power * 1.2F);
            target.setSecondsOnFire(9);
        } else weaponBarrage(level, caster, target, power * 1.1F);
    }

    private static void kisame(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int cycle) {
        projectile(level, caster, target, "water", 1.08D, power * 1.15F, 0.9D);
        if (cycle % 2 == 1) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 90, 3));
            if (target instanceof ServerPlayer player && PlayerSkillData.consumeChakra(player, 90)) caster.heal(24.0F);
            ring(level, target.position(), ParticleTypes.SPLASH, 4.5D, 70);
        }
    }

    private static void puppetVolley(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        for (int i = 0; i < 3; i++) projectile(level, caster, target, "poison", 1.0D + i * 0.08D, power * 0.48F, 0.15D);
    }

    private static void ritual(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        ring(level, caster.position(), SHADOW, 2.5D, 55);
        damage(level, caster, target, power * 1.3F);
        caster.heal(power * 0.75F);
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
    }

    private static void sixPaths(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int cycle) {
        if (cycle % 3 == 0) {
            areaDamage(level, caster, caster.position(), 9.0D, power, 2.25D);
            ring(level, caster.position(), ParticleTypes.EXPLOSION, 8.0D, 72);
        } else if (cycle % 3 == 1) {
            Vec3 pull = caster.position().subtract(target.position()).normalize().scale(1.9D);
            target.setDeltaMovement(pull.x, 0.55D, pull.z);
            projectile(level, caster, target, "chakra", 1.3D, power, 0.4D);
        } else projectile(level, caster, target, "lightning", 1.2D, power * 1.25F, 0.5D);
    }

    private static void paperStorm(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        for (int i = 0; i < 4; i++) projectile(level, caster, target, "paper", 1.0D + i * 0.06D, power * 0.34F, 0.18D);
        level.sendParticles(ParticleTypes.WHITE_ASH, caster.getX(), caster.getY() + 1, caster.getZ(), 70, 1.1D, 1.1D, 1.1D, 0.09D);
    }

    private static void kamui(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int cycle) {
        caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 55, 4));
        teleportBehind(level, caster, target, ParticleTypes.PORTAL);
        damage(level, caster, target, power * 1.25F);
        if (cycle % 2 == 1) target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 45, 0));
    }

    private static void zetsu(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        teleportBehind(level, caster, target, ParticleTypes.COMPOSTER);
        damage(level, caster, target, power);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 85, 4));
        caster.heal(18.0F);
        ring(level, target.position(), ParticleTypes.COMPOSTER, 2.6D, 45);
    }

    private static void genjutsu(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, int duration) {
        particleLine(level, caster.getEyePosition(), target.getEyePosition(), ModParticles.SHARINGAN_TRACE.get(), 28);
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, duration, 0));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 6));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration + 30, 2));
        level.playSound(null, target.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.HOSTILE, 1.0F, 0.72F);
    }

    private static void weaponBarrage(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        for (int i = 0; i < 3; i++) {
            particleLine(level, caster.getEyePosition().add((i - 1) * 0.25D, 0, 0), target.getEyePosition(), ParticleTypes.CRIT, 20);
        }
        damage(level, caster, target, power);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 1));
    }

    private static void damage(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float damage) {
        target.hurt(level.damageSources().mobAttack(caster), Math.max(1.0F, damage));
    }

    private static void areaDamage(ServerLevel level, NarutoNpcEntity caster, Vec3 center, double radius, float damage, double push) {
        AABB box = new AABB(center, center).inflate(radius, Math.max(3.0D, radius * 0.55D), radius);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, box, entity -> validEnemy(caster, entity))) {
            double distance = Math.sqrt(living.distanceToSqr(center));
            float scale = (float) Math.max(0.35D, 1.0D - distance / (radius * 1.35D));
            damage(level, caster, living, damage * scale);
            pushFrom(center, living, push * scale, 0.45D * scale);
        }
    }

    private static boolean validEnemy(NarutoNpcEntity caster, LivingEntity living) {
        return living != caster && living.isAlive() && !caster.isAlliedTo(living);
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

    private static void teleportBehind(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, ParticleOptions particle) {
        Vec3 old = caster.position();
        Vec3 look = target.getLookAngle();
        Vec3 destination = target.position().subtract(new Vec3(look.x, 0, look.z).normalize().scale(1.7D));
        caster.teleportTo(destination.x, target.getY(), destination.z);
        burst(level, old.add(0, 1, 0), particle, 30, 0.65D);
        burst(level, destination.add(0, 1, 0), particle, 30, 0.65D);
    }

    private static void particleLine(ServerLevel level, Vec3 start, Vec3 end, ParticleOptions particle, int points) {
        Vec3 delta = end.subtract(start);
        for (int i = 0; i <= points; i++) {
            Vec3 point = start.add(delta.scale(i / (double) points));
            level.sendParticles(particle, point.x, point.y, point.z, 2, 0.06D, 0.06D, 0.06D, 0.01D);
        }
    }

    private static void ring(ServerLevel level, Vec3 center, ParticleOptions particle, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0D * i / points;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            level.sendParticles(particle, x, center.y + 0.2D, z, 2, 0.12D, 0.18D, 0.12D, 0.015D);
        }
    }

    private static void burst(ServerLevel level, Vec3 center, ParticleOptions particle, int count, double spread) {
        level.sendParticles(particle, center.x, center.y, center.z, count, spread, spread, spread, 0.1D);
    }
}
