package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.narutoshinobinations.mod.BijuuBombEntity;
import org.narutoshinobinations.mod.BijuuEntity;
import org.narutoshinobinations.mod.BijuuManager;
import org.narutoshinobinations.mod.BijuuType;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/** Full-bright 3D sphere used for the anime-style growing Bijuu Bomb core. */
public final class BijuuBombRenderer extends EntityRenderer<BijuuBombEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            NarutoShinobiNationsMod.MOD_ID, "textures/entity/bijuu/bijuu_bomb_core.png");

    private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");

    public BijuuBombRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override public void render(BijuuBombEntity entity, float yaw, float partialTick, PoseStack pose,
                                 MultiBufferSource buffer, int light) {
        pose.pushPose();
        if (entity.isCharging()) atTheJaws(entity, partialTick, pose);
        float pulse = 1.0F + (float) Math.sin((entity.tickCount + partialTick) * 0.36F) * 0.045F;
        float radius = entity.visualRadius() * pulse;
        pose.scale(radius, radius, radius);
        pose.mulPose(Axis.YP.rotationDegrees((entity.tickCount + partialTick) * 4.0F));
        pose.mulPose(Axis.XP.rotationDegrees(-8.0F));
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));   // writes depth, or the clouds behind are drawn across it
        sphere(consumer, pose.last(), 14, 22, 255, 255, 255, 246);
        pose.popPose();
        if (entity.isCharging()) {   // red and blue beads of chakra spiral in and are swallowed by the ball
            pose.pushPose();
            atTheJaws(entity, partialTick, pose);
            VertexConsumer beads = buffer.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
            float time = entity.tickCount + partialTick;
            for (int i = 0; i < 26; i++) {
                float life = ((time * 0.045F + i * 0.6180F) % 1.0F), far = radius + (1.0F - life) * (2.2F + radius * 1.6F);
                double turn = i * 2.4D + life * 3.2D, up = Math.asin(((i * 0.7548D) % 1.0D) * 2.0D - 1.0D);
                float bead = (0.10F + radius * 0.055F) * Math.min(1.0F, life * 5.0F);
                pose.pushPose();
                pose.translate(Math.cos(turn) * Math.cos(up) * far, Math.sin(up) * far, Math.sin(turn) * Math.cos(up) * far);
                pose.scale(bead, bead, bead);
                boolean red = (i & 1) == 0;
                sphere(beads, pose.last(), 5, 7, red ? 255 : 40, red ? 40 : 90, red ? 50 : 255, 235);
                pose.popPose();
            }
            pose.popPose();
        }
        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    /** The server's place is late and knows no drawn body: hang it at the jaws as this frame shows them. */
    private static void atTheJaws(BijuuBombEntity ball, float partial, PoseStack pose) {
        BijuuType type;
        int stage;
        float yaw;
        var holder = ball.holder();
        if (holder instanceof BijuuEntity beast) {
            type = beast.bijuuType();
            stage = beast.usesPartialForm() ? 3 : 4;
            yaw = Mth.rotLerp(partial, beast.yBodyRotO, beast.yBodyRot);
        } else if (holder instanceof Player player && ClientBijuuData.get(player.getId()) != null && ClientBijuuData.get(player.getId()).type() != null) {
            type = ClientBijuuData.get(player.getId()).type();
            stage = ball.formStage();
            yaw = stage >= 4 ? Mth.rotLerp(partial, player.yRotO, player.getYRot()) : Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
        } else return;
        Vec3 ahead = Vec3.directionFromRotation(0, yaw);
        Vec3 way = BijuuManager.beforeMouth(BijuuManager.mouth(type, stage, holder.getPosition(partial), ahead), stage, ahead, ball.visualRadius()).subtract(ball.getPosition(partial));
        pose.translate(way.x, way.y, way.z);
    }

    /** Unit sphere; the vertex colour tints the texture (Chibaku reuses it nearly black). */
    static void sphere(VertexConsumer consumer, PoseStack.Pose pose,
                       int latitudeSteps, int longitudeSteps, int red, int green, int blue, int alpha) {
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        for (int lat = 0; lat < latitudeSteps; lat++) {
            float v0 = lat / (float) latitudeSteps;
            float v1 = (lat + 1) / (float) latitudeSteps;
            double theta0 = Math.PI * (v0 - 0.5D);
            double theta1 = Math.PI * (v1 - 0.5D);
            float y0 = (float) Math.sin(theta0);
            float y1 = (float) Math.sin(theta1);
            float ring0 = (float) Math.cos(theta0);
            float ring1 = (float) Math.cos(theta1);
            for (int lon = 0; lon < longitudeSteps; lon++) {
                float u0 = lon / (float) longitudeSteps;
                float u1 = (lon + 1) / (float) longitudeSteps;
                double phi0 = Math.PI * 2.0D * u0;
                double phi1 = Math.PI * 2.0D * u1;
                float x00 = ring0 * (float) Math.cos(phi0);
                float z00 = ring0 * (float) Math.sin(phi0);
                float x01 = ring0 * (float) Math.cos(phi1);
                float z01 = ring0 * (float) Math.sin(phi1);
                float x10 = ring1 * (float) Math.cos(phi0);
                float z10 = ring1 * (float) Math.sin(phi0);
                float x11 = ring1 * (float) Math.cos(phi1);
                float z11 = ring1 * (float) Math.sin(phi1);
                vertex(consumer, matrix, normal, x00, y0, z00, u0, 1.0F - v0, red, green, blue, alpha);
                vertex(consumer, matrix, normal, x01, y0, z01, u1, 1.0F - v0, red, green, blue, alpha);
                vertex(consumer, matrix, normal, x11, y1, z11, u1, 1.0F - v1, red, green, blue, alpha);
                vertex(consumer, matrix, normal, x10, y1, z10, u0, 1.0F - v1, red, green, blue, alpha);
            }
        }
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal,
                               float x, float y, float z, float u, float v, int red, int green, int blue, int alpha) {
        consumer.vertex(matrix, x, y, z).color(red, green, blue, alpha).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, x, y, z).endVertex();
    }

    @Override public ResourceLocation getTextureLocation(BijuuBombEntity entity) { return TEXTURE; }
}
