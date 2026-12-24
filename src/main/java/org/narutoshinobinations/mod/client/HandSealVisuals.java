package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.platform.Lighting;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.client.event.RenderHandEvent;
import org.narutoshinobinations.mod.BijuuType;

/** Client-only, world-tick sampled visuals. No gameplay state or frame accumulation.
 * Parent owns event ordering, layer registration, and the Juubi humanoid hook.
 */
public final class HandSealVisuals {
    private record Sample(Map<String, HandSealAssets.Rotation> previous,
                          Map<String, HandSealAssets.Rotation> current, float blend, float weight) {
        HandSealAssets.Rotation rotation(String bone) {
            return previous.getOrDefault(bone, HandSealAssets.Rotation.ZERO)
                    .blend(current.getOrDefault(bone, HandSealAssets.Rotation.ZERO), blend);
        }
    }
    private static PlayerModel<AbstractClientPlayer> firstPersonSteve;
    private static PlayerModel<AbstractClientPlayer> firstPersonAlex;
    private HandSealVisuals() {}

    private static float smooth(float x) { x = Mth.clamp(x, 0, 1); return x * x * (3 - 2 * x); }

    private static boolean humanoid(AbstractClientPlayer player) {
        var state = ClientBijuuData.get(player.getId());
        if (state == null || state.activeStage() < 2) return true;
        return state.controlled() && state.type() == BijuuType.JUUBI && state.activeStage() == 5;
    }

    private static Sample sample(AbstractClientPlayer player, float partialTick) {
        HandSealAssets.Rig rig = HandSealAssets.get();
        var state = ClientHandSealData.get(player.getUUID());
        if (rig == null || state == null || state.steps().isEmpty() || !humanoid(player)) return null;
        float elapsed = ClientHandSealData.elapsedTicks(state, partialTick);
        if (!Float.isFinite(elapsed) || elapsed < 0) return null;
        float offset = 0, total = 0;
        // Match HandSealStep.ticks(): server rounds EACH step up, not just the total.
        for (var step : state.steps()) total += (step.durationMs() + 49) / 50;
        if (elapsed >= total) return null;
        Map<String, HandSealAssets.Rotation> previous = Map.of();
        for (var step : state.steps()) {
            float duration = (step.durationMs() + 49) / 50;
            if (duration == 0) continue;
            Map<String, HandSealAssets.Rotation> target = rig.poses().get(step.seal());
            if (target == null) return null;
            if (elapsed < offset + duration) {
                float transition = Math.min(2, duration * 0.35F);
                return new Sample(previous.isEmpty() ? target : previous, target,
                        smooth((elapsed - offset) / transition),
                        smooth(elapsed / Math.min(2, total * 0.25F))
                                * smooth((total - elapsed) / Math.min(2, total * 0.25F)));
            }
            previous = target;
            offset += duration;
        }
        return null;
    }

    /** Call AFTER vanilla setupAnim. Safe for normal players and explicit Juubi humanoid rendering.
     * Do not also call from RenderPlayerEvent.Pre: setupAnim overwrites that pose.
     */
    public static void applyPose(AbstractClientPlayer player, HumanoidModel<?> model, float partialTick) {
        Sample seal = sample(player, partialTick);
        HandSealArmGeometry.active(model, seal != null);
        if (seal != null) {
            poseArm(model.rightArm, seal.rotation("right_arm"), seal.weight());
            poseArm(model.leftArm, seal.rotation("left_arm"), seal.weight());
        } else if (runEligible(player)) {
            // Walk animation speed is tick-interpolated; no frame-dependent easing/cache.
            float strength = ClientChakraWalkVisualData.get(player.getUUID()) != null
                    ? smooth((float) Math.sqrt(surfaceMotionSquared(player)) / 0.08F)
                    : smooth(player.walkAnimation.speed(partialTick) / 0.18F);
            poseArm(model.rightArm, new HandSealAssets.Rotation(1.15F, 0.12F, 0.16F), strength);
            poseArm(model.leftArm, new HandSealAssets.Rotation(1.15F, -0.12F, -0.16F), strength);
        }
        if (model instanceof PlayerModel<?> playerModel) {
            playerModel.rightSleeve.copyFrom(model.rightArm);
            playerModel.leftSleeve.copyFrom(model.leftArm);
        }
    }

    private static void poseArm(ModelPart arm, HandSealAssets.Rotation rotation, float weight) {
        arm.xRot = Mth.lerp(weight, arm.xRot, rotation.x());
        arm.yRot = Mth.lerp(weight, arm.yRot, rotation.y());
        arm.zRot = Mth.lerp(weight, arm.zRot, rotation.z());
    }

    private static boolean runEligible(AbstractClientPlayer player) {
        if (!humanoid(player) || !ClientHandSealData.narutoRun(player.getUUID())
                || org.narutoshinobinations.mod.KinshikiForm.kaguya(player)   // Kaguya runs upright, arms in her sleeves (user, 19 Dec)
                || player.isSpectator() || player.isSwimming() || player.isInWaterOrBubble()
                || player.isFallFlying() || player.isPassenger() || player.isSleeping()
                || player.swinging || player.isUsingItem() || player.isBlocking()) return false;
        // Compare interpolated horizontal travel rather than input: remote players work too.
        if (surfaceMotionSquared(player) < 0.00001D) return false;
        return player.isSprinting() || ClientHandSealData.speed(player.getUUID()) >= 50;
    }

    private static double surfaceMotionSquared(AbstractClientPlayer player) {
        double dx = player.getX() - player.xo, dz = player.getZ() - player.zo;
        double dy = ClientChakraWalkVisualData.get(player.getUUID()) != null ? player.getY() - player.yo : 0;
        return dx * dx + dy * dy + dz * dz;
    }

    /** For a RenderLayer or Juubi's explicit human-render branch; model-local coordinates,
     * after the body transform and setupAnim/applyPose. Always uses the player's own skin.
     */
    public static void renderThirdPerson(AbstractClientPlayer player, HumanoidModel<?> model,
            float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        Sample seal = sample(player, partialTick);
        if (seal == null || player.isInvisible()) return;
        renderFingers(player, model, seal, pose, buffer, light);
    }

    private static void renderFingers(AbstractClientPlayer player, HumanoidModel<?> model, Sample seal,
            PoseStack pose, MultiBufferSource buffer, int light) {
        HandSealAssets.Rig rig = HandSealAssets.get();
        for (var entry : rig.parts().entrySet()) {
            ModelPart part = entry.getValue();
            part.resetPose();
            HandSealAssets.Rotation rotation = seal.rotation(entry.getKey());
            part.xRot = rotation.x() * seal.weight();
            part.yRot = rotation.y() * seal.weight();
            part.zRot = rotation.z() * seal.weight();
        }
        var consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(player.getSkinTextureLocation()));
        for (String side : new String[]{"right", "left"}) {
            ModelPart arm = side.equals("right") ? model.rightArm : model.leftArm;
            ModelPart authored = rig.parts().get(side + "_arm");
            // Arm rotation already belongs to vanilla model; only draw the authored palm subtree.
            pose.pushPose();
            arm.translateAndRotate(pose);
            pose.translate(side.equals("right") ? (player.getModelName().equals("slim") ? -0.03125 : -0.0625)
                    : (player.getModelName().equals("slim") ? 0.03125 : 0.0625), 0, 0);
            if (player.getModelName().equals("slim")) pose.scale(0.75F, 1, 1);
            authored.getChild(side + "_palm").render(pose, consumer, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    /** Parent must call after beast/disguise suppression. Returns true iff it replaced vanilla
     * hands; it also cancels the event. Both arms draw ONCE on MAIN_HAND; OFF_HAND only cancels.
     */
    public static boolean renderFirstPerson(RenderHandEvent event) {
        var player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator() || player.isInvisible() || event.isCanceled()) return false;
        Sample seal = sample(player, event.getPartialTick());
        boolean running = seal == null && runEligible(player);
        if (seal == null && !running) return false;
        if (running && !event.getItemStack().isEmpty()) return false;
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND) return true;
        // Running arms are behind the view plane; suppress the forward vanilla hands.
        if (running) return true;
        boolean slim = player.getModelName().equals("slim");
        PlayerModel<AbstractClientPlayer> model = firstPersonModel(slim);
        model.rightArm.resetPose();
        model.leftArm.resetPose();
        model.rightSleeve.resetPose();
        model.leftSleeve.resetPose();
        applyPose(player, model, event.getPartialTick());
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, 0.05, -0.15);
        pose.scale(1, -1, 1);
        var consumer = event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(player.getSkinTextureLocation()));
        var shortModel = HandSealArmGeometry.shortened(model, slim);
        shortModel.rightArm.render(pose, consumer, event.getPackedLight(), OverlayTexture.NO_OVERLAY);
        shortModel.leftArm.render(pose, consumer, event.getPackedLight(), OverlayTexture.NO_OVERLAY);
        // Sleeves follow the vanilla arm topology and retain the player's own outer-skin pixels.
        if (player.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.RIGHT_SLEEVE))
            ((PlayerModel<?>) shortModel).rightSleeve.render(pose, consumer, event.getPackedLight(), OverlayTexture.NO_OVERLAY);
        if (player.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.LEFT_SLEEVE))
            ((PlayerModel<?>) shortModel).leftSleeve.render(pose, consumer, event.getPackedLight(), OverlayTexture.NO_OVERLAY);
        renderThirdPerson(player, model, event.getPartialTick(), pose, event.getMultiBufferSource(), event.getPackedLight());
        pose.popPose();
        return true;
    }

    private static PlayerModel<AbstractClientPlayer> firstPersonModel(boolean slim) {
        if (slim && firstPersonAlex == null) firstPersonAlex = new PlayerModel<>(LayerDefinition.create(
                PlayerModel.createMesh(CubeDeformation.NONE, true), 64, 64).bakeRoot(), true);
        if (!slim && firstPersonSteve == null) firstPersonSteve = new PlayerModel<>(LayerDefinition.create(
                PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64).bakeRoot(), false);
        return slim ? firstPersonAlex : firstPersonSteve;
    }

    /** Settings editor preview; size is pixels per model block (recommend 90–120).
     * No gameplay state is mutated. Returns false for missing skin/assets/unknown seal.
     * GUI worker supplies its timed seal ID; use a scissor region if the panel is small.
     */
    public static boolean renderPreview(GuiGraphics graphics, String sealId, int centerX, int centerY, int size) {
        var player = Minecraft.getInstance().player;
        HandSealAssets.Rig rig = HandSealAssets.get();
        if (player == null || rig == null || size <= 0) return false;
        Map<String, HandSealAssets.Rotation> target = rig.poses().get(sealId);
        if (target == null) return false;
        Sample preview = new Sample(target, target, 1, 1);
        PlayerModel<AbstractClientPlayer> model = firstPersonModel(player.getModelName().equals("slim"));
        model.rightArm.resetPose();
        model.leftArm.resetPose();
        poseArm(model.rightArm, preview.rotation("right_arm"), 1);
        poseArm(model.leftArm, preview.rotation("left_arm"), 1);
        graphics.flush();
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(centerX, centerY - size * 0.25F, 150);
        pose.scale(size, size, -size);
        Lighting.setupForEntityInInventory();
        try {
            var buffer = graphics.bufferSource();
            var consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(player.getSkinTextureLocation()));
            var shortModel = HandSealArmGeometry.shortened(model, player.getModelName().equals("slim"));
            shortModel.rightArm.render(pose, consumer, 15728880, OverlayTexture.NO_OVERLAY);
            shortModel.leftArm.render(pose, consumer, 15728880, OverlayTexture.NO_OVERLAY);
            renderFingers(player, model, preview, pose, buffer, 15728880);
            graphics.flush();
        } finally {
            pose.popPose();
            Lighting.setupFor3DItems();
        }
        return true;
    }

    /** Direct method reference for HandSealSettingsScreen.setPreviewRenderer. */
    public static void renderSettingsPreview(GuiGraphics graphics, int x, int y, int width, int height,
            String seal, int durationMs, int elapsedMs, float partialTick) {
        if (width <= 0 || height <= 0) return;
        graphics.enableScissor(x, y, x + width, y + height);
        try {
            renderPreview(graphics, seal, x + width / 2, y + height / 2,
                    Math.max(1, Math.min(width, height) * 3 / 4));
        } finally {
            graphics.disableScissor();
        }
    }
}
