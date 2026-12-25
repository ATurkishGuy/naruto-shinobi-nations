package org.narutoshinobinations.mod;

import java.util.List;

public final class ClanSkillAffinity {
    private ClanSkillAffinity() {
    }

    public static int growthMultiplier(List<ShinobiClan> clans, SkillType skillType) {
        int multiplier = skillType == SkillType.SPEED || skillType == SkillType.JUMP ? 2 : 1;
        for (ShinobiClan clan : clans) {
            multiplier = Math.max(multiplier, growthMultiplier(clan, skillType));
        }
        return multiplier;
    }

    public static int growthMultiplier(ShinobiClan clan, SkillType skillType) {
        return switch (clan) {
            case HYUGA -> skillType == SkillType.DOJUTSU || skillType == SkillType.TAIJUTSU ? 2 : 1;
            case LEE -> skillType == SkillType.TAIJUTSU ? 3 : 1;
            case UCHIHA -> skillType == SkillType.DOJUTSU || skillType == SkillType.GENJUTSU ? 2 : 1;
            case SENJU -> skillType == SkillType.NINJUTSU || skillType == SkillType.MEDICAL_JUTSU ? 2 : 1;
            case UZUMAKI -> skillType == SkillType.NINJUTSU || skillType == SkillType.FUINJUTSU ? 2 : 1;
            case OUTSUSUKI -> skillType == SkillType.NINJUTSU ? 3 : 1;
            case KURAMA -> skillType == SkillType.GENJUTSU ? 3 : 1;
            case PALESTINE -> skillType == SkillType.NINJUTSU || skillType == SkillType.FUINJUTSU ? 2 : 1;
            case CHINA -> skillType == SkillType.NINJUTSU || skillType == SkillType.TAIJUTSU ? 2 : 1;
            case TURK -> skillType == SkillType.NINJUTSU || skillType == SkillType.MEDICAL_JUTSU ? 2 : 1;
            case ENGLISH -> skillType == SkillType.NINJUTSU || skillType == SkillType.FUINJUTSU ? 2 : 1;
            case GERMANY -> skillType == SkillType.NINJUTSU || skillType == SkillType.FUINJUTSU ? 2 : 1;
            case RUSSIA -> skillType == SkillType.NINJUTSU || skillType == SkillType.GENJUTSU ? 2 : 1;
            case SPAIN -> skillType == SkillType.NINJUTSU || skillType == SkillType.TAIJUTSU ? 2 : 1;
            case EGYPT -> skillType == SkillType.NINJUTSU || skillType == SkillType.GENJUTSU ? 2 : 1;
            case IRAN -> skillType == SkillType.NINJUTSU || skillType == SkillType.TAIJUTSU ? 2 : 1;
            case MEXICO -> skillType == SkillType.NINJUTSU || skillType == SkillType.TAIJUTSU ? 2 : 1;
            case GREECE -> skillType == SkillType.NINJUTSU || skillType == SkillType.TAIJUTSU ? 2 : 1;
            case KOREA -> skillType == SkillType.NINJUTSU || skillType == SkillType.GENJUTSU ? 2 : 1;
            case IRAQ -> skillType == SkillType.NINJUTSU || skillType == SkillType.TAIJUTSU ? 2 : 1;
            case FINLAND -> skillType == SkillType.NINJUTSU || skillType == SkillType.MEDICAL_JUTSU ? 2 : 1;
            case GHANA -> skillType == SkillType.NINJUTSU || skillType == SkillType.FUINJUTSU ? 2 : 1;
            case NARA -> skillType == SkillType.NINJUTSU || skillType == SkillType.FUINJUTSU ? 2 : 1;
            case ABURAME -> skillType == SkillType.NINJUTSU ? 2 : 1;
            case DEIDARA -> skillType == SkillType.NINJUTSU ? 2 : 1;
            case YAMANAKA -> skillType == SkillType.GENJUTSU ? 2 : 1;
            case SEWISH_PARODY -> skillType == SkillType.GENJUTSU || skillType == SkillType.FUINJUTSU ? 2 : 1;
            case NAMIKAZE -> 1;
        };
    }

    public static int maximum(List<ShinobiClan> clans, SkillType skillType) {
        if (skillType == SkillType.TAIJUTSU) {
            if (clans.isEmpty()) return 500;
            int maximum = 0;
            for (ShinobiClan clan : clans) {
                int clanMaximum = switch (clan) {
                    case LEE -> 1500;
                    case HYUGA, OUTSUSUKI -> 1000;
                    case PALESTINE -> 200;
                    default -> 500;
                };
                maximum = Math.max(maximum, clanMaximum);
            }
            return maximum;
        }
        if (skillType == SkillType.MEDICAL_JUTSU && clans.contains(ShinobiClan.PALESTINE)) {
            return 30000;
        }
        if (skillType == SkillType.MEDICAL_JUTSU && clans.contains(ShinobiClan.SENJU)) {
            return 18000;
        }
        if (skillType == SkillType.SPEED && clans.contains(ShinobiClan.NAMIKAZE)) {
            return 1000;
        }
        if (skillType == SkillType.JUMP && clans.contains(ShinobiClan.NAMIKAZE)) {
            return 500;
        }
        return skillType.maximum();
    }

    public static int pointCost(List<ShinobiClan> clans, SkillType skillType, int requestedPoints, int currentLevel) {
        int clampedRequest = Math.max(0, requestedPoints);
        int maximum = maximum(clans, skillType);

        if (clampedRequest == 0) {
            return 0;
        }

        if (maximum == Integer.MAX_VALUE) {
            return clampedRequest;
        }

        long remainingLevels = Math.max(0L, (long)maximum - currentLevel);
        int multiplier = growthMultiplier(clans, skillType);
        long pointsUntilMaximum = (remainingLevels + multiplier - 1L) / multiplier;
        return (int)Math.min(clampedRequest, pointsUntilMaximum);
    }

}
