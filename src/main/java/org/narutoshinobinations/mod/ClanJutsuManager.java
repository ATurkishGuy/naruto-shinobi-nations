package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.network.PacketDistributor;

public final class ClanJutsuManager {
    private static long lastCleanupTime = Long.MIN_VALUE;
    private static final String COOLDOWN_ROOT = "NarutoShinobiNationsClanCooldowns";
    private static final Set<UUID> BYAKUGAN = new java.util.HashSet<>();
    private static final Set<UUID> SHARINGAN = new java.util.HashSet<>();
    private static final Set<UUID> CELESTIAL_SIGHT = new java.util.HashSet<>();
    private static final Map<UUID, EyeMode> ACTIVE_EYES = new HashMap<>();
    private static final String SELECTED_EYE_KEY = "NarutoShinobiNationsSelectedEye";
    private static final UUID TOMOE_SPEED_ID = UUID.fromString("60c13273-674f-4ca9-aa44-dd33365155d1");
    private static final UUID TOMOE_ATTACK_SPEED_ID = UUID.fromString("274d046e-fb01-4388-a948-7427cfac62e7");
    private static final UUID TOMOE_ATTACK_DAMAGE_ID = UUID.fromString("aec43311-94d2-4792-8c13-44fd10aaf27a");
    private static final Map<UUID, ModifierState> MODIFIERS = new HashMap<>();
    private static final Map<UUID, Long> PHANTOM_PAIN = new HashMap<>();
    private static final Map<UUID, Long> DREAM_BIND = new HashMap<>();
    private static final Map<UUID, Long> ABSORPTION = new HashMap<>();
    private static final Map<UUID, ObservedJutsu> OBSERVED = new HashMap<>();
    private static final Map<UUID, ObservedJutsu> COPIED = new HashMap<>();
    private static final Map<UUID, ReceiverHits> RECEIVER_HITS = new HashMap<>();
    private static final List<AreaTask> AREAS = new ArrayList<>();
    private static final List<ComboTask> COMBOS = new ArrayList<>();
    private static final List<ChainTask> CHAINS = new ArrayList<>();
    private static final List<SealTrap> TRAPS = new ArrayList<>();
    private static final List<PortalTask> PORTALS = new ArrayList<>();
    private static final List<MindPuppetTask> PUPPETS = new ArrayList<>();
    private static final List<HealTask> HEALS = new ArrayList<>();
    private static final List<AnchoredChainTask> ANCHORED_CHAINS = new ArrayList<>();
    private static final Map<UUID, PalmChallenge> PALM_CHALLENGES = new HashMap<>();
    private static final EnumSet<JutsuType> UNCOPYABLE = EnumSet.of(
            JutsuType.KURAMA_NIGHTMARE_STAGE,
            JutsuType.HYUGA_BYAKUGAN,
            JutsuType.HYUGA_BYAKUGAN_2,
            JutsuType.HYUGA_BYAKUGAN_3,
            JutsuType.HYUGA_64_PALMS_DOMAIN,
            JutsuType.UCHIHA_SHARINGAN,
            JutsuType.UCHIHA_SHARINGAN_2_TOMOE,
            JutsuType.UCHIHA_SHARINGAN_3_TOMOE,
            JutsuType.UCHIHA_COPY_JUTSU,
            JutsuType.UCHIHA_AMATERASU_GROUND,
            JutsuType.UCHIHA_KAMUI_TOUCH,
            JutsuType.UCHIHA_KAMUI_INTANGIBILITY,
            JutsuType.UCHIHA_KAMUI_LONG_RANGE,
            JutsuType.UZUMAKI_FOUR_SYMBOL_SPIRAL_SEAL,
            JutsuType.UZUMAKI_ADAMANTINE_CHAIN_PRISON,
            JutsuType.OTSUTSUKI_CELESTIAL_SIGHT,
            JutsuType.OTSUTSUKI_CHAKRA_ABSORPTION,
            JutsuType.OTSUTSUKI_CELESTIAL_JUDGEMENT,
            JutsuType.RINNEGAN_CHIBAKU_TENSEI,
            JutsuType.RINNEGAN_CHIBAKU_TENSEI_2,
            JutsuType.RINNEGAN_SHINRA_TENSEI,
            JutsuType.RINNEGAN_SHINRA_TENSEI_2
    );

    private ClanJutsuManager() {
    }

    public static boolean isClanJutsu(JutsuType type) {
        return type != null && type.isClanJutsu();
    }

    public static ShinobiClan clanFor(JutsuType type) {
        return requiredClan(type);
    }

    public static int cooldownFor(JutsuType type) {
        return type == JutsuType.KURAMA_NIGHTMARE_STAGE ? cooldownSeconds(type) : 0;
    }

    /** Every clan jutsu: an injected clan whose DNA has not settled costs more chakra, and using it settles it (alchemy). */
    public static boolean cast(ServerPlayer player, JutsuType type) {
        ShinobiClan clan = requiredClan(type);
        if (clan != null) GeneticData.CASTING.put(player.getUUID(), clan);
        boolean cast;
        try {
            cast = castClanJutsu(player, type);
        } finally {
            GeneticData.CASTING.remove(player.getUUID());
        }
        if (cast && clan != null) GeneticData.practice(player, clan);
        return cast;
    }

    private static boolean castClanJutsu(ServerPlayer player, JutsuType type) {
        if (!AdminContentPolicy.checkJutsu(player,type.key(),true)) return false;
        ShinobiClan clan = requiredClan(type);

        if (clan == null || !PlayerShinobiData.hasClan(player, clan)) {
            player.displayClientMessage(clan == null
                    ? ModText.text("message.correct_clan_required")
                    : ModText.text("message.clan_required", clan.displayComponent()), true);
            return false;
        }

        if (!PlayerJutsuUnlockData.hasUnlocked(player, type)) {
            player.displayClientMessage(ModText.text("message.unlock_from_clan_scroll"), true);
            return false;
        }

        if (HeritageClanJutsuManager.isHeritage(type)) {
            return HeritageClanJutsuManager.cast(player, type);
        }

        if (MangekyouJutsuManager.isDelayed(type)) {
            return MangekyouJutsuManager.start(player, type);
        }

        if (type == JutsuType.OTSUTSUKI_CHAKRA_ABSORPTION) {
            return OtsutsukiNinjutsuAbsorptionManager.toggle(player, type.chakraCost());
        }

        if (type == JutsuType.UCHIHA_KAMUI_INTANGIBILITY) {
            return KamuiJutsuManager.toggleIntangibility(player, type.chakraCost());
        }

        if (isToggle(type)) {
            return toggle(player, type);
        }

        if (type == JutsuType.UCHIHA_COPY_JUTSU && useStoredCopy(player)) {
            return true;
        }

        long remaining = type == JutsuType.KURAMA_NIGHTMARE_STAGE ? cooldownRemaining(player, type) : 0L;

        if (remaining > 0) {
            player.displayClientMessage(ModText.text("message.cooldown", String.format(java.util.Locale.ROOT, "%.1f", remaining / 20.0D)), true);
            return false;
        }

        if (!PlayerSkillData.consumeChakra(player, type.chakraCost())) {
            player.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
            return false;
        }

        if (type == JutsuType.KURAMA_NIGHTMARE_STAGE) {
            setCooldown(player, type, effectiveCooldownTicks(player, type));
        }
        player.swing(InteractionHand.MAIN_HAND, true);
        boolean success = execute(player, type, 1.0F);

        if (!success) {
            PlayerSkillData.restoreChakra(player, type.chakraCost());
            if (type == JutsuType.KURAMA_NIGHTMARE_STAGE) {
                clearCooldown(player, type);
            }
            return false;
        }

        playCastSound(player, type);
        activationVisual(player, type);
        recordObservedJutsu(player, type);
        return true;
    }

    private static boolean execute(ServerPlayer player, JutsuType type, float power) {
        return switch (type) {
            case KURAMA_RED_MIST -> castArea(player, AreaKind.RED_MIST, player.position(), 8.0D, 20 * 6, power);
            case KURAMA_PHANTOM_PAIN -> castPhantomPain(player, power);
            case KURAMA_DREAM_BIND -> castDreamBind(player);
            case KURAMA_FALSE_REALITY -> castArea(player, AreaKind.FALSE_REALITY, lookPosition(player, 12.0D), 10.0D, 20 * 8, power);
            case KURAMA_MIND_PUPPET -> castMindPuppet(player);
            case KURAMA_NIGHTMARE_STAGE -> castNightmare(player, power);
            case KURAMA_PHANTOM_INVASION -> castPhantomInvasion(player);
            case HYUGA_TENKETSU_STRIKE -> castTenketsuStrike(player, power);
            case HYUGA_KAITEN -> castArea(player, AreaKind.KAITEN, player.position(), 4.0D, 50, power);
            case HYUGA_AIR_PALM -> castAirPalm(player, power);
            case HYUGA_32_PALMS -> castPalmsChallenge(player, 22);
            case HYUGA_64_PALMS_DOMAIN -> castPalmsChallenge(player, 64);
            case UCHIHA_EYE_CONTACT_GENJUTSU -> castEyeContact(player);
            case UCHIHA_COPY_JUTSU -> captureCopy(player);
            case UCHIHA_GREAT_FIREBALL -> castGreatFireball(player, power);
            case UCHIHA_SHURIKEN_PREDICTION -> castShurikenFan(player, power);
            case UCHIHA_AMATERASU_GROUND, UCHIHA_AMATERASU_TARGET,
                    UCHIHA_IZANAGI, UCHIHA_TSUKUYOMI -> false;
            case UCHIHA_KAMUI_TOUCH -> KamuiJutsuManager.castTouch(player);
            case UCHIHA_KAMUI_LONG_RANGE -> KamuiJutsuManager.castLongRange(player);
            case UCHIHA_KAMUI_INTANGIBILITY -> false;
            case UZUMAKI_CHAKRA_CHAIN -> castChakraChain(player);
            case UZUMAKI_SEAL_TRAP -> castSealTrap(player);
            case UZUMAKI_ADAMANTINE_BARRIER -> castArea(player, AreaKind.BARRIER, player.position(), 5.0D, 20 * 8, power);
            case UZUMAKI_LIFE_FORCE_HEAL -> castLifeForceHeal(player);
            case UZUMAKI_CHAKRA_SUPPRESSION_SEAL -> castSuppressionSeal(player);
            case UZUMAKI_FOUR_SYMBOL_SPIRAL_SEAL -> castFourSymbolSeal(player, power);
            case UZUMAKI_ADAMANTINE_CHAIN_PRISON -> castAdamantineChainPrison(player);
            case OTSUTSUKI_BLACK_RECEIVERS -> castBlackReceivers(player, power);
            case OTSUTSUKI_SPACE_RIFT -> castSpaceRift(player);
            case OTSUTSUKI_GRAVITY_PALM -> castGravityPalm(player, power);
            case OTSUTSUKI_CHAKRA_ABSORPTION -> false;
            case OTSUTSUKI_CELESTIAL_JUDGEMENT -> castArea(player, AreaKind.CELESTIAL_JUDGEMENT, player.position(), 12.0D, 20 * 8, power);
            default -> false;
        };
    }

    private static boolean toggle(ServerPlayer player, JutsuType type) {
        EyeMode eye = EyeMode.fromJutsu(type);

        if (eye == null) {
            return false;
        }

        player.getPersistentData().putString(SELECTED_EYE_KEY, eye.key);
        return toggleSelectedEye(player);
    }

    public static void handleEyeKey(ServerPlayer player, boolean cycle) {
        List<EyeMode> available = availableEyes(player);

        if (available.isEmpty()) {
            player.displayClientMessage(ModText.text("message.no_eye_unlocked"), true);
            return;
        }

        EyeMode selected = selectedEye(player, available);

        if (cycle) {
            if (selected == EyeMode.MANGEKYOU && cycleOwnedMangekyou(player)) {
                return;
            }
            int index = available.indexOf(selected);
            EyeMode next = available.get((index + 1) % available.size());
            boolean wasActive = ACTIVE_EYES.containsKey(player.getUUID());
            deactivateEye(player, false);
            if (next == EyeMode.MANGEKYOU) {
                List<MangekyouType> owned = PlayerMangekyouData.getOwnedTypes(player);
                if (!owned.isEmpty()) {
                    PlayerMangekyouData.setType(player, owned.get(0));
                }
            }
            player.getPersistentData().putString(SELECTED_EYE_KEY, next.key);
            player.displayClientMessage(ModText.text("message.eye_selected", next.displayComponent()), true);

            if (wasActive) {
                activateEye(player, next, false);
            }
            return;
        }

        toggleSelectedEye(player);
    }

    public static boolean hasActiveMangekyouOrRinnegan(ServerPlayer player) {
        return activeEyeRank(player) >= EyeMode.MANGEKYOU.powerRank;
    }

    public static boolean activeEyeSatisfies(ServerPlayer player, KekkeiGenkai requiredEye) {
        int requiredRank = switch (requiredEye) {
            case SHARINGAN -> EyeMode.SHARINGAN_ONE.powerRank;
            case MANGEKYOU_SHARINGAN -> EyeMode.MANGEKYOU.powerRank;
            case RINNEGAN -> EyeMode.RINNEGAN.powerRank;
            default -> Integer.MAX_VALUE;
        };
        return activeEyeRank(player) >= requiredRank;
    }

    private static int activeEyeRank(ServerPlayer player) {
        EyeMode active = ACTIVE_EYES.get(player.getUUID());
        return active == null ? 0 : active.powerRank;
    }

    public static boolean isMangekyouActive(ServerPlayer player) {
        return ACTIVE_EYES.get(player.getUUID()) == EyeMode.MANGEKYOU;
    }

    public static boolean isRinneganActive(ServerPlayer player) {
        return ACTIVE_EYES.get(player.getUUID()) == EyeMode.RINNEGAN;
    }

    public static void refreshEyeVisual(ServerPlayer player) {
        EyeMode active = ACTIVE_EYES.get(player.getUUID());
        if (active != null) {
            ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> player),
                    new ClientboundEyeStatePacket(player.getUUID(), ""));
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new ClientboundEyeStatePacket(player.getUUID(), eyeTextureKey(player, active)));
        }
    }

    private static boolean toggleSelectedEye(ServerPlayer player) {
        List<EyeMode> available = availableEyes(player);

        if (available.isEmpty()) {
            player.displayClientMessage(ModText.text("message.no_eye_unlocked"), true);
            return false;
        }

        EyeMode selected = selectedEye(player, available);
        EyeMode active = ACTIVE_EYES.get(player.getUUID());

        if (active == selected) {
            deactivateEye(player, true);
            return true;
        }

        deactivateEye(player, false);
        return activateEye(player, selected, true);
    }

    private static boolean activateEye(ServerPlayer player, EyeMode eye, boolean chargeOpeningCost) {
        JutsuType policyEye = switch (eye) {
            case BYAKUGAN -> JutsuType.HYUGA_BYAKUGAN;
            case BYAKUGAN_TWO -> JutsuType.HYUGA_BYAKUGAN_2;
            case BYAKUGAN_THREE -> JutsuType.HYUGA_BYAKUGAN_3;
            case SHARINGAN_ONE -> JutsuType.UCHIHA_SHARINGAN;
            case SHARINGAN_TWO -> JutsuType.UCHIHA_SHARINGAN_2_TOMOE;
            case SHARINGAN_THREE -> JutsuType.UCHIHA_SHARINGAN_3_TOMOE;
            case CELESTIAL_SIGHT -> JutsuType.OTSUTSUKI_CELESTIAL_SIGHT;
            default -> null;
        };
        if (policyEye!=null && !AdminContentPolicy.checkJutsu(player,policyEye.key(),true)) return false;
        if (policyEye != null) {
            Boolean preparation = HandSealManager.intercept(player, policyEye, false, player.isShiftKeyDown());
            if (preparation != null) return preparation;
        }
        if ((eye==EyeMode.MANGEKYOU || eye==EyeMode.RINNEGAN)
                && !AdminContentPolicy.get(player.serverLevel()).canUse(player,"clan",ShinobiClan.UCHIHA.key())
                && !PlayerShinobiData.hasClan(player,ShinobiClan.OUTSUSUKI)) return false;
        if (eye == EyeMode.RINNEGAN && !PlayerMangekyouData.rinneganReady(player)) {
            player.displayClientMessage(ModText.text("message.rinnegan.requires_eternal"), true);
            return false;
        }
        if (!hasEyeSkillRequirement(player, eye)) {
            return false;
        }

        if (chargeOpeningCost && !PlayerSkillData.consumeChakra(player, eye.openingCost)) {
            player.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
            return false;
        }

        UUID id = player.getUUID();
        ACTIVE_EYES.put(id, eye);
        applyTomoeBuffs(player, eye);

        if (eye.isByakuganFamily()) {
            BYAKUGAN.add(id);
        } else if (eye == EyeMode.CELESTIAL_SIGHT) {
            CELESTIAL_SIGHT.add(id);
        } else {
            SHARINGAN.add(id);
        }

        player.swing(InteractionHand.MAIN_HAND, true);
        play(player, ModSounds.EYE_ACTIVATION.get(), 1.0F, eye.isSharinganFamily() ? 0.85F : 1.12F);
        ParticleOptions particle = eye.isByakuganFamily()
                ? ModParticles.BLUE_TENKETSU_DOT.get()
                : eye.isSharinganFamily() ? ModParticles.SHARINGAN_TRACE.get() : ModParticles.COSMIC_DUST.get();
        particleBurst(player.serverLevel(), particle, player.position().add(0, 1.55D, 0), 38, 0.55D);

        if (eye.isSharinganFamily()) {
            sendVisual(player, "sharingan", 28, 0.12F, 3, 0.10F);
        }

        ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> player),
                new ClientboundEyeStatePacket(id, ""));
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new ClientboundEyeStatePacket(id, eyeTextureKey(player, eye)));
        if (eye == EyeMode.MANGEKYOU) {
            PlayerMangekyouData.ensureType(player);
            PlayerMangekyouData.syncBlindness(player);
        }

        player.displayClientMessage(ModText.text("message.eye_activated", eye.displayComponent()), true);
        return true;
    }

    private static boolean hasEyeSkillRequirement(ServerPlayer player, EyeMode eye) {
        if (PlayerShinobiData.hasClan(player, ShinobiClan.OUTSUSUKI)
                && (eye == EyeMode.BYAKUGAN
                || eye == EyeMode.BYAKUGAN_TWO
                || eye == EyeMode.BYAKUGAN_THREE)) {
            return true;
        }

        JutsuType eyeJutsu = switch (eye) {
            case BYAKUGAN -> JutsuType.HYUGA_BYAKUGAN;
            case BYAKUGAN_TWO -> JutsuType.HYUGA_BYAKUGAN_2;
            case BYAKUGAN_THREE -> JutsuType.HYUGA_BYAKUGAN_3;
            case SHARINGAN_ONE -> JutsuType.UCHIHA_SHARINGAN;
            case SHARINGAN_TWO -> JutsuType.UCHIHA_SHARINGAN_2_TOMOE;
            case SHARINGAN_THREE -> JutsuType.UCHIHA_SHARINGAN_3_TOMOE;
            case CELESTIAL_SIGHT -> JutsuType.OTSUTSUKI_CELESTIAL_SIGHT;
            case MANGEKYOU, RINNEGAN -> null;
        };

        if (eyeJutsu != null) {
            return JutsuSkillGate.check(player, eyeJutsu, true);
        }

        return JutsuSkillGate.checkEyeUnlock(
                player,
                eye == EyeMode.MANGEKYOU ? KekkeiGenkai.MANGEKYOU_SHARINGAN : KekkeiGenkai.RINNEGAN,
                true
        );
    }

    /** Sight reach in blocks: Sharingan doubles per stage up to the Rinnegan's 300; Byakugan 150 / 300 / 500. */
    static double sightRange(EyeMode eye) {
        if (eye == null) return 32.0D;
        return switch (eye) {
            case SHARINGAN_ONE -> 20.0D;
            case SHARINGAN_TWO -> 40.0D;
            case SHARINGAN_THREE -> 80.0D;
            case MANGEKYOU -> 160.0D;
            case RINNEGAN -> 300.0D;
            case BYAKUGAN -> 150.0D;
            case BYAKUGAN_TWO -> 300.0D;
            case BYAKUGAN_THREE -> 500.0D;
            case CELESTIAL_SIGHT -> 36.0D;
        };
    }

    /** Range for a stored eye key, for tests and tooling; 0 for an unknown key. */
    public static double sightRange(String eyeKey) {
        EyeMode eye = EyeMode.fromKey(eyeKey);
        return eye == null ? 0.0D : sightRange(eye);
    }

    /**
     * Tells only the eye's user which creatures their sight reveals; nobody else sees the outline
     * (the old Glowing effect was visible to every player). Trace particles go to the user alone too.
     */
    private static void sendSight(ServerPlayer player, JutsuType type, EyeMode eye) {
        double range = sightRange(eye);
        List<LivingEntity> seen = new ArrayList<>(player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(range),
                target -> target != player && target.isAlive() && target.distanceToSqr(player) <= range * range));
        seen.sort(java.util.Comparator.comparingDouble(player::distanceToSqr));
        int count = Math.min(seen.size(), ClientboundEyeSightPacket.MAX_ENTRIES);
        int[] ids = new int[count];
        float[] boxes = new float[count * 5];
        ParticleOptions particle = type == JutsuType.UCHIHA_SHARINGAN
                ? ModParticles.SHARINGAN_TRACE.get()
                : type == JutsuType.HYUGA_BYAKUGAN
                ? ModParticles.BLUE_TENKETSU_DOT.get()
                : ModParticles.COSMIC_DUST.get();
        for (int i = 0; i < count; i++) {
            LivingEntity target = seen.get(i);
            ids[i] = target.getId();
            boxes[i * 5] = (float) target.getX();
            boxes[i * 5 + 1] = (float) target.getY();
            boxes[i * 5 + 2] = (float) target.getZ();
            boxes[i * 5 + 3] = target.getBbWidth();
            boxes[i * 5 + 4] = target.getBbHeight();
            if (i < 24) {
                player.serverLevel().sendParticles(player, particle, true, target.getX(), target.getY() + target.getBbHeight() * 0.65D,
                        target.getZ(), 2, 0.15D, 0.25D, 0.15D, 0.01D);
            }
        }
        int color = type == JutsuType.UCHIHA_SHARINGAN ? 0xFF3B30 : type == JutsuType.HYUGA_BYAKUGAN ? 0xA8DCFF : 0xD9C2FF;
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ClientboundEyeSightPacket(color, ids, boxes));
    }

    private static void deactivateEye(ServerPlayer player, boolean showMessage) {
        UUID id = player.getUUID();
        EyeMode previous = ACTIVE_EYES.remove(id);
        BYAKUGAN.remove(id);
        SHARINGAN.remove(id);
        CELESTIAL_SIGHT.remove(id);
        player.removeEffect(MobEffects.NIGHT_VISION);
        clearTomoeBuffs(player);
        sendVisual(player, "", 1, 0.0F, 0, 0.0F);
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ClientboundEyeSightPacket(0, new int[0], new float[0]));
        ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> player),
                new ClientboundEyeStatePacket(id, ""));
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new ClientboundEyeStatePacket(id, ""));

        if (showMessage && previous != null) {
            player.displayClientMessage(ModText.text("message.eye_deactivated", previous.displayComponent()), true);
        }
    }

    /** Any dojutsu open right now (its sight then owns the glow outlines; Senjutsu leaves them alone). */
    static boolean anyEyeActive(ServerPlayer player) {
        return ACTIVE_EYES.containsKey(player.getUUID());
    }

    /** The keys of the eyes this player can open (self-test). */
    static List<String> eyeKeys(ServerPlayer player) {
        return availableEyes(player).stream().map(eye -> eye.key).toList();
    }

    private static List<EyeMode> availableEyes(ServerPlayer player) {
        List<EyeMode> eyes = new ArrayList<>();
        boolean otsutsukiSight = PlayerShinobiData.hasClan(player, ShinobiClan.OUTSUSUKI)
                && PlayerJutsuUnlockData.hasUnlocked(player, JutsuType.OTSUTSUKI_CELESTIAL_SIGHT);

        if (PlayerJutsuUnlockData.hasUnlocked(player, JutsuType.HYUGA_BYAKUGAN_3)) {
            eyes.add(EyeMode.BYAKUGAN_THREE);
        }
        if (PlayerJutsuUnlockData.hasUnlocked(player, JutsuType.HYUGA_BYAKUGAN_2)) {
            eyes.add(EyeMode.BYAKUGAN_TWO);
        }
        if (PlayerJutsuUnlockData.hasUnlocked(player, JutsuType.HYUGA_BYAKUGAN) || otsutsukiSight) {
            eyes.add(EyeMode.BYAKUGAN);
        }

        if (PlayerJutsuUnlockData.hasUnlocked(player, JutsuType.UCHIHA_SHARINGAN_3_TOMOE)) {
            eyes.add(EyeMode.SHARINGAN_THREE);
        }
        if (PlayerJutsuUnlockData.hasUnlocked(player, JutsuType.UCHIHA_SHARINGAN_2_TOMOE)) {
            eyes.add(EyeMode.SHARINGAN_TWO);
        }
        if (PlayerJutsuUnlockData.hasUnlocked(player, JutsuType.UCHIHA_SHARINGAN)) {
            eyes.add(EyeMode.SHARINGAN_ONE);
        }
        if (PlayerShinobiData.hasKekkeiGenkai(player, KekkeiGenkai.MANGEKYOU_SHARINGAN)) eyes.add(EyeMode.MANGEKYOU);
        if (PlayerShinobiData.hasKekkeiGenkai(player, KekkeiGenkai.RINNEGAN)
                && PlayerMangekyouData.rinneganReady(player)) {
            eyes.add(EyeMode.RINNEGAN);
        }
        if (PlayerJutsuUnlockData.hasUnlocked(player, JutsuType.OTSUTSUKI_CELESTIAL_SIGHT)) eyes.add(EyeMode.CELESTIAL_SIGHT);
        return eyes;
    }

    private static boolean cycleOwnedMangekyou(ServerPlayer player) {
        List<MangekyouType> owned = PlayerMangekyouData.getOwnedTypes(player);
        if (owned.size() < 2) {
            return false;
        }
        MangekyouType current = PlayerMangekyouData.ensureType(player);
        int currentIndex = owned.indexOf(current);
        if (currentIndex < 0 || currentIndex >= owned.size() - 1) {
            return false;
        }

        boolean wasActive = ACTIVE_EYES.get(player.getUUID()) == EyeMode.MANGEKYOU;
        if (wasActive) {
            deactivateEye(player, false);
        }
        MangekyouType next = owned.get(currentIndex + 1);
        PlayerMangekyouData.setType(player, next);
        player.displayClientMessage(ModText.text("message.eye_selected", next.displayComponent()), true);
        if (wasActive) {
            activateEye(player, EyeMode.MANGEKYOU, false);
        }
        return true;
    }

    private static void applyTomoeBuffs(ServerPlayer player, EyeMode eye) {
        clearTomoeBuffs(player);
        int stage = switch (eye) {
            case SHARINGAN_ONE -> 1;
            case SHARINGAN_TWO -> 2;
            case SHARINGAN_THREE, MANGEKYOU, RINNEGAN -> 3;
            default -> 0;
        };
        if (stage == 0) {
            return;
        }

        addTransientModifier(player, Attributes.MOVEMENT_SPEED, new AttributeModifier(
                TOMOE_SPEED_ID, "Sharingan tomoe movement", stage * 0.03D,
                AttributeModifier.Operation.MULTIPLY_TOTAL
        ));
        addTransientModifier(player, Attributes.ATTACK_SPEED, new AttributeModifier(
                TOMOE_ATTACK_SPEED_ID, "Sharingan tomoe attack speed", stage * 0.08D,
                AttributeModifier.Operation.ADDITION
        ));
        addTransientModifier(player, Attributes.ATTACK_DAMAGE, new AttributeModifier(
                TOMOE_ATTACK_DAMAGE_ID, "Sharingan tomoe attack damage", stage * 0.25D,
                AttributeModifier.Operation.ADDITION
        ));
    }

    private static void clearTomoeBuffs(ServerPlayer player) {
        removeModifier(player, Attributes.MOVEMENT_SPEED, TOMOE_SPEED_ID);
        removeModifier(player, Attributes.ATTACK_SPEED, TOMOE_ATTACK_SPEED_ID);
        removeModifier(player, Attributes.ATTACK_DAMAGE, TOMOE_ATTACK_DAMAGE_ID);
    }

    private static void addTransientModifier(
            ServerPlayer player,
            net.minecraft.world.entity.ai.attributes.Attribute attribute,
            AttributeModifier modifier
    ) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.addTransientModifier(modifier);
        }
    }

    private static void removeModifier(
            ServerPlayer player,
            net.minecraft.world.entity.ai.attributes.Attribute attribute,
            UUID modifierId
    ) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(modifierId);
        }
    }

    private static EyeMode selectedEye(ServerPlayer player, List<EyeMode> available) {
        EyeMode stored = EyeMode.fromKey(player.getPersistentData().getString(SELECTED_EYE_KEY));
        EyeMode selected = available.contains(stored) ? stored : available.get(0);
        player.getPersistentData().putString(SELECTED_EYE_KEY, selected.key);
        return selected;
    }

    public static void tickPlayer(ServerPlayer player) {
        long time = player.level().getGameTime();
        UUID id = player.getUUID();
        if (lastCleanupTime != time) {
            cleanupExpired(time);
            lastCleanupTime = time;
        }
        tickToggle(player, BYAKUGAN, JutsuType.HYUGA_BYAKUGAN, 1, 20);
        tickToggle(player, SHARINGAN, JutsuType.UCHIHA_SHARINGAN, 3, 40);
        tickToggle(player, CELESTIAL_SIGHT, JutsuType.OTSUTSUKI_CELESTIAL_SIGHT, 2, 20);
        if (ACTIVE_EYES.get(id) == EyeMode.MANGEKYOU) {
            PlayerMangekyouData.tickActiveUse(player);
        }
        tickDojutsuInsight(player, ACTIVE_EYES.get(id));

        if (ABSORPTION.getOrDefault(id, 0L) > time && player.tickCount % 20 == 0
                && !PlayerSkillData.consumeChakra(player, 5)) {
            ABSORPTION.remove(id);
            player.displayClientMessage(ModText.text("message.absorption_ended_chakra"), true);
        }

        if (PHANTOM_PAIN.getOrDefault(id, 0L) > time && player.isSprinting() && player.tickCount % 20 == 0) {
            player.hurt(player.damageSources().magic(), 2.0F);
            sendVisual(player, "kurama", 16, 0.25F, 2, 0.12F);
        }

        if (DREAM_BIND.getOrDefault(id, 0L) > time && player.getDeltaMovement().y > 0.0D) {
            player.setDeltaMovement(player.getDeltaMovement().x * 0.15D, 0.0D, player.getDeltaMovement().z * 0.15D);
            player.hasImpulse = true;
        }

        if (player.tickCount % 100 == 0 && PlayerShinobiData.hasClan(player, ShinobiClan.UZUMAKI)) {
            shortenNegativeEffects(player);
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 45, 0, false, false));
        }

        if (player.tickCount % 20 == 0 && PlayerShinobiData.hasClan(player, ShinobiClan.HYUGA)) {
            for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(6.0D),
                    mob -> mob.isAlive() && mob.getTarget() == player)) {
                player.serverLevel().sendParticles(ModParticles.BLUE_TENKETSU_DOT.get(), mob.getX(), mob.getEyeY(), mob.getZ(), 3, 0.2D, 0.25D, 0.2D, 0.01D);
            }
        }
    }

    public static void tickLevel(ServerLevel level) {
        tickPhantomPainMobs(level);
        tickTasks(level, AREAS);
        tickTasks(level, COMBOS);
        tickTasks(level, CHAINS);
        tickTasks(level, TRAPS);
        tickTasks(level, PORTALS);
        tickTasks(level, PUPPETS);
        tickTasks(level, HEALS);
        tickTasks(level, ANCHORED_CHAINS);
    }

    private static void tickDojutsuInsight(ServerPlayer observer, EyeMode eye) {
        int interval = switch (eye == null ? EyeMode.SHARINGAN_ONE : eye) {
            case SHARINGAN_THREE -> 60;
            case MANGEKYOU -> PlayerMangekyouData.hasEternal(observer) ? 20 : 40;
            case RINNEGAN -> 5;
            default -> 0;
        };
        if (interval == 0 || observer.tickCount % interval != 0) return;

        ServerPlayer target = findObservedPlayer(observer, 32.0D);
        if (target == null) {
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> observer),
                    new ClientboundDojutsuInsightPacket("", -1, ""));
            return;
        }

        int selectedSlot = PlayerJutsuData.getSelectedSlot(target);
        List<String> slots = PlayerJutsuData.getSlots(target);
        String selectedKey = selectedSlot >= 0 && selectedSlot < slots.size() ? slots.get(selectedSlot) : "";
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> observer),
                new ClientboundDojutsuInsightPacket(
                        target.getDisplayName().getString(), selectedSlot, selectedKey));
    }

    private static ServerPlayer findObservedPlayer(ServerPlayer observer, double range) {
        Vec3 eye = observer.getEyePosition();
        Vec3 look = observer.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(range));
        AABB search = observer.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                observer.level(), observer, eye, end, search,
                entity -> entity instanceof ServerPlayer player && player.isAlive()
                        && player != observer && !player.isSpectator(),
                (float) (range * range));
        if (hit != null && hit.getEntity() instanceof ServerPlayer target
                && observer.hasLineOfSight(target)) return target;

        // The exact ray can pass between a player's model and its bounding-box
        // edge at close range. Use a narrow fallback cone, still requiring LOS.
        return observer.serverLevel().getEntitiesOfClass(ServerPlayer.class,
                        observer.getBoundingBox().inflate(range), target -> target != observer
                                && target.isAlive() && !target.isSpectator()
                                && observer.hasLineOfSight(target))
                .stream()
                .filter(target -> {
                    Vec3 toward = target.getBoundingBox().getCenter().subtract(eye);
                    return toward.lengthSqr() <= range * range
                            && toward.normalize().dot(look) >= 0.94D;
                })
                .min(java.util.Comparator.comparingDouble(observer::distanceToSqr))
                .orElse(null);
    }

    private static <T extends LevelTask> void tickTasks(ServerLevel level, List<T> tasks) {
        Iterator<T> iterator = tasks.iterator();

        while (iterator.hasNext()) {
            T task = iterator.next();

            if (task.level() == level && !task.tick()) {
                iterator.remove();
            }
        }
    }

    private static void tickToggle(ServerPlayer player, Set<UUID> active, JutsuType type, int drain, int interval) {
        if (!active.contains(player.getUUID())) {
            return;
        }

        if (!player.isAlive() || (player.tickCount % interval == 0 && !PlayerSkillData.consumeChakra(player, drain))) {
            deactivateEye(player, false);
            player.displayClientMessage(ModText.text("message.jutsu_deactivated_chakra", type.displayComponent()), true);
            return;
        }

        if (type == JutsuType.HYUGA_BYAKUGAN) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, false, false));
        }

        if (player.tickCount % 20 == 0) {
            sendSight(player, type, ACTIVE_EYES.get(player.getUUID()));
        }

        if (type == JutsuType.HYUGA_BYAKUGAN && player.tickCount % 20 == 0) {
            LivingEntity inspected = findTarget(player, 32.0D);

            if (inspected != null) {
                String chakra = Integer.toString(EntityChakra.get(inspected));
                player.displayClientMessage(ModText.text(
                        "message.eye_target_info",
                        inspected.getDisplayName(),
                        Math.round(inspected.getHealth()),
                        Math.round(inspected.getMaxHealth()),
                        inspected.getArmorValue(),
                        chakra
                ), true);
            }
        }

        if (type == JutsuType.UCHIHA_SHARINGAN && player.tickCount % 6 == 0) {
            for (Projectile projectile : player.serverLevel().getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(18.0D))) {
                player.serverLevel().sendParticles(ModParticles.SHARINGAN_TRACE.get(), projectile.getX(), projectile.getY(), projectile.getZ(), 2, 0.04D, 0.04D, 0.04D, 0.0D);
            }
        }

        if (type == JutsuType.OTSUTSUKI_CELESTIAL_SIGHT && player.tickCount % 10 == 0) {
            revealJutsuEnergy(player);
        }

        if (player.tickCount % 20 == 0 && type != JutsuType.HYUGA_BYAKUGAN) {
            sendVisual(player, visualKey(type), 30, 0.18F, 0, 0.0F);
        }
    }

    private static void tickPhantomPainMobs(ServerLevel level) {
        if (level.getGameTime() % 10 != 0 || PHANTOM_PAIN.isEmpty()) {
            return;
        }

        for (Map.Entry<UUID, Long> entry : PHANTOM_PAIN.entrySet()) {
            Entity entity = level.getEntity(entry.getKey());

            if (!(entity instanceof Mob mob) || !mob.isAlive() || entry.getValue() <= level.getGameTime()) {
                continue;
            }

            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 14, 1, false, false));

            if (mob.getTarget() != null && level.getGameTime() % 20 == 0) {
                mob.getNavigation().stop();
                mob.setDeltaMovement(mob.getDeltaMovement().scale(0.2D));
                mob.hurt(level.damageSources().magic(), 2.0F);
                level.sendParticles(ModParticles.RED_ILLUSION_MIST.get(), mob.getX(), mob.getEyeY(), mob.getZ(),
                        6, 0.25D, 0.25D, 0.25D, 0.01D);
            }
        }
    }

    private static void revealJutsuEnergy(ServerPlayer player) {
        double rangeSqr = 36.0D * 36.0D;

        for (AreaTask area : AREAS) {
            if (area.level == player.serverLevel() && area.center.distanceToSqr(player.position()) <= rangeSqr) {
                playerParticles(player, ModParticles.COSMIC_DUST.get(), area.center.add(0, 0.25D, 0),
                        5, Math.min(1.5D, area.radius * 0.12D));
            }
        }

        for (SealTrap trap : TRAPS) {
            if (trap.level == player.serverLevel() && trap.center.distanceToSqr(player.position()) <= rangeSqr) {
                playerParticles(player, ModParticles.SEAL_CIRCLE_PARTICLE.get(), trap.center, 5, 0.3D);
            }
        }

        for (PortalTask portal : PORTALS) {
            if (portal.level == player.serverLevel()) {
                if (portal.source.distanceToSqr(player.position()) <= rangeSqr) {
                    playerParticles(player, ModParticles.SPACE_RIFT_PARTICLE.get(), portal.source.add(0, 1, 0), 4, 0.25D);
                }
                if (portal.destination.distanceToSqr(player.position()) <= rangeSqr) {
                    playerParticles(player, ModParticles.SPACE_RIFT_PARTICLE.get(), portal.destination.add(0, 1, 0), 4, 0.25D);
                }
            }
        }

        for (Projectile projectile : player.serverLevel().getEntitiesOfClass(
                Projectile.class, player.getBoundingBox().inflate(36.0D), Entity::isAlive)) {
            playerParticles(player, ModParticles.COSMIC_DUST.get(), projectile.position(), 2, 0.08D);
        }
    }

    private static boolean castPhantomPain(ServerPlayer player, float power) {
        LivingEntity target = findTarget(player, 16.0D);

        if (target == null) {
            noTarget(player);
            return false;
        }

        target.hurt(player.damageSources().playerAttack(player), 4.0F * power);
        long duration = adjustedGenjutsuDuration(player, target, 20 * 5);
        PHANTOM_PAIN.put(target.getUUID(), player.level().getGameTime() + duration);
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, (int)duration, 1));
        particleBurst(player.serverLevel(), ModParticles.RED_ILLUSION_MIST.get(), target.position().add(0, 1, 0), 24, 0.65D);
        visualTarget(target, "kurama", (int)duration, 0.32F);
        play(player, ModSounds.IMPACT.get(), 0.8F, 0.8F);
        return true;
    }

    private static boolean castDreamBind(ServerPlayer player) {
        LivingEntity target = findTarget(player, 14.0D);

        if (target == null) {
            noTarget(player);
            return false;
        }

        int duration = (int)adjustedGenjutsuDuration(player, target, 20 * 4);
        DREAM_BIND.put(target.getUUID(), player.level().getGameTime() + duration);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, target instanceof Player ? 5 : 12));
        target.addEffect(new MobEffectInstance(MobEffects.JUMP, duration, 128, false, false));
        applyChakraModifier(target, duration, 0.65D, 1.25D, false);
        drawLine(player.serverLevel(), ModParticles.CHAKRA_CHAIN_LINK.get(), player.getEyePosition(), target.position().add(0, 1, 0), 28);
        visualTarget(target, "kurama", duration, 0.28F);
        play(player, ModSounds.CHAKRA_CHAIN.get(), 1.0F, 0.82F);
        return true;
    }

    private static boolean castMindPuppet(ServerPlayer player) {
        LivingEntity target = findTarget(player, 18.0D);

        if (target == null) {
            noTarget(player);
            return false;
        }

        if (target instanceof ServerPlayer serverPlayer) {
            visualTarget(serverPlayer, "kurama", 20 * 7, 0.3F);
            spawnGhostRing(player.serverLevel(), target.position(), 3, ModParticles.RED_ILLUSION_MIST.get());
            serverPlayer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 7, 3));
            serverPlayer.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 7, 2));
            serverPlayer.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 7, 0));
        } else if (target instanceof Mob mob) {
            boolean boss = mob instanceof WitherBoss || mob instanceof EnderDragon;
            PUPPETS.add(new MindPuppetTask(player.serverLevel(), player.getUUID(), mob.getUUID(), player.level().getGameTime() + (boss ? 60 : 140), boss));
        }

        play(player, ModSounds.CHAKRA_ACTIVATION.get(), 0.9F, 0.65F);
        return true;
    }

    private static boolean castNightmare(ServerPlayer player, float power) {
        play(player, ModSounds.ILLUSION_BREAK.get(), 1.3F, 0.7F);
        sendVisual(player, "kurama", 30, 0.38F, 18, 0.65F);
        player.setDeltaMovement(player.getDeltaMovement().add(0, 0.32D, 0));
        return castArea(player, AreaKind.NIGHTMARE, player.position(), 14.0D, 20 * 10, power);
    }

    private static boolean castPhantomInvasion(ServerPlayer player) {
        LivingEntity target = findTarget(player, 22.0D);

        if (target == null) {
            noTarget(player);
            return false;
        }

        int duration = (int)adjustedGenjutsuDuration(player, target, 20 * 20);
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, duration, 0));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 2));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration, 1));

        if (target instanceof ServerPlayer targetPlayer) {
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> targetPlayer),
                    new ClientboundPhantomInvasionPacket(duration));
        } else {
            spawnGhostRing(player.serverLevel(), target.position(), 13, ModParticles.RED_ILLUSION_MIST.get());
        }

        play(player, ModSounds.ILLUSION_BREAK.get(), 1.0F, 0.62F);
        return true;
    }

    private static boolean castTenketsuStrike(ServerPlayer player, float power) {
        LivingEntity target = findTarget(player, 3.2D);

        if (target == null) {
            noTarget(player);
            return false;
        }

        target.hurt(player.damageSources().playerAttack(player), 8.0F * power);
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 5, 1));
        applyChakraModifier(target, 20 * 5, 0.35D, 1.2D, true);
        particleBurst(player.serverLevel(), ModParticles.BLUE_TENKETSU_DOT.get(), target.position().add(0, 1, 0), 22, 0.45D);
        play(player, ModSounds.IMPACT.get(), 1.0F, 1.25F);
        return true;
    }

    private static boolean castAirPalm(ServerPlayer player, float power) {
        LivingEntity target = findTarget(player, 18.0D);
        Vec3 direction = target == null
                ? player.getLookAngle()
                : target.position().add(0, target.getBbHeight() * 0.55D, 0).subtract(player.getEyePosition());
        spawnProjectile(player, direction, "air_palm", 1.8D, 10.0F * power, 1.15D, null, false);
        play(player, ModSounds.IMPACT.get(), 0.8F, 1.5F);
        return true;
    }

    private static boolean castPalmsChallenge(ServerPlayer player, int requiredHits) {
        LivingEntity target = findTarget(player, 5.0D);

        if (target == null) {
            noTarget(player);
            return false;
        }

        PALM_CHALLENGES.put(player.getUUID(), new PalmChallenge(
                target.getUUID(), requiredHits, 0, player.level().getGameTime() + 20 * 45
        ));
        player.displayClientMessage(ModText.text("message.palm_sequence_started", requiredHits), true);
        ring(player.serverLevel(), ModParticles.BLUE_TENKETSU_DOT.get(), target.position(), 2.2D, 28);
        return true;
    }

    private static boolean castEyeContact(ServerPlayer player) {
        LivingEntity target = findTarget(player, 14.0D);

        if (target == null || !SHARINGAN.contains(player.getUUID()) || !isFacing(target, player, -0.15D)) {
            player.displayClientMessage(ModText.text("message.sharingan_eye_contact_required"), true);
            return false;
        }

        int heavySlow = target instanceof Player ? 20 : 45;
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, heavySlow, 10));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1));
        drawLine(player.serverLevel(), ModParticles.SHARINGAN_TRACE.get(), player.getEyePosition(), target.getEyePosition(), 24);
        visualTarget(target, "sharingan", 60, 0.3F);
        play(player, ModSounds.EYE_ACTIVATION.get(), 0.85F, 0.75F);
        return true;
    }

    private static boolean captureCopy(ServerPlayer player) {
        if (!SHARINGAN.contains(player.getUUID())) {
            player.displayClientMessage(ModText.text("message.sharingan_active_required"), true);
            return false;
        }

        ObservedJutsu observed = OBSERVED.get(player.getUUID());

        if (observed == null || observed.expiresAt() < player.level().getGameTime()) {
            player.displayClientMessage(ModText.text("message.no_observed_jutsu", 8), true);
            return false;
        }

        COPIED.put(player.getUUID(), new ObservedJutsu(observed.type(), player.level().getGameTime() + 20 * 30));
        particleBurst(player.serverLevel(), ModParticles.SHARINGAN_TRACE.get(), player.position().add(0, 1, 0), 35, 0.8D);
        player.displayClientMessage(ModText.text("message.jutsu_copied", observed.type().displayComponent(), 60), true);
        return true;
    }

    private static boolean useStoredCopy(ServerPlayer player) {
        ObservedJutsu copied = COPIED.get(player.getUUID());

        if (copied == null || copied.expiresAt() < player.level().getGameTime()) {
            COPIED.remove(player.getUUID());
            return false;
        }

        int cost = Math.max(10, Math.round(copied.type().chakraCost() * 1.5F));

        if (!PlayerSkillData.consumeChakra(player, cost)) {
            player.displayClientMessage(ModText.text("message.copied_jutsu_chakra", cost), true);
            return true;
        }

        COPIED.remove(player.getUUID());
        castCopiedTechnique(player, copied.type());
        return true;
    }

    private static void castCopiedTechnique(ServerPlayer player, JutsuType copied) {
        if (!AdminContentPolicy.checkJutsu(player,copied.key(),true)) return;
        if (copied.isClanJutsu() && !isToggle(copied) && execute(player, copied, 0.6F)) {
            playCastSound(player, copied);
            activationVisual(player, copied);
            player.displayClientMessage(ModText.text("message.copied_jutsu_released", 60, copied.displayComponent()), true);
            return;
        }

        LivingEntity target = findTarget(player, 24.0D);
        String variant = copied.key().contains("fire") ? "great_fireball" : copied.key().contains("seal") ? "suppression_seal" : "air_palm";
        Vec3 direction = target == null ? player.getLookAngle() : target.getEyePosition().subtract(player.getEyePosition());
        spawnProjectile(player, direction, variant, 1.35D, 8.0F, 0.45D, target, false);
        particleBurst(player.serverLevel(), ModParticles.SHARINGAN_TRACE.get(), player.position().add(0, 1, 0), 24, 0.55D);
        player.displayClientMessage(ModText.text("message.copied_jutsu_released", 60, copied.displayComponent()), true);
    }

    private static boolean castGreatFireball(ServerPlayer player, float power) {
        LivingEntity target = findTarget(player, 24.0D);
        Vec3 direction = target == null ? player.getLookAngle() : target.getEyePosition().subtract(player.getEyePosition());
        spawnProjectile(player, direction, "great_fireball", 1.05D, 14.0F * power, 0.55D, null, false);
        play(player, ModSounds.FLAME_CAST.get(), 1.15F, 0.82F);
        return true;
    }

    private static boolean castShurikenFan(ServerPlayer player, float power) {
        LivingEntity target = findTarget(player, 20.0D);
        Vec3 look = player.getLookAngle().normalize();
        Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize();

        for (int i = -1; i <= 1; i++) {
            Vec3 direction = look.add(side.scale(i * 0.16D)).normalize();
            spawnProjectile(player, direction, "shuriken", 1.55D, 6.0F * power, 0.25D,
                    SHARINGAN.contains(player.getUUID()) ? target : null, false);
        }

        return true;
    }

    private static boolean castChakraChain(ServerPlayer player) {
        LivingEntity target = findTarget(player, 18.0D);

        if (target == null) {
            noTarget(player);
            return false;
        }

        Vec3 direction = target.getEyePosition().subtract(player.getEyePosition());
        spawnProjectile(player, direction, "chakra_chain", 1.25D, 2.0F, 0.05D, target, player.isShiftKeyDown());
        play(player, ModSounds.CHAKRA_CHAIN.get(), 1.0F, 1.0F);
        return true;
    }

    private static boolean castSealTrap(ServerPlayer player) {
        Vec3 position = lookPosition(player, 7.0D);
        BlockPos ground = findGround(player.serverLevel(), BlockPos.containing(position));
        TRAPS.add(new SealTrap(player.serverLevel(), player.getUUID(), Vec3.atCenterOf(ground.above()), player.level().getGameTime() + 400));
        play(player, ModSounds.SEAL_DRAW.get(), 1.0F, 1.0F);
        return true;
    }

    private static boolean castLifeForceHeal(ServerPlayer player) {
        LivingEntity target = player.isShiftKeyDown() ? player : findTarget(player, 8.0D);

        if (target == null || target != player
                && (!(target instanceof Player targetPlayer) || !isAlly(player, targetPlayer))) {
            target = player;
        }

        HEALS.add(new HealTask(player.serverLevel(), player.getUUID(), target.getUUID(), player.getHealth(), player.level().getGameTime() + 30));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 4));
        play(player, ModSounds.CHAKRA_ACTIVATION.get(), 0.8F, 1.2F);
        return true;
    }

    private static boolean castSuppressionSeal(ServerPlayer player) {
        LivingEntity target = findTarget(player, 16.0D);
        Vec3 direction = target == null ? player.getLookAngle() : target.getEyePosition().subtract(player.getEyePosition());
        spawnProjectile(player, direction, "suppression_seal", 1.2D, 2.0F, 0.05D, target, false);
        play(player, ModSounds.SEAL_DRAW.get(), 1.0F, 0.9F);
        return true;
    }

    private static boolean castFourSymbolSeal(ServerPlayer player, float power) {
        Vec3 center = lookPosition(player, 8.0D);
        long time = player.level().getGameTime();
        AREAS.removeIf(area -> area.level == player.serverLevel()
                && area.kind == AreaKind.NIGHTMARE
                && area.center.distanceToSqr(center) <= 20.0D * 20.0D);
        AREAS.stream()
                .filter(area -> area.level == player.serverLevel()
                        && area.kind == AreaKind.CELESTIAL_JUDGEMENT
                        && area.center.distanceToSqr(center) <= 20.0D * 20.0D)
                .forEach(area -> area.expires = Math.min(area.expires, time + 60));
        PORTALS.removeIf(portal -> portal.level == player.serverLevel()
                && (portal.source.distanceToSqr(center) <= 12.0D * 12.0D
                || portal.destination.distanceToSqr(center) <= 12.0D * 12.0D));
        play(player, ModSounds.SEAL_DRAW.get(), 1.3F, 0.72F);
        sendVisual(player, "seal", 25, 0.22F, 12, 0.45F);
        return castArea(player, AreaKind.FOUR_SYMBOL_SEAL, center, 10.0D, 20 * 7, power);
    }

    private static boolean castAdamantineChainPrison(ServerPlayer player) {
        LivingEntity target = findTarget(player, 24.0D);

        if (target == null) {
            noTarget(player);
            return false;
        }

        int duration = adamantineChainDuration(target);
        ANCHORED_CHAINS.removeIf(task -> task.target.equals(target.getUUID()));
        ANCHORED_CHAINS.add(new AnchoredChainTask(
                player.serverLevel(), player.getUUID(), target.getUUID(), target.position(),
                player.level().getGameTime() + duration
        ));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 255, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.JUMP, duration, 128, false, false));
        play(player, ModSounds.CHAKRA_CHAIN.get(), 1.25F, 0.72F);
        player.displayClientMessage(ModText.text(
                "message.chain_prison_locked",
                target.getDisplayName(),
                String.format(java.util.Locale.ROOT, "%.1f", duration / 20.0D)
        ), true);
        return true;
    }

    private static int adamantineChainDuration(LivingEntity target) {
        if (!(target instanceof ServerPlayer player)) {
            return 20 * 60 * 5;
        }

        int steps = Math.min(50, Math.max(0, PlayerSkillData.get(player, SkillType.NINJUTSU) / 100));
        return Math.max(1, (int)Math.round(20.0D * 60.0D * 5.0D * Math.pow(0.5D, steps)));
    }

    private static boolean castBlackReceivers(ServerPlayer player, float power) {
        LivingEntity target = findTarget(player, 22.0D);
        Vec3 look = player.getLookAngle().normalize();
        Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize();

        for (int i = -1; i <= 1; i++) {
            Vec3 direction = look.add(side.scale(i * 0.11D)).normalize();
            spawnProjectile(player, direction, "black_receiver", 1.35D, 5.0F * power, 0.12D, target, false);
        }

        return true;
    }

    private static boolean castSpaceRift(ServerPlayer player) {
        Vec3 destination = safeTeleportDestination(player, 18.0D);

        if (destination == null) {
            player.displayClientMessage(ModText.text("message.no_safe_teleport"), true);
            return false;
        }

        Vec3 source = player.position();
        particleBurst(player.serverLevel(), ModParticles.SPACE_RIFT_PARTICLE.get(), source.add(0, 1, 0), 45, 0.8D);
        player.teleportTo(destination.x, destination.y, destination.z);
        particleBurst(player.serverLevel(), ModParticles.COSMIC_DUST.get(), destination.add(0, 1, 0), 45, 0.8D);

        if (player.isShiftKeyDown()) {
            PORTALS.add(new PortalTask(player.serverLevel(), player.getUUID(), source, destination, player.level().getGameTime() + 60));
        }

        play(player, ModSounds.SPACE_RIFT.get(), 1.15F, 0.8F);
        return true;
    }

    private static boolean castGravityPalm(ServerPlayer player, float power) {
        Vec3 center = lookPosition(player, 14.0D);
        boolean pull = player.isShiftKeyDown();

        for (LivingEntity target : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(6.0D), target -> target != player && target.isAlive())) {
            Vec3 delta = target.position().subtract(center);

            if (delta.lengthSqr() < 0.01D) {
                delta = player.getLookAngle();
            }

            Vec3 motion = delta.normalize().scale((pull ? -1.25D : 1.45D) * power);
            target.setDeltaMovement(target.getDeltaMovement().add(motion.x, 0.32D, motion.z));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            target.hasImpulse = true;
        }

        if (ModCommonConfig.GRAVITY_PALM_BREAKS_WEAK_BLOCKS.get()) {
            breakWeakBlocks(player, center, 6.0D);
        }

        ring(player.serverLevel(), ModParticles.SPACE_RIFT_PARTICLE.get(), center, 6.0D, 48);
        play(player, ModSounds.IMPACT.get(), 1.2F, pull ? 0.62F : 0.82F);
        return true;
    }

    private static boolean castAbsorption(ServerPlayer player) {
        ABSORPTION.put(player.getUUID(), player.level().getGameTime() + 80);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
        play(player, ModSounds.SPACE_RIFT.get(), 0.8F, 1.25F);
        return true;
    }

    private static boolean castArea(ServerPlayer player, AreaKind kind, Vec3 center, double radius, int duration, float power) {
        AREAS.add(new AreaTask(player.serverLevel(), player.getUUID(), kind, center, radius,
                player.level().getGameTime() + duration, power));
        return true;
    }

    public static void onProjectileHit(ClanProjectileEntity projectile, LivingEntity target) {
        if (!(projectile.level() instanceof ServerLevel level)) {
            return;
        }

        if (HeritageClanJutsuManager.isHeritageProjectile(projectile.variant())) {
            HeritageClanJutsuManager.onProjectileHit(projectile, target);
        }

        LivingEntity owner = projectile.getOwnerEntity();

        switch (projectile.variant()) {
            case "air_palm" -> {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            }
            case "great_fireball" -> {
                target.setSecondsOnFire(7);
                level.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 1, target.getZ(), 35, 0.85D, 0.8D, 0.85D, 0.08D);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, target.getX(), target.getY() + 1, target.getZ(), 9, 0.65D, 0.6D, 0.65D, 0.035D);
            }
            case "black_receiver" -> {
                applyChakraModifier(target, 100, 0.45D, 1.2D, false);
                ReceiverHits hits = RECEIVER_HITS.get(target.getUUID());
                long now = level.getGameTime();
                int count = hits != null && hits.expiresAt() >= now ? hits.hits() + 1 : 1;
                RECEIVER_HITS.put(target.getUUID(), new ReceiverHits(count, now + 45));

                if (count >= 3) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 10));
                }
            }
            case "suppression_seal" -> {
                boolean otsutsuki = target instanceof ServerPlayer serverPlayer
                        && PlayerShinobiData.hasClan(serverPlayer, ShinobiClan.OUTSUSUKI);
                applyChakraModifier(target, 160, otsutsuki ? 0.12D : 0.28D, otsutsuki ? 1.85D : 1.55D, false);
                visualTarget(target, "seal", 80, 0.2F);
            }
            case "chakra_chain" -> {
                if (owner instanceof ServerPlayer player) {
                    CHAINS.add(new ChainTask(level, player.getUUID(), target.getUUID(), level.getGameTime() + 80, projectile.alternate()));
                }
            }
            default -> {
            }
        }
    }

    public static void onProjectileBlockHit(ClanProjectileEntity projectile) {
        if (HeritageClanJutsuManager.isHeritageProjectile(projectile.variant())) {
            HeritageClanJutsuManager.onProjectileBlockHit(projectile);
        }
        if (projectile.level() instanceof ServerLevel level && "great_fireball".equals(projectile.variant())) {
            level.sendParticles(ParticleTypes.FLAME, projectile.getX(), projectile.getY(), projectile.getZ(), 55, 1.35D, 0.9D, 1.35D, 0.1D);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, projectile.getX(), projectile.getY(), projectile.getZ(), 14, 1.0D, 0.7D, 1.0D, 0.04D);
            igniteNearby(level, projectile.blockPosition(), 3);
        }
    }

    public static void igniteGreatFireballTrail(ClanProjectileEntity projectile) {
        if (!(projectile.level() instanceof ServerLevel level) || projectile.tickCount % 2 != 0) {
            return;
        }

        BlockPos center = projectile.blockPosition();
        Vec3 movement = projectile.getDeltaMovement();
        Vec3 side = new Vec3(-movement.z, 0.0D, movement.x);

        if (side.lengthSqr() < 0.001D) {
            side = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            side = side.normalize();
        }

        for (int width = -2; width <= 2; width++) {
            BlockPos stripCenter = BlockPos.containing(center.getX() + side.x * width, center.getY(), center.getZ() + side.z * width);

            for (int down = 0; down <= 3; down++) {
                BlockPos candidate = stripCenter.below(down);

                if (!level.getBlockState(candidate).isAir()) {
                    continue;
                }

                BlockState fire = BaseFireBlock.getState(level, candidate);

                if (ShinobiTerrainProtection.canDamage(level, candidate) && fire.canSurvive(level, candidate)) {
                    level.setBlock(candidate, fire, 11);
                    break;
                }
            }
        }
    }

    public static boolean handleLivingHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        long time = victim.level().getGameTime();

        if (victim instanceof ServerPlayer player) {
            UUID id = player.getUUID();

            if (ABSORPTION.getOrDefault(id, 0L) > time
                    && event.getSource().getDirectEntity() instanceof AbstractJutsuProjectileEntity) {
                float absorptionRatio = 0.7F;

                if (event.getSource().getDirectEntity() instanceof ClanProjectileEntity projectile) {
                    if ("suppression_seal".equals(projectile.variant())) {
                        absorptionRatio = 0.2F;
                    } else if ("air_palm".equals(projectile.variant())) {
                        absorptionRatio = 0.4F;
                    }
                }

                float absorbed = event.getAmount() * absorptionRatio;
                event.setAmount(event.getAmount() - absorbed);
                PlayerSkillData.restoreChakra(player, Math.max(1, Math.round(absorbed * 3.0F)));
                particleBurst(player.serverLevel(), ModParticles.SPACE_RIFT_PARTICLE.get(), player.position().add(0, 1, 0), 18, 0.55D);
            }

            if (SHARINGAN.contains(id)
                    && event.getSource().getDirectEntity() instanceof LivingEntity
                    && player.getRandom().nextFloat() < 0.12F) {
                event.setCanceled(true);
                particleBurst(player.serverLevel(), ModParticles.SHARINGAN_TRACE.get(), player.position().add(0, 1, 0), 12, 0.4D);
                return true;
            }

            if (PlayerShinobiData.hasClan(player, ShinobiClan.KURAMA)
                    && event.getSource().getDirectEntity() instanceof LivingEntity) {
                event.setAmount(event.getAmount() * 1.1F);
            }

            if (PlayerShinobiData.hasClan(player, ShinobiClan.OUTSUSUKI)
                    && "fall".equals(event.getSource().getMsgId())) {
                event.setAmount(event.getAmount() * 0.7F);
            }

            if (PlayerShinobiData.hasClan(player, ShinobiClan.OUTSUSUKI)
                    && event.getSource().getDirectEntity() instanceof AbstractJutsuProjectileEntity
                    && !(event.getSource().getDirectEntity() instanceof ClanProjectileEntity clanProjectile
                    && ("suppression_seal".equals(clanProjectile.variant()) || "air_palm".equals(clanProjectile.variant())))) {
                event.setAmount(event.getAmount() * 0.9F);
            }

            if (PlayerShinobiData.hasClan(player, ShinobiClan.UZUMAKI)
                    && ("magic".equals(event.getSource().getMsgId()) || "wither".equals(event.getSource().getMsgId()))) {
                event.setAmount(event.getAmount() * 0.82F);
            }
        }

        if (event.getSource().getEntity() instanceof LivingEntity sourceEntity) {
            if (PHANTOM_PAIN.getOrDefault(sourceEntity.getUUID(), 0L) > time) {
                sourceEntity.hurt(sourceEntity.damageSources().magic(), 3.0F);
                visualTarget(sourceEntity, "kurama", 12, 0.22F);
            }
        }

        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            if (PHANTOM_PAIN.getOrDefault(attacker.getUUID(), 0L) > time) {
                attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 8, 1, false, false));
            }

            if (PlayerShinobiData.hasClan(attacker, ShinobiClan.HYUGA)
                    && event.getSource().getDirectEntity() == attacker
                    && attacker.distanceTo(victim) <= 4.0F
                    && victim instanceof ServerPlayer targetPlayer) {
                PlayerSkillData.consumeChakra(targetPlayer, 3);
            }

            PalmChallenge challenge = PALM_CHALLENGES.get(attacker.getUUID());

            if (challenge != null
                    && challenge.expiresAt() >= time
                    && challenge.target().equals(victim.getUUID())
                    && event.getSource().getDirectEntity() == attacker
                    && attacker.getMainHandItem().isEmpty()
                    && attacker.distanceTo(victim) <= 4.5F) {
                int hits = challenge.hits() + 1;

                if (hits >= challenge.requiredHits()) {
                    PALM_CHALLENGES.remove(attacker.getUUID());
                    completePalmsSequence(attacker, victim, challenge.requiredHits());
                } else {
                    PALM_CHALLENGES.put(attacker.getUUID(), new PalmChallenge(
                            challenge.target(), challenge.requiredHits(), hits, challenge.expiresAt()
                    ));
                    attacker.displayClientMessage(ModText.text("message.palm_sequence_progress", hits, challenge.requiredHits()), true);
                }
            }
        }

        return false;
    }

    private static void completePalmsSequence(ServerPlayer attacker, LivingEntity victim, int requiredHits) {
        int duration = 20 * 60 * 5;

        if (victim instanceof ServerPlayer target) {
            if (requiredHits >= 64) {
                PlayerSkillData.drainChakra(target, PlayerSkillData.getChakra(target));
                applyChakraModifier(target, duration, 0.0D, 1.0D, true);
            } else {
                int drain = Math.max(1, (int)Math.ceil(PlayerSkillData.getChakra(target) * 0.35D));
                PlayerSkillData.drainChakra(target, drain);
                applyChakraModifier(target, duration, 0.70D, 1.0D, true);
            }
        } else {
            EntityChakra.drain(victim, requiredHits >= 64 ? EntityChakra.get(victim) : (int)Math.ceil(EntityChakra.get(victim) * 0.35D));
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration,
                    requiredHits >= 64 ? 4 : 2, false, false));
            victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration,
                    requiredHits >= 64 ? 3 : 1, false, false));
        }

        particleBurst(attacker.serverLevel(), ModParticles.BLUE_TENKETSU_DOT.get(),
                victim.position().add(0, 1, 0), requiredHits >= 64 ? 90 : 55, 1.1D);
        attacker.displayClientMessage(requiredHits >= 64
                ? ModText.text("message.sixty_four_palms_complete", 5)
                : ModText.text("message.thirty_two_palms_complete", 35, 5), true);
    }

    public static double chakraRegenMultiplier(ServerPlayer player) {
        ModifierState state = MODIFIERS.get(player.getUUID());
        double multiplier = state != null && state.expiresAt() > player.level().getGameTime() ? state.regenMultiplier() : 1.0D;

        if (PlayerShinobiData.hasClan(player, ShinobiClan.UZUMAKI)) {
            multiplier *= 1.1D;
        }

        return multiplier * HeritageClanJutsuManager.chakraRegenMultiplier(player);
    }

    public static double chakraCostMultiplier(ServerPlayer player) {
        ModifierState state = MODIFIERS.get(player.getUUID());
        double multiplier = state != null && state.expiresAt() > player.level().getGameTime() ? state.costMultiplier() : 1.0D;
        return multiplier * HeritageClanJutsuManager.chakraCostMultiplier(player) * GeneticData.castMultiplier(player);
    }

    public static boolean isByakuganActive(UUID player) {
        return BYAKUGAN.contains(player);
    }

    public static boolean isSharinganActive(UUID player) {
        return SHARINGAN.contains(player);
    }

    public static void onPlayerDeath(ServerPlayer player) {
        UUID id = player.getUUID();
        MangekyouJutsuManager.cancel(player);
        deactivateEye(player, false);
        MODIFIERS.remove(id);
        PHANTOM_PAIN.remove(id);
        DREAM_BIND.remove(id);
        ABSORPTION.remove(id);
        OBSERVED.remove(id);
        COPIED.remove(id);
        RECEIVER_HITS.remove(id);
        PALM_CHALLENGES.remove(id);
        PALM_CHALLENGES.entrySet().removeIf(entry -> entry.getValue().target().equals(id));
        ANCHORED_CHAINS.removeIf(task -> task.owner.equals(id) || task.target.equals(id));
    }

    public static void clearTransientState(ServerPlayer player) {
        onPlayerDeath(player);
    }

    public static void clear(ServerLevel level) {
        AREAS.removeIf(task -> task.level() == level);
        COMBOS.removeIf(task -> task.level() == level);
        CHAINS.removeIf(task -> task.level() == level);
        TRAPS.removeIf(task -> task.level() == level);
        PORTALS.removeIf(task -> task.level() == level);
        PUPPETS.removeIf(task -> task.level() == level);
        HEALS.removeIf(task -> task.level() == level);
        ANCHORED_CHAINS.removeIf(task -> task.level() == level);
        lastCleanupTime = Long.MIN_VALUE;
    }

    public static void syncEyeState(ServerPlayer viewer, Entity trackedEntity) {
        if (!(trackedEntity instanceof ServerPlayer trackedPlayer)) {
            return;
        }

        boolean self = viewer.getUUID().equals(trackedPlayer.getUUID());
        EyeMode eye = self ? ACTIVE_EYES.get(trackedPlayer.getUUID()) : null;
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer),
                new ClientboundEyeStatePacket(
                        trackedPlayer.getUUID(),
                        eye == null ? "" : eyeTextureKey(trackedPlayer, eye)
                ));
    }

    private static String eyeTextureKey(ServerPlayer player, EyeMode eye) {
        if (eye == EyeMode.MANGEKYOU) {
            MangekyouType type = PlayerMangekyouData.ensureType(player);
            return type.eyeTextureKey(PlayerMangekyouData.hasEternal(player));
        }
        if (eye == EyeMode.RINNEGAN) {
            return PlayerMangekyouData.ensureType(player).rinneganTextureKey();
        }
        return eye.textureKey();
    }

    public static void recordObservedJutsu(ServerPlayer caster, JutsuType type) {
        if (type == null || HeritageClanJutsuManager.isHeritage(type) || UNCOPYABLE.contains(type) || type.requiredKekkeiGenkai() != null) {
            return;
        }

        long expires = caster.level().getGameTime() + 160;

        for (ServerPlayer observer : caster.serverLevel().players()) {
            if (observer != caster && SHARINGAN.contains(observer.getUUID()) && observer.distanceToSqr(caster) <= 18.0D * 18.0D) {
                OBSERVED.put(observer.getUUID(), new ObservedJutsu(type, expires));
                observer.displayClientMessage(ModText.text("message.sharingan_observed", type.displayComponent()), true);
            }
        }
    }

    private static void applyChakraModifier(LivingEntity target, int duration, double regen, double cost, boolean hyuga) {
        if (!(target instanceof ServerPlayer player)) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, hyuga ? 1 : 0));
            target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, duration, 1));
            return;
        }

        if (PlayerShinobiData.hasClan(player, ShinobiClan.OUTSUSUKI) && hyuga) {
            regen *= 0.7D;
            cost += 0.2D;
        }

        long expires = player.level().getGameTime() + duration;
        ModifierState current = MODIFIERS.get(player.getUUID());

        if (current != null && current.expiresAt() > expires) {
            expires = current.expiresAt();
        }

        MODIFIERS.put(player.getUUID(), new ModifierState(
                Math.min(regen, current == null ? 1.0D : current.regenMultiplier()),
                Math.max(cost, current == null ? 1.0D : current.costMultiplier()),
                expires
        ));
    }

    private static long adjustedGenjutsuDuration(ServerPlayer caster, LivingEntity target, int base) {
        double duration = base;

        if (caster.level().isNight()) {
            duration *= 1.1D;
        }

        if (target instanceof ServerPlayer player) {
            if (PlayerShinobiData.hasClan(player, ShinobiClan.KURAMA)) {
                duration *= 0.75D;
            }
            if (BYAKUGAN.contains(player.getUUID())) {
                duration *= 0.65D;
            }
            if (SHARINGAN.contains(player.getUUID())) {
                duration *= 0.7D;
            }
        }

        return Math.max(10L, Math.round(duration));
    }

    private static boolean activateTimed(Map<UUID, Long> map, ServerPlayer player, int duration, Component message) {
        map.put(player.getUUID(), player.level().getGameTime() + duration);
        player.displayClientMessage(message, true);
        particleBurst(player.serverLevel(), ModParticles.SHARINGAN_TRACE.get(), player.position().add(0, 1, 0), 28, 0.65D);
        return true;
    }

    private static void spawnProjectile(
            ServerPlayer player,
            Vec3 direction,
            String variant,
            double speed,
            float damage,
            double knockback,
            LivingEntity target,
            boolean alternate
    ) {
        player.serverLevel().addFreshEntity(new ClanProjectileEntity(
                player.serverLevel(), player, direction, variant, speed, damage, knockback, target, alternate
        ));
    }

    private static LivingEntity findTarget(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(range));
        AABB box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(2.25D);
        EntityHitResult result = ProjectileUtil.getEntityHitResult(
                player.level(), player, eye, end, box,
                entity -> entity instanceof LivingEntity living && living.isAlive() && entity != player && !entity.isSpectator(),
                (float)(range * range)
        );

        if (result != null && result.getEntity() instanceof LivingEntity living) {
            return living;
        }

        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        double minimumDot = range <= 5.0D ? 0.45D : 0.78D;

        for (LivingEntity candidate : player.serverLevel().getEntitiesOfClass(
                LivingEntity.class, player.getBoundingBox().inflate(range),
                target -> target != player && target.isAlive() && !target.isSpectator())) {
            Vec3 toTarget = candidate.getBoundingBox().getCenter().subtract(eye);
            double distance = toTarget.length();

            if (distance <= 0.01D || distance > range || look.dot(toTarget.scale(1.0D / distance)) < minimumDot
                    || !player.hasLineOfSight(candidate)) {
                continue;
            }

            double dot = look.dot(toTarget.scale(1.0D / distance));
            double score = distance * (2.0D - dot);

            if (score < bestScore) {
                bestScore = score;
                best = candidate;
            }
        }

        return best;
    }

    private static Vec3 lookPosition(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        BlockHitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
    }

    private static Vec3 safeTeleportDestination(ServerPlayer player, double range) {
        Vec3 desired = lookPosition(player, range);
        ServerLevel level = player.serverLevel();

        for (int yOffset = 3; yOffset >= -5; yOffset--) {
            Vec3 candidate = new Vec3(desired.x, Mth.floor(desired.y) + yOffset, desired.z);
            AABB moved = player.getBoundingBox().move(candidate.subtract(player.position()));
            BlockPos feet = BlockPos.containing(candidate);

            if (candidate.y > level.getMinBuildHeight() + 2
                    && !level.getBlockState(feet.below()).getFluidState().isSource()
                    && level.getBlockState(feet.below()).isSolidRender(level, feet.below())
                    && level.noCollision(player, moved)) {
                return candidate;
            }
        }

        return null;
    }

    private static BlockPos findGround(ServerLevel level, BlockPos position) {
        for (int y = 5; y >= -10; y--) {
            BlockPos pos = position.offset(0, y, 0);
            if (level.getBlockState(pos).isAir() && !level.getBlockState(pos.below()).isAir()) {
                return pos.below();
            }
        }
        return position;
    }

    private static boolean isFacing(LivingEntity source, LivingEntity target, double threshold) {
        Vec3 direction = target.getEyePosition().subtract(source.getEyePosition()).normalize();
        return source.getLookAngle().normalize().dot(direction) >= threshold;
    }

    private static boolean isAlly(ServerPlayer owner, Player other) {
        return owner == other || (owner.getTeam() != null && owner.getTeam() == other.getTeam());
    }

    private static void shortenNegativeEffects(LivingEntity player) {
        List<MobEffect> removable = new ArrayList<>();
        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (!effect.getEffect().isBeneficial()
                    && (effect.getEffect() == MobEffects.POISON
                    || effect.getEffect() == MobEffects.HUNGER
                    || effect.getEffect() == MobEffects.WEAKNESS
                    || effect.getEffect() == MobEffects.MOVEMENT_SLOWDOWN)) {
                removable.add(effect.getEffect());
            }
        }
        removable.forEach(player::removeEffect);
    }

    private static void breakWeakBlocks(ServerPlayer player, Vec3 center, double radius) {
        ServerLevel level = player.serverLevel();
        BlockPos origin = BlockPos.containing(center);
        int broken = 0;

        for (BlockPos pos : BlockPos.betweenClosed(
                origin.offset((int)-radius, (int)-radius, (int)-radius),
                origin.offset((int)radius, (int)radius, (int)radius))) {
            if (broken >= 64 || pos.distSqr(origin) > radius * radius) {
                continue;
            }

            BlockState state = level.getBlockState(pos);
            float hardness = state.getDestroySpeed(level, pos);

            if (!state.isAir()
                    && state.getFluidState().isEmpty()
                    && hardness >= 0.0F
                    && hardness <= 1.5F
                    && level.getBlockEntity(pos) == null
                    && ShinobiTerrainProtection.canDamage(level, pos)) {
                level.destroyBlock(pos, true, player);
                broken++;
            }
        }
    }

    private static void igniteNearby(ServerLevel level, BlockPos center, int radius) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -1, -radius), center.offset(radius, radius, radius))) {
            if (pos.distSqr(center) > radius * radius || !level.getBlockState(pos).isAir()) {
                continue;
            }

            BlockState fire = BaseFireBlock.getState(level, pos);
            if (ShinobiTerrainProtection.canDamage(level, pos) && fire.canSurvive(level, pos)) {
                level.setBlock(pos, fire, 11);
            }
        }
    }

    private static void spawnGhostRing(ServerLevel level, Vec3 center, int count, ParticleOptions particle) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0D * i / count;
            Vec3 point = center.add(Math.cos(angle) * 2.0D, 1.0D, Math.sin(angle) * 2.0D);
            level.sendParticles(particle, point.x, point.y, point.z, 16, 0.3D, 0.7D, 0.3D, 0.02D);
        }
    }

    private static void ring(ServerLevel level, ParticleOptions particle, Vec3 center, double radius, int count) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0D * i / count;
            level.sendParticles(particle, center.x + Math.cos(angle) * radius, center.y + 0.15D,
                    center.z + Math.sin(angle) * radius, 1, 0, 0, 0, 0);
        }
    }

    private static void drawLine(ServerLevel level, ParticleOptions particle, Vec3 start, Vec3 end, int points) {
        Vec3 delta = end.subtract(start);
        for (int i = 0; i <= points; i++) {
            Vec3 point = start.add(delta.scale(i / (double)points));
            level.sendParticles(particle, point.x, point.y, point.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
        }
    }

    private static void particleBurst(ServerLevel level, ParticleOptions particle, Vec3 center, int count, double spread) {
        level.sendParticles(particle, center.x, center.y, center.z, count, spread, spread, spread, 0.05D);
    }

    private static void playerParticles(ServerPlayer player, ParticleOptions particle, Vec3 center, int count, double spread) {
        player.serverLevel().sendParticles(player, particle, false, center.x, center.y, center.z,
                count, spread, spread, spread, 0.02D);
    }

    private static void play(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.serverLevel().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    public static void playJutsuSound(ServerPlayer player, JutsuType type) {
        playCastSound(player, type);
    }

    private static void playCastSound(ServerPlayer player, JutsuType type) {
        SoundEvent sound;

        if (type.key().contains("sharingan") || type.key().contains("byakugan") || type.key().contains("sight")
                || type.key().contains("genjutsu")) {
            sound = ModSounds.EYE_ACTIVATION.get();
        } else if (type.key().contains("seal") || type.key().contains("trap") || type.key().contains("barrier")) {
            sound = ModSounds.SEAL_DRAW.get();
        } else if (type.key().contains("chain") || type.key().contains("bind")) {
            sound = ModSounds.CHAKRA_CHAIN.get();
        } else if (type.key().contains("fire")) {
            sound = ModSounds.FLAME_CAST.get();
        } else if (type.key().contains("rift") || type.key().contains("gravity") || type.key().contains("celestial")) {
            sound = ModSounds.SPACE_RIFT.get();
        } else if (type.key().contains("mist") || type.key().contains("reality") || type.key().contains("nightmare")) {
            sound = ModSounds.ILLUSION_BREAK.get();
        } else if (type.key().contains("strike") || type.key().contains("palm") || type.key().contains("shuriken")) {
            sound = ModSounds.IMPACT.get();
        } else {
            sound = ModSounds.CHAKRA_ACTIVATION.get();
        }

        play(player, sound, type.key().contains("domain") || type.key().contains("judgement") || type.key().contains("nightmare") ? 1.25F : 0.85F, 0.92F);
    }

    private static void activationVisual(ServerPlayer player, JutsuType type) {
        ParticleOptions particle = switch (requiredClan(type)) {
            case KURAMA -> ModParticles.RED_ILLUSION_MIST.get();
            case HYUGA -> ModParticles.BLUE_TENKETSU_DOT.get();
            case UCHIHA -> ModParticles.SHARINGAN_TRACE.get();
            case UZUMAKI -> ModParticles.GOLDEN_SEAL_LINE.get();
            case OUTSUSUKI -> ModParticles.COSMIC_DUST.get();
            case PALESTINE -> ModParticles.OLIVE_LEAF.get();
            case CHINA -> ModParticles.JADE_SPARK.get();
            case TURK -> ModParticles.TURK_WIND.get();
            case ENGLISH -> ModParticles.AVALON_MIST.get();
            case GERMANY -> ModParticles.RESONANCE_SPARK.get();
            case RUSSIA -> ModParticles.FROST_MOTE.get();
            case SPAIN -> ModParticles.MOSAIC_SPARK.get();
            case NARA -> ParticleTypes.SQUID_INK;
            default -> ModParticles.CHAKRA_SPARK.get();
        };
        particleBurst(player.serverLevel(), particle, player.position().add(0, 1, 0), 18, 0.5D);

        boolean ultimate = type.key().contains("nightmare")
                || type.key().contains("domain")
                || type.key().contains("four_symbol")
                || type.key().contains("judgement");

        if (ultimate) {
            player.setDeltaMovement(player.getDeltaMovement().add(0, 0.16D, 0));
            player.hasImpulse = true;
            sendVisual(player, visualKeyForClan(requiredClan(type)), 24, 0.2F, 14, 0.5F);
        }
    }

    private static String visualKeyForClan(ShinobiClan clan) {
        return switch (clan) {
            case KURAMA -> "kurama";
            case HYUGA -> "byakugan";
            case UCHIHA -> "sharingan";
            case UZUMAKI -> "seal";
            case OUTSUSUKI -> "cosmic";
            case PALESTINE -> "olive";
            case CHINA -> "jade";
            case TURK -> "wolf";
            case ENGLISH -> "mist";
            case GERMANY -> "resonance";
            case RUSSIA -> "aurora";
            case SPAIN -> "mosaic";
            default -> "";
        };
    }

    private static void sendVisual(ServerPlayer player, String effect, int duration, float intensity, int shakeDuration, float shakeStrength) {
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new ClientboundClanVisualPacket(effect, duration, intensity, shakeDuration, shakeStrength));
    }

    private static void visualTarget(LivingEntity target, String effect, int duration, float intensity) {
        if (target instanceof ServerPlayer player) {
            sendVisual(player, effect, duration, intensity, 3, 0.15F);
        }
    }

    private static String visualKey(JutsuType type) {
        return switch (type) {
            case HYUGA_BYAKUGAN, HYUGA_BYAKUGAN_2, HYUGA_BYAKUGAN_3 -> "byakugan";
            case UCHIHA_SHARINGAN, UCHIHA_SHARINGAN_2_TOMOE, UCHIHA_SHARINGAN_3_TOMOE -> "sharingan";
            case OTSUTSUKI_CELESTIAL_SIGHT -> "otsutsuki";
            default -> "";
        };
    }

    private static Set<UUID> toggleSet(JutsuType type) {
        return switch (type) {
            case HYUGA_BYAKUGAN, HYUGA_BYAKUGAN_2, HYUGA_BYAKUGAN_3 -> BYAKUGAN;
            case UCHIHA_SHARINGAN, UCHIHA_SHARINGAN_2_TOMOE, UCHIHA_SHARINGAN_3_TOMOE -> SHARINGAN;
            case OTSUTSUKI_CELESTIAL_SIGHT -> CELESTIAL_SIGHT;
            default -> throw new IllegalArgumentException("Not a toggle: " + type);
        };
    }

    private static boolean isToggle(JutsuType type) {
        return type == JutsuType.HYUGA_BYAKUGAN
                || type == JutsuType.HYUGA_BYAKUGAN_2
                || type == JutsuType.HYUGA_BYAKUGAN_3
                || type == JutsuType.UCHIHA_SHARINGAN
                || type == JutsuType.UCHIHA_SHARINGAN_2_TOMOE
                || type == JutsuType.UCHIHA_SHARINGAN_3_TOMOE
                || type == JutsuType.OTSUTSUKI_CELESTIAL_SIGHT;
    }

    private static ShinobiClan requiredClan(JutsuType type) {
        if (type.key().startsWith("kurama_")) return ShinobiClan.KURAMA;
        if (type.key().startsWith("hyuuga_")) return ShinobiClan.HYUGA;
        if (type.key().startsWith("uchiha_")) return ShinobiClan.UCHIHA;
        if (type.key().startsWith("uzumaki_")) return ShinobiClan.UZUMAKI;
        if (type.key().startsWith("otsutsuki_")) return ShinobiClan.OUTSUSUKI;
        if (type.key().startsWith("palestine_")) return ShinobiClan.PALESTINE;
        if (type.key().startsWith("china_")) return ShinobiClan.CHINA;
        if (type.key().startsWith("turk_")) return ShinobiClan.TURK;
        if (type.key().startsWith("english_")) return ShinobiClan.ENGLISH;
        if (type.key().startsWith("germany_")) return ShinobiClan.GERMANY;
        if (type.key().startsWith("russia_")) return ShinobiClan.RUSSIA;
        if (type.key().startsWith("spain_")) return ShinobiClan.SPAIN;
        if (type.key().startsWith("nara_")) return ShinobiClan.NARA;
        if (type.key().startsWith("aburame_")) return ShinobiClan.ABURAME;
        if (type.key().startsWith("yamanaka_")) return ShinobiClan.YAMANAKA;
        if (type.key().startsWith("sewish_")) return ShinobiClan.SEWISH_PARODY;
        if (type.key().startsWith("deidara_")) return ShinobiClan.DEIDARA;
        return null;
    }

    private static int cooldownSeconds(JutsuType type) {
        return type == JutsuType.KURAMA_NIGHTMARE_STAGE ? 90 : 0;
    }

    private static long effectiveCooldownTicks(ServerPlayer player, JutsuType type) {
        return type == JutsuType.KURAMA_NIGHTMARE_STAGE ? cooldownSeconds(type) * 20L : 0L;
    }

    private static long cooldownRemaining(ServerPlayer player, JutsuType type) {
        long stored = Math.max(0L, cooldownData(player).getLong(type.key()) - player.level().getGameTime());
        return Math.min(stored, effectiveCooldownTicks(player, type));
    }

    private static void setCooldown(ServerPlayer player, JutsuType type, long ticks) {
        cooldownData(player).putLong(type.key(), player.level().getGameTime() + ticks);
    }

    private static void clearCooldown(ServerPlayer player, JutsuType type) {
        cooldownData(player).remove(type.key());
    }

    private static CompoundTag cooldownData(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(COOLDOWN_ROOT)) root.put(COOLDOWN_ROOT, new CompoundTag());
        return root.getCompound(COOLDOWN_ROOT);
    }

    private static void cleanupExpired(long time) {
        MODIFIERS.entrySet().removeIf(entry -> entry.getValue().expiresAt() <= time);
        PHANTOM_PAIN.entrySet().removeIf(entry -> entry.getValue() <= time);
        DREAM_BIND.entrySet().removeIf(entry -> entry.getValue() <= time);
        ABSORPTION.entrySet().removeIf(entry -> entry.getValue() <= time);
        OBSERVED.entrySet().removeIf(entry -> entry.getValue().expiresAt() <= time);
        COPIED.entrySet().removeIf(entry -> entry.getValue().expiresAt() <= time);
        RECEIVER_HITS.entrySet().removeIf(entry -> entry.getValue().expiresAt() <= time);
        PALM_CHALLENGES.entrySet().removeIf(entry -> entry.getValue().expiresAt() <= time);
    }

    private static void noTarget(ServerPlayer player) {
        player.displayClientMessage(ModText.text("message.no_valid_target"), true);
    }

    private interface LevelTask {
        ServerLevel level();
        boolean tick();
    }

    private enum AreaKind {
        RED_MIST,
        FALSE_REALITY,
        NIGHTMARE,
        KAITEN,
        PALMS_DOMAIN,
        BARRIER,
        FOUR_SYMBOL_SEAL,
        CELESTIAL_JUDGEMENT
    }

    private static final class AreaTask implements LevelTask {
        private final ServerLevel level;
        private final UUID owner;
        private final AreaKind kind;
        private Vec3 center;
        private final double radius;
        private long expires;
        private final float power;
        private float barrierHealth = 100.0F;

        private AreaTask(ServerLevel level, UUID owner, AreaKind kind, Vec3 center, double radius, long expires, float power) {
            this.level = level;
            this.owner = owner;
            this.kind = kind;
            this.center = center;
            this.radius = radius;
            this.expires = expires;
            this.power = power;
        }

        @Override
        public ServerLevel level() {
            return level;
        }

        @Override
        public boolean tick() {
            long time = level.getGameTime();
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);

            if (caster == null || time >= expires || barrierHealth <= 0.0F) {
                if (kind == AreaKind.RED_MIST || kind == AreaKind.FALSE_REALITY || kind == AreaKind.NIGHTMARE) {
                    level.sendParticles(ModParticles.ILLUSION_GLASS_BREAK.get(), center.x, center.y + 1, center.z, 60, radius * 0.4D, 1.5D, radius * 0.4D, 0.08D);
                }
                return false;
            }

            if (kind == AreaKind.KAITEN || kind == AreaKind.BARRIER || kind == AreaKind.PALMS_DOMAIN || kind == AreaKind.CELESTIAL_JUDGEMENT) {
                center = caster.position();
            }

            ParticleOptions particle = switch (kind) {
                case RED_MIST, FALSE_REALITY, NIGHTMARE -> ModParticles.RED_ILLUSION_MIST.get();
                case KAITEN, PALMS_DOMAIN -> ModParticles.BLUE_TENKETSU_DOT.get();
                case BARRIER, FOUR_SYMBOL_SEAL -> ModParticles.GOLDEN_SEAL_LINE.get();
                case CELESTIAL_JUDGEMENT -> ModParticles.COSMIC_DUST.get();
            };

            if (time % 3 == 0 && kind == AreaKind.KAITEN) {
                dome(level, ModParticles.BLUE_TENKETSU_DOT.get(), center, radius, 72);
            } else if (time % 3 == 0) {
                ring(level, particle, center, radius, Math.max(18, (int)(radius * 4)));
            }

            if (time % 5 == 0 && (kind == AreaKind.BARRIER || kind == AreaKind.CELESTIAL_JUDGEMENT)) {
                dome(level, particle, center, radius, Math.max(24, (int)(radius * 7)));
            }

            if (time % 8 == 0 && kind == AreaKind.FOUR_SYMBOL_SEAL) {
                sealSpokes(level, center, radius);
            }

            if (time % 10 == 0 && (kind == AreaKind.RED_MIST || kind == AreaKind.FALSE_REALITY || kind == AreaKind.NIGHTMARE)) {
                level.sendParticles(ModParticles.ILLUSION_GLASS_BREAK.get(), center.x, center.y + 0.7D, center.z,
                        Math.max(6, (int)radius), radius * 0.45D, 0.8D, radius * 0.45D, 0.01D);
            }

            int targetInterval = switch (kind) {
                case RED_MIST -> 10;
                case FALSE_REALITY -> 12;
                case NIGHTMARE -> 20;
                case PALMS_DOMAIN -> 5;
                case CELESTIAL_JUDGEMENT -> 10;
                default -> 1;
            };

            if (time % targetInterval != 0) {
                return true;
            }

            AABB bounds = new AABB(center, center).inflate(radius);
            List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, bounds,
                    target -> target.isAlive() && target != caster && target.distanceToSqr(center) <= radius * radius);

            switch (kind) {
                case RED_MIST -> tickRedMist(caster, targets, time);
                case FALSE_REALITY -> tickFalseReality(caster, targets, time);
                case NIGHTMARE -> tickNightmare(caster, targets, time);
                case KAITEN -> tickKaiten(caster, targets);
                case PALMS_DOMAIN -> tickPalmsDomain(caster, targets, time);
                case BARRIER -> tickBarrier(caster, targets);
                case FOUR_SYMBOL_SEAL -> tickFourSymbol(caster, targets);
                case CELESTIAL_JUDGEMENT -> tickCelestial(caster, targets, time);
            }
            return true;
        }

        private void tickRedMist(ServerPlayer caster, List<LivingEntity> targets, long time) {
            if (time % 10 != 0) return;
            for (LivingEntity target : targets) {
                int duration = (int)adjustedGenjutsuDuration(caster, target, 30);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 1));
                target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, duration, 0));
                confuseMob(target, caster);
                visualTarget(target, "kurama", duration, 0.2F);
            }
        }

        private void tickFalseReality(ServerPlayer caster, List<LivingEntity> targets, long time) {
            if (time % 12 != 0) return;
            for (LivingEntity target : targets) {
                target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 0));
                confuseMob(target, caster);
                visualTarget(target, "kurama", 30, 0.18F);
            }
            spawnGhostRing(level, center, 5, ModParticles.RED_ILLUSION_MIST.get());
        }

        private void tickNightmare(ServerPlayer caster, List<LivingEntity> targets, long time) {
            if (time % 20 != 0) return;
            for (LivingEntity target : targets) {
                if (target instanceof ServerPlayer player
                        && BYAKUGAN.contains(player.getUUID())
                        && ((time / 20) % 3 == 0)) {
                    continue;
                }
                float resistance = target instanceof ServerPlayer player && SHARINGAN.contains(player.getUUID()) ? 0.7F : 1.0F;
                target.hurt(level.damageSources().playerAttack(caster), 2.5F * power * resistance);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 1));
                confuseMob(target, caster);
                visualTarget(target, "kurama", 35, 0.26F);
            }
        }

        private void tickKaiten(ServerPlayer caster, List<LivingEntity> targets) {
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 4, 3, false, false));
            caster.setYRot(caster.getYRot() + 34.0F);
            caster.setDeltaMovement(caster.getDeltaMovement().multiply(0.42D, 1.0D, 0.42D));
            for (LivingEntity target : targets) {
                Vec3 away = target.position().subtract(center).normalize().scale(0.8D);
                target.setDeltaMovement(target.getDeltaMovement().add(away.x, 0.18D, away.z));
                target.hasImpulse = true;
            }
            for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, new AABB(center, center).inflate(radius))) {
                if (projectile.getOwner() != caster) {
                    projectile.setDeltaMovement(projectile.getDeltaMovement().scale(-1.0D));
                    projectile.setOwner(caster);
                }
            }
        }

        private void tickPalmsDomain(ServerPlayer caster, List<LivingEntity> targets, long time) {
            if (time % 5 != 0) return;
            for (LivingEntity target : targets) {
                target.hurt(level.damageSources().playerAttack(caster), 1.5F * power);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 3));
                applyChakraModifier(target, 200, 0.2D, 1.55D, true);
                level.sendParticles(ModParticles.BLUE_TENKETSU_DOT.get(), target.getX(), target.getY() + 1, target.getZ(), 4, 0.25D, 0.5D, 0.25D, 0.02D);
            }
        }

        private void tickBarrier(ServerPlayer caster, List<LivingEntity> targets) {
            for (LivingEntity target : targets) {
                if (target instanceof Player player && isAlly(caster, player)) {
                    target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 8, 2, false, false));
                } else {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 8, 2, false, false));
                }
            }
            for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, new AABB(center, center).inflate(radius + 0.6D))) {
                boolean alliedProjectile = projectile.getOwner() instanceof Player ownerPlayer && isAlly(caster, ownerPlayer);
                double distance = projectile.position().distanceTo(center);

                if (!alliedProjectile && distance >= radius - 1.25D) {
                    projectile.discard();
                    barrierHealth -= 8.0F;
                    level.sendParticles(ModParticles.IMPACT_RING.get(), projectile.getX(), projectile.getY(), projectile.getZ(), 12, 0.25D, 0.25D, 0.25D, 0.04D);

                    if (barrierHealth <= 40.0F) {
                        level.sendParticles(ModParticles.ILLUSION_GLASS_BREAK.get(), projectile.getX(), projectile.getY(), projectile.getZ(),
                                8, 0.35D, 0.35D, 0.35D, 0.03D);
                    }
                }
            }

            if (level.getGameTime() % 20 == 0) {
                caster.displayClientMessage(ModText.text(
                        "message.adamantine_barrier_health", Math.max(0, Math.round(barrierHealth)), 100
                ), true);
            }
        }

        private void tickFourSymbol(ServerPlayer caster, List<LivingEntity> targets) {
            for (LivingEntity target : targets) {
                Vec3 pull = center.subtract(target.position());
                if (pull.lengthSqr() > 1.0D) {
                    Vec3 motion = pull.normalize().scale(0.08D);
                    target.setDeltaMovement(target.getDeltaMovement().add(motion.x, 0, motion.z));
                }
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 8, target.distanceToSqr(center) < 9 ? 5 : 2));
                applyChakraModifier(target, 20, 0.08D, 1.9D, false);
            }
            for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, new AABB(center, center).inflate(radius))) {
                Vec3 pull = center.subtract(projectile.position());
                if (pull.lengthSqr() > 0.1D) projectile.setDeltaMovement(projectile.getDeltaMovement().add(pull.normalize().scale(0.12D)));
            }
        }

        private void tickCelestial(ServerPlayer caster, List<LivingEntity> targets, long time) {
            if (time % 10 != 0) return;
            for (LivingEntity target : targets) {
                target.setDeltaMovement(target.getDeltaMovement().add(0, 0.18D, 0));
                if (time % 20 == 0) {
                    target.hurt(level.damageSources().playerAttack(caster), 9.0F * power);
                    level.sendParticles(ModParticles.COSMIC_DUST.get(), target.getX(), target.getY() + 5, target.getZ(), 30, 0.35D, 2.5D, 0.35D, 0.05D);
                    visualTarget(target, "cosmic", 20, 0.2F);
                }
            }
        }
    }

    private static void confuseMob(LivingEntity target, ServerPlayer caster) {
        if (!(target instanceof Mob mob)) return;
        List<Mob> alternatives = caster.serverLevel().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(8.0D),
                other -> other != mob && other.isAlive());
        if (!alternatives.isEmpty()) {
            mob.setTarget(alternatives.get(mob.getRandom().nextInt(alternatives.size())));
        } else {
            mob.setTarget(null);
            mob.getNavigation().moveTo(mob.getX() + mob.getRandom().nextInt(9) - 4, mob.getY(), mob.getZ() + mob.getRandom().nextInt(9) - 4, 1.0D);
        }
    }

    private static void dome(ServerLevel level, ParticleOptions particle, Vec3 center, double radius, int count) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0D * i / count;
            double wave = Math.sin(i * 2.399963229728653D);
            double y = Math.abs(wave) * radius;
            double horizontal = Math.sqrt(Math.max(0.0D, radius * radius - y * y));
            level.sendParticles(particle,
                    center.x + Math.cos(angle) * horizontal,
                    center.y + y,
                    center.z + Math.sin(angle) * horizontal,
                    1, 0, 0, 0, 0);
        }
    }

    private static void sealSpokes(ServerLevel level, Vec3 center, double radius) {
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI * 2.0D * i / 8.0D;
            Vec3 edge = center.add(Math.cos(angle) * radius, 0.08D, Math.sin(angle) * radius);
            drawLine(level, ModParticles.GOLDEN_SEAL_LINE.get(), center.add(0, 0.08D, 0), edge, 12);
        }
    }

    private record ComboTask(ServerLevel level, UUID owner, UUID target, int hits, long started, float power) implements LevelTask {
        @Override
        public boolean tick() {
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
            Entity entity = level.getEntity(target);
            int elapsed = (int)(level.getGameTime() - started);
            if (caster == null || !(entity instanceof LivingEntity victim) || !victim.isAlive() || elapsed > 64) return false;
            boolean boss = victim instanceof WitherBoss || victim instanceof EnderDragon;
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 6, boss ? 1 : 6, false, false));
            if (elapsed % 2 == 0 && elapsed / 2 < hits) {
                victim.hurt(level.damageSources().playerAttack(caster), 1.0F * power);
                level.sendParticles(ModParticles.BLUE_TENKETSU_DOT.get(), victim.getX(), victim.getY() + victim.getRandom().nextDouble() * victim.getBbHeight(), victim.getZ(), 3, 0.2D, 0.2D, 0.2D, 0.02D);
            }
            if (elapsed == 63) {
                applyChakraModifier(victim, 160, 0.18D, 1.45D, true);
                level.sendParticles(ModParticles.IMPACT_RING.get(), victim.getX(), victim.getY() + 1, victim.getZ(), 24, 0.6D, 0.6D, 0.6D, 0.08D);
            }
            return elapsed < 64;
        }
    }

    private record ChainTask(ServerLevel level, UUID owner, UUID target, long expires, boolean anchored) implements LevelTask {
        @Override
        public boolean tick() {
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
            Entity entity = level.getEntity(target);
            if (caster == null || !(entity instanceof LivingEntity victim) || !victim.isAlive() || level.getGameTime() >= expires) return false;
            boolean boss = victim instanceof WitherBoss || victim instanceof EnderDragon;
            Vec3 delta = caster.position().subtract(victim.position());
            if (!boss && anchored) victim.setDeltaMovement(0, Math.min(0, victim.getDeltaMovement().y), 0);
            else if (delta.lengthSqr() > 2.0D) {
                victim.setDeltaMovement(victim.getDeltaMovement().add(delta.normalize().scale(boss ? 0.035D : 0.12D)));
            }
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 8, boss ? 1 : anchored ? 6 : 2, false, false));
            drawLine(level, ModParticles.CHAKRA_CHAIN_LINK.get(), caster.position().add(0, 1, 0), victim.position().add(0, 1, 0), 14);
            return true;
        }
    }

    private record AnchoredChainTask(
            ServerLevel level,
            UUID owner,
            UUID target,
            Vec3 anchor,
            long expires
    ) implements LevelTask {
        @Override
        public boolean tick() {
            Entity entity = level.getEntity(target);

            if (!(entity instanceof LivingEntity victim) || !victim.isAlive() || level.getGameTime() >= expires) {
                return false;
            }

            victim.setDeltaMovement(Vec3.ZERO);
            victim.fallDistance = 0.0F;
            victim.teleportTo(anchor.x, anchor.y, anchor.z);
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 255, false, false));
            victim.addEffect(new MobEffectInstance(MobEffects.JUMP, 10, 128, false, false));

            if (level.getGameTime() % 2 == 0) {
                BlockParticleOption chain = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CHAIN.defaultBlockState());
                Vec3 body = victim.position().add(0.0D, victim.getBbHeight() * 0.55D, 0.0D);

                for (int i = 0; i < 4; i++) {
                    double angle = Math.PI * 0.5D * i;
                    Vec3 groundAnchor = anchor.add(Math.cos(angle) * 2.1D, 0.15D, Math.sin(angle) * 2.1D);
                    drawLine(level, chain, groundAnchor, body, 15);
                }
            }

            return true;
        }
    }

    private static final class SealTrap implements LevelTask {
        private final ServerLevel level;
        private final UUID owner;
        private final Vec3 center;
        private final long expires;
        private long triggeredUntil;

        private SealTrap(ServerLevel level, UUID owner, Vec3 center, long expires) {
            this.level = level;
            this.owner = owner;
            this.center = center;
            this.expires = expires;
        }

        @Override public ServerLevel level() { return level; }

        @Override
        public boolean tick() {
            long time = level.getGameTime();
            if (time >= expires || (triggeredUntil > 0 && time >= triggeredUntil)) return false;
            ring(level, ModParticles.SEAL_CIRCLE_PARTICLE.get(), center, 2.5D, 20);
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
            List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(2.5D),
                    target -> target.isAlive() && (caster == null || target != caster));
            if (!targets.isEmpty() && triggeredUntil == 0) triggeredUntil = time + 100;
            if (triggeredUntil > 0) {
                for (LivingEntity target : targets) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 8, 5, false, false));
                    target.addEffect(new MobEffectInstance(MobEffects.JUMP, 8, 128, false, false));
                    applyChakraModifier(target, 100, 0.22D, 1.5D, false);
                }
            }
            return true;
        }
    }

    private record PortalTask(ServerLevel level, UUID owner, Vec3 source, Vec3 destination, long expires) implements LevelTask {
        @Override
        public boolean tick() {
            if (level.getGameTime() >= expires) return false;
            particleBurst(level, ModParticles.SPACE_RIFT_PARTICLE.get(), source.add(0, 1, 0), 5, 0.35D);
            particleBurst(level, ModParticles.COSMIC_DUST.get(), destination.add(0, 1, 0), 5, 0.35D);
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
            if (caster == null) return false;
            for (ServerPlayer player : level.players()) {
                boolean allowed = player != caster
                        && (isAlly(caster, player) || ModCommonConfig.ENEMIES_CAN_USE_SPACE_RIFTS.get());
                if (allowed && player.position().distanceToSqr(source) < 2.0D) {
                    player.teleportTo(destination.x, destination.y, destination.z);
                }
            }
            return true;
        }
    }

    private record MindPuppetTask(ServerLevel level, UUID owner, UUID target, long expires, boolean boss) implements LevelTask {
        @Override
        public boolean tick() {
            Entity entity = level.getEntity(target);
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
            if (caster == null || !(entity instanceof Mob mob) || !mob.isAlive() || level.getGameTime() >= expires) return false;
            if (boss) {
                mob.setTarget(null);
                mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 8, 2, false, false));
            } else if (level.getGameTime() % 10 == 0) {
                List<Mob> enemies = level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(14.0D),
                        other -> other != mob && other.isAlive());
                if (!enemies.isEmpty()) mob.setTarget(enemies.get(0));
            }
            level.sendParticles(ModParticles.RED_ILLUSION_MIST.get(), mob.getX(), mob.getEyeY(), mob.getZ(), 3, 0.2D, 0.2D, 0.2D, 0.01D);
            return true;
        }
    }

    private record HealTask(ServerLevel level, UUID casterId, UUID targetId, float casterHealth, long completes) implements LevelTask {
        @Override
        public boolean tick() {
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            Entity entity = level.getEntity(targetId);
            if (caster == null || !(entity instanceof LivingEntity target) || !target.isAlive() || caster.getHealth() < casterHealth) return false;
            drawLine(level, ModParticles.GOLDEN_SEAL_LINE.get(), caster.position().add(0, 1, 0), target.position().add(0, 1, 0), 12);
            if (level.getGameTime() >= completes) {
                target.heal(10.0F);
                shortenNegativeEffects(target);
                particleBurst(level, ModParticles.CHAKRA_SPARK.get(), target.position().add(0, 1, 0), 30, 0.65D);
                return false;
            }
            return true;
        }
    }

    private record ModifierState(double regenMultiplier, double costMultiplier, long expiresAt) {
    }
    private record ObservedJutsu(JutsuType type, long expiresAt) {
    }
    private record ReceiverHits(int hits, long expiresAt) {
    }
    private record PalmChallenge(UUID target, int requiredHits, int hits, long expiresAt) {
    }

    private enum EyeMode {
        BYAKUGAN("byakugan", "Byakugan", 10, 10),
        BYAKUGAN_TWO("byakugan_two", "Byakugan II", 20, 20),
        BYAKUGAN_THREE("byakugan_three", "Byakugan III", 30, 30),
        SHARINGAN_ONE("sharingan_one", "One-Tomoe Sharingan", 15, 10),
        SHARINGAN_TWO("sharingan_two", "Two-Tomoe Sharingan", 15, 20),
        SHARINGAN_THREE("sharingan_three", "Three-Tomoe Sharingan", 15, 30),
        MANGEKYOU("mangekyou", "Mangekyou Sharingan", 25, 40),
        RINNEGAN("rinnegan", "Rinnegan", 30, 50),
        CELESTIAL_SIGHT("celestial_sight", "Celestial Chakra Sight", 20, 60);

        private final String key;
        private final String displayName;
        private final int openingCost;
        private final int powerRank;

        EyeMode(String key, String displayName, int openingCost, int powerRank) {
            this.key = key;
            this.displayName = displayName;
            this.openingCost = openingCost;
            this.powerRank = powerRank;
        }

        private Component displayComponent() {
            return switch (this) {
                case BYAKUGAN -> JutsuType.HYUGA_BYAKUGAN.displayComponent();
                case BYAKUGAN_TWO -> JutsuType.HYUGA_BYAKUGAN_2.displayComponent();
                case BYAKUGAN_THREE -> JutsuType.HYUGA_BYAKUGAN_3.displayComponent();
                case SHARINGAN_ONE -> JutsuType.UCHIHA_SHARINGAN.displayComponent();
                case SHARINGAN_TWO -> JutsuType.UCHIHA_SHARINGAN_2_TOMOE.displayComponent();
                case SHARINGAN_THREE -> JutsuType.UCHIHA_SHARINGAN_3_TOMOE.displayComponent();
                case MANGEKYOU -> KekkeiGenkai.MANGEKYOU_SHARINGAN.displayComponent();
                case RINNEGAN -> KekkeiGenkai.RINNEGAN.displayComponent();
                case CELESTIAL_SIGHT -> JutsuType.OTSUTSUKI_CELESTIAL_SIGHT.displayComponent();
            };
        }

        private boolean isSharinganFamily() {
            return this == SHARINGAN_ONE || this == SHARINGAN_TWO || this == SHARINGAN_THREE
                    || this == MANGEKYOU || this == RINNEGAN;
        }

        private boolean isByakuganFamily() {
            return this == BYAKUGAN || this == BYAKUGAN_TWO || this == BYAKUGAN_THREE;
        }

        private String textureKey() {
            return switch (this) {
                case BYAKUGAN -> "byakugan";
                case BYAKUGAN_TWO -> "byakugan_2";
                case BYAKUGAN_THREE -> "byakugan_3";
                case SHARINGAN_ONE -> "sharingan_1";
                case SHARINGAN_TWO -> "sharingan_2";
                case SHARINGAN_THREE -> "sharingan_3";
                case MANGEKYOU -> "mangekyou";
                case RINNEGAN, CELESTIAL_SIGHT -> "rinnegan";
            };
        }

        private static EyeMode fromJutsu(JutsuType type) {
            return switch (type) {
                case HYUGA_BYAKUGAN -> BYAKUGAN;
                case HYUGA_BYAKUGAN_2 -> BYAKUGAN_TWO;
                case HYUGA_BYAKUGAN_3 -> BYAKUGAN_THREE;
                case UCHIHA_SHARINGAN -> SHARINGAN_ONE;
                case UCHIHA_SHARINGAN_2_TOMOE -> SHARINGAN_TWO;
                case UCHIHA_SHARINGAN_3_TOMOE -> SHARINGAN_THREE;
                case OTSUTSUKI_CELESTIAL_SIGHT -> CELESTIAL_SIGHT;
                default -> null;
            };
        }

        private static EyeMode fromKey(String key) {
            for (EyeMode eye : values()) {
                if (eye.key.equals(key)) {
                    return eye;
                }
            }
            return null;
        }
    }
}
