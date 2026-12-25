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
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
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
    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Task> PENDING_TASKS = new ArrayList<>();
    private static final Map<UUID, TimedFactor> DAMAGE_REDUCTION = new HashMap<>();
    private static final Map<UUID, TimedFactor> KNOCKBACK_RESISTANCE = new HashMap<>();
    private static final Map<UUID, Long> CHAKRA_REGEN_SUPPRESSION = new HashMap<>();
    private static final Map<UUID, Mark> NAZAR_MARKS = new HashMap<>();
    private static final Map<UUID, Long> NAZAR_COOLDOWNS = new HashMap<>();
    private static final Map<UUID, Mark> PREY_MARKS = new HashMap<>();
    private static final Map<UUID, Integer> OLIVE_HITS = new HashMap<>();
    private static final Map<UUID, AsenaTask> ASENA = new HashMap<>();
    private static final Map<UUID, ChinaDragonTask> CHINA_DRAGONS = new HashMap<>();
    private static final Map<UUID, WhiteHartMountTask> WHITE_HARTS = new HashMap<>();
    private static final Map<UUID, Long> SANCTUARY_COOLDOWNS = new HashMap<>();
    private static final String AMBER_RECALL_DATA = "NarutoShinobiNationsAmberRecall";

    private HeritageClanJutsuManager() {
    }

    public static boolean isHeritage(JutsuType type) {
        return type != null && (type.key().startsWith("palestine_")
                || type.key().startsWith("china_") || type.key().startsWith("turk_")
                || type.key().startsWith("english_") || type.key().startsWith("germany_")
                || type.key().startsWith("russia_") || type.key().startsWith("spain_")
                || type.key().startsWith("egypt_") || type.key().startsWith("iran_") || type.key().startsWith("mexico_")
                || type.key().startsWith("greece_") || type.key().startsWith("korea_") || type.key().startsWith("iraq_") || type.key().startsWith("finland_") || type.key().startsWith("ghana_")
                || type.key().startsWith("nara_") || type.key().startsWith("aburame_")
                || type.key().startsWith("yamanaka_") || type.key().startsWith("deidara_"));
    }

    public static boolean isRemovedLegacyJutsu(JutsuType type) {
        return type == JutsuType.RUSSIA_DEEP_BELL_INTERVAL
                || type == JutsuType.RUSSIA_AURORA_RAIL
                || type == JutsuType.RUSSIA_WHITE_SILENCE
                || type == JutsuType.RUSSIA_FROZEN_RIVER_MEMORY
                || type == JutsuType.RUSSIA_FORBIDDEN_ART_NORTHERN_SKY_LOOM;
    }

    public static int upkeepFor(JutsuType type) {
        return switch (type) {
            case TURK_ASENA_CELESTIAL_WOLF -> 6;
            case TURK_TULPAR_STEP -> TurkClanManager.TULPAR_UPKEEP;
            case CHINA_CELESTIAL_DRAGON_TRANSFORMATION -> 8;
            case ENGLISH_WHITE_HART_STEP -> 5;
            case CHINA_EIGHT_DIRECTION_STEP, RUSSIA_RIMEGLASS_SHARDFALL -> ChineseClanManager.CLOUD_UPKEEP;
            case PALESTINE_OLIVE_COVENANT_HEALING_MESSENGERS -> PalestineClanManager.MESSENGER_UPKEEP;
            case PALESTINE_SEVEN_ARCHED_SANCTUARY -> 10;
            case PALESTINE_GRAND_SEVEN_ARCHED_SANCTUARY -> PalestineClanManager.LOTAN_UPKEEP;
            case PALESTINE_SUPREME_HEALING_SANCTUARY -> 1000;
            case GERMANY_GRAND_ART_HARMONIC_FOUNDRY -> 40;
            case SPAIN_MIRADOR_PRISM -> SpanishClanManager.COMPANA_UPKEEP;
            case EGYPT_SUN_BARQUE -> EgyptClanManager.BOAT_UPKEEP;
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
        if (type == JutsuType.GERMANY_GRAND_ART_HARMONIC_FOUNDRY && GermanClanManager.forging(player)) return true;
        if (ChineseClanManager.recast(player, type) || SpanishClanManager.recast(player, type) || PalestineClanManager.recast(player, type)
                || EgyptClanManager.recast(player, type) || IranClanManager.recast(player, type) || MexicoClanManager.recast(player, type)
                || GreekClanManager.recast(player, type) || IraqClanManager.recast(player, type)
                || type == JutsuType.RUSSIA_RIMEGLASS_SHARDFALL && ChineseClanManager.dismount(player, ClayMountEntity.HUT)) {
            return true; // ending or changing a running jutsu is free
        }
        if (NaraClanJutsuManager.recast(player, type)) {
            return true; // letting go or widening a shadow is free
        }
        if (YamanakaClanJutsuManager.recast(player, type)) {
            return true; // coming back, Telepathy off, ending Shinranshin, or a cooldown refusal
        }
        if (TurkClanManager.recast(player, type)) {
            return true; // off the horse, or the mountain melts now
        }
        if (AburameClanJutsuManager.recast(player, type)) {
            return true; // calling the insects back is free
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
        if (type != JutsuType.GERMANY_AMBER_RECALL && type != JutsuType.SPAIN_COMPAS_GUARD) GermanClanManager.heard(player);
        player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        return true;
    }

    private static int sanctuaryTier(JutsuType type) {
        return switch (type) {
            case PALESTINE_SEVEN_ARCHED_SANCTUARY -> 1;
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
        if (type == JutsuType.TURK_TULPAR_STEP && TurkClanManager.inCamp(player)) {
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
            case PALESTINE_STONE_TERRACE_FORMATION -> stoneTerrace(player);
            case PALESTINE_SEVEN_ARCHED_SANCTUARY -> sanctuary(player);
            case PALESTINE_SUPREME_HEALING_SANCTUARY -> supremeHealingSanctuary(player);
            case PALESTINE_OLIVE_LEAF_CUTTING_WIND, PALESTINE_OLIVE_ROOT_BINDING, PALESTINE_DESERT_MIRAGE, PALESTINE_GUARDIAN_OLIVE_GROVE,
                    PALESTINE_OLIVE_COVENANT_HEALING_MESSENGERS, PALESTINE_GRAND_SEVEN_ARCHED_SANCTUARY -> PalestineClanManager.cast(player, type);
            case CHINA_QI_BURST_PALM, CHINA_JADE_MERIDIAN_NEEDLES, CHINA_EIGHT_DIRECTION_STEP, CHINA_CLOUD_SERPENT_COIL, CHINA_WHITE_TIGER_ROAR,
                    CHINA_AZURE_DRAGON_DESCENT, CHINA_FOUR_SYMBOLS_FORMATION -> ChineseClanManager.cast(player, type);
            case CHINA_CELESTIAL_DRAGON_TRANSFORMATION -> chinaDragon(player);
            case TURK_STEPPE_WIND_FANG -> TurkClanManager.arrow(player);
            case TURK_NAZAR_SEAL -> nazarSeal(player);
            case TURK_TULPAR_STEP -> TurkClanManager.tulpar(player);
            case TURK_SPIRIT_WOLVES_HUNTING_PACK -> spiritWolves(player);
            case TURK_ERGENEKON_IRONBREAKING_CHARGE -> TurkClanManager.ergenekon(player);
            case TURK_HEAVEN_THUNDER_STANDARD -> TurkClanManager.standards(player);
            case TURK_ASENA_CELESTIAL_WOLF -> asena(player);
            case ENGLISH_GREYWIND_MIST_NEEDLES, ENGLISH_OAKGUARD_COUNTER, ENGLISH_CROWNLESS_KNIGHT_FORMATION -> EnglishClanManager.cast(player, type);
            case ENGLISH_WHITE_HART_STEP -> whiteHartStep(player);
            case ENGLISH_AVALON_MIST_VEIL -> avalonMistVeil(player);
            case ENGLISH_MISTWOOD_LONGBOW_PIERCING_GALE -> mistwoodLongbow(player);
            case ENGLISH_ANCIENT_ART_AVALON_MIST_CITADEL -> avalonCitadel(player);
            case GERMANY_AMBER_RECALL -> amberRecall(player);
            case GERMANY_RESONANCE_ART_GROUNDNOTE, GERMANY_HARMONIC_LATTICE, GERMANY_PHASE_INVERSION, GERMANY_CLOCKHEART_SEQUENCE,
                    GERMANY_BLACK_FOREST_BELL_ARRAY, GERMANY_GRAND_ART_HARMONIC_FOUNDRY -> GermanClanManager.cast(player, type);
            case RUSSIA_MOROZ_NEEDLE, RUSSIA_SNOW_VEIL, RUSSIA_SIBERIAN_STORM, RUSSIA_SIBERIAN_BEAST, RUSSIA_ETERNAL_WINTER, RUSSIA_TSAR_MOROZ,
                    RUSSIA_RIMEGLASS_SHARDFALL, RUSSIA_BIRCH_BARK_SECOND_SKIN -> RussianMorozutonManager.cast(player, type);
            case SPAIN_AZULEJO_ART_FAULT_LINE, SPAIN_AZULEJO_ART_FAULT_LINE_2, SPAIN_COMPAS_GUARD, SPAIN_LEVANTE_SIDEWIND, SPAIN_ROSE_WINDOW_REFRACTION,
                    SPAIN_MIRADOR_PRISM, SPAIN_DUENDE_SEQUENCE, SPAIN_MASTER_ART_TWELVE_BEAT_COURT -> SpanishClanManager.cast(player, type);
            case EGYPT_NILE_FLOOD, EGYPT_SAND_SARCOPHAGUS, EGYPT_SPHINX_RIDDLE,
                    EGYPT_HEART_WEIGHING, EGYPT_SUN_BARQUE, EGYPT_GREAT_PYRAMID -> EgyptClanManager.cast(player, type);
            case IRAN_ARASH_ARROW, IRAN_SHOULDER_SNAKES, IRAN_JAMSHID_CUP,
                    IRAN_SIMURGH_FEATHER, IRAN_DAMAVAND_CHAINS, IRAN_ROSTAM_SEVEN_LABOURS -> IranClanManager.cast(player, type);
            case MEXICO_OBSIDIAN_BLADE, MEXICO_NOPAL, MEXICO_JAGUAR_SKIN,
                    MEXICO_EAGLE_AND_SERPENT, MEXICO_SMOKING_MIRROR, MEXICO_QUETZALCOATL, MEXICO_FIFTH_SUN -> MexicoClanManager.cast(player, type);
            case GREECE_TWELVE_LABOURS, GREECE_ICARUS_WINGS, GREECE_MEDUSA_GAZE, GREECE_THREE_HUNDRED, GREECE_TROJAN_HORSE, GREECE_LABYRINTH, GREECE_ZEUS_BOLT -> GreekClanManager.cast(player, type);
            case KOREA_GOBLIN_CLUB, KOREA_GOBLIN_HAT, KOREA_SSIREUM, KOREA_HAETAE, KOREA_GUMIHO, KOREA_TURTLE_SHIP -> KoreanClanManager.cast(player, type);
            case IRAQ_ENKIDU, IRAQ_LAW_TABLET, IRAQ_LAMASSU_GATE, IRAQ_BULL_OF_HEAVEN, IRAQ_TIAMAT, IRAQ_ZIGGURAT -> IraqClanManager.cast(player, type);
            case FINLAND_KANTELE, FINLAND_SWAMP_SONG, FINLAND_SAUNA, FINLAND_SAMPO, FINLAND_FIRE_FOX, FINLAND_VAINAMOINEN -> FinnishClanManager.cast(player, type);
            case GHANA_ANANSI_WEB, GHANA_EIGHT_LIMBS, GHANA_TALKING_DRUM, GHANA_SASABONSAM, GHANA_GOLDEN_STOOL, GHANA_BOX_OF_STORIES -> GhanaClanManager.cast(player, type);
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
        GermanClanManager.dropAmber(player);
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
        return true;
    }

    public static float mistwoodArrowDamage(ServerPlayer player, float charge) {
        return 32.0F * Mth.clamp(charge, 0.1F, 1.0F);
    }

    public static void releaseCharge(ServerPlayer player) {
        // The replacement longbow uses vanilla hold/release input directly.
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
        mist(level, center, 0.5F, 20 * 120);
        PENDING_TASKS.add(new MistwoodPoisonPoolTask(level, owner.getUUID(), center,
                level.getGameTime() + 20L * 120L));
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

    private static boolean nazarSeal(ServerPlayer player) {
        long now=player.level().getGameTime();long ready=NAZAR_COOLDOWNS.getOrDefault(player.getUUID(),0L);
        if(now<ready){player.displayClientMessage(ModText.text("message.heritage.nazar_cooldown",Mth.ceil((ready-now)/20.0D)),true);return false;}
        NAZAR_COOLDOWNS.put(player.getUUID(),now+1200);
        TurkClanManager.bead(player);
        LivingEntity target = findTarget(player, 15.0D);
        if (target == null) return true;   // the bead alone
        long expires = now + 160;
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
        player.displayClientMessage(ModText.text("message.heritage.nazar_marked", target.getDisplayName()), true);
        return true;
    }

    private static boolean spiritWolves(ServerPlayer player) {
        if (TurkClanManager.crescent(player)) return true;
        noTarget(player);
        return false;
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
        wolf.triggerAnim("body", "bite");
        Vec3 look = player.getLookAngle().normalize();
        LivingEntity target = enemies(player, wolf.position().add(look.scale(2.2D)), 3.2D).stream()
                .filter(entity -> entity.getBoundingBox().getCenter().subtract(wolf.position().add(0, 0.8D, 0))
                        .normalize().dot(look) > 0.20D)
                .min(java.util.Comparator.comparingDouble(wolf::distanceToSqr)).orElse(null);
        if (target != null) {
            target.hurt(player.damageSources().playerAttack(player), scaledDamage(player, 18.0F));
            target.knockback(0.75D, wolf.getX() - target.getX(), wolf.getZ() - target.getZ());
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
        TurkClanManager.tickPlayer(player);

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
            }
        }

        GermanClanManager.tickPlayer(player);
        ChineseClanManager.tickPlayer(player);
        GreekClanManager.tickPlayer(player);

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
        TurkClanManager.tick(level);
        ClanWork.tick(level);
    }

    public static void handleLivingHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        long now = victim.level().getGameTime();
        if (TurkClanManager.hurt(event) || ClanWork.hurt(event)) return;

        TimedFactor reduction = DAMAGE_REDUCTION.get(victim.getUUID());
        if (reduction != null && reduction.expires > now) {
            event.setAmount(event.getAmount() * reduction.factor);
        }

        if (victim instanceof ServerPlayer player
                && "fall".equals(event.getSource().getMsgId())
                && ASENA.containsKey(player.getUUID())) {
            event.setCanceled(true);
            return;
        }

        Entity causing = event.getSource().getEntity();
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
            }
        }

        if (causing instanceof ServerPlayer attacker && ASENA.containsKey(attacker.getUUID()) && victim != attacker) {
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
        return 1.0D;
    }

    public static float knockbackMultiplier(LivingEntity target) {
        TimedFactor factor = KNOCKBACK_RESISTANCE.get(target.getUUID());
        return factor != null && factor.expires > target.level().getGameTime() ? factor.factor : 1.0F;
    }

    public static void handleKnockback(LivingKnockBackEvent event) { }

    public static void onProjectileHit(ClanProjectileEntity projectile, LivingEntity target) {
        if (!(projectile.level() instanceof ServerLevel level) || !(projectile.getOwnerEntity() instanceof ServerPlayer owner)) return;
        long now = level.getGameTime();
        switch (projectile.variant()) {
            case "olive_leaf_1", "olive_leaf_2", "olive_leaf_3" -> {
                int hits = OLIVE_HITS.merge(target.getUUID(), 1, Integer::sum);
                if (hits >= 2) target.addEffect(hidden(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
                PalestineClanManager.landed(owner, target.position());
            }
            case "azure_dragon" -> azureImpact(level, owner, target.position());
            case "asena_celestial_orb" -> asenaOrbImpact(level, owner, target.position());
            case "steppe_wind_fang" -> TurkClanManager.arrowHit(owner, target);
            case "moroz_needle" -> RussianMorozutonManager.onNeedleHit(owner, target);
            default -> {
            }
        }
    }

    public static void onProjectileBlockHit(ClanProjectileEntity projectile) {
        if (projectile.getOwnerEntity() instanceof ServerPlayer leafOwner && projectile.level() == leafOwner.level() && projectile.variant().startsWith("olive_leaf")) {
            PalestineClanManager.landed(leafOwner, projectile.position());
        }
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
                || variant.equals("supreme_healing_olive_leaf")
                || variant.equals("azure_dragon")
                || variant.equals("steppe_wind_fang") || variant.equals("asena_celestial_orb")
                || variant.equals("mistwood_arrow")
                || variant.equals("moroz_needle");
    }

    private static void azureImpact(ServerLevel level, ServerPlayer owner, Vec3 center) {
        JutsuModelEntity.at(level, "nation_cn_slam", center.add(0, -0.4D, 0), 1.4F, 16);
        ClientboundClanVisualPacket.shake(level, center, 24, 8, 1.0F);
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

    /** No chakra comes back to them for this long. */
    static void suppressRegen(LivingEntity target, int ticks) {
        CHAKRA_REGEN_SUPPRESSION.put(target.getUUID(), target.level().getGameTime() + ticks);
    }

    /** Blows and knockback on them are multiplied by these for this long. */
    static void shield(LivingEntity target, int ticks, float damage, float knockback) {
        long until = target.level().getGameTime() + ticks;
        DAMAGE_REDUCTION.put(target.getUUID(), new TimedFactor(until, damage));
        KNOCKBACK_RESISTANCE.put(target.getUUID(), new TimedFactor(until, knockback));
    }

    private static void asenaOrbImpact(ServerLevel level, ServerPlayer owner, Vec3 center) {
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
        KNOCKBACK_RESISTANCE.remove(id);
        CHAKRA_REGEN_SUPPRESSION.remove(id);
        TurkClanManager.clearPlayer(player);
        ClanWork.clearPlayer(player);
        GermanClanManager.dropAmber(player);
        if (player.getVehicle() instanceof ClayMountEntity mount && mount.conjured()) player.stopRiding();
        ASENA.remove(id);
        CHINA_DRAGONS.remove(id);
        WHITE_HARTS.remove(id);
        SANCTUARY_COOLDOWNS.remove(id);
        NAZAR_MARKS.entrySet().removeIf(entry -> entry.getKey().equals(id) || entry.getValue().owner.equals(id));
        PREY_MARKS.entrySet().removeIf(entry -> entry.getKey().equals(id) || entry.getValue().owner.equals(id));
    }

    public static void clear(ServerLevel level) {
        RussianMorozutonManager.clear(level);
        NaraClanJutsuManager.clear(level);
        TurkClanManager.clear(level);
        ClanWork.clear(level);
        TASKS.removeIf(task -> {
            if (task.level() != level) return false;
            task.cleanup();
            return true;
        });
        PENDING_TASKS.removeIf(task -> task.level() == level);
        ASENA.entrySet().removeIf(entry -> entry.getValue().level == level);
        CHINA_DRAGONS.entrySet().removeIf(entry -> entry.getValue().level == level);
        WHITE_HARTS.entrySet().removeIf(entry -> entry.getValue().level == level);
    }

    private static void cleanupMaps(long now) {
        DAMAGE_REDUCTION.entrySet().removeIf(entry -> entry.getValue().expires <= now);
        KNOCKBACK_RESISTANCE.entrySet().removeIf(entry -> entry.getValue().expires <= now);
        CHAKRA_REGEN_SUPPRESSION.entrySet().removeIf(entry -> entry.getValue() <= now);
        NAZAR_MARKS.entrySet().removeIf(entry -> entry.getValue().expires <= now);
        PREY_MARKS.entrySet().removeIf(entry -> entry.getValue().expires <= now);
        if (now % 100 == 0) {
            OLIVE_HITS.clear();
        }
    }

    static ClanProjectileEntity spawnProjectile(ServerPlayer owner, Vec3 direction, String variant,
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
                entity -> entity instanceof LivingEntity living && validEnemy(player, living) && player.hasLineOfSight(living), 0.3F);
        if (hit != null && hit.getEntity() instanceof LivingEntity living) return living;
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
                        target -> validEnemy(player, target) && player.hasLineOfSight(target))
                .stream().filter(target -> target.getEyePosition().subtract(eye).normalize().dot(look) > 0.78D)
                .min(java.util.Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
    }

    static LivingEntity findDuelTarget(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(range));
        AABB search = player.getBoundingBox().expandTowards(look.scale(range)).inflate(2.0D);
        EntityHitResult hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(
                player.level(), player, eye, end, search,
                entity -> entity instanceof LivingEntity living && living != player
                        && living.isAlive() && !living.isSpectator() && player.hasLineOfSight(living), 0.3F);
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

    static boolean isGrounded(LivingEntity entity) {
        BlockPos below = entity.blockPosition().below();
        return entity.onGround() || entity.level().getBlockState(below).isSolidRender(entity.level(), below);
    }

    static boolean validEnemy(ServerPlayer owner, LivingEntity target) {
        return target != owner && target.isAlive() && !target.isSpectator() && !isAlly(owner, target);
    }

    static boolean isAlly(ServerPlayer owner, LivingEntity other) {
        if (owner == other) return true;
        if (other instanceof AsenaWolfEntity wolf && wolf.isFormOwner(owner.getUUID())) return true;
        if (other instanceof EnkiduEntity friend && friend.isOwnedBy(owner)) return true;
        if (other instanceof Player player && owner.getTeam() != null && owner.getTeam() == player.getTeam()) return true;
        return VillageAffiliation.areProtectedAllies(owner.serverLevel(), owner, other);
    }

    static List<LivingEntity> enemies(ServerPlayer owner, Vec3 center, double radius) {
        return owner.serverLevel().getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius), target -> validEnemy(owner, target));
    }

    static void coneDamage(ServerPlayer owner, double range, double dotLimit, float damage,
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
        if (ninjutsu < 200) return NinjutsuPower.older(player, 1.0D + (ninjutsu - 100) / 500.0D);
        return NinjutsuPower.older(player, Math.min(3.0D, 1.0D + ninjutsu / 1000.0D));
    }

    static float scaledDamage(ServerPlayer player, float baseDamage) {
        return (float)(baseDamage * ninjutsuPower(player));
    }

    static MobEffectInstance hidden(net.minecraft.world.effect.MobEffect effect, int duration, int amplifier) {
        return new MobEffectInstance(effect, duration, amplifier, false, false, false);
    }

    static void setSpeedModifier(LivingEntity entity, UUID id, String name, double amount) {
        AttributeInstance speed=entity.getAttribute(Attributes.MOVEMENT_SPEED);if(speed==null)return;
        AttributeModifier old=speed.getModifier(id);if(old!=null)speed.removeModifier(old);
        speed.addTransientModifier(new AttributeModifier(id,name,amount,AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    static void clearSpeedModifier(ServerLevel level, UUID entityId, UUID modifierId) {
        Entity entity=level.getEntity(entityId);if(!(entity instanceof LivingEntity living))return;
        AttributeInstance speed=living.getAttribute(Attributes.MOVEMENT_SPEED);if(speed==null)return;
        AttributeModifier old=speed.getModifier(modifierId);if(old!=null)speed.removeModifier(old);
    }

    static void noTarget(ServerPlayer player) {
        player.displayClientMessage(ModText.text("message.no_valid_target"), true);
    }

    static boolean isProjectile(Entity entity) {
        return entity instanceof Projectile || entity instanceof AbstractJutsuProjectileEntity;
    }

    private interface Task {
        ServerLevel level();
        boolean tick();
        boolean belongs(UUID player);
        default void cleanup() { }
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
        private final List<JutsuModelEntity> arches = new ArrayList<>();
        private SanctuaryTask(ServerLevel level, UUID owner, Vec3 center, long expires, int tier) {
            this.level = level; this.owner = owner; this.center = center; this.expires = expires; this.tier = tier;
            this.archRadius = tier == 3 ? 540.0D : 5.4D;
            this.barrierRadius = tier == 3 ? 625.0D : 6.25D;
            this.protectionRadiusSqr = tier == 3 ? 360000.0D : 36.0D;
            this.health = tier == 3 ? 560000.0F : 700.0F;
            for (int i = 0; i < 7; i++) {
                double angle = Math.PI * 2.0D * i / 7.0D;
                Vec3 out = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
                arches.add(JutsuModelEntity.facing(level, "nation_ps_arch", center.add(out.scale(archRadius)), out,
                        tier == 3 ? 80.0F : 0.8F, tier == 3 ? 90000 : 900));
            }
            if (tier == 3) {
                arches.add(JutsuModelEntity.facing(level, "nation_ps_tree", center, new Vec3(0, 0, 1), 80.0F, 90000));
            }
        }
        @Override public ServerLevel level() { return level; }
        @Override public boolean belongs(UUID player) { return owner.equals(player); }
        @Override public boolean tick() {
            if (level.getGameTime() >= expires || health <= 0) return false;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
            if (caster == null || !caster.isAlive()) return false;
            int chakraPayment = tier == 3 ? 50
                    : level.getGameTime() % 20 == 0 ? 10 : 0;
            if (chakraPayment > 0 && !consumeRawChakra(caster, chakraPayment)) {
                caster.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
                return false;
            }
            absorbIncomingProjectiles();
            if (tier == 3 && level.getGameTime() % 5 == 0) healSupremeSanctuary(caster);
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
                if (level.getGameTime() % 20 == 0) PalestineClanManager.anka(leaf, 0.12F);   // one wave in four is seen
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
            ClanWork.sound(level, impact, SoundEvents.SHIELD_BLOCK, 0.8F, 1.3F);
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
            arches.forEach(Entity::discard);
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

    private static final class WhiteHartMountTask implements Task {
        private static final int[] CHAKRA_PER_SECOND={5,10,20,50};
        private final ServerLevel level; private final UUID owner,hart;private int tier=1;
        private WhiteHartMountTask(ServerLevel level,UUID owner,WhiteHartEntity entity){this.level=level;this.owner=owner;this.hart=entity.getUUID();entity.setSpeedTier(tier);}
        private void advanceTier(ServerPlayer rider){tier=tier%4+1;Entity entity=level.getEntity(hart);if(entity instanceof WhiteHartEntity deer)deer.setSpeedTier(tier);rider.displayClientMessage(ModText.text("message.heritage.white_hart_tier",tier,CHAKRA_PER_SECOND[tier-1]),true);}
        @Override public ServerLevel level(){return level;} @Override public boolean belongs(UUID player){return owner.equals(player);}
        @Override public boolean tick(){ServerPlayer rider=level.getServer().getPlayerList().getPlayer(owner);Entity entity=level.getEntity(hart);if(rider==null||!rider.isAlive()||!(entity instanceof WhiteHartEntity deer)||!deer.isAlive())return false;if(rider.getVehicle()!=deer)rider.startRiding(deer,true);deer.setSpeedTier(tier);if(rider.tickCount%20==0&&!consumeRawChakra(rider,CHAKRA_PER_SECOND[tier-1]))return false;deer.fallDistance=0.0F;return true;}
        @Override public void cleanup(){WHITE_HARTS.remove(owner);ServerPlayer rider=level.getServer().getPlayerList().getPlayer(owner);if(rider!=null&&rider.getVehicle()!=null&&rider.getVehicle().getUUID().equals(hart))rider.stopRiding();Entity entity=level.getEntity(hart);if(entity!=null)entity.discard();}
    }

    private static JutsuModelEntity mist(ServerLevel level, Vec3 at, float scale, int life) {
        return JutsuModelEntity.at(level, "nation_en_mist", ClanWork.onGround(level, at), scale, life);
    }

    private static final class MistVeilTask implements Task {
        private final ServerLevel level;private final UUID owner;private final Vec3 center;private final long expires;private final UUID slowId=UUID.randomUUID();private final Set<UUID> slowed=new HashSet<>();
        private MistVeilTask(ServerLevel level,UUID owner,Vec3 center,long expires){this.level=level;this.owner=owner;this.center=center;this.expires=expires;
            for(int ring=0;ring<4;ring++)for(int i=0,n=ring==0?1:ring*6;i<n;i++)mist.add(mist(level,ClanWork.around(center,ring*10.5D,i*Math.PI*2/n+ring),1.7F,805));}
        private final List<JutsuModelEntity> mist=new ArrayList<>();
        @Override public ServerLevel level(){return level;}@Override public boolean belongs(UUID player){return owner.equals(player);}
        @Override public boolean tick(){ServerPlayer caster=level.getServer().getPlayerList().getPlayer(owner);long now=level.getGameTime();if(caster==null||!caster.isAlive()||now>=expires)return false;
            Set<UUID> current=new HashSet<>();for(LivingEntity target:enemies(caster,center,36.0D)){current.add(target.getUUID());if(slowed.add(target.getUUID()))setSpeedModifier(target,slowId,"Avalon mist slow",-0.15D);target.addEffect(hidden(MobEffects.BLINDNESS,30,0));}for(UUID id:List.copyOf(slowed))if(!current.contains(id)){clearSpeedModifier(level,id,slowId);slowed.remove(id);}
            return true;}
        @Override public void cleanup(){for(UUID id:slowed)clearSpeedModifier(level,id,slowId);slowed.clear();mist.forEach(Entity::discard);}
    }

    private static final class MistwoodPoisonPoolTask implements Task {
        private final ServerLevel level; private final UUID owner; private final Vec3 center; private final long expires;
        private MistwoodPoisonPoolTask(ServerLevel level, UUID owner, Vec3 center, long expires) {this.level=level;this.owner=owner;this.center=center;this.expires=expires;}
        @Override public ServerLevel level(){return level;} @Override public boolean belongs(UUID player){return owner.equals(player);}
        @Override public boolean tick(){ServerPlayer caster=level.getServer().getPlayerList().getPlayer(owner);long now=level.getGameTime();if(caster==null||now>=expires)return false;
            if(now%10==0){for(LivingEntity target:enemies(caster,center,2.5D))target.addEffect(new MobEffectInstance(MobEffects.POISON,50,5,false,true,true));}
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
        private void spawnVolley(ServerPlayer caster,Vec3 target){if(cancelled)return;BlockPos ground=findGround(level,BlockPos.containing(target));PENDING_TASKS.add(new MorriganDenseVolleyTask(level,owner,Vec3.atBottomCenterOf(ground)));JutsuModelEntity.facing(level,"nation_en_morgan",Vec3.atBottomCenterOf(ground).add(0,9,0),horizontalLook(caster).reverse(),0.6F,70);level.playSound(null,ground,SoundEvents.CROSSBOW_SHOOT,SoundSource.PLAYERS,1.4F,0.65F);}
        @Override public void cleanup(){ServerPlayer caster=level.getServer().getPlayerList().getPlayer(owner);if(caster!=null)restore(caster);else discardBody();}
    }

    private static final class MorriganDenseVolleyTask implements Task {
        private final ServerLevel level;private final UUID owner;private final Vec3 center;private int layer,x=-10,z=-10;
        private MorriganDenseVolleyTask(ServerLevel level,UUID owner,Vec3 center){this.level=level;this.owner=owner;this.center=center;}
        @Override public ServerLevel level(){return level;}@Override public boolean belongs(UUID player){return owner.equals(player);}
        @Override public boolean tick(){ServerPlayer caster=level.getServer().getPlayerList().getPlayer(owner);if(caster==null||!caster.isAlive())return false;int spawned=0;while(layer<4&&spawned<64){int px=x,pz=z,currentLayer=layer;advance();if(px*px+pz*pz>100)continue;Vec3 pos=center.add(px+0.5D,14.0D+currentLayer*4.0D,pz+0.5D);ClanProjectileEntity arrow=new ClanProjectileEntity(level,caster,new Vec3(0,-1,0),"morrigan_poison_arrow",2.2D,16.0F,0.15D,null,false);arrow.setPos(pos.x,pos.y,pos.z);level.addFreshEntity(arrow);if((px&1)==0&&(pz&1)==0)JutsuModelEntity.on(level,"nation_en_arrow",arrow,0.7F,60);/* shortcut: one arrow in four is drawn, draw more when a thousand models are cheap */spawned++;}return layer<4;}
        private void advance(){z++;if(z>10){z=-10;x++;if(x>10){x=-10;layer++;}}}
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
            if (now % 5 != 0) return;
            JutsuModelEntity.flying(level, "nation_cn_roar", origin.add(0, -1.2D, 0), direction.scale(1.0D), 0.6F, 12);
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
