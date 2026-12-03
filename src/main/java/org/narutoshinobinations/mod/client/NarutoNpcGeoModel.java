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
