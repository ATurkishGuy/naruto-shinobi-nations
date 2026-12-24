package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public final class ScrollTooltipHelper {
    private ScrollTooltipHelper() {
    }

    public static void addNextUnlockCost(List<Component> tooltip, List<JutsuType> progression) {
        JutsuType next = nextLocked(progression);

        if (next == null) {
            tooltip.add(ModText.text("tooltip.next_unlock.complete")
                    .withStyle(ChatFormatting.GREEN));
            return;
        }

        addCostLine(tooltip, next.displayComponent(), PlayerJutsuUnlockData.unlockCost(next));
    }

    public static void addUchihaNextUnlockCost(List<Component> tooltip, List<JutsuType> progression) {
        JutsuType next = nextLocked(progression);
        if (next != null) {
            addCostLine(tooltip, next.displayComponent(), PlayerJutsuUnlockData.unlockCost(next));
            return;
        }

        if (!ClientShinobiData.hasKekkeiGenkai(KekkeiGenkai.MANGEKYOU_SHARINGAN)) {
            if (ClientShinobiData.eyeByLoss) {
                tooltip.add(ModText.text("tooltip.next_unlock.by_loss", ModText.kekkei(KekkeiGenkai.MANGEKYOU_SHARINGAN)).withStyle(ChatFormatting.RED));
                tooltip.add(ModText.text("tooltip.next_unlock.by_loss_how").withStyle(ChatFormatting.GRAY));
                return;
            }
            addCostLine(tooltip, ModText.kekkei(KekkeiGenkai.MANGEKYOU_SHARINGAN), PlayerJutsuUnlockData.MANGEKYOU_UNLOCK_COST);
            return;
        }

        if (!ClientShinobiData.hasKekkeiGenkai(KekkeiGenkai.RINNEGAN)) {
            addCostLine(tooltip, ModText.kekkei(KekkeiGenkai.RINNEGAN), PlayerJutsuUnlockData.RINNEGAN_EYE_UNLOCK_COST);
            return;
        }

        tooltip.add(ModText.text("tooltip.next_unlock.complete")
                .withStyle(ChatFormatting.GREEN));
    }

    private static JutsuType nextLocked(List<JutsuType> progression) {
        for (JutsuType jutsuType : progression) {
            if (!ClientShinobiData.hasUnlockedJutsu(jutsuType)) {
                return jutsuType;
            }
        }

        return null;
    }

    public static void addCostLine(List<Component> tooltip, Component unlockName, int cost) {
        tooltip.add(ModText.text("tooltip.next_unlock.cost", unlockName, cost)
                .withStyle(ChatFormatting.YELLOW));
    }
}
