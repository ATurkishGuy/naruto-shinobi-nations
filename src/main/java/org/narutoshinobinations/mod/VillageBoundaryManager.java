package org.narutoshinobinations.mod;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** Uses saved territorial ownership for trespass and the fixed village identities for hostility. */
public final class VillageBoundaryManager {
    private static final long WARNING_COOLDOWN_TICKS = 20L * 60L;
    private static final int WARNING_DISTANCE = 10;
    /** Player persistent flag an add-on sets (the story): a guest walks into any village without being attacked as a trespasser. */
    public static final String GUEST = "NsnVillageGuest";

    private VillageBoundaryManager() { }

    public static void tick(ServerPlayer player) {
        if (player.tickCount % 10 != 0) return;
        if (!ShinobiDimensions.isShinobiWorld(player.serverLevel())
                || PlayerNinjaProgressData.village(player) != null || VillageUnion.leads(player)) {   // the Union's Kage walks every village
            PlayerNinjaProgressData.setTrespassVillage(player, null);
            PlayerNinjaProgressData.setSuppressedTrespassVillage(player, null);
            return;
        }

        BlockPos position = player.blockPosition();
        ShinobiVillage inside = villageAt(player.serverLevel(),position);
        ShinobiVillage suppressed = PlayerNinjaProgressData.suppressedTrespassVillage(player);
        if (suppressed != null && inside != suppressed) {
            PlayerNinjaProgressData.setSuppressedTrespassVillage(player, null);
            suppressed = null;
        }
        PlayerNinjaProgressData.setTrespassVillage(player, inside != null && inside != suppressed ? inside : null);

        if (inside != null || player.getPersistentData().getBoolean(GUEST)) return;   // no threats to a guest
        long now = player.serverLevel().getGameTime();
        ShinobiVillage former = PlayerNinjaProgressData.formerVillage(player);
        for (ShinobiVillage village : ShinobiVillage.values()) {
            if (village == former) continue;
            ShinobiMapZones.Zone zone = zone(village);
            if (zone == null || VillageLandData.get(player.serverLevel()).distanceTo(village.key(),position) > WARNING_DISTANCE) continue;
            long previous = PlayerNinjaProgressData.borderWarningTime(player, village);
            if (previous != Long.MIN_VALUE && now - previous < WARNING_COOLDOWN_TICKS) continue;
            PlayerNinjaProgressData.setBorderWarningTime(player, village, now);
            player.sendSystemMessage(ModText.text("message.affiliation.border_warning",
                    ModText.text("message.affiliation.guard_name." + village.key()))
                    .withStyle(ChatFormatting.YELLOW));
        }
    }

    public static void suppressCurrentTrespassAfterDeath(ServerPlayer player) {
        ShinobiVillage trespass = PlayerNinjaProgressData.trespassVillage(player);
        if (trespass != null) {
            PlayerNinjaProgressData.setSuppressedTrespassVillage(player, trespass);
            PlayerNinjaProgressData.setTrespassVillage(player, null);
        }
    }

    public static boolean shouldVillageNpcAttack(ServerPlayer player, ShinobiVillage npcVillage) {
        if (npcVillage == null || VillageUnion.leads(player)) return false;
        ShinobiVillage former = PlayerNinjaProgressData.formerVillage(player);
        if (former == npcVillage && PlayerNinjaProgressData.village(player) != npcVillage) return true;
        return PlayerNinjaProgressData.village(player) == null && !player.getPersistentData().getBoolean(GUEST)
                && PlayerNinjaProgressData.trespassVillage(player) == npcVillage;
    }

    public static boolean isFormerVillageEnemy(ServerPlayer player, ShinobiVillage village) {
        return village != null && PlayerNinjaProgressData.formerVillage(player) == village
                && PlayerNinjaProgressData.village(player) != village;
    }

    public static ShinobiVillage villageAt(net.minecraft.server.level.ServerLevel level, BlockPos position) {
        String owner=VillageLandData.get(level).ownerAt(position);
        if(owner!=null) return ShinobiVillage.fromKey(owner);
        ShinobiMapZones.Zone zone = ShinobiMapZones.at(position);
        if (zone == null) return null;
        return switch (zone) {
            case KONOHA -> ShinobiVillage.LEAF;
            case SUNAGAKURE -> ShinobiVillage.SAND;
            case KIRIGAKURE -> ShinobiVillage.MIST;
            case KUMOGAKURE -> ShinobiVillage.CLOUD;
            case IWAGAKURE -> ShinobiVillage.STONE;
            default -> null;
        };
    }

    private static ShinobiMapZones.Zone zone(ShinobiVillage village) {
        return switch (village) {
            case LEAF -> ShinobiMapZones.Zone.KONOHA;
            case SAND -> ShinobiMapZones.Zone.SUNAGAKURE;
            case MIST -> ShinobiMapZones.Zone.KIRIGAKURE;
            case CLOUD -> ShinobiMapZones.Zone.KUMOGAKURE;
            case STONE -> ShinobiMapZones.Zone.IWAGAKURE;
        };
    }

    private static int outsideDistance(BlockPos position, ShinobiMapZones.Zone zone) {
        int dx = position.getX() < zone.minX() ? zone.minX() - position.getX()
                : position.getX() > zone.maxX() ? position.getX() - zone.maxX() : 0;
        int dz = position.getZ() < zone.minZ() ? zone.minZ() - position.getZ()
                : position.getZ() > zone.maxZ() ? position.getZ() - zone.maxZ() : 0;
        return Math.max(dx, dz);
    }
}
