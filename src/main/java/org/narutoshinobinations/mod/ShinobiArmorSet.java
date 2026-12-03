package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * The armor sets of the shinobi world (models and textures: assets-source/armor). No recipes: a piece drops from the
 * character a player kills, or is asked of a shinobi of the player's own village for Ryo.
 */
public enum ShinobiArmorSet {
    LEAF_GENIN("leaf_genin", Tier.RANK, NinjaRank.GENIN, 96),
    LEAF_CHUNIN("leaf_chunin", Tier.RANK, NinjaRank.CHUNIN, 192),
    LEAF_JONIN("leaf_jonin", Tier.RANK, NinjaRank.JONIN, 384),
    SAND_GENIN("sand_genin", Tier.RANK, NinjaRank.GENIN, 96),
    SAND_CHUNIN("sand_chunin", Tier.RANK, NinjaRank.CHUNIN, 192),
    SAND_JONIN("sand_jonin", Tier.RANK, NinjaRank.JONIN, 384),
    MIST_GENIN("mist_genin", Tier.RANK, NinjaRank.GENIN, 96),
    MIST_CHUNIN("mist_chunin", Tier.RANK, NinjaRank.CHUNIN, 192),
    MIST_JONIN("mist_jonin", Tier.RANK, NinjaRank.JONIN, 384),
    CLOUD_GENIN("cloud_genin", Tier.RANK, NinjaRank.GENIN, 96),
    CLOUD_CHUNIN("cloud_chunin", Tier.RANK, NinjaRank.CHUNIN, 192),
    CLOUD_JONIN("cloud_jonin", Tier.RANK, NinjaRank.JONIN, 384),
    STONE_GENIN("stone_genin", Tier.RANK, NinjaRank.GENIN, 96),
    STONE_CHUNIN("stone_chunin", Tier.RANK, NinjaRank.CHUNIN, 192),
    STONE_JONIN("stone_jonin", Tier.RANK, NinjaRank.JONIN, 384),
    SOUND_GENIN("sound_genin", Tier.RANK, NinjaRank.GENIN, 96),
    SOUND_CHUNIN("sound_chunin", Tier.RANK, NinjaRank.CHUNIN, 192),
    SOUND_JONIN("sound_jonin", Tier.RANK, NinjaRank.JONIN, 384),
    ROGUE_GENIN("rogue_genin", Tier.RANK, NinjaRank.GENIN, 96),
    ROGUE_CHUNIN("rogue_chunin", Tier.RANK, NinjaRank.CHUNIN, 192),
    ROGUE_JONIN("rogue_jonin", Tier.RANK, NinjaRank.JONIN, 384),
    ANBU("anbu", Tier.CHARACTER, NinjaRank.ANBU, 640),
    AKATSUKI("akatsuki", Tier.CHARACTER, NinjaRank.JONIN, 768),
    KAKASHI("kakashi", Tier.CHARACTER, NinjaRank.JONIN, 896),
    ITACHI("itachi", Tier.CHARACTER, NinjaRank.JONIN, 960),
    KISAME("kisame", Tier.CHARACTER, NinjaRank.JONIN, 960),
    PAIN("pain", Tier.CHARACTER, NinjaRank.JONIN, 1024),
    OBITO("obito", Tier.CHARACTER, NinjaRank.JONIN, 1024),
    SASUKE("sasuke", Tier.CHARACTER, NinjaRank.JONIN, 960),
    NARUTO("naruto", Tier.CHARACTER, NinjaRank.JONIN, 960),
    GAARA("gaara", Tier.CHARACTER, NinjaRank.JONIN, 960),
    ZABUZA("zabuza", Tier.CHARACTER, NinjaRank.JONIN, 896),
    JIRAIYA("jiraiya", Tier.CHARACTER, NinjaRank.JONIN, 960),
    OROCHIMARU("orochimaru", Tier.CHARACTER, NinjaRank.JONIN, 960),
    HOKAGE("hokage", Tier.LEGENDARY, NinjaRank.KAGE, 2048),
    KAZEKAGE("kazekage", Tier.LEGENDARY, NinjaRank.KAGE, 2048),
    MIZUKAGE("mizukage", Tier.LEGENDARY, NinjaRank.KAGE, 2048),
    RAIKAGE("raikage", Tier.LEGENDARY, NinjaRank.KAGE, 2048),
    TSUCHIKAGE("tsuchikage", Tier.LEGENDARY, NinjaRank.KAGE, 2048),
    MADARA("madara", Tier.LEGENDARY, NinjaRank.KAGE, 2560),
    HASHIRAMA("hashirama", Tier.LEGENDARY, NinjaRank.KAGE, 2560),
    SAMURAI("samurai", Tier.LEGENDARY, NinjaRank.JONIN, 2048);

    /**
     * Strength of a set: at least twice netherite. Durability is netherite's (37) times 2 / 3 / 5; armor, toughness
     * and knockback resistance are above netherite's up to the game's caps (30 armor, 20 toughness); and, since those
     * caps stop there, every piece also cuts the damage that reaches its wearer (a full set: 50% / 55% / 60%), so the
     * same blow hurts at most half as much as in netherite.
     */
    public enum Tier implements ArmorMaterial {
        RANK("rank", 74, new int[] {4, 9, 7, 4}, 4.0F, 0.2F, 0.50F),
        CHARACTER("character", 111, new int[] {5, 10, 8, 5}, 5.0F, 0.2F, 0.55F),
        LEGENDARY("legendary", 185, new int[] {5, 11, 9, 5}, 5.0F, 0.25F, 0.60F);

        private static final int[] BASE = {11, 16, 15, 13}; // helmet, chestplate, leggings, boots
        private final String key;
        private final int durability;
        private final int[] defense; // helmet, chestplate, leggings, boots
        private final float toughness;
        private final float knockback;
        private final float cut;

        Tier(String key, int durability, int[] defense, float toughness, float knockback, float cut) {
            this.cut = cut;
            this.key = key;
            this.durability = durability;
            this.defense = defense;
            this.toughness = toughness;
            this.knockback = knockback;
        }

        public String key() { return key; }
        /** Share of incoming damage a full set of this tier stops before armor is counted. */
        public float cut() { return cut; }
        @Override public int getDurabilityForType(ArmorItem.Type type) { return BASE[type.ordinal()] * durability; }
        @Override public int getDefenseForType(ArmorItem.Type type) { return defense[type.ordinal()]; }
        @Override public int getEnchantmentValue() { return 15; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(ModItems.RYO.get()); }
        @Override public String getName() { return NarutoShinobiNationsMod.MOD_ID + ":shinobi_" + key; }
        @Override public float getToughness() { return toughness; }
        @Override public float getKnockbackResistance() { return knockback; }
    }

    public static final ArmorItem.Type[] TYPES = {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
    private static final Map<String, ShinobiArmorSet> BY_VARIANT = new HashMap<>();
    private static final Map<ShinobiArmorSet, List<MobEffect>> BONUS = new EnumMap<>(ShinobiArmorSet.class);

    static {
        link(KAKASHI, "KAKASHI"); link(ITACHI, "ITACHI"); link(SASUKE, "SASUKE"); link(NARUTO, "NARUTO"); link(GAARA, "GAARA");
        link(KISAME, "KISAME"); link(ZABUZA, "ZABUZA"); link(JIRAIYA, "JIRAIYA"); link(OROCHIMARU, "OROCHIMARU"); link(PAIN, "PAIN");
        link(OBITO, "OBITO"); link(MADARA, "MADARA"); link(HASHIRAMA, "HASHIRAMA"); link(SAMURAI, "MIFUNE", "OKISUKE", "URAKAKU");
        link(HOKAGE, "HIRUZEN", "TSUNADE", "MINATO", "TOBIRAMA"); link(KAZEKAGE, "RASA"); link(MIZUKAGE, "MEI", "YAGURA_KARATACHI");
        link(RAIKAGE, "RAIKAGE"); link(TSUCHIKAGE, "ONOKI", "MU"); link(ANBU, "ANBU", "SHISUI", "SAI", "YUGAO_UZUKI");
        bonus(KAKASHI, MobEffects.MOVEMENT_SPEED); bonus(SASUKE, MobEffects.MOVEMENT_SPEED); bonus(NARUTO, MobEffects.REGENERATION);
        bonus(ITACHI, MobEffects.FIRE_RESISTANCE); bonus(KISAME, MobEffects.WATER_BREATHING, MobEffects.DOLPHINS_GRACE);
        bonus(ZABUZA, MobEffects.DAMAGE_BOOST); bonus(JIRAIYA, MobEffects.REGENERATION);
        bonus(OROCHIMARU, MobEffects.REGENERATION); bonus(PAIN, MobEffects.SLOW_FALLING); bonus(OBITO, MobEffects.NIGHT_VISION);
        bonus(ANBU, MobEffects.NIGHT_VISION); bonus(AKATSUKI, MobEffects.MOVEMENT_SPEED);
        bonus(HOKAGE, MobEffects.REGENERATION); bonus(KAZEKAGE, MobEffects.REGENERATION);
        bonus(MIZUKAGE, MobEffects.REGENERATION, MobEffects.WATER_BREATHING);
        bonus(RAIKAGE, MobEffects.REGENERATION, MobEffects.MOVEMENT_SPEED); bonus(TSUCHIKAGE, MobEffects.REGENERATION);
        bonus(MADARA, MobEffects.DAMAGE_BOOST, MobEffects.FIRE_RESISTANCE); bonus(HASHIRAMA, MobEffects.REGENERATION, MobEffects.DAMAGE_BOOST);
        bonus(SAMURAI, MobEffects.DAMAGE_BOOST);
    }

    private final String key;
    private final Tier tier;
    private final NinjaRank rank;
    private final int price;

    ShinobiArmorSet(String key, Tier tier, NinjaRank rank, int price) {
        this.key = key;
        this.tier = tier;
        this.rank = rank;
        this.price = price;
    }

    private static void link(ShinobiArmorSet set, String... variants) {
        for (String variant : variants) BY_VARIANT.put(variant, set);
    }

    private static void bonus(ShinobiArmorSet set, MobEffect... effects) {
        BONUS.put(set, List.of(effects));
    }

    public String key() { return key; }
    public Tier tier() { return tier; }
    /** The rank a player needs to ask a village shinobi for a piece. */
    public NinjaRank rank() { return rank; }
    /** Ryo for one piece asked of a village shinobi. */
    public int piecePrice() { return price / 4; }
    public List<MobEffect> bonusEffects() { return BONUS.getOrDefault(this, List.of()); }

    public Item item(ArmorItem.Type type) {
        return ModItems.ARMOR.get(this).get(type).get();
    }

    public static String pieceName(ArmorItem.Type type) {
        return switch (type) { case HELMET -> "helmet"; case CHESTPLATE -> "chest"; case LEGGINGS -> "legs"; case BOOTS -> "boots"; };
    }

    /** The set a shinobi wears: its own if it is a known character, else its village's for its rank. */
    public static ShinobiArmorSet forNpc(NarutoNpcVariant variant) {
        ShinobiArmorSet own = BY_VARIANT.get(variant.name());
        if (own != null) return own;
        String village = switch (variant.faction()) {
            case LEAF -> "LEAF"; case SAND -> "SAND"; case MIST, SEVEN_SWORDSMEN -> "MIST"; case CLOUD -> "CLOUD"; case STONE -> "STONE";
            case SOUND -> "SOUND"; case ROGUE -> "ROGUE"; case AKATSUKI -> "AKATSUKI"; case BROKER -> "";
        };
        if (village.isEmpty()) return null;
        if (village.equals("AKATSUKI")) return AKATSUKI;
        String rank = variant.rank().ordinal() <= NinjaRank.GENIN.ordinal() ? "GENIN" : variant.rank() == NinjaRank.CHUNIN ? "CHUNIN" : "JONIN";
        return valueOf(village + "_" + rank);
    }

    /** The piece of this set the player lacks: one they neither hold nor wear first, else any. */
    ArmorItem.Type pieceFor(Player player) {
        List<ArmorItem.Type> types = new ArrayList<>(List.of(TYPES));
        Collections.shuffle(types, new java.util.Random(player.getRandom().nextLong()));
        for (ArmorItem.Type type : types) {
            Item item = item(type);
            boolean has = player.getItemBySlot(type.getSlot()).is(item) || player.getInventory().contains(new ItemStack(item));
            if (!has) return type;
        }
        return types.get(0);
    }

    /** One piece from a shinobi a player killed with their own hands; never from the player's own village or clones. */
    static void dropOnDeath(NarutoNpcEntity npc, DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer player) || npc.isShadowClone() || npc.isWorker()) return;
        ShinobiArmorSet set = forNpc(npc.getVariant());
        if (set == null) return;
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        if (village != null && village == VillageAffiliation.of(npc.getVariant()) || npc.isOwnedBy(player)) return;
        double chance = (npc.getVariant().unique() ? 1.0D : 0.25D) * ShinobiWorldSettingsData.get(player.serverLevel()).armorDropPercent() / 100.0D;
        if (npc.getRandom().nextDouble() >= chance) return;
        npc.spawnAtLocation(new ItemStack(set.item(set.pieceFor(player))));
    }

    /** A piece asked of a shinobi of the player's own village: its rank, Ryo, one a game day from each shinobi. */
    static void request(ServerPlayer player, NarutoNpcEntity npc) {
        ShinobiArmorSet set = npc.isWorker() || npc.isShadowClone() ? null : forNpc(npc.getVariant());
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        long day = player.level().getDayTime() / 24000L;
        String reply;
        if (!ShinobiWorldSettingsData.get(player.serverLevel()).villageArmor() || set == null) reply = "none";
        else if (village == null || village != VillageAffiliation.of(npc.getVariant())) reply = "not_village";
        else if (PlayerNinjaProgressData.rank(player).ordinal() < set.rank.ordinal()) reply = "rank";
        else if (npc.armorDay() == day) reply = "tomorrow";
        else if (!NarutoNpcEntity.payRyo(player, set.piecePrice())) reply = "ryo";
        else {
            ItemStack stack = new ItemStack(set.item(set.pieceFor(player)));
            npc.setArmorDay(day);
            player.sendSystemMessage(ModText.text("message.armor.request.ok", stack.getHoverName(), set.piecePrice()));
            player.getInventory().placeItemBackInInventory(stack);
            return;
        }
        player.sendSystemMessage(switch (reply) {
            case "rank" -> ModText.text("message.armor.request.rank", ModText.text("rank." + set.rank.key()));
            case "ryo" -> ModText.text("message.armor.request.ryo", set.piecePrice());
            default -> ModText.text("message.armor.request." + reply);
        });
    }

    /** Sets with a gift of their own, told in the tooltip (tooltip.armor.special.[key]). */
    public boolean special() {
        return this == KAKASHI || this == KISAME || this == GAARA || this == MADARA;
    }

    /** Kakashi's set: Chakra comes back a quarter faster. Kisame's: half again as fast in water. */
    public static double chakraRegenMultiplier(Player player) {
        ShinobiArmorSet set = wornSet(player);
        return set == KAKASHI ? 1.25D : set == KISAME && player.isInWaterOrRain() ? 1.5D : 1.0D;
    }

    /** Madara's set: Susanoo costs a quarter less Chakra. */
    public static int susanooCost(Player player, int cost) {
        return wornSet(player) == MADARA ? Math.max(1, cost * 3 / 4) : cost;
    }

    /**
     * Gaara's set: a blow that would leave its wearer under a third of their health is stopped by the sand, once
     * every two minutes. True if the blow was stopped.
     */
    public static boolean sandShield(ServerPlayer player, float damage) {
        if (wornSet(player) != GAARA || player.getHealth() - damage > player.getMaxHealth() * 0.3F) return false;
        long now = player.level().getGameTime();
        net.minecraft.nbt.CompoundTag data = player.getPersistentData();
        if (data.contains("NsnSandShield") && now - data.getLong("NsnSandShield") < 2400L) return false;
        data.putLong("NsnSandShield", now);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1, true, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 2, true, false, true));
        player.serverLevel().sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.FALLING_DUST,
                net.minecraft.world.level.block.Blocks.SAND.defaultBlockState()), player.getX(), player.getY() + 1.0D, player.getZ(), 60, 0.7D, 0.9D, 0.7D, 0.0D);
        player.level().playSound(null, player.blockPosition(), SoundEvents.SAND_BREAK, net.minecraft.sounds.SoundSource.PLAYERS, 1.2F, 0.7F);
        player.displayClientMessage(ModText.text("message.armor.sand_shield"), true);
        return true;
    }

    private static final float[] PIECE_SHARE = {0.15F, 0.40F, 0.30F, 0.15F}; // helmet, chestplate, leggings, boots

    /** What is left of a blow after the shinobi armor worn (each whole piece stops its share of its tier's cut). */
    public static float damageFactor(net.minecraft.world.entity.LivingEntity wearer) {
        float cut = 0.0F;
        for (ArmorItem.Type type : TYPES) {
            ItemStack stack = wearer.getItemBySlot(type.getSlot());
            if (stack.getItem() instanceof ShinobiArmorItem armor && !ShinobiArmorItem.torn(stack)) {
                cut += armor.set().tier().cut() * PIECE_SHARE[type.ordinal()];
            }
        }
        return 1.0F - cut;
    }

    /** The whole set worn (none of it torn)? */
    public static ShinobiArmorSet wornSet(Player player) {
        ShinobiArmorSet set = null;
        for (ArmorItem.Type type : TYPES) {
            ItemStack stack = player.getItemBySlot(type.getSlot());
            if (!(stack.getItem() instanceof ShinobiArmorItem armor) || ShinobiArmorItem.torn(stack)) return null;
            if (set != null && set != armor.set()) return null;
            set = armor.set();
        }
        return set;
    }

    /** Every two seconds from the chestplate: the full set's protection and its character's gift. */
    static void applySetBonus(Player player, ShinobiArmorSet set) {
        int resistance = set.tier == Tier.LEGENDARY ? 1 : set.tier == Tier.CHARACTER ? 0 : -1;
        if (resistance >= 0) player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, resistance, true, false, true));
        for (MobEffect effect : set.bonusEffects()) {
            if (effect == MobEffects.ABSORPTION && player.hasEffect(effect)) continue;
            int duration = effect == MobEffects.NIGHT_VISION ? 320 : effect == MobEffects.ABSORPTION ? 1200 : 100;
            player.addEffect(new MobEffectInstance(effect, duration, effect == MobEffects.ABSORPTION ? 1 : 0, true, false, true));
        }
    }
}
