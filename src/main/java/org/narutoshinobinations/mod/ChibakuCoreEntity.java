package org.narutoshinobinations.mod;

import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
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

/**
 * The small black sphere of Chibaku Tensei. It leaves the caster's hand and climbs to the core along a
 * logarithmic curve (steep at first, levelling out near the top) at an even speed along that curve;
 * the pull only starts once it arrives.
 * It stays at the core while the jutsu lasts and goes when the jutsu ends.
 */
public final class ChibakuCoreEntity extends Entity implements IEntityAdditionalSpawnData {
    private Vec3 start = Vec3.ZERO, end = Vec3.ZERO;
    private int riseTicks = 1;
    private UUID chibakuId;
    private float radius = 1.5F;

    public ChibakuCoreEntity(EntityType<? extends ChibakuCoreEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static void spawn(ServerLevel level, Vec3 start, Vec3 end, int riseTicks, UUID chibakuId, float radius) {
        ChibakuCoreEntity orb = ModEntities.CHIBAKU_CORE.get().create(level);
        if (orb == null) return;
        orb.start = start;
        orb.end = end;
        orb.riseTicks = Math.max(1, riseTicks);
        orb.chibakuId = chibakuId;
        orb.radius = radius;
        orb.setPos(start);
        level.addFreshEntity(orb);
    }

    /** The path: horizontal travel linear in {@code u}, height log(1 + 9u) / log(10), a log graph standing up. */
    static Vec3 risePath(Vec3 start, Vec3 end, double u) {
        u = Math.max(0.0D, Math.min(1.0D, u));
        double lift = Math.log1p(9.0D * u) / Math.log(10.0D);
        return new Vec3(start.x + (end.x - start.x) * u, start.y + (end.y - start.y) * lift, start.z + (end.z - start.z) * u);
    }

    /** The curve parameter reached after {@code fraction} of the path's length, so the sphere moves evenly along it. */
    static double arcParameter(Vec3 start, Vec3 end, double fraction) {
        int samples = 48;
        double[] length = new double[samples + 1];
        Vec3 previous = start;
        for (int i = 1; i <= samples; i++) {
            Vec3 point = risePath(start, end, i / (double)samples);
            length[i] = length[i - 1] + point.distanceTo(previous);
            previous = point;
        }
        double target = Math.max(0.0D, Math.min(1.0D, fraction)) * length[samples];
        for (int i = 1; i <= samples; i++) {
            if (length[i] >= target) {
                double span = length[i] - length[i - 1];
                return (i - 1 + (span < 1.0E-9D ? 1.0D : (target - length[i - 1]) / span)) / samples;
            }
        }
        return 1.0D;
    }

    public float radius() { return radius; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (chibakuId == null || !ChibakuTenseiManager.isActive(chibakuId)) {
            discard();
            return;
        }
        if (tickCount <= riseTicks) {
            setPos(risePath(start, end, arcParameter(start, end, tickCount / (double)riseTicks)));
            ((ServerLevel)level()).sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(), getZ(), 6, 0.3D, 0.3D, 0.3D, 0.02D);
        }
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 384.0D * 384.0D; }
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
