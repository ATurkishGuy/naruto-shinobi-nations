package org.narutoshinobinations.mod.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.narutoshinobinations.mod.CorpseEntity;
import org.narutoshinobinations.mod.ModEntities;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import org.narutoshinobinations.mod.NarutoNpcVariant;

/**
 * Draws a body as the one who died, lying on the ground: a stand-in player with their skin, or a stand-in NPC of
 * their kind, never added to the world. Kept far below the world so no name tag shows over it.
 */
public final class CorpseRenderer extends EntityRenderer<CorpseEntity> {
    private final Map<CorpseEntity, LivingEntity> bodies = new WeakHashMap<>();

    public CorpseRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5F;
    }

    private LivingEntity body(CorpseEntity corpse) {
        return bodies.computeIfAbsent(corpse, c -> {
            ClientLevel level = Minecraft.getInstance().level;
            if (level == null) return null;
            LivingEntity body;
            if (!c.variant().isEmpty()) {
                NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(level);
                if (npc == null) return null;
                npc.setVariant(NarutoNpcVariant.fromKey(c.variant()));
                body = npc;
            } else {
                UUID id = c.donorId() != null ? c.donorId() : UUID.nameUUIDFromBytes(c.donor().getBytes());
                body = new RemotePlayer(level, new GameProfile(id, c.donor()));
            }
            body.setPos(0.0D, -4096.0D, 0.0D);
            body.yBodyRot = body.yBodyRotO = body.yHeadRot = body.yHeadRotO = 0.0F;
            return body;
        });
    }

    @Override
    public void render(CorpseEntity corpse, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        LivingEntity body = body(corpse);
        if (body != null) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-corpse.getYRot()));
            pose.translate(0.0D, 0.25D, 0.9D);   // on its back, centred on the body's spot
            pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
            Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(body).render(body, 0.0F, partialTick, pose, buffers, light);
            pose.popPose();
        }
        super.render(corpse, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(CorpseEntity corpse) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
