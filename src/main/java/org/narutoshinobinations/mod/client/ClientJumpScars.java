package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.ClientboundJumpScarsPacket;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT)
public final class ClientJumpScars {
    private record Tracked(long received, List<ClientboundJumpScarsPacket.Entry> marks) {}
    private record Cell(int x, int z, float shade, int alpha, boolean lip) {}
    private record Tile(BlockPos pos, float top, int light, int tint, TextureAtlasSprite sprite, List<Cell> cells) {}

    private static final int GRID = 6;
    private static final Map<ChunkPos, Tracked> CHUNKS = new HashMap<>();
    private static List<Tile> visible = List.of();
    private static ClientLevel world;
    private static MultiBufferSource.BufferSource buffers;

    private ClientJumpScars() {}

    public static void receive(ClientboundJumpScarsPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        updateWorld(minecraft.level);
        if (world == null) return;
        if (packet.clear()) {
            visible = List.of();
            CHUNKS.clear();
            JumpDebris.clear();
            return;
        }
        if (!world.dimension().location().equals(packet.dimension())) return;
        if (packet.marks().isEmpty()) CHUNKS.remove(packet.chunk());
        else CHUNKS.put(packet.chunk(), new Tracked(world.getGameTime(), packet.marks()));
        refresh(minecraft);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        updateWorld(minecraft.level);
        if (world != null && world.getGameTime() % 10 == 0) refresh(minecraft);
    }

    private static void updateWorld(ClientLevel level) {
        if (world == level) return;
        world = level;
        visible = List.of();
        CHUNKS.clear();
    }

    private static void refresh(Minecraft minecraft) {
        var camera = minecraft.getCameraEntity();
        if (camera == null || CHUNKS.isEmpty()) {
            visible = List.of();
            return;
        }
        long now = world.getGameTime();
        var nearby = new ArrayList<ClientboundJumpScarsPacket.Entry>();
        for (var iterator = CHUNKS.entrySet().iterator(); iterator.hasNext();) {
            var chunk = iterator.next();
            var tracked = chunk.getValue();
            if (!world.hasChunk(chunk.getKey().x, chunk.getKey().z)) {
                if (now - tracked.received() > 40) iterator.remove();
                continue;
            }
            boolean any = false;
            for (var mark : tracked.marks()) {
                if (now >= mark.end() || Block.getId(world.getBlockState(mark.position())) != mark.stateId()) continue;
                any = true;
                if (mark.position().distToCenterSqr(camera.position()) <= 32 * 32) nearby.add(mark);
            }
            if (!any) iterator.remove();
        }
        nearby.sort(java.util.Comparator.comparingDouble(mark -> mark.position().distToCenterSqr(camera.position())));
        var tiles = new ArrayList<Tile>();
        for (var mark : nearby.subList(0, Math.min(240, nearby.size()))) {
            BlockPos pos = mark.position();
            var above = world.getBlockState(pos.above());
            if (!above.getCollisionShape(world, pos.above()).isEmpty()) continue;
            var state = world.getBlockState(pos);
            float top = (float) state.getCollisionShape(world, pos).max(Direction.Axis.Y);
            if (!Float.isFinite(top)) continue;
            var sprite = minecraft.getBlockRenderer().getBlockModel(state).getParticleIcon(ModelData.EMPTY);
            int tint = minecraft.getBlockColors().getColor(state, world, pos, 0);
            float life = Mth.clamp((float) (mark.end() - now) / Math.max(1, mark.end() - mark.start()), 0, 1);
            tiles.add(new Tile(pos, top, LevelRenderer.getLightColor(world, pos.above()),
                    tint == -1 ? 0xFFFFFF : tint, sprite, cells(mark, life)));
        }
        visible = tiles;
    }

    private static List<Cell> cells(ClientboundJumpScarsPacket.Entry mark, float life) {
        var cells = new ArrayList<Cell>(GRID * GRID);
        float radius = Math.max(0.5F, mark.radius());
        double twist = Mth.frac(mark.center().x * 0.133 + mark.center().z * 0.271) * Mth.TWO_PI;
        float opacity = (float) Math.sqrt(life) * Mth.clamp(mark.stage() / 6F, 0.45F, 1);
        for (int x = 0; x < GRID; x++) {
            for (int z = 0; z < GRID; z++) {
                double dx = mark.position().getX() + (x + 0.5) / GRID - mark.center().x;
                double dz = mark.position().getZ() + (z + 0.5) / GRID - mark.center().z;
                float distance = (float) Math.sqrt(dx * dx + dz * dz);
                float angle = (float) (Math.atan2(dz, dx) + twist);
                float edge = radius * (0.88F + 0.075F * Mth.sin(angle * 5) + 0.04F * Mth.cos(angle * 11));
                float noise = Mth.frac(Mth.sin((float) (dx * 101.13 + dz * 39.27)) * 173.49F);
                boolean rim = Math.abs(distance - edge) < 0.13F + noise * 0.11F;
                if (distance > edge && !rim) continue;
                float spokes = Mth.abs(Mth.sin(angle * 6 + distance * 1.15F + Mth.sin(distance * 3) * 0.3F));
                boolean fracture = spokes * Math.max(0.27F, distance) < 0.15F && !rim;
                float shade = rim ? 0.95F + 0.18F * noise : fracture ? 0.26F + noise * 0.18F
                        : 0.63F + 0.15F * noise + 0.17F * Mth.clamp(distance / radius, 0, 1);
                int alpha = (int) (255 * opacity * (rim || fracture ? 0.88F : 0.61F));
                if (alpha > 3) cells.add(new Cell(x, z, shade, alpha, rim && noise > 0.62F));
            }
        }
        return cells;
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || visible.isEmpty()) return;
        if (buffers == null) buffers = MultiBufferSource.immediate(new BufferBuilder(131072));
        var out = buffers.getBuffer(RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS));
        var stack = event.getPoseStack();
        var camera = event.getCamera().getPosition();
        for (Tile tile : visible) {
            stack.pushPose();
            stack.translate(tile.pos().getX() - camera.x, tile.pos().getY() + tile.top() + 0.008 - camera.y,
                    tile.pos().getZ() - camera.z);
            for (Cell cell : tile.cells()) {
                float x = cell.x() / (float) GRID, z = cell.z() / (float) GRID;
                float right = (cell.x() + 1) / (float) GRID, back = (cell.z() + 1) / (float) GRID;
                float lift = cell.lip() ? 0.034F : 0;
                vertex(out, stack, tile, cell, x, lift, z, 1);
                vertex(out, stack, tile, cell, x, lift, back, 1);
                vertex(out, stack, tile, cell, right, lift, back, 1);
                vertex(out, stack, tile, cell, right, lift, z, 1);
                if (cell.lip()) {
                    vertex(out, stack, tile, cell, x, 0, z, 0.62F);
                    vertex(out, stack, tile, cell, x, lift, z, 0.62F);
                    vertex(out, stack, tile, cell, right, lift, z, 0.62F);
                    vertex(out, stack, tile, cell, right, 0, z, 0.62F);
                }
            }
            stack.popPose();
        }
        buffers.endBatch();
    }

    private static void vertex(VertexConsumer out, com.mojang.blaze3d.vertex.PoseStack stack, Tile tile, Cell cell,
                               float x, float y, float z, float side) {
        float shade = cell.shade() * side;
        int r = Math.min(255, (int) ((tile.tint() >> 16 & 255) * shade));
        int g = Math.min(255, (int) ((tile.tint() >> 8 & 255) * shade));
        int b = Math.min(255, (int) ((tile.tint() & 255) * shade));
        var pose = stack.last();
        out.vertex(pose.pose(), x, y, z).color(r, g, b, cell.alpha())
                .uv(tile.sprite().getU(x * 16), tile.sprite().getV(z * 16))
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(tile.light()).normal(pose.normal(), 0, 1, 0).endVertex();
    }
}
