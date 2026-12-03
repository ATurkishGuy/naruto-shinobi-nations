package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Self-test mode "herbcheck" (on a copy of the world): everything of the Herb Way that the GameTests could not reach,
 * tried in the real game with a real player, each step logged "check PASS/FAIL name: detail". Far from the player's
 * land (3,000 blocks east) on a stone floor. Server side; client/HerbCheckClient drives it and takes the pictures.
 */
public final class HerbCheck {
    private HerbCheck() {
    }

    static int passed, failed;
    private static BlockPos base;
    private static Pig suppressTarget;
    private static int frozenSlot = -1;
    private static int tickSpeedBefore = 3;
    private static BlockPos gardenCentre;

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    static void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        DevSelfTest.say("check " + (ok ? "PASS" : "FAIL") + " " + name + ": " + detail);
    }

    private static BlockPos at(int dx, int dz) {
        return base.offset(dx, 0, dz);
    }

    private static void clearArea(ServerLevel level) {
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-12, -1, -12), base.offset(12, 6, 12))) {
            level.setBlock(pos, pos.getY() < base.getY() ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new AABB(base).inflate(30), e -> !(e instanceof ServerPlayer))) e.discard();
    }

    // ---------------------------------------------------------------- 1. the place

    public static void setup(MinecraftServer server) {
        passed = failed = 0;
        ServerPlayer player = player(server);
        ServerLevel level = server.overworld();
        int x = (int) player.getX() + 3000, z = (int) player.getZ();
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1;
        base = new BlockPos(x, y, z);
        clearArea(level);
        level.setDayTime(6000);
        player.teleportTo(level, x + 0.5, y, z - 6.5, 0, 25);
        player.setGameMode(GameType.CREATIVE);
        player.getInventory().clearContent();
        GeneticData.setTitle(player, 3);
        PlayerSkillData.restoreChakra(player, 100000);
        player.removeAllEffects();
        AlchemyPills.setLoad(player, 0);
        for (AlchemyMutations.Mutation m : AlchemyMutations.Mutation.values()) AlchemyMutations.set(player, m, 0);
        DevSelfTest.say("herbcheck: stone floor at " + base.toShortString());
    }

    // ---------------------------------------------------------------- 2. pills eaten, drunk, rubbed on, a bottle drunk

    private static void eat(ServerPlayer player, AlchemyPills.Kind kind, int purity) {
        ItemStack stack = kind.stack(purity);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.finishUsingItem(player.level(), player);
    }

    public static void pills(MinecraftServer server) {
        ServerPlayer player = player(server);
        player.setHealth(6.0F);
        eat(player, AlchemyPills.Kind.BLOOD, 60);
        check("blood_pill", player.getHealth() >= 14.0F && player.hasEffect(MobEffects.REGENERATION), "health " + player.getHealth());
        check("pill_load", AlchemyPills.load(player) == 20, "load " + AlchemyPills.load(player));
        int chakraBefore = PlayerSkillData.getChakra(player);
        PlayerSkillData.consumeChakra(player, PlayerSkillData.getChakra(player) / 2);
        int low = PlayerSkillData.getChakra(player);
        eat(player, AlchemyPills.Kind.CHAKRA, 60);
        check("chakra_pill", PlayerSkillData.getChakra(player) > low, "chakra " + low + " -> " + PlayerSkillData.getChakra(player) + " (was " + chakraBefore + ")");
        eat(player, AlchemyPills.Kind.SOLDIER, 60);
        check("soldier_pill", player.hasEffect(MobEffects.SATURATION), "saturation " + player.hasEffect(MobEffects.SATURATION));
        player.setSecondsOnFire(5);
        eat(player, AlchemyPills.Kind.COLD_BLOOD, 60);
        check("cold_blood", player.hasEffect(MobEffects.FIRE_RESISTANCE) && !player.isOnFire(), "fire resistance, fire out");
        AlchemyPills.setLoad(player, 0);
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        eat(player, AlchemyPills.Kind.ANTIDOTE, 60);
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        check("antidote", !player.hasEffect(MobEffects.POISON), "poison gone and kept off");
        eat(player, AlchemyPills.Kind.NIGHT_EYE, 60);
        check("night_eye", player.hasEffect(MobEffects.NIGHT_VISION), "night vision");
        eat(player, AlchemyPills.Kind.WIND_STEP, 60);
        check("wind_step", player.hasEffect(MobEffects.MOVEMENT_SPEED) && player.hasEffect(MobEffects.JUMP), "speed and jump");
        AlchemyPills.setLoad(player, 0);
        eat(player, AlchemyPills.Kind.THREE_COLOR, 60);
        check("three_color", player.hasEffect(MobEffects.DAMAGE_BOOST) && player.getPersistentData().getLong(AlchemyPills.CRASH_AT) > 0, "strength now, a crash set");
        player.getPersistentData().putLong(AlchemyPills.CRASH_AT, player.level().getGameTime() + 25);   // the crash itself, in a second
        // overdose: a full body refuses the next pill
        AlchemyPills.setLoad(player, 120);
        player.removeEffect(MobEffects.POISON);
        player.getPersistentData().remove(AlchemyPills.ANTIDOTE_UNTIL);
        eat(player, AlchemyPills.Kind.BLOOD, 60);
        check("overdose", player.hasEffect(MobEffects.POISON), "poisoned at load 120");
        AlchemyPills.setLoad(player, 0);
        player.removeAllEffects();
        // the Mystery Bottle, drunk
        ItemStack bottle = new ItemStack(ModItems.MYSTERY_BOTTLE.get());
        bottle.getOrCreateTag().putString("Hidden", AlchemyPills.Kind.NIGHT_EYE.key);
        player.setItemInHand(InteractionHand.MAIN_HAND, bottle);
        bottle.finishUsingItem(player.level(), player);
        check("mystery_bottle_drunk", player.hasEffect(MobEffects.NIGHT_VISION), "it was Night Eye");
        // poison on a blade in the other hand
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        player.setItemInHand(InteractionHand.OFF_HAND, sword);
        ItemStack poison = AlchemyPills.Kind.WEAPON_POISON.stack(60);
        player.setItemInHand(InteractionHand.MAIN_HAND, poison);
        poison.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        check("weapon_poison_coat", sword.hasTag() && sword.getTag().getInt(AlchemyPills.POISON_TAG) == 6, "blows " + (sword.hasTag() ? sword.getTag().getInt(AlchemyPills.POISON_TAG) : 0));
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        // a salve rubbed on someone else (a pig stands in)
        Pig pig = EntityType.PIG.create(player.level());
        pig.moveTo(at(2, 2).getCenter());
        player.level().addFreshEntity(pig);
        pig.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        ItemStack salve = AlchemyPills.Kind.HEALING_SALVE.stack(60);
        player.setItemInHand(InteractionHand.MAIN_HAND, salve);
        salve.getItem().interactLivingEntity(salve, player, pig, InteractionHand.MAIN_HAND);
        check("salve_on_other", !pig.hasEffect(MobEffects.POISON) && pig.hasEffect(MobEffects.REGENERATION), "poison off, mending");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    public static void crash(MinecraftServer server) {
        ServerPlayer player = player(server);
        check("three_color_crash", player.hasEffect(MobEffects.WEAKNESS) && player.getPersistentData().getLong(AlchemyPills.CRASH_AT) == 0, "weakness after");
        player.removeAllEffects();
    }

    // ---------------------------------------------------------------- 3. tables both ways, the Cold Cabinet and the Drying Rack by hand, recipes

    public static void blocks(MinecraftServer server) {
        ServerPlayer player = player(server);
        ServerLevel level = player.serverLevel();
        Direction[] facings = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        for (int i = 0; i < 4; i++) {
            level.setBlock(at(-3 + i * 2, 0), ModBlocks.ALCHEMY_TABLE.get().defaultBlockState().setValue(AlchemyTableBlock.FACING, facings[i]), 3);
        }
        check("table_facings", level.getBlockState(at(3, 0)).getValue(AlchemyTableBlock.FACING) == Direction.WEST, "four tables, four ways (see picture)");
        // the Cold Cabinet: in through its screen, out with Shift
        BlockPos cabinet = at(-4, 3);
        level.setBlock(cabinet, ModBlocks.LAB.get(AlchemyLab.Module.COLD_CABINET).get().defaultBlockState(), 3);
        BlockHitResult hit = new BlockHitResult(cabinet.getCenter(), Direction.NORTH, cabinet, false);
        level.getBlockState(cabinet).use(level, player, InteractionHand.MAIN_HAND, hit);
        boolean open = player.containerMenu instanceof net.minecraft.world.inventory.DispenserMenu;
        ItemStack tube = AlchemyItems.BloodSampleItem.of(ShinobiClan.UZUMAKI, "Test", 90, false);
        AlchemyItems.BloodSampleItem.stamp(tube, level.getGameTime() - 2 * 24000L);
        if (open) {
            player.containerMenu.getSlot(0).set(tube);
            boolean frozen = player.containerMenu.getSlot(0).getItem().getTag().contains("FrozenAt");
            player.containerMenu.quickMoveStack(player, 0);
            frozenSlot = -1;
            for (int i = 0; i < player.getInventory().items.size(); i++) {
                if (player.getInventory().items.get(i).getItem() instanceof AlchemyItems.BloodSampleItem) frozenSlot = i;
            }
            check("cold_cabinet_in", frozen, "a tube put in is frozen");
            check("cold_cabinet_shift_out", frozenSlot >= 0, "shift-clicked into the bag");
        } else {
            check("cold_cabinet_open", false, "the cabinet did not open");
        }
        player.closeContainer();
        // the Drying Rack: hang a herb by hand, take it back dried
        BlockPos rack = at(-2, 3);
        level.setBlock(rack, ModBlocks.LAB.get(AlchemyLab.Module.DRYING_RACK).get().defaultBlockState(), 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.HERBS.get(AlchemyHerbs.Herb.MOONFLOWER).get(), 2));
        level.getBlockState(rack).use(level, player, InteractionHand.MAIN_HAND, new BlockHitResult(rack.getCenter(), Direction.NORTH, rack, false));
        boolean hung = level.getBlockState(rack).getValue(AlchemyLab.DryingRackBlock.HANGING) == 1;
        if (level.getBlockEntity(rack) instanceof AlchemyLab.DryingRackEntity entity) {
            entity.age(AlchemyLab.DryingRackBlock.DRYING_TICKS);
            entity.refresh();
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        level.getBlockState(rack).use(level, player, InteractionHand.MAIN_HAND, new BlockHitResult(rack.getCenter(), Direction.NORTH, rack, false));
        boolean gotDry = false;
        for (ItemStack stack : player.getInventory().items) gotDry |= AlchemyLab.isDried(stack);
        check("drying_rack_by_hand", hung && gotDry, "hung " + hung + ", dried one back " + gotDry);
        // the crafting recipes of the laboratory and the board
        var recipes = server.getRecipeManager();
        for (String key : List.of("distiller", "cold_cabinet", "pill_press", "drying_rack", "jar_shelf", "alchemy_board")) {
            var recipe = recipes.byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, key));
            boolean ok = recipe.isPresent() && net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(
                    recipe.get().getResultItem(server.registryAccess()).getItem()).getPath().equals(key);
            check("recipe_" + key, ok, ok ? "found, makes it" : "missing");
        }
    }

    /** A second later: the shift-clicked tube has been thawed in the bag. */
    public static void thawed(MinecraftServer server) {
        ServerPlayer player = player(server);
        ItemStack tube = frozenSlot >= 0 ? player.getInventory().items.get(frozenSlot) : ItemStack.EMPTY;
        check("cold_cabinet_thawed_in_bag", tube.hasTag() && !tube.getTag().contains("FrozenAt"), "FrozenAt gone");
    }

    // ---------------------------------------------------------------- 4. throwing

    public static void throwPills(MinecraftServer server) {
        ServerPlayer player = player(server);
        player.teleportTo(player.serverLevel(), base.getX() + 0.5, base.getY(), base.getZ() - 6.5, 0, 20);   // facing south, over the floor
        ItemStack smoke = AlchemyPills.Kind.SMOKE_BOMB.stack(60);
        player.setItemInHand(InteractionHand.MAIN_HAND, smoke);
        smoke.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        suppressTarget = EntityType.PIG.create(player.level());
        suppressTarget.moveTo(base.getX() + 4.5, base.getY(), base.getZ() - 5.5);
        suppressTarget.setNoAi(true);
        player.level().addFreshEntity(suppressTarget);
        boolean flying = !player.level().getEntitiesOfClass(AlchemyThrown.ThrownPillEntity.class, new AABB(player.blockPosition()).inflate(6)).isEmpty();
        check("throw_smoke_flies", flying, "a thrown pill in the air");
    }

    public static void throwSuppressor(MinecraftServer server) {
        ServerPlayer player = player(server);
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, suppressTarget.position().add(0, 0.5, 0));
        player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        ItemStack dust = AlchemyPills.Kind.SUPPRESSOR.stack(60);
        player.setItemInHand(InteractionHand.MAIN_HAND, dust);
        dust.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
    }

    public static void thrownLanded(MinecraftServer server) {
        ServerPlayer player = player(server);
        int smoke = 0;
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-12, 0, -12), base.offset(12, 8, 12))) {
            if (player.level().getBlockState(pos).is(ModBlocks.SMOKE.get())) smoke++;
        }
        check("throw_smoke_dome", smoke > 20, smoke + " smoke blocks");
        check("throw_suppressor_hits", suppressTarget.getPersistentData().getLong("NsnChakraBlockedUntil") > player.level().getGameTime(), "the pig's chakra blocked");
    }

    // ---------------------------------------------------------------- 5. a garden left to grow (random ticks sped up)

    public static void gardenStart(MinecraftServer server) {
        ServerLevel level = server.overworld();
        gardenCentre = at(8, 8);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) level.setBlock(gardenCentre.offset(dx, -1, dz), ModBlocks.ALCHEMY_SOIL.get().defaultBlockState(), 3);
        level.setBlock(gardenCentre, ModBlocks.HERBS.get(AlchemyHerbs.Herb.WIND_GRASS).get().defaultBlockState(), 3);
        GameRules.IntegerValue rule = level.getGameRules().getRule(GameRules.RULE_RANDOMTICKING);
        tickSpeedBefore = rule.get();
        rule.set(1024, server);
    }

    public static void gardenEnd(MinecraftServer server) {
        ServerLevel level = server.overworld();
        level.getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(tickSpeedBefore, server);
        int grown = 0;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (level.getBlockState(gardenCentre.offset(dx, 0, dz)).is(ModBlocks.HERBS.get(AlchemyHerbs.Herb.WIND_GRASS).get())) grown++;
        }
        check("garden_spreads_by_itself", grown > 1, grown + " Wind Grass on 25 soil after 5 s of fast random ticks");
    }

    // ---------------------------------------------------------------- 6. enemies: pills in a fight, Kabuto's fragment, the wandering trader

    public static void enemies(MinecraftServer server) {
        ServerPlayer player = player(server);
        ServerLevel level = player.serverLevel();
        int ate = 0, halfPills = 0, checked = 0;
        for (int i = 0; i < 20; i++) {
            NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(level);
            npc.setVariant(NarutoNpcVariant.KABUTO);
            npc.moveTo(base.getX() - 8 + i, base.getY(), base.getZ() + 9);
            npc.setNoAi(true);
            level.addFreshEntity(npc);
            npc.setHealth(npc.getMaxHealth() * 0.4F);
            npc.hurt(player.damageSources().playerAttack(player), npc.getMaxHealth() * 0.15F);
            if (npc.getPersistentData().getBoolean("NsnPillChecked")) checked++;
            if (npc.getPersistentData().getBoolean("NsnAtePill")) {
                ate++;
                npc.kill();
            }
        }
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(20))) {
            ItemStack stack = drop.getItem();
            if (stack.getItem() instanceof AlchemyPills.PillItem pill && pill.kind == AlchemyPills.Kind.BLOOD && AlchemyItems.purity(stack) == 35) halfPills++;
        }
        check("enemy_chews_pill", ate >= 1 && ate <= 16, ate + " of 20 Kabuto chewed a pill (" + checked + " were brought under a third; 35% each)");
        check("enemy_half_pill_drop", halfPills == ate, halfPills + " half pills dropped by the " + ate + " who ate");
        // Kabuto always carries a Lost Recipe fragment
        int fragments = 0;
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(20))) if (drop.getItem().is(ModItems.LOST_RECIPE_FRAGMENT.get())) fragments++;
        check("kabuto_fragment", ate == 0 || fragments >= ate, fragments + " fragments from " + ate + " dead Kabuto");
        for (var npc : level.getEntitiesOfClass(NarutoNpcEntity.class, new AABB(base).inflate(20))) npc.discard();
        // the wandering trader
        int herbOffers = 0;
        for (int i = 0; i < 12; i++) {
            WanderingTrader trader = EntityType.WANDERING_TRADER.create(level);
            trader.moveTo(base.getX() + 8, base.getY(), base.getZ() - 8);
            for (var offer : trader.getOffers()) {
                if (offer.getResult().getItem() instanceof net.minecraft.world.item.BlockItem block && block.getBlock() instanceof AlchemyHerbs.HerbBlock) herbOffers++;
                if (offer.getResult().is(ModItems.MYSTERY_BOTTLE.get())) herbOffers++;
            }
            trader.discard();
        }
        check("wandering_trader_sells_herbs", herbOffers > 0, herbOffers + " alchemy offers among 12 traders");
    }

    // ---------------------------------------------------------------- 7. orders: the urgent one by itself, double pay at war

    public static void urgentStart(MinecraftServer server) {
        AlchemyOrders.urgentUntil = 0;
        boolean started = AlchemyOrders.tryUrgent(server, 1.0F);
        check("urgent_order_starts", started && AlchemyOrders.urgentUntil > 0, "announced to everyone");
        AlchemyOrders.urgentUntil = server.overworld().getGameTime() + 5;   // let it run out
    }

    public static void urgentEnd(MinecraftServer server) {
        check("urgent_order_runs_out", AlchemyOrders.urgentUntil == 0, "nobody came: it ended by itself");
    }

    public static void war(MinecraftServer server) {
        ServerPlayer player = player(server);
        ShinobiVillage own = PlayerNinjaProgressData.village(player);
        if (own == null) {
            check("war_double_pay", true, "SKIPPED: the test player has no village in this world");
            return;
        }
        ShinobiVillage other = own == ShinobiVillage.values()[0] ? ShinobiVillage.values()[1] : ShinobiVillage.values()[0];
        VillageDiplomacyData diplomacy = VillageDiplomacyData.get(player.serverLevel());
        VillageRelation before = diplomacy.relation(own, other);
        diplomacy.setRelation(own, other, VillageRelation.WAR);
        BlockPos board = at(4, 3);
        player.level().setBlock(board, ModBlocks.ALCHEMY_BOARD.get().defaultBlockState(), 3);
        AlchemyOrders.Order order = AlchemyOrders.orders(board, AlchemyOrders.day(player.level())).get(0);
        player.getInventory().clearContent();
        ItemStack pills = order.kind().stack(97);
        pills.setCount(order.count());
        player.getInventory().add(pills);
        AlchemyOrders.deliver(player, board);
        int ryo = 0;
        for (ItemStack stack : player.getInventory().items) if (stack.is(ModItems.RYO.get())) ryo += stack.getCount();
        check("war_double_pay", ryo == order.ryo() * 2, ryo + " ryo for an order of " + order.ryo() + " while " + own.key() + " is at war");
        diplomacy.setRelation(own, other, before);
        player.getInventory().clearContent();
    }

    // ---------------------------------------------------------------- 8. the Life Tree mends, then withers

    public static void lifeTree(MinecraftServer server) {
        ServerPlayer player = player(server);
        ServerLevel level = player.serverLevel();
        BlockPos tree = player.blockPosition().relative(Direction.SOUTH, 2);
        level.setBlock(tree.below(), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
        level.setBlock(tree, ModBlocks.LIFE_TREE.get().defaultBlockState(), 3);
        player.removeAllEffects();
        AlchemyLegends.LifeTreeBlock block = (AlchemyLegends.LifeTreeBlock) ModBlocks.LIFE_TREE.get();
        block.tick(level.getBlockState(tree), level, tree, level.random);
        check("life_tree_mends", player.hasEffect(MobEffects.REGENERATION), "regeneration near it");
        level.setBlock(tree, level.getBlockState(tree).setValue(AlchemyLegends.LifeTreeBlock.AGE, 15), 3);
        int pulses = 0;
        while (level.getBlockState(tree).is(block) && pulses < 2000) {
            block.tick(level.getBlockState(tree), level, tree, level.random);
            pulses++;
        }
        check("life_tree_withers", level.getBlockState(tree).is(Blocks.DEAD_BUSH), "a dead bush after " + pulses + " pulses at its last age");
    }

    // ---------------------------------------------------------------- 9. mutations felt (in survival)

    private static float baseArmor;

    public static void mutationsStart(MinecraftServer server) {
        ServerPlayer player = player(server);
        player.setGameMode(GameType.SURVIVAL);
        player.setHealth(player.getMaxHealth());
        baseArmor = (float) player.getAttributeValue(Attributes.ARMOR);
        AlchemyMutations.set(player, AlchemyMutations.Mutation.STONE_SKIN, 2);
        AlchemyMutations.set(player, AlchemyMutations.Mutation.SNAKE_EYE, 1);
    }

    public static void mutationsCheck(MinecraftServer server) {
        ServerPlayer player = player(server);
        ServerLevel level = player.serverLevel();
        check("stone_skin_armor", Math.abs(player.getAttributeValue(Attributes.ARMOR) - baseArmor - 4) < 0.01, "armour " + baseArmor + " -> " + player.getAttributeValue(Attributes.ARMOR));
        check("stone_skin_slow", player.getAttribute(Attributes.MOVEMENT_SPEED).getModifiers().stream().anyMatch(m -> m.getName().equals("nsn stone skin")), "speed modifier on");
        check("snake_eye_sees", player.hasEffect(MobEffects.NIGHT_VISION), "night vision");
        // Crimson Veins: a harder blow
        var a = EntityType.RAVAGER.create(level);   // a hundred health: the blow is measured, not a kill
        var b = EntityType.RAVAGER.create(level);
        a.setNoAi(true);
        b.setNoAi(true);
        a.moveTo(at(-6, -3).getCenter());
        b.moveTo(at(-6, -7).getCenter());
        level.addFreshEntity(a);
        level.addFreshEntity(b);
        a.hurt(player.damageSources().playerAttack(player), 4.0F);
        AlchemyMutations.set(player, AlchemyMutations.Mutation.CRIMSON_VEINS, 3);
        b.hurt(player.damageSources().playerAttack(player), 4.0F);
        float plain = a.getMaxHealth() - a.getHealth(), veins = b.getMaxHealth() - b.getHealth();
        check("crimson_veins_harder", veins > plain + 1.0F, "blow " + plain + " -> " + veins);
        // Bone Spikes: a zombie that hits gets hurt
        AlchemyMutations.set(player, AlchemyMutations.Mutation.BONE_SPIKES, 3);
        Zombie zombie = EntityType.ZOMBIE.create(level);
        zombie.moveTo(player.position().add(1, 0, 0));
        zombie.setNoAi(true);
        level.addFreshEntity(zombie);
        float zombieBefore = zombie.getHealth();
        player.hurt(player.damageSources().mobAttack(zombie), 2.0F);
        check("bone_spikes_hurt_back", zombie.getHealth() <= zombieBefore - 3.0F, "zombie " + zombieBefore + " -> " + zombie.getHealth());
        // Unstable Chakra: now and then a jutsu fizzles
        AlchemyMutations.set(player, AlchemyMutations.Mutation.UNSTABLE_CHAKRA, 3);
        int fizzled = 0;
        for (int i = 0; i < 300; i++) {
            PlayerSkillData.restoreChakra(player, 1000);
            if (!PlayerSkillData.consumeChakra(player, 1)) fizzled++;
        }
        check("unstable_chakra_fizzles", fizzled > 10 && fizzled < 90, fizzled + " of 300 fizzled (12% expected)");
        // Silent Blood: unseen from afar, slow to heal
        AlchemyMutations.set(player, AlchemyMutations.Mutation.SILENT_BLOOD, 2);
        Zombie far = EntityType.ZOMBIE.create(level), near = EntityType.ZOMBIE.create(level);
        far.moveTo(player.position().add(0, 0, 11));
        near.moveTo(player.position().add(0, 0, 3));
        level.addFreshEntity(far);
        level.addFreshEntity(near);
        far.setTarget(player);
        near.setTarget(player);
        check("silent_blood_unseen", far.getTarget() == null && near.getTarget() == player, "far zombie lost you, near one sees you");
        player.setHealth(10.0F);
        player.heal(4.0F);
        check("silent_blood_slow_heal", Math.abs(player.getHealth() - 12.0F) < 0.01F, "heal 4 gave " + (player.getHealth() - 10.0F));
        for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(base).inflate(20))) e.discard();
    }

    /** Leaves the mutations on for the pictures, then takes them off. */
    public static void mutationsEnd(MinecraftServer server) {
        ServerPlayer player = player(server);
        for (AlchemyMutations.Mutation m : AlchemyMutations.Mutation.values()) AlchemyMutations.set(player, m, 0);
        player.setGameMode(GameType.CREATIVE);
        player.removeAllEffects();
        player.setHealth(player.getMaxHealth());
    }

    // ---------------------------------------------------------------- 10. a kekkei genkai serum injected

    public static void serum(MinecraftServer server) {
        ServerPlayer player = player(server);
        int loadBefore = GeneticData.load(player);
        // one this player does not have yet (the test character may own the Sharingan already)
        AlchemyItems.SerumKind kind = null;
        for (var pair : List.of(java.util.Map.entry(AlchemyItems.SerumKind.SHARINGAN, KekkeiGenkai.SHARINGAN),
                java.util.Map.entry(AlchemyItems.SerumKind.MOKUTON, KekkeiGenkai.MOKUTON), java.util.Map.entry(AlchemyItems.SerumKind.RINNEGAN, KekkeiGenkai.RINNEGAN))) {
            if (kind == null && !PlayerShinobiData.hasKekkeiGenkai(player, pair.getValue())) kind = pair.getKey();
        }
        ItemStack owned = AlchemyItems.DnaSerumItem.of(AlchemyItems.SerumKind.SHARINGAN, ShinobiClan.UCHIHA, 95);
        if (PlayerShinobiData.hasKekkeiGenkai(player, KekkeiGenkai.SHARINGAN)) {
            check("kekkei_serum_refused_when_owned", !AlchemyItems.DnaSerumItem.inject(player, player, owned) && owned.getCount() == 1, "an owned Sharingan is refused, the serum kept");
        }
        if (kind == null) {
            check("kekkei_serum_injected", true, "SKIPPED: the test player owns all three already");
            return;
        }
        ItemStack serum = AlchemyItems.DnaSerumItem.of(kind, kind == AlchemyItems.SerumKind.MOKUTON ? ShinobiClan.SENJU : ShinobiClan.UCHIHA, 95);
        boolean spent = AlchemyItems.DnaSerumItem.inject(player, player, serum);
        check("kekkei_serum_injected", spent && GeneticData.load(player) > loadBefore, kind + " spent " + spent + ", load " + loadBefore + " -> " + GeneticData.load(player));
    }

    // ---------------------------------------------------------------- 11. the stirring game, played from the screen

    public static void flowTable(MinecraftServer server) {
        HerbSelfTest.table(server, Items.BREAD, Items.WHEAT);
    }

    public static void flowResult(MinecraftServer server) {
        ServerPlayer player = player(server);
        if (player.containerMenu instanceof AlchemyTableBlock.Menu menu) {
            ItemStack out = menu.getSlot(AlchemyTableBlock.Menu.OUTPUT).getItem();
            int purity = AlchemyItems.purity(out);
            check("stirring_game_played", !out.isEmpty() && purity > AlchemyPills.BASE_PURITY, "Soldier Pill purity " + purity + " (60 plain, 80 with three perfect strokes)");
        } else {
            check("stirring_game_played", false, "the table is not open");
        }
        player.closeContainer();
    }

    public static void summary() {
        DevSelfTest.say("herbcheck: " + passed + " passed, " + failed + " failed");
    }

    // ---------------------------------------------------------------- mode "serum": the three kekkei serums into a new character

    public static void serumFresh(MinecraftServer server) {
        passed = failed = 0;
        ServerPlayer player = player(server);
        server.overworld().setDayTime(6000);
        player.setGameMode(GameType.CREATIVE);
        check("serum_new_character", PlayerShinobiData.getKekkeiGenkai(player).isEmpty(),
                "clans " + PlayerShinobiData.getClans(player) + ", kekkei " + PlayerShinobiData.getKekkeiGenkai(player)
                        + ", resistance " + GeneticData.resistance(player) + ", load " + GeneticData.load(player));
        // a seasoned shinobi otherwise (resistance untouched), so only the kekkei can stand between it and the jutsu
        for (SkillType skill : SkillType.values()) {
            if (skill != SkillType.GENETIC_RESISTANCE) PlayerSkillData.setLevel(player, skill, PlayerSkillData.maximum(player, skill));
        }
        PlayerShinobiData.setJutsuPoints(player, 100000);
    }

    /** The serum into oneself on a clean body; a rejection is cleaned up and tried again, ten times at most. */
    private static int take(ServerPlayer player, AlchemyItems.SerumKind kind, ShinobiClan clan, KekkeiGenkai kekkei) {
        DevSelfTest.say("serum: " + kind + " with load " + GeneticData.load(player) + " would take at "
                + Math.round(AlchemyItems.DnaSerumItem.chance(player, kind, clan, 95) * 100) + "%; tried on a clean body");
        for (int tries = 1; tries <= 10; tries++) {
            GeneticData.addLoad(player, -GeneticData.load(player));
            player.removeAllEffects();
            PlayerSkillData.restoreChakra(player, 100000);
            double chance = AlchemyItems.DnaSerumItem.chance(player, kind, clan, 95);
            boolean spent = AlchemyItems.DnaSerumItem.inject(player, player, AlchemyItems.DnaSerumItem.of(kind, clan, 95));
            DevSelfTest.say("serum: " + kind + " try " + tries + " at " + Math.round(chance * 100) + "%: spent " + spent
                    + ", taken " + PlayerShinobiData.hasKekkeiGenkai(player, kekkei));
            if (!spent || PlayerShinobiData.hasKekkeiGenkai(player, kekkei)) return tries;
        }
        return 11;
    }

    /** The kekkei's own scroll, read: the jutsu it taught, or null. */
    private static JutsuType readScroll(ServerPlayer player, KekkeiGenkai kekkei) {
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.is(ModItems.scrollFor(kekkei))) continue;
            player.setItemInHand(InteractionHand.MAIN_HAND, stack.copy());
            player.getMainHandItem().getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
            for (JutsuType jutsu : JutsuType.values()) {
                if (jutsu.requiredKekkeiGenkai() == kekkei && PlayerJutsuUnlockData.hasUnlocked(player, jutsu)) return jutsu;
            }
            return null;
        }
        return null;
    }

    public static void serumSharingan(MinecraftServer server) {
        ServerPlayer player = player(server);
        int tries = take(player, AlchemyItems.SerumKind.SHARINGAN, ShinobiClan.UCHIHA, KekkeiGenkai.SHARINGAN);
        check("serum_sharingan_taken", PlayerShinobiData.hasKekkeiGenkai(player, KekkeiGenkai.SHARINGAN), "try " + tries);
        List<String> eyes = ClanJutsuManager.eyeKeys(player);
        ClanJutsuManager.handleEyeKey(player, false);
        check("serum_sharingan_eye_opens", ClanJutsuManager.activeEyeSatisfies(player, KekkeiGenkai.SHARINGAN), "eyes it can open " + eyes);
    }

    public static void serumMokuton(MinecraftServer server) {
        ServerPlayer player = player(server);
        if (ClanJutsuManager.activeEyeSatisfies(player, KekkeiGenkai.SHARINGAN)) ClanJutsuManager.handleEyeKey(player, false);
        int tries = take(player, AlchemyItems.SerumKind.MOKUTON, ShinobiClan.SENJU, KekkeiGenkai.MOKUTON);
        check("serum_mokuton_taken", PlayerShinobiData.hasKekkeiGenkai(player, KekkeiGenkai.MOKUTON), "try " + tries);
        JutsuType learned = readScroll(player, KekkeiGenkai.MOKUTON);
        check("serum_mokuton_scroll_teaches", learned != null && learned.hasRequirements(player, false, true), "learned " + learned);
    }

    public static void serumRinnegan(MinecraftServer server) {
        ServerPlayer player = player(server);
        int tries = take(player, AlchemyItems.SerumKind.RINNEGAN, ShinobiClan.UCHIHA, KekkeiGenkai.RINNEGAN);
        check("serum_rinnegan_taken", PlayerShinobiData.hasKekkeiGenkai(player, KekkeiGenkai.RINNEGAN), "try " + tries);
        List<String> eyes = ClanJutsuManager.eyeKeys(player);
        for (int i = 0; i < 8 && !ClanJutsuManager.isRinneganActive(player); i++) {
            PlayerSkillData.restoreChakra(player, 100000);
            ClanJutsuManager.handleEyeKey(player, true);    // the next eye picked
            ClanJutsuManager.handleEyeKey(player, false);   // opened
            if (!ClanJutsuManager.isRinneganActive(player)) ClanJutsuManager.handleEyeKey(player, false);
        }
        check("serum_rinnegan_eye_opens", ClanJutsuManager.isRinneganActive(player),
                "eyes it can open " + eyes + ", eternal mangekyou " + PlayerMangekyouData.hasEternal(player));
        JutsuType learned = readScroll(player, KekkeiGenkai.RINNEGAN);
        check("serum_rinnegan_scroll_teaches", learned != null && learned.hasRequirements(player, false, true), "learned " + learned);
    }

    public static void serumSummary() {
        DevSelfTest.say("serum: " + passed + " passed, " + failed + " failed");
    }
}
