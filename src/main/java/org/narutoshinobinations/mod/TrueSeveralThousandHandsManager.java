package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** Owns activation/deactivation while the entity owns the active combat lifecycle. */
public final class TrueSeveralThousandHandsManager {
    public static final int ACTIVATION_CHAKRA = 10_000;

    private TrueSeveralThousandHandsManager() {
    }

    public static boolean cast(ServerPlayer player) {
        TrueSeveralThousandHandsEntity existing = findOwnedManifestation(player);
        if (existing != null) {
            existing.deactivate(true);
            return true;
        }

        if (WoodHumanManager.active(player) != null || SusanooManager.isActive(player)
                || PlayerBijuuData.activeStage(player) > 0 || player.isPassenger()) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.avatar.other_form"), true);
            return false;
        }

        if (!PlayerSkillData.consumeChakra(player, ACTIVATION_CHAKRA)) {
            player.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
            return false;
        }

        ServerLevel level = player.serverLevel();
        TrueSeveralThousandHandsEntity manifestation = ModEntities.TRUE_SEVERAL_THOUSAND_HANDS.get().create(level);
        if (manifestation == null) {
            PlayerSkillData.restoreChakra(player, ACTIVATION_CHAKRA);
            return false;
        }

        manifestation.setOwnerUuid(player.getUUID());
        LivingEntity lastTarget = player.getLastHurtMob();
        if (lastTarget != null && lastTarget.isAlive() && lastTarget.level() == level) {
            manifestation.setSalvoTarget(lastTarget);
        }
        manifestation.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
        level.addFreshEntity(manifestation);
        player.startRiding(manifestation, true);
        level.playSound(null, BlockPos.containing(manifestation.position()), SoundEvents.WOOD_PLACE,
                SoundSource.PLAYERS, 4.0F, 0.55F);
        player.displayClientMessage(ModText.text("message.true_hands.activated"), true);
        return true;
    }

    public static boolean toggleAttackMode(ServerPlayer player) {
        TrueSeveralThousandHandsEntity existing = findOwnedManifestation(player);
        if (existing == null || player.getVehicle() != existing) {
            return false;
        }
        existing.toggleAttackMode(player);
        return true;
    }

    private static TrueSeveralThousandHandsEntity findOwnedManifestation(ServerPlayer player) {
        for (ServerLevel level : player.server.getAllLevels()) {
            for (var entity : level.getAllEntities()) {
                if (entity instanceof TrueSeveralThousandHandsEntity manifestation
                        && manifestation.isOwnedBy(player.getUUID())) {
                    return manifestation;
                }
            }
        }
        return null;
    }
}
