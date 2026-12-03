package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * The Alchemy Table (PLAN_SIMYA_DNA.md): five things in, "Mix", one thing out. Like a crafting table it keeps nothing.
 * A real table with a cauldron on it (assets-source/alchemy/make_table_model.py); for three seconds after a brew takes
 * it boils, steams and glows ("brewing"), drawn by its model only, no particles.
 */
public class AlchemyTableBlock extends Block {
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty BREWING =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("brewing");
    public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING =
            net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
    private static final int BREW_TICKS = 60;

    public AlchemyTableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(BREWING, false));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BREWING);
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (state.getValue(BREWING)) level.setBlock(pos, state.setValue(BREWING, false), Block.UPDATE_ALL);
    }

    /** A brew took: the cauldron boils for a few seconds. */
    static void brew(Level level, BlockPos pos, ItemStack made) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof AlchemyTableBlock) || made.isEmpty()) return;
        level.setBlock(pos, state.setValue(BREWING, true), Block.UPDATE_ALL);
        level.scheduleTick(pos, state.getBlock(), BREW_TICKS);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            if (GeneticData.firstTable(server) && !server.getInventory().contains(new ItemStack(ModItems.ALCHEMY_NOTEBOOK.get()))) {
                ItemStack notebook = new ItemStack(ModItems.ALCHEMY_NOTEBOOK.get());   // the way in for a newcomer
                if (!server.getInventory().add(notebook)) server.drop(notebook, false);
                server.sendSystemMessage(ModText.text("message.alchemy.first_notebook").withStyle(net.minecraft.ChatFormatting.GOLD));
            }
            AlchemyPills.award(server, "root");
            AlchemyTraits.sync(server, "", false);
            NetworkHooks.openScreen(server, new SimpleMenuProvider((id, inventory, p) ->
                    new Menu(id, inventory, ContainerLevelAccess.create(level, pos)),
                    Component.translatable("container.naruto_shinobi_nations.alchemy_table")));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static class Menu extends AbstractContainerMenu {
        /** Chakra a mix costs an apprentice (a journeyman or master: 20). */
        public static final int INPUTS = 5, OUTPUT = 5, MIX_BUTTON = 0, CHAKRA = 30;
        /**
         * The other buttons (PLAN_SIMYA_FAZ4.md part 4): Shift+Mix mixes at once for 10 less purity; the stirring game
         * sends FLOW_BUTTON + its score (0-20; never trusted above that).
         */
        public static final int QUICK_BUTTON = 1, FLOW_BUTTON = 100, FLOW_MAX = 20, QUICK_COST = 10;
        private static final int[] INPUT_X = {20, 38, 80, 122, 140}, INPUT_Y = {44, 22, 12, 22, 44};
        private final Container table = new SimpleContainer(6);
        private final ContainerLevelAccess access;
        /** Which laboratory modules stand around this table (AlchemyLab, a bit each); synced to the screen's icons. */
        private final net.minecraft.world.inventory.DataSlot lab = net.minecraft.world.inventory.DataSlot.standalone();

        public Menu(int id, Inventory inventory, ContainerLevelAccess access) {
            super(ModMenus.ALCHEMY_TABLE.get(), id);
            this.access = access;
            addDataSlot(lab);
            access.execute((level, pos) -> lab.set(AlchemyLab.scan(level, pos)));
            // around the cauldron (textures/gui/alchemy_table.png, assets-source/alchemy/make_alchemy_gui.py)
            for (int i = 0; i < INPUTS; i++) addSlot(new Slot(table, i, INPUT_X[i], INPUT_Y[i]));
            addSlot(new Slot(table, OUTPUT, 144, 88) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 120 + row * 18));
            }
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 178));
        }

        public int lab() {
            return lab.get();
        }

        public static Menu clientMenu(int id, Inventory inventory, net.minecraft.network.FriendlyByteBuf buffer) {
            return new Menu(id, inventory, ContainerLevelAccess.NULL);
        }

        @Override
        public boolean clickMenuButton(Player player, int button) {
            if (!(player instanceof ServerPlayer alchemist)) return false;
            if (button == MIX_BUTTON) mix(alchemist, 0);
            else if (button == QUICK_BUTTON) mix(alchemist, -QUICK_COST);
            else if (button >= FLOW_BUTTON && button <= FLOW_BUTTON + FLOW_MAX) mix(alchemist, button - FLOW_BUTTON);
            else return false;
            return true;
        }

        /** Chakra an analysis costs: one thing alone in the cauldron, its essences found out, nothing used up. */
        public static final int ANALYSIS_CHAKRA = 5;

        private void mix(ServerPlayer alchemist, int stir) {
            List<ItemStack> inputs = new ArrayList<>();
            for (int i = 0; i < INPUTS; i++) inputs.add(table.getItem(i));
            if (inputs.stream().allMatch(ItemStack::isEmpty)) return;
            if (!table.getItem(OUTPUT).isEmpty()) {
                alchemist.displayClientMessage(ModText.text("message.alchemy.take_output"), true);
                return;
            }
            if (!AlchemyRules.on(alchemist.level())) {
                alchemist.displayClientMessage(ModText.text("message.alchemy.off"), true);
                return;
            }
            boolean creative = alchemist.getAbilities().instabuild;
            if (GeneticData.title(alchemist) < 1 && !creative) {
                alchemist.displayClientMessage(ModText.text("message.alchemy.no_title"), true);   // PLAN_CIRAKLIK_KIRALAMA_ANLASMA.md
                return;
            }
            List<ItemStack> things = inputs.stream().filter(stack -> !stack.isEmpty()).toList();
            AlchemyRecipes.Result result = AlchemyRecipes.mix(inputs, alchemist.level().getGameTime());
            if (things.size() == 1 && things.get(0).getItem() instanceof AlchemyPills.MysteryBottleItem) {
                identify(alchemist, creative);
                return;
            }
            if (things.size() == 1 && !result.success() && AlchemyTraits.has(things.get(0))) {
                analyse(alchemist, things.get(0), creative);
                return;
            }
            AlchemyPills.Kind pill = result.success() && AlchemyRecipes.isPill(result.recipe()) ? AlchemyPills.Kind.byKey(result.recipe().key()) : null;
            if (pill != null && GeneticData.title(alchemist) < pill.minTitle && !creative) {
                // the brew would take, but the hand is not sure enough yet: nothing is spent
                alchemist.displayClientMessage(ModText.text("message.alchemy.pill_needs_title", ModText.text("screen.alchemy.title." + pill.minTitle)), true);
                return;
            }
            if (result.success() && AlchemyRecipes.isLegend(result.recipe()) && !GeneticData.knows(alchemist, result.recipe().key()) && !creative) {
                alchemist.displayClientMessage(ModText.text("message.alchemy.legend_unknown"), true);   // read the three fragments first
                return;
            }
            if (result.success() && AlchemyRecipes.isKekkei(result.recipe()) && GeneticData.title(alchemist) < 3 && !creative) {
                alchemist.displayClientMessage(ModText.text("message.alchemy.pill_needs_title", ModText.text("screen.alchemy.title.3")), true);
                return;
            }
            int rank = GeneticData.perkRank(alchemist);
            int chakra = rank >= 1 ? 20 : CHAKRA;   // a journeyman spends less (part 8)
            if (!creative && !PlayerSkillData.consumeChakra(alchemist, chakra)) {
                alchemist.displayClientMessage(ModText.text("message.alchemy.no_chakra", chakra), true);
                return;
            }
            for (ItemStack thing : things) if (AlchemyTraits.has(thing)) GeneticData.learn(alchemist, AlchemyTraits.key(thing));   // used: its essences show
            for (int i = 0; i < INPUTS; i++) {
                ItemStack stack = table.getItem(i);
                if (stack.isEmpty() || (!result.success() && AlchemyRecipes.precious(stack))) continue;
                // a master saves half the things of a failed mix
                if (!result.success() && rank >= 2 && alchemist.getRandom().nextBoolean()) continue;
                stack.shrink(1);
            }
            String discovered = "";
            boolean firstInWorld = false;
            if (result.success()) {
                ItemStack made = result.output().copy();
                int labMask = access.evaluate(AlchemyLab::scan).orElse(0);
                lab.set(labMask);
                if (made.getItem() instanceof AlchemyItems.DnaEssenceItem || pill != null) {   // the Distiller, a full laboratory
                    made.getOrCreateTag().putInt("Purity", AlchemyItems.purity(made) + AlchemyLab.purityBonus(labMask));
                }
                if (pill != null && AlchemyLab.has(labMask, AlchemyLab.Module.PILL_PRESS)) made.setCount(rank >= 2 ? 3 : 2);
                if ((made.getItem() instanceof AlchemyItems.DnaEssenceItem || pill != null) && AlchemyItems.purity(made) > GeneticData.purityCap(rank)) {
                    made.getOrCreateTag().putInt("Purity", GeneticData.purityCap(rank));   // the rank's ceiling
                }
                if (pill != null) {   // the stirring counts for pills: a steady hand, a clearer brew
                    made.getOrCreateTag().putInt("Purity", Math.max(5, Math.min(GeneticData.purityCap(rank), AlchemyItems.purity(made) + stir)));
                    if (AlchemyPills.tier(AlchemyItems.purity(made)) == 3) {
                        made.getOrCreateTag().putString("Maker", alchemist.getGameProfile().getName());   // a flawless pill bears its maker
                        AlchemyPills.award(alchemist, "perfect");
                    }
                    AlchemyPills.award(alchemist, "first_pill");
                    if (AlchemyTraits.balanced(AlchemyTraits.sum(things))) AlchemyPills.award(alchemist, "balance");
                }
                GeneticData.addXp(alchemist);
                table.setItem(OUTPUT, made);
                boolean learned = GeneticData.learn(alchemist, result.recipe().key());
                GeneticData.learn(alchemist, "made:" + result.recipe().key());   // the apprentice tasks
                if (result.output().getItem() instanceof AlchemyItems.DnaEssenceItem && result.recipe().key().equals("clan_essence")) {
                    GeneticData.learn(alchemist, "catalyst:" + AlchemyItems.DnaEssenceItem.clanOf(result.output()).key());   // the notebook names it now
                }
                if (learned) {
                    discovered = result.recipe().key();
                    firstInWorld = announce(alchemist, result.recipe());
                }
                alchemist.displayClientMessage(ModText.text(learned ? "message.alchemy.discovered" : "message.alchemy.mixed",
                        result.recipe().title()), true);
                alchemist.level().playSound(null, alchemist.blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1.0F, 1.0F);
                if (learned) alchemist.level().playSound(null, alchemist.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.6F, 1.0F);
                access.execute((level, pos) -> brew(level, pos, result.output()));
                AlchemyMentor.check(alchemist);
            } else {
                if ("wrong_catalyst".equals(result.reason())) {
                    // the right blood and salt: the notebook gets this bloodline's riddle
                    GeneticData.learn(alchemist, "hint:" + result.clan().key());
                    alchemist.displayClientMessage(ModText.text("message.alchemy.wrong_catalyst", result.clan().displayComponent()), true);
                } else if ("near_pill".equals(result.reason())) {
                    alchemist.displayClientMessage(ModText.text("message.alchemy.near_pill"), true);
                } else {
                    alchemist.displayClientMessage(result.disagree() ? ModText.text("message.alchemy.blood_disagrees")
                            : ModText.text("message.alchemy.failed", result.matched(), result.total()), true);
                }
                alchemist.level().playSound(null, alchemist.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 0.8F);
                if (things.size() >= 2 && alchemist.getRandom().nextFloat() < AlchemyMutations.STRANGE_ESSENCE_CHANCE) {   // even a failure gives hope
                    table.setItem(OUTPUT, new ItemStack(ModItems.STRANGE_ESSENCE.get()));
                    alchemist.displayClientMessage(ModText.text("message.alchemy.strange_essence").withStyle(net.minecraft.ChatFormatting.DARK_PURPLE), true);
                }
            }
            AlchemyTraits.sync(alchemist, discovered, firstInWorld);
            broadcastChanges();
        }

        /** A Mystery Bottle alone: what it is (a clean pill comes out) and its recipe in the notebook. */
        private void identify(ServerPlayer alchemist, boolean creative) {
            if (!creative && !PlayerSkillData.consumeChakra(alchemist, ANALYSIS_CHAKRA)) {
                alchemist.displayClientMessage(ModText.text("message.alchemy.no_chakra", ANALYSIS_CHAKRA), true);
                return;
            }
            for (int i = 0; i < INPUTS; i++) {
                ItemStack bottle = table.getItem(i);
                if (!(bottle.getItem() instanceof AlchemyPills.MysteryBottleItem)) continue;
                AlchemyPills.Kind kind = AlchemyPills.MysteryBottleItem.hidden(bottle, alchemist.getRandom());
                bottle.shrink(1);
                table.setItem(OUTPUT, kind.stack(50));
                boolean learned = GeneticData.learn(alchemist, kind.recipeKey());
                alchemist.displayClientMessage(ModText.text("message.alchemy.identified", ModText.text("alchemy.recipe." + kind.recipeKey())), true);
                alchemist.level().playSound(null, alchemist.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 0.9F);
                AlchemyPills.award(alchemist, "analysis");
                AlchemyTraits.sync(alchemist, learned ? kind.recipeKey() : "", false);
                broadcastChanges();
                return;
            }
        }

        /** One thing alone: its essences found out for a little chakra; it stays in the slot. */
        private void analyse(ServerPlayer alchemist, ItemStack thing, boolean creative) {
            if (!creative && !PlayerSkillData.consumeChakra(alchemist, ANALYSIS_CHAKRA)) {
                alchemist.displayClientMessage(ModText.text("message.alchemy.no_chakra", ANALYSIS_CHAKRA), true);
                return;
            }
            GeneticData.learn(alchemist, AlchemyTraits.key(thing));
            alchemist.displayClientMessage(ModText.text("message.alchemy.analysed", thing.getHoverName(),
                    AlchemyTraits.describe(AlchemyTraits.of(thing))), true);
            alchemist.level().playSound(null, alchemist.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.2F);
            AlchemyPills.award(alchemist, "analysis");
            AlchemyTraits.sync(alchemist, "", false);
        }

        /**
         * A recipe found for the first time by this player: their village hears of it; the first in the world to make
         * it is told to everyone and earns five more mastery points. True when it was the first in the world.
         */
        private static boolean announce(ServerPlayer alchemist, AlchemyRecipes.Recipe recipe) {
            boolean first = AlchemyTraits.Firsts.get(alchemist).claim(recipe.key(), alchemist);
            if (first) {
                GeneticData.addXp(alchemist, 5);
                AlchemyPills.award(alchemist, "server_first");
                Component news = ModText.text("message.alchemy.first_in_world", alchemist.getDisplayName(), recipe.title())
                        .withStyle(net.minecraft.ChatFormatting.GOLD);
                for (ServerPlayer player : alchemist.server.getPlayerList().getPlayers()) player.sendSystemMessage(news);
                return true;
            }
            ShinobiVillage village = PlayerNinjaProgressData.village(alchemist);
            if (village == null) return false;
            Component news = ModText.text("message.alchemy.village_discovery", alchemist.getDisplayName(), recipe.title())
                    .withStyle(net.minecraft.ChatFormatting.YELLOW);
            for (ServerPlayer player : alchemist.server.getPlayerList().getPlayers()) {
                if (player != alchemist && village == PlayerNinjaProgressData.village(player)) player.sendSystemMessage(news);
            }
            return false;
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            Slot slot = this.slots.get(index);
            if (!slot.hasItem()) return ItemStack.EMPTY;
            ItemStack stack = slot.getItem();
            ItemStack copy = stack.copy();
            if (index <= OUTPUT) {
                if (!moveItemStackTo(stack, OUTPUT + 1, this.slots.size(), true)) return ItemStack.EMPTY;
            } else if (!moveItemStackTo(stack, 0, INPUTS, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
            return copy;
        }

        @Override
        public boolean stillValid(Player player) {
            return stillValid(access, player, ModBlocks.ALCHEMY_TABLE.get());
        }

        @Override
        public void removed(Player player) {
            super.removed(player);
            access.execute((level, pos) -> clearContainer(player, table));
        }
    }
}
