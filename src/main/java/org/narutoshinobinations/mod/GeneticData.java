package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;

/**
 * A player's genes for alchemy (PLAN_SIMYA_DNA.md): the genetic resistance fixed by the clan they were born into,
 * how much of it foreign DNA already fills (the load), and the alchemy recipes they have found out. Kept for good.
 */
public final class GeneticData {
    private static final String ROOT = "NsnGenetics", LOAD = "Load", KNOWN = "KnownRecipes";
    /** Without a clan yet: an ordinary body. */
    public static final int UNBORN_RESISTANCE = 100;

    private GeneticData() {
    }

    /** How much foreign DNA a body of this clan bears, after the anime: Senju and Uzumaki vitality, Namikaze frailty. */
    public static int resistanceOf(ShinobiClan clan) {
        if (clan == null) return UNBORN_RESISTANCE;
        return switch (clan) {
            case OUTSUSUKI -> 400;
            case SENJU -> 250;
            case UZUMAKI -> 200;
            case TURK -> 180;
            case RUSSIA -> 170;
            case PALESTINE -> 160;
            case ABURAME -> 150;   // their bodies already host the insects
            case CHINA -> 140;
            case GERMANY -> 130;
            case HYUGA -> 120;
            case DEIDARA, SPAIN, EGYPT, IRAN, MEXICO, GREECE, KOREA, IRAQ, FINLAND, GHANA -> 110;
            case UCHIHA, ENGLISH -> 100;
            case NARA, LEE -> 90;
            case YAMANAKA -> 80;
            case SEWISH_PARODY -> 70;
            case KURAMA -> 60;     // Yakumo's frail body
            case NAMIKAZE -> 50;
        };
    }

    // ---------------------------------------------------------------- transfers and how well they have settled (part 6)

    private static final String TRANSFERS = "Transfers", ADAPT = "Adapt", ADAPT_DAY = "AdaptDay", XP = "AlchemyXp";
    public static final int ADAPT_START = 50, ADAPT_PER_JUTSU = 1, ADAPT_PER_DAY = 5;
    /** A clan's jutsu costs this much more chakra until its DNA has settled (100%). */
    public static final double UNSETTLED_COST = 1.5D;
    /** The clan whose jutsu each player is casting right now (ClanJutsuManager.cast), for the chakra cost. */
    public static final java.util.Map<java.util.UUID, ShinobiClan> CASTING = new java.util.concurrent.ConcurrentHashMap<>();

    /** The clans this player got by injection, oldest first. */
    public static List<ShinobiClan> transfers(ServerPlayer player) {
        List<ShinobiClan> out = new ArrayList<>();
        for (Tag tag : data(player).getList(TRANSFERS, Tag.TAG_STRING)) {
            ShinobiClan clan = ShinobiClan.fromKey(tag.getAsString());
            if (clan != null) out.add(clan);
        }
        return out;
    }

    static void recordTransfer(ServerPlayer player, ShinobiClan clan) {
        CompoundTag data = data(player);
        ListTag list = data.getList(TRANSFERS, Tag.TAG_STRING);
        list.add(StringTag.valueOf(clan.key()));
        data.put(TRANSFERS, list);
        CompoundTag adapt = data.getCompound(ADAPT);
        adapt.putInt(clan.key(), ADAPT_START);
        data.put(ADAPT, adapt);
        if (!data.contains(ADAPT_DAY)) data.putLong(ADAPT_DAY, day(player));
    }

    private static long day(ServerPlayer player) {
        return player.server.overworld().getGameTime() / 24000L;
    }

    /** How settled a transferred clan is (50-100); 100 for any clan not got by injection. Days passed count first. */
    public static int adaptation(ServerPlayer player, ShinobiClan clan) {
        CompoundTag data = data(player);
        CompoundTag adapt = data.getCompound(ADAPT);
        if (clan == null || !adapt.contains(clan.key())) return 100;
        long today = day(player), last = data.getLong(ADAPT_DAY);
        if (today > last) {   // each day gone by settles every transfer a little
            for (String key : adapt.getAllKeys()) adapt.putInt(key, (int) Math.min(100, adapt.getInt(key) + (today - last) * ADAPT_PER_DAY));
            data.putLong(ADAPT_DAY, today);
            data.put(ADAPT, adapt);
        }
        return adapt.getInt(clan.key());
    }

    /** One of the clan's jutsu was used: it settles a little more. */
    static void practice(ServerPlayer player, ShinobiClan clan) {
        int now = adaptation(player, clan);
        if (now >= 100) return;
        CompoundTag adapt = data(player).getCompound(ADAPT);
        adapt.putInt(clan.key(), Math.min(100, now + ADAPT_PER_JUTSU));
        data(player).put(ADAPT, adapt);
    }

    /** The chakra cost factor for what this player is casting now: 1.5 while that clan's DNA has not settled. */
    public static double castMultiplier(ServerPlayer player) {
        ShinobiClan clan = CASTING.get(player.getUUID());
        double six = AlchemyLegends.sixPaths(player) ? 0.5D : 1.0D;   // Six Paths Essence (PLAN_SIMYA_FAZ4.md part 11)
        return (clan != null && adaptation(player, clan) < 100 ? UNSETTLED_COST : 1.0D) * six;
    }

    /** Blood Cleansing: the newest transfer is taken out, 75% of what it filled freed (25% stays as a scar). */
    static ShinobiClan cleanse(ServerPlayer player) {
        List<ShinobiClan> list = transfers(player);
        if (list.isEmpty()) return null;
        ShinobiClan clan = list.get(list.size() - 1);
        PlayerShinobiData.removeClan(player, clan);
        CompoundTag data = data(player);
        ListTag kept = new ListTag();
        for (int i = 0; i < list.size() - 1; i++) kept.add(StringTag.valueOf(list.get(i).key()));
        data.put(TRANSFERS, kept);
        CompoundTag adapt = data.getCompound(ADAPT);
        adapt.remove(clan.key());
        data.put(ADAPT, adapt);
        addLoad(player, -cost(player, clan) * 3 / 4);
        return clan;
    }

    /** What a clan's transfer fills in this world (the operators' load percent applied). */
    public static int cost(ServerPlayer player, ShinobiClan clan) {
        return transferCost(clan) * AlchemyRules.loadPercent(player.level()) / 100;
    }

    // ---------------------------------------------------------------- alchemist's mastery (part 8)

    /** True only the first time this player opens an Alchemy Table (a notebook is given then). */
    public static boolean firstTable(ServerPlayer player) {
        CompoundTag data = data(player);
        if (data.getBoolean("TableSeen")) return false;
        data.putBoolean("TableSeen", true);
        return true;
    }

    /** Alchemy Board orders this player has delivered (AlchemyOrders; the Legendary Alchemist wants thirty). */
    public static int ordersDone(ServerPlayer player) {
        return data(player).getInt("OrdersDone");
    }

    static void addOrderDone(ServerPlayer player) {
        data(player).putInt("OrdersDone", ordersDone(player) + 1);
    }

    public static int xp(ServerPlayer player) {
        return data(player).getInt(XP);
    }

    static void addXp(ServerPlayer player) {
        data(player).putInt(XP, xp(player) + 1);
    }

    static void addXp(ServerPlayer player, int amount) {
        data(player).putInt(XP, xp(player) + amount);
    }

    /** 0 apprentice, 1 journeyman (25 mixes), 2 master (100). */
    public static int rank(int xp) {
        return xp >= 100 ? 2 : xp >= 25 ? 1 : 0;
    }

    /**
     * The title a mentor gave (PLAN_CIRAKLIK_KIRALAMA_ANLASMA.md): 0 none (the table will not work), 1 apprentice,
     * 2 journeyman, 3 master. Kept as "title:N" among the known keys; an old alchemist without one keeps what the
     * mixes alone used to give.
     */
    public static int title(ServerPlayer player) {
        return title(known(player), xp(player));
    }

    public static int title(List<String> known, int xp) {
        int title = 0;
        for (String key : known) if (key.startsWith("title:")) title = Math.max(title, key.charAt(6) - '0');
        return title == 0 && xp > 0 ? rank(xp) + 1 : title;
    }

    public static void setTitle(ServerPlayer player, int title) {
        learn(player, "title:" + title);
    }

    /** What the table's perks go by: 0 apprentice (or none), 1 journeyman, 2 master. */
    public static int perkRank(ServerPlayer player) {
        return Math.max(0, title(player) - 1);
    }

    /** The purest essence each rank can make. */
    public static int purityCap(int rank) {
        return rank >= 3 ? 100 : rank == 2 ? 99 : rank == 1 ? 90 : 80;   // 3: the Legendary Alchemist
    }

    /** How much of a body's resistance a clan's DNA fills when injected (PLAN_SIMYA_DNA.md, part 4). */
    public static int transferCost(ShinobiClan clan) {
        return switch (clan) {
            case OUTSUSUKI -> 250;
            case SENJU, UCHIHA -> 120;
            case UZUMAKI, HYUGA, KURAMA, NAMIKAZE -> 110;
            default -> 100;
        };
    }

    /** The clan's own catalyst: what its essence wants beside the salt, found by trying (part 4). */
    public static net.minecraft.world.item.Item catalyst(ShinobiClan clan) {
        return switch (clan) {
            case OUTSUSUKI -> net.minecraft.world.item.Items.NETHER_STAR;
            case SENJU -> net.minecraft.world.item.Items.GOLDEN_APPLE;
            case UZUMAKI -> net.minecraft.world.item.Items.PAPER;
            case TURK -> net.minecraft.world.item.Items.BONE;
            case RUSSIA -> net.minecraft.world.item.Items.PACKED_ICE;
            case PALESTINE -> net.minecraft.world.item.Items.SANDSTONE;
            case ABURAME -> net.minecraft.world.item.Items.HONEYCOMB;
            case CHINA -> net.minecraft.world.item.Items.GOLD_INGOT;
            case GERMANY -> net.minecraft.world.item.Items.IRON_INGOT;
            case HYUGA -> net.minecraft.world.item.Items.PRISMARINE_CRYSTALS;
            case DEIDARA -> net.minecraft.world.item.Items.CLAY_BALL;
            case SPAIN -> net.minecraft.world.item.Items.RED_DYE;
            case EGYPT -> net.minecraft.world.item.Items.GOLD_NUGGET;
            case IRAN -> net.minecraft.world.item.Items.TURTLE_EGG;
            case MEXICO -> net.minecraft.world.item.Items.CACTUS;
            case GREECE -> net.minecraft.world.item.Items.FEATHER;
            case KOREA -> net.minecraft.world.item.Items.BAMBOO;
            case IRAQ -> net.minecraft.world.item.Items.BRICK;
            case FINLAND -> net.minecraft.world.item.Items.SPRUCE_SAPLING;
            case GHANA -> net.minecraft.world.item.Items.COBWEB;
            case UCHIHA -> net.minecraft.world.item.Items.BLAZE_POWDER;
            case ENGLISH -> net.minecraft.world.item.Items.ARROW;
            case NARA -> net.minecraft.world.item.Items.INK_SAC;
            case LEE -> net.minecraft.world.item.Items.RABBIT_FOOT;
            case YAMANAKA -> net.minecraft.world.item.Items.CORNFLOWER;
            case SEWISH_PARODY -> net.minecraft.world.item.Items.SLIME_BALL;
            case KURAMA -> net.minecraft.world.item.Items.GLOW_INK_SAC;
            case NAMIKAZE -> net.minecraft.world.item.Items.ENDER_PEARL;
        };
    }

    /** The colour of a clan's blood in its tube, essence and serum (part 10; tinted, no particles). */
    public static int color(ShinobiClan clan) {
        if (clan == null) return 0x9B1C2C;
        return switch (clan) {
            case UCHIHA -> 0x6E0A0A;
            case HYUGA -> 0xC9B6E4;
            case UZUMAKI -> 0xE0542A;
            case SENJU -> 0x4F7A28;
            case OUTSUSUKI -> 0xF2EEF7;
            case NAMIKAZE -> 0xF2D04B;
            case LEE -> 0x2E8B57;
            case KURAMA -> 0x7B3FA0;
            case NARA -> 0x3A3A3A;
            case ABURAME -> 0x5C6B2E;
            case YAMANAKA -> 0xE07AB8;
            case DEIDARA -> 0xD8C9A0;
            case TURK -> 0xC8102E;
            case CHINA -> 0xE8B10C;
            case ENGLISH -> 0x2B4C9B;
            case GERMANY -> 0x6B6B6B;
            case RUSSIA -> 0x7FB5E0;
            case SPAIN -> 0xAA151B;
            case EGYPT -> 0xD9A441;
            case IRAN -> 0x1E8E8A;
            case MEXICO -> 0x8E1B1B;
            case GREECE -> 0x1E5AB0;
            case KOREA -> 0xD02A36;
            case IRAQ -> 0x1E46A8;
            case FINLAND -> 0x1E4E9E;
            case GHANA -> 0xF0B62E;
            case PALESTINE -> 0x149954;
            case SEWISH_PARODY -> 0x7CC24A;
        };
    }

    /** The clan whose catalyst this is, or null. */
    public static ShinobiClan catalystOf(net.minecraft.world.item.ItemStack stack) {
        for (ShinobiClan clan : ShinobiClan.values()) if (stack.is(catalyst(clan))) return clan;
        return null;
    }

    /** A rejected clan's DNA shows its own way (part 4): Uchiha eyes bleed, Uzumaki chakra stops, Namikaze flickers... */
    public static void reject(ServerPlayer patient, ShinobiClan clan) {
        java.util.function.BiConsumer<net.minecraft.world.effect.MobEffect, Integer> give =
                (effect, ticks) -> patient.addEffect(new net.minecraft.world.effect.MobEffectInstance(effect, ticks, 1));
        give.accept(net.minecraft.world.effect.MobEffects.CONFUSION, 200);   // every rejection: the body heaves
        switch (clan) {
            case OUTSUSUKI -> { give.accept(net.minecraft.world.effect.MobEffects.BLINDNESS, 600); give.accept(net.minecraft.world.effect.MobEffects.WEAKNESS, 2400); }
            case SENJU -> give.accept(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 300);   // roots
            case UZUMAKI -> patient.getPersistentData().putLong("NsnChakraBlockedUntil", patient.level().getGameTime() + 600);
            case TURK -> give.accept(net.minecraft.world.effect.MobEffects.HUNGER, 600);
            case RUSSIA -> { give.accept(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 300); patient.setTicksFrozen(300); }
            case ABURAME -> give.accept(net.minecraft.world.effect.MobEffects.POISON, 200);
            case CHINA -> patient.setSecondsOnFire(5);
            case GERMANY -> give.accept(net.minecraft.world.effect.MobEffects.DIG_SLOWDOWN, 1200);
            case HYUGA, UCHIHA -> give.accept(net.minecraft.world.effect.MobEffects.BLINDNESS, 400);   // the eyes
            case DEIDARA -> {
                patient.level().explode(null, patient.getX(), patient.getY(), patient.getZ(), 1.0F, net.minecraft.world.level.Level.ExplosionInteraction.NONE);
                patient.hurt(patient.damageSources().magic(), 4.0F);
            }
            case LEE -> give.accept(net.minecraft.world.effect.MobEffects.WEAKNESS, 1200);
            case SEWISH_PARODY -> give.accept(net.minecraft.world.effect.MobEffects.JUMP, 600);
            case KURAMA -> give.accept(net.minecraft.world.effect.MobEffects.DARKNESS, 400);
            case NAMIKAZE -> {   // a stray Flying Thunder God flicker
                for (int i = 0; i < 16; i++) {
                    double x = patient.getX() + (patient.getRandom().nextDouble() - 0.5D) * 16.0D;
                    double z = patient.getZ() + (patient.getRandom().nextDouble() - 0.5D) * 16.0D;
                    if (patient.randomTeleport(x, patient.getY() + patient.getRandom().nextInt(8) - 4, z, true)) break;
                }
            }
            default -> give.accept(net.minecraft.world.effect.MobEffects.CONFUSION, 400);   // the rest: a long nausea
        }
    }

    /** Inborn: from the clan the player was born into (an injected clan never becomes that), not trainable. */
    public static int inborn(ServerPlayer player) {
        return resistanceOf(PlayerShinobiData.getClan(player));
    }

    /** All of it: the inborn part plus what was trained (skill screen, up to 200). */
    public static int resistance(ServerPlayer player) {
        return inborn(player) + PlayerSkillData.get(player, SkillType.GENETIC_RESISTANCE);
    }

    public static int load(ServerPlayer player) {
        return data(player).getInt(LOAD);
    }

    public static void addLoad(ServerPlayer player, int amount) {
        CompoundTag data = data(player);
        data.putInt(LOAD, Math.max(0, data.getInt(LOAD) + amount));
    }

    /** Everything kept with the genes (mutations live here too, AlchemyMutations), through death. */
    static CompoundTag root(ServerPlayer player) {
        return data(player);
    }

    public static boolean knows(ServerPlayer player, String recipe) {
        return known(player).contains(recipe);
    }

    public static List<String> known(ServerPlayer player) {
        List<String> out = new ArrayList<>();
        for (Tag tag : data(player).getList(KNOWN, Tag.TAG_STRING)) out.add(tag.getAsString());
        return out;
    }

    /** True when it was new. */
    public static boolean learn(ServerPlayer player, String recipe) {
        if (knows(player, recipe)) return false;
        CompoundTag data = data(player);
        ListTag list = data.getList(KNOWN, Tag.TAG_STRING);
        list.add(StringTag.valueOf(recipe));
        data.put(KNOWN, list);
        return true;
    }

    /** A Rinnegan from a serum is awakened by the Senju and Uchiha blood itself, so it asks for no Eternal Mangekyou. */
    public static boolean bloodRinnegan(ServerPlayer player) {
        return data(player).getBoolean("BloodRinnegan");
    }

    static void setBloodRinnegan(ServerPlayer player) {
        data(player).putBoolean("BloodRinnegan", true);
    }

    public static void copy(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        newPlayer.getPersistentData().put(ROOT, data(oldPlayer).copy());
    }

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(ROOT, Tag.TAG_COMPOUND)) persistent.put(ROOT, new CompoundTag());
        return persistent.getCompound(ROOT);
    }
}
