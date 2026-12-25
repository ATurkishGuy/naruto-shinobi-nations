package org.narutoshinobinations.story;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.narutoshinobinations.mod.ModEntities;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import org.narutoshinobinations.mod.NarutoNpcVariant;
import org.narutoshinobinations.mod.PlayerNinjaProgressData;
import org.narutoshinobinations.mod.VillageAffiliation;

/**
 * Romance (user, 2 Dec 2026): eleven women of the five nations, each with her own points from -100 to +100.
 * Talk to her (right-click, not crouching) or give her something (right-click holding it, once a day). At +30 the player
 * may ask her to be his girlfriend, at +90 propose (she accepts); from +40 she travels with him if asked. Each has three
 * side quests of her own (user, 3 Dec: "each romance its own, true to her anime self"): her steps, below, mix bringing
 * things, a fight, a meeting at her hour (night, dawn, rain) and a journey together to a land of her choosing. If the player takes the red road (war on the villages) and she learns
 * of it (the war is declared, or she meets him after he chose it), she stays only above her own threshold; below it she
 * turns away and the player chooses: strike her down at once, or let her go. Konan stays whatever happens.
 * Text: assets-source/story/story_romance.py (scenes rom_<id>_*) and its romance/<id>.py dialogue.
 */
@Mod.EventBusSubscriber(modid = StoryMod.MOD_ID)
public final class StoryRomance {
    /** id, variant, dark-road threshold (-101: never turns away), her three quests, favourite gifts, liked gifts. */
    record Heroine(String id, NarutoNpcVariant variant, int dark, List<Step> steps, List<String> fav, List<String> like) {
    }

    /** One of her quests: fetch (item, count), fight (n foes), time (night/dawn/rain) or trip (a land: bloom, desert, sea, mountain, swamp, snow). */
    record Step(String kind, String arg, int n) {
    }

    private static Step fetch(String item, int n) {
        return new Step("fetch", item, n);
    }

    private static Step fight(int n) {
        return new Step("fight", "", n);
    }

    private static Step time(String when) {
        return new Step("time", when, 0);
    }

    private static Step trip(String land) {
        return new Step("trip", land, 0);
    }

    static final List<Heroine> ALL = List.of(
            new Heroine("sakura", NarutoNpcVariant.SAKURA, 70, List.of(fetch("naruto_shinobi_nations:moonflower", 4), fight(3), trip("bloom")),
                    List.of("minecraft:cake", "minecraft:pink_tulip"), List.of("naruto_shinobi_nations:moonflower", "minecraft:sweet_berries")),
            new Heroine("hinata", NarutoNpcVariant.HINATA, 95, List.of(fetch("minecraft:red_wool", 6), time("night"), fight(3)),
                    List.of("minecraft:cookie", "minecraft:lily_of_the_valley"), List.of("naruto_shinobi_nations:moonflower", "minecraft:bread")),
            new Heroine("ino", NarutoNpcVariant.INO, 85, List.of(fetch("naruto_shinobi_nations:sand_rose", 3), fight(3), time("night")),
                    List.of("minecraft:allium", "naruto_shinobi_nations:sand_rose"), List.of("minecraft:poppy", "minecraft:dandelion", "minecraft:oxeye_daisy", "minecraft:red_tulip")),
            new Heroine("konan", NarutoNpcVariant.KONAN, -101, List.of(time("rain"), fetch("minecraft:paper", 16), fight(4)),
                    List.of("minecraft:cornflower", "minecraft:paper"), List.of("minecraft:blue_orchid", "naruto_shinobi_nations:moonflower")),
            new Heroine("temari", NarutoNpcVariant.TEMARI, 80, List.of(fight(4), fetch("naruto_shinobi_nations:wind_grass", 4), trip("desert")),
                    List.of("minecraft:baked_potato", "naruto_shinobi_nations:wind_grass"), List.of("naruto_shinobi_nations:sand_rose", "minecraft:bread")),
            new Heroine("mei", NarutoNpcVariant.MEI, 90, List.of(fetch("minecraft:honey_bottle", 2), trip("sea"), fight(4)),
                    List.of("minecraft:blue_orchid", "minecraft:honey_bottle"), List.of("minecraft:cooked_salmon", "minecraft:cooked_cod")),
            new Heroine("tsunade", NarutoNpcVariant.TSUNADE, 88, List.of(fight(3), fetch("minecraft:sweet_berries", 12), time("night")),
                    List.of("minecraft:honey_bottle", "minecraft:golden_apple"), List.of("minecraft:sweet_berries", "minecraft:pumpkin_pie")),
            new Heroine("tenten", NarutoNpcVariant.TENTEN, 78, List.of(fetch("minecraft:iron_ingot", 8), time("dawn"), trip("mountain")),
                    List.of("minecraft:iron_ingot", "minecraft:arrow"), List.of("minecraft:cooked_beef", "minecraft:flint")),
            new Heroine("shizune", NarutoNpcVariant.SHIZUNE, 85, List.of(fetch("minecraft:carrot", 12), time("dawn"), fight(3)),
                    List.of("minecraft:carrot", "minecraft:glistering_melon_slice"), List.of("minecraft:lily_of_the_valley", "minecraft:apple")),
            new Heroine("karin", NarutoNpcVariant.KARIN, 45, List.of(fetch("naruto_shinobi_nations:red_moss", 4), trip("swamp"), fight(4)),
                    List.of("naruto_shinobi_nations:red_moss", "minecraft:golden_carrot"), List.of("minecraft:cooked_porkchop", "minecraft:apple")),
            new Heroine("samui", NarutoNpcVariant.SAMUI, 82, List.of(fight(3), fetch("naruto_shinobi_nations:chakra_crystal", 2), trip("snow")),
                    List.of("minecraft:azure_bluet", "naruto_shinobi_nations:chakra_crystal"), List.of("minecraft:melon_slice", "minecraft:milk_bucket")));

    /** Her two dates (time or trip), asked in turn every three days while he is with her (ROMANCE_PLAN §6.2). */
    static final java.util.Map<String, List<Step>> DATES = java.util.Map.ofEntries(
            java.util.Map.entry("sakura", List.of(time("night"), trip("bloom"))), java.util.Map.entry("hinata", List.of(time("dawn"), trip("bloom"))),
            java.util.Map.entry("ino", List.of(time("dawn"), trip("bloom"))), java.util.Map.entry("konan", List.of(time("rain"), trip("mountain"))),
            java.util.Map.entry("temari", List.of(time("night"), trip("desert"))), java.util.Map.entry("mei", List.of(time("night"), trip("sea"))),
            java.util.Map.entry("tsunade", List.of(time("night"), trip("mountain"))), java.util.Map.entry("tenten", List.of(time("dawn"), trip("mountain"))),
            java.util.Map.entry("shizune", List.of(time("dawn"), trip("bloom"))), java.util.Map.entry("karin", List.of(time("night"), trip("swamp"))),
            java.util.Map.entry("samui", List.of(time("dawn"), trip("snow"))));
    /** The one gift that ends a quarrel at once (ROMANCE_PLAN §6.5). */
    static final java.util.Map<String, String> MAKEUP = java.util.Map.ofEntries(
            java.util.Map.entry("sakura", "minecraft:pink_petals"), java.util.Map.entry("hinata", "minecraft:cookie"), java.util.Map.entry("ino", "minecraft:lilac"),
            java.util.Map.entry("konan", "minecraft:paper"), java.util.Map.entry("temari", "minecraft:baked_potato"), java.util.Map.entry("mei", "minecraft:cooked_salmon"),
            java.util.Map.entry("tsunade", "minecraft:emerald"), java.util.Map.entry("tenten", "minecraft:iron_sword"), java.util.Map.entry("shizune", "minecraft:golden_carrot"),
            java.util.Map.entry("karin", "minecraft:spyglass"), java.util.Map.entry("samui", "minecraft:blue_ice"));
    static final int ANNIV_DAYS = 7, DATE_DAYS = 3, DATE_KEPT = 8, DATE_MISSED = -6, PARTED_DAYS = 3;
    static final List<String> DISLIKED = List.of("minecraft:rotten_flesh", "minecraft:spider_eye", "minecraft:poisonous_potato", "minecraft:dirt");
    /** Stages. 2 (friend) is not stored: it is +40 points. */
    static final int NONE = 0, MET = 1, DATING = 3, MARRIED = 5, ESTRANGED = -1, DEAD = -2;
    static final int FRIEND = 40, GIRLFRIEND = 30, PROPOSAL = 90;
    static final String ROOT = "Romance", FOE = "NsnRomFoe", LOYAL = "NsnLoyalTo";
    private static final long DAY = 24000L;

    private StoryRomance() {
    }

    static Heroine get(String id) {
        for (Heroine h : ALL) if (h.id.equals(id)) return h;
        return null;
    }

    static Heroine of(NarutoNpcVariant variant) {
        for (Heroine h : ALL) if (h.variant == variant) return h;
        return null;
    }

    static CompoundTag tag(ServerPlayer player, String id) {
        CompoundTag root = StoryManager.data(player).getCompound(ROOT);
        if (!StoryManager.data(player).contains(ROOT)) StoryManager.data(player).put(ROOT, root);
        CompoundTag t = root.getCompound(id);
        if (!root.contains(id)) root.put(id, t);
        return t;
    }

    static int points(ServerPlayer player, String id) {
        return tag(player, id).getInt("P");
    }

    static int stage(ServerPlayer player, String id) {
        return tag(player, id).getInt("S");
    }

    static void add(ServerPlayer player, String id, int delta) {
        CompoundTag t = tag(player, id);
        int s = t.getInt("S");
        if (delta == 0 || s == DEAD || s == ESTRANGED) return;
        int before = t.getInt("P");
        int after = Math.max(-100, Math.min(100, before + delta));
        t.putInt("P", after);
        if (after == before) return;
        player.displayClientMessage(ModText.text("story.rom.points", ModText.text("story.rom." + id + ".name"), (after > before ? "+" : "") + (after - before), after)
                .withStyle(after > before ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_GRAY), true);
    }

    static long day(ServerPlayer player) {
        return player.serverLevel().getDayTime() / DAY;
    }

    /** True once a day per heroine and kind (gift, chat, flirt). */
    private static boolean daily(ServerPlayer player, String id, String kind) {
        CompoundTag t = tag(player, id);
        long today = day(player) + 1;   // +1: day 0 must not read as "never"
        if (t.getLong(kind) == today) return false;
        t.putLong(kind, today);
        return true;
    }

    private static String spouse(ServerPlayer player) {
        for (Heroine h : ALL) if (stage(player, h.id) == MARRIED) return h.id;
        return "";
    }

    /** The one he is with (girlfriend or wife), "" if none. */
    static String partner(ServerPlayer player) {
        String wife = spouse(player);
        if (!wife.isEmpty()) return wife;
        for (Heroine h : ALL) if (stage(player, h.id) == DATING) return h.id;
        return "";
    }

    // ---------------------------------------------------------------- faithfulness (user, 3 Dec 2026: "date one, flirt
    // with another: does she find out? Konan is a villain, Sakura and Hinata are good: they must not hear of each other
    // unless they see it") — plan: story-addon/ROMANCE_PLAN.md

    /** Who talks to whom, and how many ticks a rumour takes along that tie. A heroine in no circle hears only what she sees. */
    record Circle(List<String> members, long delay) {
    }

    static final List<Circle> CIRCLES = List.of(
            new Circle(List.of("sakura", "hinata", "ino", "tsunade", "shizune", "tenten"), 6000L),   // the Leaf: the same streets
            new Circle(List.of("tsunade", "mei", "samui"), 12000L),   // the Kage summits: Tsunade, the Mizukage, the Raikage's guard
            new Circle(List.of("temari", "ino", "tsunade"), 12000L));   // the Sand's envoy to the Leaf
    static final int WITNESS_RANGE = 16, JEALOUS = -25, RIVAL = -10, GOSSIP = -5, REPAIR = 10;

    /** The shortest tie between two heroines, or -1 when they do not know each other (Konan, Karin: nobody). */
    static long tie(String a, String b) {
        long best = -1;
        for (Circle c : CIRCLES) {
            if (c.members.contains(a) && c.members.contains(b) && (best < 0 || c.delay < best)) best = c.delay;
        }
        return best;
    }

    private static CompoundTag root(ServerPlayer player) {
        CompoundTag data = StoryManager.data(player);
        if (!data.contains(ROOT)) data.put(ROOT, new CompoundTag());
        return data.getCompound(ROOT);
    }

    /**
     * He flirted with `with` while seeing `partner`: an incident. Heroines who see it (near, in sight) know at once; from
     * each who knows, it walks her circles later. `with` herself knows only that he flirted, not that he is taken.
     */
    static void cheat(ServerPlayer player, String with, String partner) {
        CompoundTag root = root(player);
        int incident = root.getInt("NewsSeq") + 1;
        root.putInt("NewsSeq", incident);
        root.putString("News" + incident, with + "|" + partner);
        for (Heroine h : ALL) {
            if (h.id.equals(with) || stage(player, h.id) < MET || stage(player, h.id) == DEAD) continue;
            NarutoNpcEntity npc = near(player, h, WITNESS_RANGE);
            if (npc != null && npc.hasLineOfSight(player)) {
                learn(player, h.id, incident);
                if (h.id.equals(partner) && near(player, get(with), WITNESS_RANGE) != null) root.putString("PairNext", "rom_pair_" + partner + "_" + with);
            }
        }
    }

    /** She learns of an incident (once): what it means to her, then she passes it on along her circles. */
    static void learn(ServerPlayer player, String id, int incident) {
        learn(player, id, incident, "");
    }

    /** from: the heroine who told her ("" when she saw it herself). */
    static void learn(ServerPlayer player, String id, int incident, String from) {
        CompoundTag t = tag(player, id);
        String heard = "|" + t.getString("Heard") + "|";
        if (heard.contains("|" + incident + "|")) return;
        t.putString("Heard", t.getString("Heard").isEmpty() ? String.valueOf(incident) : t.getString("Heard") + "|" + incident);
        String[] news = root(player).getString("News" + incident).split("\\|");
        if (news.length < 2) return;
        String with = news[0], partner = news[1];
        if (id.equals(partner) && stage(player, id) >= DATING) {   // his own girl: a broken promise
            t.putInt("Breaches", t.getInt("Breaches") + 1);
            t.putBoolean("Crisis", true);
            t.putBoolean("Confront", true);
            if (!from.isEmpty()) t.putString("HeardFrom", from);
            add(player, id, JEALOUS);
        } else if (id.equals(with)) {   // the other one: he was never free
            t.putBoolean("Taken", true);
            t.putBoolean("Rival", true);
            add(player, id, RIVAL);
        } else {
            t.putBoolean("Gossip", true);
            add(player, id, GOSSIP);
        }
        long now = player.serverLevel().getGameTime();
        CompoundTag pending = root(player).getCompound("Pending");
        for (Heroine h : ALL) {   // "<incident>|<heroine>" -> when it reaches her
            long delay = tie(id, h.id);
            String key = incident + "|" + h.id;
            if (delay < 0 || h.id.equals(id) || pending.contains(key) || ("|" + tag(player, h.id).getString("Heard") + "|").contains("|" + incident + "|")) continue;
            pending.putLong(key, now + delay);
            pending.putString("From" + key, id);
        }
        root(player).put("Pending", pending);
    }

    /** Rumours whose time has come reach their heroine (only one she has met cares). */
    private static void rumours(ServerPlayer player) {
        CompoundTag pending = root(player).getCompound("Pending");
        long now = player.serverLevel().getGameTime();
        for (String key : new ArrayList<>(pending.getAllKeys())) {
            if (key.startsWith("From") || pending.getLong(key) > now) continue;
            pending.remove(key);
            String from = pending.getString("From" + key);
            pending.remove("From" + key);
            String[] p = key.split("\\|");
            if (p.length == 2 && stage(player, p[1]) >= MET && stage(player, p[1]) != DEAD) learn(player, p[1], Integer.parseInt(p[0]), from);
        }
    }

    /** He or she ends it: back to acquaintances, a little colder; a wife's marriage ends the same way. */
    private static void breakup(ServerPlayer player, String id, int points) {
        CompoundTag t = tag(player, id);
        t.putInt("S", MET);
        t.putInt("P", Math.min(t.getInt("P"), points));
        t.putBoolean("F", false);
        t.remove("Crisis");
        t.remove("Confront");
        t.remove("RepairDay");
        t.remove("D");
        t.putLong("PartedAt", day(player));
        Heroine h = get(id);
        NarutoNpcEntity npc = h == null ? null : near(player, h, 48);
        if (npc != null) npc.clearOrder(player);
    }

    /** Where she is for the journal and the seal: her live self, where the world last saw her, else her home village. */
    static BlockPos whereabouts(ServerPlayer player, Heroine h) {
        return whereabouts(player, h.variant);
    }

    /** The same for any unique character (StorySide's quest givers too). */
    static BlockPos whereabouts(ServerPlayer player, NarutoNpcVariant variant) {
        Heroine h = new Heroine("", variant, 0, List.of(), List.of(), List.of());
        NarutoNpcEntity npc = near(player, h, 96);
        if (npc != null) return npc.blockPosition();
        ServerLevel world = player.getServer().getLevel(org.narutoshinobinations.mod.ShinobiDimensions.SHINOBI_WORLD);
        if (world == null) return null;
        org.narutoshinobinations.mod.NarutoWorldData seen = org.narutoshinobinations.mod.NarutoWorldData.get(world);
        if (seen.isAlive(h.variant) && seen.position(h.variant) != null) return seen.position(h.variant);
        for (StoryRecruits.Candidate c : StoryRecruits.ALL) if (c.variant() == h.variant) return c.home().horizontalCenter();
        org.narutoshinobinations.mod.ShinobiMapZones.Zone zone = StoryManager.zone(VillageAffiliation.of(h.variant));
        return zone == null ? null : zone.horizontalCenter();
    }

    // ---------------------------------------------------------------- conditions and actions from the scenes

    /** Scene conditions after "rom:": "<id>:love>=N", "<id>:stage<N", "<id>:stage=N", "<id>:follow", "<id>:nofollow", "<id>:quest",
     *  "<id>:free" (he is with no one else), "<id>:taken" (he is with someone else and she does not know), "<id>:calm" (no trust crisis), "nospouse". */
    static boolean cond(ServerPlayer player, String c) {
        if (c.equals("nospouse")) return spouse(player).isEmpty();
        String[] p = c.split(":", 2);
        if (p.length < 2 || get(p[0]) == null) return false;
        String id = p[0], test = p[1];
        if (test.startsWith("love>=")) return points(player, id) >= Integer.parseInt(test.substring(6));
        if (test.startsWith("stage<")) return stage(player, id) < Integer.parseInt(test.substring(6));
        if (test.startsWith("stage=")) return stage(player, id) == Integer.parseInt(test.substring(6));
        if (test.equals("follow")) return tag(player, id).getBoolean("F");
        if (test.equals("nofollow")) return !tag(player, id).getBoolean("F");
        if (test.equals("quest")) return questOffer(player, id) > 0;
        String partner = partner(player);
        if (test.equals("free")) return partner.isEmpty() || partner.equals(id);   // no one else: he may court her openly
        if (test.equals("taken")) return !partner.isEmpty() && !partner.equals(id) && !tag(player, id).getBoolean("Taken");
        if (test.equals("calm")) return !tag(player, id).getBoolean("Crisis");
        if (test.equals("alone")) return alone(player, get(id));
        return false;
    }

    /** "Boşta yakalarsak" (user, 3 Dec): she is by him, outside every village, and no one else (shinobi, villager, player) within 32 blocks. */
    static boolean alone(ServerPlayer player, Heroine h) {
        NarutoNpcEntity her = near(player, h, 8);
        if (her == null || org.narutoshinobinations.mod.VillageBoundaryManager.villageAt(player.serverLevel(), her.blockPosition()) != null) return false;
        return player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, her.getBoundingBox().inflate(32),
                e -> e != her && e != player && e.isAlive() && (e instanceof NarutoNpcEntity || e instanceof net.minecraft.world.entity.player.Player
                        || e instanceof net.minecraft.world.entity.npc.Npc)).isEmpty();
    }

    /** Scene actions "rom:<what>|<id>|<arg>". */
    static void run(ServerPlayer player, String arg) {
        String[] a = arg.split("\\|");
        Heroine h = a.length > 1 ? get(a[1]) : null;
        if (h == null) return;
        String id = h.id;
        switch (a[0]) {
            case "meet" -> {
                tag(player, id).putInt("S", MET);
                add(player, id, switch (a.length > 2 ? a[2] : "") {
                    case "warm" -> 8;
                    case "play" -> id.equals("samui") || id.equals("konan") ? 0 : id.equals("hinata") ? 3 : 6;
                    default -> -8;
                });
            }
            case "chat" -> {
                if (daily(player, id, "Chat")) add(player, id, 2);
                StoryManager.play(player, "rom_" + id + "_chat_" + "abc".charAt(player.getRandom().nextInt(3)));
            }
            case "flirt" -> {
                String partner = partner(player);
                if (!partner.isEmpty() && !partner.equals(id)) {   // behind his girlfriend's back (the choice says so)
                    if (tag(player, id).getBoolean("Taken")) return;   // she knows: she will not have it
                    cheat(player, id, partner);
                }
                if (daily(player, id, "Flirt")) add(player, id, id.equals("samui") ? 2 : 3);
                StoryManager.play(player, "rom_" + id + "_flirt_" + (player.getRandom().nextBoolean() ? "a" : "b"));
            }
            case "breakup" -> breakup(player, id, 10);
            case "sorry" -> {   // the apology after she found out: once forgiven, never twice, not when it broke her
                CompoundTag t = tag(player, id);
                t.remove("Confront");
                if (t.getInt("Breaches") >= 2 || t.getInt("P") < 40) {
                    breakup(player, id, -20);
                    StoryManager.play(player, "rom_" + id + "_jealous_leave");
                } else {
                    t.putLong("RepairDay", day(player) + 1);
                    StoryManager.play(player, "rom_" + id + "_jealous_forgive");
                }
            }
            case "end" -> {
                breakup(player, id, -20);
                tag(player, id).remove("Confront");
            }
            case "quest" -> offer(player, h);
            case "follow" -> {
                tag(player, id).putBoolean("F", true);
                NarutoNpcEntity npc = near(player, h, 24);
                if (npc != null) npc.assignOrder(player, NarutoNpcEntity.ShinobiOrder.FOLLOW, null);
                say(player, id, "follow");
            }
            case "stay" -> {
                tag(player, id).putBoolean("F", false);
                NarutoNpcEntity npc = near(player, h, 48);
                if (npc != null) npc.clearOrder(player);
                say(player, id, "stay");
            }
            case "stage" -> {
                int s = Integer.parseInt(a[2]);
                tag(player, id).putInt("S", s);
                if (s >= DATING) together(player, tag(player, id));
                if (s == MARRIED) {
                    player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 0.8F);
                    add(player, id, 10);
                }
            }
            case "darkstay" -> {
                CompoundTag t = tag(player, id);
                t.putBoolean("Resolved", true);
                NarutoNpcEntity npc = near(player, h, 48);
                if (npc != null) npc.getPersistentData().putUUID(LOYAL, player.getUUID());   // she never turns on him (NarutoNpcEntity)
                t.putBoolean("Loyal", true);
            }
            case "afterstay" -> {   // he chose her after the cave: she keeps him without knowing why
                tag(player, id).putBoolean("After", true);
                add(player, id, 5);
            }
            case "kill" -> kill(player, h);
            case "leave" -> {
                CompoundTag t = tag(player, id);
                t.putBoolean("Resolved", true);
                t.putInt("P", -100);
                t.putInt("S", ESTRANGED);
                t.putBoolean("F", false);
                NarutoNpcEntity npc = near(player, h, 48);
                if (npc != null) {
                    npc.clearOrder(player);
                    npc.getPersistentData().remove(LOYAL);
                }
            }
            default -> {
            }
        }
    }

    private static void say(ServerPlayer player, String id, String key) {
        player.sendSystemMessage(ModText.text("story.who.rec_" + id).withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(net.minecraft.network.chat.Component.literal(": ").withStyle(ChatFormatting.GRAY))
                .append(ModText.text("story.rom." + id + "." + key, playerName(player)).withStyle(ChatFormatting.WHITE)));
        Heroine h = get(id);
        NarutoNpcEntity npc = h == null ? null : near(player, h, 16);
        if (!key.equals("hurt")) StoryVoice.say(npc != null ? npc : player, id, StoryVoice.tone(key));   // her own hurt cry comes from StoryVoice.hurt
    }

    private static String playerName(ServerPlayer player) {
        String name = StoryManager.data(player).getString("Name");
        return name.isEmpty() ? player.getGameProfile().getName() : name;
    }

    static NarutoNpcEntity near(ServerPlayer player, Heroine h, double range) {
        return player.serverLevel().getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(range),
                n -> n.isAlive() && n.getVariant() == h.variant).stream().findFirst().orElse(null);
    }

    // ---------------------------------------------------------------- talking and gifts

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        if (event.isCanceled() || event.getHand() != InteractionHand.MAIN_HAND || event.getEntity().isShiftKeyDown()) return;
        if (!(event.getTarget() instanceof NarutoNpcEntity npc) || !npc.getPersistentData().getString(StoryManager.NPC).isEmpty()) return;   // a story character: the story talks
        if (event.getItemStack().getItem() instanceof org.narutoshinobinations.mod.ArmorClothItem && org.narutoshinobinations.mod.ArmorMaster.isMaster(npc)) return;   // cloth in hand: Tenten sews
        Heroine h = of(npc.getVariant());
        if (h == null || npc.isShadowClone() || npc.getPersistentData().getBoolean("NsnStoryFoe") || npc.getTarget() == event.getEntity()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            if (event.getEntity().level().isClientSide) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
            return;
        }
        if (StoryManager.mode(player) != StoryManager.STORY || !player.getPersistentData().getCompound(StoryManager.ROOT).getString("Ended").isEmpty()) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!StoryManager.data(player).getString("Scene").isEmpty()) {
            StoryManager.armband(player);
            return;
        }
        ItemStack held = player.getMainHandItem();
        if (!held.isEmpty() && stage(player, h.id) >= MET && gift(player, h, held)) return;
        talk(player, h, npc);
    }

    static void talk(ServerPlayer player, Heroine h, NarutoNpcEntity npc) {
        String id = h.id;
        CompoundTag t = tag(player, id);
        int s = t.getInt("S");
        if (s == DEAD) return;
        if (s == ESTRANGED) {
            say(player, id, "greet_cold");
            return;
        }
        npc.getLookControl().setLookAt(player);
        if (s >= MET && "red".equals(StoryManager.data(player).getString(StoryPanel.PATH))) t.putBoolean("Knows", true);   // she learns it from him
        if (t.getBoolean("Knows") && !t.getBoolean("Resolved")) {
            confront(player, h);
            return;
        }
        if (t.getBoolean("Loyal")) npc.getPersistentData().putUUID(LOYAL, player.getUUID());
        if (s >= DATING && StoryManager.flag(player, "voice_refused") && !t.getBoolean("After")) {   // back from the cave: stay, part or kill
            StoryManager.play(player, "rom_" + id + "_after");
            return;
        }
        if (s == MET && t.contains("PartedAt")) {   // after a breakup: cold for three days, then friends (§6.7)
            if (day(player) - t.getLong("PartedAt") < PARTED_DAYS) {
                say(player, id, "greet_cold");
                return;
            }
            t.remove("PartedAt");
            t.putInt("P", Math.max(t.getInt("P"), 10));
            StoryManager.play(player, "rom_" + id + "_friends");
            return;
        }
        if (heartScene(player, h)) return;
        if (t.getBoolean("Blab")) {   // she was the one who told his girl: she owns it (§6.3)
            t.remove("Blab");
            StoryManager.play(player, "rom_" + id + "_blab");
            return;
        }
        if (s >= DATING && !t.getBoolean("Crisis") && dates(player, h, t, npc)) return;
        if (t.getBoolean("Gossip")) {   // she heard something about him
            t.remove("Gossip");
            say(player, id, "gossip");
        }
        if (s == NONE) {
            StoryManager.play(player, "rom_" + id + "_meet");
            return;
        }
        int q = t.getInt("Q");
        if (q % 2 == 1 && q <= 5 && stepDone(player, id, t, h.steps.get(q / 2), npc)) {
            Step st = h.steps.get(q / 2);
            if (st.kind.equals("fetch")) take(player, st.arg, st.n);
            t.putInt("Q", q + 1);
            add(player, id, q == 5 ? 15 : 12);
            StoryManager.play(player, "rom_" + id + "_q" + (q + 1) / 2 + "_done");
            return;
        }
        int p = t.getInt("P");
        StoryManager.play(player, "rom_" + id + (p < 0 ? "_cold" : s == MARRIED ? "_talk2" : s >= DATING ? "_talk1" : "_talk0"));
    }

    /** He is with her from today: the first anniversary in a week, the first date in three days. */
    static void together(ServerPlayer player, CompoundTag t) {
        t.putLong("Anniv", day(player) + ANNIV_DAYS);
        t.putLong("DateNext", day(player) + DATE_DAYS);
    }

    /** Anniversaries and dates as he talks to her; true when a scene played. */
    static boolean dates(ServerPlayer player, Heroine h, CompoundTag t, NarutoNpcEntity npc) {
        String id = h.id;
        long today = day(player);
        if (!t.contains("Anniv")) together(player, t);   // a save from before
        int d = t.getInt("D");
        if (d > 0) {
            CompoundTag date = t.getCompound("Date");
            Step st = DATES.get(id).get(d - 1);
            if (today - t.getLong("DAt") > DATE_DAYS) {
                end(player, h, t, today);
                add(player, id, DATE_MISSED);
                StoryManager.play(player, "rom_" + id + "_date_missed");
                return true;
            }
            if (stepDone(player, id, date, st, npc)) {
                end(player, h, t, today);
                add(player, id, DATE_KEPT);
                StoryManager.play(player, "rom_" + id + "_date" + d + "_done");
                return true;
            }
            return false;
        }
        if (today >= t.getLong("Anniv")) {
            t.putLong("Anniv", today + ANNIV_DAYS);
            add(player, id, 5);
            StoryManager.play(player, "rom_" + id + (t.getInt("S") == MARRIED ? "_home" : "_anniv"));
            return true;
        }
        if (today >= t.getLong("DateNext")) {
            d = t.getInt("DLast") % 2 + 1;
            t.putInt("D", d);
            t.putInt("DLast", d);
            t.putLong("DAt", today);
            CompoundTag date = new CompoundTag();
            Step st = DATES.get(id).get(d - 1);
            begin(player, id, date, st, npc);
            t.put("Date", date);
            if (st.kind.equals("trip")) t.putBoolean("F", true);
            StoryManager.play(player, "rom_" + id + "_date" + d + "_ask");
            return true;
        }
        return false;
    }

    private static void end(ServerPlayer player, Heroine h, CompoundTag t, long today) {
        t.remove("D");
        t.remove("Date");
        t.putLong("DateNext", today + DATE_DAYS);
    }

    /** Whether the quest under way is done as he talks to her (npc: she, here). */
    static boolean stepDone(ServerPlayer player, String key, CompoundTag t, Step st, net.minecraft.world.entity.Entity npc) {
        ServerLevel level = player.serverLevel();
        return switch (st.kind) {
            case "fetch" -> count(player, st.arg) >= st.n;
            case "fight" -> foes(player, key).isEmpty();
            case "find" -> {   // he reached the marked place (StorySide.tick asks this every second)
                double dx = player.getX() - t.getInt("FindX") - 0.5D, dz = player.getZ() - t.getInt("FindZ") - 0.5D;
                yield t.contains("FindX") && dx * dx + dz * dz < 36.0D;
            }
            case "time" -> {   // her hour; or after two days, so it never sticks (a dry spell, a long night of sleep)
                long time = level.getDayTime() % DAY;
                boolean now = switch (st.arg) {
                    case "dawn" -> time >= 22500L || time < 2000L;
                    case "rain" -> level.isRaining();
                    default -> time >= 13000L;
                };
                yield now || StoryQuest.frozen(player) || day(player) >= t.getLong("QAt") + 2;
            }
            default -> npc != null && land(level.getBiome(npc.blockPosition()), st.arg);
        };
    }

    /** The lands her journeys go to; wide on purpose, so one is found within a day or two of travel. */
    static boolean land(net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> b, String land) {
        return switch (land) {
            case "bloom" -> b.is(net.minecraft.world.level.biome.Biomes.CHERRY_GROVE) || b.is(net.minecraft.world.level.biome.Biomes.FLOWER_FOREST)
                    || b.is(net.minecraft.world.level.biome.Biomes.MEADOW) || b.is(net.minecraft.world.level.biome.Biomes.SUNFLOWER_PLAINS);
            case "desert" -> b.is(net.minecraftforge.common.Tags.Biomes.IS_DESERT) || b.is(net.minecraft.tags.BiomeTags.IS_BADLANDS)
                    || b.is(net.minecraft.tags.BiomeTags.IS_SAVANNA);
            case "sea" -> b.is(net.minecraft.tags.BiomeTags.IS_OCEAN) || b.is(net.minecraft.tags.BiomeTags.IS_BEACH);
            case "mountain" -> b.is(net.minecraft.tags.BiomeTags.IS_MOUNTAIN) || b.is(net.minecraftforge.common.Tags.Biomes.IS_MOUNTAIN);
            case "swamp" -> b.is(net.minecraftforge.common.Tags.Biomes.IS_SWAMP);
            case "snow" -> b.is(net.minecraftforge.common.Tags.Biomes.IS_SNOWY);
            default -> false;
        };
    }

    /** 0 nothing to offer; 1..3 the next quest, which opens at 0, 10 and 20 points. */
    static int questOffer(ServerPlayer player, String id) {
        CompoundTag t = tag(player, id);
        int q = t.getInt("Q"), p = t.getInt("P");
        if (t.getInt("S") < MET || p < 0) return 0;
        if (q == 0) return 1;
        if (q == 2 && p >= 10) return 2;
        if (q == 4 && p >= 20) return 3;
        return 0;
    }

    private static void offer(ServerPlayer player, Heroine h) {
        int n = questOffer(player, h.id);
        if (n == 0) return;
        CompoundTag t = tag(player, h.id);
        t.putInt("Q", n * 2 - 1);
        begin(player, h.id, t, h.steps.get(n - 1), near(player, h, 24));
        StoryManager.play(player, "rom_" + h.id + "_q" + n + "_ask");
    }

    /** A step begins (key: whose step, for its foes and marks; t: where its state is kept; npc: who asked, if here). */
    static void begin(ServerPlayer player, String key, CompoundTag t, Step st, NarutoNpcEntity npc) {
        t.putLong("QAt", day(player));
        switch (st.kind) {
            case "fight" -> foesFor(player, key, st.n);
            case "trip" -> {   // the one who asked comes along at once
                t.putBoolean("F", true);
                if (npc != null) npc.assignOrder(player, NarutoNpcEntity.ShinobiOrder.FOLLOW, null);
            }
            case "find" -> {   // a place 60-110 blocks off; the way arrow points there (StorySide.target)
                ServerLevel level = player.serverLevel();
                double ang = player.getRandom().nextDouble() * Math.PI * 2, dist = 60 + player.getRandom().nextInt(51);
                BlockPos at = StoryManager.World.surface(level, (int) (player.getX() + Math.cos(ang) * dist), (int) (player.getZ() + Math.sin(ang) * dist));
                t.putInt("FindX", at.getX());
                t.putInt("FindZ", at.getZ());
                if (st.arg.equals("cat")) {   // Tora waits there, the real cat
                    net.minecraft.world.entity.animal.Cat cat = net.minecraft.world.entity.EntityType.CAT.create(level);
                    if (cat != null) {
                        cat.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, 0, 0);
                        cat.setCustomName(net.minecraft.network.chat.Component.literal("Tora"));
                        cat.setPersistenceRequired();
                        cat.setNoAi(true);
                        cat.getPersistentData().putString(FOE + "Mark", player.getUUID() + "|" + key);
                        level.addFreshEntity(cat);
                    }
                }
            }
            default -> {
            }
        }
    }

    /** The marks a find step left (Tora), gone once found. */
    static void clearMarks(ServerPlayer player, String key) {
        String k = player.getUUID() + "|" + key;
        player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, player.getBoundingBox().inflate(32),
                e -> k.equals(e.getPersistentData().getString(FOE + "Mark"))).forEach(net.minecraft.world.entity.Entity::discard);
    }

    /** Her fight: n rogues come at them, made a match for the player like every story foe. */
    private static void foesFor(ServerPlayer player, String key, int count) {
        ServerLevel level = player.serverLevel();
        for (int i = 0; i < count; i++) {
            double ang = Math.PI * 2 * i / count + player.getRandom().nextDouble();
            BlockPos at = StoryManager.World.surface(level, (int) (player.getX() + Math.cos(ang) * 10), (int) (player.getZ() + Math.sin(ang) * 10));
            NarutoNpcEntity foe = ModEntities.NARUTO_NPC.get().create(level);
            if (foe == null) continue;
            foe.setVariant(NarutoNpcVariant.ROGUE_NINJA);
            foe.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, player.getRandom().nextFloat() * 360.0F, 0.0F);
            foe.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
            foe.markManualSpawn();
            foe.getPersistentData().putString(FOE, player.getUUID() + "|" + key);
            foe.getPersistentData().putFloat(StoryQuest.HIT, 0.07F);
            foe.getPersistentData().putBoolean("NsnStoryNoJutsu", true);
            StoryPower.match(player, foe, 0.55D);
            level.addFreshEntity(foe);
            foe.setTarget(player);
        }
    }

    static List<NarutoNpcEntity> foes(ServerPlayer player, String id) {
        String key = player.getUUID() + "|" + id;
        return player.serverLevel().getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(96),
                n -> n.isAlive() && key.equals(n.getPersistentData().getString(FOE)));
    }

    private static Item item(String key) {
        return ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(key));
    }

    static int count(ServerPlayer player, String key) {
        Item item = item(key);
        int n = 0;
        for (ItemStack s : player.getInventory().items) if (!s.isEmpty() && s.is(item)) n += s.getCount();
        return n;
    }

    static void take(ServerPlayer player, String key, int count) {
        Item item = item(key);
        for (ItemStack s : player.getInventory().items) {
            if (count <= 0) break;
            if (!s.isEmpty() && s.is(item)) {
                int n = Math.min(count, s.getCount());
                s.shrink(n);
                count -= n;
            }
        }
    }

    /** A gift in the main hand; false when the item is not a gift at all (then she just talks). */
    static boolean gift(ServerPlayer player, Heroine h, ItemStack held) {
        String key = String.valueOf(ForgeRegistries.ITEMS.getKey(held.getItem()));
        boolean bouquet = held.is(StoryMod.FLOWER_BOUQUET.get());
        boolean makeup = key.equals(MAKEUP.get(h.id));
        int value;
        String reaction;
        if (bouquet) {
            value = h.id.equals("ino") ? 16 : 10;
            reaction = "gift_bouquet";
        } else if (h.fav.contains(key)) {
            value = 12;
            reaction = "gift_love";
        } else if (h.like.contains(key)) {
            value = 5;
            reaction = "gift_like";
        } else if (DISLIKED.contains(key)) {
            value = -5;
            reaction = "gift_dislike";
        } else if (held.isEdible() || held.is(net.minecraft.tags.ItemTags.SMALL_FLOWERS)) {
            value = 1;
            reaction = "gift_neutral";
        } else if (makeup) {
            value = 1;
            reaction = "gift_neutral";
        } else {
            return false;
        }
        CompoundTag t = tag(player, h.id);
        if (key.equals(MAKEUP.get(h.id)) && !t.getBoolean("Confront") && (t.getBoolean("Crisis") || t.getInt("P") < 0)) {   // her own peace offering (§6.5)
            held.shrink(1);
            t.remove("Crisis");
            t.remove("RepairDay");
            if (t.getInt("P") < 5) add(player, h.id, 5 - t.getInt("P"));
            else add(player, h.id, REPAIR);
            StoryManager.play(player, "rom_" + h.id + "_makeup");
            return true;
        }
        int q = t.getInt("Q");
        if (q % 2 == 1 && q <= 5 && h.steps.get(q / 2).kind.equals("fetch") && h.steps.get(q / 2).arg.equals(key)) return false;   // her quest's items go through talking
        if (!daily(player, h.id, "Gift")) {
            say(player, h.id, "gift_wait");
            return true;
        }
        if (value > 0) held.shrink(1);   // a bad gift is handed back
        add(player, h.id, value);
        say(player, h.id, reaction);
        return true;
    }

    // ---------------------------------------------------------------- the red road

    /** Every second: the world knows once the war is declared; she confronts him when he comes near. */
    static void tick(ServerPlayer player) {
        rumours(player);
        if (StoryManager.data(player).getString("Scene").isEmpty() && root(player).contains("PairNext")) {   // the two meet over him (§6.4)
            String pair = root(player).getString("PairNext");
            root(player).remove("PairNext");
            StoryManager.play(player, pair);
            return;
        }
        if (StoryManager.data(player).getString("Scene").isEmpty()) {
            for (Heroine h : ALL) {   // she comes to him when she sees him, she does not wait to be spoken to
                CompoundTag t = tag(player, h.id);
                if ((t.getBoolean("Confront") || t.getBoolean("Rival")) && near(player, h, 10) != null && heartScene(player, h)) return;
            }
        }
        boolean war = PlayerNinjaProgressData.declaredWar(player) && "red".equals(StoryManager.data(player).getString(StoryPanel.PATH));
        for (Heroine h : ALL) {
            CompoundTag t = tag(player, h.id);
            int s = t.getInt("S");
            if (s < MET || t.getBoolean("Resolved")) continue;
            if (war) t.putBoolean("Knows", true);
            if (!t.getBoolean("Knows") || !StoryManager.data(player).getString("Scene").isEmpty()) continue;
            NarutoNpcEntity npc = near(player, h, 10);
            if (npc != null) {
                confront(player, h);
                return;
            }
        }
        for (Heroine h : ALL) {   // a companion who was told to follow keeps following after a reload
            CompoundTag t = tag(player, h.id);
            if (!t.getBoolean("F") || t.getInt("S") < MET) continue;
            NarutoNpcEntity npc = near(player, h, 32);
            if (npc != null && !npc.isOwnedBy(player)) npc.assignOrder(player, NarutoNpcEntity.ShinobiOrder.FOLLOW, null);
        }
    }

    /** What she must say first: she found out (confront), she learns he is taken (rival), or he kept his word (repair). */
    private static boolean heartScene(ServerPlayer player, Heroine h) {
        CompoundTag t = tag(player, h.id);
        if (t.getBoolean("Confront") && t.getInt("S") >= DATING) {
            StoryManager.play(player, "rom_" + h.id + "_jealous");
            String from = t.getString("HeardFrom");
            if (!from.isEmpty() && get(from) != null) {   // she says who told her; that one owns it when he talks to her
                t.remove("HeardFrom");
                tag(player, from).putBoolean("Blab", true);
                player.sendSystemMessage(ModText.text("story.rom.heard_from", ModText.text("story.rom." + h.id + ".name"), ModText.text("story.rom." + from + ".name"))
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
            return true;
        }
        if (t.getBoolean("Rival")) {
            t.remove("Rival");
            StoryManager.play(player, "rom_" + h.id + "_rival");
            return true;
        }
        if (t.getBoolean("Crisis") && t.contains("RepairDay") && day(player) >= t.getLong("RepairDay")) {
            t.remove("Crisis");
            t.remove("RepairDay");
            add(player, h.id, REPAIR);
            StoryManager.play(player, "rom_" + h.id + "_repair_done");
            return true;
        }
        return false;
    }

    private static void confront(ServerPlayer player, Heroine h) {
        boolean stays = points(player, h.id) >= h.dark;   // Hinata 95, Sakura 70, Ino 85... Konan always
        StoryManager.play(player, "rom_" + h.id + (stays ? "_dark_stay" : "_dark_reject"));
    }

    /** "Anında karnını delip öldürelim": one blow, and she stays dead in this world. */
    private static void kill(ServerPlayer player, Heroine h) {
        CompoundTag t = tag(player, h.id);
        t.putBoolean("Resolved", true);
        t.putInt("S", DEAD);
        t.putBoolean("F", false);
        StoryManager.World w = StoryManager.World.get(player.getServer());
        w.slain.add(h.variant.key());
        w.setDirty();
        NarutoNpcEntity npc = near(player, h, 48);
        if (npc == null) return;
        npc.setInvulnerable(false);
        npc.setNoAi(false);
        npc.getPersistentData().remove(LOYAL);
        player.serverLevel().playSound(null, npc.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.2F, 0.7F);
        player.serverLevel().playSound(null, npc.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.0F, 0.6F);
        npc.hurt(player.damageSources().playerAttack(player), Float.MAX_VALUE);
        if (npc.isAlive()) npc.kill();
    }

    // ---------------------------------------------------------------- the world changes her mind

    /** The story's light and shadow choices: each met heroine takes them her own way. */
    static void mood(ServerPlayer player, boolean light, int amount) {
        for (Heroine h : ALL) {
            if (stage(player, h.id) < MET) continue;
            int delta = light ? Math.min(3, amount) : h.dark < 0 ? 0 : h.id.equals("karin") ? -amount : -2 * amount;
            add(player, h.id, delta);
        }
    }

    @SubscribeEvent
    public static void hurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof NarutoNpcEntity npc) || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        Heroine h = of(npc.getVariant());
        if (h == null || StoryManager.mode(player) != StoryManager.STORY || stage(player, h.id) < MET || stage(player, h.id) == DEAD) return;
        long now = player.serverLevel().getGameTime();
        CompoundTag t = tag(player, h.id);
        if (now - t.getLong("HurtAt") < 100) return;
        t.putLong("HurtAt", now);
        add(player, h.id, -10);
        say(player, h.id, "hurt");
    }

    @SubscribeEvent
    public static void died(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof NarutoNpcEntity dead) || !dead.getVariant().unique()
                || !(event.getSource().getEntity() instanceof ServerPlayer player) || StoryManager.mode(player) != StoryManager.STORY) return;
        Heroine killed = of(dead.getVariant());
        if (killed != null && stage(player, killed.id) != DEAD) {
            tag(player, killed.id).putInt("S", DEAD);
            tag(player, killed.id).putBoolean("F", false);
        }
        var village = VillageAffiliation.of(dead.getVariant());
        if (village == null) return;
        for (Heroine h : ALL) {   // one of her own people
            if (h != killed && stage(player, h.id) >= MET && VillageAffiliation.of(h.variant) == village) add(player, h.id, -15);
        }
    }

    // ---------------------------------------------------------------- the panel

    /** What comes next with her (story.journal.bond.<this>): the journal and the marker say it alike. */
    static String bond(ServerPlayer player, String id) {
        int p = points(player, id), s = stage(player, id);
        CompoundTag t = tag(player, id);
        if (t.getBoolean("Crisis")) return t.contains("RepairDay") ? "repair" : "crisis";
        return p < 0 ? "cold" : questOffer(player, id) > 0 ? "ask" : s == DATING && p >= PROPOSAL ? "propose" : s < DATING && p >= GIRLFRIEND ? "confess" : s == MARRIED ? "married" : "know";
    }

    /** Side-story rows: "rom_<id>|state|points|stage|quest step|-|0 (unused)|heart (crisis/repair/taken/'')|x|z" for every heroine met. */
    static List<String> rows(ServerPlayer player) {
        List<String> out = new ArrayList<>();
        for (Heroine h : ALL) {
            int s = stage(player, h.id);
            if (s == NONE) continue;
            String state = s == DEAD || s == ESTRANGED ? "done" : tag(player, h.id).getBoolean("F") ? "active" : "open";
            CompoundTag t = tag(player, h.id);
            BlockPos at = s == DEAD || s == ESTRANGED ? null : whereabouts(player, h);
            String heart = t.getBoolean("Crisis") ? (t.contains("RepairDay") ? "repair" : "crisis") : t.getBoolean("Taken") && !partner(player).isEmpty() ? "taken" : t.getInt("D") > 0 ? "date" + t.getInt("D") : "";
            out.add("rom_" + h.id + "|" + state + "|" + points(player, h.id) + "|" + s + "|" + t.getInt("Q") + "|-|0"
                    + "|" + heart + "|" + (at == null ? "" : at.getX() + "|" + at.getZ()));
        }
        return out;
    }

    static boolean slain(net.minecraft.server.MinecraftServer server, NarutoNpcVariant variant) {
        return StoryManager.World.get(server).slain.contains(variant.key());
    }

    static UUID loyalTo(NarutoNpcEntity npc) {
        return npc.getPersistentData().hasUUID(LOYAL) ? npc.getPersistentData().getUUID(LOYAL) : null;
    }
}
