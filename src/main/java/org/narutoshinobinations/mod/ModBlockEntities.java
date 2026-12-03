package org.narutoshinobinations.mod;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, NarutoShinobiNationsMod.MOD_ID);

    public static final RegistryObject<BlockEntityType<HyotonFrostBlock.Snapshot>> HYOTON_FROST = BLOCK_ENTITIES.register(
            "hyoton_frost", () -> BlockEntityType.Builder.of(HyotonFrostBlock.Snapshot::new, ModBlocks.HYOTON_FROST.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<VillageDepotBlockEntity>> VILLAGE_DEPOT = BLOCK_ENTITIES.register(
            "village_depot", () -> BlockEntityType.Builder.of(VillageDepotBlockEntity::new, ModBlocks.VILLAGE_DEPOT.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<WorkSiteBlock.Entity>> WORK_SITE = BLOCK_ENTITIES.register(
            "work_site", () -> BlockEntityType.Builder.of(WorkSiteBlock.Entity::new,
                    ModBlocks.WORK_SITES.values().stream().map(RegistryObject::get).toArray(net.minecraft.world.level.block.Block[]::new)).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<AlchemyLab.ColdCabinetEntity>> COLD_CABINET = BLOCK_ENTITIES.register(
            "cold_cabinet", () -> BlockEntityType.Builder.of(AlchemyLab.ColdCabinetEntity::new, ModBlocks.LAB.get(AlchemyLab.Module.COLD_CABINET).get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<AlchemyLab.DryingRackEntity>> DRYING_RACK = BLOCK_ENTITIES.register(
            "drying_rack", () -> BlockEntityType.Builder.of(AlchemyLab.DryingRackEntity::new, ModBlocks.LAB.get(AlchemyLab.Module.DRYING_RACK).get()).build(null));

    private ModBlockEntities() {
    }
}
