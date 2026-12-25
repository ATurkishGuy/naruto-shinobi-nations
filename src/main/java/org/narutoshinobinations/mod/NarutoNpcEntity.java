package org.narutoshinobinations.mod;

import java.util.List;
import java.util.Comparator;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class NarutoNpcEntity extends PathfinderMob implements GeoEntity {
    public static final int TRACKER_PRICE = 96;
    private static final TicketType<UUID> SHINOBI_ORDER_TICKET = TicketType.create(
            "naruto_shinobi_order", Comparator.comparing(UUID::toString));
    private static final int ORDER_TICKET_RADIUS = 2;
    private static final int STUCK_TELEPORT_COOLDOWN_TICKS = 20 * 30;
    private static final EntityDataAccessor<String> VARIANT = SynchedEntityData.defineId(
            NarutoNpcEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> SKIN_VARIANT = SynchedEntityData.defineId(
            NarutoNpcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CAST_POSE = SynchedEntityData.defineId(
            NarutoNpcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CAST_TICKS = SynchedEntityData.defineId(
            NarutoNpcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CAST_TOTAL_TICKS = SynchedEntityData.defineId(
            NarutoNpcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CAST_TECHNIQUE = SynchedEntityData.defineId(
            NarutoNpcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TECHNIQUE_VISUAL = SynchedEntityData.defineId(
            NarutoNpcEntity.class, EntityDataSerializers.INT);
    /**
     * 1 + the ordinal of the shared nature jutsu being cast, 100 + the kind of the character's own signature
     * technique, 0 while casting an authored technique.
     */
    private static final EntityDataAccessor<Integer> NATURE_CAST = SynchedEntityData.defineId(
            NarutoNpcEntity.class, EntityDataSerializers.INT);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.shinobi.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.shinobi.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.shinobi.run");
    private static final RawAnimation MELEE = RawAnimation.begin().thenPlay("animation.shinobi.melee");
    // client only: the bare-hand combo this NPC is in the middle of (MeleeCombo styles, shinobi.animation.json combo_c*_h*)
    private int comboSet = -1, comboStep;
    private long comboAt;
    private boolean comboWasSwinging;
    private RawAnimation comboBlow;
    private static final RawAnimation EYE_CAST = RawAnimation.begin().thenPlayAndHold("animation.shinobi.itachi_eye_cast");
    private static final RawAnimation FIREBALL_CAST = RawAnimation.begin().thenPlayAndHold("animation.shinobi.itachi_fireball");
    private static final RawAnimation YATA_CAST = RawAnimation.begin().thenPlayAndHold("animation.shinobi.itachi_yata");
    private static final RawAnimation COUGH = RawAnimation.begin().thenPlayAndHold("animation.shinobi.itachi_cough");
    private static final RawAnimation CLONE_KICK = RawAnimation.begin().thenPlayAndHold("animation.shinobi.clone_kick");
    private static final RawAnimation SEALS = RawAnimation.begin().thenLoop("animation.shinobi.seals");
    private static final java.util.Map<NpcJutsuVisualCatalog.Shape, RawAnimation> CAST_ANIMATIONS = new java.util.EnumMap<>(NpcJutsuVisualCatalog.Shape.class);

    static {
        for (NpcJutsuVisualCatalog.Shape shape : NpcJutsuVisualCatalog.Shape.values()) {
            CAST_ANIMATIONS.put(shape, RawAnimation.begin().thenPlayAndHold(
                    "animation.shinobi.cast_" + shape.name().toLowerCase(java.util.Locale.ROOT)));
        }
    }

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private NpcNatureJutsu.Jutsu pendingNatureJutsu;
    private boolean pendingSignature;

    private int abilityCooldown;
    private int abilityCycle;
    private int visualTechniqueCycle;
    private int pendingTechniqueCycle = -1;
    private int substitutionCooldown;
    private int battlePhase;
    private NpcMoveController moveController;
    private NpcCloneArmy frameworkArmy;
    private UUID explicitMoveTarget;
    private static final EntityDataAccessor<String> MOVE_ID = SynchedEntityData.defineId(NarutoNpcEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> MOVE_STAGE = SynchedEntityData.defineId(NarutoNpcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> MOVE_START = SynchedEntityData.defineId(NarutoNpcEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> MOVE_DURATION = SynchedEntityData.defineId(NarutoNpcEntity.class, EntityDataSerializers.INT);
    private UUID pendingTargetUuid;
    private UUID shadowCloneOwnerUuid;
    private UUID shadowCloneTargetUuid;
    private float shadowCloneDamage;
    private int shadowCloneLife;
    private int techniqueVisualTicks;
    private boolean naturalShinobiSpawn;
    private boolean manualNpcSpawn;
    private ShinobiMapZones.Zone naturalSpawnZone;
    private boolean organizationHomeMigrated = true;
    private UUID commanderUuid;
    private ShinobiOrder shinobiOrder = ShinobiOrder.NONE;
    private BlockPos orderPosition;
    private ChunkPos currentOrderTicket;
    private ChunkPos routeOrderTicket;
    private int movementJumpCooldown;
    private int combatMobilityCooldown;
    private Vec3 lastProgressPosition;
    private int stuckTicks;
    private int stuckTeleportCooldown;
    private long npcResetGeneration = -1L;
    private boolean loadedFromNpcSave;
    private boolean departingOnMission;
    /** Things carried: the owner fills it from the NPC's menu, and owned NPCs pick items up into it. */
    public static final int BAG_SIZE = 18;
    private final net.minecraft.world.SimpleContainer bag = new net.minecraft.world.SimpleContainer(BAG_SIZE);
    /** The village (or group, or lone player) an owned NPC belongs to; counts toward its caps, and where it returns. */
    private String homeVillage = "";
    /** Works for its village (not for a player): the Kage and those the Kage allows give it jobs. */
    private boolean villageWorker;
    /** A guard on the night watch: awake at night, asleep by day until four minutes before dusk. */
    private boolean nightWatch;
    /** The work zone this NPC was sent to (0: none), and its working memory there. */
    private int workZone;
    private WorkerJobs.State workState = new WorkerJobs.State();

    public NarutoNpcEntity(EntityType<? extends NarutoNpcEntity> type, Level level) {
        super(type, level);
        xpReward = 15;
        setMaxUpStep(1.5F);
        getNavigation().setCanFloat(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 820.0D)
                .add(Attributes.ATTACK_DAMAGE, 38.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.40D)
                .add(Attributes.ARMOR, 30.0D)
                .add(Attributes.FOLLOW_RANGE, 56.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.35D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(VARIANT, NarutoNpcVariant.ROGUE_NINJA.key());
        entityData.define(SKIN_VARIANT, 0);
        entityData.define(CAST_POSE, 0);
        entityData.define(CAST_TICKS, 0);
        entityData.define(CAST_TOTAL_TICKS, 0);
        entityData.define(CAST_TECHNIQUE, 0);
        entityData.define(TECHNIQUE_VISUAL, 0);
        entityData.define(NATURE_CAST, 0);
        entityData.define(MOVE_ID, "");
        entityData.define(MOVE_STAGE, 0);
        entityData.define(MOVE_START, 0L);
        entityData.define(MOVE_DURATION, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new NinjaRangedMovementGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.16D, true) {
            @Override public boolean canUse() { return !blocksCombatGoal() && super.canUse(); }
            @Override public boolean canContinueToUse() { return !blocksCombatGoal() && super.canContinueToUse(); }
            @Override public void tick() { if (!blocksCombatGoal()) super.tick(); }
        });
        // like villagers: through doors, opening and closing them
        if (getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation ground) {
            ground.setCanOpenDoors(true);
            ground.setCanPassDoors(true);
        }
        goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.OpenDoorGoal(this, true));
        goalSelector.addGoal(1, new SleepGoal());
        goalSelector.addGoal(3, new GiftCaravans.WalkGoal(this));   // carrying a gift, or meeting one at the gate
        goalSelector.addGoal(3, new VillageFirefighting.FightFireGoal(this));   // after a fight, the fires on our land
        goalSelector.addGoal(4, new WorkGoal());
        goalSelector.addGoal(6, new VillageRoamGoal());
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.86D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                living -> shouldNaturallyAttackPlayer(living)));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, NarutoNpcEntity.class, 10, true, false,
                living -> commanderUuid == null && living instanceof NarutoNpcEntity other
                        && !sharesFrameworkCloneOwner(other)
                        && !ShinobiHire.isHired(other)   // a hired one belongs to a village now
                        && level() instanceof ServerLevel serverLevel
                        && NarutoNpcDiplomacy.areNaturalEnemies(serverLevel, getVariant(), other.getVariant())));
    }

    private boolean shouldNaturallyAttackPlayer(LivingEntity living) {
        if (commanderUuid != null && commanderUuid.equals(living.getUUID())) return false;   // never its own commander
        if (getPersistentData().hasUUID("NsnLoyalTo") && getPersistentData().getUUID("NsnLoyalTo").equals(living.getUUID())) return false;   // an add-on's bond (the story's romance)
        if (getPersistentData().hasUUID("NsnSpar") && getPersistentData().getUUID("NsnSpar").equals(living.getUUID())) {   // a sage spar (SageTraining)
            if (living instanceof ServerPlayer sp && SageTraining.sparringWith(sp, this)) return true;
            getPersistentData().remove("NsnSpar");   // the spar is over on the player's side: no grudge left behind
        }
        if (!(living instanceof ServerPlayer player) || getVariant() == NarutoNpcVariant.MISSION_BROKER) return false;
        if (!getPersistentData().getBoolean("NsnStoryFoe")
                && AffiliationManager.isOrganizationMember(player, getVariant())) return false;
        ShinobiVillage npcVillage = VillageAffiliation.of(getVariant());
        if (VillageBoundaryManager.shouldVillageNpcAttack(player, npcVillage)) return true;
        if (npcVillage != null && PlayerNinjaProgressData.declaredWar(player)) return true;   // war on the villages
        if (mobilizedVillage != null && level() instanceof ServerLevel mobilizedLevel && isVillageAttacker(mobilizedLevel, player)) return true;
        if (commanderUuid != null && shinobiOrder != ShinobiOrder.ATTACK_ALL
                && shinobiOrder != ShinobiOrder.ATTACK_HOSTILES
                && shinobiOrder != ShinobiOrder.ATTACK_AREA) return false;
        if (getVariant().hostile()) return !sparesNeutral(player);
        if (!(level() instanceof ServerLevel serverLevel)) return false;
        return VillageAffiliation.areAtWar(serverLevel, this, player);
    }

    /**
     * A hostile NPC (Akatsuki, Orochimaru's men, Madara, bandits) leaves a ninja of no village alone, unless that ninja
     * struck one of its group, left a village or declared war. Story foes and mission targets always fight.
     */
    private boolean sparesNeutral(ServerPlayer player) {
        if (commanderUuid != null || getPersistentData().getBoolean("NsnStoryFoe")
                || getPersistentData().hasUUID(PlayerMissionData.MISSION_ID)) return false;
        return PlayerNinjaProgressData.village(player) == null
                && PlayerNinjaProgressData.formerVillage(player) == null
                && !PlayerNinjaProgressData.declaredWar(player)
                && !PlayerNinjaProgressData.hasGrudge(player, grudgeGroup());
    }

    /** The group a grudge is held by: its alliance (all of Akatsuki, Orochimaru's Sound, Taka, Madara, the bandits...). */
    String grudgeGroup() {
        return getVariant().alliance().name();
    }

    /** True when this NPC is currently allowed to treat the supplied player as a hostile target. */
    public boolean isHostileTo(ServerPlayer player) {
        return shouldNaturallyAttackPlayer(player);
    }

    public NarutoNpcVariant getVariant() {
        return NarutoNpcVariant.fromKey(entityData.get(VARIANT));
    }

    public void setVariant(NarutoNpcVariant variant) {
        if (variant != getVariant() && !level().isClientSide && (moveController != null || NpcMoveSetRegistry.get(variant) != null)) {
            cancelPendingCast();
            moveController = null;
            battlePhase = 0;
        }
        entityData.set(VARIANT, variant.key());
        setCustomName(variant.displayComponent());
        setCustomNameVisible(variant.unique() || variant == NarutoNpcVariant.MISSION_BROKER);
        setPersistenceRequired();
        refreshVariantAttributes(variant, true);
        equipForVariant(variant);
        xpReward = Math.max(5, variant.missionReward() / 3);
    }

    public int getSkinVariant() { return entityData.get(SKIN_VARIANT); }
    public void setSkinVariant(int variant) { entityData.set(SKIN_VARIANT, Math.floorMod(variant, 5)); }
    public int getCastPose() { return entityData.get(CAST_POSE); }
    public int getCastTicks() { return entityData.get(CAST_TICKS); }
    public int getCastTotalTicks() { return entityData.get(CAST_TOTAL_TICKS); }
    public int getAbilityCycle() { return abilityCycle; }
    public int getCastingTechniqueCycle() { return entityData.get(CAST_TECHNIQUE); }
    public int getVisualTechniqueCycle() { return visualTechniqueCycle; }
    public int getTechniqueVisual() { return entityData.get(TECHNIQUE_VISUAL); }
    public boolean isShadowClone() { return shadowCloneLife > 0; }
    boolean wasLoadedFromNpcSave() { return loadedFromNpcSave; }
    boolean wasManuallySpawned() { return manualNpcSpawn; }
    /** The world's own Madara (or any named one), not one hired or called to a duel: the world keeps count of it. */
    private boolean isTheOne() {
        return getVariant().unique() && !ShinobiHire.isHired(this) && !ArmorMaster.isFoe(this);
    }
    /** Hunger, 0-20 like a player's (see tickFoodAndRest). */
    public int food() {
        return getPersistentData().contains("NsnFood") ? getPersistentData().getInt("NsnFood") : 20;
    }

    /** For the self-test's report: the goals running now. */
    String goalSelectorRunning() {
        return goalSelector.getRunningGoals().map(g -> g.getGoal().getClass().getSimpleName()).collect(java.util.stream.Collectors.joining(","));
    }
    long getNpcResetGeneration() { return npcResetGeneration; }
    void bindNpcResetGeneration(long generation) {
        npcResetGeneration = Math.max(0L, generation);
        loadedFromNpcSave = false;
    }
    public UUID getCommanderUuid() { return commanderUuid; }
    public net.minecraft.world.SimpleContainer bag() { return bag; }
    public String homeVillage() { return homeVillage; }
    /** A local worker of its village: hired workers and shinobi put to work. */
    public boolean villageWorker() { return villageWorker || isWorker(); }
    public boolean nightWatch() { return nightWatch; }
    void setNightWatch(boolean night) { nightWatch = night; }

    /** A guard of its village: one of its shinobi with no player commanding it and no work. */
    public boolean villageGuard() {
        return commanderUuid == null && !villageWorker() && !getVariant().hostile() && villageKey() != null && !isShadowClone();
    }

    /** Its hours of sleep: the night for most, by day (until four minutes before dusk) for the night watch. */
    boolean sleepHours(Level level) {
        long time = level.getDayTime() % 24000L;
        if (nightWatch && villageGuard()) return time >= 23300L || time < 12600L - 4800L;
        return time >= 12600L && time <= 23300L;
    }

    /** Becomes one of the village's local workers: no player commands it any more. */
    void makeVillageWorker(String village) {
        if (commanderUuid != null) releaseOrderTickets();
        commanderUuid = null;
        homeVillage = village == null ? "" : village;
        villageWorker = true;
        shinobiOrder = ShinobiOrder.NONE;
        orderPosition = null;
        manualNpcSpawn = true;
        setPersistenceRequired();
        super.setTarget(null);
        getNavigation().stop();
    }

    /** Back to being a shinobi (when a player takes it into a squad). */
    void leaveVillageWork() {
        villageWorker = false;
    }
    public boolean isWorker() { return getVariant() == NarutoNpcVariant.SHINOBI_WORKER; }
    public boolean isOwnedBy(Player player) { return player.getUUID().equals(commanderUuid); }
    public int workZone() { return workZone; }

    /** Drops any order and target: it stands by (for a job, or until told otherwise). */
    void stopOrders() {
        shinobiOrder = ShinobiOrder.NONE;
        orderPosition = null;
        super.setTarget(null);
        getNavigation().stop();
    }
    WorkerJobs.State workState() { return workState; }

    /** Sends the NPC to a work zone (0: back from work); it drops any order and target. */
    void setWorkZone(int zone) {
        workZone = Math.max(0, zone);
        workState = new WorkerJobs.State();
        shinobiOrder = ShinobiOrder.NONE;
        orderPosition = null;
        super.setTarget(null);
        getNavigation().stop();
    }

    /** Night: from dusk to dawn (the village's shinobi and workers go to bed). */
    static boolean sleepTime(Level level) {
        long time = level.getDayTime() % 24000L;
        return time >= 12600L && time <= 23300L;
    }

    private long nextBedSearch;

    /** Its own bed on its village's land (found and kept in {@link BedData}); null if it has none. */
    @Nullable
    private BlockPos ownBed(ServerLevel level, String village) {
        BedData beds = BedData.get(level.getServer());
        BlockPos bed = beds.bedOf(getUUID());
        if (bed != null && level.isLoaded(bed) && (!BedData.isBedHead(level, bed) || !village.equals(VillageLandData.get(level).ownerAt(bed)))) {
            beds.release(getUUID()); // broken or no longer the village's: look for another
            bed = null;
        }
        if (bed == null && level.getGameTime() >= nextBedSearch) {
            nextBedSearch = level.getGameTime() + 400L + random.nextInt(200);
            bed = beds.findFor(level, village, getUUID(), blockPosition());
            if (bed == null) {
                BlockPos center = MobilizationData.center(level, village);
                if (center != null) bed = beds.findFor(level, village, getUUID(), center);
            }
        }
        return bed;
    }

    /**
     * Put to sleep by the SleepGoal (not saved). A shinobi saved asleep comes back from the save still asleep, but with a
     * fresh SleepGoal that never wakes it: it then worked and walked lying down, all over the village (11-21).
     */
    private boolean asleepByGoal;

    /** At night a shinobi of a village with nothing to do walks to its bed and sleeps until morning (or a fight). */
    private final class SleepGoal extends net.minecraft.world.entity.ai.goal.Goal {
        private BlockPos bed;

        SleepGoal() {
            setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private boolean free() {
            if (!(level() instanceof ServerLevel level) || isShadowClone() || !sleepHours(level) || getTarget() != null
                    || mobilizedVillage != null || getVariant().hostile()) return false;
            return commanderUuid == null || shinobiOrder == ShinobiOrder.NONE;
        }

        @Override
        public boolean canUse() {
            if (giftWalk != null || giftCaravan != 0) return false;   // on a gift trip, or meeting one
            if (!free() || tickCount % 20 != 0) return false;
            String village = villageKey();
            if (village == null) return false;
            bed = ownBed((ServerLevel) level(), village);
            return bed != null && distanceToSqr(Vec3.atCenterOf(bed)) < 256.0D * 256.0D;
        }

        @Override
        public boolean canContinueToUse() {
            return free() && bed != null && BedData.isBedHead((ServerLevel) level(), bed)
                    && getUUID().equals(BedData.get(((ServerLevel) level()).getServer()).ownerOf(bed));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (isSleeping() || !(level() instanceof ServerLevel level)) return;
            double dx = getX() - (bed.getX() + 0.5D), dz = getZ() - (bed.getZ() + 0.5D);
            // beside it is enough: an upper bunk is climbed into, not walked to
            if (dx * dx + dz * dz > 6.25D || Math.abs(getY() - bed.getY()) > 3.5D) {
                if (tickCount % 10 == 0) moveToward(level, bed, 0.9D);
                return;
            }
            net.minecraft.world.level.block.state.BlockState state = level.getBlockState(bed);
            if (state.getBlock() instanceof net.minecraft.world.level.block.BedBlock
                    && !state.getValue(net.minecraft.world.level.block.BedBlock.OCCUPIED)) {
                navigation.stop();
                startSleeping(bed);
                asleepByGoal = true;
            }
        }

        @Override
        public void stop() {
            if (isSleeping()) stopSleeping();
            asleepByGoal = false;
        }
    }

    /** Where an idle guard is walking to across its village (null: nowhere yet). */
    private BlockPos roamTarget;

    /**
     * An idle guard does not stay where it came into the world: every so often it picks a spot of its village's land
     * and walks there a stretch at a time (40 blocks, the way paths reach), so the village's shinobi spread over the
     * village instead of crowding round the player they spawned near.
     */
    private final class VillageRoamGoal extends net.minecraft.world.entity.ai.goal.Goal {
        private int time;

        VillageRoamGoal() {
            setFlags(java.util.EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!(level() instanceof ServerLevel level) || getRandom().nextInt(200) != 0) return false;
            if (!villageGuard() || workZone != 0 || getTarget() != null || isSleeping()) return false;
            if (roamTarget == null || roamTarget.distSqr(blockPosition()) < 36) roamTarget = roamSpot(level);
            return roamTarget != null && stretch(level) != null;
        }

        @Override
        public boolean canContinueToUse() {
            return roamTarget != null && time < 600 && getTarget() == null && !isSleeping() && !getNavigation().isDone();
        }

        @Override
        public void start() {
            time = 0;
            BlockPos step = stretch((ServerLevel) level());
            if (step != null) getNavigation().moveTo(step.getX() + 0.5D, step.getY(), step.getZ() + 0.5D, 0.75D);
        }

        @Override
        public void tick() {
            time++;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    /** A random spot of this shinobi's village land, or null (no land). */
    private BlockPos roamSpot(ServerLevel level) {
        String village = villageKey();
        java.util.Set<Long> land = village == null ? java.util.Set.of() : VillageLandData.get(level).all(village);
        if (land.isEmpty()) return null;
        int pick = getRandom().nextInt(land.size());
        long chunk = 0;
        for (long c : land) if (pick-- == 0) {
            chunk = c;
            break;
        }
        return new BlockPos((ChunkPos.getX(chunk) << 4) + getRandom().nextInt(16), 0, (ChunkPos.getZ(chunk) << 4) + getRandom().nextInt(16));
    }

    /** The next stretch toward the roaming spot: at most 40 blocks on, on the ground, in a loaded chunk; else null. */
    private BlockPos stretch(ServerLevel level) {
        double dx = roamTarget.getX() - getX(), dz = roamTarget.getZ() - getZ(), d = Math.sqrt(dx * dx + dz * dz);
        int x = d > 40 ? (int) (getX() + dx / d * 40) : roamTarget.getX(), z = d > 40 ? (int) (getZ() + dz / d * 40) : roamTarget.getZ();
        if (!level.hasChunk(x >> 4, z >> 4)) {
            roamTarget = null;
            return null;
        }
        return level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
    }

    /** Works while it has a zone and nothing to fight; below combat, above wandering. */
    private final class WorkGoal extends net.minecraft.world.entity.ai.goal.Goal {
        WorkGoal() {
            setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return workZone != 0 && getTarget() == null && !level().isClientSide && !isShadowClone() && !isSleeping();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!(level() instanceof ServerLevel serverLevel)) return;
            WorkZoneData.Zone zone = WorkZoneData.get(serverLevel.getServer()).zone(workZone);
            if (zone == null) {
                setWorkZone(0);
                return;
            }
            WorkerJobs.tick(NarutoNpcEntity.this, zone);
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    /** Someone the player talks to stands still and faces them until the talk ends (tag removed) or the time runs out. */
    public void holdTalk(Player player, int ticks) {
        getPersistentData().putUUID("NsnTalkTo", player.getUUID());
        getPersistentData().putLong("NsnTalkUntil", level().getGameTime() + ticks);
    }

    /** A piece of Katsuyu on the shoulders steers nobody (the game would switch off the walking of a ridden mob). */
    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    /** A story character (the story add-on): placed by hand, no population or unique limit, kept. */
    public void markManualSpawn() {
        manualNpcSpawn = true;
        setPersistenceRequired();
    }

    /** Makes this NPC belong to a player (a hired worker, or one coming back after death). */
    void restoreOwner(@Nullable UUID commander, String village) {
        commanderUuid = commander;
        homeVillage = village == null ? "" : village;
        shinobiOrder = ShinobiOrder.NONE;
        manualNpcSpawn = true;
        setPersistenceRequired();
    }

    /** Owned NPCs keep what they find in their bag (never in their hands). */
    @Override
    public boolean canPickUpLoot() {
        return (commanderUuid != null || villageWorker()) && !isShadowClone();
    }

    @Override
    public boolean wantsToPickUp(ItemStack stack) {
        return canPickUpLoot() && bag.canAddItem(stack);
    }

    @Override
    protected void pickUpItem(net.minecraft.world.entity.item.ItemEntity item) {
        if (returnToOwner(item)) return;
        ItemStack stack = item.getItem();
        int before = stack.getCount();
        ItemStack rest = bag.addItem(stack.copy());
        if (rest.getCount() == before) return;
        onItemPickup(item);
        take(item, before - rest.getCount());
        if (rest.isEmpty()) item.discard();
        else item.setItem(rest);
    }
    /** What a dead player dropped (tagged by DeathDrops) is not loot: an NPC carries it back to its owner, never into its bag. */
    private boolean returnToOwner(net.minecraft.world.entity.item.ItemEntity item) {
        if (!item.getPersistentData().hasUUID(DeathDrops.OWNER) || getServer() == null) return false;
        ServerPlayer owner = getServer().getPlayerList().getPlayer(item.getPersistentData().getUUID(DeathDrops.OWNER));
        if (owner == null || !owner.isAlive()) return true;   // leave it on the ground for them
        ItemStack stack = item.getItem().copy();
        int before = stack.getCount();
        owner.getInventory().add(stack);
        if (stack.getCount() == before) return true;   // their bag is full: it stays where it fell
        onItemPickup(item);
        take(item, before - stack.getCount());
        if (stack.isEmpty()) item.discard();
        else item.setItem(stack);
        return true;
    }

    /** Marks the things a player drops on death with the player, so NPCs hand them back (user, 6 Dec: Hana took the dead player's things). */
    @net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
    public static final class DeathDrops {
        static final String OWNER = "nsn_death_owner";

        private DeathDrops() {
        }

        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void drops(net.minecraftforge.event.entity.living.LivingDropsEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) {
                for (net.minecraft.world.entity.item.ItemEntity drop : event.getDrops()) drop.getPersistentData().putUUID(OWNER, player.getUUID());
            }
        }
    }

    public ShinobiOrder getShinobiOrder() { return shinobiOrder; }
    boolean hasActiveShinobiOrder() { return commanderUuid != null && shinobiOrder != ShinobiOrder.NONE; }

    public void assignOrder(ServerPlayer commander, ShinobiOrder order, @Nullable BlockPos position) {
        // any order calls the shinobi back from work
        if (workZone != 0) {
            WorkZones.leave(this);
            workZone = 0;
        }
        commanderUuid = commander.getUUID();
        villageWorker = false;
        shinobiOrder = order == null ? ShinobiOrder.NONE : order;
        explicitMoveTarget = null;
        orderPosition = position == null ? null : position.immutable();
        setPersistenceRequired();
        // Every new order must re-evaluate its target under that order's own
        // filter. Otherwise a sheep selected by ATTACK_ALL remains targeted
        // after switching to ATTACK_HOSTILES.
        setTarget(null);
        if (level() instanceof ServerLevel serverLevel) refreshOrderTickets(serverLevel, commander);
    }

    public void clearOrder(ServerPlayer commander) {
        if (commanderUuid != null && !commander.getUUID().equals(commanderUuid)) return;
        commanderUuid = null;
        shinobiOrder = ShinobiOrder.NONE;
        orderPosition = null;
        setTarget(null);
        getNavigation().stop();
        releaseOrderTickets();
    }

    public void assignAttackTarget(ServerPlayer commander, LivingEntity target) {
        assignOrder(commander, ShinobiOrder.ATTACK_TARGET, target.blockPosition());
        explicitMoveTarget = target.getUUID();
        setTarget(target);
    }

    public void setTechniqueVisual(int visual, int ticks) {
        entityData.set(TECHNIQUE_VISUAL, Math.max(0, visual));
        techniqueVisualTicks = Math.max(0, ticks);
    }

    public void configureShadowClone(NarutoNpcEntity owner, LivingEntity target, float damage, int lifeTicks) {
        shadowCloneOwnerUuid = owner.getUUID();
        shadowCloneTargetUuid = target.getUUID();
        shadowCloneDamage = Math.max(1.0F, damage);
        shadowCloneLife = Math.max(20, lifeTicks);
        setCustomNameVisible(false);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(1.0D);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(shadowCloneDamage);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.47D);
        setHealth(1.0F);
        setTarget(target);
    }

    public boolean prefersRangedCombat() {
        return switch (getVariant().combatStyle()) {
            case BASIC_FIRE, WEAPON_MASTER, COPY_NINJA, TOAD_SAGE, SHADOW, MIND, INSECT, INK,
                    WOOD_SAGE, WATER_TELEPORT, FIVE_NATURES, SAND, GREAT_WIND, HIDDEN_MIST,
                    ICE_MIRRORS, LAVA_MIST, PARTICLE_STYLE, MADARA, ITACHI, KISAME,
                    EXPLOSIVE_CLAY, PUPPET_POISON, MASKED_HEARTS, SIX_PATHS, PAPER, CATALOG -> true;
            default -> false;
        };
    }

    private void refreshVariantAttributes(NarutoNpcVariant variant, boolean heal) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(variant.health());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(variant.attackDamage());
        // NPC shinobi receive the same multiplicative movement bonus as Speed 70.
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(variant.speed() * 2.05D);
        getAttribute(Attributes.ARMOR).setBaseValue(variant.armor());
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(Math.min(0.82D, 0.08D + variant.armor() / 48.0D));
        if (heal) setHealth((float) variant.health());
    }

    private void equipForVariant(NarutoNpcVariant variant) {
        ItemStack held = legendarySwordFor(variant);
        if (held.isEmpty()) held = switch (variant.combatStyle()) {
            case WEAPON_MASTER, BODY_FLICKER -> new ItemStack(Items.IRON_SWORD);
            case HIDDEN_MIST, KISAME -> new ItemStack(Items.DIAMOND_SWORD);
            case LARIAT, LIGHTNING_ARMOR -> new ItemStack(Items.IRON_SWORD);
            case GREAT_WIND -> new ItemStack(Items.FEATHER);
            case PAPER -> new ItemStack(Items.PAPER);
            case EXPLOSIVE_CLAY -> new ItemStack(Items.CLAY_BALL);
            case PUPPET_POISON -> new ItemStack(Items.STRING);
            case FLYING_RAIJIN -> new ItemStack(Items.IRON_SWORD);
            default -> ItemStack.EMPTY;
        };
        setItemSlot(EquipmentSlot.MAINHAND, held);
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    private static ItemStack legendarySwordFor(NarutoNpcVariant variant) {
        return switch (variant) {
            case ZABUZA, SUIGETSU -> new ItemStack(ModItems.KUBIKIRIBOCHO.get());
            case KISAME, FUGUKI_SUIKAZAN -> new ItemStack(ModItems.SAMEHADA.get());
            case CHOJURO, MANGETSU_HOZUKI -> new ItemStack(ModItems.HIRAMEKAREI.get());
            case AMEYURI_RINGO, RAIGA_KUROSUKI -> new ItemStack(ModItems.KIBA_BLADES.get());
            case JININ_AKEBINO -> new ItemStack(ModItems.KABUTOWARI.get());
            case KUSHIMARU_KURIARARE -> new ItemStack(ModItems.NUIBARI.get());
            case JINPACHI_MUNASHI -> new ItemStack(ModItems.SHIBUKI.get());
            default -> ItemStack.EMPTY;
        };
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
                                        @Nullable SpawnGroupData spawnData, @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData, tag);
        if (getVariant() == NarutoNpcVariant.ROGUE_NINJA) setSkinVariant(random.nextInt(5));
        refreshVariantAttributes(getVariant(), true);
        equipForVariant(getVariant());
        return result;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (isRemoved()) {
            return;
        }
        if (techniqueVisualTicks > 0 && --techniqueVisualTicks == 0) {
            entityData.set(TECHNIQUE_VISUAL, 0);
        }
        if (frameworkArmy != null) return;
        if (isShadowClone()) {
            tickShadowClone();
            return;
        }
        if (isWorker()) return; // workers never cast or fight
        if (abilityCooldown > 0) abilityCooldown--;
        if (substitutionCooldown > 0) substitutionCooldown--;
        updateBattlePhase();
        if (getVariant() == NarutoNpcVariant.DEIDARA && level() instanceof ServerLevel deidaraLevel) DeidaraClanJutsuManager.npcTick(deidaraLevel, this);

        if (moveController() != null) {
            if (tickCount % 20 == 0 && getTarget() instanceof ServerPlayer player
                    && !canUseMoveSetAgainst(player)) setTarget(null);
            moveController.tick();
            if (getTarget() != null) beginCast(getTarget());
            return;
        }

        if (tickCount % 20 == 0 && getTarget() instanceof ServerPlayer player
                && !shouldNaturallyAttackPlayer(player)
                && (commanderUuid == null || shinobiOrder != ShinobiOrder.ATTACK_ALL
                && shinobiOrder != ShinobiOrder.ATTACK_HOSTILES
                && shinobiOrder != ShinobiOrder.ATTACK_AREA)) {
            setTarget(null);
            if (player.getUUID().equals(pendingTargetUuid)) cancelPendingCast();
        }

        int castTicks = getCastTicks();
        if (castTicks > 0) {
            navigation.stop();
            LivingEntity pending = pendingTarget();
            if (pending != null) getLookControl().setLookAt(pending, 30.0F, 30.0F);
            NarutoNpcFirstWaveCombat.emitCastingAura(this);
            NarutoNpcSecondWaveCombat.emitCastingAura(this);
            NarutoNpcExpansionCombat.emitCastingAura(this);
            NarutoNpcRemainingCombat.emitCastingAura(this);
            NarutoNpcCatalogCombat.emitCastingAura(this);
            entityData.set(CAST_TICKS, castTicks - 1);
            if (castTicks == 1) finishCast(pending);
            return;
        }

        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || abilityCooldown > 0 || distanceToSqr(target) > 34.0D * 34.0D) return;
        if (!hasLineOfSight(target) && getVariant().combatStyle() != NarutoNpcVariant.CombatStyle.KAMUI
                && getVariant().combatStyle() != NarutoNpcVariant.CombatStyle.FLYING_RAIJIN) return;
        beginCast(target);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (movementJumpCooldown > 0) movementJumpCooldown--;
        if (level().isClientSide || blocksCombatGoal() || !horizontalCollision || isPassenger()) {
            return;
        }
        if (getTarget() == null && getNavigation().isDone()) {
            return;
        }

        if (!onGround() || movementJumpCooldown > 0) return;
        Vec3 movement = getDeltaMovement();
        // Same vertical multiplier as a player with Jump 100: 0.42 * (1 + 100 * 0.025).
        setDeltaMovement(movement.x, Math.max(1.47D, movement.y), movement.z);
        fallDistance = 0.0F;
        hasImpulse = true;
        movementJumpCooldown = 12;
    }

    private void updateBattlePhase() {
        if (!getVariant().unique() || !(level() instanceof ServerLevel serverLevel)) return;
        float healthRatio = getHealth() / getMaxHealth();
        int nextPhase = healthRatio <= 0.25F ? 2 : healthRatio <= 0.55F ? 1 : 0;
        if (nextPhase <= battlePhase) return;
        NpcMoveController controller = moveController();
        if (controller != null) {
            while (battlePhase < nextPhase) controller.phase(++battlePhase);
            return;
        }
        battlePhase = nextPhase;

        if (battlePhase == 1) {
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 20, 1));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 12, 0));
            serverLevel.sendParticles(ModParticles.CHAKRA_SPARK.get(), getX(), getY() + 1.0D, getZ(),
                    55, 0.75D, 1.0D, 0.75D, 0.12D);
        } else {
            heal(getMaxHealth() * 0.08F);
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 25, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 25, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 15, 1));
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.0D, getZ(),
                    85, 1.0D, 1.25D, 1.0D, 0.18D);
        }
    }

    private void beginCast(LivingEntity target) {
        if (moveController != null) {
            moveController.begin(target);
            return;
        }
        if (getPersistentData().getBoolean("NsnStoryNoJutsu")) return;   // the story's tutorial foe fights hand to hand
        if (NpcSignatureJutsu.pick(this)) {
            pendingSignature = true;
            pendingTargetUuid = target.getUUID();
            entityData.set(NATURE_CAST, 100 + NpcSignatureJutsu.of(getVariant()).kind().ordinal());
            entityData.set(CAST_POSE, 1);
            entityData.set(CAST_TICKS, 16);
            entityData.set(CAST_TOTAL_TICKS, 16);
            setAggressive(true);
            return;
        }
        NpcNatureJutsu.Jutsu nature = NpcNatureJutsu.pick(this, target);
        if (nature != null) {
            pendingNatureJutsu = nature;
            pendingTargetUuid = target.getUUID();
            entityData.set(NATURE_CAST, nature.ordinal() + 1);
            entityData.set(CAST_POSE, 1);
            entityData.set(CAST_TICKS, 14);
            entityData.set(CAST_TOTAL_TICKS, 14);
            setAggressive(true);
            return;
        }
        int selectedCycle = NarutoNpcCombat.selectTechniqueCycle(this, target, abilityCycle);
        int windup = NarutoNpcCombat.windupTicks(getVariant(), selectedCycle);
        if (windup <= 0) return;
        pendingTechniqueCycle = selectedCycle;
        visualTechniqueCycle = selectedCycle;
        pendingTargetUuid = target.getUUID();
        entityData.set(CAST_POSE, NarutoNpcCombat.castPose(getVariant(), selectedCycle));
        entityData.set(CAST_TICKS, windup);
        entityData.set(CAST_TOTAL_TICKS, windup);
        entityData.set(CAST_TECHNIQUE, selectedCycle);
        NarutoNpcCombat.playCastTelegraph(this, selectedCycle);
        if (level() instanceof ServerLevel serverLevel) {
            NpcJutsuVisualCatalog.spawnCharge(serverLevel, this, target, selectedCycle, windup);
        }
        NarutoNpcFirstWaveCombat.beginCastingVisual(this);
        setAggressive(true);
    }

    void finishCast(@Nullable LivingEntity target) {
        if (moveController != null) {
            moveController.finish();
            return;
        }
        entityData.set(CAST_POSE, 0);
        entityData.set(CAST_TOTAL_TICKS, 0);
        setAggressive(false);
        if (pendingSignature) {
            if (target != null && target.isAlive()) NpcSignatureJutsu.cast(this, target);
            pendingSignature = false;
            entityData.set(NATURE_CAST, 0);
            abilityCooldown = 70;
            pendingTargetUuid = null;
            return;
        }
        if (pendingNatureJutsu != null) {
            if (target != null && target.isAlive()) NpcNatureJutsu.cast(this, target, pendingNatureJutsu);
            pendingNatureJutsu = null;
            entityData.set(NATURE_CAST, 0);
            abilityCooldown = 60;
            pendingTargetUuid = null;
            return;
        }
        int usedCycle = pendingTechniqueCycle >= 0 ? pendingTechniqueCycle : abilityCycle;
        visualTechniqueCycle = usedCycle;
        if (target != null && target.isAlive()) {
            NarutoNpcCombat.cast(this, target, usedCycle);
            abilityCycle = usedCycle + 1;
        }
        abilityCooldown = NarutoNpcCombat.cooldownTicks(getVariant(), usedCycle);
        pendingTargetUuid = null;
        pendingTechniqueCycle = -1;
    }

    private void cancelPendingCast() {
        if (moveController != null) moveController.close();
        entityData.set(CAST_POSE, 0);
        entityData.set(CAST_TICKS, 0);
        entityData.set(CAST_TOTAL_TICKS, 0);
        entityData.set(CAST_TECHNIQUE, 0);
        entityData.set(NATURE_CAST, 0);
        pendingNatureJutsu = null;
        pendingSignature = false;
        pendingTargetUuid = null;
        pendingTechniqueCycle = -1;
        setAggressive(false);
    }

    NpcMoveController moveController() {
        if (moveController == null && frameworkArmy == null && level() instanceof ServerLevel) {
            NpcMoveSet set = NpcMoveSetRegistry.get(getVariant());
            if (set != null) moveController = new NpcMoveController(this, set);
        }
        return moveController;
    }

    int combatPhase() { return battlePhase; }
    public String combatMoveId() { return entityData.get(MOVE_ID); }
    public NpcMoveController.Stage combatMoveStage() { return NpcMoveController.Stage.values()[entityData.get(MOVE_STAGE)]; }
    public long combatMoveStart() { return entityData.get(MOVE_START); }
    public int combatMoveDuration() { return entityData.get(MOVE_DURATION); }
    public boolean isMoveActionLocked() { return combatMoveStage() != NpcMoveController.Stage.IDLE; }
    boolean blocksCombatGoal() { return isMoveActionLocked() || frameworkArmy != null; }
    void setFrameworkArmy(NpcCloneArmy army) {
        frameworkArmy = army;
        publishCombatMove("clone_idle", NpcMoveController.Stage.IDLE, level().getGameTime(), 0);
    }

    void publishCombatMove(String id, NpcMoveController.Stage stage, long start, int duration) {
        entityData.set(MOVE_ID, id);
        entityData.set(MOVE_STAGE, stage.ordinal());
        entityData.set(MOVE_START, start);
        entityData.set(MOVE_DURATION, duration);
    }

    void holdMoveAction() {
        navigation.stop();
        getMoveControl().strafe(0, 0);
        setSpeed(0);
        setXxa(0);
        setZza(0);
        setJumping(false);
    }

    void faceMove(Vec3 direction) {
        float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        float pitch = (float) -Math.toDegrees(Math.asin(Mth.clamp(direction.y, -1, 1)));
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        setXRot(pitch);
        Vec3 look = getEyePosition().add(direction.scale(5));
        getLookControl().setLookAt(look.x, look.y, look.z, 180, 180);
    }

    boolean protectsCombatTarget(LivingEntity target) {
        return commanderUuid != null && (commanderUuid.equals(target.getUUID())
                || target instanceof NarutoNpcEntity npc && commanderUuid.equals(npc.commanderUuid));
    }

    boolean canUseMoveSetAgainst(@Nullable LivingEntity target) {
        if (!(level() instanceof ServerLevel level) || !isAlive() || isRemoved() || isNoAi() || isSleeping()
                || isPassenger() || villageWorker() || getPersistentData().getBoolean("NsnStoryNoJutsu")
                || target == null || distanceToSqr(target) > 34 * 34 || !NpcCombatHit.legal(this, target)
                || !NpcCombatHit.loaded(level, getBoundingBox())) return false;
        if (hasActiveShinobiOrder()) {
            return switch (shinobiOrder) {
                case FOLLOW, RETREAT -> false;
                case ATTACK_TARGET -> target.getUUID().equals(explicitMoveTarget) && isValidOrderedTarget(level, target, true);
                case ATTACK_ALL -> isValidOrderedTarget(level, target, true);
                case ATTACK_HOSTILES -> isValidOrderedTarget(level, target, false);
                case ATTACK_AREA -> orderPosition != null
                        && new AABB(orderPosition).inflate(32, 16, 32).contains(target.position())
                        && isValidOrderedTarget(level, target, true);
                case GUARD, DEFEND_AREA, DEFEND_VILLAGE -> orderPosition != null
                        && blockPosition().distSqr(orderPosition) <= 64 && isValidOrderedTarget(level, target, false);
                case NONE -> false;
            };
        }
        return !(target instanceof ServerPlayer player) || shouldNaturallyAttackPlayer(player);
    }

    @Override
    public boolean canSpawnSprintParticle() {
        return !hasParticleFreeMoveSet() && super.canSpawnSprintParticle();
    }

    public boolean hasParticleFreeMoveSet() {
        return NpcMoveSetRegistry.get(getVariant()) != null || combatMoveId().startsWith("clone_");
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == 60 && hasParticleFreeMoveSet()) return;
        super.handleEntityEvent(event);
    }

    public int getNatureCast() { return entityData.get(NATURE_CAST); }

    /**
     * Two layers: legs and idle sway from movement, then arms and torso from what the NPC is doing. Casts
     * share one animation per technique shape (every projectile caster throws the same way, every area
     * caster slams the same way); shared nature jutsu use hand seals.
     */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 4, state -> {
            double speed = getDeltaMovement().horizontalDistance();
            return state.setAndContinue(!state.isMoving() || speed < 0.01D ? IDLE : speed > 0.2D ? RUN : WALK);
        }));
        controllers.add(new AnimationController<>(this, "action", 2, state -> {
            NpcMoveController.Stage stage = combatMoveStage();
            if (stage == NpcMoveController.Stage.COUGH || stage == NpcMoveController.Stage.WINDUP
                    || stage == NpcMoveController.Stage.ACTIVE || getCastTicks() > 0) comboBlow = null;   // a cast cuts the blow off for good
            if (stage == NpcMoveController.Stage.COUGH) return state.setAndContinue(COUGH);
            if (stage == NpcMoveController.Stage.WINDUP || stage == NpcMoveController.Stage.ACTIVE) {
                RawAnimation animation = switch (combatMoveId()) {
                    case ItachiMoveSet.GAZE, ItachiMoveSet.FLAMES -> EYE_CAST;
                    case ItachiMoveSet.BALL -> FIREBALL_CAST;
                    case ItachiMoveSet.YATA -> YATA_CAST;
                    case "clone_kick" -> CLONE_KICK;
                    default -> SEALS;
                };
                return state.setAndContinue(animation);
            }
            if (getCastTicks() > 0) {
                if (getNatureCast() >= 100) {
                    return state.setAndContinue(CAST_ANIMATIONS.get(NpcSignatureJutsu.Kind.values()[getNatureCast() - 100].shape()));
                }
                if (getNatureCast() > 0) return state.setAndContinue(SEALS);
                NpcJutsuVisualCatalog.Shape shape = NpcJutsuVisualCatalog.profile(
                        NpcJutsuVisualCatalog.effect(getVariant(), getCastingTechniqueCycle())).shape();
                return state.setAndContinue(CAST_ANIMATIONS.get(shape));
            }
            boolean fresh = swinging && !comboWasSwinging;
            comboWasSwinging = swinging;
            if (fresh && getMainHandItem().isEmpty() && (ModClientConfig.COMBO_ANIMATION.get() || ModClientConfig.COMBO_FX.get())) {   // bare hands: the next blow of a combo
                long now = level().getGameTime();
                if (comboSet < 0 || now - comboAt > MeleeCombo.WINDOW || ++comboStep >= MeleeCombo.LENGTHS[comboSet]) {
                    comboSet = MeleeCombo.pick(ModClientConfig.COMBO_SETS.get(), getRandom(), MeleeCombo.SETS);
                    comboStep = 0;
                }
                comboAt = now;
                org.narutoshinobinations.mod.client.ComboFx.blow(this, comboSet, comboStep);
                comboBlow = RawAnimation.begin().thenPlay("animation.shinobi.combo_c" + (comboSet + 1) + "_h" + (comboStep + 1));
                if (ModClientConfig.COMBO_ANIMATION.get()) {
                    state.getController().forceAnimationReset();
                    return state.setAndContinue(comboBlow);
                }
                comboBlow = null;   // effects only: the plain swing below
            }
            if (comboBlow != null) {   // the blow plays out after the short vanilla swing is over
                if (!state.getController().hasAnimationFinished()) return state.setAndContinue(comboBlow);
                comboBlow = null;
            }
            if (swinging) return state.setAndContinue(MELEE);
            state.getController().forceAnimationReset();
            return PlayState.STOP;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }

    private void tickShadowClone() {
        if (!(level() instanceof ServerLevel serverLevel) || --shadowCloneLife <= 0) {
            poofShadowClone();
            return;
        }
        Entity targetEntity = shadowCloneTargetUuid == null ? null : serverLevel.getEntity(shadowCloneTargetUuid);
        if (!(targetEntity instanceof LivingEntity target) || !target.isAlive()) {
            poofShadowClone();
            return;
        }
        setTarget(target);
        getLookControl().setLookAt(target, 35.0F, 30.0F);
        if (distanceToSqr(target) > 4.5D) {
            getNavigation().moveTo(target, 1.38D);
            return;
        }
        target.hurt(serverLevel.damageSources().mobAttack(this), shadowCloneDamage);
        serverLevel.sendParticles(ModParticles.IMPACT_RING.get(), target.getX(), target.getY() + 1.0D, target.getZ(),
                14, 0.4D, 0.5D, 0.4D, 0.06D);
        poofShadowClone();
    }

    private void poofShadowClone() {
        if (level() instanceof ServerLevel serverLevel && !isRemoved()) {
            NarutoJutsuFxEntity.spawnSmoke(serverLevel, position());
            serverLevel.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.9D, getZ(),
                    8, 0.35D, 0.45D, 0.35D, 0.035D);
            serverLevel.playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.FIREWORK_ROCKET_BLAST,
                    net.minecraft.sounds.SoundSource.HOSTILE, 0.55F, 1.7F);
        }
        shadowCloneLife = 0;
        discard();
    }

    @Nullable
    private LivingEntity pendingTarget() {
        if (pendingTargetUuid == null || !(level() instanceof ServerLevel serverLevel)) return null;
        Entity entity = serverLevel.getEntity(pendingTargetUuid);
        return entity instanceof LivingEntity living ? living : null;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && SageTraining.sparHit(this, source)) return false;   // a sage's spar: counted, not hurt
        if (frameworkArmy != null) {
            if (!level().isClientSide && amount > 0 && !isInvulnerableTo(source)) frameworkArmy.poof(this);
            return false;
        }
        if (isShadowClone()) {
            poofShadowClone();
            return false;
        }
        Entity attackerEntity = source.getEntity();
        if (attackerEntity != null && isAlliedTo(attackerEntity)) return false;
        if (!level().isClientSide && attackerEntity instanceof LivingEntity attacker && !getPersistentData().getBoolean("NsnStoryFoe")) alertResponseGroup(attacker);

        NpcMoveController controller = moveController();
        if (controller != null && attackerEntity instanceof LivingEntity attacker && protectsCombatTarget(attacker)) return false;
        if (!level().isClientSide && controller == null && getVariant().unique() && substitutionCooldown <= 0
                && source.getEntity() instanceof LivingEntity && random.nextFloat() < 0.09F) {
            Vec3 old = position();
            for (int attempt = 0; attempt < 8; attempt++) {
                double angle = random.nextDouble() * Math.PI * 2.0D;
                double distance = 2.5D + random.nextDouble() * 3.5D;
                if (randomTeleport(getX() + Math.cos(angle) * distance, getY(), getZ() + Math.sin(angle) * distance, true)) {
                    if (level() instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.CLOUD, old.x, old.y + 0.9D, old.z, 38, 0.55D, 0.8D, 0.55D, 0.08D);
                        serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, old.x, old.y + 0.5D, old.z, 8, 0.3D, 0.5D, 0.3D, 0.03D);
                    }
                    substitutionCooldown = 100;
                    return false;
                }
            }
        }
        if (controller != null) amount = controller.guard(source, amount);
        boolean hurt = super.hurt(source, amount);
        if (hurt && controller != null) controller.pressured(attackerEntity);
        if (hurt && !level().isClientSide && getVariant().hostile() && source.getEntity() instanceof ServerPlayer hitter
                && !getPersistentData().getBoolean("NsnStoryFoe")) {
            PlayerNinjaProgressData.addGrudge(hitter, grudgeGroup());   // strike one of them and the whole group remembers
        }
        return hurt;
    }

    private void alertResponseGroup(LivingEntity attacker) {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        AABB alertArea = getBoundingBox().inflate(48.0D, 18.0D, 48.0D);
        for (NarutoNpcEntity ally : serverLevel.getEntitiesOfClass(NarutoNpcEntity.class, alertArea,
                npc -> npc.isAlive() && NarutoNpcDiplomacy.shareResponseGroup(getVariant(), npc.getVariant()))) {
            if (!ally.isAlliedTo(attacker)) ally.setTarget(attacker);
        }
    }

    @Override
    public void setTarget(LivingEntity target) {
        if (target instanceof NarutoNpcEntity npc && sharesFrameworkCloneOwner(npc)) return;
        // HurtByTargetGoal and scripted orders must never turn village allies against each other;
        // workers never take a target at all, whatever hits them or whatever they are ordered. Nor does a village
        // shinobi turn on livestock: a goat butting a rancher was hunted down and the herd lost it (11-21).
        boolean livestock = target instanceof net.minecraft.world.entity.animal.Animal && !getVariant().hostile();
        boolean commander = target != null && commanderUuid != null && commanderUuid.equals(target.getUUID());
        super.setTarget(target != null && (isWorker() || isAlliedTo(target) || livestock || commander) ? null : target);
        if (moveController != null && moveController.target() != null && getTarget() != moveController.target()) moveController.close();
    }

    @Override
    public boolean doHurtTarget(Entity entity) {
        if (blocksCombatGoal()) return false;
        if (isShadowClone() && entity instanceof LivingEntity target && level() instanceof ServerLevel serverLevel) {
            boolean hit = target.hurt(serverLevel.damageSources().mobAttack(this), shadowCloneDamage);
            if (hit) {
                serverLevel.sendParticles(ModParticles.IMPACT_RING.get(), target.getX(), target.getY() + 1.0D, target.getZ(),
                        14, 0.4D, 0.5D, 0.4D, 0.06D);
                poofShadowClone();
            }
            return hit;
        }
        boolean hit = super.doHurtTarget(entity);
        if (hit && getVariant().combatStyle() == NarutoNpcVariant.CombatStyle.RITUAL) heal(5.0F);
        return hit;
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        if (entity instanceof NarutoNpcEntity other) {
            if (sharesFrameworkCloneOwner(other)) return true;
            return level() instanceof ServerLevel serverLevel
                    ? NarutoNpcDiplomacy.areAllied(serverLevel, getVariant(), other.getVariant())
                    : NarutoNpcDiplomacy.areAllied(getVariant(), other.getVariant());
        }
        if (entity instanceof Player && getPersistentData().getBoolean("NsnStoryFoe")) return false;   // an add-on's story foe, whatever its village
        if (entity instanceof ServerPlayer player && level() instanceof ServerLevel serverLevel) {
            ShinobiVillage npcVillage = VillageAffiliation.of(getVariant());
            if (npcVillage != null && VillageUnion.leads(player)) return true;   // the Union's Kage
            if (VillageBoundaryManager.isFormerVillageEnemy(player, npcVillage)) return false;
            if (npcVillage != null && PlayerNinjaProgressData.declaredWar(player)) return false;   // he declared war on the villages
            if (AffiliationManager.isOrganizationMember(player, getVariant())) return true;
            return VillageAffiliation.areProtectedAllies(serverLevel, this, player);
        }
        return super.isAlliedTo(entity);
    }

    private boolean sharesFrameworkCloneOwner(NarutoNpcEntity other) {
        if (frameworkArmy == null && other.frameworkArmy == null) return false;
        UUID owner = frameworkArmy == null ? getUUID() : shadowCloneOwnerUuid;
        UUID otherOwner = other.frameworkArmy == null ? other.getUUID() : other.shadowCloneOwnerUuid;
        return owner.equals(otherOwner);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        // the bed scroll picks this shinobi itself
        if (player.getItemInHand(hand).getItem() instanceof BedScrollItem) return InteractionResult.PASS;
        // the owner opens the NPC's armour, hands and bag; so do the Kage and those the Kage allows, for their village's shinobi
        if (player.isShiftKeyDown() && !isShadowClone() && (isOwnedBy(player)
                || player instanceof ServerPlayer gearPlayer && WorkZones.canOpenGear(gearPlayer, this))) {
            if (player instanceof ServerPlayer serverPlayer) NpcInventoryMenu.open(serverPlayer, this);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!level().isClientSide && player instanceof ServerPlayer serverPlayer
                && BijuuLocatorMissionManager.interact(serverPlayer, this)) {
            return InteractionResult.CONSUME;
        }
        if (!level().isClientSide && player instanceof ServerPlayer serverPlayer
                && getVariant() != NarutoNpcVariant.MISSION_BROKER
                && MissionManager.interact(serverPlayer, this)) {
            return InteractionResult.CONSUME;
        }
        // a right click opens its things and job panel: for its owner, for those who run the village's workers, and
        // for the Kage and those the Kage allows, any shinobi of their own village (named ones too)
        if (getVariant() != NarutoNpcVariant.MISSION_BROKER && !isShadowClone() && player instanceof ServerPlayer serverPlayer
                && (isOwnedBy(player) || WorkZones.canDirect(serverPlayer, this) || WorkZones.canOpenGear(serverPlayer, this))) {
            NpcInventoryMenu.open(serverPlayer, this);
            return InteractionResult.CONSUME;
        }
        if (getVariant() != NarutoNpcVariant.MISSION_BROKER) {
            if (level().isClientSide && isOwnedBy(player)) return InteractionResult.SUCCESS;
            return super.mobInteract(player, hand);
        }
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;

        if (player.isShiftKeyDown()) {
            NarutoNpcVariant selected = cycleTrackerSelection(serverPlayer);
            player.sendSystemMessage(ModText.text("message.tracker_selected", selected.displayComponent()));
            return InteractionResult.CONSUME;
        }

        NarutoNpcVariant selected = selectedTrackerVariant(serverPlayer);
        BlockPos targetPosition = NarutoWorldData.get(serverPlayer.serverLevel()).position(selected);
        if (targetPosition == null || !NarutoWorldData.get(serverPlayer.serverLevel()).isAlive(selected)) {
            player.sendSystemMessage(ModText.text("message.tracker_target_unavailable", selected.displayComponent()));
            return InteractionResult.CONSUME;
        }
        if (!consumeRyo(serverPlayer, TRACKER_PRICE)) {
            player.sendSystemMessage(ModText.text("message.not_enough_ryo", TRACKER_PRICE));
            return InteractionResult.CONSUME;
        }

        ItemStack compass = new ItemStack(Items.COMPASS);
        CompoundTag tag = compass.getOrCreateTag();
        tag.put("LodestonePos", NbtUtils.writeBlockPos(targetPosition));
        tag.putString("LodestoneDimension", ShinobiDimensions.SHINOBI_WORLD.location().toString());
        tag.putBoolean("LodestoneTracked", false);
        compass.setHoverName(ModText.text("item.tracker_compass", selected.displayComponent()));
        if (!serverPlayer.getInventory().add(compass)) serverPlayer.drop(compass, false);
        player.sendSystemMessage(ModText.text("message.tracker_purchased", selected.displayComponent(), TRACKER_PRICE));
        return InteractionResult.CONSUME;
    }

    private NarutoNpcVariant cycleTrackerSelection(ServerPlayer player) {
        List<NarutoNpcVariant> variants = NarutoNpcVariant.uniqueCharacters();
        int next = (PlayerNinjaProgressData.trackerSelection(player) + 1) % variants.size();
        PlayerNinjaProgressData.setTrackerSelection(player, next);
        return variants.get(next);
    }

    private NarutoNpcVariant selectedTrackerVariant(ServerPlayer player) {
        List<NarutoNpcVariant> variants = NarutoNpcVariant.uniqueCharacters();
        return variants.get(Math.floorMod(PlayerNinjaProgressData.trackerSelection(player), variants.size()));
    }

    /** What it shows in an armor slot: what it wears, else (drawn only) its own set. */
    /** What is drawn on it: only what it really wears (its set is put on it for real, see {@link #dressInOwnSet}). */
    public ItemStack displayArmor(EquipmentSlot slot) {
        return getItemBySlot(slot);
    }

    private static final String DRESSED = "naruto_shinobi_nations_dressed";

    /**
     * Once in its life a shinobi puts on its own set (Kakashi's, a village vest, the Akatsuki cloak...) for real, so
     * what is seen on it is in its inventory and can be taken off it. Only into empty slots; never again once done,
     * so armour taken away stays taken. Not dropped when it dies (as before, when the set was only drawn).
     */
    void dressInOwnSet() {
        if (getPersistentData().getBoolean(DRESSED) || isShadowClone()) return;
        getPersistentData().putBoolean(DRESSED, true);
        if (isWorker()) return;
        ShinobiArmorSet set = ShinobiArmorSet.forNpc(getVariant());
        if (set == null) return;
        for (net.minecraft.world.item.ArmorItem.Type type : ShinobiArmorSet.TYPES) {
            if (!getItemBySlot(type.getSlot()).isEmpty()) continue;
            setItemSlot(type.getSlot(), set.item(type).getDefaultInstance());
            setDropChance(type.getSlot(), 0.0F);
        }
    }

    static boolean payRyo(ServerPlayer player, int amount) {
        return player.isCreative() || consumeRyo(player, amount);
    }

    private static boolean consumeRyo(ServerPlayer player, int amount) {
        if (countRyo(player) < amount) return false;
        int remaining = amount;
        for (int slot = 0; slot < player.getInventory().getContainerSize() && remaining > 0; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.is(ModItems.RYO.get())) continue;
            int taken = Math.min(remaining, stack.getCount());
            stack.shrink(taken);
            remaining -= taken;
        }
        return remaining == 0;
    }

    public static int countRyo(Player player) {
        int total = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(ModItems.RYO.get())) total += stack.getCount();
        }
        return total;
    }

    @Override
    public void tick() {
        super.tick();
        if (moveController != null && moveController.target() != null && !moveController.validEncounter()) moveController.close();
        if (!level().isClientSide && isSleeping() && !asleepByGoal) stopSleeping();   // see asleepByGoal
        if (!isMoveActionLocked() && !level().isClientSide && getPersistentData().hasUUID("NsnTalkTo") && level() instanceof ServerLevel talkLevel) {
            // in a conversation (holdTalk): stand still, face the one it talks to
            if (talkLevel.getGameTime() > getPersistentData().getLong("NsnTalkUntil")) {
                getPersistentData().remove("NsnTalkTo");
            } else if (talkLevel.getPlayerByUUID(getPersistentData().getUUID("NsnTalkTo")) != null) {
                Player listener = talkLevel.getPlayerByUUID(getPersistentData().getUUID("NsnTalkTo"));
                getNavigation().stop();
                setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
                lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, listener.getEyePosition());
                setYBodyRot(getYRot());
                setYHeadRot(getYRot());
            }
        }
        if (!level().isClientSide && getVariant() == NarutoNpcVariant.MISSION_BROKER) {
            discard();
            return;
        }
        if (!level().isClientSide && tickCount % 100 == 0 && level() instanceof ServerLevel hireLevel
                && ShinobiHire.expired(this, hireLevel.getServer().overworld().getGameTime())) {
            discard();   // its contract is over: back to its organisation
            return;
        }
        if (!level().isClientSide && !isShadowClone() && isTheOne()
                && tickCount % 100 == 0 && level() instanceof ServerLevel serverLevel) {
            NarutoWorldData.get(serverLevel).updatePosition(getVariant(), getUUID(), blockPosition());
        }
        if (!level().isClientSide && !isShadowClone()) {
            if (!organizationHomeMigrated && (tickCount == 1 || (tickCount + getId()) % 20 == 0)
                    && level() instanceof ServerLevel migrationLevel) {
                migrateOrganizationHome(migrationLevel);
            }
            // every five seconds, and a second after loading (an order may be waiting for it)
            if (((tickCount + getId()) % 100 == 0 || tickCount == 20) && level() instanceof ServerLevel rosterLevel) VillageRosterData.note(rosterLevel, this);
            if (tickCount % 20 == 0) {
                if (level() instanceof ServerLevel foodLevel) tickFoodAndRest(foodLevel);
                dressInOwnSet();
                if (villageKey() != null && level() instanceof ServerLevel fightLevel) VillageFirefighting.noteFight(fightLevel, this, villageKey());
                if (!isMoveActionLocked() && (moveController == null || getTarget() == null)) {
                    tickStuckRecovery();
                    tickTravelBlink();
                }
            }
            // Order targeting still runs while the move owns movement.
            if (isMoveActionLocked()) {
                tickShinobiOrder();
                holdMoveAction();
            } else {
                tickWaterWalking();
                if (!tickMobilization()) tickShinobiOrder();
                if (moveController == null) tickCombatMobility();
                tickDefaultKageHome();
            }
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        fallDistance = 0.0F;
        return false;
    }

    @Override
    public int getMaxFallDistance() {
        return 256;
    }

    /**
     * Shinobi get hungry half as fast as a player (a point every two minutes, 20 full) and eat when down to 14: from
     * the bag, else from the village stores. Fed (6 or more) and out of a fight for five seconds, they heal half a
     * heart every two seconds. Starving, they do not heal.
     */
    private void tickFoodAndRest(ServerLevel level) {
        CompoundTag data = getPersistentData();
        long now = level.getGameTime();
        int food = data.contains("NsnFood") ? data.getInt("NsnFood") : 20;
        if (!data.contains("NsnFoodAt")) data.putLong("NsnFoodAt", now);
        if (now - data.getLong("NsnFoodAt") >= 2400) {
            food = Math.max(0, food - 1);
            data.putLong("NsnFoodAt", now);
        }
        if (food <= 14 && tickCount % 200 == 0) food = Math.min(20, food + eat(level));
        data.putInt("NsnFood", food);
        // sleep: a village's shinobi and workers need a night in a bed; one that went a whole night without is tired
        // (damage, speed and healing at 75%) until it sleeps again
        if (isSleeping() || !data.contains("NsnSleptAt")) data.putLong("NsnSleptAt", now);
        boolean tired = tired();
        if (tickCount % 100 == 0) applyTired(tired);
        if (food >= 6 && getTarget() == null && getHealth() < getMaxHealth() && tickCount - getLastHurtByMobTimestamp() > 100
                && tickCount % 40 == 0) {
            heal(tired ? 0.75F : 1.0F);   // this runs once a second: sleepless, it heals at 75%
        }
    }

    private static final java.util.UUID TIRED_SPEED = java.util.UUID.fromString("6f1d0b6e-3c5a-4d8e-9a71-2b8c4e1f5a01");
    private static final java.util.UUID TIRED_DAMAGE = java.util.UUID.fromString("6f1d0b6e-3c5a-4d8e-9a71-2b8c4e1f5a02");
    /** Longer than a day and a night (24 000 ticks) since it last slept: it missed a whole night. */
    private static final long TIRED_AFTER = 30000L;

    /**
     * Tired: a village's shinobi or worker that has not slept in a bed for a whole night (a bed each: see BedData;
     * not counting shadow clones, those out on a player's orders, or the hostile).
     */
    public boolean tired() {
        if (!(level() instanceof ServerLevel level) || villageKey() == null || isShadowClone() || getVariant().hostile()
                || commanderUuid != null && shinobiOrder != ShinobiOrder.NONE) return false;
        CompoundTag data = getPersistentData();
        return data.contains("NsnSleptAt") && level.getGameTime() - data.getLong("NsnSleptAt") > TIRED_AFTER;
    }

    private void applyTired(boolean tired) {
        tiredModifier(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, TIRED_SPEED, tired);
        tiredModifier(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, TIRED_DAMAGE, false);   // damage: every hit it deals, jutsu too (NarutoShinobiNationsEvents)
    }

    private void tiredModifier(net.minecraft.world.entity.ai.attributes.Attribute attribute, java.util.UUID id, boolean on) {
        net.minecraft.world.entity.ai.attributes.AttributeInstance instance = getAttribute(attribute);
        if (instance == null) return;
        boolean has = instance.getModifier(id) != null;
        if (on && !has) instance.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(id, "Sleepless", -0.25,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL));
        else if (!on && has) instance.removeModifier(id);
    }

    /**
     * Eats one thing: the best it can get (cooked before raw, never rotten flesh or poison while there is better),
     * from its bag, else from the village's stores: the depots and the crafters' kitchen chests (where cooked meat is
     * kept). How much it fed, 0 if there was nothing.
     */
    private int eat(ServerLevel level) {
        java.util.List<net.minecraft.world.Container> sources = new java.util.ArrayList<>();
        sources.add(bag);
        String village = villageKey();
        if (village != null) {
            VillageDepotData depots = VillageDepotData.get(level.getServer());
            for (VillageDepotData.Depot depot : depots.depots(village)) {
                if (!depot.dimension().equals(level.dimension())) continue;
                VillageDepotBlockEntity chest = depots.chest(level.getServer(), depot);
                if (chest != null) sources.add(chest.items());
            }
            for (WorkZoneData.Zone zone : WorkZoneData.get(level.getServer()).zonesOf(village)) {
                if (zone.job == WorkZoneData.Job.CRAFT && zone.dimension.equals(level.dimension())) {
                    sources.addAll(WorkerJobs.stores(level, zone, new java.util.ArrayList<>()));
                }
            }
        }
        // the bag first if it holds anything fit to eat; else the best in the stores
        net.minecraft.world.Container from = null;
        int bestSlot = -1;
        double best = 0;
        for (net.minecraft.world.Container source : sources) {
            for (int slot = 0; slot < source.getContainerSize(); slot++) {
                double score = foodScore(source.getItem(slot));
                if (score > best) {
                    best = score;
                    from = source;
                    bestSlot = slot;
                }
            }
            if (source == bag && best >= 2) break;
        }
        if (from == null) return 0;
        ItemStack stack = from.getItem(bestSlot);
        int food = stack.getFoodProperties(this) == null ? 1 : stack.getFoodProperties(this).getNutrition();
        stack.shrink(1);
        from.setChanged();
        return food;
    }

    /** How good a thing is to eat (0: not food); food that sickens counts least. */
    private double foodScore(ItemStack stack) {
        if (stack.isEmpty() || !stack.isEdible()) return 0;
        net.minecraft.world.food.FoodProperties food = stack.getFoodProperties(this);
        if (food == null) return 0.5;
        boolean sickens = food.getEffects().stream().anyMatch(effect -> !effect.getFirst().getEffect().isBeneficial());
        return sickens ? 0.5 : food.getNutrition() + food.getSaturationModifier();
    }

    /** Where it was last trying to get to, and when; null when nowhere. */
    private BlockPos stuckGoal;
    /** A fire the village sent it to put out (VillageFirefighting), or null. */
    BlockPos fireOrder;
    /** The gift trip it carries for (GiftCaravans; 0: none), and where that trip has it walk (carrying or meeting one). */
    int giftCaravan;
    BlockPos giftWalk;
    private long stuckGoalAt;

    /**
     * Its paths remember where they were asked to go even when no path is found (a wall all the way round: the
     * request gives nothing back, so nothing else would know it wanted to go there), for the stuck check's blink.
     */
    @Override
    protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level) {
        return new net.minecraft.world.entity.ai.navigation.GroundPathNavigation(this, level) {
            @Override
            public net.minecraft.world.level.pathfinder.Path createPath(BlockPos pos, int accuracy) {
                wanted(pos);
                return super.createPath(pos, accuracy);
            }

            @Override
            public net.minecraft.world.level.pathfinder.Path createPath(Entity entity, int accuracy) {
                wanted(entity.blockPosition());
                return super.createPath(entity, accuracy);
            }

            // a Fuin gate is open to shinobi (animals see it as a wall): their paths go through it
            @Override
            protected net.minecraft.world.level.pathfinder.PathFinder createPathFinder(int maxVisitedNodes) {
                nodeEvaluator = new net.minecraft.world.level.pathfinder.WalkNodeEvaluator() {
                    @Override
                    public net.minecraft.world.level.pathfinder.BlockPathTypes getBlockPathType(net.minecraft.world.level.BlockGetter getter, int x, int y, int z) {
                        if (getter.getBlockState(new BlockPos(x, y, z)).getBlock() instanceof FuinGateBlock) return net.minecraft.world.level.pathfinder.BlockPathTypes.OPEN;
                        return super.getBlockPathType(getter, x, y, z);
                    }
                };
                nodeEvaluator.setCanPassDoors(true);
                return new net.minecraft.world.level.pathfinder.PathFinder(nodeEvaluator, maxVisitedNodes);
            }
        };
    }

    private void wanted(BlockPos pos) {
        if (pos == null || level().isClientSide) return;
        stuckGoal = pos.immutable();
        stuckGoalAt = level().getGameTime();
    }

    /** For tests: one stuck check, as the NPC makes every second. */
    void tickStuckRecoveryForTest() {
        tickStuckRecovery();
    }

    private void tickStuckRecovery() {
        if (!(level() instanceof ServerLevel serverLevel) || isNoAi()) return;   // one made to stand still is not stuck
        if (stuckTeleportCooldown > 0) stuckTeleportCooldown = Math.max(0, stuckTeleportCooldown - 20);
        // where it is trying to get to: its path's end, or its target; a path that gave up at a wall still counts
        long now = serverLevel.getGameTime();
        BlockPos navGoal = getNavigation().getTargetPos();
        if (getTarget() != null && getTarget().isAlive()) {
            stuckGoal = getTarget().blockPosition();
            stuckGoalAt = now;
        } else if (!getNavigation().isDone() && navGoal != null) {
            stuckGoal = navGoal;
            stuckGoalAt = now;
        }
        if (isSleeping()) stuckGoal = null;
        boolean blocked = stuckGoal != null && now - stuckGoalAt < 600 && stuckGoal.distSqr(blockPosition()) > 25;
        boolean pursuing = (getTarget() != null && getTarget().isAlive())
                || !getNavigation().isDone() || hasDistantOrderDestination(serverLevel) || blocked;
        if (!pursuing) {
            lastProgressPosition = position();
            stuckTicks = 0;
            return;
        }
        if (lastProgressPosition == null || position().distanceToSqr(lastProgressPosition) >= 0.64D) {
            lastProgressPosition = position();
            stuckTicks = 0;
            return;
        }
        stuckTicks += 20;
        if (stuckTicks < 100 || stuckTeleportCooldown > 0) return;
        // five seconds without getting anywhere (a wall, a fence, a cliff): it blinks 15-20 blocks on toward where it is going
        if (stuckGoal != null && stuckGoal.distSqr(blockPosition()) > 25
                && blinkToward(serverLevel, stuckGoal, Math.sqrt(stuckGoal.distSqr(blockPosition())))) {
            stuckTeleportCooldown = 200;
            lastProgressPosition = position();
            stuckTicks = 0;
            if (getTarget() == null) getNavigation().moveTo(stuckGoal.getX() + 0.5D, stuckGoal.getY(), stuckGoal.getZ() + 0.5D, 1.0D);
            return;
        }
        if (teleportOutOfObstacle(serverLevel)) {
            getNavigation().stop();
            fallDistance = 0.0F;
            stuckTeleportCooldown = STUCK_TELEPORT_COOLDOWN_TICKS;
        }
        lastProgressPosition = position();
        stuckTicks = 0;
    }

    /**
     * Adds short shinobi evasions between casts.  The maneuver is velocity
     * based (not a teleport), so opponents can still read and intercept it.
     * Defensive squad orders deliberately suppress it to keep commanded NPCs
     * inside their assigned area.
     */
    private void tickCombatMobility() {
        if (combatMobilityCooldown > 0) {
            combatMobilityCooldown--;
            return;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || getCastTicks() > 0 || isPassenger()
                || !onGround() || isWaterWalking()) return;
        if (hasActiveShinobiOrder() && shinobiOrder != ShinobiOrder.ATTACK_TARGET
                && shinobiOrder != ShinobiOrder.ATTACK_AREA
                && shinobiOrder != ShinobiOrder.ATTACK_ALL
                && shinobiOrder != ShinobiOrder.ATTACK_HOSTILES) return;

        Vec3 toward = target.position().subtract(position());
        double distance = toward.horizontalDistance();
        if (distance < 0.25D || distance > 27.0D) return;
        toward = new Vec3(toward.x, 0.0D, toward.z).normalize();
        Vec3 lateral = new Vec3(-toward.z, 0.0D, toward.x)
                .scale(random.nextBoolean() ? 1.0D : -1.0D);

        double rankFactor = switch (getVariant().rank()) {
            case ACADEMY_STUDENT -> 0.66D;
            case GENIN -> 0.78D;
            case CHUNIN -> 0.92D;
            case JONIN -> 1.06D;
            case ANBU -> 1.16D;
            case HALF_KAGE -> 1.24D;
            case KAGE -> 1.32D;
        };
        Vec3 launch;
        if (distance < 4.25D) {
            // Escape close pressure diagonally instead of running straight
            // backwards, which tends to look robotic and catches on blocks.
            launch = toward.scale(-0.58D).add(lateral.scale(0.42D));
        } else if (distance > 14.0D && !prefersRangedCombat()) {
            launch = toward.scale(0.82D).add(lateral.scale(0.16D));
        } else {
            double forwardBias = prefersRangedCombat() ? -0.12D : 0.20D;
            launch = lateral.scale(0.72D).add(toward.scale(forwardBias));
        }

        launch = launch.normalize().scale((0.48D + random.nextDouble() * 0.13D) * rankFactor);
        double vertical = (0.31D + random.nextDouble() * 0.10D) * Math.min(1.22D, rankFactor);
        navigation.stop();
        setDeltaMovement(launch.x, vertical, launch.z);
        fallDistance = 0.0F;
        hasImpulse = true;
        getLookControl().setLookAt(target, 45.0F, 35.0F);

        if (level() instanceof ServerLevel serverLevel) {
            switch (getVariant().combatStyle()) {
                case BODY_FLICKER, FLYING_RAIJIN, LIGHTNING_ARMOR, LARIAT ->
                        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                                getX(), getY() + 0.45D, getZ(), 7, 0.28D, 0.28D, 0.28D, 0.04D);
                case HIDDEN_MIST, WATER_TELEPORT, ICE_MIRRORS ->
                        serverLevel.sendParticles(ParticleTypes.SPLASH,
                                getX(), getY() + 0.30D, getZ(), 7, 0.30D, 0.16D, 0.30D, 0.08D);
                default -> serverLevel.sendParticles(ModParticles.CHAKRA_SPARK.get(),
                        getX(), getY() + 0.45D, getZ(), 5, 0.25D, 0.24D, 0.25D, 0.035D);
            }
        }

        int baseDelay = switch (getVariant().rank()) {
            case ACADEMY_STUDENT -> 76;
            case GENIN -> 62;
            case CHUNIN -> 50;
            case JONIN -> 40;
            case ANBU -> 34;
            case HALF_KAGE -> 30;
            case KAGE -> 26;
        };
        combatMobilityCooldown = Math.max(18, baseDelay - (getVariant().unique() ? 7 : 0)
                + random.nextInt(15));
    }

    private boolean teleportOutOfObstacle(ServerLevel level) {
        Vec3 preferred = stuckRecoveryDestination(level).subtract(position());
        preferred = new Vec3(preferred.x, 0.0D, preferred.z);
        if (preferred.lengthSqr() < 0.001D) preferred = new Vec3(0.0D, 0.0D, 1.0D);
        preferred = preferred.normalize();
        for (int attempt = 0; attempt < 18; attempt++) {
            double angle = (random.nextDouble() - 0.5D) * Math.PI * 0.75D;
            double distance = 8.0D + random.nextDouble() * 12.0D;
            Vec3 direction = preferred.yRot((float)angle);
            int x = Mth.floor(getX() + direction.x * distance);
            int z = Mth.floor(getZ() + direction.z * distance);
            BlockPos column = new BlockPos(x, blockPosition().getY(), z);
            if (!level.hasChunkAt(column)) continue;
            BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            AABB destination = getBoundingBox().move(
                    x + 0.5D - getX(), ground.getY() - getY(), z + 0.5D - getZ());
            if (!level.noCollision(this, destination)) continue;
            teleportTo(x + 0.5D, ground.getY(), z + 0.5D);
            return true;
        }
        return false;
    }

    private Vec3 stuckRecoveryDestination(ServerLevel level) {
        LivingEntity combatTarget = getTarget();
        if (combatTarget != null && combatTarget.isAlive()) return combatTarget.position();
        if (shinobiOrder == ShinobiOrder.FOLLOW && commanderUuid != null) {
            ServerPlayer commander = level.getServer().getPlayerList().getPlayer(commanderUuid);
            if (commander != null && commander.serverLevel() == level) return commander.position();
        }
        if (orderPosition != null) return Vec3.atCenterOf(orderPosition);
        return position().add(getLookAngle().scale(20.0D));
    }

    private boolean hasDistantOrderDestination(ServerLevel level) {
        if (commanderUuid == null || shinobiOrder == ShinobiOrder.NONE) return false;
        if (shinobiOrder == ShinobiOrder.FOLLOW) {
            ServerPlayer commander = level.getServer().getPlayerList().getPlayer(commanderUuid);
            return commander != null && commander.serverLevel() == level && distanceToSqr(commander) > 16.0D;
        }
        if (orderPosition == null) return false;
        double allowedDistance = switch (shinobiOrder) {
            case RETREAT -> 16.0D;
            case GUARD, DEFEND_VILLAGE, DEFEND_AREA -> 64.0D;
            case ATTACK_AREA -> 256.0D;
            default -> Double.MAX_VALUE;
        };
        return blockPosition().distSqr(orderPosition) > allowedDistance;
    }

    private void tickDefaultKageHome() {
        if (tickCount % 100 != 0 || !(level() instanceof ServerLevel serverLevel)) return;
        if (!getPersistentData().getString("NsnStoryNpc").isEmpty()) return;   // an add-on's story holds them elsewhere for now
        ShinobiVillage village = VillageAffiliation.of(getVariant());
        if (village == null || !VillageGovernanceData.isDefaultKage(getVariant(), village)) return;
        ShinobiMapZones.Zone zone = ShinobiMapZones.forFaction(getVariant().faction());
        if (zone == null) return;
        BlockPos center = zone.horizontalCenter();
        if (blockPosition().distSqr(center.atY(getBlockY())) < 25600.0D) return;   // center sits at y 0: measure across the ground only
        BlockPos safe = GiftCaravans.ground(serverLevel, center);   // loads the chunk first: an unloaded one reads as the world's floor (y -64)
        teleportTo(safe.getX() + 0.5D, safe.getY(), safe.getZ() + 0.5D);
        setTarget(null);
        getNavigation().stop();
    }

    /** Mobilized village, if this shinobi answers the call (cached each second). */
    private String mobilizedVillage;

    /** The village this shinobi belongs to: its owner's village, else its own village (land key). */
    @Nullable
    String villageKey() {
        if ((commanderUuid != null || villageWorker) && !homeVillage.isEmpty()) return homeVillage;
        ShinobiVillage village = VillageAffiliation.of(getVariant());
        return village == null ? null : village.key();
    }

    /**
     * Mobilization: workers and those at work stay put; every other shinobi of the village goes home (a Shunshin
     * when far or in another world) and fights whoever attacks the village there. True while it is under the call.
     */
    private boolean tickMobilization() {
        if (!(level() instanceof ServerLevel level)) return false;
        if (tickCount % 20 == 0) {
            String village = villageWorker() || workZone != 0 || getVariant().hostile() ? null : villageKey();
            boolean called = village != null && MobilizationData.get(level.getServer()).mobilized(village) && hearsCall(level, village);
            if (!called && mobilizedVillage != null && commanderUuid == null) releaseOrderTickets();
            mobilizedVillage = called ? village : null;
        }
        if (mobilizedVillage == null) return false;
        if (tickCount % 10 != 0) return true;
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || !MobilizationData.inArea(level, mobilizedVillage, target.blockPosition())) {
            if (target != null) setTarget(null);
            LivingEntity attacker = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(40.0D, 16.0D, 40.0D),
                            other -> isVillageAttacker(level, other)).stream()
                    .min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
            if (attacker != null) {
                setTarget(attacker);
                return true;
            }
        } else {
            return true; // fighting
        }
        if (MobilizationData.inArea(level, mobilizedVillage, blockPosition())) {
            if (commanderUuid == null && tickCount % 100 == 0) releaseOrderTickets(); // home: no need to hold chunks
            return true;
        }
        BlockPos center = MobilizationData.center(level, mobilizedVillage);
        if (center == null) return true;
        ServerLevel home = level.getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
        if (home == null) return true;
        if (level != home) {
            // from another world: it comes out 300 blocks from the village and runs the rest
            double angle = random.nextDouble() * Math.PI * 2.0D;
            BlockPos ground = home.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    center.offset((int) (Math.cos(angle) * 300.0D), 0, (int) (Math.sin(angle) * 300.0D)));
            changeDimension(home, new net.minecraftforge.common.util.ITeleporter() {
                @Override
                public net.minecraft.world.level.portal.PortalInfo getPortalInfo(Entity entity, ServerLevel destination,
                                                                              java.util.function.Function<ServerLevel, net.minecraft.world.level.portal.PortalInfo> defaultPortalInfo) {
                    return new net.minecraft.world.level.portal.PortalInfo(Vec3.atBottomCenterOf(ground), Vec3.ZERO, entity.getYRot(), entity.getXRot());
                }
            });
            return true;
        }
        // runs home however far it is, keeping the chunks on its way loaded
        if (tickCount % 20 == 0) {
            updateOrderTicket(level, new ChunkPos(blockPosition()), true);
            updateOrderTicket(level, new ChunkPos(routeWaypoint(level, center)), false);
        }
        moveToward(level, center, 1.1D);
        return true;
    }

    /** Near the village it hears the call itself; farther away only through a Yamanaka's Telepathy. */
    private boolean hearsCall(ServerLevel level, String village) {
        if (level.dimension().equals(ShinobiDimensions.SHINOBI_WORLD)) {
            BlockPos center = MobilizationData.center(level, village);
            if (MobilizationData.inArea(level, village, blockPosition())
                    || center != null && blockPosition().distSqr(center) <= (double) MobilizationData.HEARING * MobilizationData.HEARING) {
                return true;
            }
        }
        return MobilizationData.relayed(level, village);
    }

    /** Someone attacking this village, on its land or just around it. */
    private boolean isVillageAttacker(ServerLevel level, LivingEntity other) {
        if (other == this || !other.isAlive() || mobilizedVillage == null) return false;
        if (!MobilizationData.inArea(level, mobilizedVillage, other.blockPosition())) return false;
        if (other instanceof ServerPlayer player) {
            if (player.isCreative() || player.isSpectator() || isOurs(level, player)) return false;
            boolean hurtOurs = player.getLastHurtMob() != null && isOurs(level, player.getLastHurtMob())
                    && player.tickCount - player.getLastHurtMobTimestamp() < 200;
            return hurtOurs || VillageAffiliation.areAtWar(level, this, player);
        }
        if (other instanceof NarutoNpcEntity npc) {
            if (isOurs(level, npc) || npc.isShadowClone() && npc.getCommanderUuid() != null
                    && level.getServer().getPlayerList().getPlayer(npc.getCommanderUuid()) != null
                    && isOurs(level, level.getServer().getPlayerList().getPlayer(npc.getCommanderUuid()))) return false;
            return npc.getVariant().hostile() || npc.getTarget() != null && isOurs(level, npc.getTarget())
                    || NarutoNpcDiplomacy.areNaturalEnemies(level, getVariant(), npc.getVariant());
        }
        return false;
    }

    /** A member of the mobilized village: a player of it, or one of its shinobi. */
    private boolean isOurs(ServerLevel level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) return mobilizedVillage.equals(ShinobiWorkforceData.villageKey(player));
        return entity instanceof NarutoNpcEntity npc && mobilizedVillage.equals(npc.villageKey());
    }

    private void tickShinobiOrder() {
        if (!(level() instanceof ServerLevel serverLevel) || commanderUuid == null) return;
        ServerPlayer commander = serverLevel.getServer().getPlayerList().getPlayer(commanderUuid);
        if (shinobiOrder == ShinobiOrder.FOLLOW && commander == null) return;
        if (tickCount % 20 == 0) refreshOrderTickets(serverLevel, commander);
        BlockPos activeDestination = shinobiOrder == ShinobiOrder.FOLLOW && commander != null
                ? commander.blockPosition() : orderPosition;
        boolean moveLocked = isMoveActionLocked();
        if (!moveLocked && activeDestination != null && isWaterWalking()) {
            moveAcrossWater(activeDestination);
            return;
        }
        if (tickCount % 10 != 0) return;
        switch (shinobiOrder) {
            case FOLLOW -> {
                if (getTarget() != null) setTarget(null);
                if (!moveLocked && distanceToSqr(commander) > 16.0D) {
                    moveToward(serverLevel, commander.blockPosition(), 0.90D);
                } else {
                    navigation.stop();
                }
            }
            case GUARD, DEFEND_VILLAGE, DEFEND_AREA -> {
                if (!moveLocked && orderPosition != null && blockPosition().distSqr(orderPosition) > 64.0D) {
                    moveToward(serverLevel, orderPosition, 0.85D);
                }
                if (shinobiOrder == ShinobiOrder.DEFEND_AREA) acquireOrderedTarget(serverLevel, false);
            }
            case RETREAT -> {
                setTarget(null);
                if (!moveLocked && orderPosition != null && blockPosition().distSqr(orderPosition) > 16.0D) {
                    moveToward(serverLevel, orderPosition, 0.95D);
                }
            }
            case ATTACK_TARGET -> {
                if (getTarget() == null || !getTarget().isAlive()) shinobiOrder = ShinobiOrder.FOLLOW;
            }
            case ATTACK_AREA -> {
                if (!moveLocked && orderPosition != null && blockPosition().distSqr(orderPosition) > 256.0D) {
                    moveToward(serverLevel, orderPosition, 0.95D);
                }
                acquireOrderedTarget(serverLevel, true);
            }
            case ATTACK_ALL -> acquireOrderedTarget(serverLevel, true);
            case ATTACK_HOSTILES -> acquireOrderedTarget(serverLevel, false);
            case NONE -> { }
        }
    }

    // ---- getting there: if 30 seconds bring it no closer, a Shunshin up to 20 blocks on (walls, houses, fences) ----

    private BlockPos travelGoal;
    private long travelNoted, travelCheck;
    private double travelCheckDistance = Double.MAX_VALUE;
    static final int BLINK_EVERY = 600, BLINK_RANGE = 20;

    /** Where it is trying to go right now (walking to work, to bed, home, after its commander). */
    void noteGoal(BlockPos goal) {
        long now = level().getGameTime();
        if (!goal.equals(travelGoal)) {
            travelGoal = goal.immutable();
            travelCheck = now + BLINK_EVERY;
            travelCheckDistance = Math.sqrt(distanceToSqr(Vec3.atCenterOf(goal)));
        }
        travelNoted = now;
    }

    private void tickTravelBlink() {
        if (!(level() instanceof ServerLevel level) || travelGoal == null || isNoAi()) return;
        long now = level.getGameTime();
        if (now - travelNoted > 60 || isSleeping()) {
            travelGoal = null; // no longer going there
            return;
        }
        double distance = Math.sqrt(distanceToSqr(Vec3.atCenterOf(travelGoal)));
        if (distance <= WorkerJobs.REACH + 0.5D || now < travelCheck) return; // within reach is "there"
        // half a minute and not even 4 blocks closer: stuck behind something
        if (distance > travelCheckDistance - 4.0D) blinkToward(level, travelGoal, distance);
        travelCheck = now + BLINK_EVERY;
        travelCheckDistance = Math.sqrt(distanceToSqr(Vec3.atCenterOf(travelGoal)));
    }

    /** A Shunshin like an enderman's: to free ground up to 20 blocks on toward the goal (right beside it if nearer). */
    boolean blinkToward(ServerLevel level, BlockPos goal, double distance) {
        Vec3 from = position();
        Vec3 to = Vec3.atBottomCenterOf(goal);
        Vec3 aim = distance <= BLINK_RANGE ? to : from.add(to.subtract(from).normalize().scale(BLINK_RANGE));
        BlockPos center = BlockPos.containing(aim);
        for (int r = 0; r <= 4; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    for (int dy = 3; dy >= -6; dy--) {
                        BlockPos feet = center.offset(dx, dy, dz);
                        if (!standable(level, feet)) continue;
                        boolean showPortalDust = !hasParticleFreeMoveSet();
                        if (showPortalDust) {
                            level.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.0D, getZ(), 24, 0.3D, 0.8D, 0.3D, 0.2D);
                        }
                        level.playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT, net.minecraft.sounds.SoundSource.NEUTRAL, 0.6F, 1.2F);
                        teleportTo(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
                        navigation.stop();
                        fallDistance = 0.0F;
                        if (showPortalDust) {
                            level.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.0D, getZ(), 24, 0.3D, 0.8D, 0.3D, 0.2D);
                        }
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Two free blocks over a solid one, out of water and lava. */
    private static boolean standable(ServerLevel level, BlockPos feet) {
        return level.isLoaded(feet)
                && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
                && level.getFluidState(feet).isEmpty()
                && level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), net.minecraft.core.Direction.UP);
    }

    /** Walks a long way (a gatherer out into the wild and back), keeping the chunks on its way loaded. */
    void travelTo(ServerLevel level, BlockPos destination) {
        if (tickCount % 20 == 0) {
            updateOrderTicket(level, new ChunkPos(blockPosition()), true);
            updateOrderTicket(level, new ChunkPos(routeWaypoint(level, destination)), false);
        }
        if (tickCount % 10 == 0 || navigation.isDone()) moveToward(level, destination, 1.0D);
    }

    /** Back home: no more chunks held for it. */
    void endTravel() {
        if (commanderUuid == null) releaseOrderTickets();
    }

    private void moveToward(ServerLevel level, BlockPos destination, double speed) {
        noteGoal(destination);
        BlockPos waypoint = routeWaypoint(level, destination);
        navigation.moveTo(waypoint.getX() + 0.5D, waypoint.getY(), waypoint.getZ() + 0.5D, speed);
    }

    private BlockPos routeWaypoint(ServerLevel level, BlockPos destination) {
        double dx = destination.getX() - getX();
        double dz = destination.getZ() - getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        if (horizontal <= 44.0D) return destination;
        int x = Mth.floor(getX() + dx / horizontal * 36.0D);
        int z = Mth.floor(getZ() + dz / horizontal * 36.0D);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new BlockPos(x, y, z);
    }

    private void refreshOrderTickets(ServerLevel level, @Nullable ServerPlayer commander) {
        if (shinobiOrder == ShinobiOrder.NONE || commanderUuid == null) {
            releaseOrderTickets();
            return;
        }
        BlockPos destination = shinobiOrder == ShinobiOrder.FOLLOW
                ? (commander == null ? blockPosition() : commander.blockPosition())
                : (orderPosition == null ? blockPosition() : orderPosition);
        updateOrderTicket(level, new ChunkPos(blockPosition()), true);
        updateOrderTicket(level, new ChunkPos(routeWaypoint(level, destination)), false);
    }

    private void updateOrderTicket(ServerLevel level, ChunkPos desired, boolean current) {
        ChunkPos previous = current ? currentOrderTicket : routeOrderTicket;
        if (desired.equals(previous)) return;
        if (previous != null) {
            level.getChunkSource().removeRegionTicket(
                    SHINOBI_ORDER_TICKET, previous, ORDER_TICKET_RADIUS, getUUID());
        }
        level.getChunkSource().addRegionTicket(
                SHINOBI_ORDER_TICKET, desired, ORDER_TICKET_RADIUS, getUUID());
        if (current) currentOrderTicket = desired;
        else routeOrderTicket = desired;
    }

    private void releaseOrderTickets() {
        if (!(level() instanceof ServerLevel serverLevel)) {
            currentOrderTicket = null;
            routeOrderTicket = null;
            return;
        }
        if (currentOrderTicket != null) {
            serverLevel.getChunkSource().removeRegionTicket(
                    SHINOBI_ORDER_TICKET, currentOrderTicket, ORDER_TICKET_RADIUS, getUUID());
            currentOrderTicket = null;
        }
        if (routeOrderTicket != null) {
            serverLevel.getChunkSource().removeRegionTicket(
                    SHINOBI_ORDER_TICKET, routeOrderTicket, ORDER_TICKET_RADIUS, getUUID());
            routeOrderTicket = null;
        }
    }

    private void acquireOrderedTarget(ServerLevel level, boolean includeNeutral) {
        if (getTarget() != null && getTarget().isAlive()) return;
        if (tickCount % 20 != 0) return;
        BlockPos center = orderPosition == null ? blockPosition() : orderPosition;
        AABB area = new AABB(center).inflate(shinobiOrder == ShinobiOrder.ATTACK_AREA ? 32.0D : 24.0D, 16.0D, 32.0D);
        LivingEntity nearest = level.getEntitiesOfClass(LivingEntity.class, area, target ->
                        target != this && target.isAlive() && isValidOrderedTarget(level, target, includeNeutral))
                .stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (nearest != null) setTarget(nearest);
    }

    private boolean isValidOrderedTarget(ServerLevel level, LivingEntity target, boolean includeNeutral) {
        if (target instanceof ServerPlayer player && player.getUUID().equals(commanderUuid)) return false;
        if (target instanceof ShinobiCivilianEntity civilian && civilian.isChild()) return false;
        if (target instanceof NarutoNpcEntity npc && commanderUuid != null
                && commanderUuid.equals(npc.getCommanderUuid())) return false;
        if (includeNeutral) return true;
        if (VillageAffiliation.areProtectedAllies(level, this, target)) return false;
        return target instanceof Monster || VillageAffiliation.isEnemy(level, this, target)
                || target instanceof NarutoNpcEntity npc && npc.getVariant().hostile();
    }

    private void tickWaterWalking() {
        BlockPos feet = blockPosition();
        boolean feetInWater = level().getFluidState(feet).is(Fluids.WATER);
        boolean waterBelow = level().getFluidState(feet.below()).is(Fluids.WATER);
        if (!feetInWater && !waterBelow) return;

        Vec3 movement = getDeltaMovement();
        double vertical = feetInWater ? Math.max(0.10D, movement.y) : Math.max(0.0D, movement.y);
        setDeltaMovement(movement.x, vertical, movement.z);
        setAirSupply(getMaxAirSupply());
    }

    private boolean isWaterWalking() {
        BlockPos feet = blockPosition();
        return level().getFluidState(feet).is(Fluids.WATER)
                || level().getFluidState(feet.below()).is(Fluids.WATER);
    }

    private void moveAcrossWater(BlockPos destination) {
        Vec3 target = Vec3.atCenterOf(destination);
        Vec3 offset = target.subtract(position());
        Vec3 horizontal = new Vec3(offset.x, 0.0D, offset.z);
        if (horizontal.lengthSqr() < 0.01D) return;
        navigation.stop();
        Vec3 direction = horizontal.normalize();
        double speed = 0.34D;
        double vertical = getDeltaMovement().y;
        if (horizontalCollision) vertical = Math.max(vertical, 0.42D);
        else if (destination.getY() > getY() + 1.0D) vertical = Math.max(vertical, 0.16D);
        else vertical = Math.max(0.0D, vertical);
        Vec3 current = getDeltaMovement();
        setDeltaMovement(Mth.lerp(0.55D, current.x, direction.x * speed), vertical,
                Mth.lerp(0.55D, current.z, direction.z * speed));
        getLookControl().setLookAt(target.x, target.y, target.z, 30.0F, 30.0F);
    }

    @Override
    public void die(DamageSource source) {
        if (frameworkArmy != null) {
            frameworkArmy.poof(this);
            return;
        }
        if (moveController != null) moveController.close();
        releaseOrderTickets();
        if (giftCaravan != 0 && level() instanceof ServerLevel giftLevel) GiftCaravans.died(giftLevel, this);
        if (isShadowClone()) {
            poofShadowClone();
            return;
        }
        if (!level().isClientSide && isTheOne()
                && level() instanceof ServerLevel serverLevel) {
            NarutoWorldData.get(serverLevel).markDead(getVariant(), getUUID(), blockPosition());
        }
        if (!level().isClientSide && (commanderUuid != null || villageWorker()) && !ShinobiHire.isHired(this)
                && level() instanceof ServerLevel serverLevel) {
            // an owned NPC comes back to its village a minute later, if World Settings allow it (a hired one never)
            ShinobiWorldSettingsData settings = ShinobiWorldSettingsData.get(serverLevel);
            // counted once: off the living list now, onto the coming-back list if it returns
            if (isWorker()) ShinobiWorkforceData.get(serverLevel.getServer()).unregisterWorker(getUUID());
            // off its zone (the one coming back rejoins it); its courier jobs, with what it carried, go to others
            if (workZone != 0) WorkZones.leave(this);
            boolean goneForGood = getVariant().unique() && !NarutoNpcPopulationManager.uniqueRespawn.test(serverLevel, getVariant());
            if (!goneForGood && (villageWorker() ? settings.workerRespawn() : settings.npcRespawn())) {
                ShinobiWorkforceData.get(serverLevel.getServer()).scheduleRespawn(this,
                        serverLevel.getServer().overworld().getGameTime());
            }
        }
        if (!level().isClientSide && naturalShinobiSpawn && level() instanceof ServerLevel serverLevel) {
            NarutoWorldData.get(serverLevel).recordNaturalDeath(
                    naturalSpawnZone != null ? naturalSpawnZone : ShinobiMapZones.at(blockPosition()));
            naturalShinobiSpawn = false;
        }
        super.die(source);
        if (dead && isTheOne() && level() instanceof ServerLevel killedLevel) {   // not cancelled: killed
            java.util.UUID tracked = NarutoWorldData.get(killedLevel).uuid(getVariant());
            if (tracked == null || tracked.equals(getUUID())) NarutoWorldData.get(killedLevel.getServer().overworld()).markKilled(getVariant());
        }
    }

    /** Leaves the world for a mission: its population and unique slots stay reserved until it returns. */
    void departOnMission() {
        departingOnMission = true;
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (frameworkArmy != null) {
            frameworkArmy.removed(this);
            super.remove(reason);
            return;
        }
        if (moveController != null) moveController.close();
        // dead or gone for good (not just unloaded or off to another world): off the village roster
        if (reason.shouldDestroy() && level() instanceof ServerLevel rosterLevel) VillageRosterData.get(rosterLevel.getServer()).forget(getUUID());
        releaseOrderTickets();
        if (departingOnMission) {
            super.remove(reason);
            return;
        }
        if (!level().isClientSide && isTheOne()
                && level() instanceof ServerLevel serverLevel
                && reason != RemovalReason.UNLOADED_TO_CHUNK
                && reason != RemovalReason.UNLOADED_WITH_PLAYER
                && reason != RemovalReason.CHANGED_DIMENSION) {
            NarutoWorldData.get(serverLevel).markDead(getVariant(), getUUID(), blockPosition());
        }
        if (!level().isClientSide && reason != RemovalReason.UNLOADED_TO_CHUNK
                && reason != RemovalReason.UNLOADED_WITH_PLAYER
                && reason != RemovalReason.CHANGED_DIMENSION) {
            NarutoNpcPopulationManager.onPermanentRemoval(this);
            if (isWorker() && level() instanceof ServerLevel serverLevel) {
                ShinobiWorkforceData.get(serverLevel.getServer()).unregisterWorker(getUUID());
            }
        }
        super.remove(reason);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        ItemStack sword = legendarySwordFor(getVariant());
        if (!sword.isEmpty() && !ArmorMaster.isFoe(this) && level() instanceof ServerLevel world && ShinobiWorldSettingsData.get(world)
                .claimLegendarySword(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(sword.getItem()).getPath())) {
            spawnAtLocation(sword); // there is one of each in a world
        }
        if (source.getEntity() instanceof ServerPlayer killer) ArmorMaster.dropOnDeath(this, killer);
        for (int slot = 0; slot < bag.getContainerSize(); slot++) {
            ItemStack carried = bag.removeItemNoUpdate(slot);
            if (!carried.isEmpty()) spawnAtLocation(carried);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return isShadowClone();
    }

    boolean hasOrganizationHomeAssignment() {
        return commanderUuid != null || villageWorker() || workZone != 0;
    }

    void migrateOrganizationHome(ServerLevel level) {
        if (organizationHomeMigrated || !naturalShinobiSpawn || !getVariant().unique()
                || !NarutoNpcSpawnManager.hasChangedOrganizationHome(getVariant())
                || !ShinobiDimensions.isShinobiWorld(level) || wasManuallySpawned() || isShadowClone()
                || getPersistentData().getBoolean("NsnStoryFoe") || ShinobiHire.isHired(this)
                || hasOrganizationHomeAssignment() || !isAlive()) return;
        if (!getUUID().equals(NarutoNpcPopulationData.get(level.getServer()).uniqueOwner(getVariant()))) return;

        ShinobiMapZones.Zone home = NarutoNpcSpawnManager.uniqueHome(getVariant());
        if (home.contains(blockPosition())) {
            organizationHomeMigrated = true;
            return;
        }
        BlockPos destination = NarutoNpcSpawnManager.findOrganizationHome(level, this, home);
        if (destination == null) return;

        getNavigation().stop();
        setTarget(null);
        teleportTo(destination.getX() + 0.5D, destination.getY(), destination.getZ() + 0.5D);
        restrictTo(destination, 72);
        NarutoWorldData data = NarutoWorldData.get(level);
        data.updatePosition(getVariant(), getUUID(), destination);
        data.recordNaturalDeath(naturalSpawnZone);
        data.recordNaturalSpawn(home);
        naturalSpawnZone = home;
        organizationHomeMigrated = true;
        VillageRosterData.get(level.getServer()).forget(getUUID());
    }

    public void markNaturalShinobiSpawn() {
        naturalShinobiSpawn = true;
        naturalSpawnZone = ShinobiMapZones.at(blockPosition());
        setPersistenceRequired();
    }

    public boolean isNaturalShinobiSpawn() {
        return naturalShinobiSpawn;
    }

    @Override
    public ItemStack getPickResult() {
        var egg = ModItems.NARUTO_NPC_SPAWN_EGGS.get(getVariant());
        return egg == null ? ItemStack.EMPTY : egg.get().getDefaultInstance();
    }

    @Override
    public boolean shouldBeSaved() { return frameworkArmy == null && super.shouldBeSaved(); }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("NarutoVariant", getVariant().key());
        tag.putInt("SkinVariant", getSkinVariant());
        tag.putInt("AbilityCooldown", abilityCooldown);
        tag.putInt("AbilityCycle", abilityCycle);
        tag.putInt("SubstitutionCooldown", substitutionCooldown);
        tag.putInt("BattlePhase", battlePhase);
        if (moveController() != null) tag.put("NpcMoveState", moveController.save());
        tag.putBoolean("NaturalShinobiSpawn", naturalShinobiSpawn);
        tag.putBoolean("ManualNarutoSpawn", manualNpcSpawn);
        if (npcResetGeneration >= 0L) tag.putLong("NpcResetGeneration", npcResetGeneration);
        tag.putBoolean("OrganizationHomeMigrated", organizationHomeMigrated);
        if (naturalSpawnZone != null) tag.putString("NaturalSpawnZone", naturalSpawnZone.name());
        if (commanderUuid != null) tag.putUUID("Commander", commanderUuid);
        tag.putString("ShinobiOrder", shinobiOrder.name());
        if (moveController != null && explicitMoveTarget != null) tag.putUUID("NpcMoveAttackTarget", explicitMoveTarget);
        tag.put("Bag", bag.createTag());
        if (workZone != 0) tag.putInt("WorkZone", workZone);
        if (!homeVillage.isEmpty()) tag.putString("HomeVillage", homeVillage);
        if (villageWorker) tag.putBoolean("VillageWorker", true);
        if (nightWatch) tag.putBoolean("NightWatch", true);
        if (orderPosition != null) tag.putLong("OrderPosition", orderPosition.asLong());
        if (isShadowClone()) {
            tag.putBoolean("ShadowClone", true);
            if (shadowCloneOwnerUuid != null) tag.putUUID("ShadowCloneOwner", shadowCloneOwnerUuid);
            if (shadowCloneTargetUuid != null) tag.putUUID("ShadowCloneTarget", shadowCloneTargetUuid);
            tag.putFloat("ShadowCloneDamage", shadowCloneDamage);
            tag.putInt("ShadowCloneLife", shadowCloneLife);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        loadedFromNpcSave = !tag.getBoolean("FreshNarutoSpawn");
        npcResetGeneration = tag.contains("NpcResetGeneration") ? tag.getLong("NpcResetGeneration") : 0L;
        NarutoNpcVariant variant = NarutoNpcVariant.fromKey(tag.getString("NarutoVariant"));
        if (loadedFromNpcSave && NarutoNpcSpawnManager.hasChangedOrganizationHome(variant)) {
            // Keep the equipment and name already restored by the vanilla loader.
            entityData.set(VARIANT, variant.key());
            refreshVariantAttributes(variant, false);
            xpReward = Math.max(5, variant.missionReward() / 3);
            if (tag.contains("Health", net.minecraft.nbt.Tag.TAG_ANY_NUMERIC)) setHealth(tag.getFloat("Health"));
        } else {
            float loadedHealth = getHealth();
            setVariant(variant);
            setHealth(loadedFromNpcSave ? Math.min(loadedHealth, getMaxHealth()) : getMaxHealth());
        }
        setSkinVariant(tag.getInt("SkinVariant"));
        abilityCooldown = tag.getInt("AbilityCooldown");
        abilityCycle = tag.getInt("AbilityCycle");
        visualTechniqueCycle = abilityCycle;
        substitutionCooldown = tag.getInt("SubstitutionCooldown");
        battlePhase = tag.getInt("BattlePhase");
        explicitMoveTarget = tag.hasUUID("NpcMoveAttackTarget") ? tag.getUUID("NpcMoveAttackTarget") : null;
        if (moveController() != null) moveController.load(tag.getCompound("NpcMoveState"));
        naturalShinobiSpawn = tag.getBoolean("NaturalShinobiSpawn");
        manualNpcSpawn = tag.getBoolean("ManualNarutoSpawn");
        organizationHomeMigrated = !loadedFromNpcSave || !NarutoNpcSpawnManager.hasChangedOrganizationHome(variant)
                || tag.getBoolean("OrganizationHomeMigrated");
        if (tag.contains("NaturalSpawnZone")) {
            try {
                naturalSpawnZone = ShinobiMapZones.Zone.valueOf(tag.getString("NaturalSpawnZone"));
            } catch (IllegalArgumentException ignored) {
                naturalSpawnZone = ShinobiMapZones.at(blockPosition());
            }
        }
        commanderUuid = tag.hasUUID("Commander") ? tag.getUUID("Commander") : null;
        try {
            shinobiOrder = ShinobiOrder.valueOf(tag.getString("ShinobiOrder"));
        } catch (IllegalArgumentException ignored) {
            shinobiOrder = ShinobiOrder.NONE;
        }
        orderPosition = tag.contains("OrderPosition") ? BlockPos.of(tag.getLong("OrderPosition")) : null;
        bag.fromTag(tag.getList("Bag", net.minecraft.nbt.Tag.TAG_COMPOUND));
        homeVillage = tag.getString("HomeVillage");
        workZone = tag.getInt("WorkZone");
        villageWorker = tag.getBoolean("VillageWorker");
        nightWatch = tag.getBoolean("NightWatch");
        // workers hired before they belonged to the village: they now work for it
        if (isWorker() && commanderUuid != null && !homeVillage.isEmpty()) {
            commanderUuid = null;
            villageWorker = true;
        }
        if (tag.getBoolean("ShadowClone")) {
            shadowCloneOwnerUuid = tag.hasUUID("ShadowCloneOwner") ? tag.getUUID("ShadowCloneOwner") : null;
            shadowCloneTargetUuid = tag.hasUUID("ShadowCloneTarget") ? tag.getUUID("ShadowCloneTarget") : null;
            shadowCloneDamage = tag.getFloat("ShadowCloneDamage");
            shadowCloneLife = tag.getInt("ShadowCloneLife");
            setCustomNameVisible(false);
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(1.0D);
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(Math.max(1.0F, shadowCloneDamage));
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.47D);
            setHealth(1.0F);
        }
    }

    public enum ShinobiOrder {
        NONE, FOLLOW, GUARD, ATTACK_TARGET, RETREAT, DEFEND_VILLAGE,
        DEFEND_AREA, ATTACK_AREA, ATTACK_ALL, ATTACK_HOSTILES
    }
}
