package org.narutoshinobinations.mod.client;

import org.narutoshinobinations.mod.ClientSkillData;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.ModText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ChakraHudOverlay {
    /** The snake sage's sensor: the screen edge facing a felt jutsu glows chalk-white for 0.7 s (an overlay, not particles). */
    private static void senseFlash(Minecraft minecraft, GuiGraphics graphics) {
        long now = System.currentTimeMillis();
        int w = minecraft.getWindow().getGuiScaledWidth(), h = minecraft.getWindow().getGuiScaledHeight(), d = 48;
        for (long[] ping : org.narutoshinobinations.mod.Senjutsu.PINGS.values()) {
            long age = now - ping[0];
            if (age >= 700) continue;
            int alpha = (int) (170 * (1 - age / 700F));
            int solid = alpha << 24 | 0xE8E2D2, clear = 0x00E8E2D2;
            double dx = Double.longBitsToDouble(ping[1]) - minecraft.player.getX(), dz = Double.longBitsToDouble(ping[2]) - minecraft.player.getZ();
            // angle of the caster relative to where the player looks: 0 ahead, 90 right, 180 behind, 270 left
            double angle = Math.floorMod((long) (Math.toDegrees(Math.atan2(-dx, dz)) - minecraft.player.getYRot()), 360L);
            if (angle < 45 || angle >= 315) graphics.fillGradient(0, 0, w, d, solid, clear);            // ahead: top edge
            else if (angle < 135) side(graphics, w - 1, -1, h, d, alpha);                               // right edge
            else if (angle < 225) graphics.fillGradient(0, h - d, w, h, clear, solid);                   // behind: bottom edge
            else side(graphics, 0, 1, h, d, alpha);                                                     // left edge
        }
    }

    /** Katsuyu's Thousand Pieces: the caster sees every host and their pieces, a host sees their own count. */
    private static void katsuyuPanel(Minecraft minecraft, GuiGraphics graphics) {
        org.narutoshinobinations.mod.SlugPath.Panel panel = org.narutoshinobinations.mod.SlugPath.CLIENT;
        if (panel.names().isEmpty()) return;
        int x = minecraft.getWindow().getGuiScaledWidth() - 150, y = minecraft.getWindow().getGuiScaledHeight() - 60 - panel.names().size() * 10;   // right side: the chat owns the left
        if (panel.caster()) {
            graphics.drawString(minecraft.font, ModText.text(panel.allies() ? "hud.katsuyu.allies" : "hud.katsuyu.self"), x, y, 0x5FC8D8, true);
            for (int i = 0; i < panel.names().size(); i++) {
                graphics.drawString(minecraft.font, panel.names().get(i) + ": " + panel.counts().get(i), x + 6, y + 10 + i * 10, 0xBFF0F4, true);
            }
        } else {
            graphics.drawString(minecraft.font, ModText.text("hud.katsuyu.host", panel.names().get(0), panel.counts().get(0)), x, y + panel.names().size() * 10, 0x5FC8D8, true);
        }
    }

    /** A side band fading inward (fillGradient only fades top to bottom), in 2-pixel steps. */
    private static void side(GuiGraphics graphics, int edge, int inward, int h, int d, int alpha) {
        for (int i = 0; i < d; i += 2) {
            int x = edge + inward * i;
            graphics.fill(Math.min(x, x + inward * 2), 0, Math.max(x, x + inward * 2), h, (alpha * (d - i) / d) << 24 | 0xE8E2D2);
        }
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.player == null || minecraft.options.hideGui) {
            return;
        }

        int chakra = ClientSkillData.getChakra();
        int maxChakra = Math.max(1, ClientSkillData.getMaxChakra());
        int x = 8;
        int y = minecraft.getWindow().getGuiScaledHeight() - 34;
        org.narutoshinobinations.mod.Senjutsu.Sync sage = org.narutoshinobinations.mod.Senjutsu.CLIENT;
        // One bar: chakra on the left, senjutsu chakra on the right. Senjutsu can hold a share of the chakra
        // (25%, 50%, 100% by stage), so its part of the bar grows with the stage.
        float share = org.narutoshinobinations.mod.Senjutsu.SAGE_SHARE[Math.max(0, Math.min(3, sage.stage()))];
        int totalWidth = share > 0 ? 140 : 92;
        int barWidth = Math.round(totalWidth / (1 + share)), sageWidth = totalWidth - barWidth;
        int filledWidth = Math.round(barWidth * (Math.min(chakra, maxChakra) / (float) maxChakra));
        // Absorbed chakra past the maximum spills out of the bar in a brighter colour (up to one extra bar).
        int overflowWidth = Math.round(barWidth * (Math.min(maxChakra, Math.max(0, chakra - maxChakra)) / (float) maxChakra));
        GuiGraphics graphics = event.getGuiGraphics();
        senseFlash(minecraft, graphics);
        katsuyuPanel(minecraft, graphics);
        KarmaLayer.hud(minecraft, graphics, x, y - 17);

        graphics.drawString(minecraft.font, ModText.text("hud.chakra", chakra, maxChakra), x, y, 0x55CCFF, true);
        graphics.fill(x, y + 11, x + barWidth, y + 15, 0xFF15304F);
        graphics.fill(x, y + 11, x + filledWidth, y + 15, 0xFF31A9FF);
        if (share > 0) {
            int energy = sage.energy(), max = org.narutoshinobinations.mod.Senjutsu.MAX_ENERGY;
            // senjutsu chakra grows with the Senjutsu skill (same 5 a point as ninjutsu gives chakra), not with ninjutsu
            int sageMax = Math.round((100 + ClientSkillData.get(org.narutoshinobinations.mod.SkillType.SENJUTSU) * 5) * share), sageNow = Math.round(sageMax * energy / (float) max);
            int sx = x + barWidth;
            graphics.fill(sx, y + 11, sx + sageWidth, y + 15, 0xFF4A2A10);
            graphics.fill(sx, y + 11, sx + Math.round(sageWidth * energy / (float) max), y + 15,
                    sage.stone() ? 0xFF8A8A8A : sage.gathering() ? 0xFFFFD24A : 0xFFFF9A2E);
            graphics.fill(sx, y + 10, sx + 1, y + 16, 0xFFFFFFFF);   // where ninjutsu ends and senjutsu begins
            String label = sage.stone() ? "hud.senjutsu.stone" : sage.active() ? "hud.senjutsu.active"
                    : sage.gathering() ? "hud.senjutsu.gathering" : "hud.senjutsu.idle";
            int labelX = x + minecraft.font.width(ModText.text("hud.chakra", chakra, maxChakra)) + 8;
            graphics.drawString(minecraft.font, ModText.text(label, Math.round(sage.seconds() * energy / (float) max), energy * 100 / max,
                    sageNow, sageMax), labelX, y, sage.active() ? 0xFFB347 : 0xE0A060, true);
        }
        if (overflowWidth > 0) graphics.fill(x + totalWidth, y + 10, x + totalWidth + overflowWidth, y + 16, 0xFF7CF2C8);
    }
}
