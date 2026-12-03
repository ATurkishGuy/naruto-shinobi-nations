package org.narutoshinobinations.mod.client;

import java.util.UUID;
import org.narutoshinobinations.mod.WoodCloneEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

public class WoodCloneRenderer extends MobRenderer<WoodCloneEntity, PlayerModel<WoodCloneEntity>> {
    public WoodCloneRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.45F);
        addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(WoodCloneEntity clone) {
        UUID ownerUuid = clone.getOwnerUUID();

        if (ownerUuid == null) {
            return DefaultPlayerSkin.getDefaultSkin();
        }

        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.getConnection() != null) {
            PlayerInfo info = minecraft.getConnection().getPlayerInfo(ownerUuid);

            if (info != null) {
                return info.getSkinLocation();
            }
        }

        return DefaultPlayerSkin.getDefaultSkin(ownerUuid);
    }
}
