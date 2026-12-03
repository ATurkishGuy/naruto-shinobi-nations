package org.narutoshinobinations.mod.mixin.client;

import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.narutoshinobinations.mod.ModClientConfig;
import org.narutoshinobinations.mod.client.ClientChakraWalkVisualData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Redirect(
            method = "turnPlayer",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"
            )
    )
    private void freePalestine$rotateWallMouseInput(LocalPlayer player, double horizontal, double vertical) {
        Direction wall = ClientChakraWalkVisualData.get(player.getUUID());
        if (!ModClientConfig.WALL_CAMERA_ROTATION.get() || wall == null) {
            player.turn(horizontal, vertical);
            return;
        }

        Vec3 surfaceUp = new Vec3(-wall.getStepX(), -wall.getStepY(), -wall.getStepZ());
        Vec3 look = player.getLookAngle().normalize();

        double horizontalAngle = Math.toRadians(-horizontal * 0.15D);
        look = rotateAroundAxis(look, surfaceUp, horizontalAngle).normalize();

        double elevation = Math.asin(Mth.clamp(look.dot(surfaceUp), -1.0D, 1.0D));
        double targetElevation = Mth.clamp(
                elevation - Math.toRadians(vertical * 0.15D),
                Math.toRadians(-89.0D),
                Math.toRadians(89.0D)
        );

        Vec3 alongSurface = look.subtract(surfaceUp.scale(look.dot(surfaceUp)));
        if (alongSurface.lengthSqr() < 0.000001D) {
            Vec3 fallback = Math.abs(surfaceUp.y) < 0.9D
                    ? new Vec3(0.0D, 1.0D, 0.0D)
                    : new Vec3(0.0D, 0.0D, 1.0D);
            alongSurface = fallback.subtract(surfaceUp.scale(fallback.dot(surfaceUp))).normalize();
        } else {
            alongSurface = alongSurface.normalize();
        }

        Vec3 newLook = alongSurface.scale(Math.cos(targetElevation))
                .add(surfaceUp.scale(Math.sin(targetElevation)))
                .normalize();
        applyLookDirection(player, newLook);
    }

    private static Vec3 rotateAroundAxis(Vec3 vector, Vec3 axis, double angle) {
        double cosine = Math.cos(angle);
        double sine = Math.sin(angle);
        return vector.scale(cosine)
                .add(axis.cross(vector).scale(sine))
                .add(axis.scale(axis.dot(vector) * (1.0D - cosine)));
    }

    private static void applyLookDirection(LocalPlayer player, Vec3 look) {
        float oldPitch = player.getXRot();
        float oldYaw = player.getYRot();
        float newPitch = (float) Math.toDegrees(Math.asin(Mth.clamp(-look.y, -1.0D, 1.0D)));
        float calculatedYaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
        float newYaw = oldYaw + Mth.wrapDegrees(calculatedYaw - oldYaw);

        player.setXRot(newPitch);
        player.setYRot(newYaw);
        player.xRotO += newPitch - oldPitch;
        player.yRotO += Mth.wrapDegrees(newYaw - oldYaw);
    }
}
