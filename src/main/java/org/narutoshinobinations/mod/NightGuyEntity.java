package org.narutoshinobinations.mod;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

/** The crimson dragon manifestation that surrounds the owner while Night Guy is active. */
public final class NightGuyEntity extends Entity {
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(
            NightGuyEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    public NightGuyEntity(EntityType<? extends NightGuyEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    public NightGuyEntity(Level level, ServerPlayer owner) {
        this(ModEntities.NIGHT_GUY.get(), level);
        entityData.set(OWNER, Optional.of(owner.getUUID()));
        setPos(owner.getX(), owner.getY() - 1.8D, owner.getZ());
        setYRot(owner.getYHeadRot());
        yRotO = getYRot();
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(OWNER, Optional.empty());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) entityData.set(OWNER, Optional.of(tag.getUUID("Owner")));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        entityData.get(OWNER).ifPresent(owner -> tag.putUUID("Owner", owner));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel serverLevel)) return;
        UUID ownerId = entityData.get(OWNER).orElse(null);
        ServerPlayer owner = ownerId == null ? null : serverLevel.getServer().getPlayerList().getPlayer(ownerId);
        if (owner == null || owner.level() != serverLevel || !owner.isAlive()
                || !LegacySkillJutsuManager.isNightGuyActive(owner)) {
            discard();
            return;
        }
        setPos(owner.getX(), owner.getY() - 1.8D, owner.getZ());
        float yaw = owner.getYHeadRot();
        setYRot(yaw);
        yRotO = yaw;
        if (tickCount % 5 == 0) {
            for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class,
                    getBoundingBox().inflate(5.0D), entity -> entity != owner && entity.isAlive()
                            && !owner.isAlliedTo(entity))) {
                target.hurt(owner.damageSources().playerAttack(owner), 5.0F);
            }
            serverLevel.sendParticles(ParticleTypes.FLAME, getX(), getY() + 2.0D, getZ(), 36,
                    3.5D, 2.8D, 3.5D, 0.025D);
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
