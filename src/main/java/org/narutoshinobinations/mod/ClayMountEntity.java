package org.narutoshinobinations.mod;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Deidara's great clay owl and C2 dragon as real mounts: the rider sits on its back. A player steers it like a boat
 * is steered (his own client moves it): forward flies where he looks, back slows, sprint is faster, Shift gets off.
 * Deidara the NPC is carried round his enemy by the server. Sent off riderless it is a bomb flying straight on until
 * it hits something. A player's mount stays where he gets off (and is saved with the world): anyone may right-click
 * it to ride. The dragon seats seven and its back is solid, so others can stand on it even while it flies; they are
 * carried along (like a Happy Ghast). An NPC's mount crumbles once he gets off.
 */
public class ClayMountEntity extends Entity implements GeoEntity {
    public static final String OWL = "clay_owl", DRAGON = "clay_dragon";
    /** Not clay: the Turk clan's winged horse. Gallops on the ground, flies in the air, and is gone when its rider gets off. */
    public static final String TULPAR = "tulpar";
    /** Sun Wukong's somersault cloud, Baba Yaga's hut on chicken legs and Ra's barque: conjured mounts too. */
    public static final String CLOUD = "nation_cn_cloud", HUT = "nation_ru_hut", BARQUE = "nation_eg_sunboat";
    /** How big each is drawn (the models are built at 1/16 block per pixel) and where its back is, in blocks. */
    public static final float OWL_SCALE = 2.2F, DRAGON_SCALE = 3.4F;
    /** The dragon's seats: the steering rider, then three pairs behind him. */
    public static final int DRAGON_SEATS = 7;
    private static final EntityDataAccessor<String> KIND = SynchedEntityData.defineId(ClayMountEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> BOMB = SynchedEntityData.defineId(ClayMountEntity.class, EntityDataSerializers.BOOLEAN);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID maker;
    /** Made by a player: kept when he gets off. */
    private boolean byPlayer;
    private int life = 20 * 600;
    private boolean crumble;
    /** Who an NPC rider is circling, or null. */
    private LivingEntity circling;
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;
    private float lerpYRot, lerpXRot;

    public ClayMountEntity(EntityType<? extends ClayMountEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    /** A new mount of this kind under the rider, who is put on its back. */
    public static ClayMountEntity mount(ServerLevel level, String kind, LivingEntity rider) {
        ClayMountEntity mount = new ClayMountEntity(ModEntities.CLAY_MOUNT.get(), level);
        mount.entityData.set(KIND, kind);
        mount.refreshDimensions();
        mount.maker = rider.getUUID();
        mount.byPlayer = rider instanceof Player;
        mount.moveTo(rider.getX(), rider.getY(), rider.getZ(), rider.getYRot(), 0.0F);
        level.addFreshEntity(mount);
        rider.startRiding(mount, true);
        return mount;
    }

    public String kind() {
        return entityData.get(KIND);
    }

    public boolean isBomb() {
        return entityData.get(BOMB);
    }

    public boolean madeBy(Entity entity) {
        return entity != null && entity.getUUID().equals(maker);
    }

    /** Not clay: gone when its rider gets off, never saved. */
    public boolean conjured() {
        return kind().equals(TULPAR) || kind().equals(CLOUD) || kind().equals(HUT) || kind().equals(BARQUE);
    }

    public float modelScale() {
        return kind().equals(CLOUD) || kind().equals(BARQUE) ? 0.55F : kind().equals(HUT) ? 0.55F : kind().equals(TULPAR) ? 0.29F : kind().equals(DRAGON) ? DRAGON_SCALE : OWL_SCALE;
    }

    /** The top of its back, where the rider sits (owl: 17 px, dragon: 18 px, times the scale). */
    private double back() {
        return (kind().equals(CLOUD) || kind().equals(BARQUE) ? 18.0D : kind().equals(HUT) ? 196.0D : kind().equals(TULPAR) ? 122.0D : kind().equals(DRAGON) ? 18.0D : 17.0D) / 16.0D * modelScale();
    }

    public double blastRadius() {
        return kind().equals(DRAGON) ? 14.0D * 2 : 10.0D * 2;   // dragon x2: a quarter of x8 (user, 26 Nov)
    }

    public float blastDamage() {
        return kind().equals(DRAGON) ? 40.0F * 2 : 30.0F * 2;
    }

    /** The rider jumps clear and the mount flies on along this line, a bomb. */
    public void sendAsBomb(Vec3 direction) {
        entityData.set(BOMB, true);
        life = 100;
        Vec3 d = direction.normalize();
        setDeltaMovement(d.scale(kind().equals(DRAGON) ? 0.8D : 1.0D));
        setYRot((float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG));
        ejectPassengers();
    }

    public void circle(LivingEntity target) {
        circling = target;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        if (kind().equals(TULPAR)) return EntityDimensions.scalable(1.6F, 2.2F);
        if (kind().equals(CLOUD)) return EntityDimensions.scalable(1.8F, 0.6F);
        if (kind().equals(BARQUE)) return EntityDimensions.scalable(2.4F, 1.6F);
        if (kind().equals(HUT)) return EntityDimensions.scalable(2.4F, 4.0F);
        // the dragon's box reaches up to its back, so those standing on it stand on the box
        return kind().equals(DRAGON) ? EntityDimensions.scalable(5.0F, (float) (18.0D / 16.0D * DRAGON_SCALE)) : EntityDimensions.scalable(2.6F, 1.8F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key)) {
            refreshDimensions();
            setMaxUpStep(kind().equals(HUT) ? 2.1F : kind().equals(TULPAR) ? 1.1F : 0.0F);
        }
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof LivingEntity rider ? rider : null;
    }

    @Override
    public double getPassengersRidingOffset() {
        return back() + (kind().equals(CLOUD) || kind().equals(BARQUE) ? 0.35D : -0.15D);
    }

    @Override
    public boolean shouldRiderSit() {
        return !kind().equals(CLOUD) && !kind().equals(BARQUE);   // he stands on the cloud and on the deck
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return !isBomb() && getPassengers().size() < (kind().equals(DRAGON) ? DRAGON_SEATS : 1);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        Vec3 forward = Vec3.directionFromRotation(0.0F, getYRot()), side = Vec3.directionFromRotation(0.0F, getYRot() - 90.0F);
        double along = conjured() ? -0.1D : kind().equals(DRAGON) ? 1.4D : -0.3D, across = 0.0D;
        int seat = getPassengers().indexOf(passenger);
        if (kind().equals(DRAGON) && seat > 0) {   // pairs behind the one who steers
            along = 0.4D - (seat - 1) / 2 * 1.2D;
            across = seat % 2 == 1 ? 0.7D : -0.7D;
        }
        Vec3 at = forward.scale(along).add(side.scale(across));
        move.accept(passenger, getX() + at.x, getY() + getPassengersRidingOffset() + passenger.getMyRidingOffset(), getZ() + at.z);
    }

    @Override
    public net.minecraft.world.InteractionResult interact(Player player, net.minecraft.world.InteractionHand hand) {
        if (player.isSecondaryUseActive() || !canAddPassenger(player)) return net.minecraft.world.InteractionResult.PASS;
        if (!level().isClientSide) player.startRiding(this);
        return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean canBeCollidedWith() {
        return kind().equals(DRAGON) && !isBomb();   // a back to stand on
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!level().isClientSide) {
            DeidaraClanJutsuManager.landed(passenger);
            if (!isBomb() && (!byPlayer || conjured())) crumble = true;   // an NPC's clay falls apart without him; a player's waits
        }
    }

    @Override
    public void tick() {
        yRotO = getYRot();
        xRotO = getXRot();
        super.tick();
        tickLerp();
        if (isControlledByLocalInstance()) {
            if (getControllingPassenger() instanceof Player rider) steer(rider);
            else if (getControllingPassenger() != null) carry(getControllingPassenger());
            else if (!isBomb()) setDeltaMovement(getDeltaMovement().scale(0.8D));
            move(MoverType.SELF, getDeltaMovement());
        }
        carryStanding();
        if (level().isClientSide && kind().equals(TULPAR) && isVehicle()) hoofbeats();
        if (level() instanceof ServerLevel level) {
            if (isBomb()) {
                boolean struck = horizontalCollision || verticalCollision || --life <= 0 || !level.getEntitiesOfClass(LivingEntity.class,
                        getBoundingBox().inflate(0.6D), l -> l.isAlive() && !madeBy(l) && !(l instanceof Player p && p.isSpectator())).isEmpty();
                if (struck) {
                    explode(level);
                    discard();
                }
            } else if (conjured() ? crumble || !isVehicle() && tickCount > 40 : !byPlayer && (crumble || --life <= 0 || (!isVehicle() && tickCount > 40))) {
                discard();
            }
        }
    }

    /**
     * Those standing on the dragon's back go where it goes. Each side moves only its own: a player's client moves
     * him (the server takes his position from it), the server moves the rest.
     */
    private void carryStanding() {
        if (!canBeCollidedWith()) return;
        Vec3 moved = new Vec3(getX() - xo, getY() - yo, getZ() - zo);
        if (moved.lengthSqr() < 1.0E-6D) return;
        net.minecraft.world.phys.AABB box = getBoundingBox(), top = new net.minecraft.world.phys.AABB(box.minX, box.maxY - moved.y - 0.25D, box.minZ, box.maxX, box.maxY + 0.5D, box.maxZ);
        for (Entity standing : level().getEntities(this, top, e -> !e.isPassenger() && !(e instanceof ClayMountEntity) && !e.noPhysics)) {
            boolean mine = level().isClientSide ? standing instanceof Player p && p.isLocalPlayer() : !(standing instanceof Player);
            if (mine) standing.setPos(standing.getX() + moved.x, standing.getY() + moved.y, standing.getZ() + moved.z);
        }
    }

    /** Katsu!, or it struck something: its blast (the rider, if any, is thrown clear and spared as its maker). */
    public void explode(ServerLevel level) {
        Entity owner = maker == null ? null : level.getEntity(maker);
        DeidaraClanJutsuManager.blast(level, owner, position().add(0, 1, 0), blastRadius(), blastDamage());
        discard();
    }

    /** A player on its back: forward flies where he looks, back slows it, sprint is faster. */
    private void steer(Player rider) {
        setYRot(rider.getYRot());
        if (kind().equals(HUT)) {   // it strides over the ground and jumps nowhere
            Vec3 way = Vec3.directionFromRotation(0.0F, rider.getYRot()).scale(Math.max(-0.4D, rider.zza) * (rider.isSprinting() ? 0.62D : 0.42D))
                    .add(Vec3.directionFromRotation(0.0F, rider.getYRot() - 90.0F).scale(rider.xxa * 0.2D));
            Vec3 now = getDeltaMovement();
            setDeltaMovement(now.x * 0.7D + way.x * 0.3D, onGround() ? -0.08D : Math.max(-1.5D, now.y - 0.08D), now.z * 0.7D + way.z * 0.3D);
            setXRot(0.0F);
            return;
        }
        float speed = kind().equals(CLOUD) ? 1.25F : kind().equals(TULPAR) ? 1.0F : kind().equals(DRAGON) ? 0.62F : 0.85F;
        if (rider.isSprinting()) speed *= 1.4F;
        Vec3 look = rider.getLookAngle(), side = Vec3.directionFromRotation(0.0F, rider.getYRot() - 90.0F);
        Vec3 wanted = look.scale(Math.max(-0.4D, rider.zza) * speed).add(side.scale(rider.xxa * speed * 0.4D));
        setDeltaMovement(getDeltaMovement().scale(0.85D).add(wanted.scale(0.15D)));
        setXRot(rider.zza > 0 ? Mth.clamp(rider.getXRot() * 0.5F, -30.0F, 30.0F) : 0.0F);
    }

    /** Tulpar and the others: ground under its hooves (the same answer on every side). */
    public boolean grounded() {
        return !level().noCollision(this, getBoundingBox().move(0, -0.35D, 0));
    }

    private void hoofbeats() {
        boolean ground = grounded();
        if (tickCount % (ground ? 6 : 22) != 0 || ground && new Vec3(getX() - xo, 0, getZ() - zo).lengthSqr() < 0.01D) return;
        level().playLocalSound(getX(), getY(), getZ(), ground ? net.minecraft.sounds.SoundEvents.HORSE_GALLOP : net.minecraft.sounds.SoundEvents.PHANTOM_FLAP,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.7F, ground ? 1.0F : 0.7F, false);
    }

    /** Deidara the NPC on its back: round and above the one he fights, 9 blocks out and 7 up. */
    private void carry(LivingEntity rider) {
        Vec3 desired;
        if (circling != null && circling.isAlive()) {
            double angle = level().getGameTime() * 0.03D + getId();
            desired = circling.position().add(Math.cos(angle) * 9.0D, 7.0D, Math.sin(angle) * 9.0D);
        } else {
            desired = position();
        }
        Vec3 move = desired.subtract(position()).scale(0.12D);
        if (move.length() > 0.6D) move = move.normalize().scale(0.6D);
        setDeltaMovement(move);
        if (move.horizontalDistanceSqr() > 0.001D) setYRot((float) (Mth.atan2(-move.x, move.z) * Mth.RAD_TO_DEG));
    }

    private void tickLerp() {
        if (isControlledByLocalInstance()) {
            lerpSteps = 0;
            syncPacketPositionCodec(getX(), getY(), getZ());
        }
        if (lerpSteps > 0) {
            double x = getX() + (lerpX - getX()) / lerpSteps, y = getY() + (lerpY - getY()) / lerpSteps, z = getZ() + (lerpZ - getZ()) / lerpSteps;
            setYRot(getYRot() + (float) Mth.wrapDegrees(lerpYRot - getYRot()) / lerpSteps);
            setXRot(getXRot() + (lerpXRot - getXRot()) / lerpSteps);
            lerpSteps--;
            setPos(x, y, z);
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYRot = yRot;
        lerpXRot = xRot;
        // The tracker updates every tick. Keep remote riders and standing passengers aligned with the mount.
        lerpSteps = 1;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, OWL);
        entityData.define(BOMB, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Kind")) entityData.set(KIND, tag.getString("Kind"));
        if (tag.hasUUID("Maker")) maker = tag.getUUID("Maker");
        byPlayer = tag.getBoolean("ByPlayer");
        refreshDimensions();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("Kind", kind());
        if (maker != null) tag.putUUID("Maker", maker);
        tag.putBoolean("ByPlayer", byPlayer);
    }

    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(kind().equals(DRAGON) ? 7.0D : 5.0D);   // the wings reach far past its box
    }

    @Override
    public boolean shouldBeSaved() {
        return byPlayer && !isBomb() && !conjured();   // a player's mount waits in the world; an NPC's and a bomb do not
    }

    @Override
    public boolean isPickable() {
        return !isBomb();   // right-click to ride
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "fly", conjured() ? 5 : 0, state -> state.setAndContinue(RawAnimation.begin().thenLoop(
                "animation." + kind() + (!conjured() || !kind().equals(HUT) && !grounded() ? ".fly" : new Vec3(getX() - xo, 0, getZ() - zo).lengthSqr() > 0.004D ? ".run" : ".idle")))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
