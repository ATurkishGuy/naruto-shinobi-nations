package org.narutoshinobinations.mod;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;

/**
 * Fixed gameplay regions measured from the bundled Shinobi World map.
 * The bounds come from the original map's placed CustomNPC characters.
 */
public final class ShinobiMapZones {
    private static final List<Zone> LOOKUP_ORDER = List.of(
            Zone.KONOHA,
            Zone.SUNAGAKURE,
            Zone.AMEGAKURE,
            Zone.KIRIGAKURE,
            Zone.KUMOGAKURE,
            Zone.IWAGAKURE,
            Zone.SOUND_HIDEOUT,
            Zone.AKATSUKI_HIDEOUT,
            Zone.SEVEN_SWORDSMEN_HIDEOUT
    );

    private ShinobiMapZones() {
    }

    @Nullable
    public static Zone at(BlockPos position) {
        for (Zone zone : LOOKUP_ORDER) {
            if (zone.contains(position)) {
                return zone;
            }
        }
        return null;
    }

    public static boolean isMajorVillage(BlockPos position) {
        Zone zone = at(position);
        return zone != null && zone.majorVillage();
    }

    public static boolean isWilderness(BlockPos position) {
        return at(position) == null;
    }

    public static boolean isWithinMajorVillageBuffer(BlockPos position, int buffer) {
        int safeBuffer = Math.max(0, buffer);
        for (Zone zone : LOOKUP_ORDER) {
            if (!zone.majorVillage()) continue;
            if (position.getX() >= zone.minX() - safeBuffer
                    && position.getX() <= zone.maxX() + safeBuffer
                    && position.getZ() >= zone.minZ() - safeBuffer
                    && position.getZ() <= zone.maxZ() + safeBuffer) {
                return true;
            }
        }
        return false;
    }

    public static boolean allows(NarutoNpcVariant variant, BlockPos position) {
        Zone current = at(position);
        if (variant == NarutoNpcVariant.MISSION_BROKER) {
            return current != null && current.majorVillage();
        }
        if (variant.faction() == NarutoNpcVariant.Faction.ROGUE) {
            return current == null && insidePlayableMap(position);
        }
        if (variant == NarutoNpcVariant.PAIN || variant == NarutoNpcVariant.KONAN) {
            return current == Zone.AMEGAKURE;
        }
        Zone required = forFaction(variant.faction());
        return required != null && current == required;
    }

    public static boolean insidePlayableMap(BlockPos position) {
        return position.getX() >= -1536 && position.getX() <= 2559
                && position.getZ() >= -3072 && position.getZ() <= -1;
    }

    @Nullable
    public static Zone forFaction(NarutoNpcVariant.Faction faction) {
        return switch (faction) {
            case LEAF -> Zone.KONOHA;
            case SAND -> Zone.SUNAGAKURE;
            case MIST -> Zone.KIRIGAKURE;
            case CLOUD -> Zone.KUMOGAKURE;
            case STONE -> Zone.IWAGAKURE;
            case SOUND -> Zone.SOUND_HIDEOUT;
            case AKATSUKI -> Zone.AKATSUKI_HIDEOUT;
            case SEVEN_SWORDSMEN -> Zone.SEVEN_SWORDSMEN_HIDEOUT;
            case ROGUE, BROKER -> null;
        };
    }

    public enum Zone {
        // Small hideouts are checked first because they sit close to larger village areas.
        KONOHA("Konohagakure", 225, 725, -1435, -1025, 475, -1230, true),
        SUNAGAKURE("Sunagakure", -1240, -715, -670, -180, -978, -425, true),
        AMEGAKURE("Amegakure", -345, -210, -1275, -1088, -278, -1182, true),
        KIRIGAKURE("Kirigakure", 2035, 2240, -863, -650, 2138, -757, true),
        KUMOGAKURE("Kumogakure", 1870, 2205, -2735, -2357, 2038, -2546, true),
        IWAGAKURE("Iwagakure", -450, -68, -1930, -1472, -259, -1701, true),
        SOUND_HIDEOUT("Sound Hideout", -90, 125, -1435, -1276, 18, -1355, false),
        AKATSUKI_HIDEOUT("Akatsuki Hideout", -700, -346, -1275, -900, -523, -1088, false),
        SEVEN_SWORDSMEN_HIDEOUT("Seven Swordsmen Hideout", 1700, 1910, -950, -750, 1805, -850, false);

        private final String displayName;
        private final int minX;
        private final int maxX;
        private final int minZ;
        private final int maxZ;
        private final int centerX;
        private final int centerZ;
        private final boolean majorVillage;

        Zone(String displayName, int minX, int maxX, int minZ, int maxZ,
             int centerX, int centerZ, boolean majorVillage) {
            this.displayName = displayName;
            this.minX = minX;
            this.maxX = maxX;
            this.minZ = minZ;
            this.maxZ = maxZ;
            this.centerX = centerX;
            this.centerZ = centerZ;
            this.majorVillage = majorVillage;
        }

        public boolean contains(BlockPos position) {
            return position.getX() >= minX && position.getX() <= maxX
                    && position.getZ() >= minZ && position.getZ() <= maxZ;
        }

        public BlockPos horizontalCenter() {
            return new BlockPos(centerX, 0, centerZ);
        }

        public String displayName() {
            return displayName;
        }

        public boolean majorVillage() {
            return majorVillage;
        }

        public int minX() { return minX; }
        public int maxX() { return maxX; }
        public int minZ() { return minZ; }
        public int maxZ() { return maxZ; }
    }
}
