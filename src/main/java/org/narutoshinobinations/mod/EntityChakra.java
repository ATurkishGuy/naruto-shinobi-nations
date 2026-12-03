package org.narutoshinobinations.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Chakra for every living thing, players and the rest alike. A player's comes from {@link PlayerSkillData};
 * any other entity, from this mod or vanilla or another mod, holds 10 Chakra per heart (5 per health point),
 * starts full and refills 1% of its maximum per second. Mob Chakra is computed lazily from the time it was
 * last drained, so nothing ticks for the thousands of mobs nobody touches.
 */
public final class EntityChakra {
    static final double PER_HEALTH = 5.0D;
    private static final double REGEN_PER_SECOND = 0.01D;
    private static final String CHAKRA = "naruto_shinobi_nations_chakra";
    private static final String SINCE = "naruto_shinobi_nations_chakra_time";

    private EntityChakra() {
    }

    public static int max(LivingEntity entity) {
        if (entity instanceof ServerPlayer player) return PlayerSkillData.getMaxChakra(player);
        return Math.max(1, (int)Math.round(entity.getMaxHealth() * PER_HEALTH));
    }

    public static int get(LivingEntity entity) {
        if (entity instanceof ServerPlayer player) return PlayerSkillData.getChakra(player);
        CompoundTag data = entity.getPersistentData();
        int max = max(entity);
        if (!data.contains(CHAKRA)) return max;
        double seconds = Math.max(0L, entity.level().getGameTime() - data.getLong(SINCE)) / 20.0D;
        return (int)Math.min(max, data.getInt(CHAKRA) + seconds * max * REGEN_PER_SECOND);
    }

    /** Takes up to {@code amount} and returns what was actually taken. */
    public static int drain(LivingEntity entity, int amount) {
        if (entity instanceof ServerPlayer player) return PlayerSkillData.drainChakra(player, amount);
        int chakra = get(entity);
        int drained = Math.min(chakra, Math.max(0, amount));
        if (drained > 0) {
            CompoundTag data = entity.getPersistentData();
            data.putInt(CHAKRA, chakra - drained);
            data.putLong(SINCE, entity.level().getGameTime());
        }
        return drained;
    }
}
