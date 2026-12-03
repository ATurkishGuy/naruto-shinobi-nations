package org.narutoshinobinations.mod;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, NarutoShinobiNationsMod.MOD_ID);

    public static final RegistryObject<Block> JUTSU_FIRE = BLOCKS.register(
            "jutsu_fire",
            () -> new JutsuFireBlock(BlockBehaviour.Properties.of()
                    .replaceable()
                    .noCollission()
                    .instabreak()
                    .lightLevel(state -> 15)
                    .sound(SoundType.WOOL)
                    .pushReaction(PushReaction.DESTROY))
    );

    public static final RegistryObject<Block> AMATERASU_FIRE = BLOCKS.register(
            "amaterasu_fire",
            () -> new AmaterasuFireBlock(BlockBehaviour.Properties.of()
                    .noCollission()
                    .noOcclusion()
                    .strength(-1.0F, 3600000.0F)
                    .lightLevel(state -> 10)
                    .sound(SoundType.WOOL)
                    .pushReaction(PushReaction.BLOCK))
    );

    /** A village at war burns down whatever it is built of (WarFireBlock): stone and sand too. */
    public static final RegistryObject<Block> WAR_FIRE = BLOCKS.register(
            "war_fire",
            () -> new WarFireBlock(BlockBehaviour.Properties.of()
                    .replaceable()
                    .noCollission()
                    .noOcclusion()
                    .instabreak()
                    .noLootTable()
                    .lightLevel(state -> 15)
                    .sound(SoundType.WOOL)
                    .pushReaction(PushReaction.DESTROY))
    );

    public static final RegistryObject<Block> HYOTON_FROST = BLOCKS.register(
            "hyoton_frost",
            () -> new HyotonFrostBlock(BlockBehaviour.Properties.of()
                    .strength(-1.0F, 3600000.0F)
                    .friction(0.89F)
                    .sound(SoundType.GLASS)
                    .noLootTable()
                    .pushReaction(PushReaction.BLOCK))
    );

    public static final RegistryObject<Block> JUTSU_WATER = BLOCKS.register(
            "jutsu_water",
            () -> new JutsuWaterBlock(BlockBehaviour.Properties.of()
                    .replaceable()
                    .noCollission()
                    .noOcclusion()
                    .strength(100.0F)
                    .sound(SoundType.WET_GRASS)
                    .pushReaction(PushReaction.DESTROY))
    );

    public static final RegistryObject<Block> ANCIENT_TERRACE_STONE = BLOCKS.register(
            "ancient_terrace_stone",
            () -> new Block(BlockBehaviour.Properties.of()
                    .strength(2.5F, 7.0F)
                    .sound(SoundType.STONE)
                    .pushReaction(PushReaction.NORMAL))
    );

    /** Village depot chest: real storage on the village's land (see VillageDepotBlock). */
    public static final RegistryObject<Block> VILLAGE_DEPOT = BLOCKS.register(
            "village_depot",
            () -> new VillageDepotBlock(BlockBehaviour.Properties.of()
                    .strength(2.5F, 3600000.0F)
                    .sound(SoundType.WOOD)
                    .pushReaction(PushReaction.BLOCK))
    );

    /** Alchemy Table (PLAN_SIMYA_DNA.md). */
    public static final RegistryObject<Block> ALCHEMY_TABLE = BLOCKS.register(
            "alchemy_table",
            () -> new AlchemyTableBlock(BlockBehaviour.Properties.of().strength(2.5F).sound(SoundType.WOOD).noOcclusion()
                    .lightLevel(state -> state.getValue(AlchemyTableBlock.BREWING) ? 11 : 4))
    );

    /** Bunk bed: beds that stack two or three high. */
    public static final RegistryObject<Block> BUNK_BED = BLOCKS.register(
            "bunk_bed",
            () -> new BunkBedBlock(BlockBehaviour.Properties.of()
                    .strength(0.4F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY))
    );

    /** Fuin gate: players and shinobi walk through, animals do not (ranch pens). */
    public static final RegistryObject<Block> FUIN_GATE = BLOCKS.register(
            "fuin_gate",
            () -> new FuinGateBlock(BlockBehaviour.Properties.of()
                    .strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .forceSolidOn())
    );

    /** Fuin seal for animal keeping: a ranch's fliers and leapers stay in their pens while one lies there. */
    public static final RegistryObject<Block> FUIN_SEAL = BLOCKS.register(
            "fuin_seal",
            () -> new FuinSealBlock(BlockBehaviour.Properties.of()
                    .strength(0.5F)
                    .sound(SoundType.WOOL)
                    .noOcclusion()
                    .lightLevel(state -> 4))
    );

    /** One work block a job ("work_site_farm" ...). */
    public static final java.util.Map<WorkZoneData.Job, RegistryObject<Block>> WORK_SITES = new java.util.EnumMap<>(WorkZoneData.Job.class);

    static {
        for (WorkZoneData.Job job : WorkZoneData.Job.values()) {
            WORK_SITES.put(job, BLOCKS.register("work_site_" + job.key(), () -> new WorkSiteBlock(job, BlockBehaviour.Properties.of()
                    .strength(2.0F, 6.0F).sound(SoundType.WOOD).pushReaction(PushReaction.BLOCK))));
        }
    }

    private ModBlocks() {
    }

    // ---- the Herb Way's plants and the soil they spread on (PLAN_SIMYA_FAZ4.md part 7)
    public static final RegistryObject<Block> ALCHEMY_SOIL = BLOCKS.register("alchemy_soil",
            () -> new Block(BlockBehaviour.Properties.of().strength(0.6F).sound(SoundType.ROOTED_DIRT)));
    public static final java.util.Map<AlchemyHerbs.Herb, RegistryObject<Block>> HERBS = new java.util.EnumMap<>(AlchemyHerbs.Herb.class);

    static {
        for (AlchemyHerbs.Herb herb : AlchemyHerbs.Herb.values()) {
            HERBS.put(herb, BLOCKS.register(herb.key, () -> {
                boolean crystal = herb == AlchemyHerbs.Herb.CHAKRA_CRYSTAL || herb == AlchemyHerbs.Herb.SALT_CRYSTAL;
                BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().noCollission().instabreak()
                        .sound(crystal ? SoundType.AMETHYST_CLUSTER : SoundType.GRASS).offsetType(BlockBehaviour.OffsetType.XZ)
                        .pushReaction(PushReaction.DESTROY)
                        .lightLevel(state -> state.hasProperty(AlchemyHerbs.OPEN) ? (state.getValue(AlchemyHerbs.OPEN) ? 7 : 0) : herb.light);
                return herb == AlchemyHerbs.Herb.MOONFLOWER ? new AlchemyHerbs.MoonflowerBlock(properties) : new AlchemyHerbs.HerbBlock(herb, properties);
            }));
        }
    }

    // ---- the alchemist's laboratory (PLAN_SIMYA_FAZ4.md part 8)
    public static final java.util.Map<AlchemyLab.Module, RegistryObject<Block>> LAB = new java.util.EnumMap<>(AlchemyLab.Module.class);

    static {
        for (AlchemyLab.Module module : AlchemyLab.Module.values()) {
            LAB.put(module, BLOCKS.register(module.key, () -> {
                BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().strength(2.0F).noOcclusion()
                        .sound(module == AlchemyLab.Module.DRYING_RACK || module == AlchemyLab.Module.JAR_SHELF ? SoundType.WOOD : SoundType.METAL)
                        .lightLevel(state -> module == AlchemyLab.Module.DISTILLER ? 6 : 0);
                return switch (module) {
                    case COLD_CABINET -> new AlchemyLab.ColdCabinetBlock(properties);
                    case DRYING_RACK -> new AlchemyLab.DryingRackBlock(properties);
                    default -> new AlchemyLab.ModuleBlock(module, properties);
                };
            }));
        }
    }

    // ---- the Herb Way's last phases (PLAN_SIMYA_FAZ4.md parts 6, 10, 11)
    public static final RegistryObject<Block> SMOKE = BLOCKS.register("smoke", () -> new AlchemyThrown.CloudBlock(
            BlockBehaviour.Properties.of().noCollission().noOcclusion().noLootTable().replaceable().instabreak().sound(SoundType.WOOL)
                    .pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Block> CHAKRA_DUST = BLOCKS.register("chakra_dust", () -> new AlchemyThrown.CloudBlock(
            BlockBehaviour.Properties.of().noCollission().noOcclusion().noLootTable().replaceable().instabreak().sound(SoundType.SAND)
                    .pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Block> ALCHEMY_BOARD = BLOCKS.register("alchemy_board", () -> new AlchemyOrders.BoardBlock(
            BlockBehaviour.Properties.of().strength(1.5F).sound(SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Block> LIFE_TREE = BLOCKS.register("life_tree", () -> new AlchemyLegends.LifeTreeBlock(
            BlockBehaviour.Properties.of().noCollission().instabreak().sound(SoundType.GRASS).lightLevel(state -> 10)
                    .pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ)));
}
