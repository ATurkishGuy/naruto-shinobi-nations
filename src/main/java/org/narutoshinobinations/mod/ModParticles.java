package org.narutoshinobinations.mod;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, NarutoShinobiNationsMod.MOD_ID);

    public static final RegistryObject<SimpleParticleType> CHAKRA_SPARK = register("chakra_spark");
    public static final RegistryObject<SimpleParticleType> RED_ILLUSION_MIST = register("red_illusion_mist");
    public static final RegistryObject<SimpleParticleType> BLUE_TENKETSU_DOT = register("blue_tenketsu_dot");
    public static final RegistryObject<SimpleParticleType> SHARINGAN_TRACE = register("sharingan_trace");
    public static final RegistryObject<SimpleParticleType> GOLDEN_SEAL_LINE = register("golden_seal_line");
    public static final RegistryObject<SimpleParticleType> CHAKRA_CHAIN_LINK = register("chakra_chain_link");
    public static final RegistryObject<SimpleParticleType> BLACK_RECEIVER_TRAIL = register("black_receiver_trail");
    public static final RegistryObject<SimpleParticleType> SPACE_RIFT_PARTICLE = register("space_rift_particle");
    public static final RegistryObject<SimpleParticleType> COSMIC_DUST = register("cosmic_dust");
    public static final RegistryObject<SimpleParticleType> SEAL_CIRCLE_PARTICLE = register("seal_circle_particle");
    public static final RegistryObject<SimpleParticleType> IMPACT_RING = register("impact_ring");
    public static final RegistryObject<SimpleParticleType> ILLUSION_GLASS_BREAK = register("illusion_glass_break");
    public static final RegistryObject<SimpleParticleType> OLIVE_LEAF = register("olive_leaf_chakra");
    public static final RegistryObject<SimpleParticleType> OLIVE_TRAIL = register("olive_leaf_trail");
    public static final RegistryObject<SimpleParticleType> OLIVE_IMPACT = register("olive_leaf_impact");
    public static final RegistryObject<SimpleParticleType> MIRAGE_HEAT = register("mirage_heat");
    public static final RegistryObject<SimpleParticleType> MIRAGE_DUST = register("mirage_dust");
    public static final RegistryObject<SimpleParticleType> JADE_SPARK = register("jade_chakra_spark");
    public static final RegistryObject<SimpleParticleType> TURK_WIND = register("turk_wind_streak");
    public static final RegistryObject<SimpleParticleType> WOLF_MARK = register("celestial_wolf_mark");
    public static final RegistryObject<SimpleParticleType> CLAN_LIGHTNING = register("clan_lightning_spark");
    public static final RegistryObject<SimpleParticleType> AVALON_MIST = register("avalon_mist");
    public static final RegistryObject<SimpleParticleType> MIST_NEEDLE = register("mist_needle");
    public static final RegistryObject<SimpleParticleType> HART_WISP = register("hart_wisp");
    public static final RegistryObject<SimpleParticleType> RESONANCE_SPARK = register("resonance_spark");
    public static final RegistryObject<SimpleParticleType> RESONANCE_RING = register("resonance_ring");
    public static final RegistryObject<SimpleParticleType> AMBER_FRAGMENT = register("amber_fragment");
    public static final RegistryObject<SimpleParticleType> FROST_MOTE = register("frost_mote");
    public static final RegistryObject<SimpleParticleType> RIMEGLASS_SHARD = register("rimeglass_shard");
    public static final RegistryObject<SimpleParticleType> AURORA_FRAGMENT = register("aurora_fragment");
    public static final RegistryObject<SimpleParticleType> MOSAIC_SPARK = register("mosaic_spark");
    public static final RegistryObject<SimpleParticleType> WIND_STREAK = register("levante_wind_streak");
    public static final RegistryObject<SimpleParticleType> PRISM_GLINT = register("prism_glint");

    private ModParticles() {
    }

    private static RegistryObject<SimpleParticleType> register(String name) {
        return PARTICLE_TYPES.register(name, () -> new SimpleParticleType(false));
    }
}
