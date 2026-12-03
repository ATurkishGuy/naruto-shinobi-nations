package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.RosterJutsuFxEntity;

/** Optimized shared low-poly rig for the three heritage clan schools. */
public final class HeritageJutsuModel extends EntityModel<RosterJutsuFxEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "heritage_jutsu"), "main");

    private final ModelPart root;
    private final ModelPart roots;
    private final ModelPart tree;
    private final ModelPart arch;
    private final ModelPart serpent;
    private final ModelPart tiger;
    private final ModelPart tortoise;
    private final ModelPart bird;
    private final ModelPart wings;
    private final ModelPart wolf;
    private final ModelPart standard;

    public HeritageJutsuModel(ModelPart root) {
        this.root = root;
        roots = root.getChild("roots");
        tree = root.getChild("tree");
        arch = root.getChild("arch");
        serpent = root.getChild("serpent");
        tiger = root.getChild("tiger");
        tortoise = root.getChild("tortoise");
        bird = root.getChild("bird");
        wings = root.getChild("wings");
        wolf = root.getChild("wolf");
        standard = root.getChild("standard");
    }

    public static boolean supports(int effect) {
        return effect >= RosterJutsuFxEntity.OLIVE_ROOT_BINDING
                && effect <= RosterJutsuFxEntity.OLIVE_SUPREME_HEALING_HERALD;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition roots = root.addOrReplaceChild("roots", CubeListBuilder.create(), PartPose.ZERO);
        roots.addOrReplaceChild("root_center", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-2.0F, -18.0F, -2.0F, 4.0F, 20.0F, 4.0F), PartPose.offset(0.0F, 22.0F, 0.0F));
        roots.addOrReplaceChild("root_left", CubeListBuilder.create().texOffs(16, 0)
                .addBox(-2.0F, -16.0F, -2.0F, 4.0F, 18.0F, 4.0F), PartPose.offsetAndRotation(-5.0F, 23.0F, 0.0F, 0.0F, 0.0F, -0.32F));
        roots.addOrReplaceChild("root_right", CubeListBuilder.create().texOffs(32, 0)
                .addBox(-2.0F, -16.0F, -2.0F, 4.0F, 18.0F, 4.0F), PartPose.offsetAndRotation(5.0F, 23.0F, 0.0F, 0.0F, 0.0F, 0.32F));
        roots.addOrReplaceChild("root_back", CubeListBuilder.create().texOffs(48, 0)
                .addBox(-2.0F, -14.0F, -2.0F, 4.0F, 16.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 23.0F, 5.0F, -0.30F, 0.0F, 0.0F));
        roots.addOrReplaceChild("root_tip_left", CubeListBuilder.create().texOffs(0, 25)
                .addBox(-1.0F, -9.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(-9.0F, 13.0F, 0.0F, 0.0F, 0.0F, -0.55F));
        roots.addOrReplaceChild("root_tip_right", CubeListBuilder.create().texOffs(10, 25)
                .addBox(-1.0F, -9.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(9.0F, 13.0F, 0.0F, 0.0F, 0.0F, 0.55F));

        PartDefinition tree = root.addOrReplaceChild("tree", CubeListBuilder.create(), PartPose.ZERO);
        tree.addOrReplaceChild("trunk", CubeListBuilder.create().texOffs(64, 0)
                .addBox(-3.0F, -27.0F, -3.0F, 6.0F, 29.0F, 6.0F), PartPose.offset(0.0F, 24.0F, 0.0F));
        tree.addOrReplaceChild("branch_left", CubeListBuilder.create().texOffs(96, 0)
                .addBox(-12.0F, -2.0F, -2.0F, 13.0F, 4.0F, 4.0F), PartPose.offsetAndRotation(-1.5F, -3.0F, 0.0F, 0.0F, 0.0F, 0.52F));
        tree.addOrReplaceChild("branch_right", CubeListBuilder.create().texOffs(96, 13)
                .addBox(-1.0F, -2.0F, -2.0F, 13.0F, 4.0F, 4.0F), PartPose.offsetAndRotation(1.5F, -4.0F, 0.0F, 0.0F, 0.0F, -0.48F));
        tree.addOrReplaceChild("branch_back", CubeListBuilder.create().texOffs(96, 26)
                .addBox(-2.0F, -2.0F, -1.0F, 4.0F, 4.0F, 11.0F), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, -0.48F, 0.0F, 0.0F));
        tree.addOrReplaceChild("leaves_left", CubeListBuilder.create().texOffs(140, 0)
                .addBox(-6.0F, -4.0F, -5.0F, 12.0F, 8.0F, 10.0F), PartPose.offset(-9.0F, -12.0F, 0.0F));
        tree.addOrReplaceChild("leaves_right", CubeListBuilder.create().texOffs(140, 27)
                .addBox(-6.0F, -4.0F, -5.0F, 12.0F, 8.0F, 10.0F), PartPose.offset(9.0F, -13.0F, 0.0F));
        tree.addOrReplaceChild("leaves_crown", CubeListBuilder.create().texOffs(140, 54)
                .addBox(-6.0F, -5.0F, -5.0F, 12.0F, 10.0F, 10.0F), PartPose.offset(0.0F, -17.0F, 0.0F));
        tree.addOrReplaceChild("leaves_front", CubeListBuilder.create().texOffs(188, 54)
                .addBox(-5.0F, -4.0F, -5.0F, 10.0F, 8.0F, 10.0F), PartPose.offset(0.0F, -11.0F, -7.0F));
        tree.addOrReplaceChild("leaves_back", CubeListBuilder.create().texOffs(188, 74)
                .addBox(-5.0F, -4.0F, -5.0F, 10.0F, 8.0F, 10.0F), PartPose.offset(0.0F, -10.0F, 7.0F));

        PartDefinition arch = root.addOrReplaceChild("arch", CubeListBuilder.create(), PartPose.ZERO);
        arch.addOrReplaceChild("pillar_left", CubeListBuilder.create().texOffs(200, 0)
                .addBox(-3.0F, -24.0F, -3.0F, 6.0F, 26.0F, 6.0F), PartPose.offset(-11.0F, 23.0F, 0.0F));
        arch.addOrReplaceChild("pillar_right", CubeListBuilder.create().texOffs(224, 0)
                .addBox(-3.0F, -24.0F, -3.0F, 6.0F, 26.0F, 6.0F), PartPose.offset(11.0F, 23.0F, 0.0F));
        arch.addOrReplaceChild("arch_left", CubeListBuilder.create().texOffs(200, 38)
                .addBox(-3.0F, -3.0F, -3.0F, 14.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(-9.0F, -2.0F, 0.0F, 0.0F, 0.0F, -0.55F));
        arch.addOrReplaceChild("arch_right", CubeListBuilder.create().texOffs(200, 51)
                .addBox(-11.0F, -3.0F, -3.0F, 14.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(9.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.55F));
        arch.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(240, 38)
                .addBox(-4.0F, -4.0F, -2.0F, 8.0F, 8.0F, 3.0F), PartPose.offset(0.0F, -9.0F, 0.0F));

        PartDefinition serpent = root.addOrReplaceChild("serpent", CubeListBuilder.create(), PartPose.offset(0.0F, 8.0F, 0.0F));
        serpent.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 64)
                .addBox(-5.0F, -4.0F, -8.0F, 10.0F, 8.0F, 10.0F), PartPose.offset(0.0F, -10.0F, -13.0F));
        for (int i = 0; i < 7; i++) {
            serpent.addOrReplaceChild("body_" + i, CubeListBuilder.create().texOffs(42 + i * 22, 64)
                    .addBox(-4.0F, -4.0F, -5.0F, 8.0F, 8.0F, 10.0F),
                    PartPose.offset(0.0F, -7.0F + i * 2.1F, -4.0F + i * 8.0F));
        }
        serpent.addOrReplaceChild("horn_left", CubeListBuilder.create().texOffs(0, 84)
                .addBox(-1.0F, -7.0F, -1.0F, 2.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(-3.0F, -14.0F, -14.0F, -0.3F, 0.0F, -0.2F));
        serpent.addOrReplaceChild("horn_right", CubeListBuilder.create().texOffs(10, 84)
                .addBox(-1.0F, -7.0F, -1.0F, 2.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(3.0F, -14.0F, -14.0F, -0.3F, 0.0F, 0.2F));

        PartDefinition tiger = root.addOrReplaceChild("tiger", CubeListBuilder.create(), PartPose.offset(0.0F, 3.0F, 0.0F));
        tiger.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 98)
                .addBox(-8.0F, -8.0F, -8.0F, 16.0F, 16.0F, 14.0F), PartPose.offset(0.0F, 2.0F, -5.0F));
        tiger.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(62, 98)
                .addBox(-6.0F, 0.0F, -10.0F, 12.0F, 5.0F, 12.0F), PartPose.offset(0.0F, 6.0F, -4.0F));
        tiger.addOrReplaceChild("ear_left", CubeListBuilder.create().texOffs(112, 98)
                .addBox(-3.0F, -7.0F, -2.0F, 5.0F, 8.0F, 4.0F), PartPose.offset(-6.0F, -7.0F, -2.0F));
        tiger.addOrReplaceChild("ear_right", CubeListBuilder.create().texOffs(132, 98)
                .addBox(-2.0F, -7.0F, -2.0F, 5.0F, 8.0F, 4.0F), PartPose.offset(6.0F, -7.0F, -2.0F));
        tiger.addOrReplaceChild("mane", CubeListBuilder.create().texOffs(152, 92)
                .addBox(-11.0F, -10.0F, -5.0F, 22.0F, 22.0F, 8.0F), PartPose.offset(0.0F, 2.0F, 3.0F));

        PartDefinition tortoise = root.addOrReplaceChild("tortoise", CubeListBuilder.create(), PartPose.offset(0.0F, 12.0F, 0.0F));
        tortoise.addOrReplaceChild("shell", CubeListBuilder.create().texOffs(0, 132)
                .addBox(-13.0F, -7.0F, -11.0F, 26.0F, 14.0F, 22.0F), PartPose.ZERO);
        tortoise.addOrReplaceChild("head", CubeListBuilder.create().texOffs(98, 132)
                .addBox(-4.0F, -4.0F, -7.0F, 8.0F, 8.0F, 9.0F), PartPose.offset(0.0F, 1.0F, -15.0F));
        tortoise.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(134, 132)
                .addBox(-2.0F, -2.0F, -1.0F, 4.0F, 4.0F, 9.0F), PartPose.offset(0.0F, 1.0F, 12.0F));

        PartDefinition bird = root.addOrReplaceChild("bird", CubeListBuilder.create(), PartPose.offset(0.0F, 4.0F, 0.0F));
        bird.addOrReplaceChild("body", CubeListBuilder.create().texOffs(162, 132)
                .addBox(-5.0F, -8.0F, -5.0F, 10.0F, 18.0F, 10.0F), PartPose.ZERO);
        bird.addOrReplaceChild("head", CubeListBuilder.create().texOffs(204, 132)
                .addBox(-4.0F, -7.0F, -5.0F, 8.0F, 8.0F, 8.0F), PartPose.offset(0.0F, -11.0F, -2.0F));
        bird.addOrReplaceChild("wing_left", CubeListBuilder.create().texOffs(0, 174)
                .addBox(-20.0F, -2.0F, -3.0F, 21.0F, 4.0F, 11.0F), PartPose.offset(-4.0F, -3.0F, 0.0F));
        bird.addOrReplaceChild("wing_right", CubeListBuilder.create().texOffs(66, 174)
                .addBox(-1.0F, -2.0F, -3.0F, 21.0F, 4.0F, 11.0F), PartPose.offset(4.0F, -3.0F, 0.0F));
        bird.addOrReplaceChild("energy_tail", CubeListBuilder.create().texOffs(132, 174)
                .addBox(-5.0F, -2.0F, -1.0F, 10.0F, 4.0F, 26.0F), PartPose.offset(0.0F, 8.0F, 4.0F));

        PartDefinition wings = root.addOrReplaceChild("wings", CubeListBuilder.create(), PartPose.offset(0.0F, 4.0F, 5.0F));
        wings.addOrReplaceChild("wing_left", CubeListBuilder.create().texOffs(0, 208)
                .addBox(-18.0F, -1.0F, -2.0F, 19.0F, 3.0F, 14.0F), PartPose.offsetAndRotation(-2.0F, 0.0F, 0.0F, 0.15F, 0.0F, 0.25F));
        wings.addOrReplaceChild("wing_right", CubeListBuilder.create().texOffs(68, 208)
                .addBox(-1.0F, -1.0F, -2.0F, 19.0F, 3.0F, 14.0F), PartPose.offsetAndRotation(2.0F, 0.0F, 0.0F, 0.15F, 0.0F, -0.25F));

        PartDefinition wolf = root.addOrReplaceChild("wolf", CubeListBuilder.create(), PartPose.offset(0.0F, 5.0F, 0.0F));
        wolf.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 232)
                .addBox(-5.0F, -6.0F, -11.0F, 10.0F, 12.0F, 22.0F), PartPose.ZERO);
        wolf.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(66, 232)
                .addBox(-6.0F, -8.0F, -7.0F, 12.0F, 15.0F, 10.0F), PartPose.offset(0.0F, -1.0F, -9.0F));
        wolf.addOrReplaceChild("head", CubeListBuilder.create().texOffs(112, 220)
                .addBox(-5.0F, -6.0F, -9.0F, 10.0F, 10.0F, 12.0F), PartPose.offset(0.0F, -8.0F, -14.0F));
        wolf.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(158, 220)
                .addBox(-4.0F, 0.0F, -9.0F, 8.0F, 4.0F, 10.0F), PartPose.offset(0.0F, -5.0F, -15.0F));
        wolf.addOrReplaceChild("ear_left", CubeListBuilder.create().texOffs(198, 216)
                .addBox(-2.0F, -9.0F, -2.0F, 4.0F, 10.0F, 4.0F), PartPose.offset(-3.0F, -13.0F, -13.0F));
        wolf.addOrReplaceChild("ear_right", CubeListBuilder.create().texOffs(216, 216)
                .addBox(-2.0F, -9.0F, -2.0F, 4.0F, 10.0F, 4.0F), PartPose.offset(3.0F, -13.0F, -13.0F));
        for (int i = 0; i < 4; i++) {
            wolf.addOrReplaceChild("leg_" + i, CubeListBuilder.create().texOffs(198 + (i % 2) * 18, 234)
                    .addBox(-2.0F, -1.0F, -2.0F, 4.0F, 15.0F, 4.0F),
                    PartPose.offset(i % 2 == 0 ? -4.0F : 4.0F, 4.0F, i < 2 ? -7.0F : 7.0F));
        }
        for (int i = 0; i < 4; i++) {
            wolf.addOrReplaceChild("tail_" + i, CubeListBuilder.create().texOffs(236, 210 + i * 11)
                    .addBox(-2.0F, -2.0F, -1.0F, 4.0F, 4.0F, 10.0F),
                    PartPose.offsetAndRotation(0.0F, -2.0F - i, 10.0F + i * 8.0F, 0.12F + i * 0.08F, 0.0F, 0.0F));
        }

        PartDefinition standard = root.addOrReplaceChild("standard", CubeListBuilder.create(), PartPose.ZERO);
        standard.addOrReplaceChild("pole", CubeListBuilder.create().texOffs(0, 198)
                .addBox(-1.5F, -43.0F, -1.5F, 3.0F, 45.0F, 3.0F), PartPose.offset(0.0F, 24.0F, 0.0F));
        standard.addOrReplaceChild("wolf_finial", CubeListBuilder.create().texOffs(15, 198)
                .addBox(-4.0F, -7.0F, -2.0F, 8.0F, 8.0F, 4.0F), PartPose.offset(0.0F, -23.0F, 0.0F));
        standard.addOrReplaceChild("banner_top", CubeListBuilder.create().texOffs(42, 198)
                .addBox(0.0F, 0.0F, -1.0F, 15.0F, 9.0F, 2.0F), PartPose.offset(0.0F, -17.0F, 0.0F));
        standard.addOrReplaceChild("banner_middle", CubeListBuilder.create().texOffs(78, 198)
                .addBox(0.0F, 0.0F, -1.0F, 14.0F, 10.0F, 2.0F), PartPose.offset(0.0F, -8.0F, 0.0F));
        standard.addOrReplaceChild("banner_bottom", CubeListBuilder.create().texOffs(112, 198)
                .addBox(0.0F, 0.0F, -1.0F, 11.0F, 10.0F, 2.0F), PartPose.offset(0.0F, 2.0F, 0.0F));

        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(RosterJutsuFxEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        roots.visible = tree.visible = arch.visible = serpent.visible = tiger.visible = false;
        tortoise.visible = bird.visible = wings.visible = wolf.visible = standard.visible = false;
        int effect = entity.effect();
        float wave = Mth.sin(ageInTicks * 0.22F);
        if (effect == RosterJutsuFxEntity.OLIVE_ROOT_BINDING || effect == RosterJutsuFxEntity.OLIVE_DOMAIN_ROOT) {
            roots.visible = true;
            roots.getChild("root_left").zRot = -0.32F + wave * 0.08F;
            roots.getChild("root_right").zRot = 0.32F - wave * 0.08F;
            roots.getChild("root_back").xRot = -0.30F + wave * 0.05F;
        } else if (effect == RosterJutsuFxEntity.OLIVE_GUARDIAN_TREE
                || effect == RosterJutsuFxEntity.OLIVE_SUPREME_HEALING_HERALD) {
            tree.visible = true;
            tree.getChild("branch_left").zRot = 0.45F + wave * 0.035F;
            tree.getChild("branch_right").zRot = -0.40F - wave * 0.035F;
        } else if (effect == RosterJutsuFxEntity.OLIVE_SANCTUARY_ARCH
                || effect == RosterJutsuFxEntity.OLIVE_GRAND_SANCTUARY_ARCH
                || effect == RosterJutsuFxEntity.OLIVE_SUPREME_SANCTUARY_ARCH) {
            arch.visible = true;
        } else if (effect == RosterJutsuFxEntity.CHINA_CLOUD_SERPENT || effect == RosterJutsuFxEntity.CHINA_AZURE_DRAGON) {
            serpent.visible = true;
            for (int i = 0; i < 7; i++) serpent.getChild("body_" + i).yRot = Mth.sin(ageInTicks * 0.25F - i * 0.6F) * 0.38F;
        } else if (effect == RosterJutsuFxEntity.CHINA_WHITE_TIGER) {
            tiger.visible = true;
            tiger.getChild("jaw").xRot = 0.18F + (wave + 1.0F) * 0.20F;
        } else if (effect == RosterJutsuFxEntity.CHINA_BLACK_TORTOISE) {
            tortoise.visible = true;
            tortoise.yRot = ageInTicks * 0.012F;
        } else if (effect == RosterJutsuFxEntity.CHINA_VERMILION_BIRD) {
            bird.visible = true;
            bird.getChild("wing_left").zRot = 0.25F + wave * 0.35F;
            bird.getChild("wing_right").zRot = -0.25F - wave * 0.35F;
        } else if (effect == RosterJutsuFxEntity.TURK_TULPAR_WINGS) {
            wings.visible = true;
            wings.getChild("wing_left").zRot = 0.30F + wave * 0.18F;
            wings.getChild("wing_right").zRot = -0.30F - wave * 0.18F;
        } else if (effect == RosterJutsuFxEntity.TURK_THUNDER_STANDARD) {
            standard.visible = true;
            standard.getChild("banner_top").yRot = wave * 0.08F;
            standard.getChild("banner_middle").yRot = Mth.sin(ageInTicks * 0.22F - 0.5F) * 0.12F;
            standard.getChild("banner_bottom").yRot = Mth.sin(ageInTicks * 0.22F - 1.0F) * 0.17F;
        } else {
            wolf.visible = true;
            for (int i = 0; i < 4; i++) wolf.getChild("leg_" + i).xRot = Mth.sin(ageInTicks * 0.55F + (i % 2) * Mth.PI) * 0.55F;
            for (int i = 0; i < 4; i++) wolf.getChild("tail_" + i).yRot = Mth.sin(ageInTicks * 0.20F - i * 0.45F) * 0.22F;
            wolf.getChild("jaw").xRot = effect == RosterJutsuFxEntity.TURK_ASENA_WOLF ? 0.20F + (wave + 1.0F) * 0.12F : 0.05F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int light, int overlay,
                               float red, float green, float blue, float alpha) {
        root.render(poseStack, consumer, light, overlay, red, green, blue, alpha);
    }
}
