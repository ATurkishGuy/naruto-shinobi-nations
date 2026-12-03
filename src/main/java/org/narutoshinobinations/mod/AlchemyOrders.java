package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Alchemy Board (PLAN_SIMYA_FAZ4.md part 10): three orders a day for pills, paid in ryo and mastery points,
 * twice the ryo while the alchemist's village is at war. Right click reads them, Shift + right click delivers the first
 * one the alchemist's bag can fill. Now and then an urgent order goes out to the whole world ("the Kage is poisoned!"):
 * the first Antidote brought to any board within ten minutes wins a big reward and a Lost Recipe fragment.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class AlchemyOrders {
    private AlchemyOrders() {
    }

    public record Order(AlchemyPills.Kind kind, int count, int minTier, int ryo, int xp) {
        MutableComponent describe() {
            return ModText.text("message.alchemy.order", count, ModText.text("alchemy.recipe." + kind.recipeKey()),
                    ModText.text("alchemy.tier." + new String[]{"crude", "clean", "fine", "flawless"}[minTier]), ryo, xp);
        }
    }

    public static final int ORDERS = 3;

    /** What a pill fetches on a board, for one Clean one. */
    static int basePrice(AlchemyPills.Kind kind) {
        return switch (kind) {
            case THREE_COLOR, SUPPRESSOR -> 8;
            case ANTIDOTE, WEAPON_POISON, SMOKE_BOMB -> 5;
            case BLOOD, CHAKRA, NIGHT_EYE, WIND_STEP -> 4;
            default -> 3;
        };
    }

    /** Today's orders on this board (the same for everyone, new each day). */
    public static List<Order> orders(BlockPos board, long day) {
        RandomSource random = RandomSource.create(day * 341873128712L + board.asLong());
        AlchemyPills.Kind[] kinds = AlchemyPills.Kind.values();
        List<Order> out = new ArrayList<>();
        for (int i = 0; i < ORDERS; i++) {
            AlchemyPills.Kind kind = kinds[random.nextInt(kinds.length)];
            int count = 2 + random.nextInt(7);
            int tier = random.nextInt(10) < 6 ? 1 : random.nextInt(10) < 7 ? 0 : 2;
            int ryo = Math.round(count * basePrice(kind) * (1 + tier * 0.5F));
            out.add(new Order(kind, count, tier, ryo, 1 + tier));
        }
        return out;
    }

    static long day(Level level) {
        return level.getDayTime() / 24000L;
    }

    /** The bits of today's orders this player has done at this board. */
    private static int done(ServerPlayer player, BlockPos board) {
        CompoundTag data = player.getPersistentData().getCompound("NsnOrders");
        // shortcut: one board's progress at a time; walking to another board starts its three afresh
        return data.getLong("Day") == day(player.level()) && data.getLong("Board") == board.asLong() ? data.getInt("Done") : 0;
    }

    private static void markDone(ServerPlayer player, BlockPos board, int bit) {
        CompoundTag data = new CompoundTag();
        data.putLong("Day", day(player.level()));
        data.putLong("Board", board.asLong());
        data.putInt("Done", done(player, board) | bit);
        player.getPersistentData().put("NsnOrders", data);
    }

    static boolean villageAtWar(ServerPlayer player) {
        ShinobiVillage own = PlayerNinjaProgressData.village(player);
        if (own == null) return false;
        VillageDiplomacyData diplomacy = VillageDiplomacyData.get(player.serverLevel());
        for (ShinobiVillage other : ShinobiVillage.values()) {
            if (other != own && diplomacy.relation(own, other) == VillageRelation.WAR) return true;
        }
        return false;
    }

    /** How many of these pills (at least that tier) the player carries. */
    static int carried(Player player, AlchemyPills.Kind kind, int minTier) {
        int n = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof AlchemyPills.PillItem pill && pill.kind == kind && AlchemyPills.tier(AlchemyItems.purity(stack)) >= minTier) n += stack.getCount();
        }
        return n;
    }

    static void take(Player player, AlchemyPills.Kind kind, int minTier, int count) {
        for (ItemStack stack : player.getInventory().items) {
            if (count <= 0) return;
            if (!(stack.getItem() instanceof AlchemyPills.PillItem pill) || pill.kind != kind || AlchemyPills.tier(AlchemyItems.purity(stack)) < minTier) continue;
            int used = Math.min(count, stack.getCount());
            stack.shrink(used);
            count -= used;
        }
    }

    // ---------------------------------------------------------------- the board

    public static class BoardBlock extends AlchemyLab.ModuleBlock {
        private static final VoxelShape SHAPE = net.minecraft.world.level.block.Block.box(0, 0, 6, 16, 16, 10);

        public BoardBlock(Properties properties) {
            super(null, properties);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (!level.isClientSide && player instanceof ServerPlayer alchemist) {
                if (alchemist.isShiftKeyDown()) deliver(alchemist, pos);
                else read(alchemist, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    static void read(ServerPlayer player, BlockPos board) {
        List<Order> orders = orders(board, day(player.level()));
        int done = done(player, board);
        player.sendSystemMessage(ModText.text("message.alchemy.board_title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (int i = 0; i < orders.size(); i++) {
            Order order = orders.get(i);
            boolean finished = (done & 1 << i) != 0, ready = !finished && carried(player, order.kind, order.minTier) >= order.count;
            player.sendSystemMessage(Component.literal(finished ? " ✔ " : ready ? " ➤ " : " • ").append(order.describe())
                    .withStyle(finished ? ChatFormatting.DARK_GRAY : ready ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        }
        if (villageAtWar(player)) player.sendSystemMessage(ModText.text("message.alchemy.board_war").withStyle(ChatFormatting.RED));
        if (urgentUntil > player.level().getGameTime()) player.sendSystemMessage(ModText.text("message.alchemy.urgent_reminder").withStyle(ChatFormatting.LIGHT_PURPLE));
        player.sendSystemMessage(ModText.text("message.alchemy.board_help").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }

    /** Hands in the urgent Antidote if one is wanted, else the first of today's orders the bag can fill. */
    public static boolean deliver(ServerPlayer player, BlockPos board) {
        if (urgentUntil > player.level().getGameTime() && carried(player, AlchemyPills.Kind.ANTIDOTE, 0) > 0) {
            take(player, AlchemyPills.Kind.ANTIDOTE, 0, 1);
            urgentUntil = 0;
            player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.RYO.get(), URGENT_RYO));
            GeneticData.addXp(player, URGENT_XP);
            player.getInventory().placeItemBackInInventory(AlchemyLegends.randomFragment(player.getRandom()));
            for (ServerPlayer each : player.server.getPlayerList().getPlayers()) {
                each.sendSystemMessage(ModText.text("message.alchemy.urgent_won", player.getDisplayName()).withStyle(ChatFormatting.GOLD));
            }
            AlchemyPills.award(player, "urgent");
            completed(player);
            return true;
        }
        List<Order> orders = orders(board, day(player.level()));
        int done = done(player, board);
        for (int i = 0; i < orders.size(); i++) {
            Order order = orders.get(i);
            if ((done & 1 << i) != 0 || carried(player, order.kind, order.minTier) < order.count) continue;
            take(player, order.kind, order.minTier, order.count);
            int ryo = villageAtWar(player) ? order.ryo * 2 : order.ryo;   // war: the alchemist's pills are worth gold
            player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.RYO.get(), ryo));
            GeneticData.addXp(player, order.xp);
            markDone(player, board, 1 << i);
            player.displayClientMessage(ModText.text("message.alchemy.order_done", ryo, order.xp).withStyle(ChatFormatting.GOLD), true);
            player.level().playSound(null, board, SoundEvents.VILLAGER_YES, SoundSource.BLOCKS, 0.8F, 1.0F);
            AlchemyPills.award(player, "order");
            completed(player);
            return true;
        }
        player.displayClientMessage(ModText.text("message.alchemy.order_none"), true);
        return false;
    }

    /** Counts a completed order (the Legendary Alchemist wants thirty). */
    private static void completed(ServerPlayer player) {
        GeneticData.addOrderDone(player);
        AlchemyLegends.checkLegend(player);
    }

    // ---------------------------------------------------------------- the urgent order

    public static final int URGENT_RYO = 64, URGENT_XP = 10, URGENT_TICKS = 12000, URGENT_EVERY = 6000;
    public static final float URGENT_CHANCE = 0.12F;
    /** Game time the urgent order ends (0: none). One at a time, for the whole world. */
    static long urgentUntil;

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();
        if (urgentUntil > 0 && now >= urgentUntil) {
            urgentUntil = 0;
            for (ServerPlayer each : server.getPlayerList().getPlayers()) {
                each.sendSystemMessage(ModText.text("message.alchemy.urgent_lost").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        if (now % URGENT_EVERY == 0) tryUrgent(server, URGENT_CHANCE);
    }

    /** The five-minute roll: with an alchemist online and none running, an urgent order starts at this chance. */
    static boolean tryUrgent(MinecraftServer server, float chance) {
        if (urgentUntil > 0 || !AlchemyRules.on(server.overworld())) return false;
        boolean alchemist = server.getPlayerList().getPlayers().stream().anyMatch(p -> GeneticData.title(p) >= 1);
        if (!alchemist || server.overworld().random.nextFloat() >= chance) return false;
        startUrgent(server);
        return true;
    }

    public static void startUrgent(MinecraftServer server) {
        urgentUntil = server.overworld().getGameTime() + URGENT_TICKS;
        for (ServerPlayer each : server.getPlayerList().getPlayers()) {
            each.sendSystemMessage(ModText.text("message.alchemy.urgent_start", URGENT_TICKS / 1200).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            each.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.0F, 0.8F);
        }
    }
}
