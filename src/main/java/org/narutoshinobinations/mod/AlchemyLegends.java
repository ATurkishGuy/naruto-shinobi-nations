package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The long road (PLAN_SIMYA_FAZ4.md part 11): five Lost Recipes, each torn into three fragments (Kabuto and
 * Orochimaru, urgent orders, rarely any enemy shinobi). Reading all three of one teaches it; only then will the table
 * brew it. Rebirth Pill, Water of Forgetting, Six Paths Essence, Life Tree Seed, Stability Seal. A master who knows
 * all five and has delivered thirty orders becomes a Legendary Alchemist and gets the Alchemist's Robe.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class AlchemyLegends {
    private AlchemyLegends() {
    }

    public enum Legend {
        REBIRTH("rebirth"), FORGETTING("forgetting"), SIX_PATHS("six_paths"), LIFE_TREE("life_tree"), STABILITY("stability");

        public final String key;

        Legend(String key) {
            this.key = key;
        }

        public String recipeKey() {
            return "legend_" + key;
        }
    }

    public static final int PARTS = 3, LEGEND_TITLE = 4, LEGEND_ORDERS = 30;
    public static final float ENEMY_FRAGMENT_CHANCE = 0.01F;

    public static ItemStack fragment(Legend legend, int part) {
        ItemStack stack = new ItemStack(ModItems.LOST_RECIPE_FRAGMENT.get());
        stack.getOrCreateTag().putString("Legend", legend.key);
        stack.getTag().putInt("Part", part);
        return stack;
    }

    public static ItemStack randomFragment(RandomSource random) {
        return fragment(Legend.values()[random.nextInt(Legend.values().length)], 1 + random.nextInt(PARTS));
    }

    static Legend legendOf(ItemStack stack) {
        String key = stack.hasTag() ? stack.getTag().getString("Legend") : "";
        for (Legend legend : Legend.values()) if (legend.key.equals(key)) return legend;
        return Legend.REBIRTH;
    }

    public static boolean knowsAll(ServerPlayer player) {
        for (Legend legend : Legend.values()) if (!GeneticData.knows(player, legend.recipeKey())) return false;
        return true;
    }

    /** A master with all five Lost Recipes and thirty orders becomes a Legendary Alchemist (title 4), once. */
    public static void checkLegend(ServerPlayer player) {
        if (GeneticData.title(player) != 3 || !knowsAll(player) || GeneticData.ordersDone(player) < LEGEND_ORDERS) return;
        GeneticData.setTitle(player, LEGEND_TITLE);
        player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.ALCHEMIST_ROBE.get()));
        for (ServerPlayer each : player.server.getPlayerList().getPlayers()) {
            each.sendSystemMessage(ModText.text("message.alchemy.legend_title", player.getDisplayName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 0.8F);
        AlchemyPills.award(player, "legend");
    }

    // ---------------------------------------------------------------- the fragments

    public static class FragmentItem extends Item {
        public FragmentItem(Properties properties) {
            super(properties);
        }

        @Override
        public Component getName(ItemStack stack) {
            return Component.translatable(getDescriptionId(), ModText.text("alchemy.recipe." + legendOf(stack).recipeKey()),
                    stack.hasTag() ? stack.getTag().getInt("Part") : 1, PARTS).withStyle(ChatFormatting.LIGHT_PURPLE);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(ModText.text("tooltip.alchemy.fragment").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide || !(player instanceof ServerPlayer reader)) return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            Legend legend = legendOf(stack);
            int part = Math.max(1, Math.min(PARTS, stack.getTag() == null ? 1 : stack.getTag().getInt("Part")));
            if (GeneticData.knows(reader, legend.recipeKey()) || !GeneticData.learn(reader, "frag:" + legend.key + ":" + part)) {
                reader.displayClientMessage(ModText.text("message.alchemy.fragment_known"), true);
                return InteractionResultHolder.fail(stack);
            }
            if (!player.getAbilities().instabuild) stack.shrink(1);
            int have = 0;
            for (int i = 1; i <= PARTS; i++) if (GeneticData.knows(reader, "frag:" + legend.key + ":" + i)) have++;
            Component name = ModText.text("alchemy.recipe." + legend.recipeKey());
            if (have < PARTS) {
                reader.displayClientMessage(ModText.text("message.alchemy.fragment_read", name, have, PARTS).withStyle(ChatFormatting.LIGHT_PURPLE), true);
                level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.8F);
            } else {
                GeneticData.learn(reader, legend.recipeKey());
                reader.sendSystemMessage(ModText.text("message.alchemy.lost_recipe_whole", name).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                level.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.2F);
                AlchemyTraits.sync(reader, legend.recipeKey(), false);
                AlchemyPills.award(reader, "lost_recipe");
                if (knowsAll(reader)) AlchemyPills.award(reader, "all_lost");
                checkLegend(reader);
            }
            return InteractionResultHolder.sidedSuccess(stack, false);
        }
    }

    /** Kabuto and Orochimaru always carry a fragment; any other enemy shinobi now and then. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof NarutoNpcEntity npc && !npc.level().isClientSide && !npc.isShadowClone() && npc.getVariant().hostile()) {
            String key = npc.getVariant().key();
            if (key.equals("kabuto") || key.equals("orochimaru") || npc.getRandom().nextFloat() < ENEMY_FRAGMENT_CHANCE) {
                npc.spawnAtLocation(randomFragment(npc.getRandom()));
            }
        }
    }

    // ---------------------------------------------------------------- the five

    /** Eaten / drunk legend items: what each does. */
    public static class LegendItem extends Item {
        public final Legend legend;

        public LegendItem(Legend legend, Properties properties) {
            super(legend == Legend.STABILITY ? properties : properties.food(new FoodProperties.Builder().nutrition(0).saturationMod(0).alwaysEat().build()));
            this.legend = legend;
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return true;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return legend == Legend.REBIRTH ? UseAnim.EAT : legend == Legend.STABILITY ? UseAnim.NONE : UseAnim.DRINK;
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(ModText.text("alchemy.legend_effect." + legend.key).withStyle(ChatFormatting.GOLD));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (legend != Legend.STABILITY) return super.use(level, player, hand);
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer server) {
                if (AlchemyMutations.lockAll(server)) {
                    if (!player.getAbilities().instabuild) stack.shrink(1);
                } else {
                    server.displayClientMessage(ModText.text("message.alchemy.stability_nothing"), true);
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
            if (!level.isClientSide && eater instanceof ServerPlayer player) {
                long now = level.getGameTime();
                switch (legend) {
                    case REBIRTH -> {
                        player.getPersistentData().putBoolean(REBIRTH, true);
                        player.displayClientMessage(ModText.text("message.alchemy.rebirth_ready").withStyle(ChatFormatting.GOLD), true);
                    }
                    case FORGETTING -> player.displayClientMessage(ModText.text("message.alchemy.forgot", forget(player)).withStyle(ChatFormatting.AQUA), true);
                    case SIX_PATHS -> {
                        player.getPersistentData().putLong(SIX_PATHS_UNTIL, now + SIX_PATHS_TICKS);
                        player.displayClientMessage(ModText.text("message.alchemy.six_paths").withStyle(ChatFormatting.LIGHT_PURPLE), true);
                    }
                    default -> { }
                }
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.0F);
            } else if (level.isClientSide && eater instanceof Player) {
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                        () -> () -> org.narutoshinobinations.mod.client.PillFlash.flash(0xF2C94C));
            }
            return super.finishUsingItem(stack, level, eater);
        }
    }

    // ---- Rebirth Pill: the next death is turned back once, then an hour before it can be again

    static final String REBIRTH = "NsnRebirth", REBIRTH_AFTER = "NsnRebirthAfter";
    public static final long REBIRTH_COOLDOWN = 72000L;

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var data = player.getPersistentData();
        long now = player.level().getGameTime();
        if (!data.getBoolean(REBIRTH) || data.getLong(REBIRTH_AFTER) > now) return;
        event.setCanceled(true);
        data.putBoolean(REBIRTH, false);
        data.putLong(REBIRTH_AFTER, now + REBIRTH_COOLDOWN);
        player.setHealth(2.0F);
        player.removeAllEffects();
        player.addEffect(AlchemyPills.effect(MobEffects.REGENERATION, 200, 1));
        player.addEffect(AlchemyPills.effect(MobEffects.DAMAGE_RESISTANCE, 100, 3));
        player.level().playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.sendSystemMessage(ModText.text("message.alchemy.reborn").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
    }

    // ---- Water of Forgetting: every trained skill back to points

    /** Gives back the points of every trained skill (not genetic resistance); returns how many. */
    static int forget(ServerPlayer player) {
        int refund = 0;
        var clans = PlayerShinobiData.getClans(player);
        for (SkillType type : SkillType.values()) {
            if (type == SkillType.GENETIC_RESISTANCE) continue;
            int levels = PlayerSkillData.get(player, type);
            if (levels <= 0) continue;
            int multiplier = Math.max(1, ClanSkillAffinity.growthMultiplier(clans, type));
            // shortcut: levels once given free (grantLevels) come back as points too; fine while respecs are this rare
            refund += (levels + multiplier - 1) / multiplier;
            PlayerSkillData.setLevel(player, type, 0);
        }
        PlayerSkillData.addAvailablePoints(player, refund);
        return refund;
    }

    // ---- Six Paths Essence: a minute of clan jutsu at half chakra (GeneticData.castMultiplier)

    static final String SIX_PATHS_UNTIL = "NsnSixPathsUntil";
    public static final long SIX_PATHS_TICKS = 1200L;

    public static boolean sixPaths(ServerPlayer player) {
        return player.getPersistentData().getLong(SIX_PATHS_UNTIL) > player.level().getGameTime();
    }

    // ---- Life Tree: a glowing sapling that mends every player near it for about a day, then withers

    public static class LifeTreeBlock extends BushBlock {
        public static final IntegerProperty AGE = IntegerProperty.create("age", 0, 15);
        private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 15, 13);
        public static final int PULSE = 40, RADIUS = 5;

        public LifeTreeBlock(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(AGE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(AGE);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
            super.onPlace(state, level, pos, old, moving);
            if (!level.isClientSide) level.scheduleTick(pos, this, PULSE);
        }

        @Override
        public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, new net.minecraft.world.phys.AABB(pos).inflate(RADIUS))) {
                player.addEffect(AlchemyPills.effect(MobEffects.REGENERATION, PULSE + 20, 1));
            }
            // shortcut: about a day by chance (1 in 37 pulses ages it, 15 ages), no block entity to count exactly
            if (random.nextInt(37) == 0) {
                if (state.getValue(AGE) == 15) {
                    level.setBlock(pos, net.minecraft.world.level.block.Blocks.DEAD_BUSH.defaultBlockState(), Block.UPDATE_ALL);
                    return;
                }
                level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), Block.UPDATE_ALL);
            }
            level.scheduleTick(pos, this, PULSE);
        }
    }

    // ---------------------------------------------------------------- the Alchemist's Robe

    public static final ArmorMaterial ROBE = new ArmorMaterial() {
        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            return 400;
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return 5;
        }

        @Override
        public int getEnchantmentValue() {
            return 20;
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_LEATHER;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(net.minecraft.world.item.Items.PURPLE_WOOL);
        }

        @Override
        public String getName() {
            return NarutoShinobiNationsMod.MOD_ID + ":alchemist";
        }

        @Override
        public float getToughness() {
            return 1.0F;
        }

        @Override
        public float getKnockbackResistance() {
            return 0.0F;
        }
    };

    public static class RobeItem extends ArmorItem {
        public RobeItem(Properties properties) {
            super(ROBE, ArmorItem.Type.CHESTPLATE, properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(ModText.text("tooltip.alchemy.robe").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        }
    }

    static boolean wearsRobe(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof RobeItem;
    }
}
