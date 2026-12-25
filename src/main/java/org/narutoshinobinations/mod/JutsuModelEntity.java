package org.narutoshinobinations.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Deidara's clay shown as an animated 3D model (GeckoLib, assets-source/summons/deidara_models.py): the C1 birds and C2
 * dragons riding on their projectiles nose first, the clay clone running, the C3 statue falling, the buried dolls, the
 * C4 giant and every blast. It follows its entity (or stands where it was put), touches nothing, and goes when that does.
 */
public class JutsuModelEntity extends Entity implements GeoEntity {
    /** C1 birds, C2's small dragons, C3 statue, the buried dolls (the C3 model, small), the blast, C4 and the clone (one giant model). */
    public static final String CLAY_BIRD = "clay_bird", CLAY_C3 = "clay_c3", CLAY_MINE = "clay_mine", CLAY_BLAST = "clay_blast",
            CLAY_DRAGON = "clay_dragon", CLAY_C4 = "clay_c4", CLAY_CLONE = "clay_clone", CLAY_RAIN_BOMB = "clay_rain_bomb";
    public static final int CLAY_BLAST_TICKS = 24;
    private static final EntityDataAccessor<String> KIND = SynchedEntityData.defineId(JutsuModelEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> FOLLOW = SynchedEntityData.defineId(JutsuModelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(JutsuModelEntity.class, EntityDataSerializers.FLOAT);
    /** C4: the one it is drawn as (a player's own skin), or -1 for the clay model. */
    private static final EntityDataAccessor<Integer> LOOKS = SynchedEntityData.defineId(JutsuModelEntity.class, EntityDataSerializers.INT);
    /** Hyoton: a model that moves itself, the same way on both sides, so it glides instead of stuttering (user, 26 Nov). */
    private static final EntityDataAccessor<org.joml.Vector3f> MOTION = SynchedEntityData.defineId(JutsuModelEntity.class, EntityDataSerializers.VECTOR3);
    /** Orbit: centre (with the height), and radius / start angle / radians per tick; ORBIT_T0 the game time of the start angle. */
    private static final EntityDataAccessor<org.joml.Vector3f> ORBIT_CENTER = SynchedEntityData.defineId(JutsuModelEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<org.joml.Vector3f> ORBIT = SynchedEntityData.defineId(JutsuModelEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> ORBIT_T0 = SynchedEntityData.defineId(JutsuModelEntity.class, EntityDataSerializers.INT);
    /** Kaguya's Hair Bind: the one the hair grows from (drawn as one lock from her to the one this model is on), or -1. */
    private static final EntityDataAccessor<Integer> TETHER = SynchedEntityData.defineId(JutsuModelEntity.class, EntityDataSerializers.INT);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int life = 200;
    private float iceHealth;
    private float shownRadius = -1;
    private boolean clayArmed;
    private Vec3 clayLerpTarget;

    public JutsuModelEntity(EntityType<? extends JutsuModelEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** The model of this kind on an entity (a projectile it rides, or someone burning), for at most life ticks. */
    public static JutsuModelEntity on(ServerLevel level, String kind, Entity follow, float scale, int life) {
        JutsuModelEntity e = new JutsuModelEntity(ModEntities.JUTSU_MODEL.get(), level);
        e.entityData.set(KIND, kind);
        e.entityData.set(FOLLOW, follow.getId());
        e.entityData.set(SCALE, scale);
        e.life = life;
        e.setPos(follow.position());
        e.faceAlong(follow.getDeltaMovement());
        level.addFreshEntity(e);
        return e;
    }

    /** The model standing at a spot (a blast, a buried doll), for life ticks. */
    /** A still model turned to point along dir (a flier's facing, without its flight). */
    public static JutsuModelEntity facing(ServerLevel level, String kind, Vec3 at, Vec3 dir, float scale, int life) {
        JutsuModelEntity e = new JutsuModelEntity(ModEntities.JUTSU_MODEL.get(), level);
        e.entityData.set(KIND, kind);
        e.entityData.set(SCALE, scale);
        e.life = life;
        e.setPos(at);
        e.faceAlong(dir.normalize());   // turned before it is sent, so the first frame already points the right way
        e.yRotO = e.getYRot();
        e.xRotO = e.getXRot();
        level.addFreshEntity(e);
        return e;
    }

    public static JutsuModelEntity at(ServerLevel level, String kind, Vec3 at, float scale, int life) {
        JutsuModelEntity e = new JutsuModelEntity(ModEntities.JUTSU_MODEL.get(), level);
        e.entityData.set(KIND, kind);
        e.entityData.set(SCALE, scale);
        e.life = life;
        e.setPos(at);
        e.setYRot(level.random.nextFloat() * 360.0F);
        level.addFreshEntity(e);
        return e;
    }

    /** A model that flies on by itself at this velocity per tick (both sides move it: no position snapping). */
    public static JutsuModelEntity flying(ServerLevel level, String kind, Vec3 at, Vec3 velocity, float scale, int life) {
        JutsuModelEntity e = new JutsuModelEntity(ModEntities.JUTSU_MODEL.get(), level);
        e.entityData.set(KIND, kind);
        e.entityData.set(SCALE, scale);
        e.entityData.set(MOTION, new org.joml.Vector3f((float) velocity.x, (float) velocity.y, (float) velocity.z));
        e.life = life;
        e.setPos(at);
        e.faceAlong(velocity);
        e.yRotO = e.getYRot();
        e.xRotO = e.getXRot();
        level.addFreshEntity(e);
        return e;
    }

    /** A model circling a centre (y = its height), computed from game time on both sides. */
    public static JutsuModelEntity orbiting(ServerLevel level, String kind, Vec3 center, double radius, double angle,
                                            double perTick, float scale, int life) {
        JutsuModelEntity e = new JutsuModelEntity(ModEntities.JUTSU_MODEL.get(), level);
        e.entityData.set(KIND, kind);
        e.entityData.set(SCALE, scale);
        e.entityData.set(ORBIT_CENTER, new org.joml.Vector3f((float) center.x, (float) center.y, (float) center.z));
        e.entityData.set(ORBIT, new org.joml.Vector3f((float) radius, (float) angle, (float) perTick));
        e.entityData.set(ORBIT_T0, (int) level.getGameTime());
        e.life = life;
        e.shownRadius = (float) radius;
        e.setPos(e.orbitPosition((float) radius));
        e.faceAlong(e.orbitCenter().subtract(e.position()).multiply(1, 0, 1));
        e.yRotO = e.getYRot();
        level.addFreshEntity(e);
        return e;
    }

    /** Models worn on someone, turned with their body (Hyoton wings, Kinshiki's ring). */
    private boolean bodyFacing() {
        return kind().equals(HyotonManager.WINGS) || kind().equals("kinshiki_ring") || kind().equals("ots_avatar") || kind().startsWith("turk_nazar")
                || kind().startsWith("nation_") && !flier();
    }

    /** The nation clans' models that point where they fly; the rest of them stand or are worn (assets-source/nations). */
    private boolean flier() {
        return switch (kind()) {
            case "nation_ps_leaf", "nation_ps_anka", "nation_en_arrow", "nation_ru_needle", "nation_cn_azure", "nation_eg_sunbolt", "nation_ir_arash", "nation_gr_bolt", "nation_kr_foxfire", "nation_kr_cannonball" -> true;
            default -> false;
        };
    }

    /** Height of a flying model's middle in blocks at scale 1: it is lowered by this and pitches about it. */
    public double middle() {
        return switch (kind()) {
            case "nation_cn_azure" -> 4.75D;
            case "nation_ps_anka" -> 4.6D;
            default -> 0.5D;
        };
    }

    public boolean lowered() {
        return flier() || kind().equals(STAFF);
    }

    /** Sun Wukong's staff: its scale is its length in blocks, and it points where its holder looks. */
    public static final String STAFF = "nation_cn_staff";

    /** Koschei's egg: whoever strikes it hard enough breaks it. */
    static final String EGG = "nation_ru_egg";

    /** Drawn instead of the one who wears it. */
    public boolean hidesWearer() {
        return switch (kind()) {
            case "nation_cn_stone", "nation_cn_fly", "nation_es_cid", "nation_mx_jaguar" -> true;
            default -> false;
        };
    }

    /** A growing model (the staff). */
    void scale(float scale) {
        entityData.set(SCALE, scale);
    }

    /** A flying model through a Dimension Gate (OtsutsukiPortal): its motion turned this much about the vertical. */
    public void turnMotion(float radians) {
        org.joml.Vector3f m = entityData.get(MOTION);
        Vec3 v = new Vec3(m.x(), m.y(), m.z()).yRot(radians);
        entityData.set(MOTION, new org.joml.Vector3f((float) v.x, (float) v.y, (float) v.z));
        faceAlong(v);
    }

    /** A worn model kept on while its wearer still wants it (Kinshiki's ring): at least this many ticks more. */
    public void keepAlive(int ticks) {
        life = Math.max(life, ticks);
    }

    public boolean orbits() {
        return entityData.get(ORBIT).x() > 0;
    }

    public Vec3 orbitCenter() {
        org.joml.Vector3f c = entityData.get(ORBIT_CENTER);
        return new Vec3(c.x(), c.y(), c.z());
    }

    /** Shrink or widen the circle; the client eases into it. */
    public void setOrbitRadius(double radius) {
        org.joml.Vector3f o = entityData.get(ORBIT);
        if (Math.abs(o.x() - radius) > 1.0E-3) entityData.set(ORBIT, new org.joml.Vector3f((float) radius, o.y(), o.z()));
    }

    private Vec3 orbitPosition(float radius) {
        org.joml.Vector3f o = entityData.get(ORBIT);
        double angle = o.y() + o.z() * (level().getGameTime() - entityData.get(ORBIT_T0));
        Vec3 c = orbitCenter();
        return c.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
    }

    static JutsuModelEntity fallingClay(ServerLevel level, String kind, Vec3 position, float scale, int life) {
        JutsuModelEntity clay = new JutsuModelEntity(ModEntities.JUTSU_MODEL.get(), level);
        clay.entityData.set(KIND, kind);
        clay.entityData.set(SCALE, scale);
        clay.life = life;
        clay.setPos(position);
        clay.setYRot(level.random.nextFloat() * 360.0F);
        return level.addFreshEntity(clay) ? clay : null;
    }

    boolean isFallingClay() {
        return kind().equals(CLAY_MINE) || kind().equals(CLAY_RAIN_BOMB);
    }

    boolean clayArmed() {
        return clayArmed;
    }

    private void tickFallingClay() {
        if (level().isClientSide) {
            if (clayLerpTarget != null) {
                setPos(clayLerpTarget);
                clayLerpTarget = null;
            }
            return;
        }
        if (getY() < level().getMinBuildHeight() - 8) {
            discard();
            return;
        }
        if (clayArmed) return;
        Vec3 velocity = new Vec3(0, Math.max(-3.0D, getDeltaMovement().y - 0.08D), 0);
        Vec3 end = position().add(velocity);
        var hit = level().clip(new ClipContext(position(), end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() == HitResult.Type.BLOCK) {
            setPos(hit.getLocation().add(0, 0.01D, 0));
            setDeltaMovement(Vec3.ZERO);
            clayArmed = true;
        } else {
            setDeltaMovement(velocity);
            setPos(end);
        }
    }

    public Entity clayProjectile() {
        if (!kind().startsWith("clay_")) return null;
        Entity entity = level().getEntity(entityData.get(FOLLOW));
        return entity instanceof NinjaTechniqueProjectileEntity projectile && projectile.flowPicture() ? projectile : null;
    }

    public void lookLike(Entity maker) {
        entityData.set(LOOKS, maker instanceof net.minecraft.world.entity.player.Player ? maker.getId() : -1);
    }

    /** The id of the player it is drawn as, or -1. */
    public int looksLikeId() {
        return entityData.get(LOOKS);
    }

    /** The player it is drawn as, or null. */
    public Entity looksLike() {
        int id = entityData.get(LOOKS);
        return id < 0 ? null : level().getEntity(id);
    }

    public boolean follows(Entity entity) {
        return entityData.get(FOLLOW) == entity.getId();
    }

    /** A new flight velocity per tick for a flier (both sides fly it on from here; the thrown shield's homing). */
    public void steer(Vec3 v) {
        entityData.set(MOTION, new org.joml.Vector3f((float) v.x, (float) v.y, (float) v.z));
        if (v.lengthSqr() > 1.0E-4) faceAlong(v);
    }

    public Vec3 motion() {
        org.joml.Vector3f m = entityData.get(MOTION);
        return new Vec3(m.x(), m.y(), m.z());
    }

    /** The one it is on, or null. */
    public JutsuModelEntity tether(Entity from) {
        entityData.set(TETHER, from.getId());
        return this;
    }

    public Entity tethered() {
        int id = entityData.get(TETHER);
        return id < 0 ? null : level().getEntity(id);
    }

    public Entity followed() {
        int follow = entityData.get(FOLLOW);
        return follow < 0 ? null : level().getEntity(follow);
    }

    /** Endless Winter snows over its whole 128-block reach; the big mirror dome is seen from afar. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        String kind = kind();
        if (kind.equals(CLAY_BLAST)) {   // a big blast is seen from far off
            double range = scale() + 64.0D;
            return distance < range * range;
        }
        if (kind.startsWith("turk_")) return distance < 128.0D * 128.0D;
        if (kind.startsWith("nation_")) {   // the great sanctuary's arches are hundreds of blocks tall
            double range = Math.max(128.0D, 16.0D * scale());
            return distance < range * range;
        }
        if (kind.startsWith("ots_")) return distance < 256.0D * 256.0D;
        if (!kind.startsWith("hyoton_")) return super.shouldRenderAtSqrDistance(distance);
        double reach = kind.equals(HyotonManager.WINTER) ? 140 : 96;
        return distance < reach * reach;
    }

    /** The geometry and texture it is drawn with (the buried dolls are small C3 statues, the clone a small C4). */
    public String model() {
        return isFallingClay() ? CLAY_C3 : kind().equals(CLAY_CLONE) ? CLAY_C4 : kind();
    }

    public String kind() {
        return entityData.get(KIND);
    }

    public float scale() {
        return entityData.get(SCALE);
    }

    void faceAlong(Vec3 v) {
        if (v.lengthSqr() < 1.0E-4D) return;
        setYRot((float) (Mth.atan2(-v.x, v.z) * Mth.RAD_TO_DEG));
        setXRot((float) (-Mth.atan2(v.y, v.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    @Override
    public void tick() {
        yRotO = getYRot();
        xRotO = getXRot();
        super.tick();
        int follow = entityData.get(FOLLOW);
        Entity followed = follow < 0 ? null : level().getEntity(follow);
        if (isFallingClay()) {
            tickFallingClay();
        } else if (follow < 0) {
            if (orbits()) {   // circling: same formula on both sides, the client easing a changed radius
                float target = entityData.get(ORBIT).x();
                shownRadius = shownRadius < 0 || !level().isClientSide ? target : shownRadius + (target - shownRadius) * 0.15F;
                setPos(orbitPosition(shownRadius));
                faceAlong(orbitCenter().subtract(position()).multiply(1, 0, 1));
            } else {
                org.joml.Vector3f m = entityData.get(MOTION);
                if (m.lengthSquared() > 0) setPos(position().add(m.x(), m.y(), m.z()));   // flying on by itself
            }
        } else if (followed != null && followed.isAlive()) {
            setPos(followed.position());
            if (kind().equals(STAFF)) {
                setYRot(followed.getYRot());
                setXRot(followed.getXRot());
            } else if (bodyFacing()) {
                setYRot(followed instanceof net.minecraft.world.entity.LivingEntity living ? living.yBodyRot : followed.getYRot());
                setXRot(0);
            } else {
                faceAlong(followed.getDeltaMovement());
            }
            if (kind().equals(CLAY_CLONE)) setXRot(0.0F);   // he runs upright
        } else if (!level().isClientSide) {
            discard();
            return;
        }
        updateIceBounds();
        if (!level().isClientSide && !(isFallingClay() && life == -1) && --life <= 0) discard();
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, CLAY_BLAST);
        entityData.define(FOLLOW, -1);
        entityData.define(SCALE, 1.0F);
        entityData.define(LOOKS, -1);
        entityData.define(MOTION, new org.joml.Vector3f());
        entityData.define(ORBIT_CENTER, new org.joml.Vector3f());
        entityData.define(ORBIT, new org.joml.Vector3f());
        entityData.define(ORBIT_T0, 0);
        entityData.define(TETHER, -1);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        double radius = switch (kind()) {
            case HyotonManager.WINTER -> 136;
            case HyotonManager.WINGS -> 4.5;
            case "turk_demir_dag", "turk_demir_dag_erimis", "turk_tug", "turk_nazar", "turk_nazar_catlak" -> 14;
            case "turk_kurt" -> 9;
            case "turk_ok" -> 6;
            case "kaguya_dust", "kaguya_dust_lump" -> 6;   // the ash rises and drifts
            case "nation_cn_azure" -> 25;
            case STAFF -> 2;
            default -> kind().startsWith("nation_") ? 14 : kind().startsWith("ots_") ? 3 : 2;
        };
        return getBoundingBox().inflate(radius * scale());
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    /** Ice that stands until it is broken: this much damage (fire counts 2.5x). */
    void setIceHealth(float health) {
        iceHealth = health;
        updateIceBounds();
    }

    float iceHealth() {
        return iceHealth;
    }

    /** Damage to the ice; returns true when it shatters. */
    boolean damageIce(float amount) {
        if (isRemoved() || iceHealth <= 0 || amount <= 0) return false;
        iceHealth -= amount;
        boolean broken = iceHealth <= 0;
        level().playSound(null, blockPosition(), broken ? net.minecraft.sounds.SoundEvents.GLASS_BREAK
                : net.minecraft.sounds.SoundEvents.GLASS_HIT, net.minecraft.sounds.SoundSource.PLAYERS, broken ? 1.3F : 1.0F, 1.15F);
        if (broken) discard();
        return broken;
    }

    /** Fire release (any fire damage or a fire jutsu's projectile) melts Hyoton ice 2.5 times faster. */
    static boolean isFire(DamageSource source) {
        Entity direct = source.getDirectEntity();
        return source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) || direct instanceof HomingFireballEntity
                || direct instanceof FireDragonProjectileEntity || direct instanceof FireNovaShardEntity
                || direct != null && direct.isOnFire() && !(direct instanceof net.minecraft.world.entity.LivingEntity);
    }

    void updateIceBounds() {
        if (isPickable()) {
            boolean prison = kind().equals(HyotonManager.PRISON);
            double radius = prison ? 1.35 * scale() : 1.15 * scale();   // the mirror: a 2.25 x 3.25 panel
            setBoundingBox(new net.minecraft.world.phys.AABB(getX() - radius, getY(), getZ() - radius,
                    getX() + radius, getY() + (prison ? 2.55 : 3.25) * scale(), getZ() + radius));
        }
    }

    @Override
    public boolean isPickable() {
        return kind().equals(HyotonManager.PRISON) || kind().equals(HyotonManager.MIRROR) || kind().equals(EGG);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isPickable() && !level().isClientSide && amount > 0 && iceHealth > 0
                && (source.getEntity() instanceof net.minecraft.world.entity.LivingEntity || source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION) || isFire(source))) {
            damageIce(isFire(source) ? amount * 2.5F : amount);
            return true;
        }
        return super.hurt(source, amount);
    }

    /** A model that moves itself ignores the server's position updates (they only lag behind its own motion). */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        if (isFallingClay()) {   // Deidara's falling clay takes the server's place at once
            clayLerpTarget = new Vec3(x, y, z);
            return;
        }
        if (orbits() || entityData.get(MOTION).lengthSquared() > 0) return;
        super.lerpTo(x, y, z, yRot, xRot, steps, teleport);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "loop", 0, state -> {
            if (kind().startsWith("hyoton_") || kind().startsWith("kinshiki_") || kind().startsWith("kaguya_") || kind().startsWith("ots_") || kind().startsWith("turk_") || kind().startsWith("nation_")) {
                if (kind().equals("nation_mx_jaguar") && followed() instanceof net.minecraft.world.entity.LivingEntity wearer && !wearer.walkAnimation.isMoving())
                    return state.setAndContinue(RawAnimation.begin().thenLoop("animation.nation_mx_jaguar.idle"));
                return state.setAndContinue(RawAnimation.begin().thenPlay("animation." + kind() + ".active"));
            }
            if (isFallingClay()) return software.bernie.geckolib.core.object.PlayState.STOP;   // a doll lying still
            if (kind().equals(CLAY_BLAST)) return state.setAndContinue(RawAnimation.begin().thenPlay("animation.clay_blast.burst"));
            if (kind().equals(CLAY_C4)) return state.setAndContinue(RawAnimation.begin().thenPlay("animation.clay_c4.swell"));
            return state.setAndContinue(RawAnimation.begin().thenLoop(switch (kind()) {
                case CLAY_BIRD -> "animation.clay_bird.fly";
                case CLAY_C3 -> "animation.clay_c3.fall";
                case CLAY_DRAGON -> "animation.clay_dragon.fly";
                default -> "animation.clay_c4.run";
            }));
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
