package org.narutoshinobinations.mod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Deals between players, in Ryo only (PLAN_CIRAKLIK_KIRALAMA_ANLASMA.md, part 3): one names the other, what the
 * deal is about and a sum, and who pays it. The other answers in chat by clicking: accept, refuse, or haggle (only
 * the number changes, and the turn passes back). Accepted, the Ryo goes from the payer to the other at once.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class PlayerDeals {
    static final long LIFE_TICKS = 6000L;
    static final int MAX_OPEN = 3, MAX_RYO = 1_000_000;
    private static final Map<Integer, Deal> DEALS = new LinkedHashMap<>();
    private static int nextId = 1;

    /** The one who proposed, the other, who pays, what about, how much, whose turn it is to answer. */
    static final class Deal {
        final int id;
        final UUID proposer, other, payer;
        final String subject, proposerName, otherName;
        int amount;
        UUID turn;
        long expires;

        Deal(int id, UUID proposer, UUID other, UUID payer, String subject, int amount, long expires, String proposerName, String otherName) {
            this.proposerName = proposerName;
            this.otherName = otherName;
            this.id = id;
            this.proposer = proposer;
            this.other = other;
            this.payer = payer;
            this.subject = subject;
            this.amount = amount;
            this.turn = other;
            this.expires = expires;
        }

        UUID payee() {
            return payer.equals(proposer) ? other : proposer;
        }

        boolean party(UUID id) {
            return proposer.equals(id) || other.equals(id);
        }
    }

    private PlayerDeals() {
    }

    // ---------------------------------------------------------------- what the commands do

    /** "ok" or why not. {@code iPay}: the proposer pays (an offer); else the other pays (an asking). */
    static String propose(ServerPlayer from, ServerPlayer to, int amount, String subject, boolean iPay) {
        if (from == to) return "self";
        if (amount < 1 || amount > MAX_RYO) return "amount";
        if (DEALS.values().stream().filter(d -> d.party(from.getUUID())).count() >= MAX_OPEN) return "too_many";
        String about = subject.strip();
        if (about.isEmpty()) return "subject";
        if (about.length() > 120) about = about.substring(0, 120);
        long now = from.getServer().overworld().getGameTime();
        Deal deal = new Deal(nextId++, from.getUUID(), to.getUUID(), iPay ? from.getUUID() : to.getUUID(), about, amount, now + LIFE_TICKS,
                from.getName().getString(), to.getName().getString());
        DEALS.put(deal.id, deal);
        show(from.getServer(), deal, true);
        return "ok";
    }

    static String accept(ServerPlayer player, int id) {
        Deal deal = DEALS.get(id);
        if (deal == null || !deal.party(player.getUUID())) return "gone";
        if (!deal.turn.equals(player.getUUID())) return "not_turn";
        MinecraftServer server = player.getServer();
        ServerPlayer payer = server.getPlayerList().getPlayer(deal.payer), payee = server.getPlayerList().getPlayer(deal.payee());
        if (payer == null || payee == null) return "offline";
        return settle(server, deal, payer, payee);
    }

    /** The Ryo changes hands (or the payer is told it is short and the deal stands). */
    static String settle(MinecraftServer server, Deal deal, ServerPlayer payer, ServerPlayer payee) {
        int id = deal.id;
        if (!NarutoNpcEntity.payRyo(payer, deal.amount)) {
            tell(server, deal, ModText.text("message.deal.no_ryo", payer.getDisplayName(), deal.amount).withStyle(ChatFormatting.RED));
            return "ok";   // the deal stands; the payer may gather the Ryo or haggle
        }
        for (int left = deal.amount; left > 0; left -= 64) {
            ItemStack ryo = new ItemStack(ModItems.RYO.get(), Math.min(64, left));
            if (!payee.getInventory().add(ryo)) payee.drop(ryo, false);
        }
        DEALS.remove(id);
        tell(server, deal, ModText.text("message.deal.signed", deal.id, deal.subject, deal.amount, payer.getDisplayName(), payee.getDisplayName())
                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
        payer.level().playSound(null, payer.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 0.8F, 1.0F);
        payee.level().playSound(null, payee.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.0F);
        return "ok";
    }

    static String reject(ServerPlayer player, int id) {
        Deal deal = DEALS.get(id);
        if (deal == null || !deal.party(player.getUUID())) return "gone";
        DEALS.remove(id);
        tell(player.getServer(), deal, ModText.text("message.deal.rejected", deal.id, player.getDisplayName()).withStyle(ChatFormatting.RED));
        return "ok";
    }

    /** A new number from the one whose turn it is; the turn passes to the other. */
    static String counter(ServerPlayer player, int id, int amount) {
        Deal deal = DEALS.get(id);
        if (deal == null || !deal.party(player.getUUID())) return "gone";
        if (!deal.turn.equals(player.getUUID())) return "not_turn";
        if (amount < 1 || amount > MAX_RYO) return "amount";
        deal.amount = amount;
        deal.turn = deal.proposer.equals(player.getUUID()) ? deal.other : deal.proposer;
        deal.expires = player.getServer().overworld().getGameTime() + LIFE_TICKS;
        show(player.getServer(), deal, false);
        return "ok";
    }

    static Deal deal(int id) {
        return DEALS.get(id);
    }

    // ---------------------------------------------------------------- chat

    /** The deal to the one whose turn it is (with the buttons), a short note to the other. */
    private static void show(MinecraftServer server, Deal deal, boolean fresh) {
        ServerPlayer answering = server.getPlayerList().getPlayer(deal.turn);
        ServerPlayer waiting = server.getPlayerList().getPlayer(deal.turn.equals(deal.proposer) ? deal.other : deal.proposer);
        Component payerName = Component.literal(deal.payer.equals(deal.proposer) ? deal.proposerName : deal.otherName);
        if (answering != null) {
            Component from = Component.literal(deal.turn.equals(deal.proposer) ? deal.otherName : deal.proposerName);
            answering.sendSystemMessage(ModText.text(fresh ? "message.deal.offer" : "message.deal.counter", deal.id, from).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            answering.sendSystemMessage(ModText.text("message.deal.subject", deal.subject).withStyle(ChatFormatting.YELLOW));
            answering.sendSystemMessage(ModText.text("message.deal.amount", deal.amount, payerName).withStyle(ChatFormatting.YELLOW));
            int id = deal.id, n = deal.amount;
            MutableComponent row = Component.empty()
                    .append(button("accept", "/anlasma kabul " + id, ChatFormatting.GREEN, ClickEvent.Action.RUN_COMMAND)).append(" ")
                    .append(button("reject", "/anlasma red " + id, ChatFormatting.RED, ClickEvent.Action.RUN_COMMAND)).append(" ")
                    .append(button("plus10", "/anlasma karsi " + id + " " + Math.min(MAX_RYO, n + 10), ChatFormatting.AQUA, ClickEvent.Action.RUN_COMMAND)).append(" ")
                    .append(button("plus50", "/anlasma karsi " + id + " " + Math.min(MAX_RYO, n + 50), ChatFormatting.AQUA, ClickEvent.Action.RUN_COMMAND)).append(" ")
                    .append(button("minus10", "/anlasma karsi " + id + " " + Math.max(1, n - 10), ChatFormatting.AQUA, ClickEvent.Action.RUN_COMMAND)).append(" ")
                    .append(button("own", "/anlasma karsi " + id + " ", ChatFormatting.LIGHT_PURPLE, ClickEvent.Action.SUGGEST_COMMAND));
            answering.sendSystemMessage(row);
            answering.level().playSound(null, answering.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.6F, 1.2F);
        }
        if (waiting != null) waiting.sendSystemMessage(ModText.text("message.deal.waiting", deal.id, deal.amount).withStyle(ChatFormatting.GRAY));
    }

    private static MutableComponent button(String key, String command, ChatFormatting color, ClickEvent.Action action) {
        return ModText.text("message.deal.button." + key).withStyle(style -> style.withColor(color).withBold(true)
                .withClickEvent(new ClickEvent(action, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, ModText.text("message.deal.hover." + key))));
    }

    private static void tell(MinecraftServer server, Deal deal, Component message) {
        for (UUID id : new UUID[]{deal.proposer, deal.other}) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) player.sendSystemMessage(message);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 100 != 0 || DEALS.isEmpty()) return;
        long now = event.getServer().overworld().getGameTime();
        for (Iterator<Deal> it = DEALS.values().iterator(); it.hasNext(); ) {
            Deal deal = it.next();
            if (now <= deal.expires) continue;
            it.remove();
            tell(event.getServer(), deal, ModText.text("message.deal.expired", deal.id).withStyle(ChatFormatting.GRAY));
        }
    }

    // ---------------------------------------------------------------- commands (Turkish words, an English "deal" alias)

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        for (String[] words : new String[][]{{"anlasma", "teklif", "iste", "kabul", "red", "karsi"}, {"deal", "offer", "ask", "accept", "reject", "counter"}}) {
            LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(words[0])
                    .then(propose(words[1], true))
                    .then(propose(words[2], false))
                    .then(Commands.literal(words[3]).then(Commands.argument("id", IntegerArgumentType.integer(1))
                            .executes(c -> report(c.getSource(), accept(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "id"))))))
                    .then(Commands.literal(words[4]).then(Commands.argument("id", IntegerArgumentType.integer(1))
                            .executes(c -> report(c.getSource(), reject(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "id"))))))
                    .then(Commands.literal(words[5]).then(Commands.argument("id", IntegerArgumentType.integer(1))
                            .then(Commands.argument("ryo", IntegerArgumentType.integer(1, MAX_RYO))
                                    .executes(c -> report(c.getSource(), counter(c.getSource().getPlayerOrException(),
                                            IntegerArgumentType.getInteger(c, "id"), IntegerArgumentType.getInteger(c, "ryo")))))));
            event.getDispatcher().register(root);
        }
    }

    private static LiteralArgumentBuilder<CommandSourceStack> propose(String word, boolean iPay) {
        return Commands.literal(word).then(Commands.argument("player", EntityArgument.player())
                .then(Commands.argument("ryo", IntegerArgumentType.integer(1, MAX_RYO))
                        .then(Commands.argument("subject", StringArgumentType.greedyString())
                                .executes(c -> report(c.getSource(), propose(c.getSource().getPlayerOrException(),
                                        EntityArgument.getPlayer(c, "player"), IntegerArgumentType.getInteger(c, "ryo"),
                                        StringArgumentType.getString(c, "subject"), iPay))))));
    }

    private static int report(CommandSourceStack source, String result) {
        if (result.equals("ok")) return 1;
        source.sendFailure(ModText.text("message.deal.fail." + result));
        return 0;
    }
}
