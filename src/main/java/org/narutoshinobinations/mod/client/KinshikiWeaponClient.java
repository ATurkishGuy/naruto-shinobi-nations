package org.narutoshinobinations.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.KinshikiCombo;
import org.narutoshinobinations.mod.KinshikiWeaponItem;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/**
 * Kinshiki's weapons on the client: every attack click is a combo blow (KinshikiCombo.Swing) instead of a vanilla hit or
 * dig; the combo keys pick the move (Ctrl dash, Shift ground, Alt technique; in the air or looking steeply down: the
 * slam). The dash and the slam move the player here, since the client owns its motion. The Visual packet starts the
 * player's pose (ShinobiComboPose, clip animation.kinshiki_combo.<weapon>_<move>) and the swoosh.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT)
public final class KinshikiWeaponClient {
    private static long lastPush, lastUse;

    private KinshikiWeaponClient() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void click(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (!event.isAttack() || player == null || mc.screen != null
                || !(player.getMainHandItem().getItem() instanceof KinshikiWeaponItem)) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        boolean low = SkillKeyMappings.held(SkillKeyMappings.COMBO_LOW), dash = SkillKeyMappings.held(SkillKeyMappings.COMBO_DASH),
                art = SkillKeyMappings.held(SkillKeyMappings.COMBO_ART);
        KinshikiWeaponItem.Form form = ((KinshikiWeaponItem) player.getMainHandItem().getItem()).form;
        if (art && form == KinshikiWeaponItem.Form.ODACHI) return;   // the whirl: sent from tick() while held
        boolean air = !player.onGround() && !player.isInWater() && !player.getAbilities().flying && !player.onClimbable();
        // Shift in the air brings the kanabo down; no other weapon slams (user, 19 Dec 2026)
        int move = air && low && form == KinshikiWeaponItem.Form.KANABO ? KinshikiCombo.SLAM : art ? KinshikiCombo.ART
                : low ? KinshikiCombo.LOW : dash ? KinshikiCombo.DASH : 0;
        long now = player.level().getGameTime();
        if ((move == KinshikiCombo.DASH || move == KinshikiCombo.SLAM) && Math.abs(now - lastPush) >= 12) {
            lastPush = now;
            Vec3 v = player.getDeltaMovement();
            if (move == KinshikiCombo.DASH && player.onGround()) {
                player.setDeltaMovement(v.add(Vec3.directionFromRotation(0, player.getYRot()).scale(1.7)).add(0, 0.1, 0));
            } else if (move == KinshikiCombo.SLAM && air) {
                player.setDeltaMovement(v.x * 0.3, -1.7, v.z * 0.3);
            }
        }
        ModNetworking.CHANNEL.sendToServer(new KinshikiCombo.Swing(move));
    }

    /** The spear's right click (user, 19 Dec 2026): Ctrl throws the spear, Alt throws the shield (or calls it back). */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void use(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (!event.isUseItem() || player == null || mc.screen != null || player.isShiftKeyDown()
                || !(player.getMainHandItem().getItem() instanceof KinshikiWeaponItem w) || w.form != KinshikiWeaponItem.Form.TRIDENT) return;
        int move = SkillKeyMappings.held(SkillKeyMappings.COMBO_ART) ? KinshikiCombo.TOSS
                : SkillKeyMappings.held(SkillKeyMappings.COMBO_DASH) ? KinshikiCombo.SPEAR : -1;
        if (move < 0) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        long now = player.level().getGameTime();
        if (now - lastUse < 6) return;   // a held key repeats the use: one throw per press
        lastUse = now;
        ModNetworking.CHANNEL.sendToServer(new KinshikiCombo.Swing(move));
    }

    /** Alt + attack held with the odachi: the whirl, every 4 ticks while both are down. */
    @SubscribeEvent
    public static void tick(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END || player == null || mc.screen != null || player.tickCount % 4 != 0) return;
        if (player.getMainHandItem().getItem() instanceof KinshikiWeaponItem w && w.form == KinshikiWeaponItem.Form.ODACHI
                && mc.options.keyAttack.isDown() && SkillKeyMappings.held(SkillKeyMappings.COMBO_ART)) {
            ModNetworking.CHANNEL.sendToServer(new KinshikiCombo.Swing(KinshikiCombo.WHIRL));
        }
    }

    /** First person: the odachi's twin or the shield in the empty left hand, where the vanilla hand draws nothing. */
    @SubscribeEvent
    public static void hands(net.minecraftforge.client.event.RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (event.getHand() != net.minecraft.world.InteractionHand.OFF_HAND || player == null || !event.getItemStack().isEmpty()) return;
        net.minecraft.world.item.ItemStack left = KinshikiFormRenderer.leftHand(player);
        if (left.isEmpty()) return;
        var pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-0.56F, -0.52F + event.getEquipProgress() * -0.6F, -0.72F);
        mc.gameRenderer.itemInHandRenderer.renderItem(player, left, net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_LEFT_HAND, true,
                pose, event.getMultiBufferSource(), event.getPackedLight());
        pose.popPose();
    }

    /** A blow of someone's weapon combo (KinshikiCombo.Visual), this player's too. */
    /** KinshikiForm.Sync: the player's size follows the form at once (the client half of the packet). */
    public static void refreshSize(int entityId) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level != null && level.getEntity(entityId) instanceof net.minecraft.world.entity.player.Player player) player.refreshDimensions();
    }

    public static void blow(int entityId, int form, int move) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(entityId) instanceof AbstractClientPlayer player)) return;
        String weapon = KinshikiWeaponItem.Form.values()[form].id;
        ShinobiComboPose.startClip(player, "animation.kinshiki_combo." + weapon + "_" + KinshikiCombo.MOVES[move], level.getGameTime());
        if (move == KinshikiCombo.TOSS || move == KinshikiCombo.CATCH) return;   // the shield is its own flying model
        boolean finisher = move == 3 || move >= KinshikiCombo.CHAIN;
        float big = org.narutoshinobinations.mod.KinshikiForm.on(player) ? 1.6F : 1.0F;   // the 3.3-block body swings wider
        // the trail baked from this very clip (none for the spear's throw: it has its own)
        ComboFx.kinshikiClip(player, weapon + "_" + KinshikiCombo.MOVES[move], (finisher ? 1.5F : 1.25F) * big);
    }
}
