package org.narutoshinobinations.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/**
 * One row of ten hearts however much health there is: the row being used up, with "rows in all x / rows left x"
 * beside it. Absorption gets its own golden row above. Poison, wither, freezing and hardcore show as in vanilla.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CompactHealthHudOverlay {
    private static final ResourceLocation GUI_ICONS = ResourceLocation.fromNamespaceAndPath(
            "minecraft", "textures/gui/icons.png");
    private static final int HEART_COUNT = 10;
    private static final int HEART_SIZE = 9;
    private static final int HEART_SPACING = 8;
    /** Columns in icons.png: the empty container, then each kind's full heart (its half heart is one column on). */
    private static final int CONTAINER_U = 16, NORMAL_U = 52, POISON_U = 88, WITHER_U = 124, ABSORB_U = 160, FROZEN_U = 178;

    private CompactHealthHudOverlay() {
    }

    @SubscribeEvent
    public static void onRenderHealth(RenderGuiOverlayEvent.Pre event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.PLAYER_HEALTH.id())) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui || minecraft.gameMode == null
                || !minecraft.gameMode.canHurtPlayer()) {
            return;
        }

        event.setCanceled(true);
        GuiGraphics graphics = event.getGuiGraphics();
        float maxHealth = Math.max(1.0F, player.getMaxHealth());
        float health = Mth.clamp(player.getHealth(), 0.0F, maxHealth);
        int totalMaxHearts = Mth.ceil(maxHealth / 2.0F);
        int maximumRows = Math.max(1, Mth.ceil(totalMaxHearts / (float) HEART_COUNT));
        int currentRows = health <= 0.0F ? 0 : Mth.ceil(health / (HEART_COUNT * 2.0F));
        int completedRowHealth = Math.max(0, currentRows - 1) * HEART_COUNT * 2;
        int visibleHalfHearts = Mth.ceil(health - completedRowHealth);
        // the last row holds only what is left of the maximum (below 20 health, fewer than ten hearts)
        int containers = Math.max(currentRows, 1) >= maximumRows ? totalMaxHearts - (maximumRows - 1) * HEART_COUNT : HEART_COUNT;

        int x = event.getWindow().getGuiScaledWidth() / 2 - 91;
        int y = event.getWindow().getGuiScaledHeight() - 39;
        int v = player.level().getLevelData().isHardcore() ? 45 : 0;
        int fullU = player.hasEffect(MobEffects.POISON) ? POISON_U
                : player.hasEffect(MobEffects.WITHER) ? WITHER_U
                : player.isFullyFrozen() ? FROZEN_U : NORMAL_U;
        String multiplier = maximumRows + "x / " + currentRows + "x";
        graphics.drawString(minecraft.font, multiplier, x - minecraft.font.width(multiplier) - 5, y + 1, 0xFFFFFF, true);
        drawRow(graphics, x, y, containers, visibleHalfHearts, fullU, v);
        int used = 10;

        float absorption = player.getAbsorptionAmount();
        if (absorption > 0.0F) {
            int halves = Mth.ceil(absorption);
            int shown = Math.min(halves, HEART_COUNT * 2);
            int ay = y - 10;
            drawRow(graphics, x, ay, Mth.ceil(shown / 2.0F), shown, fullU == FROZEN_U ? FROZEN_U : ABSORB_U, v);
            if (halves > shown) {
                String more = "+" + Mth.ceil((halves - shown) / 2.0F);
                graphics.drawString(minecraft.font, more, x - minecraft.font.width(more) - 5, ay + 1, 0xFFDD55, true);
            }
            used += 10;
        }
        // tell the bars drawn after this one (armour) how much room the hearts took, as vanilla's does
        if (minecraft.gui instanceof ForgeGui gui) gui.leftHeight += used;
    }

    private static void drawRow(GuiGraphics graphics, int x, int y, int containers, int halfHearts, int fullU, int v) {
        for (int heart = 0; heart < containers; heart++) {
            int heartX = x + heart * HEART_SPACING;
            graphics.blit(GUI_ICONS, heartX, y, CONTAINER_U, v, HEART_SIZE, HEART_SIZE);
            int units = halfHearts - heart * 2;
            if (units >= 2) {
                graphics.blit(GUI_ICONS, heartX, y, fullU, v, HEART_SIZE, HEART_SIZE);
            } else if (units == 1) {
                graphics.blit(GUI_ICONS, heartX, y, fullU + HEART_SIZE, v, HEART_SIZE, HEART_SIZE);
            }
        }
    }
}
