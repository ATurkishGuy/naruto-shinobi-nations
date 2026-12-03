package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The Deidara Clan's clay: kneading, blasts that spare their maker, mines, C0, and Deidara the NPC taking to his owl. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DeidaraClanGameTests {
    private static FakePlayer deidara(GameTestHelper h) {
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "Bomber"));
        player.moveTo(h.absoluteVec(new Vec3(4.5, 2, 4.5)));
        return player;
    }

    private static Zombie zombie(GameTestHelper h, double x, double z) {
        Zombie zombie = EntityType.ZOMBIE.create(h.getLevel());
        zombie.moveTo(h.absoluteVec(new Vec3(x, 2, z)));
        zombie.setNoAi(true);
        // a helmet: in the day a bare zombie burns, and the C4 test saw it hurt before the blast
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        h.getLevel().addFreshEntity(zombie);
        return zombie;
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40, batch = "deidara_clan")
    public static void palmMouthsKneadClayUpToAHundred(GameTestHelper h) {
        FakePlayer player = deidara(h);
        DeidaraClanJutsuManager.setClay(player, 0);
        player.getInventory().add(new ItemStack(Items.CLAY_BALL, 22));
        player.getInventory().add(new ItemStack(Items.CLAY, 9));
        h.assertTrue(DeidaraClanJutsuManager.cast(player, JutsuType.DEIDARA_KNEAD_CLAY), "Kneaded");
        h.assertTrue(DeidaraClanJutsuManager.clay(player) == 100, "Full at 100, got " + DeidaraClanJutsuManager.clay(player));
        h.assertTrue(player.getInventory().countItem(Items.CLAY_BALL) == 2, "Twenty balls eaten (5 each), two kept");
        h.assertTrue(player.getInventory().countItem(Items.CLAY) == 9, "Clay blocks are not eaten");
        h.assertTrue(!DeidaraClanJutsuManager.cast(player, JutsuType.DEIDARA_KNEAD_CLAY), "Full: nothing more to knead");
        h.assertTrue(DeidaraClanJutsuManager.cast(player, JutsuType.DEIDARA_C3) && DeidaraClanJutsuManager.clay(player) == 94, "C3 spends 6");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40, batch = "deidara_clan")
    public static void aBlastSparesItsMaker(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        for (int x = 0; x < 10; x++) for (int z = 0; z < 10; z++) level.setBlock(h.absolutePos(new BlockPos(x, 1, z)), Blocks.STONE.defaultBlockState(), 2);
        FakePlayer player = deidara(h);
        Zombie near = zombie(h, 6.5, 4.5);
        float before = near.getHealth(), mine = player.getHealth();
        DeidaraClanJutsuManager.blast(level, player, player.position(), 4.0D, 6.0F);
        h.assertTrue(near.getHealth() < before, "The zombie two blocks off is hurt");
        h.assertTrue(player.getHealth() == mine, "Its maker is not");

        h.assertTrue(clayModels(player, JutsuModelEntity.CLAY_BLAST).stream().anyMatch(fx -> fx.scale() == 4.0F),
                "Blast spawned its model at the explosion scale");
        near.discard();
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40, batch = "deidara_c0")   // alone: its 20-block ball eats the neighbours' floors
    public static void c0TakesItsMakerWithIt(GameTestHelper h) {
        FakePlayer player = deidara(h);
        Zombie near = zombie(h, 9.5, 4.5);
        DeidaraClanJutsuManager.setClay(player, 60);
        h.assertTrue(DeidaraClanJutsuManager.cast(player, JutsuType.DEIDARA_C0), "Armed");
        h.assertTrue(player.isAlive() && near.isAlive(), "Arming alone sets nothing off");
        player.setShiftKeyDown(true);
        DeidaraClanJutsuManager.cast(player, JutsuType.DEIDARA_C0);
        h.assertTrue(!near.isAlive(), "Everything round him goes");
        h.assertTrue(DeidaraClanJutsuManager.clay(player) == 0, "All his clay spent");   // a FakePlayer cannot die: his own death is not checked here
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40, batch = "deidara_clan")
    public static void deidaraTakesToTheSkyOnARealMount(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        for (int x = 3; x <= 9; x++) {
            for (int y = 2; y <= 5; y++) {
                level.setBlockAndUpdate(h.absolutePos(new BlockPos(x, y, 4)), Blocks.AIR.defaultBlockState());
            }
        }
        NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(level);
        npc.setVariant(NarutoNpcVariant.DEIDARA);
        npc.markManualSpawn();
        npc.moveTo(h.absoluteVec(new Vec3(4.5, 2, 4.5)));
        h.assertTrue(level.addFreshEntity(npc), "Deidara fixture could not join");
        Zombie enemy = zombie(h, 8.5, 4.5);
        npc.setTarget(enemy);
        h.assertTrue(npc.getTarget() == enemy && npc.hasLineOfSight(enemy), "Deidara needs a visible target");
        DeidaraClanJutsuManager.npcTick(level, npc);
        h.assertTrue(npc.getVehicle() instanceof ClayMountEntity mount && mount.kind().equals(ClayMountEntity.OWL), "He sits on his clay owl");
        ClayMountEntity owl = (ClayMountEntity) npc.getVehicle();
        h.runAfterDelay(5, () -> {
            h.assertTrue(owl.getY() > h.absoluteVec(new Vec3(0, 2, 0)).y + 0.2D, "The owl carries him up toward his circle above the enemy");
            npc.getPersistentData().putLong("NsnDeidaraFlyUntil", 0L);
            DeidaraClanJutsuManager.npcTick(level, npc);
            h.assertTrue(!npc.isPassenger(), "Time up: he gets down");
            h.runAfterDelay(2, () -> {
                h.assertTrue(!owl.isAlive(), "Without its rider the owl crumbles");
                enemy.discard();
                npc.discard();
                h.succeed();
            });
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "deidara_owl")   // alone, as C0
    public static void aPlayerRidesTheOwlAndSendsItAsABomb(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        FakePlayer player = deidara(h);
        DeidaraClanJutsuManager.setClay(player, 100);
        h.assertTrue(DeidaraClanJutsuManager.cast(player, JutsuType.DEIDARA_CLAY_OWL), "Owl made");
        h.assertTrue(player.getVehicle() instanceof ClayMountEntity m && m.kind().equals(ClayMountEntity.OWL), "He is on its back");
        ClayMountEntity owl = (ClayMountEntity) player.getVehicle();
        h.assertTrue(DeidaraClanJutsuManager.clay(player) == 97, "The owl costs 3");
        player.setYRot(-90.0F);   // looking toward +x
        player.setXRot(0.0F);
        Zombie enemy = zombie(h, 9.5, 4.5);
        float before = enemy.getHealth();
        h.assertTrue(DeidaraClanJutsuManager.cast(player, JutsuType.DEIDARA_CLAY_OWL), "Sent off");
        h.assertTrue(!player.isPassenger() && owl.isBomb(), "He jumps clear, the owl flies on a bomb");
        h.succeedWhen(() -> {
            h.assertTrue(!owl.isAlive(), "The owl went off");
            h.assertTrue(enemy.getHealth() < before, "On the zombie in its way");
        });
        h.assertTrue(owl.blastRadius() == 20.0D && owl.blastDamage() == 60.0F, "Owl radius and damage doubled");
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 80, batch = "deidara_clan")
    public static void aPlayersDragonWaitsAndSeatsSeven(GameTestHelper h) {
        FakePlayer player = deidara(h);
        DeidaraClanJutsuManager.setClay(player, 100);
        h.assertTrue(DeidaraClanJutsuManager.cast(player, JutsuType.DEIDARA_C2), "Dragon made");
        ClayMountEntity dragon = (ClayMountEntity) player.getVehicle();
        h.assertTrue(dragon != null && dragon.canBeCollidedWith(), "A back to stand on");
        h.assertTrue(dragon.blastRadius() == 28.0D && dragon.blastDamage() == 80.0F, "Dragon radius and damage doubled (a quarter of the old x8)");
        h.assertTrue(DeidaraClanJutsuManager.cast(player, JutsuType.DEIDARA_C2) && DeidaraClanJutsuManager.clay(player) == 94,
                "The dragon can still spit its small dragons for one clay");
        for (int i = 0; i < 7; i++) {
            FakePlayer friend = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "Rider" + i));
            friend.moveTo(dragon.position());
            friend.startRiding(dragon);
        }
        h.assertTrue(dragon.getPassengers().size() == ClayMountEntity.DRAGON_SEATS, "Seven seats, no more: " + dragon.getPassengers().size());
        dragon.ejectPassengers();
        h.runAfterDelay(50, () -> {
            h.assertTrue(dragon.isAlive(), "Got off: the player's dragon waits where it was");
            dragon.discard();
            h.succeed();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 120, batch = "deidara_c4")   // alone: the other clay tests clear() the shared clay list
    public static void c4SwellsThenTearsApartWhoBreathesIt(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        FakePlayer player = deidara(h);
        // Keep the 192-block crater above the other GameTest structures.
        double height = level.getMaxBuildHeight() + DeidaraClanJutsuManager.C4_CRATER + 8;
        player.setPos(player.getX(), height, player.getZ());
        h.assertTrue(DeidaraClanJutsuManager.C4_RADIUS == 60.0D && DeidaraClanJutsuManager.C4_CRATER == 48.0D
                && DeidaraClanJutsuManager.C4_DAMAGE == 7.5F, "C4 cloud radius, crater and damage tripled (a quarter of the old x12)");
        Zombie near = zombie(h, 8.5, 8.5);
        near.setPos(near.getX(), height, near.getZ());
        near.setNoGravity(true);
        float before = near.getHealth();
        Vec3 spot = h.absoluteVec(new Vec3(7.5, 0, 7.5));
        h.assertTrue(DeidaraClanJutsuManager.c4(level, player, new Vec3(spot.x, height, spot.z)), "C4 cast");
        h.runAfterDelay(DeidaraClanJutsuManager.C4_SWELL - 8, () -> h.assertTrue(near.getHealth() == before, "Nothing yet while it swells: "
                + near.getHealth() + "/" + before + " at " + near.position() + " last hurt by " + (near.getLastDamageSource() == null ? "-" : near.getLastDamageSource().getMsgId())));
        h.runAfterDelay(DeidaraClanJutsuManager.C4_SWELL + 40, () -> {
            h.assertTrue(near.getHealth() < before - 10.0F, "Torn apart from inside: " + near.getHealth());
            h.assertTrue(player.getHealth() == player.getMaxHealth(), "Not its maker");
            DeidaraClanJutsuManager.clear();
            h.succeed();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40, batch = "deidara_lightning")   // alone, as above
    public static void lightningPutsTheClayOut(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        FakePlayer player = deidara(h);
        Zombie zombie = zombie(h, 2.5, 2.5);
        DeidaraClanJutsuManager.setClay(player, 100);
        DeidaraClanJutsuManager.cast(player, JutsuType.DEIDARA_LANDMINES);
        List<JutsuModelEntity> mines = level.getEntitiesOfClass(JutsuModelEntity.class, player.getBoundingBox().inflate(8, 80, 8), m -> m.kind().equals(JutsuModelEntity.CLAY_MINE));
        JutsuModelEntity mine = mines.get(0);
        BlockPos support = mine.blockPosition().below();
        level.setBlock(support, Blocks.STONE.defaultBlockState(), 2);
        zombie.moveTo(mine.getX() + 20, mine.getY(), mine.getZ());   // nobody near it
        NinjaTechniqueProjectileEntity bolt = NinjaTechniqueProjectileEntity.aimed(level, zombie, new Vec3(1, 0, 0), "lightning", 0.0D, 0.0F, 0.0D);
        bolt.setPos(mine.getX() + 1.0D, mine.getY() + 0.5D, mine.getZ());
        // a neighbouring test's blocks there stopped the bolt in its first tick
        for (int dx = 0; dx <= 2; dx++) level.setBlock(BlockPos.containing(bolt.position()).offset(dx, 0, 0), Blocks.AIR.defaultBlockState(), 2);
        bolt.setDeltaMovement(new Vec3(0.02D, 0.0D, 0.0D));   // a still bolt is gone in its first tick
        level.addFreshEntity(bolt);
        h.runAfterDelay(5, () -> {
            h.assertTrue(!mine.isAlive(), "The doll by the lightning is dead clay: bolt alive " + bolt.isAlive() + " at " + bolt.position()
                    + " age " + bolt.tickCount + ", mine at " + mine.position() + ", mines " + mines.size());
            h.assertTrue(level.getBlockState(support).is(Blocks.STONE), "and it did not go off (the ground under it is whole)");
            bolt.discard();
            DeidaraClanJutsuManager.clear();
            h.succeed();
        });
    }

    private static List<JutsuModelEntity> clayModels(FakePlayer player, String kind) {
        return player.serverLevel().getEntitiesOfClass(JutsuModelEntity.class, player.getBoundingBox().inflate(12, 40, 12),
                model -> model.kind().equals(kind));
    }

    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> RAIN_TEST_TICKET =
            net.minecraft.server.level.TicketType.create("nsn_deidara_rain_test",
                    java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong), 160);

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 160, batch = "deidara_rain")
    public static void holdToStoreTapToDropAndKatsuChainsAllTheArmedClay(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        int floor = level.getMaxBuildHeight() - 210;
        // The scatter and glide cross chunk boundaries; every chunk under the pad must tick.
        var chunks = new java.util.HashSet<net.minecraft.world.level.ChunkPos>();
        for (int x : new int[]{-16, 0, 16, 25}) {
            for (int z : new int[]{-16, 0, 16, 25}) {
                var chunk = new net.minecraft.world.level.ChunkPos(h.absolutePos(new BlockPos(x, 0, z)));
                if (chunks.add(chunk)) level.getChunkSource().addRegionTicket(RAIN_TEST_TICKET, chunk, 2, chunk);
            }
        }
        for (int x = -16; x <= 25; x++) {   // wide enough for a charge's 20 bombs strewn over its circle
            for (int z = -16; z <= 25; z++) {
                BlockPos pad = h.absolutePos(new BlockPos(x, 0, z)).atY(floor);
                level.setBlock(pad, Blocks.STONE.defaultBlockState(), 2);
                // A neighbouring synthetic fixture may have left blocks above the landing pad.
                for (int y = 1; y <= 24; y++) {
                    BlockPos between = pad.above(y);
                    if (!level.isEmptyBlock(between)) level.setBlock(between, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        FakePlayer player = deidara(h);
        player.setPos(player.getX(), floor + 16, player.getZ());
        PlayerShinobiData.setClan(player, ShinobiClan.DEIDARA);
        PlayerSkillData.grantLevels(player, SkillType.NINJUTSU, 1000);
        PlayerSkillData.restoreChakra(player, 50000);
        PlayerJutsuUnlockData.unlock(player, JutsuType.DEIDARA_BOMB_RAIN);
        PlayerJutsuData.assignSelectedSlot(player, JutsuType.DEIDARA_BOMB_RAIN);
        DeidaraClanJutsuManager.setClay(player, 20);
        h.assertTrue(PlayerJutsuData.castSelectedSlot(player), "Right-click starts charging the selected Bomb Rain");
        int interval = DeidaraClanJutsuManager.RAIN_EVERY;
        h.runAfterDelay(interval, () -> {
            DeidaraClanJutsuManager.tickRain(player);
            h.assertTrue(DeidaraClanJutsuManager.storedBombs(player) == 1 && DeidaraClanJutsuManager.clay(player) == 15,
                    "First interval stores one bomb and spends five explosive clay");
        });
        h.runAfterDelay(2L * interval, () -> {
            DeidaraClanJutsuManager.tickRain(player);
            PlayerJutsuData.releaseCast(player);
            h.assertTrue(DeidaraClanJutsuManager.storedBombs(player) == 2 && DeidaraClanJutsuManager.clay(player) == 10,
                    "Two bombs stay in storage after releasing a hold");
            h.assertTrue(clayModels(player, JutsuModelEntity.CLAY_RAIN_BOMB).isEmpty(), "Holding did not drop bombs");
            h.assertTrue(PlayerJutsuData.castSelectedSlot(player), "Start a tap on Bomb Rain");
            PlayerJutsuData.releaseCast(player);
            h.assertTrue(DeidaraClanJutsuManager.storedBombs(player) == 1 && DeidaraClanJutsuManager.clay(player) == 10,
                    "A tap drops one stored charge only, without spending more explosive clay");
            DeidaraClanJutsuManager.cast(player, JutsuType.DEIDARA_LANDMINES);
            List<JutsuModelEntity> bombs = clayModels(player, JutsuModelEntity.CLAY_RAIN_BOMB);
            List<JutsuModelEntity> mines = clayModels(player, JutsuModelEntity.CLAY_MINE);
            h.assertTrue(bombs.size() == DeidaraClanJutsuManager.RAIN_BOMBS_PER_CHARGE && mines.size() == 6,
                    "One charge scattered twenty bombs, and six mines spawned");
            h.assertTrue(bombs.stream().mapToDouble(b -> b.position().subtract(player.position()).horizontalDistance()).max().orElse(0) > 3,
                    "The bombs are strewn over a circle, not dropped in one spot");
            List<JutsuModelEntity> charges = new java.util.ArrayList<>(bombs);
            charges.addAll(mines);
            List<Double> startHeights = charges.stream().map(JutsuModelEntity::getY).toList();
            h.runAfterDelay(10, () -> {
                for (int i = 0; i < charges.size(); i++) {
                    JutsuModelEntity charge = charges.get(i);
                    h.assertTrue(charge.isAlive() && charge.getY() < startHeights.get(i) && !charge.clayArmed(),
                            charge.kind() + " should have fallen from " + startHeights.get(i) + " and still be unarmed at "
                                    + charge.position() + ", age=" + charge.tickCount + ", armed=" + charge.clayArmed()
                                    + ", alive=" + charge.isAlive());
                }
                DeidaraClanJutsuManager.cast(player, JutsuType.DEIDARA_KATSU);
            });
            h.runAfterDelay(30, () -> {
                h.assertTrue(charges.stream().allMatch(charge -> charge.isAlive() && charge.clayArmed()
                                && Math.abs(charge.getY() - (floor + 1)) < 0.05D),
                        "Expected all charges armed at Y " + (floor + 1) + ". Charges: " + charges.stream()
                                .map(charge -> charge.kind() + " at " + charge.position() + ", armed=" + charge.clayArmed()
                                        + ", alive=" + charge.isAlive()).toList());
                h.assertTrue(DeidaraClanJutsuManager.cast(player, JutsuType.DEIDARA_KATSU), "One Katsu lights all armed charges");
                h.runAfterDelay(5, () -> {
                    long live = charges.stream().filter(JutsuModelEntity::isAlive).count();
                    h.assertTrue(live > 0 && live < charges.size(), "Charges go off in a staggered chain");
                });
                h.runAfterDelay(22, () -> {   // the chain lights within 20 ticks; each blast shows for 24
                    h.assertTrue(charges.stream().noneMatch(JutsuModelEntity::isAlive), "Katsu detonated all bombs and mines");
                    h.assertTrue(clayModels(player, JutsuModelEntity.CLAY_BLAST).size() == charges.size(),
                            "Every charge produced an explosion model");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 120, batch = "deidara_c3")
    public static void c3DamageAndRadiusAreSixfoldAndTheCraterIsQueued(GameTestHelper h) {
        h.assertTrue(DeidaraClanJutsuManager.C3_RADIUS == 27.0D && DeidaraClanJutsuManager.C3_DAMAGE == 67.5F,
                "C3 radius and damage x1.5 (a quarter of the old x6)");
        FakePlayer player = deidara(h);
        ServerLevel level = h.getLevel();
        // The sphere's bottom stays above the other fixtures and its center is in the test's ticking chunk.
        player.setPos(player.getX(), level.getMaxBuildHeight() - 3, player.getZ());
        BlockPos center = player.blockPosition();
        BlockPos stone = center.below();
        BlockPos bedrock = stone.east();
        level.setBlock(stone, Blocks.STONE.defaultBlockState(), 2);
        level.setBlock(bedrock, Blocks.BEDROCK.defaultBlockState(), 2);
        Zombie target = EntityType.ZOMBIE.create(level);
        target.setPos(player.position().add(0, 0, 1));
        h.assertTrue(level.addFreshEntity(target), "C3 target joined the crater fixture");
        target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500);
        target.setHealth(500);
        DeidaraClanJutsuManager.impact(level, player, "flow_c3", player.position());
        h.assertTrue(target.getHealth() < 460.0F, "C3 impact applied its damage, remaining health " + target.getHealth());
        h.succeedWhen(() -> {   // one clean round crater at once, as the bijuu bomb carves
            h.assertTrue(level.getBlockState(stone).isAir(), "The crater removed the stone");
            h.assertTrue(level.getBlockState(bedrock).is(Blocks.BEDROCK), "The crater preserved unbreakable blocks");
        });
    }
}
