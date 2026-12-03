package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.ShibukiBlastEntity;

/**
 * An explosive tag going off: a white-hot core that flashes and shrinks, a fireball that swells from yellow to
 * deep orange and thins out, a dark smoke shell rising behind it, and a shock ring running out along the ground.
 */
public final class ShibukiBlastRenderer extends EntityRenderer<ShibukiBlastEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            NarutoShinobiNationsMod.MOD_ID, "textures/entity/bijuu/bijuu_bomb_core.png");

    public ShibukiBlastRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(ShibukiBlastEntity blast, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = Mth.clamp((blast.tickCount + partial) / ShibukiBlastEntity.LIFE, 0, 1);
        float r = blast.radius();
        VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(blast.getId() * 37 % 360));
        // the core: white-yellow, over in the first third
        if (t < 0.35F) {
            float k = t / 0.35F;
            ball(pose, glow, r * (0.25F + 0.45F * k), 255, 250, 210, (int) (255 * (1 - k)));
        }
        // the fireball: swells fast, then slowly, cooling from yellow to deep orange as it thins
        float grow = 1 - (1 - t) * (1 - t) * (1 - t);
        int g = (int) Mth.lerp(t, 200, 70), b = (int) Mth.lerp(t, 60, 10);
        ball(pose, glow, r * (0.35F + 0.75F * grow), 255, g, b, (int) (230 * (1 - t) * (1 - t)));
        ball(pose, glow, r * (0.25F + 0.6F * grow), 255, Math.min(255, g + 40), b + 20, (int) (200 * (1 - t)));
        // smoke: a dark shell that rises and spreads after the flash
        if (t > 0.2F) {
            float k = (t - 0.2F) / 0.8F;
            pose.pushPose();
            pose.translate(0, r * 0.5F * k, 0);
            ball(pose, buffers.getBuffer(RenderType.entityTranslucent(TEXTURE)), r * (0.6F + 0.7F * k), 40, 34, 30, (int) (170 * (1 - k)));
            pose.popPose();
        }
        // the shock ring along the ground
        ring(pose, glow, r * (0.4F + 2.0F * t), r * (0.2F + 1.7F * t), -0.3F * r, 255, 210, 140, (int) (220 * (1 - t)));
        pose.popPose();
        super.render(blast, yaw, partial, pose, buffers, light);
    }

    private static void ball(PoseStack pose, VertexConsumer consumer, float radius, int r, int g, int b, int a) {
        if (a <= 2) return;
        pose.pushPose();
        pose.scale(radius, radius, radius);
        BijuuBombRenderer.sphere(consumer, pose.last(), 12, 18, r, g, b, a);
        pose.popPose();
    }

    private static void ring(PoseStack pose, VertexConsumer consumer, float outer, float inner, float y, int r, int g, int b, int a) {
        if (a <= 2) return;
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        int steps = 32;
        for (int i = 0; i < steps; i++) {
            float a0 = Mth.TWO_PI * i / steps, a1 = Mth.TWO_PI * (i + 1) / steps;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            for (int side = 0; side < 2; side++) {   // both faces, so it shows from above and below
                float[][] q = side == 0
                        ? new float[][] {{c0 * inner, s0 * inner}, {c0 * outer, s0 * outer}, {c1 * outer, s1 * outer}, {c1 * inner, s1 * inner}}
                        : new float[][] {{c1 * inner, s1 * inner}, {c1 * outer, s1 * outer}, {c0 * outer, s0 * outer}, {c0 * inner, s0 * inner}};
                for (int v = 0; v < 4; v++) {
                    boolean out = v == 1 || v == 2;
                    consumer.vertex(m, q[v][0], y, q[v][1]).color(r, g, b, out ? 0 : a).uv(out ? 1 : 0, 0.5F)
                            .overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                            .uv2(15728880).normal(n, 0, side == 0 ? 1 : -1, 0).endVertex();
                }
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation(ShibukiBlastEntity blast) {
        return TEXTURE;
    }
}
