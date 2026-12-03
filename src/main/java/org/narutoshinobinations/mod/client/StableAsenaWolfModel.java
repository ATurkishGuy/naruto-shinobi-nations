package org.narutoshinobinations.mod.client;

import net.minecraft.client.model.WolfModel;
import net.minecraft.client.model.geom.ModelPart;
import org.narutoshinobinations.mod.AsenaWolfEntity;

/** Keeps the vanilla walk cycle while preventing the tail from orbiting unpredictably. */
public final class StableAsenaWolfModel extends WolfModel<AsenaWolfEntity> {
    private final ModelPart tail;

    public StableAsenaWolfModel(ModelPart root) {
        super(root);
        tail = root.getChild("tail");
    }

    @Override
    public void setupAnim(AsenaWolfEntity wolf, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(wolf, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        tail.yRot = 0.0F;
        tail.zRot = 0.0F;
        tail.xRot = 0.75F + net.minecraft.util.Mth.sin(ageInTicks * 0.10F) * 0.035F;
    }
}
