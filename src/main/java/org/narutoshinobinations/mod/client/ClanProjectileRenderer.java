package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.narutoshinobinations.mod.ClanProjectileEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class ClanProjectileRenderer extends EntityRenderer<ClanProjectileEntity> {
    private static final ResourceLocation GREAT_FIREBALL_TEXTURE = texture("textures/entity/great_fireball.png");
    private static final ResourceLocation SHARINGAN_TEXTURE = texture("textures/particle/sharingan_trace.png");
    private static final ResourceLocation BLACK_RECEIVER_TEXTURE = texture("textures/particle/black_receiver_trail.png");
    private static final ResourceLocation SEAL_TEXTURE = texture("textures/particle/seal_circle_particle.png");
    private static final ResourceLocation CHAIN_TEXTURE = texture("textures/particle/chakra_chain_link.png");
    private static final ResourceLocation IMPACT_TEXTURE = texture("textures/particle/impact_ring.png");
    private static final ResourceLocation OLIVE_LEAF_TEXTURE = texture("textures/entity/heritage/olive_leaf_projectile.png");
    private static final ResourceLocation HEALING_OLIVE_LEAF_TEXTURE = texture("textures/entity/heritage/healing_olive_leaf_projectile.png");
    private static final ResourceLocation JADE_NEEDLE_TEXTURE = texture("textures/entity/heritage/jade_needle_projectile.png");
    private static final ResourceLocation STEPPE_FANG_TEXTURE = texture("textures/entity/heritage/steppe_wind_fang_projectile.png");
    private static final ResourceLocation SPIRIT_WOLF_TEXTURE = texture("textures/entity/heritage/spirit_wolf_projectile.png");
    private static final ResourceLocation AZURE_DRAGON_TEXTURE = texture("textures/entity/heritage/azure_dragon_projectile.png");
    private static final ResourceLocation ASENA_ORB_TEXTURE = texture("textures/entity/heritage/asena_celestial_orb.png");
    private static final ResourceLocation MIST_NEEDLE_TEXTURE = texture("textures/entity/heritage/mist_needle_projectile.png");
    private static final ResourceLocation MISTWOOD_ARROW_TEXTURE = texture("textures/entity/heritage/mistwood_arrow_projectile.png");
    private static final ResourceLocation RIMEGLASS_TEXTURE = texture("textures/particle/rimeglass_shard.png");
    private static final ResourceLocation MOROZ_CRYSTAL_TEXTURE = texture("textures/entity/heritage/moroz_crystal.png");
    private static final ResourceLocation PRISM_TEXTURE = texture("textures/particle/prism_glint.png");

    public ClanProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(
            ClanProjectileEntity entity,
            float entityYaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight
    ) {
        poseStack.pushPose();
        String variant = entity.variant();
        ResourceLocation texture = variantTexture(variant);
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(texture));
        float age = entity.tickCount + partialTick;

        if ("asena_celestial_orb".equals(variant)) {
            float pulse = 1.0F + Mth.sin(age * 0.42F) * 0.08F;
            poseStack.mulPose(Axis.YP.rotationDegrees(age * 6.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(age * 3.5F));
            renderSphere(poseStack, consumer, 1.05F * pulse, 12, 18,
                    205, 250, 255, 245);
        } else if ("mistwood_arrow".equals(variant) || "morrigan_poison_arrow".equals(variant)) {
            orientAlongMotion(entity, poseStack);
            renderMistwoodArrow(poseStack, consumer);
        } else if ("hira_crystal".equals(variant)) {
            orientAlongMotion(entity, poseStack);
            renderFishbone(poseStack, buffer.getBuffer(RenderType.entityTranslucentEmissive(texture)));
        } else if (variant.startsWith("greywind_needle_")) {
            orientAlongMotion(entity, poseStack);
            renderNeedle(poseStack, consumer);
        } else if ("frozen_river_echo".equals(variant) || "moroz_needle".equals(variant)) {
            orientAlongMotion(entity, poseStack);
            float radius = "moroz_needle".equals(variant) ? .09F : .12F;
            float length = "moroz_needle".equals(variant) ? .72F : .55F;
            cuboid(consumer, poseStack.last().pose(), poseStack.last().normal(), -radius, -radius, -length,
                    radius, radius, length, LightTexture.FULL_BRIGHT, 175, 231, 255, 245);
            if ("moroz_needle".equals(variant)) {
                cuboid(consumer, poseStack.last().pose(), poseStack.last().normal(), -.22F, -.025F, -.30F,
                        .22F, .025F, .28F, LightTexture.FULL_BRIGHT, 205, 247, 255, 205);
                cuboid(consumer, poseStack.last().pose(), poseStack.last().normal(), -.025F, -.22F, -.30F,
                        .025F, .22F, .28F, LightTexture.FULL_BRIGHT, 205, 247, 255, 205);
            }
        } else if ("mirador_ghost".equals(variant)) {
            poseStack.mulPose(Axis.YP.rotationDegrees(age * 8.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(age * 5.0F));
            renderSphere(poseStack, consumer, .28F, 6, 8, 255, 211, 96, 225);
        } else if ("great_fireball".equals(variant)) {
            poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
            float pulse = 1.0F + Mth.sin(age * 0.58F) * 0.055F;
            int frame = ((int) (age / 2.0F)) & 15;
            float u0 = (frame % 4) * 0.25F;
            float v0 = (frame / 4) * 0.25F;
            float u1 = u0 + 0.25F;
            float v1 = v0 + 0.25F;
            renderLayer(poseStack, consumer, 5.04F * pulse, 5.04F * pulse,
                    age * 3.2F, -0.012F, u0, v0, u1, v1, 255, 210, 148, 245);
            renderLayer(poseStack, consumer, 3.96F / pulse, 3.96F / pulse,
                    47.0F - age * 5.4F, 0.0F, u0, v0, u1, v1, 255, 245, 210, 190);
            renderLayer(poseStack, consumer, 2.64F * pulse, 2.64F * pulse,
                    age * 8.5F + 110.0F, 0.012F, u0, v0, u1, v1, 255, 255, 235, 150);
        } else {
            poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
            renderLayer(poseStack, consumer, width(variant), height(variant),
                    age * rotationSpeed(variant), 0.0F, 255, 255, 255, 255);
        }

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void orientAlongMotion(ClanProjectileEntity entity, PoseStack poseStack) {
        var motion = entity.getDeltaMovement();
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        poseStack.mulPose(Axis.YP.rotationDegrees((float)Math.toDegrees(Math.atan2(motion.x, motion.z))));
        poseStack.mulPose(Axis.XP.rotationDegrees((float)-Math.toDegrees(Math.atan2(motion.y, horizontal))));
    }

    private static void renderMistwoodArrow(PoseStack poseStack, VertexConsumer consumer) {
        // The arrowhead in the projectile atlas points toward positive Z,
        // matching orientAlongMotion's forward axis.
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose(); Matrix3f normal = pose.normal(); int light = LightTexture.FULL_BRIGHT;
        texturedArrowPlane(consumer,matrix,normal,-0.16F,0.16F,-0.98F,0.98F,false,light);
        texturedArrowPlane(consumer,matrix,normal,-0.16F,0.16F,-0.98F,0.98F,true,light);
    }

    private static void texturedArrowPlane(VertexConsumer c,Matrix4f m,Matrix3f n,float lo,float hi,float back,float front,boolean vertical,int light){
        if(vertical){
            c.vertex(m,0,lo,back).color(255,255,255,255).uv(0,1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n,1,0,0).endVertex();
            c.vertex(m,0,hi,back).color(255,255,255,255).uv(0,0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n,1,0,0).endVertex();
            c.vertex(m,0,hi,front).color(255,255,255,255).uv(1,0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n,1,0,0).endVertex();
            c.vertex(m,0,lo,front).color(255,255,255,255).uv(1,1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n,1,0,0).endVertex();
        }else{
            c.vertex(m,lo,0,back).color(255,255,255,255).uv(0,1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n,0,1,0).endVertex();
            c.vertex(m,hi,0,back).color(255,255,255,255).uv(0,0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n,0,1,0).endVertex();
            c.vertex(m,hi,0,front).color(255,255,255,255).uv(1,0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n,0,1,0).endVertex();
            c.vertex(m,lo,0,front).color(255,255,255,255).uv(1,1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n,0,1,0).endVertex();
        }
    }

    /** Hiramekarei's chakra crystal: a pale blue spine with ribs swept back from it, like a fish's bones. */
    private static void renderFishbone(PoseStack poseStack, VertexConsumer consumer) {
        int light = LightTexture.FULL_BRIGHT;
        PoseStack.Pose spine = poseStack.last();
        cuboid(consumer, spine.pose(), spine.normal(), -0.04F, -0.04F, -0.55F, 0.04F, 0.04F, 0.6F, light, 150, 230, 255, 235);
        cuboid(consumer, spine.pose(), spine.normal(), -0.07F, -0.07F, 0.45F, 0.07F, 0.07F, 0.72F, light, 210, 250, 255, 245);   // the point
        for (int i = 0; i < 5; i++) {
            float z = 0.35F - i * 0.18F, len = 0.26F - i * 0.03F;
            for (int side = -1; side <= 1; side += 2) {
                poseStack.pushPose();
                poseStack.translate(0, 0, z);
                poseStack.mulPose(Axis.YP.rotationDegrees(side * 125));   // swept back
                PoseStack.Pose rib = poseStack.last();
                cuboid(consumer, rib.pose(), rib.normal(), -0.018F, -0.018F, 0, 0.018F, 0.018F, len, light, 140, 220, 255, 220);
                poseStack.popPose();
            }
        }
    }

    private static void renderNeedle(PoseStack poseStack, VertexConsumer consumer) {
        PoseStack.Pose pose = poseStack.last();
        cuboid(consumer, pose.pose(), pose.normal(), -0.025F, -0.025F, -0.42F,
                0.025F, 0.025F, 0.48F, LightTexture.FULL_BRIGHT, 205, 226, 222, 255);
    }

    private static void cuboid(VertexConsumer c, Matrix4f m, Matrix3f n, float x0,float y0,float z0,
                               float x1,float y1,float z1,int light,int r,int g,int b,int a) {
        face(c,m,n,x0,y0,z1,x1,y1,z1,0,0,1,light,r,g,b,a); face(c,m,n,x1,y0,z0,x0,y1,z0,0,0,-1,light,r,g,b,a);
        face(c,m,n,x0,y0,z0,x0,y1,z1,-1,0,0,light,r,g,b,a); face(c,m,n,x1,y0,z1,x1,y1,z0,1,0,0,light,r,g,b,a);
        face(c,m,n,x0,y1,z1,x1,y1,z0,0,1,0,light,r,g,b,a); face(c,m,n,x0,y0,z0,x1,y0,z1,0,-1,0,light,r,g,b,a);
    }

    private static void face(VertexConsumer c,Matrix4f m,Matrix3f n,float x0,float y0,float z0,float x1,float y1,float z1,
                             float nx,float ny,float nz,int light,int r,int g,int b,int a){
        c.vertex(m,x0,y0,z0).color(r,g,b,a).uv(0,0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n,nx,ny,nz).endVertex();
        c.vertex(m,x0,y1,z0).color(r,g,b,a).uv(0,1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n,nx,ny,nz).endVertex();
        c.vertex(m,x1,y1,z1).color(r,g,b,a).uv(1,1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n,nx,ny,nz).endVertex();
        c.vertex(m,x1,y0,z1).color(r,g,b,a).uv(1,0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n,nx,ny,nz).endVertex();
    }

    private static void renderSphere(PoseStack poseStack, VertexConsumer consumer, float radius,
                                     int latitudeBands, int longitudeBands,
                                     int red, int green, int blue, int alpha) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normalMatrix = pose.normal();
        int light = LightTexture.FULL_BRIGHT;
        for (int latitude = 0; latitude < latitudeBands; latitude++) {
            float v0 = latitude / (float) latitudeBands;
            float v1 = (latitude + 1) / (float) latitudeBands;
            double phi0 = -Math.PI * 0.5D + Math.PI * v0;
            double phi1 = -Math.PI * 0.5D + Math.PI * v1;
            for (int longitude = 0; longitude < longitudeBands; longitude++) {
                float u0 = longitude / (float) longitudeBands;
                float u1 = (longitude + 1) / (float) longitudeBands;
                double theta0 = Math.PI * 2.0D * u0;
                double theta1 = Math.PI * 2.0D * u1;
                sphereVertex(consumer, matrix, normalMatrix, radius, phi0, theta0, u0, 1.0F - v0,
                        light, red, green, blue, alpha);
                sphereVertex(consumer, matrix, normalMatrix, radius, phi1, theta0, u0, 1.0F - v1,
                        light, red, green, blue, alpha);
                sphereVertex(consumer, matrix, normalMatrix, radius, phi1, theta1, u1, 1.0F - v1,
                        light, red, green, blue, alpha);
                sphereVertex(consumer, matrix, normalMatrix, radius, phi0, theta1, u1, 1.0F - v0,
                        light, red, green, blue, alpha);
            }
        }
    }

    private static void sphereVertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal,
                                     float radius, double phi, double theta, float u, float v,
                                     int light, int red, int green, int blue, int alpha) {
        float nx = (float) (Math.cos(phi) * Math.cos(theta));
        float ny = (float) Math.sin(phi);
        float nz = (float) (Math.cos(phi) * Math.sin(theta));
        consumer.vertex(matrix, nx * radius, ny * radius, nz * radius)
                .color(red, green, blue, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(normal, nx, ny, nz)
                .endVertex();
    }

    private static void renderLayer(
            PoseStack poseStack,
            VertexConsumer consumer,
            float width,
            float height,
            float rotation,
            float zOffset,
            int red,
            int green,
            int blue,
            int alpha
    ) {
        renderLayer(poseStack, consumer, width, height, rotation, zOffset, 0.0F, 0.0F, 1.0F, 1.0F,
                red, green, blue, alpha);
    }

    private static void renderLayer(
            PoseStack poseStack,
            VertexConsumer consumer,
            float width,
            float height,
            float rotation,
            float zOffset,
            float u0,
            float v0,
            float u1,
            float v1,
            int red,
            int green,
            int blue,
            int alpha
    ) {
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.0F, zOffset);
        poseStack.mulPose(Axis.ZP.rotationDegrees(rotation));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        int light = LightTexture.FULL_BRIGHT;
        vertex(consumer, matrix, normal, -width, height, u0, v0, light, red, green, blue, alpha);
        vertex(consumer, matrix, normal, -width, -height, u0, v1, light, red, green, blue, alpha);
        vertex(consumer, matrix, normal, width, -height, u1, v1, light, red, green, blue, alpha);
        vertex(consumer, matrix, normal, width, height, u1, v0, light, red, green, blue, alpha);
        poseStack.popPose();
    }

    private static ResourceLocation variantTexture(String variant) {
        return switch (variant) {
            case "great_fireball" -> GREAT_FIREBALL_TEXTURE;
            case "shuriken" -> SHARINGAN_TEXTURE;
            case "black_receiver" -> BLACK_RECEIVER_TEXTURE;
            case "suppression_seal" -> SEAL_TEXTURE;
            case "chakra_chain" -> CHAIN_TEXTURE;
            case "olive_leaf_1", "olive_leaf_2", "olive_leaf_3" -> OLIVE_LEAF_TEXTURE;
            case "healing_olive_leaf", "supreme_healing_olive_leaf" -> HEALING_OLIVE_LEAF_TEXTURE;
            case "jade_needle" -> JADE_NEEDLE_TEXTURE;
            case "steppe_wind_fang" -> STEPPE_FANG_TEXTURE;
            case "spirit_wolf" -> SPIRIT_WOLF_TEXTURE;
            case "azure_dragon" -> AZURE_DRAGON_TEXTURE;
            case "asena_celestial_orb" -> ASENA_ORB_TEXTURE;
            case "greywind_needle_1", "greywind_needle_2", "greywind_needle_3", "greywind_needle_4" -> MIST_NEEDLE_TEXTURE;
            case "mistwood_arrow", "morrigan_poison_arrow" -> MISTWOOD_ARROW_TEXTURE;
            case "moroz_needle" -> MOROZ_CRYSTAL_TEXTURE;
            case "frozen_river_echo" -> RIMEGLASS_TEXTURE;
            case "mirador_ghost" -> PRISM_TEXTURE;
            default -> IMPACT_TEXTURE;
        };
    }

    private static ResourceLocation texture(String path) {
        return ResourceLocation.tryBuild(NarutoShinobiNationsMod.MOD_ID, path);
    }

    private static float width(String variant) {
        return switch (variant) {
            case "great_fireball" -> 1.05F;
            case "black_receiver" -> 0.12F;
            case "chakra_chain" -> 0.22F;
            case "amplified_ninjutsu" -> 0.95F;
            case "olive_leaf_1", "olive_leaf_2", "olive_leaf_3" -> 0.32F;
            case "healing_olive_leaf", "supreme_healing_olive_leaf" -> 0.34F;
            case "jade_needle" -> 0.10F;
            case "steppe_wind_fang" -> 0.72F;
            case "spirit_wolf" -> 0.92F;
            case "azure_dragon" -> 1.25F;
            case "asena_celestial_orb" -> 1.18F;
            case "greywind_needle_1", "greywind_needle_2", "greywind_needle_3", "greywind_needle_4" -> 0.11F;
            case "mistwood_arrow" -> 0.16F;
            default -> 0.38F;
        };
    }

    private static float height(String variant) {
        return switch (variant) {
            case "great_fireball" -> 1.05F;
            case "black_receiver" -> 0.85F;
            case "chakra_chain" -> 0.45F;
            case "amplified_ninjutsu" -> 0.95F;
            case "olive_leaf_1", "olive_leaf_2", "olive_leaf_3" -> 0.18F;
            case "healing_olive_leaf", "supreme_healing_olive_leaf" -> 0.22F;
            case "jade_needle" -> 0.62F;
            case "steppe_wind_fang" -> 0.38F;
            case "spirit_wolf" -> 0.72F;
            case "azure_dragon" -> 0.82F;
            case "asena_celestial_orb" -> 1.18F;
            case "greywind_needle_1", "greywind_needle_2", "greywind_needle_3", "greywind_needle_4" -> 0.58F;
            case "mistwood_arrow" -> 0.95F;
            default -> 0.38F;
        };
    }

    private static float rotationSpeed(String variant) {
        return switch (variant) {
            case "shuriken" -> 38.0F;
            case "suppression_seal" -> 12.0F;
            case "olive_leaf_1", "olive_leaf_2", "olive_leaf_3" -> 24.0F;
            case "healing_olive_leaf", "supreme_healing_olive_leaf" -> 12.0F;
            case "jade_needle", "steppe_wind_fang", "spirit_wolf", "azure_dragon" -> 0.0F;
            case "greywind_needle_1", "greywind_needle_2", "greywind_needle_3", "greywind_needle_4", "mistwood_arrow" -> 0.0F;
            default -> 3.0F;
        };
    }

    @Override
    public ResourceLocation getTextureLocation(ClanProjectileEntity entity) {
        return variantTexture(entity.variant());
    }

    private static void vertex(
            VertexConsumer consumer,
            Matrix4f matrix,
            Matrix3f normal,
            float x,
            float y,
            float u,
            float v,
            int light,
            int red,
            int green,
            int blue,
            int alpha
    ) {
        consumer.vertex(matrix, x, y, 0.0F)
                .color(red, green, blue, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(normal, 0.0F, 1.0F, 0.0F)
                .endVertex();
    }
}
