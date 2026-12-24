package org.narutoshinobinations.mod.client;

import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.BijuuEntity;
import org.narutoshinobinations.mod.BijuuType;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import software.bernie.geckolib.model.GeoModel;

public final class BijuuGeoModel extends GeoModel<BijuuEntity> {
    @Override public ResourceLocation getModelResource(BijuuEntity entity) {
        if (entity.usesPartialForm()) {
            // Juubi's partial forms wear its full geometry and texture (juubi_f/_s.png are the player's cloak). Dedicated juubi_f/juubi_s geometry files never existed, so asking
            // GeckoLib for them crashed the client before Stage 4 could be reached.
            if (entity.bijuuType() == BijuuType.JUUBI) {
                return ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID,
                        "geo/bijuu/juubi.geo.json");
            }
            String suffix = entity.formStage() <= 2 ? "_f" : "_s";
            return ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID,
                    "geo/bijuu/forms/" + entity.bijuuType().key() + suffix + ".geo.json");
        }
        return ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID,
                "geo/bijuu/" + entity.bijuuType().key() + ".geo.json");
    }
    @Override public ResourceLocation getTextureResource(BijuuEntity entity) {
        if (entity.usesPartialForm() && entity.bijuuType() != BijuuType.JUUBI) {
            String suffix = entity.formStage() <= 2 ? "_f" : "_s";
            return ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID,
                    "textures/entity/bijuu/forms/" + entity.bijuuType().key() + suffix + ".png");
        }
        return ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID,
                "textures/entity/bijuu/" + entity.bijuuType().key() + ".png");
    }
    @Override public ResourceLocation getAnimationResource(BijuuEntity entity) {
        return ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID,
                "animations/bijuu/" + entity.bijuuType().key() + ".animation.json");
    }
}
