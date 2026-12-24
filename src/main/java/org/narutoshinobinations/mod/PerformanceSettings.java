package org.narutoshinobinations.mod;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.saveddata.SavedData;

/** Server-wide performance knobs edited from the operator panel's "Game optimization" page. */
public final class PerformanceSettings extends SavedData {
    private static final String ID = "naruto_shinobi_nations_performance";
    public record Spec(int min, int max, int fallback) {}

    public static final String TRUE_HANDS_PER_SECOND = "true_hands_per_second";
    /** The original volley: 4 hands every tick. */
    public static final int TRUE_HANDS_DEFAULT = 80;
    public static final int TRUE_HANDS_MIN = 1;
    /**
     * Each volley hand is a ticking, colliding, network-synced entity that lives up to 13 s. Above
     * 200 per second (600 alive at once) the server tick and entity traffic, not the GPU, become the
     * limit, so even a top-end client would stutter; the panel refuses anything higher.
     */
    public static final int TRUE_HANDS_MAX = 200;
    /** Nativity forest diameter in blocks; the default 984 is the original forest (outer wave radius 492). */
    public static final String NATIVITY_DIAMETER = "nativity_diameter_blocks";
    public static final int NATIVITY_DIAMETER_DEFAULT = 984;
    /**
     * Nativity growth speed in percent of the original rate (128 blocks per tick). 400 percent is
     * 512 blocks per tick for one caster and 1024 per dimension; beyond that block updates and chunk
     * sends stall the server however fast the client is. Above 200 the panel warns.
     */
    public static final String NATIVITY_SPEED = "nativity_speed_percent";
    public static final int NATIVITY_SPEED_WARN = 200;
    /** 1 = Chibaku Tensei tears out solid rock masses that fly up and pack the core; 0 (default) = original block pull. */
    public static final String CHIBAKU_PHYSICAL = "chibaku_physical";
    /**
     * How many Aburame insects are drawn, in percent of the original count (6,000 on a full dome). Look only:
     * the insects counted, killed and refilled are the same at any value. Each one is a few quads drawn by
     * every client in sight, so above 150 slower PCs feel it.
     */
    public static final String ABURAME_INSECTS_SHOWN = "aburame_insects_percent";
    public static final int ABURAME_INSECTS_WARN = 150;
    /** Aburame insect size in percent of the original; look only, costs nothing. */
    public static final String ABURAME_INSECT_SIZE = "aburame_insect_size_percent";
    /** Kaguya dimension wave radius in blocks; 288 (half the old 576) is both the default and the top (user, 19 Dec 2026). */
    public static final String KAGUYA_RADIUS = "kaguya_dimension_radius";
    public static final String JUMP_SCARS = "jump_scars";
    public static final String JUMP_HEAL_DAYS = "jump_heal_days";
    /** 1 (default) = the complete Susanoo's mountain cut splits the land for good; 0 = it only wounds. */
    public static final String MOUNTAIN_CUT = "mountain_cut_breaks";
    /** 1 = the first Mangekyou is woken by the death of a long-tamed animal (MangekyouLoss), not bought; 0 (default). */
    public static final String MANGEKYOU_LOSS = "mangekyou_by_loss";
    public static final Map<String, Spec> SPECS = new LinkedHashMap<>();
    static {
        SPECS.put(CHIBAKU_PHYSICAL, new Spec(0, 1, 0));
        SPECS.put(MOUNTAIN_CUT, new Spec(0, 1, 1));
        SPECS.put(MANGEKYOU_LOSS, new Spec(0, 1, 0));
        SPECS.put(JUMP_SCARS, new Spec(0, 1, 1));
        SPECS.put(JUMP_HEAL_DAYS, new Spec(1, 90, 1));
        SPECS.put(TRUE_HANDS_PER_SECOND, new Spec(TRUE_HANDS_MIN, TRUE_HANDS_MAX, TRUE_HANDS_DEFAULT));
        SPECS.put(NATIVITY_DIAMETER, new Spec(60, 2000, NATIVITY_DIAMETER_DEFAULT));
        SPECS.put(NATIVITY_SPEED, new Spec(25, 400, 100));
        SPECS.put(ABURAME_INSECTS_SHOWN, new Spec(5, 500, 100));
        SPECS.put(ABURAME_INSECT_SIZE, new Spec(50, 500, 100));
        SPECS.put(KAGUYA_RADIUS, new Spec(32, 288, 288));
    }
    private final Map<String, Integer> values = new LinkedHashMap<>();

    public static PerformanceSettings get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(PerformanceSettings::load, PerformanceSettings::new, ID);
    }

    public int value(String key) {
        Spec spec = SPECS.get(key);
        return values.getOrDefault(key, spec.fallback());
    }

    public int trueHandsPerSecond() { return value(TRUE_HANDS_PER_SECOND); }

    /**
     * Hands allowed alive at once. A hand flies ~3 s from the statue's outer arms, so the old cap
     * (rate x 1.2) filled after one second and the volley then dropped to whatever hit; 3 s of
     * launches keeps the rate steady. Never fewer than the original 96, never more than 600.
     */
    public static int maxActiveHands(int perSecond) { return Math.min(600, Math.max(96, perSecond * 3)); }

    public static int clamp(String key, int value) {
        Spec spec = SPECS.get(key);
        return Mth.clamp(value, spec.min(), spec.max());
    }

    /** {@code reset} restores every key on the page; returns false (changing nothing) for unknown keys or non-numbers. */
    public boolean change(String key, String value) {
        if (key.equals("reset")) {
            values.clear();
            setDirty();
            return true;
        }
        if (!SPECS.containsKey(key)) return false;
        try {
            values.put(key, clamp(key, Integer.parseInt(value.strip())));
        } catch (NumberFormatException e) {
            return false;
        }
        setDirty();
        return true;
    }

    /** Each key's value plus {@code <key>.min/.max/.default} so the client never hardcodes limits. */
    public CompoundTag snapshot() {
        CompoundTag tag = new CompoundTag();
        SPECS.forEach((key, spec) -> {
            tag.putInt(key, value(key));
            tag.putInt(key + ".min", spec.min());
            tag.putInt(key + ".max", spec.max());
            tag.putInt(key + ".default", spec.fallback());
        });
        return tag;
    }

    private static PerformanceSettings load(CompoundTag tag) {
        PerformanceSettings settings = new PerformanceSettings();
        for (String key : SPECS.keySet()) if (tag.contains(key)) settings.values.put(key, clamp(key, tag.getInt(key)));
        return settings;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        values.forEach(tag::putInt);
        return tag;
    }
}
