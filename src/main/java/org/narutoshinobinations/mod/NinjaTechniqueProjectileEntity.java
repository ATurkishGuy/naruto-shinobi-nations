package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Lightweight moving jutsu used by NPCs. Its visible body is an animated particle trail. */
public final class NinjaTechniqueProjectileEntity extends AbstractJutsuProjectileEntity {
    private static final DustParticleOptions WHITE_BLUE = new DustParticleOptions(new Vector3f(0.72F, 0.92F, 1.0F), 1.3F);
    private static final DustParticleOptions SUSANOO_PURPLE = new DustParticleOptions(new Vector3f(0.55F, 0.12F, 0.95F), 1.5F);
    private static final DustParticleOptions AIR_BLUE = new DustParticleOptions(new Vector3f(0.25F, 0.78F, 1.0F), 1.25F);
    private static final DustParticleOptions STEEL = new DustParticleOptions(new Vector3f(0.48F, 0.52F, 0.58F), 0.95F);
    private static final DustParticleOptions BLACK_LIGHTNING = new DustParticleOptions(new Vector3f(0.025F, 0.035F, 0.065F), 1.35F);
    private static final DustParticleOptions RED_CHAKRA = new DustParticleOptions(new Vector3f(0.95F, 0.035F, 0.06F), 1.3F);
    private static final DustParticleOptions BLUE_FIRE = new DustParticleOptions(new Vector3f(0.06F, 0.38F, 1.0F), 1.35F);
    private static final DustParticleOptions RUBBER = new DustParticleOptions(new Vector3f(0.22F, 0.17F, 0.12F), 1.2F);
    private static final DustParticleOptions LAVA = new DustParticleOptions(new Vector3f(0.95F, 0.10F, 0.01F), 1.35F);
    private static final EntityDataAccessor<String> STYLE = SynchedEntityData.defineId(
            NinjaTechniqueProjectileEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> TARGET_ID = SynchedEntityData.defineId(
            NinjaTechniqueProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> VISUAL_EFFECT = SynchedEntityData.defineId(
            NinjaTechniqueProjectileEntity.class, EntityDataSerializers.INT);
    private Vec3 clayLerpTarget;
    private float techniqueDamage = 8.0F;
    private double techniqueKnockback = 0.35D;

    public NinjaTechniqueProjectileEntity(EntityType<? extends NinjaTechniqueProjectileEntity> type, Level level) {
        super(type, level);
    }

    public NinjaTechniqueProjectileEntity(Level level, LivingEntity owner, LivingEntity target, String style,
                                           double speed, float damage, double knockback) {
        super(ModEntities.NINJA_TECHNIQUE.get(), level, owner,
                target.getEyePosition().subtract(owner.getEyePosition()), speed);
        entityData.set(STYLE, style);
        entityData.set(TARGET_ID, target.getId());
        if (owner instanceof NarutoNpcEntity npc) {
            entityData.set(VISUAL_EFFECT,
                    NpcJutsuVisualCatalog.effect(npc.getVariant(), npc.getVisualTechniqueCycle()));
        }
        techniqueDamage = damage;
        techniqueKnockback = knockback;
    }

    private NinjaTechniqueProjectileEntity(Level level, LivingEntity owner, Vec3 direction, String style, double speed, float damage, double knockback) {
        super(ModEntities.NINJA_TECHNIQUE.get(), level, owner, direction, speed);
        entityData.set(STYLE, style);
        techniqueDamage = damage;
        techniqueKnockback = knockback;
    }

    /** Thrown along a direction, at no one in particular (a clay piece sent where its maker looks). */
    public static NinjaTechniqueProjectileEntity aimed(Level level, LivingEntity owner, Vec3 direction, String style, double speed, float damage, double knockback) {
        return new NinjaTechniqueProjectileEntity(level, owner, direction, style, speed, damage, knockback);
    }

    /** Deidara's clay pieces ("flow_<piece>"): drawn as 3D models (JutsuModelEntity) riding on them, no particles. */
    public boolean flowPicture() {
        return style().startsWith("flow_");
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        if (flowPicture()) {
            clayLerpTarget = new Vec3(x, y, z);
        } else {
            super.lerpTo(x, y, z, yaw, pitch, steps, teleport);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && clayLerpTarget != null) {
            setPos(clayLerpTarget);
            clayLerpTarget = null;
        }
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(STYLE, "chakra");
        entityData.define(TARGET_ID, -1);
        entityData.define(VISUAL_EFFECT, -1);
    }

    public String style() {
        return entityData.get(STYLE);
    }

    public int visualEffect() { return entityData.get(VISUAL_EFFECT); }

    public int targetEntityId() { return entityData.get(TARGET_ID); }

    public void setVisualEffect(int effect) { entityData.set(VISUAL_EFFECT, effect); }

    @Override
    protected boolean canHitEntity(Entity entity) {
        if (!super.canHitEntity(entity)) return false;
        LivingEntity owner = getOwnerEntity();
        return !(owner instanceof NarutoNpcEntity ninja) || !ninja.isAlliedTo(entity);
    }

    @Override
    protected void beforeMove() {
        if (!(style().equals("lightning") || style().equals("black_lightning")
                || style().equals("laser_circus") || style().equals("blue_fire")
                || style().equals("insect") || style().equals("paper")
                || style().equals("hair_needle") || style().equals("flow_clay_bird")
                || style().equals("flow_clay_dragon") || style().equals("flow_clay_clone"))) return;
        Entity target = level().getEntity(entityData.get(TARGET_ID));
        if (!(target instanceof LivingEntity living) || !living.isAlive()) return;
        Vec3 desired = living.getEyePosition().subtract(position());
        if (desired.lengthSqr() < 0.001D) return;
        Vec3 current = getDeltaMovement();
        double speed = current.length();
        setDeltaMovement(current.normalize().scale(0.82D).add(desired.normalize().scale(0.18D)).normalize().scale(speed));
    }

    @Override
    protected void emitTrail(ServerLevel level) {
        if (flowPicture()) return;
        ParticleOptions main = switch (style()) {
            case "fire", "great_fireball", "toad_flame" -> ParticleTypes.FLAME;
            case "water", "water_gun" -> ParticleTypes.SPLASH;
            case "lightning", "laser_circus" -> ParticleTypes.ELECTRIC_SPARK;
            case "black_lightning" -> BLACK_LIGHTNING;
            case "red_chakra" -> RED_CHAKRA;
            case "blue_fire" -> BLUE_FIRE;
            case "rubber" -> RUBBER;
            case "lava" -> LAVA;
            case "fire_wave" -> ParticleTypes.FLAME;
            case "wind" -> ParticleTypes.CLOUD;
            case "rasenshuriken" -> WHITE_BLUE;
            case "susanoo_arrow" -> SUSANOO_PURPLE;
            case "hair_needle" -> ParticleTypes.END_ROD;
            case "air_palm" -> AIR_BLUE;
            case "weapon" -> STEEL;
            case "sand" -> new DustParticleOptions(new Vector3f(0.76F, 0.56F, 0.25F), 1.2F);
            case "ice" -> ParticleTypes.SNOWFLAKE;
            case "poison", "puppet_needle" -> ParticleTypes.WITCH;
            case "paper" -> ParticleTypes.WHITE_ASH;
            case "ink" -> ParticleTypes.SQUID_INK;
            case "insect" -> ParticleTypes.MYCELIUM;
            case "wood" -> ParticleTypes.COMPOSTER;
            case "clay" -> ParticleTypes.ASH;
            default -> ModParticles.CHAKRA_SPARK.get();
        };
        boolean largeFire = style().equals("great_fireball") || style().equals("toad_flame");
        boolean elemental = style().equals("fire") || style().equals("fire_wave") || style().equals("blue_fire")
                || style().equals("lava") || style().equals("water") || style().equals("water_gun");
        double spread = largeFire ? 0.62D : elemental ? 0.26D : 0.13D;
        int count = largeFire ? 28 : style().equals("fire") || style().equals("fire_wave")
                || style().equals("blue_fire") || style().equals("lava") || style().equals("clay") ? 11 : 6;
        level.sendParticles(main, getX(), getY(), getZ(), count, spread, spread, spread, 0.03D);
        if (style().equals("fire") || style().equals("fire_wave") || style().equals("blue_fire")
                || style().equals("lava") || largeFire) {
            level.sendParticles(ParticleTypes.SMOKE, getX(), getY(), getZ(), largeFire ? 9 : 3,
                    largeFire ? 0.5D : 0.18D, largeFire ? 0.5D : 0.18D, largeFire ? 0.5D : 0.18D, 0.01D);
        }
        if (style().equals("rasenshuriken")) {
            Vec3 forward = getDeltaMovement().normalize();
            Vec3 right = forward.cross(new Vec3(0, 1, 0));
            if (right.lengthSqr() < 0.01D) right = new Vec3(1, 0, 0);
            right = right.normalize();
            Vec3 up = right.cross(forward).normalize();
            for (int sign = -1; sign <= 1; sign += 2) {
                Vec3 horizontalWing = position().add(right.scale(sign * 0.92D));
                Vec3 verticalWing = position().add(up.scale(sign * 0.92D));
                level.sendParticles(WHITE_BLUE, horizontalWing.x, horizontalWing.y, horizontalWing.z, 4, 0.08D, 0.08D, 0.08D, 0.01D);
                level.sendParticles(WHITE_BLUE, verticalWing.x, verticalWing.y, verticalWing.z, 4, 0.08D, 0.08D, 0.08D, 0.01D);
            }
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 8, 0.32D, 0.32D, 0.32D, 0.05D);
        } else if (style().equals("susanoo_arrow")) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(), getZ(), 8, 0.25D, 0.25D, 0.25D, 0.02D);
        } else if (style().equals("air_palm")) {
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 10, 0.38D, 0.38D, 0.38D, 0.06D);
        } else if (style().equals("weapon")) {
            level.sendParticles(ParticleTypes.CRIT, getX(), getY(), getZ(), 4, 0.1D, 0.1D, 0.1D, 0.01D);
        }
    }

    @Override
    protected void afterEntityHit(ServerLevel level, LivingEntity target) {
        switch (style()) {
            case "fire", "fire_wave" -> target.setSecondsOnFire(7);
            case "blue_fire" -> {
                target.setSecondsOnFire(9);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 55, 1));
            }
            case "lava" -> {
                target.setSecondsOnFire(11);
                damageArea(level, 2.4D, techniqueDamage * 0.22F, 0.55D);
            }
            case "red_chakra" -> damageArea(level, 2.8D, techniqueDamage * 0.26F, 1.0D);
            case "great_fireball" -> {
                target.setSecondsOnFire(10);
                fireField(level, 5);
                damageArea(level, 4.5D, techniqueDamage * 0.38F, 1.0D);
            }
            case "toad_flame" -> {
                target.setSecondsOnFire(12);
                fireField(level, 6);
                damageArea(level, 5.5D, techniqueDamage * 0.42F, 1.25D);
            }
            case "rasenshuriken" -> startRasenshuriken(level);
            case "susanoo_arrow" -> damageArea(level, 4.2D, techniqueDamage * 0.52F, 1.55D);
            case "hair_needle" -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
            case "weapon" -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 14, 0));
            case "air_palm" -> {
                Vec3 motion = getDeltaMovement().normalize();
                target.setDeltaMovement(motion.x * 2.35D, 0.55D, motion.z * 2.35D);
                target.hasImpulse = true;
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 55, 1));
            }
            case "water", "water_gun" -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 65, 1));
            case "lightning", "laser_circus", "black_lightning" -> {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 2));
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 55, 1));
            }
            case "wind" -> target.setDeltaMovement(getDeltaMovement().normalize().scale(1.8D).add(0.0D, 0.35D, 0.0D));
            case "sand" -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 90, 4));
            case "ice" -> {
                target.setTicksFrozen(Math.max(target.getTicksFrozen(), 180));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
            }
            case "poison", "puppet_needle" -> target.addEffect(new MobEffectInstance(MobEffects.POISON, 140, 2));
            case "rubber" -> {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 2));
                Vec3 motion = getDeltaMovement().normalize();
                target.setDeltaMovement(motion.x * 2.25D, 0.48D, motion.z * 2.25D);
                target.hasImpulse = true;
            }
            case "paper" -> target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 28, 0));
            case "ink" -> target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 65, 0));
            case "insect" -> {
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
                if (target instanceof ServerPlayer player) PlayerSkillData.consumeChakra(player, 35);
            }
            case "wood" -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 85, 3));
            case "clay" -> clayBurst(level);
            default -> { }
        }
    }

    @Override
    protected void onBlockImpact(ServerLevel level) {
        switch (style()) {
            case "great_fireball" -> {
                fireField(level, 5);
                damageArea(level, 4.5D, techniqueDamage * 0.38F, 1.0D);
            }
            case "toad_flame" -> {
                fireField(level, 6);
                damageArea(level, 5.5D, techniqueDamage * 0.42F, 1.25D);
            }
            case "rasenshuriken" -> startRasenshuriken(level);
            case "susanoo_arrow" -> damageArea(level, 4.2D, techniqueDamage * 0.52F, 1.55D);
            case "air_palm" -> damageArea(level, 2.8D, techniqueDamage * 0.28F, 1.7D);
            default -> { }
        }
        super.onBlockImpact(level);
    }

    private void startRasenshuriken(ServerLevel level) {
        if (getOwnerEntity() instanceof NarutoNpcEntity caster) {
            NarutoNpcFirstWaveCombat.startRasenshurikenZone(level, caster, position(), techniqueDamage * 0.16F);
        }
    }

    private void damageArea(ServerLevel level, double radius, float damage, double push) {
        LivingEntity owner = getOwnerEntity();
        AABB area = getBoundingBox().inflate(radius, Math.max(2.5D, radius * 0.65D), radius);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, area,
                target -> target.isAlive() && target != owner && !(owner instanceof NarutoNpcEntity npc && npc.isAlliedTo(target)))) {
            living.hurt(owner instanceof NarutoNpcEntity npc
                    ? level.damageSources().mobAttack(npc)
                    : level.damageSources().generic(), Math.max(1.0F, damage));
            Vec3 away = living.position().subtract(position());
            if (away.lengthSqr() > 0.01D) {
                away = away.normalize();
                living.setDeltaMovement(away.x * push, 0.42D, away.z * push);
                living.hasImpulse = true;
            }
        }
    }

    private void fireField(ServerLevel level, int radius) {
        BlockPos center = blockPosition();
        int attempts = radius * radius * 3;
        for (int i = 0; i < attempts; i++) {
            int dx = random.nextInt(radius * 2 + 1) - radius;
            int dz = random.nextInt(radius * 2 + 1) - radius;
            if (dx * dx + dz * dz > radius * radius) continue;
            BlockPos column = center.offset(dx, 0, dz);
            BlockPos surface = new BlockPos(column.getX(), level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    column.getX(), column.getZ()), column.getZ());
            if (surface.distSqr(center) > radius * radius * 2.25D) continue;
            if (ShinobiTerrainProtection.canDamage(level, surface)
                    && level.getBlockState(surface).isAir()
                    && level.getBlockState(surface.below()).isSolidRender(level, surface.below())) {
                level.setBlock(surface, Blocks.FIRE.defaultBlockState(), 3);
            }
        }
    }

    private void clayBurst(ServerLevel level) {
        LivingEntity owner = getOwnerEntity();
        for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.2D),
                living -> living.isAlive() && living != owner && living != null)) {
            if (owner instanceof NarutoNpcEntity ninja && ninja.isAlliedTo(nearby)) continue;
            nearby.hurt(owner instanceof NarutoNpcEntity ninja
                    ? level.damageSources().mobAttack(ninja)
                    : level.damageSources().generic(), techniqueDamage * 0.55F);
            Vec3 away = nearby.position().subtract(position());
            if (away.lengthSqr() > 0.01D) {
                away = away.normalize();
                nearby.setDeltaMovement(away.x * 1.2D, 0.55D, away.z * 1.2D);
                nearby.hasImpulse = true;
            }
        }
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 10, 1.0D, 0.8D, 1.0D, 0.08D);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY(), getZ(), 24, 1.2D, 0.8D, 1.2D, 0.06D);
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE,
                net.minecraft.sounds.SoundSource.HOSTILE, 1.25F, 0.9F);
    }

    @Override
    protected void emitImpact(ServerLevel level) {
        if (flowPicture()) {   // Deidara's clay goes off where it lands
            DeidaraClanJutsuManager.impact(level, getOwnerEntity(), style(), position());
            return;
        }
        ParticleOptions impact = switch (style()) {
            case "fire", "fire_wave", "great_fireball", "toad_flame" -> ParticleTypes.FLAME;
            case "blue_fire" -> BLUE_FIRE;
            case "lava" -> LAVA;
            case "red_chakra" -> RED_CHAKRA;
            case "rubber" -> RUBBER;
            case "black_lightning" -> BLACK_LIGHTNING;
            case "water", "water_gun" -> ParticleTypes.SPLASH;
            case "lightning", "laser_circus" -> ParticleTypes.ELECTRIC_SPARK;
            case "rasenshuriken" -> WHITE_BLUE;
            case "susanoo_arrow" -> SUSANOO_PURPLE;
            case "hair_needle" -> ParticleTypes.END_ROD;
            case "air_palm" -> AIR_BLUE;
            case "weapon" -> STEEL;
            case "puppet_needle" -> ParticleTypes.WITCH;
            case "ice" -> ParticleTypes.SNOWFLAKE;
            case "clay" -> ParticleTypes.EXPLOSION;
            default -> ParticleTypes.POOF;
        };
        boolean major = style().equals("rasenshuriken") || style().equals("susanoo_arrow")
                || style().equals("great_fireball") || style().equals("toad_flame");
        level.sendParticles(impact, getX(), getY(), getZ(), style().equals("clay") ? 12 : major ? 85 : 35,
                major ? 1.65D : 0.8D, major ? 1.2D : 0.65D, major ? 1.65D : 0.8D, 0.12D);
        if (major) level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 4, 0.7D, 0.5D, 0.7D, 0.03D);
        if (NpcJutsuVisualCatalog.supports(visualEffect())) {
            RosterJutsuFxEntity.spawnNpcAt(level, visualEffect(), position(), major ? 18 : 12,
                    level.getEntity(targetEntityId()), RosterJutsuFxEntity.PRESENTATION_IMPACT);
        }
    }

    @Override protected int trailIntervalTicks() { return 1; }
    @Override protected int lifeTicks() {
        return style().equals("hair_needle") || style().equals("weapon") || style().equals("puppet_needle") ? 42 : 65;
    }
    @Override protected float damage() { return techniqueDamage; }
    @Override protected double knockback() { return techniqueKnockback; }
    @Override protected double collisionInflate() {
        return switch (style()) {
            case "great_fireball", "toad_flame" -> 1.8D;
            case "rasenshuriken" -> 1.45D;
            case "susanoo_arrow" -> 1.1D;
            case "hair_needle" -> 0.32D;
            case "air_palm" -> 1.0D;
            case "weapon" -> 0.3D;
            case "fire" -> 1.15D;
            case "fire_wave", "blue_fire", "lava", "red_chakra" -> 1.0D;
            case "rubber" -> 0.9D;
            case "water_gun", "puppet_needle" -> 0.34D;
            default -> 0.72D;
        };
    }
    @Override protected net.minecraft.sounds.SoundEvent impactSound() {
        return style().equals("fire") || style().equals("fire_wave") || style().equals("blue_fire")
                || style().equals("lava") || style().equals("great_fireball") || style().equals("toad_flame")
                ? SoundEvents.FIRECHARGE_USE
                : style().equals("rasenshuriken") || style().equals("susanoo_arrow")
                ? SoundEvents.GENERIC_EXPLODE
                : SoundEvents.PLAYER_ATTACK_SWEEP;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Style", style());
        tag.putFloat("TechniqueDamage", techniqueDamage);
        tag.putDouble("TechniqueKnockback", techniqueKnockback);
        tag.putInt("VisualEffect", visualEffect());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(STYLE, tag.getString("Style"));
        techniqueDamage = tag.getFloat("TechniqueDamage");
        techniqueKnockback = tag.getDouble("TechniqueKnockback");
        entityData.set(VISUAL_EFFECT, tag.contains("VisualEffect") ? tag.getInt("VisualEffect") : -1);
    }
}
