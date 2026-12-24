package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.player.Player;
import org.narutoshinobinations.mod.BijuuEntity;
import org.narutoshinobinations.mod.BijuuType;
import org.narutoshinobinations.mod.ModEntities;

/** Renders a controlled Bijuu form on the player without adding a second world entity. */
public final class BijuuPlayerVisualRenderer {
    private record Visual(BijuuEntity proxy, long actionSequence) {}
    private static final Map<Integer, Visual> VISUALS = new HashMap<>();
    private static int swings;

    private BijuuPlayerVisualRenderer() {}

    public static boolean render(Player player, ClientBijuuData.State state,
                                 float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        if (state == null || !state.controlled() || state.type() == null
                || !usesBijuuModel(state)) {
            VISUALS.remove(player.getId());
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) return false;
        if (state.type() == BijuuType.JUUBI && state.activeStage() == 5
                && player instanceof net.minecraft.client.player.AbstractClientPlayer clientPlayer) {
            renderHuman(clientPlayer, partialTick, pose, buffer, light);
            return true;
        }

        Visual visual = VISUALS.get(player.getId());
        if (visual == null || visual.proxy().level() != level) {
            BijuuEntity proxy = ModEntities.BIJUU.get().create(level);
            if (proxy == null) return false;
            proxy.configureRenderProxy(player, state.type(), visualStage(state));
            visual = new Visual(proxy, 0L);
            VISUALS.put(player.getId(), visual);
        }

        BijuuEntity proxy = visual.proxy();
        int visualStage = visualStage(state);
        if (proxy.bijuuType() != state.type() || proxy.formStage() != visualStage) {
            proxy.configureRenderProxy(player, state.type(), visualStage);
        }
        boolean swung = proxy.usesPartialForm() && proxy.attackAnim == 0.0F && player.attackAnim > 0.0F;
        copyPlayerAnimation(player, proxy);
        if (swung) {   // a blow in the chakra cloak forms: one paw, then the other
            proxy.triggerClientAction((swings++ & 1) == 0 ? "primary" : "secondary");
        }

        ClientBijuuData.Action action = ClientBijuuData.getAction(player.getId());
        if (action != null && action.sequence() != visual.actionSequence()) {
            proxy.triggerClientAction(action.name());
            visual = new Visual(proxy, action.sequence());
            VISUALS.put(player.getId(), visual);
        }

        minecraft.getEntityRenderDispatcher().render(proxy, 0.0D, 0.0D, 0.0D,
                player.getYRot(), partialTick, pose, buffer, light);
        return true;
    }

    /** Juubi's user-facing Stage 1 is stored internally as stage 5. Render it as
     * the dedicated first-form Bijuu model instead of a texture over the player. */
    public static boolean usesBijuuModel(ClientBijuuData.State state) {
        return state != null && state.controlled() && state.type() != null
                && (state.activeStage() >= 2 && state.activeStage() <= 4
                    || state.type() == BijuuType.JUUBI && state.activeStage() == 5);
    }

    private static int visualStage(ClientBijuuData.State state) {
        return state.type() == BijuuType.JUUBI && state.activeStage() == 5
                ? 1 : state.activeStage();
    }

    private static void renderHuman(net.minecraft.client.player.AbstractClientPlayer player,
                                    float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        var model = new net.minecraft.client.model.HumanoidModel<net.minecraft.client.player.AbstractClientPlayer>(
                net.minecraft.client.model.geom.builders.LayerDefinition.create(
                        net.minecraft.client.model.HumanoidModel.createMesh(
                                net.minecraft.client.model.geom.builders.CubeDeformation.NONE, 0.0F),
                        64, 32).bakeRoot());
        // This is a complete legacy 64x32 human skin, not a translucent overlay.
        var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
        if (renderer instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer playerRenderer) {
            playerRenderer.getModel().copyPropertiesTo(model);
        }
        float bodyYaw = net.minecraft.util.Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
        float headYaw = net.minecraft.util.Mth.rotLerp(partial, player.yHeadRotO, player.yHeadRot);
        float pitch = net.minecraft.util.Mth.lerp(partial, player.xRotO, player.getXRot());
        float speed = player.walkAnimation.speed(partial);
        float position = player.walkAnimation.position(partial);
        model.prepareMobModel(player, position, speed, partial);
        model.setupAnim(player, position, speed, player.tickCount + partial, headYaw - bodyYaw, pitch);
        HandSealVisuals.applyPose(player, model, partial);
        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0F - bodyYaw));
        pose.scale(-0.9375F, -0.9375F, 0.9375F);
        pose.translate(0.0D, -1.501D, 0.0D);
        var texture = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                org.narutoshinobinations.mod.NarutoShinobiNationsMod.MOD_ID,
                "textures/entity/bijuu/forms/juubi_human_original.png");
        model.renderToBuffer(pose, buffer.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(texture)),
                light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        HandSealVisuals.renderThirdPerson(player, model, partial, pose, buffer, light);
        if (player.getMainHandItem().getItem() instanceof org.narutoshinobinations.mod.JuubiOrbItem) {
            pose.pushPose();
            boolean left = player.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT;
            model.translateToHand(player.getMainArm(), pose);
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90));
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180));
            pose.translate(left ? -0.0625 : 0.0625, 0.125, -0.625);
            Minecraft.getInstance().getItemRenderer().renderStatic(player, player.getMainHandItem(),
                    left ? net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                         : net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                    left, pose, buffer, player.level(), light,
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, player.getId());
            pose.popPose();
        }
        pose.popPose();
    }

    private static void copyPlayerAnimation(Player player, BijuuEntity proxy) {
        int previousTick = proxy.tickCount;
        proxy.tickCount = player.tickCount;
        proxy.setPos(player.getX(), player.getY(), player.getZ());
        proxy.xo = player.xo;
        proxy.yo = player.yo;
        proxy.zo = player.zo;
        proxy.xOld = player.xOld;
        proxy.yOld = player.yOld;
        proxy.zOld = player.zOld;
        proxy.setYRot(player.getYRot());
        proxy.setXRot(player.getXRot());
        proxy.yRotO = player.yRotO;
        proxy.xRotO = player.xRotO;
        proxy.yBodyRot = player.yBodyRot;
        proxy.yBodyRotO = player.yBodyRotO;
        if (!proxy.usesPartialForm()) {   // the whole beast faces where the player looks, as Susanoo does: its bomb and blows go there
            proxy.yBodyRot = player.getYRot();
            proxy.yBodyRotO = player.yRotO;
        }
        proxy.yHeadRot = player.yHeadRot;
        proxy.yHeadRotO = player.yHeadRotO;
        proxy.attackAnim = player.attackAnim;
        proxy.setPose(player.getPose());
        proxy.setOnGround(player.onGround());
        proxy.setShiftKeyDown(player.isShiftKeyDown());
        proxy.setSprinting(player.isSprinting());
        proxy.setSwimming(player.isSwimming());
        proxy.setDeltaMovement(player.getDeltaMovement());
        if (previousTick != player.tickCount) {
            proxy.walkAnimation.update(player.walkAnimation.speed(), 1.0F);
        } else {
            proxy.walkAnimation.setSpeed(player.walkAnimation.speed());
        }
    }

    public static void clear() { VISUALS.clear(); }
}
