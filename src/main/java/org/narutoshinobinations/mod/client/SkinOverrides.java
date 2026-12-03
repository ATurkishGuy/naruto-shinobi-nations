package org.narutoshinobinations.mod.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/** A face an add-on gives a player for everyone to see (the story add-on: the Forgotten One's changed face). */
public final class SkinOverrides {
    /** Entity id -> skin (64x64 layout, any resolution, wide arms). Cleared by the add-on when the client leaves a world. */
    public static final Map<Integer, ResourceLocation> SKINS = new HashMap<>();

    private SkinOverrides() {
    }
}
