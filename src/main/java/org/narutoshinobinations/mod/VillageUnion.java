package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The Union of the five villages (HIKAYE_BOLUM5_6_PLAN.md 5, the story's White Road; a general API for add-ons).
 * Formed, every pair of the five standard villages is allied, and the player who formed it is the Union's Kage: every
 * village's shinobi count them as one of their own (no trespass, no attack) and the villages' gates are one step apart.
 */
public final class VillageUnion {
    private VillageUnion() {
    }

    public static void form(ServerLevel level, ServerPlayer leader, String name) {
        VillageDiplomacyData diplomacy = VillageDiplomacyData.get(level);
        ShinobiVillage[] all = ShinobiVillage.values();
        for (int i = 0; i < all.length; i++) {
            for (int j = i + 1; j < all.length; j++) diplomacy.setRelation(all[i], all[j], VillageRelation.ALLIANCE);
        }
        PlayerNinjaProgressData.setUnion(leader, name == null || name.isBlank() ? "Birlik" : name);
        PlayerNinjaProgressData.setDeclaredWar(leader, false);
        PlayerNinjaProgressData.setTrespassVillage(leader, null);
    }

    /** The Union's name if this player leads it, else "". */
    public static String union(ServerPlayer player) {
        return PlayerNinjaProgressData.union(player);
    }

    public static boolean leads(ServerPlayer player) {
        return !union(player).isEmpty();
    }

    /** The Union's gates: from anywhere in the shinobi world, one step to a village's centre. */
    public static boolean travel(ServerPlayer player, ShinobiVillage village) {
        if (!leads(player) || village == null) return false;
        ServerLevel level = player.getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
        ShinobiMapZones.Zone zone = switch (village) {
            case LEAF -> ShinobiMapZones.Zone.KONOHA;
            case SAND -> ShinobiMapZones.Zone.SUNAGAKURE;
            case MIST -> ShinobiMapZones.Zone.KIRIGAKURE;
            case CLOUD -> ShinobiMapZones.Zone.KUMOGAKURE;
            case STONE -> ShinobiMapZones.Zone.IWAGAKURE;
        };
        if (level == null || VillageRuinData.get(player.getServer()).isRuined(village)) return false;
        BlockPos c = zone.horizontalCenter();
        level.getChunk(c.getX() >> 4, c.getZ() >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
        player.teleportTo(level, c.getX() + 0.5D, y, c.getZ() + 0.5D, player.getYRot(), player.getXRot());
        return true;
    }
}
