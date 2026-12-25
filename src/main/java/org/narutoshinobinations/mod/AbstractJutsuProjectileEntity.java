package org.narutoshinobinations.mod;

import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public abstract class AbstractJutsuProjectileEntity extends Entity {
    private static final String OWNER_UUID_KEY = "OwnerUuid";
    private LivingEntity owner;
    private UUID ownerUuid;

    protected AbstractJutsuProjectileEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        noPhysics = true;
    }

    protected AbstractJutsuProjectileEntity(EntityType<?> entityType, Level level, LivingEntity owner, Vec3 direction, double speed) {
        this(entityType, level);
        this.owner = owner;
        this.ownerUuid = owner.getUUID();
        Vec3 normalized = direction.lengthSqr() < 0.0001D ? owner.getLookAngle().normalize() : direction.normalize();
        setPos(
                owner.getX() + normalized.x * 1.15D,
                owner.getEyeY() - 0.12D + normalized.y * 1.15D,
                owner.getZ() + normalized.z * 1.15D
        );
        setDeltaMovement(normalized.scale(speed));
    }

    public LivingEntity getOwnerEntity() {
        if (owner != null && owner.isAlive()) {
            return owner;
        }

        if (ownerUuid != null && level() instanceof ServerLevel serverLevel && serverLevel.getEntity(ownerUuid) instanceof LivingEntity livingEntity) {
            owner = livingEntity;
        }

        return owner;
    }

    /** Sent back the way it came; from now on it is this one's. */
    void turnBack(LivingEntity by) {
        owner = by;
        ownerUuid = by.getUUID();
        setDeltaMovement(getDeltaMovement().scale(-1));
    }

    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide) {
            return;
        }

        if (!(level() instanceof ServerLevel serverLevel)) {
            discard();
            return;
        }

        beforeMove();

        if (tickCount % trailIntervalTicks() == 0) {
            emitTrail(serverLevel);
        }

        Vec3 motion = getDeltaMovement();

        if (motion.lengthSqr() < 0.0001D) {
            discard();
            return;
        }

        Vec3 start = position();
        Vec3 end = start.add(motion);
        HitResult blockHit = level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));

        if (blockHit.getType() != HitResult.Type.MISS) {
            end = blockHit.getLocation();
        }

        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                level(),
                this,
                start,
                end,
                getBoundingBox().expandTowards(motion).inflate(collisionInflate()),
                this::canHitEntity
        );

        if (entityHit != null && entityHit.getEntity() instanceof LivingEntity livingEntity) {
            setPos(entityHit.getLocation());
            hitLivingEntity(serverLevel, livingEntity);

            if (discardAfterEntityHit()) {
                discard();
            } else {
                Vec3 exitStep = motion.normalize().scale(0.15D);
                setPos(position().add(exitStep));
            }
            return;
        }

        setPos(end.x, end.y, end.z);

        if (blockHit.getType() != HitResult.Type.MISS) {
            onBlockImpact(serverLevel);
            discard();
            return;
        }

        if (tickCount >= lifeTicks()) {
            discard();
        }
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID(OWNER_UUID_KEY)) {
            ownerUuid = tag.getUUID(OWNER_UUID_KEY);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) {
            tag.putUUID(OWNER_UUID_KEY, ownerUuid);
        }
    }

    protected boolean canHitEntity(Entity entity) {
        LivingEntity ownerEntity = getOwnerEntity();
        return entity instanceof LivingEntity livingEntity
                && livingEntity.isAlive()
                && livingEntity != ownerEntity
                && !livingEntity.isSpectator();
    }

    protected void hitLivingEntity(ServerLevel level, LivingEntity target) {
        if (HeritageClanJutsuManager.absorbJutsuProjectile(this, target, damage())) {
            discard();
            return;
        }
        LivingEntity ownerEntity = getOwnerEntity();

        if (ownerEntity instanceof ServerPlayer serverPlayer) {
            if (OtsutsukiTechniques.ninjutsu(this)) target.hurt(level.damageSources().playerAttack(serverPlayer), damage());
            else NinjutsuPower.plain(() -> target.hurt(level.damageSources().playerAttack(serverPlayer), damage()));   // shuriken, arrows
        } else if (ownerEntity instanceof Mob mob) {
            target.hurt(level.damageSources().mobAttack(mob), damage());
        } else {
            target.hurt(level.damageSources().generic(), damage());
        }

        Vec3 motion = getDeltaMovement();

        if (motion.lengthSqr() > 0.0001D) {
            Vec3 normal = motion.normalize();
            target.knockback(knockback(), -normal.x, -normal.z);
        }

        afterEntityHit(level, target);
        emitImpact(level);
        level.playSound(null, blockPosition(), impactSound(), SoundSource.PLAYERS, impactVolume(), impactPitch());
    }

    protected void onBlockImpact(ServerLevel level) {
        emitImpact(level);
        level.playSound(null, blockPosition(), impactSound(), SoundSource.PLAYERS, impactVolume(), impactPitch());
    }

    protected void beforeMove() {
    }

    protected void afterEntityHit(ServerLevel level, LivingEntity target) {
    }

    protected boolean discardAfterEntityHit() {
        return true;
    }

    protected void emitImpact(ServerLevel level) {
        level.sendParticles(ParticleTypes.POOF, getX(), getY(), getZ(), 18, 0.35D, 0.25D, 0.35D, 0.08D);
    }

    protected double collisionInflate() {
        return 0.7D;
    }

    protected float impactVolume() {
        return 1.0F;
    }

    protected float impactPitch() {
        return 1.0F;
    }

    protected net.minecraft.sounds.SoundEvent impactSound() {
        return SoundEvents.PLAYER_ATTACK_SWEEP;
    }

    protected abstract void emitTrail(ServerLevel level);

    protected int trailIntervalTicks() {
        return 2;
    }

    protected abstract int lifeTicks();

    protected abstract float damage();

    public final float absorptionDamage() {
        return damage();
    }

    protected abstract double knockback();
}
