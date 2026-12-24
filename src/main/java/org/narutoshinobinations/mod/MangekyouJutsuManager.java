package org.narutoshinobinations.mod;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class MangekyouJutsuManager {
    private static final int PREPARATION_TICKS = 40;
    private static final EnumSet<JutsuType> DELAYED = EnumSet.of(
            JutsuType.UCHIHA_AMATERASU_GROUND,
            JutsuType.UCHIHA_AMATERASU_TARGET,
            JutsuType.UCHIHA_KAMUI_LONG_RANGE,
            JutsuType.UCHIHA_IZANAGI,
            JutsuType.UCHIHA_TSUKUYOMI,
            JutsuType.UCHIHA_SUSANOO
    );
    static { DELAYED.addAll(MangekyouPowers.ALL); }
    private static final Map<UUID, PendingCast> PENDING = new HashMap<>();

    private MangekyouJutsuManager() {
    }

    public static boolean isDelayed(JutsuType type) {
        return DELAYED.contains(type);
    }

    public static boolean start(ServerPlayer player, JutsuType type) {
        boolean isKamuiTravel = type == JutsuType.KAMUI_DIMENSION_TRAVEL;
        boolean ownsRequiredEye = isKamuiTravel
                ? PlayerMangekyouData.hasType(player, MangekyouType.OBITO_KAMUI)
                : type == JutsuType.UCHIHA_SUSANOO || type == JutsuType.UCHIHA_IZANAGI
                || PlayerMangekyouData.getOwnedTypes(player).stream().anyMatch(eye -> eye.owns(type));
        if (!ownsRequiredEye) {
            player.displayClientMessage(ModText.text(
                    "message.mangekyou.wrong_family", PlayerMangekyouData.ensureType(player).displayComponent()
            ), true);
            return false;
        }
        if (type == JutsuType.KAMUI_DIMENSION_TRAVEL) {
            if (!PlayerSkillData.consumeChakra(player, type.chakraCost())) {
                player.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
                return false;
            }
            boolean success = KamuiDimensions.toggle(player);
            if (!success) PlayerSkillData.restoreChakra(player, type.chakraCost());
            return success;
        }

        if ((type == JutsuType.UCHIHA_AMATERASU_GROUND
                || type == JutsuType.UCHIHA_AMATERASU_TARGET) && player.isShiftKeyDown()) {
            int removed = AmaterasuManager.extinguishAll(player.getServer(), player.getUUID());
            player.displayClientMessage(ModText.text("message.amaterasu.extinguished", removed), true);
            return true;
        }
        if (type == JutsuType.UCHIHA_KAGUTSUCHI && SusanooManager.flames(player)) return true;
        if (PENDING.containsKey(player.getUUID())) {
            player.displayClientMessage(ModText.text("message.mangekyou.already_preparing"), true);
            return false;
        }

        UUID lockedTarget = null;
        if (type == JutsuType.UCHIHA_KAMUI_TOUCH) {
            lockedTarget = KamuiJutsuManager.findTouchTargetId(player);
            if (lockedTarget == null) {
                player.displayClientMessage(ModText.text("message.kamui.touch_required"), true);
                return false;
            }
        }
        if (type == JutsuType.UCHIHA_KAMUI_LONG_RANGE) {
            lockedTarget = KamuiJutsuManager.findLongRangeTargetId(player);
            if (lockedTarget == null) {
                player.displayClientMessage(ModText.text("message.no_valid_target"), true);
                return false;
            }
        }
        if (type == JutsuType.UCHIHA_TSUKUYOMI || MangekyouPowers.LOCKED.contains(type)) {
            lockedTarget = TsukuyomiManager.findTargetId(player);
            if (lockedTarget == null) {
                player.displayClientMessage(ModText.text("message.tsukuyomi.no_target"), true);
                return false;
            }
        }
        if (!PlayerSkillData.consumeChakra(player, type.chakraCost())) {
            player.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
            return false;
        }

        PENDING.put(player.getUUID(), new PendingCast(
                type,
                lockedTarget,
                player.level().getGameTime() + (MangekyouPowers.QUICK.contains(type) ? 3 : PREPARATION_TICKS)
        ));
        player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT,
                SoundSource.PLAYERS, 0.8F, 0.55F);
        player.displayClientMessage(ModText.text("message.mangekyou.preparing", type.displayComponent()), true);
        return true;
    }

    public static void tick(ServerPlayer player) {
        PendingCast pending = PENDING.get(player.getUUID());
        if (pending == null) {
            return;
        }
        if (!player.isAlive()) {
            PENDING.remove(player.getUUID());
            return;
        }
        if (!pending.type().hasRequiredActiveEye(player, false)) {
            PENDING.remove(player.getUUID());
            PlayerSkillData.restoreChakra(player, pending.type().chakraCost());
            pending.type().hasRequiredActiveEye(player, true);
            return;
        }

        if (player.tickCount % 2 == 0 && !MangekyouPowers.ALL.contains(pending.type())) {
            player.serverLevel().sendParticles(ModParticles.SHARINGAN_TRACE.get(),
                    player.getX(), player.getEyeY() - 0.08D, player.getZ(),
                    5, 0.22D, 0.10D, 0.22D, 0.015D);
        }
        if (player.level().getGameTime() < pending.completesAt()) {
            return;
        }

        PENDING.remove(player.getUUID());
        boolean success = complete(player, pending);
        if (!success) {
            PlayerSkillData.restoreChakra(player, pending.type().chakraCost());
            player.displayClientMessage(ModText.text("message.mangekyou.failed"), true);
            return;
        }
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS, 1.1F, 0.65F);
    }

    public static void cancel(ServerPlayer player) {
        PENDING.remove(player.getUUID());
    }

    public static boolean cancel(ServerPlayer player, JutsuType type) {
        PendingCast pending = PENDING.get(player.getUUID());
        if (pending == null || pending.type() != type) {
            return false;
        }
        PENDING.remove(player.getUUID());
        return true;
    }

    private static boolean complete(ServerPlayer player, PendingCast pending) {
        return switch (pending.type()) {
            case UCHIHA_AMATERASU_GROUND -> AmaterasuManager.castGround(player);
            case UCHIHA_AMATERASU_TARGET -> AmaterasuManager.castTarget(player);
            case UCHIHA_KAMUI_TOUCH -> KamuiJutsuManager.castTouchLocked(player, pending.lockedTarget());
            case UCHIHA_KAMUI_INTANGIBILITY -> KamuiJutsuManager.toggleIntangibility(player, 0);
            case UCHIHA_KAMUI_LONG_RANGE -> KamuiJutsuManager.castLongRangeLocked(player, pending.lockedTarget());
            case UCHIHA_IZANAGI -> IzanagiManager.toggle(player);
            case UCHIHA_TSUKUYOMI -> TsukuyomiManager.castLocked(player, pending.lockedTarget());
            case UCHIHA_SUSANOO -> SusanooManager.cast(player);
            case KAMUI_DIMENSION_TRAVEL -> KamuiDimensions.toggle(player);
            default -> MangekyouPowers.cast(player, pending.type(),
                    pending.lockedTarget() != null && player.serverLevel().getEntity(pending.lockedTarget()) instanceof net.minecraft.world.entity.LivingEntity target && target.isAlive() ? target : null);
        };
    }

    private record PendingCast(JutsuType type, UUID lockedTarget, long completesAt) {
    }
}
