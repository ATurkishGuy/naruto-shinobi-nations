package org.narutoshinobinations.mod;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/**
 * The server half of the in-game self-test (client/DevSelfTestClient), run only in a development game whose folder
 * holds {@code nsn_selftest.txt}, on a copy of a world. It sends a real gift team to the nearest other village and
 * writes every step to {@code nsn_selftest.log}, so the trip can be checked without anyone playing.
 */
public final class DevSelfTest {
    private DevSelfTest() {
    }

    public static Path log;
    /** The trip under test (0: none yet) and what is known of it, read by the client half. */
    public static volatile int caravan;
    public static volatile String phase = "";
    public static volatile boolean done;
    public static volatile String targetKey = "", targetName = "";
    private static final List<UUID> CARRIERS = new ArrayList<>();

    public static void say(String line) {
        try {
            if (log != null) Files.writeString(log, line + System.lineSeparator(), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception ignored) {
        }
        NarutoShinobiNationsMod.LOGGER.info("[selftest] {}", line);
    }

    /** Takes the (spectating) player to the village's n-th work zone, so its land loads; its job key, or null past the last. */
    public static String visit(MinecraftServer server, int n) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        player.setGameMode(GameType.SPECTATOR);
        List<WorkZoneData.Zone> zones = new ArrayList<>();
        for (WorkZoneData.Zone zone : WorkZoneData.get(server).zonesOf(ShinobiWorkforceData.villageKey(player))) {
            if (zone.job != WorkZoneData.Job.REPAIR && !zone.job.roaming()) zones.add(zone);
        }
        if (n >= zones.size()) return null;
        WorkZoneData.Zone zone = zones.get(n);
        ServerLevel level = server.getLevel(zone.dimension);
        BlockPos c = GiftCaravans.ground(level, zone.center());
        player.teleportTo(level, c.getX() + 0.5, c.getY() + 8, c.getZ() - 8.5, 0, 35);
        say("visiting " + zone.job.key() + " #" + zone.id + " at " + c.toShortString());
        return zone.job.key();
    }

    /** Every work zone of the player's village: its job, workers and what each loaded one is doing; the crafter's stations and orders. */
    public static void jobs(MinecraftServer server, String when) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        String village = ShinobiWorkforceData.villageKey(player);
        say("== jobs " + when + " (village " + village + ")");
        for (WorkZoneData.Zone zone : WorkZoneData.get(server).zonesOf(village)) {
            if (zone.job == WorkZoneData.Job.REPAIR) continue;
            ServerLevel level = server.getLevel(zone.dimension);
            StringBuilder line = new StringBuilder(zone.job.key() + " #" + zone.id + " '" + zone.name + "' workers " + zone.workers.size()
                    + (zone.outputChest != null ? " outputChest" : "") + (zone.localChest != null ? " localChest" : ""));
            if (level != null) {
                for (java.util.UUID id : zone.workers) {
                    if (level.getEntity(id) instanceof NarutoNpcEntity npc) {
                        line.append(" | ").append(npc.getDisplayName().getString()).append(": ").append(npc.workState().status).append(npc.isSleeping() ? " SLEEPING" : "")
                                .append(" @").append(npc.blockPosition().toShortString())
                                .append(npc.workState().status.equals("fetching") && npc.workState().fetchFrom != null
                                        ? " at " + npc.blockPosition().toShortString() + " -> store " + npc.workState().fetchFrom.toShortString()
                                        + " " + (int) Math.sqrt(npc.blockPosition().distSqr(npc.workState().fetchFrom)) + "m stuck " + npc.workState().stuckTicks
                                        + (level.isLoaded(npc.workState().fetchFrom) ? "" : " (store unloaded)") : "")
                                .append(npc.bag().isEmpty() ? "" : " (bag " + npc.bag().getItem(0) + ")");
                    }
                }
                if (zone.job == WorkZoneData.Job.RANCH) {   // 11-21: ranchers lay dead in a packed herd
                    var b = zone.box;
                    int animals = level.getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class,
                            net.minecraft.world.phys.AABB.of(b).inflate(1), a -> zone.contains(a.blockPosition())).size();
                    line.append(" || animals ").append(animals).append(" on ").append(b.getXSpan() * b.getZSpan()).append(" blocks");
                    for (java.util.UUID id : zone.workers) {
                        if (level.getEntity(id) instanceof NarutoNpcEntity npc) {
                            line.append(" | hp ").append((int) npc.getHealth()).append("/").append((int) npc.getMaxHealth())
                                    .append(npc.isSleeping() ? " sleeping" : "").append(npc.isDeadOrDying() ? " dying" : "");
                        }
                    }
                }
                if (zone.job == WorkZoneData.Job.CRAFT) {
                    CrafterJob.Stations st = CrafterJob.stations(level, zone);
                    line.append(" || tables ").append(st.tables().size()).append(" furnaces ").append(st.furnaces().size());
                }
            }
            say(line.toString());
        }
        for (CrafterJob.Demand d : CrafterJob.demands(village)) say("  crafter order: " + d.choices().get(0) + " x" + d.count());
        say("  courier jobs waiting: " + CourierService.get(server).requests(village).size());
    }

    // ---------------------------------------------------------------- in the player's own world: everything put back after

    private static GameType mode;
    private static long dayTime = -1;
    private static net.minecraft.world.phys.Vec3 home;
    private static net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> homeLevel;
    private static final java.util.Map<UUID, Integer> BORROWED = new java.util.LinkedHashMap<>();
    private static final List<Integer> TEMP_ZONES = new ArrayList<>();
    private static final List<UUID> SPAWNED = new ArrayList<>();
    /** The ranch-only test (copy of a world only): the brought kinds too, a pond, daylight. */
    public static volatile boolean broughtKinds;
    private static final java.util.Set<UUID> BEFORE = new java.util.HashSet<>();
    /** The job under test now and its zone. */
    public static volatile int testZone;

    public static void remember(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        mode = player.gameMode.getGameModeForPlayer();
        home = player.position();
        homeLevel = player.level().dimension();
        // by day: at night the workers go home to sleep, and the test saw only that (put back at the end)
        dayTime = server.overworld().getDayTime();   // other worlds take the overworld's time
        server.overworld().setDayTime(1000);
        say("player " + player.getName().getString() + " " + mode + " at " + player.blockPosition().toShortString() + " (put back at the end)");
    }

    /** Puts a worker to a zone the way the N screen does. */
    private static void put(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone) {
        WorkZones.leave(npc);
        npc.setWorkZone(zone.id);
        zone.workers.add(npc.getUUID());
        VillageRosterData.note(level, npc);
        WorkZoneData.get(level.getServer()).changed();
    }

    /** Borrows {@code n} loaded idle couriers (nearest the spot) for a zone; their own zone is remembered. */
    private static List<NarutoNpcEntity> borrow(ServerLevel level, WorkZoneData.Zone to, BlockPos near, int n) {
        WorkZoneData data = WorkZoneData.get(level.getServer());
        List<NarutoNpcEntity> got = new ArrayList<>();
        List<NarutoNpcEntity> idle = new ArrayList<>();
        for (WorkZoneData.Zone zone : data.zonesOf(to.village)) {
            if (zone.job != WorkZoneData.Job.COURIER) continue;
            for (UUID id : zone.workers) {
                if (!BORROWED.containsKey(id) && level.getEntity(id) instanceof NarutoNpcEntity npc && npc.giftCaravan == 0) idle.add(npc);
            }
        }
        idle.sort(java.util.Comparator.comparingDouble(npc -> npc.blockPosition().distSqr(near)));
        for (NarutoNpcEntity npc : idle) {
            if (got.size() >= n) break;
            BORROWED.put(npc.getUUID(), npc.workZone());
            put(level, npc, to);
            npc.teleportTo(near.getX() + 0.5, near.getY(), near.getZ() + 0.5);
            got.add(npc);
        }
        say("  borrowed " + got.size() + " couriers for " + to.job.key() + " #" + to.id);
        return got;
    }

    /** An open field near the village centre (natural ground, fairly flat, in no zone) for a test ranch. */
    private static BlockPos field(ServerLevel level, String village, BlockPos center) {
        WorkZoneData data = WorkZoneData.get(level.getServer());
        for (int r = 24; r <= 320; r += 8) {
            for (int a = 0; a < 16; a++) {
                double angle = a * Math.PI / 8;
                BlockPos c = new BlockPos(center.getX() + (int) (Math.cos(angle) * r), 0, center.getZ() + (int) (Math.sin(angle) * r));
                if (!level.hasChunk(c.getX() >> 4, c.getZ() >> 4)) continue;
                int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
                boolean ok = true;
                for (int dx = 0; dx < 12 && ok; dx++) for (int dz = 0; dz < 12 && ok; dz++) {   // fairly flat, no water, no wooden building
                    int x = c.getX() + dx, z = c.getZ() + dz;
                    int h = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    net.minecraft.world.level.block.state.BlockState ground = level.getBlockState(new BlockPos(x, h - 1, z));
                    if (Math.abs(h - y) > 3 || !ground.getFluidState().isEmpty() || ground.hasBlockEntity()
                            || ground.is(net.minecraft.tags.BlockTags.LOGS) || ground.is(net.minecraft.tags.BlockTags.PLANKS)) ok = false;
                    for (WorkZoneData.Zone zone : data.zonesOf(village)) {
                        if (zone.job != WorkZoneData.Job.REPAIR && !zone.job.roaming() && zone.contains(new BlockPos(x, h, z))) ok = false;
                    }
                }
                if (ok) return new BlockPos(c.getX(), y, c.getZ());
            }
        }
        return null;
    }

    private static BlockPos villageCenter(ServerLevel level, String village, ServerPlayer player) {
        BlockPos c = MobilizationData.center(level, village);
        return c != null ? c : player.blockPosition();
    }

    /** The repairers: who works the village's repair pieces, what the count says; three couriers lent if nobody does. */
    public static void repairStart(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        String village = ShinobiWorkforceData.villageKey(player);
        WorkZoneData data = WorkZoneData.get(server);
        int pieces = 0, workers = 0;
        WorkZoneData.Zone first = null;
        for (WorkZoneData.Zone zone : data.zonesOf(village)) {
            if (zone.job != WorkZoneData.Job.REPAIR) continue;
            pieces++;
            workers += zone.workers.size();
            if (first == null || !zone.workers.isEmpty() && first.workers.isEmpty()) first = zone;
            RepairNeeds.watch(zone, zone.snapshot, false, server.overworld().getGameTime());
        }
        say("== repair: " + pieces + " pieces, " + workers + " repairers, off " + data.repairOff(village)
                + (first == null ? "" : ", save in use '" + first.snapshot + "'"));
        if (first == null) return;
        testZone = first.id;
        ServerLevel level = server.getLevel(first.dimension);
        BlockPos c = villageCenter(level, village, player);
        if (workers == 0 && !first.snapshot.isEmpty()) borrow(level, first, GiftCaravans.ground(level, c), 3);
        player.setGameMode(GameType.SPECTATOR);
        BlockPos top = GiftCaravans.ground(level, c);
        player.teleportTo(level, c.getX() + 0.5, top.getY() + 20, c.getZ() + 0.5, 0, 60);
    }

    /** Every repairer of the village: where, what it does, what it carries; the count; the crafter's orders. */
    public static void repairReport(MinecraftServer server, String when) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        String village = ShinobiWorkforceData.villageKey(player);
        int wrong = 0;
        boolean all = true;
        StringBuilder line = new StringBuilder("repair " + when + ":");
        for (WorkZoneData.Zone zone : WorkZoneData.get(server).zonesOf(village)) {
            if (zone.job != WorkZoneData.Job.REPAIR) continue;
            int n = RepairNeeds.wrongCount(zone);
            if (n > 0) wrong += n;
            all &= RepairNeeds.counted(zone);
            ServerLevel level = server.getLevel(zone.dimension);
            for (UUID id : zone.workers) {
                if (level != null && level.getEntity(id) instanceof NarutoNpcEntity npc) {
                    line.append(" | ").append(npc.getDisplayName().getString()).append(" #").append(npc.workZone()).append(": ")
                            .append(npc.workState().status).append(" at ").append(npc.blockPosition().toShortString())
                            .append(" found ").append(npc.workState().found.size()).append(bag(npc))
                            .append(" [piece ").append(npc.workState().repairZone).append(" scan ").append(npc.workState().scanIndex)
                            .append(" pass ").append(npc.workState().layer).append(" cd ").append(npc.workState().cooldown)
                            .append(" seen ").append(npc.workState().repairSeen.size()).append(" target ").append(npc.getTarget() == null ? "-" : npc.getTarget().getName().getString())
                            .append(" goals ").append(npc.goalSelectorRunning()).append(']');
                }
            }
        }
        say(line.append(" || wrong blocks ").append(wrong).append(all ? "" : " (count running)").toString());
        say("  " + RepairNeeds.summary(server, village));
        for (CrafterJob.Demand d : CrafterJob.demands(village)) say("  crafter order: " + d.choices().get(0) + " x" + d.count());
    }

    private static String bag(NarutoNpcEntity npc) {
        StringBuilder s = new StringBuilder();
        int shown = 0, tools = 0;
        for (int i = 0; i < npc.bag().getContainerSize(); i++) {
            ItemStack stack = npc.bag().getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.isDamageableItem()) {
                tools++;
                continue;
            }
            if (shown < 5) s.append(shown++ == 0 ? " (bag " : ", ").append(stack);
        }
        if (tools > 0) s.append(shown == 0 ? " (" : ", ").append(tools).append(" tools");
        return shown == 0 && tools == 0 ? "" : s.append(")").toString();
    }

    /** A test ranch in an open field: six animals, two couriers lent as ranchers; no fences built. */
    public static void ranchStart(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        String village = ShinobiWorkforceData.villageKey(player);
        ServerLevel level = player.serverLevel();
        BlockPos spot = field(level, village, villageCenter(level, village, player));
        if (spot == null) {
            say("FAIL no open field for a test ranch");
            testZone = 0;
            return;
        }
        WorkZoneData.Zone zone = WorkZoneData.get(server).create("Test Ranch", WorkZoneData.Job.RANCH, village, player.getUUID(), level.dimension());
        zone.box = new net.minecraft.world.level.levelgen.structure.BoundingBox(spot.getX(), spot.getY() - 4, spot.getZ(), spot.getX() + 11, spot.getY() + 8, spot.getZ() + 11);
        zone.buildFarm = false;
        for (net.minecraft.world.entity.animal.Animal a : level.getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class,
                net.minecraft.world.phys.AABB.of(zone.box).inflate(8))) BEFORE.add(a.getUUID());   // the player's own animals stay
        TEMP_ZONES.add(zone.id);
        testZone = zone.id;
        say("== ranch #" + zone.id + " at " + spot.toShortString() + "; feed in the stores: wheat " + WorkerJobs.storeHas(level, zone, s -> s.is(Items.WHEAT))
                + ", shears " + WorkerJobs.storeHas(level, zone, WorkerJobs::isShears));
        net.minecraft.world.entity.EntityType<?>[] kinds = {net.minecraft.world.entity.EntityType.COW, net.minecraft.world.entity.EntityType.COW,
                net.minecraft.world.entity.EntityType.SHEEP, net.minecraft.world.entity.EntityType.SHEEP,
                net.minecraft.world.entity.EntityType.PIG, net.minecraft.world.entity.EntityType.PIG};
        for (int i = 0; i < kinds.length; i++) {
            net.minecraft.world.entity.Entity animal = kinds[i].create(level);
            BlockPos at = GiftCaravans.ground(level, spot.offset(2 + i % 3 * 3, 0, 3 + i / 3 * 4));
            animal.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            ShinobiSpawnRules.markManualSpawn(animal);   // as if from a spawn egg: the shinobi world turns other animals away
            level.addFreshEntity(animal);
            SPAWNED.add(animal.getUUID());
        }
        List<NarutoNpcEntity> ranchers = borrow(level, zone, GiftCaravans.ground(level, spot.offset(6, 0, 6)), 2);
        if (broughtKinds) brought(level, zone, spot, player, ranchers);
        player.setGameMode(GameType.SPECTATOR);
        // close over it for the brought kinds, so they can be made out in the pictures
        if (broughtKinds) player.teleportTo(level, spot.getX() + 6.0, spot.getY() + 8, spot.getZ() - 1.5, 0, 58);
        else player.teleportTo(level, spot.getX() + 6.5, spot.getY() + 12, spot.getZ() - 6.5, 0, 45);
    }

    /**
     * 11-21: kinds not picked in the N screen, brought the ways a player brings them: cod and axolotls out of a bucket
     * into a pond, goats and foxes on a lead, rabbits from eggs. The rancher should take them on by itself.
     */
    private static void brought(ServerLevel level, WorkZoneData.Zone zone, BlockPos spot, ServerPlayer player, List<NarutoNpcEntity> ranchers) {
        level.setDayTime(1000);
        // two ponds: axolotls hunt fish (the first run's cod were eaten)
        for (int[] corner : new int[][]{{8, 8}, {9, 0}}) {
            for (int x = corner[0]; x <= corner[0] + 2; x++) for (int z = corner[1]; z <= corner[1] + 2; z++) {
                BlockPos top = GiftCaravans.ground(level, spot.offset(x, 0, z)).below();
                level.setBlock(top, net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(), 3);
                level.setBlock(top.below(), net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(), 3);
            }
        }
        BlockPos axolotlPond = GiftCaravans.ground(level, spot.offset(9, 0, 9)).below();
        BlockPos codPond = GiftCaravans.ground(level, spot.offset(10, 0, 1)).below();
        for (var type : List.of(net.minecraft.world.entity.EntityType.COD, net.minecraft.world.entity.EntityType.COD,
                net.minecraft.world.entity.EntityType.AXOLOTL, net.minecraft.world.entity.EntityType.AXOLOTL)) {
            BlockPos pond = type == net.minecraft.world.entity.EntityType.COD ? codPond : axolotlPond;
            net.minecraft.world.entity.Entity made = type.spawn(level, pond, net.minecraft.world.entity.MobSpawnType.BUCKET);
            if (made instanceof net.minecraft.world.entity.animal.Bucketable fish) fish.setFromBucket(true);
            say("  from a bucket: " + type.getDescription().getString() + (made != null && made.isAlive() ? " in the pond" : " GONE"));
            if (made != null) SPAWNED.add(made.getUUID());
        }
        for (var type : List.of(net.minecraft.world.entity.EntityType.GOAT, net.minecraft.world.entity.EntityType.GOAT,
                net.minecraft.world.entity.EntityType.FOX, net.minecraft.world.entity.EntityType.FOX)) {
            var mob = type.create(level);
            BlockPos at = GiftCaravans.ground(level, spot.offset(2, 0, 9));
            mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            mob.setLeashedTo(player, false);   // led in on a lead
            boolean joined = level.addFreshEntity(mob);
            mob.dropLeash(true, false);
            say("  on a lead: " + type.getDescription().getString() + (joined && mob.isAlive() ? " in" : " TURNED AWAY"));
            SPAWNED.add(mob.getUUID());
        }
        for (int i = 0; i < 2; i++) {
            var rabbit = net.minecraft.world.entity.EntityType.RABBIT.spawn(level, GiftCaravans.ground(level, spot.offset(5, 0, 9)),
                    net.minecraft.world.entity.MobSpawnType.SPAWN_EGG);
            if (rabbit != null) SPAWNED.add(rabbit.getUUID());
        }
        for (NarutoNpcEntity npc : ranchers) {   // feed for each kind, so the breeding can be seen
            WorkerJobs.keep(npc, new ItemStack(Items.WHEAT, 16));
            WorkerJobs.keep(npc, new ItemStack(Items.KELP, 16));
            WorkerJobs.keep(npc, new ItemStack(Items.CARROT, 16));
            WorkerJobs.keep(npc, new ItemStack(Items.SWEET_BERRIES, 16));
            WorkerJobs.keep(npc, new ItemStack(Items.TROPICAL_FISH_BUCKET, 2));
        }
        say("  picked kinds at first: " + zone.animalCaps.keySet());
    }

    /** The alchemy screens' pictures: an Alchemy Table opened with three Uchiha tubes, salt and the Uchiha catalyst in it. */
    public static void openTable(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        player.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inventory, p) -> new AlchemyTableBlock.Menu(id, inventory,
                net.minecraft.world.inventory.ContainerLevelAccess.NULL), net.minecraft.network.chat.Component.translatable("container.naruto_shinobi_nations.alchemy_table")));
        if (player.containerMenu instanceof AlchemyTableBlock.Menu menu) {
            for (int i = 0; i < 3; i++) menu.getSlot(i).set(AlchemyItems.BloodSampleItem.of(ShinobiClan.UCHIHA, "Itachi", 95, true));
            menu.getSlot(3).set(new ItemStack(ModItems.SEPARATING_SALT.get()));
            menu.getSlot(4).set(new ItemStack(Items.BLAZE_POWDER));
            menu.broadcastChanges();
        }
        say("alchemy table opened");
    }

    // ---------------------------------------------------------------- hiring and deals in a real world (second line "hire")

    private static final List<UUID> HIRED = new ArrayList<>();
    private static boolean permanentWasOff;
    private static net.minecraft.server.level.ServerPlayer seller;
    private static int dealId;

    /** The player becomes the village's Kage (Permanent Kage) in the copy, and gets Ryo; survival so the Ryo is really paid. */
    public static void hireSetup(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        say("hire: player village " + (village == null ? "none" : village.key()) + ", dimension " + player.level().dimension().location());
        if (village == null) {
            PlayerNinjaProgressData.setVillage(player, ShinobiVillage.LEAF);
            say("  joined leaf for the test (copy only)");
        }
        ShinobiWorldSettingsData settings = ShinobiWorldSettingsData.get(server.overworld());
        permanentWasOff = !settings.permanentKage();
        if (permanentWasOff) settings.togglePermanentKage();
    }

    public static void hireStart(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        VillageGovernanceData governance = VillageGovernanceData.get(server.overworld());
        boolean made = governance.setPermanentKage(village, player.getUUID());
        say("  permanent kage set " + made + ", active kage " + governance.isActiveKage(player));
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        for (int i = 0; i < 12; i++) player.getInventory().add(new ItemStack(ModItems.RYO.get(), 64));   // 768: two Akatsuki for a week are 720
        int before = NarutoNpcEntity.countRyo(player);
        String result = ShinobiHire.hire(player, ShinobiHire.Org.AKATSUKI, List.of(NarutoNpcVariant.ITACHI, NarutoNpcVariant.KISAME), 7);
        int after = NarutoNpcEntity.countRyo(player);
        say("  hire itachi+kisame 7 days: " + result + ", ryo " + before + " -> " + after + " (expected -" + ShinobiHire.price(ShinobiHire.Org.AKATSUKI, 2, 7) + ")");
        HIRED.clear();
        for (ServerLevel level : server.getAllLevels()) {
            for (net.minecraft.world.entity.Entity e : level.getAllEntities()) {
                if (e instanceof NarutoNpcEntity npc && ShinobiHire.isHired(npc)) {
                    HIRED.add(npc.getUUID());
                    say("  hired " + npc.getDisplayName().getString() + " at " + npc.blockPosition().toShortString() + " in " + level.dimension().location()
                            + ", commander is player " + player.getUUID().equals(npc.getCommanderUuid()) + ", village " + npc.villageKey()
                            + ", order " + npc.getShinobiOrder());
                }
            }
        }
        if (!HIRED.isEmpty() && server.overworld().getEntity(HIRED.get(0)) == null) {
            for (ServerLevel level : server.getAllLevels()) {
                if (level.getEntity(HIRED.get(0)) instanceof NarutoNpcEntity first) {
                    player.teleportTo(level, first.getX() + 6, first.getY() + 1, first.getZ() + 6, 135F, 15F);
                }
            }
        } else if (!HIRED.isEmpty() && server.overworld().getEntity(HIRED.get(0)) instanceof NarutoNpcEntity first) {
            player.teleportTo(server.overworld(), first.getX() + 6, first.getY() + 1, first.getZ() + 6, 135F, 15F);
        }
    }

    /** After a while: still there, still guarding, nobody of the village going for them; then the real screen. */
    public static void hireReport(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        for (UUID id : HIRED) {
            NarutoNpcEntity npc = null;
            for (ServerLevel level : server.getAllLevels()) if (level.getEntity(id) instanceof NarutoNpcEntity n) npc = n;
            if (npc == null) {
                say("  FAIL hired " + id + " gone");
                continue;
            }
            NarutoNpcEntity hired = npc;
            long hunters = npc.level().getEntitiesOfClass(NarutoNpcEntity.class, npc.getBoundingBox().inflate(48), o -> o.getTarget() == hired).size();
            say("  " + npc.getDisplayName().getString() + " alive " + npc.isAlive() + " hp " + (int) npc.getHealth() + ", target "
                    + (npc.getTarget() == null ? "none" : npc.getTarget().getName().getString()) + ", shinobi targeting it " + hunters
                    + ", in squad " + SquadManager.members(player).contains(npc));
        }
        ShinobiHire.open(player);
    }

    /** The days run out: the contract and the hired ones' dates put to now. */
    public static void hireExpire(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        ShinobiHire.Data data = ShinobiHire.Data.get(server);
        data.contracts.replaceAll(c -> new ShinobiHire.Contract(c.village(), c.org(), c.members(), c.kage(), now - 1));
        for (UUID id : HIRED) {
            for (ServerLevel level : server.getAllLevels()) {
                if (level.getEntity(id) instanceof NarutoNpcEntity npc) npc.getPersistentData().putLong(ShinobiHire.UNTIL, now - 1);
            }
        }
        say("  contract dates put to now");
    }

    public static void hireGone(MinecraftServer server) {
        int left = 0;
        for (UUID id : HIRED) for (ServerLevel level : server.getAllLevels()) if (level.getEntity(id) != null) left++;
        say("  after expiry: hired left " + left + " (expected 0), contracts left " + ShinobiHire.Data.get(server).contracts.size() + " (expected 0)");
    }

    /** A stand-in trader (not a real second player) asks the player to pay 100 Ryo; the player sees the chat buttons. */
    public static void dealStart(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        seller = new net.minecraftforge.common.util.FakePlayer(player.serverLevel(), new com.mojang.authlib.GameProfile(UUID.randomUUID(), "Satici"));
        String result = PlayerDeals.propose(seller, player, 100, "Uc Uchiha kan tupu", false);
        for (int id = 1; id < 10000; id++) {
            PlayerDeals.Deal d = PlayerDeals.deal(id);
            if (d != null && d.proposer.equals(seller.getUUID())) dealId = id;
        }
        say("deal: proposed " + result + " #" + dealId + ", turn is player " + (dealId > 0 && PlayerDeals.deal(dealId).turn.equals(player.getUUID())));
    }

    /** The player haggles the way the chat button does (a real command), the trader comes back with a number. */
    public static void dealHaggle(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        int ok = server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "anlasma karsi " + dealId + " 80");
        PlayerDeals.Deal d = PlayerDeals.deal(dealId);
        say("  player countered 80 by command: " + ok + ", amount " + (d == null ? "-" : d.amount) + ", turn is trader " + (d != null && d.turn.equals(seller.getUUID())));
        String back = PlayerDeals.counter(seller, dealId, 90);
        say("  trader came back with 90: " + back + ", turn is player " + (d != null && d.turn.equals(player.getUUID())));
    }

    public static void dealSettle(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        PlayerDeals.Deal d = PlayerDeals.deal(dealId);
        int before = NarutoNpcEntity.countRyo(player);
        String result = d == null ? "gone" : PlayerDeals.settle(server, d, player, seller);
        say("  with " + before + " ryo: " + result + ", deal still open " + (PlayerDeals.deal(dealId) != null) + " (expected true when short)");
        player.getInventory().add(new ItemStack(ModItems.RYO.get(), 64));
        before = NarutoNpcEntity.countRyo(player);
        if (d != null) result = PlayerDeals.settle(server, d, player, seller);
        say("  settled: " + result + ", player ryo " + before + " -> " + NarutoNpcEntity.countRyo(player) + ", trader got "
                + seller.getInventory().countItem(ModItems.RYO.get()) + " (expected 90), deal closed " + (PlayerDeals.deal(dealId) == null));
    }

    public static void hireRestore(MinecraftServer server) {
        if (permanentWasOff) ShinobiWorldSettingsData.get(server.overworld()).togglePermanentKage();
        permanentWasOff = false;
    }

    /** A test gatherer zone, two couriers lent; the player follows the first out into the wild. */
    public static void gatherStart(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        String village = ShinobiWorkforceData.villageKey(player);
        ServerLevel level = player.serverLevel();
        WorkZoneData.Zone zone = WorkZoneData.get(server).create("Test Gather", WorkZoneData.Job.GATHER, village, player.getUUID(), level.dimension());
        TEMP_ZONES.add(zone.id);
        testZone = zone.id;
        say("== gather #" + zone.id + "; tools in the stores: pickaxe " + WorkerJobs.storeHas(level, zone, WorkerJobs::isPickaxe)
                + ", axe " + WorkerJobs.storeHas(level, zone, WorkerJobs::isAxe) + ", shovel " + WorkerJobs.storeHas(level, zone, WorkerJobs::isShovel));
        // the stores here hold almost no plain tools: each is handed a stone pickaxe and axe, so the trip itself is seen
        for (NarutoNpcEntity npc : borrow(level, zone, GiftCaravans.ground(level, villageCenter(level, village, player)), 2)) {
            WorkerJobs.keep(npc, new ItemStack(Items.STONE_PICKAXE));
            WorkerJobs.keep(npc, new ItemStack(Items.STONE_AXE));
        }
    }

    /** The workers of the zone under test: status, place, bag; the player hovers over the first (it loads where it goes). */
    public static void follow(MinecraftServer server, String when, boolean hover) {
        WorkZoneData.Zone zone = WorkZoneData.get(server).zone(testZone);
        if (zone == null) return;
        ServerLevel level = server.getLevel(zone.dimension);
        StringBuilder line = new StringBuilder(zone.job.key() + " #" + zone.id + " " + when + ":");
        NarutoNpcEntity lead = null;
        for (UUID id : zone.workers) {
            if (level.getEntity(id) instanceof NarutoNpcEntity npc) {
                if (lead == null) lead = npc;
                line.append(" | ").append(npc.getDisplayName().getString()).append(": ").append(npc.workState().status)
                        .append(" at ").append(npc.blockPosition().toShortString()).append(bag(npc))
                        .append(npc.workState().target == null ? "" : " -> " + npc.workState().target.toShortString() + " " + level.getBlockState(npc.workState().target).getBlock().getName().getString())
                        .append(" [cd ").append(npc.workState().cooldown).append(" spot ").append(npc.workState().roamTarget == null ? "-" : npc.workState().roamTarget.toShortString())
                        .append(" ticking ").append(level.isPositionEntityTicking(npc.blockPosition())).append(" goals ").append(npc.goalSelectorRunning())
                        .append(" target ").append(npc.getTarget() == null ? "-" : npc.getTarget().getName().getString()).append(']');
            }
        }
        if (zone.job == WorkZoneData.Job.RANCH && zone.box != null) {
            int animals = level.getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class,
                    net.minecraft.world.phys.AABB.of(zone.box), a -> zone.contains(a.blockPosition())).size();
            line.append(" || animals in it ").append(animals).append(" kinds ").append(zone.animalCaps.keySet());
            java.util.Map<String, Integer> count = new java.util.TreeMap<>();
            for (net.minecraft.world.entity.Mob m : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, net.minecraft.world.phys.AABB.of(zone.box),
                    m -> (m instanceof net.minecraft.world.entity.animal.Animal || m instanceof net.minecraft.world.entity.animal.AbstractFish) && zone.contains(m.blockPosition())))
                count.merge(m.getType().getDescription().getString() + (m instanceof net.minecraft.world.entity.AgeableMob a && a.isBaby() ? " (yavru)" : ""), 1, Integer::sum);
            line.append(" count ").append(count);
        }
        say(line.toString());
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        if (hover && lead != null) player.teleportTo(level, lead.getX(), lead.getY() + 10, lead.getZ() - 8, 0, 45);
    }

    /** Everything as it was: lent couriers back (their bags into the stores), test zones and animals gone, the player back. */
    public static void restore(MinecraftServer server) {
        WorkZoneData data = WorkZoneData.get(server);
        for (java.util.Map.Entry<UUID, Integer> e : BORROWED.entrySet()) {
            for (ServerLevel level : server.getAllLevels()) {
                if (!(level.getEntity(e.getKey()) instanceof NarutoNpcEntity npc)) continue;
                WorkZoneData.Zone old = data.zone(e.getValue());
                if (old != null) {
                    for (net.minecraft.world.Container store : WorkerJobs.stores(level, old, new ArrayList<>())) {
                        for (int i = 0; i < npc.bag().getContainerSize(); i++) {
                            ItemStack stack = npc.bag().getItem(i);
                            if (!stack.isEmpty()) npc.bag().setItem(i, net.minecraft.world.level.block.entity.HopperBlockEntity.addItem(null, store, stack, null));
                        }
                    }
                    put(level, npc, old);
                    WorkZones.shunshin(npc, old);
                } else {
                    WorkZones.leave(npc);
                    npc.setWorkZone(0);
                }
                say("  " + npc.getDisplayName().getString() + " back to #" + e.getValue() + bag(npc));
            }
        }
        BORROWED.clear();
        for (ServerLevel level : server.getAllLevels()) {
            for (UUID id : SPAWNED) {
                net.minecraft.world.entity.Entity animal = level.getEntity(id);
                if (animal != null) animal.discard();
            }
        }
        SPAWNED.clear();
        for (int id : TEMP_ZONES) {
            WorkZoneData.Zone zone = data.zone(id);
            if (zone == null) continue;
            ServerLevel level = server.getLevel(zone.dimension);
            // the chest its workers put down goes back to the stores, with what is in it
            BlockPos chestAt = zone.localChest;
            if (chestAt != null && level.getBlockEntity(chestAt) instanceof net.minecraft.world.Container chest) {
                List<ItemStack> back = new ArrayList<>();
                for (int i = 0; i < chest.getContainerSize(); i++) if (!chest.getItem(i).isEmpty()) back.add(chest.removeItemNoUpdate(i));
                back.add(new ItemStack(level.getBlockState(chestAt).getBlock().asItem()));
                level.removeBlock(chestAt, false);
                zone.localChest = null;
                for (net.minecraft.world.Container store : WorkerJobs.stores(level, zone, new ArrayList<>())) {
                    for (int i = 0; i < back.size(); i++) back.set(i, net.minecraft.world.level.block.entity.HopperBlockEntity.addItem(null, store, back.get(i), null));
                }
                say("  test ranch chest at " + chestAt.toShortString() + " taken up" + (back.stream().allMatch(ItemStack::isEmpty) ? "" : ", left over " + back));
            }
            if (zone.box != null) {   // calves bred in the test ranch go too
                for (net.minecraft.world.entity.animal.Animal calf : level.getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class,
                        net.minecraft.world.phys.AABB.of(zone.box).inflate(8), a -> a.isBaby() && !BEFORE.contains(a.getUUID()))) calf.discard();
            }
            WorkZones.deleteZone(level, id);
        }
        TEMP_ZONES.clear();
        data.changed();
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        if (dayTime >= 0) server.overworld().setDayTime(dayTime);
        if (home != null) {
            player.teleportTo(server.getLevel(homeLevel), home.x, home.y, home.z, player.getYRot(), player.getXRot());
            player.setGameMode(mode);
        }
        say("put back: player " + player.gameMode.getGameModeForPlayer() + " at " + player.blockPosition().toShortString());
    }

    /** Picks the nearest other village with land, spawns two carriers by the player and one of theirs at the gate. */
    public static void prepare(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        ServerLevel level = player.serverLevel();
        DiplomacyVillageRef source = DiplomacyVillageRef.forPlayer(player);
        say("player " + player.getName().getString() + " in " + level.dimension().location() + " at " + player.blockPosition().toShortString()
                + ", village " + (source == null ? "none" : source.key()) + ", kage " + (source != null && source.isActiveKage(player)));
        if (source == null) return;
        DiplomacyVillageRef best = null;
        BlockPos bestGate = null;
        for (DiplomacyVillageRef ref : DiplomacyVillageRef.targets(level, source)) {
            if (ref.key().equals(source.key())) continue;
            BlockPos gate = GiftCaravans.gate(level, ref.key(), player.blockPosition());
            say("  village " + ref.key() + " (" + ref.name() + "): gate " + (gate == null ? "no land here" : gate.toShortString()
                    + ", " + (int) Math.sqrt(gate.distSqr(player.blockPosition())) + " blocks"));
            if (gate != null && (bestGate == null || gate.distSqr(player.blockPosition()) < bestGate.distSqr(player.blockPosition()))) {
                best = ref;
                bestGate = gate;
            }
        }
        if (best == null) {
            say("FAIL no other village has land in this world");
            return;
        }
        targetKey = best.key();
        targetName = best.name();
        say("target " + best.key() + " gate " + bestGate.toShortString());
        player.getInventory().add(new ItemStack(Items.IRON_INGOT, 256));
        for (int i = 0; i < 2; i++) {
            NarutoNpcEntity npc = ShinobiWorkerContractItem.hire(level, player, player.blockPosition().offset(2 + i, 0, 2));
            say("  carrier " + (npc == null ? "could not be made" : npc.getDisplayName().getString() + " village " + npc.villageKey()));
            if (npc != null) CARRIERS.add(npc.getUUID());
        }
        // one of theirs near the gate, to come and meet the team
        NarutoNpcEntity greeter = ModEntities.NARUTO_NPC.get().create(level);
        BlockPos spot = GiftCaravans.ground(level, bestGate.offset(10, 0, 6));
        greeter.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
        greeter.setVariant(NarutoNpcVariant.SHINOBI_WORKER);
        greeter.makeVillageWorker(best.key());
        level.addFreshEntity(greeter);
        say("  greeter " + greeter.getUUID() + " of " + greeter.villageKey() + " at " + spot.toShortString());
    }

    /** Sends the gift the way the screen does; if the player is not Kage here, sets the team out directly. */
    public static void send(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        ServerLevel level = player.serverLevel();
        List<UUID> ids = new ArrayList<>(CARRIERS);
        long listed = GiftCaravans.candidates(player).stream().filter(c -> ids.contains(c.id())).count();
        say("the two carriers in the pick list: " + listed + " (list size " + GiftCaravans.candidates(player).size() + ")");
        int before = GiftCaravans.get(server).count();
        String problem = GiftCaravans.send(player, targetKey, ServerboundVillageRelationActionPacket.Action.GIFT_IRON, ids);
        say("send -> " + (problem == null ? "set out" : problem));
        GiftCaravans data = GiftCaravans.get(server);
        if (problem != null && !ids.isEmpty()) {   // not Kage in this world: the same trip, set out directly
            DiplomacyVillageRef source = DiplomacyVillageRef.forPlayer(player), target = DiplomacyVillageRef.resolve(level, targetKey);
            List<NarutoNpcEntity> team = new ArrayList<>();
            for (UUID id : ids) if (level.getEntity(id) instanceof NarutoNpcEntity npc) team.add(npc);
            BlockPos gate = GiftCaravans.gate(level, targetKey, player.blockPosition());
            List<ItemStack> items = List.of(new ItemStack(Items.IRON_INGOT, 64));
            if (source != null && target != null && gate != null && !team.isEmpty()) {
                caravan = data.start(level, source, target, "gift_iron", 7, player.getUUID(), items, team, gate).id;
                say("set out directly, caravan " + caravan);
            }
        } else if (data.count() > before) {
            caravan = data.caravans().stream().mapToInt(c -> c.id).max().orElse(0);
        }
        player.setGameMode(GameType.SPECTATOR);   // to follow it from above
    }

    /** Each second: where the team is, which phase; the player hovers above the lead carrier. */
    public static void watch(MinecraftServer server) {
        GiftCaravans.Caravan c = GiftCaravans.get(server).caravan(caravan);
        if (c == null) {
            if (!done) say("trip over (caravan gone)");
            done = true;
            return;
        }
        ServerLevel level = server.getLevel(c.dimension);
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        String now = c.phase + (c.delivered ? "+delivered" : "");
        BlockPos lead = c.last.values().stream().findFirst().orElse(c.gate);
        if (!now.equals(phase)) say("phase " + now + " lead " + lead.toShortString() + " gate " + c.gate.toShortString()
                + " left " + (int) Math.sqrt(lead.distSqr(c.gate)) + " carriers " + c.start.size() + " greeters " + c.greeters.size());
        phase = now;
        if (level != null) player.teleportTo(level, lead.getX() + 0.5, lead.getY() + 7, lead.getZ() - 6.5, 0, 40);
    }
}
