package org.narutoshinobinations.mod;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, NarutoShinobiNationsMod.MOD_ID);

    public static final RegistryObject<SoundEvent> CHAKRA_ACTIVATION = register("chakra_activation");
    public static final RegistryObject<SoundEvent> EYE_ACTIVATION = register("eye_activation");
    public static final RegistryObject<SoundEvent> SEAL_DRAW = register("seal_draw");
    public static final RegistryObject<SoundEvent> CHAKRA_CHAIN = register("chakra_chain");
    public static final RegistryObject<SoundEvent> FLAME_CAST = register("flame_cast");
    public static final RegistryObject<SoundEvent> ILLUSION_BREAK = register("illusion_break");
    public static final RegistryObject<SoundEvent> SPACE_RIFT = register("space_rift");
    public static final RegistryObject<SoundEvent> IMPACT = register("impact");
    public static final RegistryObject<SoundEvent> BLACK_FOREST_BELL = register("black_forest_bell");
    // the Seven Swords (assets-source/swords/sounds: CC0 recordings and a few made by build_sounds.py)
    public static final RegistryObject<SoundEvent> SWORD_SWING_LIGHT = register("sword.swing_light");
    public static final RegistryObject<SoundEvent> SWORD_SWING_HEAVY = register("sword.swing_heavy");
    public static final RegistryObject<SoundEvent> SWORD_HIT = register("sword.hit");
    public static final RegistryObject<SoundEvent> SWORD_DRAW = register("sword.draw");
    public static final RegistryObject<SoundEvent> SWORD_CLANG = register("sword.clang");
    public static final RegistryObject<SoundEvent> SAMEHADA_BITE = register("sword.samehada_bite");
    public static final RegistryObject<SoundEvent> SAMEHADA_GROWL = register("sword.samehada_growl");
    public static final RegistryObject<SoundEvent> KIBA_CRACKLE = register("sword.kiba_crackle");
    public static final RegistryObject<SoundEvent> MIST = register("sword.mist");
    public static final RegistryObject<SoundEvent> CHAKRA_RELEASE = register("sword.chakra_release");
    public static final RegistryObject<SoundEvent> THREAD = register("sword.thread");
    public static final RegistryObject<SoundEvent> KINSHIKI_SHOUT = register("kinshiki.shout");
    public static final RegistryObject<SoundEvent> FUSE = register("sword.fuse");
    // the Sage Realm's biome music (assets-source/music/make_sage_music.py)
    public static final RegistryObject<SoundEvent> MUSIC_SAGE_TOAD = register("music.sage_toad");
    public static final RegistryObject<SoundEvent> MUSIC_SAGE_SNAKE = register("music.sage_snake");
    public static final RegistryObject<SoundEvent> MUSIC_SAGE_SLUG = register("music.sage_slug");

    private ModSounds() {
    }

    private static RegistryObject<SoundEvent> register(String name) {
        ResourceLocation id = ResourceLocation.tryBuild(NarutoShinobiNationsMod.MOD_ID, name);
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }
}
