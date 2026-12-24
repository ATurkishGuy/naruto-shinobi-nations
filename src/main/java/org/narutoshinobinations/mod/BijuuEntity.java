package org.narutoshinobinations.mod;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Wild legacy boss and owner-linked full-transformation avatar. */
public final class BijuuEntity extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> TYPE = SynchedEntityData.defineId(BijuuEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(BijuuEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> AVATAR = SynchedEntityData.defineId(BijuuEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> BERSERK = SynchedEntityData.defineId(BijuuEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> FORM_STAGE = SynchedEntityData.defineId(BijuuEntity.class, EntityDataSerializers.INT);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.bijuu.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.bijuu.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.bijuu.run");
    private static final RawAnimation BITE = RawAnimation.begin().thenPlay("animation.bijuu.attack_bite");
    private static final RawAnimation SLAM = RawAnimation.begin().thenPlay("animation.bijuu.attack_slam");
    private static final RawAnimation BOMB_CHARGE = RawAnimation.begin().thenLoop("animation.bijuu.bomb_charge");
    private static final RawAnimation BOMB_FIRE = RawAnimation.begin().thenPlay("animation.bijuu.bomb_fire");
    /** One blow after the other: right claw, left claw, jaws, both paws, the tails over the back. */
    static final String[] STRIKES = {"primary", "secondary", "bite", "slam", "special"};
    /** Ticks into the bomb movement at which the ball leaves the mouth. */
    private static final int BOMB_RELEASE = 21;
    private static final RawAnimation PRIMARY = RawAnimation.begin().thenPlay("animation.bijuu.attack_primary");
    private static final RawAnimation SECONDARY = RawAnimation.begin().thenPlay("animation.bijuu.attack_secondary");
    private static final RawAnimation SPECIAL = RawAnimation.begin().thenPlay("animation.bijuu.special");
    private static final RawAnimation BOMB = RawAnimation.begin().thenPlay("animation.bijuu.bijuu_bomb");
    private static final RawAnimation ROAR = RawAnimation.begin().thenPlay("animation.bijuu.roar");
    private static final RawAnimation TRANSFORM = RawAnimation.begin().thenPlay("animation.bijuu.transform");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int bombCounter;
    private UUID fusionCreator;
    private CompoundTag fusionNine = new CompoundTag();
    private boolean fusionDistrust;
    private boolean releasedRampage;

    public void setFusionDistrust(boolean value) { fusionDistrust = value; }
    public void setReleasedRampage(boolean value) { releasedRampage = value; }

    public void setFusionOrigin(UUID creator, CompoundTag nine) {
        fusionCreator = creator;
        fusionNine = nine == null ? new CompoundTag() : nine.copy();
    }
    private int meleeVariant;
    private boolean halfHealthRoar;
    private boolean clientRenderProxy;
    private UUID lineageId;

    public BijuuEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 500;
    }

    /**
     * What every Bijuu (Juubi too) has always really had: the code asked for 10,000 / 30,000, but vanilla capped
     * maximum health at 1024. That cap is now raised for Medical Jutsu, so this keeps Bijuu fights as they were.
     */
    static final double BIJUU_HEALTH = 1024.0D;

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, BIJUU_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, 45.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.ARMOR, 0.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 0.0D)
                .add(Attributes.FOLLOW_RANGE, 100.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(TYPE, BijuuType.SHUKAKU.legacyId());
        entityData.define(OWNER, Optional.empty());
        entityData.define(AVATAR, false);
        entityData.define(BERSERK, false);
        entityData.define(FORM_STAGE, 0);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15D, true));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 32.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 5, true, false,
                target -> (isBerserk() || releasedRampage) && target != this
                        && ownerId().map(id -> !id.equals(target.getUUID())).orElse(true)
                        && (!(target instanceof BijuuEntity bijuu) || !bijuu.ownerId().equals(ownerId()))));
    }

    public BijuuType bijuuType() { return BijuuType.byLegacyId(entityData.get(TYPE)); }
    public void setBijuuType(BijuuType type) {
        double previousMaximum = getMaxHealth();
        entityData.set(TYPE, type.legacyId());
        if (getAttribute(Attributes.MAX_HEALTH) != null) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(BIJUU_HEALTH);
            if (getHealth() >= previousMaximum) setHealth(getMaxHealth());
        }
        applyFormAttributes();
        refreshDimensions();
    }
    public boolean isAvatar() { return entityData.get(AVATAR); }
    public boolean isBerserk() { return entityData.get(BERSERK); }
    public boolean usesPartialForm() { return (isAvatar() || isBerserk()) && formStage() >= 1 && formStage() <= 3; }
    public int formStage() { return entityData.get(FORM_STAGE); }
    public void setFormStage(int stage) {
        entityData.set(FORM_STAGE, Math.max(0, Math.min(4, stage)));
        applyFormAttributes();
        refreshDimensions();
    }
    public Optional<UUID> ownerId() { return entityData.get(OWNER); }
    public boolean isOwnedBy(Player player) { return ownerId().map(player.getUUID()::equals).orElse(false); }

    private Player ownerPlayer() {
        return ownerId().map(level()::getPlayerByUUID).orElse(null);
    }

    public UUID lineageId() {
        if (lineageId == null) lineageId = UUID.randomUUID();
        return lineageId;
    }

    public void setLineageId(UUID lineage) { lineageId = lineage == null ? UUID.randomUUID() : lineage; }

    public void bindAvatar(ServerPlayer owner, BijuuType type, int stage) {
        configureRenderProxy(owner, type, stage);
    }

    /** Configures a client-only visual proxy without adding another entity to the world. */
    public void configureRenderProxy(Player owner, BijuuType type, int stage) {
        setBijuuType(type);
        setFormStage(stage);
        entityData.set(OWNER, Optional.of(owner.getUUID()));
        entityData.set(AVATAR, true);
        entityData.set(BERSERK, false);
        refreshDimensions();
        setInvulnerable(true);
        setNoAi(true);
        noPhysics = true;
        clientRenderProxy = level().isClientSide;
    }

    public boolean isClientRenderProxy() { return clientRenderProxy; }

    public void bindBerserk(ServerPlayer owner, BijuuType type, int stage) {
        setBijuuType(type);
        setFormStage(stage);
        entityData.set(OWNER, Optional.of(owner.getUUID()));
        entityData.set(AVATAR, false);
        entityData.set(BERSERK, true);
        setInvulnerable(true);
        setNoAi(false);
        noPhysics = false;
        applyFormAttributes();
        refreshDimensions();
    }

    @Override public void tick() {
        super.tick();
        if (isAvatar()) {
            // Controlled forms are rendered directly over the player. Discard old avatar
            // shells left in existing saves instead of recreating a second world entity.
            if (!level().isClientSide) {
                discard();
                return;
            }
            Player owner = ownerId().flatMap(id -> level().getPlayerByUUID(id) == null
                    ? Optional.empty() : Optional.of(level().getPlayerByUUID(id))).orElse(null);
            if (owner == null || !owner.isAlive() || formStage() < 2 || formStage() > 4) {
                if (!level().isClientSide) discard();
                return;
            }
            if (!level().isClientSide && owner instanceof ServerPlayer serverOwner
                    && PlayerBijuuData.activeStage(serverOwner) != formStage()) {
                discard();
                return;
            }
            moveTo(owner.getX(), owner.getY(), owner.getZ(), owner.getYRot(), owner.getXRot());
            xo = owner.xo; yo = owner.yo; zo = owner.zo;
            xOld = owner.xOld; yOld = owner.yOld; zOld = owner.zOld;
            setYRot(owner.getYRot()); setXRot(owner.getXRot());
            yBodyRot = owner.yBodyRot; yHeadRot = owner.getYHeadRot();
            setDeltaMovement(owner.getDeltaMovement());
            return;
        }
        if (isBerserk()) {
            Player owner = ownerPlayer();
            if (owner == null || !owner.isAlive()) {
                if (!level().isClientSide) discard();
                return;
            }
            if (!level().isClientSide && owner instanceof ServerPlayer serverOwner
                    && (PlayerBijuuData.activeStage(serverOwner) != formStage()
                    || serverOwner.getPersistentData().getBoolean("NarutoShinobiNationsBijuuFormControlled"))) {
                discard();
                return;
            }
            if (!level().isClientSide && (getTarget() == null || !getTarget().isAlive()) && tickCount % 10 == 0) {
                LivingEntity nearest = level().getEntitiesOfClass(LivingEntity.class,
                                getBoundingBox().inflate(72.0D), target -> target.isAlive() && target != this
                                        && !ownerId().map(target.getUUID()::equals).orElse(false)
                                        && (!(target instanceof BijuuEntity other) || !other.ownerId().equals(ownerId())))
                        .stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
                if (nearest != null) setTarget(nearest);
            }
            if (!level().isClientSide && getTarget() != null && tickCount % 10 == 0) {
                getNavigation().moveTo(getTarget(), 1.15D + formStage() * 0.12D);
            }
        } else if (!level().isClientSide && tickCount % 20 == 0 && level() instanceof ServerLevel serverLevel) {
            BijuuWorldData.get(serverLevel).bind(lineageId(), bijuuType(), BijuuWorldData.HolderKind.WILD,
                    getUUID(), serverLevel, blockPosition());
        }
        if (!level().isClientSide && ++bombCounter >= 100) {
            bombCounter = 0;
            if (getTarget() != null && getTarget().isAlive()) {
                Vec3 direction = getTarget().getEyePosition().subtract(getEyePosition()).normalize();
                BijuuBombEntity bomb = new BijuuBombEntity(ModEntities.BIJUU_BOMB.get(), level());
                bomb.configure(this, direction, BOMB_RELEASE, Math.max(1, Math.min(3, formStage())));
                bomb.setPos(mouth());
                level().addFreshEntity(bomb);
                triggerAction("bomb");
            }
        }
        if (!level().isClientSide && !halfHealthRoar && getHealth() <= getMaxHealth() * 0.5F) {
            halfHealthRoar = true;
            triggerAction("roar");
        }
    }

    @Override public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            triggerAction(STRIKES[Math.floorMod(meleeVariant++, STRIKES.length)]);
            if (target instanceof LivingEntity living) applyTypeImpact(living, false);
        }
        return hit;
    }

    /** Where its open jaws are, for the bomb. */
    Vec3 mouth() {
        return BijuuManager.mouth(bijuuType(), usesPartialForm() ? 3 : 4, position(), Vec3.directionFromRotation(0.0F, yBodyRot));
    }

    public void triggerAction(String animation) {
        if (level().isClientSide) return;
        triggerAnim("bijuu_actions", animation);
        if ("roar".equals(animation) && level() instanceof ServerLevel serverLevel) {
            float pitch = 0.62F + bijuuType().legacyId() * 0.018F;
            serverLevel.playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 3.2F, pitch);
            serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF,
                    getX(), getY() + getBbHeight() * 0.55D, getZ(), 64,
                    Math.max(2.5D, getBbWidth() * 0.35D), 1.8D, Math.max(2.5D, getBbWidth() * 0.35D), 0.10D);
        }
    }

    public void triggerClientAction(String animation) {
        if (!level().isClientSide || animation == null || animation.isBlank()) return;
        var controller = cache.getManagerForId(getId()).getAnimationControllers().get("bijuu_actions");
        if (controller != null) controller.tryTriggerAnimation(animation);
    }

    /** Kept for older call sites and saved test worlds. */
    public void triggerKurama(String animation) {
        triggerAction(switch (animation) {
            case "claw" -> "primary";
            case "bite", "tail_sweep" -> "secondary";
            default -> animation;
        });
    }

    public void applyTypeImpact(LivingEntity target, boolean empowered) {
        if (!(level() instanceof ServerLevel serverLevel) || target == this) return;
        applyTypeImpact(serverLevel, bijuuType(), position(), getLookAngle(), target, empowered);
    }

    public static void applyTypeImpact(ServerLevel serverLevel, BijuuType type, Vec3 source,
                                       Vec3 sourceLook, LivingEntity target, boolean empowered) {
        double force = empowered ? 1.35D : 0.75D;
        net.minecraft.core.particles.ParticleOptions particle;
        switch (type) {
            case SHUKAKU -> {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
                particle = net.minecraft.core.particles.ParticleTypes.POOF;
            }
            case MATATABI -> {
                target.setSecondsOnFire(empowered ? 9 : 6);
                particle = net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME;
            }
            case ISOBU -> {
                pushAway(source, sourceLook, target, force * 1.2D, 0.32D);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 0));
                particle = net.minecraft.core.particles.ParticleTypes.SPLASH;
            }
            case SON_GOKU -> {
                target.setSecondsOnFire(empowered ? 8 : 5);
                particle = net.minecraft.core.particles.ParticleTypes.LAVA;
            }
            case KOKUO -> {
                pushAway(source, sourceLook, target, force * 1.65D, 0.5D);
                particle = net.minecraft.core.particles.ParticleTypes.CLOUD;
            }
            case SAIKEN -> {
                target.addEffect(new MobEffectInstance(MobEffects.POISON, empowered ? 140 : 90, 1));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
                particle = net.minecraft.core.particles.ParticleTypes.SPLASH;
            }
            case CHOMEI -> {
                target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, empowered ? 50 : 28, 1));
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
                particle = net.minecraft.core.particles.ParticleTypes.END_ROD;
            }
            case GYUKI -> {
                pushAway(source, sourceLook, target, force, 0.28D);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
                particle = net.minecraft.core.particles.ParticleTypes.SQUID_INK;
            }
            case KURAMA -> {
                pushAway(source, sourceLook, target, force * 1.35D, 0.38D);
                particle = net.minecraft.core.particles.ParticleTypes.FLAME;
            }
            case JUUBI -> {
                pushAway(source, sourceLook, target, force * 1.8D, 0.65D);
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                particle = net.minecraft.core.particles.ParticleTypes.DRAGON_BREATH;
            }
            default -> particle = net.minecraft.core.particles.ParticleTypes.CRIT;
        }
        serverLevel.sendParticles(particle, target.getX(), target.getY() + target.getBbHeight() * 0.55D, target.getZ(),
                empowered ? 34 : 18, target.getBbWidth() * 0.45D, target.getBbHeight() * 0.25D,
                target.getBbWidth() * 0.45D, 0.08D);
    }

    private static void pushAway(Vec3 source, Vec3 sourceLook, LivingEntity target,
                                 double horizontal, double vertical) {
        net.minecraft.world.phys.Vec3 away = target.position().subtract(source);
        if (away.lengthSqr() < 0.0001D) away = sourceLook;
        away = away.normalize();
        target.push(away.x * horizontal, vertical, away.z * horizontal);
        target.hurtMarked = true;
    }

    @Override public EntityDimensions getDimensions(Pose pose) {
        // The avatar is only the player's animated render shell. Collision belongs to
        // the transformed player, so there is exactly one authoritative hitbox.
        if (isAvatar()) return EntityDimensions.scalable(0.01F, 0.01F);
        if (usesPartialForm()) return BijuuManager.playerDimensions(bijuuType(), formStage());
        return BijuuManager.fullDimensions(bijuuType());
    }

    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (accessor.equals(TYPE) || accessor.equals(AVATAR) || accessor.equals(FORM_STAGE)) {
            refreshDimensions();
        }
    }

    @Override protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return dimensions.height * 0.72F;
    }

    @Override public AABB getBoundingBoxForCulling() {
        if (!isAvatar()) return getBoundingBox().inflate(getBbWidth() * 2.0D, getBbHeight(), getBbWidth() * 2.0D);   // tails and arms reach far out of the hit box
        EntityDimensions visual = BijuuManager.playerDimensions(bijuuType(), formStage());
        double half = visual.width * 0.6D;
        return new AABB(getX() - half, getY(), getZ() - half,
                getX() + half, getY() + visual.height, getZ() + half);
    }

    @Override public boolean isPickable() { return !isAvatar() && super.isPickable(); }
    @Override public boolean isPushable() { return !isAvatar() && super.isPushable(); }

    private static double baseAttackDamage(BijuuType type) {
        return switch (type) {
            case SHUKAKU -> 42.0D; case MATATABI -> 47.0D; case ISOBU -> 52.0D;
            case SON_GOKU -> 58.0D; case KOKUO -> 62.0D; case SAIKEN -> 64.0D;
            case CHOMEI -> 68.0D; case GYUKI -> 76.0D; case KURAMA -> 84.0D; case JUUBI -> 135.0D;
        };
    }

    private static double baseMovementSpeed(BijuuType type) {
        return switch (type) {
            case SHUKAKU, ISOBU, SAIKEN, JUUBI -> 0.28D;
            case SON_GOKU, GYUKI -> 0.31D;
            case KOKUO, CHOMEI -> 0.36D;
            case MATATABI, KURAMA -> 0.39D;
        };
    }

    private void applyFormAttributes() {
        BijuuType type = bijuuType();
        int stage = formStage();
        boolean partialBerserk = isBerserk() && stage >= 1 && stage <= 3;
        double attackFactor = switch (stage) { case 1 -> 0.35D; case 2 -> 0.60D; case 3 -> 0.85D; default -> 1.0D; };
        double speedFactor = switch (stage) { case 1 -> 1.40D; case 2 -> 1.80D; case 3 -> 2.20D; default -> 7.5D; };
        if (getAttribute(Attributes.ATTACK_DAMAGE) != null) {
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(baseAttackDamage(type)
                    * (partialBerserk ? attackFactor : 1.0D));
        }
        if (getAttribute(Attributes.MOVEMENT_SPEED) != null) {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(baseMovementSpeed(type)
                    * (partialBerserk ? speedFactor : 7.5D));
        }
        if (getAttribute(Attributes.ARMOR) != null) {
            getAttribute(Attributes.ARMOR).setBaseValue(partialBerserk
                    ? switch (stage) { case 1 -> 4.0D; case 2 -> 10.0D; default -> 18.0D; } : 24.0D);
        }
        if (getAttribute(Attributes.ARMOR_TOUGHNESS) != null) {
            getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(partialBerserk
                    ? switch (stage) { case 1 -> 1.0D; case 2 -> 4.0D; default -> 8.0D; } : 12.0D);
        }
    }

    @Override public boolean hurt(DamageSource source, float amount) { return isAvatar() ? false : super.hurt(source, amount); }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }

    @Override protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (!isAvatar() && !isBerserk()) {
            ItemStack token = new ItemStack(ModItems.bijuuToken(bijuuType()));
            BijuuHostData.setTokenLineage(token, lineageId());
            if (bijuuType() == BijuuType.JUUBI) {
                BijuuHostData.setTokenFusionOrigin(token, fusionCreator, fusionNine);
            }
            if (fusionDistrust) BijuuHostData.setTokenFusionDistrust(token, true);
            spawnAtLocation(token);
            if (level() instanceof ServerLevel serverLevel) {
                BijuuWorldData.get(serverLevel).bind(lineageId(), bijuuType(), BijuuWorldData.HolderKind.TOKEN,
                        null, serverLevel, blockPosition());
            }
        }
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BijuuType", bijuuType().legacyId());
        tag.putBoolean("BijuuAvatar", isAvatar());
        tag.putBoolean("BijuuBerserk", isBerserk());
        tag.putInt("BijuuFormStage", formStage());
        tag.putBoolean("KuramaHalfHealthRoar", halfHealthRoar);
        ownerId().ifPresent(id -> tag.putUUID("BijuuOwner", id));
        tag.putUUID("BijuuLineage", lineageId());
        if (fusionCreator != null) tag.putUUID("FusionCreator", fusionCreator);
        if (!fusionNine.isEmpty()) tag.put("FusionNine", fusionNine.copy());
        tag.putBoolean("FusionDistrust", fusionDistrust);
        tag.putBoolean("ReleasedRampage", releasedRampage);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setBijuuType(BijuuType.byLegacyId(tag.getInt("BijuuType")));
        entityData.set(AVATAR, tag.getBoolean("BijuuAvatar"));
        entityData.set(BERSERK, tag.getBoolean("BijuuBerserk"));
        setFormStage(tag.getInt("BijuuFormStage"));
        entityData.set(OWNER, tag.hasUUID("BijuuOwner") ? Optional.of(tag.getUUID("BijuuOwner")) : Optional.empty());
        halfHealthRoar = tag.getBoolean("KuramaHalfHealthRoar");
        lineageId = tag.hasUUID("BijuuLineage") ? tag.getUUID("BijuuLineage") : UUID.randomUUID();
        fusionCreator = tag.hasUUID("FusionCreator") ? tag.getUUID("FusionCreator") : null;
        fusionNine = tag.getCompound("FusionNine").copy();
        fusionDistrust = tag.getBoolean("FusionDistrust");
        releasedRampage = tag.getBoolean("ReleasedRampage");
        if (isAvatar()) { setInvulnerable(true); setNoAi(true); noPhysics = true; }
        if (isBerserk()) { setInvulnerable(true); setNoAi(false); noPhysics = false; }
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "bijuu_locomotion", 4,
                state -> {
                    // measured from the way covered: a player's form has no movement of its own on other screens
                    boolean moving = Math.hypot(getX() - xo, getZ() - zo) > 0.02D;
                    // the bigger the body, the slower its stride
                    state.getController().setAnimationSpeed(!moving || usesPartialForm() ? 1.0D
                            : Math.min(1.0D, Math.sqrt(6.5D / BijuuManager.fullDimensions(bijuuType()).height)));
                    return state.setAndContinue(!moving ? IDLE : isSprinting() || isAggressive() ? RUN : WALK);
                }));
        controllers.add(new AnimationController<>(this, "bijuu_actions", 2, state -> PlayState.CONTINUE)
                .triggerableAnim("primary", PRIMARY).triggerableAnim("secondary", SECONDARY)
                .triggerableAnim("bite", BITE).triggerableAnim("slam", SLAM)
                .triggerableAnim("bomb_charge", BOMB_CHARGE).triggerableAnim("bomb_fire", BOMB_FIRE)
                .triggerableAnim("special", SPECIAL).triggerableAnim("bomb", BOMB)
                .triggerableAnim("roar", ROAR).triggerableAnim("transform", TRANSFORM));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
