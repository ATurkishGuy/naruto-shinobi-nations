package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlastFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SmokerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The crafter: works the stations the Kage puts in its zone. At a crafting table it makes what the village's other
 * workers ask for (fences, a gate, a chest, tools, torches, blocks for repairs), making the parts too (planks,
 * sticks) from what the stores hold. In furnaces it smelts raw ores and sand, in smokers it cooks food, in blast
 * furnaces it smelts ores, feeding them fuel from the stores and taking the results back.
 */
final class CrafterJob {
    private CrafterJob() {
    }

    // ---------------------------------------------------------------- what the village asks for

    record Demand(List<Item> choices, int count) { }

    private static final Map<String, LinkedHashMap<String, Demand>> DEMANDS = new HashMap<>();

    /** A worker asks for one of these (first that can be made wins). Repeated asks do not pile up. */
    static void request(String village, List<Item> choices, int count) {
        if (village == null || village.isEmpty() || choices.isEmpty()) return;
        DEMANDS.computeIfAbsent(village, ignored -> new LinkedHashMap<>())
                .putIfAbsent(BuiltInRegistries.ITEM.getKey(choices.get(0)).toString(), new Demand(choices, count));
    }

    /** What a worker's complaint asks the crafter to make. */
    static void requestFor(String village, String complaint) {
        switch (complaint) {
            case "message.work.need_fence" -> request(village, List.of(Items.OAK_FENCE, Items.SPRUCE_FENCE, Items.BIRCH_FENCE, Items.JUNGLE_FENCE,
                    Items.ACACIA_FENCE, Items.DARK_OAK_FENCE, Items.MANGROVE_FENCE, Items.CHERRY_FENCE), 32);
            case "message.work.need_gate" -> request(village, List.of(Items.OAK_FENCE_GATE, Items.SPRUCE_FENCE_GATE, Items.BIRCH_FENCE_GATE,
                    Items.JUNGLE_FENCE_GATE, Items.ACACIA_FENCE_GATE, Items.DARK_OAK_FENCE_GATE), 1);
            case "message.work.need_chest" -> request(village, List.of(Items.CHEST), 1);
            case "message.work.need_hoe" -> request(village, List.of(Items.IRON_HOE, Items.STONE_HOE, Items.WOODEN_HOE), 1);
            case "message.work.need_pickaxe" -> request(village, List.of(Items.IRON_PICKAXE, Items.STONE_PICKAXE, Items.WOODEN_PICKAXE), 1);
            case "message.work.need_torch" -> request(village, List.of(Items.TORCH), 32);
            // the forester's and the gatherer's tools were never asked for: without one they waited for the player
            case "message.work.need_axe" -> request(village, List.of(Items.IRON_AXE, Items.STONE_AXE, Items.WOODEN_AXE), 1);
            case "message.work.need_shovel" -> request(village, List.of(Items.IRON_SHOVEL, Items.STONE_SHOVEL, Items.WOODEN_SHOVEL), 1);
            case "message.work.need_shears" -> request(village, List.of(Items.SHEARS), 1);
            case "message.work.need_fuin_gate" -> request(village, List.of(ModItems.FUIN_GATE.get()), 1);
            default -> { }
        }
    }

    private static final Map<Item, Integer> HOW = new HashMap<>();

    /**
     * How the crafter can make an item: 1 at a table, 2 only in a furnace (stone from cobblestone, glass from sand),
     * 3 only at a stonecutter (some cut stone), 0 not at all (cobblestone, dirt, logs...: those come from the other
     * workers or the player).
     */
    static int how(ServerLevel level, Item item) {
        return HOW.computeIfAbsent(item, wanted -> {
            for (Recipe<?> recipe : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
                if (!recipe.getIngredients().isEmpty() && recipe.getResultItem(level.registryAccess()).is(wanted)) return 1;
            }
            for (Recipe<?> recipe : level.getRecipeManager().getAllRecipesFor(RecipeType.SMELTING)) {
                if (recipe.getResultItem(level.registryAccess()).is(wanted)) return 2;
            }
            for (Recipe<?> recipe : level.getRecipeManager().getAllRecipesFor(RecipeType.STONECUTTING)) {
                if (recipe.getResultItem(level.registryAccess()).is(wanted)) return 3;
            }
            return 0;
        });
    }

    static List<Demand> demands(String village) {
        LinkedHashMap<String, Demand> map = DEMANDS.get(village);
        return map == null ? List.of() : new ArrayList<>(map.values());
    }

    private static void done(String village, Demand demand) {
        LinkedHashMap<String, Demand> map = DEMANDS.get(village);
        if (map != null) map.values().remove(demand);
    }

    // ---------------------------------------------------------------- stations

    record Stations(List<BlockPos> tables, List<BlockPos> furnaces, long found, List<BlockPos> cutters) {
        Stations(List<BlockPos> tables, List<BlockPos> furnaces, long found) {
            this(tables, furnaces, found, List.of());
        }
    }

    private static final Map<Integer, Stations> STATIONS = new HashMap<>();

    /**
     * Crafting tables and furnaces (smokers, blast furnaces) in the zone, at any height in it; looked for again every
     * five seconds, so one just put down is used at once. It used to look only near the ground's top (a table under
     * a roof or in a cellar was missed), not at all in a zone over 20 000 columns, and only every half minute.
     */
    static Stations stations(ServerLevel level, WorkZoneData.Zone zone) {
        long now = level.getGameTime();
        Stations known = STATIONS.get(zone.id);
        if (known != null && now - known.found() < 100 && now >= known.found()) return known;
        List<BlockPos> tables = new ArrayList<>(), furnaces = new ArrayList<>(), cutters = new ArrayList<>();
        for (long chunkKey : zone.box != null ? WorkZones.chunksOf(zone.box) : zone.chunks) {
            int cx = net.minecraft.world.level.ChunkPos.getX(chunkKey), cz = net.minecraft.world.level.ChunkPos.getZ(chunkKey);
            if (!level.hasChunk(cx, cz)) continue;
            net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunk(cx, cz);
            // furnaces have block entities: those are listed by the chunk
            for (BlockEntity entity : chunk.getBlockEntities().values()) {
                if (entity instanceof AbstractFurnaceBlockEntity && zone.contains(entity.getBlockPos()) && furnaces.size() < 16) furnaces.add(entity.getBlockPos().immutable());
            }
            // tables do not: the chunk's sections are looked through, skipping those that hold none
            net.minecraft.world.level.chunk.LevelChunkSection[] sections = chunk.getSections();
            for (int i = 0; i < sections.length && tables.size() < 8; i++) {
                net.minecraft.world.level.chunk.LevelChunkSection section = sections[i];
                if (section.hasOnlyAir() || !section.getStates().maybeHas(state -> state.is(Blocks.CRAFTING_TABLE) || state.is(Blocks.STONECUTTER))) continue;
                int baseY = level.getSectionYFromSectionIndex(i) << 4;
                for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                    BlockState state = section.getBlockState(x, y, z);
                    boolean table = state.is(Blocks.CRAFTING_TABLE), cutter = state.is(Blocks.STONECUTTER);
                    if (!table && !cutter) continue;
                    BlockPos pos = new BlockPos((cx << 4) + x, baseY + y, (cz << 4) + z);
                    if (!zone.contains(pos)) continue;
                    if (table) tables.add(pos);
                    else if (cutters.size() < 4) cutters.add(pos);
                }
            }
        }
        Stations stations = new Stations(tables, furnaces, now, cutters);
        STATIONS.put(zone.id, stations);
        return stations;
    }

    /** A station was set down or taken away: looked for again at once. */
    static void forget(int zoneId) {
        STATIONS.remove(zoneId);
    }

    // ---------------------------------------------------------------- the work

    static void tick(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, WorkerJobs.State state) {
        Stations stations = stations(level, zone);
        if (stations.tables().isEmpty() && stations.furnaces().isEmpty()) {
            WorkerJobs.complain(level, npc, state, "message.work.need_station");
            state.cooldown = 200;
            return;
        }
        // no furnace beside its tables: it makes one (8 cobblestone) and sets it down, so meat is cooked and ore smelted
        if (stations.furnaces().isEmpty() && !stations.tables().isEmpty() && level.getGameTime() >= state.layoutCheck
                && placeFurnace(level, npc, zone, state, stations)) return;
        // results first, then keep the furnaces going, then make what is asked for
        for (BlockPos pos : stations.furnaces()) {
            if (level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace && tendFurnace(level, npc, zone, state, pos, furnace)) return;
        }
        if (!stations.tables().isEmpty()) {
            for (Demand demand : demands(zone.village)) {
                if (stock(level, zone, demand.choices()) >= demand.count()) {
                    done(zone.village, demand); // the stores have it now
                    continue;
                }
                // cut stone at the stonecutter when there is one (fewer blocks used than at the table, and some only so)
                if (!stations.cutters().isEmpty() && cut(level, npc, zone, state, stations, demand.choices())) return;
                // furnace-only things (stone, glass) are made by tending the furnaces above, not at the table; stonecutter-only
                // ones wait for a stonecutter
                if (demand.choices().stream().noneMatch(item -> how(level, item) == 1)) continue;
                state.status = "crafting";
                BlockPos table = nearest(npc, stations.tables());
                if (!WorkerJobs.goTo(level, npc, table, state)) return;
                if (craftOne(level, npc, zone, demand.choices())) {
                    npc.swing(InteractionHand.MAIN_HAND, true);
                    level.playSound(null, table, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.8F, 1.2F);
                    state.delivering = true; // takes what it made to the stores
                    state.cooldown = 20;
                } else {
                    WorkerJobs.complain(level, npc, state, "message.work.need_materials");
                    done(zone.village, demand); // asked again when still needed
                    state.cooldown = 100;
                }
                return;
            }
        }
        // nothing to make: its own chests put in order (like with like, food, ores and blocks together)
        if (level.getGameTime() >= state.tidyAt) {
            state.tidyAt = level.getGameTime() + 1200;
            for (Container chest : WorkerJobs.stores(level, zone, new ArrayList<>())) {
                if (!(chest instanceof net.minecraft.world.level.block.entity.BlockEntity entity)
                        || entity instanceof VillageDepotBlockEntity) continue;   // depots keep their own order
                tidy(chest);
            }
        }
        state.status = "idle";
        state.cooldown = 60;
    }

    /** A chest's things merged and sorted: food, then ores and ingots, then blocks, then the rest, each by name. */
    static void tidy(Container chest) {
        List<ItemStack> all = new ArrayList<>();
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            ItemStack stack = chest.getItem(slot);
            if (stack.isEmpty()) continue;
            ItemStack rest = stack.copy();
            for (ItemStack kept : all) {
                if (rest.isEmpty()) break;
                if (ItemStack.isSameItemSameTags(kept, rest) && kept.getCount() < kept.getMaxStackSize()) {
                    int move = Math.min(rest.getCount(), kept.getMaxStackSize() - kept.getCount());
                    kept.grow(move);
                    rest.shrink(move);
                }
            }
            if (!rest.isEmpty()) all.add(rest);
        }
        all.sort(java.util.Comparator.comparingInt((ItemStack stack) -> stack.isEdible() ? 0
                        : BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().matches(".*(ore|ingot|raw_|nugget|coal).*") ? 1
                        : stack.getItem() instanceof net.minecraft.world.item.BlockItem ? 2 : 3)
                .thenComparing(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()));
        for (int slot = 0; slot < chest.getContainerSize(); slot++) chest.setItem(slot, slot < all.size() ? all.get(slot) : ItemStack.EMPTY);
        chest.setChanged();
    }

    /** Makes a furnace if it can and sets it down beside a table; true while busy with it. Tried every half minute. */
    private static boolean placeFurnace(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, WorkerJobs.State state, Stations stations) {
        if (!WorkerJobs.has(npc, stack -> stack.is(Items.FURNACE))) {
            if (WorkerJobs.storeHas(level, zone, stack -> stack.is(Items.FURNACE))) {
                WorkerJobs.take(level, npc, zone, state, stack -> stack.is(Items.FURNACE), 1, "message.work.need_station");
                return true;   // walking to it, or took it
            }
            BlockPos table = nearest(npc, stations.tables());
            state.status = "crafting";
            if (!WorkerJobs.goTo(level, npc, table, state)) return true;
            if (!craftOne(level, npc, zone, List.of(Items.FURNACE))) {
                state.layoutCheck = level.getGameTime() + 600;   // no cobblestone: on with the rest, try again later
                return false;
            }
            npc.swing(InteractionHand.MAIN_HAND, true);
            return true;
        }
        // beside a table: a free spot on solid ground, inside the zone
        for (BlockPos table : stations.tables()) {
            for (net.minecraft.core.Direction side : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos spot = table.relative(side);
                if (!zone.contains(spot) || !level.getBlockState(spot).canBeReplaced() || !level.getFluidState(spot).isEmpty()
                        || !level.getBlockState(spot.below()).isFaceSturdy(level, spot.below(), net.minecraft.core.Direction.UP)) continue;
                state.status = "building";
                if (!WorkerJobs.goTo(level, npc, spot, state)) return true;
                if (WorkerJobs.takeOne(npc, stack -> stack.is(Items.FURNACE)).isEmpty()) return true;
                level.setBlock(spot, Blocks.FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.FurnaceBlock.FACING, side), 3);
                level.playSound(null, spot, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
                npc.swing(InteractionHand.MAIN_HAND, true);
                STATIONS.remove(zone.id);   // seen at once
                state.cooldown = 10;
                return true;
            }
        }
        state.layoutCheck = level.getGameTime() + 600;   // no room beside the tables
        return false;
    }

    /**
     * One cut at the stonecutter: the first of these items a stonecutting recipe makes from what the stores hold (one
     * block in, its yield out). True if it cut (or is walking there).
     */
    private static boolean cut(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, WorkerJobs.State state, Stations stations, List<Item> choices) {
        for (Item item : choices) {
            for (Recipe<?> raw : level.getRecipeManager().getAllRecipesFor(RecipeType.STONECUTTING)) {
                ItemStack result = raw.getResultItem(level.registryAccess());
                if (!result.is(item) || raw.getIngredients().isEmpty()) continue;
                Ingredient input = raw.getIngredients().get(0);
                if (!WorkerJobs.storeHas(level, zone, input)) continue;
                state.status = "crafting";
                BlockPos cutter = nearest(npc, stations.cutters());
                if (!WorkerJobs.goTo(level, npc, cutter, state)) return true;
                ItemStack block = take(level, zone, input, 1);
                if (block.isEmpty()) return false;
                WorkerJobs.keep(npc, result.copy());
                npc.swing(InteractionHand.MAIN_HAND, true);
                level.playSound(null, cutter, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, 0.8F, 1.0F);
                state.delivering = true;
                state.cooldown = 10;
                return true;
            }
        }
        return false;
    }

    private static BlockPos nearest(NarutoNpcEntity npc, List<BlockPos> list) {
        BlockPos best = list.get(0);
        for (BlockPos pos : list) if (npc.distanceToSqr(pos.getCenter()) < npc.distanceToSqr(best.getCenter())) best = pos;
        return best;
    }

    private static int stock(ServerLevel level, WorkZoneData.Zone zone, List<Item> choices) {
        int total = 0;
        for (Container store : WorkerJobs.stores(level, zone, new ArrayList<>())) {
            for (int slot = 0; slot < store.getContainerSize(); slot++) {
                ItemStack stack = store.getItem(slot);
                for (Item item : choices) if (stack.is(item)) total += stack.getCount();
            }
        }
        return total;
    }

    /** What goes in each kind of oven: smokers cook food, blast furnaces ores, furnaces both and sand. */
    private static boolean smeltable(BlockEntity oven, ItemStack stack, java.util.Set<Item> wanted) {
        if (stack.isEmpty()) return false;
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        boolean ore = path.startsWith("raw_") || path.endsWith("_ore") || stack.is(Items.ANCIENT_DEBRIS);
        boolean food = stack.isEdible() && !path.startsWith("cooked_") && !stack.is(Items.BREAD);
        if (oven instanceof SmokerBlockEntity) return food;
        if (oven instanceof BlastFurnaceBlockEntity) return ore;
        if (ore || food || stack.is(ItemTags.SAND)) return true;
        // what a repair asked for and only a furnace makes: cobblestone into stone, stone into smooth stone...
        return !wanted.isEmpty() && oven.getLevel() != null && oven.getLevel().getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new net.minecraft.world.SimpleContainer(stack), oven.getLevel())
                .map(recipe -> wanted.contains(recipe.getResultItem(oven.getLevel().registryAccess()).getItem())).orElse(false);
    }

    /** The furnace-only items the village is waiting for (empty almost always, so the stores are not looked at). */
    private static java.util.Set<Item> smeltWanted(ServerLevel level, WorkZoneData.Zone zone) {
        java.util.Set<Item> wanted = new java.util.HashSet<>();
        for (Demand demand : demands(zone.village)) {
            if (demand.choices().stream().noneMatch(item -> how(level, item) == 2)) continue;
            if (stock(level, zone, demand.choices()) >= demand.count()) {
                done(zone.village, demand); // enough made: the rest of the cobblestone stays cobblestone
                continue;
            }
            for (Item item : demand.choices()) if (how(level, item) == 2) wanted.add(item);
        }
        return wanted;
    }

    /** Fuel the crafter burns (never wood: the village builds and crafts with that). */
    static boolean fuel(ItemStack stack) {
        return stack.is(Items.COAL) || stack.is(Items.CHARCOAL) || stack.is(Items.COAL_BLOCK) || stack.is(Items.DRIED_KELP_BLOCK) || stack.is(Items.BLAZE_ROD);
    }

    /** One step at a furnace (take the results out, put work and fuel in); true if it did something. */
    private static boolean tendFurnace(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, WorkerJobs.State state,
                                       BlockPos pos, AbstractFurnaceBlockEntity furnace) {
        ItemStack output = furnace.getItem(2);
        ItemStack input = furnace.getItem(0);
        ItemStack fuelSlot = furnace.getItem(1);
        java.util.Set<Item> wanted = smeltWanted(level, zone);
        boolean wantsInput = input.isEmpty() && WorkerJobs.storeHas(level, zone, stack -> smeltable(furnace, stack, wanted));
        boolean wantsFuel = fuelSlot.isEmpty() && (!input.isEmpty() || wantsInput) && WorkerJobs.storeHas(level, zone, CrafterJob::fuel);
        if (output.isEmpty() && !wantsInput && !wantsFuel) return false;
        state.status = "smelting";
        if (!WorkerJobs.goTo(level, npc, pos, state)) return true;
        if (!output.isEmpty()) {
            WorkerJobs.keep(npc, furnace.removeItem(2, output.getCount()));
            state.delivering = true;
        }
        if (wantsInput) furnace.setItem(0, take(level, zone, stack -> smeltable(furnace, stack, wanted), 16));
        if (wantsFuel) furnace.setItem(1, take(level, zone, CrafterJob::fuel, 8));
        furnace.setChanged();
        npc.swing(InteractionHand.MAIN_HAND, true);
        state.cooldown = 20;
        return true;
    }

    /** Up to {@code count} of one kind of matching item out of the stores. */
    private static ItemStack take(ServerLevel level, WorkZoneData.Zone zone, java.util.function.Predicate<ItemStack> wanted, int count) {
        ItemStack result = ItemStack.EMPTY;
        for (Container store : WorkerJobs.stores(level, zone, new ArrayList<>())) {
            for (int slot = 0; slot < store.getContainerSize() && result.getCount() < count; slot++) {
                ItemStack stack = store.getItem(slot);
                if (stack.isEmpty() || !wanted.test(stack) || !result.isEmpty() && !ItemStack.isSameItemSameTags(result, stack)) continue;
                ItemStack taken = stack.split(Math.min(count - result.getCount(), stack.getCount()));
                if (result.isEmpty()) result = taken;
                else result.grow(taken.getCount());
                store.setChanged();
            }
        }
        return result;
    }

    // ---------------------------------------------------------------- crafting

    /**
     * Makes one batch of the first of these items that can be made from the stores, making parts (planks, sticks)
     * as needed; what it made goes into the bag. False if none can be made.
     */
    static boolean craftOne(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, List<Item> choices) {
        List<Container> stores = WorkerJobs.stores(level, zone, new ArrayList<>());
        Map<Item, Integer> have = new HashMap<>();
        for (Container store : stores) {
            for (int slot = 0; slot < store.getContainerSize(); slot++) {
                ItemStack stack = store.getItem(slot);
                if (!stack.isEmpty() && !stack.hasTag()) have.merge(stack.getItem(), stack.getCount(), Integer::sum);
            }
        }
        for (Item item : choices) {
            Map<Item, Integer> pool = new HashMap<>(have);
            int made = plan(level, item, pool, 0);
            if (made <= 0) continue;
            // what the plan used up comes out of the stores; parts made beyond need go into the bag
            java.util.Set<Item> kinds = new java.util.HashSet<>(have.keySet());
            kinds.addAll(pool.keySet());
            for (Item kind : kinds) {
                int diff = have.getOrDefault(kind, 0) - pool.getOrDefault(kind, 0);
                if (diff < 0) {
                    WorkerJobs.keep(npc, new ItemStack(kind, -diff));
                    continue;
                }
                int left = diff;
                for (Container store : stores) {
                    for (int slot = 0; slot < store.getContainerSize() && left > 0; slot++) {
                        ItemStack stack = store.getItem(slot);
                        if (stack.is(kind) && !stack.hasTag()) {
                            int n = Math.min(left, stack.getCount());
                            stack.shrink(n);
                            left -= n;
                            store.setChanged();
                        }
                    }
                }
            }
            WorkerJobs.keep(npc, new ItemStack(item, made));
            return true;
        }
        return false;
    }

    /**
     * Plans one craft of {@code item} on a count of items at hand: takes its ingredients out of {@code pool},
     * making missing ingredients from their own recipes up to three steps deep (their extra stays in the pool).
     * Returns how many it makes, or 0 (the pool is then untouched).
     */
    private static int plan(ServerLevel level, Item item, Map<Item, Integer> pool, int depth) {
        if (depth > 3) return 0;
        for (Recipe<?> raw : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            CraftingRecipe recipe = (CraftingRecipe) raw;
            ItemStack result = recipe.getResultItem(level.registryAccess());
            if (!result.is(item) || recipe.getIngredients().isEmpty()) continue;
            Map<Item, Integer> tryPool = new HashMap<>(pool);
            boolean ok = true;
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (ingredient.isEmpty()) continue;
                if (!takeIngredient(level, ingredient, tryPool, depth)) {
                    ok = false;
                    break;
                }
            }
            if (!ok) continue;
            pool.clear();
            pool.putAll(tryPool);
            return result.getCount();
        }
        return 0;
    }

    private static boolean takeIngredient(ServerLevel level, Ingredient ingredient, Map<Item, Integer> pool, int depth) {
        for (Map.Entry<Item, Integer> entry : pool.entrySet()) {
            if (entry.getValue() > 0 && ingredient.test(new ItemStack(entry.getKey()))) {
                entry.setValue(entry.getValue() - 1);
                return true;
            }
        }
        // none at hand: make some (planks from logs, sticks from planks...)
        for (ItemStack option : ingredient.getItems()) {
            Map<Item, Integer> tryPool = new HashMap<>(pool);
            int made = plan(level, option.getItem(), tryPool, depth + 1);
            if (made <= 0) continue;
            tryPool.merge(option.getItem(), made - 1, Integer::sum); // one goes in, the rest stay
            pool.clear();
            pool.putAll(tryPool);
            return true;
        }
        return false;
    }

}
