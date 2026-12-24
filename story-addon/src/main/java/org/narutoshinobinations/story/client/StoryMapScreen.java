package org.narutoshinobinations.story.client;

import org.narutoshinobinations.mod.*;
import org.narutoshinobinations.mod.client.*;
import org.narutoshinobinations.story.*;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;


/**
 * Hana's map (HIKAYE_UNUTULAN_SHINOBI.md): the whole shinobi world on old paper, with ink marks for where the story
 * waits now (the cave, the crossroads, the chosen village, the Kage not yet met, the memory fragments) and the player
 * as a red arrowhead. The wheel zooms, a drag pans; nothing on it takes the player anywhere, they walk.
 */
public final class StoryMapScreen extends Screen {
    private static final ResourceLocation MAP = ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "textures/gui/shinobi_world_map.png");
    /** The overview texture's world (the same as the squad and workforce maps): 4 blocks a pixel. */
    private static final int MIN_X = -1536, MAX_X = 2560, MIN_Z = -3072, MAX_Z = 0, TEX_W = 1024, TEX_H = 768;
    private final StoryManager.MapPacket data;
    private double zoom = 1.0D, centerX, centerZ;
    private int tick;

    public StoryMapScreen(StoryManager.MapPacket data) {
        super(ModText.text("story.map.title"));
        this.data = data;
        centerX = data.here() ? data.x() : (MIN_X + MAX_X) / 2.0D;
        centerZ = data.here() ? data.z() : (MIN_Z + MAX_Z) / 2.0D;
        zoom = data.here() ? 1.6D : 1.0D;
    }

    private int[] box() {   // the paper: as large as the screen allows, the map's own 4:3
        int w = Math.min(width - 40, (height - 50) * 4 / 3), h = w * 3 / 4;
        return new int[]{(width - w) / 2, (height - h) / 2 + 6, w, h};
    }

    private double scale() {
        return box()[2] / (double) (MAX_X - MIN_X) * zoom;
    }

    private int sx(double worldX) {
        int[] b = box();
        return (int) Math.round(b[0] + b[2] / 2.0D + (worldX - centerX) * scale());
    }

    private int sz(double worldZ) {
        int[] b = box();
        return (int) Math.round(b[1] + b[3] / 2.0D + (worldZ - centerZ) * scale());
    }

    @Override
    public void tick() {
        tick++;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        zoom = Mth.clamp(zoom * (delta > 0 ? 1.25D : 0.8D), 1.0D, 8.0D);
        clampCenter();
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        centerX -= dx / scale();
        centerZ -= dy / scale();
        clampCenter();
        return true;
    }

    private void clampCenter() {
        double halfW = box()[2] / 2.0D / scale(), halfH = box()[3] / 2.0D / scale();
        centerX = Mth.clamp(centerX, MIN_X + halfW, MAX_X - halfW);
        centerZ = Mth.clamp(centerZ, MIN_Z + halfH, MAX_Z - halfH);
    }

    @Override
    protected void init() {
        clampCenter();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int[] b = box();
        int x = b[0], y = b[1], w = b[2], h = b[3];
        // the paper's edge: dark, then a worn, burnt-looking rim
        g.fill(x - 10, y - 10, x + w + 10, y + h + 10, 0xFF3A2614);
        g.fill(x - 7, y - 7, x + w + 7, y + h + 7, 0xFFB89868);
        g.fill(x - 4, y - 4, x + w + 4, y + h + 4, 0xFF6B4A2A);
        g.enableScissor(x, y, x + w, y + h);
        g.blit(MAP, sx(MIN_X), sz(MIN_Z), sx(MAX_X) - sx(MIN_X), sz(MAX_Z) - sz(MIN_Z), 0.0F, 0.0F, TEX_W, TEX_H, TEX_W, TEX_H);
        g.fill(x, y, x + w, y + h, 0x98D2B486);   // sepia: old paper over the land
        for (int i = 0; i < 18; i++) {   // the paper darkens toward its edges
            int a = (int) (0x50 * (1 - i / 18.0F));
            int c = (a << 24) | 0x3A2210;
            g.fill(x + i, y, x + i + 1, y + h, c);
            g.fill(x + w - i - 1, y, x + w - i, y + h, c);
            g.fill(x, y + i, x + w, y + i + 1, c);
            g.fill(x, y + h - i - 1, x + w, y + h - i, c);
        }
        Component hover = null;
        for (String mark : data.marks()) {
            String[] p = mark.split("\\|");
            int mx = sx(Integer.parseInt(p[1])), mz = sz(Integer.parseInt(p[2]));
            mark(g, p[0], mx, mz);
            if (Math.abs(mouseX - mx) <= 6 && Math.abs(mouseY - mz) <= 6) hover = ModText.text("story.map." + p[0]);
        }
        if (data.here()) {   // the player: a red arrowhead, pointing the way they face
            int px = sx(data.x()), pz = sz(data.z());
            float yaw = minecraft != null && minecraft.player != null ? minecraft.player.getYRot() : 0.0F;
            g.pose().pushPose();
            g.pose().translate(px, pz, 0);
            g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(yaw + 180.0F));
            for (int i = 0; i < 6; i++) g.fill(-i / 2 - 1, -4 + i, i / 2 + 1, -3 + i, 0xFF000000);
            for (int i = 0; i < 5; i++) g.fill(-i / 2, -3 + i, i / 2 + 1, -2 + i, 0xFFD02020);
            g.pose().popPose();
            if (Math.abs(mouseX - px) <= 5 && Math.abs(mouseY - pz) <= 5) hover = ModText.text("story.map.you");
        }
        g.disableScissor();
        g.drawCenteredString(font, title, width / 2, y - 22, 0xFFF0DDB0);
        g.drawCenteredString(font, ModText.text("story.map.hint"), width / 2, y + h + 12, 0xFFB09A78);
        if (hover != null) g.renderTooltip(font, hover, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);
    }

    static int markColor(String kind) {
        return switch (kind) {
            case "cave", "cross" -> 0xFF2A1A0E;
            case "heart" -> 0xFFD0306A;
            case "done" -> 0x902A1A0E;
            default -> 0xFFB01818;
        };
    }

    /** Ink marks: a ringed dot for the cave, a cross-post for the crossroads, a circle for the village, a red "?" for a Kage, a beating red X for a fragment, a faded crossed ring for one found. */
    private void mark(GuiGraphics g, String kind, int x, int y) {
        int color = markColor(kind);
        switch (kind) {
            case "cave" -> {
                ring(g, x, y, 4, color);
                g.fill(x - 1, y - 1, x + 2, y + 2, color);
            }
            case "cross" -> {
                g.fill(x - 4, y, x + 5, y + 1, color);
                g.fill(x, y - 4, x + 1, y + 5, color);
            }
            case "village" -> {
                ring(g, x, y, 6, color);
                ring(g, x, y, 5, color);
            }
            case "kage" -> g.drawString(font, "?", x - 2, y - 4, color, false);
            case "heart" -> g.drawString(font, "♥", x - 3, y - 4, color, false);   // the one the journal is following
            case "frag", "goal" -> {
                int r = 3 + (tick / 6) % 2;   // it beats, faintly
                for (int i = -r; i <= r; i++) {
                    g.fill(x + i, y + i, x + i + 2, y + i + 1, color);
                    g.fill(x + i, y - i, x + i + 2, y - i + 1, color);
                }
            }
            case "done" -> {
                ring(g, x, y, 4, color);
                for (int i = -2; i <= 2; i++) g.fill(x + i, y + i, x + i + 1, y + i + 1, color);
            }
            default -> {
            }
        }
    }

    private static void ring(GuiGraphics g, int x, int y, int r, int color) {
        for (int a = 0; a < 32; a++) {
            double t = Math.PI * 2 * a / 32;
            int px = x + (int) Math.round(Math.cos(t) * r), py = y + (int) Math.round(Math.sin(t) * r);
            g.fill(px, py, px + 1, py + 1, color);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
