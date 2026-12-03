package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/** Server-authoritative, rank-gated source of Tailed Beast Location Charts. */
public final class BijuuLocatorMissionManager {
    private static final String ROOT = "NarutoShinobiNationsBijuuLocatorMission";
    private static final String NEXT_DUE = "NextDue";
    private static final String ACTIVE = "Active";
    private static final String ROLE = "Role";
    private static final String NPC_VARIANT = "NpcVariant";
    private static final String NPC_UUID = "NpcUuid";
    private static final String CHART = "Chart";
    private static final String LAST_REMINDER = "LastReminder";
    private static final long DAY = 24000L;
    private static final int MAX_DELAY = (int)(15L * DAY);
    private static final long REMINDER_INTERVAL = 300L;
    private static final long DIALOGUE_INTERVAL = 60L;
    private static final Map<UUID, Dialogue> DIALOGUES = new HashMap<>();

    private BijuuLocatorMissionManager() {}

    public static void tick(ServerPlayer player) {
        tickDialogue(player);
        if (player.tickCount % 20 != 0) return;

        NinjaRank rank = PlayerNinjaProgressData.rank(player);
        if (rank.ordinal() < NinjaRank.HALF_KAGE.ordinal()) {
            clearAll(player);
            return;
        }
        if (rank == NinjaRank.HALF_KAGE && player.getServer() != null
                && player.getServer().getPlayerList().getPlayers().stream()
                .anyMatch(other -> other != player && PlayerNinjaProgressData.rank(other) == NinjaRank.KAGE)) {
            clearAll(player);
            return;
        }
        if (!ShinobiDimensions.isShinobiWorld(player.level())) return;

        String role = rank == NinjaRank.KAGE ? "kage" : "half_kage";
        CompoundTag data = data(player);
        if (data.contains(ROLE) && !role.equals(data.getString(ROLE))) {
            cancelActive(player, data);
            data.remove(NEXT_DUE);
        }
        data.putString(ROLE, role);
        long now = player.serverLevel().getGameTime();
        if (!data.contains(NEXT_DUE)) {
            schedule(player, data, now);
            return;
        }
        if (!data.getBoolean(ACTIVE)) {
            if (now < data.getLong(NEXT_DUE)) return;
            if (!activate(player, data, role)) data.putLong(NEXT_DUE, now + 200L);
            return;
        }
        if ("half_kage".equals(role)) tickHalfKageCall(player, data, now);
        else tickKageMessenger(player, data);
    }

    public static boolean interact(ServerPlayer player, NarutoNpcEntity npc) {
        CompoundTag data = data(player);
        if (!data.getBoolean(ACTIVE) || !"half_kage".equals(data.getString(ROLE))
                || DIALOGUES.containsKey(player.getUUID())) return false;
        NarutoNpcVariant expected = NarutoNpcVariant.fromKey(data.getString(NPC_VARIANT));
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        if (npc.getVariant() != expected || village == null
                || !VillageGovernanceData.isDefaultKage(npc.getVariant(), village)) return false;
        beginDialogue(player, data, npc, false);
        return true;
    }

    public static int forceDueNow(ServerPlayer player) {
        NinjaRank rank = PlayerNinjaProgressData.rank(player);
        if (rank.ordinal() < NinjaRank.HALF_KAGE.ordinal()) {
            player.sendSystemMessage(Component.translatable(
                    "command.naruto_shinobi_nations.bijuu_locator.rank_required").withStyle(ChatFormatting.RED));
            return 0;
        }
        CompoundTag data = data(player);
        cancelActive(player, data);
        data.putString(ROLE, rank == NinjaRank.KAGE ? "kage" : "half_kage");
        data.putLong(NEXT_DUE, player.serverLevel().getGameTime());
        player.sendSystemMessage(Component.translatable(
                "command.naruto_shinobi_nations.bijuu_locator.ready").withStyle(ChatFormatting.GREEN));
        return 1;
    }

    public static void onLogout(ServerPlayer player) {
        DIALOGUES.remove(player.getUUID());
    }

    public static void copy(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        CompoundTag oldPersistent = oldPlayer.getPersistentData();
        if (oldPersistent.contains(ROOT)) {
            newPlayer.getPersistentData().put(ROOT, oldPersistent.getCompound(ROOT).copy());
        }
    }

    private static boolean activate(ServerPlayer player, CompoundTag data, String role) {
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        if (village == null) return false;
        data.putBoolean(ACTIVE, true);
        data.putLong(LAST_REMINDER, Long.MIN_VALUE / 2L);
        if ("half_kage".equals(role)) {
            NarutoNpcVariant kage = defaultKage(village);
            NarutoWorldData world = NarutoWorldData.get(player.serverLevel());
            if (kage == null || !world.isAlive(kage) || world.position(kage) == null) {
                data.putBoolean(ACTIVE, false);
                data.remove(CHART);
                return false;
            }
            data.putString(NPC_VARIANT, kage.key());
            return true;
        }

        NarutoNpcEntity messenger = findMessenger(player, village);
        if (messenger == null) {
            data.putBoolean(ACTIVE, false);
            data.remove(CHART);
            return false;
        }
        data.putString(NPC_VARIANT, messenger.getVariant().key());
        data.putUUID(NPC_UUID, messenger.getUUID());
        messenger.assignOrder(player, NarutoNpcEntity.ShinobiOrder.FOLLOW, null);
        player.sendSystemMessage(Component.translatable(
                "message.naruto_shinobi_nations.bijuu_locator.kage_report_incoming",
                messenger.getDisplayName()).withStyle(ChatFormatting.GOLD));
        return true;
    }

    private static void tickHalfKageCall(ServerPlayer player, CompoundTag data, long now) {
        if (DIALOGUES.containsKey(player.getUUID()) || now - data.getLong(LAST_REMINDER) < REMINDER_INTERVAL) return;
        NarutoNpcVariant kage = NarutoNpcVariant.fromKey(data.getString(NPC_VARIANT));
        BlockPos pos = NarutoWorldData.get(player.serverLevel()).position(kage);
        if (pos == null) return;
        data.putLong(LAST_REMINDER, now);
        player.sendSystemMessage(Component.translatable(
                "message.naruto_shinobi_nations.bijuu_locator.kage_call",
                kage.displayComponent(), pos.getX(), pos.getY(), pos.getZ()).withStyle(ChatFormatting.GOLD));
    }

    private static void tickKageMessenger(ServerPlayer player, CompoundTag data) {
        if (DIALOGUES.containsKey(player.getUUID()) || !data.hasUUID(NPC_UUID)) return;
        Entity entity = player.serverLevel().getEntity(data.getUUID(NPC_UUID));
        if (!(entity instanceof NarutoNpcEntity messenger) || !messenger.isAlive()) {
            cancelActive(player, data);
            data.putLong(NEXT_DUE, player.serverLevel().getGameTime() + 200L);
            return;
        }
        if (messenger.distanceToSqr(player) <= 16.0D) {
            messenger.clearOrder(player);
            beginDialogue(player, data, messenger, true);
        } else if (!player.getUUID().equals(messenger.getCommanderUuid())
                || messenger.getShinobiOrder() != NarutoNpcEntity.ShinobiOrder.FOLLOW) {
            messenger.assignOrder(player, NarutoNpcEntity.ShinobiOrder.FOLLOW, null);
        }
    }

    private static NarutoNpcEntity findMessenger(ServerPlayer player, ShinobiVillage village) {
        ServerLevel shinobi = player.getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
        if (shinobi == null) return null;
        VillageGovernanceData governance = VillageGovernanceData.get(shinobi);
        List<NarutoNpcEntity> loaded = new ArrayList<>();
        for (Entity entity : shinobi.getAllEntities()) {
            if (entity instanceof NarutoNpcEntity npc && npc.isAlive()
                    && VillageAffiliation.of(npc.getVariant()) == village
                    && governance.effectiveNpcRank(npc.getVariant()) == NinjaRank.HALF_KAGE
                    && !VillageGovernanceData.isDefaultKage(npc.getVariant(), village)) loaded.add(npc);
        }
        if (!loaded.isEmpty()) {
            return loaded.stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        }

        NarutoWorldData world = NarutoWorldData.get(shinobi);
        for (NarutoNpcVariant variant : NarutoNpcVariant.uniqueCharacters()) {
            if (VillageAffiliation.of(variant) != village || !world.isAlive(variant)
                    || governance.effectiveNpcRank(variant) != NinjaRank.HALF_KAGE
                    || VillageGovernanceData.isDefaultKage(variant, village)) continue;
            BlockPos pos = world.position(variant);
            UUID uuid = world.uuid(variant);
            if (pos == null || uuid == null) continue;
            shinobi.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
            Entity entity = shinobi.getEntity(uuid);
            if (entity instanceof NarutoNpcEntity npc && npc.isAlive()) return npc;
        }
        return null;
    }

    private static void beginDialogue(ServerPlayer player, CompoundTag data, NarutoNpcEntity npc, boolean playerIsKage) {
        ItemStack chart = data.contains(CHART) ? ItemStack.of(data.getCompound(CHART))
                : BijuuLocatorChartItem.createMissionChart(player);
        data.put(CHART, chart.save(new CompoundTag()));
        TargetDetails details = targetDetails(player, chart);
        List<Component> lines = playerIsKage
                ? kageDialogue(player, npc, details)
                : halfKageDialogue(player, npc, details);
        DIALOGUES.put(player.getUUID(), new Dialogue(lines, 0, player.serverLevel().getGameTime(), chart));
        tickDialogue(player);
    }

    private static List<Component> halfKageDialogue(ServerPlayer player, NarutoNpcEntity kage, TargetDetails target) {
        return List.of(
                speech(kage.getDisplayName(), "message.naruto_shinobi_nations.bijuu_locator.half.1"),
                speech(player.getDisplayName(), "message.naruto_shinobi_nations.bijuu_locator.half.2"),
                speech(kage.getDisplayName(), "message.naruto_shinobi_nations.bijuu_locator.half.3", target.beast),
                speech(kage.getDisplayName(), target.reportKey, target.beast,
                        target.position.getX(), target.position.getY(), target.position.getZ()),
                speech(kage.getDisplayName(), "message.naruto_shinobi_nations.bijuu_locator.half.5"),
                speech(player.getDisplayName(), "message.naruto_shinobi_nations.bijuu_locator.half.6")
        );
    }

    private static List<Component> kageDialogue(ServerPlayer player, NarutoNpcEntity messenger, TargetDetails target) {
        return List.of(
                speech(messenger.getDisplayName(), "message.naruto_shinobi_nations.bijuu_locator.kage.1"),
                speech(player.getDisplayName(), "message.naruto_shinobi_nations.bijuu_locator.kage.2"),
                speech(messenger.getDisplayName(), "message.naruto_shinobi_nations.bijuu_locator.kage.3", target.beast),
                speech(messenger.getDisplayName(), target.reportKey, target.beast,
                        target.position.getX(), target.position.getY(), target.position.getZ()),
                speech(messenger.getDisplayName(), "message.naruto_shinobi_nations.bijuu_locator.kage.5"),
                speech(player.getDisplayName(), "message.naruto_shinobi_nations.bijuu_locator.kage.6")
        );
    }

    private static Component speech(Component speaker, String key, Object... args) {
        return Component.translatable("message.naruto_shinobi_nations.bijuu_locator.dialogue_line",
                speaker, Component.translatable(key, args)).withStyle(ChatFormatting.YELLOW);
    }

    private static TargetDetails targetDetails(ServerPlayer player, ItemStack chart) {
        CompoundTag tag = chart.getTag();
        BijuuType type = tag == null ? null : BijuuType.byKey(tag.getString("BijuuType"));
        Component beast = Component.translatable("bijuu.naruto_shinobi_nations."
                + (type == null ? BijuuType.KURAMA.key() : type.key()));
        BlockPos position = player.blockPosition();
        boolean sealed = false;
        if (tag != null && tag.hasUUID("BijuuLineage")) {
            UUID lineage = tag.getUUID("BijuuLineage");
            BijuuWorldData data = BijuuWorldData.get(player.serverLevel());
            BijuuWorldData.Resolved resolved = data.resolve(player.getServer(), lineage);
            if (resolved != null) position = resolved.position();
            BijuuWorldData.Entry entry = data.entry(lineage).orElse(null);
            sealed = entry != null && (entry.kind() == BijuuWorldData.HolderKind.PLAYER
                    || entry.kind() == BijuuWorldData.HolderKind.ENTITY);
        }
        String report = sealed
                ? "message.naruto_shinobi_nations.bijuu_locator.report.sealed"
                : "message.naruto_shinobi_nations.bijuu_locator.report.wild";
        return new TargetDetails(beast, position, report);
    }

    private static void tickDialogue(ServerPlayer player) {
        Dialogue dialogue = DIALOGUES.get(player.getUUID());
        if (dialogue == null) return;
        long now = player.serverLevel().getGameTime();
        if (now < dialogue.nextMessage) return;
        if (dialogue.index < dialogue.lines.size()) {
            player.sendSystemMessage(dialogue.lines.get(dialogue.index));
            dialogue.index++;
            dialogue.nextMessage = now + DIALOGUE_INTERVAL;
            return;
        }
        giveChart(player, dialogue.chart);
        CompoundTag data = data(player);
        data.putBoolean(ACTIVE, false);
        data.remove(CHART);
        data.remove(NPC_UUID);
        data.remove(NPC_VARIANT);
        schedule(player, data, now);
        DIALOGUES.remove(player.getUUID());
        player.sendSystemMessage(Component.translatable(
                "message.naruto_shinobi_nations.bijuu_locator.received").withStyle(ChatFormatting.GREEN));
    }

    private static void giveChart(ServerPlayer player, ItemStack chart) {
        if (chart.isEmpty()) return;
        if (!player.getInventory().add(chart)) player.drop(chart, false);
    }

    private static void schedule(ServerPlayer player, CompoundTag data, long now) {
        data.putLong(NEXT_DUE, now + 1L + player.getRandom().nextInt(MAX_DELAY));
    }

    private static void cancelActive(ServerPlayer player, CompoundTag data) {
        DIALOGUES.remove(player.getUUID());
        if (data.hasUUID(NPC_UUID) && player.getServer() != null) {
            ServerLevel shinobi = player.getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
            Entity entity = shinobi == null ? null : shinobi.getEntity(data.getUUID(NPC_UUID));
            if (entity instanceof NarutoNpcEntity npc) npc.clearOrder(player);
        }
        releaseUnusedReservation(player, data);
        data.putBoolean(ACTIVE, false);
        data.remove(CHART);
        data.remove(NPC_UUID);
        data.remove(NPC_VARIANT);
    }

    private static void releaseUnusedReservation(ServerPlayer player, CompoundTag data) {
        if (!data.contains(CHART)) return;
        ItemStack chart = ItemStack.of(data.getCompound(CHART));
        CompoundTag tag = chart.getTag();
        if (tag != null && tag.getBoolean("PlannedSpawn") && tag.hasUUID("BijuuLineage")) {
            BijuuWorldData.get(player.serverLevel()).remove(tag.getUUID("BijuuLineage"));
        }
    }

    private static void clearAll(ServerPlayer player) {
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(ROOT)) return;
        cancelActive(player, persistent.getCompound(ROOT));
        persistent.remove(ROOT);
    }

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(ROOT)) persistent.put(ROOT, new CompoundTag());
        return persistent.getCompound(ROOT);
    }

    private static NarutoNpcVariant defaultKage(ShinobiVillage village) {
        if (village == null) return null;
        return switch (village) {
            case LEAF -> NarutoNpcVariant.TSUNADE;
            case SAND -> NarutoNpcVariant.GAARA;
            case MIST -> NarutoNpcVariant.MEI;
            case CLOUD -> NarutoNpcVariant.RAIKAGE;
            case STONE -> NarutoNpcVariant.ONOKI;
        };
    }

    private record TargetDetails(Component beast, BlockPos position, String reportKey) {}

    private static final class Dialogue {
        private final List<Component> lines;
        private final ItemStack chart;
        private int index;
        private long nextMessage;

        private Dialogue(List<Component> lines, int index, long nextMessage, ItemStack chart) {
            this.lines = lines;
            this.index = index;
            this.nextMessage = nextMessage;
            this.chart = chart;
        }
    }
}
