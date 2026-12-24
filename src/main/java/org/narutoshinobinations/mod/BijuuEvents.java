package org.narutoshinobinations.mod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class BijuuEvents {
    private BijuuEvents() {}

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !(event.getTarget() instanceof LivingEntity target)) return;
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof BijuuDefeatTokenItem token)) return;
        token.sealInto(player, target, stack);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        BijuuManager.tick(player);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer victim && PlayerBijuuData.activeStage(victim) >= 4) {
            float multiplier = PlayerBijuuData.type(victim) == BijuuType.ISOBU ? 0.015F : 0.05F;
            event.setAmount(event.getAmount() * Senjutsu.beastArmour(multiplier, PlayerBijuuData.type(victim) == BijuuType.JUUBI, event.getSource(), victim));
        }
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            // an explosion names its owner as the direct source too: a Bijuu Bomb is no left click
            boolean melee = event.getSource().getDirectEntity() == attacker && !event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION) && PlayerBijuuData.activeStage(attacker) > 0
                    && !AvatarCombatManager.scriptedDamage(attacker) && !LegacySkillJutsuManager.isScriptedDamage(attacker);
            // Runs after the main hurt handler, so the left click is already taijutsu/gate/seal buffed.
            // Jutsu and other indirect damage keep the flat stage bonus.
            event.setAmount(melee ? event.getAmount() * AvatarCombatRules.BIJUU_MELEE_MULTIPLIER
                    : event.getAmount() + BijuuManager.attackBonus(attacker));
            BijuuManager.onFullFormAttack(attacker, event.getEntity());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof BijuuEntity bijuu && !bijuu.isAvatar()) {
            // Uncontrolled Stage 1-3 bodies use only 20% of the former NPC jump.
            // Wild/full Bijuu retain the original H-screen Jump 500 equivalent.
            double multiplier = bijuu.isBerserk() && bijuu.formStage() >= 1 && bijuu.formStage() <= 3
                    ? 2.7D : 15.0D;
            bijuu.setDeltaMovement(bijuu.getDeltaMovement().multiply(1.0D, multiplier, 1.0D));
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        int stage = PlayerBijuuData.activeStage(player);
        if (stage >= 4 && BijuuManager.isControlledForm(player)) {
            // Controlled/bonded forms keep 60% of their previous jump strength.
            double multiplier = PlayerBijuuData.type(player) == BijuuType.MATATABI ? 3.0D : 2.4D;
            player.setDeltaMovement(player.getDeltaMovement().multiply(1.0D, multiplier, 1.0D));
        } else if (stage > 0 && BijuuManager.isControlledForm(player)) {
            double boost = switch (stage) { case 1 -> 0.18D; case 2 -> 0.39D; default -> 0.66D; };
            player.setDeltaMovement(player.getDeltaMovement().add(0.0D, boost, 0.0D));
        }
        TransformationMovementManager.applyJump(player);
        AirMomentumManager.capture(player);
    }

    @SubscribeEvent
    public static void onPlayerSize(EntityEvent.Size event) {
        if (!(event.getEntity() instanceof Player player)) return;
        int stage;
        BijuuType type;
        if (player instanceof ServerPlayer serverPlayer) {
            stage = PlayerBijuuData.activeStage(serverPlayer);
            type = PlayerBijuuData.type(serverPlayer);
        } else {
            return;
        }
        if (stage < 2 || stage > 4 || type == null) return;
        net.minecraft.world.entity.EntityDimensions dimensions = BijuuManager.playerDimensions(type, stage);
        event.setNewSize(dimensions, true);
        event.setNewEyeHeight(dimensions.height * 0.72F);
    }
}
