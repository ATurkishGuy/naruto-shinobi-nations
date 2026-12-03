package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.model.data.ModelData;
import org.narutoshinobinations.mod.ChibakuDebrisEntity;

/**
 * Draws a Chibaku rock as real block models. The grid is meshed once into GPU buffers (one per block
 * render layer, hidden inner faces culled) and then drawn with a single call per layer each frame, so
 * hundreds of rocks stay cheap. Lighting is baked as open sky, which the lightmap still dims at night.
 * Torn-out water is meshed with the vanilla fluid renderer into the translucent layer.
 */
public final class ChibakuDebrisRenderer extends EntityRenderer<ChibakuDebrisEntity> {
    private static final List<RenderType> LAYERS = List.of(RenderType.solid(), RenderType.cutoutMipped(), RenderType.cutout(), RenderType.translucent());
    /**
     * One builder for every rock mesh (render thread only). Its native memory is never freed, so a builder
     * per rock (12 MB each for solid/translucent at their default sizes) exhausted RAM with hundreds of rocks.
     */
    private static final BufferBuilder BUILDER = new BufferBuilder(1 << 16);

    public ChibakuDebrisRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public ResourceLocation getTextureLocation(ChibakuDebrisEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }

    @Override
    public void render(ChibakuDebrisEntity rock, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!(rock.clientMesh instanceof Mesh)) rock.clientMesh = Mesh.build(rock);
        Mesh mesh = (Mesh) rock.clientMesh;
        pose.pushPose();
        pose.translate(-rock.gridWidth() / 2.0D, 0.0D, -rock.gridWidth() / 2.0D);
        for (Map.Entry<RenderType, VertexBuffer> layer : mesh.layers.entrySet()) {
            RenderType type = layer.getKey();
            type.setupRenderState();
            ShaderInstance shader = RenderSystem.getShader();
            if (shader != null) {
                if (shader.CHUNK_OFFSET != null) shader.CHUNK_OFFSET.set(0.0F, 0.0F, 0.0F); // left over from terrain chunks
                VertexBuffer buffer = layer.getValue();
                buffer.bind();
                buffer.drawWithShader(pose.last().pose(), RenderSystem.getProjectionMatrix(), shader);
                VertexBuffer.unbind();
            }
            type.clearRenderState();
        }
        pose.popPose();
        super.render(rock, yaw, partial, pose, buffers, light);
    }

    /** Frees the GPU buffers when the rock leaves the client world. */
    public static void release(ChibakuDebrisEntity rock) {
        if (rock.clientMesh instanceof Mesh mesh) mesh.close();
        rock.clientMesh = null;
    }

    /**
     * Keeps the local player on the rock's real top, column by column, and moves them with it. Runs in the
     * rock's tick, after the player's own (the player is in the tick list first), so a player who fell a
     * little into the rising rock is put back on top with ground friction and jumping intact.
     */
    public static void supportLocalPlayer(ChibakuDebrisEntity rock, Vec3 delta) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isPassenger() || player.isSpectator() || player.getAbilities().flying) return;
        Vec3 motion = player.getDeltaMovement();
        if (motion.y > Math.max(0.0D, delta.y) + 0.05D) return; // jumping off
        AABB feet = player.getBoundingBox().move(-delta.x, 0, -delta.z);
        if (!feet.intersects(rock.getBoundingBox().inflate(1.0D))) return;
        double top = rock.topUnder(feet);
        if (Double.isNaN(top) || !ChibakuDebrisEntity.standsOn(player.getY(), top, delta.y, -motion.y)) return;
        player.setPos(player.getX() + delta.x, top, player.getZ() + delta.z);
        player.setDeltaMovement(motion.x, 0.0D, motion.z);
        player.setOnGround(true);
        player.resetFallDistance();
    }

    private static final class Mesh implements AutoCloseable {
        final Map<RenderType, VertexBuffer> layers = new LinkedHashMap<>();

        static Mesh build(ChibakuDebrisEntity rock) {
            Mesh mesh = new Mesh();
            BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
            Grid grid = new Grid(rock, Minecraft.getInstance().level);
            RandomSource random = RandomSource.create();
            for (RenderType type : LAYERS) {
                BufferBuilder builder = BUILDER;
                builder.begin(type.mode(), type.format());
                PoseStack pose = new PoseStack();
                for (int y = 0; y < rock.gridHeight(); y++) {
                    for (int z = 0; z < rock.gridWidth(); z++) {
                        for (int x = 0; x < rock.gridWidth(); x++) {
                            BlockState state = rock.stateAt(x, y, z);
                            if (state.isAir()) continue;
                            BlockPos pos = new BlockPos(x, y, z);
                            FluidState fluid = state.getFluidState();
                            if (!fluid.isEmpty() && type == RenderType.translucent()) {
                                // the fluid renderer writes section-local coordinates (pos & 15); shift them back
                                dispatcher.renderLiquid(pos, grid, new Shifted(builder, x - (x & 15), y - (y & 15), z - (z & 15)), state, fluid);
                            }
                            if (state.getRenderShape() != RenderShape.MODEL) continue;
                            random.setSeed(state.getSeed(pos));
                            if (!dispatcher.getBlockModel(state).getRenderTypes(state, random, ModelData.EMPTY).contains(type)) continue;
                            pose.pushPose();
                            pose.translate(x, y, z);
                            dispatcher.renderBatched(state, pos, grid, pose, builder, true, random, ModelData.EMPTY, type);
                            pose.popPose();
                        }
                    }
                }
                BufferBuilder.RenderedBuffer rendered = builder.endOrDiscardIfEmpty();
                if (rendered == null) continue;
                VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
                buffer.bind();
                buffer.upload(rendered);
                VertexBuffer.unbind();
                mesh.layers.put(type, buffer);
            }
            return mesh;
        }

        @Override
        public void close() {
            layers.values().forEach(VertexBuffer::close);
            layers.clear();
        }
    }

    /** Adds a fixed offset to every vertex; everything else goes straight to the buffer. */
    private record Shifted(VertexConsumer buffer, double dx, double dy, double dz) implements VertexConsumer {
        @Override public VertexConsumer vertex(double x, double y, double z) { return buffer.vertex(x + dx, y + dy, z + dz); }
        @Override public VertexConsumer color(int r, int g, int b, int a) { return buffer.color(r, g, b, a); }
        @Override public VertexConsumer uv(float u, float v) { return buffer.uv(u, v); }
        @Override public VertexConsumer overlayCoords(int u, int v) { return buffer.overlayCoords(u, v); }
        @Override public VertexConsumer uv2(int u, int v) { return buffer.uv2(u, v); }
        @Override public VertexConsumer normal(float x, float y, float z) { return buffer.normal(x, y, z); }
        @Override public void endVertex() { buffer.endVertex(); }
        @Override public void defaultColor(int r, int g, int b, int a) { buffer.defaultColor(r, g, b, a); }
        @Override public void unsetDefaultColor() { buffer.unsetDefaultColor(); }
    }

    /** The rock's own blocks for face culling, with biome tint and shading borrowed from the world. */
    private record Grid(ChibakuDebrisEntity rock, ClientLevel level) implements BlockAndTintGetter {
        @Override public float getShade(Direction direction, boolean shade) { return level.getShade(direction, shade); }
        @Override public LevelLightEngine getLightEngine() { return level.getLightEngine(); }
        @Override public int getBrightness(LightLayer layer, BlockPos pos) { return layer == LightLayer.SKY ? 15 : 0; }
        @Override public int getRawBrightness(BlockPos pos, int darkening) { return 15 - darkening; }
        @Override public int getBlockTint(BlockPos pos, ColorResolver resolver) {
            return level.getBlockTint(BlockPos.containing(rock.position()).offset(pos), resolver);
        }
        @Override public BlockEntity getBlockEntity(BlockPos pos) { return null; }
        @Override public BlockState getBlockState(BlockPos pos) { return rock.stateAt(pos.getX(), pos.getY(), pos.getZ()); }
        @Override public FluidState getFluidState(BlockPos pos) { return getBlockState(pos).getFluidState(); }
        @Override public int getHeight() { return level.getHeight(); }
        @Override public int getMinBuildHeight() { return level.getMinBuildHeight(); }
    }
}
