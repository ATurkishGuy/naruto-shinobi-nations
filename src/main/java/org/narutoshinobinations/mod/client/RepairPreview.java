package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.MapColor;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.RepairView;

/**
 * A repair save seen from above on the repair maps (N's and the big one): one picture per piece of the save, its map
 * colours, the columns that differ from the world now tinted red. Shown until turned off or another save is chosen.
 */
public final class RepairPreview {
    private record Picture(int minX, int minZ, int w, int d, ResourceLocation texture) { }

    private static final List<Picture> PICTURES = new ArrayList<>();
    private static int slot;
    private static int differences;

    private RepairPreview() {
    }

    /** The save shown (1-3), or 0. */
    public static int slot() {
        return slot;
    }

    public static int differences() {
        return differences;
    }

    /** Shows a save (asking the server for its pictures), or, asked again for the same one, stops showing it. */
    public static void toggle(int which) {
        boolean again = which == slot;
        clear();
        if (again) return;
        slot = which;
        ModNetworking.CHANNEL.sendToServer(new RepairView.Ask(which));
    }

    public static void clear() {
        for (Picture picture : PICTURES) Minecraft.getInstance().getTextureManager().release(picture.texture);
        PICTURES.clear();
        slot = 0;
        differences = 0;
    }

    public static void receive(RepairView.Piece piece) {
        if (piece.slot() != slot || piece.colors().length != piece.w() * piece.d()) return;
        NativeImage image = new NativeImage(piece.w(), piece.d(), true);
        for (int z = 0; z < piece.d(); z++) {
            for (int x = 0; x < piece.w(); x++) {
                int i = z * piece.w() + x, id = piece.colors()[i] & 0xFF;
                int abgr = id == 0 ? 0 : MapColor.getColorFromPackedId(id);
                if (id != 0 && piece.diff()[i] != 0) {   // half way to red (ABGR)
                    abgr = 0xFF000000 | (((abgr >> 16 & 0xFF) / 3) << 16) | (((abgr >> 8 & 0xFF) / 3) << 8) | ((abgr & 0xFF) + 255 * 2) / 3;
                    differences++;
                }
                image.setPixelRGBA(x, z, abgr);
            }
        }
        ResourceLocation texture = new ResourceLocation(NarutoShinobiNationsMod.MOD_ID,
                "repair_preview/" + piece.slot() + "_" + piece.minX() + "_" + piece.minZ());
        Minecraft.getInstance().getTextureManager().register(texture, new DynamicTexture(image));
        PICTURES.add(new Picture(piece.minX(), piece.minZ(), piece.w(), piece.d(), texture));
    }

    /** Draws the pictures on a map, given how world x and z become screen x and y. */
    public static void draw(GuiGraphics g, IntUnaryOperator sx, IntUnaryOperator sz) {
        for (Picture p : PICTURES) {
            int x1 = sx.applyAsInt(p.minX), x2 = sx.applyAsInt(p.minX + p.w), y1 = sz.applyAsInt(p.minZ), y2 = sz.applyAsInt(p.minZ + p.d);
            if (x2 <= x1 || y2 <= y1) continue;
            g.blit(p.texture, x1, y1, x2 - x1, y2 - y1, 0.0F, 0.0F, p.w, p.d, p.w, p.d);
        }
    }
}
