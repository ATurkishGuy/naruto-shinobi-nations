package org.narutoshinobinations.mod.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.ShinobiArmorItem;
import org.narutoshinobinations.mod.ShinobiArmorSet;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

/** Draws a shinobi armor set: geo/armor/[set].geo.json, textures/armor/[set].png and the shared cloth animations. */
public final class ShinobiArmorRenderer extends GeoArmorRenderer<ShinobiArmorItem> {
    private static final ResourceLocation ANIMATIONS = new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "animations/armor/armor.animation.json");

    private ShinobiArmorRenderer(ShinobiArmorSet set) {
        super(new GeoModel<>() {
            private final ResourceLocation model = new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "geo/armor/" + set.key() + ".geo.json");
            private final ResourceLocation texture = new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "textures/armor/" + set.key() + ".png");

            @Override public ResourceLocation getModelResource(ShinobiArmorItem item) { return model; }
            @Override public ResourceLocation getTextureResource(ShinobiArmorItem item) { return texture; }
            @Override public ResourceLocation getAnimationResource(ShinobiArmorItem item) { return ANIMATIONS; }
        });
    }

    private static final java.util.Map<ShinobiArmorSet, ShinobiArmorRenderer> FOR_NPCS = new java.util.EnumMap<>(ShinobiArmorSet.class);

    /**
     * Draws one part of a piece (armorHead, armorBody, armorRightArm...) where the pose stands: on an NPC limb's bone,
     * whose turn the pose already carries. Armor cubes are in the same model space as the shinobi model, so nothing
     * is moved or scaled: the piece sits on the limb and turns with it.
     */
    public static void renderPart(com.mojang.blaze3d.vertex.PoseStack pose, ShinobiArmorItem item, String part,
                                  net.minecraft.client.renderer.MultiBufferSource buffers, int light, int overlay) {
        ShinobiArmorRenderer renderer = FOR_NPCS.computeIfAbsent(item.set(), ShinobiArmorRenderer::new);
        software.bernie.geckolib.cache.object.BakedGeoModel model = renderer.getGeoModel().getBakedModel(renderer.getGeoModel().getModelResource(item));
        software.bernie.geckolib.cache.object.GeoBone bone = model.getBone(part).orElse(null);
        if (bone == null) return;
        com.mojang.blaze3d.vertex.VertexConsumer buffer = buffers.getBuffer(net.minecraft.client.renderer.RenderType.armorCutoutNoCull(
                renderer.getGeoModel().getTextureResource(item)));
        drawBone(renderer, pose, bone, buffer, light, overlay, true);
    }

    /** The bone's cubes and its cloth bones under it (those keep their own sway), visible or not for the wearer's renderer. */
    private static void drawBone(ShinobiArmorRenderer renderer, com.mojang.blaze3d.vertex.PoseStack pose, software.bernie.geckolib.cache.object.GeoBone bone,
                                 com.mojang.blaze3d.vertex.VertexConsumer buffer, int light, int overlay, boolean top) {
        pose.pushPose();
        if (!top) software.bernie.geckolib.util.RenderUtils.prepMatrixForBone(pose, bone);
        for (software.bernie.geckolib.cache.object.GeoCube cube : bone.getCubes()) {
            pose.pushPose();
            renderer.renderCube(pose, cube, buffer, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
            pose.popPose();
        }
        for (software.bernie.geckolib.cache.object.GeoBone child : bone.getChildBones()) drawBone(renderer, pose, child, buffer, light, overlay, false);
        pose.popPose();
    }

    public static HumanoidModel<?> create(ShinobiArmorSet set) {
        return new ShinobiArmorRenderer(set);
    }

    public static void prepare(HumanoidModel<?> renderer, LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        ((ShinobiArmorRenderer) renderer).prepForRender(entity, stack, slot, original);
    }
}
