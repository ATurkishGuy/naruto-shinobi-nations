package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

/** GeckoLib NPC renderer: the shared shinobi model, the held weapon on the right hand, technique transforms. */
public class NarutoNpcRenderer extends GeoEntityRenderer<NarutoNpcEntity> {
    private static final net.minecraft.resources.ResourceLocation ITACHI_EYES = asset("textures/entity/eyes/mangekyou_itachi_tsukuyomi.png");
    private static final net.minecraft.resources.ResourceLocation ITACHI_RIB_TEXTURE = asset("textures/entity/avatars/susanoo_1_itachi.png");
    private static final net.minecraft.resources.ResourceLocation ITACHI_RIB_MODEL = asset("geo/avatars/susanoo_1.geo.json");
    private static software.bernie.geckolib.cache.object.BakedGeoModel cachedRibModel;
    private static java.util.List<RibQuad> ribMesh = java.util.List.of();
    private static final org.joml.Vector3f ribMin = new org.joml.Vector3f();
    private static final org.joml.Vector3f ribMax = new org.joml.Vector3f();

    private record RibQuad(org.joml.Vector3f normal, software.bernie.geckolib.cache.object.GeoVertex[] vertices) {}

    private static net.minecraft.resources.ResourceLocation asset(String path) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(org.narutoshinobinations.mod.NarutoShinobiNationsMod.MOD_ID, path);
    }
    public NarutoNpcRenderer(EntityRendererProvider.Context context) {
        super(context, new NarutoNpcGeoModel());
        shadowRadius = 0.48F;
        // armor on the shinobi: each part drawn on its own limb's bone, so it sits on the body and turns with it.
        // GeckoLib's armor layer moved vanilla chestplates down to the hips on this model; this draws both kinds itself.
        net.minecraft.client.model.HumanoidModel<net.minecraft.world.entity.LivingEntity> inner =
                new net.minecraft.client.model.HumanoidModel<>(context.bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER_INNER_ARMOR));
        net.minecraft.client.model.HumanoidModel<net.minecraft.world.entity.LivingEntity> outer =
                new net.minecraft.client.model.HumanoidModel<>(context.bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER_OUTER_ARMOR));
        addRenderLayer(new software.bernie.geckolib.renderer.layer.GeoRenderLayer<>(this) {
            @Override
            public void renderForBone(PoseStack poseStack, NarutoNpcEntity npc, GeoBone bone, net.minecraft.client.renderer.RenderType renderType,
                                      MultiBufferSource buffers, com.mojang.blaze3d.vertex.VertexConsumer buffer, float partialTick, int light, int overlay) {
                String name = bone.getName();
                if (name.equals("head") && drawItachiEyes(poseStack, npc, buffers, overlay)) buffers.getBuffer(renderType);
                net.minecraft.world.entity.EquipmentSlot[] slots = switch (name) {
                    case "head" -> new net.minecraft.world.entity.EquipmentSlot[] {net.minecraft.world.entity.EquipmentSlot.HEAD};
                    case "body", "right_arm", "left_arm" -> new net.minecraft.world.entity.EquipmentSlot[] {net.minecraft.world.entity.EquipmentSlot.CHEST};
                    case "right_leg", "left_leg" -> new net.minecraft.world.entity.EquipmentSlot[] {
                            net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
                    default -> new net.minecraft.world.entity.EquipmentSlot[0];
                };
                boolean drew = false;
                for (net.minecraft.world.entity.EquipmentSlot slot : slots) {
                    ItemStack stack = npc.displayArmor(slot);
                    if (stack.getItem() instanceof org.narutoshinobinations.mod.ShinobiArmorItem armor) {
                        String part = switch (name) {
                            case "head" -> "armorHead";
                            case "body" -> "armorBody";
                            case "right_arm" -> "armorRightArm";
                            case "left_arm" -> "armorLeftArm";
                            case "right_leg" -> slot == net.minecraft.world.entity.EquipmentSlot.FEET ? "armorRightBoot" : "armorRightLeg";
                            default -> slot == net.minecraft.world.entity.EquipmentSlot.FEET ? "armorLeftBoot" : "armorLeftLeg";
                        };
                        ShinobiArmorRenderer.renderPart(poseStack, armor, part, buffers, light, overlay);
                        drew = true;
                    } else if (stack.getItem() instanceof net.minecraft.world.item.ArmorItem vanilla) {
                        vanillaPart(poseStack, npc, bone, stack, vanilla, slot, buffers, light, overlay);
                        drew = true;
                    }
                }
                // the shinobi's own model goes on drawing into this buffer: give it back its own render type,
                // or the head drawn next comes out with the armor's texture
                if (drew) buffers.getBuffer(renderType);
            }

            /** A vanilla armor piece's part, turned to the model's space: pivot of the limb, then the vanilla y-down flip. */
            private void vanillaPart(PoseStack pose, NarutoNpcEntity npc, GeoBone bone, ItemStack stack, net.minecraft.world.item.ArmorItem armor,
                                     net.minecraft.world.entity.EquipmentSlot slot, MultiBufferSource buffers, int light, int overlay) {
                net.minecraft.client.model.HumanoidModel<?> model = slot == net.minecraft.world.entity.EquipmentSlot.LEGS ? inner : outer;
                net.minecraft.client.model.geom.ModelPart[] parts = switch (bone.getName()) {
                    case "head" -> new net.minecraft.client.model.geom.ModelPart[] {model.head, model.hat};
                    case "body" -> new net.minecraft.client.model.geom.ModelPart[] {model.body};
                    case "right_arm" -> new net.minecraft.client.model.geom.ModelPart[] {model.rightArm};
                    case "left_arm" -> new net.minecraft.client.model.geom.ModelPart[] {model.leftArm};
                    case "right_leg" -> new net.minecraft.client.model.geom.ModelPart[] {model.rightLeg};
                    default -> new net.minecraft.client.model.geom.ModelPart[] {model.leftLeg};
                };
                // the body's parts hang from the top of the trunk (y 24); the limbs from their own pivots
                float pivotY = bone.getName().equals("head") || bone.getName().equals("body") ? 24.0F : bone.getPivotY();
                float pivotX = bone.getName().equals("head") || bone.getName().equals("body") ? 0.0F : bone.getPivotX();
                String layer = slot == net.minecraft.world.entity.EquipmentSlot.LEGS ? "2" : "1";
                net.minecraft.resources.ResourceLocation texture = new net.minecraft.resources.ResourceLocation(
                        net.minecraftforge.client.ForgeHooksClient.getArmorTexture(npc, stack,
                                "minecraft:textures/models/armor/" + armor.getMaterial().getName() + "_layer_" + layer + ".png", slot, null));
                int color = armor instanceof net.minecraft.world.item.DyeableLeatherItem dyed ? dyed.getColor(stack) : 0xFFFFFF;
                float r = (color >> 16 & 255) / 255.0F, g = (color >> 8 & 255) / 255.0F, b = (color & 255) / 255.0F;
                com.mojang.blaze3d.vertex.VertexConsumer consumer = buffers.getBuffer(net.minecraft.client.renderer.RenderType.armorCutoutNoCull(texture));
                pose.pushPose();
                pose.translate(pivotX / 16.0F, pivotY / 16.0F, bone.getPivotZ() / 16.0F);
                pose.scale(-1.0F, -1.0F, 1.0F);
                for (net.minecraft.client.model.geom.ModelPart part : parts) {
                    part.setPos(0.0F, 0.0F, 0.0F);
                    part.setRotation(0.0F, 0.0F, 0.0F);
                    part.visible = true;
                    part.render(pose, consumer, light, overlay, r, g, b, 1.0F);
                }
                pose.popPose();
            }
        });
        addRenderLayer(new BlockAndItemGeoLayer<>(this) {
            @Override
            protected ItemStack getStackForBone(GeoBone bone, NarutoNpcEntity npc) {
                return bone.getName().equals("right_item") ? npc.getMainHandItem() : null;
            }

            @Override
            protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack, NarutoNpcEntity npc) {
                return ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            }

            @Override
            protected void renderStackForBone(PoseStack poseStack, GeoBone bone, ItemStack stack, NarutoNpcEntity npc,
                                              MultiBufferSource buffers, float partialTick, int light, int overlay) {
                poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F)); // the grip points along the arm, blade forward
                super.renderStackForBone(poseStack, bone, stack, npc, buffers, partialTick, light, overlay);
            }
        });
    }

    private static boolean drawItachiEyes(PoseStack pose, NarutoNpcEntity npc, MultiBufferSource buffers, int overlay) {
        var stage = npc.combatMoveStage();
        String move = npc.combatMoveId();
        boolean gaze = move.equals("tsukuyomi") && (stage == org.narutoshinobinations.mod.NpcMoveController.Stage.WINDUP
                || stage == org.narutoshinobinations.mod.NpcMoveController.Stage.ACTIVE);
        boolean closed = move.equals("amaterasu") && stage == org.narutoshinobinations.mod.NpcMoveController.Stage.WINDUP;
        if (!gaze && !closed) return false;
        var consumer = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(ITACHI_EYES));
        for (int eye = 0; eye < (closed ? 1 : 2); eye++) {
            float center = eye == 0 ? -0.125F : 0.125F;
            float left = center - 0.059F, right = center + 0.059F, y = 1.651F;
            float bottom = y - (closed ? 0.016F : 0.033F), top = y + (closed ? 0.016F : 0.033F);
            float u = eye == 0 ? 16F / 128 : 79F / 128;
            float shade = closed ? 0.18F : 1F;
            eyeVertex(pose.last(), consumer, left, bottom, u, 46F / 64, shade, overlay);
            eyeVertex(pose.last(), consumer, right, bottom, u + 32F / 128, 46F / 64, shade, overlay);
            eyeVertex(pose.last(), consumer, right, top, u + 32F / 128, 17F / 64, shade, overlay);
            eyeVertex(pose.last(), consumer, left, top, u, 17F / 64, shade, overlay);
        }
        return true;
    }

    private static void eyeVertex(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer consumer,
                                  float x, float y, float u, float v, float shade, int overlay) {
        consumer.vertex(pose.pose(), x, y, -0.285F).color(shade, shade, shade, 1F).uv(u, v).overlayCoords(overlay)
                .uv2(net.minecraft.client.renderer.LightTexture.FULL_BRIGHT).normal(pose.normal(), 0, 0, -1).endVertex();
    }

    static boolean renderItachiRibs(PoseStack pose, MultiBufferSource buffers) {
        var model = software.bernie.geckolib.cache.GeckoLibCache.getBakedModels().get(ITACHI_RIB_MODEL);
        if (model == null) return false;
        if (model != cachedRibModel) {
            cachedRibModel = model;
            ribMin.set(Float.POSITIVE_INFINITY);
            ribMax.set(Float.NEGATIVE_INFINITY);
            java.util.List<RibQuad> mesh = new java.util.ArrayList<>();
            PoseStack bakePose = new PoseStack();
            model.topLevelBones().forEach(bone -> bakeRibs(bakePose, bone, mesh));
            ribMesh = mesh;
        }
        if (ribMesh.isEmpty()) return false;
        var consumer = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityTranslucent(ITACHI_RIB_TEXTURE));
        pose.pushPose();
        pose.scale(1 / (ribMax.x - ribMin.x), 1 / (ribMax.y - ribMin.y), 1 / (ribMax.z - ribMin.z));
        pose.translate(-(ribMin.x + ribMax.x) / 2, -(ribMin.y + ribMax.y) / 2, -(ribMin.z + ribMax.z) / 2);
        var transform = pose.last();
        for (RibQuad quad : ribMesh) {
            for (var vertex : quad.vertices()) {
                var point = vertex.position();
                var normal = quad.normal();
                consumer.vertex(transform.pose(), point.x, point.y, point.z).color(1F, 0.85F, 0.64F, 0.77F)
                        .uv(vertex.texU(), vertex.texV()).overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                        .uv2(net.minecraft.client.renderer.LightTexture.FULL_BRIGHT)
                        .normal(transform.normal(), normal.x, normal.y, normal.z).endVertex();
            }
        }
        pose.popPose();
        return true;
    }

    private static void bakeRibs(PoseStack pose, GeoBone bone, java.util.List<RibQuad> mesh) {
        pose.pushPose();
        software.bernie.geckolib.util.RenderUtils.prepMatrixForBone(pose, bone);
        if (bone.getName().startsWith("rib_")) {
            for (var cube : bone.getCubes()) {
                pose.pushPose();
                software.bernie.geckolib.util.RenderUtils.translateToPivotPoint(pose, cube);
                software.bernie.geckolib.util.RenderUtils.rotateMatrixAroundCube(pose, cube);
                software.bernie.geckolib.util.RenderUtils.translateAwayFromPivotPoint(pose, cube);
                for (var quad : cube.quads()) {
                    if (quad == null) continue;
                    var vertices = new software.bernie.geckolib.cache.object.GeoVertex[4];
                    for (int i = 0; i < vertices.length; i++) {
                        var vertex = quad.vertices()[i];
                        var point = pose.last().pose().transformPosition(new org.joml.Vector3f(vertex.position()));
                        ribMin.min(point);
                        ribMax.max(point);
                        vertices[i] = new software.bernie.geckolib.cache.object.GeoVertex(point, vertex.texU(), vertex.texV());
                    }
                    mesh.add(new RibQuad(pose.last().normal().transform(new org.joml.Vector3f(quad.normal())), vertices));
                }
                pose.popPose();
            }
        }
        for (GeoBone child : bone.getChildBones()) bakeRibs(pose, child, mesh);
        pose.popPose();
    }

    @Override
    public void render(NarutoNpcEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        applyTechniqueTransform(entity, partialTick, poseStack);
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
        poseStack.popPose();
    }

    private static void applyTechniqueTransform(NarutoNpcEntity entity, float partialTick, PoseStack poseStack) {
        switch (entity.getTechniqueVisual()) {
            case 1 -> {
                poseStack.translate(0.0D, 0.32D, 0.0D);
                poseStack.mulPose(Axis.XP.rotationDegrees((entity.tickCount + partialTick) * 38.0F));
                poseStack.scale(1.28F, 0.86F, 1.28F);
            }
            case 2 -> poseStack.scale(2.25F, 2.25F, 2.25F);
            case 3 -> poseStack.scale(1.16F, 1.16F, 1.16F);
            case 4 -> poseStack.scale(1.42F, 1.28F, 1.42F);
            case 5 -> poseStack.scale(1.06F, 1.06F, 1.06F);
            default -> { }
        }
    }
}
