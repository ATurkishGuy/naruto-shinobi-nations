package org.narutoshinobinations.mod.client;

import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;

/** Changes draw entries, never arm visibility/transforms or the held-item layer. */
public final class HandSealArmGeometry {
    private static final Map<HumanoidModel<?>, Boolean> ACTIVE = new WeakHashMap<>();
    private static PlayerModel<AbstractClientPlayer> steve, alex;
    private static HumanoidModel<AbstractClientPlayer> legacy;
    private HandSealArmGeometry() {}

    static void active(HumanoidModel<?> model, boolean active) { ACTIVE.put(model, active); }

    static HumanoidModel<?> shortened(HumanoidModel<?> source, boolean slim) {
        HumanoidModel<?> result;
        if (!(source instanceof PlayerModel<?>)) {
            if (legacy == null) {
                var mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
                mesh.getRoot().addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16)
                        .addBox(-3, -2, -2, 4, 9, 4), PartPose.offset(-5, 2, 0));
                mesh.getRoot().addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(40, 16).mirror()
                        .addBox(-1, -2, -2, 4, 9, 4), PartPose.offset(5, 2, 0));
                legacy = new HumanoidModel<>(LayerDefinition.create(mesh, 64, 32).bakeRoot());
            }
            result = legacy;
        } else {
            if (slim && alex == null) alex = create(true);
            if (!slim && steve == null) steve = create(false);
            result = slim ? alex : steve;
        }
        copy(source.rightArm, result.rightArm);
        copy(source.leftArm, result.leftArm);
        if (source instanceof PlayerModel<?> src && result instanceof PlayerModel<?> dst) {
            copy(src.rightSleeve, dst.rightSleeve);
            copy(src.leftSleeve, dst.leftSleeve);
        }
        return result;
    }

    private static void copy(ModelPart source, ModelPart target) {
        target.copyFrom(source);
        target.visible = source.visible;
    }

    private static PlayerModel<AbstractClientPlayer> create(boolean slim) {
        var mesh = PlayerModel.createMesh(CubeDeformation.NONE, slim);
        int width = slim ? 3 : 4;
        float rightX = slim ? -2 : -3, leftX = -1, y = slim ? 2.5F : 2;
        mesh.getRoot().addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16)
                .addBox(rightX, -2, -2, width, 9, 4), PartPose.offset(-5, y, 0));
        mesh.getRoot().addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(32, 48)
                .addBox(leftX, -2, -2, width, 9, 4), PartPose.offset(5, y, 0));
        mesh.getRoot().addOrReplaceChild("right_sleeve", CubeListBuilder.create().texOffs(40, 32)
                .addBox(rightX, -2, -2, width, 9, 4, new CubeDeformation(0.25F)), PartPose.offset(-5, y, 0));
        mesh.getRoot().addOrReplaceChild("left_sleeve", CubeListBuilder.create().texOffs(48, 48)
                .addBox(leftX, -2, -2, width, 9, 4, new CubeDeformation(0.25F)), PartPose.offset(5, y, 0));
        return new PlayerModel<>(LayerDefinition.create(mesh, 64, 64).bakeRoot(), slim);
    }

    /** Both HumanoidModel and PlayerModel declare bodyParts; replacing by identity makes
     * the super/subclass hooks idempotent and leaves armor/item animation untouched. */
    public static Iterable<ModelPart> bodyParts(HumanoidModel<?> model, Iterable<ModelPart> original) {
        if (!Boolean.TRUE.equals(ACTIVE.get(model))) return original;
        boolean slim = model.rightArm.getInitialPose().y == 2.5F;
        HumanoidModel<?> trimmed = shortened(model, slim);
        var parts = new ArrayList<ModelPart>();
        for (ModelPart part : original) {
            if (part == model.rightArm) part = trimmed.rightArm;
            else if (part == model.leftArm) part = trimmed.leftArm;
            else if (model instanceof PlayerModel<?> src && trimmed instanceof PlayerModel<?> dst) {
                if (part == src.rightSleeve) part = dst.rightSleeve;
                else if (part == src.leftSleeve) part = dst.leftSleeve;
            }
            parts.add(part);
        }
        return parts;
    }
}
