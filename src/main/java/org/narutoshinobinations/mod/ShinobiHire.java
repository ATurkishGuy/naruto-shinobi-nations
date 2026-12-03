package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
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
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * Shinobi hired from an organisation (PLAN_CIRAKLIK_KIRALAMA_ANLASMA.md, part 2): the active Kage pays Ryo and the
 * chosen members come to the village for 7, 30 or 90 days, into the Kage's squad and belonging to the village (its
 * shinobi leave them be). When the days are up they go back to their organisation; one who dies does not come back.
 * A new organisation is one more line in {@link Org}.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class ShinobiHire {
    public static final int[] DAYS = {7, 30, 90};
    static final String UNTIL = "NsnHiredUntil", ORG = "NsnHireOrg";

    public enum Org {
        AKATSUKI("akatsuki", 360, NarutoNpcVariant.ITACHI, NarutoNpcVariant.KISAME, NarutoNpcVariant.DEIDARA, NarutoNpcVariant.SASORI,
                NarutoNpcVariant.HIDAN, NarutoNpcVariant.KAKUZU, NarutoNpcVariant.PAIN, NarutoNpcVariant.KONAN,
                NarutoNpcVariant.OBITO, NarutoNpcVariant.ZETSU),
        TAKA("taka", 180, NarutoNpcVariant.SUIGETSU, NarutoNpcVariant.KARIN, NarutoNpcVariant.JUGO),
        SWORDSMEN("swordsmen", 240, BuiltInOrganization.SEVEN_SWORDSMEN.roster()),
        SOUND("sound", 360, BuiltInOrganization.SOUND.roster());

        public final String key;
        /** Ryo for one member for 7 days: an Akatsuki member 360, one of the Seven Swordsmen 240, of Taka 180. */
        public final int weekly;
        public final List<NarutoNpcVariant> members;

        Org(String key, int weekly, NarutoNpcVariant... members) {
            this(key, weekly, List.of(members));
        }

        Org(String key, int weekly, List<NarutoNpcVariant> members) {
            this.key = key;
            this.weekly = weekly;
            this.members = members;
        }

        public static Org fromKey(String key) {
            for (Org org : values()) if (org.key.equals(key)) return org;
            return null;
        }
    }

    private ShinobiHire() {
    }

    /** Before discounts: the organisation's weekly price for each member, by the day. */
    public static int base(Org org, int members, int days) {
        return (int) Math.round((double) members * org.weekly * days / 7.0D);
    }

    /** Ryo for these members for these days: a quarter off all of them, a fifth off 90 days. */
    public static int price(Org org, int members, int days) {
        double price = base(org, members, days);
        if (members >= org.members.size()) price *= 0.75D;
        if (days >= 90) price *= 0.8D;
        return (int) Math.round(price);
    }

    public static boolean isHired(NarutoNpcEntity npc) {
        return npc.getPersistentData().contains(UNTIL);
    }

    /** One whose days are up (it goes back to its organisation the next time it is loaded and ticks). */
    static boolean expired(NarutoNpcEntity npc, long now) {
        return isHired(npc) && now > npc.getPersistentData().getLong(UNTIL);
    }

    // ---------------------------------------------------------------- hiring

    /** "ok" or why not: not_kage, members, days, busy, dead, ryo. */
    public static String hire(ServerPlayer kage, Org org, List<NarutoNpcVariant> wanted, int days) {
        ShinobiVillage village = PlayerNinjaProgressData.village(kage);
        if (village == null || !VillageGovernanceData.get(kage.serverLevel()).isActiveKage(kage)) return "not_kage";
        Set<NarutoNpcVariant> members = new LinkedHashSet<>(wanted);
        if (org == null || members.isEmpty() || !org.members.containsAll(members)) return "members";
        boolean okDays = false;
        for (int d : DAYS) okDays |= d == days;
        if (!okDays) return "days";
        MinecraftServer server = kage.getServer();
        Data data = Data.get(server);
        long now = server.overworld().getGameTime();
        for (NarutoNpcVariant member : members) {
            if (data.busy(member, now)) return "busy";
            if (dead(server, member)) return "dead";
        }
        int price = price(org, members.size(), days);
        if (!NarutoNpcEntity.payRyo(kage, price)) return "ryo";
        long until = now + days * 24000L;
        ServerLevel level = kage.serverLevel();
        BlockPos center = villageCenter(kage, village);
        Contract contract = new Contract(village.key(), org.key, new ArrayList<>(), kage.getUUID(), until);
        int i = 0;
        for (NarutoNpcVariant member : members) {
            NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(level);
            if (npc == null) continue;
            double angle = Math.PI * 2 * i++ / members.size();
            int x = center.getX() + (int) Math.round(Math.cos(angle) * 4), z = center.getZ() + (int) Math.round(Math.sin(angle) * 4);
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            npc.setVariant(member);
            npc.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
            npc.getPersistentData().putLong(UNTIL, until);
            npc.getPersistentData().putString(ORG, org.key);
            npc.restoreOwner(kage.getUUID(), village.key());   // a manual spawn: no population or unique limit
            if (!level.addFreshEntity(npc)) continue;
            npc.assignOrder(kage, NarutoNpcEntity.ShinobiOrder.GUARD, at);
            contract.members.add(member.key());
        }
        data.contracts.add(contract);
        data.setDirty();
        kage.sendSystemMessage(ModText.text("message.hire.signed", ModText.text("hire.org." + org.key), contract.members.size(), days, price)
                .withStyle(ChatFormatting.GOLD));
        SquadManager.sync(kage);
        return "ok";
    }

    /** A named member killed for good: no organisation sends the dead. */
    private static boolean dead(MinecraftServer server, NarutoNpcVariant member) {
        NarutoWorldData world = NarutoWorldData.get(server.overworld());
        return world.wasSpawned(member) && !world.isAlive(member);
    }

    private static BlockPos villageCenter(ServerPlayer kage, ShinobiVillage village) {
        ShinobiMapZones.Zone zone = switch (village) {
            case LEAF -> ShinobiMapZones.Zone.KONOHA;
            case SAND -> ShinobiMapZones.Zone.SUNAGAKURE;
            case MIST -> ShinobiMapZones.Zone.KIRIGAKURE;
            case CLOUD -> ShinobiMapZones.Zone.KUMOGAKURE;
            case STONE -> ShinobiMapZones.Zone.IWAGAKURE;
        };
        // in the shinobi world the village's own place; elsewhere (a test, another world) beside the Kage
        if (kage.level().dimension() != ShinobiDimensions.SHINOBI_WORLD || zone == null) return kage.blockPosition();
        return zone.horizontalCenter();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 200 != 0) return;
        MinecraftServer server = event.getServer();
        Data data = Data.get(server);
        long now = server.overworld().getGameTime();
        boolean changed = data.contracts.removeIf(contract -> {
            if (now <= contract.until) return false;
            ServerPlayer kage = server.getPlayerList().getPlayer(contract.kage);
            if (kage != null) kage.sendSystemMessage(ModText.text("message.hire.ended", ModText.text("hire.org." + contract.org))
                    .withStyle(ChatFormatting.YELLOW));
            return true;
        });
        if (changed) data.setDirty();
    }

    @SubscribeEvent
    public static void commands(net.minecraftforge.event.RegisterCommandsEvent event) {
        event.getDispatcher().register(net.minecraft.commands.Commands.literal("naruto_shinobi_nations")
                .then(net.minecraft.commands.Commands.literal("hire").executes(c -> {
                    open(c.getSource().getPlayerOrException());
                    return 1;
                })));
    }

    // ---------------------------------------------------------------- the record

    record Contract(String village, String org, List<String> members, UUID kage, long until) {
    }

    static final class Data extends SavedData {
        private static final String NAME = "naruto_shinobi_nations_hire";
        final List<Contract> contracts = new ArrayList<>();

        static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, NAME);
        }

        boolean busy(NarutoNpcVariant member, long now) {
            return contracts.stream().anyMatch(c -> c.until >= now && c.members.contains(member.key()));
        }

        static Data load(CompoundTag tag) {
            Data data = new Data();
            for (Tag t : tag.getList("Contracts", Tag.TAG_COMPOUND)) {
                CompoundTag c = (CompoundTag) t;
                List<String> members = new ArrayList<>();
                for (Tag m : c.getList("Members", Tag.TAG_STRING)) members.add(m.getAsString());
                data.contracts.add(new Contract(c.getString("Village"), c.getString("Org"), members, c.getUUID("Kage"), c.getLong("Until")));
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag list = new ListTag();
            for (Contract contract : contracts) {
                CompoundTag c = new CompoundTag();
                c.putString("Village", contract.village);
                c.putString("Org", contract.org);
                ListTag members = new ListTag();
                contract.members.forEach(m -> members.add(StringTag.valueOf(m)));
                c.put("Members", members);
                c.putUUID("Kage", contract.kage);
                c.putLong("Until", contract.until);
                list.add(c);
            }
            tag.put("Contracts", list);
            return tag;
        }
    }

    // ---------------------------------------------------------------- the screen

    /** What the hiring screen shows: each organisation's members with a state, and this village's contracts. */
    static void open(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        Data data = Data.get(server);
        long now = server.overworld().getGameTime();
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        boolean kage = village != null && VillageGovernanceData.get(player.serverLevel()).isActiveKage(player);
        List<String> members = new ArrayList<>();   // "org:variant:state" 0 free, 1 hired by another village, 2 dead, 3 ours
        for (Org org : Org.values()) {
            for (NarutoNpcVariant member : org.members) {
                int state = dead(server, member) ? 2 : 0;
                for (Contract c : data.contracts) {
                    if (c.until >= now && c.members.contains(member.key())) state = village != null && c.village.equals(village.key()) ? 3 : 1;
                }
                members.add(org.key + ":" + member.key() + ":" + state);
            }
        }
        List<String> ours = new ArrayList<>();   // "org:days left:member,member"
        for (Contract c : data.contracts) {
            if (village != null && c.village.equals(village.key()) && c.until >= now) {
                ours.add(c.org + ":" + Math.max(1, (c.until - now + 23999) / 24000) + ":" + String.join(",", c.members));
            }
        }
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new Screen(kage, NarutoNpcEntity.countRyo(player) + (player.isCreative() ? 1_000_000 : 0), members, ours));
    }

    public record Screen(boolean kage, int ryo, List<String> members, List<String> contracts) {
        public static void encode(Screen p, FriendlyByteBuf b) {
            b.writeBoolean(p.kage);
            b.writeVarInt(p.ryo);
            b.writeCollection(p.members, (buf, s) -> buf.writeUtf(s, 64));
            b.writeCollection(p.contracts, (buf, s) -> buf.writeUtf(s, 512));
        }

        public static Screen decode(FriendlyByteBuf b) {
            return new Screen(b.readBoolean(), b.readVarInt(), b.readList(buf -> buf.readUtf(64)), b.readList(buf -> buf.readUtf(512)));
        }

        public static void handle(Screen p, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> ClientHandler.open(p));
            c.get().setPacketHandled(true);
        }
    }

    /** Days 0: just open the screen. */
    public record Request(String org, List<String> members, int days) {
        public static void encode(Request p, FriendlyByteBuf b) {
            b.writeUtf(p.org, 32);
            b.writeCollection(p.members, (buf, s) -> buf.writeUtf(s, 48));
            b.writeVarInt(p.days);
        }

        public static Request decode(FriendlyByteBuf b) {
            return new Request(b.readUtf(32), b.readList(buf -> buf.readUtf(48)), b.readVarInt());
        }

        public static void handle(Request p, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> {
                ServerPlayer player = c.get().getSender();
                if (player == null) return;
                if (p.days > 0) {
                    List<NarutoNpcVariant> wanted = new ArrayList<>();
                    for (String key : p.members.stream().limit(32).toList()) {
                        NarutoNpcVariant variant = NarutoNpcVariant.fromKey(key);
                        if (variant != null) wanted.add(variant);
                    }
                    String result = hire(player, Org.fromKey(p.org), wanted, p.days);
                    if (!result.equals("ok")) player.sendSystemMessage(ModText.text("message.hire." + result).withStyle(ChatFormatting.RED));
                }
                open(player);
            });
            c.get().setPacketHandled(true);
        }
    }

    private static final class ClientHandler {
        static void open(Screen p) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new org.narutoshinobinations.mod.client.HireScreen(p));
        }
    }
}
