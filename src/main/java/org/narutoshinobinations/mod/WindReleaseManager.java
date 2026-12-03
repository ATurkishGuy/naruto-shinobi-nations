package org.narutoshinobinations.mod;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public final class WindReleaseManager {
    private static final Set<UUID> FEATHERFALL = new HashSet<>();

    private WindReleaseManager() {
    }

    public static boolean toggleFeatherfall(ServerPlayer player) {
        UUID id = player.getUUID();

        if (FEATHERFALL.remove(id)) {
            player.removeEffect(MobEffects.SLOW_FALLING);
            player.displayClientMessage(ModText.text("message.featherfall_deactivated"), true);
            return true;
        }

        if (PlayerSkillData.getChakra(player) < 5) {
            player.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
            return false;
        }

        FEATHERFALL.add(id);
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, false, false));
        player.displayClientMessage(ModText.text("message.featherfall_activated", 5), true);
        return true;
    }

    public static void tick(ServerPlayer player) {
        if (!FEATHERFALL.contains(player.getUUID())) {
            return;
        }

        if (!player.isAlive() || !PlayerJutsuUnlockData.hasUnlocked(player, JutsuType.WIND_FEATHERFALL)) {
            deactivate(player, false);
            return;
        }

        if (player.tickCount % 20 == 0 && !PlayerSkillData.consumeChakra(player, 5)) {
            deactivate(player, true);
            return;
        }

        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, false, false));

        if (player.tickCount % 10 == 0) {
            player.serverLevel().sendParticles(
                    ParticleTypes.CLOUD,
                    player.getX(), player.getY() + 0.15D, player.getZ(),
                    5, 0.35D, 0.08D, 0.35D, 0.025D
            );
        }
    }

    public static void deactivate(ServerPlayer player, boolean notify) {
        if (FEATHERFALL.remove(player.getUUID())) {
            player.removeEffect(MobEffects.SLOW_FALLING);

            if (notify) {
                player.displayClientMessage(ModText.text("message.featherfall_ended_chakra"), true);
            }
        }
    }
}
