package org.narutoshinobinations.mod;

import java.util.EnumMap;
import java.util.Map;

public class ClientSkillData {
    private static final Map<SkillType, Integer> SKILLS = new EnumMap<>(SkillType.class);
    private static int availablePoints;
    private static int chakra = 100;
    private static int maxChakra = 100;

    static {
        for (SkillType skillType : SkillType.values()) {
            SKILLS.put(skillType, 0);
        }
    }

    public static void set(int newAvailablePoints, int newChakra, int newMaxChakra, Map<SkillType, Integer> skills) {
        availablePoints = newAvailablePoints;
        chakra = newChakra;
        maxChakra = newMaxChakra;

        for (SkillType skillType : SkillType.values()) {
            SKILLS.put(skillType, skills.getOrDefault(skillType, 0));
        }
    }

    public static void setChakra(int newChakra, int newMaxChakra) {
        chakra = newChakra;
        maxChakra = newMaxChakra;
    }

    public static int get(SkillType skillType) {
        return SKILLS.getOrDefault(skillType, 0);
    }

    public static int getAvailablePoints() {
        return availablePoints;
    }

    public static int getChakra() {
        return chakra;
    }

    public static int getMaxChakra() {
        return maxChakra;
    }
}
