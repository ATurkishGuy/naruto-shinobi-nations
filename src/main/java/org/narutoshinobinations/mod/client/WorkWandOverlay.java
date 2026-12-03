package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.ModItems;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/**
 * While the work wand is held: the marked box glows (gold), and after the first corner the box grows live to the
 * block under the crosshair (cyan). The chosen output chest is outlined too.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WorkWandOverlay {
    private static org.narutoshinobinations.mod.ClientboundWorkZonesPacket zones;
    private static long lastRequest;

    private WorkWandOverlay() {
    }

    public static void receive(org.narutoshinobinations.mod.ClientboundWorkZonesPacket packet) {
        zones = packet;
    }

    /** The village's untouchable areas in red, for the one holding a wand only. */
    private static void villageAreas(Minecraft minecraft, PoseStack pose, VertexConsumer lines) {
        long now = minecraft.level.getGameTime();
        if (now - lastRequest > 60 || now < lastRequest) {   // ask the server for the areas every three seconds
            lastRequest = now;
            org.narutoshinobinations.mod.ModNetworking.CHANNEL.sendToServer(new org.narutoshinobinations.mod.WorkZones.ActionPacket(
                    org.narutoshinobinations.mod.WorkZones.Action.REQUEST, 0, 0, "", java.util.List.of(), java.util.List.of()));
        }
        if (zones == null) return;
        double low = Math.floor(minecraft.player.getY()) - 2, high = low + 6;
        for (int[] area : zones.untouchable()) {
            LevelRenderer.renderLineBox(pose, lines, new AABB(area[0], low, area[1], area[2] + 1, high, area[3] + 1), 1.0F, 0.15F, 0.15F, 1.0F);
        }
    }

    /**
     * The work wand: every work zone of the village, in its job's colour: a work block's or a marked box as its box,
     * a zone of chunks as its outer edge round the player's height. Nearby ones only.
     */
    private static void workAreas(Minecraft minecraft, PoseStack pose, VertexConsumer lines) {
        villageAreas(minecraft, pose, lines);   // keeps the zones coming
        if (zones == null) return;
        double px = minecraft.player.getX(), pz = minecraft.player.getZ();
        double low = Math.floor(minecraft.player.getY()) - 2, high = low + 6;
        for (org.narutoshinobinations.mod.ClientboundWorkZonesPacket.View view : zones.zones()) {
            if (view.job().equals("repair") || !view.manage()) continue;
            int c = WorkforceScreen.jobColor(view.job());
            float r = (c >> 16 & 0xFF) / 255.0F, g = (c >> 8 & 0xFF) / 255.0F, b = (c & 0xFF) / 255.0F;
            int[] v = view.box();
            if (v.length == 6) {
                if (Math.abs((v[0] + v[3]) / 2.0 - px) > 192 || Math.abs((v[2] + v[5]) / 2.0 - pz) > 192) continue;
                LevelRenderer.renderLineBox(pose, lines, new AABB(v[0], v[1], v[2], v[3] + 1, v[4] + 1, v[5] + 1), r, g, b, 1.0F);
                continue;
            }
            java.util.Set<Long> chunks = new java.util.HashSet<>(view.chunks());
            for (long chunk : chunks) {
                int cx = net.minecraft.world.level.ChunkPos.getX(chunk), cz = net.minecraft.world.level.ChunkPos.getZ(chunk);
                if (Math.abs((cx << 4) - px) > 160 || Math.abs((cz << 4) - pz) > 160) continue;
                double x0 = cx << 4, z0 = cz << 4, x1 = x0 + 16, z1 = z0 + 16;
                if (!chunks.contains(net.minecraft.world.level.ChunkPos.asLong(cx - 1, cz))) LevelRenderer.renderLineBox(pose, lines, new AABB(x0, low, z0, x0, high, z1), r, g, b, 1.0F);
                if (!chunks.contains(net.minecraft.world.level.ChunkPos.asLong(cx + 1, cz))) LevelRenderer.renderLineBox(pose, lines, new AABB(x1, low, z0, x1, high, z1), r, g, b, 1.0F);
                if (!chunks.contains(net.minecraft.world.level.ChunkPos.asLong(cx, cz - 1))) LevelRenderer.renderLineBox(pose, lines, new AABB(x0, low, z0, x1, high, z0), r, g, b, 1.0F);
                if (!chunks.contains(net.minecraft.world.level.ChunkPos.asLong(cx, cz + 1))) LevelRenderer.renderLineBox(pose, lines, new AABB(x0, low, z1, x1, high, z1), r, g, b, 1.0F);
            }
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        ItemStack wand = minecraft.player.getMainHandItem().is(ModItems.WORK_WAND.get()) ? minecraft.player.getMainHandItem()
                : minecraft.player.getOffhandItem().is(ModItems.WORK_WAND.get()) ? minecraft.player.getOffhandItem() : ItemStack.EMPTY;
        boolean land = false;
        if (wand.isEmpty()) {
            // the untouchable wand: an x-z area, drawn as a frame around the player's height
            for (ItemStack held : new ItemStack[] {minecraft.player.getMainHandItem(), minecraft.player.getOffhandItem()}) {
                if (wand.isEmpty() && held.is(ModItems.UNTOUCHABLE_WAND.get())) wand = held;
            }
            land = !wand.isEmpty();
        }
        if (wand.isEmpty()) return;
        CompoundTag tag = wand.hasTag() ? wand.getTag() : new CompoundTag();
        AABB box = null;
        float r, g, b;
        if (land) {
            double low = Math.floor(minecraft.player.getY()) - 3, high = low + 9;
            r = 1.0F; g = 0.3F; b = 0.35F;
            if (tag.contains("Area") && tag.getIntArray("Area").length == 4) {
                int[] v = tag.getIntArray("Area");
                box = new AABB(v[0], low, v[1], v[2] + 1, high, v[3] + 1);
            } else if (tag.contains("CornerA")) {
                BlockPos a = BlockPos.of(tag.getLong("CornerA"));
                BlockPos end = a;
                if (minecraft.hitResult instanceof BlockHitResult blockHit && blockHit.getType() == HitResult.Type.BLOCK) end = blockHit.getBlockPos();
                box = new AABB(Math.min(a.getX(), end.getX()), low, Math.min(a.getZ(), end.getZ()),
                        Math.max(a.getX(), end.getX()) + 1, high, Math.max(a.getZ(), end.getZ()) + 1);
                r = 0.3F; g = 0.9F; b = 1.0F;
            } else {
                r = g = b = 0;
            }
        } else if (tag.contains("Box")) {
            int[] v = tag.getIntArray("Box");
            if (v.length != 6) return;
            box = new AABB(v[0], v[1], v[2], v[3] + 1, v[4] + 1, v[5] + 1);
            r = 1.0F; g = 0.8F; b = 0.2F;
        } else if (tag.contains("CornerA")) {
            BlockPos a = BlockPos.of(tag.getLong("CornerA"));
            BlockPos end = a;
            HitResult hit = minecraft.hitResult;
            if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) end = blockHit.getBlockPos();
            box = new AABB(Math.min(a.getX(), end.getX()), Math.min(a.getY(), end.getY()), Math.min(a.getZ(), end.getZ()),
                    Math.max(a.getX(), end.getX()) + 1, Math.max(a.getY(), end.getY()) + 1, Math.max(a.getZ(), end.getZ()) + 1);
            r = 0.3F; g = 0.9F; b = 1.0F;
        } else {
            r = g = b = 0;
        }
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        if (land) villageAreas(minecraft, pose, lines);
        else workAreas(minecraft, pose, lines);
        if (box != null) {
            // a soft pulse so it reads as "selected"
            float pulse = 0.65F + 0.35F * (float) Math.sin(System.currentTimeMillis() / 180.0D);
            LevelRenderer.renderLineBox(pose, lines, box.inflate(0.002D), r, g, b, pulse);
        }
        if (tag.contains("Chest")) {
            BlockPos chest = BlockPos.of(tag.getLong("Chest"));
            LevelRenderer.renderLineBox(pose, lines, new AABB(chest).inflate(0.01D), 0.4F, 1.0F, 0.4F, 1.0F);
        }
        pose.popPose();
        buffers.endBatch(RenderType.lines());
    }
}
