package org.narutoshinobinations.mod;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class SkillRequirements {
    public static boolean has(ServerPlayer player, SkillType skillType, int requiredPoints) {
        return PlayerSkillData.hasRequirement(player, skillType, requiredPoints);
    }

    public static boolean require(ServerPlayer player, SkillType skillType, int requiredPoints) {
        if (has(player, skillType, requiredPoints)) {
            return true;
        }

        player.displayClientMessage(ModText.text(
                "message.skill_required", skillType.displayComponent(), requiredPoints, PlayerSkillData.get(player, skillType)
        ), true);
        return false;
    }
}
