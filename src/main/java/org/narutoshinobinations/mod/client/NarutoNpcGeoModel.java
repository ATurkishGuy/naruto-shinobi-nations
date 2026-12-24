package org.narutoshinobinations.mod.client;

import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/** One shared humanoid for every NPC; 64x64 skins get the variant with their own left limbs and outer layers. */
public final class NarutoNpcGeoModel extends DefaultedEntityGeoModel<NarutoNpcEntity> {
    private static final ResourceLocation LEGACY = resource("geo/entity/npc/shinobi.geo.json");
    private static final ResourceLocation MODERN = resource("geo/entity/npc/shinobi_modern.geo.json");

    public NarutoNpcGeoModel() {
        super(resource("npc/shinobi"), true);
    }

    private static ResourceLocation resource(String path) {
        return ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, path);
    }

    /** Forced to its knees (MangekyouPowers.kneel): shins on the ground behind it, back and head bowed. */
    @Override
    public void setCustomAnimations(NarutoNpcEntity npc, long instanceId, software.bernie.geckolib.core.animation.AnimationState<NarutoNpcEntity> state) {
        super.setCustomAnimations(npc, instanceId, state);
        if (npc.getPose() != net.minecraft.world.entity.Pose.CROUCHING) return;
        float bend = net.minecraft.util.Mth.DEG_TO_RAD;
        getBone("root").ifPresent(b -> b.setPosY(-9.5F));
        getBone("body").ifPresent(b -> b.setRotX(-16 * bend));
        getBone("head").ifPresent(b -> b.setRotX(-28 * bend));
        for (String leg : new String[] {"left_leg", "right_leg"}) getBone(leg).ifPresent(b -> b.setRotX(-84 * bend));
        for (String arm : new String[] {"left_arm", "right_arm"}) getBone(arm).ifPresent(b -> b.setRotX(8 * bend));
    }

    @Override
    public ResourceLocation getModelResource(NarutoNpcEntity npc) {
        if (npc.getVariant().heroine()) return resource("geo/entity/npc/heroine/" + npc.getVariant().key() + ".geo.json");
        return npc.getVariant().usesModernSkin() ? MODERN : LEGACY;
    }

    @Override
    public ResourceLocation getTextureResource(NarutoNpcEntity npc) {
        if (npc.getVariant().heroine()) return resource("textures/entity/naruto_npc/heroine/" + npc.getVariant().key() + ".png");
        return resource("textures/entity/naruto_npc/" + npc.getVariant().texture());
    }
}
