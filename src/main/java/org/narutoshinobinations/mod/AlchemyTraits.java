package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The Herb Way's essences (PLAN_SIMYA_FAZ4.md, parts 3 and 9): every ingredient holds hidden amounts of the five
 * natures, Yin, Yang and (blood tubes only) Blood. A player finds them by using the thing in a mix, or by putting it
 * alone in the cauldron (an analysis). Pills want sums of natures, not certain items. The natures beat each other as in
 * the anime (fire > wind > lightning > earth > water > fire): a beaten one in the same brew clouds it; Yin equal to
 * Yang clears it.
 */
public final class AlchemyTraits {
    private AlchemyTraits() {
    }

    public enum Nature {
        FIRE("fire", 0xE0452A), WIND("wind", 0x5FBF6A), LIGHTNING("lightning", 0xF2D43C), EARTH("earth", 0x9A6B3A),
        WATER("water", 0x3C7FD8), YIN("yin", 0x7A4FB0), YANG("yang", 0xF4EEDB), BLOOD("blood", 0xA0182A);

        public final String key;
        public final int color;

        Nature(String key, int color) {
            this.key = key;
            this.color = color;
        }

        public MutableComponent title() {
            return ModText.text("alchemy.nature." + key);
        }

        /** The one of the five this one beats (fire > wind > lightning > earth > water > fire); none for the rest. */
        public Nature beats() {
            return switch (this) {
                case FIRE -> WIND;
                case WIND -> LIGHTNING;
                case LIGHTNING -> EARTH;
                case EARTH -> WATER;
                case WATER -> FIRE;
                default -> null;
            };
        }

        /** The five, in the wheel's order (each beats the next one round). */
        public static final Nature[] FIVE = {FIRE, WIND, LIGHTNING, EARTH, WATER};
    }

    public static final int NATURES = Nature.values().length;
    private static final Map<Item, int[]> TABLE = new IdentityHashMap<>();

    private static void put(Item item, Object... pairs) {
        int[] traits = new int[NATURES];
        for (int i = 0; i < pairs.length; i += 2) traits[((Nature) pairs[i]).ordinal()] = (Integer) pairs[i + 1];
        TABLE.put(item, traits);
    }

    static {
        Nature F = Nature.FIRE, W = Nature.WATER, E = Nature.EARTH, Wi = Nature.WIND, L = Nature.LIGHTNING, Y = Nature.YIN, G = Nature.YANG;
        // fire
        put(Items.BLAZE_POWDER, F, 3);
        put(Items.GUNPOWDER, F, 2);
        put(Items.FIRE_CHARGE, F, 2, Wi, 1);
        put(Items.MAGMA_CREAM, F, 2, G, 1);
        put(Items.NETHER_WART, F, 1, Y, 1);
        put(Items.COAL, F, 1, E, 1);
        put(Items.POPPY, F, 1, G, 1);
        put(Items.SWEET_BERRIES, F, 1, G, 1);
        // water
        put(Items.KELP, W, 1);
        put(Items.ICE, W, 2);
        put(Items.PACKED_ICE, W, 3);
        put(Items.SNOWBALL, W, 1, Wi, 1);
        put(Items.INK_SAC, W, 1, Y, 1);
        put(Items.GLOW_INK_SAC, W, 1, L, 2);
        put(Items.HONEY_BOTTLE, W, 1, G, 1);
        put(Items.PRISMARINE_CRYSTALS, W, 2, L, 1);
        put(Items.PUFFERFISH, W, 1, Y, 2);
        put(Items.CORNFLOWER, W, 1, Y, 1);
        put(Items.GHAST_TEAR, W, 1, Y, 2);
        // earth
        put(Items.BONE_MEAL, E, 1);
        put(Items.CLAY_BALL, E, 2);
        put(Items.FLINT, E, 2);
        put(Items.WHEAT, E, 1, G, 1);
        put(Items.POTATO, E, 1, G, 1);
        put(Items.CARROT, E, 1, G, 1);
        put(Items.BEETROOT, E, 1, G, 1);
        put(Items.BREAD, E, 1, G, 2);
        put(Items.BROWN_MUSHROOM, E, 1, Y, 1);
        put(Items.MOSS_BLOCK, E, 1, W, 1);
        put(Items.HONEYCOMB, E, 1, G, 1);
        put(Items.ROTTEN_FLESH, E, 1, Y, 1);
        // wind
        put(Items.FEATHER, Wi, 1);
        put(Items.STRING, Wi, 1);
        put(Items.SUGAR, Wi, 1, G, 1);
        put(Items.RABBIT_FOOT, Wi, 2, G, 1);
        put(Items.PHANTOM_MEMBRANE, Wi, 2, Y, 1);
        put(Items.DANDELION, Wi, 1, G, 1);
        put(Items.ALLIUM, Wi, 1, Y, 1);
        put(Items.ENDER_PEARL, Wi, 1, Y, 2);
        // lightning
        put(Items.REDSTONE, L, 1);
        put(Items.COPPER_INGOT, L, 2);
        put(Items.QUARTZ, L, 1, E, 1);
        put(Items.GLOWSTONE_DUST, L, 1, G, 1);
        put(Items.AMETHYST_SHARD, L, 1, Y, 1);
        put(Items.LAPIS_LAZULI, L, 1, Y, 1);
        put(Items.GLISTERING_MELON_SLICE, L, 1, G, 2);
        // yin and yang
        put(Items.SPIDER_EYE, Y, 2);
        put(Items.FERMENTED_SPIDER_EYE, Y, 3);
        put(Items.APPLE, G, 1);
        put(Items.EGG, G, 1);
        put(Items.GOLDEN_CARROT, G, 2);
        put(Items.GOLDEN_APPLE, G, 3);
    }

    /** Blood tubes hold Blood and Yang; everything else what the table says (all zero if nothing). */
    public static int[] of(ItemStack stack) {
        if (stack.getItem() instanceof AlchemyItems.BloodSampleItem && AlchemyItems.BloodSampleItem.clanOf(stack) != null) {
            int[] traits = new int[NATURES];
            traits[Nature.BLOOD.ordinal()] = 1;
            traits[Nature.YANG.ordinal()] = 1;
            return traits;
        }
        if (stack.getItem() instanceof net.minecraft.world.item.BlockItem block && block.getBlock() instanceof AlchemyHerbs.HerbBlock herb) {
            int[] traits = herb.herb.traits();
            if (AlchemyLab.isDried(stack)) for (int i = 0; i < traits.length; i++) if (traits[i] > 0) traits[i]++;   // dried on a rack
            return traits;
        }
        int[] sage = sageTraits(stack);
        if (sage != null) return sage;
        int[] traits = TABLE.get(stack.getItem());
        return traits == null ? new int[NATURES] : traits.clone();
    }

    /** The Sage Realm's gifts (registered later than this table is built): toad oil, snake skin, slug pearl, mist flower. */
    private static int[] sageTraits(ItemStack stack) {
        int[] t = new int[NATURES];
        if (stack.is(SageRealm.TOAD_OIL.get())) {
            t[Nature.EARTH.ordinal()] = 1;
            t[Nature.YANG.ordinal()] = 1;
        } else if (stack.is(SageRealm.SNAKE_SKIN.get())) {
            t[Nature.EARTH.ordinal()] = 1;
            t[Nature.YIN.ordinal()] = 1;
        } else if (stack.is(SageRealm.SLUG_PEARL.get())) {
            t[Nature.WATER.ordinal()] = 1;
            t[Nature.YANG.ordinal()] = 1;
            t[Nature.BLOOD.ordinal()] = 1;
        } else if (stack.is(SageRealm.BLOCK_ITEM.get(SageRealm.Kind.MIST_FLOWER).get())) {
            t[Nature.WATER.ordinal()] = 1;
            t[Nature.YANG.ordinal()] = 1;
        } else {
            return null;
        }
        return t;
    }

    public static boolean has(ItemStack stack) {
        int[] traits = of(stack);
        for (int value : traits) if (value > 0) return true;
        return false;
    }

    public static int[] sum(List<ItemStack> stacks) {
        int[] out = new int[NATURES];
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) continue;
            int[] traits = of(stack);
            for (int i = 0; i < NATURES; i++) out[i] += traits[i];
        }
        return out;
    }

    /** Every item with essences (the encyclopedia's pages), blood tubes first. */
    public static List<ItemStack> catalogue() {
        List<ItemStack> out = new ArrayList<>();
        out.add(AlchemyItems.BloodSampleItem.of(ShinobiClan.UCHIHA, "?"));
        for (AlchemyHerbs.Herb herb : AlchemyHerbs.Herb.values()) out.add(new ItemStack(ModItems.HERBS.get(herb).get()));
        TABLE.keySet().stream().sorted(java.util.Comparator.comparing(item -> String.valueOf(ForgeRegistries.ITEMS.getKey(item))))
                .forEach(item -> out.add(new ItemStack(item)));
        return out;
    }

    /** The notebook key that says this item's essences are found out ("trait:minecraft:wheat"; blood: "trait:blood"). */
    public static String key(ItemStack stack) {
        if (stack.getItem() instanceof AlchemyItems.BloodSampleItem) return "trait:blood";
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return "trait:" + id;
    }

    /** "Ateş 2 · Yang 1" for a line of text. */
    public static MutableComponent describe(int[] traits) {
        MutableComponent out = Component.empty();
        boolean first = true;
        for (Nature nature : Nature.values()) {
            int value = traits[nature.ordinal()];
            if (value <= 0) continue;
            if (!first) out.append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY));
            int shown = nature == Nature.YANG ? 0xC09A30 : nature.color;   // cream would vanish on the notebook's paper
            out.append(nature.title().append(" " + value).withStyle(style -> style.withColor(shown)));
            first = false;
        }
        return out;
    }

    // ---------------------------------------------------------------- brewing: clouding and balance

    /** How many pairs of a nature and the one it beats are both in the brew (each clouds it). */
    public static int clashes(int[] sum) {
        int out = 0;
        for (Nature nature : Nature.FIVE) if (sum[nature.ordinal()] > 0 && sum[nature.beats().ordinal()] > 0) out++;
        return out;
    }

    /** Yin and Yang as much as each other (and some of each): the Six Paths' balance, a clear brew. */
    public static boolean balanced(int[] sum) {
        return sum[Nature.YIN.ordinal()] > 0 && sum[Nature.YIN.ordinal()] == sum[Nature.YANG.ordinal()];
    }

    // ---------------------------------------------------------------- what this client knows (tooltips, the wheel)

    /** The trait keys the local player has found out; client side only, sent by {@link Knowledge}. */
    public static final Set<String> CLIENT_KNOWN = new HashSet<>();
    /** The newest recipe found at this client's table, and the client tick it came (the discovery card). */
    public static String clientDiscovery = "";
    public static boolean clientFirstInWorld;
    public static long clientDiscoveryAt = -1000L;

    public static boolean clientKnows(ItemStack stack) {
        return CLIENT_KNOWN.contains(key(stack));
    }

    /** What the server tells a player's client about the essences they know, and a recipe they just found (or ""). */
    public record Knowledge(List<String> traits, String discovered, boolean firstInWorld) {
        public static void encode(Knowledge packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.traits.size());
            packet.traits.forEach(key -> buffer.writeUtf(key, 96));
            buffer.writeUtf(packet.discovered, 64);
            buffer.writeBoolean(packet.firstInWorld);
        }

        public static Knowledge decode(FriendlyByteBuf buffer) {
            int count = Math.min(buffer.readVarInt(), 512);
            List<String> traits = new ArrayList<>(count);
            for (int i = 0; i < count; i++) traits.add(buffer.readUtf(96));
            return new Knowledge(traits, buffer.readUtf(64), buffer.readBoolean());
        }

        public static void handle(Knowledge packet, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                CLIENT_KNOWN.clear();
                CLIENT_KNOWN.addAll(packet.traits);
                if (!packet.discovered.isEmpty()) {
                    clientDiscovery = packet.discovered;
                    clientFirstInWorld = packet.firstInWorld;
                    clientDiscoveryAt = ClientHandler.now();
                }
            });
            context.get().setPacketHandled(true);
        }
    }

    /** Kept apart so a dedicated server never loads client classes. */
    private static final class ClientHandler {
        static long now() {
            net.minecraft.client.multiplayer.ClientLevel level = net.minecraft.client.Minecraft.getInstance().level;
            return level == null ? 0L : level.getGameTime();
        }
    }

    public static void sync(ServerPlayer player, String discovered, boolean firstInWorld) {
        if (player instanceof net.minecraftforge.common.util.FakePlayer) return;   // GameTests: no connection
        List<String> traits = new ArrayList<>();
        for (String key : GeneticData.known(player)) if (key.startsWith("trait:") || key.startsWith("pill_")) traits.add(key);
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Knowledge(traits, discovered, firstInWorld));
    }

    // ---------------------------------------------------------------- who found each recipe first in this world

    /** Recipe key → "name|day" of the first player to make it in this world (the encyclopedia, "Sunucuda ilk"). */
    public static final class Firsts extends SavedData {
        private final CompoundTag firsts = new CompoundTag();

        public static Firsts get(ServerPlayer player) {
            return player.server.overworld().getDataStorage().computeIfAbsent(tag -> {
                Firsts data = new Firsts();
                data.firsts.merge(tag.getCompound("Firsts"));
                return data;
            }, Firsts::new, NarutoShinobiNationsMod.MOD_ID + "_alchemy_firsts");
        }

        /** True when nobody had made this recipe before (and now this player has). */
        public boolean claim(String recipe, ServerPlayer player) {
            if (firsts.contains(recipe)) return false;
            firsts.putString(recipe, player.getGameProfile().getName() + "|" + player.server.overworld().getDayTime() / 24000L);
            setDirty();
            return true;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.put("Firsts", firsts.copy());
            return tag;
        }
    }
}
