package org.narutoshinobinations.mod;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.network.NetworkEvent;

/**
 * Mobilization: a village's Kage calls every shinobi of the village (not the workers) home, where they fight
 * whoever attacks the village on its land and just around it. Called off the same way.
 */
public final class MobilizationData extends SavedData {
    private static final String NAME = "naruto_shinobi_nations_mobilization";
    /** How far around the village's land counts as "the village". */
    static final int MARGIN = 32;
    private final Set<String> villages = new LinkedHashSet<>();

    public static MobilizationData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(MobilizationData::load, MobilizationData::new, NAME);
    }

    public boolean mobilized(String village) {
        return village != null && villages.contains(village);
    }

    boolean toggle(String village) {
        boolean on = villages.add(village) || !villages.remove(village);
        setDirty();
        return on;
    }

    /** The village's own land, or within {@link #MARGIN} blocks of it. */
    static boolean inArea(ServerLevel level, String village, BlockPos pos) {
        VillageLandData land = VillageLandData.get(level);
        if (village.equals(land.ownerAt(pos))) return true;
        for (int[] d : new int[][]{{MARGIN, 0}, {-MARGIN, 0}, {0, MARGIN}, {0, -MARGIN}}) {
            if (village.equals(land.ownerAt(pos.offset(d[0], 0, d[1])))) return true;
        }
        return false;
    }

    /** Shinobi this close to the village's centre hear the call themselves (the village's bells and runners). */
    static final int HEARING = 256;
    private static final java.util.Map<String, Long> RELAY_CHECKED = new java.util.HashMap<>();
    private static final java.util.Map<String, Boolean> RELAY = new java.util.HashMap<>();

    /**
     * Do the village's shinobi far away hear the call too? Only through a Yamanaka of the village with Telepathy
     * on, on the village's land or near it. Checked once a second.
     */
    static boolean relayed(ServerLevel level, String village) {
        long now = level.getServer().overworld().getGameTime();
        Long checked = RELAY_CHECKED.get(village);
        if (checked != null && now - checked < 20) return RELAY.getOrDefault(village, false);
        RELAY_CHECKED.put(village, now);
        boolean relay = false;
        ServerLevel world = level.getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
        BlockPos center = world == null ? null : center(world, village);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            if (!village.equals(ShinobiWorkforceData.villageKey(player)) || !PlayerShinobiData.hasClan(player, ShinobiClan.YAMANAKA)
                    || !YamanakaClanJutsuManager.telepathyOn(player.getUUID()) || player.level() != world) continue;
            if (inArea(world, village, player.blockPosition())
                    || center != null && player.blockPosition().distSqr(center) <= (double) HEARING * HEARING) {
                relay = true;
                break;
            }
        }
        RELAY.put(village, relay);
        return relay;
    }

    /** Where the village's shinobi gather: the main village's centre, or the centre chunk of its land. */
    static BlockPos center(ServerLevel level, String village) {
        BlockPos main = ShinobiWorkforceData.villageCentre(level, village);
        if (main != null) return main;
        Long chunk = VillageLandData.get(level).centerChunk(village);
        return chunk == null ? null : new BlockPos(VillageLandRules.x(chunk) * 16 + 8, 64, VillageLandRules.z(chunk) * 16 + 8);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        villages.forEach(village -> list.add(StringTag.valueOf(village)));
        tag.put("Villages", list);
        return tag;
    }

    private static MobilizationData load(CompoundTag tag) {
        MobilizationData data = new MobilizationData();
        for (Tag raw : tag.getList("Villages", Tag.TAG_STRING)) data.villages.add(raw.getAsString());
        return data;
    }

    /** The mobilization button of the village management screen. */
    public record TogglePacket() {
        public static void encode(TogglePacket packet, FriendlyByteBuf buffer) {
        }

        public static TogglePacket decode(FriendlyByteBuf buffer) {
            return new TogglePacket();
        }

        public static void handle(TogglePacket packet, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                if (player == null) return;
                DiplomacyVillageRef ref = DiplomacyVillageRef.forPlayer(player);
                VillageStorageData.Context village = VillageStorageData.context(player);
                // the Kage (a custom village's owner) or an operator
                if (ref == null || !(player.hasPermissions(2) || VillageStorageData.isManager(player, village))) {
                    player.displayClientMessage(ModText.text("message.mobilization.kage_only"), true);
                    return;
                }
                boolean on = get(player.getServer()).toggle(ref.key());
                for (ServerPlayer member : player.getServer().getPlayerList().getPlayers()) {
                    DiplomacyVillageRef theirs = DiplomacyVillageRef.forPlayer(member);
                    if (theirs == null || !theirs.key().equals(ref.key())) continue;
                    member.sendSystemMessage(ModText.text(on ? "message.mobilization.on" : "message.mobilization.off", ref.name())
                            .withStyle(on ? ChatFormatting.RED : ChatFormatting.GREEN));
                    member.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(
                            ModText.text(on ? "message.mobilization.title_on" : "message.mobilization.title_off")
                                    .withStyle(on ? ChatFormatting.RED : ChatFormatting.GREEN)));
                }
                ModNetworking.syncVillageManagement(player);
            });
            context.get().setPacketHandled(true);
        }
    }
}
