package org.narutoshinobinations.mod.client;

import net.minecraft.client.Minecraft;
import org.narutoshinobinations.mod.ChakraWalkPhysics;
import org.narutoshinobinations.mod.ClientSkillData;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ServerboundChakraWalkJumpPacket;
import org.narutoshinobinations.mod.SkillType;

public final class ClientChakraWalkData {
    private static boolean active;
    private static boolean jumpWasDown;

    private ClientChakraWalkData() {
    }

    public static void setActive(boolean newActive) {
        active = newActive;
        if (!active && Minecraft.getInstance().player != null) {
            ChakraWalkPhysics.reset(Minecraft.getInstance().player);
        }
        if (!active) jumpWasDown = false;
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (active && minecraft.player != null && minecraft.screen == null) {
            boolean jumpDown = minecraft.options.keyJump.isDown();
            double jumpMultiplier = 1.0D + Math.max(0, ClientSkillData.get(SkillType.JUMP)) * 0.025D;
            if (jumpDown && !jumpWasDown
                    && ChakraWalkPhysics.beginSurfaceJump(minecraft.player, jumpMultiplier)) {
                ModNetworking.CHANNEL.sendToServer(new ServerboundChakraWalkJumpPacket());
            }
            jumpWasDown = jumpDown;
            ChakraWalkPhysics.MovementMode mode = ChakraWalkPhysics.apply(minecraft.player);
            ClientChakraWalkVisualData.set(
                    minecraft.player.getUUID(),
                    switch (mode) {
                        case WALL, CEILING, AIRBORNE -> ChakraWalkPhysics.visualDirection(minecraft.player);
                        default -> null;
                    }
            );
        } else {
            jumpWasDown = false;
        }
    }

    public static void clear() {
        setActive(false);
        ClientChakraWalkVisualData.clear();
    }
}
