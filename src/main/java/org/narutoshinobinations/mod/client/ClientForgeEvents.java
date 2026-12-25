package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.platform.InputConstants;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.WoodHumanEntity;
import org.narutoshinobinations.mod.ServerboundCastSelectedJutsuPacket;
import org.narutoshinobinations.mod.ServerboundMoveJutsuSlotPacket;
import org.narutoshinobinations.mod.ServerboundRequestSkillDataPacket;
import org.narutoshinobinations.mod.ServerboundEyeActionPacket;
import org.narutoshinobinations.mod.ServerboundToggleChakraWalkPacket;
import org.narutoshinobinations.mod.ServerboundEyeAppearancePacket;
import org.narutoshinobinations.mod.ServerboundFlyingRaijinPacket;
import org.narutoshinobinations.mod.ServerboundTrueHandsControlPacket;
import org.narutoshinobinations.mod.ServerboundAsenaControlPacket;
import org.narutoshinobinations.mod.ServerboundAsenaActionPacket;
import org.narutoshinobinations.mod.ServerboundSusanooActionPacket;
import org.narutoshinobinations.mod.ServerboundRequestSquadPacket;
import org.narutoshinobinations.mod.ServerboundRequestVillageManagementPacket;
import org.narutoshinobinations.mod.ServerboundSquadOrderPacket;
import org.narutoshinobinations.mod.SquadManager;
import org.narutoshinobinations.mod.TrueSeveralThousandHandsEntity;
import org.narutoshinobinations.mod.AsenaWolfEntity;
import org.narutoshinobinations.mod.ChinaCelestialDragonEntity;
import org.narutoshinobinations.mod.BijuuEntity;
import org.narutoshinobinations.mod.ServerboundChinaDragonBreathPacket;
import org.narutoshinobinations.mod.SusanooEntity;
import org.narutoshinobinations.mod.ClientJutsuBarData;
import org.narutoshinobinations.mod.ClientSkillData;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.JutsuItem;
import org.narutoshinobinations.mod.EightGatesControlItem;
import org.narutoshinobinations.mod.BijuuTransformationItem;
import org.narutoshinobinations.mod.BijuuManager;
import org.narutoshinobinations.mod.SkillType;
import org.narutoshinobinations.mod.TransformationMovementManager;
import org.narutoshinobinations.mod.PlayerJutsuData;
import org.narutoshinobinations.mod.ServerboundBijuuMeleePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import com.mojang.math.Axis;
import net.minecraft.core.Direction;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Block;

@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ClientForgeEvents {
    private static boolean eyeCycleRequested;
    private static float lastHandsStrafe;
    private static float lastHandsForward;
    private static float lastHandsYaw;
    private static float lastHandsPitch;
    private static int handsControlKeepAlive;
    private static float lastAsenaStrafe;
    private static float lastAsenaForward;
    private static float lastAsenaYaw;
    private static boolean lastAsenaJump;
    private static int asenaControlKeepAlive;
    private static boolean renderingDisguise;

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientAdminPanelData.clear();
        ClientJuubiOrbs.clear();
        ShinobiMapMemory.leave();
        ClientEyeStateData.clear();
        ClientAmberRecallData.clear();
        ClientDojutsuInsightData.clear();
        ClientEyeAppearanceData.clear();
        ByakuganXrayRenderer.clear();
        ClientChakraWalkData.clear();
        ClientBijuuData.clear();
        BijuuPlayerVisualRenderer.clear();
        org.narutoshinobinations.mod.KinshikiForm.clearClient();
        org.narutoshinobinations.mod.Karma.clearClient();
        KinshikiFormRenderer.clear();
        ClientDisguiseData.clear();
        ClientKamuiIntangibilityData.clear();
        ClientMangekyouBlindnessData.clear();
        ClientTsukuyomiData.clear();
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        ClientAdminPanelData.clear();
        ShinobiMapMemory.leave();
        ModNetworking.CHANNEL.sendToServer(new ServerboundEyeAppearancePacket(
                org.narutoshinobinations.mod.ModClientConfig.EYE_OFFSET_X.get(),
                org.narutoshinobinations.mod.ModClientConfig.EYE_OFFSET_Y.get(),
                org.narutoshinobinations.mod.ModClientConfig.EYE_SIZE_STEPS.get()));
    }

    private static int sageTicks;
    private static boolean toadJumpWasDown, toadDoubleJumped;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null
                && ClientKamuiIntangibilityData.isActive(minecraft.player.getUUID())) {
            // Apply before LocalPlayer movement as well as after it.  Doing this only
            // at END lets vanilla briefly restore ground collision/flying and causes
            // both wall rejection and the small landing camera snap.
            minecraft.player.noPhysics = true;
            minecraft.player.fallDistance = 0.0F;
            minecraft.player.setOnGround(false);
            minecraft.player.getAbilities().mayfly = true;
            minecraft.player.getAbilities().flying = true;
        }

        // Apply the water plane before LocalPlayer travel as well as after it.  END-only
        // correction allowed vanilla swimming gravity to show a one-frame 1-2 block dip.
        if (event.phase == TickEvent.Phase.START) {
            ClientChakraWalkData.tick();
        }

        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        ClientClanVisualData.tick();
        ClientPhantomInvasion.tick();
        ClientChakraWalkData.tick();
        ClientChakraWalkVisualData.tick();
        ClientTsukuyomiData.tick();

        sendTrueHandsControls(minecraft);
        ClientAvatarControls.tick();

        while (SkillKeyMappings.OPEN_ADMIN_PANEL.consumeClick()) {
            if (minecraft.screen == null && AdminPanelScreen.canAdminister()) {
                minecraft.setScreen(new AdminPanelScreen());
            }
        }

        while (SkillKeyMappings.OPEN_SKILLS.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                ModNetworking.CHANNEL.sendToServer(new ServerboundRequestSkillDataPacket());
                minecraft.setScreen(new SkillScreen());
            }
        }

        while (SkillKeyMappings.PREVIOUS_JUTSU_SLOT.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                ModNetworking.CHANNEL.sendToServer(new ServerboundMoveJutsuSlotPacket(1));
            }
        }

        while (SkillKeyMappings.NEXT_JUTSU_SLOT.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                ModNetworking.CHANNEL.sendToServer(new ServerboundMoveJutsuSlotPacket(-1));
            }
        }

        while (SkillKeyMappings.EYE_ACTION.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                ModNetworking.CHANNEL.sendToServer(new ServerboundEyeActionPacket(
                        eyeCycleRequested || isShiftDown(minecraft)
                ));
            }

            eyeCycleRequested = false;
        }

        while (SkillKeyMappings.EYE_ALIGNMENT.consumeClick()) {
            // The raw high-priority key event below owns this binding so it
            // can cancel Xaero's competing shortcut before Xaero sees it.
        }

        while (SkillKeyMappings.CHAKRA_WALK.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                ModNetworking.CHANNEL.sendToServer(new ServerboundToggleChakraWalkPacket());
            }
        }

        // The squad screen is opened from the physical B press below. Drain the
        // KeyMapping queue here so a persisted old binding cannot fire after Z+1..7.
        while (SkillKeyMappings.OPEN_SQUAD_COMMAND.consumeClick()) { }

        // Sage key: a quick tap opens/closes, holding past a quarter second gathers until released.
        while (SkillKeyMappings.SAGE.consumeClick()) { }
        if (SkillKeyMappings.SAGE.isDown() && minecraft.player != null && minecraft.screen == null) {
            if (++sageTicks == 5) ModNetworking.CHANNEL.sendToServer(new org.narutoshinobinations.mod.Senjutsu.Key(org.narutoshinobinations.mod.Senjutsu.GATHER));
        } else if (sageTicks > 0) {
            ModNetworking.CHANNEL.sendToServer(new org.narutoshinobinations.mod.Senjutsu.Key(
                    sageTicks >= 5 ? org.narutoshinobinations.mod.Senjutsu.STOP
                            : isShiftDown(minecraft) ? org.narutoshinobinations.mod.Senjutsu.SWITCH : org.narutoshinobinations.mod.Senjutsu.TOGGLE));
            sageTicks = 0;
        }

        // The toads' agility: in toad Sage Mode a second jump in the air (movement is the client's own, the server follows).
        var toadSage = org.narutoshinobinations.mod.Senjutsu.CLIENT;
        if (minecraft.player != null && toadSage.active() && toadSage.path() == org.narutoshinobinations.mod.Senjutsu.Path.TOAD.ordinal()) {
            boolean jump = minecraft.options.keyJump.isDown();
            if (minecraft.player.onGround()) toadDoubleJumped = false;
            else if (jump && !toadJumpWasDown && !toadDoubleJumped && minecraft.screen == null) {
                var v = minecraft.player.getDeltaMovement();
                minecraft.player.setDeltaMovement(v.x, 0.62D, v.z);
                toadDoubleJumped = true;
            }
            toadJumpWasDown = jump;
        }

        while (SkillKeyMappings.SUSANOO.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                ModNetworking.CHANNEL.sendToServer(new ServerboundSusanooActionPacket(isShiftDown(minecraft)));
            }
        }
    }

    private static void sendTrueHandsControls(Minecraft minecraft) {
        if (minecraft.player == null
                || !(minecraft.player.getVehicle() instanceof TrueSeveralThousandHandsEntity)) {
            lastHandsStrafe = 0.0F;
            lastHandsForward = 0.0F;
            handsControlKeepAlive = 0;
            return;
        }

        float strafe = minecraft.player.input.leftImpulse;
        float forward = minecraft.player.input.forwardImpulse;
        float yaw = minecraft.player.getYRot();
        float pitch = minecraft.player.getXRot();
        boolean changed = Math.abs(strafe - lastHandsStrafe) > 0.001F
                || Math.abs(forward - lastHandsForward) > 0.001F
                || Math.abs(net.minecraft.util.Mth.wrapDegrees(yaw - lastHandsYaw)) > 0.5F
                || Math.abs(pitch - lastHandsPitch) > 0.5F;

        if (changed || ++handsControlKeepAlive >= 5) {
            ModNetworking.CHANNEL.sendToServer(new ServerboundTrueHandsControlPacket(strafe, forward, yaw, pitch));
            lastHandsStrafe = strafe;
            lastHandsForward = forward;
            lastHandsYaw = yaw;
            lastHandsPitch = pitch;
            handsControlKeepAlive = 0;
        }
    }

    private static void sendAsenaControls(Minecraft minecraft) {
        if (minecraft.player == null || !(minecraft.player.getVehicle() instanceof AsenaWolfEntity)) {
            lastAsenaStrafe = 0.0F;
            lastAsenaForward = 0.0F;
            lastAsenaJump = false;
            asenaControlKeepAlive = 0;
            return;
        }

        float strafe = minecraft.player.input.leftImpulse;
        float forward = minecraft.player.input.forwardImpulse;
        float yaw = minecraft.player.getYRot();
        boolean jump = minecraft.options.keyJump.isDown();
        boolean changed = Math.abs(strafe - lastAsenaStrafe) > 0.001F
                || Math.abs(forward - lastAsenaForward) > 0.001F
                || Math.abs(net.minecraft.util.Mth.wrapDegrees(yaw - lastAsenaYaw)) > 0.5F
                || jump != lastAsenaJump;

        if (changed || ++asenaControlKeepAlive >= 5) {
            ModNetworking.CHANNEL.sendToServer(new ServerboundAsenaControlPacket(strafe, forward, yaw, jump));
            lastAsenaStrafe = strafe;
            lastAsenaForward = forward;
            lastAsenaYaw = yaw;
            lastAsenaJump = jump;
            asenaControlKeepAlive = 0;
        }
    }

    // Claim physical B before Xaero's map handlers see it. LOWEST allowed
    // Xaero to open first even though this event was cancelled afterwards.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onKeyInput(InputEvent.Key event) {
        if (ClientJuubiOrbs.ownsKey(event.getKey())) return;
        if (event.getAction() != GLFW.GLFW_PRESS) {
            return;
        }

        InputConstants.Key key = InputConstants.getKey(event.getKey(), event.getScanCode());

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.screen == null && SkillKeyMappings.held(SkillKeyMappings.SQUAD_ORDERS)) {
            SquadManager.SquadOrder order = squadOrder(event.getKey());
            if (order != null) {
                ModNetworking.CHANNEL.sendToServer(new ServerboundSquadOrderPacket(
                        order, java.util.List.of(), java.util.List.of()));
                if (event.isCancelable()) event.setCanceled(true);
                return;
            }
        }

        if (minecraft.player != null && minecraft.screen == null && event.getKey() == GLFW.GLFW_KEY_B) {
            ModNetworking.CHANNEL.sendToServer(new ServerboundRequestSquadPacket());
            if (event.isCancelable()) event.setCanceled(true);
            return;
        }

        if (minecraft.player != null
                && minecraft.screen == null
                && SkillKeyMappings.held(SkillKeyMappings.FLYING_RAIJIN)) {
            int flyingRaijinSlot = flyingRaijinSlot(event.getKey());
            if (flyingRaijinSlot >= 0) {
                ModNetworking.CHANNEL.sendToServer(new ServerboundFlyingRaijinPacket(flyingRaijinSlot));
                if (event.isCancelable()) {
                    event.setCanceled(true);
                }
                return;
            }
        }

        if (SkillKeyMappings.WORKFORCE.isActiveAndMatches(key) && minecraft.player != null && minecraft.screen == null) {
            WorkforceScreen.open();
            if (event.isCancelable()) event.setCanceled(true);
            return;
        }

        if (SkillKeyMappings.EYE_ALIGNMENT.isActiveAndMatches(key)
                && minecraft.player != null
                && minecraft.screen == null) {
            ModNetworking.CHANNEL.sendToServer(new ServerboundRequestVillageManagementPacket());
            if (event.isCancelable()) event.setCanceled(true);
            return;
        }

        if (SkillKeyMappings.EYE_ACTION.isActiveAndMatches(key)) {
            eyeCycleRequested = (event.getModifiers() & GLFW.GLFW_MOD_SHIFT) != 0;
        }
    }

    /** The number that, with Z held, gives this order in the world; 0 if it has none. */
    static int squadOrderNumber(SquadManager.SquadOrder order) {
        for (int number = 1; number <= 9; number++) {
            if (squadOrder(GLFW.GLFW_KEY_0 + number) == order) return number;
        }
        return 0;
    }

    private static SquadManager.SquadOrder squadOrder(int keyCode) {
        return switch (keyCode) {
            case GLFW.GLFW_KEY_1, GLFW.GLFW_KEY_KP_1 -> SquadManager.SquadOrder.RETREAT_VILLAGE;
            case GLFW.GLFW_KEY_2, GLFW.GLFW_KEY_KP_2 -> SquadManager.SquadOrder.DEFEND_AREA;
            case GLFW.GLFW_KEY_3, GLFW.GLFW_KEY_KP_3 -> SquadManager.SquadOrder.ATTACK_AREA;
            case GLFW.GLFW_KEY_4, GLFW.GLFW_KEY_KP_4 -> SquadManager.SquadOrder.ATTACK_EVERYTHING;
            case GLFW.GLFW_KEY_5, GLFW.GLFW_KEY_KP_5 -> SquadManager.SquadOrder.ATTACK_HOSTILES;
            case GLFW.GLFW_KEY_6, GLFW.GLFW_KEY_KP_6 -> SquadManager.SquadOrder.FOLLOW_ME;
            case GLFW.GLFW_KEY_7, GLFW.GLFW_KEY_KP_7 -> SquadManager.SquadOrder.WAIT_HERE;
            default -> null;
        };
    }

    private static int flyingRaijinSlot(int keyCode) {
        return switch (keyCode) {
            case GLFW.GLFW_KEY_1, GLFW.GLFW_KEY_KP_1 -> 0;
            case GLFW.GLFW_KEY_2, GLFW.GLFW_KEY_KP_2 -> 1;
            case GLFW.GLFW_KEY_3, GLFW.GLFW_KEY_KP_3 -> 2;
            case GLFW.GLFW_KEY_4, GLFW.GLFW_KEY_KP_4 -> 3;
            case GLFW.GLFW_KEY_5, GLFW.GLFW_KEY_KP_5 -> 4;
            case GLFW.GLFW_KEY_6, GLFW.GLFW_KEY_KP_6 -> 5;
            case GLFW.GLFW_KEY_7, GLFW.GLFW_KEY_KP_7 -> 6;
            case GLFW.GLFW_KEY_8, GLFW.GLFW_KEY_KP_8 -> 7;
            case GLFW.GLFW_KEY_9, GLFW.GLFW_KEY_KP_9 -> 8;
            case GLFW.GLFW_KEY_0, GLFW.GLFW_KEY_KP_0 -> 9;
            default -> -1;
        };
    }

    private static boolean isShiftDown(Minecraft minecraft) {
        long window = minecraft.getWindow().getWindow();
        return Screen.hasShiftDown()
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_SHIFT)
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_SHIFT);
    }

    private static boolean isControlDown(Minecraft minecraft) {
        long window = minecraft.getWindow().getWindow();
        return Screen.hasControlDown()
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_CONTROL)
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_CONTROL);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMouseButton(InputEvent.MouseButton.Pre event) {
        if(ClientAvatarControls.mouse(event.getButton(),event.getAction())){event.setCanceled(true);return;}
        Minecraft minecraft = Minecraft.getInstance();

        if (ClientJuubiOrbs.mouse(event.getButton(), event.getAction())) {
            event.setCanceled(true);
            return;
        }

        if (minecraft.player == null) {
            return;
        }

        ClientBijuuData.State bijuuState = ClientBijuuData.get(minecraft.player.getId());
        if (minecraft.screen == null && event.getAction() == GLFW.GLFW_PRESS
                && event.getButton() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                && bijuuState != null && !bijuuState.controlled()
                && bijuuState.activeStage() >= 2 && bijuuState.activeStage() <= 3) {
            // During an uncontrolled form the camera follows the berserk Bijuu while the
            // invisible player body occupies the same position. Prevent Minecraft's ray
            // trace from sending an illegal self-attack packet; the Bijuu attacks through AI.
            event.setCanceled(true);
            return;
        }
        if (minecraft.screen == null && event.getAction() == GLFW.GLFW_PRESS
                && event.getButton() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                && bijuuState != null && bijuuState.activeStage() >= 4) {
            ModNetworking.CHANNEL.sendToServer(new ServerboundBijuuMeleePacket());
            event.setCanceled(true);
            return;
        }

        if (minecraft.screen == null && event.getButton() == GLFW.GLFW_MOUSE_BUTTON_RIGHT
                && (event.getAction() == GLFW.GLFW_PRESS || event.getAction() == GLFW.GLFW_RELEASE)
                && activeChinaDragon(minecraft, minecraft.player) != null) {
            ModNetworking.CHANNEL.sendToServer(new ServerboundChinaDragonBreathPacket(
                    event.getAction() == GLFW.GLFW_PRESS));
            event.setCanceled(true);
            return;
        }

        if (minecraft.screen == null && event.getAction() == GLFW.GLFW_PRESS
                && activeAsenaWolf(minecraft, minecraft.player) != null
                && (event.getButton() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                || event.getButton() == GLFW.GLFW_MOUSE_BUTTON_RIGHT)) {
            ModNetworking.CHANNEL.sendToServer(new ServerboundAsenaActionPacket(
                    event.getButton() == GLFW.GLFW_MOUSE_BUTTON_RIGHT));
            event.setCanceled(true);
            return;
        }

        if (event.getButton() != GLFW.GLFW_MOUSE_BUTTON_RIGHT
                || (event.getAction() != GLFW.GLFW_PRESS && event.getAction() != GLFW.GLFW_RELEASE)) {
            return;
        }

        if (event.getAction() == 0) {
            ModNetworking.CHANNEL.sendToServer(new ServerboundCastSelectedJutsuPacket(
                    false, false, false, false, false, false
            ));
            return;
        }

        if (minecraft.screen != null) {
            return;
        }

        ItemStack mainHand = minecraft.player.getItemInHand(InteractionHand.MAIN_HAND);
        ItemStack offHand = minecraft.player.getItemInHand(InteractionHand.OFF_HAND);

        if (mainHand.getItem() instanceof JutsuItem || offHand.getItem() instanceof JutsuItem
                || mainHand.getItem() instanceof EightGatesControlItem
                || offHand.getItem() instanceof EightGatesControlItem
                || mainHand.getItem() instanceof BijuuTransformationItem
                || offHand.getItem() instanceof BijuuTransformationItem) {
            return;
        }

        if (!ClientJutsuBarData.isSlotUsable(ClientJutsuBarData.getSelectedSlot())) {
            if (bijuuState != null && bijuuState.activeStage() >= 3) {
                ModNetworking.CHANNEL.sendToServer(new ServerboundCastSelectedJutsuPacket(
                        true, false, false, false, false, isControlDown(minecraft),
                        isShiftDown(minecraft)));
                event.setCanceled(true);
            }
            return;
        }

        ModNetworking.CHANNEL.sendToServer(new ServerboundCastSelectedJutsuPacket(
                true,
                minecraft.options.keyUp.isDown(),
                minecraft.options.keyDown.isDown(),
                minecraft.options.keyLeft.isDown(),
                minecraft.options.keyRight.isDown(),
                isControlDown(minecraft),
                isShiftDown(minecraft)
        ));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        // The Wood Human pilot stays visible on the nose; Susanoo 5-6 armor encloses its owner.
        if(AvatarViewState.transformed(event.getEntity())&&!(event.getEntity().getVehicle() instanceof WoodHumanEntity)){event.setCanceled(true);return;}
        if (event.getEntity() instanceof net.minecraft.client.player.AbstractClientPlayer kin
                && org.narutoshinobinations.mod.KinshikiForm.kind(kin) != org.narutoshinobinations.mod.KinshikiForm.NONE
                && KinshikiFormRenderer.render(kin, event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight())) {
            if (KinshikiFormRenderer.compare) return;   // self-test: the normal player drawn beside him
            event.setCanceled(true);   // drawn as Kinshiki
            return;
        }
        ClientDisguiseData.State disguise = ClientDisguiseData.get(event.getEntity().getId());
        if (!renderingDisguise && disguise != null && minecraft.level != null) {
            if (disguise.mode() == 1) {
                event.setCanceled(true);
                event.getPoseStack().pushPose();
                event.getPoseStack().translate(-0.5D, 0.0D, -0.5D);
                minecraft.getBlockRenderer().renderSingleBlock(Block.stateById(disguise.blockStateId()),
                        event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(),
                        OverlayTexture.NO_OVERLAY);
                event.getPoseStack().popPose();
                return;
            }
            if (disguise.mode() == 2) {
                net.minecraft.world.entity.Entity target = ClientDisguiseData.renderEntity(
                        event.getEntity().getId(), event.getEntity(), minecraft.level);
                if (target != null) {
                    event.setCanceled(true);
                    renderingDisguise = true;
                    event.getPoseStack().pushPose();
                    minecraft.getEntityRenderDispatcher().render(target, 0.0D, 0.0D, 0.0D,
                            event.getEntity().getYRot(), event.getPartialTick(), event.getPoseStack(),
                            event.getMultiBufferSource(), event.getPackedLight());
                    event.getPoseStack().popPose();
                    renderingDisguise = false;
                    return;
                }
            }
        }
        ClientBijuuData.State state = ClientBijuuData.get(event.getEntity().getId());
        if (BijuuPlayerVisualRenderer.usesBijuuModel(state)) {
            event.setCanceled(true);
            BijuuPlayerVisualRenderer.render(event.getEntity(), state, event.getPartialTick(),
                    event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
            return;
        }
        if (activeAsenaWolf(minecraft, event.getEntity()) != null
                || activeChinaDragon(minecraft, event.getEntity()) != null
                || insideModel(minecraft, event.getEntity())
                || (state != null && !state.controlled()
                    && state.activeStage() >= 2 && state.activeStage() <= 3)
                ) {
            event.setCanceled(true);
            return;
        }
        if (minecraft.level != null) {
            SusanooEntity susanoo = minecraft.level.getEntitiesOfClass(
                            SusanooEntity.class,
                            event.getEntity().getBoundingBox().inflate(20.0D),
                            entity -> entity.isOwnedBy(event.getEntity())
                    ).stream()
                    .findFirst()
                    .orElse(null);
            if (susanoo != null) {
                event.getPoseStack().translate(0.0D, SusanooRenderer.playerVisualOffset(susanoo.visualStage()), 0.0D);
            }
        }

        Direction wall = ClientChakraWalkVisualData.get(event.getEntity().getUUID());
        if (wall == null) {
            return;
        }

        if (wall.getAxis().isHorizontal()) {
            // Once the upright model is rotated sideways, half of its height becomes its
            // depth toward the wall. Offset by the difference between that new depth and
            // the normal player half-width so the feet never render inside the blocks.
            double wallClearance = Math.max(0.0D,
                    event.getEntity().getBbHeight() * 0.5D
                            - event.getEntity().getBbWidth() * 0.5D + 0.04D);
            event.getPoseStack().translate(-wall.getStepX() * wallClearance, 0.0D,
                    -wall.getStepZ() * wallClearance);
        }
        double pivotY = event.getEntity().getBbHeight() * 0.5D;
        event.getPoseStack().translate(0.0D, pivotY, 0.0D);
        switch (wall) {
            case EAST -> event.getPoseStack().mulPose(Axis.ZP.rotationDegrees(90.0F));
            case WEST -> event.getPoseStack().mulPose(Axis.ZP.rotationDegrees(-90.0F));
            case SOUTH -> event.getPoseStack().mulPose(Axis.XP.rotationDegrees(-90.0F));
            case NORTH -> event.getPoseStack().mulPose(Axis.XP.rotationDegrees(90.0F));
            case UP -> event.getPoseStack().mulPose(Axis.XP.rotationDegrees(180.0F));
            default -> {
            }
        }
        event.getPoseStack().translate(0.0D, -pivotY, 0.0D);
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if(AvatarViewState.transformed(minecraft.player)){event.setCanceled(true);return;}
        if (ClientAnimeJump.comboHands(event)) return;   // the bare-hand combo's fists
        ClientBijuuData.State state = minecraft.player == null ? null : ClientBijuuData.get(minecraft.player.getId());
        // Human Juubi has its own third-person model, but can still form seals in first person.
        boolean humanJuubi = state != null && state.controlled()
                && state.type() == org.narutoshinobinations.mod.BijuuType.JUUBI && state.activeStage() == 5;
        if (minecraft.player != null && (state == null || !BijuuPlayerVisualRenderer.usesBijuuModel(state) || humanJuubi)
                && activeAsenaWolf(minecraft, minecraft.player) == null
                && activeChinaDragon(minecraft, minecraft.player) == null
                && HandSealVisuals.renderFirstPerson(event)) return;
        boolean hidesHands = minecraft.player != null && (activeAsenaWolf(minecraft, minecraft.player) != null
                || activeChinaDragon(minecraft, minecraft.player) != null
                || BijuuPlayerVisualRenderer.usesBijuuModel(state));
        if (!org.narutoshinobinations.mod.OrbHudLayout.showItem(hidesHands,
                event.getItemStack().getItem() instanceof org.narutoshinobinations.mod.JuubiOrbItem)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientPlayerSize(EntityEvent.Size event) {
        if (!(event.getEntity() instanceof net.minecraft.client.player.AbstractClientPlayer player)) return;
        ClientBijuuData.State state = ClientBijuuData.get(player.getId());
        if (state == null || state.type() == null || state.activeStage() < 2 || state.activeStage() > 4) return;
        net.minecraft.world.entity.EntityDimensions dimensions = BijuuManager.playerDimensions(
                state.type(), state.activeStage());
        event.setNewSize(dimensions, true);
        event.setNewEyeHeight(dimensions.height * 0.72F);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void markClientTransformationJump(LivingEvent.LivingJumpEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || event.getEntity() != minecraft.player) return;
        if (clientTransformationStage(minecraft) > 0) {
            TransformationMovementManager.markClientTransformationJump(minecraft.player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClientTransformationJump(LivingEvent.LivingJumpEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || event.getEntity() != minecraft.player) return;

        int stage = clientTransformationStage(minecraft);
        try {
            if (stage <= 0) return;

            double stageMultiplier = switch (stage) {
                case 1 -> 0.25D;
                case 2 -> 0.5D;
                case 3 -> 1.0D;
                default -> 2.0D;
            };
            TransformationMovementManager.applyJump(minecraft.player,
                    ClientSkillData.get(SkillType.TRANSFORMATION_JUMP), stageMultiplier);
        } finally {
            TransformationMovementManager.clearClientTransformationJump(minecraft.player);
            minecraft.player.setDeltaMovement(minecraft.player.getDeltaMovement()
                    .multiply(1,ClientJuubiOrbs.remainingFactor(),1));
        }
    }

    private static int clientTransformationStage(Minecraft minecraft) {
        int stage = 0;
        ClientBijuuData.State bijuu = ClientBijuuData.get(minecraft.player.getId());
        if (bijuu != null && bijuu.controlled()) stage = bijuu.activeStage();
        if (stage <= 0 && minecraft.level != null) {
            stage = minecraft.level.getEntitiesOfClass(SusanooEntity.class,
                            minecraft.player.getBoundingBox().inflate(24.0D),
                            entity -> entity.isOwnedBy(minecraft.player) && entity.isAlive())
                    .stream().mapToInt(SusanooEntity::visualStage).max().orElse(0);
        }
        return stage;
    }

    private static AsenaWolfEntity activeAsenaWolf(Minecraft minecraft,
                                                    net.minecraft.world.entity.player.Player player) {
        if (minecraft.level == null || player == null) return null;
        return minecraft.level.getEntitiesOfClass(AsenaWolfEntity.class,
                        player.getBoundingBox().inflate(8.0D), wolf -> wolf.isOwnedBy(player) && wolf.isAlive())
                .stream().findFirst().orElse(null);
    }

    /** A stone, a fly or El Cid on his horse: the model alone is seen. */
    private static boolean insideModel(Minecraft minecraft, net.minecraft.world.entity.player.Player player) {
        return minecraft.level != null && !minecraft.level.getEntitiesOfClass(org.narutoshinobinations.mod.JutsuModelEntity.class,
                player.getBoundingBox().inflate(8.0D), model -> model.hidesWearer() && model.followed() == player).isEmpty();
    }

    private static ChinaCelestialDragonEntity activeChinaDragon(Minecraft minecraft,
                                                                 net.minecraft.world.entity.player.Player player) {
        if (minecraft.level == null || player == null) return null;
        return minecraft.level.getEntitiesOfClass(ChinaCelestialDragonEntity.class,
                        player.getBoundingBox().inflate(12.0D), dragon -> dragon.isOwnedBy(player) && dragon.isAlive())
                .stream().findFirst().orElse(null);
    }

    private static BijuuEntity activeBijuu(Minecraft minecraft,
                                            net.minecraft.world.entity.player.Player player) {
        if (minecraft.level == null || player == null) return null;
        return minecraft.level.getEntitiesOfClass(BijuuEntity.class,
                        player.getBoundingBox().inflate(32.0D), entity -> entity.isOwnedBy(player) && entity.isAlive())
                .stream().findFirst().orElse(null);
    }
}
