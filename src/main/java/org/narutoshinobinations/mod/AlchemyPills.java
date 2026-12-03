package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.AlchemyTraits.Nature;

/**
 * The Herb Way's pills, salves and poisons (PLAN_SIMYA_FAZ4.md, parts 5 and 6): what they want from the brew, how pure
 * the brew comes out, the quality tiers, what each does, and the pill load that keeps anyone from living on them.
 * Every effect is given without particles (user rule): only the icon shows.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class AlchemyPills {
    private AlchemyPills() {
    }

    /** What a pill does is in {@link #apply}; here what it wants, who may make it (mentor title), its load and colour. */
    public enum Kind {
        SOLDIER("soldier_pill", 1, 15, 0xC9A15A, true, req(Nature.YANG, 3, Nature.EARTH, 2), List.of()),
        BLOOD("blood_pill", 1, 20, 0xA0182A, true, req(Nature.BLOOD, 1, Nature.YANG, 3), List.of()),
        CHAKRA("chakra_pill", 1, 20, 0x4FA3E8, true, req(Nature.YIN, 2, Nature.LIGHTNING, 2), List.of(Nature.WATER)),
        COLD_BLOOD("cold_blood", 1, 10, 0x8FD3F0, true, req(Nature.WATER, 3, Nature.YIN, 1), List.of(Nature.FIRE)),
        HEALING_SALVE("healing_salve", 1, 10, 0x6FBF73, false, req(Nature.WATER, 2, Nature.YANG, 2), List.of()),
        ANTIDOTE("antidote", 2, 5, 0xE8E0B0, true, req(Nature.WATER, 2, Nature.YIN, 1, Nature.YANG, 1), List.of(Nature.FIRE)),
        WEAPON_POISON("weapon_poison", 2, 0, 0x6A2C8A, false, req(Nature.YIN, 3, Nature.WIND, 1), List.of()),
        NIGHT_EYE("night_eye", 2, 10, 0xE8D25A, true, req(Nature.LIGHTNING, 2, Nature.WATER, 1, Nature.YIN, 1), List.of()),
        WIND_STEP("wind_step", 2, 15, 0x7FD68A, true, req(Nature.WIND, 3, Nature.YANG, 1), List.of()),
        THREE_COLOR("three_color_pill", 3, 35, 0xD84A3A, true, req(Nature.YANG, 4, Nature.FIRE, 2, Nature.EARTH, 1), List.of()),
        SMOKE_BOMB("smoke_bomb", 2, 0, 0x9AA0A6, false, req(Nature.WIND, 2, Nature.EARTH, 1), List.of(Nature.YANG)),
        SUPPRESSOR("suppressor_dust", 3, 0, 0xB8A060, false, req(Nature.EARTH, 2, Nature.YIN, 2), List.of()),
        /** The three lands' essences together (PLAN_SENJUTSU.md 9e): a third of the sage bar. */
        NATURE_PILL("nature_pill", 2, 20, 0x9AD04A, true, req(Nature.EARTH, 2, Nature.YIN, 1, Nature.WATER, 1, Nature.BLOOD, 1), List.of());

        public final String key;
        public final int minTitle, load, color;
        /** Eaten (food, the eating animation); otherwise used on oneself, someone else or a weapon. */
        public final boolean eaten;
        public final int[] wants;
        public final List<Nature> forbids;

        Kind(String key, int minTitle, int load, int color, boolean eaten, int[] wants, List<Nature> forbids) {
            this.key = key;
            this.minTitle = minTitle;
            this.load = load;
            this.color = color;
            this.eaten = eaten;
            this.wants = wants;
            this.forbids = forbids;
        }

        public String recipeKey() {
            return "pill_" + key;
        }

        /** Thrown, not taken: it bursts where it lands (AlchemyThrown). */
        public boolean thrown() {
            return this == SMOKE_BOMB || this == SUPPRESSOR;
        }

        public ItemStack stack(int purity) {
            ItemStack stack = new ItemStack(ModItems.PILLS.get(this).get());
            stack.getOrCreateTag().putInt("Purity", purity);
            return stack;
        }

        /** How far a brew is from this pill: points still missing plus forbidden natures in it (0: it takes). */
        public int deficit(int[] sum) {
            int out = 0;
            for (int i = 0; i < wants.length; i++) out += Math.max(0, wants[i] - sum[i]);
            for (Nature nature : forbids) out += sum[nature.ordinal()];
            return out;
        }

        int wanted() {
            int out = 0;
            for (int value : wants) out += value;
            return out;
        }

        public static Kind byKey(String key) {
            for (Kind kind : values()) if (kind.key.equals(key) || kind.recipeKey().equals(key)) return kind;
            return null;
        }
    }

    private static int[] req(Object... pairs) {
        int[] out = new int[AlchemyTraits.NATURES];
        for (int i = 0; i < pairs.length; i += 2) out[((Nature) pairs[i]).ordinal()] = (Integer) pairs[i + 1];
        return out;
    }

    // ---------------------------------------------------------------- brewing

    public static final int BASE_PURITY = 60, BALANCE_BONUS = 15, CLASH_PENALTY = 15, STRAY_PENALTY = 3;

    /** The pill this brew makes (the one that wants the most of it when several take), or null. Two things at least. */
    public static Kind brew(int[] sum, int things) {
        if (things < 2) return null;
        Kind best = null;
        for (Kind kind : Kind.values()) {
            if (kind.deficit(sum) == 0 && (best == null || kind.wanted() > best.wanted())) best = kind;
        }
        return best;
    }

    /**
     * How pure the brew comes out: 60, +15 for Yin as much as Yang, -15 for each nature with the one it beats, -3 for
     * each point of a nature the pill does not want. Between 5 and 99 (the table caps it again by the mentor title).
     */
    public static int purity(Kind kind, int[] sum) {
        int purity = BASE_PURITY;
        if (AlchemyTraits.balanced(sum)) purity += BALANCE_BONUS;
        purity -= AlchemyTraits.clashes(sum) * CLASH_PENALTY;
        for (int i = 0; i < sum.length; i++) if (kind.wants[i] == 0) purity -= sum[i] * STRAY_PENALTY;
        return Math.max(5, Math.min(99, purity));
    }

    // ---------------------------------------------------------------- quality tiers

    /** 0 crude (<50), 1 clean (50-74), 2 fine (75-94), 3 flawless (95+). */
    public static int tier(int purity) {
        return purity >= 95 ? 3 : purity >= 75 ? 2 : purity >= 50 ? 1 : 0;
    }

    /** How long and how strongly a pill of that tier works, against a clean one. */
    public static float strength(int purity) {
        return switch (tier(purity)) {
            case 0 -> 0.6F;
            case 2 -> 1.3F;
            case 3 -> 1.6F;
            default -> 1.0F;
        };
    }

    private static final ChatFormatting[] TIER_COLOR = {ChatFormatting.GRAY, ChatFormatting.GREEN, ChatFormatting.AQUA, ChatFormatting.GOLD};
    private static final String[] TIER_KEY = {"crude", "clean", "fine", "flawless"};

    // ---------------------------------------------------------------- the item

    public static class PillItem extends Item {
        public final Kind kind;

        public PillItem(Kind kind, Properties properties) {
            super(kind.eaten ? properties.food(new FoodProperties.Builder().nutrition(kind == Kind.SOLDIER ? 8 : 1)
                    .saturationMod(kind == Kind.SOLDIER ? 0.8F : 0.1F).alwaysEat().fast().build()) : properties);
            this.kind = kind;
        }

        @Override
        public Component getName(ItemStack stack) {
            return super.getName(stack).copy().withStyle(TIER_COLOR[tier(AlchemyItems.purity(stack))]);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return tier(AlchemyItems.purity(stack)) == 3;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return kind == Kind.COLD_BLOOD || kind == Kind.ANTIDOTE || kind == Kind.NIGHT_EYE ? UseAnim.DRINK : super.getUseAnimation(stack);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
            int purity = AlchemyItems.purity(stack);
            tooltip.add(ModText.text("alchemy.tier." + TIER_KEY[tier(purity)]).withStyle(TIER_COLOR[tier(purity)])
                    .append(Component.literal(" · " + purity + "%").withStyle(ChatFormatting.DARK_GRAY)));
            tooltip.add(ModText.text("alchemy.pill_effect." + kind.key).withStyle(ChatFormatting.GRAY));
            if (kind.load > 0) tooltip.add(ModText.text("tooltip.alchemy.pill_load", tier(purity) == 3 ? kind.load / 2 : kind.load)
                    .withStyle(ChatFormatting.DARK_GRAY));
            if (stack.hasTag() && stack.getTag().contains("Maker")) {
                tooltip.add(ModText.text("tooltip.alchemy.maker", stack.getTag().getString("Maker")).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
            }
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
            int purity = AlchemyItems.purity(stack);
            if (!level.isClientSide && eater instanceof ServerPlayer player) {
                if (swallow(player, kind, purity)) apply(player, player, kind, purity);
            } else if (level.isClientSide && eater instanceof Player) {
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                        () -> () -> org.narutoshinobinations.mod.client.PillFlash.flash(kind.color));
            }
            return super.finishUsingItem(stack, level, eater);
        }

        /** Salves on oneself, poison on the weapon in the other hand. */
        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (kind.eaten) return super.use(level, player, hand);
            ItemStack stack = player.getItemInHand(hand);
            if (kind.thrown()) {
                if (!level.isClientSide) {
                    AlchemyThrown.ThrownPillEntity thrown = new AlchemyThrown.ThrownPillEntity(level, player);
                    thrown.setItem(stack.copyWithCount(1));
                    thrown.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.2F, 1.0F);
                    level.addFreshEntity(thrown);
                    level.playSound(null, player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.6F, 0.6F);
                    if (!player.getAbilities().instabuild) stack.shrink(1);
                }
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
            if (kind == Kind.WEAPON_POISON) {
                ItemStack weapon = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
                if (weapon.isEmpty() || weapon.getItem() instanceof PillItem) {
                    if (!level.isClientSide) player.displayClientMessage(ModText.text("message.alchemy.poison_needs_weapon"), true);
                    return InteractionResultHolder.fail(stack);
                }
                if (!level.isClientSide) {
                    int purity = AlchemyItems.purity(stack);
                    weapon.getOrCreateTag().putInt(POISON_TAG, Math.round(6 * strength(purity)));
                    player.displayClientMessage(ModText.text("message.alchemy.poison_coated", weapon.getHoverName()), true);
                    level.playSound(null, player.blockPosition(), SoundEvents.HONEY_DRINK, SoundSource.PLAYERS, 0.8F, 0.7F);
                    if (!player.getAbilities().instabuild) stack.shrink(1);
                }
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
            // a salve on oneself
            if (!level.isClientSide && player instanceof ServerPlayer server) {
                int purity = AlchemyItems.purity(stack);
                if (swallow(server, kind, purity)) apply(server, server, kind, purity);
                if (!player.getAbilities().instabuild) stack.shrink(1);
            } else if (level.isClientSide) {
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                        () -> () -> org.narutoshinobinations.mod.client.PillFlash.flash(kind.color));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        /** A salve on someone else: a medic's hand (PLAN_SIMYA_FAZ4.md part 6, team play). */
        @Override
        public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
            if (kind != Kind.HEALING_SALVE) return InteractionResult.PASS;
            if (!player.level().isClientSide && player instanceof ServerPlayer doctor) {
                apply(doctor, target, kind, AlchemyItems.purity(stack));
                if (target instanceof ServerPlayer patient) patient.displayClientMessage(ModText.text("message.alchemy.salved_by", doctor.getDisplayName()), true);
                doctor.displayClientMessage(ModText.text("message.alchemy.salved", target.getDisplayName()), true);
                if (!player.getAbilities().instabuild) stack.shrink(1);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
    }

    // ---------------------------------------------------------------- the Mystery Bottle (part 2)

    /** A pill in an unmarked bottle: what it is is drawn the first time anyone drinks or identifies it. */
    public static class MysteryBottleItem extends Item {
        private static final List<Kind> CAN_BE = List.of(Kind.SOLDIER, Kind.BLOOD, Kind.CHAKRA, Kind.COLD_BLOOD, Kind.ANTIDOTE,
                Kind.NIGHT_EYE, Kind.WIND_STEP, Kind.THREE_COLOR);
        public static final int PURITY = 40;

        public MysteryBottleItem(Properties properties) {
            super(properties.food(new FoodProperties.Builder().nutrition(0).saturationMod(0).alwaysEat().build()));
        }

        public static Kind hidden(ItemStack stack, net.minecraft.util.RandomSource random) {
            Kind kind = Kind.byKey(stack.getOrCreateTag().getString("Hidden"));
            if (kind == null) {
                kind = CAN_BE.get(random.nextInt(CAN_BE.size()));
                stack.getTag().putString("Hidden", kind.key);
            }
            return kind;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return UseAnim.DRINK;
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(ModText.text("tooltip.alchemy.mystery_bottle").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        }

        /** Drunk unknown: the pill works, weakly, and three times in ten it disagrees with you. */
        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
            if (!level.isClientSide && eater instanceof ServerPlayer player) {
                Kind kind = hidden(stack, player.getRandom());
                if (swallow(player, kind, PURITY)) apply(player, player, kind, PURITY);
                MutableComponent said = ModText.text("message.alchemy.mystery_was", ModText.text("alchemy.recipe." + kind.recipeKey()));
                if (player.getRandom().nextFloat() < 0.3F) {
                    MobEffect bad = List.of(MobEffects.POISON, MobEffects.CONFUSION, MobEffects.WEAKNESS).get(player.getRandom().nextInt(3));
                    player.addEffect(effect(bad, 200, 0));
                    said = ModText.text("message.alchemy.mystery_bad", ModText.text("alchemy.recipe." + kind.recipeKey()));
                }
                player.displayClientMessage(said.withStyle(ChatFormatting.LIGHT_PURPLE), true);
                if (player.getRandom().nextFloat() < AlchemyMutations.BOTTLE_CHANCE) AlchemyMutations.mutate(player);
            } else if (level.isClientSide && eater instanceof Player) {
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                        () -> () -> org.narutoshinobinations.mod.client.PillFlash.flash(0x9A5FD0));
            }
            return super.finishUsingItem(stack, level, eater);
        }
    }

    // ---------------------------------------------------------------- enemy shinobi carry pills too (part 2)

    private static final String ATE_CHECKED = "NsnPillChecked", ATE_PILL = "NsnAtePill";
    public static final float ENEMY_PILL_CHANCE = 0.35F, MYSTERY_DROP_CHANCE = 0.05F;

    /** A hostile shinobi brought under a third of their health may chew a pill: they mend fast for a few seconds. */
    @SubscribeEvent
    public static void onNpcHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof NarutoNpcEntity npc) || npc.level().isClientSide || !npc.getVariant().hostile() || npc.isShadowClone()) return;
        CompoundTag data = npc.getPersistentData();
        float left = npc.getHealth() - event.getAmount();
        if (data.getBoolean(ATE_CHECKED) || left <= 0 || left > npc.getMaxHealth() * 0.3F) return;
        data.putBoolean(ATE_CHECKED, true);
        if (npc.getRandom().nextFloat() >= ENEMY_PILL_CHANCE) return;
        data.putBoolean(ATE_PILL, true);
        npc.addEffect(effect(MobEffects.REGENERATION, 100, 2));
        npc.addEffect(effect(MobEffects.DAMAGE_RESISTANCE, 100, 0));
        npc.swing(InteractionHand.MAIN_HAND);
        npc.level().playSound(null, npc.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.HOSTILE, 1.0F, 1.1F);
    }

    /** One who ate a pill drops what was left of it; any enemy shinobi now and then a Mystery Bottle. */
    @SubscribeEvent
    public static void onNpcDeath(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        if (!(event.getEntity() instanceof NarutoNpcEntity npc) || npc.level().isClientSide || !npc.getVariant().hostile() || npc.isShadowClone()) return;
        if (npc.getPersistentData().getBoolean(ATE_PILL)) npc.spawnAtLocation(Kind.BLOOD.stack(35));
        if (npc.getRandom().nextFloat() < MYSTERY_DROP_CHANCE) npc.spawnAtLocation(new ItemStack(ModItems.MYSTERY_BOTTLE.get()));
    }

    /** The wandering trader carries a few herbs and, rarely, a Mystery Bottle. */
    @SubscribeEvent
    public static void onWandererTrades(net.minecraftforge.event.village.WandererTradesEvent event) {
        for (AlchemyHerbs.Herb herb : List.of(AlchemyHerbs.Herb.MOONFLOWER, AlchemyHerbs.Herb.SAND_ROSE, AlchemyHerbs.Herb.WIND_GRASS,
                AlchemyHerbs.Herb.SHADOW_MUSHROOM, AlchemyHerbs.Herb.SALT_CRYSTAL)) {
            event.getGenericTrades().add((trader, random) -> new net.minecraft.world.item.trading.MerchantOffer(
                    new ItemStack(net.minecraft.world.item.Items.EMERALD, 2), new ItemStack(ModItems.HERBS.get(herb).get(), 3), 6, 1, 0.05F));
        }
        event.getRareTrades().add((trader, random) -> new net.minecraft.world.item.trading.MerchantOffer(
                new ItemStack(net.minecraft.world.item.Items.EMERALD, 4), new ItemStack(ModItems.MYSTERY_BOTTLE.get()), 3, 1, 0.05F));
        event.getRareTrades().add((trader, random) -> new net.minecraft.world.item.trading.MerchantOffer(
                new ItemStack(net.minecraft.world.item.Items.EMERALD, 5), new ItemStack(ModItems.HERBS.get(AlchemyHerbs.Herb.CHAKRA_CRYSTAL).get(), 2), 4, 1, 0.05F));
    }

    // ---------------------------------------------------------------- the pill load (part 6)

    public static final int LOAD_SICK = 60, LOAD_MAX = 100, LOAD_DECAY_TICKS = 200;
    private static final String LOAD = "NsnPillLoad", LOAD_AT = "NsnPillLoadAt";

    /** The load now: what was stored, less one for every ten seconds since. */
    public static int load(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        long since = player.level().getGameTime() - data.getLong(LOAD_AT);
        return (int) Math.max(0, data.getInt(LOAD) - Math.max(0, since) / LOAD_DECAY_TICKS);
    }

    static void setLoad(ServerPlayer player, int load) {
        player.getPersistentData().putInt(LOAD, Math.max(0, load));
        player.getPersistentData().putLong(LOAD_AT, player.level().getGameTime());
    }

    /** Takes the pill into the body: false (and poison) when the body is already full of them. */
    static boolean swallow(ServerPlayer player, Kind kind, int purity) {
        int before = load(player);
        if (kind.load > 0 && before >= LOAD_MAX) {
            player.addEffect(effect(MobEffects.POISON, 100, 0));
            player.displayClientMessage(ModText.text("message.alchemy.overdose").withStyle(ChatFormatting.DARK_RED), true);
            award(player, "overdose");
            return false;
        }
        int after = before + (tier(purity) == 3 ? kind.load / 2 : kind.load);
        setLoad(player, after);
        if (after > LOAD_SICK) player.addEffect(effect(MobEffects.CONFUSION, 120, 0));
        if (kind.load > 0) player.displayClientMessage(loadBar(after), true);
        return true;
    }

    static MutableComponent loadBar(int load) {
        StringBuilder bar = new StringBuilder();
        for (int i = 0; i < 10; i++) bar.append(i < Math.min(10, load / 10) ? '■' : '□');
        ChatFormatting color = load > LOAD_MAX ? ChatFormatting.DARK_RED : load > LOAD_SICK ? ChatFormatting.GOLD : ChatFormatting.GREEN;
        return ModText.text("message.alchemy.load", Component.literal(bar.toString()).withStyle(color), Math.min(999, load));
    }

    // ---------------------------------------------------------------- what each one does

    /** A visible icon, no particles (user rule). */
    static MobEffectInstance effect(MobEffect effect, int ticks, int amplifier) {
        return new MobEffectInstance(effect, ticks, amplifier, false, false, true);
    }

    static final String POISON_TAG = "NsnPoison", ANTIDOTE_UNTIL = "NsnAntidoteUntil", CRASH_AT = "NsnThreeColorCrashAt";

    static void apply(ServerPlayer giver, LivingEntity target, Kind kind, int purity) {
        float m = strength(purity);
        int sec = 20;
        long now = target.level().getGameTime();
        switch (kind) {
            case SOLDIER -> {
                target.addEffect(effect(MobEffects.SATURATION, Math.round(60 * m) * sec, 0));
                if (target instanceof ServerPlayer player) PlayerSkillData.restoreChakra(player, Math.round(PlayerSkillData.getMaxChakra(player) * 0.15F * m));
            }
            case BLOOD -> {
                target.heal(8.0F * m);
                target.addEffect(effect(MobEffects.REGENERATION, Math.round(20 * m) * sec, 0));
            }
            case CHAKRA -> {
                if (target instanceof ServerPlayer player) PlayerSkillData.restoreChakra(player, Math.round(PlayerSkillData.getMaxChakra(player) * 0.35F * m));
            }
            case COLD_BLOOD -> {
                target.clearFire();
                target.addEffect(effect(MobEffects.FIRE_RESISTANCE, Math.round(180 * m) * sec, 0));
            }
            case HEALING_SALVE -> {
                target.removeEffect(MobEffects.POISON);
                target.removeEffect(MobEffects.WITHER);
                target.clearFire();
                target.addEffect(effect(MobEffects.REGENERATION, Math.round(10 * m) * sec, 1));
            }
            case ANTIDOTE -> {
                for (MobEffect bad : List.of(MobEffects.POISON, MobEffects.WITHER, MobEffects.CONFUSION, MobEffects.BLINDNESS, MobEffects.HUNGER,
                        MobEffects.WEAKNESS, MobEffects.DARKNESS, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.DIG_SLOWDOWN)) target.removeEffect(bad);
                target.getPersistentData().remove("NsnChakraBlockedUntil");   // a rejected Uzumaki transfer (GeneticData.reject)
                target.getPersistentData().putLong(ANTIDOTE_UNTIL, now + Math.round(60 * m) * sec);
            }
            case NIGHT_EYE -> {
                target.addEffect(effect(MobEffects.NIGHT_VISION, Math.round(180 * m) * sec, 0));
                for (LivingEntity near : target.level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(16.0D), e -> e != target)) {
                    near.addEffect(effect(MobEffects.GLOWING, Math.round(10 * m) * sec, 0));
                }
            }
            case WIND_STEP -> {
                target.addEffect(effect(MobEffects.MOVEMENT_SPEED, Math.round(120 * m) * sec, 1));
                target.addEffect(effect(MobEffects.JUMP, Math.round(120 * m) * sec, 1));
            }
            case THREE_COLOR -> {
                int ticks = Math.round(30 * m) * sec;
                target.addEffect(effect(MobEffects.DAMAGE_BOOST, ticks, 1));
                target.addEffect(effect(MobEffects.DAMAGE_RESISTANCE, ticks, 0));
                target.getPersistentData().putLong(CRASH_AT, now + ticks);
            }
            case WEAPON_POISON -> {
            }
            case NATURE_PILL -> {
                if (target instanceof ServerPlayer player && Senjutsu.path(player) != Senjutsu.Path.NONE) {
                    Senjutsu.setEnergy(player, Senjutsu.energy(player) + 300 * m);
                    Senjutsu.sync(player);
                }
            }
        }
        target.level().playSound(null, target.blockPosition(), kind.eaten ? SoundEvents.PLAYER_BURP : SoundEvents.HONEY_DRINK,
                SoundSource.PLAYERS, 0.6F, 1.2F);
    }

    /** The client learns which essences its player knows (tooltips) as soon as they join. */
    @SubscribeEvent
    public static void onLogin(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) AlchemyTraits.sync(player, "", false);
    }

    /** After the Three-Colour Pill: a minute of paying for it. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        if (event.player.tickCount % 10 == 0) {   // a tube shift-clicked out of a Cold Cabinet comes out still frozen: thaw it here
            for (ItemStack stack : event.player.getInventory().items) {
                if (stack.getItem() instanceof AlchemyItems.BloodSampleItem) AlchemyItems.BloodSampleItem.thaw(stack, event.player.level().getGameTime());
            }
        }
        if (event.player.tickCount % 20 != 0) return;
        CompoundTag data = event.player.getPersistentData();
        long crash = data.getLong(CRASH_AT);
        if (crash <= 0 || event.player.level().getGameTime() < crash) return;
        data.remove(CRASH_AT);
        event.player.addEffect(effect(MobEffects.WEAKNESS, 1200, 1));
        event.player.addEffect(effect(MobEffects.HUNGER, 1200, 1));
        event.player.addEffect(effect(MobEffects.MOVEMENT_SLOWDOWN, 1200, 0));
        event.player.displayClientMessage(ModText.text("message.alchemy.three_color_crash").withStyle(ChatFormatting.RED), true);
    }

    /** A poisoned blade poisons what it cuts, a few times. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker.level().isClientSide) return;
        if (event.getSource().getDirectEntity() != attacker) return;   // only a blow, not an arrow or a jutsu
        ItemStack weapon = attacker.getMainHandItem();
        if (!weapon.hasTag() || weapon.getTag().getInt(POISON_TAG) <= 0) return;
        event.getEntity().addEffect(effect(MobEffects.POISON, 80, 1));
        int left = weapon.getTag().getInt(POISON_TAG) - 1;
        if (left <= 0) weapon.getTag().remove(POISON_TAG);
        else weapon.getTag().putInt(POISON_TAG, left);
    }

    /** An antidote keeps poison off for a while. */
    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance().getEffect() != MobEffects.POISON) return;
        if (event.getEntity().getPersistentData().getLong(ANTIDOTE_UNTIL) > event.getEntity().level().getGameTime()) event.setResult(Event.Result.DENY);
    }

    // ---------------------------------------------------------------- the alchemy advancements (part 13)

    /** Grants data/naruto_shinobi_nations/advancements/alchemy/{path}.json (they all wait on code: "impossible"). */
    public static void award(ServerPlayer player, String path) {
        if (player instanceof net.minecraftforge.common.util.FakePlayer) return;
        Advancement advancement = player.server.getAdvancements().getAdvancement(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "alchemy/" + path));
        if (advancement == null) return;
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(advancement);
        List<String> left = new ArrayList<>();
        progress.getRemainingCriteria().forEach(left::add);
        for (String criterion : left) player.getAdvancements().award(advancement, criterion);
    }
}
