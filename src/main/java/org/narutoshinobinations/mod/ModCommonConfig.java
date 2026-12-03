package org.narutoshinobinations.mod;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ModCommonConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue GREAT_FIREBALL_IGNITES_BLOCKS;
    public static final ForgeConfigSpec.BooleanValue GRAVITY_PALM_BREAKS_WEAK_BLOCKS;
    public static final ForgeConfigSpec.BooleanValue ENEMIES_CAN_USE_SPACE_RIFTS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("clan_jutsu_gameplay");
        GREAT_FIREBALL_IGNITES_BLOCKS = builder
                .comment("Allow Uchiha Great Fireball to ignite nearby blocks.")
                .define("great_fireball_ignites_blocks", false);
        GRAVITY_PALM_BREAKS_WEAK_BLOCKS = builder
                .comment("Allow Otsutsuki Gravity Palm to break a limited number of weak blocks.")
                .define("gravity_palm_breaks_weak_blocks", false);
        ENEMIES_CAN_USE_SPACE_RIFTS = builder
                .comment("Allow enemy players to travel through crouch-cast Space Rift portals.")
                .define("enemies_can_use_space_rifts", false);
        builder.pop();
        SPEC = builder.build();
    }

    private ModCommonConfig() {
    }
}
