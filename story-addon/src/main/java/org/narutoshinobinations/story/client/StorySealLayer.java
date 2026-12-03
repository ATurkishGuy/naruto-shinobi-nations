package org.narutoshinobinations.story.client;

import org.narutoshinobinations.mod.*;
import org.narutoshinobinations.mod.client.*;
import org.narutoshinobinations.story.*;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/**
 * The story's seal on a player's left arm (HIKAYE_UNUTULAN_SHINOBI.md): a band of black seal script drawn on the sleeve
 * layer, for every player who began the story. The server tells which players carry it (SealPacket).
 */
public final class StorySealLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(StoryMod.MOD_ID, "textures/entity/story_seal.png");
    /** Entity ids of the players who carry the seal (cleared when the client leaves a world). */
    public static final Set<Integer> SEALED = new HashSet<>();
    /** The Forgotten One changed their face for good: a sealed player wears the story's face for everyone. */
    private static final ResourceLocation FACE = ResourceLocation.fromNamespaceAndPath(StoryMod.MOD_ID, "textures/entity/story_skin.png");

    /** The old face (Yankı, twenty years ago): no seal yet, no mask. */
    private static final ResourceLocation OLD = ResourceLocation.fromNamespaceAndPath(StoryMod.MOD_ID, "textures/entity/story_old_face.png");

    /** 0 the player's own skin, 1 the story's face and the seal, 2 the old face. */
    public static void mark(int entity, int face) {
        SEALED.remove(entity);
        SkinOverrides.SKINS.remove(entity);
        if (face == 1) SEALED.add(entity);
        if (face > 0) SkinOverrides.SKINS.put(entity, face == 1 ? FACE : OLD);
    }

    public static void clear() {
        SkinOverrides.SKINS.values().removeIf(skin -> skin.equals(FACE) || skin.equals(OLD));
        SEALED.clear();
    }

    public StorySealLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float headYaw, float headPitch) {
        if (!SEALED.contains(player.getId()) || player.isInvisible()) return;
        var sleeve = getParentModel().leftSleeve;
        boolean shown = sleeve.visible;
        sleeve.visible = true;   // the seal shows even when the skin's sleeve layer is turned off
        // black ink only, lit like the skin under it (the texture is 512x512: 8x a skin's detail on the same layout)
        sleeve.render(pose, buffer.getBuffer(RenderType.entityTranslucent(TEXTURE)), light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        sleeve.visible = shown;
    }
}
