package org.narutoshinobinations.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.KinshikiCombo;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/**
 * Kaguya's No Gravity dimension on the client (user, 19 Dec 2026: "players move in the air, not like creative: with their
 * arms or a pushing force, throwing a jutsu out behind"). Off the ground with no pull: the movement keys paddle slowly the
 * way one looks (arms), and Jump throws a chakra burst behind for a real push (KaguyaDimensionSeal.push shows it).
 * Heavy and light gravity need nothing here: Forge's gravity attribute already flies the player.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT)
public final class ClientGravity {
    private static boolean jumpWasDown;
    private static long lastPush;

    private ClientGravity() {}

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (event.phase != TickEvent.Phase.END || player == null || mc.isPaused()) return;
        boolean jump = mc.options.keyJump.isDown();
        boolean jumped = jump && !jumpWasDown;
        jumpWasDown = jump;
        // Hair Bind: right click held, nothing in the hand, an empty jutsu slot, her hair on someone -> reel them in
        if (mc.screen == null && player.tickCount % 2 == 0 && mc.options.keyUse.isDown() && player.getMainHandItem().isEmpty()
                && !org.narutoshinobinations.mod.ClientJutsuBarData.isSlotUsable(org.narutoshinobinations.mod.ClientJutsuBarData.getSelectedSlot())
                && !player.level().getEntitiesOfClass(org.narutoshinobinations.mod.JutsuModelEntity.class, player.getBoundingBox().inflate(24),
                        w -> w.kind().equals("kaguya_hair_wrap") && w.tethered() == player).isEmpty())
            ModNetworking.CHANNEL.sendToServer(new KinshikiCombo.Swing(KinshikiCombo.HAIR_PULL));
        if (player.getAttributeValue(ForgeMod.ENTITY_GRAVITY.get()) > 1.0E-3 || player.onGround() || player.getAbilities().flying
                || player.isInWater() || player.isPassenger() || mc.screen != null) return;
        Vec3 look = player.getLookAngle();
        Vec3 right = new Vec3(-look.z, 0, look.x).normalize();
        Vec3 v = player.getDeltaMovement();
        // arms: a slow paddle along the look (W/S) and to the side (A/D)
        v = v.add(look.scale(player.zza * 0.012)).add(right.scale(-player.xxa * 0.008));
        long now = player.level().getGameTime();
        if (jumped && now - lastPush >= 8) {   // a burst of chakra thrown out behind
            lastPush = now;
            v = v.add(look.scale(0.55));
            ModNetworking.CHANNEL.sendToServer(new KinshikiCombo.Swing(KinshikiCombo.ZERO_G_PUSH));
        }
        if (v.length() > 1.4) v = v.normalize().scale(1.4);
        player.setDeltaMovement(v);
    }
}
