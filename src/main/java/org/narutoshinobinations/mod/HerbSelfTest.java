package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The Herb Way in the real client (self-test mode "herbs", on a copy of the world): the wheel with different brews,
 * a mix and its discovery card. Server side; client/HerbSelfTestClient drives it and takes the pictures.
 */
public final class HerbSelfTest {
    private HerbSelfTest() {
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    /** A master alchemist who knows a few essences already (not those of the first brew: the wheel shows "?"). */
    public static void setup(MinecraftServer server) {
        ServerPlayer player = player(server);
        GeneticData.setTitle(player, 3);
        for (Item item : List.of(net.minecraft.world.item.Items.INK_SAC, net.minecraft.world.item.Items.HONEY_BOTTLE,
                net.minecraft.world.item.Items.COPPER_INGOT, net.minecraft.world.item.Items.WHEAT)) {
            GeneticData.learn(player, AlchemyTraits.key(new ItemStack(item)));
        }
        PlayerSkillData.restoreChakra(player, 1000);
        AlchemyTraits.sync(player, "", false);
        DevSelfTest.say("herbs: master alchemist ready, known " + GeneticData.known(player).size());
    }

    /** Opens a table (if none is open) with these things in its slots. */
    public static void table(MinecraftServer server, Item... things) {
        ServerPlayer player = player(server);
        if (!(player.containerMenu instanceof AlchemyTableBlock.Menu)) {
            player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new AlchemyTableBlock.Menu(id, inventory, ContainerLevelAccess.NULL),
                    net.minecraft.network.chat.Component.translatable("container.naruto_shinobi_nations.alchemy_table")));
        }
        if (player.containerMenu instanceof AlchemyTableBlock.Menu menu) {
            for (int i = 0; i <= AlchemyTableBlock.Menu.OUTPUT; i++) menu.getSlot(i).set(i < things.length ? new ItemStack(things[i]) : ItemStack.EMPTY);
            menu.broadcastChanges();
        }
        DevSelfTest.say("herbs: table with " + List.of(things));
    }

    public static void mix(MinecraftServer server) {
        ServerPlayer player = player(server);
        PlayerSkillData.restoreChakra(player, 1000);
        if (player.containerMenu instanceof AlchemyTableBlock.Menu menu) {
            menu.clickMenuButton(player, AlchemyTableBlock.Menu.MIX_BUTTON);
            ItemStack out = menu.getSlot(AlchemyTableBlock.Menu.OUTPUT).getItem();
            DevSelfTest.say("herbs: mixed -> " + out + " purity " + AlchemyItems.purity(out) + (out.hasTag() ? " " + out.getTag() : ""));
        }
    }

    public static void close(MinecraftServer server) {
        player(server).closeContainer();
    }

    private static net.minecraft.core.BlockPos realTable;

    /** A real table three blocks ahead, facing the player, who looks down at it. */
    public static void placeTable(MinecraftServer server) {
        ServerPlayer player = player(server);
        net.minecraft.core.Direction ahead = player.getDirection();
        realTable = player.blockPosition().relative(ahead, 3);
        for (int dy = 0; dy < 3; dy++) player.level().setBlock(realTable.above(dy), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        player.level().setBlock(realTable.below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
        player.level().setBlock(realTable, ModBlocks.ALCHEMY_TABLE.get().defaultBlockState()
                .setValue(AlchemyTableBlock.FACING, ahead.getOpposite()), 3);
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, net.minecraft.world.phys.Vec3.atCenterOf(realTable));
        player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        DevSelfTest.say("herbs: real table at " + realTable.toShortString());
    }

    /** A row of Alchemy Soil with every herb on it, beside the real table; night or day (the Moonflower opens). */
    public static void garden(MinecraftServer server, boolean night) {
        ServerPlayer player = player(server);
        server.overworld().setDayTime(night ? 18000 : 6000);
        net.minecraft.core.Direction ahead = player.getDirection();
        net.minecraft.core.Direction side = ahead.getClockWise();
        AlchemyHerbs.Herb[] herbs = AlchemyHerbs.Herb.values();
        for (int i = 0; i < herbs.length; i++) {
            net.minecraft.core.BlockPos at = realTable.relative(ahead, 1).relative(side, i - herbs.length / 2);
            player.level().setBlock(at.below(), ModBlocks.ALCHEMY_SOIL.get().defaultBlockState(), 3);
            for (int dy = 0; dy < 2; dy++) player.level().setBlock(at.above(dy), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            var state = ModBlocks.HERBS.get(herbs[i]).get().defaultBlockState();
            if (state.hasProperty(AlchemyHerbs.OPEN)) state = state.setValue(AlchemyHerbs.OPEN, night);
            player.level().setBlock(at, state, 3);
        }
        DevSelfTest.say("herbs: garden of " + herbs.length + " herbs, " + (night ? "night" : "day"));
    }

    /** The five laboratory modules on both sides of the real table, facing the player; herbs on the rack, half of them dry. */
    public static void lab(MinecraftServer server) {
        ServerPlayer player = player(server);
        player.closeContainer();
        server.overworld().setDayTime(6000);
        net.minecraft.core.Direction ahead = player.getDirection(), side = ahead.getClockWise();
        AlchemyLab.Module[] order = {AlchemyLab.Module.DRYING_RACK, AlchemyLab.Module.COLD_CABINET, null, AlchemyLab.Module.DISTILLER,
                AlchemyLab.Module.PILL_PRESS, AlchemyLab.Module.JAR_SHELF};
        for (int i = 0; i < order.length; i++) {
            if (order[i] == null) continue;
            net.minecraft.core.BlockPos at = realTable.relative(side, i - 2);
            player.level().setBlock(at.below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
            player.level().setBlock(at.above(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            player.level().setBlock(at, ModBlocks.LAB.get(order[i]).get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, ahead.getOpposite()), 3);
            if (order[i] == AlchemyLab.Module.DRYING_RACK && player.level().getBlockEntity(at) instanceof AlchemyLab.DryingRackEntity rack) {
                for (AlchemyHerbs.Herb herb : List.of(AlchemyHerbs.Herb.MOONFLOWER, AlchemyHerbs.Herb.WIND_GRASS, AlchemyHerbs.Herb.RED_MOSS)) {
                    rack.hang(new ItemStack(ModItems.HERBS.get(herb).get()), player.level().getGameTime());
                }
            }
        }
        DevSelfTest.say("herbs: laboratory around the table, modules seen by it: " + Integer.toBinaryString(AlchemyLab.scan(player.level(), realTable)));
    }

    /** Mutations on the player (several, grown), the Alchemist's Robe on, a board and a Life Tree by the table. */
    public static void legends(MinecraftServer server) {
        ServerPlayer player = player(server);
        player.closeContainer();
        for (int i = 0; i < 9; i++) AlchemyMutations.mutate(player);
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(ModItems.ALCHEMIST_ROBE.get()));
        net.minecraft.core.Direction ahead = player.getDirection(), side = ahead.getClockWise();
        net.minecraft.core.BlockPos board = realTable.relative(side, -4), tree = realTable.relative(side, 4);
        player.level().setBlock(board, ModBlocks.ALCHEMY_BOARD.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, ahead.getOpposite()), 3);
        player.level().setBlock(tree.below(), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 3);
        player.level().setBlock(tree, ModBlocks.LIFE_TREE.get().defaultBlockState(), 3);
        StringBuilder stages = new StringBuilder();
        for (AlchemyMutations.Mutation m : AlchemyMutations.Mutation.values()) stages.append(m.key).append('=').append(AlchemyMutations.stage(player, m)).append(' ');
        DevSelfTest.say("herbs: mutations " + stages.toString().trim() + ", robe on, board and life tree placed");
        AlchemyOrders.read(player, board);
    }

    /** A Smoke Bomb bursting just beside the real table. */
    public static void smoke(MinecraftServer server) {
        ServerPlayer player = player(server);
        AlchemyThrown.smoke(player.serverLevel(), net.minecraft.world.phys.Vec3.atCenterOf(realTable.relative(player.getDirection().getClockWise(), 2).above()), 97);
        DevSelfTest.say("herbs: smoke bomb burst");
    }

    /** Opens the real table with a balanced brew in it (the screen's module icons, the hint). */
    public static void openRealTable(MinecraftServer server) {
        ServerPlayer player = player(server);
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new AlchemyTableBlock.Menu(id, inventory, ContainerLevelAccess.create(player.level(), realTable)),
                net.minecraft.network.chat.Component.translatable("container.naruto_shinobi_nations.alchemy_table")));
        if (player.containerMenu instanceof AlchemyTableBlock.Menu menu) {
            menu.getSlot(0).set(new ItemStack(net.minecraft.world.item.Items.INK_SAC));
            menu.getSlot(1).set(new ItemStack(net.minecraft.world.item.Items.HONEY_BOTTLE));
            menu.broadcastChanges();
            DevSelfTest.say("herbs: real table open, lab " + Integer.toBinaryString(menu.lab()));
        }
    }

    /** A Mystery Bottle alone at the real table: identified. */
    public static void identifyBottle(MinecraftServer server) {
        ServerPlayer player = player(server);
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new AlchemyTableBlock.Menu(id, inventory, ContainerLevelAccess.create(player.level(), realTable)),
                net.minecraft.network.chat.Component.translatable("container.naruto_shinobi_nations.alchemy_table")));
        if (player.containerMenu instanceof AlchemyTableBlock.Menu menu) {
            ItemStack bottle = new ItemStack(ModItems.MYSTERY_BOTTLE.get());
            bottle.getOrCreateTag().putString("Hidden", AlchemyPills.Kind.WIND_STEP.key);
            menu.getSlot(2).set(bottle);
            menu.clickMenuButton(player, AlchemyTableBlock.Menu.MIX_BUTTON);
            DevSelfTest.say("herbs: bottle identified -> " + menu.getSlot(AlchemyTableBlock.Menu.OUTPUT).getItem());
        }
    }

    /** Far away in fresh land: does the world grow herbs by itself? Counts them in the loaded chunks around. */
    public static void goWild(MinecraftServer server) {
        ServerPlayer player = player(server);
        player.closeContainer();
        player.teleportTo(server.overworld(), player.getX() + 40000, 200, player.getZ() + 40000, player.getYRot(), 40);
        DevSelfTest.say("herbs: went wild to " + player.blockPosition().toShortString());
    }

    public static void countWild(MinecraftServer server) {
        ServerPlayer player = player(server);
        net.minecraft.server.level.ServerLevel level = server.overworld();
        java.util.Map<String, Integer> found = new java.util.TreeMap<>();
        java.util.Set<net.minecraft.world.level.block.Block> herbs = new java.util.HashSet<>();
        ModBlocks.HERBS.values().forEach(b -> herbs.add(b.get()));
        net.minecraft.world.level.ChunkPos centre = new net.minecraft.world.level.ChunkPos(player.blockPosition());
        net.minecraft.core.BlockPos.MutableBlockPos at = new net.minecraft.core.BlockPos.MutableBlockPos();
        net.minecraft.core.BlockPos nearest = null;
        for (int cx = -4; cx <= 4; cx++) for (int cz = -4; cz <= 4; cz++) {
            if (!level.hasChunk(centre.x + cx, centre.z + cz)) continue;
            var chunk = level.getChunk(centre.x + cx, centre.z + cz);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = level.getMinBuildHeight(); y < 200; y++) {
                at.set(chunk.getPos().getMinBlockX() + x, y, chunk.getPos().getMinBlockZ() + z);
                var block = chunk.getBlockState(at).getBlock();
                if (!herbs.contains(block)) continue;
                found.merge(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(block).getPath()
                        + " in " + level.getBiome(at).unwrapKey().map(k -> k.location().getPath()).orElse("?"), 1, Integer::sum);
                if (nearest == null && y > 50) nearest = at.immutable();
            }
        }
        DevSelfTest.say("herbs: wild herbs around " + player.blockPosition().toShortString() + ": " + (found.isEmpty() ? "none" : found));
        if (nearest != null) {   // stand by a surface one for the picture
            player.teleportTo(level, nearest.getX() + 2.5, nearest.getY() + 1, nearest.getZ() + 2.5, 135, 35);
        }
    }

    /** Opens the real table, brews a Soldier Pill in it (it boils) and closes it again. */
    public static void brewAtRealTable(MinecraftServer server) {
        ServerPlayer player = player(server);
        PlayerSkillData.restoreChakra(player, 1000);
        AlchemyTableBlock.Menu menu = new AlchemyTableBlock.Menu(0, player.getInventory(), ContainerLevelAccess.create(player.level(), realTable));
        menu.getSlot(0).set(new ItemStack(net.minecraft.world.item.Items.BREAD));
        menu.getSlot(1).set(new ItemStack(net.minecraft.world.item.Items.WHEAT));
        menu.clickMenuButton(player, AlchemyTableBlock.Menu.FLOW_BUTTON + 20);
        ItemStack out = menu.getSlot(AlchemyTableBlock.Menu.OUTPUT).getItem();
        DevSelfTest.say("herbs: brewed at the real table -> " + out + " purity " + AlchemyItems.purity(out) + ", brewing "
                + player.level().getBlockState(realTable).getValue(AlchemyTableBlock.BREWING));
    }
}
