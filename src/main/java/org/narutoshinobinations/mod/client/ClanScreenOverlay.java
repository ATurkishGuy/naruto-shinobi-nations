package org.narutoshinobinations.mod.client;

import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.ModClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClanScreenOverlay {
    private static float wallCameraRoll;
    private static float wallCameraBlend;

    private ClanScreenOverlay() {
    }

    @SubscribeEvent
    public static void cameraShake(ViewportEvent.ComputeCameraAngles event) {
        if (!ModClientConfig.SCREEN_SHAKE.get() || ClientClanVisualData.shakeDuration() <= 0) {
            return;
        }

        double time = System.nanoTime() / 80_000_000.0D;
        float strength = ClientClanVisualData.shakeStrength();
        event.setYaw(event.getYaw() + (float)Math.sin(time * 1.7D) * strength);
        event.setPitch(event.getPitch() + (float)Math.cos(time * 2.1D) * strength * 0.65F);
        event.setRoll(event.getRoll() + (float)Math.sin(time * 2.8D) * strength * 0.4F);
    }

    @SubscribeEvent
    public static void wallCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        float targetRoll = 0.0F;
        boolean attachedToWall = false;

        if (ModClientConfig.WALL_CAMERA_ROTATION.get() && minecraft.player != null) {
            Direction wall = ClientChakraWalkVisualData.get(minecraft.player.getUUID());
            if (wall != null) {
                attachedToWall = true;
                if (wall == Direction.UP) {
                    targetRoll = 180.0F;
                } else {
                    Vec3 wallNormal = new Vec3(wall.getStepX(), wall.getStepY(), wall.getStepZ());
                    Vec3 forward = Vec3.directionFromRotation(event.getPitch(), event.getYaw());
                    Vec3 right = forward.cross(new Vec3(0.0D, 1.0D, 0.0D));

                    if (right.lengthSqr() > 0.0001D) {
                        right = right.normalize();
                        Vec3 up = right.cross(forward).normalize();
                        double screenX = wallNormal.dot(right);
                        double screenY = wallNormal.dot(up);

                        if (screenX * screenX + screenY * screenY > 0.01D) {
                            float wallAngle = (float)Math.toDegrees(Math.atan2(screenY, screenX));
                            targetRoll = Mth.wrapDegrees(-90.0F - wallAngle);
                        } else {
                            targetRoll = wallCameraRoll < 0.0F ? -90.0F : 90.0F;
                        }
                    }
                }
            }
        }

        wallCameraBlend = Mth.lerp(0.24F, wallCameraBlend, attachedToWall ? 1.0F : 0.0F);
        wallCameraRoll = Mth.rotLerp(0.24F, wallCameraRoll, targetRoll);
        if (Math.abs(wallCameraRoll) < 0.05F) {
            wallCameraRoll = 0.0F;
        }
        if (wallCameraBlend < 0.002F) {
            wallCameraBlend = 0.0F;
        }
        event.setRoll(event.getRoll() + wallCameraRoll);
    }

    public static float wallCameraRoll() {
        return wallCameraRoll;
    }

    public static float wallCameraBlend() {
        return wallCameraBlend;
    }

}
