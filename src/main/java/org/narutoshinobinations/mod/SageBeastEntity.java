package org.narutoshinobinations.mod;

import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The great beasts of the three sage lands: the toads of Mount Myoboku, the snakes of Ryuchi Cave and the slugs of
 * Shikkotsu Forest. For now they only live in the world (spawn eggs): they wander and watch. Contracts, summoning
 * and sage training come later. Models: assets-source/summons.
 */
public class SageBeastEntity extends PathfinderMob implements GeoEntity {
    public enum Family { TOAD, SNAKE, SLUG }

    public enum Kind {
        GAMABUNTA("gamabunta", Family.TOAD, 7.0F, 900.0D, 8.0F, 7.0F, 0x9B3B2A, 0x2B2F6B),
        GAMAKICHI("gamakichi", Family.TOAD, 2.4F, 240.0D, 2.8F, 2.5F, 0xE8862A, 0x3F4FB0),
        GAMAKEN("gamaken", Family.TOAD, 6.5F, 800.0D, 7.5F, 6.5F, 0xB0457A, 0x1D1E22),
        GAMAHIRO("gamahiro", Family.TOAD, 6.5F, 800.0D, 7.5F, 6.5F, 0x3F8F8A, 0xD8B24A),
        FUKASAKU("fukasaku", Family.TOAD, 0.55F, 80.0D, 0.7F, 0.6F, 0x6FA05A, 0xECEBE4),
        SHIMA("shima", Family.TOAD, 0.55F, 80.0D, 0.7F, 0.6F, 0x7FA86A, 0x9A6FC0),
        MANDA("manda", Family.SNAKE, 5.5F, 900.0D, 5.0F, 3.2F, 0x5A3F8A, 0x1D1E22),
        AODA("aoda", Family.SNAKE, 4.5F, 700.0D, 4.2F, 2.8F, 0x3F6FB0, 0xE8C53A),
        WHITE_SNAKE_SAGE("white_snake_sage", Family.SNAKE, 6.5F, 1200.0D, 5.5F, 3.6F, 0xECEBE4, 0x8F1D22),
        OGAMA("ogama", Family.TOAD, 4.5F, 2000.0D, 6.0F, 5.0F, 0x8A9A6A, 0x6E5A3A),
        RYUCHI_SNAKE("ryuchi_snake", Family.SNAKE, 1.3F, 40.0D, 1.4F, 0.9F, 0x6A3F9A, 0xB8F04A),
        KATSUYU("katsuyu", Family.SLUG, 6.0F, 1000.0D, 5.0F, 5.0F, 0xF1F0EA, 0x3F6FD0),
        KATSUYU_SMALL("katsuyu_small", Family.SLUG, 0.9F, 60.0D, 0.8F, 0.8F, 0xF1F0EA, 0x6F9FE0);

        private final String key;
        private final Family family;
        private final float scale;
        private final double health;
        private final float width;
        private final float height;
        private final int eggBase;
        private final int eggSpots;

        Kind(String key, Family family, float scale, double health, float width, float height, int eggBase, int eggSpots) {
            this.key = key;
            this.family = family;
            this.scale = scale;
            this.health = health;
            this.width = width;
            this.height = height;
            this.eggBase = eggBase;
            this.eggSpots = eggSpots;
        }

        public String key() { return key; }
        public Family family() { return family; }
        public float scale() { return scale; }
        public double health() { return health; }
        public float width() { return width; }
        public float height() { return height; }
        public int eggBase() { return eggBase; }
        public int eggSpots() { return eggSpots; }
    }

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.summon.idle");
    private static final RawAnimation PERCH = RawAnimation.begin().thenLoop("animation.summon.perch");   // on somebody's shoulder
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.summon.walk");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.summon.attack");

    private final Kind kind;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public SageBeastEntity(EntityType<? extends SageBeastEntity> type, Level level, Kind kind) {
        super(type, level);
        this.kind = kind;
        if (kind == Kind.RYUCHI_SNAKE) {   // Ryuchi's guards: they bite whoever comes without the snakes' contract (PLAN_SENJUTSU.md 9b)
            goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.MeleeAttackGoal(this, 1.35D, true));
            targetSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                    p -> p instanceof net.minecraft.server.level.ServerPlayer sp && SnakePath.stranger(sp)));
            return;   // they come and go with the land
        }
        setPersistenceRequired();
        setMaxUpStep(kind.scale() >= 4.0F ? 2.5F : 1.0F);
    }

    public Kind kind() { return kind; }

    // ---- a summoned beast (PLAN_SENJUTSU.md part 10): it follows its summoner, leaves when its time is up, and can grow
    private static final EntityDataAccessor<Float> GROWTH = SynchedEntityData.defineId(SageBeastEntity.class, EntityDataSerializers.FLOAT);
    private UUID owner;
    private long until;

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(GROWTH, 1.0F);
    }

    /** Size on top of the kind's own scale: Gamakichi grows with the bond (1 = as modelled). */
    public float growth() {
        return entityData.get(GROWTH);
    }

    public void setGrowth(float growth) {
        entityData.set(GROWTH, growth);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (GROWTH.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return super.getDimensions(pose).scale(growth());
    }

    public UUID owner() {
        return owner;
    }

    /** Summoned by this player for this many ticks (0: for good). */
    public void summon(Player by, int ticks) {
        summon(by.getUUID(), ticks);
    }

    void summon(UUID by, int ticks) {
        owner = by;
        until = ticks > 0 ? level().getGameTime() + ticks : 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (kind == Kind.RYUCHI_SNAKE && !level().isClientSide && tickCount % 20 == 0 && getTarget() instanceof net.minecraft.server.level.ServerPlayer p
                && !SnakePath.stranger(p)) setTarget(null);
        if (!level().isClientSide && until > 0 && level().getGameTime() > until) {
            level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.PUFFER_FISH_BLOW_UP, net.minecraft.sounds.SoundSource.NEUTRAL, 1.0F, 0.6F);
            discard();   // back home, in a puff
        }
    }

    /** Fukasaku on the left shoulder, Shima on the right, facing where the body faces (4a). */
    @Override
    public void rideTick() {
        super.rideTick();
        if (getVehicle() instanceof Player p && (kind == Kind.FUKASAKU || kind == Kind.SHIMA)) {
            double side = kind == Kind.FUKASAKU ? 0.52D : -0.52D;
            double yaw = Math.toRadians(p.yBodyRot);
            setPos(p.getX() + Math.cos(yaw) * side, p.getY() + (p.isCrouching() ? 1.12D : 1.45D), p.getZ() + Math.sin(yaw) * side);
            setYRot(p.yBodyRot);
            yBodyRot = yHeadRot = p.yBodyRot;
        } else if (getVehicle() instanceof net.minecraft.world.entity.LivingEntity host && kind == Kind.KATSUYU_SMALL) {   // over the right shoulder, on a player and a ninja alike
            double yaw = Math.toRadians(host.yBodyRot);
            setPos(host.getX() - Math.cos(yaw) * 0.36D, host.getY() + host.getBbHeight() * (host.isCrouching() ? 0.62D : 0.78D), host.getZ() - Math.sin(yaw) * 0.36D);
            setYRot(host.yBodyRot);
            yBodyRot = yHeadRot = host.yBodyRot;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) tag.putUUID("NsnOwner", owner);
        tag.putLong("NsnUntil", until);
        tag.putFloat("NsnGrowth", growth());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        owner = tag.hasUUID("NsnOwner") ? tag.getUUID("NsnOwner") : null;
        until = tag.getLong("NsnUntil");
        if (tag.contains("NsnGrowth")) setGrowth(tag.getFloat("NsnGrowth"));
    }

    /** Keeps near the summoner: walks back past 6 blocks, jumps to them past 24. */
    private final class FollowOwner extends Goal {
        FollowOwner() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private Player target() {
            return owner == null ? null : level().getPlayerByUUID(owner);
        }

        @Override
        public boolean canUse() {
            Player p = target();
            return p != null && distanceToSqr(p) > 36;
        }

        @Override
        public void tick() {
            Player p = target();
            if (p == null) return;
            if (distanceToSqr(p) > 576) teleportTo(p.getX() + 1, p.getY(), p.getZ() + 1);
            else getNavigation().moveTo(p, 1.2D);
        }
    }

    public static AttributeSupplier.Builder createAttributes(Kind kind) {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, kind.health())
                .add(Attributes.MOVEMENT_SPEED, kind.family() == Family.SLUG ? 0.14D : kind == Kind.RYUCHI_SNAKE ? 0.28D : 0.22D)
                .add(Attributes.KNOCKBACK_RESISTANCE, kind.scale() >= 4.0F ? 1.0D : 0.3D)
                .add(Attributes.ARMOR, kind.scale() >= 4.0F ? 12.0D : 2.0D).add(Attributes.ATTACK_DAMAGE, kind == Kind.RYUCHI_SNAKE ? 4.0D : 6.0D).add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new FollowOwner());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return kind == Kind.RYUCHI_SNAKE;
    }

    /** A Ryuchi snake's bite: the attack animation and a little poison. */
    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            triggerAnim("action", "attack");
            if (target instanceof net.minecraft.world.entity.LivingEntity living)
                living.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 100, 0));
        }
        return hit;
    }

    /** The Great Toad Sage cannot be hurt. */
    @Override
    public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) {
        return kind == Kind.OGAMA && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(source);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 5, state -> state.setAndContinue(isPassenger() && kind.family() != Family.SNAKE ? PERCH : state.isMoving() ? WALK : IDLE)));
        controllers.add(new AnimationController<>(this, "action", 2, state -> PlayState.CONTINUE).triggerableAnim("attack", ATTACK));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
