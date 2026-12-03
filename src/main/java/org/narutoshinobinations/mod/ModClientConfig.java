package org.narutoshinobinations.mod;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ModClientConfig {
    public enum EffectQuality {
        LOW,
        MEDIUM,
        HIGH
    }

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.EnumValue<EffectQuality> EFFECT_QUALITY;
    public static final ForgeConfigSpec.BooleanValue SCREEN_SHAKE;
    public static final ForgeConfigSpec.IntValue EYE_OFFSET_X;
    public static final ForgeConfigSpec.IntValue EYE_OFFSET_Y;
    public static final ForgeConfigSpec.IntValue EYE_SIZE_STEPS;
    public static final ForgeConfigSpec.BooleanValue WALL_CAMERA_ROTATION;
    /** The Animations settings (user, 3 Dec 2026): the anime jump, the combo poses, and which combo styles may come up. */
    public static final ForgeConfigSpec.BooleanValue ANIME_JUMP;
    public static final ForgeConfigSpec.BooleanValue COMBO_ANIMATION;
    public static final ForgeConfigSpec.IntValue COMBO_SETS;
    public static final ForgeConfigSpec.BooleanValue COMBO_FX;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("visual_accessibility");
        EFFECT_QUALITY = builder
                .comment("Particle density for clan jutsus: LOW, MEDIUM, or HIGH.")
                .defineEnum("effect_quality", EffectQuality.MEDIUM);
        SCREEN_SHAKE = builder
                .comment("Enable brief camera shake for heavy impacts and ultimates.")
                .define("screen_shake", true);
        builder.pop();
        builder.push("dojutsu_eyes");
        EYE_OFFSET_X = builder
                .comment("Horizontal eye texture offset in quarter-pixel steps.")
                .defineInRange("horizontal_offset", 0, -24, 24);
        EYE_OFFSET_Y = builder
                .comment("Vertical eye texture offset in quarter-pixel steps.")
                .defineInRange("vertical_offset", 0, -24, 24);
        EYE_SIZE_STEPS = builder
                .comment("Eye texture size adjustment in quarter-pixel steps.")
                .defineInRange("size_adjustment", 0, -6, 24);
        builder.pop();
        builder.push("chakra_walk");
        WALL_CAMERA_ROTATION = builder
                .comment("Rotate the camera so a chakra-walk wall appears as the ground.")
                .define("wall_camera_rotation", true);
        builder.pop();
        builder.push("animations");
        ANIME_JUMP = builder
                .comment("Sneak then jump for the anime leap.")
                .define("anime_jump", true);
        COMBO_ANIMATION = builder
                .comment("Show the bare-hand combo poses (yours and others').")
                .define("combo_animation", true);
        COMBO_SETS = builder
                .comment("Bit mask of the combo styles left on: bits 0-7 the random ones (boxer ... sky), 8-17 the Shift/Ctrl/Alt/air specials.")
                .defineInRange("combo_sets", MeleeCombo.ALL, 1, MeleeCombo.ALL);
        COMBO_FX = builder
                .comment("Draw the combo's wind swooshes and hit flashes (textures, no particles).")
                .define("combo_fx", true);
        builder.pop();
        SPEC = builder.build();
    }

    private ModClientConfig() {
    }

    public static int particleMultiplier() {
        return switch (EFFECT_QUALITY.get()) {
            case LOW -> 1;
            case MEDIUM -> 2;
            case HIGH -> 3;
        };
    }
}
