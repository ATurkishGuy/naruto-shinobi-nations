package org.narutoshinobinations.mod;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ClanProjectileEntity extends AbstractJutsuProjectileEntity {
    private static final EntityDataAccessor<String> VARIANT =
            SynchedEntityData.defineId(ClanProjectileEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> TARGET_ID =
            SynchedEntityData.defineId(ClanProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ALTERNATE =
            SynchedEntityData.defineId(ClanProjectileEntity.class, EntityDataSerializers.BOOLEAN);
    private float projectileDamage = 6.0F;
    private double projectileKnockback = 0.25D;
    private final Set<UUID> piercedTargets = new HashSet<>();

    public ClanProjectileEntity(EntityType<? extends ClanProjectileEntity> entityType, Level level) {
        super(entityType, level);
    }

    public ClanProjectileEntity(
            Level level,
            LivingEntity owner,
            Vec3 direction,
            String variant,
            double speed,
            float damage,
            double knockback,
            LivingEntity target,
            boolean alternate
    ) {
        super(ModEntities.CLAN_PROJECTILE.get(), level, owner, direction, speed);
        entityData.set(VARIANT, variant);
        entityData.set(TARGET_ID, target == null ? -1 : target.getId());
        entityData.set(ALTERNATE, alternate);
        projectileDamage = damage;
        projectileKnockback = knockback;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(VARIANT, "chakra");
        entityData.define(TARGET_ID, -1);
        entityData.define(ALTERNATE, false);
    }

    public String variant() {
        return entityData.get(VARIANT);
    }

    public boolean alternate() {
        return entityData.get(ALTERNATE);
    }

    /** Drawn as a model riding on it, without a trail or an impact of its own (the nation clans). */
    public static boolean modelled(String variant) {
        return switch (variant) {
            case "steppe_wind_fang", "olive_leaf_1", "olive_leaf_2", "olive_leaf_3", "healing_olive_leaf", "supreme_healing_olive_leaf",
                    "azure_dragon", "mistwood_arrow", "morrigan_poison_arrow", "moroz_needle" -> true;
            default -> false;
        };
    }

    @Override
    protected void beforeMove() {
        if (!"shuriken".equals(variant()) && !"black_receiver".equals(variant())
                && !"azure_dragon".equals(variant())
                && !isHealingLeaf()) {
            return;
        }

        Entity targetEntity = level().getEntity(entityData.get(TARGET_ID));

        if (targetEntity instanceof LivingEntity target && target.isAlive()) {
            Vec3 desired = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D).subtract(position());

            if (desired.lengthSqr() > 0.0001D) {
                Vec3 current = getDeltaMovement().normalize();
                double tracking = switch (variant()) {
                    case "shuriken" -> 0.1D;
                    case "azure_dragon" -> 0.035D;
                    case "healing_olive_leaf" -> 0.22D;
                    case "supreme_healing_olive_leaf" -> 0.30D;
                    default -> 0.06D;
                };
                setDeltaMovement(current.scale(1.0D - tracking).add(desired.normalize().scale(tracking)).normalize()
                        .scale(getDeltaMovement().length()));
            }
        }
    }

    @Override
    protected void afterEntityHit(ServerLevel level, LivingEntity target) {
        if ("great_fireball".equals(variant())) {
            piercedTargets.add(target.getUUID());
        }
        if ("mistwood_arrow".equals(variant())) {
            piercedTargets.add(target.getUUID());
            if (piercedTargets.size() == 1) projectileDamage *= 0.55F;
            target.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON,
                    200, 5, false, true, true));
        }
        if ("hira_crystal".equals(variant())) {   // Hiramekarei's chakra crystals pin whoever they strike
            target.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 50, 9, false, true, true));
            target.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.JUMP, 50, 128, false, false, false));
        }
        if ("morrigan_poison_arrow".equals(variant())) {
            target.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON,
                    160, 3, false, true, true));
        }
        ClanJutsuManager.onProjectileHit(this, target);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        if (isHealingLeaf()) {
            return entity instanceof LivingEntity living
                    && living.isAlive()
                    && !living.isSpectator()
                    && entity.getId() == entityData.get(TARGET_ID);
        }
        LivingEntity owner = getOwnerEntity();
        if ("asena_celestial_orb".equals(variant())
                && entity instanceof AsenaWolfEntity wolf
                && owner != null
                && wolf.isFormOwner(owner.getUUID())) {
            return false;
        }
        if (getOwnerEntity() instanceof net.minecraft.server.level.ServerPlayer serverOwner
                && entity instanceof LivingEntity living
                && HeritageClanJutsuManager.isHeritageProjectile(variant())
                && ((serverOwner.getTeam() != null && serverOwner.getTeam() == living.getTeam())
                || VillageAffiliation.areProtectedAllies(serverOwner.serverLevel(), serverOwner, living))) {
            return false;
        }
        return super.canHitEntity(entity)
                && (!("great_fireball".equals(variant()) || "mistwood_arrow".equals(variant()))
                || !piercedTargets.contains(entity.getUUID()));
    }

    @Override
    protected void hitLivingEntity(ServerLevel level, LivingEntity target) {
        if (!isHealingLeaf()) {
            super.hitLivingEntity(level, target);
            return;
        }
        target.heal(target.getMaxHealth()
                * ("supreme_healing_olive_leaf".equals(variant()) ? 0.05F : 0.02F));
        for (MobEffectInstance effect : List.copyOf(target.getActiveEffects())) {
            if (!effect.getEffect().isBeneficial()) {
                target.removeEffect(effect.getEffect());
            }
        }
        level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.75F, 1.35F);
    }

    @Override
    protected boolean discardAfterEntityHit() {
        return !"great_fireball".equals(variant())
                && !("mistwood_arrow".equals(variant()) && piercedTargets.size() < 2);
    }

    @Override
    protected void onBlockImpact(ServerLevel level) {
        ClanJutsuManager.onProjectileBlockHit(this);

        if ("great_fireball".equals(variant())) {
            level.playSound(null, blockPosition(), SoundEvents.FIRECHARGE_USE,
                    net.minecraft.sounds.SoundSource.PLAYERS, 1.2F, 0.8F);
            return;
        }

        if ("mistwood_arrow".equals(variant()) && getOwnerEntity() instanceof net.minecraft.server.level.ServerPlayer owner) {
            HeritageClanJutsuManager.spawnMistwoodPoisonPool(level, owner, position());
        }

        super.onBlockImpact(level);
    }

    @Override
    protected void emitTrail(ServerLevel level) {
        if ("asena_celestial_orb".equals(variant())) return;
        if ("steppe_wind_fang".equals(variant())) {   // Mete Khan's arrow whistles as it flies
            level.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1.6F, 1.5F + (tickCount & 3) * 0.12F);
            return;
        }
        if (modelled(variant())) return;
        if ("great_fireball".equals(variant())) {
            ClanJutsuManager.igniteGreatFireballTrail(this);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME,
                    getX(), getY(), getZ(), 24, 0.85D, 0.85D, 0.85D, 0.045D);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE,
                    getX(), getY(), getZ(), 7, 0.62D, 0.62D, 0.62D, 0.025D);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.LAVA,
                    getX(), getY(), getZ(), 2, 0.4D, 0.4D, 0.4D, 0.015D);
            return;
        }

        ParticleOptions particle = switch (variant()) {
            case "air_palm" -> ModParticles.BLUE_TENKETSU_DOT.get();
            case "shuriken" -> ModParticles.SHARINGAN_TRACE.get();
            case "black_receiver" -> ModParticles.BLACK_RECEIVER_TRAIL.get();
            case "suppression_seal" -> ModParticles.GOLDEN_SEAL_LINE.get();
            case "chakra_chain" -> ModParticles.CHAKRA_CHAIN_LINK.get();
            case "olive_leaf_1", "olive_leaf_2", "olive_leaf_3" -> ModParticles.OLIVE_TRAIL.get();
            case "healing_olive_leaf", "supreme_healing_olive_leaf" -> ModParticles.OLIVE_LEAF.get();
            case "jade_needle" -> ModParticles.JADE_SPARK.get();
            case "azure_dragon" -> ModParticles.CLAN_LIGHTNING.get();
            case "greywind_needle_1", "greywind_needle_2", "greywind_needle_3", "greywind_needle_4",
                    "mistwood_arrow", "morrigan_poison_arrow" -> ModParticles.MIST_NEEDLE.get();
            case "frozen_river_echo" -> ModParticles.RIMEGLASS_SHARD.get();
            case "moroz_needle" -> ModParticles.FROST_MOTE.get();
            case "hira_crystal" -> ModParticles.RIMEGLASS_SHARD.get();
            case "mirador_ghost" -> ModParticles.PRISM_GLINT.get();
            default -> ModParticles.CHAKRA_SPARK.get();
        };
        level.sendParticles(particle, getX(), getY(), getZ(), 4, 0.12D, 0.12D, 0.12D, 0.02D);
    }

    @Override
    protected void emitImpact(ServerLevel level) {
        if (modelled(variant()) || "asena_celestial_orb".equals(variant())) return;
        level.sendParticles(ModParticles.IMPACT_RING.get(), getX(), getY(), getZ(), 16, 0.45D, 0.45D, 0.45D, 0.08D);
    }

    @Override
    protected int lifeTicks() {
        return switch (variant()) {
            case "azure_dragon" -> 120;
            case "asena_celestial_orb" -> 100;
            case "healing_olive_leaf" -> 120;
            case "supreme_healing_olive_leaf" -> 240;
            case "greywind_needle_1", "greywind_needle_2", "greywind_needle_3", "greywind_needle_4" -> 8;
            case "mistwood_arrow" -> 100;
            case "morrigan_poison_arrow" -> 120;
            case "frozen_river_echo", "mirador_ghost" -> 80;
            case "moroz_needle" -> 14;
            default -> 80;
        };
    }

    @Override
    protected double collisionInflate() {
        return "great_fireball".equals(variant()) ? 2.1D
                : "asena_celestial_orb".equals(variant()) ? 1.1D
                : isHealingLeaf() ? 0.45D : super.collisionInflate();
    }

    @Override
    protected float damage() {
        return projectileDamage;
    }

    @Override
    protected double knockback() {
        return projectileKnockback;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent impactSound() {
        return SoundEvents.PLAYER_ATTACK_SWEEP;
    }

    private boolean isHealingLeaf() {
        return "healing_olive_leaf".equals(variant())
                || "supreme_healing_olive_leaf".equals(variant());
    }
}
