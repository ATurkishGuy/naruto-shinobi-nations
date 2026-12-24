package org.narutoshinobinations.mod;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ModCommonConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue GREAT_FIREBALL_IGNITES_BLOCKS;
    public static final ForgeConfigSpec.BooleanValue OTSUTSUKI_BLOCK_DAMAGE;
    public static final ForgeConfigSpec.BooleanValue KAGUYA_ASH_BONES_KILL;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("clan_jutsu_gameplay");
        GREAT_FIREBALL_IGNITES_BLOCKS = builder
                .comment("Allow Uchiha Great Fireball to ignite nearby blocks.")
                .define("great_fireball_ignites_blocks", false);
        OTSUTSUKI_BLOCK_DAMAGE = builder
                .comment("Let the Ōtsutsuki's great jutsu break blocks (no drops; bedrock, block entities and protected land stay).")
                .define("otsutsuki_block_damage", true);
        KAGUYA_ASH_BONES_KILL = builder
                .comment("Kaguya's All-Killing Ash Bones turn the unarmoured to ash, armour pieces and Susanoo to dust. Off: a heavy fixed hit instead.")
                .define("kaguya_ash_bones_kill", true);
        builder.pop();
        SPEC = builder.build();
    }

    private ModCommonConfig() {
    }
}
