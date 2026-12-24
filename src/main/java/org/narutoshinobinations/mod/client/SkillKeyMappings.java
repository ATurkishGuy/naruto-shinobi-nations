package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class SkillKeyMappings {
    // GLFW uses US physical key positions: Turkish Q dotted i is the apostrophe key.
    public static final KeyMapping OPEN_ADMIN_PANEL = new KeyMapping(
            "key.naruto_shinobi_nations.open_admin_panel",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_APOSTROPHE,
            "key.categories.naruto_shinobi_nations"
    );

    public static final KeyMapping OPEN_SKILLS = new KeyMapping(
            "key.naruto_shinobi_nations.open_skills",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            "key.categories.naruto_shinobi_nations"
    );

    public static final KeyMapping PREVIOUS_JUTSU_SLOT = new KeyMapping(
            "key.naruto_shinobi_nations.previous_jutsu_slot",
            InputConstants.Type.MOUSE,
            GLFW.GLFW_MOUSE_BUTTON_4,
            "key.categories.naruto_shinobi_nations"
    );

    public static final KeyMapping NEXT_JUTSU_SLOT = new KeyMapping(
            "key.naruto_shinobi_nations.next_jutsu_slot",
            InputConstants.Type.MOUSE,
            GLFW.GLFW_MOUSE_BUTTON_5,
            "key.categories.naruto_shinobi_nations"
    );

    public static final KeyMapping EYE_ACTION = new KeyMapping(
            "key.naruto_shinobi_nations.eye_action",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_O,
            "key.categories.naruto_shinobi_nations"
    );

    /** N: the village workforce screen (workers, jobs, storage). */
    public static final KeyMapping WORKFORCE = new KeyMapping(
            "key.naruto_shinobi_nations.workforce",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_N,
            "key.categories.naruto_shinobi_nations"
    );
    public static final KeyMapping EYE_ALIGNMENT = new KeyMapping(
            "key.naruto_shinobi_nations.eye_alignment",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_BRACKET,
            "key.categories.naruto_shinobi_nations"
    );

    public static final KeyMapping CHAKRA_WALK = new KeyMapping(
            "key.naruto_shinobi_nations.chakra_walk",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            "key.categories.naruto_shinobi_nations"
    );

    public static final KeyMapping OPEN_SQUAD_COMMAND = new KeyMapping(
            "key.naruto_shinobi_nations.open_squad_command",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            "key.categories.naruto_shinobi_nations"
    );

    public static final KeyMapping SUSANOO = new KeyMapping(
            "key.naruto_shinobi_nations.susanoo",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            "key.categories.naruto_shinobi_nations"
    );

    /*
     * Held keys: hold one and press a number. Only the held key can be changed in Controls; the numbers stay
     * 1-9/0 (squad orders 1-7, Flying Raijin marks 1-0, Six Paths orbs 1-6).
     */
    public static final KeyMapping SQUAD_ORDERS = new KeyMapping(
            "key.naruto_shinobi_nations.squad_orders",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Z,
            "key.categories.naruto_shinobi_nations"
    );

    public static final KeyMapping FLYING_RAIJIN = new KeyMapping(
            "key.naruto_shinobi_nations.flying_raijin",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_X,
            "key.categories.naruto_shinobi_nations"
    );

    /** Six Paths (controlled Juubi form): hold + 1-6 sends an orb; with Shift/Ctrl, the other orb actions. */
    public static final KeyMapping SIX_PATHS = new KeyMapping(
            "key.naruto_shinobi_nations.six_paths",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_J,
            "key.categories.naruto_shinobi_nations"
    );

    /** True while the key bound to this mapping is physically held, whatever screen code ran before. */
    /** The self-test holds a combo key this way (GLFW cannot be told a key is down). */
    public static KeyMapping testHeld;

    public static boolean held(KeyMapping mapping) {
        if (mapping == testHeld) return true;
        InputConstants.Key key = mapping.getKey();
        if (key.getValue() == InputConstants.UNKNOWN.getValue() || !mapping.getKeyModifier().isActive(mapping.getKeyConflictContext())) return false;   // Ctrl+K is not K
        long window = net.minecraft.client.Minecraft.getInstance().getWindow().getWindow();
        return key.getType() == InputConstants.Type.MOUSE
                ? GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS
                : key.getType() == InputConstants.Type.KEYSYM && InputConstants.isKeyDown(window, key.getValue());
    }

    /**
     * The combo keys (user, 3 Dec 2026: "a separate combo key section in Controls, these as defaults, changeable"): held
     * while hitting they pick the special combos (ClientAnimeJump.special). Read as raw key state, and they conflict with
     * nothing, so sharing Ctrl/Shift with sprint and sneak neither steals those keys nor shows red in Controls.
     */
    private static final String COMBO_CATEGORY = "key.categories.naruto_shinobi_nations.combo";
    private static final net.minecraftforge.client.settings.IKeyConflictContext NO_CONFLICT = new net.minecraftforge.client.settings.IKeyConflictContext() {
        @Override public boolean isActive() { return net.minecraft.client.Minecraft.getInstance().screen == null; }
        @Override public boolean conflicts(net.minecraftforge.client.settings.IKeyConflictContext other) { return false; }
    };
    public static final KeyMapping COMBO_DASH = new KeyMapping("key.naruto_shinobi_nations.combo_dash", NO_CONFLICT,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_CONTROL, COMBO_CATEGORY);
    public static final KeyMapping COMBO_LOW = new KeyMapping("key.naruto_shinobi_nations.combo_low", NO_CONFLICT,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_SHIFT, COMBO_CATEGORY);
    public static final KeyMapping COMBO_ART = new KeyMapping("key.naruto_shinobi_nations.combo_art", NO_CONFLICT,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, COMBO_CATEGORY);

    /** True if this keyboard key is the one bound to the mapping. */
    public static boolean isBoundTo(KeyMapping mapping, int keyCode) {
        return mapping.getKey().getType() == InputConstants.Type.KEYSYM && mapping.getKey().getValue() == keyCode;
    }

    /** Sage Mode: hold still to gather natural energy, tap to open or close (PLAN_SENJUTSU.md 4a). */
    public static final KeyMapping SAGE = new KeyMapping(
            "key.naruto_shinobi_nations.sage_mode",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Y,
            "key.categories.naruto_shinobi_nations"
    );

    /** Shintenshin: back to your own body from the one you hold, or call the spirit back. */
    public static final KeyMapping YAMANAKA_RETURN = new KeyMapping(
            "key.naruto_shinobi_nations.yamanaka_return",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            "key.categories.naruto_shinobi_nations"
    );
}
