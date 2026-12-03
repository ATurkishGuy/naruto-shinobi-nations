package org.narutoshinobinations.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

public final class IzanagiManager {
    private static final String ACTIVE_KEY = "NarutoShinobiNationsIzanagiActive";
    private static final String COOLDOWN_KEY = "NarutoShinobiNationsIzanagiCooldown";
    private static final int CHAKRA_PER_SECOND = 100;
    private static final int COOLDOWN_TICKS = 20 * 120;

    private IzanagiManager() {
    }

    public static boolean toggle(ServerPlayer player) {
        if (!AdminContentPolicy.checkJutsu(player,JutsuType.UCHIHA_IZANAGI.key(),true)) return false;
        CompoundTag data = player.getPersistentData();
        if (data.getBoolean(ACTIVE_KEY)) {
            data.putBoolean(ACTIVE_KEY, false);
            player.displayClientMessage(ModText.text("message.izanagi.deactivated"), true);
            return true;
        }

        long now = player.serverLevel().getGameTime();
        long remaining = data.getLong(COOLDOWN_KEY) - now;
        if (remaining > 0L) {
            player.displayClientMessage(ModText.text(
                    "message.cooldown",
                    String.format(java.util.Locale.ROOT, "%.1f", remaining / 20.0D)
            ), true);
            return false;
        }
        if (PlayerSkillData.getChakra(player) < CHAKRA_PER_SECOND) {
            player.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
            return false;
        }

        data.putBoolean(ACTIVE_KEY, true);
        data.putLong(COOLDOWN_KEY, now + COOLDOWN_TICKS);
        player.displayClientMessage(ModText.text("message.izanagi.activated"), true);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE,
                SoundSource.PLAYERS, 1.0F, 0.65F);
        return true;
    }

    public static void tick(ServerPlayer player) {
        if (!AdminContentPolicy.jutsuAllowed(player,JutsuType.UCHIHA_IZANAGI.key())) {
            player.getPersistentData().putBoolean(ACTIVE_KEY,false);
            return;
        }
        if (!player.getPersistentData().getBoolean(ACTIVE_KEY) || player.tickCount % 20 != 0) {
            return;
        }
        if (!PlayerSkillData.consumeChakra(player, CHAKRA_PER_SECOND)) {
            player.getPersistentData().putBoolean(ACTIVE_KEY, false);
            player.displayClientMessage(ModText.text("message.izanagi.ended_chakra"), true);
        }
    }

    public static boolean preventDeath(ServerPlayer player, LivingDeathEvent event) {
        if (!AdminContentPolicy.jutsuAllowed(player,JutsuType.UCHIHA_IZANAGI.key())) {
            player.getPersistentData().putBoolean(ACTIVE_KEY,false);
            return false;
        }
        if (!player.getPersistentData().getBoolean(ACTIVE_KEY)) {
            return false;
        }

        player.getPersistentData().putBoolean(ACTIVE_KEY, false);
        event.setCanceled(true);
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(10.0F);
        player.clearFire();
        player.removeAllEffects();
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 2, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 4, false, true));
        player.invulnerableTime = 60;
        player.fallDistance = 0.0F;
        player.displayClientMessage(ModText.text("message.izanagi.rewritten"), false);
        player.serverLevel().sendParticles(
                ModParticles.SHARINGAN_TRACE.get(),
                player.getX(), player.getY() + 1.0D, player.getZ(),
                120, 1.2D, 1.4D, 1.2D, 0.04D
        );
        return true;
    }
}
