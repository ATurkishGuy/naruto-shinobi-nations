package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Self-test mode "herbmp": the Herb Way between two real players. The first client opens its world to LAN; a second
 * client (FPTest2, started with -PquickPlay, in its own throwaway folder) joins. Then: the second one's mutations and
 * robe as the first one sees them, a salve rubbed on another player, an urgent order won by the second, smoke hiding
 * the second. Each logged "check PASS/FAIL"; HerbMpClient drives it and takes the pictures from the first player's eyes.
 */
public final class HerbMp {
    private HerbMp() {
    }

    public static final int PORT = 25599;
    private static BlockPos board;

    static ServerPlayer host(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    static ServerPlayer guest(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (p != host(server)) return p;
        return null;
    }

    public static void openLan(MinecraftServer server) {
        server.setUsesAuthentication(false);   // the second dev client has no real account
        boolean open = server.publishServer(GameType.CREATIVE, true, PORT);
        HerbCheck.passed = HerbCheck.failed = 0;
        DevSelfTest.say("herbmp: LAN " + (open ? "open on " + PORT : "FAILED to open"));
    }

    public static java.util.UUID guestId(MinecraftServer server) {
        ServerPlayer guest = guest(server);
        return guest == null ? null : guest.getUUID();
    }

    public static boolean joined(MinecraftServer server) {
        return server.getPlayerList().getPlayerCount() >= 2;
    }

    /** Both far away on a stone floor, facing each other four blocks apart; the guest mutated and in the robe. */
    public static void setup(MinecraftServer server) {
        ServerPlayer host = host(server), guest = guest(server);
        ServerLevel level = server.overworld();
        int x = (int) host.getX() + 5000, z = (int) host.getZ();
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1;
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(x - 6, y - 1, z - 6), new BlockPos(x + 6, y + 4, z + 6))) {
            level.setBlock(pos, pos.getY() < y ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        level.setDayTime(6000);
        host.setGameMode(GameType.CREATIVE);
        guest.setGameMode(GameType.CREATIVE);
        host.teleportTo(level, x + 0.5, y, z - 2.5, 0, 5);      // looking south
        guest.teleportTo(level, x + 0.5, y, z + 2.5, 180, 0);   // looking north, at the host
        for (AlchemyMutations.Mutation m : AlchemyMutations.Mutation.values()) AlchemyMutations.set(guest, m, 0);
        AlchemyMutations.set(guest, AlchemyMutations.Mutation.STONE_SKIN, 3);
        AlchemyMutations.set(guest, AlchemyMutations.Mutation.CRIMSON_VEINS, 3);
        AlchemyMutations.set(guest, AlchemyMutations.Mutation.SNAKE_EYE, 3);
        guest.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        board = new BlockPos(x + 3, y, z);
        level.setBlock(board, ModBlocks.ALCHEMY_BOARD.get().defaultBlockState(), 3);
        DevSelfTest.say("herbmp: " + host.getGameProfile().getName() + " and " + guest.getGameProfile().getName() + " face each other at " + x + " " + y + " " + z);
    }

    public static void robe(MinecraftServer server) {
        guest(server).setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.ALCHEMIST_ROBE.get()));
    }

    public static void salve(MinecraftServer server) {
        ServerPlayer host = host(server), guest = guest(server);
        guest.setGameMode(GameType.SURVIVAL);
        guest.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
        ItemStack salve = AlchemyPills.Kind.HEALING_SALVE.stack(80);
        host.setItemInHand(InteractionHand.MAIN_HAND, salve);
        salve.getItem().interactLivingEntity(salve, host, guest, InteractionHand.MAIN_HAND);
        HerbCheck.check("mp_salve_on_other_player", !guest.hasEffect(MobEffects.POISON) && guest.hasEffect(MobEffects.REGENERATION),
                "host rubbed a salve on the guest: poison off, mending");
        guest.setGameMode(GameType.CREATIVE);
        host.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    public static void urgent(MinecraftServer server) {
        ServerPlayer guest = guest(server);
        AlchemyOrders.urgentUntil = 0;
        AlchemyOrders.startUrgent(server);
        guest.getInventory().add(AlchemyPills.Kind.ANTIDOTE.stack(50));
        boolean won = AlchemyOrders.deliver(guest, board);
        int fragments = 0, ryo = 0;
        for (ItemStack stack : guest.getInventory().items) {
            if (stack.is(ModItems.LOST_RECIPE_FRAGMENT.get())) fragments++;
            if (stack.is(ModItems.RYO.get())) ryo += stack.getCount();
        }
        HerbCheck.check("mp_urgent_won_by_guest", won && fragments == 1 && ryo == AlchemyOrders.URGENT_RYO, "the guest won: " + ryo + " ryo, " + fragments + " fragment; both were told");
    }

    public static void smoke(MinecraftServer server) {
        ServerPlayer guest = guest(server);
        AlchemyThrown.smoke(guest.serverLevel(), guest.position().add(0, 1, 0), 60);
        HerbCheck.check("mp_smoke_hides_guest", guest.hasEffect(MobEffects.INVISIBILITY), "the guest stands unseen in the smoke");
    }

    public static void summary(MinecraftServer server) {
        DevSelfTest.say("herbmp: " + HerbCheck.passed + " passed, " + HerbCheck.failed + " failed");
    }
}
