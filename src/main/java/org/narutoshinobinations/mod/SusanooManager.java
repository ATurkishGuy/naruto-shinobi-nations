package org.narutoshinobinations.mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/** Server-authoritative six-stage Susanoo controller and chakra shield. */
public final class SusanooManager {
    private static final int MAX_STAGE = 6;
    private static final int[] ACTIVATION_COST = {0, 650, 900, 1300, 1900, 2800, 4200};
    private static final int[] MAINTENANCE_COST = {0, 8, 16, 30, 50, 80, 120};
    private static final float[] MAX_ABSORPTION_PER_HIT = {0.0F, 6.0F, 12.0F, 22.0F, 38.0F, 64.0F, 110.0F};
    private static final float[] CHAKRA_PER_DAMAGE = {0.0F, 12.0F, 10.0F, 8.0F, 6.0F, 5.0F, 4.0F};
    private static final Map<UUID, SusanooEntity> ACTIVE = new HashMap<>();
    private static final Map<UUID, FlightState> FLIGHT_STATES = new HashMap<>();
    private static final Set<UUID> PENETRATING_DAMAGE = new HashSet<>();

    private SusanooManager() {
    }

    public static void handleKey(ServerPlayer player, boolean deactivate) {
        if (deactivate) {
            MangekyouJutsuManager.cancel(player, JutsuType.UCHIHA_SUSANOO);
            deactivate(player, true);
            return;
        }

        if (WoodHumanManager.active(player)!=null || PlayerBijuuData.activeStage(player)>0 || player.isPassenger()) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.avatar.other_form"),true);
            return;
        }

        if (!hasRequiredActiveEye(player)) {
            return;
        }

        SusanooEntity active = activeEntity(player);
        if (active != null) {
            if (active.stage() >= PlayerJutsuUnlockData.getUnlockedSusanooStage(player)) {
                player.displayClientMessage(ModText.text(
                        "message.susanoo.stage_locked", active.stage() + 1
                ), true);
                return;
            }
            advance(player, 0);
            return;
        }

        if (!JutsuType.UCHIHA_SUSANOO.hasRequirements(player, true, false)) {
            return;
        }
        if (PlayerJutsuUnlockData.getUnlockedSusanooStage(player) < 1) {
            player.displayClientMessage(ModText.text("message.susanoo.not_unlocked"), true);
            return;
        }

        MangekyouJutsuManager.start(player, JutsuType.UCHIHA_SUSANOO);
    }

    /** Called after the normal three-second Mangekyou preparation and its prepaid chakra cost. */
    public static boolean cast(ServerPlayer player) {
        if(WoodHumanManager.active(player)!=null || PlayerBijuuData.activeStage(player)>0 || player.isPassenger())return false;
        if (!hasRequiredActiveEye(player)) {
            return false;
        }
        if (!JutsuType.UCHIHA_SUSANOO.hasRequirements(player, true, false)) {
            return false;
        }
        int unlockedStage = PlayerJutsuUnlockData.getUnlockedSusanooStage(player);
        if (unlockedStage < 1) {
            player.displayClientMessage(ModText.text("message.susanoo.not_unlocked"), true);
            return false;
        }
        if (stage(player) >= unlockedStage) {
            int prepaid = Mth.ceil(JutsuType.UCHIHA_SUSANOO.chakraCost()
                    * ClanJutsuManager.chakraCostMultiplier(player));
            PlayerSkillData.restoreChakra(player, prepaid);
            if (unlockedStage >= MAX_STAGE) {
                player.displayClientMessage(ModText.text("message.susanoo.maximum_stage"), true);
            } else {
                player.displayClientMessage(ModText.text("message.susanoo.stage_locked", unlockedStage + 1), true);
            }
            return true;
        }
        return advance(player, JutsuType.UCHIHA_SUSANOO.chakraCost());
    }

    public static void tick(ServerPlayer player) {
        SusanooEntity entity = activeEntity(player);
        if (entity == null) {
            return;
        }

        if (!player.isAlive() || player.isRemoved() || entity.level() != player.level()) {
            deactivate(player, false);
            return;
        }

        if (PlayerSkillData.getChakra(player) <= 0) {
            player.displayClientMessage(ModText.text("message.susanoo.chakra_exhausted"), true);
            deactivate(player, false);
            return;
        }

        if (entity.stage() == MAX_STAGE) {
            grantStageSixFlight(player);
        } else {
            restoreFlight(player);
        }

        if (player.tickCount % 20 != 0) {
            return;
        }

        int cost = ShinobiArmorSet.susanooCost(player, maintenanceCost(entity.stage()));
        if (PlayerSkillData.getChakra(player) < cost) {
            PlayerSkillData.drainChakra(player, PlayerSkillData.getChakra(player));
            player.displayClientMessage(ModText.text("message.susanoo.chakra_exhausted"), true);
            deactivate(player, false);
            return;
        }

        PlayerSkillData.drainChakra(player, cost);
    }

    public static boolean handleLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || PENETRATING_DAMAGE.contains(player.getUUID())
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || activeEntity(player) == null) {
            return false;
        }

        float remaining = absorbDamage(player, event.getAmount());
        if (remaining <= 0.001F) {
            event.setCanceled(true);
        } else {
            event.setAmount(remaining);
        }
        return true;
    }

    public static boolean absorbDirectHit(ServerPlayer owner, DamageSource source, float amount) {
        if (activeEntity(owner) == null || source.getEntity() == owner) {
            return false;
        }

        float remaining = absorbDamage(owner, amount);
        if (remaining > 0.001F && owner.isAlive()) {
            PENETRATING_DAMAGE.add(owner.getUUID());
            try {
                owner.hurt(source, remaining);
            } finally {
                PENETRATING_DAMAGE.remove(owner.getUUID());
            }
        }
        return true;
    }

    public static void deactivate(ServerPlayer player, boolean showMessage) {
        AvatarCombatManager.clear(player.getUUID());
        WoodHumanDragonEntity.releasePlayer(player.getUUID());
        SusanooEntity entity = ACTIVE.remove(player.getUUID());
        if (entity != null && !entity.isRemoved()) {
            entity.discard();
        }
        restoreFlight(player);

        if (showMessage && entity != null) {
            player.displayClientMessage(ModText.text("message.susanoo.deactivated"), true);
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE,
                    SoundSource.PLAYERS, 0.9F, 0.65F);
        }
    }

    public static boolean isActive(ServerPlayer player) {
        return activeEntity(player) != null;
    }

    public static int stage(ServerPlayer player) {
        SusanooEntity entity = activeEntity(player);
        return entity == null ? 0 : entity.stage();
    }

    public static int activationCost(int stage) {
        return ACTIVATION_COST[Mth.clamp(stage, 1, MAX_STAGE)];
    }

    public static int maintenanceCost(int stage) {
        return MAINTENANCE_COST[Mth.clamp(stage, 1, MAX_STAGE)];
    }

    private static boolean advance(ServerPlayer player, int prepaidChakra) {
        SusanooEntity entity = activeEntity(player);
        int currentStage = entity == null ? 0 : entity.stage();
        int unlockedStage = PlayerJutsuUnlockData.getUnlockedSusanooStage(player);
        if (currentStage >= MAX_STAGE) {
            player.displayClientMessage(ModText.text("message.susanoo.maximum_stage"), true);
            return true;
        }
        if (currentStage >= unlockedStage) {
            player.displayClientMessage(ModText.text("message.susanoo.stage_locked", currentStage + 1), true);
            return false;
        }

        int nextStage = currentStage + 1;
        int amountDue = ShinobiArmorSet.susanooCost(player, Math.max(0, activationCost(nextStage) - Math.max(0, prepaidChakra)));
        if (amountDue > 0 && !PlayerSkillData.consumeChakra(player, amountDue)) {
            player.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
            return false;
        }

        if (entity == null) {
            if (!(player.level() instanceof ServerLevel level)) {
                if (amountDue > 0) {
                    PlayerSkillData.restoreChakra(player, amountDue);
                }
                return false;
            }

            entity = SusanooEntity.create(level, player, nextStage);
            if (!level.addFreshEntity(entity)) {
                if (amountDue > 0) {
                    PlayerSkillData.restoreChakra(player, amountDue);
                }
                return false;
            }
            ACTIVE.put(player.getUUID(), entity);
        } else {
            entity.setStage(nextStage);
        }

        if (nextStage == MAX_STAGE) {
            grantStageSixFlight(player);
        }

        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE,
                SoundSource.PLAYERS, 1.0F + nextStage * 0.06F, 0.72F - nextStage * 0.035F);
        player.displayClientMessage(ModText.text(
                currentStage == 0 ? "message.susanoo.activated_stage" : "message.susanoo.advanced_stage",
                nextStage,
                maintenanceCost(nextStage)
        ), true);
        return true;
    }

    private static float absorbDamage(ServerPlayer player, float incomingDamage) {
        SusanooEntity entity = activeEntity(player);
        if (entity == null || incomingDamage <= 0.0F) {
            return incomingDamage;
        }

        int stage = entity.stage();
        float attemptedAbsorption = Math.min(incomingDamage, MAX_ABSORPTION_PER_HIT[stage]);
        float chakraPerDamage = CHAKRA_PER_DAMAGE[stage];
        int chakraNeeded = Math.max(1, Mth.ceil(attemptedAbsorption * chakraPerDamage));
        int drained = PlayerSkillData.drainChakra(player, chakraNeeded);
        float absorbed = Math.min(attemptedAbsorption, drained / chakraPerDamage);

        entity.flashShield();
        if (PlayerSkillData.getChakra(player) <= 0) {
            player.displayClientMessage(ModText.text("message.susanoo.chakra_exhausted"), true);
            deactivate(player, false);
        }

        return Math.max(0.0F, incomingDamage - absorbed);
    }

    private static boolean hasRequiredActiveEye(ServerPlayer player) {
        if (ClanJutsuManager.hasActiveMangekyouOrRinnegan(player)) {
            return true;
        }
        player.displayClientMessage(ModText.text("message.susanoo.active_eye_required"), true);
        return false;
    }

    private static void grantStageSixFlight(ServerPlayer player) {
        FLIGHT_STATES.computeIfAbsent(player.getUUID(), ignored ->
                new FlightState(player.getAbilities().mayfly, player.getAbilities().flying));

        if (!player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            player.onUpdateAbilities();
        }
    }

    private static void restoreFlight(ServerPlayer player) {
        FlightState previous = FLIGHT_STATES.remove(player.getUUID());
        if (previous == null) {
            return;
        }

        if (player.isCreative() || player.isSpectator()) {
            player.getAbilities().mayfly = true;
        } else {
            player.getAbilities().mayfly = previous.mayFly();
        }
        player.getAbilities().flying = player.getAbilities().mayfly && previous.flying();
        player.onUpdateAbilities();
    }

    public static SusanooEntity entity(ServerPlayer player){return activeEntity(player);}

    private static SusanooEntity activeEntity(ServerPlayer player) {
        SusanooEntity entity = ACTIVE.get(player.getUUID());
        if (entity == null) {
            return null;
        }
        if (entity.isRemoved() || entity.owner() != player || entity.level() != player.level()) {
            ACTIVE.remove(player.getUUID());
            if (!entity.isRemoved()) {
                entity.discard();
            }
            return null;
        }
        return entity;
    }

    private record FlightState(boolean mayFly, boolean flying) {
    }
}
