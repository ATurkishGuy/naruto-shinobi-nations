package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.narutoshinobinations.mod.JutsuModelEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/** Amaterasu wherever it is not a block: on whoever burns, on a blade, an arrow, a spear, before one's own eyes. */
public final class BlackFlames {
    /** The first of the block's pictures, sixteen frames one below the other (assets-source/amaterasu/make_flame.py). */
    private static final ResourceLocation BLACK_FLAME = new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "textures/entity/amaterasu_flame.png");
    private static final RenderType FLAME = RenderType.entityCutoutNoCull(BLACK_FLAME);

    private BlackFlames() {}

    /** Whether he burns with these: then no orange ones on him (EntityRenderDispatcherMixin). */
    public static boolean on(Entity e) {
        return !e.level().getEntitiesOfClass(JutsuModelEntity.class, new net.minecraft.world.phys.AABB(e.position(), e.position()).inflate(3), fx -> fx.kind().equals("ots_blackfire") && fx.follows(e)).isEmpty();
    }

    /** Where the camera is in this pose's own space. */
    static Vec3 eye(PoseStack.Pose at) {
        return new Vec3(new org.joml.Matrix4f(at.pose()).invert().transformPosition(new org.joml.Vector3f()));
    }

    /** One black flame from its foot along up (as long as that is), turned to the camera about it. */
    static void flame(OtsutsukiFx.Pen pen, Vec3 eye, Vec3 foot, Vec3 up, double wide, int seed) {
        Vec3 side = up.cross(eye.subtract(foot));
        if (side.lengthSqr() < 1.0E-9) return;
        side = side.normalize().scale((seed & 1) == 0 ? wide / 2 : -wide / 2);
        int frame = Math.floorMod((int) (pen.time() / 1.6F) + seed * 5, 16);
        pen.quad(pen.buffers().getBuffer(FLAME), foot.subtract(side), foot.add(side), foot.add(side).add(up), foot.subtract(side).add(up),
                0, (frame + 0.995F) / 16, 1, (frame + 0.005F) / 16, 0xFFFFFF, 1, 1);
    }

    /** Rings of flames up a burning body: thick at the feet, single tongues over the shoulders. */
    static void burning(OtsutsukiFx.Pen pen, Entity on, int seed) {
        Vec3 eye = eye(pen.at());
        double w = on.getBbWidth(), h = on.getBbHeight();
        int n = Mth.clamp((int) (5 + w * 1.5), 6, 16);
        double[][] rows = {{-0.02, 0.50, 0.62}, {0.30, 0.40, 0.56}, {0.62, 0.42, 0.40}};
        for (int row = 0; row < 3; row++) {
            int many = row == 2 ? n / 2 : n - row;
            for (int i = 0; i < many; i++) {
                double a = Mth.TWO_PI * (i + row * 0.37) / many + seed, tall = Math.max(0.6, h * rows[row][1]) * (0.8 + 0.45 * OtsutsukiFx.h(seed + i * 13 + row));
                flame(pen, eye, new Vec3(Math.cos(a) * w * rows[row][2], h * rows[row][0], Math.sin(a) * w * rows[row][2]), new Vec3(0, tall, 0), Math.max(0.5, Math.min(w * 0.85, tall)), seed + i + row * 31);
            }
        }
    }

    /** Black flames before the eyes of one who burns with them, in place of the orange ones. */
    @net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = net.minecraftforge.api.distmarker.Dist.CLIENT)
    public static final class Eyes {
        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void fire(net.minecraftforge.client.event.RenderBlockScreenEffectEvent event) {
            if (event.getOverlayType() != net.minecraftforge.client.event.RenderBlockScreenEffectEvent.OverlayType.FIRE || !on(event.getPlayer())) return;
            event.setCanceled(true);
            var builder = com.mojang.blaze3d.vertex.Tesselator.getInstance().getBuilder();
            com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorTexShader);
            com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, BLACK_FLAME);
            com.mojang.blaze3d.systems.RenderSystem.depthFunc(519);
            com.mojang.blaze3d.systems.RenderSystem.depthMask(false);
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            PoseStack pose = event.getPoseStack();
            for (int i = 0; i < 2; i++) {   // as ScreenEffectRenderer.renderFire
                pose.pushPose();
                pose.translate(-(i * 2 - 1) * 0.24F, -0.42F, 0);
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees((i * 2 - 1) * 10));
                var m = pose.last().pose();
                float v = Math.floorMod(event.getPlayer().tickCount / 2 + i * 7, 16) / 16F, end = v + 0.0624F;
                builder.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR_TEX);
                builder.vertex(m, -0.5F, -0.5F, -0.5F).color(1, 1, 1, 0.9F).uv(i, end).endVertex();
                builder.vertex(m, 0.5F, -0.5F, -0.5F).color(1, 1, 1, 0.9F).uv(1 - i, end).endVertex();
                builder.vertex(m, 0.5F, 0.5F, -0.5F).color(1, 1, 1, 0.9F).uv(1 - i, v).endVertex();
                builder.vertex(m, -0.5F, 0.5F, -0.5F).color(1, 1, 1, 0.9F).uv(i, v).endVertex();
                com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(builder.end());
                pose.popPose();
            }
            com.mojang.blaze3d.systems.RenderSystem.disableBlend();
            com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
            com.mojang.blaze3d.systems.RenderSystem.depthFunc(515);
        }
    }
}
