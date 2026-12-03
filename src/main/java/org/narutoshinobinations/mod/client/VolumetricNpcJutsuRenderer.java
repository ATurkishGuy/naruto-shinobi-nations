package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.narutoshinobinations.mod.NinjaTechniqueProjectileEntity;
import org.narutoshinobinations.mod.NpcJutsuVisualCatalog;
import org.narutoshinobinations.mod.RosterJutsuFxEntity;

/**
 * Code-native volumetric renderer shared by all generated NPC jutsu profiles.
 * Every visible primitive has six faces and real thickness; no camera-facing
 * quad or sprite-sheet path is used here.
 */
public final class VolumetricNpcJutsuRenderer {
    private static final int SEGMENTS = 12;
    private static final ResourceLocation CROW_TEXTURE = new ResourceLocation("minecraft", "textures/block/black_concrete.png");
    private static final ResourceLocation MOON_TEXTURE = new ResourceLocation("minecraft", "textures/block/redstone_block.png");
    private static final ThreadLocal<RenderStyle> RENDER_STYLE = ThreadLocal.withInitial(
            () -> new RenderStyle(LightTexture.FULL_BRIGHT, 1.0F));

    private record RenderStyle(int packedLight, float alpha) { }

    private record Transform(float translateX, float translateY, float translateZ,
                             float rotationX, float rotationY, float rotationZ,
                             float scaleX, float scaleY, float scaleZ, float alpha) {
        private static final Transform IDENTITY = new Transform(
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                1.0F, 1.0F, 1.0F, 1.0F);
    }

    private VolumetricNpcJutsuRenderer() { }

    public static void render(RosterJutsuFxEntity effect, float partialTick,
                              PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        NpcJutsuVisualCatalog.Profile profile = NpcJutsuVisualCatalog.profile(effect.effect());
        if (effect.isCombatVisual()) {
            renderCombat(effect, profile, poseStack, buffer);
            return;
        }
        float age = effect.tickCount + partialTick;
        float progress = Mth.clamp(age / Math.max(1.0F, effect.duration()), 0.0F, 1.0F);
        NpcJutsuModelRegistry.Animation animation =
                NpcJutsuModelRegistry.animationForModel(profile.model());
        NpcJutsuModelRegistry.Presentation presentation = switch (effect.presentationRole()) {
            case RosterJutsuFxEntity.PRESENTATION_CHARGE -> NpcJutsuModelRegistry.Presentation.CHARGE;
            case RosterJutsuFxEntity.PRESENTATION_IMPACT -> NpcJutsuModelRegistry.Presentation.IMPACT;
            default -> NpcJutsuModelRegistry.Presentation.CAST;
        };
        Transform transform = evaluate(animation, presentation, age, progress);
        NpcJutsuModelRegistry.Material material = material(animation, profile.theme());
        float pulse = 1.0F + Mth.sin(age * 0.18F + profile.id() * 0.31F) * 0.028F;
        RenderType normalType = material.translucent()
                ? RenderType.entityTranslucent(profile.texture())
                : RenderType.entityCutoutNoCull(profile.texture());
        VertexConsumer consumer = buffer.getBuffer(normalType);

        poseStack.pushPose();
        orientToMotion(effect, poseStack, profile.shape() == NpcJutsuVisualCatalog.Shape.BEAM);
        applyTransform(poseStack, transform);
        float scale = profile.scale() * pulse;
        poseStack.scale(scale, scale, scale);
        int normalLight = blendLight(packedLight, material.lightMix());
        renderProfile(profile, poseStack, consumer, age, progress, false,
                normalLight, material.normalAlpha() * transform.alpha());
        poseStack.scale(material.emissiveScale(), material.emissiveScale(), material.emissiveScale());
        VertexConsumer emissive = buffer.getBuffer(
                RenderType.entityTranslucentEmissive(profile.emissiveTexture()));
        renderProfile(profile, poseStack, emissive, age, progress, true,
                LightTexture.FULL_BRIGHT, material.emissiveAlpha() * transform.alpha());
        poseStack.popPose();
    }

    private static void renderCombat(RosterJutsuFxEntity fx, NpcJutsuVisualCatalog.Profile profile,
                                     PoseStack pose, MultiBufferSource buffers) {
        var shape = fx.combatShape();
        Vec3 size = fx.combatDimensions();
        RenderStyle previous = RENDER_STYLE.get();
        RENDER_STYLE.set(new RenderStyle(LightTexture.FULL_BRIGHT, shape == org.narutoshinobinations.mod.NpcCombatMove.Shape.GUIDE ? 0.42F : 0.95F));
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(fx.combatYaw()));
        pose.mulPose(Axis.XP.rotationDegrees(fx.combatPitch()));
        pose.scale((float) size.x, (float) size.y, (float) size.z);
        VertexConsumer geometry = buffers.getBuffer(RenderType.entityTranslucent(profile.emissiveTexture()));
        switch (shape) {
            case RING -> combatRing(pose, geometry);
            case GUIDE -> {
                box(pose, geometry, -0.5F, 0, 0, 0.025F, 1, 1, 0);
                box(pose, geometry, 0.475F, 0, 0, 0.025F, 1, 1, 0);
                box(pose, geometry, -0.5F, 0, 0.99F, 1, 1, 0.01F, 0);
            }
            case RIBS -> {
                if (!NarutoNpcRenderer.renderItachiRibs(pose, buffers)) {
                    for (int rib = 0; rib < 4; rib++) {
                        float y = -0.48F + rib * 0.27F;
                        box(pose, geometry, -0.5F, y, -0.12F, 0.12F, 0.15F, 0.62F, 0);
                        box(pose, geometry, 0.38F, y, -0.12F, 0.12F, 0.15F, 0.62F, 0);
                        box(pose, geometry, -0.5F, y, 0.38F, 1, 0.15F, 0.12F, 0);
                    }
                }
            }
            case CLOUD -> {
                for (int puff = 0; puff < 5; puff++) {
                    float angle = puff * Mth.TWO_PI / 5;
                    orb(pose, geometry, Mth.cos(angle) * 0.24F - 0.22F, -0.22F, Mth.sin(angle) * 0.24F - 0.22F,
                            0.44F, 0.44F, 0.44F, 1);
                }
            }
            case MOON -> prismZ(pose, buffers.getBuffer(RenderType.entityTranslucent(MOON_TEXTURE)),
                    0.5F, 0.5F, 0.65F, 0);
            case CROWS -> renderCrows(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(CROW_TEXTURE)), fx.tickCount);
            case MIRROR -> {
                prismZ(pose, geometry, 0.5F, 0.5F, 0.45F, 0);
                prismZ(pose, buffers.getBuffer(RenderType.entityTranslucent(profile.texture())),
                        0.42F, 0.42F, 0.75F, 1);
            }
            case DISC, MODEL, BLADE -> {
                if (shape == org.narutoshinobinations.mod.NpcCombatMove.Shape.DISC) combatRing(pose, geometry);
                NpcJutsuModelRegistry.CombatModel model = NpcJutsuModelRegistry.combatModel(profile.model(), shape);
                if (model == null) {
                    if (shape == org.narutoshinobinations.mod.NpcCombatMove.Shape.DISC) {
                        cylinder(pose, geometry, -0.5F, 0, -0.5F, 1, 1, 1, 0);
                    } else {
                        box(pose, geometry, -0.5F, -0.5F,
                                shape == org.narutoshinobinations.mod.NpcCombatMove.Shape.BLADE ? 0 : -0.5F, 1, 1, 1, 0);
                    }
                } else {
                    drawFittedModel(pose, buffers.getBuffer(RenderType.entityTranslucent(profile.texture())), model, shape);
                }
            }
        }
        pose.popPose();
        RENDER_STYLE.set(previous);
    }

    private static void renderCrows(PoseStack pose, VertexConsumer consumer, int age) {
        float flight = Mth.clamp(age / 18F, 0, 1);
        for (int bird = 0; bird < 6; bird++) {
            float angle = bird * Mth.TWO_PI / 6;
            float distance = 0.10F + 0.39F * flight;
            pose.pushPose();
            pose.translate(Mth.sin(angle) * distance, (0.19F + bird * 0.055F) * flight, Mth.cos(angle) * distance);
            pose.mulPose(Axis.YP.rotation(angle));
            box(pose, consumer, -0.026F, -0.023F, -0.073F, 0.052F, 0.046F, 0.13F, 0);
            box(pose, consumer, -0.022F, 0.005F, 0.036F, 0.044F, 0.038F, 0.043F, 0);
            box(pose, consumer, -0.012F, 0.009F, 0.071F, 0.024F, 0.017F, 0.035F, 0);
            for (int side = -1; side <= 1; side += 2) {
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotation(side * Mth.sin(age * 0.95F + bird) * 0.82F));
                box(pose, consumer, side < 0 ? -0.135F : 0.02F, 0, -0.048F, 0.115F, 0.015F, 0.064F, 0);
                box(pose, consumer, side < 0 ? -0.18F : 0.125F, 0, -0.075F, 0.055F, 0.012F, 0.047F, 0);
                pose.popPose();
            }
            pose.popPose();
        }
    }

    private static void drawFittedModel(PoseStack pose, VertexConsumer consumer, NpcJutsuModelRegistry.CombatModel model,
                                        org.narutoshinobinations.mod.NpcCombatMove.Shape shape) {
        boolean blade = shape == org.narutoshinobinations.mod.NpcCombatMove.Shape.BLADE;
        boolean disc = shape == org.narutoshinobinations.mod.NpcCombatMove.Shape.DISC;
        pose.pushPose();
        if (blade) {
            pose.translate(0, 0, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(90));
        }
        var min = model.min();
        var max = model.max();
        pose.scale(1 / Math.max(0.001F, max.x - min.x), 1 / Math.max(0.001F, max.y - min.y),
                1 / Math.max(0.001F, max.z - min.z));
        pose.translate(-(min.x + max.x) / 2, disc ? -min.y : -(min.y + max.y) / 2, -(min.z + max.z) / 2);
        // Retain model shapes and pivots while removing animation that could overrun a hit boundary.
        for (NpcJutsuModelRegistry.Part part : model.parts()) {
            pose.pushPose();
            pose.translate(part.pivotX(), part.pivotY(), part.pivotZ());
            pose.mulPose(Axis.XP.rotationDegrees(part.rotationX()));
            pose.mulPose(Axis.YP.rotationDegrees(part.rotationY()));
            pose.mulPose(Axis.ZP.rotationDegrees(part.rotationZ()));
            pose.translate(-part.pivotX(), -part.pivotY(), -part.pivotZ());
            renderPrimitive(part, pose, consumer);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void combatRing(PoseStack pose, VertexConsumer consumer) {
        float radius = 0.5F;
        float inner = 0.472F;
        for (int i = 0; i < 64; i++) {
            float a = i * Mth.TWO_PI / 64, b = (i + 1) * Mth.TWO_PI / 64;
            float ax = Mth.cos(a), az = Mth.sin(a), bx = Mth.cos(b), bz = Mth.sin(b);
            PoseStack.Pose transform = pose.last();
            face(consumer, transform.pose(), transform.normal(),
                    ax * radius, 0.014F, az * radius, bx * radius, 0.014F, bz * radius,
                    bx * inner, 0.014F, bz * inner, ax * inner, 0.014F, az * inner,
                    0, 1, 0, 0.002F, 0.002F, 0.248F, 0.248F);
        }
    }

    public static void renderProjectile(NinjaTechniqueProjectileEntity projectile, float partialTick,
                                        PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        int effect = projectile.visualEffect();
        if (!NpcJutsuVisualCatalog.supports(effect)) {
            effect = NpcJutsuVisualCatalog.BASE_EFFECT;
        }
        NpcJutsuVisualCatalog.Profile profile = NpcJutsuVisualCatalog.profile(effect);
        float age = projectile.tickCount + partialTick;
        float progress = Mth.clamp(age / 12.0F, 0.0F, 1.0F);
        NpcJutsuModelRegistry.Animation animation =
                NpcJutsuModelRegistry.animationForModel(profile.model());
        NpcJutsuModelRegistry.Material material = material(animation, profile.theme());
        Transform transform = evaluate(animation, NpcJutsuModelRegistry.Presentation.CAST, age, progress);
        RenderType normalType = material.translucent()
                ? RenderType.entityTranslucent(profile.texture())
                : RenderType.entityCutoutNoCull(profile.texture());
        VertexConsumer consumer = buffer.getBuffer(normalType);
        poseStack.pushPose();
        orientAlong(projectile.getDeltaMovement(), poseStack);
        float styleScale = switch (projectile.style()) {
            case "great_fireball", "toad_flame" -> 1.85F;
            case "rasenshuriken", "susanoo_arrow" -> 1.45F;
            case "hair_needle", "weapon", "puppet_needle" -> 0.55F;
            default -> 0.92F;
        };
        float pulse = 1.0F + Mth.sin(age * 0.32F) * 0.06F;
        applyTransform(poseStack, transform);
        poseStack.scale(profile.scale() * styleScale * pulse,
                profile.scale() * styleScale * pulse,
                profile.scale() * styleScale * pulse);
        renderProfile(profile, poseStack, consumer, age, progress, false,
                blendLight(packedLight, material.lightMix()), material.normalAlpha() * transform.alpha());
        poseStack.scale(material.emissiveScale(), material.emissiveScale(), material.emissiveScale());
        VertexConsumer emissive = buffer.getBuffer(
                RenderType.entityTranslucentEmissive(profile.emissiveTexture()));
        renderProfile(profile, poseStack, emissive, age, progress, true,
                LightTexture.FULL_BRIGHT, material.emissiveAlpha() * transform.alpha());
        NpcJutsuModelRegistry.Trail trail = animation == null
                ? new NpcJutsuModelRegistry.Trail(0, 0.0F) : animation.trail();
        for (int copy = 1; copy <= trail.copies(); copy++) {
            poseStack.pushPose();
            poseStack.translate(0.0F, 0.0F, -trail.spacing() * copy);
            float fade = (1.0F - copy / (trail.copies() + 1.0F)) * 0.48F;
            float taper = 1.0F - copy * 0.10F;
            poseStack.scale(taper, taper, taper);
            renderProfile(profile, poseStack, emissive, age - copy * 0.7F, progress, true,
                    LightTexture.FULL_BRIGHT, material.emissiveAlpha() * fade);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private static void renderProfile(NpcJutsuVisualCatalog.Profile profile, PoseStack poseStack,
                                      VertexConsumer consumer, float age, float progress,
                                      boolean emissivePass, int packedLight, float alpha) {
        RenderStyle previous = RENDER_STYLE.get();
        RENDER_STYLE.set(new RenderStyle(packedLight, Mth.clamp(alpha, 0.0F, 1.0F)));
        NpcJutsuModelRegistry.Model model = NpcJutsuModelRegistry.get(profile.model());
        if (model == null || model.parts().isEmpty()) {
            renderShape(profile.shape(), poseStack, consumer, age, progress, profile.id());
            RENDER_STYLE.set(previous);
            return;
        }

        poseStack.pushPose();
        poseStack.translate(model.offsetX(), model.offsetY(), model.offsetZ());
        poseStack.mulPose(Axis.XP.rotationDegrees(model.rotationX()));
        poseStack.mulPose(Axis.YP.rotationDegrees(model.rotationY()));
        poseStack.mulPose(Axis.ZP.rotationDegrees(model.rotationZ()));
        poseStack.scale(model.scale(), model.scale(), model.scale());
        for (NpcJutsuModelRegistry.Part part : model.parts()) {
            if (part.emissiveOnly() && !emissivePass) continue;
            renderPart(part, poseStack, consumer, age, progress);
        }
        poseStack.popPose();
        RENDER_STYLE.set(previous);
    }

    private static void renderPart(NpcJutsuModelRegistry.Part part, PoseStack poseStack,
                                   VertexConsumer consumer, float age, float progress) {
        if (progress + 1.0E-4F < part.birth() || progress - 1.0E-4F > part.death()) return;
        float span = Math.max(0.001F, part.death() - part.birth());
        float localProgress = Mth.clamp((progress - part.birth()) / span, 0.0F, 1.0F);
        float fadeIn = part.fadeIn() <= 0.0F ? 1.0F : Mth.clamp(localProgress / part.fadeIn(), 0.0F, 1.0F);
        float fadeOut = part.fadeOut() <= 0.0F ? 1.0F
                : Mth.clamp((1.0F - localProgress) / part.fadeOut(), 0.0F, 1.0F);
        RenderStyle previous = RENDER_STYLE.get();
        RENDER_STYLE.set(new RenderStyle(previous.packedLight(), previous.alpha() * Math.min(fadeIn, fadeOut)));
        poseStack.pushPose();
        poseStack.translate(part.pivotX(), part.pivotY(), part.pivotZ());
        applyMotion(part, poseStack, age, localProgress);
        poseStack.mulPose(Axis.XP.rotationDegrees(part.rotationX()));
        poseStack.mulPose(Axis.YP.rotationDegrees(part.rotationY()));
        poseStack.mulPose(Axis.ZP.rotationDegrees(part.rotationZ()));
        poseStack.translate(-part.pivotX(), -part.pivotY(), -part.pivotZ());
        renderPrimitive(part, poseStack, consumer);
        poseStack.popPose();
        RENDER_STYLE.set(previous);
    }

    private static void renderPrimitive(NpcJutsuModelRegistry.Part part, PoseStack poseStack,
                                        VertexConsumer consumer) {
        switch (part.primitive()) {
            case ORB -> orb(poseStack, consumer, part.x(), part.y(), part.z(),
                    part.width(), part.height(), part.depth(), part.tile());
            case SPIKE -> spike(poseStack, consumer, part.x(), part.y(), part.z(),
                    part.width(), part.height(), part.depth(), part.tile());
            case CYLINDER -> cylinder(poseStack, consumer, part.x(), part.y(), part.z(),
                    part.width(), part.height(), part.depth(), part.tile());
            default -> box(poseStack, consumer, part.x(), part.y(), part.z(),
                    part.width(), part.height(), part.depth(), part.tile());
        }
    }

    /** A faceted, genuinely volumetric core instead of one flat-looking cube. */
    private static void orb(PoseStack poseStack, VertexConsumer consumer,
                            float x, float y, float z, float width, float height, float depth, int tile) {
        float centerX = x + width * 0.5F;
        float centerY = y + height * 0.5F;
        float centerZ = z + depth * 0.5F;
        float radius = Math.max(0.02F, Math.max(width, Math.max(height, depth)) * 0.5F);
        poseStack.pushPose();
        poseStack.translate(centerX, centerY, centerZ);
        poseStack.mulPose(Axis.YP.rotationDegrees(45.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(35.0F));
        box(poseStack, consumer, -radius * 0.74F, -radius * 0.74F, -radius * 0.74F,
                radius * 1.48F, radius * 1.48F, radius * 1.48F, tile);
        poseStack.mulPose(Axis.ZP.rotationDegrees(45.0F));
        box(poseStack, consumer, -radius * 0.56F, -radius * 0.56F, -radius * 0.56F,
                radius * 1.12F, radius * 1.12F, radius * 1.12F, (tile + 1) & 15);
        poseStack.popPose();
    }

    /** Four-sided tapered volume used by needles, horns, impact shards and stone splinters. */
    private static void spike(PoseStack poseStack, VertexConsumer consumer,
                              float x, float y, float z, float width, float height, float depth, int tile) {
        float centerX = x + width * 0.5F;
        float centerY = y + height * 0.5F;
        float centerZ = z + depth * 0.5F;
        poseStack.pushPose();
        poseStack.translate(centerX, centerY, centerZ);
        if (height >= width && height >= depth) {
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            pyramidZ(poseStack, consumer, width * 0.5F, depth * 0.5F, height, tile);
        } else if (width >= depth) {
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            pyramidZ(poseStack, consumer, height * 0.5F, depth * 0.5F, width, tile);
        } else {
            pyramidZ(poseStack, consumer, width * 0.5F, height * 0.5F, depth, tile);
        }
        poseStack.popPose();
    }

    private static void cylinder(PoseStack poseStack, VertexConsumer consumer,
                                 float x, float y, float z, float width, float height, float depth, int tile) {
        float centerX = x + width * 0.5F;
        float centerY = y + height * 0.5F;
        float centerZ = z + depth * 0.5F;
        poseStack.pushPose();
        poseStack.translate(centerX, centerY, centerZ);
        if (height >= width && height >= depth) {
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            prismZ(poseStack, consumer, width * 0.5F, depth * 0.5F, height, tile);
        } else if (width >= depth) {
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            prismZ(poseStack, consumer, height * 0.5F, depth * 0.5F, width, tile);
        } else {
            prismZ(poseStack, consumer, width * 0.5F, height * 0.5F, depth, tile);
        }
        poseStack.popPose();
    }

    private static void pyramidZ(PoseStack poseStack, VertexConsumer consumer,
                                 float radiusX, float radiusY, float length, int tile) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        float z0 = -length * 0.5F;
        float z1 = length * 0.5F;
        float u0 = (tile & 3) * 0.25F + 0.002F;
        float u1 = u0 + 0.246F;
        float v0 = ((tile >> 2) & 3) * 0.25F + 0.002F;
        float v1 = v0 + 0.246F;
        face(consumer, matrix, normal, -radiusX, -radiusY, z0, radiusX, -radiusY, z0,
                radiusX, radiusY, z0, -radiusX, radiusY, z0, 0, 0, -1, u0, v0, u1, v1);
        triangle(consumer, matrix, normal, -radiusX, -radiusY, z0, radiusX, -radiusY, z0,
                0, 0, z1, 0, -1, 1, u0, v0, u1, v1);
        triangle(consumer, matrix, normal, radiusX, -radiusY, z0, radiusX, radiusY, z0,
                0, 0, z1, 1, 0, 1, u0, v0, u1, v1);
        triangle(consumer, matrix, normal, radiusX, radiusY, z0, -radiusX, radiusY, z0,
                0, 0, z1, 0, 1, 1, u0, v0, u1, v1);
        triangle(consumer, matrix, normal, -radiusX, radiusY, z0, -radiusX, -radiusY, z0,
                0, 0, z1, -1, 0, 1, u0, v0, u1, v1);
    }

    private static void prismZ(PoseStack poseStack, VertexConsumer consumer,
                               float radiusX, float radiusY, float length, int tile) {
        final int sides = 8;
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        float z0 = -length * 0.5F;
        float z1 = length * 0.5F;
        float u0 = (tile & 3) * 0.25F + 0.002F;
        float u1 = u0 + 0.246F;
        float v0 = ((tile >> 2) & 3) * 0.25F + 0.002F;
        float v1 = v0 + 0.246F;
        for (int side = 0; side < sides; side++) {
            float first = side * Mth.TWO_PI / sides;
            float second = (side + 1) * Mth.TWO_PI / sides;
            float ax = Mth.cos(first) * radiusX;
            float ay = Mth.sin(first) * radiusY;
            float bx = Mth.cos(second) * radiusX;
            float by = Mth.sin(second) * radiusY;
            float nx = Mth.cos(first + (second - first) * 0.5F);
            float ny = Mth.sin(first + (second - first) * 0.5F);
            face(consumer, matrix, normal, ax, ay, z0, bx, by, z0, bx, by, z1, ax, ay, z1,
                    nx, ny, 0, u0, v0, u1, v1);
            triangle(consumer, matrix, normal, 0, 0, z0, bx, by, z0, ax, ay, z0,
                    0, 0, -1, u0, v0, u1, v1);
            triangle(consumer, matrix, normal, 0, 0, z1, ax, ay, z1, bx, by, z1,
                    0, 0, 1, u0, v0, u1, v1);
        }
    }

    private static NpcJutsuModelRegistry.Material material(NpcJutsuModelRegistry.Animation animation,
                                                            NpcJutsuVisualCatalog.Theme theme) {
        if (animation != null) return animation.material();
        boolean translucent = switch (theme) {
            case EARTH, WOOD, SAND, WEAPON, INSECT, CLAY -> false;
            default -> true;
        };
        return new NpcJutsuModelRegistry.Material(translucent, translucent ? 0.90F : 1.0F,
                0.68F, 1.012F, translucent ? 0.24F : 0.08F);
    }

    private static Transform evaluate(NpcJutsuModelRegistry.Animation animation,
                                      NpcJutsuModelRegistry.Presentation presentation,
                                      float age, float progress) {
        if (animation == null) return Transform.IDENTITY;
        NpcJutsuModelRegistry.Clip clip = animation.clip(presentation);
        if (clip == null || clip.keyframes().isEmpty()) return Transform.IDENTITY;
        float time = clip.loop()
                ? (age % clip.duration()) / clip.duration()
                : Mth.clamp(progress, 0.0F, 1.0F);
        NpcJutsuModelRegistry.Keyframe left = clip.keyframes().get(0);
        NpcJutsuModelRegistry.Keyframe right = clip.keyframes().get(clip.keyframes().size() - 1);
        for (int index = 1; index < clip.keyframes().size(); index++) {
            NpcJutsuModelRegistry.Keyframe candidate = clip.keyframes().get(index);
            if (time <= candidate.time()) {
                right = candidate;
                left = clip.keyframes().get(index - 1);
                break;
            }
        }
        float span = Math.max(1.0E-5F, right.time() - left.time());
        float local = ease(Mth.clamp((time - left.time()) / span, 0.0F, 1.0F), clip.easing());
        return new Transform(
                Mth.lerp(local, left.translateX(), right.translateX()),
                Mth.lerp(local, left.translateY(), right.translateY()),
                Mth.lerp(local, left.translateZ(), right.translateZ()),
                Mth.lerp(local, left.rotationX(), right.rotationX()),
                Mth.lerp(local, left.rotationY(), right.rotationY()),
                Mth.lerp(local, left.rotationZ(), right.rotationZ()),
                Mth.lerp(local, left.scaleX(), right.scaleX()),
                Mth.lerp(local, left.scaleY(), right.scaleY()),
                Mth.lerp(local, left.scaleZ(), right.scaleZ()),
                Mth.lerp(local, left.alpha(), right.alpha()));
    }

    private static float ease(float value, NpcJutsuModelRegistry.Easing easing) {
        return switch (easing) {
            case EASE_IN -> value * value;
            case EASE_OUT -> 1.0F - (1.0F - value) * (1.0F - value);
            case EASE_IN_OUT -> value < 0.5F ? 2.0F * value * value
                    : 1.0F - (float) Math.pow(-2.0F * value + 2.0F, 2.0D) * 0.5F;
            case BACK_OUT -> {
                float shifted = value - 1.0F;
                yield 1.0F + 2.70158F * shifted * shifted * shifted + 1.70158F * shifted * shifted;
            }
            default -> value;
        };
    }

    private static void applyTransform(PoseStack poseStack, Transform transform) {
        poseStack.translate(transform.translateX(), transform.translateY(), transform.translateZ());
        poseStack.mulPose(Axis.XP.rotationDegrees(transform.rotationX()));
        poseStack.mulPose(Axis.YP.rotationDegrees(transform.rotationY()));
        poseStack.mulPose(Axis.ZP.rotationDegrees(transform.rotationZ()));
        poseStack.scale(transform.scaleX(), transform.scaleY(), transform.scaleZ());
    }

    private static int blendLight(int packedLight, float mix) {
        int block = Math.round(Mth.lerp(mix, LightTexture.block(packedLight), 15.0F));
        int sky = Math.round(Mth.lerp(mix, LightTexture.sky(packedLight), 15.0F));
        return LightTexture.pack(block, sky);
    }

    private static void applyMotion(NpcJutsuModelRegistry.Part part, PoseStack poseStack,
                                    float age, float progress) {
        float oscillation = Mth.sin(age * part.speed() * 0.1F + part.phase());
        float angle = age * part.speed() + part.phase() * Mth.RAD_TO_DEG;
        float amplitude = part.amplitude();
        switch (part.motion()) {
            case STATIC -> { }
            case SPIN_X -> poseStack.mulPose(Axis.XP.rotationDegrees(angle));
            case SPIN_Y -> poseStack.mulPose(Axis.YP.rotationDegrees(angle));
            case SPIN_Z -> poseStack.mulPose(Axis.ZP.rotationDegrees(angle));
            case SWAY_X -> poseStack.mulPose(Axis.XP.rotationDegrees(oscillation * amplitude));
            case SWAY_Y -> poseStack.mulPose(Axis.YP.rotationDegrees(oscillation * amplitude));
            case SWAY_Z -> poseStack.mulPose(Axis.ZP.rotationDegrees(oscillation * amplitude));
            case BOB_X -> poseStack.translate(oscillation * amplitude, 0.0F, 0.0F);
            case BOB_Y -> poseStack.translate(0.0F, oscillation * amplitude, 0.0F);
            case BOB_Z -> poseStack.translate(0.0F, 0.0F, oscillation * amplitude);
            case PULSE -> {
                float pulse = Math.max(0.05F, 1.0F + oscillation * amplitude);
                poseStack.scale(pulse, pulse, pulse);
            }
            case GROW -> {
                float growth = Mth.clamp(progress * Math.max(1.0F, part.speed()), 0.02F, 1.0F);
                poseStack.scale(growth, growth, growth);
            }
            case EXTEND_X -> poseStack.scale(Mth.clamp(progress * part.speed(), 0.02F, 1.0F), 1.0F, 1.0F);
            case EXTEND_Y -> poseStack.scale(1.0F, Mth.clamp(progress * part.speed(), 0.02F, 1.0F), 1.0F);
            case EXTEND_Z -> poseStack.scale(1.0F, 1.0F, Mth.clamp(progress * part.speed(), 0.02F, 1.0F));
            case ORBIT_Y -> poseStack.mulPose(Axis.YP.rotationDegrees(angle));
            case FLICKER -> {
                float flicker = 0.82F + Math.abs(oscillation) * Math.max(0.08F, amplitude);
                poseStack.scale(flicker, flicker, flicker);
            }
        }
    }

    private static void renderShape(NpcJutsuVisualCatalog.Shape shape, PoseStack poseStack,
                                    VertexConsumer consumer, float age, float progress, int seed) {
        switch (shape) {
            case PROJECTILE -> renderProjectileBody(poseStack, consumer, age, seed);
            case BEAM -> renderBeam(poseStack, consumer, age, progress, seed);
            case AREA -> renderArea(poseStack, consumer, age, progress, seed);
            case BARRIER -> renderBarrier(poseStack, consumer, age, progress, seed);
            case SUMMON -> renderSummon(poseStack, consumer, age, seed);
            case FORM -> renderForm(poseStack, consumer, age, seed);
            case COMBO -> renderCombo(poseStack, consumer, age, progress, seed);
            case STATUS -> renderStatus(poseStack, consumer, age, seed);
            case TRAP -> renderTrap(poseStack, consumer, age, progress, seed);
            case TELEPORT -> renderTeleport(poseStack, consumer, age, progress, seed);
        }
    }

    private static void renderProjectileBody(PoseStack poseStack, VertexConsumer consumer, float age, int seed) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(age * (7.0F + seed % 5)));
        box(poseStack, consumer, -0.42F, -0.42F, -0.42F, 0.84F, 0.84F, 0.84F, 0);
        box(poseStack, consumer, -0.29F, -0.29F, -0.78F, 0.58F, 0.58F, 1.56F, 1);
        for (int i = 0; i < 4; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(i * 90.0F + age * 5.0F));
            box(poseStack, consumer, -0.08F, 0.35F, -0.58F, 0.16F, 0.62F, 1.16F, 2);
            poseStack.popPose();
        }
        for (int i = 0; i < 3; i++) {
            poseStack.pushPose();
            poseStack.translate(0.0F, 0.0F, 0.45F + i * 0.32F);
            ringXY(poseStack, consumer, 0.58F - i * 0.09F, 0.10F, 3);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private static void renderBeam(PoseStack poseStack, VertexConsumer consumer,
                                   float age, float progress, int seed) {
        float length = 3.0F + progress * 5.0F;
        box(poseStack, consumer, -0.18F, -0.18F, 0.0F, 0.36F, 0.36F, length, 1);
        box(poseStack, consumer, -0.34F, -0.08F, 0.0F, 0.68F, 0.16F, length, 0);
        for (int i = 0; i < 7; i++) {
            poseStack.pushPose();
            poseStack.translate(0.0F, 0.0F, 0.45F + i * length / 7.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(age * 6.0F + i * 31.0F + seed));
            ringXY(poseStack, consumer, 0.46F + (i % 2) * 0.12F, 0.09F, 2);
            poseStack.popPose();
        }
        box(poseStack, consumer, -0.62F, -0.62F, length - 0.18F, 1.24F, 1.24F, 0.55F, 3);
    }

    private static void renderArea(PoseStack poseStack, VertexConsumer consumer,
                                   float age, float progress, int seed) {
        float radius = 2.2F + progress * 1.8F;
        ringXZ(poseStack, consumer, radius, 0.18F, 0.22F, 0);
        ringXZ(poseStack, consumer, radius * 0.62F, 0.12F, 0.15F, 1);
        for (int i = 0; i < SEGMENTS; i++) {
            float angle = (float) (Math.PI * 2.0D * i / SEGMENTS);
            float wave = 0.45F + (Mth.sin(age * 0.16F + i + seed * 0.03F) + 1.0F) * 0.55F;
            poseStack.pushPose();
            poseStack.translate(Mth.cos(angle) * radius * 0.78F, 0.0F, Mth.sin(angle) * radius * 0.78F);
            box(poseStack, consumer, -0.14F, 0.0F, -0.14F, 0.28F, wave * 2.2F, 0.28F, 2 + i % 2);
            poseStack.popPose();
        }
    }

    private static void renderBarrier(PoseStack poseStack, VertexConsumer consumer,
                                      float age, float progress, int seed) {
        float growth = Mth.clamp(progress * 5.0F, 0.0F, 1.0F);
        ringXZ(poseStack, consumer, 3.0F * growth, 0.22F, 0.28F, 3);
        for (int layer = 0; layer < 6; layer++) {
            float t = layer / 5.0F;
            float radius = Mth.cos(t * (float) (Math.PI * 0.5D)) * 3.0F * growth;
            poseStack.pushPose();
            poseStack.translate(0.0F, t * 3.2F * growth, 0.0F);
            ringXZ(poseStack, consumer, Math.max(0.22F, radius), 0.12F, 0.16F, layer & 3);
            poseStack.popPose();
        }
        for (int i = 0; i < 8; i++) {
            float angle = i * 45.0F;
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(angle));
            poseStack.mulPose(Axis.XP.rotationDegrees(-43.0F));
            box(poseStack, consumer, -0.09F, 0.0F, 0.0F, 0.18F, 0.18F, 4.35F * growth, 1);
            poseStack.popPose();
        }
    }

    private static void renderSummon(PoseStack poseStack, VertexConsumer consumer, float age, int seed) {
        float sway = Mth.sin(age * 0.10F + seed) * 0.22F;
        for (int i = 0; i < 10; i++) {
            poseStack.pushPose();
            float z = -2.8F + i * 0.58F;
            poseStack.translate(Mth.sin(i * 0.58F + age * 0.08F) * 0.32F, 0.45F + Mth.sin(i * 0.44F) * 0.3F, z);
            poseStack.mulPose(Axis.YP.rotationDegrees(sway * 25.0F));
            float size = 0.74F - i * 0.035F;
            box(poseStack, consumer, -size * 0.5F, -size * 0.5F, -size * 0.5F, size, size, size, i & 3);
            if (i == 2 || i == 7) {
                box(poseStack, consumer, -0.52F, -0.82F, -0.18F, 0.22F, 0.72F, 0.28F, 2);
                box(poseStack, consumer, 0.30F, -0.82F, -0.18F, 0.22F, 0.72F, 0.28F, 2);
            }
            poseStack.popPose();
        }
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.68F, -3.25F);
        box(poseStack, consumer, -0.58F, -0.45F, -0.62F, 1.16F, 0.90F, 1.24F, 1);
        box(poseStack, consumer, -0.46F, -0.15F, -0.98F, 0.92F, 0.34F, 0.52F, 0);
        box(poseStack, consumer, -0.48F, 0.38F, -0.35F, 0.15F, 0.72F, 0.15F, 3);
        box(poseStack, consumer, 0.33F, 0.38F, -0.35F, 0.15F, 0.72F, 0.15F, 3);
        poseStack.popPose();
    }

    private static void renderForm(PoseStack poseStack, VertexConsumer consumer, float age, int seed) {
        float breathe = Mth.sin(age * 0.12F) * 0.04F;
        poseStack.pushPose();
        poseStack.scale(1.0F + breathe, 1.0F + breathe, 1.0F + breathe);
        // Hollow rib cage and articulated armor pieces around the linked body.
        for (int i = 0; i < 5; i++) {
            poseStack.pushPose();
            poseStack.translate(0.0F, -0.65F + i * 0.30F, 0.0F);
            ringXZ(poseStack, consumer, 0.72F - i * 0.035F, 0.10F, 0.13F, i & 3);
            poseStack.popPose();
        }
        box(poseStack, consumer, -0.55F, 0.82F, -0.45F, 1.10F, 0.72F, 0.90F, 1);
        box(poseStack, consumer, -0.96F, 0.10F, -0.26F, 0.30F, 1.05F, 0.52F, 2);
        box(poseStack, consumer, 0.66F, 0.10F, -0.26F, 0.30F, 1.05F, 0.52F, 2);
        box(poseStack, consumer, -0.42F, 1.48F, -0.34F, 0.14F, 0.62F, 0.18F, 3);
        box(poseStack, consumer, 0.28F, 1.48F, -0.34F, 0.14F, 0.62F, 0.18F, 3);
        poseStack.popPose();
    }

    private static void renderCombo(PoseStack poseStack, VertexConsumer consumer,
                                    float age, float progress, int seed) {
        int active = Math.min(5, (int) (progress * 7.0F));
        for (int i = 0; i <= active; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(i * 67.0F + seed * 11.0F));
            poseStack.translate(0.0F, -0.55F + i * 0.28F, 0.55F + i * 0.23F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(age * 4.0F + i * 28.0F));
            box(poseStack, consumer, -0.42F, -0.10F, -0.12F, 0.84F, 0.20F, 0.24F, i & 3);
            poseStack.popPose();
        }
        box(poseStack, consumer, -0.34F, -0.34F, -0.34F, 0.68F, 0.68F, 0.68F, 1);
    }

    private static void renderStatus(PoseStack poseStack, VertexConsumer consumer, float age, int seed) {
        float tighten = 1.0F - (Mth.sin(age * 0.09F) + 1.0F) * 0.04F;
        poseStack.scale(tighten, 1.0F, tighten);
        ringXZ(poseStack, consumer, 1.25F, 0.12F, 0.13F, 0);
        poseStack.pushPose();
        poseStack.translate(0.0F, 2.35F, 0.0F);
        ringXZ(poseStack, consumer, 1.25F, 0.12F, 0.13F, 1);
        poseStack.popPose();
        for (int i = 0; i < 8; i++) {
            float a = (float) (Math.PI * 2.0D * i / 8.0D);
            poseStack.pushPose();
            poseStack.translate(Mth.cos(a) * 1.25F, 0.0F, Mth.sin(a) * 1.25F);
            box(poseStack, consumer, -0.08F, 0.0F, -0.08F, 0.16F, 2.35F, 0.16F, 2 + (i & 1));
            poseStack.popPose();
        }
    }

    private static void renderTrap(PoseStack poseStack, VertexConsumer consumer,
                                   float age, float progress, int seed) {
        ringXZ(poseStack, consumer, 2.0F, 0.34F, 0.28F, 0);
        ringXZ(poseStack, consumer, 1.15F, 0.22F, 0.18F, 1);
        float raised = Mth.clamp(progress * 6.0F, 0.0F, 1.0F);
        for (int i = 0; i < 8; i++) {
            float a = (float) (Math.PI * 2.0D * i / 8.0D);
            poseStack.pushPose();
            poseStack.translate(Mth.cos(a) * 1.48F, 0.0F, Mth.sin(a) * 1.48F);
            poseStack.mulPose(Axis.YP.rotationDegrees(-i * 45.0F));
            box(poseStack, consumer, -0.13F, 0.0F, -0.13F, 0.26F, 0.28F + raised * 1.15F, 0.26F, 2);
            poseStack.popPose();
        }
        box(poseStack, consumer, -0.42F, 0.05F, -0.42F, 0.84F, 0.22F, 0.84F, 3);
    }

    private static void renderTeleport(PoseStack poseStack, VertexConsumer consumer,
                                       float age, float progress, int seed) {
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 4.0F));
        for (int i = 0; i < 4; i++) {
            poseStack.pushPose();
            poseStack.translate(0.0F, 0.0F, (i - 1.5F) * 0.35F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(i * 29.0F + age * (3.0F + i)));
            ringXY(poseStack, consumer, 1.25F - i * 0.17F, 0.10F, i & 3);
            poseStack.popPose();
        }
        for (int i = 0; i < 6; i++) {
            float a = age * 0.12F + i * (float) (Math.PI * 2.0D) / 6.0F;
            poseStack.pushPose();
            poseStack.translate(Mth.cos(a) * 1.6F, Mth.sin(a * 1.7F) * 0.7F, Mth.sin(a) * 1.6F);
            box(poseStack, consumer, -0.10F, -0.10F, -0.10F, 0.20F, 0.20F, 0.20F, i & 3);
            poseStack.popPose();
        }
    }

    private static void ringXZ(PoseStack poseStack, VertexConsumer consumer,
                               float radius, float width, float height, int tile) {
        float segmentLength = (float) (Math.PI * 2.0D * radius / SEGMENTS) * 0.86F;
        for (int i = 0; i < SEGMENTS; i++) {
            float degrees = i * (360.0F / SEGMENTS);
            float radians = degrees * (float) (Math.PI / 180.0D);
            poseStack.pushPose();
            poseStack.translate(Mth.cos(radians) * radius, 0.0F, Mth.sin(radians) * radius);
            poseStack.mulPose(Axis.YP.rotationDegrees(-degrees));
            box(poseStack, consumer, -width * 0.5F, -height * 0.5F, -segmentLength * 0.5F,
                    width, height, segmentLength, tile);
            poseStack.popPose();
        }
    }

    private static void ringXY(PoseStack poseStack, VertexConsumer consumer,
                               float radius, float width, int tile) {
        float segmentLength = (float) (Math.PI * 2.0D * radius / SEGMENTS) * 0.86F;
        for (int i = 0; i < SEGMENTS; i++) {
            float degrees = i * (360.0F / SEGMENTS);
            float radians = degrees * (float) (Math.PI / 180.0D);
            poseStack.pushPose();
            poseStack.translate(Mth.cos(radians) * radius, Mth.sin(radians) * radius, 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(degrees));
            box(poseStack, consumer, -segmentLength * 0.5F, -width * 0.5F, -width * 0.5F,
                    segmentLength, width, width, tile);
            poseStack.popPose();
        }
    }

    private static void orientToMotion(RosterJutsuFxEntity effect, PoseStack poseStack, boolean directional) {
        Vec3 motion = effect.getDeltaMovement();
        if (directional && motion.lengthSqr() > 1.0E-5D) {
            orientAlong(motion, poseStack);
            return;
        }
        Entity linked = effect.linkedEntity();
        if (linked != null) poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - linked.getYRot()));
    }

    private static void orientAlong(Vec3 motion, PoseStack poseStack) {
        if (motion.lengthSqr() < 1.0E-6D) return;
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        float yaw = (float) Math.toDegrees(Math.atan2(-motion.x, motion.z));
        float pitch = (float) Math.toDegrees(Math.atan2(motion.y, horizontal));
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
    }

    private static void box(PoseStack poseStack, VertexConsumer consumer,
                            float x, float y, float z, float width, float height, float depth, int tile) {
        float x1 = x + width, y1 = y + height, z1 = z + depth;
        float u0 = (tile & 3) * 0.25F + 0.002F;
        float u1 = u0 + 0.246F;
        float v0 = ((tile >> 2) & 3) * 0.25F + 0.002F;
        float v1 = v0 + 0.246F;
        PoseStack.Pose pose = poseStack.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        face(consumer, m, n, x, y, z1, x1, y, z1, x1, y1, z1, x, y1, z1, 0, 0, 1, u0, v0, u1, v1);
        face(consumer, m, n, x1, y, z, x, y, z, x, y1, z, x1, y1, z, 0, 0, -1, u0, v0, u1, v1);
        face(consumer, m, n, x, y, z, x, y, z1, x, y1, z1, x, y1, z, -1, 0, 0, u0, v0, u1, v1);
        face(consumer, m, n, x1, y, z1, x1, y, z, x1, y1, z, x1, y1, z1, 1, 0, 0, u0, v0, u1, v1);
        face(consumer, m, n, x, y1, z1, x1, y1, z1, x1, y1, z, x, y1, z, 0, 1, 0, u0, v0, u1, v1);
        face(consumer, m, n, x, y, z, x1, y, z, x1, y, z1, x, y, z1, 0, -1, 0, u0, v0, u1, v1);
    }

    private static void face(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             float nx, float ny, float nz, float u0, float v0, float u1, float v1) {
        vertex(consumer, matrix, normal, ax, ay, az, nx, ny, nz, u0, v1);
        vertex(consumer, matrix, normal, bx, by, bz, nx, ny, nz, u1, v1);
        vertex(consumer, matrix, normal, cx, cy, cz, nx, ny, nz, u1, v0);
        vertex(consumer, matrix, normal, dx, dy, dz, nx, ny, nz, u0, v0);
    }

    private static void triangle(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal,
                                 float ax, float ay, float az, float bx, float by, float bz,
                                 float cx, float cy, float cz, float nx, float ny, float nz,
                                 float u0, float v0, float u1, float v1) {
        vertex(consumer, matrix, normal, ax, ay, az, nx, ny, nz, u0, v1);
        vertex(consumer, matrix, normal, bx, by, bz, nx, ny, nz, u1, v1);
        vertex(consumer, matrix, normal, cx, cy, cz, nx, ny, nz, (u0 + u1) * 0.5F, v0);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal,
                               float x, float y, float z, float nx, float ny, float nz, float u, float v) {
        RenderStyle style = RENDER_STYLE.get();
        consumer.vertex(matrix, x, y, z)
                .color(255, 255, 255, Mth.clamp(Math.round(style.alpha() * 255.0F), 0, 255))
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(style.packedLight())
                .normal(normal, nx, ny, nz)
                .endVertex();
    }
}
