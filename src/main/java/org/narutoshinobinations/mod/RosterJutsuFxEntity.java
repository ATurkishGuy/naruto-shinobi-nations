package org.narutoshinobinations.mod;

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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** Networked visual effects shared by the full named NPC roster. */
public final class RosterJutsuFxEntity extends Entity {
    private static final int MAX_NPC_VISUALS_IN_96_BLOCKS = 160;
    public static final int NEJI_PALMS = 0;
    public static final int NEJI_ROTATION = 1;
    public static final int NEJI_TRIGRAM = 2;
    public static final int NEJI_AIR_PALM = 3;
    public static final int LEE_FRONT_LOTUS = 4;
    public static final int LEE_REVERSE_LOTUS = 5;
    public static final int LEE_FIFTH_GATE = 6;
    public static final int SHIKAMARU_BIND = 7;
    public static final int SHIKAMARU_STRANGLE = 8;
    public static final int SHIKAMARU_STITCHES = 9;
    public static final int CHOJI_ROLLING_TANK = 10;
    public static final int CHOJI_GIANT_SLAM = 11;
    public static final int CHOJI_BUTTERFLY = 12;
    public static final int INO_MIND_TRANSFER = 13;
    public static final int INO_CONFUSION = 14;
    public static final int SHINO_SWARM = 15;
    public static final int SHINO_DOME = 16;
    public static final int SHINO_EXPLOSION = 17;
    public static final int KIBA_FANG = 18;
    public static final int KIBA_DOUBLE_FANG = 19;
    public static final int KIBA_WOLF = 20;
    public static final int TENTEN_WEAPON_RAIN = 21;
    public static final int TENTEN_IRON_BALL = 22;
    public static final int TENTEN_SEALS = 23;
    public static final int SAI_INK_LIONS = 24;
    public static final int SAI_INK_BIRD = 25;
    public static final int SAI_INK_SNAKE = 26;
    public static final int IRUKA_SHURIKEN = 27;
    public static final int IRUKA_KUNAI = 28;
    public static final int IRUKA_EXPLOSION = 29;
    public static final int HASHIRAMA_WOOD_DRAGON = 30;
    public static final int HASHIRAMA_FOREST = 31;
    public static final int HASHIRAMA_BUDDHA = 32;
    public static final int HASHIRAMA_BUDDHA_FISTS = 33;
    public static final int TOBIRAMA_WATER_DRAGON = 34;
    public static final int TOBIRAMA_WATER_CUTTER = 35;
    public static final int TOBIRAMA_RAIJIN_KUNAI = 36;
    public static final int HIRUZEN_FIRE_DRAGON = 37;
    public static final int HIRUZEN_EARTH_HEAD = 38;
    public static final int HIRUZEN_EARTH_BULLET = 39;
    public static final int HIRUZEN_STAFF = 40;
    public static final int SHISUI_FLICKER = 41;
    public static final int SHISUI_SUSANOO = 42;
    public static final int SHISUI_SPEAR = 43;
    public static final int SHISUI_KOTO = 44;
    public static final int GAARA_COFFIN = 45;
    public static final int GAARA_BURIAL = 46;
    public static final int GAARA_WAVE = 47;
    public static final int TEMARI_WIND_SCYTHE = 48;
    public static final int TEMARI_TORNADO = 49;
    public static final int TEMARI_WEASEL = 50;
    public static final int KANKURO_PUPPET_COMBO = 51;
    public static final int KANKURO_PUPPET_PRISON = 52;
    public static final int KANKURO_POISON_NEEDLES = 53;
    public static final int CHIYO_TEN_PUPPETS = 54;
    public static final int CHIYO_CROSS_WIRE = 55;
    public static final int CHIYO_PUPPET_SHIELD = 56;
    public static final int BAKI_WIND_BLADE = 57;
    public static final int BAKI_GREAT_WIND = 58;
    public static final int BAKI_WIND_DASH = 59;
    public static final int MATSURI_BOOMERANG = 60;
    public static final int MATSURI_ROPE_BIND = 61;
    public static final int MATSURI_WIND_SWEEP = 62;
    public static final int EBIZO_CHAKRA_STRINGS = 63;
    public static final int EBIZO_PUPPET_SHIELD = 64;
    public static final int EBIZO_NEEDLE_RAIN = 65;
    public static final int ZABUZA_WATER_DRAGON = 66;
    public static final int ZABUZA_WATER_PRISON = 67;
    public static final int ZABUZA_EXECUTIONER_SLASH = 68;
    public static final int HAKU_ICE_MIRRORS = 69;
    public static final int HAKU_ICE_NEEDLES = 70;
    public static final int HAKU_ICE_DOME = 71;
    public static final int MEI_LAVA_STREAM = 72;
    public static final int MEI_BOILING_MIST = 73;
    public static final int MEI_WATER_DRAGON = 74;
    public static final int SUIGETSU_WATER_GUN = 75;
    public static final int SUIGETSU_WATER_BODY = 76;
    public static final int SUIGETSU_SWORD_WAVE = 77;
    public static final int KARIN_CHAINS = 78;
    public static final int KARIN_SENSING = 79;
    public static final int KARIN_CHAKRA_BURST = 80;
    public static final int JUGO_CURSE_AURA = 81;
    public static final int JUGO_PISTON_STRIKE = 82;
    public static final int JUGO_CHAKRA_CANNON = 83;
    public static final int KILLER_B_SEVEN_SWORDS = 84;
    public static final int KILLER_B_LARIAT = 85;
    public static final int KILLER_B_INK_BOMB = 86;
    public static final int RAIKAGE_ARMOR = 87;
    public static final int RAIKAGE_LARIAT = 88;
    public static final int RAIKAGE_DROP = 89;
    public static final int DARUI_BLACK_PANTHER = 90;
    public static final int DARUI_LASER_CIRCUS = 91;
    public static final int DARUI_STORM_COMBO = 92;
    public static final int C_FLASH_PILLAR = 93;
    public static final int C_SENSING = 94;
    public static final int C_LIGHTNING_STRIKE = 95;
    public static final int OMOI_SWORD_DASH = 96;
    public static final int OMOI_LIGHTNING_COMBO = 97;
    public static final int OMOI_AFTERIMAGE = 98;
    public static final int KARUI_SWORD_COMBO = 99;
    public static final int KARUI_LIGHTNING_SLASH = 100;
    public static final int KARUI_DROP_STRIKE = 101;
    public static final int SAMUI_PRECISION_SLASH = 102;
    public static final int SAMUI_LIGHTNING_STEP = 103;
    public static final int SAMUI_CHAKRA_GUARD = 104;
    public static final int ATSUI_FLAME_STRIKE = 105;
    public static final int ATSUI_FIRE_NOVA = 106;
    public static final int ATSUI_FIRE_WAVE = 107;
    public static final int MABUI_TRANSFER = 108;
    public static final int MABUI_TRANSFER_SEAL = 109;
    public static final int MABUI_HEX_BARRIER = 110;
    public static final int DODAI_RUBBER_WALL = 111;
    public static final int DODAI_RUBBER_SPHERE = 112;
    public static final int DODAI_RUBBER_BULLET = 113;
    public static final int MOTOI_SENSING = 114;
    public static final int MOTOI_LIGHTNING_WIRE = 115;
    public static final int MOTOI_KUNAI_RING = 116;
    public static final int YUGITO_CLAW = 117;
    public static final int YUGITO_BLUE_FIREBALL = 118;
    public static final int YUGITO_TWO_TAILS = 119;
    public static final int MU_PARTICLE_CUBE = 120;
    public static final int MU_PARTICLE_BEAM = 121;
    public static final int MU_INVISIBILITY = 122;
    public static final int ONOKI_PARTICLE_CUBE = 123;
    public static final int ONOKI_HEAVY_BOULDER = 124;
    public static final int ONOKI_LIGHT_BOULDER = 125;
    public static final int KUROTSUCHI_QUICKLIME = 126;
    public static final int KUROTSUCHI_WATER_WAVE = 127;
    public static final int KUROTSUCHI_EARTH_UPHEAVAL = 128;
    public static final int AKATSUCHI_GOLEM = 129;
    public static final int AKATSUCHI_STONE_PUNCH = 130;
    public static final int AKATSUCHI_EARTH_WALL = 131;
    public static final int KITSUCHI_SANDWICH = 132;
    public static final int KITSUCHI_MOUNTAIN = 133;
    public static final int KITSUCHI_EARTH_SPIKES = 134;
    public static final int ROSHI_LAVA_ARMOR = 135;
    public static final int ROSHI_LAVA_BARRAGE = 136;
    public static final int ROSHI_FOUR_TAILS = 137;
    public static final int OROCHIMARU_SNAKE_HANDS = 138;
    public static final int OROCHIMARU_KUSANAGI = 139;
    public static final int OROCHIMARU_GIANT_SNAKE = 140;
    public static final int KABUTO_SCALPEL = 141;
    public static final int KABUTO_WHITE_RAGE = 142;
    public static final int KABUTO_BONE_SPIKES = 143;
    public static final int MADARA_MAJESTIC_FIRE = 144;
    public static final int MADARA_SUSANOO = 145;
    public static final int MADARA_METEOR = 146;
    public static final int ITACHI_AMATERASU = 147;
    public static final int ITACHI_TSUKUYOMI = 148;
    public static final int ITACHI_TOTSUKA = 149;
    public static final int KISAME_WATER_SHARK = 150;
    public static final int KISAME_EXPLODING_WAVE = 151;
    public static final int KISAME_SAMEHADA = 152;
    public static final int DEIDARA_C1_BIRDS = 153;
    public static final int DEIDARA_C2_DRAGON = 154;
    public static final int DEIDARA_C3_BOMB = 155;
    public static final int SASORI_HIRUKO_TAIL = 156;
    public static final int SASORI_IRON_SAND = 157;
    public static final int SASORI_PUPPET_ARMY = 158;
    public static final int HIDAN_TRIPLE_SCYTHE = 159;
    public static final int HIDAN_CURSE_CIRCLE = 160;
    public static final int HIDAN_SCYTHE_SPIN = 161;
    public static final int KAKUZU_FIRE_MASK = 162;
    public static final int KAKUZU_WIND_MASK = 163;
    public static final int KAKUZU_LIGHTNING_MASK = 164;
    public static final int PAIN_SHINRA_DOME = 165;
    public static final int PAIN_BANSHO_PULL = 166;
    public static final int PAIN_CHIBAKU_CORE = 167;
    public static final int KONAN_PAPER_SHURIKEN = 168;
    public static final int KONAN_PAPER_WINGS = 169;
    public static final int KONAN_PAPER_OCEAN = 170;
    public static final int OBITO_KAMUI_PHASE = 171;
    public static final int OBITO_KAMUI_TELEPORT = 172;
    public static final int OBITO_FLAME_DANCE = 173;
    public static final int ZETSU_EARTH_TRAVEL = 174;
    public static final int ZETSU_VINE_BIND = 175;
    public static final int ZETSU_CLONE_GROWTH = 176;
    public static final int OLIVE_ROOT_BINDING = 177;
    public static final int OLIVE_GUARDIAN_TREE = 178;
    public static final int OLIVE_SANCTUARY_ARCH = 179;
    public static final int OLIVE_DOMAIN_ROOT = 180;
    public static final int CHINA_CLOUD_SERPENT = 181;
    public static final int CHINA_WHITE_TIGER = 182;
    public static final int CHINA_AZURE_DRAGON = 183;
    public static final int CHINA_BLACK_TORTOISE = 184;
    public static final int CHINA_VERMILION_BIRD = 185;
    public static final int TURK_TULPAR_WINGS = 186;
    public static final int TURK_SPIRIT_WOLF = 187;
    public static final int TURK_ERGENEKON_WOLF = 188;
    public static final int TURK_THUNDER_STANDARD = 189;
    public static final int TURK_ASENA_WOLF = 190;
    public static final int OLIVE_GRAND_SANCTUARY_ARCH = 191;
    public static final int OLIVE_SUPREME_SANCTUARY_ARCH = 192;
    public static final int OLIVE_SUPREME_HEALING_HERALD = 193;
    public static final int ENGLISH_OAKGUARD = 194;
    public static final int ENGLISH_WHITE_HART = 195;
    public static final int ENGLISH_MISTWOOD_BOW = 196;
    public static final int ENGLISH_CROWNLESS_KNIGHT = 197;
    public static final int ENGLISH_AVALON_ARCH = 198;
    public static final int ENGLISH_GREAT_HART = 199;
    public static final int ENGLISH_AVALON_MIST_VOLUME = 207;
    public static final int GERMANY_AMBER_SHARD = 208;
    public static final int GERMANY_HARMONIC_NODE = 209;
    public static final int GERMANY_BELL = 210;
    public static final int GERMANY_FOUNDRY = 211;
    public static final int RUSSIA_RIMEGLASS = 212;
    public static final int RUSSIA_DEEP_BELL = 213;
    public static final int RUSSIA_FROZEN_FRAME = 214;
    public static final int RUSSIA_SKY_LOOM = 215;
    public static final int SPAIN_ROSE_LENS = 216;
    public static final int SPAIN_MIRADOR_PRISM = 217;
    public static final int SPAIN_TWELVE_BEAT_COURT = 218;
    public static final int RUSSIA_SNOW_VEIL = 219;
    public static final int RUSSIA_SIBERIAN_STORM = 220;
    public static final int RUSSIA_SIBERIAN_BEAST = 221;
    public static final int RUSSIA_ETERNAL_WINTER = 222;
    public static final int RUSSIA_TSAR_MOROZ = 223;
    public static final int RUSSIA_FROZEN_SHELL = 224;

    public static final byte BODY = 0;
    public static final byte GROUND = 1;
    public static final byte FRONT = 2;
    public static final byte HEAD = 3;
    public static final byte PRESENTATION_CHARGE = 0;
    public static final byte PRESENTATION_CAST = 1;
    public static final byte PRESENTATION_IMPACT = 2;

    private static final EntityDataAccessor<Integer> EFFECT = SynchedEntityData.defineId(
            RosterJutsuFxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LINKED_ENTITY_ID = SynchedEntityData.defineId(
            RosterJutsuFxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(
            RosterJutsuFxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> ANCHOR = SynchedEntityData.defineId(
            RosterJutsuFxEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> FIRST_PERSON_HIDDEN_PLAYER_ID = SynchedEntityData.defineId(
            RosterJutsuFxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> VISIBILITY_OWNER_VILLAGE = SynchedEntityData.defineId(
            RosterJutsuFxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> PRESENTATION_ROLE = SynchedEntityData.defineId(
            RosterJutsuFxEntity.class, EntityDataSerializers.BYTE);
    private static final ThreadLocal<Integer> NPC_TARGET_PLAYER = ThreadLocal.withInitial(() -> -1);

    public RosterJutsuFxEntity(EntityType<? extends RosterJutsuFxEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    private RosterJutsuFxEntity(Level level, int effect, Entity linked, Vec3 position, byte anchor, int duration) {
        this(level, effect, linked, position, anchor, duration, PRESENTATION_CAST);
    }

    private RosterJutsuFxEntity(Level level, int effect, Entity linked, Vec3 position, byte anchor,
                                int duration, byte presentationRole) {
        this(ModEntities.ROSTER_JUTSU_FX.get(), level);
        entityData.set(EFFECT, effect);
        entityData.set(LINKED_ENTITY_ID, linked == null ? -1 : linked.getId());
        entityData.set(DURATION, Math.max(4, duration));
        entityData.set(ANCHOR, anchor);
        entityData.set(FIRST_PERSON_HIDDEN_PLAYER_ID, NPC_TARGET_PLAYER.get());
        entityData.set(VISIBILITY_OWNER_VILLAGE, -1);
        entityData.set(PRESENTATION_ROLE, presentationRole);
        Vec3 initial = linked == null ? position : anchoredPosition(linked, anchor);
        setPos(initial.x, initial.y, initial.z);
    }

    public static void spawnAttached(ServerLevel level, int effect, Entity linked, byte anchor, int duration) {
        level.addFreshEntity(new RosterJutsuFxEntity(level, effect, linked, linked.position(), anchor, duration));
    }

    public static void spawnNpcAttached(ServerLevel level, int effect, Entity linked, byte anchor,
                                        int duration, Entity target) {
        spawnNpcAttached(level, effect, linked, anchor, duration, target, PRESENTATION_CAST);
    }

    public static void spawnNpcAttached(ServerLevel level, int effect, Entity linked, byte anchor,
                                        int duration, Entity target, byte presentationRole) {
        if (!allowNpcVisual(level, linked.position())) return;
        RosterJutsuFxEntity visual = new RosterJutsuFxEntity(
                level, effect, linked, linked.position(), anchor, duration, presentationRole);
        visual.entityData.set(FIRST_PERSON_HIDDEN_PLAYER_ID,
                target instanceof net.minecraft.world.entity.player.Player ? target.getId() : -1);
        level.addFreshEntity(visual);
    }

    private static final EntityDataAccessor<Integer> COMBAT_SHAPE = SynchedEntityData.defineId(RosterJutsuFxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> COMBAT_YAW = SynchedEntityData.defineId(RosterJutsuFxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> COMBAT_PITCH = SynchedEntityData.defineId(RosterJutsuFxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> COMBAT_WIDTH = SynchedEntityData.defineId(RosterJutsuFxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> COMBAT_HEIGHT = SynchedEntityData.defineId(RosterJutsuFxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> COMBAT_DEPTH = SynchedEntityData.defineId(RosterJutsuFxEntity.class, EntityDataSerializers.FLOAT);

    static RosterJutsuFxEntity spawnCombat(ServerLevel level, int effect, NpcCombatMove.Shape shape,
                                          Vec3 position, Vec3 direction, Vec3 dimensions, int duration) {
        RosterJutsuFxEntity fx = new RosterJutsuFxEntity(level, effect, null, position, BODY, duration + 1);
        fx.entityData.set(FIRST_PERSON_HIDDEN_PLAYER_ID, -1);
        fx.entityData.set(COMBAT_SHAPE, shape.ordinal() + 1);
        fx.combatTransform(position, direction, dimensions);
        return level.addFreshEntity(fx) ? fx : null;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        if (isCombatVisual()) setPos(x, y, z);
        else super.lerpTo(x, y, z, yaw, pitch, steps, teleport);
    }

    public boolean isCombatVisual() { return entityData.get(COMBAT_SHAPE) != 0; }
    public NpcCombatMove.Shape combatShape() { return NpcCombatMove.Shape.values()[entityData.get(COMBAT_SHAPE) - 1]; }
    public float combatYaw() { return entityData.get(COMBAT_YAW); }
    public float combatPitch() { return entityData.get(COMBAT_PITCH); }
    public Vec3 combatDimensions() {
        return new Vec3(entityData.get(COMBAT_WIDTH), entityData.get(COMBAT_HEIGHT), entityData.get(COMBAT_DEPTH));
    }

    void combatTransform(Vec3 position, Vec3 direction, Vec3 dimensions) {
        setPos(position.x, position.y, position.z);
        entityData.set(COMBAT_YAW, (float) Math.toDegrees(Math.atan2(direction.x, direction.z)));
        entityData.set(COMBAT_PITCH, (float) -Math.toDegrees(Math.asin(net.minecraft.util.Mth.clamp(direction.y, -1, 1))));
        entityData.set(COMBAT_WIDTH, (float) dimensions.x);
        entityData.set(COMBAT_HEIGHT, (float) dimensions.y);
        entityData.set(COMBAT_DEPTH, (float) dimensions.z);
    }

    public static RosterJutsuFxEntity spawnAt(ServerLevel level, int effect, Vec3 position, int duration) {
        RosterJutsuFxEntity visual = new RosterJutsuFxEntity(level, effect, null, position, BODY, duration);
        level.addFreshEntity(visual);
        return visual;
    }

    public static RosterJutsuFxEntity spawnMistVolume(ServerLevel level, ServerPlayer owner,
                                                       Vec3 position, int duration) {
        RosterJutsuFxEntity visual = new RosterJutsuFxEntity(
                level, ENGLISH_AVALON_MIST_VOLUME, null, position, BODY, duration);
        visual.entityData.set(FIRST_PERSON_HIDDEN_PLAYER_ID, owner.getId());
        ShinobiVillage village = PlayerNinjaProgressData.village(owner);
        visual.entityData.set(VISIBILITY_OWNER_VILLAGE, village == null ? -1 : village.ordinal());
        level.addFreshEntity(visual);
        return visual;
    }

    public static RosterJutsuFxEntity spawnNpcAt(ServerLevel level, int effect, Vec3 position,
                                                  int duration, Entity target) {
        return spawnNpcAt(level, effect, position, duration, target, PRESENTATION_CAST);
    }

    public static RosterJutsuFxEntity spawnNpcAt(ServerLevel level, int effect, Vec3 position,
                                                  int duration, Entity target, byte presentationRole) {
        if (!allowNpcVisual(level, position)) return null;
        RosterJutsuFxEntity visual = new RosterJutsuFxEntity(
                level, effect, null, position, BODY, duration, presentationRole);
        visual.entityData.set(FIRST_PERSON_HIDDEN_PLAYER_ID,
                target instanceof net.minecraft.world.entity.player.Player ? target.getId() : -1);
        level.addFreshEntity(visual);
        return visual;
    }

    public static RosterJutsuFxEntity spawnMovingNpc(ServerLevel level, int effect, Vec3 position,
                                                      Vec3 velocity, int duration, Entity target) {
        return spawnMovingNpc(level, effect, position, velocity, duration, target, PRESENTATION_CAST);
    }

    public static RosterJutsuFxEntity spawnMovingNpc(ServerLevel level, int effect, Vec3 position,
                                                      Vec3 velocity, int duration, Entity target,
                                                      byte presentationRole) {
        if (!allowNpcVisual(level, position)) return null;
        RosterJutsuFxEntity visual = new RosterJutsuFxEntity(
                level, effect, null, position, BODY, duration, presentationRole);
        visual.entityData.set(FIRST_PERSON_HIDDEN_PLAYER_ID,
                target instanceof net.minecraft.world.entity.player.Player ? target.getId() : -1);
        visual.setDeltaMovement(velocity);
        visual.hasImpulse = true;
        level.addFreshEntity(visual);
        return visual;
    }

    private static boolean allowNpcVisual(ServerLevel level, Vec3 position) {
        AABB area = new AABB(position, position).inflate(96.0D);
        long count = level.getEntitiesOfClass(RosterJutsuFxEntity.class, area,
                        visual -> NpcJutsuVisualCatalog.supports(visual.effect()))
                .stream().limit(MAX_NPC_VISUALS_IN_96_BLOCKS).count();
        return count < MAX_NPC_VISUALS_IN_96_BLOCKS;
    }

    public static void spawnTechnique(ServerLevel level, NarutoNpcEntity caster, Entity target, int technique) {
        NPC_TARGET_PLAYER.set(target instanceof net.minecraft.world.entity.player.Player ? target.getId() : -1);
        switch (caster.getVariant()) {
            case NEJI -> {
                if (technique == 0) {
                    spawnAttached(level, NEJI_PALMS, target, BODY, 30);
                    spawnAttached(level, NEJI_TRIGRAM, target, GROUND, 34);
                } else if (technique == 1) {
                    spawnAttached(level, NEJI_ROTATION, caster, BODY, 44);
                    spawnAttached(level, NEJI_TRIGRAM, caster, GROUND, 44);
                }
            }
            case ROCK_LEE -> {
                if (technique == 0) spawnAttached(level, LEE_FRONT_LOTUS, target, BODY, 36);
                else if (technique == 1) spawnAttached(level, LEE_REVERSE_LOTUS, target, BODY, 52);
                else spawnAttached(level, LEE_FIFTH_GATE, caster, BODY, 20 * 14);
            }
            case SHIKAMARU -> spawnAttached(level,
                    technique == 0 ? SHIKAMARU_BIND : technique == 1 ? SHIKAMARU_STRANGLE : SHIKAMARU_STITCHES,
                    target, GROUND, technique == 0 ? 180 : 100);
            case CHOJI -> spawnAttached(level,
                    technique == 0 ? CHOJI_ROLLING_TANK : technique == 1 ? CHOJI_GIANT_SLAM : CHOJI_BUTTERFLY,
                    technique == 1 ? target : caster, technique == 1 ? GROUND : BODY,
                    technique == 0 ? 48 : technique == 1 ? 38 : 60);
            case INO -> spawnAttached(level, technique == 0 ? INO_MIND_TRANSFER : INO_CONFUSION,
                    target, HEAD, technique == 0 ? 55 : 80);
            case SHINO -> spawnAttached(level,
                    technique == 0 ? SHINO_SWARM : technique == 1 ? SHINO_DOME : SHINO_EXPLOSION,
                    technique == 1 ? caster : target, BODY, technique == 1 ? 100 : 58);
            case KIBA -> spawnAttached(level,
                    technique == 0 ? KIBA_FANG : technique == 1 ? KIBA_DOUBLE_FANG : KIBA_WOLF,
                    caster, BODY, technique == 2 ? 48 : 36);
            case TENTEN -> spawnAttached(level,
                    technique == 0 ? TENTEN_WEAPON_RAIN : technique == 1 ? TENTEN_IRON_BALL : TENTEN_SEALS,
                    target, technique == 2 ? GROUND : BODY, technique == 0 ? 52 : 44);
            case SAI -> {
                if (technique == 2) spawnAttached(level, SAI_INK_SNAKE, target, BODY, 85);
            }
            case IRUKA -> {
                if (technique == 2) spawnAttached(level, IRUKA_EXPLOSION, target, BODY, 28);
            }
            case HASHIRAMA -> {
                if (technique == 1) spawnAttached(level, HASHIRAMA_FOREST, target, BODY, 100);
                else if (technique == 2) {
                    spawnAttached(level, HASHIRAMA_BUDDHA, caster, BODY, 70);
                    spawnAttached(level, HASHIRAMA_BUDDHA_FISTS, target, BODY, 62);
                }
            }
            case TOBIRAMA -> {
                if (technique == 1) spawnAttached(level, TOBIRAMA_WATER_CUTTER, target, BODY, 32);
                else if (technique == 2) spawnAttached(level, TOBIRAMA_RAIJIN_KUNAI, target, BODY, 28);
            }
            case HIRUZEN -> {
                if (technique == 1) spawnAttached(level, HIRUZEN_EARTH_HEAD, caster, FRONT, 42);
                else if (technique == 2) spawnAttached(level, HIRUZEN_STAFF, caster, FRONT, 44);
            }
            case SHISUI -> {
                if (technique == 0) spawnAttached(level, SHISUI_FLICKER, caster, BODY, 32);
                else if (technique == 1) {
                    spawnAttached(level, SHISUI_SUSANOO, caster, BODY, 58);
                    spawnAttached(level, SHISUI_SPEAR, target, BODY, 38);
                } else spawnAttached(level, SHISUI_KOTO, target, HEAD, 64);
            }
            case GAARA -> spawnAttached(level,
                    technique == 0 ? GAARA_COFFIN : technique == 1 ? GAARA_BURIAL : GAARA_WAVE,
                    target, technique == 1 ? GROUND : BODY, technique == 2 ? 70 : 52);
            case TEMARI -> {
                if (technique == 1) spawnAttached(level, TEMARI_TORNADO, target, BODY, 80);
                else if (technique == 2) spawnAttached(level, TEMARI_WEASEL, target, BODY, 50);
            }
            default -> spawnExtendedTechnique(level, caster, target, technique);
        }
        NPC_TARGET_PLAYER.remove();
    }

    public static void attachProjectile(ServerLevel level, NarutoNpcEntity caster,
                                        Entity projectile, int technique) {
        int effect = switch (caster.getVariant()) {
            case NEJI -> technique == 2 ? NEJI_AIR_PALM : -1;
            case SAI -> technique == 0 ? SAI_INK_LIONS : technique == 1 ? SAI_INK_BIRD : -1;
            case IRUKA -> technique == 0 ? IRUKA_SHURIKEN : technique == 1 ? IRUKA_KUNAI : -1;
            case HASHIRAMA -> technique == 0 ? HASHIRAMA_WOOD_DRAGON : -1;
            case TOBIRAMA -> technique == 0 ? TOBIRAMA_WATER_DRAGON : -1;
            case HIRUZEN -> technique == 0 ? HIRUZEN_FIRE_DRAGON : technique == 1 ? HIRUZEN_EARTH_BULLET : -1;
            case TEMARI -> technique == 0 ? TEMARI_WIND_SCYTHE : -1;
            default -> isExtendedProjectile(caster.getVariant(), technique)
                    ? extendedEffect(caster.getVariant(), technique) : -1;
        };
        if (effect >= 0) spawnAttached(level, effect, projectile, BODY, 70);
    }

    private static void spawnExtendedTechnique(ServerLevel level, NarutoNpcEntity caster,
                                               Entity target, int technique) {
        int effect = extendedEffect(caster.getVariant(), technique);
        if (effect < 0 || isExtendedProjectile(caster.getVariant(), technique)) return;
        Entity linked = isCasterEffect(effect) ? caster : target;
        spawnAttached(level, effect, linked, extendedAnchor(effect), extendedDuration(effect));
    }

    private static int extendedEffect(NarutoNpcVariant variant, int technique) {
        int base = switch (variant) {
            case KANKURO -> KANKURO_PUPPET_COMBO;
            case CHIYO -> CHIYO_TEN_PUPPETS;
            case BAKI -> BAKI_WIND_BLADE;
            case MATSURI -> MATSURI_BOOMERANG;
            case EBIZO -> EBIZO_CHAKRA_STRINGS;
            case ZABUZA -> ZABUZA_WATER_DRAGON;
            case HAKU -> HAKU_ICE_MIRRORS;
            case MEI -> MEI_LAVA_STREAM;
            case SUIGETSU -> SUIGETSU_WATER_GUN;
            case KARIN -> KARIN_CHAINS;
            case JUGO -> JUGO_CURSE_AURA;
            case KILLER_B -> KILLER_B_SEVEN_SWORDS;
            case RAIKAGE -> RAIKAGE_ARMOR;
            case DARUI -> DARUI_BLACK_PANTHER;
            case C -> C_FLASH_PILLAR;
            case OMOI -> OMOI_SWORD_DASH;
            case KARUI -> KARUI_SWORD_COMBO;
            case SAMUI -> SAMUI_PRECISION_SLASH;
            case ATSUI -> ATSUI_FLAME_STRIKE;
            case MABUI -> MABUI_TRANSFER;
            case DODAI -> DODAI_RUBBER_WALL;
            case MOTOI -> MOTOI_SENSING;
            case YUGITO_NII -> YUGITO_CLAW;
            case MU -> MU_PARTICLE_CUBE;
            case ONOKI -> ONOKI_PARTICLE_CUBE;
            case KUROTSUCHI -> KUROTSUCHI_QUICKLIME;
            case AKATSUCHI -> AKATSUCHI_GOLEM;
            case KITSUCHI -> KITSUCHI_SANDWICH;
            case ROSHI -> ROSHI_LAVA_ARMOR;
            case OROCHIMARU -> OROCHIMARU_SNAKE_HANDS;
            case KABUTO -> KABUTO_SCALPEL;
            case MADARA -> MADARA_MAJESTIC_FIRE;
            case ITACHI -> ITACHI_AMATERASU;
            case KISAME -> KISAME_WATER_SHARK;
            case DEIDARA -> DEIDARA_C1_BIRDS;
            case SASORI -> SASORI_HIRUKO_TAIL;
            case HIDAN -> HIDAN_TRIPLE_SCYTHE;
            case KAKUZU -> KAKUZU_FIRE_MASK;
            case PAIN -> PAIN_SHINRA_DOME;
            case KONAN -> KONAN_PAPER_SHURIKEN;
            case OBITO -> OBITO_KAMUI_PHASE;
            case ZETSU -> ZETSU_EARTH_TRAVEL;
            default -> -1;
        };
        return base < 0 ? -1 : base + Math.floorMod(technique, 3);
    }

    private static boolean isExtendedProjectile(NarutoNpcVariant variant, int technique) {
        int t = Math.floorMod(technique, 3);
        return switch (variant) {
            case KANKURO, EBIZO -> t == 2;
            case ZABUZA, SUIGETSU, KISAME -> t == 0;
            case HAKU, ROSHI, SASORI -> t == 1;
            case MEI -> t == 0 || t == 2;
            case JUGO, KILLER_B, ATSUI, DODAI -> t == 2;
            case DARUI -> t == 0 || t == 1;
            case MOTOI -> t == 2;
            case YUGITO_NII -> t == 1;
            case OROCHIMARU, DEIDARA, HIDAN -> t == 0;
            case KONAN -> t == 0 || t == 1;
            default -> false;
        };
    }

    private static boolean isCasterEffect(int effect) {
        return switch (effect) {
            case CHIYO_PUPPET_SHIELD, BAKI_WIND_BLADE, BAKI_GREAT_WIND,
                    MATSURI_WIND_SWEEP, SUIGETSU_WATER_BODY, JUGO_CURSE_AURA,
                    RAIKAGE_ARMOR, C_FLASH_PILLAR, SAMUI_CHAKRA_GUARD,
                    ATSUI_FIRE_NOVA, MABUI_TRANSFER,
                    MABUI_HEX_BARRIER, DODAI_RUBBER_WALL, MOTOI_SENSING,
                    YUGITO_TWO_TAILS, MU_INVISIBILITY, ONOKI_LIGHT_BOULDER,
                    AKATSUCHI_GOLEM, AKATSUCHI_EARTH_WALL, ROSHI_LAVA_ARMOR,
                    ROSHI_FOUR_TAILS, MADARA_SUSANOO, PAIN_SHINRA_DOME,
                    KONAN_PAPER_WINGS,
                    OBITO_KAMUI_PHASE, OBITO_KAMUI_TELEPORT,
                    ZETSU_EARTH_TRAVEL, ZETSU_CLONE_GROWTH -> true;
            default -> false;
        };
    }

    private static byte extendedAnchor(int effect) {
        return switch (effect) {
            case KANKURO_PUPPET_PRISON, MATSURI_ROPE_BIND, KARIN_CHAINS,
                    MOTOI_LIGHTNING_WIRE, KITSUCHI_SANDWICH, KITSUCHI_MOUNTAIN,
                    KITSUCHI_EARTH_SPIKES, HIDAN_CURSE_CIRCLE,
                    ZETSU_VINE_BIND -> GROUND;
            case BAKI_WIND_BLADE, BAKI_GREAT_WIND, MATSURI_WIND_SWEEP,
                    DODAI_RUBBER_WALL, AKATSUCHI_EARTH_WALL -> FRONT;
            case KARIN_SENSING, C_SENSING, MOTOI_SENSING, ITACHI_TSUKUYOMI,
                    PAIN_CHIBAKU_CORE -> HEAD;
            default -> BODY;
        };
    }

    private static int extendedDuration(int effect) {
        return switch (effect) {
            case SUIGETSU_WATER_BODY, JUGO_CURSE_AURA, RAIKAGE_ARMOR,
                    SAMUI_CHAKRA_GUARD, MABUI_HEX_BARRIER, YUGITO_TWO_TAILS,
                    MU_INVISIBILITY, ROSHI_LAVA_ARMOR, ROSHI_FOUR_TAILS,
                    KONAN_PAPER_WINGS, OBITO_KAMUI_PHASE -> 160;
            case KANKURO_PUPPET_PRISON, MATSURI_ROPE_BIND, KARIN_CHAINS,
                    MOTOI_LIGHTNING_WIRE, ZETSU_VINE_BIND -> 95;
            case PAIN_CHIBAKU_CORE -> 130;
            case MADARA_METEOR, KONAN_PAPER_OCEAN, DEIDARA_C3_BOMB,
                    SASORI_PUPPET_ARMY -> 76;
            default -> 54;
        };
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(EFFECT, NEJI_PALMS);
        entityData.define(LINKED_ENTITY_ID, -1);
        entityData.define(DURATION, 24);
        entityData.define(ANCHOR, BODY);
        entityData.define(FIRST_PERSON_HIDDEN_PLAYER_ID, -1);
        entityData.define(VISIBILITY_OWNER_VILLAGE, -1);
        entityData.define(PRESENTATION_ROLE, PRESENTATION_CAST);
        entityData.define(COMBAT_SHAPE, 0);
        entityData.define(COMBAT_YAW, 0F);
        entityData.define(COMBAT_PITCH, 0F);
        entityData.define(COMBAT_WIDTH, 1F);
        entityData.define(COMBAT_HEIGHT, 1F);
        entityData.define(COMBAT_DEPTH, 1F);
    }

    @Override
    public void tick() {
        super.tick();
        if (isCombatVisual() && level().isClientSide) return;
        if (tickCount >= duration()) {
            discard();
            return;
        }
        if (isCombatVisual()) return;
        int linkedId = entityData.get(LINKED_ENTITY_ID);
        if (linkedId < 0) {
            Vec3 movement = getDeltaMovement();
            if (movement.lengthSqr() > 1.0E-7D) {
                setPos(getX() + movement.x, getY() + movement.y, getZ() + movement.z);
            }
            return;
        }
        Entity linked = level().getEntity(linkedId);
        if (linked == null || !linked.isAlive()) {
            discard();
            return;
        }
        Vec3 position = anchoredPosition(linked, anchor());
        setPos(position.x, position.y, position.z);
    }

    public int effect() {
        return entityData.get(EFFECT);
    }

    public int duration() {
        return entityData.get(DURATION);
    }

    public byte anchor() {
        return entityData.get(ANCHOR);
    }

    public Entity linkedEntity() {
        return level().getEntity(entityData.get(LINKED_ENTITY_ID));
    }

    public int firstPersonHiddenPlayerId() {
        return entityData.get(FIRST_PERSON_HIDDEN_PLAYER_ID);
    }

    public int visibilityOwnerVillage() {
        return entityData.get(VISIBILITY_OWNER_VILLAGE);
    }

    public byte presentationRole() {
        return entityData.get(PRESENTATION_ROLE);
    }

    private static Vec3 anchoredPosition(Entity linked, byte anchor) {
        if (anchor == GROUND) return linked.position().add(0.0D, 0.07D, 0.0D);
        if (anchor == HEAD) return linked.position().add(0.0D, linked.getBbHeight() * 0.86D, 0.0D);
        if (anchor == FRONT) {
            Vec3 look = linked.getLookAngle();
            Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
            if (horizontal.lengthSqr() < 0.001D) horizontal = new Vec3(0.0D, 0.0D, 1.0D);
            return linked.position().add(0.0D, linked.getBbHeight() * 0.58D, 0.0D)
                    .add(horizontal.normalize().scale(0.72D));
        }
        return linked.position().add(0.0D, linked.getBbHeight() * 0.5D, 0.0D);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        if (isCombatVisual()) return super.getBoundingBoxForCulling().inflate(combatDimensions().length());
        return super.getBoundingBoxForCulling().inflate(
                effect() == ENGLISH_AVALON_MIST_VOLUME ? 50.0D
                        : effect() == OLIVE_SUPREME_SANCTUARY_ARCH || effect() == OLIVE_SUPREME_HEALING_HERALD
                        ? 400.0D : effect() == OLIVE_GRAND_SANCTUARY_ARCH ? 40.0D
                        : effect() == RUSSIA_TSAR_MOROZ || effect() == RUSSIA_ETERNAL_WINTER ? 24.0D : 12.0D);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < (effect() == ENGLISH_AVALON_MIST_VOLUME ? 65536.0D : effect() == OLIVE_SUPREME_SANCTUARY_ARCH
                || effect() == OLIVE_SUPREME_HEALING_HERALD ? 1_000_000.0D : 16384.0D);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(EFFECT, tag.getInt("Effect"));
        entityData.set(LINKED_ENTITY_ID, tag.getInt("LinkedEntityId"));
        entityData.set(DURATION, tag.getInt("Duration"));
        entityData.set(ANCHOR, tag.getByte("Anchor"));
        entityData.set(VISIBILITY_OWNER_VILLAGE, tag.getInt("VisibilityOwnerVillage"));
        entityData.set(PRESENTATION_ROLE,
                tag.contains("PresentationRole") ? tag.getByte("PresentationRole") : PRESENTATION_CAST);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Effect", effect());
        tag.putInt("LinkedEntityId", entityData.get(LINKED_ENTITY_ID));
        tag.putInt("Duration", duration());
        tag.putByte("Anchor", anchor());
        tag.putInt("VisibilityOwnerVillage", visibilityOwnerVillage());
        tag.putByte("PresentationRole", presentationRole());
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
