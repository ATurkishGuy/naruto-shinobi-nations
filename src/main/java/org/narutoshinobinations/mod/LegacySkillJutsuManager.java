package org.narutoshinobinations.mod;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraftforge.network.PacketDistributor;

/** 1.20.1 adaptation of Naruto Destiny Plus' Medical and Lee Taijutsu schools. */
public final class LegacySkillJutsuManager {
    private static final String ROOT = "NarutoShinobiNationsLegacySkillJutsu";
    private static final String YIN = "yin_healing";
    private static final String NOURISHMENT = "nourishment";
    private static final String DELICATE_EXTRACTION = "delicate_extraction";
    private static final String MYSTICAL_PALM_TARGET = "MysticalPalmTarget";
    private static final String STRENGTH_SEAL = "strength_seal";
    private static final String CREATION = "creation_rebirth";
    private static final String PERFECT_CREATION = "perfect_creation_rebirth";
    private static final String STRONG_FIST = "strong_fist";
    private static final String GATE = "eight_gate_stage";
    private static final String GATE_ACTIVE_UNTIL = "EightGatesActiveUntil";
    private static final String GATE_PEAK_STAGE = "EightGatesPeakStage";
    private static final String GATE_EXHAUSTION_UNTIL = "EightGatesExhaustionUntil";
    private static final String GATE_EXHAUSTION_AMOUNT = "EightGatesExhaustionAmount";
    private static final int GATE_MAX_DURATION_TICKS = 20 * 60 * 5;
    private static final String NIGHT_GUY_ACTIVE_UNTIL = "NightGuyActiveUntil";
    private static final int NIGHT_GUY_DURATION_TICKS = 20 * 60;
    private static final String FRONT_LOTUS_FATIGUE_UNTIL = "FrontLotusFatigueUntil";
    private static final String REVERSE_LOTUS_FATIGUE_UNTIL = "ReverseLotusFatigueUntil";
    private static final String REVERSE_LOTUS_COOLDOWN_UNTIL = "ReverseLotusCooldownUntil";
    private static final String LOTUS_RESTRAINT_UNTIL = "LotusRestraintUntil";
    private static final String MEDICAL_SLOW_UNTIL = "NarutoMedicalSlowUntil";
    private static final String MEDICAL_WEAK_UNTIL = "NarutoMedicalWeakUntil";
    private static final String MEDICAL_REGEN_UNTIL = "NarutoMedicalRegenUntil";
    private static final UUID GATE_SPEED_ID = UUID.fromString("8a1c85bd-177b-4b78-8350-14469dc43c61");
    private static final UUID GATE_ATTACK_SPEED_ID = UUID.fromString("1b077be0-cd95-4f2b-b055-4194a133834a");
    private static final UUID GATE_EXHAUSTION_SPEED_ID = UUID.fromString("bec9bf77-acde-4c40-89a7-ecf66326d53a");
    private static final UUID MEDICAL_SLOW_ID = UUID.fromString("a195f156-8d5e-4b77-8504-139ac3c6c840");
    private static final UUID MEDICAL_WEAK_ID = UUID.fromString("0a037591-2097-4454-9691-b4668936ce33");
    private static final UUID LOTUS_FATIGUE_SPEED_ID = UUID.fromString("53eb51c7-38c7-4990-8c9a-8f5a7dd5e5d1");
    private static final UUID LOTUS_FATIGUE_ATTACK_SPEED_ID = UUID.fromString("0d8b5ab1-b35f-467f-b00d-3d6eac1fcbd2");
    private static final UUID LOTUS_RESTRAINT_SPEED_ID = UUID.fromString("e9bdbb8d-6133-4f3c-a8c6-d63b811c4f72");
    private static final Map<UUID, HurricaneSession> HURRICANES = new HashMap<>();
    private static final Set<UUID> SCRIPTED_DAMAGE = new HashSet<>();

    private static final Set<JutsuType> MEDICAL = EnumSet.copyOf(PlayerJutsuUnlockData.MEDICAL_JUTSUS);
    private static final Set<JutsuType> TAIJUTSU = EnumSet.copyOf(PlayerJutsuUnlockData.LEE_TAIJUTSU_JUTSUS);

    private LegacySkillJutsuManager() {
    }

    public static boolean isSkillJutsu(JutsuType type) {
        return MEDICAL.contains(type) || TAIJUTSU.contains(type);
    }

    public static boolean isLeeTaijutsu(JutsuType type) {
        return TAIJUTSU.contains(type);
    }

    public static boolean isCastableSkillJutsu(JutsuType type) {
        return isSkillJutsu(type) && !type.isEightGatesUnlock();
    }

    public static boolean cast(ServerPlayer player, JutsuType type) {
        if (!AdminContentPolicy.checkJutsu(player,type.key(),true)) return false;
        if (isLeeTaijutsu(type) && !PlayerShinobiData.hasClan(player, ShinobiClan.LEE)) {
            player.displayClientMessage(ModText.text("message.clan_required", ShinobiClan.LEE.displayComponent()), true);
            return false;
        }

        return switch (type) {
            case MEDICAL_DELICATE_EXTRACTION -> toggleWithoutChakra(player, type, DELICATE_EXTRACTION);
            case MEDICAL_NOURISHMENT -> toggleWithoutChakra(player, type, NOURISHMENT);
            case MEDICAL_MYSTICAL_PALM -> mysticalPalm(player, type);
            case MEDICAL_CHAKRA_SCALPEL -> attackMedical(player, type, 6.0D,
                    Math.max(1.0F, PlayerSkillData.get(player, SkillType.MEDICAL_JUTSU) / 40.0F - 1.0F),
                    80, 0.65D, false);
            case MEDICAL_BODY_PATHWAY_DERANGEMENT -> attackMedical(player, type, 7.0D,
                    Math.max(2.0F, PlayerSkillData.get(player, SkillType.MEDICAL_JUTSU) / 20.0F - 1.0F),
                    300, 0.45D, true);
            case MEDICAL_YIN_HEALING_WOUND_DESTRUCTION -> toggle(player, type, YIN);
            case MEDICAL_STRENGTH_OF_A_HUNDRED_SEAL -> toggle(player, type, STRENGTH_SEAL);
            case MEDICAL_CREATION_REBIRTH -> creationRebirth(player, type);
            case MEDICAL_NINJA_ART_CREATION_REBIRTH -> perfectCreationRebirth(player, type);
            case LEE_STRONG_FIST -> toggleWithoutChakra(player, type, STRONG_FIST);
            case LEE_EIGHT_GATES, LEE_EIGHT_GATES_3_4, LEE_EIGHT_GATES_5_6, LEE_EIGHT_GATES_7_8 -> false;
            case LEE_ONE_THOUSAND_METRE_PUNCH -> targetedTaijutsu(player, type, 5.0D,
                    1.0F + taijutsu(player), 8.0D);
            case LEE_DYNAMIC_ENTRY -> dynamicEntry(player);
            case LEE_LEAF_HURRICANE -> leafHurricane(player);
            case LEE_FRONT_LOTUS -> lotusAttack(player, type, 1, 6.0D, 13.0F + taijutsu(player), 1.8D,
                    RosterJutsuFxEntity.LEE_FRONT_LOTUS, 36);
            case LEE_NIGHT_PHOENIX -> nightPhoenix(player);
            case LEE_REVERSE_LOTUS -> reverseLotus(player, type);
            case LEE_EVENING_ELEPHANT -> eveningElephant(player, type);
            case LEE_DAYTIME_TIGER -> daytimeTiger(player);
            case LEE_LEAF_DRAGON_GOD -> leafDragonGod(player);
            case LEE_NIGHT_GUY -> activateNightGuy(player);
            case LEE_NIGHT_GUY_CRIMSON_DRAGON_ASSAULT -> nightGuyCrimsonDragonAssault(player, type);
            default -> false;
        };
    }

    public static void tick(ServerPlayer player) {
        int policyGate=gate(player);
        JutsuType gateJutsu=policyGate>6 ? JutsuType.LEE_EIGHT_GATES_7_8
                : policyGate>4 ? JutsuType.LEE_EIGHT_GATES_5_6
                : policyGate>2 ? JutsuType.LEE_EIGHT_GATES_3_4 : JutsuType.LEE_EIGHT_GATES;
        if (policyGate>0 && (!PlayerShinobiData.hasClan(player,ShinobiClan.LEE)
                || !AdminContentPolicy.jutsuAllowed(player,gateJutsu.key()))) onPlayerDeath(player);
        CompoundTag data = data(player);
        long tick = player.level().getGameTime();
        if (data.getBoolean(NOURISHMENT)) {
            player.getFoodData().setFoodLevel(20);
            player.getFoodData().setSaturation(20.0F);
            if (tick % 20L == 0L) consumeSustain(player, 3, NOURISHMENT);
        }
        if (data.getBoolean(DELICATE_EXTRACTION)) {
            if (tick % 20L == 0L) consumeSustain(player, 20, DELICATE_EXTRACTION);
            if (data.getBoolean(DELICATE_EXTRACTION)) cleanseHarmfulEffects(player);
        }
        tickMysticalPalm(player, tick);
        if (data.getBoolean(YIN)) {
            if (tick % 20L == 0L) player.heal(1.0F);
            if (tick % 20L == 0L) consumeSustain(player, 10, YIN);
        }
        if (data.getBoolean(STRENGTH_SEAL)) {
            if (tick % 20L == 0L) consumeSustain(player, 15, STRENGTH_SEAL);
        }
        if (data.getBoolean(CREATION)) {
            if (tick % 20L == 0L) consumeSustain(player, 20, CREATION);
            if (data.getBoolean(CREATION) && tick % 50L == 0L) healFromChakra(player, CREATION);
        }
        if (data.getBoolean(PERFECT_CREATION)) {
            if (!data.getBoolean(CREATION)) {
                data.putBoolean(PERFECT_CREATION, false);
                player.displayClientMessage(ModText.text("message.jutsu_toggle_off",
                        JutsuType.MEDICAL_NINJA_ART_CREATION_REBIRTH.displayComponent()), true);
            } else if (tick % 20L == 0L) {
                consumeSustain(player, 200, PERFECT_CREATION);
                if (data.getBoolean(PERFECT_CREATION)) {
                    player.heal(Math.max(1.0F, player.getMaxHealth() * 0.01F));
                }
            }
            if (data.getBoolean(PERFECT_CREATION) && tick % 5L == 0L) {
                healFromChakra(player, PERFECT_CREATION);
            }
        }
        applyGateAttributes(player, gate(player));
        tickGateSession(player, tick);
        tickGateExhaustion(player, tick);
        int activeGate = gate(player);
        if (activeGate > 0 && player.tickCount % 4 == 0) gateWhiteAura(player, activeGate);
        if (activeGate >= 7 && player.tickCount % 2 == 0) gatePurpleAura(player, activeGate);
        tickHurricane(player);
        tickNightGuy(player, tick);
    }

    public static void clearTransientState(ServerPlayer player) {
        CompoundTag data = data(player);
        data.putBoolean(YIN, false);
        data.putBoolean(NOURISHMENT, false);
        data.putBoolean(DELICATE_EXTRACTION, false);
        data.remove(MYSTICAL_PALM_TARGET);
        data.putBoolean(STRENGTH_SEAL, false);
        data.putBoolean(CREATION, false);
        data.putBoolean(PERFECT_CREATION, false);
        data.putBoolean(STRONG_FIST, false);
        applyGateAttributes(player, gate(player));
        tickGateExhaustion(player, player.level().getGameTime());
        HURRICANES.remove(player.getUUID());
    }

    public static void onPlayerDeath(ServerPlayer player) {
        CompoundTag data = data(player);
        data.putBoolean(YIN, false);
        data.putBoolean(NOURISHMENT, false);
        data.putBoolean(DELICATE_EXTRACTION, false);
        data.putBoolean(STRENGTH_SEAL, false);
        data.putBoolean(CREATION, false);
        data.putBoolean(PERFECT_CREATION, false);
        data.remove(MYSTICAL_PALM_TARGET);
        data.putInt(GATE, 0);
        data.remove(GATE_ACTIVE_UNTIL);
        data.remove(GATE_PEAK_STAGE);
        data.remove(GATE_EXHAUSTION_UNTIL);
        data.remove(GATE_EXHAUSTION_AMOUNT);
        data.putLong(NIGHT_GUY_ACTIVE_UNTIL, 0L);
        applyGateAttributes(player, 0);
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(GATE_EXHAUSTION_SPEED_ID);
        HURRICANES.remove(player.getUUID());
    }

    private static boolean consumeAndRun(ServerPlayer player, JutsuType type, Runnable action) {
        if (!consume(player, type.chakraCost())) return false;
        action.run();
        playCast(player);
        return true;
    }

    private static boolean delicateExtraction(ServerPlayer player, JutsuType type) {
        LivingEntity target = targetOrSelf(player, 5.0D);
        if (!consume(player, type.chakraCost())) return false;
        for (MobEffectInstance effect : List.copyOf(target.getActiveEffects())) {
            if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
                target.removeEffect(effect.getEffect());
            }
        }
        CompoundTag persistent = target.getPersistentData();
        persistent.remove(MEDICAL_SLOW_UNTIL);
        persistent.remove(MEDICAL_WEAK_UNTIL);
        AttributeInstance speed = target.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeInstance attack = target.getAttribute(Attributes.ATTACK_DAMAGE);
        if (speed != null) speed.removeModifier(MEDICAL_SLOW_ID);
        if (attack != null) attack.removeModifier(MEDICAL_WEAK_ID);
        medicalParticles(player, target);
        playCast(player);
        return true;
    }

    private static void cleanseHarmfulEffects(LivingEntity target) {
        for (MobEffectInstance effect : List.copyOf(target.getActiveEffects())) {
            if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL) target.removeEffect(effect.getEffect());
        }
        CompoundTag persistent = target.getPersistentData();
        persistent.remove(MEDICAL_SLOW_UNTIL);
        persistent.remove(MEDICAL_WEAK_UNTIL);
        AttributeInstance speed = target.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeInstance attack = target.getAttribute(Attributes.ATTACK_DAMAGE);
        if (speed != null) speed.removeModifier(MEDICAL_SLOW_ID);
        if (attack != null) attack.removeModifier(MEDICAL_WEAK_ID);
    }

    private static boolean mysticalPalm(ServerPlayer player, JutsuType type) {
        CompoundTag data = data(player);
        if (data.hasUUID(MYSTICAL_PALM_TARGET)) {
            data.remove(MYSTICAL_PALM_TARGET);
            player.displayClientMessage(ModText.text("message.jutsu_toggle_off", type.displayComponent()), true);
            return true;
        }
        LivingEntity found = findTarget(player, 3.0D);
        if (!(found instanceof ServerPlayer target) || player.distanceToSqr(target) > 9.0D) {
            player.displayClientMessage(ModText.text("message.mystical_palm.player_target_required"), true);
            return false;
        }
        if (!consume(player, type.chakraCost())) return false;
        data.putUUID(MYSTICAL_PALM_TARGET, target.getUUID());
        player.displayClientMessage(ModText.text("message.jutsu_toggle_on", type.displayComponent()), true);
        medicalParticles(player, target);
        playCast(player);
        return true;
    }

    private static void tickMysticalPalm(ServerPlayer player, long tick) {
        CompoundTag data = data(player);
        if (!data.hasUUID(MYSTICAL_PALM_TARGET) || tick % 20L != 0L) return;
        ServerPlayer target = player.server.getPlayerList().getPlayer(data.getUUID(MYSTICAL_PALM_TARGET));
        if (target == null || !target.isAlive() || target.level() != player.level()
                || player.distanceToSqr(target) > 9.0D) {
            data.remove(MYSTICAL_PALM_TARGET);
            player.displayClientMessage(ModText.text("message.mystical_palm.channel_ended"), true);
            return;
        }
        if (target.getHealth() >= target.getMaxHealth()) return;
        if (!PlayerSkillData.consumeChakra(player, 5)) {
            data.remove(MYSTICAL_PALM_TARGET);
            player.displayClientMessage(ModText.text("message.jutsu_deactivated_no_chakra"), true);
            return;
        }
        target.heal(target.getMaxHealth() * 0.05F * Senjutsu.medicalFactor(player));
        medicalParticles(player, target);
    }

    private static boolean attackMedical(ServerPlayer player, JutsuType type, double range, float damage,
                                         int duration, double slowAmount, boolean weaken) {
        LivingEntity target = findTarget(player, range);
        if (target == null) return noTarget(player);
        if (!consume(player, type.chakraCost())) return false;
        dealScriptedDamage(player, target, damage);
        applyMedicalDebuff(target, duration, slowAmount, weaken);
        medicalParticles(player, target);
        return true;
    }

    private static boolean toggle(ServerPlayer player, JutsuType type, String key) {
        CompoundTag data = data(player);
        boolean enabling = !data.getBoolean(key);
        if (enabling && !consume(player, type.chakraCost())) return false;
        data.putBoolean(key, enabling);
        player.displayClientMessage(ModText.text(enabling ? "message.jutsu_toggle_on" : "message.jutsu_toggle_off",
                type.displayComponent()), true);
        playCast(player);
        return true;
    }

    private static boolean toggleWithoutChakra(ServerPlayer player, JutsuType type, String key) {
        CompoundTag data = data(player);
        boolean enabling = !data.getBoolean(key);
        data.putBoolean(key, enabling);
        player.displayClientMessage(ModText.text(enabling ? "message.jutsu_toggle_on" : "message.jutsu_toggle_off",
                type.displayComponent()), true);
        playCast(player);
        return true;
    }

    private static boolean exclusiveHealingToggle(ServerPlayer player, JutsuType type, String key) {
        boolean result = toggle(player, type, key);
        if (result && data(player).getBoolean(key)) {
            data(player).putBoolean(key.equals(CREATION) ? PERFECT_CREATION : CREATION, false);
        }
        return result;
    }

    private static boolean perfectCreationRebirth(ServerPlayer player, JutsuType type) {
        CompoundTag data = data(player);
        if (!data.getBoolean(CREATION)) {
            player.displayClientMessage(ModText.text("message.medical.creation_rebirth_required"), true);
            return false;
        }
        boolean enabling = !data.getBoolean(PERFECT_CREATION);
        if (enabling && !consume(player, type.chakraCost())) return false;
        data.putBoolean(PERFECT_CREATION, enabling);
        player.displayClientMessage(ModText.text(enabling ? "message.jutsu_toggle_on" : "message.jutsu_toggle_off",
                type.displayComponent()), true);
        playCast(player);
        return true;
    }

    private static boolean creationRebirth(ServerPlayer player, JutsuType type) {
        CompoundTag data = data(player);
        boolean enabling = !data.getBoolean(CREATION);
        if (enabling && !consume(player, type.chakraCost())) return false;
        data.putBoolean(CREATION, enabling);
        if (!enabling) data.putBoolean(PERFECT_CREATION, false);
        player.displayClientMessage(ModText.text(enabling ? "message.jutsu_toggle_on" : "message.jutsu_toggle_off",
                type.displayComponent()), true);
        playCast(player);
        return true;
    }

    public static boolean changeGate(ServerPlayer player, int direction, boolean closeAll) {
        if (!PlayerShinobiData.hasClan(player, ShinobiClan.LEE)) {
            player.displayClientMessage(ModText.text("message.clan_required", ShinobiClan.LEE.displayComponent()), true);
            return false;
        }
        int unlocked = PlayerJutsuUnlockData.getUnlockedEightGatesStage(player);
        if (unlocked <= 0) {
            player.displayClientMessage(ModText.text("message.eight_gates.locked"), true);
            return false;
        }
        CompoundTag data = data(player);
        int current = gate(player);
        int next = closeAll ? 0 : Mth.clamp(current + Integer.signum(direction), 0, unlocked);
        if (next == current) {
            player.displayClientMessage(ModText.text(direction > 0
                    ? "message.eight_gates.maximum_unlocked" : "message.eight_gates.already_closed", unlocked), true);
            return false;
        }
        long now = player.level().getGameTime();
        if (current == 0 && next > 0) {
            data.putLong(GATE_ACTIVE_UNTIL, now + GATE_MAX_DURATION_TICKS);
            data.putInt(GATE_PEAK_STAGE, next);
        } else if (next > 0) {
            data.putInt(GATE_PEAK_STAGE, Math.max(data.getInt(GATE_PEAK_STAGE), next));
        }
        if (next == 0) {
            finishGateSession(player, false);
            player.displayClientMessage(ModText.text("message.eight_gates.closed"), true);
            playCast(player);
            return true;
        }
        data.putInt(GATE, next);
        applyGateAttributes(player, next);
        syncGate(player);
        if (next > current) {
            if (next >= 4) player.hurt(player.damageSources().magic(), Math.max(1.0F, next - 3.0F));
            legacyBurst(player, next == 8 ? ParticleTypes.WITCH : ParticleTypes.CRIT, 40 + next * 10);
            gateWhiteBurst(player, next);
        }
        // Send this only to the player who changed the gate stage.
        player.sendSystemMessage(ModText.text("message.eight_gates.opened", next));
        playCast(player);
        return true;
    }

    public static int gateStage(ServerPlayer player) {
        return gate(player);
    }

    public static float gateDamageMultiplier(ServerPlayer player) {
        return switch (gate(player)) {
            case 1 -> 1.1F;
            case 2 -> 1.2F;
            case 3 -> 1.3F;
            case 4 -> 1.4F;
            case 5 -> 1.5F;
            case 6 -> 1.6F;
            case 7 -> 2.0F;
            case 8 -> 3.0F;
            default -> 1.0F;
        };
    }

    public static float outgoingDamageMultiplier(ServerPlayer player) {
        float multiplier = 1.0F;
        CompoundTag data = data(player);
        if (data.getBoolean(STRONG_FIST)) multiplier *= 1.15F;
        if (data.getBoolean(STRENGTH_SEAL)) multiplier *= 1.30F;
        return multiplier;
    }

    public static float incomingDamageMultiplier(ServerPlayer player) {
        return gate(player) >= 5 ? 0.80F : 1.0F;
    }

    public static float gateMiningSpeedMultiplier(ServerPlayer player) {
        int stage = gate(player);
        return stage <= 0 ? 1.0F : 1.0F + stage * 0.10F;
    }

    public static double gateJumpMultiplier(ServerPlayer player) {
        int stage = gate(player);
        return stage < 3 ? 1.0D : 1.0D + (stage - 2) * 0.08D;
    }

    public static void syncGate(ServerPlayer player) {
        ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new ClientboundEightGatesPacket(player.getUUID(), gate(player)));
    }

    public static void syncGateTo(ServerPlayer viewer, Entity target) {
        if (target instanceof ServerPlayer player) {
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer),
                    new ClientboundEightGatesPacket(player.getUUID(), gate(player)));
        }
    }

    private static boolean targetedTaijutsu(ServerPlayer player, JutsuType type, double range,
                                             float damage, double knockback) {
        LivingEntity target = findTarget(player, range);
        if (target == null) return noTarget(player);
        dealScriptedDamage(player, target, damage);
        Vec3 away = target.position().subtract(player.position()).normalize();
        target.knockback(knockback, -away.x, -away.z);
        combatParticles(player, target.position(), 22);
        return true;
    }

    private static boolean dashAttack(ServerPlayer player, JutsuType type, double range,
                                      float damage, double velocity) {
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = player.position().add(look.scale(range));
        AABB sweep = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.2D);
        List<LivingEntity> targets = player.serverLevel().getEntitiesOfClass(LivingEntity.class, sweep,
                target -> target != player && target.isAlive() && !player.isAlliedTo(target));
        for (LivingEntity target : targets) {
            dealScriptedDamage(player, target, damage);
            target.knockback(Math.max(0.6D, velocity), -look.x, -look.z);
            if (type == JutsuType.LEE_NIGHT_PHOENIX) target.setSecondsOnFire(5);
        }
        player.setDeltaMovement(look.x * velocity, Math.max(0.12D, look.y * velocity), look.z * velocity);
        player.hurtMarked = true;
        combatParticles(player, end, 30);
        return true;
    }

    private static boolean activateNightGuy(ServerPlayer player) {
        if (gate(player) < 8) return gateRequired(player, 8);
        if (isNightGuyActive(player)) {
            player.displayClientMessage(ModText.text("message.night_guy.already_active"), true);
            return false;
        }
        data(player).putLong(NIGHT_GUY_ACTIVE_UNTIL,
                player.level().getGameTime() + NIGHT_GUY_DURATION_TICKS);
        player.serverLevel().addFreshEntity(new NightGuyEntity(player.level(), player));
        legacyBurst(player, ParticleTypes.WITCH, 400);
        player.displayClientMessage(ModText.text("message.night_guy.activated"), true);
        playCast(player);
        return true;
    }

    private static boolean nightGuyCrimsonDragonAssault(ServerPlayer player, JutsuType type) {
        if (!isNightGuyActive(player)) {
            player.displayClientMessage(ModText.text("message.night_guy.required"), true);
            return false;
        }
        return dashAttack(player, type, 18.0D, 400.0F + taijutsu(player), 8.0D);
    }

    public static boolean isNightGuyActive(ServerPlayer player) {
        return data(player).getLong(NIGHT_GUY_ACTIVE_UNTIL) > player.level().getGameTime();
    }

    private static void tickNightGuy(ServerPlayer player, long now) {
        long activeUntil = data(player).getLong(NIGHT_GUY_ACTIVE_UNTIL);
        if (activeUntil <= 0L) return;
        long remaining = activeUntil - now;
        if (remaining <= 0L) {
            player.displayClientMessage(ModText.text("message.night_guy.time_expired"), true);
            data(player).putInt(GATE_PEAK_STAGE, Math.max(8, data(player).getInt(GATE_PEAK_STAGE)));
            finishGateSession(player, false);
            return;
        }
        int seconds = Mth.ceil(remaining / 20.0D);
        player.displayClientMessage(ModText.text("message.night_guy.remaining", seconds), true);
    }

    private static boolean dynamicEntry(ServerPlayer player) {
        LivingEntity target = findTarget(player, 6.0D);
        if (target == null) return noTarget(player);
        Vec3 direction = target.getEyePosition().subtract(player.getEyePosition()).normalize();
        player.setDeltaMovement(direction.x * 1.7D, Math.max(0.42D, direction.y * 1.7D + 0.25D),
                direction.z * 1.7D);
        player.hurtMarked = true;
        player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        dealScriptedDamage(player, target, 8.0F + taijutsu(player));
        target.knockback(1.7D, -direction.x, -direction.z);
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.4D, player.getZ(),
                28, 0.25D, 0.18D, 0.25D, 0.08D);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + 1.0D, target.getZ(),
                4, 0.35D, 0.45D, 0.35D, 0.0D);
        level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK,
                SoundSource.PLAYERS, 1.0F, 0.75F);
        return true;
    }

    private static boolean nightPhoenix(ServerPlayer player) {
        LivingEntity target = findTarget(player, 8.0D);
        if (target == null) return noTarget(player);
        Vec3 start = player.position();
        Vec3 direction = target.position().subtract(start).normalize();
        player.setDeltaMovement(direction.x * 2.2D, Math.max(0.2D, direction.y * 2.2D), direction.z * 2.2D);
        player.hurtMarked = true;
        player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        dealScriptedDamage(player, target, 15.0F + taijutsu(player));
        target.setSecondsOnFire(5);
        ServerLevel level = player.serverLevel();
        for (int i = 0; i <= 12; i++) {
            Vec3 point = start.add(direction.scale(i * 0.5D));
            level.sendParticles(i % 2 == 0 ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME,
                    point.x, point.y + 0.8D, point.z, 3, 0.18D, 0.22D, 0.18D, 0.02D);
        }
        level.sendParticles(ParticleTypes.LAVA, target.getX(), target.getY() + 0.8D, target.getZ(),
                18, 0.45D, 0.65D, 0.45D, 0.05D);
        level.playSound(null, target.blockPosition(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 1.2F, 0.65F);
        return true;
    }

    private static boolean leafHurricane(ServerPlayer player) {
        if (HURRICANES.containsKey(player.getUUID())) return false;
        LivingEntity target = player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(1.0D), entity -> entity != player && entity.isAlive()
                                && !player.isAlliedTo(entity) && player.distanceToSqr(entity) <= 1.0D)
                .stream().min(java.util.Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        if (target == null) return noTarget(player);
        Vec3 center = player.position().add(target.position()).scale(0.5D);
        Vec3 offset = player.position().subtract(target.position());
        if (offset.horizontalDistanceSqr() < 0.01D) offset = player.getLookAngle().scale(-0.55D);
        offset = new Vec3(offset.x, 0.0D, offset.z).normalize().scale(0.55D);
        Vec3 travelDirection = player.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
        if (travelDirection.horizontalDistanceSqr() < 0.01D) travelDirection = new Vec3(0.0D, 0.0D, 1.0D);
        travelDirection = travelDirection.normalize();
        HURRICANES.put(player.getUUID(), new HurricaneSession(target.getUUID(),
                center.add(offset), center.subtract(offset), travelDirection, 0, player.level().getGameTime()));
        return true;
    }

    private static void tickHurricane(ServerPlayer player) {
        HurricaneSession session = HURRICANES.get(player.getUUID());
        if (session == null) return;
        Entity found = player.serverLevel().getEntity(session.targetId());
        if (!(found instanceof LivingEntity target) || !target.isAlive() || player.isRemoved()) {
            HURRICANES.remove(player.getUUID());
            return;
        }
        int hit = session.hits();
        double step = hit + 1.0D;
        Vec3 stageShift = session.travelDirection().scale(step).add(0.0D, step, 0.0D);
        lockAt(player, session.playerAnchor().add(stageShift));
        lockAt(target, session.targetAnchor().add(stageShift));
        long now = player.level().getGameTime();
        if (now < session.nextHitTick()) return;
        float totalDamage = 9.0F + taijutsu(player);
        player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        target.invulnerableTime = 0;
        dealScriptedMagicDamage(player, target, Math.max(1.5F, totalDamage / 6.0F));
        player.serverLevel().sendParticles(ParticleTypes.SWEEP_ATTACK,
                target.getX(), target.getY() + 0.8D, target.getZ(), 6,
                0.35D, 0.35D, 0.35D, 0.0D);
        player.serverLevel().sendParticles(ParticleTypes.CRIT,
                target.getX(), target.getY() + 0.8D, target.getZ(), 16,
                0.4D, 0.5D, 0.4D, 0.12D);
        player.serverLevel().playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG,
                SoundSource.PLAYERS, 1.0F, 0.85F + hit * 0.08F);
        hit++;
        if (hit >= 6) {
            target.setDeltaMovement(0.0D, 0.48D, 0.0D);
            target.hurtMarked = true;
            HURRICANES.remove(player.getUUID());
        } else {
            HURRICANES.put(player.getUUID(), new HurricaneSession(session.targetId(),
                    session.playerAnchor(), session.targetAnchor(), session.travelDirection(), hit, now + 16L));
        }
    }

    private static void lockAt(LivingEntity entity, Vec3 position) {
        if (entity instanceof ServerPlayer player) player.teleportTo(position.x, position.y, position.z);
        else entity.moveTo(position.x, position.y, position.z, entity.getYRot(), entity.getXRot());
        entity.setDeltaMovement(Vec3.ZERO);
        entity.hurtMarked = true;
        entity.fallDistance = 0.0F;
    }

    private static boolean gateAttack(ServerPlayer player, JutsuType type, int requiredGate, double range,
                                      float damage, double knockback) {
        if (gate(player) < requiredGate) return gateRequired(player, requiredGate);
        LivingEntity target = findTarget(player, range);
        if (target == null) return noTarget(player);
        dealScriptedDamage(player, target, damage);
        Vec3 direction = target.position().subtract(player.position()).normalize();
        target.knockback(knockback, -direction.x, -direction.z);
        combatParticles(player, target.position(), 60);
        return true;
    }

    private static boolean gateAreaAttack(ServerPlayer player, JutsuType type, int requiredGate,
                                          double radius, float damage) {
        if (gate(player) < requiredGate) return gateRequired(player, requiredGate);
        for (LivingEntity target : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(radius), target -> target != player && target.isAlive()
                        && !player.isAlliedTo(target))) {
            dealScriptedDamage(player, target, damage);
            Vec3 direction = target.position().subtract(player.position()).normalize();
            target.knockback(3.0D, -direction.x, -direction.z);
        }
        combatParticles(player, player.position(), 80);
        return true;
    }

    private static boolean lotusAttack(ServerPlayer player, JutsuType type, int requiredGate, double range,
                                       float damage, double knockback, int effect, int duration) {
        if (gate(player) < requiredGate) return gateRequired(player, requiredGate);
        LivingEntity target = findTarget(player, range);
        if (target == null) return noTarget(player);
        dealScriptedDamage(player, target, damage);
        target.setDeltaMovement(0.0D, knockback * 0.65D, 0.0D);
        target.hurtMarked = true;
        applyLotusRestraint(target, 100);
        applyLotusFatigue(player, 100, FRONT_LOTUS_FATIGUE_UNTIL, -0.38D, -0.65D);
        RosterJutsuFxEntity.spawnAttached(player.serverLevel(), effect, target, RosterJutsuFxEntity.BODY, duration);
        combatParticles(player, target.position(), 60);
        return true;
    }

    private static boolean reverseLotus(ServerPlayer player, JutsuType type) {
        if (gate(player) < 3) return gateRequired(player, 3);
        CompoundTag data = data(player);
        long now = player.level().getGameTime();
        if (data.getLong(REVERSE_LOTUS_COOLDOWN_UNTIL) > now) {
            player.displayClientMessage(ModText.text("message.reverse_lotus.recovering"), true);
            return false;
        }
        List<LivingEntity> targets = player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(2.0D), target -> target != player && target.isAlive()
                        && !player.isAlliedTo(target) && player.distanceToSqr(target) <= 4.0D);
        if (targets.isEmpty()) return noTarget(player);
        data.putLong(REVERSE_LOTUS_COOLDOWN_UNTIL, now + 2500L);
        applyLotusFatigue(player, 200, REVERSE_LOTUS_FATIGUE_UNTIL, -0.58D, -0.9D);
        for (LivingEntity target : targets) {
            dealScriptedDamage(player, target, 30.0F + taijutsu(player));
            Vec3 away = target.position().subtract(player.position()).normalize();
            target.setDeltaMovement(away.x * 1.1D, 1.4D, away.z * 1.1D);
            target.hurtMarked = true;
            applyLotusRestraint(target, 120);
            RosterJutsuFxEntity.spawnAttached(player.serverLevel(), RosterJutsuFxEntity.LEE_REVERSE_LOTUS,
                    target, RosterJutsuFxEntity.BODY, 52);
        }
        combatParticles(player, player.position(), 80);
        return true;
    }

    private static boolean eveningElephant(ServerPlayer player, JutsuType type) {
        if (!gateAttack(player, type, 6, 18.0D, 20.0F + taijutsu(player), 10.0D)) return false;
        Vec3 impact = player.position().add(player.getLookAngle().normalize().scale(12.0D));
        player.serverLevel().explode(player, impact.x, impact.y, impact.z, 4.0F, Level.ExplosionInteraction.NONE);
        return true;
    }

    private static boolean daytimeTiger(ServerPlayer player) {
        if (gate(player) < 5) return gateRequired(player, 5);
        player.serverLevel().addFreshEntity(new DaytimeTigerEntity(player.level(), player));
        playCast(player);
        return true;
    }

    private static boolean leafDragonGod(ServerPlayer player) {
        if (gate(player) < 7) return gateRequired(player, 7);
        player.serverLevel().addFreshEntity(new LeafDragonGodEntity(player.level(), player));
        playCast(player);
        return true;
    }

    private static void tickGateSession(ServerPlayer player, long now) {
        CompoundTag data = data(player);
        int stage = gate(player);
        if (stage <= 0) return;
        if (!data.contains(GATE_ACTIVE_UNTIL)) {
            data.putLong(GATE_ACTIVE_UNTIL, now + GATE_MAX_DURATION_TICKS);
            data.putInt(GATE_PEAK_STAGE, stage);
            return;
        }
        if (data.getLong(GATE_ACTIVE_UNTIL) <= now) {
            player.displayClientMessage(ModText.text("message.eight_gates.time_expired"), true);
            finishGateSession(player, true);
        }
    }

    private static void finishGateSession(ServerPlayer player, boolean timedOut) {
        CompoundTag data = data(player);
        int peakStage = Math.max(gate(player), data.getInt(GATE_PEAK_STAGE));
        data.putInt(GATE, 0);
        data.remove(GATE_ACTIVE_UNTIL);
        data.remove(GATE_PEAK_STAGE);
        if (peakStage >= 8) data.putLong(NIGHT_GUY_ACTIVE_UNTIL, 0L);
        applyGateAttributes(player, 0);
        syncGate(player);
        applyGateConsequences(player, peakStage);
        if (timedOut) playCast(player);
    }

    private static void applyGateConsequences(ServerPlayer player, int peakStage) {
        if (peakStage <= 4) return;
        if (peakStage <= 6) {
            player.setHealth(Math.max(0.01F, player.getHealth() * 0.80F));
            applyGateExhaustion(player, 20 * 30, 0.20D);
            return;
        }
        if (peakStage == 7) {
            player.setHealth(Math.max(0.01F, player.getHealth() * 0.30F));
            applyGateExhaustion(player, 20 * 60, 0.70D);
            return;
        }
        applyGateExhaustion(player, 20 * 60 * 2, 1.0D);
        if (!tryPerfectCreationRescue(player)) {
            player.hurt(player.damageSources().fellOutOfWorld(), Float.MAX_VALUE);
        }
    }

    private static boolean tryPerfectCreationRescue(ServerPlayer player) {
        if (!data(player).getBoolean(PERFECT_CREATION)) return false;
        int rescueCost = Mth.ceil(PlayerSkillData.getMaxChakra(player) * 0.50D);
        if (PlayerSkillData.getChakra(player) < rescueCost) return false;
        PlayerSkillData.drainChakra(player, rescueCost);
        player.setHealth(Math.max(1.0F, player.getMaxHealth() * 0.05F));
        player.displayClientMessage(ModText.text("message.perfect_creation.prevented_gate_death", rescueCost), true);
        return true;
    }

    private static void applyGateExhaustion(ServerPlayer player, int duration, double amount) {
        CompoundTag data = data(player);
        data.putLong(GATE_EXHAUSTION_UNTIL, player.level().getGameTime() + duration);
        data.putDouble(GATE_EXHAUSTION_AMOUNT, amount);
        setModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), GATE_EXHAUSTION_SPEED_ID,
                "Eight Gates exhaustion", -amount, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    private static void tickGateExhaustion(ServerPlayer player, long now) {
        CompoundTag data = data(player);
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (!player.isAlive() || !data.contains(GATE_EXHAUSTION_UNTIL)
                || data.getLong(GATE_EXHAUSTION_UNTIL) <= now) {
            if (speed != null) speed.removeModifier(GATE_EXHAUSTION_SPEED_ID);
            data.remove(GATE_EXHAUSTION_UNTIL);
            data.remove(GATE_EXHAUSTION_AMOUNT);
            return;
        }
        double amount = Mth.clamp(data.getDouble(GATE_EXHAUSTION_AMOUNT), 0.0D, 1.0D);
        setModifier(speed, GATE_EXHAUSTION_SPEED_ID, "Eight Gates exhaustion", -amount,
                AttributeModifier.Operation.MULTIPLY_TOTAL);
        if (amount >= 1.0D) {
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(0.0D, motion.y, 0.0D);
            player.hurtMarked = true;
        }
    }

    private static void applyGateAttributes(ServerPlayer player, int stage) {
        double speed = switch (stage) {
            case 1 -> 0.10D; case 2 -> 0.15D; case 3 -> 0.22D; case 4 -> 0.30D;
            case 5 -> 0.40D; case 6 -> 0.52D; case 7 -> 0.70D; case 8 -> 0.90D;
            default -> 0.0D;
        };
        setModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), GATE_SPEED_ID,
                "Eight Gates movement", speed, AttributeModifier.Operation.MULTIPLY_TOTAL);
        setModifier(player.getAttribute(Attributes.ATTACK_SPEED), GATE_ATTACK_SPEED_ID,
                "Eight Gates attack speed", stage <= 0 ? 0.0D : stage * 0.22D,
                AttributeModifier.Operation.ADDITION);
    }

    private static void setModifier(AttributeInstance attribute, UUID id, String name, double amount,
                                    AttributeModifier.Operation operation) {
        if (attribute == null) return;
        AttributeModifier current = attribute.getModifier(id);
        if (current != null && current.getAmount() == amount) return;
        if (current != null) attribute.removeModifier(id);
        if (amount != 0.0D) attribute.addTransientModifier(new AttributeModifier(id, name, amount, operation));
    }

    private static void applyMedicalDebuff(LivingEntity target, int duration, double slowAmount, boolean weaken) {
        long until = target.level().getGameTime() + duration;
        target.getPersistentData().putLong(MEDICAL_SLOW_UNTIL, until);
        setModifier(target.getAttribute(Attributes.MOVEMENT_SPEED), MEDICAL_SLOW_ID,
                "Medical nerve disruption", -slowAmount, AttributeModifier.Operation.MULTIPLY_TOTAL);
        if (weaken) {
            target.getPersistentData().putLong(MEDICAL_WEAK_UNTIL, until);
            setModifier(target.getAttribute(Attributes.ATTACK_DAMAGE), MEDICAL_WEAK_ID,
                    "Medical pathway derangement", -0.45D, AttributeModifier.Operation.MULTIPLY_TOTAL);
        }
    }

    private static void applyLotusRestraint(LivingEntity target, int duration) {
        target.getPersistentData().putLong(LOTUS_RESTRAINT_UNTIL, target.level().getGameTime() + duration);
        setModifier(target.getAttribute(Attributes.MOVEMENT_SPEED), LOTUS_RESTRAINT_SPEED_ID,
                "Lotus movement restraint", -0.95D, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    private static void applyLotusFatigue(ServerPlayer player, int duration, String key,
                                          double speed, double attackSpeed) {
        CompoundTag persistent = player.getPersistentData();
        persistent.putLong(key, player.level().getGameTime() + duration);
        setModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), LOTUS_FATIGUE_SPEED_ID,
                "Lotus fatigue movement", speed, AttributeModifier.Operation.MULTIPLY_TOTAL);
        setModifier(player.getAttribute(Attributes.ATTACK_SPEED), LOTUS_FATIGUE_ATTACK_SPEED_ID,
                "Lotus fatigue attack speed", attackSpeed, AttributeModifier.Operation.ADDITION);
    }

    private static void clearLotusFatigue(LivingEntity entity, CompoundTag persistent, String key, long now) {
        if (persistent.contains(key) && persistent.getLong(key) <= now) persistent.remove(key);
        boolean reverseActive = persistent.contains(REVERSE_LOTUS_FATIGUE_UNTIL)
                && persistent.getLong(REVERSE_LOTUS_FATIGUE_UNTIL) > now;
        boolean frontActive = persistent.contains(FRONT_LOTUS_FATIGUE_UNTIL)
                && persistent.getLong(FRONT_LOTUS_FATIGUE_UNTIL) > now;
        if (reverseActive) {
            setModifier(entity.getAttribute(Attributes.MOVEMENT_SPEED), LOTUS_FATIGUE_SPEED_ID,
                    "Lotus fatigue movement", -0.58D, AttributeModifier.Operation.MULTIPLY_TOTAL);
            setModifier(entity.getAttribute(Attributes.ATTACK_SPEED), LOTUS_FATIGUE_ATTACK_SPEED_ID,
                    "Lotus fatigue attack speed", -0.9D, AttributeModifier.Operation.ADDITION);
        } else if (frontActive) {
            setModifier(entity.getAttribute(Attributes.MOVEMENT_SPEED), LOTUS_FATIGUE_SPEED_ID,
                    "Lotus fatigue movement", -0.38D, AttributeModifier.Operation.MULTIPLY_TOTAL);
            setModifier(entity.getAttribute(Attributes.ATTACK_SPEED), LOTUS_FATIGUE_ATTACK_SPEED_ID,
                    "Lotus fatigue attack speed", -0.65D, AttributeModifier.Operation.ADDITION);
        } else {
            AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
            AttributeInstance attackSpeed = entity.getAttribute(Attributes.ATTACK_SPEED);
            if (speed != null) speed.removeModifier(LOTUS_FATIGUE_SPEED_ID);
            if (attackSpeed != null) attackSpeed.removeModifier(LOTUS_FATIGUE_ATTACK_SPEED_ID);
        }
    }

    public static void tickLiving(LivingEntity entity) {
        if (entity.level().isClientSide) return;
        long now = entity.level().getGameTime();
        CompoundTag persistent = entity.getPersistentData();
        if (persistent.contains(MEDICAL_SLOW_UNTIL) && persistent.getLong(MEDICAL_SLOW_UNTIL) <= now) {
            AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) speed.removeModifier(MEDICAL_SLOW_ID);
            persistent.remove(MEDICAL_SLOW_UNTIL);
        }
        if (persistent.contains(MEDICAL_WEAK_UNTIL) && persistent.getLong(MEDICAL_WEAK_UNTIL) <= now) {
            AttributeInstance attack = entity.getAttribute(Attributes.ATTACK_DAMAGE);
            if (attack != null) attack.removeModifier(MEDICAL_WEAK_ID);
            persistent.remove(MEDICAL_WEAK_UNTIL);
        }
        if (persistent.contains(MEDICAL_REGEN_UNTIL)) {
            long regenUntil = persistent.getLong(MEDICAL_REGEN_UNTIL);
            if (regenUntil > now && entity.tickCount % 20 == 0) entity.heal(1.0F);
            else if (regenUntil <= now) persistent.remove(MEDICAL_REGEN_UNTIL);
        }
        if (persistent.contains(LOTUS_RESTRAINT_UNTIL)) {
            if (persistent.getLong(LOTUS_RESTRAINT_UNTIL) > now) {
                Vec3 motion = entity.getDeltaMovement();
                entity.setDeltaMovement(0.0D, motion.y, 0.0D);
                entity.hurtMarked = true;
            } else {
                AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
                if (speed != null) speed.removeModifier(LOTUS_RESTRAINT_SPEED_ID);
                persistent.remove(LOTUS_RESTRAINT_UNTIL);
            }
        }
        clearLotusFatigue(entity, persistent, FRONT_LOTUS_FATIGUE_UNTIL, now);
        clearLotusFatigue(entity, persistent, REVERSE_LOTUS_FATIGUE_UNTIL, now);
    }

    public static boolean isScriptedDamage(ServerPlayer player) {
        return SCRIPTED_DAMAGE.contains(player.getUUID());
    }

    private static void dealScriptedDamage(ServerPlayer player, LivingEntity target, float amount) {
        SCRIPTED_DAMAGE.add(player.getUUID());
        try {
            target.hurt(player.damageSources().playerAttack(player), amount);
        } finally {
            SCRIPTED_DAMAGE.remove(player.getUUID());
        }
    }

    private static void dealScriptedMagicDamage(ServerPlayer player, LivingEntity target, float amount) {
        SCRIPTED_DAMAGE.add(player.getUUID());
        try {
            target.hurt(player.damageSources().indirectMagic(player, player), amount);
        } finally {
            SCRIPTED_DAMAGE.remove(player.getUUID());
        }
    }

    private static void legacyBurst(ServerPlayer player, net.minecraft.core.particles.SimpleParticleType type, int count) {
        player.serverLevel().sendParticles(type, player.getX(), player.getY() + 1.0D, player.getZ(),
                count, 0.8D, 1.1D, 0.8D, 0.06D);
    }

    private static void gateWhiteBurst(ServerPlayer player, int stage) {
        ServerLevel level = player.serverLevel();
        int count = 18 + stage * 18;
        double radius = 0.55D + stage * 0.08D;
        level.sendParticles(ParticleTypes.WHITE_ASH, player.getX(), player.getY() + 1.0D, player.getZ(),
                count, radius, 1.0D + stage * 0.06D, radius, 0.02D);

        // The legacy gate opening is a dense, white, outward cloud rather than
        // a small sparkle. Two side plumes give it the broad shape in the reference.
        double cloudRadius = 1.15D + stage * 0.14D;
        int centerClouds = 60 + stage * 32;
        int sideClouds = 20 + stage * 12;
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.8D, player.getZ(),
                centerClouds, cloudRadius, 1.15D + stage * 0.08D, cloudRadius, 0.035D);
        level.sendParticles(ParticleTypes.CLOUD, player.getX() - cloudRadius, player.getY() + 0.75D, player.getZ(),
                sideClouds, 0.75D, 0.9D, 0.75D, 0.03D);
        level.sendParticles(ParticleTypes.CLOUD, player.getX() + cloudRadius, player.getY() + 0.75D, player.getZ(),
                sideClouds, 0.75D, 0.9D, 0.75D, 0.03D);
    }

    private static void gateWhiteAura(ServerPlayer player, int stage) {
        ServerLevel level = player.serverLevel();
        int count = 2 + stage * 2;
        double radius = 0.65D + stage * 0.06D;
        level.sendParticles(ParticleTypes.WHITE_ASH, player.getX(), player.getY() + 1.0D, player.getZ(),
                count, radius, 0.75D, radius, 0.01D);
    }

    private static void gatePurpleAura(ServerPlayer player, int stage) {
        ServerLevel level = player.serverLevel();
        int count = stage == 8 ? 14 : 8;
        double radius = stage == 8 ? 1.45D : 1.15D;
        level.sendParticles(ParticleTypes.WITCH, player.getX(), player.getY() + 1.0D, player.getZ(),
                count, radius, 1.15D, radius, 0.02D);
    }

    private static void healFromChakra(ServerPlayer player, String key) {
        float missing = player.getMaxHealth() - player.getHealth();
        if (missing <= 0.0F) return;
        int requested = Math.max(1, Mth.ceil(missing));
        int drained = PlayerSkillData.drainChakra(player, requested);
        if (drained <= 0) {
            data(player).putBoolean(key, false);
            return;
        }
        player.heal(drained);
    }

    private static boolean consumeSustain(ServerPlayer player, int amount, String key) {
        if (PlayerSkillData.consumeChakra(player, amount)) return true;
        data(player).putBoolean(key, false);
        player.displayClientMessage(ModText.text("message.jutsu_deactivated_no_chakra"), true);
        return false;
    }

    private static boolean consume(ServerPlayer player, int amount) {
        if (PlayerSkillData.consumeChakra(player, amount)) return true;
        player.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
        return false;
    }

    private static LivingEntity targetOrSelf(ServerPlayer player, double range) {
        LivingEntity target = findTarget(player, range);
        return target == null ? player : target;
    }

    private static LivingEntity findTarget(ServerPlayer player, double range) {
        Vec3 start = player.getEyePosition();
        Vec3 direction = player.getViewVector(1.0F);
        Vec3 end = start.add(direction.scale(range));
        AABB search = player.getBoundingBox().expandTowards(direction.scale(range)).inflate(1.25D);
        EntityHitResult result = ProjectileUtil.getEntityHitResult(player, start, end, search,
                entity -> entity instanceof LivingEntity living && living.isAlive() && entity != player,
                range * range);
        return result != null && result.getEntity() instanceof LivingEntity living ? living : null;
    }

    private static float taijutsu(ServerPlayer player) {
        return PlayerSkillData.taijutsuDamageBonus(player);
    }

    private static int gate(ServerPlayer player) {
        return Mth.clamp(data(player).getInt(GATE), 0, 8);
    }

    private static boolean gateRequired(ServerPlayer player, int stage) {
        player.displayClientMessage(ModText.text("message.eight_gates.required", stage), true);
        return false;
    }

    private static boolean noTarget(ServerPlayer player) {
        player.displayClientMessage(ModText.text("message.no_valid_target"), true);
        return false;
    }

    private static void medicalParticles(ServerPlayer player, LivingEntity target) {
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX(), target.getY() + 1.0D, target.getZ(),
                24, 0.45D, 0.7D, 0.45D, 0.03D);
        level.playSound(null, target.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS, 0.8F, 1.4F);
    }

    private static void combatParticles(ServerPlayer player, Vec3 position, int count) {
        player.serverLevel().sendParticles(ParticleTypes.CLOUD, position.x, position.y + 1.0D, position.z,
                count, 0.7D, 0.8D, 0.7D, 0.08D);
        player.serverLevel().sendParticles(ParticleTypes.CRIT, position.x, position.y + 1.0D, position.z,
                Math.max(8, count / 2), 0.55D, 0.7D, 0.55D, 0.1D);
        playCast(player);
    }

    private static void playCast(ServerPlayer player) {
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 1.0F, 0.85F + player.getRandom().nextFloat() * 0.2F);
    }

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(ROOT, CompoundTag.TAG_COMPOUND)) persistent.put(ROOT, new CompoundTag());
        return persistent.getCompound(ROOT);
    }

    private record HurricaneSession(UUID targetId, Vec3 playerAnchor, Vec3 targetAnchor, Vec3 travelDirection,
                                    int hits, long nextHitTick) {}
}
