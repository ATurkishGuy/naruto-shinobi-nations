package org.narutoshinobinations.mod;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.ForgeMod;

public class PlayerSkillData {
    private static final String ROOT_KEY = "NarutoShinobiNationsSkills";
    private static final String AVAILABLE_POINTS_KEY = "available_points";
    private static final String CHAKRA_KEY = "chakra";
    private static final String BUGS_KEY = "aburame_bugs";
    /** Chakra absorbed past the maximum (Wood Human dragon); spent first, never regenerated, at most one extra bar. */
    private static final String OVERFLOW_KEY = "chakra_overflow";
    private static final String CHAKRA_REGEN_PROGRESS_KEY = "chakra_regen_progress";
    private static final String DATA_VERSION_KEY = "data_version";
    private static final int CURRENT_DATA_VERSION = 2;
    private static final UUID MEDICAL_HEALTH_MODIFIER_ID = UUID.fromString("a28d82c3-bb28-4590-b7e5-8f574c6a9d2e");
    private static final UUID CLAN_HEALTH_MODIFIER_ID = UUID.fromString("78cb72ae-d9b2-43dc-a2dd-0b45b17e89e7");
    private static final UUID SPEED_MODIFIER_ID = UUID.fromString("26674ab1-8ca8-44fd-816d-cef053f18aa7");
    private static final UUID SPEED_STEP_MODIFIER_ID = UUID.fromString("5fbef78e-a0c2-43ee-a63b-7be4412ec9a7");
    private static final int BASE_MAX_CHAKRA = 100;
    private static final int CHAKRA_REGEN_NINJUTSU_CAP = 10_000;
    private static final int CHAKRA_REGEN_MAX_PROGRESS = BASE_MAX_CHAKRA + CHAKRA_REGEN_NINJUTSU_CAP * 5;
    private static final double CHAKRA_REGEN_MAX_PER_SECOND = 1_002.0D;

    public static int get(ServerPlayer player, SkillType skillType) {
        CompoundTag data = getOrCreateData(player);
        int stored = Math.max(0, data.getInt(skillType.key()));
        int maximum = maximum(player, skillType);
        int value = Math.min(stored, maximum);
        // A temporary admin suspension must not erase previously trained points.
        return value;
    }

    /** Aburame insects in the body; a hive seen for the first time starts full. */
    static double getBugs(ServerPlayer player, int capacity) {
        CompoundTag data = getOrCreateData(player);
        return data.contains(BUGS_KEY) ? Math.min(capacity, data.getDouble(BUGS_KEY)) : capacity;
    }

    static void setBugs(ServerPlayer player, double bugs) {
        getOrCreateData(player).putDouble(BUGS_KEY, Math.max(0.0D, bugs));
    }

    public static int getAvailablePoints(ServerPlayer player) {
        return getOrCreateData(player).getInt(AVAILABLE_POINTS_KEY);
    }

    public static int getMaxChakra(ServerPlayer player) {
        return JuubiOrbManager.capacity(player, maxChakra(player, getOrCreateData(player)));
    }

    public static int getChakra(ServerPlayer player) {
        CompoundTag data = getOrCreateData(player);
        int storedChakra = data.getInt(CHAKRA_KEY);
        int chakra = Math.max(0, Math.min(storedChakra, maxChakra(player, data)));

        if (chakra != storedChakra) {
            data.putInt(CHAKRA_KEY, chakra);
        }

        // Keep the surplus sealed in storage while rods temporarily lock capacity.
        return usableChakra(player, data, maxChakra(player, data)) + data.getInt(OVERFLOW_KEY);
    }

    /** Adds chakra like {@link #restoreChakra} but lets whatever exceeds the maximum spill into the overflow pool. */
    public static void absorbChakra(ServerPlayer player, int amount) {
        if (amount <= 0) return;
        CompoundTag data = getOrCreateData(player);
        int baseMaximum = maxChakra(player, data);
        int room = JuubiOrbManager.capacity(player, baseMaximum) - usableChakra(player, data, baseMaximum);
        int spill = amount - Math.max(0, room);
        if (spill > 0) data.putInt(OVERFLOW_KEY, Math.min(baseMaximum, data.getInt(OVERFLOW_KEY) + spill));
        if (room > 0) restoreChakra(player, Math.min(room, amount));
        else ModNetworking.syncChakra(player, getChakra(player), getMaxChakra(player));
    }

    public static boolean hasRequirement(ServerPlayer player, SkillType skillType, int requiredPoints) {
        return get(player, skillType) >= requiredPoints;
    }

    public static boolean hasChakra(ServerPlayer player, int amount) {
        return getChakra(player) >= amount;
    }

    public static boolean consumeChakra(ServerPlayer player, int amount) {
        // a rejected Uzumaki transfer stops the chakra for half a minute (GeneticData.reject)
        if (amount > 0 && player.getPersistentData().getLong("NsnChakraBlockedUntil") > player.level().getGameTime()) return false;
        if (amount > 0 && AlchemyMutations.fizzles(player)) return false;   // Unstable Chakra (PLAN_SIMYA_FAZ4.md part 12)
        CompoundTag data = getOrCreateData(player);
        int baseMaximum = maxChakra(player, data);
        int stored = Math.max(0, Math.min(data.getInt(CHAKRA_KEY), baseMaximum));
        int maxChakra = JuubiOrbManager.capacity(player, baseMaximum);
        int chakra = usableChakra(player, data, baseMaximum);
        int overflow = data.getInt(OVERFLOW_KEY);
        int effectiveAmount = Math.max(0, (int)Math.ceil(amount * ClanJutsuManager.chakraCostMultiplier(player) * SageExtras.costFactor(player)));

        if (chakra + overflow < effectiveAmount) {
            return false;
        }

        int fromOverflow = Math.min(overflow, effectiveAmount);
        int remainingChakra = chakra + overflow - effectiveAmount;
        data.putInt(OVERFLOW_KEY, overflow - fromOverflow);
        data.putInt(CHAKRA_KEY, stored - (effectiveAmount - fromOverflow));
        ModNetworking.syncChakra(player, remainingChakra, maxChakra);
        return true;
    }

    public static void restoreChakra(ServerPlayer player, int amount) {
        CompoundTag data = getOrCreateData(player);
        int baseMaximum = maxChakra(player, data);
        int maxChakra = JuubiOrbManager.capacity(player, baseMaximum);
        int stored = Math.max(0, Math.min(data.getInt(CHAKRA_KEY), baseMaximum));
        int chakra = usableChakra(player, data, baseMaximum);
        if (chakra >= maxChakra) return;
        int restored = Math.min(maxChakra, chakra + Math.max(0, amount));

        if (restored != chakra) {
            data.putInt(CHAKRA_KEY, stored + restored - chakra);
            ModNetworking.syncChakra(player, restored + data.getInt(OVERFLOW_KEY), maxChakra);
        }
    }

    public static int drainChakra(ServerPlayer player, int amount) {
        CompoundTag data = getOrCreateData(player);
        int baseMaximum = maxChakra(player, data);
        int stored = Math.max(0, Math.min(data.getInt(CHAKRA_KEY), baseMaximum));
        int maxChakra = JuubiOrbManager.capacity(player, baseMaximum);
        int chakra = usableChakra(player, data, baseMaximum);
        int overflow = data.getInt(OVERFLOW_KEY);
        int drained = Math.min(chakra + overflow, Math.max(0, amount));

        if (drained > 0) {
            int fromOverflow = Math.min(overflow, drained);
            data.putInt(OVERFLOW_KEY, overflow - fromOverflow);
            data.putInt(CHAKRA_KEY, stored - (drained - fromOverflow));
            ModNetworking.syncChakra(player, chakra + overflow - drained, maxChakra);
        }

        return drained;
    }

    public static void tickChakraRegen(ServerPlayer player) {
        CompoundTag data = getOrCreateData(player);
        int baseMaximum = maxChakra(player, data);
        int maxChakra = JuubiOrbManager.capacity(player, baseMaximum);
        int stored = Math.max(0, Math.min(data.getInt(CHAKRA_KEY), baseMaximum));
        int chakra = usableChakra(player, data, baseMaximum);

        if (chakra >= maxChakra) {
            if (data.getDouble(CHAKRA_REGEN_PROGRESS_KEY) != 0.0D) {
                data.putDouble(CHAKRA_REGEN_PROGRESS_KEY, 0.0D);
            }
            return;
        }

        double progress = data.getDouble(CHAKRA_REGEN_PROGRESS_KEY)
                + chakraRegenPerTick(baseMaximum) * ClanJutsuManager.chakraRegenMultiplier(player)
                    * ShinobiArmorSet.chakraRegenMultiplier(player)
                    * PlayerBijuuData.chakraRegenMultiplier(player)
                    * JuubiOrbManager.factor(player)
                    * Senjutsu.chakraRegenMultiplier(player);
        int restoredChakra = (int) progress;

        if (restoredChakra > 0) {
            int newChakra = Math.min(maxChakra, chakra + restoredChakra);
            data.putInt(CHAKRA_KEY, stored + newChakra - chakra);
            progress -= restoredChakra;
            ModNetworking.syncChakra(player, newChakra + data.getInt(OVERFLOW_KEY), maxChakra);
        }

        data.putDouble(CHAKRA_REGEN_PROGRESS_KEY, progress);
    }

    public static void addAvailablePoints(ServerPlayer player, int amount) {
        addAvailablePointsWithoutSync(player, amount);
        sync(player);
    }

    private static int usableChakra(ServerPlayer player, CompoundTag data, int baseMaximum) {
        int stored = Math.max(0, Math.min(data.getInt(CHAKRA_KEY), baseMaximum));
        int capacity = JuubiOrbManager.capacity(player, baseMaximum);
        int previous = data.contains("orb_previous_capacity") ? data.getInt("orb_previous_capacity") : baseMaximum;
        int reserve = JuubiOrbRules.lockedReserve(stored, data.getInt("orb_locked_chakra"), previous, capacity);
        if (capacity == baseMaximum) reserve = 0;
        data.putInt("orb_previous_capacity", capacity);
        data.putInt("orb_locked_chakra", reserve);
        return Math.min(capacity, Math.max(0, stored - reserve));
    }

    static void addAvailablePointsWithoutSync(ServerPlayer player, int amount) {
        CompoundTag data = getOrCreateData(player);
        data.putInt(AVAILABLE_POINTS_KEY, Math.max(0, data.getInt(AVAILABLE_POINTS_KEY) + amount));
    }

    public static void setAvailablePoints(ServerPlayer player, int amount) {
        CompoundTag data = getOrCreateData(player);
        data.putInt(AVAILABLE_POINTS_KEY, Math.max(0, amount));
        sync(player);
    }

    public static boolean spendAvailablePoints(ServerPlayer player, int amount) {
        CompoundTag data = getOrCreateData(player);
        int availablePoints = data.getInt(AVAILABLE_POINTS_KEY);

        if (availablePoints < amount) {
            return false;
        }

        data.putInt(AVAILABLE_POINTS_KEY, availablePoints - amount);
        sync(player);
        return true;
    }

    public static boolean change(ServerPlayer player, SkillType skillType, int amount) {
        if (amount != 1 && amount != 10 && amount != 100 && amount != -1 && amount != -10) {
            return false;
        }

        if (skillType.aburameOnly() && !PlayerShinobiData.hasClan(player, ShinobiClan.ABURAME)) {
            return false;
        }
        if (skillType == SkillType.SENJUTSU && Senjutsu.stage(player) <= 0) {   // no sage path yet: nothing to train
            return false;
        }
        if (skillType == SkillType.GENETIC_RESISTANCE) {
            return trainResistance(player, amount);
        }

        CompoundTag data = getOrCreateData(player);
        int current = get(player, skillType);

        if (amount < 0) {
            if (!skillType.canDecrease() || current <= 0) {
                return false;
            }

            // Adjust recorded training, not the temporarily capped effective value.
            data.putInt(skillType.key(), Math.max(0, data.getInt(skillType.key()) + amount));
            applyDerivedStats(player);
            sync(player);
            return true;
        }

        var clans = PlayerShinobiData.getClans(player);
        int maximum = maximum(player, skillType);
        int multiplier = ClanSkillAffinity.growthMultiplier(clans, skillType);
        int pointCost;
        if (maximum == Integer.MAX_VALUE) {
            pointCost = amount;
        } else {
            long remainingLevels = Math.max(0L, (long)maximum - current);
            long pointsUntilMaximum = (remainingLevels + multiplier - 1L) / multiplier;
            pointCost = (int)Math.min(amount, pointsUntilMaximum);
        }
        if (pointCost <= 0) {
            return false;
        }

        int availablePoints = data.getInt(AVAILABLE_POINTS_KEY);

        if (availablePoints < pointCost) {
            return false;
        }

        int gainedLevels = Math.min(maximum - current, pointCost * multiplier);
        data.putInt(AVAILABLE_POINTS_KEY, availablePoints - pointCost);
        data.putInt(skillType.key(), current + gainedLevels);
        data.putInt(CHAKRA_KEY, Math.min(data.getInt(CHAKRA_KEY), maxChakra(player, data)));
        applyDerivedStats(player);
        sync(player);
        return true;
    }

    /** Skill points and jutsu points each, per level of trained genetic resistance. */
    public static final int RESISTANCE_COST = 4;

    /** As many levels as asked, the maximum and both kinds of points allow; never lowered. */
    private static boolean trainResistance(ServerPlayer player, int amount) {
        if (amount <= 0) return false;
        CompoundTag data = getOrCreateData(player);
        SkillType type = SkillType.GENETIC_RESISTANCE;
        int current = Math.max(0, data.getInt(type.key()));
        int points = data.getInt(AVAILABLE_POINTS_KEY);
        int affordable = Math.min(points, PlayerShinobiData.getJutsuPoints(player)) / RESISTANCE_COST;
        int levels = Math.min(Math.min(amount, type.maximum() - current), affordable);
        if (levels <= 0 || !PlayerShinobiData.spendJutsuPoints(player, levels * RESISTANCE_COST)) return false;
        data.putInt(AVAILABLE_POINTS_KEY, points - levels * RESISTANCE_COST);
        data.putInt(type.key(), current + levels);
        sync(player);
        return true;
    }

    public static boolean spend(ServerPlayer player, SkillType skillType, int amount) {
        return change(player, skillType, amount);
    }

    /** Direct progression reward used by legacy systems that granted skill levels rather than spendable points. */
    public static void grantLevels(ServerPlayer player, SkillType skillType, int amount) {
        if (amount <= 0) return;
        CompoundTag data = getOrCreateData(player);
        int maximum = maximum(player, skillType);
        int recorded=Math.max(0,data.getInt(skillType.key()));
        long raised = (long)recorded + amount;
        data.putInt(skillType.key(), Math.max(recorded,(int)Math.min(maximum, Math.min(Integer.MAX_VALUE, raised))));
        applyDerivedStats(player);
        sync(player);
    }

    /** Operator tooling and deterministic development tests; normal progression still spends skill points. */
    public static void setLevel(ServerPlayer player, SkillType skillType, int amount) {
        CompoundTag data = getOrCreateData(player);
        int maximum = maximum(player, skillType);
        data.putInt(skillType.key(), Math.max(0, Math.min(maximum, amount)));
        data.putInt(CHAKRA_KEY, Math.min(data.getInt(CHAKRA_KEY), maxChakra(player, data)));
        applyDerivedStats(player);
        sync(player);
    }

    public static int skillPointCost(ServerPlayer player, SkillType skillType, int levels) {
        int requested = Math.max(0, levels);
        if (requested == 0) return 0;
        int maximum = maximum(player, skillType);
        if (maximum == Integer.MAX_VALUE) return requested;
        long remaining = Math.max(0L, (long)maximum - get(player, skillType));
        int multiplier = ClanSkillAffinity.growthMultiplier(PlayerShinobiData.getClans(player), skillType);
        return (int)Math.min(requested, (remaining + multiplier - 1L) / multiplier);
    }

    public static int maximum(ServerPlayer player, SkillType skillType) {
        int base = ClanSkillAffinity.maximum(PlayerShinobiData.getClans(player), skillType);
        if (skillType != SkillType.MEDICAL_JUTSU || base == Integer.MAX_VALUE) return base;
        return MedicalJutsuLimit.maximum(base,PlayerBijuuData.sealedCount(player),
                PlayerBijuuData.has(player,BijuuType.JUUBI));
    }

    public static Map<SkillType, Integer> snapshot(ServerPlayer player) {
        Map<SkillType, Integer> stats = new EnumMap<>(SkillType.class);
        CompoundTag data = getOrCreateData(player);

        for (SkillType skillType : SkillType.values()) {
            stats.put(skillType, get(player, skillType));
        }

        return stats;
    }

    public static void copy(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        newPlayer.getPersistentData().put(ROOT_KEY, getOrCreateData(oldPlayer).copy());
        applyDerivedStats(newPlayer);
        sync(newPlayer);
    }

    public static void sync(ServerPlayer player) {
        ModNetworking.syncSkills(player);
    }

    public static void applyDerivedStats(ServerPlayer player) {
        for (SkillType skillType : SkillType.values()) {
            get(player, skillType);
        }
        applyMedicalHealth(player);
        applySpeed(player);
    }

    static void suppressNormalSpeed(ServerPlayer player) {
        AttributeInstance movementSpeed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (movementSpeed != null) movementSpeed.removeModifier(SPEED_MODIFIER_ID);
        AttributeInstance stepHeight = player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (stepHeight != null) stepHeight.removeModifier(SPEED_STEP_MODIFIER_ID);
    }

    static void restoreNormalSpeed(ServerPlayer player) {
        applySpeed(player);
    }

    public static float taijutsuDamageBonus(ServerPlayer player) {
        return get(player, SkillType.TAIJUTSU) / 10;
    }

    private static double chakraRegenPerTick(int maxChakra) {
        return chakraRegenPerSecond(maxChakra) / 20.0D;
    }

    private static double chakraRegenPerSecond(int maxChakra) {
        if (maxChakra >= CHAKRA_REGEN_MAX_PROGRESS) {
            return CHAKRA_REGEN_MAX_PER_SECOND;
        }

        if (maxChakra >= 5000) {
            return interpolate(
                    maxChakra,
                    5000,
                    CHAKRA_REGEN_MAX_PROGRESS,
                    100.0D,
                    CHAKRA_REGEN_MAX_PER_SECOND);
        }

        if (maxChakra >= 4000) {
            return interpolate(maxChakra, 4000, 5000, 90.0D, 100.0D);
        }

        if (maxChakra >= 3000) {
            return interpolate(maxChakra, 3000, 4000, 80.0D, 90.0D);
        }

        if (maxChakra >= 2500) {
            return interpolate(maxChakra, 2500, 3000, 70.0D, 80.0D);
        }

        if (maxChakra >= 2000) {
            return interpolate(maxChakra, 2000, 2500, 60.0D, 70.0D);
        }

        if (maxChakra >= 1500) {
            return interpolate(maxChakra, 1500, 2000, 50.0D, 60.0D);
        }

        if (maxChakra >= 1000) {
            return interpolate(maxChakra, 1000, 1500, 40.0D, 50.0D);
        }

        if (maxChakra >= 750) {
            return interpolate(maxChakra, 750, 1000, 30.0D, 40.0D);
        }

        if (maxChakra >= 500) {
            return interpolate(maxChakra, 500, 750, 20.0D, 30.0D);
        }

        int bonusChakra = Math.max(0, maxChakra - BASE_MAX_CHAKRA);
        double intervalSeconds;

        if (bonusChakra <= 100) {
            intervalSeconds = 10.0D - Math.min(9, bonusChakra / 10);
        } else {
            int tenPointSteps = (bonusChakra - 100) / 10;
            intervalSeconds = Math.pow(0.9D, tenPointSteps);
        }

        return Math.min(20.0D, 1.0D / Math.max(0.05D, intervalSeconds));
    }

    private static double interpolate(int value, int fromValue, int toValue, double fromRate, double toRate) {
        double progress = (value - fromValue) / (double) (toValue - fromValue);
        return fromRate + (toRate - fromRate) * progress;
    }

    private static CompoundTag getOrCreateData(ServerPlayer player) {
        CompoundTag persistentData = player.getPersistentData();

        if (!persistentData.contains(ROOT_KEY)) {
            CompoundTag data = new CompoundTag();
            data.putInt(AVAILABLE_POINTS_KEY, 0);
            data.putInt(CHAKRA_KEY, BASE_MAX_CHAKRA);
            data.putDouble(CHAKRA_REGEN_PROGRESS_KEY, 0.0D);

            for (SkillType skillType : SkillType.values()) {
                data.putInt(skillType.key(), 0);
            }

            data.putInt(DATA_VERSION_KEY, CURRENT_DATA_VERSION);
            persistentData.put(ROOT_KEY, data);
        }

        CompoundTag data = persistentData.getCompound(ROOT_KEY);

        if (data.getInt(DATA_VERSION_KEY) < CURRENT_DATA_VERSION) {
            migrateData(player, data);
            data.putInt(DATA_VERSION_KEY, CURRENT_DATA_VERSION);
        }

        return data;
    }

    private static void migrateData(ServerPlayer player, CompoundTag data) {
        if (!data.contains(AVAILABLE_POINTS_KEY)) {
            data.putInt(AVAILABLE_POINTS_KEY, 0);
        }

        for (SkillType skillType : SkillType.values()) {
            if (!data.contains(skillType.key())) {
                data.putInt(skillType.key(), 0);
            }
        }

        int maxChakra = maxChakra(player, data);

        if (!data.contains(CHAKRA_KEY)) {
            data.putInt(CHAKRA_KEY, maxChakra);
        } else {
            data.putInt(CHAKRA_KEY, Math.max(0, Math.min(data.getInt(CHAKRA_KEY), maxChakra)));
        }

        if (!data.contains(CHAKRA_REGEN_PROGRESS_KEY)) {
            data.putDouble(CHAKRA_REGEN_PROGRESS_KEY, 0.0D);
        }
    }

    private static int maxChakra(ServerPlayer player, CompoundTag data) {
        int trusted = 0;
        if (PlayerBijuuData.has(player, BijuuType.JUUBI)) {
            trusted = 9;
        } else {
            for (BijuuType type : PlayerBijuuData.sealedTypes(player)) {
                if (PlayerBijuuData.unlockedStage(player, type) >= 4) trusted++;
            }
        }
        long value = (long) BASE_MAX_CHAKRA
                + (long) data.getInt(SkillType.NINJUTSU.key()) * (5 + 2 * trusted)
                + clanChakraBonus(player);
        if (PlayerShinobiData.hasClan(player, ShinobiClan.OUTSUSUKI)) value *= 2;   // a god's chakra (OTSUTSUKI_PLAN.md 0.2)
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0L, value));
    }

    private static int clanChakraBonus(ServerPlayer player) {
        return PlayerShinobiData.chakraBonus(player);
    }

    private static void applyMedicalHealth(ServerPlayer player) {
        AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);

        if (maxHealth == null) {
            return;
        }

        maxHealth.removeModifier(MEDICAL_HEALTH_MODIFIER_ID);
        maxHealth.removeModifier(CLAN_HEALTH_MODIFIER_ID);

        double bonusHealth = get(player, SkillType.MEDICAL_JUTSU) / 10;

        if (bonusHealth > 0.0D) {
            maxHealth.addTransientModifier(new AttributeModifier(
                    MEDICAL_HEALTH_MODIFIER_ID,
                    "Naruto: Shinobi Nations medical jutsu health",
                    bonusHealth,
                    AttributeModifier.Operation.ADDITION
            ));
        }

        double clanHealth = 0.0D;
        if (PlayerShinobiData.hasClan(player, ShinobiClan.UZUMAKI)) clanHealth += 6.0D;
        if (PlayerShinobiData.hasClan(player, ShinobiClan.OUTSUSUKI)) clanHealth += 4.0D;

        if (clanHealth > 0.0D) {
            maxHealth.addTransientModifier(new AttributeModifier(
                    CLAN_HEALTH_MODIFIER_ID,
                    "Naruto: Shinobi Nations clan vitality",
                    clanHealth,
                    AttributeModifier.Operation.ADDITION
            ));
        }

        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void applySpeed(ServerPlayer player) {
        AttributeInstance movementSpeed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeInstance stepHeight = player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());

        if (movementSpeed == null || stepHeight == null) {
            return;
        }

        movementSpeed.removeModifier(SPEED_MODIFIER_ID);
        stepHeight.removeModifier(SPEED_STEP_MODIFIER_ID);
        // get() already enforces the player's clan-specific maximum.
        int speedLevel = get(player, SkillType.SPEED);

        if (speedLevel > 0) {
            movementSpeed.addTransientModifier(new AttributeModifier(
                    SPEED_MODIFIER_ID,
                    "Naruto: Shinobi Nations speed training",
                    speedLevel * 0.015D,
                    AttributeModifier.Operation.MULTIPLY_BASE
            ));
        }

        int automaticStepBlocks = Math.min(5, speedLevel / 100);
        if (automaticStepBlocks > 0) {
            stepHeight.addTransientModifier(new AttributeModifier(
                    SPEED_STEP_MODIFIER_ID,
                    "Naruto: Shinobi Nations speed step height",
                    automaticStepBlocks,
                    AttributeModifier.Operation.ADDITION
            ));
        }
    }
}
