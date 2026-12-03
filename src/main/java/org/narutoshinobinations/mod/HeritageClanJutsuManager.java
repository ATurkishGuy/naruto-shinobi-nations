package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;

/**
 * Server-authoritative gameplay for the heritage clan schools.
 * Progression and item ownership remain in the existing clan scroll systems.
 */
public final class HeritageClanJutsuManager {
    private static final TagKey<net.minecraft.world.level.block.Block> ERGENEKON_BREAKABLE = TagKey.create(
            Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "ergenekon_breakable")
    );
    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Task> PENDING_TASKS = new ArrayList<>();
    private static final Map<UUID, TimedFactor> DAMAGE_REDUCTION = new HashMap<>();
    private static final Map<UUID, TimedFactor> PROJECTILE_EVASION = new HashMap<>();
    private static final Map<UUID, TimedFactor> KNOCKBACK_RESISTANCE = new HashMap<>();
    private static final Map<UUID, Long> MERIDIAN_DISRUPTION = new HashMap<>();
    private static final Map<UUID, Long> CHAKRA_REGEN_SUPPRESSION = new HashMap<>();
    private static final Map<UUID, Long> TULPAR_FALL_IMMUNITY = new HashMap<>();
    private static final Map<UUID, Mark> NAZAR_MARKS = new HashMap<>();
    private static final Map<UUID, Long> NAZAR_COOLDOWNS = new HashMap<>();
    private static final Map<UUID, Mark> PREY_MARKS = new HashMap<>();
    private static final Map<UUID, Integer> OLIVE_HITS = new HashMap<>();
    private static final Map<UUID, Integer> JADE_HITS = new HashMap<>();
    private static final Map<UUID, Integer> WOLF_HITS = new HashMap<>();
    private static final Map<UUID, Integer> GREYWIND_HITS = new HashMap<>();
    private static final Map<UUID, AsenaTask> ASENA = new HashMap<>();
    private static final Map<UUID, ChinaDragonTask> CHINA_DRAGONS = new HashMap<>();
    private static final Map<UUID, HealingMessengersTask> HEALING_MESSENGERS = new HashMap<>();
    private static final Map<UUID, WhiteHartMountTask> WHITE_HARTS = new HashMap<>();
    private static final Map<UUID, Long> SANCTUARY_COOLDOWNS = new HashMap<>();
    private static final String AMBER_RECALL_DATA = "NarutoShinobiNationsAmberRecall";
    private static final Map<UUID, Integer> TEMPO = new HashMap<>();
    private static final Map<UUID, BirchSkinTask> BIRCH_SKINS = new HashMap<>();
    private static final Map<UUID, CompasGuardTask> COMPAS_GUARDS = new HashMap<>();
    private static final Map<UUID, DuendeTask> DUENDE_SEQUENCES = new HashMap<>();
    private static final Map<UUID, HarmonicFoundryTask> HARMONIC_FOUNDRIES = new HashMap<>();
    private static final Map<UUID, NorthernSkyLoomTask> NORTHERN_LOOMS = new HashMap<>();
    private static final Map<UUID, TwelveBeatCourtTask> TWELVE_BEAT_COURTS = new HashMap<>();
    private static final Map<UUID, MiradorTask> MIRADOR_PRISMS = new HashMap<>();

    private HeritageClanJutsuManager() {
    }

    public static boolean isHeritage(JutsuType type) {
        return type != null && (type.key().startsWith("palestine_")
                || type.key().startsWith("china_") || type.key().startsWith("turk_")
                || type.key().startsWith("english_") || type.key().startsWith("germany_")
                || type.key().startsWith("russia_") || type.key().startsWith("spain_")
                || type.key().startsWith("nara_") || type.key().startsWith("aburame_")
                || type.key().startsWith("yamanaka_") || type.key().startsWith("deidara_"));
    }

    public static boolean isRemovedLegacyJutsu(JutsuType type) {
        return type == JutsuType.ENGLISH_OAKGUARD_COUNTER
                || type == JutsuType.ENGLISH_CROWNLESS_KNIGHT_FORMATION
                || type == JutsuType.GERMANY_PHASE_INVERSION
                || type == JutsuType.SPAIN_DUENDE_SEQUENCE
                || type == JutsuType.RUSSIA_RIMEGLASS_SHARDFALL
                || type == JutsuType.RUSSIA_BIRCH_BARK_SECOND_SKIN
                || type == JutsuType.RUSSIA_DEEP_BELL_INTERVAL
                || type == JutsuType.RUSSIA_AURORA_RAIL
                || type == JutsuType.RUSSIA_WHITE_SILENCE
                || type == JutsuType.RUSSIA_FROZEN_RIVER_MEMORY
                || type == JutsuType.RUSSIA_FORBIDDEN_ART_NORTHERN_SKY_LOOM;
    }

    public static int upkeepFor(JutsuType type) {
        return switch (type) {
            case TURK_ASENA_CELESTIAL_WOLF -> 6;
            case CHINA_CELESTIAL_DRAGON_TRANSFORMATION -> 8;
            case ENGLISH_WHITE_HART_STEP -> 5;
            case PALESTINE_OLIVE_COVENANT_HEALING_MESSENGERS -> 40;
            case PALESTINE_SEVEN_ARCHED_SANCTUARY -> 10;
            case PALESTINE_GRAND_SEVEN_ARCHED_SANCTUARY -> 100;
            case PALESTINE_SUPREME_HEALING_SANCTUARY -> 1000;
            case GERMANY_GRAND_ART_HARMONIC_FOUNDRY -> 40;
            case RUSSIA_FORBIDDEN_ART_NORTHERN_SKY_LOOM -> 5;
            case SPAIN_MASTER_ART_TWELVE_BEAT_COURT -> 4;
            default -> 0;
        };
    }

    public static int maximumChakraCostPercent(JutsuType type) {
        return switch (type) {
            case PALESTINE_DESERT_MIRAGE -> 3;
            case PALESTINE_GUARDIAN_OLIVE_GROVE -> 5;
            default -> 0;
        };
    }

    public static boolean cast(ServerPlayer player, JutsuType type) {
        if (!AdminContentPolicy.checkJutsu(player,type.key(),true)) return false;
        if (!isHeritage(type)) return false;
        if (isRemovedLegacyJutsu(type)) return false;

        if (type == JutsuType.RUSSIA_SIBERIAN_BEAST && player.isShiftKeyDown()) {
            RussianMorozutonManager.dismissBeasts(player);
            return true;
        }

        if (type == JutsuType.GERMANY_AMBER_RECALL && hasAmberRecall(player)) {
            return recallAmber(player);
        }
        if (type == JutsuType.GERMANY_GRAND_ART_HARMONIC_FOUNDRY
                && HARMONIC_FOUNDRIES.containsKey(player.getUUID())) {
            return HARMONIC_FOUNDRIES.get(player.getUUID()).recast(player);
        }
        if (NaraClanJutsuManager.recast(player, type)) {
            return true; // letting go or widening a shadow is free
        }
        if (YamanakaClanJutsuManager.recast(player, type)) {
            return true; // coming back, Telepathy off, ending Shinranshin, or a cooldown refusal
        }
        if (AburameClanJutsuManager.recast(player, type)) {
            return true; // calling the insects back is free
        }
        if (type == JutsuType.SPAIN_MIRADOR_PRISM && MIRADOR_PRISMS.containsKey(player.getUUID())) {
            MiradorTask task = MIRADOR_PRISMS.remove(player.getUUID());
            TASKS.remove(task);
            task.cleanup();
            return true;
        }
        if (type == JutsuType.SPAIN_MASTER_ART_TWELVE_BEAT_COURT
                && TWELVE_BEAT_COURTS.containsKey(player.getUUID())) {
            return TWELVE_BEAT_COURTS.get(player.getUUID()).finalCadence(player);
        }

        if (type == JutsuType.ENGLISH_ANCIENT_ART_AVALON_MIST_CITADEL
                && cancelMorriganScout(player.getUUID())) {
            return true;
        }
        if (type == JutsuType.ENGLISH_WHITE_HART_STEP && WHITE_HARTS.containsKey(player.getUUID())) {
            WhiteHartMountTask task = WHITE_HARTS.get(player.getUUID());
            if (player.isShiftKeyDown()) {
                WHITE_HARTS.remove(player.getUUID());
                TASKS.remove(task);
                task.cleanup();
            } else {
                task.advanceTier(player);
            }
            return true;
        }

        int selectedSanctuaryTier = sanctuaryTier(type);
        if (selectedSanctuaryTier > 0 && player.isShiftKeyDown()) {
            deactivateSanctuary(player.getUUID(), selectedSanctuaryTier);
            return true;
        }
        if (type == JutsuType.TURK_ASENA_CELESTIAL_WOLF && ASENA.containsKey(player.getUUID())) {
            if (player.isShiftKeyDown()) deactivateAsena(player);
            return true;
        }
        if (type == JutsuType.CHINA_CELESTIAL_DRAGON_TRANSFORMATION
                && CHINA_DRAGONS.containsKey(player.getUUID())) {
            if (player.isShiftKeyDown()) deactivateChinaDragon(player);
            return true;
        }
        if (type == JutsuType.PALESTINE_OLIVE_COVENANT_HEALING_MESSENGERS
                && HEALING_MESSENGERS.containsKey(player.getUUID())) {
            HealingMessengersTask task = HEALING_MESSENGERS.get(player.getUUID());
            TASKS.remove(task);
            task.cleanup();
            return true;
        }

        int requestedCost = adjustedCost(player, type);
        int before = PlayerSkillData.getChakra(player);
        if (!PlayerSkillData.consumeChakra(player, requestedCost)) {
            player.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
            return false;
        }
        int spent = Math.max(0, before - PlayerSkillData.getChakra(player));

        boolean success = execute(player, type);
        if (!success) {
            PlayerSkillData.restoreChakra(player, spent);
            return false;
        }

        ClanJutsuManager.playJutsuSound(player, type);
        ClanJutsuManager.recordObservedJutsu(player, type);
        notifyOffensiveCast(player, type, spent);
        player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        return true;
    }

    private static int sanctuaryTier(JutsuType type) {
        return switch (type) {
            case PALESTINE_SEVEN_ARCHED_SANCTUARY -> 1;
            case PALESTINE_GRAND_SEVEN_ARCHED_SANCTUARY -> 2;
            case PALESTINE_SUPREME_HEALING_SANCTUARY -> 3;
            default -> 0;
        };
    }

    private static void deactivateSanctuary(UUID owner, int tier) {
        Iterator<Task> iterator = TASKS.iterator();
        while (iterator.hasNext()) {
            Task task = iterator.next();
            if (task instanceof SanctuaryTask sanctuary
                    && sanctuary.tier == tier && sanctuary.belongs(owner)) {
                sanctuary.cleanup();
                iterator.remove();
            }
        }
        PENDING_TASKS.removeIf(task -> task instanceof SanctuaryTask sanctuary
                && sanctuary.tier == tier && sanctuary.belongs(owner));
    }

    private static int adjustedCost(ServerPlayer player, JutsuType type) {
        int maximumPercent = maximumChakraCostPercent(type);
        if (maximumPercent > 0) {
            return Math.max(1, Mth.ceil(PlayerSkillData.getMaxChakra(player) * maximumPercent / 100.0D));
        }
        if (type == JutsuType.TURK_TULPAR_STEP && isInsideOwnStandard(player)) {
            return Math.max(1, Mth.ceil(type.chakraCost() * 0.75D));
        }
        return type.chakraCost();
    }

    private static boolean consumeRawChakra(ServerPlayer player, int amount) {
        if (PlayerSkillData.getChakra(player) < amount) return false;
        PlayerSkillData.drainChakra(player, amount);
        return true;
    }

    private static boolean execute(ServerPlayer player, JutsuType type) {
        return switch (type) {
            case PALESTINE_OLIVE_LEAF_CUTTING_WIND -> oliveLeaf(player);
            case PALESTINE_STONE_TERRACE_FORMATION -> stoneTerrace(player);
            case PALESTINE_OLIVE_ROOT_BINDING -> oliveRoot(player);
            case PALESTINE_DESERT_MIRAGE -> desertMirage(player);
            case PALESTINE_GUARDIAN_OLIVE_GROVE -> guardianGrove(player);
            case PALESTINE_SEVEN_ARCHED_SANCTUARY -> sanctuary(player);
            case PALESTINE_OLIVE_COVENANT_HEALING_MESSENGERS -> healingMessengers(player);
            case PALESTINE_GRAND_SEVEN_ARCHED_SANCTUARY -> grandSanctuary(player);
            case PALESTINE_SUPREME_HEALING_SANCTUARY -> supremeHealingSanctuary(player);
            case CHINA_QI_BURST_PALM -> qiPalm(player);
            case CHINA_JADE_MERIDIAN_NEEDLES -> jadeNeedles(player);
            case CHINA_EIGHT_DIRECTION_STEP -> eightDirectionStep(player);
            case CHINA_CLOUD_SERPENT_COIL -> cloudSerpent(player);
            case CHINA_WHITE_TIGER_ROAR -> whiteTiger(player);
            case CHINA_AZURE_DRAGON_DESCENT -> azureDragon(player);
            case CHINA_FOUR_SYMBOLS_FORMATION -> fourSymbols(player);
            case CHINA_CELESTIAL_DRAGON_TRANSFORMATION -> chinaDragon(player);
            case TURK_STEPPE_WIND_FANG -> steppeWindFang(player);
            case TURK_NAZAR_SEAL -> nazarSeal(player);
            case TURK_TULPAR_STEP -> tulparStep(player);
            case TURK_SPIRIT_WOLVES_HUNTING_PACK -> spiritWolves(player);
            case TURK_ERGENEKON_IRONBREAKING_CHARGE -> ergenekon(player);
            case TURK_HEAVEN_THUNDER_STANDARD -> thunderStandard(player);
            case TURK_ASENA_CELESTIAL_WOLF -> asena(player);
            case ENGLISH_GREYWIND_MIST_NEEDLES -> greywindNeedles(player);
            case ENGLISH_WHITE_HART_STEP -> whiteHartStep(player);
            case ENGLISH_AVALON_MIST_VEIL -> avalonMistVeil(player);
            case ENGLISH_MISTWOOD_LONGBOW_PIERCING_GALE -> mistwoodLongbow(player);
            case ENGLISH_ANCIENT_ART_AVALON_MIST_CITADEL -> avalonCitadel(player);
            case GERMANY_RESONANCE_ART_GROUNDNOTE -> groundnote(player);
            case GERMANY_AMBER_RECALL -> amberRecall(player);
            case GERMANY_HARMONIC_LATTICE -> harmonicLattice(player);
            case GERMANY_CLOCKHEART_SEQUENCE -> clockheart(player);
            case GERMANY_BLACK_FOREST_BELL_ARRAY -> bellArray(player);
            case GERMANY_GRAND_ART_HARMONIC_FOUNDRY -> harmonicFoundry(player);
            case RUSSIA_MOROZ_NEEDLE, RUSSIA_SNOW_VEIL, RUSSIA_SIBERIAN_STORM,
                    RUSSIA_SIBERIAN_BEAST, RUSSIA_ETERNAL_WINTER, RUSSIA_TSAR_MOROZ ->
                    RussianMorozutonManager.cast(player, type);
            case SPAIN_AZULEJO_ART_FAULT_LINE -> faultLine(player);
            case SPAIN_AZULEJO_ART_FAULT_LINE_2 -> faultLineTwo(player);
            case SPAIN_COMPAS_GUARD -> compasGuard(player);
            case SPAIN_LEVANTE_SIDEWIND -> levanteSidewind(player);
            case SPAIN_ROSE_WINDOW_REFRACTION -> roseWindow(player);
            case SPAIN_MIRADOR_PRISM -> miradorPrism(player);
            case SPAIN_MASTER_ART_TWELVE_BEAT_COURT -> twelveBeatCourt(player);
            case NARA_KAGE_MANE, NARA_KAGE_NUI, NARA_KAGE_KUBI_SHIBARI, NARA_SHADOW_REALM,
                    NARA_SHADOW_THREADS_10, NARA_SHADOW_THREADS_15, NARA_SHADOW_THREADS_20,
                    NARA_SHADOW_THREADS_50 -> NaraClanJutsuManager.cast(player, type);
            case ABURAME_INSECT_DOME, ABURAME_INSECT_WAVE, ABURAME_INSECT_RAM, ABURAME_MEDICAL_INSECTS -> AburameClanJutsuManager.cast(player, type);
            case YAMANAKA_SHINTENSHIN, YAMANAKA_TELEPATHY, YAMANAKA_SHINRANSHIN -> YamanakaClanJutsuManager.cast(player, type);
            case DEIDARA_KNEAD_CLAY, DEIDARA_C1, DEIDARA_KATSU, DEIDARA_LANDMINES, DEIDARA_CLAY_OWL, DEIDARA_CLAY_CLONE, DEIDARA_C2, DEIDARA_C3,
                    DEIDARA_C4, DEIDARA_C0, DEIDARA_BOMB_RAIN -> DeidaraClanJutsuManager.cast(player, type);
            default -> false;
        };
    }

    private static boolean groundnote(ServerPlayer player) {
        TASKS.add(new GroundnoteTask(player, germanFoundryMultiplier(player), player.level().getGameTime()));
        return true;
    }

    private static boolean amberRecall(ServerPlayer player) {
        CompoundTag snapshot = new CompoundTag();
        snapshot.putString("Dimension", player.serverLevel().dimension().location().toString());
        snapshot.putDouble("X", player.getX());
        snapshot.putDouble("Y", player.getY());
        snapshot.putDouble("Z", player.getZ());
        snapshot.putFloat("Yaw", player.getYRot());
        snapshot.putFloat("Pitch", player.getXRot());
        player.getPersistentData().put(AMBER_RECALL_DATA, snapshot);
        syncAmberRecall(player, true);
        burst(player.serverLevel(), ModParticles.AMBER_FRAGMENT.get(),
                player.getEyePosition().add(0.0D, 0.18D, 0.0D), 8, 0.14D);
        return true;
    }

    private static boolean recallAmber(ServerPlayer player) {
        if (!hasAmberRecall(player) || player.getServer() == null || !player.isAlive()) return false;
        CompoundTag snapshot = player.getPersistentData().getCompound(AMBER_RECALL_DATA);
        ResourceLocation dimensionId = ResourceLocation.tryParse(snapshot.getString("Dimension"));
        ServerLevel level = dimensionId == null ? null : player.getServer().getLevel(
                ResourceKey.create(Registries.DIMENSION, dimensionId));
        if (level == null) return false;
        Vec3 original = new Vec3(snapshot.getDouble("X"), snapshot.getDouble("Y"), snapshot.getDouble("Z"));
        Vec3 destination = safeRecallPosition(level, original);
        if (destination == null) return false;
        player.teleportTo(level, destination.x, destination.y, destination.z,
                snapshot.getFloat("Yaw"), snapshot.getFloat("Pitch"));
        player.getPersistentData().remove(AMBER_RECALL_DATA);
        syncAmberRecall(player, false);
        burst(level, ModParticles.AMBER_FRAGMENT.get(), destination.add(0, 1, 0), 40, 0.75D);
        return true;
    }

    public static boolean hasAmberRecall(ServerPlayer player) {
        return player.getPersistentData().contains(AMBER_RECALL_DATA, net.minecraft.nbt.Tag.TAG_COMPOUND);
    }

    public static void syncAmberRecall(ServerPlayer player) {
        syncAmberRecall(player, hasAmberRecall(player));
    }

    private static void syncAmberRecall(ServerPlayer player, boolean active) {
        ModNetworking.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player),
                new ClientboundAmberRecallPacket(active));
    }

    public static void clearAmberRecall(ServerPlayer player) {
        player.getPersistentData().remove(AMBER_RECALL_DATA);
        syncAmberRecall(player, false);
    }

    private static Vec3 safeRecallPosition(ServerLevel level, Vec3 origin) {
        BlockPos base = BlockPos.containing(origin);
        for (int y = 0; y <= 3; y++) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos candidate = y == 0 ? base : base.relative(direction, y == 3 ? 1 : 0).above(y - 1);
                if (level.getBlockState(candidate).getCollisionShape(level, candidate).isEmpty()
                        && level.getBlockState(candidate.above()).getCollisionShape(level, candidate.above()).isEmpty()
                        && !level.getBlockState(candidate.below()).getCollisionShape(level, candidate.below()).isEmpty()) {
                    return Vec3.atBottomCenterOf(candidate);
                }
            }
        }
        return null;
    }

    private static boolean harmonicLattice(ServerPlayer player) {
        Vec3 center = lookPosition(player, 12.0D);
        double multiplier = germanFoundryMultiplier(player);
        double radius = 3.0D * multiplier;
        for (int i = 0; i < 3; i++) {
            double angle = i * Math.PI * 2.0D / 3.0D;
            RosterJutsuFxEntity.spawnAt(player.serverLevel(), RosterJutsuFxEntity.GERMANY_HARMONIC_NODE,
                    center.add(Math.cos(angle) * radius, 0.0D, Math.sin(angle) * radius), 200);
        }
        TASKS.add(new HarmonicLatticeTask(player, center, radius, player.level().getGameTime() + 200));
        return true;
    }

    private static boolean clockheart(ServerPlayer player) {
        double multiplier = germanFoundryMultiplier(player);
        Vec3 center = lookPosition(player, 12.0D * multiplier);
        TASKS.add(new ClockheartTask(player, center, 7.0D * multiplier,
                0.06D * multiplier, player.level().getGameTime() + 240));
        return true;
    }

    private static boolean bellArray(ServerPlayer player) {
        double multiplier = germanFoundryMultiplier(player);
        for (int i = 0; i < 5; i++) {
            double angle = i * Math.PI * 2.0D / 5.0D;
            RosterJutsuFxEntity.spawnAt(player.serverLevel(), RosterJutsuFxEntity.GERMANY_BELL,
                    player.position().add(Math.cos(angle) * 8.0D * multiplier, 0.0D,
                            Math.sin(angle) * 8.0D * multiplier), 280);
        }
        TASKS.add(new BellArrayTask(player, player.position(), multiplier,
                player.level().getGameTime() + 280)); return true;
    }

    private static boolean harmonicFoundry(ServerPlayer player) {
        HarmonicFoundryTask task = new HarmonicFoundryTask(player, player.level().getGameTime() + 1680);
        HARMONIC_FOUNDRIES.put(player.getUUID(), task); TASKS.add(task); return true;
    }

    private static boolean rimeglassShardfall(ServerPlayer player) {
        Vec3 target = lookPosition(player, 16.0D);
        RosterJutsuFxEntity.spawnAt(player.serverLevel(), RosterJutsuFxEntity.RUSSIA_RIMEGLASS, target.add(0, 4, 0), 38);
        TASKS.add(new RimeglassTask(player, target, player.level().getGameTime())); return true;
    }

    private static boolean birchBark(ServerPlayer player) {
        BirchSkinTask task = new BirchSkinTask(player, player.level().getGameTime() + 160);
        BIRCH_SKINS.put(player.getUUID(), task); TASKS.add(task); return true;
    }

    private static boolean deepBell(ServerPlayer player) {
        Vec3 target = lookPosition(player, 14.0D);
        RosterJutsuFxEntity.spawnAt(player.serverLevel(), RosterJutsuFxEntity.RUSSIA_DEEP_BELL, target, 105);
        TASKS.add(new DeepBellTask(player, target, player.level().getGameTime())); return true;
    }

    private static boolean auroraRail(ServerPlayer player) {
        TASKS.add(new AuroraRailTask(player, player.position(), horizontalLook(player), player.level().getGameTime() + 140)); return true;
    }

    private static boolean whiteSilence(ServerPlayer player) {
        TASKS.add(new WhiteSilenceTask(player, player.position(), player.level().getGameTime() + 160)); return true;
    }

    private static boolean frozenRiver(ServerPlayer player) {
        Vec3 center = player.position().add(horizontalLook(player).scale(3.0D));
        RosterJutsuFxEntity.spawnAt(player.serverLevel(), RosterJutsuFxEntity.RUSSIA_FROZEN_FRAME, center, 80);
        TASKS.add(new FrozenRiverTask(player, center,
                horizontalLook(player), player.level().getGameTime() + 80)); return true;
    }

    private static boolean northernSkyLoom(ServerPlayer player) {
        RosterJutsuFxEntity.spawnAttached(player.serverLevel(), RosterJutsuFxEntity.RUSSIA_SKY_LOOM,
                player, RosterJutsuFxEntity.HEAD, 600);
        NorthernSkyLoomTask task = new NorthernSkyLoomTask(player, player.level().getGameTime() + 600);
        NORTHERN_LOOMS.put(player.getUUID(), task); TASKS.add(task); return true;
    }

    private static boolean faultLine(ServerPlayer player) {
        TASKS.add(new FaultLineTask(player, player.level().getGameTime(),1)); return true;
    }
    private static boolean faultLineTwo(ServerPlayer player) {TASKS.add(new FaultLineTask(player,player.level().getGameTime(),10));return true;}

    private static boolean compasGuard(ServerPlayer player) {
        CompasGuardTask task = new CompasGuardTask(player, player.level().getGameTime() + 9);
        COMPAS_GUARDS.put(player.getUUID(), task); TASKS.add(task); return true;
    }

    private static boolean levanteSidewind(ServerPlayer player) {
        Vec3 forward = horizontalLook(player);
        Vec3 center = player.position().add(forward.scale(5.0D));
        TASKS.add(new LevanteTask(player, center, forward, player.level().getGameTime() + 100)); return true;
    }

    private static boolean roseWindow(ServerPlayer player) {
        TASKS.add(new RoseWindowTask(player, player.level().getGameTime() + 120)); return true;
    }

    private static boolean duendeSequence(ServerPlayer player) {
        DuendeTask task = new DuendeTask(player, player.level().getGameTime() + 80);
        DUENDE_SEQUENCES.put(player.getUUID(), task); TASKS.add(task); return true;
    }

    private static boolean miradorPrism(ServerPlayer player) {
        BlockPos ground = findGround(player.serverLevel(), BlockPos.containing(lookPosition(player, 12.0D)));
        Vec3 center = Vec3.atBottomCenterOf(ground.above());
        RosterJutsuFxEntity prism = RosterJutsuFxEntity.spawnAt(player.serverLevel(),
                RosterJutsuFxEntity.SPAIN_MIRADOR_PRISM, center, Integer.MAX_VALUE);
        MiradorTask task = new MiradorTask(player, center, prism.getUUID());
        MIRADOR_PRISMS.put(player.getUUID(), task);
        TASKS.add(task);
        return true;
    }

    private static boolean twelveBeatCourt(ServerPlayer player) {
        LivingEntity target = findDuelTarget(player, 30.0D);
        if (target == null) { noTarget(player); return false; }
        TwelveBeatCourtTask task = new TwelveBeatCourtTask(player, target, player.level().getGameTime() + 1200);
        if (!task.build()) return false;
        TWELVE_BEAT_COURTS.put(player.getUUID(), task); TASKS.add(task); return true;
    }

    private static boolean greywindNeedles(ServerPlayer player) {
        TASKS.add(new EuropeanProjectileBurstTask(player.serverLevel(), player.getUUID(),
                player.level().getGameTime(), EuropeanBurst.GREYWIND));
        return true;
    }

    private static boolean oakguardCounter(ServerPlayer player) {
        TASKS.add(new OakguardTask(player.serverLevel(), player.getUUID(), player.level().getGameTime() + 25));
        RosterJutsuFxEntity.spawnAttached(player.serverLevel(), RosterJutsuFxEntity.ENGLISH_OAKGUARD,
                player, RosterJutsuFxEntity.FRONT, 25);
        return true;
    }

    private static boolean whiteHartStep(ServerPlayer player) {
        WhiteHartEntity hart = new WhiteHartEntity(ModEntities.WHITE_HART.get(),player.serverLevel());
        hart.moveTo(player.getX(),player.getY(),player.getZ(),player.getYRot(),0);hart.bind(player.getUUID());
        hart.getSlot(400).set(new ItemStack(Items.SADDLE));if(!player.serverLevel().addFreshEntity(hart))return false;
        player.startRiding(hart,true);
        WhiteHartMountTask task = new WhiteHartMountTask(player.serverLevel(),player.getUUID(),hart);
        WHITE_HARTS.put(player.getUUID(), task);
        TASKS.add(task);
        return true;
    }

    private static boolean avalonMistVeil(ServerPlayer player) {
        RosterJutsuFxEntity.spawnMistVolume(player.serverLevel(), player, player.position(), 800);
        TASKS.add(new MistVeilTask(player.serverLevel(), player.getUUID(), player.position(),
                player.level().getGameTime() + 800));
        return true;
    }

    private static boolean mistwoodLongbow(ServerPlayer player) {
        ItemStack bow = new ItemStack(ModItems.MISTWOOD_LONGBOW.get());
        if (!player.getInventory().contains(bow) && !player.getMainHandItem().is(bow.getItem())
                && !player.getOffhandItem().is(bow.getItem())) {
            if (!player.getInventory().add(bow)) player.drop(bow, false);
        }
        RosterJutsuFxEntity.spawnAttached(player.serverLevel(), RosterJutsuFxEntity.ENGLISH_MISTWOOD_BOW,
                player, RosterJutsuFxEntity.FRONT, 18);
        return true;
    }

    public static float mistwoodArrowDamage(ServerPlayer player, float charge) {
        return 32.0F * Mth.clamp(charge, 0.1F, 1.0F);
    }

    public static void releaseCharge(ServerPlayer player) {
        // The replacement longbow uses vanilla hold/release input directly.
    }

    private static boolean crownlessKnights(ServerPlayer player) {
        TASKS.add(new CrownlessKnightTask(player.serverLevel(), player.getUUID(), player.level().getGameTime() + 240));
        return true;
    }

    private static boolean avalonCitadel(ServerPlayer player) {
        WoodCloneEntity body = ModEntities.WOOD_CLONE.get().create(player.serverLevel());
        if (body == null) return false;
        body.setOwnerUUID(player.getUUID());
        body.setTame(true);
        body.setNoAi(true);
        body.setInvulnerable(true);
        body.setPersistenceRequired();
        body.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        body.setCustomName(ModText.text("entity.morrigan_scouting_body", player.getDisplayName()));
        if (!player.serverLevel().addFreshEntity(body)) return false;
        TASKS.add(new MorriganArrowfallTask(player, body));
        return true;
    }

    private static boolean cancelMorriganScout(UUID owner) {
        Iterator<Task> iterator = TASKS.iterator();
        while (iterator.hasNext()) {
            Task task = iterator.next();
            if (task instanceof MorriganArrowfallTask scout && scout.belongs(owner)) {
                scout.cancelWithoutVolley();
                iterator.remove();
                return true;
            }
        }
        return false;
    }

    public static void spawnMistwoodPoisonPool(ServerLevel level, ServerPlayer owner, Vec3 center) {
        PENDING_TASKS.add(new MistwoodPoisonPoolTask(level, owner.getUUID(), center,
                level.getGameTime() + 20L * 120L));
    }

    private static boolean oliveLeaf(ServerPlayer player) {
        TASKS.add(new ProjectileBurstTask(player.serverLevel(), player.getUUID(), player.level().getGameTime(),
                ProjectileBurst.OLIVE));
        return true;
    }

    private static boolean stoneTerrace(ServerPlayer player) {
        Vec3 forward = horizontalLook(player);
        Vec3 target = player.position().add(forward.scale(3.0D));
        BlockPos ground = findGround(player.serverLevel(), BlockPos.containing(target));
        Vec3 center = Vec3.atBottomCenterOf(ground.above());
        Set<BlockPos> positions = new HashSet<>();
        for (int x = -4; x <= 4; x++) {
            for (int y = 0; y <= 4; y++) {
                for (int z = -4; z <= 4; z++) {
                    double radiusSquared = x * x + y * y + z * z;
                    if (radiusSquared < 2.25D || radiusSquared > 20.25D) continue;
                    positions.add(BlockPos.containing(center.x + x, center.y + y, center.z + z));
                }
            }
        }
        BlockState placed = ModBlocks.ANCIENT_TERRACE_STONE.get().defaultBlockState();
        for (BlockPos pos : positions) {
            BlockState original = player.serverLevel().getBlockState(pos);
            if (!player.serverLevel().mayInteract(player, pos)
                    || ((!original.isAir() && !original.canBeReplaced())
                    || player.serverLevel().getBlockEntity(pos) != null)) continue;
            if (!player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                    new AABB(pos).inflate(0.05D), Entity::isAlive).isEmpty()) continue;
            JutsuWaterManager.register(player.serverLevel(), pos, original, placed, 240);
            player.serverLevel().setBlock(pos, placed, 3);
        }
        return true;
    }

    private static boolean oliveRoot(ServerPlayer player) {
        LivingEntity target = findTarget(player, 16.0D);
        if (target == null || !isGrounded(target)) {
            noTarget(player);
            return false;
        }
        int duration = 80;
        if (target instanceof ServerPlayer targetPlayer) {
            duration = Math.max(45, 80 - Math.min(35, PlayerSkillData.get(targetPlayer, SkillType.SPEED) / 20));
        }
        TASKS.add(new RootBindTask(player.serverLevel(), player.getUUID(), target.getUUID(), duration));
        RosterJutsuFxEntity.spawnAttached(player.serverLevel(), RosterJutsuFxEntity.OLIVE_ROOT_BINDING,
                target, RosterJutsuFxEntity.BODY, duration);
        return true;
    }

    private static boolean desertMirage(ServerPlayer player) {
        for (int i = 0; i < 3; i++) MirageCloneEntity.spawn(player.serverLevel(), player, i, 120);
        player.addEffect(hidden(MobEffects.MOVEMENT_SPEED, 20, 0));
        burst(player.serverLevel(), ModParticles.MIRAGE_HEAT.get(), player.position().add(0, 1, 0), 28, 0.65D);
        return true;
    }

    private static boolean guardianGrove(ServerPlayer player) {
        Vec3 looked = lookPosition(player, 18.0D);
        BlockPos ground = findGround(player.serverLevel(), BlockPos.containing(looked));
        BlockPos base = ground.above();
        Set<BlockPos> treeBlocks = growGuardianOliveTree(player, base);
        if (treeBlocks.isEmpty()) return false;
        GuardianTask task = new GuardianTask(player.serverLevel(), player.getUUID(),
                Vec3.atBottomCenterOf(base), base, treeBlocks, player.level().getGameTime() + 400);
        TASKS.add(task);
        return true;
    }

    private static Set<BlockPos> growGuardianOliveTree(ServerPlayer player, BlockPos base) {
        ServerLevel level = player.serverLevel();
        Set<BlockPos> placed = new HashSet<>();
        BlockState verticalLog = Blocks.OAK_LOG.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        BlockState horizontalX = Blocks.OAK_LOG.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        BlockState horizontalZ = Blocks.OAK_LOG.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int y = 0; y <= 7; y++) placeTreeBlock(level, player, base.above(y), verticalLog, placed);
        for (int step = 1; step <= 3; step++) {
            placeTreeBlock(level, player, base.offset(step, 5 + step / 2, 0), horizontalX, placed);
            placeTreeBlock(level, player, base.offset(-step, 5 + step / 2, 0), horizontalX, placed);
            placeTreeBlock(level, player, base.offset(0, 5 + step / 2, step), horizontalZ, placed);
            placeTreeBlock(level, player, base.offset(0, 5 + step / 2, -step), horizontalZ, placed);
        }
        BlockPos crown = base.above(7);
        for (int x = -4; x <= 4; x++) {
            for (int y = -2; y <= 3; y++) {
                for (int z = -4; z <= 4; z++) {
                    double shape = x * x / 16.0D + z * z / 16.0D + y * y / 7.0D;
                    if (shape <= 1.15D && !(Math.abs(x) <= 1 && Math.abs(z) <= 1 && y <= 0)) {
                        placeTreeBlock(level, player, crown.offset(x, y, z), leaves, placed);
                    }
                }
            }
        }
        return placed;
    }

    private static void placeTreeBlock(ServerLevel level, ServerPlayer player, BlockPos pos,
                                       BlockState state, Set<BlockPos> placed) {
        if (!level.hasChunkAt(pos) || !level.mayInteract(player, pos)
                || (!level.getBlockState(pos).isAir() && !level.getBlockState(pos).canBeReplaced())) return;
        if (level.setBlock(pos, state, 3)) placed.add(pos.immutable());
    }

    private static boolean sanctuary(ServerPlayer player) {
        long now = player.level().getGameTime();
        long availableAt = SANCTUARY_COOLDOWNS.getOrDefault(player.getUUID(), 0L);
        if (availableAt > now) {
            player.displayClientMessage(ModText.text("message.cooldown",
                    String.format(java.util.Locale.ROOT, "%.1f", (availableAt - now) / 20.0D)), true);
            return false;
        }
        Vec3 center = player.position();
        SanctuaryTask task = new SanctuaryTask(player.serverLevel(), player.getUUID(), center,
                now + 900, 1);
        TASKS.add(task);
        SANCTUARY_COOLDOWNS.put(player.getUUID(), now + 40);
        return true;
    }

    private static boolean healingMessengers(ServerPlayer player) {
        Vec3 center = player.position();
        HealingMessengersTask task = new HealingMessengersTask(player.serverLevel(), player.getUUID(), center);
        HEALING_MESSENGERS.put(player.getUUID(), task);
        TASKS.add(task);
        return true;
    }

    private static boolean grandSanctuary(ServerPlayer player) {
        long now = player.level().getGameTime();
        long availableAt = SANCTUARY_COOLDOWNS.getOrDefault(player.getUUID(), 0L);
        if (availableAt > now) {
            player.displayClientMessage(ModText.text("message.cooldown",
                    String.format(java.util.Locale.ROOT, "%.1f", (availableAt - now) / 20.0D)), true);
            return false;
        }
        TASKS.add(new SanctuaryTask(player.serverLevel(), player.getUUID(), player.position(),
                now + 9000, 2));
        SANCTUARY_COOLDOWNS.put(player.getUUID(), now + 400);
        return true;
    }

    private static boolean supremeHealingSanctuary(ServerPlayer player) {
        long now = player.level().getGameTime();
        long availableAt = SANCTUARY_COOLDOWNS.getOrDefault(player.getUUID(), 0L);
        if (availableAt > now) {
            player.displayClientMessage(ModText.text("message.cooldown",
                    String.format(java.util.Locale.ROOT, "%.1f", (availableAt - now) / 20.0D)), true);
            return false;
        }
        TASKS.add(new SanctuaryTask(player.serverLevel(), player.getUUID(), player.position(),
                now + 90000, 3));
        SANCTUARY_COOLDOWNS.put(player.getUUID(), now + 1200);
        return true;
    }

    private static boolean qiPalm(ServerPlayer player) {
        float damage = scaledDamage(player, 8.0F);
        coneDamage(player, 5.0D, 0.66D, damage, 1.15D, null);
        ring(player.serverLevel(), ModParticles.JADE_SPARK.get(), player.position().add(horizontalLook(player).scale(1.2D)), 1.4D, 26);
        return true;
    }

    private static boolean jadeNeedles(ServerPlayer player) {
        TASKS.add(new ProjectileBurstTask(player.serverLevel(), player.getUUID(), player.level().getGameTime(),
                ProjectileBurst.JADE));
        return true;
    }

    private static boolean eightDirectionStep(ServerPlayer player) {
        Vec3 movement = player.getDeltaMovement();
        Vec3 direction = new Vec3(movement.x, 0.0D, movement.z);
        if (direction.lengthSqr() < 0.02D) direction = horizontalLook(player);
        TASKS.add(new DashTask(player.serverLevel(), player.getUUID(), direction.normalize(), 8.0D, 7));
        PROJECTILE_EVASION.put(player.getUUID(), new TimedFactor(player.level().getGameTime() + 8, 0.35F));
        RosterJutsuFxEntity.spawnAt(player.serverLevel(), RosterJutsuFxEntity.CHINA_CLOUD_SERPENT,
                player.position().add(0, -0.15D, 0), 8);
        return true;
    }

    private static boolean cloudSerpent(ServerPlayer player) {
        Vec3 center = lookPosition(player, 20.0D);
        TASKS.add(new VortexTask(player.serverLevel(), player.getUUID(), center, player.level().getGameTime() + 80));
        RosterJutsuFxEntity.spawnAt(player.serverLevel(), RosterJutsuFxEntity.CHINA_CLOUD_SERPENT, center, 80);
        return true;
    }

    private static boolean whiteTiger(ServerPlayer player) {
        TASKS.add(new TigerRoarTask(player.serverLevel(), player.getUUID(), player.level().getGameTime()));
        RosterJutsuFxEntity.spawnAttached(player.serverLevel(), RosterJutsuFxEntity.CHINA_WHITE_TIGER,
                player, RosterJutsuFxEntity.FRONT, 30);
        return true;
    }

    private static boolean azureDragon(ServerPlayer player) {
        LivingEntity target = findTarget(player, 30.0D);
        Vec3 direction = target == null ? player.getLookAngle() : target.getEyePosition().subtract(player.getEyePosition());
        ClanProjectileEntity projectile = spawnProjectile(player, direction, "azure_dragon", 0.78D,
                scaledDamage(player, 18.0F), 0.75D, target, false);
        RosterJutsuFxEntity.spawnAttached(player.serverLevel(), RosterJutsuFxEntity.CHINA_AZURE_DRAGON,
                projectile, RosterJutsuFxEntity.BODY, 100);
        return true;
    }

    private static boolean fourSymbols(ServerPlayer player) {
        TASKS.add(new FourSymbolsTask(player.serverLevel(), player.getUUID(), player.level().getGameTime()));
        return true;
    }

    private static boolean steppeWindFang(ServerPlayer player) {
        spawnProjectile(player, player.getLookAngle(), "steppe_wind_fang", 1.7D,
                scaledDamage(player, 7.0F), 0.35D, null, false);
        return true;
    }

    private static boolean nazarSeal(ServerPlayer player) {
        long now=player.level().getGameTime();long ready=NAZAR_COOLDOWNS.getOrDefault(player.getUUID(),0L);
        if(now<ready){player.displayClientMessage(ModText.text("message.heritage.nazar_cooldown",Mth.ceil((ready-now)/20.0D)),true);return false;}
        LivingEntity target = findTarget(player, 15.0D);
        if (target == null) {
            noTarget(player);
            return false;
        }
        long expires = now + 160;
        NAZAR_COOLDOWNS.put(player.getUUID(),now+1200);
        NAZAR_MARKS.put(target.getUUID(), new Mark(player.getUUID(), expires));
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0, false, false, true));
        {
            TASKS.removeIf(task -> {
                if (!(task instanceof NazarFocusTask focus) || !focus.target.equals(target.getUUID())) return false;
                focus.cleanup();
                return true;
            });
            TASKS.add(new NazarFocusTask(player.serverLevel(), player.getUUID(), target.getUUID(), expires));
        }
        player.serverLevel().sendParticles(player, ModParticles.WOLF_MARK.get(), false,
                target.getX(), target.getY() + target.getBbHeight() * 0.65D, target.getZ(),
                28, 0.42D, 0.55D, 0.42D, 0.02D);
        player.displayClientMessage(ModText.text("message.heritage.nazar_marked", target.getDisplayName()), true);
        return true;
    }

    private static boolean tulparStep(ServerPlayer player) {
        Vec3 direction = player.getLookAngle().normalize();
        TASKS.add(new DashTask(player.serverLevel(), player.getUUID(), direction, 12.0D, 9));
        TULPAR_FALL_IMMUNITY.put(player.getUUID(), player.level().getGameTime() + 80);
        RosterJutsuFxEntity.spawnAttached(player.serverLevel(), RosterJutsuFxEntity.TURK_TULPAR_WINGS,
                player, RosterJutsuFxEntity.BODY, 14);
        return true;
    }

    private static boolean spiritWolves(ServerPlayer player) {
        LivingEntity target = findTarget(player, 24.0D);
        if (target == null) {
            noTarget(player);
            return false;
        }
        Vec3 look = target.getEyePosition().subtract(player.getEyePosition()).normalize();
        Vec3 side = look.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 0.01D) side = new Vec3(1, 0, 0);
        side = side.normalize();
        for (int i = -1; i <= 1; i++) {
            Vec3 direction = look.add(side.scale(i * 0.34D)).normalize();
            ClanProjectileEntity wolf = spawnProjectile(player, direction, "spirit_wolf", 0.72D,
                    scaledDamage(player, 8.0F), 0.55D, target, i == 0);
            RosterJutsuFxEntity.spawnAttached(player.serverLevel(), RosterJutsuFxEntity.TURK_SPIRIT_WOLF,
                    wolf, RosterJutsuFxEntity.BODY, 200);
        }
        return true;
    }

    private static boolean ergenekon(ServerPlayer player) {
        Vec3 direction = horizontalLook(player);
        Vec3 origin = player.position().add(direction.scale(1.2D));
        BlockPos ground = findGround(player.serverLevel(), BlockPos.containing(origin));
        RosterJutsuFxEntity visual = RosterJutsuFxEntity.spawnAt(player.serverLevel(),
                RosterJutsuFxEntity.TURK_ERGENEKON_WOLF, Vec3.atBottomCenterOf(ground.above()), 60);
        visual.setYRot((float)Math.toDegrees(Math.atan2(-direction.x, direction.z)));
        TASKS.add(new ErgenekonWolfTask(player.serverLevel(), player.getUUID(), visual.getUUID(), direction));
        return true;
    }

    private static boolean thunderStandard(ServerPlayer player) {
        Vec3 point = Vec3.atCenterOf(findGround(player.serverLevel(), BlockPos.containing(lookPosition(player, 8.0D))).above());
        TASKS.add(new StandardTask(player.serverLevel(), player.getUUID(), point, player.level().getGameTime() + 300));
        RosterJutsuFxEntity.spawnAt(player.serverLevel(), RosterJutsuFxEntity.TURK_THUNDER_STANDARD, point, 300);
        return true;
    }

    private static boolean asena(ServerPlayer player) {
        if (player.isPassenger()) player.stopRiding();
        AsenaWolfEntity wolf = new AsenaWolfEntity(ModEntities.ASENA_WOLF.get(), player.serverLevel());
        wolf.setFormOwner(player);
        wolf.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
        if (!player.serverLevel().addFreshEntity(wolf)) {
            wolf.discard();
            return false;
        }
        AsenaTask task = new AsenaTask(player.serverLevel(), player.getUUID(), wolf.getUUID(),
                player.level().getGameTime() + 3600);
        ASENA.put(player.getUUID(), task);
        TASKS.add(task);
        player.displayClientMessage(ModText.text("message.heritage.asena_active"), true);
        return true;
    }

    private static boolean chinaDragon(ServerPlayer player) {
        ChinaCelestialDragonEntity dragon = new ChinaCelestialDragonEntity(
                ModEntities.CHINA_CELESTIAL_DRAGON.get(), player.serverLevel());
        dragon.setFormOwner(player);
        dragon.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        if (!player.serverLevel().addFreshEntity(dragon)) {
            dragon.discard();
            return false;
        }
        ChinaDragonTask task = new ChinaDragonTask(player.serverLevel(), player, dragon.getUUID(),
                player.level().getGameTime() + 3600);
        CHINA_DRAGONS.put(player.getUUID(), task);
        TASKS.add(task);
        task.enableFlight(player);
        player.displayClientMessage(ModText.text("message.heritage.china_dragon_active"), true);
        return true;
    }

    private static void deactivateAsena(ServerPlayer player) {
        AsenaTask task = ASENA.get(player.getUUID());
        if (task != null) {
            TASKS.remove(task);
            task.cleanup();
            player.displayClientMessage(ModText.text("message.heritage.asena_closed"), true);
        }
    }

    private static void deactivateChinaDragon(ServerPlayer player) {
        ChinaDragonTask task = CHINA_DRAGONS.get(player.getUUID());
        if (task != null) {
            TASKS.remove(task);
            task.cleanup();
            player.displayClientMessage(ModText.text("message.heritage.china_dragon_closed"), true);
        }
    }

    public static void handleAsenaAction(ServerPlayer player, boolean projectile) {
        AsenaTask task = ASENA.get(player.getUUID());
        if (task == null || !(player.serverLevel().getEntity(task.wolfId) instanceof AsenaWolfEntity wolf)
                || !wolf.isFormOwner(player.getUUID())) return;

        if (player.isShiftKeyDown()
                && PlayerJutsuData.getSelectedJutsu(player) == JutsuType.TURK_ASENA_CELESTIAL_WOLF) {
            deactivateAsena(player);
            return;
        }

        if (projectile) {
            if (PlayerSkillData.getChakra(player) < 400) {
                player.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
                return;
            }
            if (!wolf.beginOrbAttack() || !consumeRawChakra(player, 400)) return;
            Vec3 direction = player.getLookAngle().normalize();
            ClanProjectileEntity orb = spawnProjectile(player, direction, "asena_celestial_orb", 1.25D,
                    0.0F, 0.0D, null, false);
            orb.setPos(wolf.getX() + direction.x * 1.45D,
                    wolf.getY() + 1.3D + direction.y * 1.45D,
                    wolf.getZ() + direction.z * 1.45D);
            player.serverLevel().playSound(null, wolf.blockPosition(), SoundEvents.BEACON_POWER_SELECT,
                    SoundSource.PLAYERS, 1.15F, 1.35F);
            return;
        }

        if (!wolf.beginMeleeAttack()) return;
        Vec3 look = player.getLookAngle().normalize();
        LivingEntity target = enemies(player, wolf.position().add(look.scale(2.2D)), 3.2D).stream()
                .filter(entity -> entity.getBoundingBox().getCenter().subtract(wolf.position().add(0, 0.8D, 0))
                        .normalize().dot(look) > 0.20D)
                .min(java.util.Comparator.comparingDouble(wolf::distanceToSqr)).orElse(null);
        if (target != null) {
            target.hurt(player.damageSources().playerAttack(player), scaledDamage(player, 18.0F));
            target.knockback(0.75D, wolf.getX() - target.getX(), wolf.getZ() - target.getZ());
            burst(player.serverLevel(), ModParticles.TURK_WIND.get(), target.position().add(0, 1, 0), 18, 0.45D);
            player.serverLevel().playSound(null, target.blockPosition(), SoundEvents.WOLF_GROWL,
                    SoundSource.PLAYERS, 1.2F, 0.75F);
        }
    }

    public static void setChinaDragonBreathing(ServerPlayer player, boolean active) {
        ChinaDragonTask task = CHINA_DRAGONS.get(player.getUUID());
        if (task == null) return;
        if (active && player.isShiftKeyDown()
                && PlayerJutsuData.getSelectedJutsu(player) == JutsuType.CHINA_CELESTIAL_DRAGON_TRANSFORMATION) {
            deactivateChinaDragon(player);
            return;
        }
        task.breathing = active;
    }

    public static void tickPlayer(ServerPlayer player) {
        long now = player.level().getGameTime();
        UUID id = player.getUUID();
        cleanupMaps(now);

        Mark nazar = NAZAR_MARKS.entrySet().stream()
                .filter(entry -> entry.getValue().owner.equals(id) && entry.getValue().expires > now)
                .map(Map.Entry::getValue).findFirst().orElse(null);
        if (nazar != null && player.tickCount % 5 == 0) {
            for (Map.Entry<UUID, Mark> entry : NAZAR_MARKS.entrySet()) {
                if (!entry.getValue().owner.equals(id) || entry.getValue().expires <= now) continue;
                Entity target = player.serverLevel().getEntity(entry.getKey());
                if (target == null || target.distanceToSqr(player) > 30.0D * 30.0D) {
                    NAZAR_MARKS.remove(entry.getKey());
                    break;
                }
                player.serverLevel().sendParticles(player, ModParticles.WOLF_MARK.get(), false,
                        target.getX(), target.getY() + target.getBbHeight() + 0.3D, target.getZ(),
                        3, 0.1D, 0.1D, 0.1D, 0.0D);
            }
        }

        if (hasAmberRecall(player) && player.tickCount % 10 == 0) {
            player.serverLevel().sendParticles(ModParticles.AMBER_FRAGMENT.get(),
                    player.getX(), player.getEyeY() + 0.12D, player.getZ(),
                    1, 0.08D, 0.04D, 0.08D, 0.0D);
        }

        Mark prey = PREY_MARKS.values().stream()
                .filter(mark -> mark.owner.equals(id) && mark.expires > now).findFirst().orElse(null);
        if (prey != null) {
            Entity target = player.serverLevel().getEntity(prey.target);
            if (target != null) {
                Vec3 toward = target.position().subtract(player.position());
                Vec3 motion = player.getDeltaMovement();
                if (toward.lengthSqr() > 0.1D && motion.horizontalDistanceSqr() > 0.001D
                        && toward.normalize().dot(motion.normalize()) > 0.35D) {
                    player.setDeltaMovement(motion.add(toward.normalize().scale(0.018D)));
                    player.hasImpulse = true;
                }
                if (player.tickCount % 5 == 0) {
                    player.serverLevel().sendParticles(player, ModParticles.WOLF_MARK.get(), false,
                            target.getX(), target.getY() + target.getBbHeight() + 0.2D, target.getZ(),
                            2, 0.08D, 0.08D, 0.08D, 0.0D);
                }
            }
        }
    }

    public static void tickLevel(ServerLevel level) {
        Iterator<Task> iterator = TASKS.iterator();
        while (iterator.hasNext()) {
            Task task = iterator.next();
            if (task.level() == level && !task.tick()) {
                task.cleanup();
                iterator.remove();
            }
        }
        if (!PENDING_TASKS.isEmpty()) {
            TASKS.addAll(PENDING_TASKS);
            PENDING_TASKS.clear();
        }
        RussianMorozutonManager.tickLevel(level);
        NaraClanJutsuManager.tickLevel(level);
    }

    public static void handleLivingHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        long now = victim.level().getGameTime();

        BirchSkinTask birch = BIRCH_SKINS.get(victim.getUUID());
        if (birch != null && birch.absorb(event)) return;
        CompasGuardTask compas = COMPAS_GUARDS.get(victim.getUUID());
        if (compas != null) compas.parry(event);

        for (Task task : List.copyOf(TASKS)) {
            if (task instanceof OakguardTask guard && guard.intercept(event)) return;
            if (task instanceof CrownlessKnightTask knights && knights.intercept(event)) return;
        }

        TimedFactor reduction = DAMAGE_REDUCTION.get(victim.getUUID());
        if (reduction != null && reduction.expires > now) {
            event.setAmount(event.getAmount() * reduction.factor);
        }

        TimedFactor evasion = PROJECTILE_EVASION.get(victim.getUUID());
        if (evasion != null && evasion.expires > now && event.getSource().getDirectEntity() instanceof Projectile) {
            event.setAmount(event.getAmount() * evasion.factor);
        }

        if (victim instanceof ServerPlayer player
                && "fall".equals(event.getSource().getMsgId())
                && (TULPAR_FALL_IMMUNITY.getOrDefault(player.getUUID(), 0L) > now || ASENA.containsKey(player.getUUID()))) {
            event.setCanceled(true);
            return;
        }

        Entity causing = event.getSource().getEntity();
        if (causing instanceof ServerPlayer attacker) {
            DuendeTask duende = DUENDE_SEQUENCES.get(attacker.getUUID());
            if (duende != null) duende.onHit(event);
            TwelveBeatCourtTask court = TWELVE_BEAT_COURTS.get(attacker.getUUID());
            if (court != null) court.onHit();
        }
        if (causing instanceof ServerPlayer attacker
                && ASENA.containsKey(attacker.getUUID())
                && victim == attacker
                && event.getSource().getMsgId().contains("explosion")) {
            event.setCanceled(true);
            return;
        }
        if (causing instanceof LivingEntity attacker) {
            Mark mark = NAZAR_MARKS.get(attacker.getUUID());
            if (mark != null && mark.expires > now) {
                event.setAmount(event.getAmount() * 0.90F);
                ServerPlayer owner = attacker.getServer() == null ? null
                        : attacker.getServer().getPlayerList().getPlayer(mark.owner);
                if (owner != null && owner.serverLevel() == attacker.level()) {
                    owner.serverLevel().sendParticles(owner, ModParticles.WOLF_MARK.get(), false,
                            attacker.getX(), attacker.getY() + attacker.getBbHeight() * 0.7D, attacker.getZ(),
                            8, 0.25D, 0.35D, 0.25D, 0.01D);
                }
            }
        }

        for (Task task : List.copyOf(TASKS)) {
            if (task instanceof AvalonCitadelTask citadel) citadel.protect(event);
        }

        if (causing instanceof ServerPlayer attacker && ASENA.containsKey(attacker.getUUID()) && victim != attacker) {
            if (event.getSource().getDirectEntity() == attacker) {
                burst(attacker.serverLevel(), ModParticles.TURK_WIND.get(), victim.position().add(0, 1, 0), 8, 0.3D);
            }
            PREY_MARKS.put(victim.getUUID(), new Mark(attacker.getUUID(), victim.getUUID(), now + 100));
        }

        for (Task task : TASKS) {
            if (task instanceof SanctuaryTask sanctuary) sanctuary.absorbVanillaProjectile(event);
        }
    }

    /** Stops heritage and other jutsu projectiles before their damage and secondary effects execute. */
    public static boolean absorbJutsuProjectile(AbstractJutsuProjectileEntity projectile,
                                                 LivingEntity target, float incomingDamage) {
        if (!(projectile.level() instanceof ServerLevel)) return false;
        for (Task task : TASKS) {
            if (task instanceof SanctuaryTask sanctuary
                    && sanctuary.absorbJutsuProjectile(projectile, target, incomingDamage)) {
                return true;
            }
        }
        return false;
    }

    public static double chakraRegenMultiplier(ServerPlayer player) {
        if (CHAKRA_REGEN_SUPPRESSION.getOrDefault(player.getUUID(), 0L) > player.level().getGameTime()) return 0.0D;
        if (NaraClanJutsuManager.holding(player)) return 0.0D; // otherwise regen hides the hold's drain
        double multiplier = MERIDIAN_DISRUPTION.getOrDefault(player.getUUID(), 0L) > player.level().getGameTime() ? 0.60D : 1.0D;
        for (Task task : List.copyOf(TASKS)) {
            if (task instanceof MiradorTask mirador && mirador.benefits(player)) {
                multiplier *= 1.10D;
                break;
            }
        }
        return multiplier;
    }

    public static float knockbackMultiplier(LivingEntity target) {
        TimedFactor factor = KNOCKBACK_RESISTANCE.get(target.getUUID());
        return factor != null && factor.expires > target.level().getGameTime() ? factor.factor : 1.0F;
    }

    public static void handleKnockback(LivingKnockBackEvent event) { }

    private static void notifyOffensiveCast(ServerPlayer caster, JutsuType type, int spent) {
        boolean offensive = type != JutsuType.GERMANY_AMBER_RECALL
                && type != JutsuType.RUSSIA_BIRCH_BARK_SECOND_SKIN
                && type != JutsuType.SPAIN_COMPAS_GUARD;
        TwelveBeatCourtTask court = TWELVE_BEAT_COURTS.get(caster.getUUID());
        if (offensive && court != null) court.onCast();
        for (Task task : List.copyOf(TASKS)) {
            if (task instanceof HarmonicFoundryTask foundry) foundry.observeChakra(caster, spent);
            if (task instanceof BellArrayTask bells && offensive) bells.observeCast(caster);
            if (task instanceof DeepBellTask bell && offensive) bell.observeCast(caster);
            if (task instanceof NorthernSkyLoomTask loom && offensive) loom.observeChakra(caster, spent);
        }
    }

    public static double chakraCostMultiplier(ServerPlayer player) {
        for (Task task : TASKS) {
            if (task instanceof AvalonCitadelTask citadel && citadel.benefits(player)) return 0.85D;
        }
        return 1.0D;
    }

    public static void onProjectileHit(ClanProjectileEntity projectile, LivingEntity target) {
        if (!(projectile.level() instanceof ServerLevel level) || !(projectile.getOwnerEntity() instanceof ServerPlayer owner)) return;
        long now = level.getGameTime();
        switch (projectile.variant()) {
            case "olive_leaf_1", "olive_leaf_2", "olive_leaf_3" -> {
                int hits = OLIVE_HITS.merge(target.getUUID(), 1, Integer::sum);
                if (hits >= 2) target.addEffect(hidden(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
                burst(level, ModParticles.OLIVE_IMPACT.get(), target.position().add(0, 1, 0), 10, 0.3D);
            }
            case "jade_needle" -> {
                int hits = JADE_HITS.merge(target.getUUID(), 1, Integer::sum);
                if (hits >= 3) MERIDIAN_DISRUPTION.put(target.getUUID(), now + 100);
                if (hits >= 5) target.addEffect(hidden(MobEffects.WEAKNESS, 60, 0));
                burst(level, ModParticles.JADE_SPARK.get(), target.position().add(0, 1, 0), 6, 0.2D);
            }
            case "spirit_wolf" -> {
                int hits = WOLF_HITS.merge(target.getUUID(), 1, Integer::sum);
                if (hits >= 3) target.addEffect(hidden(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                burst(level, ModParticles.WOLF_MARK.get(), target.position().add(0, 1, 0), 14, 0.45D);
            }
            case "azure_dragon" -> azureImpact(level, owner, target.position());
            case "asena_celestial_orb" -> asenaOrbImpact(level, owner, target.position());
            case "steppe_wind_fang" -> target.addEffect(hidden(MobEffects.MOVEMENT_SLOWDOWN, 20, 0));
            case "greywind_needle_1", "greywind_needle_2", "greywind_needle_3", "greywind_needle_4" -> {
                int hits = GREYWIND_HITS.merge(target.getUUID(), 1, Integer::sum);
                if (hits >= 3) target.addEffect(hidden(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
                burst(level, ModParticles.MIST_NEEDLE.get(), target.position().add(0, 1, 0), 10, 0.26D);
            }
            case "moroz_needle" -> RussianMorozutonManager.onNeedleHit(owner, target);
            default -> {
            }
        }
    }

    public static void onProjectileBlockHit(ClanProjectileEntity projectile) {
        if (projectile.level() instanceof ServerLevel level
                && projectile.getOwnerEntity() instanceof ServerPlayer owner
                && ("azure_dragon".equals(projectile.variant())
                || "asena_celestial_orb".equals(projectile.variant()))) {
            if ("azure_dragon".equals(projectile.variant())) azureImpact(level, owner, projectile.position());
            else asenaOrbImpact(level, owner, projectile.position());
        }
    }

    public static boolean isHeritageProjectile(String variant) {
        return variant.startsWith("olive_leaf") || variant.equals("healing_olive_leaf")
                || variant.equals("supreme_healing_olive_leaf") || variant.equals("jade_needle")
                || variant.equals("spirit_wolf") || variant.equals("azure_dragon")
                || variant.equals("steppe_wind_fang") || variant.equals("asena_celestial_orb")
                || variant.startsWith("greywind_needle_") || variant.equals("mistwood_arrow")
                || variant.equals("frozen_river_echo") || variant.equals("mirador_ghost")
                || variant.equals("moroz_needle");
    }

    private static void azureImpact(ServerLevel level, ServerPlayer owner, Vec3 center) {
        burst(level, ModParticles.CLAN_LIGHTNING.get(), center, 42, 1.2D);
        List<LivingEntity> targets = enemies(owner, center, 5.0D);
        int chained = 0;
        for (LivingEntity target : targets) {
            if (chained >= 3) break;
            target.hurt(owner.damageSources().playerAttack(owner),
                    scaledDamage(owner, chained == 0 ? 14.0F : 8.0F));
            target.addEffect(hidden(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
            chained++;
        }
        level.playSound(null, BlockPos.containing(center), SoundEvents.LIGHTNING_BOLT_IMPACT,
                SoundSource.PLAYERS, 1.2F, 1.05F);
    }

    private static void asenaOrbImpact(ServerLevel level, ServerPlayer owner, Vec3 center) {
        burst(level, ModParticles.CLAN_LIGHTNING.get(), center, 72, 2.1D);
        burst(level, ModParticles.TURK_WIND.get(), center, 64, 2.6D);
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z,
                10, 1.2D, 1.2D, 1.2D, 0.06D);
        level.explode(owner, center.x, center.y, center.z, 12.0F, Level.ExplosionInteraction.TNT);
    }

    public static void clearPlayer(ServerPlayer player) {
        RussianMorozutonManager.clearPlayer(player);
        NaraClanJutsuManager.clearPlayer(player);
        AburameClanJutsuManager.clearPlayer(player);
        YamanakaClanJutsuManager.clearPlayer(player);
        UUID id = player.getUUID();
        TASKS.removeIf(task -> {
            if (!task.belongs(id)) return false;
            task.cleanup();
            return true;
        });
        PENDING_TASKS.removeIf(task -> task.belongs(id));
        DAMAGE_REDUCTION.remove(id);
        PROJECTILE_EVASION.remove(id);
        KNOCKBACK_RESISTANCE.remove(id);
        MERIDIAN_DISRUPTION.remove(id);
        CHAKRA_REGEN_SUPPRESSION.remove(id);
        TULPAR_FALL_IMMUNITY.remove(id);
        ASENA.remove(id);
        CHINA_DRAGONS.remove(id);
        HEALING_MESSENGERS.remove(id);
        WHITE_HARTS.remove(id);
        SANCTUARY_COOLDOWNS.remove(id);
        TEMPO.remove(id);
        BIRCH_SKINS.remove(id);
        COMPAS_GUARDS.remove(id);
        DUENDE_SEQUENCES.remove(id);
        MIRADOR_PRISMS.remove(id);
        HARMONIC_FOUNDRIES.remove(id);
        NORTHERN_LOOMS.remove(id);
        TWELVE_BEAT_COURTS.remove(id);
        NAZAR_MARKS.entrySet().removeIf(entry -> entry.getKey().equals(id) || entry.getValue().owner.equals(id));
        PREY_MARKS.entrySet().removeIf(entry -> entry.getKey().equals(id) || entry.getValue().owner.equals(id));
    }

    public static void clear(ServerLevel level) {
        RussianMorozutonManager.clear(level);
        NaraClanJutsuManager.clear(level);
        TASKS.removeIf(task -> {
            if (task.level() != level) return false;
            task.cleanup();
            return true;
        });
        PENDING_TASKS.removeIf(task -> task.level() == level);
        ASENA.entrySet().removeIf(entry -> entry.getValue().level == level);
        CHINA_DRAGONS.entrySet().removeIf(entry -> entry.getValue().level == level);
        HEALING_MESSENGERS.entrySet().removeIf(entry -> entry.getValue().level == level);
        WHITE_HARTS.entrySet().removeIf(entry -> entry.getValue().level == level);
    }

    private static void cleanupMaps(long now) {
        DAMAGE_REDUCTION.entrySet().removeIf(entry -> entry.getValue().expires <= now);
        PROJECTILE_EVASION.entrySet().removeIf(entry -> entry.getValue().expires <= now);
        KNOCKBACK_RESISTANCE.entrySet().removeIf(entry -> entry.getValue().expires <= now);
        MERIDIAN_DISRUPTION.entrySet().removeIf(entry -> entry.getValue() <= now);
        CHAKRA_REGEN_SUPPRESSION.entrySet().removeIf(entry -> entry.getValue() <= now);
        TULPAR_FALL_IMMUNITY.entrySet().removeIf(entry -> entry.getValue() <= now);
        NAZAR_MARKS.entrySet().removeIf(entry -> entry.getValue().expires <= now);
        PREY_MARKS.entrySet().removeIf(entry -> entry.getValue().expires <= now);
        if (now % 100 == 0) {
            OLIVE_HITS.clear();
            JADE_HITS.clear();
            WOLF_HITS.clear();
            GREYWIND_HITS.clear();
        }
    }

    private static boolean isInsideOwnStandard(ServerPlayer player) {
        for (Task task : TASKS) {
            if (task instanceof StandardTask standard && standard.owner.equals(player.getUUID())
                    && standard.level == player.serverLevel() && standard.center.distanceToSqr(player.position()) <= 144.0D) {
                return true;
            }
        }
        return false;
    }

    private static ClanProjectileEntity spawnProjectile(ServerPlayer owner, Vec3 direction, String variant,
                                                         double speed, float damage, double knockback,
                                                         LivingEntity target, boolean alternate) {
        ClanProjectileEntity projectile = new ClanProjectileEntity(owner.serverLevel(), owner, direction,
                variant, speed, damage, knockback, target, alternate);
        owner.serverLevel().addFreshEntity(projectile);
        return projectile;
    }

    static LivingEntity findTarget(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(range));
        AABB search = player.getBoundingBox().expandTowards(look.scale(range)).inflate(2.0D);
        EntityHitResult hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(
                player.level(), player, eye, end, search,
                entity -> entity instanceof LivingEntity living && validEnemy(player, living), (float)(range * range));
        if (hit != null && hit.getEntity() instanceof LivingEntity living) return living;
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
                        target -> validEnemy(player, target) && player.hasLineOfSight(target))
                .stream().filter(target -> target.getEyePosition().subtract(eye).normalize().dot(look) > 0.78D)
                .min(java.util.Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
    }

    private static LivingEntity findDuelTarget(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(range));
        AABB search = player.getBoundingBox().expandTowards(look.scale(range)).inflate(2.0D);
        EntityHitResult hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(
                player.level(), player, eye, end, search,
                entity -> entity instanceof LivingEntity living && living != player
                        && living.isAlive() && !living.isSpectator(), (float)(range * range));
        if (hit != null && hit.getEntity() instanceof LivingEntity living) return living;
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(range), living -> living != player
                                && living.isAlive() && !living.isSpectator() && player.hasLineOfSight(living))
                .stream().filter(living -> {
                    Vec3 delta = living.getEyePosition().subtract(eye);
                    return delta.lengthSqr() <= range * range && delta.normalize().dot(look) > 0.60D;
                }).min(java.util.Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
    }

    static Vec3 lookPosition(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        BlockHitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
    }

    static Vec3 horizontalLook(LivingEntity entity) {
        Vec3 look = entity.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
        return horizontal.lengthSqr() < 0.001D ? new Vec3(0, 0, 1) : horizontal.normalize();
    }

    static BlockPos findGround(ServerLevel level, BlockPos origin) {
        for (int offset = 5; offset >= -12; offset--) {
            BlockPos pos = origin.offset(0, offset, 0);
            if (level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).isSolidRender(level, pos.below())) {
                return pos.below();
            }
        }
        return origin.below();
    }

    private static boolean isGrounded(LivingEntity entity) {
        BlockPos below = entity.blockPosition().below();
        return entity.onGround() || entity.level().getBlockState(below).isSolidRender(entity.level(), below);
    }

    static boolean validEnemy(ServerPlayer owner, LivingEntity target) {
        return target != owner && target.isAlive() && !target.isSpectator() && !isAlly(owner, target);
    }

    static boolean isAlly(ServerPlayer owner, LivingEntity other) {
        if (owner == other) return true;
        if (other instanceof AsenaWolfEntity wolf && wolf.isFormOwner(owner.getUUID())) return true;
        if (other instanceof Player player && owner.getTeam() != null && owner.getTeam() == player.getTeam()) return true;
        return VillageAffiliation.areProtectedAllies(owner.serverLevel(), owner, other);
    }

    static List<LivingEntity> enemies(ServerPlayer owner, Vec3 center, double radius) {
        return owner.serverLevel().getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius), target -> validEnemy(owner, target));
    }

    private static void coneDamage(ServerPlayer owner, double range, double dotLimit, float damage,
                                   double knockback, net.minecraft.world.effect.MobEffect effect) {
        Vec3 look = owner.getLookAngle().normalize();
        for (LivingEntity target : owner.serverLevel().getEntitiesOfClass(LivingEntity.class,
                owner.getBoundingBox().expandTowards(look.scale(range)).inflate(range * 0.55D),
                entity -> validEnemy(owner, entity))) {
            Vec3 delta = target.getBoundingBox().getCenter().subtract(owner.getEyePosition());
            double distance = delta.length();
            if (distance > range || distance < 0.01D || delta.normalize().dot(look) < dotLimit) continue;
            float falloff = (float)Mth.clamp(1.15D - distance / (range * 1.8D), 0.5D, 1.0D);
            target.hurt(owner.damageSources().playerAttack(owner), damage * falloff);
            target.setDeltaMovement(target.getDeltaMovement().add(look.scale(knockback * falloff)).add(0, 0.15D, 0));
            target.hasImpulse = true;
            if (effect != null) target.addEffect(hidden(effect, 60, 0));
        }
    }

    private static double ninjutsuPower(ServerPlayer player) {
        int ninjutsu = Math.max(0, PlayerSkillData.get(player, SkillType.NINJUTSU));
        if (ninjutsu <= 100) return ninjutsu / 100.0D;
        if (ninjutsu < 200) return 1.0D + (ninjutsu - 100) / 500.0D;
        return Math.min(3.0D, 1.0D + ninjutsu / 1000.0D);
    }

    static float scaledDamage(ServerPlayer player, float baseDamage) {
        return (float)(baseDamage * ninjutsuPower(player));
    }

    private static double germanFoundryMultiplier(ServerPlayer player) {
        HarmonicFoundryTask foundry = HARMONIC_FOUNDRIES.get(player.getUUID());
        return foundry != null && foundry.active() ? 3.0D : 1.0D;
    }

    private static MobEffectInstance hidden(net.minecraft.world.effect.MobEffect effect, int duration, int amplifier) {
        return new MobEffectInstance(effect, duration, amplifier, false, false, false);
    }

    private static void setSpeedModifier(LivingEntity entity, UUID id, String name, double amount) {
        AttributeInstance speed=entity.getAttribute(Attributes.MOVEMENT_SPEED);if(speed==null)return;
        AttributeModifier old=speed.getModifier(id);if(old!=null)speed.removeModifier(old);
        speed.addTransientModifier(new AttributeModifier(id,name,amount,AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    private static void clearSpeedModifier(ServerLevel level, UUID entityId, UUID modifierId) {
        Entity entity=level.getEntity(entityId);if(!(entity instanceof LivingEntity living))return;
        AttributeInstance speed=living.getAttribute(Attributes.MOVEMENT_SPEED);if(speed==null)return;
        AttributeModifier old=speed.getModifier(modifierId);if(old!=null)speed.removeModifier(old);
    }

    static void noTarget(ServerPlayer player) {
        player.displayClientMessage(ModText.text("message.no_valid_target"), true);
    }

    private static void burst(ServerLevel level, ParticleOptions particle, Vec3 center, int count, double spread) {
        level.sendParticles(particle, center.x, center.y, center.z, count, spread, spread, spread, 0.035D);
    }

    private static void ring(ServerLevel level, ParticleOptions particle, Vec3 center, double radius, int count) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0D * i / count;
            level.sendParticles(particle, center.x + Math.cos(angle) * radius, center.y + 0.1D,
                    center.z + Math.sin(angle) * radius, 1, 0, 0, 0, 0);
        }
    }

    private static void windRing(ServerLevel level, Vec3 center, double radius, int count) {
        for (int i = 0; i < count; i++) {
            double angle = Mth.TWO_PI * i / count;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            level.sendParticles(ModParticles.WIND_STREAK.get(), x, center.y + 0.8D, z,
                    1, 0.12D, 0.45D, 0.12D, 0.02D);
        }
    }

    private static void prismRing(ServerLevel level, Vec3 center, double radius, int count) {
        for (int i = 0; i < count; i++) {
            double angle = Mth.TWO_PI * i / count;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            level.sendParticles(ModParticles.PRISM_GLINT.get(), x, center.y, z,
                    1, 0.08D, 0.08D, 0.08D, 0.0D);
        }
    }

    private static Entity projectileOwner(Entity projectile) {
        if (projectile instanceof Projectile vanilla) return vanilla.getOwner();
        if (projectile instanceof AbstractJutsuProjectileEntity jutsu) return jutsu.getOwnerEntity();
        return null;
    }

    private static boolean isProjectile(Entity entity) {
        return entity instanceof Projectile || entity instanceof AbstractJutsuProjectileEntity;
    }

    private static void discardAttachedFx(ServerLevel level, UUID owner, int effect) {
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof RosterJutsuFxEntity fx && fx.effect() == effect) {
                Entity linked = fx.linkedEntity();
                if (linked != null && linked.getUUID().equals(owner)) fx.discard();
            }
        }
    }

    private static double segmentDistance(Vec3 point, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double length = ab.lengthSqr();
        if (length < 1.0E-5D) return point.distanceTo(a);
        double t = Mth.clamp(point.subtract(a).dot(ab) / length, 0.0D, 1.0D);
        return point.distanceTo(a.add(ab.scale(t)));
    }

    private abstract static class OwnedTask implements Task {
        final ServerLevel level;
        final UUID owner;
        final long expires;
        OwnedTask(ServerPlayer owner, long expires) {
            this.level = owner.serverLevel(); this.owner = owner.getUUID(); this.expires = expires;
        }
        @Override public ServerLevel level() { return level; }
        @Override public boolean belongs(UUID player) { return owner.equals(player); }
        ServerPlayer caster() { return level.getServer().getPlayerList().getPlayer(owner); }
        boolean active() { ServerPlayer player = caster(); return player != null && player.isAlive() && level.getGameTime() < expires; }
    }

    private static final class GroundnoteTask extends OwnedTask {
        private final Vec3 start, direction;
        private final double multiplier;
        private final Set<UUID> hit = new HashSet<>();
        private int step;
        GroundnoteTask(ServerPlayer owner,double multiplier,long started){super(owner,started+(long)(18*multiplier));this.multiplier=multiplier;start=owner.position();direction=horizontalLook(owner);}
        @Override public boolean tick() {
            ServerPlayer caster=caster();if(caster==null||!caster.isAlive()||step>(int)(10*multiplier))return false;
            Vec3 raw=start.add(direction.scale(step+1)); BlockPos ground=findGround(level,BlockPos.containing(raw));
            if(Math.abs(ground.getY()+1-raw.y)>1.4D)return false;
            Vec3 point=Vec3.atBottomCenterOf(ground.above());ring(level,ModParticles.RESONANCE_RING.get(),point,0.7D*multiplier,10);
            for(LivingEntity target:enemies(caster,point,1.25D*multiplier))if(hit.add(target.getUUID())){
                float damage=scaledDamage(caster,(float)((target.isSprinting()?7.5F:6.0F)*multiplier));target.hurt(caster.damageSources().playerAttack(caster),damage);
                target.setDeltaMovement(target.getDeltaMovement().scale(0.25D).add(0,0.18D*multiplier,0));target.hasImpulse=true;
            }
            step++;return step<=(int)(10*multiplier);
        }
    }

    private static final class HarmonicLatticeTask extends OwnedTask {
        private final Vec3[] nodes=new Vec3[3];
        private final Vec3 center;
        private final double radius;
        private final Map<UUID,Vec3> last=new HashMap<>();
        private final Set<UUID> trapped=new HashSet<>();
        HarmonicLatticeTask(ServerPlayer owner,Vec3 center,double radius,long expires){super(owner,expires);this.center=center;this.radius=radius;for(int i=0;i<3;i++){double a=i*Math.PI*2/3;nodes[i]=center.add(Math.cos(a)*radius,0.1,Math.sin(a)*radius);}}
        @Override public boolean tick(){ServerPlayer caster=caster();if(caster==null||!caster.isAlive()||level.getGameTime()>=expires)return false;
            long now=level.getGameTime();if(now%4==0)for(int i=0;i<3;i++){ring(level,ModParticles.RESONANCE_SPARK.get(),nodes[i],0.35D,6);for(int j=0;j<8;j++){double t=j/7D;Vec3 p=nodes[i].lerp(nodes[(i+1)%3],t);level.sendParticles(ModParticles.RESONANCE_RING.get(),p.x,p.y+0.2,p.z,1,0,0,0,0);}}
            for(LivingEntity target:enemies(caster,center,radius+2D)){Vec3 current=target.position();last.put(target.getUUID(),current);Vec3 horizontalOut=current.subtract(center).multiply(1,0,1);double horizontal=horizontalOut.length();double vertical=Math.abs(current.y-center.y);if(horizontal<=radius&&vertical<=radius)trapped.add(target.getUUID());if(trapped.contains(target.getUUID())&&(horizontal>radius*.86D||vertical>radius*.86D)){Vec3 boundary=horizontalOut.lengthSqr()<.001D?center:center.add(horizontalOut.normalize().scale(Math.min(horizontal,radius*.84D)));double y=Mth.clamp(current.y,center.y-radius*.84D,center.y+radius*.84D);target.teleportTo(boundary.x,y,boundary.z);Vec3 inward=center.subtract(current).normalize();target.setDeltaMovement(target.getDeltaMovement().scale(.35D).add(inward.scale(.16D)));target.hasImpulse=true;}}
            return true;}
    }

    private static final class ClockheartTask extends OwnedTask {
        final Vec3 center;final double radius,pull;
        ClockheartTask(ServerPlayer owner,Vec3 center,double radius,double pull,long expires){super(owner,expires);this.center=center;this.radius=radius;this.pull=pull;}
        @Override public boolean tick(){if(!active())return false;ServerPlayer p=caster();if(p==null)return false;long now=level.getGameTime();if(now%3==0)ring(level,ModParticles.RESONANCE_RING.get(),center,radius,20);for(LivingEntity target:enemies(p,center,radius)){Vec3 toward=center.subtract(target.position()).multiply(1,0,1);if(toward.lengthSqr()>.2D){double distance=Math.sqrt(toward.lengthSqr());double strength=pull*(.75D+1.25D*(1D-Mth.clamp(distance/radius,0D,1D)));Vec3 motion=target.getDeltaMovement();target.setDeltaMovement(motion.x*.94D+toward.normalize().x*strength,motion.y,motion.z*.94D+toward.normalize().z*strength);target.hasImpulse=true;}}return true;}
    }

    private static final class BellArrayTask extends OwnedTask {
        final Vec3 center; final Map<UUID,Vec3> previous=new HashMap<>(); final Map<UUID,Integer> noise=new HashMap<>();
        final double multiplier;
        BellArrayTask(ServerPlayer owner,Vec3 center,double multiplier,long expires){super(owner,expires);this.center=center;this.multiplier=multiplier;}
        void observeCast(ServerPlayer player){if(player.position().distanceToSqr(center)<=100*multiplier*multiplier&&!isAlly(caster(),player))noise.merge(player.getUUID(),3,Integer::sum);}
        @Override public boolean tick() {
            ServerPlayer caster=caster();
            if(caster==null||!caster.isAlive()||level.getGameTime()>=expires)return false;
            long now=level.getGameTime();
            if(now%20==0) {
                for(int i=0;i<5;i++) {
                    double a=i*Math.PI*2/5;
                    Vec3 bell=center.add(Math.cos(a)*8*multiplier,1,Math.sin(a)*8*multiplier);
                    ring(level,ModParticles.AMBER_FRAGMENT.get(),bell,.65*multiplier,12);
                    for(ServerPlayer listener:level.getEntitiesOfClass(ServerPlayer.class,
                            new AABB(bell,bell).inflate(10),ServerPlayer::isAlive)) {
                        double distance=Math.sqrt(listener.distanceToSqr(bell));
                        float attenuation=(float)Math.max(.6D,1D-.2D*Math.floor(distance/5D));
                        float volume=isAlly(caster,listener)?attenuation*.1F:attenuation*4F;
                        listener.playNotifySound(ModSounds.BLACK_FOREST_BELL.get(),SoundSource.PLAYERS,volume,.82F);
                    }
                    for(LivingEntity target:enemies(caster,bell,10)) {
                        target.hurt(caster.damageSources().playerAttack(caster),
                                scaledDamage(caster,(float)(4*multiplier)));
                        CHAKRA_REGEN_SUPPRESSION.put(target.getUUID(),now+(long)(40*multiplier));
                    }
                }
            }
            if(now%5==0) {
                for(LivingEntity e:enemies(caster,center,18*multiplier)) {
                    Vec3 old=previous.put(e.getUUID(),e.position());
                    if(old!=null&&(e.isSprinting()||e.position().distanceToSqr(old)>.8||!e.onGround())) {
                        int score=noise.merge(e.getUUID(),1,Integer::sum);
                        if(score>=5) {
                            e.hurt(caster.damageSources().playerAttack(caster),
                                    scaledDamage(caster,(float)(12*multiplier)));
                            CHAKRA_REGEN_SUPPRESSION.put(e.getUUID(),now+(long)(80*multiplier));
                            e.setDeltaMovement(e.getDeltaMovement().add(
                                    (level.random.nextDouble()-.5)*.25*multiplier,0,
                                    (level.random.nextDouble()-.5)*.25*multiplier));
                            noise.put(e.getUUID(),0);
                        }
                    }
                }
            }
            return true;
        }
    }

    private static final class HarmonicFoundryTask extends OwnedTask {
        HarmonicFoundryTask(ServerPlayer owner,long expires){super(owner,expires);}
        void observeChakra(ServerPlayer user,int spent){ }
        boolean recast(ServerPlayer player){return true;}
        @Override public boolean tick(){if(!active())return false;ServerPlayer p=caster();if(p==null)return false;long now=level.getGameTime();if(now%20==0&&!consumeRawChakra(p,40))return false;if(now%2==0){double a=now*.18D;for(int i=0;i<6;i++){double angle=a+i*Math.PI/3D;double radius=1.0D+(i%2)*.55D;Vec3 star=p.position().add(Math.cos(angle)*radius,.35D+(i%3)*.7D,Math.sin(angle)*radius);level.sendParticles(ModParticles.RESONANCE_SPARK.get(),star.x,star.y,star.z,2,.04,.04,.04,0);}}return true;}
        @Override public void cleanup(){HARMONIC_FOUNDRIES.remove(owner,this);}
    }

    private static final class RimeglassTask extends OwnedTask {
        final Vec3 center;final Map<UUID,Integer> hits=new HashMap<>();final long started;int wave;
        RimeglassTask(ServerPlayer owner,Vec3 center,long started){super(owner,started+38);this.center=center;this.started=started;}
        @Override public boolean tick(){ServerPlayer p=caster();if(p==null||!p.isAlive())return false;long age=level.getGameTime()-started;if(age<16){ring(level,ModParticles.FROST_MOTE.get(),center,1.6,14);return true;}if(wave<6&&age>=16+wave*3){double a=(wave*2.399963D);Vec3 shard=center.add(Math.cos(a)*1.5,4,Math.sin(a)*1.5);for(int i=0;i<7;i++)level.sendParticles(ModParticles.RIMEGLASS_SHARD.get(),shard.x,shard.y-i*.65,shard.z,2,.08,.08,.08,0);Vec3 hit=shard.add(0,-4,0);for(LivingEntity target:enemies(p,hit,1.6))if(hits.merge(target.getUUID(),1,Integer::sum)<=2){target.hurt(p.damageSources().playerAttack(p),scaledDamage(p,7));target.addEffect(hidden(MobEffects.MOVEMENT_SLOWDOWN,40,0));}wave++;}return wave<6||age<36;}
    }

    private static final class BirchSkinTask extends OwnedTask {
        boolean used;
        BirchSkinTask(ServerPlayer owner,long expires){super(owner,expires);}
        boolean absorb(LivingHurtEvent event){if(used||!active()||event.getAmount()<3)return false;used=true;event.setAmount(event.getAmount()*.75F);ServerPlayer p=caster();if(p!=null)PlayerSkillData.restoreChakra(p,Mth.clamp(Mth.ceil(event.getAmount()),8,12));burst(level,ModParticles.FROST_MOTE.get(),event.getEntity().position().add(0,1,0),25,.5);return false;}
        @Override public boolean tick(){return active()&&!used;}
        @Override public void cleanup(){BIRCH_SKINS.remove(owner,this);}
    }

    private static final class DeepBellTask extends OwnedTask {
        final Vec3 center;final long started;final Set<UUID> casted=new HashSet<>();int ringIndex;
        DeepBellTask(ServerPlayer owner,Vec3 center,long started){super(owner,started+105);this.center=center;this.started=started;}
        void observeCast(ServerPlayer p){if(p.position().distanceToSqr(center)<=64)casted.add(p.getUUID());}
        @Override public boolean tick(){ServerPlayer p=caster();if(p==null||!p.isAlive())return false;long age=level.getGameTime()-started;if(ringIndex<3&&age>=ringIndex*40){ringIndex++;ring(level,ModParticles.FROST_MOTE.get(),center,4,30);for(LivingEntity e:enemies(p,center,5)){if(ringIndex==1&&e.isSprinting())e.addEffect(hidden(MobEffects.MOVEMENT_SLOWDOWN,30,0));else if(ringIndex==2&&!e.onGround()){Vec3 m=e.getDeltaMovement();e.setDeltaMovement(m.x,Math.min(-.45,m.y),m.z);}else if(ringIndex==3&&casted.contains(e.getUUID()))CHAKRA_REGEN_SUPPRESSION.put(e.getUUID(),level.getGameTime()+60);}}return level.getGameTime()<expires;}
    }

    private static final class AuroraRailTask extends OwnedTask {
        final Vec3 origin,dir,right;
        AuroraRailTask(ServerPlayer owner,Vec3 origin,Vec3 dir,long expires){super(owner,expires);this.origin=origin;this.dir=dir;this.right=new Vec3(-dir.z,0,dir.x);}
        @Override public boolean tick(){ServerPlayer p=caster();if(p==null||!p.isAlive()||level.getGameTime()>=expires)return false;for(int i=0;i<15;i++){Vec3 q=origin.add(dir.scale(i));level.sendParticles(ModParticles.AURORA_FRAGMENT.get(),q.x,q.y+1,q.z,1,.5,.3,.5,0);}AABB area=new AABB(origin,origin.add(dir.scale(14))).inflate(2.2,2,2.2);for(LivingEntity e:level.getEntitiesOfClass(LivingEntity.class,area,LivingEntity::isAlive)){double along=e.position().subtract(origin).dot(dir),side=Math.abs(e.position().subtract(origin).dot(right));if(along<0||along>14||side>2.2)continue;Vec3 m=e.getDeltaMovement();if(isAlly(p,e)&&m.dot(dir)>0)e.setDeltaMovement(m.add(dir.scale(.045)));else if(!isAlly(p,e))e.setDeltaMovement(m.add(right.scale(.025*Math.signum(e.position().subtract(origin).dot(right)))));e.hasImpulse=true;}return true;}
    }

    private static final class WhiteSilenceTask extends OwnedTask {
        final Vec3 center;final Map<UUID,Vec3> slowed=new HashMap<>();
        WhiteSilenceTask(ServerPlayer owner,Vec3 center,long expires){super(owner,expires);this.center=center;}
        @Override public boolean tick(){ServerPlayer p=caster();if(p==null||!p.isAlive()||level.getGameTime()>=expires)return false;ring(level,ModParticles.FROST_MOTE.get(),center,8,32);for(Entity e:level.getAllEntities()){if(!isProjectile(e))continue;Entity source=projectileOwner(e);boolean hostile=source==null||!(source instanceof LivingEntity l)||!isAlly(p,l);if(!hostile)continue;double d=e.position().distanceToSqr(center);if(d<=64&&slowed.putIfAbsent(e.getUUID(),e.getDeltaMovement())==null)e.setDeltaMovement(e.getDeltaMovement().scale(.48));else if(d>64&&slowed.containsKey(e.getUUID())){e.setDeltaMovement(e.getDeltaMovement().lerp(slowed.remove(e.getUUID()),.35));}}return true;}
        @Override public void cleanup(){for(Map.Entry<UUID,Vec3> entry:slowed.entrySet()){Entity e=level.getEntity(entry.getKey());if(e!=null)e.setDeltaMovement(entry.getValue());}}
    }

    private static final class FrozenRiverTask extends OwnedTask {
        final Vec3 center,normal;final Set<UUID> seen=new HashSet<>();final List<Vec3> memory=new ArrayList<>();
        FrozenRiverTask(ServerPlayer owner,Vec3 center,Vec3 normal,long expires){super(owner,expires);this.center=center;this.normal=normal;}
        @Override public boolean tick(){ServerPlayer p=caster();if(p==null||!p.isAlive()||level.getGameTime()>=expires)return false;ring(level,ModParticles.RIMEGLASS_SHARD.get(),center,3.5,24);for(Entity e:level.getAllEntities())if(isProjectile(e)&&seen.size()<12&&e.position().distanceToSqr(center)<16&&Math.abs(e.position().subtract(center).dot(normal))<.7&&seen.add(e.getUUID()))memory.add(e.getDeltaMovement());return true;}
        @Override public void cleanup(){ServerPlayer p=caster();if(p==null)return;for(Vec3 motion:memory)spawnProjectile(p,motion.reverse(),"frozen_river_echo",1.5,scaledDamage(p,6),.2,null,false);}
    }

    private static final class NorthernSkyLoomTask extends OwnedTask {
        int motion,chakra,impact;final Map<UUID,Vec3> prior=new HashMap<>();
        NorthernSkyLoomTask(ServerPlayer owner,long expires){super(owner,expires);}
        void observeChakra(ServerPlayer user,int spent){ServerPlayer p=caster();if(p!=null&&!isAlly(p,user)&&p.distanceToSqr(user)<225)chakra+=Math.min(8,spent/20+1);}
        boolean cut(ServerPlayer p){for(LivingEntity e:enemies(p,p.position(),15)){ring(level,ModParticles.RIMEGLASS_SHARD.get(),e.position(),1.2,14);e.hurt(p.damageSources().playerAttack(p),scaledDamage(p,10+Math.min(12,(motion+chakra+impact)/10F)));}p.addEffect(hidden(MobEffects.WEAKNESS,100,0));CHAKRA_REGEN_SUPPRESSION.put(owner,level.getGameTime()+100);expiresNow=true;return true;}
        boolean expiresNow;
        @Override public boolean tick(){ServerPlayer p=caster();if(expiresNow||p==null||!p.isAlive()||level.getGameTime()>=expires)return false;long now=level.getGameTime();if(now%20==0&&!consumeRawChakra(p,5))return false;burst(level,ModParticles.AURORA_FRAGMENT.get(),p.position().add(0,5,0),10,3);for(LivingEntity e:enemies(p,p.position(),15)){Vec3 old=prior.put(e.getUUID(),e.position());if(old!=null)motion+=Math.min(3,(int)(e.position().distanceTo(old)*3));}if(now%120==0){if(motion>=chakra&&motion>=impact){for(LivingEntity e:enemies(p,p.position(),15))e.addEffect(hidden(MobEffects.MOVEMENT_SLOWDOWN,14,1));}else if(chakra>=impact){for(LivingEntity e:enemies(p,p.position(),15))if(e.getHealth()<e.getMaxHealth()*.5)CHAKRA_REGEN_SUPPRESSION.put(e.getUUID(),now+60);}else DAMAGE_REDUCTION.put(owner,new TimedFactor(now+40,.7F));motion=chakra=impact=0;}return true;}
        @Override public void cleanup(){NORTHERN_LOOMS.remove(owner,this);discardAttachedFx(level,owner,RosterJutsuFxEntity.RUSSIA_SKY_LOOM);}
    }

    private static final class FaultLineTask extends OwnedTask {
        final Vec3 start,dir;final long begun;final Map<UUID,Integer> hits=new HashMap<>();final int scale;int phase;
        FaultLineTask(ServerPlayer owner,long begun,int scale){super(owner,begun+Math.max(35,35L*scale));this.begun=begun;this.scale=scale;start=owner.position();dir=horizontalLook(owner);}
        @Override public boolean tick(){ServerPlayer p=caster();if(p==null||!p.isAlive())return false;long age=level.getGameTime()-begun;if(age<14){for(int i=scale;i<=18*scale;i+=scale)ring(level,ModParticles.MOSAIC_SPARK.get(),crackPoint(i),.55*scale,Math.min(24,6*scale));return true;}if(phase<18*scale&&age>=14+phase){int i=++phase;Vec3 q=crackPoint(i);carveCrack(p,q,i);for(LivingEntity e:enemies(p,q,2.5D*scale))if(hits.merge(e.getUUID(),1,Integer::sum)<=2){e.hurt(p.damageSources().playerAttack(p),scaledDamage(p,7.0F*scale));e.setDeltaMovement(e.getDeltaMovement().add(0,.48D*scale,0));}burst(level,ModParticles.MOSAIC_SPARK.get(),q,Math.min(80,20*scale),.75D*scale);}return phase<18*scale;}
        private Vec3 crackPoint(int step){Vec3 side=new Vec3(-dir.z,0,dir.x);double jag=(step%4==0?.55:step%4==2?-.45:0);return start.add(dir.scale(step)).add(side.scale(jag));}
        private void carveCrack(ServerPlayer caster,Vec3 point,int step){BlockPos top=findGround(level,BlockPos.containing(point));Vec3 side=new Vec3(-dir.z,0,dir.x);int surfaceHalf=(step%4==0?2:1)*scale;for(int depth=0;depth<5*scale;depth++){int half=Math.max(0,surfaceHalf-(depth/2));for(int lateral=-half;lateral<=half;lateral++){BlockPos pos=BlockPos.containing(Vec3.atCenterOf(top.below(depth)).add(side.scale(lateral)));BlockState state=level.getBlockState(pos);if(state.isAir()||state.hasBlockEntity()||state.getDestroySpeed(level,pos)<0||!level.mayInteract(caster,pos)||!ShinobiTerrainProtection.canDamage(level,pos))continue;level.destroyBlock(pos,false,caster);}}}
    }

    private static final class CompasGuardTask extends OwnedTask {
        boolean used;CompasGuardTask(ServerPlayer owner,long expires){super(owner,expires);}
        void parry(LivingHurtEvent event){if(used||!active())return;Entity direct=event.getSource().getDirectEntity();if(direct==null)return;used=true;event.setAmount(event.getAmount()*.3F);TEMPO.merge(owner,1,(a,b)->Math.min(5,a+b));burst(level,ModParticles.PRISM_GLINT.get(),event.getEntity().position().add(0,1,0),20,.4);}
        @Override public boolean tick(){return active()&&!used;}
        @Override public void cleanup(){COMPAS_GUARDS.remove(owner,this);}
    }

    private static final class LevanteTask extends OwnedTask {
        final Vec3 center,forward,right;
        LevanteTask(ServerPlayer owner,Vec3 center,Vec3 forward,long expires){super(owner,expires);this.center=center;this.forward=forward;this.right=new Vec3(-forward.z,0,forward.x);}
        @Override public boolean tick(){ServerPlayer p=caster();if(p==null||!p.isAlive()||level.getGameTime()>=expires)return false;for(int x=-6;x<=6;x++)for(int y=0;y<=8;y+=2){Vec3 q=center.add(right.scale(x)).add(0,y,0);level.sendParticles(ModParticles.WIND_STREAK.get(),q.x,q.y,q.z,1,.25,.25,.25,0);}AABB area=new AABB(center.add(-8,-1,-8),center.add(8,9,8));for(Entity e:level.getEntities(p,area,e->isProjectile(e)||e instanceof LivingEntity)){Vec3 rel=e.position().subtract(center);double side=Math.abs(rel.dot(right)),depth=Math.abs(rel.dot(forward));if(side>6.0D||depth>2.0D||rel.y<0||rel.y>8.0D)continue;Vec3 m=e.getDeltaMovement();if(isProjectile(e))e.setDeltaMovement(m.x*.35,Math.max(.425,Math.abs(m.y)+.275),m.z*.35);else if(e instanceof LivingEntity living&&!isAlly(p,living))e.setDeltaMovement(m.x*.35,Math.max(.625,m.y+.625),m.z*.35);e.hasImpulse=true;}return true;}
    }

    private static final class RoseWindowTask extends OwnedTask {
        RoseWindowTask(ServerPlayer owner,long expires){super(owner,expires);}
        @Override public boolean tick(){ServerPlayer p=caster();if(p==null||!p.isAlive()||level.getGameTime()>=expires)return false;Vec3 center=p.position();for(int layer=0;layer<3;layer++)ring(level,ModParticles.BLUE_TENKETSU_DOT.get(),center.add(0,layer*.85,0),5.0D-layer*.35,32);for(Entity e:level.getEntities(p,p.getBoundingBox().inflate(5.5D),e->isProjectile(e)||e instanceof LivingEntity)){double d=e.position().distanceTo(center);if(d<4.0||d>5.7)continue;Vec3 m=e.getDeltaMovement();if(isProjectile(e))e.setDeltaMovement(-m.x*.45,Math.max(.35,Math.abs(m.y)+.175),-m.z*.45);else if(e instanceof LivingEntity living&&!isAlly(p,living))e.setDeltaMovement(m.x*.4,m.y+.675D,m.z*.4);e.hasImpulse=true;}return true;}
    }

    private static final class DuendeTask extends OwnedTask {
        int stage;long last;
        DuendeTask(ServerPlayer owner,long expires){super(owner,expires);}
        void onHit(LivingHurtEvent event){long now=level.getGameTime();if(stage==0){stage=1;last=now;event.setAmount(event.getAmount()*1.05F);}else if(stage==1&&now-last>=6&&now-last<=16){stage=2;last=now;ServerPlayer p=caster();if(p!=null)p.setDeltaMovement(p.getDeltaMovement().add(horizontalLook(p).scale(1.5)));event.setAmount(event.getAmount()*1.25F);}else if(stage==2&&now-last>=7&&now-last<=18){stage=3;event.setAmount(event.getAmount()*1.55F);LivingEntity target=event.getEntity();target.setDeltaMovement(target.getDeltaMovement().add(0,.5,0));TEMPO.put(owner,Math.max(0,TEMPO.getOrDefault(owner,0)-3));}else{stage=-1;}}
        @Override public boolean tick(){return active()&&stage>=0&&stage<3;}
        @Override public void cleanup(){DUENDE_SEQUENCES.remove(owner,this);}
    }

    private static final class MiradorTask extends OwnedTask {
        final Vec3 center;final UUID prism;
        MiradorTask(ServerPlayer owner,Vec3 center,UUID prism){super(owner,Long.MAX_VALUE);this.center=center;this.prism=prism;}
        boolean benefits(ServerPlayer player){ServerPlayer p=caster();return p!=null&&p.level()==player.level()&&isAlly(p,player)&&center.distanceToSqr(player.position())<=144.0D;}
        @Override public boolean tick(){ServerPlayer p=caster();Entity marker=level.getEntity(prism);if(p==null||!p.isAlive()||marker==null)return false;if(p.tickCount%20==0){int drain=Math.max(1,Mth.ceil(PlayerSkillData.getMaxChakra(p)*.03D));if(!consumeRawChakra(p,drain))return false;}ring(level,ModParticles.PRISM_GLINT.get(),center.add(0,1,0),2.2,20);return true;}
        @Override public void cleanup(){MIRADOR_PRISMS.remove(owner,this);Entity marker=level.getEntity(prism);if(marker!=null)marker.discard();}
    }

    private static final class TwelveBeatCourtTask extends OwnedTask {
        final UUID targetId;final Vec3 returnPoint;final BlockPos arenaCenter;final Map<BlockPos,BlockState> replaced=new HashMap<>();boolean restored;
        TwelveBeatCourtTask(ServerPlayer owner,LivingEntity target,long expires){super(owner,expires);targetId=target.getUUID();returnPoint=owner.position();int y=Math.min(owner.getBlockY()+70,level.getMaxBuildHeight()-6);arenaCenter=new BlockPos(owner.getBlockX(),y,owner.getBlockZ());}
        boolean build(){ServerPlayer p=caster();Entity target=level.getEntity(targetId);if(p==null||!(target instanceof LivingEntity living))return false;for(int x=-7;x<=7;x++)for(int z=-7;z<=7;z++)for(int y=0;y<5;y++){BlockPos pos=arenaCenter.offset(x,y,z);if(!level.hasChunkAt(pos)||level.getBlockEntity(pos)!=null)return false;replaced.put(pos,level.getBlockState(pos));}for(Map.Entry<BlockPos,BlockState> entry:replaced.entrySet()){BlockPos pos=entry.getKey();int x=pos.getX()-arenaCenter.getX(),y=pos.getY()-arenaCenter.getY(),z=pos.getZ()-arenaCenter.getZ();boolean wall=Math.abs(x)==7||Math.abs(z)==7||y==0||y==4;level.setBlock(pos,wall?Blocks.BEDROCK.defaultBlockState():Blocks.AIR.defaultBlockState(),3);}Vec3 first=Vec3.atBottomCenterOf(arenaCenter.offset(-3,1,0));Vec3 second=Vec3.atBottomCenterOf(arenaCenter.offset(3,1,0));p.teleportTo(first.x,first.y,first.z);living.teleportTo(second.x,second.y,second.z);return true;}
        void onHit(){}
        void onCast(){}
        boolean finalCadence(ServerPlayer p){return true;}
        @Override public boolean tick(){ServerPlayer p=caster();Entity rawTarget=level.getEntity(targetId);LivingEntity target=rawTarget instanceof LivingEntity living?living:null;if(p==null)return false;if(!p.isAlive()||(target!=null&&!target.isAlive())){teleportSurvivor(p,target);return false;}if(target==null||target.level()!=level){teleportSurvivor(p,null);return false;}if(level.getGameTime()>=expires){teleportBoth(p,target);return false;}keepInside(p);keepInside(target);return true;}
        private void keepInside(LivingEntity entity){if(entity.blockPosition().distManhattan(arenaCenter)>18)entity.teleportTo(arenaCenter.getX()+.5,arenaCenter.getY()+1,arenaCenter.getZ()+.5);}
        private void teleportSurvivor(ServerPlayer p,LivingEntity target){if(p.isAlive())p.teleportTo(returnPoint.x,returnPoint.y,returnPoint.z);if(target!=null&&target.isAlive())target.teleportTo(returnPoint.x,returnPoint.y,returnPoint.z);}
        private void teleportBoth(ServerPlayer p,LivingEntity target){p.teleportTo(returnPoint.x,returnPoint.y,returnPoint.z);target.teleportTo(returnPoint.x,returnPoint.y,returnPoint.z);}
        @Override public void cleanup(){if(!restored){restored=true;for(Map.Entry<BlockPos,BlockState> entry:replaced.entrySet())level.setBlock(entry.getKey(),entry.getValue(),3);}TWELVE_BEAT_COURTS.remove(owner,this);}
    }

    private static final class FinalCadenceTask extends OwnedTask {
        int line;final Map<UUID,Integer> hits=new HashMap<>();FinalCadenceTask(ServerPlayer p,long start){super(p,start+30);}
        @Override public boolean tick(){ServerPlayer p=caster();if(p==null||!p.isAlive()||line>=12)return false;double a=line*Math.PI*2/12;Vec3 dir=new Vec3(Math.cos(a),0,Math.sin(a));for(int i=1;i<=10;i++){Vec3 q=p.position().add(dir.scale(i));level.sendParticles(ModParticles.MOSAIC_SPARK.get(),q.x,q.y+.2,q.z,2,.1,.1,.1,0);for(LivingEntity e:enemies(p,q,.8))if(hits.merge(e.getUUID(),1,Integer::sum)<=3)e.hurt(p.damageSources().playerAttack(p),scaledDamage(p,6));}line++;return line<12;}
    }


    private interface Task {
        ServerLevel level();
        boolean tick();
        boolean belongs(UUID player);
        default void cleanup() { }
    }

    private enum ProjectileBurst { OLIVE, JADE }

    private static final class ProjectileBurstTask implements Task {
        private final ServerLevel level;
        private final UUID owner;
        private final long started;
        private final ProjectileBurst kind;
        private int fired;

        private ProjectileBurstTask(ServerLevel level, UUID owner, long started, ProjectileBurst kind) {
            this.level = level;
            this.owner = owner;
            this.started = started;
            this.kind = kind;
        }

        @Override public ServerLevel level() { return level; }
        @Override public boolean belongs(UUID player) { return owner.equals(player); }

        @Override
        public boolean tick() {
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
            if (caster == null || !caster.isAlive()) return false;
            int interval = kind == ProjectileBurst.OLIVE ? 3 : 2;
            int total = kind == ProjectileBurst.OLIVE ? 3 : 5;
            if (level.getGameTime() >= started + (long)fired * interval && fired < total) {
                LivingEntity target = findTarget(caster, kind == ProjectileBurst.OLIVE ? 14.0D : 18.0D);
                Vec3 direction = target == null ? caster.getLookAngle() : target.getEyePosition().subtract(caster.getEyePosition());
                if (kind == ProjectileBurst.OLIVE) {
                    float multiplier = fired == 0 ? 1.0F : fired == 1 ? 0.85F : 0.70F;
                    spawnProjectile(caster, direction, "olive_leaf_" + (fired + 1), 1.8D,
                            scaledDamage(caster, 7.0F * multiplier), 0.12D, null, false);
                } else {
                    spawnProjectile(caster, direction, "jade_needle", 2.0D,
                            scaledDamage(caster, 4.0F), 0.05D, null, false);
                }
                fired++;
            }
            return fired < total;
        }
    }

    private static final class RootBindTask implements Task {
        private final ServerLevel level;
        private final UUID owner;
        private final UUID target;
        private final long expires;

        private RootBindTask(ServerLevel level, UUID owner, UUID target, int duration) {
            this.level = level;
            this.owner = owner;
            this.target = target;
            this.expires = level.getGameTime() + duration;
        }

        @Override public ServerLevel level() { return level; }
        @Override public boolean belongs(UUID player) { return owner.equals(player) || target.equals(player); }

        @Override
        public boolean tick() {
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
            Entity entity = level.getEntity(target);
            if (caster == null || !(entity instanceof LivingEntity victim) || !victim.isAlive() || level.getGameTime() >= expires) return false;
            Vec3 movement = victim.getDeltaMovement();
            victim.setDeltaMovement(movement.x * 0.12D, Math.min(0.0D, movement.y), movement.z * 0.12D);
            victim.hasImpulse = true;
            if (level.getGameTime() % 20 == 0) victim.hurt(caster.damageSources().playerAttack(caster),
                    scaledDamage(caster, 2.0F));
            return true;
        }
    }

    private static final class GuardianTask implements Task {
        private final ServerLevel level;
        private final UUID owner;
        private final Vec3 center;
        private final BlockPos base;
        private final Set<BlockPos> treeBlocks;
        private final long expires;
        private GuardianTask(ServerLevel level, UUID owner, Vec3 center, BlockPos base,
                             Set<BlockPos> treeBlocks, long expires) {
            this.level = level; this.owner = owner; this.center = center; this.base = base;
            this.treeBlocks = treeBlocks; this.expires = expires;
        }
        @Override public ServerLevel level() { return level; }
        @Override public boolean belongs(UUID player) { return owner.equals(player); }
        @Override public boolean tick() {
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
            if (caster == null || !caster.isAlive() || level.getGameTime() >= expires
                    || !level.getBlockState(base).is(Blocks.OAK_LOG)) return false;
            for (ServerPlayer target : level.getEntitiesOfClass(ServerPlayer.class,
                    new AABB(center, center).inflate(10.0D), Entity::isAlive)) {
                if (target.position().distanceToSqr(center) > 100.0D) continue;
                DAMAGE_REDUCTION.put(target.getUUID(), new TimedFactor(level.getGameTime() + 12, 0.85F));
                KNOCKBACK_RESISTANCE.put(target.getUUID(), new TimedFactor(level.getGameTime() + 12, 0.25F));
                if (level.getGameTime() % 20 == 0) {
                    target.heal(1.0F + target.getMaxHealth() * 0.03F);
                }
            }
            if (level.getGameTime() % 5 == 0) {
                burst(level, ModParticles.OLIVE_LEAF.get(), center.add(0, 5.5D, 0), 7, 3.2D);
            }
            return true;
        }
    }

    private static final class HealingMessengersTask implements Task {
        private static final int CHAKRA_PER_SECOND = 40;
        private final ServerLevel level;
        private final UUID owner;
        private Vec3 center;
        private final List<UUID> sources = new ArrayList<>();

        private HealingMessengersTask(ServerLevel level, UUID owner, Vec3 center) {
            this.level = level; this.owner = owner; this.center = center;
            for (int i = 0; i < 3; i++) {
                double angle = Math.PI * 2.0D * i / 3.0D;
                RosterJutsuFxEntity source = RosterJutsuFxEntity.spawnAt(level,
                        RosterJutsuFxEntity.OLIVE_GUARDIAN_TREE,
                        center.add(Math.cos(angle) * 3.5D, 0.0D, Math.sin(angle) * 3.5D), 72000);
                source.setYRot((float)Math.toDegrees(-angle));
                sources.add(source.getUUID());
            }
        }

        @Override public ServerLevel level() { return level; }
        @Override public boolean belongs(UUID player) { return owner.equals(player); }

        @Override
        public boolean tick() {
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
            if (caster == null || !caster.isAlive()) return false;
            center = caster.position();
            for (int i = 0; i < sources.size(); i++) {
                Entity source = level.getEntity(sources.get(i));
                if (source == null) continue;
                double angle = Math.PI * 2.0D * i / Math.max(1, sources.size());
                source.setPos(center.x + Math.cos(angle) * 3.5D, center.y,
                        center.z + Math.sin(angle) * 3.5D);
                source.setYRot((float)Math.toDegrees(-angle));
            }
            long now = level.getGameTime();
            if (now % 20 == 0 && !consumeRawChakra(caster, CHAKRA_PER_SECOND)) {
                caster.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
                return false;
            }
            if (now % 5 != 0) return true;
            caster.heal(caster.getMaxHealth() * 0.02F);
            for (MobEffectInstance effect : List.copyOf(caster.getActiveEffects())) {
                if (!effect.getEffect().isBeneficial()) caster.removeEffect(effect.getEffect());
            }
            burst(level, ModParticles.OLIVE_LEAF.get(),
                    caster.position().add(0.0D, caster.getBbHeight() * 0.55D, 0.0D), 18, 0.7D);
            int sourceIndex = 0;
            for (ServerPlayer target : level.getEntitiesOfClass(ServerPlayer.class,
                    new AABB(center, center).inflate(30.0D), player -> player.isAlive() && isAlly(caster, player))) {
                if (target == caster) continue;
                if (target.position().distanceToSqr(center) > 900.0D) continue;
                Entity sourceEntity = sources.isEmpty() ? null : level.getEntity(sources.get(sourceIndex++ % sources.size()));
                Vec3 origin = sourceEntity == null ? center.add(0, 2.2D, 0)
                        : sourceEntity.position().add(0, 2.4D, 0);
                Vec3 direction = target.getBoundingBox().getCenter().subtract(origin).normalize();
                ClanProjectileEntity leaf = spawnProjectile(caster, direction, "healing_olive_leaf",
                        1.05D, 0.0F, 0.0D, target, false);
                leaf.setPos(origin.x, origin.y, origin.z);
            }
            return true;
        }

        @Override
        public void cleanup() {
            HEALING_MESSENGERS.remove(owner, this);
            for (UUID id : sources) {
                Entity source = level.getEntity(id);
                if (source != null) source.discard();
            }
            sources.clear();
        }
    }

    private static final class SanctuaryTask implements Task {
        private final ServerLevel level;
        private final UUID owner;
        private final Vec3 center;
        private final long expires;
        private final int tier;
        private final double archRadius;
        private final double barrierRadius;
        private final double protectionRadiusSqr;
        private float health;
        private final List<UUID> arches = new ArrayList<>();
        private UUID healingHerald;
        private SanctuaryTask(ServerLevel level, UUID owner, Vec3 center, long expires, int tier) {
            this.level = level; this.owner = owner; this.center = center; this.expires = expires; this.tier = tier;
            this.archRadius = tier == 3 ? 540.0D : tier == 2 ? 54.0D : 5.4D;
            this.barrierRadius = tier == 3 ? 625.0D : tier == 2 ? 62.5D : 6.25D;
            this.protectionRadiusSqr = tier == 3 ? 360000.0D : tier == 2 ? 3600.0D : 36.0D;
            this.health = tier == 3 ? 560000.0F : tier == 2 ? 56000.0F : 700.0F;
            for (int i = 0; i < 7; i++) {
                double angle = Math.PI * 2.0D * i / 7.0D;
                RosterJutsuFxEntity visual = RosterJutsuFxEntity.spawnAt(level,
                        tier == 3 ? RosterJutsuFxEntity.OLIVE_SUPREME_SANCTUARY_ARCH
                                : tier == 2 ? RosterJutsuFxEntity.OLIVE_GRAND_SANCTUARY_ARCH
                                : RosterJutsuFxEntity.OLIVE_SANCTUARY_ARCH,
                        center.add(Math.cos(angle) * archRadius, 0.0D, Math.sin(angle) * archRadius),
                        tier == 3 ? 90000 : tier == 2 ? 9000 : 900);
                visual.setYRot((float)Math.toDegrees(-angle));
                arches.add(visual.getUUID());
            }
            if (tier == 3) {
                RosterJutsuFxEntity herald = RosterJutsuFxEntity.spawnAt(level,
                        RosterJutsuFxEntity.OLIVE_SUPREME_HEALING_HERALD, center, 90000);
                healingHerald = herald.getUUID();
            }
        }
        @Override public ServerLevel level() { return level; }
        @Override public boolean belongs(UUID player) { return owner.equals(player); }
        @Override public boolean tick() {
            if (level.getGameTime() >= expires || health <= 0) return false;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
            if (caster == null || !caster.isAlive()) return false;
            int chakraPayment = tier == 3 ? 50
                    : level.getGameTime() % 20 == 0 ? tier == 2 ? 100 : 10 : 0;
            if (chakraPayment > 0 && !consumeRawChakra(caster, chakraPayment)) {
                caster.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
                return false;
            }
            absorbIncomingProjectiles();
            if (tier == 3 && level.getGameTime() % 5 == 0) healSupremeSanctuary(caster);
            int particleInterval = tier >= 2 ? 10 : 4;
            if (level.getGameTime() % particleInterval == 0) {
                ring(level, ModParticles.OLIVE_TRAIL.get(), center, archRadius + (tier >= 2 ? 2.0D : 0.2D),
                        tier == 3 ? 280 : tier == 2 ? 140 : 28);
                for (int i = 0; i < 7; i++) {
                    double fromAngle = Math.PI * 2.0D * i / 7.0D;
                    double toAngle = Math.PI * 2.0D * (i + 1) / 7.0D;
                    double linkHeight = tier == 3 ? 200.0D : tier == 2 ? 20.0D : 2.0D;
                    Vec3 from = center.add(Math.cos(fromAngle) * archRadius, linkHeight, Math.sin(fromAngle) * archRadius);
                    Vec3 to = center.add(Math.cos(toAngle) * archRadius, linkHeight, Math.sin(toAngle) * archRadius);
                    int linkSteps = tier == 3 ? 140 : tier == 2 ? 70 : 7;
                    for (int step = 1; step <= linkSteps; step++) {
                        Vec3 point = from.lerp(to, step / (double)(linkSteps + 1));
                        level.sendParticles(ModParticles.BLUE_TENKETSU_DOT.get(), point.x, point.y, point.z,
                                1, 0.025D, 0.025D, 0.025D, 0.0D);
                    }
                }
            }
            return true;
        }
        private void healSupremeSanctuary(ServerPlayer caster) {
            Vec3 origin = center.add(0.0D, 2.4D, 0.0D);
            for (Entity entity : level.getAllEntities()) {
                if (!(entity instanceof LivingEntity target) || !target.isAlive()
                        || target.position().distanceToSqr(center) > protectionRadiusSqr
                        || !isAlly(caster, target)) continue;
                Vec3 direction = target.getBoundingBox().getCenter().subtract(origin);
                if (direction.lengthSqr() < 0.0001D) direction = new Vec3(0.0D, 1.0D, 0.0D);
                ClanProjectileEntity leaf = spawnProjectile(caster, direction,
                        "supreme_healing_olive_leaf", 4.2D, 0.0F, 0.0D, target, false);
                leaf.setPos(origin.x, origin.y, origin.z);
            }
        }
        private void absorbIncomingProjectiles() {
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
            if (caster == null) return;
            for (Entity projectile : level.getAllEntities()) {
                if (!isProjectileEntity(projectile)
                        || projectile.position().distanceToSqr(center) > barrierRadius * barrierRadius) continue;
                LivingEntity projectileOwner = projectileOwner(projectile);
                if (projectileOwner != null && isAlly(caster, projectileOwner)) continue;
                float resistanceDamage = projectile instanceof AbstractJutsuProjectileEntity jutsu
                        ? jutsu.absorptionDamage()
                        : projectile instanceof FireDragonProjectileEntity ? 28.0F
                        : projectile instanceof FireNovaShardEntity ? 5.0F : 8.0F;
                takeBarrierDamage(resistanceDamage, projectile.position());
                projectile.discard();
                if (health <= 0.0F) return;
            }
        }
        private boolean isProjectileEntity(Entity entity) {
            return entity instanceof Projectile
                    || entity instanceof AbstractJutsuProjectileEntity
                    || entity instanceof FireNovaShardEntity;
        }
        private LivingEntity projectileOwner(Entity entity) {
            if (entity instanceof AbstractJutsuProjectileEntity jutsu) return jutsu.getOwnerEntity();
            if (entity instanceof Projectile projectile && projectile.getOwner() instanceof LivingEntity ownerEntity) {
                return ownerEntity;
            }
            if (entity instanceof FireNovaShardEntity shard) return shard.getOwnerEntity();
            return null;
        }
        private boolean protects(LivingEntity target) {
            if (health <= 0 || target.position().distanceToSqr(center) > protectionRadiusSqr) return false;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
            return caster != null && isAlly(caster, target);
        }
        private void takeBarrierDamage(float damage, Vec3 impact) {
            health -= Math.max(1.0F, damage);
            burst(level, ModParticles.OLIVE_IMPACT.get(), impact, 24, 0.75D);
            if (health <= 0.0F) {
                burst(level, ModParticles.OLIVE_IMPACT.get(), center.add(0, 1.5D, 0), 80, 3.0D);
            }
        }
        private boolean absorbJutsuProjectile(AbstractJutsuProjectileEntity projectile,
                                               LivingEntity target, float incomingDamage) {
            if (!protects(target)) return false;
            takeBarrierDamage(incomingDamage, projectile.position());
            return true;
        }
        private void absorbVanillaProjectile(LivingHurtEvent event) {
            if (event.isCanceled() || health <= 0
                    || event.getEntity().position().distanceToSqr(center) > protectionRadiusSqr) return;
            if (!protects(event.getEntity())) return;
            Entity direct = event.getSource().getDirectEntity();
            if (!(direct instanceof Projectile)) return;
            event.setCanceled(true);
            takeBarrierDamage(event.getAmount(), direct.position());
            direct.discard();
        }
        @Override public void cleanup() {
            for (UUID id : arches) {
                Entity arch = level.getEntity(id);
                if (arch != null) arch.discard();
            }
            arches.clear();
            if (healingHerald != null) {
                Entity herald = level.getEntity(healingHerald);
                if (herald != null) herald.discard();
                healingHerald = null;
            }
        }
    }

    private static final class NazarFocusTask implements Task {
        private final ServerLevel level;
        private final UUID owner;
        private final UUID target;
        private final long expires;
        private final Set<UUID> forcedMobs = new HashSet<>();

        private NazarFocusTask(ServerLevel level, UUID owner, UUID target, long expires) {
            this.level = level;
            this.owner = owner;
            this.target = target;
            this.expires = expires;
        }

        @Override public ServerLevel level() { return level; }
        @Override public boolean belongs(UUID player) { return owner.equals(player) || target.equals(player); }

        @Override
        public boolean tick() {
            Entity raw=level.getEntity(target);if(!(raw instanceof LivingEntity marked)||!marked.isAlive()||level.getGameTime()>=expires)return false;
            marked.addEffect(new MobEffectInstance(MobEffects.GLOWING, 14, 0, false, false, true));
            if (level.getGameTime() % 10 == 0) {
                for (NarutoNpcEntity npc : level.getEntitiesOfClass(NarutoNpcEntity.class,
                        marked.getBoundingBox().inflate(96.0D), entity -> entity.isAlive() && !isAllyToMarked(entity, marked))) {
                    npc.setTarget(marked);
                    npc.getNavigation().moveTo(marked, 1.25D);
                    forcedMobs.add(npc.getUUID());
                }
                for(net.minecraft.world.entity.Mob mob:level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class,marked.getBoundingBox().inflate(96),m->m.isAlive()&&m!=marked&&!(m instanceof NarutoNpcEntity)&&!isAllyToMarked(m,marked))){mob.setTarget(marked);mob.getNavigation().moveTo(marked,1.25D);forcedMobs.add(mob.getUUID());
                }
            }
            return true;
        }

        @Override
        public void cleanup() {
            for (UUID npcId : forcedMobs) {
                Entity entity = level.getEntity(npcId);
                if (entity instanceof net.minecraft.world.entity.Mob mob && mob.getTarget()!=null&&target.equals(mob.getTarget().getUUID())) {
                    mob.setTarget(null);mob.getNavigation().stop();
                }
            }
            forcedMobs.clear();
        }
        private boolean isAllyToMarked(net.minecraft.world.entity.Mob mob,LivingEntity marked){if(mob.getTeam()!=null&&mob.getTeam()==marked.getTeam())return true;if(marked instanceof ServerPlayer p)return VillageAffiliation.areProtectedAllies(level,p,mob);return false;}
    }

    private static final class ErgenekonWolfTask implements Task {
        private static final double STEP = 0.85D;
        private static final double MAX_DISTANCE = 50.0D;
        private static final int MAX_BLOCKS_PER_TICK = 40;
        private final ServerLevel level;
        private final UUID owner;
        private final UUID visualId;
        private final Vec3 direction;
        private final Set<UUID> struck = new HashSet<>();
        private double travelled;

        private ErgenekonWolfTask(ServerLevel level, UUID owner, UUID visualId, Vec3 direction) {
            this.level = level;
            this.owner = owner;
            this.visualId = visualId;
            this.direction = direction.normalize();
        }

        @Override public ServerLevel level() { return level; }
        @Override public boolean belongs(UUID player) { return owner.equals(player); }

        @Override
        public boolean tick() {
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
            Entity entity = level.getEntity(visualId);
            if (caster == null || !caster.isAlive() || !(entity instanceof RosterJutsuFxEntity visual)
                    || travelled >= MAX_DISTANCE) return false;

            Vec3 horizontalNext = visual.position().add(direction.scale(Math.min(STEP, MAX_DISTANCE - travelled)));
            Vec3 next = new Vec3(horizontalNext.x, visual.getY(), horizontalNext.z);
            AABB body = new AABB(next.x - 0.85D, next.y, next.z - 0.85D,
                    next.x + 0.85D, next.y + 1.8D, next.z + 0.85D);
            breakBlocks(caster, body);
            if (level.getBlockCollisions(visual, body).iterator().hasNext()) return false;

            visual.setPos(next.x, next.y, next.z);
            visual.setYRot((float)Math.toDegrees(Math.atan2(-direction.x, direction.z)));
            travelled += STEP;

            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, body.inflate(0.65D),
                    living -> validEnemy(caster, living) && struck.add(living.getUUID()))) {
                target.hurt(caster.damageSources().playerAttack(caster), scaledDamage(caster, 18.0F));
                target.setDeltaMovement(target.getDeltaMovement().add(direction.scale(1.4D)).add(0, 0.28D, 0));
                target.addEffect(hidden(MobEffects.WEAKNESS, 60, 0));
                target.hasImpulse = true;
                burst(level, ModParticles.TURK_WIND.get(), target.position().add(0, 1, 0), 16, 0.45D);
            }
            if (visual.tickCount % 2 == 0) {
                burst(level, ModParticles.TURK_WIND.get(), next.add(0, 0.7D, 0), 6, 0.5D);
            }
            return travelled < MAX_DISTANCE;
        }

        private void breakBlocks(ServerPlayer caster, AABB box) {
            BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
            BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
            int broken = 0;
            for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
                if (broken >= MAX_BLOCKS_PER_TICK) return;
                if (!level.hasChunkAt(pos) || !level.mayInteract(caster, pos) || level.getBlockEntity(pos) != null) {
                    continue;
                }
                BlockState state = level.getBlockState(pos);
                if (!state.is(ERGENEKON_BREAKABLE)
                        || state.is(Blocks.OBSIDIAN) || state.is(Blocks.BEDROCK)) {
                    continue;
                }
                if (!ShinobiTerrainProtection.canDamage(level, pos)) continue;
                level.destroyBlock(pos, true, caster);
                broken++;
            }
        }

        @Override
        public void cleanup() {
            Entity visual = level.getEntity(visualId);
            if (visual != null) visual.discard();
        }
    }

    private static final class DashTask implements Task {
        private final ServerLevel level;
        private final UUID owner;
        private final Vec3 direction;
        private final double perTick;
        private final boolean tulpar;
        private int remaining;
        private DashTask(ServerLevel level, UUID owner, Vec3 direction, double distance, int ticks) {
            this.level = level; this.owner = owner; this.direction = direction.normalize();
            this.perTick = distance / ticks; this.remaining = ticks; this.tulpar = distance > 10.0D;
        }
        @Override public ServerLevel level() { return level; }
        @Override public boolean belongs(UUID player) { return owner.equals(player); }
        @Override public boolean tick() {
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
            if (caster == null || !caster.isAlive() || remaining-- <= 0) return false;
            Vec3 step = direction.scale(perTick);
            AABB moved = caster.getBoundingBox().move(step);
            if (!level.noCollision(caster, moved)) return false;
            Vec3 before = caster.position();
            caster.move(MoverType.SELF, step);
            if (caster.position().distanceToSqr(before) < step.lengthSqr() * 0.16D) return false;
            caster.setDeltaMovement(step.scale(0.92D));
            caster.hasImpulse = true;
            caster.hurtMarked = true;
            ParticleOptions dashParticle=PlayerShinobiData.hasClan(caster,ShinobiClan.ENGLISH)
                    ? ModParticles.HART_WISP.get() : tulpar ? ModParticles.TURK_WIND.get() : ModParticles.JADE_SPARK.get();
            burst(level, dashParticle,
                    caster.position().add(0, 1, 0), tulpar ? 8 : 4, 0.35D);
            return true;
        }
    }

    private static final class VortexTask implements Task {
        private final ServerLevel level; private final UUID owner; private final Vec3 center; private final long expires;
        private VortexTask(ServerLevel level, UUID owner, Vec3 center, long expires) { this.level=level; this.owner=owner; this.center=center; this.expires=expires; }
        @Override public ServerLevel level(){return level;} @Override public boolean belongs(UUID player){return owner.equals(player);}
        @Override public boolean tick(){
            ServerPlayer caster=level.getServer().getPlayerList().getPlayer(owner); long now=level.getGameTime();
            if(caster==null||now>=expires) return false;
            for(LivingEntity target:enemies(caster,center,5.0D)){
                Vec3 pull=center.add(0,1.2D,0).subtract(target.position());
                if(pull.lengthSqr()>0.05D) target.setDeltaMovement(target.getDeltaMovement().scale(0.5D).add(pull.normalize().scale(0.16D)));
                if(now%20==0) target.hurt(caster.damageSources().playerAttack(caster),scaledDamage(caster,3.0F));
                target.hasImpulse=true;
                if(expires-now<=2){target.setDeltaMovement(target.getDeltaMovement().add(0,0.95D,0));target.fallDistance=0;}
            }
            if(now%3==0) ring(level,ModParticles.JADE_SPARK.get(),center,4.2D,18);
            return true;
        }
    }

    private static final class TigerRoarTask implements Task {
        private final ServerLevel level; private final UUID owner; private final long started; private boolean fired;
        private TigerRoarTask(ServerLevel level, UUID owner, long started){this.level=level;this.owner=owner;this.started=started;}
        @Override public ServerLevel level(){return level;} @Override public boolean belongs(UUID player){return owner.equals(player);}
        @Override public boolean tick(){
            ServerPlayer caster=level.getServer().getPlayerList().getPlayer(owner); if(caster==null)return false;
            if(!fired&&level.getGameTime()>=started+8){coneDamage(caster,18.0D,0.58D,scaledDamage(caster,20.0F),1.8D,MobEffects.WEAKNESS);fired=true;burst(level,ModParticles.JADE_SPARK.get(),caster.getEyePosition().add(caster.getLookAngle().scale(3)),40,1.2D);}
            return !fired;
        }
    }

    private static final class FourSymbolsTask implements Task {
        private final ServerLevel level; private final UUID owner; private final long started; private int stage=-1;
        private FourSymbolsTask(ServerLevel level,UUID owner,long started){this.level=level;this.owner=owner;this.started=started;}
        @Override public ServerLevel level(){return level;} @Override public boolean belongs(UUID player){return owner.equals(player);}
        @Override public boolean tick(){
            ServerPlayer caster=level.getServer().getPlayerList().getPlayer(owner); if(caster==null||!caster.isAlive())return false;
            long age=level.getGameTime()-started; if(age>=480){finale(caster);return false;}
            int next=(int)(age/120); if(next!=stage){stage=next;int effect=switch(stage){case 0->RosterJutsuFxEntity.CHINA_BLACK_TORTOISE;case 1->RosterJutsuFxEntity.CHINA_WHITE_TIGER;case 2->RosterJutsuFxEntity.CHINA_VERMILION_BIRD;default->RosterJutsuFxEntity.CHINA_AZURE_DRAGON;};RosterJutsuFxEntity.spawnAttached(level,effect,caster,RosterJutsuFxEntity.BODY,125);}
            if(stage==0){DAMAGE_REDUCTION.put(owner,new TimedFactor(level.getGameTime()+12,0.60F));KNOCKBACK_RESISTANCE.put(owner,new TimedFactor(level.getGameTime()+12,0.0F));}
            if(level.getGameTime()%20==0){
                if(stage==1)for(LivingEntity target:enemies(caster,caster.position(),8)){Vec3 away=target.position().subtract(caster.position()).normalize();target.setDeltaMovement(target.getDeltaMovement().add(away.scale(0.75D)));target.hasImpulse=true;target.hurt(caster.damageSources().playerAttack(caster),scaledDamage(caster,5.0F));}
                if(stage==2)for(LivingEntity target:enemies(caster,caster.position(),10)){target.hurt(caster.damageSources().playerAttack(caster),scaledDamage(caster,6.0F));burst(level,ParticleTypes.FLAME,target.position(),12,0.35D);}
                if(stage==3)for(LivingEntity target:enemies(caster,caster.position(),12)){target.hurt(caster.damageSources().playerAttack(caster),scaledDamage(caster,7.0F));burst(level,ModParticles.CLAN_LIGHTNING.get(),target.position().add(0,1,0),14,0.35D);}
            }
            return true;
        }
        private void finale(ServerPlayer caster){
            for(LivingEntity target:enemies(caster,caster.position(),16)){target.hurt(caster.damageSources().playerAttack(caster),scaledDamage(caster,32.0F));Vec3 away=target.position().subtract(caster.position()).normalize();target.setDeltaMovement(target.getDeltaMovement().add(away.scale(1.5D)).add(0,0.45D,0));target.hasImpulse=true;}
            PlayerSkillData.drainChakra(caster,PlayerSkillData.getChakra(caster));
            CHAKRA_REGEN_SUPPRESSION.put(caster.getUUID(), level.getGameTime() + 300);
            burst(level,ModParticles.JADE_SPARK.get(),caster.position().add(0,1,0),120,5.5D);
        }
    }

    private static final class StandardTask implements Task {
        private final ServerLevel level; private final UUID owner; private final Vec3 center; private final long expires;
        private StandardTask(ServerLevel level,UUID owner,Vec3 center,long expires){this.level=level;this.owner=owner;this.center=center;this.expires=expires;}
        @Override public ServerLevel level(){return level;} @Override public boolean belongs(UUID player){return owner.equals(player);}
        @Override public boolean tick(){
            ServerPlayer caster=level.getServer().getPlayerList().getPlayer(owner);long now=level.getGameTime();if(caster==null||!caster.isAlive()||now>=expires)return false;
            if(caster.position().distanceToSqr(center)<=144.0D)caster.addEffect(hidden(MobEffects.MOVEMENT_SPEED,14,0));
            if(now%60==0){List<LivingEntity>targets=enemies(caster,center,12);if(!targets.isEmpty()){LivingEntity target=targets.get(caster.getRandom().nextInt(targets.size()));target.hurt(caster.damageSources().playerAttack(caster),scaledDamage(caster,9.2F));burst(level,ModParticles.CLAN_LIGHTNING.get(),target.position().add(0,1,0),26,0.5D);}}
            return true;
        }
    }

    private enum EuropeanBurst { GREYWIND }

    private static final class EuropeanProjectileBurstTask implements Task {
        private final ServerLevel level;
        private final UUID owner;
        private final long started;
        private final EuropeanBurst kind;
        private int fired;

        private EuropeanProjectileBurstTask(ServerLevel level, UUID owner, long started, EuropeanBurst kind) {
            this.level = level; this.owner = owner; this.started = started; this.kind = kind;
        }
        @Override public ServerLevel level() { return level; }
        @Override public boolean belongs(UUID player) { return owner.equals(player); }
        @Override public boolean tick() {
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
            if (caster == null || !caster.isAlive()) return false;
            long now = level.getGameTime();
            if (fired < 4 && now >= started + fired * 2L) {
                float multiplier = switch (fired) { case 1 -> 0.90F; case 2 -> 0.80F; case 3 -> 0.70F; default -> 1.0F; };
                spawnProjectile(caster, caster.getLookAngle(), "greywind_needle_" + (fired + 1), 1.80D,
                        scaledDamage(caster, 6.5F * multiplier), 0.06D, null, false);
                fired++;
            }
            return fired < 4;
        }
    }

    private static final class OakguardTask implements Task {
        private final ServerLevel level; private final UUID owner; private long expires;
        private OakguardTask(ServerLevel level, UUID owner, long expires) { this.level=level;this.owner=owner;this.expires=expires; }
        @Override public ServerLevel level(){return level;} @Override public boolean belongs(UUID player){return owner.equals(player);}
        @Override public boolean tick(){ServerPlayer caster=level.getServer().getPlayerList().getPlayer(owner);return caster!=null&&caster.isAlive()&&level.getGameTime()<expires;}
        private boolean intercept(LivingHurtEvent event) {
            if (!event.getEntity().getUUID().equals(owner) || level.getGameTime() >= expires) return false;
            ServerPlayer caster=level.getServer().getPlayerList().getPlayer(owner); if(caster==null)return false;
            Entity source=event.getSource().getDirectEntity()!=null?event.getSource().getDirectEntity():event.getSource().getEntity();
            if(source==null)return false;
            Vec3 to=source.position().subtract(caster.position());
            if(to.horizontalDistanceSqr()<0.001D||horizontalLook(caster).dot(new Vec3(to.x,0,to.z).normalize())<0.50D)return false;
            event.setAmount(event.getAmount()*0.40F); expires=0;
            if(source instanceof Projectile projectile)projectile.discard();
            Entity attacker=event.getSource().getEntity();
            if(attacker instanceof LivingEntity living&&living.distanceToSqr(caster)<=36.0D){
                living.hurt(caster.damageSources().playerAttack(caster),scaledDamage(caster,5.0F));
                Vec3 away=living.position().subtract(caster.position()).normalize();
                living.setDeltaMovement(living.getDeltaMovement().add(away.scale(0.55D)).add(0,0.12D,0));living.hasImpulse=true;
            }
            burst(level,ModParticles.HART_WISP.get(),caster.position().add(0,1,0),28,0.7D);
            return true;
        }
    }

    private static final class HartMarkTask implements Task {
        private final ServerLevel level;private final UUID owner,target;private final long expires;
        private HartMarkTask(ServerLevel level,UUID owner,UUID target,long expires){this.level=level;this.owner=owner;this.target=target;this.expires=expires;}
        @Override public ServerLevel level(){return level;}@Override public boolean belongs(UUID player){return owner.equals(player)||target.equals(player);}
        @Override public boolean tick(){ServerPlayer caster=level.getServer().getPlayerList().getPlayer(owner);Entity marked=level.getEntity(target);if(caster==null||marked==null||!marked.isAlive()||level.getGameTime()>=expires)return false;if(level.getGameTime()%4==0)level.sendParticles(caster,ModParticles.HART_WISP.get(),false,marked.getX(),marked.getY()+marked.getBbHeight()+0.25D,marked.getZ(),3,0.15D,0.1D,0.15D,0);return true;}
    }

    private static final class WhiteHartMountTask implements Task {
        private static final int[] CHAKRA_PER_SECOND={5,10,20,50};
        private final ServerLevel level; private final UUID owner,hart;private int tier=1;
        private WhiteHartMountTask(ServerLevel level,UUID owner,WhiteHartEntity entity){this.level=level;this.owner=owner;this.hart=entity.getUUID();entity.setSpeedTier(tier);}
        private void advanceTier(ServerPlayer rider){tier=tier%4+1;Entity entity=level.getEntity(hart);if(entity instanceof WhiteHartEntity deer)deer.setSpeedTier(tier);rider.displayClientMessage(ModText.text("message.heritage.white_hart_tier",tier,CHAKRA_PER_SECOND[tier-1]),true);}
        @Override public ServerLevel level(){return level;} @Override public boolean belongs(UUID player){return owner.equals(player);}
        @Override public boolean tick(){ServerPlayer rider=level.getServer().getPlayerList().getPlayer(owner);Entity entity=level.getEntity(hart);if(rider==null||!rider.isAlive()||!(entity instanceof WhiteHartEntity deer)||!deer.isAlive())return false;if(rider.getVehicle()!=deer)rider.startRiding(deer,true);deer.setSpeedTier(tier);if(rider.tickCount%20==0&&!consumeRawChakra(rider,CHAKRA_PER_SECOND[tier-1]))return false;deer.fallDistance=0.0F;return true;}
        @Override public void cleanup(){WHITE_HARTS.remove(owner);ServerPlayer rider=level.getServer().getPlayerList().getPlayer(owner);if(rider!=null&&rider.getVehicle()!=null&&rider.getVehicle().getUUID().equals(hart))rider.stopRiding();Entity entity=level.getEntity(hart);if(entity!=null)entity.discard();}
    }

    private static final class MistVeilTask implements Task {
        private final ServerLevel level;private final UUID owner;private final Vec3 center;private final long expires;private final UUID slowId=UUID.randomUUID();private final Set<UUID> slowed=new HashSet<>();
        private MistVeilTask(ServerLevel level,UUID owner,Vec3 center,long expires){this.level=level;this.owner=owner;this.center=center;this.expires=expires;}
        @Override public ServerLevel level(){return level;}@Override public boolean belongs(UUID player){return owner.equals(player);}
        @Override public boolean tick(){ServerPlayer caster=level.getServer().getPlayerList().getPlayer(owner);long now=level.getGameTime();if(caster==null||!caster.isAlive()||now>=expires)return false;
            Set<UUID> current=new HashSet<>();for(LivingEntity target:enemies(caster,center,36.0D)){current.add(target.getUUID());if(slowed.add(target.getUUID()))setSpeedModifier(target,slowId,"Avalon mist slow",-0.15D);target.addEffect(hidden(MobEffects.BLINDNESS,30,0));}for(UUID id:List.copyOf(slowed))if(!current.contains(id)){clearSpeedModifier(level,id,slowId);slowed.remove(id);}
            return true;}
        @Override public void cleanup(){for(UUID id:slowed)clearSpeedModifier(level,id,slowId);slowed.clear();}
    }

    private static final class MistwoodChargeTask implements Task {
        private final ServerLevel level;private final UUID owner;private final long started;private boolean released;
        private MistwoodChargeTask(ServerLevel level,UUID owner,long started){this.level=level;this.owner=owner;this.started=started;}
        @Override public ServerLevel level(){return level;}@Override public boolean belongs(UUID player){return owner.equals(player);}
        @Override public boolean tick(){ServerPlayer caster=level.getServer().getPlayerList().getPlayer(owner);if(caster==null||!caster.isAlive())return false;long age=level.getGameTime()-started;if(age<32&&(!released||age<7)){if(age%4==0)burst(level,ModParticles.HART_WISP.get(),caster.getEyePosition().add(caster.getLookAngle()),4+(int)(age/8),0.16D);return true;}float charge=(float)Mth.clamp((age-7.0D)/25.0D,0.0D,1.0D);spawnProjectile(caster,caster.getLookAngle(),"mistwood_arrow",1.25D+charge,scaledDamage(caster,11.0F+11.0F*charge),0.35D+0.90D*charge,null,false);level.playSound(null,caster.blockPosition(),SoundEvents.CROSSBOW_SHOOT,SoundSource.PLAYERS,0.8F+charge*0.3F,1.05F-charge*0.23F);return false;}
        @Override public void cleanup(){}
    }

    private static final class MistwoodPoisonPoolTask implements Task {
        private final ServerLevel level; private final UUID owner; private final Vec3 center; private final long expires;
        private MistwoodPoisonPoolTask(ServerLevel level, UUID owner, Vec3 center, long expires) {this.level=level;this.owner=owner;this.center=center;this.expires=expires;}
        @Override public ServerLevel level(){return level;} @Override public boolean belongs(UUID player){return owner.equals(player);}
        @Override public boolean tick(){ServerPlayer caster=level.getServer().getPlayerList().getPlayer(owner);long now=level.getGameTime();if(caster==null||now>=expires)return false;
            if(now%10==0){for(LivingEntity target:enemies(caster,center,2.5D))target.addEffect(new MobEffectInstance(MobEffects.POISON,50,5,false,true,true));}
            if(now%5==0){for(int i=0;i<10;i++){double a=level.random.nextDouble()*Mth.TWO_PI,r=Math.sqrt(level.random.nextDouble())*2.5D;level.sendParticles(ParticleTypes.ENTITY_EFFECT,center.x+Math.cos(a)*r,center.y+0.08D,center.z+Math.sin(a)*r,1,0.16D,0.72D,0.12D,0);}}
            return true;}
    }

    private static final class MorriganArrowfallTask implements Task {
        private final ServerLevel level; private final UUID owner,body; private final Vec3 returnPos; private final float yaw,pitch; private final GameType originalMode; private final long expires;
        private boolean restored,cancelled;
        private MorriganArrowfallTask(ServerPlayer player, WoodCloneEntity body){this.level=player.serverLevel();this.owner=player.getUUID();this.body=body.getUUID();this.returnPos=player.position();this.yaw=player.getYRot();this.pitch=player.getXRot();this.originalMode=player.gameMode.getGameModeForPlayer();this.expires=level.getGameTime()+60;player.gameMode.changeGameModeForPlayer(GameType.SPECTATOR);}
        @Override public ServerLevel level(){return level;} @Override public boolean belongs(UUID player){return owner.equals(player);}
        @Override public boolean tick(){ServerPlayer caster=level.getServer().getPlayerList().getPlayer(owner);if(caster==null||!caster.isAlive())return false;if(level.getGameTime()<expires)return true;Vec3 target=lookPosition(caster,64.0D);restore(caster);spawnVolley(caster,target);return false;}
        private void cancelWithoutVolley(){cancelled=true;ServerPlayer caster=level.getServer().getPlayerList().getPlayer(owner);if(caster!=null)restore(caster);else discardBody();}
        private void restore(ServerPlayer caster){if(restored)return;restored=true;if(caster.gameMode.getGameModeForPlayer()!=originalMode)caster.gameMode.changeGameModeForPlayer(originalMode);caster.teleportTo(level,returnPos.x,returnPos.y,returnPos.z,yaw,pitch);discardBody();}
        private void discardBody(){Entity entity=level.getEntity(body);if(entity!=null)entity.discard();}
        private void spawnVolley(ServerPlayer caster,Vec3 target){if(cancelled)return;BlockPos ground=findGround(level,BlockPos.containing(target));PENDING_TASKS.add(new MorriganDenseVolleyTask(level,owner,Vec3.atBottomCenterOf(ground)));level.playSound(null,ground,SoundEvents.CROSSBOW_SHOOT,SoundSource.PLAYERS,1.4F,0.65F);}
        @Override public void cleanup(){ServerPlayer caster=level.getServer().getPlayerList().getPlayer(owner);if(caster!=null)restore(caster);else discardBody();}
    }

    private static final class MorriganDenseVolleyTask implements Task {
        private final ServerLevel level;private final UUID owner;private final Vec3 center;private int layer,x=-10,z=-10;
        private MorriganDenseVolleyTask(ServerLevel level,UUID owner,Vec3 center){this.level=level;this.owner=owner;this.center=center;}
        @Override public ServerLevel level(){return level;}@Override public boolean belongs(UUID player){return owner.equals(player);}
        @Override public boolean tick(){ServerPlayer caster=level.getServer().getPlayerList().getPlayer(owner);if(caster==null||!caster.isAlive())return false;int spawned=0;while(layer<4&&spawned<64){int px=x,pz=z,currentLayer=layer;advance();if(px*px+pz*pz>100)continue;Vec3 pos=center.add(px+0.5D,14.0D+currentLayer*4.0D,pz+0.5D);ClanProjectileEntity arrow=new ClanProjectileEntity(level,caster,new Vec3(0,-1,0),"morrigan_poison_arrow",2.2D,16.0F,0.15D,null,false);arrow.setPos(pos.x,pos.y,pos.z);level.addFreshEntity(arrow);spawned++;}return layer<4;}
        private void advance(){z++;if(z>10){z=-10;x++;if(x>10){x=-10;layer++;}}}
    }

    private static final class CrownlessKnightTask implements Task {
        private final ServerLevel level;private final UUID owner;private final long expires;private final List<UUID> visuals=new ArrayList<>();private int charges=3;private long nextCounter;
        private CrownlessKnightTask(ServerLevel level,UUID owner,long expires){this.level=level;this.owner=owner;this.expires=expires;ServerPlayer c=level.getServer().getPlayerList().getPlayer(owner);if(c!=null)for(int i=0;i<3;i++){double a=Math.PI*2*i/3;RosterJutsuFxEntity fx=RosterJutsuFxEntity.spawnAt(level,RosterJutsuFxEntity.ENGLISH_CROWNLESS_KNIGHT,c.position().add(Math.cos(a)*2.2D,0,Math.sin(a)*2.2D),240);visuals.add(fx.getUUID());}}
        @Override public ServerLevel level(){return level;}@Override public boolean belongs(UUID player){return owner.equals(player);}
        @Override public boolean tick(){ServerPlayer c=level.getServer().getPlayerList().getPlayer(owner);if(c==null||!c.isAlive()||level.getGameTime()>=expires||charges<=0)return false;for(int i=0;i<visuals.size();i++){Entity fx=level.getEntity(visuals.get(i));if(fx==null)continue;double a=Math.PI*2*i/3+level.getGameTime()*0.012D;fx.setPos(c.getX()+Math.cos(a)*2.2D,c.getY(),c.getZ()+Math.sin(a)*2.2D);fx.setYRot((float)Math.toDegrees(-a));}return true;}
        private boolean intercept(LivingHurtEvent event){if(!event.getEntity().getUUID().equals(owner)||charges<=0||level.getGameTime()<nextCounter)return false;ServerPlayer c=level.getServer().getPlayerList().getPlayer(owner);if(c==null)return false;event.setAmount(event.getAmount()*0.50F);charges--;nextCounter=level.getGameTime()+8;Entity attacker=event.getSource().getEntity();if(attacker instanceof LivingEntity living&&living.distanceToSqr(c)<=64){living.hurt(c.damageSources().playerAttack(c),scaledDamage(c,9.0F));Vec3 away=living.position().subtract(c.position()).normalize();living.setDeltaMovement(living.getDeltaMovement().add(away.scale(0.8D)));living.hasImpulse=true;RosterJutsuFxEntity.spawnAttached(level,RosterJutsuFxEntity.ENGLISH_CROWNLESS_KNIGHT,living,RosterJutsuFxEntity.BODY,10);}if(!visuals.isEmpty()){Entity used=level.getEntity(visuals.remove(0));if(used!=null)used.discard();}return true;}
        @Override public void cleanup(){for(UUID id:visuals){Entity e=level.getEntity(id);if(e!=null)e.discard();}visuals.clear();}
    }

    private static final class AvalonCitadelTask implements Task {
        private final ServerLevel level;private final UUID owner;private final Vec3 center;private final long started;private final List<UUID> arches=new ArrayList<>();private final UUID allySpeedId=UUID.randomUUID(),enemySlowId=UUID.randomUUID();private final Set<UUID> sped=new HashSet<>(),slowed=new HashSet<>();private int wards=6;private boolean active,finished;
        private AvalonCitadelTask(ServerLevel level,UUID owner,Vec3 center,long started){this.level=level;this.owner=owner;this.center=center;this.started=started;for(int i=0;i<6;i++){double a=Math.PI*2*i/6;RosterJutsuFxEntity fx=RosterJutsuFxEntity.spawnAt(level,RosterJutsuFxEntity.ENGLISH_AVALON_ARCH,center.add(Math.cos(a)*16,0,Math.sin(a)*16),640);fx.setYRot((float)Math.toDegrees(-a)+90);arches.add(fx.getUUID());}}
        @Override public ServerLevel level(){return level;}@Override public boolean belongs(UUID player){return owner.equals(player);}
        private boolean benefits(ServerPlayer player){ServerPlayer c=level.getServer().getPlayerList().getPlayer(owner);return active&&c!=null&&isAlly(c,player)&&player.position().distanceToSqr(center)<=484.0D;}
        private void protect(LivingHurtEvent event){LivingEntity victim=event.getEntity();if(!active||victim.position().distanceToSqr(center)>484.0D)return;ServerPlayer c=level.getServer().getPlayerList().getPlayer(owner);if(c==null||!isAlly(c,victim))return;if(event.getSource().getDirectEntity() instanceof Projectile){event.setAmount(event.getAmount()*0.85F);if(wards>0&&event.getAmount()>=8.0F){event.setAmount(event.getAmount()*0.55F);wards--;if(!arches.isEmpty()){Entity e=level.getEntity(arches.remove(0));if(e!=null)e.discard();}}}}
        @Override public boolean tick(){ServerPlayer c=level.getServer().getPlayerList().getPlayer(owner);long now=level.getGameTime();if(c==null||!c.isAlive()||now>=started+640)return false;if(!active&&now>=started+40)active=true;if(now%5==0)ring(level,ModParticles.AVALON_MIST.get(),center,8+level.random.nextDouble()*13,24);if(!active)return true;if(now%20==0&&!consumeRawChakra(c,5))return false;
            Set<UUID> currentAllies=new HashSet<>();for(ServerPlayer ally:level.getEntitiesOfClass(ServerPlayer.class,new AABB(center,center).inflate(22),p->p.isAlive()&&isAlly(c,p))){currentAllies.add(ally.getUUID());if(sped.add(ally.getUUID()))setSpeedModifier(ally,allySpeedId,"Avalon citadel speed",0.10D);}for(UUID id:List.copyOf(sped))if(!currentAllies.contains(id)){clearSpeedModifier(level,id,allySpeedId);sped.remove(id);}
            Set<UUID> currentEnemies=new HashSet<>();for(LivingEntity enemy:enemies(c,center,22)){currentEnemies.add(enemy.getUUID());if(slowed.add(enemy.getUUID()))setSpeedModifier(enemy,enemySlowId,"Avalon citadel slow",-0.20D);}for(UUID id:List.copyOf(slowed))if(!currentEnemies.contains(id)){clearSpeedModifier(level,id,enemySlowId);slowed.remove(id);}
            if(now%5==0){AABB projectileArea=new AABB(center,center).inflate(22);for(Projectile p:level.getEntitiesOfClass(Projectile.class,projectileArea)){Entity source=p.getOwner();if(source instanceof LivingEntity living&&!isAlly(c,living))p.setDeltaMovement(p.getDeltaMovement().scale(0.97D));}for(AbstractJutsuProjectileEntity p:level.getEntitiesOfClass(AbstractJutsuProjectileEntity.class,projectileArea)){LivingEntity source=p.getOwnerEntity();if(source!=null&&!isAlly(c,source))p.setDeltaMovement(p.getDeltaMovement().scale(0.97D));}}
            if(now%80==0){List<LivingEntity> targets=enemies(c,center,22);for(int i=0;i<Math.min(2,targets.size());i++){LivingEntity target=targets.get(i);Vec3 d=target.getEyePosition().subtract(center.add(0,2,0));ClanProjectileEntity p=spawnProjectile(c,d,"greywind_needle_1",1.65D,scaledDamage(c,5.5F),0.08D,null,false);p.setPos(center.x,center.y+2,center.z);}}
            return true;}
        @Override public void cleanup(){for(UUID id:arches){Entity e=level.getEntity(id);if(e!=null)e.discard();}arches.clear();for(UUID id:sped)clearSpeedModifier(level,id,allySpeedId);for(UUID id:slowed)clearSpeedModifier(level,id,enemySlowId);sped.clear();slowed.clear();if(finished||!active)return;finished=true;ServerPlayer c=level.getServer().getPlayerList().getPlayer(owner);if(c==null||!c.isAlive())return;RosterJutsuFxEntity.spawnAt(level,RosterJutsuFxEntity.ENGLISH_GREAT_HART,center,36);for(LivingEntity target:enemies(c,center,16)){double d=Math.sqrt(target.position().distanceToSqr(center));float scale=(float)Mth.clamp(1.25D-d/24.0D,0.55D,1.0D);target.hurt(c.damageSources().playerAttack(c),scaledDamage(c,20.0F)*scale);Vec3 away=target.position().subtract(center).normalize();target.setDeltaMovement(target.getDeltaMovement().add(away.scale(1.6D*scale)).add(0,0.35D,0));target.hasImpulse=true;}burst(level,ModParticles.HART_WISP.get(),center.add(0,2,0),130,5.5D);}
    }

    private static final class AsenaTask implements Task {
        private final ServerLevel level; private final UUID owner; private final UUID wolfId; private final long expires;
        private AsenaTask(ServerLevel level,UUID owner,UUID wolfId,long expires){this.level=level;this.owner=owner;this.wolfId=wolfId;this.expires=expires;}
        @Override public ServerLevel level(){return level;} @Override public boolean belongs(UUID player){return owner.equals(player);}
        @Override public boolean tick(){
            ServerPlayer caster=level.getServer().getPlayerList().getPlayer(owner);long now=level.getGameTime();
            Entity entity=level.getEntity(wolfId);
            if(caster==null||!caster.isAlive()||now>=expires||!(entity instanceof AsenaWolfEntity wolf)||!wolf.isAlive())return false;
            if (caster.isPassenger()) caster.stopRiding();
            if(now%20==0&&!consumeRawChakra(caster,6))return false;
            if(now%4==0)burst(level,ModParticles.TURK_WIND.get(),wolf.position().add(0,0.9D,0),7,0.9D);
            return true;
        }
        @Override public void cleanup(){
            ASENA.remove(owner,this);
            PREY_MARKS.entrySet().removeIf(entry->entry.getValue().owner.equals(owner));
            Entity entity=level.getEntity(wolfId);
            if(entity instanceof AsenaWolfEntity wolf)wolf.dismiss();
        }
    }

    private static final class ChinaDragonTask implements Task {
        private final ServerLevel level;
        private final UUID owner;
        private final UUID dragonId;
        private final long expires;
        private final boolean hadMayfly;
        private boolean breathing;

        private ChinaDragonTask(ServerLevel level, ServerPlayer owner, UUID dragonId, long expires) {
            this.level = level;
            this.owner = owner.getUUID();
            this.dragonId = dragonId;
            this.expires = expires;
            this.hadMayfly = owner.getAbilities().mayfly;
        }

        private void enableFlight(ServerPlayer player) {
            player.getAbilities().mayfly = true;
            player.onUpdateAbilities();
        }

        @Override public ServerLevel level() { return level; }
        @Override public boolean belongs(UUID player) { return owner.equals(player); }

        @Override
        public boolean tick() {
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
            Entity entity = level.getEntity(dragonId);
            long now = level.getGameTime();
            if (caster == null || !caster.isAlive() || now >= expires
                    || !(entity instanceof ChinaCelestialDragonEntity dragon) || !dragon.isAlive()) return false;

            caster.fallDistance = 0.0F;
            if (!caster.getAbilities().mayfly) enableFlight(caster);
            if (now % 20 == 0 && !consumeRawChakra(caster, 8)) return false;
            if (now % 3 == 0) {
                burst(level, ModParticles.JADE_SPARK.get(), dragon.position().add(0, 1.4D, 0), 5, 1.25D);
            }
            if (breathing) breathe(caster, dragon, now);
            return true;
        }

        private void breathe(ServerPlayer caster, ChinaCelestialDragonEntity dragon, long now) {
            if (now % 20 == 0 && !consumeRawChakra(caster, 20)) {
                breathing = false;
                caster.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
                return;
            }
            Vec3 direction = caster.getLookAngle().normalize();
            Vec3 origin = dragon.position().add(0, 1.45D, 0).add(direction.scale(2.0D));
            Vec3 right = direction.cross(new Vec3(0, 1, 0));
            if (right.lengthSqr() < 0.01D) right = new Vec3(1, 0, 0);
            right = right.normalize();
            Vec3 up = right.cross(direction).normalize();
            for (int i = 0; i < 30; i++) {
                double distance = 1.0D + caster.getRandom().nextDouble() * 11.0D;
                double radius = distance * 0.18D;
                Vec3 point = origin.add(direction.scale(distance))
                        .add(right.scale((caster.getRandom().nextDouble() - 0.5D) * radius * 2.0D))
                        .add(up.scale((caster.getRandom().nextDouble() - 0.5D) * radius * 1.5D));
                level.sendParticles(i % 4 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
                        point.x, point.y, point.z, 1, 0.03D, 0.03D, 0.03D, 0.01D);
            }
            if (now % 5 != 0) return;
            AABB area = new AABB(origin, origin.add(direction.scale(12.0D))).inflate(3.5D);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                    target -> target.isAlive() && target != caster && target != dragon)) {
                Vec3 toTarget = target.getBoundingBox().getCenter().subtract(origin);
                double distance = toTarget.length();
                if (distance > 12.5D || distance < 0.05D || toTarget.normalize().dot(direction) < 0.86D) continue;
                if (!caster.hasLineOfSight(target)) continue;
                target.hurt(caster.damageSources().playerAttack(caster), scaledDamage(caster, 16.0F));
                target.setSecondsOnFire(4);
            }
            level.playSound(null, dragon.blockPosition(), SoundEvents.BLAZE_SHOOT,
                    SoundSource.PLAYERS, 1.0F, 0.68F);
        }

        @Override
        public void cleanup() {
            CHINA_DRAGONS.remove(owner, this);
            breathing = false;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
            if (caster != null && !hadMayfly && !caster.isCreative() && !caster.isSpectator()) {
                caster.getAbilities().flying = false;
                caster.getAbilities().mayfly = false;
                caster.onUpdateAbilities();
            }
            Entity entity = level.getEntity(dragonId);
            if (entity instanceof ChinaCelestialDragonEntity dragon) dragon.discard();
        }
    }

    private record TimedFactor(long expires,float factor) { }
    private static final class Mark {
        private final UUID owner; private final UUID target; private final long expires;
        private Mark(UUID owner,long expires){this(owner,new UUID(0L,0L),expires);}
        private Mark(UUID owner,UUID target,long expires){this.owner=owner;this.target=target;this.expires=expires;}
    }
}
