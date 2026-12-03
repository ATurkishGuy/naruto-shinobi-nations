package org.narutoshinobinations.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

/** The look of one of Shibuki's explosive tags going off: a fireball that swells and fades, drawn by
 * client/ShibukiBlastRenderer. It does nothing itself (LegendaryMistSwordItem does the damage) and lives a moment. */
public final class ShibukiBlastEntity extends Entity implements IEntityAdditionalSpawnData {
    public static final int LIFE = 16;
    private float radius = 2.5F;

    public ShibukiBlastEntity(EntityType<? extends ShibukiBlastEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static void spawn(ServerLevel level, Vec3 at, float radius) {
        ShibukiBlastEntity blast = ModEntities.SHIBUKI_BLAST.get().create(level);
        if (blast == null) return;
        blast.radius = radius;
        blast.setPos(at);
        level.addFreshEntity(blast);
    }

    public float radius() { return radius; }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > LIFE) discard();
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 160.0D * 160.0D; }
    @Override protected void defineSynchedData() {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override public void writeSpawnData(FriendlyByteBuf buffer) { buffer.writeFloat(radius); }
    @Override public void readSpawnData(FriendlyByteBuf buffer) { radius = buffer.readFloat(); }
}
