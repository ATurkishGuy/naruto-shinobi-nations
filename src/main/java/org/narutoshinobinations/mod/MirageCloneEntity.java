package org.narutoshinobinations.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** A non-combat, non-pickable rendering proxy for Desert Mirage. */
public final class MirageCloneEntity extends Entity {
    private static final EntityDataAccessor<Integer> OWNER_ID = SynchedEntityData.defineId(
            MirageCloneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(
            MirageCloneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FORMATION_INDEX = SynchedEntityData.defineId(
            MirageCloneEntity.class, EntityDataSerializers.INT);
    private Vec3 ownerAnchor = Vec3.ZERO;
    private Vec3 cloneAnchor = Vec3.ZERO;
    private boolean anchorsReady;

    public MirageCloneEntity(EntityType<? extends MirageCloneEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    private MirageCloneEntity(ServerLevel level, LivingEntity owner, int formationIndex, int duration) {
        this(ModEntities.MIRAGE_CLONE.get(), level);
        entityData.set(OWNER_ID, owner.getId());
        entityData.set(DURATION, Math.max(20, duration));
        entityData.set(FORMATION_INDEX, Math.floorMod(formationIndex, 3));
        double angle = Math.toRadians(owner.getYRot()) + formationIndex * Math.PI * 2.0D / 3.0D;
        cloneAnchor = owner.position().add(-Math.sin(angle) * 1.8D, 0.0D, Math.cos(angle) * 1.8D);
        ownerAnchor = owner.position();
        anchorsReady = true;
        setPos(cloneAnchor.x, cloneAnchor.y, cloneAnchor.z);
        setYRot(owner.getYRot());
    }

    public static void spawn(ServerLevel level, LivingEntity owner, int formationIndex, int duration) {
        level.addFreshEntity(new MirageCloneEntity(level, owner, formationIndex, duration));
    }

    public int ownerId() {
        return entityData.get(OWNER_ID);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(OWNER_ID, -1);
        entityData.define(DURATION, 80);
        entityData.define(FORMATION_INDEX, 0);
    }

    @Override
    public void tick() {
        super.tick();
        Entity owner = level().getEntity(ownerId());
        if (!(owner instanceof LivingEntity living) || !living.isAlive() || tickCount >= entityData.get(DURATION)) {
            discard();
            return;
        }

        if (!level().isClientSide) {
            if (!anchorsReady) {
                ownerAnchor = living.position();
                cloneAnchor = position();
                anchorsReady = true;
            }
            Vec3 displacement = living.position().subtract(ownerAnchor);
            Vec3 mirrored = transformHorizontal(displacement, entityData.get(FORMATION_INDEX));
            Vec3 desired = cloneAnchor.add(mirrored.x, displacement.y, mirrored.z);
            setPos(desired.x, desired.y, desired.z);
        }
        setYRot(living.getYRot());
        setXRot(living.getXRot());
        Vec3 ownerMotion = living.getDeltaMovement();
        Vec3 mirroredMotion = transformHorizontal(ownerMotion, entityData.get(FORMATION_INDEX));
        setDeltaMovement(mirroredMotion.x, ownerMotion.y, mirroredMotion.z);

        if (!level().isClientSide && level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ModParticles.MIRAGE_DUST.get(), getX(), getY() + 0.9D, getZ(),
                    2, 0.18D, 0.45D, 0.18D, 0.01D);
            boolean struck = serverLevel.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.2D),
                            candidate -> candidate != living && candidate.isAlive())
                    .stream().anyMatch(candidate -> candidate.getAttackAnim(0.0F) > 0.05F);
            if (struck) {
                serverLevel.sendParticles(ModParticles.MIRAGE_HEAT.get(), getX(), getY() + 0.9D, getZ(),
                        18, 0.45D, 0.8D, 0.45D, 0.04D);
                discard();
            }
        }
    }

    private static Vec3 transformHorizontal(Vec3 movement, int formationIndex) {
        return switch (Math.floorMod(formationIndex, 3)) {
            case 0 -> new Vec3(-movement.x, 0.0D, -movement.z);
            case 1 -> new Vec3(-movement.z, 0.0D, movement.x);
            default -> new Vec3(movement.z, 0.0D, -movement.x);
        };
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean canCollideWith(Entity other) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(OWNER_ID, tag.getInt("owner_id"));
        entityData.set(DURATION, tag.getInt("duration"));
        entityData.set(FORMATION_INDEX, tag.getInt("formation_index"));
        ownerAnchor = new Vec3(tag.getDouble("owner_anchor_x"), tag.getDouble("owner_anchor_y"),
                tag.getDouble("owner_anchor_z"));
        cloneAnchor = new Vec3(tag.getDouble("clone_anchor_x"), tag.getDouble("clone_anchor_y"),
                tag.getDouble("clone_anchor_z"));
        anchorsReady = tag.getBoolean("anchors_ready");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("owner_id", ownerId());
        tag.putInt("duration", entityData.get(DURATION));
        tag.putInt("formation_index", entityData.get(FORMATION_INDEX));
        tag.putDouble("owner_anchor_x", ownerAnchor.x);
        tag.putDouble("owner_anchor_y", ownerAnchor.y);
        tag.putDouble("owner_anchor_z", ownerAnchor.z);
        tag.putDouble("clone_anchor_x", cloneAnchor.x);
        tag.putDouble("clone_anchor_y", cloneAnchor.y);
        tag.putDouble("clone_anchor_z", cloneAnchor.z);
        tag.putBoolean("anchors_ready", anchorsReady);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
