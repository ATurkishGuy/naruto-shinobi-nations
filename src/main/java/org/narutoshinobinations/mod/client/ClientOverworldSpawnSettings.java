package org.narutoshinobinations.mod.client;

public final class ClientOverworldSpawnSettings {
    private static boolean overworldShinobiSpawns;
    private static boolean overworldHostileShinobiSpawns;
    private static boolean shinobiWorldShinobiSpawns = true;
    private static boolean shinobiWorldHostileShinobiSpawns = true;
    private static boolean villageTerrainProtection;
    private static boolean mapTerrainProtection;
    private static boolean permanentKage;
    private static boolean npcRespawn, workerRespawn = true;
    private static int npcCap = 150, workerCap = 20;
    private static boolean depotOpen, depotBreakable, sleepSkip = true, villageArmor = true;
    private static int armorDrop = 100, hostileRate = 50, civilianCap = 30;

    private ClientOverworldSpawnSettings() {
    }

    public static void set(boolean overworldShinobi, boolean overworldHostile,
                           boolean shinobiWorldShinobi, boolean shinobiWorldHostile,
                           boolean villageProtection, boolean mapProtection, boolean fixedKage,
                           boolean npcComesBack, boolean workerComesBack, int npcLimit, int workerLimit,
                           boolean depotOpenToAll, boolean depotCanBreak, boolean sleepSkipsNight,
                           int armorDropPercent, boolean villageGivesArmor, int hostileSpawnPercent, int civilianLimit) {
        overworldShinobiSpawns = overworldShinobi;
        overworldHostileShinobiSpawns = overworldHostile;
        shinobiWorldShinobiSpawns = shinobiWorldShinobi;
        shinobiWorldHostileShinobiSpawns = shinobiWorldHostile;
        villageTerrainProtection = villageProtection;
        mapTerrainProtection = mapProtection;
        permanentKage = fixedKage;
        npcRespawn = npcComesBack;
        workerRespawn = workerComesBack;
        npcCap = npcLimit;
        workerCap = workerLimit;
        depotOpen = depotOpenToAll;
        depotBreakable = depotCanBreak;
        sleepSkip = sleepSkipsNight;
        armorDrop = armorDropPercent;
        villageArmor = villageGivesArmor;
        hostileRate = hostileSpawnPercent;
        civilianCap = civilianLimit;
    }

    public static boolean npcRespawn() { return npcRespawn; }
    public static boolean workerRespawn() { return workerRespawn; }
    public static int npcCap() { return npcCap; }
    public static int workerCap() { return workerCap; }
    public static boolean depotOpen() { return depotOpen; }
    public static boolean depotBreakable() { return depotBreakable; }
    public static boolean sleepSkip() { return sleepSkip; }
    public static int armorDrop() { return armorDrop; }
    public static boolean villageArmor() { return villageArmor; }
    public static int hostileRate() { return hostileRate; }
    public static int civilianCap() { return civilianCap; }

    public static boolean permanentKage() {
        return permanentKage;
    }

    public static boolean overworldShinobiSpawns() {
        return overworldShinobiSpawns;
    }

    public static boolean overworldHostileShinobiSpawns() {
        return overworldHostileShinobiSpawns;
    }

    public static boolean shinobiWorldShinobiSpawns() {
        return shinobiWorldShinobiSpawns;
    }

    public static boolean shinobiWorldHostileShinobiSpawns() {
        return shinobiWorldHostileShinobiSpawns;
    }

    public static boolean villageTerrainProtection() {
        return villageTerrainProtection;
    }

    public static boolean mapTerrainProtection() {
        return mapTerrainProtection;
    }
}
