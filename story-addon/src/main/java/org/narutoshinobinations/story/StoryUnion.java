package org.narutoshinobinations.story;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import org.narutoshinobinations.mod.NarutoNpcPopulationManager;
import org.narutoshinobinations.mod.NarutoNpcVariant;
import org.narutoshinobinations.mod.ShinobiDimensions;
import org.narutoshinobinations.mod.ShinobiVillage;
import org.narutoshinobinations.mod.VillageUnion;

/**
 * The White Road (HIKAYE_BOLUM5_6_PLAN.md 5, chapters 5B-6B): the five villages' trust (0-100, from 10), won with
 * fifteen tasks (three a village) whose choices please one village and may anger another; twelve decision cards (one
 * more opens with every task done; deciding the first begins chapter 6); the summit at the Crossroads of Five Roads
 * once every village trusts the player 70 or more and every card is decided; then the Union (VillageUnion).
 */
public final class StoryUnion {
    public static final List<String> VILLAGES = List.of("leaf", "sand", "mist", "cloud", "stone");
    public static final List<String> TASKS = List.of(
            "leaf_orphans", "leaf_registry", "leaf_mines", "sand_well", "sand_workshop", "sand_caravan",
            "mist_prisoners", "mist_amnesty", "mist_harbor", "cloud_jinchuriki", "cloud_exchange", "cloud_tower",
            "stone_mine", "stone_water", "stone_successor");
    public static final List<String> CARDS = List.of(
            "border", "orphans", "hospital", "prisoners", "bijuu", "trade", "army", "academy", "name", "capital", "banner", "council");
    public static final int START = 10, NEEDED = 70, TASK_REWARD = 10;
    static final String TRUST = "Trust", TASK_STATES = "UTasks", ACTIVE = "UActive", DECISIONS = "UDec", NAME = "UnionName";

    private StoryUnion() {
    }

    static boolean open(ServerPlayer player) {
        return StoryManager.mode(player) == StoryManager.STORY && "white".equals(StoryManager.data(player).getString(StoryPanel.PATH))
                && (StoryManager.stage(player).startsWith("ch5_white") || StoryManager.stage(player).startsWith("ch6_white"));
    }

    static int trust(ServerPlayer player, String village) {
        CompoundTag t = StoryManager.data(player).getCompound(TRUST);
        return t.contains(village) ? t.getInt(village) : START;
    }

    /** trust:village|delta (clamped 0-100), with a word over the hotbar. */
    static void addTrust(ServerPlayer player, String village, int delta) {
        if (!VILLAGES.contains(village)) return;
        CompoundTag data = StoryManager.data(player);
        CompoundTag t = data.getCompound(TRUST);
        int now = Math.max(0, Math.min(100, trust(player, village) + delta));
        t.putInt(village, now);
        data.put(TRUST, t);
        player.displayClientMessage(ModText.text(delta >= 0 ? "story.union.trust_up" : "story.union.trust_down",
                ModText.text("story.panel.war.village." + village), now).withStyle(delta >= 0 ? ChatFormatting.GREEN : ChatFormatting.RED), true);
    }

    static String taskState(ServerPlayer player, String id) {
        return StoryManager.data(player).getCompound(TASK_STATES).getString(id);
    }

    private static void setTask(ServerPlayer player, String id, String state) {
        CompoundTag data = StoryManager.data(player);
        CompoundTag t = data.getCompound(TASK_STATES);
        t.putString(id, state);
        data.put(TASK_STATES, t);
    }

    static int done(ServerPlayer player) {
        int n = 0;
        for (String id : TASKS) if (taskState(player, id).equals("done")) n++;
        return n;
    }

    static String decision(ServerPlayer player, String card) {
        return StoryManager.data(player).getCompound(DECISIONS).getString(card);
    }

    /** Card i opens once i+1 tasks are done. */
    static boolean unlocked(ServerPlayer player, String card) {
        return CARDS.indexOf(card) < done(player);
    }

    static boolean summitReady(ServerPlayer player) {
        for (String v : VILLAGES) if (trust(player, v) < NEEDED) return false;
        for (String c : CARDS) if (decision(player, c).isEmpty()) return false;
        return true;
    }

    /** The panel's rows: "uni|name|ready|formed|active", "trust|v|n", "ut|id|state", "uc|id|state". */
    static List<String> rows(ServerPlayer player) {
        CompoundTag data = StoryManager.data(player);
        List<String> rows = new ArrayList<>();
        rows.add("uni|" + data.getString(NAME) + "|" + summitReady(player) + "|" + VillageUnion.leads(player) + "|" + data.getString(ACTIVE));
        for (String v : VILLAGES) rows.add("trust|" + v + "|" + trust(player, v) + "|" + canHelp(player, v));
        for (String id : TASKS) {
            String s = taskState(player, id);
            if (id.equals(data.getString(ACTIVE))) s = "active";
            rows.add("ut|" + id + "|" + s);
        }
        for (String c : CARDS) rows.add("uc|" + c + "|" + (!decision(player, c).isEmpty() ? "decided" : unlocked(player, c) ? "open" : "locked"));
        if (VillageUnion.leads(player)) rows.add("req|" + request(player) + "|" + data.getInt("UReqDone"));
        return rows;
    }

    // ---------------------------------------------------------------- the council's requests (after the Union)

    static final String REQ = "UReq", REQ_DAY = "UReqDay";
    static final List<String> REQ_KINDS = List.of("give", "fight", "guard");
    static final int REQ_RYO = 16;

    /** Today's request from the council ("village_kind|new" or "|active"), or "" when today's is done; one a day. */
    static String request(ServerPlayer player) {
        if (!VillageUnion.leads(player)) return "";
        CompoundTag data = StoryManager.data(player);
        long day = player.getServer().overworld().getDayTime() / 24000L;
        if (data.getString(REQ).isEmpty() && (!data.contains(REQ_DAY) || data.getLong(REQ_DAY) < day)) {
            String last = data.getString("UReqLast");
            String pick;
            do {
                pick = VILLAGES.get(player.getRandom().nextInt(VILLAGES.size())) + "_" + REQ_KINDS.get(player.getRandom().nextInt(REQ_KINDS.size()));
            } while (pick.equals(last));
            data.putString(REQ, pick + "|new");
        }
        return data.getString(REQ);
    }

    /** From the council page: take today's request up; clicked again while under way, set it down for now. */
    static void takeRequest(ServerPlayer player) {
        CompoundTag data = StoryManager.data(player);
        String r = request(player);
        if (r.isEmpty() || !data.getString("Scene").isEmpty()) return;
        String id = r.substring(0, r.indexOf('|'));
        if (r.endsWith("|active")) {
            data.putString(REQ, id + "|new");
            data.remove(StoryQuest.GOAL);
            data.putString("Objective", "union_formed");
            StoryManager.tagged(player, "ureq_foe", 512).forEach(net.minecraft.world.entity.Entity::discard);
            player.displayClientMessage(ModText.text("story.rec.abandoned").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (!data.getString(ACTIVE).isEmpty()) return;
        data.putString(REQ, id + "|active");
        StoryManager.play(player, "ureq_" + id + "_start");
    }

    /** ureq_done: answered; the council's thanks in ryo; the next one tomorrow. */
    static void requestDone(ServerPlayer player) {
        CompoundTag data = StoryManager.data(player);
        String r = data.getString(REQ);
        if (r.isEmpty()) return;
        data.putString("UReqLast", r.substring(0, r.indexOf('|')));
        data.remove(REQ);
        data.putLong(REQ_DAY, player.getServer().overworld().getDayTime() / 24000L);
        data.remove(StoryQuest.GOAL);
        data.putString("Objective", "union_formed");
        data.putInt("UReqDone", data.getInt("UReqDone") + 1);
        ItemStack ryo = new ItemStack(org.narutoshinobinations.mod.ModItems.RYO.get(), REQ_RYO);
        if (!player.getInventory().add(ryo)) player.drop(ryo, false);
    }

    // ---------------------------------------------------------------- panel actions

    /** The summit's fight is on. (The flag alone is not enough: in saves from before 23 Dec 2026 a task could overwrite the fight's goal.) */
    static boolean summitRuns(ServerPlayer player) {
        return StoryManager.data(player).getString(StoryQuest.GOAL).startsWith("clear|summit_foe|");
    }

    /** The one goal slot holds the summit's fight or a council request: no task may take it. */
    private static boolean busy(ServerPlayer player) {
        if (!summitRuns(player) && !StoryManager.data(player).getString(REQ).endsWith("|active")) return false;
        player.displayClientMessage(ModText.text("story.rec.busy").withStyle(ChatFormatting.GRAY), true);
        return true;
    }

    static void start(ServerPlayer player, String id) {
        CompoundTag data = StoryManager.data(player);
        if (!open(player) || !TASKS.contains(id) || !data.getString("Scene").isEmpty() || taskState(player, id).equals("done")) return;
        if (data.getString(ACTIVE).isEmpty() && busy(player)) return;
        if (!data.getString(ACTIVE).isEmpty() && !data.getString(ACTIVE).equals(id)) {
            player.displayClientMessage(ModText.text("story.rec.busy").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (id.equals(data.getString(ACTIVE))) {   // clicked again: set the task down for now
            setTask(player, id, "");
            data.remove(ACTIVE);
            data.remove(StoryQuest.GOAL);
            data.putString("Objective", "ch5_white");
            StoryManager.tagged(player, "ut_" + id, 160).forEach(net.minecraft.world.entity.Entity::discard);
            StoryManager.tagged(player, "ut_" + id + "_foe", 160).forEach(net.minecraft.world.entity.Entity::discard);
            player.displayClientMessage(ModText.text("story.rec.abandoned").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (NEEDS.containsKey(id) && !taskState(player, NEEDS.get(id)).equals("done")) {
            player.displayClientMessage(ModText.text("story.union.needs", ModText.text("story.ut." + NEEDS.get(id) + ".title")).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        data.putString(ACTIVE, id);
        setTask(player, id, "found");
        StoryManager.play(player, "ut_" + id + "_start");
    }

    /** Tasks that need another first (their words assume it): stone_water after sand_well, cloud_exchange after mist_prisoners. */
    static final java.util.Map<String, String> NEEDS = java.util.Map.of("stone_water", "sand_well", "cloud_exchange", "mist_prisoners");

    /** help|village: a village still under 70 after its three tasks: one more help, as often as needed. */
    static void help(ServerPlayer player, String village) {
        CompoundTag data = StoryManager.data(player);
        if (!open(player) || !canHelp(player, village) || !data.getString("Scene").isEmpty() || !data.getString(ACTIVE).isEmpty() || busy(player)) return;
        data.putString(ACTIVE, "help_" + village);
        StoryManager.play(player, "uh_" + village + "_start");
    }

    static boolean canHelp(ServerPlayer player, String village) {
        if (!VILLAGES.contains(village) || trust(player, village) >= NEEDED) return false;
        for (String id : TASKS) if (id.startsWith(village + "_") && !taskState(player, id).equals("done")) return false;
        return true;
    }

    /** uhelp_done:village */
    static void helpDone(ServerPlayer player, String village) {
        CompoundTag data = StoryManager.data(player);
        data.remove(ACTIVE);
        data.remove(StoryQuest.GOAL);
        data.putString("Objective", summitReady(player) ? "summit_ready" : "ch5_white");
        addTrust(player, village, 8);
    }

    static void decide(ServerPlayer player, String card) {
        CompoundTag data = StoryManager.data(player);
        if (!open(player) || !CARDS.contains(card) || !data.getString("Scene").isEmpty() || !decision(player, card).isEmpty()
                || !unlocked(player, card) || !data.getString(ACTIVE).isEmpty()) return;
        StoryManager.play(player, "uc_" + card);
    }

    static void summit(ServerPlayer player) {
        CompoundTag data = StoryManager.data(player);
        if (!open(player) || !summitReady(player) || !data.getString("Scene").isEmpty() || VillageUnion.leads(player)
                || !data.getString(ACTIVE).isEmpty() || summitRuns(player)) return;
        StoryManager.play(player, "summit_begin");
    }

    static void travel(ServerPlayer player, String village) {
        if (VillageUnion.leads(player)) VillageUnion.travel(player, ShinobiVillage.fromKey(village));
    }

    // ---------------------------------------------------------------- scene actions

    /** utask_done:id: the task is the village's; +10 trust there; back to the panel. */
    static void taskDone(ServerPlayer player, String id) {
        setTask(player, id, "done");
        CompoundTag data = StoryManager.data(player);
        data.remove(ACTIVE);
        data.remove(StoryQuest.GOAL);
        data.putString("Objective", "ch5_white");
        addTrust(player, id.substring(0, id.indexOf('_')), TASK_REWARD);
    }

    /** ucard:id|option (and, for the name card, uname:Name): the decision kept; the first one opens chapter 6. */
    static void card(ServerPlayer player, String card, String option) {
        CompoundTag data = StoryManager.data(player);
        CompoundTag d = data.getCompound(DECISIONS);
        d.putString(card, option);
        data.put(DECISIONS, d);
        if (StoryManager.stage(player).startsWith("ch5_white")) StoryManager.run(player, "stage:ch6_white");
        data.putString("Objective", summitReady(player) ? "summit_ready" : "ch5_white");
    }

    static void name(ServerPlayer player, String name) {
        StoryManager.data(player).putString(NAME, name);
    }

    private static final List<NarutoNpcVariant> KAGE = List.of(NarutoNpcVariant.TSUNADE, NarutoNpcVariant.GAARA, NarutoNpcVariant.MEI,
            NarutoNpcVariant.RAIKAGE, NarutoNpcVariant.ONOKI);

    /** kages_come: the five real Kage take their places at the table at the Crossroads. */
    static void kagesCome(ServerPlayer player) {
        ServerLevel level = player.getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
        BlockPos seat = StoryPlaces.pos(player, "summit");
        if (level == null || seat == null) return;
        BlockPos c = seat.offset(6, 0, 0);   // the middle of the table
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, c.above().getCenter());
        for (int i = 0; i < KAGE.size(); i++) {
            BlockPos at = seat.offset(StoryPlaces.SUMMIT_SEATS[i][0], 0, StoryPlaces.SUMMIT_SEATS[i][1]);
            NarutoNpcEntity kage = NarutoNpcPopulationManager.bringUnique(level, KAGE.get(i), at);
            if (kage == null) continue;
            kage.getPersistentData().putString(StoryManager.NPC, "summit_kage");
            kage.getPersistentData().putString(StoryManager.FOR, player.getUUID().toString());
            kage.setInvulnerable(true);
            kage.setTarget(null);
            kage.setNoAi(true);   // seated until the attack (rise)
            kage.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, c.getCenter());
        }
    }

    /** The hardliners attack: the seated Kage get up and fight. */
    static void rise(ServerPlayer player) {
        for (NarutoNpcEntity kage : StoryManager.tagged(player, "summit_kage", 64)) kage.setNoAi(false);
    }

    /** kages_home: the summit is over; each Kage goes back to their village, untouched by the story. */
    static void kagesHome(ServerPlayer player) {
        for (NarutoNpcEntity kage : StoryManager.tagged(player, "summit_kage", 1024)) {
            kage.getPersistentData().remove(StoryManager.NPC);
            kage.getPersistentData().remove(StoryManager.FOR);
            kage.setInvulnerable(false);
            kage.setNoAi(false);
            StoryWar.Side side = null;
            for (StoryWar.Side s : StoryWar.SIDES) if (s.best().get(0) == kage.getVariant()) side = s;
            if (side != null) {
                BlockPos home = side.zone().horizontalCenter();
                ServerLevel level = (ServerLevel) kage.level();
                BlockPos at = StoryManager.World.surface(level, home.getX(), home.getZ());
                kage.teleportTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
            }
        }
    }

    /** ally:tag: a story character fights beside the player (Raijin at the summit: he never says a word). */
    static void ally(ServerPlayer player, String tag) {
        for (NarutoNpcEntity n : StoryManager.tagged(player, tag, 64)) {
            n.setNoAi(false);
            n.setInvulnerable(false);
            n.assignOrder(player, NarutoNpcEntity.ShinobiOrder.ATTACK_HOSTILES, null);
        }
    }

    /** union_form: the Union, named by the name card; the player its Kage. */
    static void form(ServerPlayer player) {
        String name = StoryManager.data(player).getString(NAME);
        VillageUnion.form(player.serverLevel(), player, name.isEmpty() ? "Birlik" : name);
        StoryManager.run(player, "stage:ch6_white_union");
        StoryManager.data(player).putString("Objective", "union_formed");
    }
}
