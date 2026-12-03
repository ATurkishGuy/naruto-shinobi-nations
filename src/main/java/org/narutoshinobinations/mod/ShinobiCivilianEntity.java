package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A village's ordinary people (HIKAYE_BOLUM5_6_PLAN.md 2.3): men, women and children in their village's clothes.
 * They walk at a vanilla villager's pace, never fight, run from fights (one hurt sets the street running)
 * and go home at night (the bed or door they were given). Nobody strikes a child
 * directly; fire and explosions take them like anyone else.
 */
public class ShinobiCivilianEntity extends PathfinderMob {
    public enum Kind { MAN, WOMAN, CHILD }

    public static final int SKINS = 3;
    /** A vanilla villager: speed attribute 0.5, walking at half of it, running from danger at 0.75 of it. */
    static final double WALK = 0.5D, WANDER = 0.4D, RUN = 0.75D;
    private static final float CHILD_SCALE = 0.6F;
    private static final EntityDataAccessor<String> VILLAGE = SynchedEntityData.defineId(ShinobiCivilianEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(ShinobiCivilianEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> SKIN = SynchedEntityData.defineId(ShinobiCivilianEntity.class, EntityDataSerializers.BYTE);

    private BlockPos home;

    public ShinobiCivilianEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        if (getNavigation() instanceof GroundPathNavigation ground) ground.setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.5D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(VILLAGE, ShinobiVillage.LEAF.key());
        entityData.define(KIND, (byte) 0);
        entityData.define(SKIN, (byte) 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, RUN));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, LivingEntity.class, 12.0F, WALK * 1.2D, RUN, this::isDanger));
        goalSelector.addGoal(3, new OpenDoorGoal(this, true));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, WALK));   // home at night, back if it strayed
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, WANDER));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    /** What a civilian runs from: monsters, ninja in a fight, and whoever declared war on the villages. */
    boolean isDanger(LivingEntity other) {
        if (other instanceof Enemy) return true;
        if (other instanceof NarutoNpcEntity ninja) return ninja.getTarget() != null;
        return other instanceof ServerPlayer player && PlayerNinjaProgressData.declaredWar(player);
    }

    public ShinobiVillage village() {
        ShinobiVillage village = ShinobiVillage.fromKey(entityData.get(VILLAGE));
        return village == null ? ShinobiVillage.LEAF : village;
    }

    public Kind kind() {
        return Kind.values()[Math.floorMod(entityData.get(KIND), Kind.values().length)];
    }

    public int skin() {
        return Math.floorMod(entityData.get(SKIN), SKINS);
    }

    public boolean isChild() {
        return kind() == Kind.CHILD;
    }

    public void setup(ShinobiVillage village, Kind kind, int skin, BlockPos home) {
        entityData.set(VILLAGE, village.key());
        entityData.set(KIND, (byte) kind.ordinal());
        entityData.set(SKIN, (byte) Math.floorMod(skin, SKINS));
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(kind == Kind.CHILD ? 10.0D : 20.0D);
        setHealth(getMaxHealth());
        this.home = home.immutable();
        restrictTo(this.home, 40);
        refreshDimensions();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        EntityDimensions size = super.getDimensions(pose);
        return isChild() ? size.scale(CHILD_SCALE) : size;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        SpawnGroupData data, CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        if (home == null) {   // a summoned one: of the village it stands in, whoever it is
            ShinobiVillage village = ShinobiCivilians.villageAt(blockPosition());
            Kind[] kinds = Kind.values();
            setup(village == null ? ShinobiVillage.LEAF : village, kinds[random.nextInt(kinds.length)], random.nextInt(SKINS), blockPosition());
        }
        return result;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && home != null && tickCount % 100 == 0) {
            restrictTo(home, level().isNight() ? 4 : 40);   // by night they stay at home
            if (level() instanceof ServerLevel server && server.dimension().equals(ShinobiDimensions.SHINOBI_WORLD)) {
                ShinobiCivilianData data = ShinobiCivilianData.get(server.getServer());
                if (!data.has(village(), getUUID())) data.add(village(), getUUID());
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isChild() && !level().isClientSide && !source.is(DamageTypeTags.IS_EXPLOSION) && !source.is(DamageTypeTags.IS_FIRE)
                && (source.getEntity() != null || source.getDirectEntity() != null
                    || source.is(net.minecraft.world.damagesource.DamageTypes.MAGIC)
                    || source.is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC))) {
            return false;   // nobody strikes a child; the fire and the blasts of a burning village still reach them
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && source.getEntity() instanceof LivingEntity attacker) {
            // one cry and the street runs: the civilians around panic too
            for (ShinobiCivilianEntity other : level().getEntitiesOfClass(ShinobiCivilianEntity.class, getBoundingBox().inflate(10.0D),
                    other -> other != this)) other.setLastHurtByMob(attacker);
        }
        return hurt;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level().isClientSide) {
            String line = (isChild() ? "civilian.child." : "civilian.greet.") + random.nextInt(isChild() ? 4 : 6);
            player.displayClientMessage(ModText.text(line), true);
            getLookControl().setLookAt(player);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && level() instanceof ServerLevel server) ShinobiCivilianData.get(server.getServer()).remove(getUUID());
        super.remove(reason);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return isChild() ? 1.5F : kind() == Kind.WOMAN ? 1.25F : 1.0F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Village", village().key());
        tag.putByte("Kind", (byte) kind().ordinal());
        tag.putByte("Skin", (byte) skin());
        if (home != null) tag.putLong("Home", home.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ShinobiVillage village = ShinobiVillage.fromKey(tag.getString("Village"));
        Kind kind = Kind.values()[Math.floorMod(tag.getByte("Kind"), Kind.values().length)];
        BlockPos at = tag.contains("Home") ? BlockPos.of(tag.getLong("Home")) : blockPosition();
        float health = getHealth();
        setup(village == null ? ShinobiVillage.LEAF : village, kind, tag.getByte("Skin"), at);
        if (tag.contains("Health")) setHealth(health);
    }

}
