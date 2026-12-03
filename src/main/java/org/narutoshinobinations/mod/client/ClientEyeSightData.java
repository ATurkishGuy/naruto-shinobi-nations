package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/**
 * What this client's own dojutsu currently sees. Only the eye user receives it, so only they see the glow.
 * Loaded entities glow through {@code MinecraftGlowMixin}; entities beyond this client's tracking range
 * get a see-through outline box at their last server-reported position.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientEyeSightData {
    /** The server refreshes every second; a missed refresh fades the sight out instead of sticking. */
    private static final long LIFETIME_MS = 1600;
    private static IntOpenHashSet glowing = new IntOpenHashSet();
    private static int[] ids = new int[0];
    private static float[] boxes = new float[0];
    private static int color = 0xFFFFFF;
    private static long expiresAt;

    private ClientEyeSightData() {}

    public static void accept(int newColor, int[] newIds, float[] newBoxes) {
        IntOpenHashSet set = new IntOpenHashSet(newIds);
        glowing = set;
        ids = newIds;
        boxes = newBoxes;
        color = newColor;
        expiresAt = newIds.length == 0 ? 0 : System.currentTimeMillis() + LIFETIME_MS;
    }

    public static boolean glows(Entity entity) {
        return System.currentTimeMillis() < expiresAt && glowing.contains(entity.getId());
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || System.currentTimeMillis() >= expiresAt) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        Vec3 camera = event.getCamera().getPosition();
        Matrix4f pose = event.getPoseStack().last().pose();
        float r = (color >> 16 & 255) / 255F, g = (color >> 8 & 255) / 255F, b = (color & 255) / 255F;
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        boolean any = false;
        for (int i = 0; i < ids.length; i++) {
            if (minecraft.level.getEntity(ids[i]) != null) continue; // drawn by the vanilla glow outline
            if (!any) {
                buffer.begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
                any = true;
            }
            float x = (float) (boxes[i * 5] - camera.x), y = (float) (boxes[i * 5 + 1] - camera.y), z = (float) (boxes[i * 5 + 2] - camera.z);
            float hw = boxes[i * 5 + 3] / 2, h = boxes[i * 5 + 4];
            box(buffer, pose, x - hw, y, z - hw, x + hw, y + h, z + hw, r, g, b);
        }
        if (!any) return;
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        Tesselator.getInstance().end();
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
    }

    private static void box(BufferBuilder b, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float r, float g, float bl) {
        float[][] c = {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}, {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
        int[] edges = {0, 1, 1, 2, 2, 3, 3, 0, 4, 5, 5, 6, 6, 7, 7, 4, 0, 4, 1, 5, 2, 6, 3, 7};
        for (int e : edges) b.vertex(m, c[e][0], c[e][1], c[e][2]).color(r, g, bl, 0.9F).endVertex();
    }
}
