package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.SusanooLook;

/** Dyes the one picture of a stage in its user's colours the first time it is seen: red = how bright, green = how much of the second colour. */
final class SusanooColours {
    private static final Map<String, ResourceLocation> DONE = new HashMap<>();

    private SusanooColours() {}

    static void clear() {
        DONE.values().forEach(Minecraft.getInstance().getTextureManager()::release);
        DONE.clear();
    }

    static ResourceLocation texture(int stage, String user) {
        return DONE.computeIfAbsent(stage + "_" + user, key -> {
            ResourceLocation plain = new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "textures/entity/avatars/susanoo_" + stage + ".png");
            try (var in = Minecraft.getInstance().getResourceManager().open(plain)) {
                NativeImage image = NativeImage.read(in);
                int[] ramp = SusanooLook.of(user).ramp();
                for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++) {
                    int abgr = image.getPixelRGBA(x, y);
                    if (abgr >>> 24 != 0) image.setPixelRGBA(x, y, dye(abgr, ramp));
                }
                ResourceLocation id = new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "susanoo/" + key);
                Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
                return id;
            } catch (java.io.IOException e) {
                throw new IllegalStateException("Missing Susanoo picture " + plain, e);
            }
        });
    }

    private static int dye(int abgr, int[] ramp) {
        float bright = (abgr & 255) / 255F * 4, second = Mth.clamp((abgr >> 8 & 255) * 1.25F / 255, 0, 1), shine = Mth.clamp((abgr & 255) / 165F, .82F, 1.12F);
        int i = Math.min(3, (int) bright), out = abgr & 0xFF000000;
        for (int shift = 0; shift < 24; shift += 8) {   // red, green, blue: from the ramp's high byte to the picture's low one
            int from = 16 - shift;
            float c = Mth.lerp(bright - i, ramp[i] >> from & 255, ramp[i + 1] >> from & 255);
            c = Mth.lerp(second, c, (ramp[5] >> from & 255) * shine);
            out |= Mth.clamp((int) c, 0, 255) << shift;
        }
        return out;
    }
}
