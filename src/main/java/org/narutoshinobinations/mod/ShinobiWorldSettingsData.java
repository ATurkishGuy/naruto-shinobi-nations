package org.narutoshinobinations.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class ShinobiWorldSettingsData extends SavedData {
    private static final String DATA_NAME = "naruto_shinobi_nations_world_settings";
    private boolean naturalNormalMobSpawns;
    private static final int SPAWN_SETTINGS_VERSION = 2;
    private boolean overworldShinobiSpawns;
    private boolean overworldHostileShinobiSpawns;
    private boolean shinobiWorldShinobiSpawns = true;
    private boolean shinobiWorldHostileShinobiSpawns = true;
    private boolean hostileSpawnsChosenByPlayer;   // set from the World Settings screen: add-ons must not override it
    private boolean villageTerrainProtection;
    private boolean mapTerrainProtection;
    /** On: the first player of a village to reach Kage keeps the office for good; only an operator changes it. */
    private boolean permanentKage;
    /** Player-owned NPCs (squad members) and workers come back after dying; separately for each. */
    private boolean npcRespawn;
    private boolean workerRespawn = true;
    /**
     * Most NPCs one village may have (counted by {@link NarutoNpcPopulationManager}, loaded or not) and most
     * workers; 0 is no limit.
     */
    private int npcVillageCap = DEFAULT_NPC_CAP;
    private int workerVillageCap = 20;
    /** Civilians (men, women, children) each map village is filled to while a player walks it; 0 = none. */
    private int civilianVillageCap = DEFAULT_CIVILIAN_CAP;
    /** Depot chests: anyone may open them (else only the village, by tier); and they may be broken (else protected). */
    private boolean depotOpenToAll;
    /** Off: sleeping does not skip the night; day and night just go on. */
    private boolean sleepSkipsNight = true;
    /** Armor: percent of the usual drop chance from a shinobi a player kills, and whether village shinobi give armor. */
    /** The legendary swords that have already dropped in this world (one of each). */
    private final java.util.Set<String> droppedSwords = new java.util.HashSet<>();
    private int armorDropPercent = 100;
    /** How likely random hostile shinobi (wilderness hostiles, rogue teams) are, in % of the base rate; 50 = half of before. */
    private int hostileSpawnPercent = 50;
    private boolean villageArmor = true;
    private boolean depotBreakable;
    public static final int DEFAULT_NPC_CAP = 150;
    public static final int DEFAULT_CIVILIAN_CAP = 30;
    public static final int[] CIVILIAN_CAP_STEPS = {0, 10, 20, 30, 50, 75, 100};
    /** The values the cap buttons step through; 0 means no limit. */
    public static final int[] NPC_CAP_STEPS = {0, 25, 50, 75, 100, 150, 200, 300, 500};
    public static final int[] CAP_STEPS = {0, 5, 10, 15, 20, 30, 50, 75, 100};
    private long shinobiWorldResetEpoch;

    public static ShinobiWorldSettingsData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                ShinobiWorldSettingsData::load, ShinobiWorldSettingsData::new, DATA_NAME);
    }

    public boolean naturalNormalMobSpawns() {
        return naturalNormalMobSpawns;
    }

    public boolean toggleNaturalNormalMobSpawns() {
        naturalNormalMobSpawns = !naturalNormalMobSpawns;
        setDirty();
        return naturalNormalMobSpawns;
    }

    public boolean overworldShinobiSpawns() {
        return overworldShinobiSpawns;
    }

    public boolean overworldHostileShinobiSpawns() {
        return overworldHostileShinobiSpawns;
    }

    public boolean toggleOverworldShinobiSpawns() {
        overworldShinobiSpawns = !overworldShinobiSpawns;
        setDirty();
        return overworldShinobiSpawns;
    }

    public boolean toggleOverworldHostileShinobiSpawns() {
        overworldHostileShinobiSpawns = !overworldHostileShinobiSpawns;
        setDirty();
        return overworldHostileShinobiSpawns;
    }

    public boolean shinobiWorldShinobiSpawns() {
        return shinobiWorldShinobiSpawns;
    }

    public boolean shinobiWorldHostileShinobiSpawns() {
        return shinobiWorldHostileShinobiSpawns;
    }

    public boolean toggleShinobiWorldShinobiSpawns() {
        shinobiWorldShinobiSpawns = !shinobiWorldShinobiSpawns;
        setDirty();
        return shinobiWorldShinobiSpawns;
    }

    public boolean hostileSpawnsChosenByPlayer() { return hostileSpawnsChosenByPlayer; }

    public boolean playerToggleShinobiWorldHostileShinobiSpawns() {
        hostileSpawnsChosenByPlayer = true;
        return toggleShinobiWorldHostileShinobiSpawns();
    }

    public boolean toggleShinobiWorldHostileShinobiSpawns() {
        shinobiWorldHostileShinobiSpawns = !shinobiWorldHostileShinobiSpawns;
        setDirty();
        return shinobiWorldHostileShinobiSpawns;
    }

    public boolean villageTerrainProtection() {
        return villageTerrainProtection;
    }

    public boolean mapTerrainProtection() {
        return mapTerrainProtection;
    }

    public boolean toggleVillageTerrainProtection() {
        villageTerrainProtection = !villageTerrainProtection;
        setDirty();
        return villageTerrainProtection;
    }

    public boolean toggleMapTerrainProtection() {
        mapTerrainProtection = !mapTerrainProtection;
        setDirty();
        return mapTerrainProtection;
    }

    public boolean permanentKage() {
        return permanentKage;
    }

    public boolean togglePermanentKage() {
        permanentKage = !permanentKage;
        setDirty();
        return permanentKage;
    }

    public boolean npcRespawn() { return npcRespawn; }
    public boolean workerRespawn() { return workerRespawn; }
    public int npcVillageCap() { return npcVillageCap; }
    public int workerVillageCap() { return workerVillageCap; }
    public int civilianVillageCap() { return civilianVillageCap; }
    public boolean depotOpenToAll() { return depotOpenToAll; }
    public boolean sleepSkipsNight() { return sleepSkipsNight; }
    public int armorDropPercent() { return armorDropPercent; }

    public int hostileSpawnPercent() { return hostileSpawnPercent; }

    /** Ten up or down, 0 to 200. */
    public int stepHostileSpawnPercent(boolean down) {
        hostileSpawnPercent = Math.max(0, Math.min(200, hostileSpawnPercent + (down ? -10 : 10)));
        setDirty();
        return hostileSpawnPercent;
    }

    /** True the first time a legendary sword is claimed in this world. */
    public boolean claimLegendarySword(String key) {
        if (!droppedSwords.add(key)) return false;
        setDirty();
        return true;
    }
    public boolean villageArmor() { return villageArmor; }

    public int cycleArmorDrop() {
        int[] steps = {0, 25, 50, 100, 200};
        int index = 0;
        for (int i = 0; i < steps.length; i++) if (steps[i] == armorDropPercent) index = i;
        armorDropPercent = steps[(index + 1) % steps.length];
        setDirty();
        return armorDropPercent;
    }

    public boolean toggleVillageArmor() {
        villageArmor = !villageArmor;
        setDirty();
        return villageArmor;
    }

    public boolean toggleSleepSkipsNight() {
        sleepSkipsNight = !sleepSkipsNight;
        setDirty();
        return sleepSkipsNight;
    }
    public boolean depotBreakable() { return depotBreakable; }

    public boolean toggleDepotOpenToAll() {
        depotOpenToAll = !depotOpenToAll;
        setDirty();
        return depotOpenToAll;
    }

    public boolean toggleDepotBreakable() {
        depotBreakable = !depotBreakable;
        setDirty();
        return depotBreakable;
    }

    public boolean toggleNpcRespawn() {
        npcRespawn = !npcRespawn;
        setDirty();
        return npcRespawn;
    }

    public boolean toggleWorkerRespawn() {
        workerRespawn = !workerRespawn;
        setDirty();
        return workerRespawn;
    }

    /** Next (or previous) value in {@link #CAP_STEPS}, wrapping around. */
    static int stepCap(int[] steps, int current, boolean back) {
        int index = 0;
        for (int i = 0; i < steps.length; i++) if (steps[i] == current) index = i;
        return steps[Math.floorMod(index + (back ? -1 : 1), steps.length)];
    }

    public int cycleNpcVillageCap(boolean back) {
        npcVillageCap = stepCap(NPC_CAP_STEPS, npcVillageCap, back);
        setDirty();
        return npcVillageCap;
    }

    public int cycleCivilianVillageCap(boolean back) {
        civilianVillageCap = stepCap(CIVILIAN_CAP_STEPS, civilianVillageCap, back);
        setDirty();
        return civilianVillageCap;
    }

    public int cycleWorkerVillageCap(boolean back) {
        workerVillageCap = stepCap(CAP_STEPS, workerVillageCap, back);
        setDirty();
        return workerVillageCap;
    }

    public long shinobiWorldResetEpoch() {
        return shinobiWorldResetEpoch;
    }

    public long beginShinobiWorldReset() {
        shinobiWorldResetEpoch++;
        setDirty();
        return shinobiWorldResetEpoch;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("NaturalNormalMobSpawns", naturalNormalMobSpawns);
        tag.putBoolean("OverworldShinobiSpawns", overworldShinobiSpawns);
        tag.putBoolean("OverworldHostileShinobiSpawns", overworldHostileShinobiSpawns);
        tag.putBoolean("ShinobiWorldShinobiSpawns", shinobiWorldShinobiSpawns);
        tag.putBoolean("ShinobiWorldHostileShinobiSpawns", shinobiWorldHostileShinobiSpawns);
        tag.putBoolean("HostileSpawnsChosenByPlayer", hostileSpawnsChosenByPlayer);
        tag.putBoolean("VillageTerrainProtection", villageTerrainProtection);
        tag.putBoolean("MapTerrainProtection", mapTerrainProtection);
        tag.putBoolean("PermanentKage", permanentKage);
        tag.putBoolean("NpcRespawn", npcRespawn);
        tag.putBoolean("WorkerRespawn", workerRespawn);
        tag.putInt("NpcVillageCap", npcVillageCap);
        tag.putInt("WorkerVillageCap", workerVillageCap);
        tag.putInt("CivilianVillageCap", civilianVillageCap);
        tag.putBoolean("DepotOpenToAll", depotOpenToAll);
        tag.putBoolean("DepotBreakable", depotBreakable);
        tag.putBoolean("SleepSkipsNight", sleepSkipsNight);
        tag.putInt("ArmorDropPercent", armorDropPercent);
        tag.putInt("HostileSpawnPercent", hostileSpawnPercent);
        net.minecraft.nbt.ListTag swords = new net.minecraft.nbt.ListTag();
        for (String key : droppedSwords) swords.add(net.minecraft.nbt.StringTag.valueOf(key));
        tag.put("DroppedSwords", swords);
        tag.putBoolean("VillageArmor", villageArmor);
        tag.putInt("SpawnSettingsVersion", SPAWN_SETTINGS_VERSION);
        tag.putLong("ShinobiWorldResetEpoch", shinobiWorldResetEpoch);
        return tag;
    }

    private static ShinobiWorldSettingsData load(CompoundTag tag) {
        ShinobiWorldSettingsData data = new ShinobiWorldSettingsData();
        data.naturalNormalMobSpawns = tag.getBoolean("NaturalNormalMobSpawns");
        data.permanentKage = tag.getBoolean("PermanentKage");
        data.npcRespawn = tag.getBoolean("NpcRespawn");
        if (tag.contains("WorkerRespawn")) data.workerRespawn = tag.getBoolean("WorkerRespawn");
        data.npcVillageCap = tag.contains("NpcVillageCap") ? tag.getInt("NpcVillageCap") : DEFAULT_NPC_CAP;
        if (tag.contains("WorkerVillageCap")) data.workerVillageCap = tag.getInt("WorkerVillageCap");
        if (tag.contains("CivilianVillageCap")) data.civilianVillageCap = tag.getInt("CivilianVillageCap");
        data.depotOpenToAll = tag.getBoolean("DepotOpenToAll");
        data.depotBreakable = tag.getBoolean("DepotBreakable");
        if (tag.contains("SleepSkipsNight")) data.sleepSkipsNight = tag.getBoolean("SleepSkipsNight");
        if (tag.contains("ArmorDropPercent")) data.armorDropPercent = tag.getInt("ArmorDropPercent");
        if (tag.contains("HostileSpawnPercent")) data.hostileSpawnPercent = tag.getInt("HostileSpawnPercent");
        for (net.minecraft.nbt.Tag raw : tag.getList("DroppedSwords", net.minecraft.nbt.Tag.TAG_STRING)) data.droppedSwords.add(raw.getAsString());
        if (tag.contains("VillageArmor")) data.villageArmor = tag.getBoolean("VillageArmor");
        if (tag.getInt("SpawnSettingsVersion") >= SPAWN_SETTINGS_VERSION
                && tag.contains("OverworldShinobiSpawns")) {
            data.overworldShinobiSpawns = tag.getBoolean("OverworldShinobiSpawns");
        }
        if (tag.getInt("SpawnSettingsVersion") >= SPAWN_SETTINGS_VERSION
                && tag.contains("OverworldHostileShinobiSpawns")) {
            data.overworldHostileShinobiSpawns = tag.getBoolean("OverworldHostileShinobiSpawns");
        }
        if (tag.contains("ShinobiWorldShinobiSpawns")) {
            data.shinobiWorldShinobiSpawns = tag.getBoolean("ShinobiWorldShinobiSpawns");
        }
        data.hostileSpawnsChosenByPlayer = tag.getBoolean("HostileSpawnsChosenByPlayer");
        if (tag.contains("ShinobiWorldHostileShinobiSpawns")) {
            data.shinobiWorldHostileShinobiSpawns = tag.getBoolean("ShinobiWorldHostileShinobiSpawns");
        }
        if (tag.contains("VillageTerrainProtection") || tag.contains("MapTerrainProtection")) {
            data.villageTerrainProtection = tag.getBoolean("VillageTerrainProtection");
            data.mapTerrainProtection = tag.getBoolean("MapTerrainProtection");
        } else {
            String legacyMode = tag.getString("TerrainProtectionMode");
            data.villageTerrainProtection = "villages".equals(legacyMode) || "all".equals(legacyMode);
            data.mapTerrainProtection = "all".equals(legacyMode);
        }
        data.shinobiWorldResetEpoch = Math.max(0L, tag.getLong("ShinobiWorldResetEpoch"));
        return data;
    }
}
