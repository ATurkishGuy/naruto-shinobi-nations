package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.narutoshinobinations.mod.JutsuModelEntity;
import org.narutoshinobinations.mod.HyotonManager;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Deidara's clay models (JutsuModelEntity): lit from within, turned along their flight. */
public class JutsuModelRenderer extends GeoEntityRenderer<JutsuModelEntity> {
    public JutsuModelRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            private ResourceLocation at(String folder, JutsuModelEntity e, String suffix) {
                return new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, folder + "/entity/" + e.model() + suffix);
            }

            @Override
            public ResourceLocation getModelResource(JutsuModelEntity e) {
                return at("geo", e, ".geo.json");
            }

            @Override
            public ResourceLocation getTextureResource(JutsuModelEntity e) {
                return new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "textures/entity/" + e.model() + ".png");
            }

            @Override
            public ResourceLocation getAnimationResource(JutsuModelEntity e) {
                return at("animations", e, ".animation.json");
            }
        });
        shadowRadius = 0.0F;
    }

    @Override
    public void render(JutsuModelEntity e, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (e.kind().equals(HyotonManager.WINTER)) {   // Endless Winter is snow, not a model (user, 26 Nov)
            snow(e);
            return;
        }
        if (renderAsCaster(e, partialTick, pose, buffers, light)) return;
        pose.pushPose();
        // a model on someone (the ice wings) is drawn exactly where that one is drawn this frame: no lagging a tick behind
        net.minecraft.world.entity.Entity followed = e.followed();
        if (followed != null && e.kind().startsWith("hyoton_")) {
            pose.translate(followed.getPosition(partialTick).x - e.getPosition(partialTick).x,
                    followed.getPosition(partialTick).y - e.getPosition(partialTick).y,
                    followed.getPosition(partialTick).z - e.getPosition(partialTick).z);
        }
        float scale = e.scale();
        // the mirror a Ctrl+right-click would jump to swells a little and glows
        if (e.kind().equals(HyotonManager.MIRROR) && ClientHyotonMirrors.inMirror() && ClientHyotonMirrors.aimed() == e) {
            scale *= 1.12F + 0.04F * Mth.sin((e.tickCount + partialTick) * 0.5F);
        }
        // the projectile flies through its middle: models are drawn standing on y 0, so lower the fliers by half; the
        // clone's projectile flies at eye height, so his feet go down to the ground; the dolls, the blast and C4 stand
        if (e.kind().equals(JutsuModelEntity.CLAY_CLONE)) pose.translate(0.0D, -1.5D, 0.0D);
        else if (e.kind().equals(JutsuModelEntity.CLAY_BIRD) || e.kind().equals(JutsuModelEntity.CLAY_DRAGON) || e.kind().equals(JutsuModelEntity.CLAY_C3))
            pose.translate(0.0D, -0.5D * scale, 0.0D);
        pose.scale(scale, scale, scale);
        super.render(e, yaw, partialTick, pose, buffers, LightTexture.FULL_BRIGHT);
        pose.popPose();
        if (e.kind().equals(HyotonManager.MIRROR)) drawCaster(e, partialTick, pose, buffers, light, true);
    }

    private static long lastSnowTick = -1;

    /** Snowflakes falling around the local player while they are inside an Endless Winter (once per game tick). */
    private static void snow(JutsuModelEntity e) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.isPaused()) return;
        long now = mc.level.getGameTime();
        if (now == lastSnowTick) return;
        if (mc.player.position().subtract(e.position()).horizontalDistanceSqr() > 96.0 * 96.0) return;   // markers 128 apart
        lastSnowTick = now;
        net.minecraft.util.RandomSource random = mc.level.random;
        for (int index = 0; index < 14; index++) {
            double x = mc.player.getX() + (random.nextDouble() - 0.5) * 32;
            double z = mc.player.getZ() + (random.nextDouble() - 0.5) * 32;
            double y = mc.player.getY() + 4 + random.nextDouble() * 10;
            mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.SNOWFLAKE, x, y, z,
                    (random.nextDouble() - 0.5) * 0.05, -0.08 - random.nextDouble() * 0.06, (random.nextDouble() - 0.5) * 0.05);
        }
    }

    @Override
    public Vec3 getRenderOffset(JutsuModelEntity e, float partialTick) {
        var projectile = e.clayProjectile();
        return projectile == null ? super.getRenderOffset(e, partialTick)
                : projectile.getPosition(partialTick).subtract(e.getPosition(partialTick));
    }

    @Override
    public void renderRecursively(PoseStack pose, JutsuModelEntity e, GeoBone bone, RenderType type,
                                  MultiBufferSource buffers, VertexConsumer consumer, boolean reRender,
                                  float partialTick, int light, int overlay, float red, float green, float blue, float alpha) {
        if (e.kind().equals(JutsuModelEntity.CLAY_BLAST)) {
            float age = e.tickCount + partialTick;
            alpha *= switch (bone.getName()) {
                case "core" -> Mth.clamp((9 - age) / 6, 0, 1);
                case "ring" -> Mth.clamp((14 - age) / 9, 0, 1);
                case "smoke" -> 0.82F * Mth.clamp(age / 5, 0, 1) * Mth.clamp((JutsuModelEntity.CLAY_BLAST_TICKS - age) / 13, 0, 1);
                default -> 1.0F;
            };
            if (alpha <= 0.0F) return;
        }
        super.renderRecursively(pose, e, bone, type, buffers, consumer, reRender, partialTick, light, overlay, red, green, blue, alpha);
    }

    /** C4 (23 Nov, user): the giant first looks just like its maker, his own skin, then swells up fat before it bursts. */
    private static boolean renderAsCaster(JutsuModelEntity e, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        return e.kind().equals(JutsuModelEntity.CLAY_C4) && drawCaster(e, partialTick, pose, buffers, light, false);
    }

    private static boolean drawCaster(JutsuModelEntity e, float partialTick, PoseStack pose, MultiBufferSource buffers,
                                      int light, boolean reflection) {
        if (!(e.looksLike() instanceof net.minecraft.client.player.AbstractClientPlayer player)
                || !(net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player)
                instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer renderer)) return false;
        net.minecraft.client.model.PlayerModel<net.minecraft.client.player.AbstractClientPlayer> model = renderer.getModel();
        float age = e.tickCount + partialTick, swell = Mth.clamp(age / org.narutoshinobinations.mod.DeidaraClanJutsuManager.C4_SWELL, 0.0F, 1.0F);
        if (reflection) swell = 0;
        float wide = e.scale() * (1.0F + 0.8F * swell * swell), tall = e.scale() * (1.0F + 0.2F * swell);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - e.getYRot()));
        if (reflection) {   // the caster standing in the glass, whole, centred, inside the frame
            float size = e.scale() * 1.25F;   // 1.8 tall x 1.25 = 2.25 of the 3.0 high glass (times the mirror scale)
            pose.translate(0.0D, e.scale() * 1.625D - 0.9D * size, -0.04D);
            wide = tall = size;
        }
        pose.scale(-wide, -tall, reflection ? 0.06F : wide);
        pose.translate(0.0D, -1.501D, 0.0D);
        // the model is the one his own renderer shares: it sets these again before it draws him
        model.attackTime = 0.0F;
        model.riding = false;
        model.young = false;
        model.crouching = false;
        model.leftArmPose = model.rightArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;
        model.setupAnim(player, 0.0F, 0.0F, age, 0.0F, 0.0F);
        model.leftArm.zRot = -0.5F * swell;   // arms pushed out by the swelling
        model.rightArm.zRot = 0.5F * swell;
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightSleeve.copyFrom(model.rightArm);
        var consumer = buffers.getBuffer(RenderType.entityTranslucent(player.getSkinTextureLocation()));
        model.renderToBuffer(pose, consumer, reflection ? LightTexture.FULL_BRIGHT : light,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,
                reflection ? 0.62F : 1.0F, reflection ? 0.87F : 1.0F, 1.0F, reflection ? 0.80F : 1.0F);
        pose.popPose();
        return true;
    }

    @Override
    protected void applyRotations(JutsuModelEntity e, PoseStack pose, float ageInTicks, float rotationYaw, float partialTick) {
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, e.yRotO, e.getYRot())));
        if (e.kind().equals(HyotonManager.NEEDLE)) {
            pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, e.xRotO, e.getXRot())));
            return;
        }
        pose.translate(0.0D, 0.5D, 0.0D);   // pitch about the middle, not the feet
        pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, e.xRotO, e.getXRot())));
        pose.translate(0.0D, -0.5D, 0.0D);
    }

    @Override
    public RenderType getRenderType(JutsuModelEntity e, ResourceLocation texture, MultiBufferSource buffers, float partialTick) {
        return RenderType.entityTranslucentEmissive(texture);
    }
}
