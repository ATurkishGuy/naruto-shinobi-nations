package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** A common identity for the five established villages and player-founded villages. */
public record DiplomacyVillageRef(String key, String name, ShinobiVillage standardVillage,
                                  UUID customGroupId, UUID owner) {
    private static final String CUSTOM_PREFIX = "custom:";

    public static DiplomacyVillageRef forPlayer(ServerPlayer player) {
        ShinobiVillage standard = PlayerNinjaProgressData.village(player);
        if (standard != null) return established(standard);
        UUID groupId = PlayerNinjaProgressData.customGroup(player);
        AffiliationWorldData.Group group = AffiliationWorldData.get(player.serverLevel()).group(groupId);
        return group != null && group.kind() == AffiliationWorldData.GroupKind.VILLAGE
                ? custom(group) : null;
    }

    public static DiplomacyVillageRef resolve(ServerLevel level, String key) {
        ShinobiVillage standard = ShinobiVillage.fromKey(key);
        if (standard != null) return established(standard);
        if (key == null || !key.startsWith(CUSTOM_PREFIX)) return null;
        try {
            AffiliationWorldData.Group group = AffiliationWorldData.get(level)
                    .group(UUID.fromString(key.substring(CUSTOM_PREFIX.length())));
            return group != null && group.kind() == AffiliationWorldData.GroupKind.VILLAGE
                    ? custom(group) : null;
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public static List<DiplomacyVillageRef> targets(ServerLevel level, DiplomacyVillageRef own) {
        List<DiplomacyVillageRef> result = new ArrayList<>();
        // Player-founded villages are placed first so they are visible without having to
        // scroll past all five established villages. Include the viewer's own village as
        // a read-only row; it is useful context and makes every founded village visible.
        for (AffiliationWorldData.Group group : AffiliationWorldData.get(level).groups()) {
            if (group.kind() != AffiliationWorldData.GroupKind.VILLAGE) continue;
            result.add(custom(group));
        }
        for (ShinobiVillage village : ShinobiVillage.values()) {
            result.add(established(village));
        }
        return result;
    }

    public boolean isActiveKage(ServerPlayer player) {
        if (standardVillage != null) {
            return VillageGovernanceData.get(player.serverLevel()).isActiveKage(player)
                    && PlayerNinjaProgressData.village(player) == standardVillage;
        }
        AffiliationWorldData.Group group = AffiliationWorldData.get(player.serverLevel()).group(customGroupId);
        return group != null && group.kind() == AffiliationWorldData.GroupKind.VILLAGE
                && group.isOwner(player.getUUID());
    }

    public UUID activePlayerKage(ServerLevel level) {
        return standardVillage != null
                ? VillageGovernanceData.get(level).activePlayerKage(standardVillage)
                : owner;
    }

    public Component displayComponent() {
        return standardVillage != null ? standardVillage.displayComponent() : Component.literal(name);
    }

    public boolean isEstablished() {
        return standardVillage != null;
    }

    public static String customKey(UUID id) {
        return CUSTOM_PREFIX + id;
    }

    private static DiplomacyVillageRef established(ShinobiVillage village) {
        return new DiplomacyVillageRef(village.key(), village.displayComponent().getString(), village, null, null);
    }

    private static DiplomacyVillageRef custom(AffiliationWorldData.Group group) {
        return new DiplomacyVillageRef(customKey(group.id()), group.name(), null, group.id(), group.owner());
    }
}
