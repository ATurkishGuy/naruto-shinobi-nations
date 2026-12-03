package org.narutoshinobinations.mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

/**
 * A chunk of terrain torn out by physical Chibaku Tensei. It holds its blocks as a grid, rises while
 * leaning toward the core, then spirals in, carries whatever stands on its top, and on reaching the
 * sphere hands its blocks to {@link ChibakuTenseiManager#deposit} to be pressed onto the surface.
 * Standing support is per column (the rock's real top), not the square bounding box: vanilla only
 * looks for colliding entities in nearby sections, which missed rocks taller or wider than ~16 blocks.
 */
public final class ChibakuDebrisEntity extends Entity implements IEntityAdditionalSpawnData {
    /** Gravity pull per tick and the speed cap, per Chibaku level (1, 2, universal). */
    private static final double[] PULL = {0.025D, 0.03D, 0.04D};
    private static final double[] MAX_SPEED = {0.55D, 0.7D, 0.9D};
    private static final int LIFT_TICKS = 24;
    private static final int MAX_LIFE = 20 * 60;
    /** Entities marked as standing on a rock this tick; Chibaku's pull leaves them to ride it. */
    private static final Map<UUID, Long> CARRIED = new HashMap<>();
    private int width = 1, height = 1;
    private int[] cells = new int[1];
    /** Per column (x + z * width): number of cells up to and including its highest block, 0 = empty. */
    private int[] columnTops;
    private int blockCount;
    private UUID chibakuId;
    private Vec3 core = Vec3.ZERO;
    /** Each rock curls around the core about its own axis, so the stream spirals instead of flying straight. */
    private Vec3 swirlAxis = new Vec3(0, 1, 0);
    private int tier;
    private double lerpX, lerpY, lerpZ;
    private int lerpSteps;
    /** Client-only render cache, owned by the renderer. */
    public Object clientMesh;

    public ChibakuDebrisEntity(EntityType<? extends ChibakuDebrisEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** {@code cells} is width*height*width block-state ids, x fastest, then z, then y; 0 = air. */
    static ChibakuDebrisEntity create(ServerLevel level, Vec3 bottomCenter, int width, int height, int[] cells,
                                      UUID chibakuId, Vec3 core, int tier) {
        ChibakuDebrisEntity e = ModEntities.CHIBAKU_DEBRIS.get().create(level);
        if (e == null) return null;
        e.width = width;
        e.height = height;
        e.cells = cells;
        e.chibakuId = chibakuId;
        e.core = core;
        e.tier = Math.max(0, Math.min(2, tier));
        e.swirlAxis = new Vec3(level.random.nextGaussian() * 0.35D, 1.0D, level.random.nextGaussian() * 0.35D)
                .normalize().scale(level.random.nextBoolean() ? 1 : -1);
        for (int id : cells) if (id != 0) e.blockCount++;
        e.setPos(bottomCenter);
        e.refreshDimensions();
        return e;
    }

    public int gridWidth() { return width; }
    public int gridHeight() { return height; }
    int blockCount() { return blockCount; }

    public BlockState stateAt(int x, int y, int z) {
        if (x < 0 || y < 0 || z < 0 || x >= width || y >= height || z >= width) return Blocks.AIR.defaultBlockState();
        return Block.stateById(cells[(y * width + z) * width + x]);
    }

    /** World position of grid cell (x, y, z) for a rock whose bottom centre is {@code origin}. */
    public static BlockPos cellPos(Vec3 origin, int width, int x, int y, int z) {
        return BlockPos.containing(origin.x - width / 2.0D + x + 0.5D, origin.y + y + 0.5D, origin.z - width / 2.0D + z + 0.5D);
    }

    /** World y of the highest block top under {@code box}'s footprint, or NaN if no rock column is under it. */
    public double topUnder(AABB box) {
        if (columnTops == null) {
            columnTops = new int[width * width];
            for (int y = 0; y < height; y++)
                for (int z = 0; z < width; z++)
                    for (int x = 0; x < width; x++)
                        if (cells[(y * width + z) * width + x] != 0) columnTops[z * width + x] = y + 1;
        }
        double minX = getX() - width / 2.0D, minZ = getZ() - width / 2.0D;
        int x0 = Math.max(0, (int)Math.floor(box.minX + 0.05D - minX)), x1 = Math.min(width - 1, (int)Math.floor(box.maxX - 0.05D - minX));
        int z0 = Math.max(0, (int)Math.floor(box.minZ + 0.05D - minZ)), z1 = Math.min(width - 1, (int)Math.floor(box.maxZ - 0.05D - minZ));
        int top = 0;
        for (int z = z0; z <= z1; z++)
            for (int x = x0; x <= x1; x++) top = Math.max(top, columnTops[z * width + x]);
        return top == 0 ? Double.NaN : getY() + top;
    }

    /**
     * Whether something whose feet are at {@code feet} and who falls at {@code fallSpeed} (positive down)
     * stands on a top that just moved by {@code riseY} to {@code top}: it may have sunk in by up to a tick of
     * falling (at least a block, for server lag) or be resting a little above.
     */
    public static boolean standsOn(double feet, double top, double riseY, double fallSpeed) {
        return feet <= top + Math.max(0.0D, -riseY) + 0.6D && feet >= top - riseY - Math.max(1.0D, fallSpeed + 0.6D);
    }

    static boolean carried(Entity entity, long now) {
        Long at = CARRIED.get(entity.getUUID());
        return at != null && now - at <= 1;
    }

    static void pruneCarried(long now) { CARRIED.values().removeIf(at -> now - at > 2); }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.fixed(width, height);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            Vec3 before = position();
            if (lerpSteps > 0) {
                setPos(getX() + (lerpX - getX()) / lerpSteps, getY() + (lerpY - getY()) / lerpSteps, getZ() + (lerpZ - getZ()) / lerpSteps);
                lerpSteps--;
            }
            Vec3 delta = position().subtract(before);
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> org.narutoshinobinations.mod.client.ChibakuDebrisRenderer.supportLocalPlayer(this, delta));
            return;
        }
        ServerLevel level = (ServerLevel) level();
        if (tickCount > MAX_LIFE) {
            ChibakuTenseiManager.deposit(level, this, chibakuId);
            return;
        }
        Vec3 toCore = core.subtract(center());
        double distance = toCore.length();
        Vec3 radial = distance < 1.0E-3D ? Vec3.ZERO : toCore.scale(1.0D / distance);
        Vec3 tangent = radial.cross(swirlAxis);
        if (tangent.lengthSqr() < 1.0E-4D) tangent = radial.cross(new Vec3(1, 0, 0));
        tangent = tangent.normalize();
        Vec3 velocity = getDeltaMovement();
        if (tickCount <= LIFT_TICKS) {
            // tearing loose: a shaking climb that already leans toward the core and starts to curl
            double t = tickCount / (double)LIFT_TICKS;
            double shake = (random.nextDouble() - 0.5D) * 0.06D;
            Vec3 lean = new Vec3(radial.x, 0, radial.z).scale(0.09D * t).add(tangent.scale(0.06D * t));
            velocity = new Vec3(shake + lean.x, 0.05D + 0.18D * t, -shake + lean.z);
        } else {
            // the swirl fades near the core so every rock still lands instead of orbiting
            double swirl = PULL[tier] * 0.6D * Math.min(1.0D, distance / 30.0D);
            velocity = velocity.scale(0.975D).add(radial.scale(PULL[tier])).add(tangent.scale(swirl));
            if (velocity.length() > MAX_SPEED[tier]) velocity = velocity.normalize().scale(MAX_SPEED[tier]);
        }
        setDeltaMovement(velocity);
        setPos(position().add(velocity));
        carryRiders(level, velocity);
        if (tickCount > LIFT_TICKS && ChibakuTenseiManager.reachedCore(chibakuId, center(), Math.max(width, height) / 2.0D, core)) {
            ChibakuTenseiManager.deposit(level, this, chibakuId);
            return;
        }
        if (tickCount % 6 == 0) {
            BlockState sample = stateAt(width / 2, 0, width / 2);
            if (!sample.isAir()) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, sample), getX(), getY(), getZ(),
                        3, width * 0.3D, 0.2D, width * 0.3D, 0.02D);
            }
        }
    }

    public Vec3 center() {
        return position().add(0, height / 2.0D, 0);
    }

    /** Mobs on top move with the rock; players are moved by their own client and only marked here. */
    private void carryRiders(ServerLevel level, Vec3 delta) {
        AABB box = getBoundingBox();
        AABB area = new AABB(box.minX, box.minY, box.minZ, box.maxX, box.maxY + 2.0D, box.maxZ);
        long now = level.getGameTime();
        for (Entity rider : level.getEntities(this, area, e -> !(e instanceof ChibakuDebrisEntity) && !e.isPassenger() && !e.isSpectator())) {
            double top = topUnder(rider.getBoundingBox());
            if (Double.isNaN(top) || !standsOn(rider.getY(), top, delta.y, -rider.getDeltaMovement().y)) continue;
            CARRIED.put(rider.getUUID(), now);
            rider.fallDistance = 0;
            if (!(rider instanceof Player)) {
                rider.setPos(rider.getX() + delta.x, top, rider.getZ() + delta.z);
                rider.setDeltaMovement(rider.getDeltaMovement().multiply(1, 0, 1));
                rider.setOnGround(true);
            }
        }
    }

    /** Called once the blocks are handed over; silent on purpose (hundreds of rocks land), it just packs in. */
    void crushed(ServerLevel level) {
        discard();
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpSteps = Math.max(1, steps);
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 384.0D * 384.0D; }
    @Override protected void defineSynchedData() {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void onClientRemoval() {
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> org.narutoshinobinations.mod.client.ChibakuDebrisRenderer.release(this));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void writeSpawnData(FriendlyByteBuf buffer) {
        buffer.writeVarInt(width);
        buffer.writeVarInt(height);
        buffer.writeVarIntArray(cells);
    }

    @Override
    public void readSpawnData(FriendlyByteBuf buffer) {
        width = buffer.readVarInt();
        height = buffer.readVarInt();
        cells = buffer.readVarIntArray(width * height * width);
        columnTops = null;
        refreshDimensions();
    }
}
