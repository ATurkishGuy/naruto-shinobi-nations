package org.narutoshinobinations.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Keeps movement-speed and jutsu momentum from being erased by vanilla air friction. */
public final class AirMomentumManager {
    private static final String ROOT = "NarutoShinobiNationsAirMomentum";
    private AirMomentumManager() {}

    public static void capture(Player player) {
        Vec3 movement = player.getDeltaMovement();
        double speed = Math.sqrt(movement.x * movement.x + movement.z * movement.z);
        if (speed < 0.015D) {
            player.getPersistentData().remove(ROOT);
            return;
        }
        CompoundTag tag = new CompoundTag();
        tag.putDouble("X", movement.x / speed);
        tag.putDouble("Z", movement.z / speed);
        tag.putDouble("Speed", speed);
        tag.putInt("Ticks", 100);
        player.getPersistentData().put(ROOT, tag);
    }

    public static void tick(Player player) {
        if (!player.getPersistentData().contains(ROOT)) return;
        if (player.onGround() || player.isInWaterOrBubble() || player.getAbilities().flying
                || player.isPassenger() || player.isFallFlying()) {
            player.getPersistentData().remove(ROOT);
            return;
        }
        CompoundTag tag = player.getPersistentData().getCompound(ROOT);
        int ticks = tag.getInt("Ticks");
        double target = tag.getDouble("Speed") * 0.998D;
        if (ticks <= 0 || target < 0.015D) {
            player.getPersistentData().remove(ROOT);
            return;
        }
        Vec3 movement = player.getDeltaMovement();
        double current = Math.sqrt(movement.x * movement.x + movement.z * movement.z);
        if (current + 0.002D < target) {
            double x = current > 0.03D ? movement.x / current : tag.getDouble("X");
            double z = current > 0.03D ? movement.z / current : tag.getDouble("Z");
            player.setDeltaMovement(x * target, movement.y, z * target);
        }
        tag.putDouble("Speed", target);
        tag.putInt("Ticks", ticks - 1);
    }
}
