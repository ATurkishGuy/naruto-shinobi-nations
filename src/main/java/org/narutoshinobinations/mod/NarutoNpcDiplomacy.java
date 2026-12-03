package org.narutoshinobinations.mod;

import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;

public final class NarutoNpcDiplomacy {
    private static final EnumSet<NarutoNpcVariant.Alliance> GREAT_VILLAGES = EnumSet.of(
            NarutoNpcVariant.Alliance.LEAF,
            NarutoNpcVariant.Alliance.SAND,
            NarutoNpcVariant.Alliance.MIST,
            NarutoNpcVariant.Alliance.CLOUD,
            NarutoNpcVariant.Alliance.STONE
    );

    private NarutoNpcDiplomacy() {
    }

    public static boolean areAllied(NarutoNpcVariant first, NarutoNpcVariant second) {
        NarutoNpcVariant.Alliance a = first.alliance();
        NarutoNpcVariant.Alliance b = second.alliance();
        if (a == b || BuiltInOrganization.shareRoster(first, second) || isZabuzaHakuPair(first, second)) return true;
        if (GREAT_VILLAGES.contains(a) && GREAT_VILLAGES.contains(b)) return true;
        return a == NarutoNpcVariant.Alliance.BROKER && GREAT_VILLAGES.contains(b)
                || b == NarutoNpcVariant.Alliance.BROKER && GREAT_VILLAGES.contains(a);
    }

    public static boolean areAllied(ServerLevel level, NarutoNpcVariant first, NarutoNpcVariant second) {
        ShinobiVillage firstVillage = VillageAffiliation.of(first);
        ShinobiVillage secondVillage = VillageAffiliation.of(second);
        if (firstVillage != null && secondVillage != null) {
            return firstVillage == secondVillage
                    || VillageDiplomacyData.get(level).relation(firstVillage, secondVillage) == VillageRelation.ALLIANCE;
        }
        return areAllied(first, second);
    }

    public static boolean shareResponseGroup(NarutoNpcVariant first, NarutoNpcVariant second) {
        return first.alliance() == second.alliance() || isZabuzaHakuPair(first, second);
    }

    private static boolean isZabuzaHakuPair(NarutoNpcVariant first, NarutoNpcVariant second) {
        return first == NarutoNpcVariant.ZABUZA && second == NarutoNpcVariant.HAKU
                || first == NarutoNpcVariant.HAKU && second == NarutoNpcVariant.ZABUZA;
    }

    private static boolean hostileOrganization(NarutoNpcVariant variant) {
        NarutoNpcVariant.Alliance alliance = variant.alliance();
        return alliance == NarutoNpcVariant.Alliance.AKATSUKI
                || alliance == NarutoNpcVariant.Alliance.SEVEN_SWORDSMEN
                || alliance == NarutoNpcVariant.Alliance.SOUND && BuiltInOrganization.SOUND.contains(variant);
    }

    public static boolean areNaturalEnemies(NarutoNpcVariant first, NarutoNpcVariant second) {
        if (areAllied(first, second) || first == NarutoNpcVariant.MISSION_BROKER
                || second == NarutoNpcVariant.MISSION_BROKER) return false;
        NarutoNpcVariant.Alliance a = first.alliance();
        NarutoNpcVariant.Alliance b = second.alliance();
        if (hostileOrganization(first) || hostileOrganization(second)) return true;
        if (a == NarutoNpcVariant.Alliance.MADARA || b == NarutoNpcVariant.Alliance.MADARA) return true;
        if (a == NarutoNpcVariant.Alliance.ROGUE || b == NarutoNpcVariant.Alliance.ROGUE) return true;
        return a == NarutoNpcVariant.Alliance.SOUND && GREAT_VILLAGES.contains(b)
                || b == NarutoNpcVariant.Alliance.SOUND && GREAT_VILLAGES.contains(a);
    }

    public static boolean areNaturalEnemies(ServerLevel level, NarutoNpcVariant first, NarutoNpcVariant second) {
        ShinobiVillage firstVillage = VillageAffiliation.of(first);
        ShinobiVillage secondVillage = VillageAffiliation.of(second);
        if (firstVillage != null && secondVillage != null) {
            return firstVillage != secondVillage
                    && VillageDiplomacyData.get(level).relation(firstVillage, secondVillage) == VillageRelation.WAR;
        }
        return areNaturalEnemies(first, second);
    }
}
