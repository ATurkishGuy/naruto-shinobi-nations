package org.narutoshinobinations.mod.client;

import java.util.EnumMap;
import java.util.Map;
import org.narutoshinobinations.mod.ClientJutsuBarData;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.JutsuType;
import org.narutoshinobinations.mod.PlayerJutsuData;
import org.narutoshinobinations.mod.ShinobiAddonRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class JutsuBarHudOverlay {
    private static final Map<JutsuType, String> SHORT_NAMES = new EnumMap<>(JutsuType.class);
    private static Language cachedLanguage;

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.player == null || minecraft.options.hideGui) {
            return;
        }

        GuiGraphics graphics = event.getGuiGraphics();
        int slotWidth = 112;
        int slotHeight = 12;
        int x = minecraft.getWindow().getGuiScaledWidth() - slotWidth - 12;
        int unlockedSlotCount = ClientJutsuBarData.getUnlockedSlotCount();
        int y = minecraft.getWindow().getGuiScaledHeight() / 2 - (unlockedSlotCount * slotHeight) / 2;

        for (int i = 0; i < unlockedSlotCount; i++) {
            int slotY = y + i * slotHeight;
            boolean selected = i == ClientJutsuBarData.getSelectedSlot();
            JutsuType jutsuType = ClientJutsuBarData.getSlotJutsu(i);
            String slotKey = ClientJutsuBarData.getSlot(i);
            String label = jutsuType != null ? cachedShortName(jutsuType)
                    : PlayerJutsuData.GATE_RAISE_ACTION.equals(slotKey)
                    ? net.minecraft.network.chat.Component.translatable(
                            "item.naruto_shinobi_nations.eight_gates_increase").getString()
                    : PlayerJutsuData.GATE_LOWER_ACTION.equals(slotKey)
                    ? net.minecraft.network.chat.Component.translatable(
                            "item.naruto_shinobi_nations.eight_gates_decrease").getString()
                    : PlayerJutsuData.isBijuuStageAction(slotKey)
                    ? PlayerJutsuData.bijuuStageDisplayName(slotKey).getString()
                    : ShinobiAddonRegistry.isSlotAction(slotKey)
                    ? ShinobiAddonRegistry.slotDisplayName(slotKey).getString()
                    : "-";
            String renderedLabel = (i + 1) + ". " + label;
            renderedLabel = minecraft.font.plainSubstrByWidth(renderedLabel, slotWidth - 6);

            if (selected) {
                graphics.drawString(minecraft.font, ">", x - 10, slotY + 2, 0x55CCFF, true);
            }

            graphics.fill(x, slotY, x + slotWidth, slotY + 10, selected ? 0x8831A9FF : 0x55101014);
            graphics.drawString(minecraft.font, renderedLabel, x + 3, slotY + 1, selected ? 0xFFFFFF : 0xCCCCCC, false);
        }
    }

    private static String cachedShortName(JutsuType jutsuType) {
        Language language = Language.getInstance();

        if (cachedLanguage != language) {
            SHORT_NAMES.clear();
            cachedLanguage = language;
        }

        return SHORT_NAMES.computeIfAbsent(jutsuType, type -> {
            if (type == JutsuType.WOOD_TRUE_SEVERAL_THOUSAND_HANDS) {
                return "True 1000 Hands";
            }
            return shortJutsuName(type.displayComponent().getString());
        });
    }

    private static String shortJutsuName(String displayName) {
        int separator = displayName.indexOf(':');
        if (separator < 0) {
            separator = displayName.indexOf('：');
        }
        String shortName = separator >= 0 ? displayName.substring(separator + 1).trim() : displayName;
        int releaseSeparator = shortName.lastIndexOf(" - ");
        return releaseSeparator >= 0 ? shortName.substring(releaseSeparator + 3).trim() : shortName;
    }
}
