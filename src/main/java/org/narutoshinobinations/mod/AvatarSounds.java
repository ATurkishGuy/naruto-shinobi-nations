package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Layered vanilla + mod sounds for giant strikes: a whoosh, a weighty hit, ground and dive impacts. */
final class AvatarSounds {
    private AvatarSounds() {}
    private static void play(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }
    static void swing(ServerLevel level, Vec3 at, boolean blade, boolean wood) {
        if (blade) {
            play(level, at, SoundEvents.PLAYER_ATTACK_SWEEP, 2.5F, 0.55F);
            play(level, at, SoundEvents.TRIDENT_THROW, 2.0F, 0.6F);
        } else {
            play(level, at, SoundEvents.ENDER_DRAGON_FLAP, wood ? 2.0F : 1.5F, wood ? 0.85F : 1.25F);
        }
    }
    static void hit(ServerLevel level, Vec3 at, boolean blade, boolean wood) {
        if (blade) {
            play(level, at, SoundEvents.PLAYER_ATTACK_CRIT, 2.5F, 0.6F);
            play(level, at, SoundEvents.TRIDENT_HIT, 2.5F, 0.55F);
            play(level, at, SoundEvents.AMETHYST_BLOCK_BREAK, 1.6F, 0.7F);
        } else if (wood) {
            play(level, at, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 3.0F, 0.5F);
            play(level, at, SoundEvents.IRON_GOLEM_ATTACK, 2.5F, 0.5F);
            play(level, at, SoundEvents.WOOD_BREAK, 2.0F, 0.6F);
        } else {
            play(level, at, SoundEvents.PLAYER_ATTACK_STRONG, 3.0F, 0.5F);
            play(level, at, SoundEvents.IRON_GOLEM_ATTACK, 2.0F, 0.6F);
            play(level, at, ModSounds.IMPACT.get(), 1.5F, 0.7F);
        }
    }
    static void ground(ServerLevel level, Vec3 at, boolean wood) {
        play(level, at, SoundEvents.GENERIC_EXPLODE, 2.0F, 0.85F);
        var state = level.getBlockState(BlockPos.containing(at.subtract(0, 0.1, 0)));
        if (!state.isAir()) play(level, at, state.getSoundType().getBreakSound(), 2.5F, 0.6F);
        if (wood) play(level, at, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 2.5F, 0.5F);
    }
    static void draw(ServerLevel level, Vec3 at) {
        play(level, at, SoundEvents.CROSSBOW_LOADING_START, 3.0F, 0.5F);
        play(level, at, ModSounds.KIBA_CRACKLE.get(), 1.5F, 0.7F);
    }
    static void shot(ServerLevel level, Vec3 at, boolean arrow) {
        play(level, at, arrow ? SoundEvents.CROSSBOW_SHOOT : SoundEvents.TRIDENT_THROW, 4.0F, 0.5F);
        play(level, at, arrow ? SoundEvents.TRIDENT_RIPTIDE_3 : SoundEvents.PLAYER_ATTACK_SWEEP, 4.0F, 0.6F);
    }
    static void mirror(ServerLevel level, Vec3 at) {
        play(level, at, SoundEvents.SHIELD_BLOCK, 3.0F, 0.5F);
        play(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, 4.0F, 0.6F);
    }
    static void cut(ServerLevel level, Vec3 at) {
        play(level, at, SoundEvents.TRIDENT_THUNDER, 8.0F, 0.5F);
        play(level, at, SoundEvents.PLAYER_ATTACK_SWEEP, 8.0F, 0.4F);
        play(level, at, SoundEvents.WARDEN_SONIC_BOOM, 6.0F, 0.6F);
    }
    /** Louder and deeper the higher the dive started. */
    static void dive(ServerLevel level, Vec3 at, int steps, boolean wood) {
        play(level, at, SoundEvents.GENERIC_EXPLODE, 4.0F + steps * 0.3F, 0.6F - steps * 0.01F);
        play(level, at, SoundEvents.WARDEN_SONIC_BOOM, 2.5F + steps * 0.15F, 0.5F);
        play(level, at, SoundEvents.ANVIL_LAND, 2.0F, 0.5F);
        ground(level, at, wood);
    }
}
