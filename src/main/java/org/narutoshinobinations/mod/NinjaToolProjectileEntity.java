package org.narutoshinobinations.mod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class NinjaToolProjectileEntity extends ThrowableItemProjectile {
    private static final EntityDataAccessor<Byte> TOOL_TYPE = SynchedEntityData.defineId(
            NinjaToolProjectileEntity.class,
            EntityDataSerializers.BYTE
    );
    private static final EntityDataAccessor<Boolean> STUCK = SynchedEntityData.defineId(
            NinjaToolProjectileEntity.class,
            EntityDataSerializers.BOOLEAN
    );
    private static final EntityDataAccessor<Boolean> SPENT = SynchedEntityData.defineId(
            NinjaToolProjectileEntity.class,
            EntityDataSerializers.BOOLEAN
    );
    private Vec3 straightDirection = Vec3.ZERO;

    public NinjaToolProjectileEntity(EntityType<? extends NinjaToolProjectileEntity> type, Level level) {
        super(type, level);
    }

    public NinjaToolProjectileEntity(Level level, LivingEntity owner, ThrownNinjaToolItem.ToolType toolType) {
        super(ModEntities.NINJA_TOOL_PROJECTILE.get(), owner, level);
        setToolType(toolType);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(TOOL_TYPE, (byte) 0);
        entityData.define(STUCK, false);
        entityData.define(SPENT, false);
    }

    @Override
    protected Item getDefaultItem() {
        return switch (toolType()) {
            case SHURIKEN -> ModItems.SHURIKEN.get();
            case KUNAI -> ModItems.KUNAI.get();
            case EXPLOSIVE_KUNAI -> ModItems.EXPLOSIVE_KUNAI.get();
        };
    }

    @Override
    public void tick() {
        if (isStuck()) {
            setDeltaMovement(Vec3.ZERO);
            setNoGravity(true);
        } else if (toolType() != ThrownNinjaToolItem.ToolType.SHURIKEN && !isSpent()) {
            if (straightDirection.lengthSqr() < 1.0E-6D && getDeltaMovement().lengthSqr() > 1.0E-6D) {
                straightDirection = getDeltaMovement().normalize();
            }
            if (straightDirection.lengthSqr() > 1.0E-6D) {
                setNoGravity(true);
                setDeltaMovement(straightDirection.scale(toolType().speed()));
            }
        }
        super.tick();
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !isSpent() && super.canHitEntity(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }

        Entity hit = result.getEntity();
        Entity owner = getOwner();
        if (hit instanceof LivingEntity target) {
            if (owner instanceof ServerPlayer player) {
                NinjutsuPower.plain(() -> target.hurt(serverLevel.damageSources().playerAttack(player), toolType().damage()));
            } else if (owner instanceof Mob mob) {
                target.hurt(serverLevel.damageSources().mobAttack(mob), toolType().damage());
            } else {
                target.hurt(serverLevel.damageSources().thrown(this, owner), toolType().damage());
            }
        }

        if (toolType() == ThrownNinjaToolItem.ToolType.EXPLOSIVE_KUNAI) {
            finishImpact(serverLevel);
        } else if (toolType() == ThrownNinjaToolItem.ToolType.KUNAI) {
            entityData.set(SPENT, true);
            setNoGravity(false);
            Vec3 motion = getDeltaMovement();
            setDeltaMovement(motion.scale(0.18D).add(0.0D, 0.08D, 0.0D));
        } else {
            finishImpact(serverLevel);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level() instanceof ServerLevel serverLevel) {
            if (toolType() == ThrownNinjaToolItem.ToolType.KUNAI) {
                Vec3 motion = getDeltaMovement();
                Vec3 inset = motion.lengthSqr() < 1.0E-6D ? Vec3.ZERO : motion.normalize().scale(0.08D);
                setPos(result.getLocation().subtract(inset));
                setDeltaMovement(Vec3.ZERO);
                setNoGravity(true);
                noPhysics = true;
                entityData.set(STUCK, true);
                entityData.set(SPENT, true);
                serverLevel.playSound(null, blockPosition(), SoundEvents.ARROW_HIT,
                        SoundSource.PLAYERS, 0.8F, 0.8F);
            } else {
                setPos(result.getLocation());
                finishImpact(serverLevel);
            }
        }
    }

    @Override
    public void playerTouch(Player player) {
        if (level().isClientSide || !isStuck() || toolType() != ThrownNinjaToolItem.ToolType.KUNAI) {
            return;
        }
        ItemStack pickup = new ItemStack(ModItems.KUNAI.get());
        if (player.getAbilities().instabuild || player.getInventory().add(pickup)) {
            player.take(this, 1);
            level().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP,
                    SoundSource.PLAYERS, 0.2F, 1.0F);
            discard();
        }
    }

    @Override
    protected float getGravity() {
        if (toolType() == ThrownNinjaToolItem.ToolType.SHURIKEN) return 0.025F;
        return isSpent() ? 0.05F : 0.0F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("ToolType", (byte) toolType().ordinal());
        tag.putBoolean("Stuck", isStuck());
        tag.putBoolean("Spent", isSpent());
        tag.putDouble("StraightDirectionX", straightDirection.x);
        tag.putDouble("StraightDirectionY", straightDirection.y);
        tag.putDouble("StraightDirectionZ", straightDirection.z);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int ordinal = Math.max(0, Math.min(ThrownNinjaToolItem.ToolType.values().length - 1, tag.getByte("ToolType")));
        setToolType(ThrownNinjaToolItem.ToolType.values()[ordinal]);
        entityData.set(STUCK, tag.getBoolean("Stuck"));
        entityData.set(SPENT, tag.getBoolean("Spent"));
        straightDirection = new Vec3(
                tag.getDouble("StraightDirectionX"),
                tag.getDouble("StraightDirectionY"),
                tag.getDouble("StraightDirectionZ")
        );
        if (isStuck()) {
            setNoGravity(true);
            noPhysics = true;
            setDeltaMovement(Vec3.ZERO);
        }
    }

    private void finishImpact(ServerLevel level) {
        if (toolType() == ThrownNinjaToolItem.ToolType.EXPLOSIVE_KUNAI) {
            explode(level);
        } else {
            spawnAtLocation(getDefaultItem());
        }
        discard();
    }

    private void explode(ServerLevel level) {
        Entity owner = getOwner();
        Vec3 center = position();
        double radius = 4.0D;
        AABB area = new AABB(center, center).inflate(radius);

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, LivingEntity::isAlive)) {
            if (target == owner || (owner instanceof LivingEntity livingOwner && livingOwner.isAlliedTo(target))) {
                continue;
            }

            double distance = Math.sqrt(target.distanceToSqr(center));
            float damage = (float) Math.max(3.0D, 13.0D - distance * 2.0D);
            if (owner instanceof ServerPlayer player) {
                NinjutsuPower.plain(() -> target.hurt(level.damageSources().playerAttack(player), damage));
            } else if (owner instanceof Mob mob) {
                target.hurt(level.damageSources().mobAttack(mob), damage);
            } else {
                target.hurt(level.damageSources().explosion(this, owner), damage);
            }
            target.knockback(Math.max(0.35D, 1.6D - distance * 0.2D), center.x - target.getX(), center.z - target.getZ());
        }

        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.FLAME, center.x, center.y, center.z, 35, 1.2D, 0.9D, 1.2D, 0.14D);
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0F, 1.05F);
    }

    public ThrownNinjaToolItem.ToolType toolType() {
        int ordinal = Math.max(0, Math.min(
                ThrownNinjaToolItem.ToolType.values().length - 1,
                entityData.get(TOOL_TYPE)
        ));
        return ThrownNinjaToolItem.ToolType.values()[ordinal];
    }

    public boolean isStuck() {
        return entityData.get(STUCK);
    }

    public boolean isSpent() {
        return entityData.get(SPENT);
    }

    private void setToolType(ThrownNinjaToolItem.ToolType toolType) {
        entityData.set(TOOL_TYPE, (byte) toolType.ordinal());
    }
}
