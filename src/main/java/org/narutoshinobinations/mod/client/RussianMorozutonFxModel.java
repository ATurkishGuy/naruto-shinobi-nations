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

/** Dedicated low-poly 3D rig for the six Morozuton techniques. */
public final class RussianMorozutonFxModel extends EntityModel<RosterJutsuFxEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "russian_morozuton_fx"), "main");
    private final ModelPart root;
    private final ModelPart veil;
    private final ModelPart storm;
    private final ModelPart bear;
    private final ModelPart winter;
    private final ModelPart tsar;
    private final ModelPart shell;

    public RussianMorozutonFxModel(ModelPart root) {
        this.root = root;
        veil = root.getChild("veil");
        storm = root.getChild("storm");
        bear = root.getChild("bear");
        winter = root.getChild("winter");
        tsar = root.getChild("tsar");
        shell = root.getChild("shell");
    }

    public static boolean supports(int effect) {
        return effect >= RosterJutsuFxEntity.RUSSIA_SNOW_VEIL
                && effect <= RosterJutsuFxEntity.RUSSIA_FROZEN_SHELL;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition veil = root.addOrReplaceChild("veil", CubeListBuilder.create(), PartPose.ZERO);
        for (int i = 0; i < 24; i++) {
            double angle = Mth.TWO_PI * i / 24.0D;
            float radius = 17.0F + (i % 3) * 3.5F;
            float height = 11.0F + (i % 5) * 2.5F;
            veil.addOrReplaceChild("crystal_" + i,
                    CubeListBuilder.create().texOffs((i * 10) % 220, (i & 1) * 26)
                            .addBox(-1.5F, -height, -1.5F, 3.0F, height, 3.0F)
                            .texOffs((i * 10 + 34) % 220, 54)
                            .addBox(-0.8F, -height - 5.0F, -0.8F, 1.6F, 6.0F, 1.6F),
                    PartPose.offsetAndRotation((float)Math.cos(angle) * radius, 12.0F,
                            (float)Math.sin(angle) * radius, (i % 3 - 1) * 0.11F,
                            (float)-angle, (i & 1) == 0 ? 0.20F : -0.20F));
        }
        for (int i = 0; i < 16; i++) {
            double angle = Mth.TWO_PI * i / 16.0D;
            veil.addOrReplaceChild("mist_" + i,
                    CubeListBuilder.create().texOffs((i * 14) % 220, 78)
                            .addBox(-7.0F, -0.7F, -2.0F, 14.0F, 1.4F, 4.0F),
                    PartPose.offsetAndRotation((float)Math.cos(angle) * 13.0F, 7.0F + (i % 3) * 4.0F,
                            (float)Math.sin(angle) * 13.0F, 0.05F * (i % 2), (float)-angle, 0));
        }

        PartDefinition storm = root.addOrReplaceChild("storm", CubeListBuilder.create(), PartPose.ZERO);
        storm.addOrReplaceChild("surge_core", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-24.0F, -5.0F, -7.0F, 48.0F, 10.0F, 14.0F), PartPose.offset(0, 11, 0));
        for (int row = 0; row < 5; row++) {
            for (int i = -4; i <= 4; i++) {
                storm.addOrReplaceChild("wave_" + row + "_" + i,
                        CubeListBuilder.create().texOffs((row * 42 + (i + 4) * 8) % 220, 42)
                                .addBox(-3.4F, -1.2F, -2.2F, 6.8F, 2.4F, 4.4F),
                        PartPose.offsetAndRotation(i * 5.2F, 3.0F + row * 4.5F,
                                row * 3.4F - 5.0F, 0.28F, i * 0.07F, i * 0.08F));
            }
        }
        for (int i = 0; i < 14; i++) {
            double angle = Mth.TWO_PI * i / 14.0D;
            storm.addOrReplaceChild("storm_shard_" + i,
                    CubeListBuilder.create().texOffs((i * 15) % 220, 96)
                            .addBox(-1.1F, -6.0F, -1.1F, 2.2F, 12.0F, 2.2F),
                    PartPose.offsetAndRotation((float)Math.cos(angle) * (12 + i % 3 * 5),
                            9 + (i % 4) * 3, (float)Math.sin(angle) * 8,
                            angle > Math.PI ? -0.7F : 0.7F, (float)-angle, 0.35F));
        }

        PartDefinition bear = root.addOrReplaceChild("bear", CubeListBuilder.create(), PartPose.offset(0, 7, 0));
        bear.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 68)
                .addBox(-8, -10, -13, 16, 18, 26), PartPose.ZERO);
        bear.addOrReplaceChild("shoulders", CubeListBuilder.create().texOffs(74, 10)
                .addBox(-10, -10, -8, 20, 19, 16), PartPose.offset(0, -1, -10));
        bear.addOrReplaceChild("hips", CubeListBuilder.create().texOffs(146, 10)
                .addBox(-8, -8, -7, 16, 16, 14), PartPose.offset(0, 0, 10));
        bear.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(88, 68)
                .addBox(-9, -11, -8, 18, 19, 14), PartPose.offset(0, 0, -9));
        PartDefinition head = bear.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 116)
                .addBox(-6, -7, -8, 12, 12, 12), PartPose.offset(0, -8, -18));
        head.addOrReplaceChild("muzzle", CubeListBuilder.create().texOffs(52, 116)
                .addBox(-4, -2, -7, 8, 6, 8), PartPose.offset(0, 1, -5));
        head.addOrReplaceChild("brow", CubeListBuilder.create().texOffs(48, 148)
                .addBox(-5, -2, -2, 10, 3, 4), PartPose.offset(0, -4, -7));
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(82, 148)
                .addBox(-3.5F, -1, -6, 7, 3, 7), PartPose.offset(0, 4, -5));
        head.addOrReplaceChild("ear_l", CubeListBuilder.create().texOffs(88, 116)
                .addBox(-2, -3, -1, 4, 5, 2), PartPose.offset(5, -7, -2));
        head.addOrReplaceChild("ear_r", CubeListBuilder.create().texOffs(102, 116)
                .addBox(-2, -3, -1, 4, 5, 2), PartPose.offset(-5, -7, -2));
        for (int i = 0; i < 4; i++) {
            float x = (i & 1) == 0 ? -6.0F : 6.0F;
            float z = i < 2 ? -8.0F : 8.0F;
            PartDefinition leg = bear.addOrReplaceChild("leg_" + i,
                    CubeListBuilder.create().texOffs(120 + i * 20, 116)
                            .addBox(-2.5F, 0, -3, 5, 13, 6), PartPose.offset(x, 5, z));
            leg.addOrReplaceChild("claw", CubeListBuilder.create().texOffs(120 + i * 20, 138)
                    .addBox(-3, 0, -5, 6, 3, 8), PartPose.offset(0, 11, -1));
        }
        for (int i = 0; i < 7; i++) {
            bear.addOrReplaceChild("spine_" + i, CubeListBuilder.create().texOffs(i * 22, 154)
                    .addBox(-1.5F, -8, -1.5F, 3, 10, 3),
                    PartPose.offsetAndRotation(0, -10, -9 + i * 3.2F, -0.35F, 0, i % 2 == 0 ? 0.12F : -0.12F));
        }
        bear.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(188, 116)
                .addBox(-2.5F, -2.5F, 0, 5, 5, 8), PartPose.offsetAndRotation(0, -1, 13, -0.48F, 0, 0));

        PartDefinition winter = root.addOrReplaceChild("winter", CubeListBuilder.create(), PartPose.ZERO);
        for (int ring = 0; ring < 3; ring++) {
            int pieces = 18 + ring * 6;
            for (int i = 0; i < pieces; i++) {
                double angle = Mth.TWO_PI * i / pieces;
                float radius = 10 + ring * 12;
                winter.addOrReplaceChild("w_" + ring + "_" + i,
                        CubeListBuilder.create().texOffs((i * 10 + ring * 60) % 224, 172)
                                .addBox(-1, -2 - ring, -1, 2, 4 + ring * 2, 2),
                        PartPose.offsetAndRotation((float)Math.cos(angle) * radius, 11,
                                (float)Math.sin(angle) * radius, 0.15F, (float)-angle, 0));
            }
        }
        for (int cluster = 0; cluster < 10; cluster++) {
            double angle = Mth.TWO_PI * cluster / 10.0D;
            PartDefinition crystal = winter.addOrReplaceChild("cluster_" + cluster,
                    CubeListBuilder.create().texOffs((cluster * 21) % 220, 34)
                            .addBox(-2, -11, -2, 4, 13, 4),
                    PartPose.offsetAndRotation((float)Math.cos(angle) * (16 + cluster % 3 * 8), 11,
                            (float)Math.sin(angle) * (16 + cluster % 3 * 8), 0.12F, (float)-angle, 0));
            crystal.addOrReplaceChild("branch", CubeListBuilder.create().texOffs((cluster * 21 + 52) % 220, 58)
                            .addBox(-1, -8, -1, 2, 10, 2),
                    PartPose.offsetAndRotation(3, -4, 0, 0, 0, 0.62F));
        }

        PartDefinition tsar = root.addOrReplaceChild("tsar", CubeListBuilder.create(), PartPose.ZERO);
        for (int i = 0; i < 32; i++) {
            double angle = Mth.TWO_PI * i / 32.0D;
            tsar.addOrReplaceChild("crown_" + i, CubeListBuilder.create().texOffs((i * 7) % 224, 202)
                    .addBox(-1.2F, -9, -1.2F, 2.4F, 18, 2.4F),
                    PartPose.offsetAndRotation((float)Math.cos(angle) * 28.0F, 5,
                            (float)Math.sin(angle) * 28.0F, 0.22F, (float)-angle, 0));
        }
        tsar.addOrReplaceChild("throne_core", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-7, -18, -5, 14, 24, 10), PartPose.offset(0, 8, 0));
        for (int i = 0; i < 7; i++) {
            float x = (i - 3) * 4.2F;
            float height = 18.0F + (3 - Math.abs(i - 3)) * 5.0F;
            tsar.addOrReplaceChild("royal_spire_" + i,
                    CubeListBuilder.create().texOffs((i * 30) % 210, 90)
                            .addBox(-1.8F, -height, -1.8F, 3.6F, height, 3.6F),
                    PartPose.offsetAndRotation(x, 5, 0, 0, 0, (i - 3) * -0.07F));
        }
        for (int i = 0; i < 16; i++) {
            double angle = Mth.TWO_PI * i / 16.0D;
            tsar.addOrReplaceChild("ground_rune_" + i,
                    CubeListBuilder.create().texOffs((i * 13) % 220, 166)
                            .addBox(-5, -0.5F, -1.3F, 10, 1, 2.6F),
                    PartPose.offsetAndRotation((float)Math.cos(angle) * 18, 12,
                            (float)Math.sin(angle) * 18, 0, (float)-angle, 0));
        }

        PartDefinition shell = root.addOrReplaceChild("shell", CubeListBuilder.create(), PartPose.ZERO);
        shell.addOrReplaceChild("core", CubeListBuilder.create().texOffs(0, 184)
                .addBox(-4.5F, -13, -3.0F, 9, 26, 6), PartPose.ZERO);
        for (int i = 0; i < 14; i++) {
            double angle = Mth.TWO_PI * i / 14.0D;
            shell.addOrReplaceChild("plate_" + i, CubeListBuilder.create().texOffs((42 + i * 14) % 220, 224)
                    .addBox(-2, -7 - i % 3, -1.2F, 4, 14 + (i % 3) * 2, 2.4F),
                    PartPose.offsetAndRotation((float)Math.cos(angle) * 5.4F, (i % 2) * 2 - 1,
                            (float)Math.sin(angle) * 3.8F, 0.08F * (i % 3 - 1),
                            (float)-angle, (i & 1) == 0 ? 0.24F : -0.24F));
        }
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(RosterJutsuFxEntity entity, float limbSwing, float limbSwingAmount,
                          float age, float yaw, float pitch) {
        veil.visible = storm.visible = bear.visible = winter.visible = tsar.visible = shell.visible = false;
        float wave = Mth.sin(age * 0.20F);
        switch (entity.effect()) {
            case RosterJutsuFxEntity.RUSSIA_SNOW_VEIL -> {
                veil.visible = true;
                veil.yRot = age * 0.007F;
                veil.yScale = 0.96F + wave * 0.035F;
            }
            case RosterJutsuFxEntity.RUSSIA_SIBERIAN_STORM -> {
                storm.visible = true;
                storm.zRot = wave * 0.045F;
                storm.x = Mth.sin(age * 0.11F) * 0.8F;
            }
            case RosterJutsuFxEntity.RUSSIA_SIBERIAN_BEAST -> {
                bear.visible = true;
                bear.getChild("head").xRot = -0.10F + wave * 0.055F;
                bear.getChild("tail").yRot = Mth.sin(age * 0.16F) * 0.18F;
                for (int i = 0; i < 4; i++) bear.getChild("leg_" + i).xRot = Mth.cos(age * 0.45F + (i & 1) * Mth.PI) * 0.38F;
            }
            case RosterJutsuFxEntity.RUSSIA_ETERNAL_WINTER -> {
                winter.visible = true;
                winter.yRot = age * 0.004F;
                winter.yScale = 0.97F + wave * 0.025F;
            }
            case RosterJutsuFxEntity.RUSSIA_TSAR_MOROZ -> {
                tsar.visible = true;
                tsar.yRot = age * 0.009F;
                tsar.yScale = 0.98F + wave * 0.022F;
            }
            case RosterJutsuFxEntity.RUSSIA_FROZEN_SHELL -> {
                shell.visible = true;
                shell.yScale = 1.0F + wave * 0.015F;
            }
            default -> { }
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer consumer, int light, int overlay,
                               float red, float green, float blue, float alpha) {
        root.render(pose, consumer, light, overlay, red, green, blue, alpha);
    }
}
