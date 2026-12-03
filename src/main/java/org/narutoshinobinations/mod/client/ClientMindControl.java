package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.ClientboundBodySwapPacket;
import org.narutoshinobinations.mod.ClientboundMindControlPacket;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.ServerboundPossessInputPacket;

/**
 * The client side of the Yamanaka techniques. While the spirit is out the camera rides it. In a creature, the view
 * is its and this player's keys walk it. In a player's body ({@code SWAPPED}) this client simply plays as usual:
 * the server traded the two bodies. Whoever is held ({@code LOCKED}) cannot move or act and watches through the
 * eyes of their own body. The return key comes back. Swapped players wear each other's skin and name.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientMindControl {
    private static float forward, strafe;
    private static boolean jump, sprint, sneak, attack;
    /** The last entity the camera was put on, to know a camera of ours when the mode ends. */
    private static int lastSeen = -1;

    private ClientMindControl() {
    }

    /** Modes where this player's own body does nothing: spirit out, walking a creature, or held. */
    private static boolean active() {
        int mode = ClientboundMindControlPacket.clientMode;
        return mode == ClientboundMindControlPacket.SPIRIT || mode == ClientboundMindControlPacket.POSSESS
                || mode == ClientboundMindControlPacket.LOCKED;
    }

    /** True while this client walks a creature; that creature is the camera entity. */
    public static boolean possessing() {
        Minecraft minecraft = Minecraft.getInstance();
        return ClientboundMindControlPacket.clientMode == ClientboundMindControlPacket.POSSESS
                && minecraft.getCameraEntity() != null && minecraft.getCameraEntity() != minecraft.player;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void input(MovementInputUpdateEvent event) {
        if (!active()) return;
        var input = event.getInput();
        // keep what was pressed for the possessed creature, and let this body stand still
        forward = input.forwardImpulse;
        strafe = input.leftImpulse;
        jump = input.jumping;
        sneak = input.shiftKeyDown;
        sprint = Minecraft.getInstance().options.keySprint.isDown();
        input.forwardImpulse = 0.0F;
        input.leftImpulse = 0.0F;
        input.jumping = false;
        input.shiftKeyDown = false;
        input.up = input.down = input.left = input.right = false;
    }

    /** Looking around from the spirit or the held creature follows this player's own mouse, every frame. */
    @SubscribeEvent
    public static void cameraAngles(net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        int mode = ClientboundMindControlPacket.clientMode;
        if (minecraft.player == null || minecraft.getCameraEntity() == minecraft.player
                || mode != ClientboundMindControlPacket.SPIRIT && mode != ClientboundMindControlPacket.POSSESS) return;
        float partial = (float)event.getPartialTick();
        event.setYaw(minecraft.player.getViewYRot(partial));
        event.setPitch(minecraft.player.getViewXRot(partial));
    }

    @SubscribeEvent
    public static void loggedOut(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
        ClientboundMindControlPacket.clientMode = ClientboundMindControlPacket.NONE;
        ClientboundMindControlPacket.clientEntity = 0;
        ClientboundBodySwapPacket.CLIENT_LOOKS.clear();
    }

    /** No click reaches this player's own body; with a creature, an attack goes to it. */
    @SubscribeEvent
    public static void click(InputEvent.InteractionKeyMappingTriggered event) {
        if (!active()) return;
        if (event.isAttack() && ClientboundMindControlPacket.clientMode == ClientboundMindControlPacket.POSSESS) attack = true;
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    /** A held player cannot even change their hotbar slot. */
    @SubscribeEvent
    public static void scroll(InputEvent.MouseScrollingEvent event) {
        if (ClientboundMindControlPacket.clientMode == ClientboundMindControlPacket.LOCKED && Minecraft.getInstance().screen == null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) return;
        int mode = ClientboundMindControlPacket.clientMode;
        if (event.phase == TickEvent.Phase.START) {
            // before the game reads these keys for this player's own body
            keys(minecraft, mode);
            return;
        }
        if (ClientboundMindControlPacket.clientEntity != 0) lastSeen = ClientboundMindControlPacket.clientEntity;
        Entity wanted = minecraft.player;
        if (mode == ClientboundMindControlPacket.SPIRIT || mode == ClientboundMindControlPacket.POSSESS
                || mode == ClientboundMindControlPacket.LOCKED && ClientboundMindControlPacket.clientEntity != 0) {
            Entity other = minecraft.level.getEntity(ClientboundMindControlPacket.clientEntity);
            if (other != null) wanted = other;
        }
        if (minecraft.getCameraEntity() != wanted && (wanted != minecraft.player || isOurs(minecraft.getCameraEntity()))) {
            minecraft.setCameraEntity(wanted);
        }
        if (mode == ClientboundMindControlPacket.POSSESS) {
            ModNetworking.CHANNEL.sendToServer(new ServerboundPossessInputPacket(forward, strafe, jump, sprint, sneak,
                    minecraft.player.getYRot(), minecraft.player.getXRot(), attack, false));
            attack = false;
        }
    }

    private static void keys(Minecraft minecraft, int mode) {
        while (SkillKeyMappings.YAMANAKA_RETURN.consumeClick()) {
            if (mode == ClientboundMindControlPacket.SPIRIT || mode == ClientboundMindControlPacket.POSSESS
                    || mode == ClientboundMindControlPacket.SWAPPED) {
                ModNetworking.CHANNEL.sendToServer(ServerboundPossessInputPacket.returnKey());
            }
        }
        if (mode == ClientboundMindControlPacket.LOCKED) {
            while (minecraft.options.keyInventory.consumeClick()) { }
            while (minecraft.options.keySwapOffhand.consumeClick()) { }
            while (minecraft.options.keyDrop.consumeClick()) { }
            for (var hotbar : minecraft.options.keyHotbarSlots) while (hotbar.consumeClick()) { }
        }
    }

    /** Swapped players carry each other's name over their heads, as they wear each other's skin. */
    @SubscribeEvent
    public static void nameTag(RenderNameTagEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        UUID looks = ClientboundBodySwapPacket.CLIENT_LOOKS.get(player.getUUID());
        if (looks == null || Minecraft.getInstance().getConnection() == null) return;
        PlayerInfo info = Minecraft.getInstance().getConnection().getPlayerInfo(looks);
        if (info != null) event.setContent(Component.literal(info.getProfile().getName()));
    }

    /** In a creature the hands on screen are its: whatever it holds. */
    @SubscribeEvent
    public static void hands(RenderHandEvent event) {
        if (!possessing()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.getCameraEntity() instanceof LivingEntity body)) return;
        event.setCanceled(true);
        InteractionHand hand = event.getHand();
        ItemStack stack = body.getItemInHand(hand);
        if (stack.isEmpty()) return;
        float partial = event.getPartialTick();
        InteractionHand swinging = body.swingingArm == null ? InteractionHand.MAIN_HAND : body.swingingArm;
        float swing = swinging == hand ? body.getAttackAnim(partial) : 0.0F;
        PoseStack pose = event.getPoseStack();
        int light = minecraft.getEntityRenderDispatcher().getPackedLightCoords(body, partial);
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? body.getMainArm() : body.getMainArm().getOpposite();
        // carried the way a player carries an item
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float root = Mth.sqrt(swing);
        pose.pushPose();
        pose.translate(side * -0.4F * Mth.sin(root * Mth.PI), 0.2F * Mth.sin(root * Mth.TWO_PI), -0.2F * Mth.sin(swing * Mth.PI));
        pose.translate(side * 0.56F, -0.52F, -0.72F);
        float f = Mth.sin(swing * swing * Mth.PI);
        pose.mulPose(Axis.YP.rotationDegrees(side * (45.0F + f * -20.0F)));
        pose.mulPose(Axis.ZP.rotationDegrees(side * Mth.sin(root * Mth.PI) * -20.0F));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(root * Mth.PI) * -80.0F));
        pose.mulPose(Axis.YP.rotationDegrees(side * -45.0F));
        minecraft.gameRenderer.itemInHandRenderer.renderItem(body, stack,
                side > 0 ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, side < 0, pose,
                event.getMultiBufferSource(), light);
        pose.popPose();
    }

    /** Only take the camera back from something this class put it on, never from another mod's camera. */
    private static boolean isOurs(Entity camera) {
        return camera != null && camera != Minecraft.getInstance().player
                && (camera instanceof org.narutoshinobinations.mod.YamanakaSpiritEntity || camera.getId() == lastSeen);
    }
}
